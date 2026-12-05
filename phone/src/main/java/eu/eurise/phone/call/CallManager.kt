package eu.eurise.phone.call

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Le chiamate in corso, come le passa il sistema a [CallService]. Le schermate le leggono da qui (flussi) e chiedono
 * qui le azioni: rispondere, chiudere, attesa, muto, vivavoce, toni. Vive finché il processo è vivo.
 */
object CallManager {
    /**
     * Una chiamata vista dall'interfaccia: lo [state] è quello di Android ([Call.STATE_RINGING]…). [members] sono le
     * persone di una conferenza; [canHold] e [canMerge] dicono se la rete permette attesa e unione; [accounts] sono le SIM
     * tra cui scegliere quando Android lo chiede ([Call.STATE_SELECT_PHONE_ACCOUNT], due SIM senza una predefinita).
     */
    data class Item(
        val call: Call, val number: String, val state: Int, val connectedAt: Long, val conference: Boolean,
        val members: Int = 0, val canHold: Boolean = true, val canMerge: Boolean = true,
        val accounts: List<android.telecom.PhoneAccountHandle> = emptyList(),
    )

    /** Cosa mostra la schermata: con la bolla o il tastierino aperti lo schermo non si spegne all'orecchio. */
    data class Screen(val bubble: Boolean = false, val keypad: Boolean = false)

    private val _screen = MutableStateFlow(Screen())
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    fun setScreen(bubble: Boolean? = null, keypad: Boolean? = null) {
        _screen.value = _screen.value.let { Screen(bubble ?: it.bubble, keypad ?: it.keypad) }
    }

    /** La nota della chiamata: la scrive la schermata, la salva [CallService] quando l'ultima chiamata si chiude. */
    data class Note(val number: String, val text: String)

    private val _note = MutableStateFlow(Note("", ""))
    val note: StateFlow<Note> = _note.asStateFlow()

    fun writeNote(number: String, text: String) {
        // La nota resta della persona con cui si è cominciato a scriverla, anche se poi arriva un'altra chiamata.
        val owner = _note.value.number.takeIf { it.isNotEmpty() && _note.value.text.isNotBlank() } ?: number
        _note.value = Note(owner, text)
    }

    /** La nota da salvare (una volta sola) e la si svuota. */
    internal fun takeNote(): Note? = _note.value.takeIf { it.text.isNotBlank() }.also { _note.value = Note("", "") }

    private val _calls = MutableStateFlow<List<Item>>(emptyList())
    val calls: StateFlow<List<Item>> = _calls.asStateFlow()

    private val _audio = MutableStateFlow<CallAudioState?>(null)
    val audio: StateFlow<CallAudioState?> = _audio.asStateFlow()

