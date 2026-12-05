package eu.eurise.messages.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import eu.eurise.core.contacts.Contacts
import eu.eurise.core.data.messages.MessageInsights
import eu.eurise.messages.MessagesActivity
import eu.eurise.messages.R
import eu.eurise.messages.data.SmsStore
import kotlinx.coroutines.launch

/**
 * Notifiche dei messaggi: una per conversazione, con Rispondi (senza aprire l'app) e Letto; per i codici di verifica
 * anche Copia. Il testo resta sul telefono; sulla schermata di blocco si vede solo «Nuovo messaggio».
 */
object Notifications {
    private const val CHANNEL = "messages"
    private const val CHANNEL_CODES = "codes"
    private const val CHANNEL_FAILED = "failed"
    const val EXTRA_THREAD = "thread"
    const val EXTRA_ADDRESS = "address"
    const val EXTRA_BODY = "body"
    const val KEY_REPLY = "reply"

    private fun channels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.ms_channel_messages), NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CHANNEL_CODES, context.getString(R.string.ms_channel_codes), NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CHANNEL_FAILED, context.getString(R.string.ms_channel_failed), NotificationManager.IMPORTANCE_DEFAULT))
    }

    suspend fun incoming(context: Context, address: String, text: String, threadId: Long) {
        channels(context)
        val name = Contacts.byNumber(context, address)?.name ?: address
        val code = MessageInsights.code(text)
        val id = threadId.toInt()
        val open = PendingIntent.getActivity(context, id,
            Intent(context, MessagesActivity::class.java).putExtra(EXTRA_THREAD, threadId).putExtra(EXTRA_ADDRESS, address)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        fun action(action: String, code: Int, mutable: Boolean = false) = PendingIntent.getBroadcast(context, id * 10 + code,
            Intent(context, NotificationActionReceiver::class.java).setAction(action).putExtra(EXTRA_THREAD, threadId).putExtra(EXTRA_ADDRESS, address)
                .putExtra(Intent.EXTRA_TEXT, this.codeOrNull(code, text)),
            (if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE) or PendingIntent.FLAG_UPDATE_CURRENT)
        val sender = Person.Builder().setName(name).build()
        // Tutti i messaggi ancora da leggere della conversazione (al più sei), non solo l'ultimo: prima tre SMS di fila
        // lasciavano nella notifica soltanto il terzo.
        val unread = SmsStore.unreadIncoming(context, threadId).takeIf { list -> list.any { it.second == text } } ?: listOf(System.currentTimeMillis() to text)
        val style = Notification.MessagingStyle(Person.Builder().setName(context.getString(R.string.ms_you)).build())
        unread.forEach { (time, body) -> style.addMessage(body, time, sender) }
        val builder = Notification.Builder(context, if (code != null) CHANNEL_CODES else CHANNEL)
            .setSmallIcon(eu.eurise.messages.R.drawable.ic_stat_sms)
            .setStyle(style)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(
                Notification.Builder(context, CHANNEL).setSmallIcon(eu.eurise.messages.R.drawable.ic_stat_sms)
                    .setContentTitle(context.getString(R.string.ms_new_message)).build(),
            )
        if (code != null) {
            builder.addAction(Notification.Action.Builder(null, context.getString(R.string.ms_copy_code, code), action(NotificationActionReceiver.ACTION_COPY, 3)).build())
        } else {
            val input = RemoteInput.Builder(KEY_REPLY).setLabel(context.getString(R.string.ms_reply)).build()
            builder.addAction(Notification.Action.Builder(null, context.getString(R.string.ms_reply), action(NotificationActionReceiver.ACTION_REPLY, 1, mutable = true))
                .addRemoteInput(input).setAllowGeneratedReplies(false).build())
        }
        builder.addAction(Notification.Action.Builder(null, context.getString(R.string.ms_mark_read), action(NotificationActionReceiver.ACTION_READ, 2)).build())
        // «Elimina» (azione semantica DELETE, la usa anche la Postazione): toglie questo SMS, non la conversazione.
        val elimina = PendingIntent.getBroadcast(context, id * 10 + 4,
            Intent(context, NotificationActionReceiver::class.java).setAction(NotificationActionReceiver.ACTION_DELETE)
                .putExtra(EXTRA_THREAD, threadId).putExtra(EXTRA_ADDRESS, address).putExtra(EXTRA_BODY, text),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        builder.addAction(Notification.Action.Builder(null, context.getString(R.string.ms_delete), elimina)
            .setSemanticAction(Notification.Action.SEMANTIC_ACTION_DELETE).build())
        runCatching { context.getSystemService(NotificationManager::class.java).notify(id, builder.build()) }
    }

    private fun codeOrNull(kind: Int, text: String) = if (kind == 3) MessageInsights.code(text) else null

    fun cancel(context: Context, threadId: Long) = context.getSystemService(NotificationManager::class.java).cancel(threadId.toInt())

    fun failed(context: Context) {
        channels(context)
        val open = PendingIntent.getActivity(context, 0, Intent(context, MessagesActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(context, CHANNEL_FAILED)
            .setSmallIcon(eu.eurise.messages.R.drawable.ic_stat_sms)
            .setContentTitle(context.getString(R.string.ms_not_sent))
            .setContentText(context.getString(R.string.ms_not_sent_text))
            .setContentIntent(open).setAutoCancel(true).build()
        runCatching { context.getSystemService(NotificationManager::class.java).notify(Int.MAX_VALUE, n) }
    }
}

/** Pulsanti delle notifiche: rispondi, segna come letto, copia il codice. */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val threadId = intent.getLongExtra(Notifications.EXTRA_THREAD, -1)
        val address = intent.getStringExtra(Notifications.EXTRA_ADDRESS).orEmpty()
        when (intent.action) {
            ACTION_REPLY -> {
                val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(Notifications.KEY_REPLY)?.toString().orEmpty()
                if (text.isNotBlank() && address.isNotBlank()) {
                    val pending = goAsync()
                    receiverScope.launch {
                        try {
                            // Si risponde a chi c'è nella conversazione (anche a tutti in un gruppo), non solo a chi ha scritto.
                            val sent = runCatching { Sender.sendSms(context, SmsStore.addresses(context, threadId).ifEmpty { listOf(address) }, text) }.isSuccess
                            if (sent) SmsStore.markRead(context, threadId) else Notifications.failed(context)
                        } finally {
                            Notifications.cancel(context, threadId)
                            pending.finish()
                        }
                    }
                }
            }
            ACTION_READ -> {
                val pending = goAsync()
                receiverScope.launch {
                    try { SmsStore.markRead(context, threadId) } finally { Notifications.cancel(context, threadId); pending.finish() }
                }
            }
            ACTION_DELETE -> {
                val body = intent.getStringExtra(Notifications.EXTRA_BODY).orEmpty()
                val pending = goAsync()
                receiverScope.launch {
                    try { SmsStore.deleteIncoming(context, threadId, body) } finally { Notifications.cancel(context, threadId); pending.finish() }
                }
            }
            ACTION_COPY -> {
                intent.getStringExtra(Intent.EXTRA_TEXT)?.let { code -> copySensitive(context, code) }
                Notifications.cancel(context, threadId)
            }
        }
    }

    companion object {
        const val ACTION_REPLY = "eu.eurise.messages.REPLY"
        const val ACTION_READ = "eu.eurise.messages.READ"
        const val ACTION_COPY = "eu.eurise.messages.COPY"
        const val ACTION_DELETE = "eu.eurise.messages.DELETE"
    }
}

/**
 * Un codice di verifica negli appunti, segnato come dato sensibile: da Android 13 l'anteprima degli appunti lo copre e le
 * tastiere non lo propongono tra i suggerimenti.
 */
fun copySensitive(context: Context, text: String) {
    val clip = ClipData.newPlainText("codice", text)
    clip.description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}
