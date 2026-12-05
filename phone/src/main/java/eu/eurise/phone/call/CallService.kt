package eu.eurise.phone.call

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import kotlinx.coroutines.launch

/**
 * Il collegamento con il sistema quando Eurise Telefono è l'app per le chiamate: Android passa qui ogni chiamata.
 * Le chiamate vanno a [CallManager]; la notifica (con lo schermo intero per quelle in arrivo) la tiene [CallNotifications].
 * La suoneria la fa il sistema.
 */
class CallService : InCallService() {

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = CallNotifications.update(this@CallService)
    }

    override fun onCreate() {
        super.onCreate()
        CallManager.service = this
    }

    override fun onDestroy() {
        if (CallManager.service === this) CallManager.service = null
        CallNotifications.cancel(this)
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.add(call)
        call.registerCallback(callback)
        CallNotifications.update(this)
        // In uscita o con lo schermo acceso: la schermata della chiamata si apre subito; in arrivo a schermo spento la
        // apre la notifica a schermo intero.
        if (CallManager.stateOf(call) != Call.STATE_RINGING || isInteractive()) openCallScreen()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callback)
        CallManager.remove(call)
        CallNotifications.update(this)
        // L'ultima chiamata è finita: la nota si salva qui, anche se la schermata non c'è più (bolla chiusa, app lasciata).
        if (CallManager.calls.value.isEmpty()) CallManager.takeNote()?.let { saveNote(applicationContext, it) }
    }

    /** Android chiede di riportare la chiamata davanti (la pillola verde, «Torna alla chiamata» del sistema). */
    override fun onBringToForeground(showDialpad: Boolean) {
        super.onBringToForeground(showDialpad)
        openCallScreen()
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        CallManager.setAudio(audioState)
    }

    private fun isInteractive() = (getSystemService(POWER_SERVICE) as android.os.PowerManager).isInteractive

    private fun openCallScreen() {
        runCatching {
            startActivity(Intent(this, CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
        }
    }
}

private val noteScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

/** La nota della chiamata va in Note (app Eurise, permesso di firma) e sul telefono per il filo della persona nella Chat. */
private fun saveNote(context: android.content.Context, note: CallManager.Note) {
    noteScope.launch {
        runCatching {
            // Anche le chiamate da numero privato hanno la loro nota (in Note; sul telefono serve un numero per il filo).
            val who = if (note.number.isBlank()) context.getString(eu.eurise.phone.R.string.ph_private_number)
                else eu.eurise.core.contacts.Contacts.byNumber(context, note.number)?.name ?: eu.eurise.core.contacts.Contacts.format(note.number)
            val time = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("d MMMM, HH:mm", java.util.Locale.ITALIAN))
            eu.eurise.core.suite.HubBridge.send(
                context, eu.eurise.phone.BuildConfig.HUB_PACKAGE, eu.eurise.core.suite.SuiteAccess.permission(context), eu.eurise.core.suite.HubBridge.ACTION_NOTE,
                context.getString(eu.eurise.phone.R.string.ph_note_title, who, time) + "\n" + note.text.trim(),
            )
            eu.eurise.phone.data.CallNotes.add(context, note.number, System.currentTimeMillis(), note.text)
        }
    }
}

