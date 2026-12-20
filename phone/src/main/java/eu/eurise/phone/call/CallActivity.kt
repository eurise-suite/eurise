package eu.eurise.phone.call

import eu.eurise.core.designsystem.component.EuriseMenu
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.Icon as SystemIcon
import android.os.Build
import android.util.Rational
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import eu.eurise.core.contacts.Avatar
import eu.eurise.core.contacts.Contact
import eu.eurise.core.contacts.Contacts
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.designsystem.theme.EuriseTheme
import eu.eurise.phone.R
import eu.eurise.phone.data.Engagement
import eu.eurise.phone.data.PhoneData
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Schermata della chiamata (anteprime TelChiamata): chi è, da quanto si parla, gli impegni con la persona dal
 * Calendario, la nota della chiamata (che finisce in Note quando la chiamata si chiude) e i comandi. Per le chiamate in
 * arrivo: Rispondi, Rifiuta e Rifiuta con un messaggio.
 */
class CallActivity : ComponentActivity() {
    /** La chiamata è nella bolla (finestra piccola sopra le altre app, «picture in picture» di Android). */
    private val bubble = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        handle(intent)
        setContent {
            EuriseTheme(darkTheme = true) {
                CallScreen(
                    onEnd = ::finishSoon, onBubble = ::enterBubble, canBubble = canBubble(), bubble = bubble.value,
                    onClosing = { ending = true; updateBubble() },
                )
            }
        }
        lifecycleScope.launch {
            // La bolla si apre da sola quando si esce dalla schermata con una chiamata in corso (Android 12 e successivi),
            // e i suoi tasti seguono lo stato (muto acceso o spento).
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                kotlinx.coroutines.flow.combine(CallManager.calls, CallManager.audio) { c, a -> c to a }.collect { updateBubble() }
            }
        }
    }

    private fun canBubble() = Build.VERSION.SDK_INT >= 26 && packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)

    /** Una chiamata già partita o in corso (non quella che squilla: lì si risponde o si rifiuta a schermo intero). */
    private fun talking() = !ending && CallManager.primary()?.state.let {
        it != null && it != Call.STATE_RINGING && it != Call.STATE_DISCONNECTING && it != Call.STATE_DISCONNECTED
    }

    /**
     * La chiamata si sta chiudendo: niente più bolla automatica. Prima restava accesa e, chiudendo la schermata, Android
     * la rimpiccioliva verso un angolo (foto e nome che salivano in alto a sinistra).
     */
    private var ending = false

    private fun bubbleParams(): PictureInPictureParams? {
        if (!canBubble()) return null
        val muted = CallManager.audio.value?.isMuted == true
        fun action(icon: Int, label: Int, code: Int, what: String) = RemoteAction(
            SystemIcon.createWithResource(this, icon), getString(label), getString(label),
            PendingIntent.getBroadcast(this, code, Intent(this, CallActionReceiver::class.java).setAction(what), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
        )
        val b = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 10))
            .setActions(listOf(
                action(if (muted) R.drawable.ic_pip_mic_off else R.drawable.ic_pip_mic, if (muted) R.string.ph_unmute else R.string.ph_mute, 10, CallActionReceiver.ACTION_MUTE),
                action(R.drawable.ic_pip_hangup, R.string.ph_hangup, 11, CallActionReceiver.ACTION_HANGUP),
            ))
        if (Build.VERSION.SDK_INT >= 31) b.setAutoEnterEnabled(talking()).setSeamlessResizeEnabled(false)
        return b.build()
    }

    private fun updateBubble() {
        val p = bubbleParams() ?: return
        runCatching { setPictureInPictureParams(p) }
    }

    /** Il tasto «Bolla»: la chiamata diventa una finestra piccola e il telefono resta libero per altro. */
    private fun enterBubble() {
        val p = bubbleParams() ?: return
        CallManager.setScreen(bubble = true)
        runCatching { enterPictureInPictureMode(p) }
    }

    /**
     * Android chiede se entrare nella bolla (uscendo dalla schermata): solo con una chiamata in corso. A chiamata finita
     * la bolla rimpiccioliva la schermata che si chiudeva verso l'angolo in alto a sinistra (foto e nome che «scappano»).
     */
    override fun onPictureInPictureRequested(): Boolean = if (talking()) super.onPictureInPictureRequested() else false

    /** Prima di Android 12 la bolla automatica non c'è: si apre qui, quando si va alla schermata Home o a un'altra app. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in 26..30 && talking()) enterBubble()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        bubble.value = isInPictureInPictureMode
        CallManager.setScreen(bubble = isInPictureInPictureMode)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.action == ACTION_ANSWER) CallManager.primary()?.takeIf { it.state == Call.STATE_RINGING }?.let { CallManager.answer(it.call) }
    }

    private fun finishSoon() {
        ending = true
        // Bolla automatica spenta subito, prima di chiudere (non solo al prossimo aggiornamento).
        if (Build.VERSION.SDK_INT >= 31) runCatching { setPictureInPictureParams(PictureInPictureParams.Builder().setAutoEnterEnabled(false).build()) }
        // Nella bolla non serve mostrare «Chiamata terminata»: si chiude subito.
        val wait = if (bubble.value) 0L else 1200L
        window.decorView.postDelayed({
            if (CallManager.calls.value.isEmpty()) {
                // 20 dicembre 2026: foto e nome andavano ancora in alto a sinistra. La schermata delle chiamate è un
                // compito a sé, senza icona: chiudendolo, Android lo rimpicciolisce verso l'icona dell'app, che non
                // c'è, quindi verso l'angolo. Ora prima si dissolve sul posto e, quando non si vede più, si chiude senza
                // animazione: anche se Android anima la finestra, non c'è più nulla da vedere.
                window.decorView.animate().alpha(0f).setDuration(if (bubble.value) 0L else 220L).withEndAction {
                    if (CallManager.calls.value.isNotEmpty()) { window.decorView.alpha = 1f; ending = false; return@withEndAction }
                    window.setWindowAnimations(0)
                    finishAndRemoveTask()
                    if (Build.VERSION.SDK_INT >= 34) overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
                    else @Suppress("DEPRECATION") overridePendingTransition(0, 0)
                }.start()
            } else ending = false
        }, wait)
    }

    override fun onDestroy() {
        CallManager.setScreen(bubble = false, keypad = false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_ANSWER = "eu.eurise.phone.ANSWER"
    }
}

private val Navy = Color(0xFF1F2A44)
private val Veil = Color(0x1AFFFFFF)
private val Soft = Color(0xFFC9D2E6)
private val Gold = Color(0xFFD2B06A)
private val Red = Color(0xFFB63A2B)
private val Green = Color(0xFF2F7D4F)

@Composable
private fun CallScreen(onEnd: () -> Unit, onBubble: () -> Unit, canBubble: Boolean, bubble: Boolean, onClosing: () -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val calls by CallManager.calls.collectAsStateWithLifecycle()
    val audio by CallManager.audio.collectAsStateWithLifecycle()
    val item = CallManager.primary(calls)
    var lastNumber by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf<Contact?>(null) }
    /** Il numero già cercato in rubrica: finché non si sa se è un contatto, «Blocca» non compare. */
    var lookedUp by remember { mutableStateOf("") }
    var engagements by remember { mutableStateOf<List<Engagement>>(emptyList()) }
    val noteState by CallManager.note.collectAsStateWithLifecycle()
    val note = noteState.text
    var keypad by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var replies by remember { mutableStateOf(false) }
    var routes by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var ended by remember { mutableStateOf(false) }
    val speaker = audio?.route == CallAudioState.ROUTE_SPEAKER
    val muted = audio?.isMuted == true

    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    LaunchedEffect(item?.number) {
        val number = item?.number ?: return@LaunchedEffect
        if (number == lastNumber) return@LaunchedEffect
        lastNumber = number
        val c = Contacts.byNumber(context, number)?.let { Contacts.detail(context, it.id) ?: it }
        contact = c
        lookedUp = number
        engagements = c?.let { PhoneData.engagements(context, it.name, it.emails.map { e -> e.value }) }.orEmpty()
    }
    // Schermo spento all'orecchio: anche mentre la chiamata parte e in attesa (prima solo a chiamata attiva, e la guancia
    // toccava i tasti), e solo con l'audio nel telefono (non con vivavoce, Bluetooth o cuffie), mai nella bolla.
    // Il sensore lo tiene CallService: qui si dice solo se bolla o tastierino sono aperti.
    LaunchedEffect(bubble, keypad) { CallManager.setScreen(bubble = bubble, keypad = keypad) }
    // Chiamata finita: la schermata si chiude. La nota la salva il servizio delle chiamate (anche senza schermata).
    LaunchedEffect(calls.isEmpty()) {
        if (calls.isEmpty() && lastNumber.isNotEmpty() && !ended) {
            ended = true
            onEnd()
        } else if (calls.isEmpty() && lastNumber.isEmpty()) onEnd()
    }

    val name = when {
        item != null && item.conference -> stringResource(R.string.ph_conference, item.members.coerceAtLeast(2))
        else -> contact?.name ?: item?.number?.takeIf { it.isNotEmpty() }?.let(Contacts::format) ?: if (item == null) "" else stringResource(R.string.ph_private_number)
    }
    val status = when (item?.state) {
        null, Call.STATE_DISCONNECTED -> stringResource(R.string.ph_call_ended)
        Call.STATE_RINGING -> stringResource(R.string.ph_incoming)
        Call.STATE_SELECT_PHONE_ACCOUNT -> stringResource(R.string.ph_pick_sim)
        Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_NEW -> stringResource(R.string.ph_dialing)
        Call.STATE_HOLDING -> stringResource(R.string.ph_on_hold)
        else -> if (item.connectedAt > 0) duration((now - item.connectedAt) / 1000) else stringResource(R.string.ph_ongoing)
    }
    val other = calls.firstOrNull { it.call != item?.call && it.state != Call.STATE_DISCONNECTED }
    // Nella bolla la schermata resta viva (nota e fine chiamata compresi), ma si vede solo il riquadro piccolo.
    if (bubble) {
        BubbleView(name, status, item?.state == Call.STATE_ACTIVE, muted)
        return
    }

    Column(Modifier.fillMaxSize().background(Navy).safeDrawingPadding().imePadding()) {
        // In alto due icone discrete, senza tasto intorno: a sinistra «Blocca» (numero fuori dalla rubrica: lo blocca e
        // chiude la chiamata, anche mentre squilla), a destra la bolla (richiesta del proprietario, 20 novembre).
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val number = item?.number.orEmpty()
            if (item != null && !item.conference && lookedUp == number && contact == null && number.isNotBlank() && item.state != Call.STATE_DISCONNECTED) {
                val done = stringResource(R.string.ph_blocked_now)
                TopIcon(EuriseIcons.block(), stringResource(R.string.ph_block_call)) {
                    onClosing()
                    CallManager.hangup(item.call)
                    scope.launch {
                        if (PhoneData.setBlocked(context, number, true)) android.widget.Toast.makeText(context, done, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (canBubble && item != null && item.state != Call.STATE_RINGING && item.state != Call.STATE_DISCONNECTED) {
                TopIcon(EuriseIcons.pip(), stringResource(R.string.ph_bubble), onBubble)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(4.dp))
            Avatar(contact?.name ?: name, contact?.photo, 88.dp)
            Spacer(Modifier.height(10.dp))
            Text(name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
            Text(status, color = Soft, fontSize = 15.sp)
            // L'avviso per chi non è in rubrica: elenco Eurise dei numeri molesti, prefissi dei call center o segnati a mano.
            var suspect by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(lookedUp, contact) {
                suspect = if (lookedUp.isEmpty() || contact != null) null
                else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { eu.eurise.phone.data.SpamListClient.warning(context, lookedUp) }
            }
            if (suspect != null && item != null) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x33D2B06A)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(EuriseIcons.shield(), null, tint = Gold, modifier = Modifier.size(15.dp))
                    Text(suspect!!, color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (other != null) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Veil).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // L'altra chiamata può essere in attesa o, mentre ne squilla una nuova, quella in linea.
                    val otherName = when {
                        other.conference -> stringResource(R.string.ph_conference, other.members.coerceAtLeast(2))
                        other.number.isBlank() -> stringResource(R.string.ph_private_number)
                        else -> Contacts.format(other.number)
                    }
                    Text(stringResource(if (other.state == Call.STATE_HOLDING) R.string.ph_other_call else R.string.ph_other_call_live, otherName),
                        color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f, fill = false))
                    if (item?.state != Call.STATE_RINGING && other.canHold) SmallAction(stringResource(R.string.ph_swap)) { CallManager.swap() }
                    if (item != null && item.state == Call.STATE_ACTIVE && other.state == Call.STATE_HOLDING && (item.canMerge || other.canMerge)) SmallAction(stringResource(R.string.ph_merge)) { CallManager.merge() }
                }
            }
            if (engagements.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Veil).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.ph_before_answering).uppercase(Locale.getDefault()), color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                    engagements.forEach { e ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(EuriseIcons.calendar(), null, tint = Soft, modifier = Modifier.size(16.dp))
                            Text(e.title + " · " + e.start.format(DateTimeFormatter.ofPattern("EEEE d, HH:mm", Locale.ITALIAN)) + (e.location?.let { " · $it" } ?: ""), color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }
            if (item != null && item.state == Call.STATE_SELECT_PHONE_ACCOUNT) {
                Spacer(Modifier.height(18.dp))
                SimChoice(item) { h -> CallManager.chooseAccount(item.call, h) }
            }
            if (item != null && item.state != Call.STATE_RINGING && item.state != Call.STATE_SELECT_PHONE_ACCOUNT) {
                Spacer(Modifier.height(12.dp))
                // La nota della chiamata ha lo stesso stile del riquadro «Prima di rispondere» (correzione del proprietario):
                // velo sul blu, titolo dorato in maiuscolo, testo bianco.
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Veil).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ph_call_note).uppercase(Locale.getDefault()), color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                    Box(Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
                        if (note.isEmpty()) Text(stringResource(R.string.ph_call_note_hint), color = Soft, fontSize = 14.sp)
                        BasicTextField(
                            note, { CallManager.writeNote(item.number, it) }, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White),
                        )
                    }
                }
            }
            if (keypad && item != null) {
                Spacer(Modifier.height(12.dp))
                Text(typed, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                Keys { d -> typed += d; CallManager.tone(item.call, d) }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (item != null && item.state == Call.STATE_RINGING) {
            if (replies) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(R.string.ph_reply_later, R.string.ph_reply_meeting, R.string.ph_reply_driving).forEach { r ->
                        val text = stringResource(r)
                        Text(text, color = Color.White, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Veil)
                            .clickable(role = Role.Button) { CallManager.rejectWithMessage(item.call, text) }.padding(14.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
            } else {
                Text(stringResource(R.string.ph_reply_with_message), color = Soft, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { replies = true }.padding(12.dp))
            }
            // Seconda chiamata mentre si parla: «Rispondi» mette in attesa quella in corso, «Chiudi e rispondi» la chiude.
            if (other != null && (other.state == Call.STATE_ACTIVE || other.state == Call.STATE_HOLDING)) {
                if (other.canHold) Text(stringResource(R.string.ph_answer_hint), color = Soft, fontSize = 12.5.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp))
                Text(stringResource(R.string.ph_end_and_answer), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp).clip(RoundedCornerShape(16.dp)).background(Veil)
                        .clickable(role = Role.Button) { CallManager.endAndAnswer(item.call) }.padding(horizontal = 16.dp, vertical = 12.dp))
            }
            Row(Modifier.fillMaxWidth().padding(start = 40.dp, end = 40.dp, bottom = 36.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                RoundButton(EuriseIcons.hangup(), stringResource(R.string.ph_decline), Red) { if (other == null) onClosing(); CallManager.reject(item.call) }
                RoundButton(EuriseIcons.phone(), stringResource(R.string.ph_answer), Green) { CallManager.answer(item.call) }
            }
        } else if (item != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Control(EuriseIcons.micOff(), stringResource(R.string.ph_mute), muted, Modifier.weight(1f)) { CallManager.setMuted(!muted) }
                Control(EuriseIcons.dialpad(), stringResource(R.string.ph_keys), keypad, Modifier.weight(1f)) { keypad = !keypad }
                // Con un Bluetooth (auricolare, auto) il tasto sceglie dove va l'audio; senza, accende e spegne il vivavoce.
                val bt = audio?.let { (it.supportedRouteMask and CallAudioState.ROUTE_BLUETOOTH) != 0 } == true
                if (bt) Box(Modifier.weight(1f)) {
                    val onBt = audio?.route == CallAudioState.ROUTE_BLUETOOTH
                    Control(if (onBt) EuriseIcons.bluetooth() else EuriseIcons.volume(), stringResource(if (onBt) R.string.ph_audio_bt else if (speaker) R.string.ph_speaker else R.string.ph_audio),
                        speaker || onBt, Modifier.fillMaxWidth()) { routes = true }
                    EuriseMenu(routes, onDismissRequest = { routes = false }) {
                        val label = btName(audio) ?: stringResource(R.string.ph_audio_bt)
                        listOf(
                            CallAudioState.ROUTE_BLUETOOTH to label,
                            CallAudioState.ROUTE_SPEAKER to stringResource(R.string.ph_speaker),
                            CallAudioState.ROUTE_WIRED_OR_EARPIECE to stringResource(R.string.ph_audio_phone),
                        ).forEach { (r, t) ->
                            val on = if (r == CallAudioState.ROUTE_WIRED_OR_EARPIECE) audio?.route == CallAudioState.ROUTE_EARPIECE || audio?.route == CallAudioState.ROUTE_WIRED_HEADSET else audio?.route == r
                            androidx.compose.material3.DropdownMenuItem(text = { Text((if (on) "✓ " else "") + t) }, onClick = { routes = false; CallManager.setRoute(r) })
                        }
                    }
                } else Control(EuriseIcons.volume(), stringResource(R.string.ph_speaker), speaker, Modifier.weight(1f)) { CallManager.setSpeaker(!speaker) }
                if (item.canHold || item.state == Call.STATE_HOLDING) {
                    Control(EuriseIcons.pause(), stringResource(R.string.ph_hold), item.state == Call.STATE_HOLDING, Modifier.weight(1f)) { CallManager.toggleHold(item.call) }
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 36.dp, start = 24.dp, end = 24.dp), contentAlignment = Alignment.Center) {
                RoundButton(EuriseIcons.hangup(), stringResource(R.string.ph_hangup), Red) { onClosing(); CallManager.hangup(item.call) }
            }
        } else {
            Spacer(Modifier.height(140.dp))
        }
    }
}

