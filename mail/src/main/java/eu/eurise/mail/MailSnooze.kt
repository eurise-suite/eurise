package eu.eurise.mail

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

/**
 * Rimandate (29 novembre 2026, dall'elenco delle cose promesse in `docs/MANCANTI.md`): un'email sparisce dagli elenchi
 * fino all'ora scelta e poi torna con una notifica. Resta sul telefono (preferenze dell'app), sul server non cambia nulla.
 */
object MailSnooze {
    data class Item(val key: String, val until: Long, val subject: String, val from: String)

    enum class When { Evening, Tomorrow, Monday, NextWeek }

    private fun prefs(context: Context) = context.getSharedPreferences("eurise_mail_snooze", Context.MODE_PRIVATE)
    fun key(s: Summary) = "${s.accountId}/${s.uid}"

    /** L'ora di [w] a partire da [now]: stasera alle 18 (o domani se è già sera), domani alle 8, lunedì alle 8, tra 7 giorni. */
    fun at(w: When, now: LocalDateTime = LocalDateTime.now()): LocalDateTime = when (w) {
        When.Evening -> now.toLocalDate().atTime(18, 0).let { if (it.isAfter(now.plusMinutes(30))) it else it.plusDays(1) }
        When.Tomorrow -> now.toLocalDate().plusDays(1).atTime(8, 0)
        When.Monday -> now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atTime(8, 0)
        When.NextWeek -> LocalDate.from(now).plusDays(7).atTime(8, 0)
    }

    fun all(context: Context): List<Item> = prefs(context).all.mapNotNull { (k, v) ->
        runCatching { JSONObject(v as String).let { Item(k, it.getLong("u"), it.optString("s"), it.optString("f")) } }.getOrNull()
    }.sortedBy { it.until }

    fun snooze(context: Context, s: Summary, until: Long) {
        val k = key(s)
        prefs(context).edit().putString(k, JSONObject().put("u", until).put("s", s.subject).put("f", s.fromName.ifBlank { s.fromAddress }).toString()).apply()
        val delay = (until - System.currentTimeMillis()).coerceAtLeast(0L)
        WorkManager.getInstance(context).enqueueUniqueWork(
            "rimandata-$k", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SnoozeWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).setInputData(workDataOf("k" to k)).build(),
        )
    }

    fun wake(context: Context, key: String) {
        prefs(context).edit().remove(key).apply()
        WorkManager.getInstance(context).cancelUniqueWork("rimandata-$key")
    }

    /** Le chiavi ancora rimandate adesso (le scadute non contano anche se il lavoro non è ancora passato). */
    fun hidden(items: List<Item>, now: Long = System.currentTimeMillis()): Set<String> = items.filter { it.until > now }.map { it.key }.toSet()

    fun millis(t: LocalDateTime): Long = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

/** All'ora scelta l'email rimandata torna: si toglie dall'elenco e arriva una notifica. */
class SnoozeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val k = inputData.getString("k") ?: return Result.success()
        val item = MailSnooze.all(applicationContext).firstOrNull { it.key == k } ?: return Result.success()
        MailSnooze.wake(applicationContext, k)
        val nm = applicationContext.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("rimandate", applicationContext.getString(R.string.ml_snooze_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            applicationContext, k.hashCode(), Intent(applicationContext, MailActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(applicationContext, "rimandate")
            .setSmallIcon(R.drawable.ic_stat_mail)
            .setContentTitle(applicationContext.getString(R.string.ml_snooze_back, item.from))
            .setContentText(item.subject)
            .setContentIntent(open).setAutoCancel(true).build()
        runCatching { NotificationManagerCompat.from(applicationContext).notify(k.hashCode(), n) }
        return Result.success()
    }
}