    internal var service: InCallService? = null

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = refresh()
        override fun onDetailsChanged(call: Call, details: Call.Details) = refresh()
        override fun onChildrenChanged(call: Call, children: MutableList<Call>) = refresh()
    }

    private val tracked = LinkedHashSet<Call>()

    internal fun add(call: Call) {
        if (tracked.add(call)) call.registerCallback(callback)
        refresh()
    }

    internal fun remove(call: Call) {
        call.unregisterCallback(callback)
        tracked.remove(call)
        refresh()
    }

    internal fun setAudio(state: CallAudioState?) {
        _audio.value = state
    }

    private fun refresh() {
        _calls.value = tracked.filter { it.parent == null }.map { c ->
            val d = c.details
            val hidden = d != null && d.handlePresentation != android.telecom.TelecomManager.PRESENTATION_ALLOWED
            Item(
                call = c,
                number = if (hidden) "" else eu.eurise.phone.data.Nascosto.senza(d?.handle?.schemeSpecificPart.orEmpty()),
                state = stateOf(c),
                connectedAt = d?.connectTimeMillis ?: 0L,
                conference = c.children.isNotEmpty() || d?.hasProperty(Call.Details.PROPERTY_CONFERENCE) == true,
                members = c.children.size,
                canHold = d == null || d.can(Call.Details.CAPABILITY_HOLD) || d.can(Call.Details.CAPABILITY_SUPPORT_HOLD),
                canMerge = d == null || d.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) || c.conferenceableCalls.isNotEmpty(),
                accounts = if (stateOf(c) == Call.STATE_SELECT_PHONE_ACCOUNT) accountsOf(c) else emptyList(),
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun accountsOf(c: Call): List<android.telecom.PhoneAccountHandle> = runCatching {
        val extras = c.details?.intentExtras ?: return@runCatching emptyList()
        if (android.os.Build.VERSION.SDK_INT >= 33) extras.getParcelableArrayList(Call.AVAILABLE_PHONE_ACCOUNTS, android.telecom.PhoneAccountHandle::class.java).orEmpty()
        else extras.getParcelableArrayList<android.telecom.PhoneAccountHandle>(Call.AVAILABLE_PHONE_ACCOUNTS).orEmpty()
    }.getOrDefault(emptyList()).ifEmpty { service?.let { s -> runCatching { s.getSystemService(android.telecom.TelecomManager::class.java).callCapablePhoneAccounts }.getOrNull() }.orEmpty() }

    /** La SIM scelta per una chiamata che aspettava ([Call.STATE_SELECT_PHONE_ACCOUNT]). */
    fun chooseAccount(call: Call, handle: android.telecom.PhoneAccountHandle) = call.phoneAccountSelected(handle, false)

    @Suppress("DEPRECATION")
    fun stateOf(call: Call): Int = if (android.os.Build.VERSION.SDK_INT >= 31) call.details.state else call.state

    /** La chiamata da mostrare in grande: quella che squilla, se c'è, altrimenti quella attiva o in composizione. */
    fun primary(list: List<Item> = calls.value): Item? =
        list.firstOrNull { it.state == Call.STATE_RINGING }
            ?: list.firstOrNull { it.state == Call.STATE_ACTIVE || it.state == Call.STATE_DIALING || it.state == Call.STATE_CONNECTING }
            ?: list.firstOrNull { it.state != Call.STATE_DISCONNECTED }

    fun answer(call: Call) = call.answer(VideoProfile.STATE_AUDIO_ONLY)

    /** Seconda chiamata in arrivo: chiude quella in corso e risponde alla nuova. */
    fun endAndAnswer(ringing: Call) {
        calls.value.filter { it.call != ringing && (it.state == Call.STATE_ACTIVE || it.state == Call.STATE_HOLDING) }.forEach { it.call.disconnect() }
        ringing.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun reject(call: Call) = call.reject(false, null)

    fun rejectWithMessage(call: Call, text: String) = call.reject(true, text)

    fun hangup(call: Call) {
        if (stateOf(call) == Call.STATE_RINGING) call.reject(false, null) else call.disconnect()
    }

    fun toggleHold(call: Call) {
        if (stateOf(call) == Call.STATE_HOLDING) call.unhold() else call.hold()
    }

    /** Passa all'altra chiamata (quella in attesa diventa attiva e viceversa). */
    fun swap() {
        val list = calls.value
        list.firstOrNull { it.state == Call.STATE_HOLDING }?.call?.unhold()
            ?: list.firstOrNull { it.state == Call.STATE_ACTIVE }?.call?.hold()
    }

    fun merge() {
        val active = calls.value.firstOrNull { it.state == Call.STATE_ACTIVE }?.call ?: return
        val other = calls.value.firstOrNull { it.state == Call.STATE_HOLDING }?.call ?: return
        active.conference(other)
    }

    fun setMuted(muted: Boolean) = service?.setMuted(muted)

    fun setSpeaker(on: Boolean) = service?.setAudioRoute(if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE)

    /** Dove va l'audio: telefono (o cuffie col filo), vivavoce o Bluetooth (auricolare, auto). */
    fun setRoute(route: Int) = service?.setAudioRoute(route)

    fun tone(call: Call, digit: Char) {
        call.playDtmfTone(digit)
        call.stopDtmfTone()
    }
}