/**
 * La chiamata nella bolla: chi è e da quanto si parla (o «In attesa», «Chiamata in corso…»). I tasti Muto e Chiudi li
 * mostra Android sopra la bolla al tocco, insieme a quello che la riapre a tutto schermo.
 */
@Composable
private fun BubbleView(name: String, status: String, active: Boolean, muted: Boolean) {
    Column(Modifier.fillMaxSize().background(Navy).padding(10.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(if (active) Green else Gold))
            Spacer(Modifier.width(6.dp))
            Text(status, color = Soft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (muted) {
                Spacer(Modifier.width(6.dp))
                Icon(EuriseIcons.micOff(), null, tint = Gold, modifier = Modifier.size(13.dp))
            }
        }
        Text(name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}


private fun duration(seconds: Long): String {
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/** Un'icona discreta in cima alla schermata della chiamata: niente fondo, solo il simbolo (spazio di tocco pieno). */
@Composable
private fun TopIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = Soft, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit) {
    Text(label, color = Navy, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp))
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(color).clickable(role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Text(label, color = Soft, fontSize = 13.sp)
    }
}

@Composable
private fun Control(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(74.dp).clip(RoundedCornerShape(22.dp)).background(if (on) Color.White else Veil).clickable(role = Role.Switch, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (on) Navy else Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = if (on) Navy else Color.White, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold)
    }
}

