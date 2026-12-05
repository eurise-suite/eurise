package eu.eurise.messages.system

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import eu.eurise.core.data.messages.MessageInsights
import eu.eurise.messages.data.SmsStore
import java.util.concurrent.TimeUnit

/** I codici di verifica si cancellano da soli dopo dieci minuti (si spegne nelle impostazioni di Messaggi). */
object Codes {
    const val MINUTES = 10L

    fun enabled(context: Context) = context.getSharedPreferences("messages", Context.MODE_PRIVATE).getBoolean("codes_cleanup", true)

    fun setEnabled(context: Context, on: Boolean) =
        context.getSharedPreferences("messages", Context.MODE_PRIVATE).edit().putBoolean("codes_cleanup", on).apply()

    fun scheduleCleanup(context: Context, uri: Uri, body: String) {
        if (!enabled(context) || MessageInsights.code(body) == null) return
        val work = OneTimeWorkRequestBuilder<CodeCleanupWorker>().setInitialDelay(MINUTES, TimeUnit.MINUTES)
            .setInputData(workDataOf("uri" to uri.toString())).build()
        WorkManager.getInstance(context).enqueue(work)
    }
}

class CodeCleanupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        inputData.getString("uri")?.let { SmsStore.deleteSms(applicationContext, Uri.parse(it)) }
        return Result.success()
    }
}

/**
 * Invio programmato: il messaggio parte all'ora scelta, anche con l'app chiusa, dalla SIM scelta nella conversazione.
 * Nella conversazione si vede cosa aspetta di partire e si può annullare (5 dicembre 2026: prima non si vedeva più nulla).
 */
object Scheduled {
    private const val TAG = "scheduled"
    private const val PREVIEW = "anteprima:"

    /** Un invio che aspetta la sua ora. */
    data class Item(val id: java.util.UUID, val at: Long, val preview: String)

    private fun threadTag(threadId: Long) = "$TAG-t$threadId"

    fun send(context: Context, threadId: Long, addresses: List<String>, text: String, at: Long, subId: Int = -1) {
        val delay = (at - System.currentTimeMillis()).coerceAtLeast(0)
        val work = OneTimeWorkRequestBuilder<ScheduledSendWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("to" to addresses.joinToString("\n"), "text" to text, "sub" to subId))
            .addTag(TAG).addTag(threadTag(threadId)).addTag(PREVIEW + text.replace('\n', ' ').take(60)).build()
        WorkManager.getInstance(context).enqueue(work)
    }

    /** Gli invii programmati di una conversazione, dal primo che parte. */
    suspend fun pending(context: Context, threadId: Long): List<Item> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (threadId < 0) return@withContext emptyList()
        runCatching { WorkManager.getInstance(context).getWorkInfosByTag(threadTag(threadId)).get() }.getOrNull().orEmpty()
            .filter { it.state == androidx.work.WorkInfo.State.ENQUEUED || it.state == androidx.work.WorkInfo.State.BLOCKED }
            .map { w -> Item(w.id, w.nextScheduleTimeMillis, w.tags.firstOrNull { it.startsWith(PREVIEW) }?.removePrefix(PREVIEW).orEmpty()) }
            .sortedBy { it.at }
    }

    fun cancel(context: Context, id: java.util.UUID) {
        WorkManager.getInstance(context).cancelWorkById(id)
    }
}

class ScheduledSendWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val to = inputData.getString("to").orEmpty().lines().filter { it.isNotBlank() }
        val text = inputData.getString("text").orEmpty()
        val sub = inputData.getInt("sub", -1)
        if (to.isNotEmpty() && text.isNotBlank()) {
            // La SIM scelta può non esserci più (tolta o spenta): allora parte dalla predefinita.
            val sim = sub.takeIf { s -> s >= 0 && Sender.sims(applicationContext).any { it.first == s } } ?: -1
            if (runCatching { Sender.sendSms(applicationContext, to, text, sim) }.isFailure) Notifications.failed(applicationContext)
        }
        return Result.success()
    }
}