/** Tastiera dei toni (durante la chiamata). */
@Composable
internal fun Keys(onKey: (Char) -> Unit) {
    val rows = listOf("123", "456", "789", "*0#")
    Column(Modifier.width(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { d ->
                    Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(18.dp)).background(Veil).clickable(role = Role.Button) { onKey(d) }, contentAlignment = Alignment.Center) {
                        Text(d.toString(), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Il nome del Bluetooth in uso (auricolare, auto), da Android 9; null se non si sa. */
@android.annotation.SuppressLint("MissingPermission")
private fun btName(audio: CallAudioState?): String? = if (Build.VERSION.SDK_INT >= 28)
    runCatching { audio?.activeBluetoothDevice?.name }.getOrNull()?.takeIf { it.isNotBlank() } else null

/**
 * Due SIM e nessuna scelta per le chiamate: Android chiede all'app di farla scegliere ([Call.STATE_SELECT_PHONE_ACCOUNT]).
 * Prima la chiamata restava ferma su «Chiamata…» senza partire.
 */
@Composable
private fun SimChoice(item: CallManager.Item, onPick: (android.telecom.PhoneAccountHandle) -> Unit) {
    val context = LocalContext.current
    val telecom = remember { context.getSystemService(android.telecom.TelecomManager::class.java) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Veil).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.ph_pick_sim).uppercase(Locale.getDefault()), color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
        item.accounts.forEachIndexed { i, h ->
            val account = remember(h) { runCatching { telecom.getPhoneAccount(h) }.getOrNull() }
            val label = account?.label?.toString()?.takeIf { it.isNotBlank() } ?: stringResource(R.string.ph_sim_n, i + 1)
            val sub = account?.address?.schemeSpecificPart?.takeIf { it.isNotBlank() }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f))
                    .clickable(role = Role.Button) { onPick(h) }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    if (sub != null) Text(Contacts.format(sub), color = Soft, fontSize = 12.5.sp)
                }
                Icon(EuriseIcons.phone(), null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        if (item.accounts.isEmpty()) Text(stringResource(R.string.ph_pick_sim_none), color = Soft, fontSize = 13.sp)
    }
}

