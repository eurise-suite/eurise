package eu.eurise.feature.launcher.home

import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import eu.eurise.core.designsystem.component.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import eu.eurise.core.data.calendar.CalendarEvent
import eu.eurise.core.data.model.Note
import eu.eurise.core.data.model.Task
import eu.eurise.core.data.model.TaskList
import eu.eurise.core.suite.ClockContract
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.feature.launcher.apps.openAlfredBriefing
import eu.eurise.feature.launcher.R
import eu.eurise.feature.launcher.notifications.MessageItem
import eu.eurise.feature.launcher.notifications.NotificationStore
import eu.eurise.core.data.route.Travel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val DayTimeFormat = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.ITALIAN)

/** Per quanto un codice di accesso resta nella bolla (e negli appunti dopo averlo copiato). */
private const val CodeLifeMinutes = 10L

/**
 * Le azioni delle bolle nuove, fornite dalla Scrivania. Ogni bolla fa il suo lavoro lì dentro; l'app si apre solo
 * con le azioni "Apri".
 */
class BubbleActions(
    val setDone: (Task) -> Unit,
    val postpone: (Task) -> Unit,
    val quickTask: (String) -> Unit,
    val openTasks: () -> Unit,
    val openMedicines: () -> Unit,
    val openDay: (LocalDate) -> Unit,
    val navigate: (String) -> Unit,
    val meetingNote: (CalendarEvent) -> Unit,
    val openLink: (String) -> Unit,
    val setReadCodes: (Boolean) -> Unit,
    val openClock: () -> Unit,
    val capture: (String) -> Unit,
    val openNote: (Note) -> Unit,
    val openNotes: () -> Unit,
    val newNote: () -> Unit,
    val grantNotifications: () -> Unit,
    /** Nota vocale nuova nelle Note (tavola NoteVocaleEntra), dal microfono della bolla Promemoria. */
    val newVoiceNote: () -> Unit = {},
    /** Aggiunge un'attività per oggi, letta come nell'aggiunta rapida ("Richiamare Luca"). */
    val addTask: (String) -> Unit = quickTask,
    /** Richiama chi ha telefonato. */
    val callBack: (MessageItem) -> Unit = {},
    /** Mette un appuntamento nel cestino unico. */
    val deleteEvent: (CalendarEvent) -> Unit = {},
    /** Sposta un appuntamento a un nuovo inizio, con la stessa durata. */
    val moveEvent: (CalendarEvent, LocalDateTime) -> Unit = { _, _ -> },
    /** Apre Eurise Meteo (dalla frase sotto il primo impegno). */
    val openWeather: () -> Unit = {},
    /** I modi di raggiungere una persona per nome (Rubrica): le icone dirette di «Ti hanno cercato». */
    val contactActions: suspend (String) -> List<eu.eurise.feature.launcher.contacts.ContactAction> = { emptyList() },
    /** Chiama, scrive un SMS, apre la chat o l'email scelta. */
    val startAction: (eu.eurise.feature.launcher.contacts.ContactAction) -> Unit = {},
    /** Le app di «Ti hanno cercato» (WhatsApp, Telegram, Telefono, Email, SMS, Messaggi), lette fuori dal thread principale. */
    val commsApps: suspend () -> List<eu.eurise.feature.launcher.contacts.ContactAction> = { emptyList() },
)

// ---------------------------------------------------------------- pezzi comuni

/** Pulsantino di un'azione in bolla: pieno per quella principale, tenue per le altre. */
@Composable
internal fun ActionChip(label: String, filled: Boolean = false, color: Color = MaterialTheme.colorScheme.primary, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = if (filled) MaterialTheme.colorScheme.onPrimary else color,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (filled) color else color.copy(alpha = 0.13f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    )
}

/** Riga di una bolla: simbolo, testo principale e secondario, e a destra le azioni. */
@Composable
private fun BubbleRow(
    icon: ImageVector,
    main: String,
    sub: String?,
    tint: Color = MaterialTheme.colorScheme.primary,
    subColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    // Nelle bolle strette i comandi scendono sotto al testo, che così resta leggibile.
    val stacked = LocalBubbleWidth.current < 240.dp
    Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) leading() else Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(main, fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = if (stacked) 2 else 1, overflow = TextOverflow.Ellipsis)
                if (!sub.isNullOrBlank()) {
                    Text(sub, fontSize = 11.5.sp, lineHeight = 14.sp, color = subColor, maxLines = if (stacked) 2 else 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (trailing != null && !stacked) {
                Spacer(Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { trailing() }
            }
        }
        if (trailing != null && stacked) {
            Row(Modifier.padding(start = 25.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { trailing() }
        }
    }
}

@Composable
private fun RowDivider() = PillDivider()

/** Elenco di righe con la linea lieve tra l'una e l'altra; oltre [rows] righe scorre con la barra a destra. */
@Composable
private fun <T> RowList(items: List<T>, rows: Int, key: (T) -> Any, independent: Boolean = false, row: @Composable (T) -> Unit) {
    val body: @Composable () -> Unit = {
        items.forEachIndexed { i, item ->
            if (i > 0) RowDivider()
            androidx.compose.runtime.key(key(item)) { row(item) }
        }
    }
    if (items.size > rows) ScrollWithBar(RowHeight * rows, independent) { body() } else Column { body() }
}

@Composable
private fun EmptyLine(text: String) {
    Text(text, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp))
}

/** Campo di scrittura dentro una bolla, con il pulsante di invio (e, se c'è, uno accanto). */
@Composable
private fun BubbleField(
    hint: String,
    onSend: (String) -> Unit,
    text: String,
    onText: (String) -> Unit,
    extra: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    fun send() {
        if (text.isNotBlank()) { onSend(text.trim()); onText("") }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(scheme.surface.copy(alpha = 0.7f))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            if (text.isEmpty()) Text(hint, fontSize = 13.sp, color = scheme.onSurfaceVariant)
            BasicTextField(
                value = text, onValueChange = onText,
                textStyle = TextStyle(fontSize = 13.sp, color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { send() }),
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.width(6.dp))
        if (text.isBlank() && extra != null) {
            extra()
        } else {
            SmallRound(EuriseIcons.send(2f), stringResource(R.string.bubble_add)) { send() }
        }
    }
}

// ---------------------------------------------------------------- Da fare oggi

/**
 * Da fare oggi: le attività di oggi e quelle scadute (non i farmaci, che hanno la loro bolla). Il cerchio spunta,
 * "Domani" rimanda, il + apre un campo che legge l'attività "come si parla".
 */
@Composable
fun TodayTasksPill(
    tasks: List<Task>,
    today: LocalDate,
    compact: Boolean,
    travels: Map<String, Travel>,
    hazeState: HazeState,
    actions: BubbleActions,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val list = tasks.filter { it.listId != TaskList.MEDICINES && it.parentId == null }
    var adding by rememberSaveable { mutableStateOf(false) }
    Pill(
        hazeState, modifier, title = stringResource(R.string.bubble_today_title, list.size),
        trailing = { SmallRound(EuriseIcons.plus(2f), stringResource(R.string.bubble_add)) { adding = !adding }; Spacer(Modifier.width(2.dp)) },
    ) {
        TaskSection(list, today, if (compact) 2 else 3, travels, adding, { adding = true }, actions, independent = false)
    }
}

/**
 * Le cose da fare, con gli stessi comandi ovunque compaiano. Un #luogo nel testo diventa la meta del navigatore e
 * sotto al titolo si legge quanto ci vuole.
 */
@Composable
private fun TaskSection(
    list: List<Task>,
    today: LocalDate,
    rows: Int,
    travels: Map<String, Travel>,
    adding: Boolean,
    onAdd: () -> Unit,
    actions: BubbleActions,
    independent: Boolean,
) {
    var text by rememberSaveable { mutableStateOf("") }
    if (adding) BubbleField(stringResource(R.string.bubble_today_hint), actions.quickTask, text, { text = it })
    if (list.isEmpty()) {
        if (!adding) BubbleRow(EuriseIcons.task(), stringResource(R.string.bubble_today_empty), null, onClick = onAdd)
        return
    }
    RowList(list, rows, { it.id }, independent) { t ->
        val overdue = t.due?.isBefore(today) == true
        val place = BubbleText.taskPlace(t.title) ?: BubbleText.taskPlace(t.notes)
        val minutes = place?.let { travels[it]?.minutes }
        val sub = buildList {
            if (overdue) add(stringResource(R.string.bubble_overdue))
            t.time?.let { add(stringResource(R.string.bubble_by, it.format(TimeFormat))) }
            if (t.listId == TaskList.DATES) add(stringResource(R.string.bubble_dates))
            if (minutes != null) {
                add(stringResource(R.string.welcome_route_minutes, minutes))
                t.time?.let { add(stringResource(R.string.welcome_leave_at, it.minusMinutes((minutes + 5).toLong()).format(TimeFormat))) }
            }
        }.joinToString(" · ")
        val scheme = MaterialTheme.colorScheme
        val title = BubbleText.withoutPlace(t.title).ifBlank { t.title }
        SwipeRow(
            Swipe(stringResource(R.string.bubble_done), EuriseIcons.check(2.4f), scheme.primary) { actions.setDone(t) },
            listOf(
                Swipe(stringResource(R.string.bubble_tomorrow), EuriseIcons.repeat(2f), scheme.primary) { actions.postpone(t) },
                Swipe(stringResource(R.string.bubble_open), EuriseIcons.task(2f), scheme.onSurfaceVariant) { actions.openTasks() },
            ),
        ) {
            BubbleRow(
                EuriseIcons.task(), title, sub,
                subColor = if (overdue) scheme.error else scheme.onSurfaceVariant,
                onClick = actions.openTasks,
                leading = { TaskCheck(title) { actions.setDone(t) } },
                trailing = {
                    if (place != null) SmallRound(EuriseIcons.map(2f), stringResource(R.string.bubble_navigate)) { actions.navigate(place) }
                    ActionChip(stringResource(R.string.bubble_tomorrow)) { actions.postpone(t) }
                },
            )
        }
    }
}

/** Cerchio da spuntare, con 36 dp toccabili. */
@Composable
private fun TaskCheck(title: String, onDone: () -> Unit) {
    val label = stringResource(R.string.bubble_mark_done, title)
    Box(
        Modifier.size(28.dp).clip(CircleShape).clickable(role = Role.Checkbox, onClick = onDone).semantics { contentDescription = label },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.size(17.dp).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape))
    }
}

// ---------------------------------------------------------------- Prossimo impegno

/** Il prossimo appuntamento con orario (o, se non ce ne sono, il primo di tutto il giorno). */
fun nextEvent(events: List<CalendarEvent>, now: LocalDateTime): CalendarEvent? =
    events.firstOrNull { !it.allDay && it.end.isAfter(now) } ?: events.firstOrNull { it.allDay && it.occursOn(now.toLocalDate()) }

/** Chi contattare per un appuntamento: dal testo dell'evento o, se è "con Anna", dalla rubrica. */
private data class EventContact(val phone: String?, val email: String?)

@Composable
private fun rememberEventContact(e: CalendarEvent): EventContact {
    val context = LocalContext.current
    val written = remember(e.eventId, e.beginMillis) {
        val text = e.title + " " + e.description
        EventContact(BubbleText.phoneIn(text), BubbleText.emailIn(text))
    }
    val contact by produceState(written, e.eventId, e.beginMillis) {
        val person = BubbleText.personIn(e.title)
        if ((written.phone == null || written.email == null) && person != null &&
            context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            value = withContext(Dispatchers.IO) { runCatching { lookUp(context, person, written) }.getOrDefault(written) }
        }
    }
    return contact
}

private fun lookUp(context: android.content.Context, person: String, known: EventContact): EventContact {
    fun first(base: Uri, column: String): String? = context.contentResolver
        .query(Uri.withAppendedPath(base, Uri.encode(person)), arrayOf(column), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
    return EventContact(
        known.phone ?: first(android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI, android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
        known.email ?: first(android.provider.ContactsContract.CommonDataKinds.Email.CONTENT_FILTER_URI, android.provider.ContactsContract.CommonDataKinds.Email.ADDRESS),
    )
}

/** Un'icona di azione su un appuntamento, abbastanza grande da toccarla con sicurezza. */
@Composable
private fun EventAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        // Stessa misura dei pulsantini accanto ai titoli ("Ti hanno cercato").
        Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp)) }
}

/**
 * Un appuntamento con tutto ciò che serve: ora, luogo, quanto ci vuole e quando partire, poi le azioni. Telefono,
 * SMS, WhatsApp ed email compaiono solo se Eurise trova come contattare la persona.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventEntry(e: CalendarEvent, travels: Map<String, Travel>, actions: BubbleActions, withMeteo: Boolean = false) {
    val context = LocalContext.current
    val contact = rememberEventContact(e)
    val time = if (e.allDay) stringResource(R.string.today_all_day) else e.start.format(TimeFormat)
    val minutes = travels[e.location]?.minutes?.takeIf { e.location.isNotBlank() && !e.allDay }
    val open = { intent: Intent -> runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }; Unit }
    val sms = { body: String? ->
        val send = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + contact.phone.orEmpty()))
        open(if (body != null) send.putExtra("sms_body", body) else send)
    }
    val whatsapp = remember(context) { context.packageManager.getLaunchIntentForPackage("com.whatsapp") != null }
    val whatsappBusiness = remember(context) { context.packageManager.getLaunchIntentForPackage("com.whatsapp.w4b") != null }
    val lateText = stringResource(R.string.bubble_late_sms, e.title)
    val confirmText = stringResource(R.string.bubble_confirm_sms, e.title, time)
    var moving by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // Il nome e le azioni stanno nella stessa fila: le azioni scendono sotto solo se il nome non lascia spazio.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "$time  ${e.title}", fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterVertically).clickable { actions.openDay(e.start.toLocalDate()) },
            )
            if (!e.allDay) EventAction(EuriseIcons.clock(2f), stringResource(R.string.bubble_late)) { sms(lateText) }
            EventAction(EuriseIcons.check(2.4f), stringResource(R.string.bubble_confirm)) { sms(confirmText) }
            EventAction(EuriseIcons.note(2f), stringResource(R.string.bubble_meeting_note)) { actions.meetingNote(e) }
            contact.phone?.let { phone ->
                EventAction(EuriseIcons.phone(2f), stringResource(R.string.bubble_call)) { open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
                EventAction(EuriseIcons.message(2f), stringResource(R.string.bubble_sms)) { sms(null) }
                if (whatsapp) EventAction(EuriseIcons.chat(2f), stringResource(R.string.bubble_whatsapp)) {
                    open(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + BubbleText.whatsappNumber(phone))).setPackage("com.whatsapp"))
                }
                if (whatsappBusiness) EventAction(EuriseIcons.chat(2f), stringResource(R.string.bubble_whatsapp_business)) {
                    open(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + BubbleText.whatsappNumber(phone))).setPackage("com.whatsapp.w4b"))
                }
            }
            contact.email?.let { mail ->
                EventAction(EuriseIcons.mail(2f), stringResource(R.string.bubble_email)) { open(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$mail"))) }
            }
            BubbleText.meetingLink(e.location + " " + e.description)?.let { link ->
                EventAction(EuriseIcons.link(2f), stringResource(R.string.bubble_join)) { actions.openLink(link) }
            }
            EventAction(EuriseIcons.map(2f), stringResource(R.string.bubble_navigate)) {
                if (e.location.isNotBlank()) actions.navigate(e.location) else open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))
            }
            // Sposta ed elimina solo dove si può scrivere; gli eventi ripetuti si cambiano dal Calendario.
            if (e.writable && !e.recurring) {
                EventAction(EuriseIcons.calendar(2f), stringResource(R.string.bubble_move)) { moving = true }
                EventAction(EuriseIcons.trash(2f), stringResource(R.string.bubble_delete_event)) { actions.deleteEvent(e) }
            }
        }
        if (moving) MoveEventDialog(e, onDismiss = { moving = false }) { start -> moving = false; actions.moveEvent(e, start) }
        Column(Modifier.fillMaxWidth().clickable { actions.openDay(e.start.toLocalDate()) }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (e.location.isNotBlank()) Text(e.location, fontSize = 11.5.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (minutes != null) {
                Text(
                    stringResource(R.string.welcome_route_minutes, minutes) + " · " +
                        stringResource(R.string.welcome_leave_at, e.start.minusMinutes((minutes + 5).toLong()).format(TimeFormat)),
                    fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 2,
                )
            }
        }
        if (withMeteo) MeteoLineBox(e, minutes, actions)
    }
}

/** Dati del meteo per la frase nella bolla degli impegni (forniti dalla Scrivania; nulli se il meteo è spento). */
val LocalMeteo = androidx.compose.runtime.compositionLocalOf<eu.eurise.core.data.weather.MeteoState?> { null }

/**
 * La frase su tempo e strada sotto il primo impegno (tavola BolImpegni): tranquilla in verde, pioggia in azzurro,
 * allerta in arancio con il pulsante per vederla. Nasce sul telefono da Calendario e Meteo.
 */
@Composable
private fun MeteoLineBox(e: CalendarEvent, minutes: Int?, actions: BubbleActions) {
    val meteo = LocalMeteo.current ?: return
    val now = LocalDateTime.now()
    if (e.allDay || e.start.isBefore(now) || e.start.isAfter(now.plusHours(36))) return
    val line = remember(meteo, e.eventId, e.beginMillis, minutes) {
        eu.eurise.core.data.weather.MeteoText.forEvent(e.start, minutes, meteo.forecast, meteo.alerts, now)
    } ?: return
    val (bg, fg) = when (line.tone) {
        eu.eurise.core.data.weather.MeteoLine.Tone.Alert -> androidx.compose.ui.graphics.Color(0xFFFBE6D6) to androidx.compose.ui.graphics.Color(0xFF6E2E05)
        eu.eurise.core.data.weather.MeteoLine.Tone.Watch -> androidx.compose.ui.graphics.Color(0xFFDDE7F3) to androidx.compose.ui.graphics.Color(0xFF233F66)
        eu.eurise.core.data.weather.MeteoLine.Tone.Calm -> androidx.compose.ui.graphics.Color(0xFFEAF1EC) to androidx.compose.ui.graphics.Color(0xFF2B4A37)
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(14.dp)).background(bg)
            .clickable { actions.openWeather() }.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            when (line.tone) {
                eu.eurise.core.data.weather.MeteoLine.Tone.Calm -> EuriseIcons.sun(2.2f)
                eu.eurise.core.data.weather.MeteoLine.Tone.Watch -> EuriseIcons.rain(2.2f)
                eu.eurise.core.data.weather.MeteoLine.Tone.Alert -> EuriseIcons.storm(2.2f)
            },
            null, tint = fg, modifier = Modifier.size(16.dp).padding(top = 1.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(line.text, fontSize = 12.5.sp, lineHeight = 17.sp, color = fg)
    }
}

/** Sposta un appuntamento: prima il giorno, poi l'ora (per quelli di tutto il giorno basta il giorno). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MoveEventDialog(e: CalendarEvent, onDismiss: () -> Unit, onMove: (LocalDateTime) -> Unit) {
    var day by remember { mutableStateOf<LocalDate?>(null) }
    val picked = day
    if (picked == null) {
        val state = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = e.start.toLocalDate().atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val d = state.selectedDateMillis?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate() }
                    when {
                        d == null -> onDismiss()
                        e.allDay -> onMove(d.atStartOfDay())
                        else -> day = d
                    }
                }) { Text(stringResource(if (e.allDay) R.string.bubble_move_ok else R.string.bubble_move_next)) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(R.string.bubble_move_cancel)) } },
        ) { androidx.compose.material3.DatePicker(state) }
    } else {
        val time = androidx.compose.material3.rememberTimePickerState(e.start.hour, e.start.minute, is24Hour = true)
        eu.eurise.core.designsystem.component.AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { onMove(picked.atTime(time.hour, time.minute)) }) {
                    Text(stringResource(R.string.bubble_move_ok))
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(R.string.bubble_move_cancel)) } },
            text = { androidx.compose.material3.TimePicker(time) },
        )
    }
}

/** Gli appuntamenti uno sotto l'altro, in un'area che scorre per conto suo con la barra a destra. */
@Composable
private fun EventList(events: List<CalendarEvent>, travels: Map<String, Travel>, actions: BubbleActions, independent: Boolean) {
    val height = if (LocalBubbleWidth.current < 240.dp) 190.dp else 132.dp
    // La frase del meteo va sotto il primo impegno con un orario ancora da venire.
    val meteoFor = events.firstOrNull { !it.allDay && it.start.isAfter(LocalDateTime.now()) }
    val body: @Composable () -> Unit = {
        events.forEachIndexed { i, e ->
            if (i > 0) RowDivider()
            androidx.compose.runtime.key(e.eventId, e.beginMillis) { EventEntry(e, travels, actions, withMeteo = e === meteoFor) }
        }
    }
    if (events.size > 1) ScrollWithBar(height, independent) { body() } else Column { body() }
}

/** Il tempo che manca al primo impegno, accanto al titolo della bolla. */
@Composable
private fun untilLabel(e: CalendarEvent?, now: LocalDateTime): String? {
    if (e == null || e.allDay) return null
    val minutes = Duration.between(now, e.start).toMinutes()
    return when {
        minutes <= 0 -> stringResource(R.string.bubble_now)
        minutes < 60 -> stringResource(R.string.welcome_in_min, minutes)
        e.start.toLocalDate() == now.toLocalDate() -> stringResource(R.string.welcome_at, e.start.format(TimeFormat))
        else -> e.start.format(DayTimeFormat)
    }
}

/** I prossimi impegni: tutti quelli di oggi ancora da venire, uno sotto l'altro; se oggi non c'è nulla, il prossimo. */
@Composable
fun NextEventPill(
    events: List<CalendarEvent>,
    calendarConnected: Boolean,
    travels: Map<String, Travel>,
    now: LocalDateTime,
    hazeState: HazeState,
    actions: BubbleActions,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val today = events.filter { it.occursOn(now.toLocalDate()) && (it.allDay || it.end.isAfter(now)) }.sortedBy { it.allDay.not() }
    val list = today.ifEmpty { listOfNotNull(nextEvent(events, now)) }
    val first = list.firstOrNull { !it.allDay }
    Pill(hazeState, modifier, title = stringResource(R.string.bubble_next_title), trailing = {
        untilLabel(first, now)?.let { Text(it, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
    }) {
        when {
            !calendarConnected -> BubbleRow(EuriseIcons.calendar(), stringResource(R.string.today_connect_calendar), null, onClick = onConnect)
            list.isEmpty() -> EmptyLine(stringResource(R.string.bubble_next_empty))
            else -> EventList(list, travels, actions, independent = false)
        }
    }
}

/**
 * I tuoi impegni: gli appuntamenti di oggi, con tutte le azioni, e sotto una linea le cose da fare. Le due parti
 * scorrono indipendenti l'una dall'altra. Se oggi ci sono farmaci da prendere o compleanni e ricorrenze, compaiono
 * in fondo, dopo un'altra linea leggera, in una parte a sé.
 */
@Composable
fun AgendaPill(
    now: LocalDateTime,
    events: List<CalendarEvent>,
    calendarConnected: Boolean,
    tasks: List<Task>,
    today: LocalDate,
    compact: Boolean,
    travels: Map<String, Travel>,
    hazeState: HazeState,
    actions: BubbleActions,
    onConnectCalendar: () -> Unit,
    onCalendar: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    dates: List<eu.eurise.core.data.dates.ImportantDate> = emptyList(),
) {
    val upcoming = events.filter { it.allDay || it.end.isAfter(now) }
    val doses = tasks.filter { it.listId == TaskList.MEDICINES && it.parentId == null }.sortedWith(compareBy({ it.due }, { it.time }))
    val todayDates = dates.filter { it.occursOn(today) }
    val list = tasks.filter { it.listId != TaskList.MEDICINES && it.parentId == null }
    var adding by rememberSaveable { mutableStateOf(false) }
    Pill(hazeState, modifier, title = stringResource(R.string.welcome_events), trailing = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            untilLabel(upcoming.firstOrNull { !it.allDay && it.start.isAfter(now) }, now)?.let {
                Text(it, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
            }
            AlfredPointButton()
        }
    }) {
        // Bolle che si adattano: in una giornata vuota, una riga sola (tavola ScrBolleAdattaPoco).
        if (LocalBubbleGrows.current && calendarConnected && !adding && upcoming.isEmpty() && list.isEmpty() && doses.isEmpty() && todayDates.isEmpty()) {
            BubbleRow(
                EuriseIcons.calendar(), stringResource(R.string.bubble_agenda_nothing), null, onClick = onCalendar,
                trailing = { SmallRound(EuriseIcons.plus(2f), stringResource(R.string.bubble_add)) { adding = true } },
            )
            return@Pill
        }
        when {
            !calendarConnected -> BubbleRow(EuriseIcons.calendar(), stringResource(R.string.today_connect_calendar), null, onClick = onConnectCalendar)
            upcoming.isEmpty() -> BubbleRow(EuriseIcons.calendar(), stringResource(R.string.today_free), null, onClick = onCalendar)
            else -> EventList(upcoming, travels, actions, independent = true)
        }
        RowDivider()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Label(stringResource(R.string.welcome_tasks, list.size)) }
            SmallRound(EuriseIcons.plus(2f), stringResource(R.string.bubble_add)) { adding = !adding }
            Spacer(Modifier.width(2.dp))
        }
        TaskSection(list, today, if (compact) 2 else 3, travels, adding, { adding = true }, actions, independent = true)
        if (doses.isNotEmpty() || todayDates.isNotEmpty()) {
            RowDivider()
            RemindersSection(doses, todayDates, today, compact, actions)
        }
    }
}

/** «Il punto» col papillon di Alfred (tavola AlfGiornata): apre il punto della giornata, letto dalla sua voce. */
@Composable
private fun AlfredPointButton() {
    val context = LocalContext.current
    val label = stringResource(R.string.bubble_alfred_point)
    Row(
        Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF1F2A44))
            .clickable(role = Role.Button, onClickLabel = label) { context.openAlfredBriefing() }
            .padding(start = 3.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape)
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF3E5C8A), Color(0xFF8A3A5C)))),
            contentAlignment = Alignment.Center,
        ) { Icon(EuriseIcons.bowtie(), null, tint = Color.White, modifier = Modifier.size(15.dp)) }
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

/** Farmaci da prendere e ricorrenze di oggi, in fondo a «I tuoi impegni»: una riga ciascuno, i farmaci prima. */
@Composable
private fun RemindersSection(
    doses: List<Task>,
    dates: List<eu.eurise.core.data.dates.ImportantDate>,
    today: LocalDate,
    compact: Boolean,
    actions: BubbleActions,
) {
    val rows: List<Any> = doses + dates
    RowList(rows, if (compact) 2 else 3, { (it as? Task)?.let { t -> "m${t.id}" } ?: "d${(it as eu.eurise.core.data.dates.ImportantDate).id}" }) { r ->
        if (r is Task) {
            val late = r.due?.isBefore(today) == true
            SwipeRow(
                Swipe(stringResource(R.string.bubble_meds_taken), EuriseIcons.check(2.4f), MaterialTheme.colorScheme.primary) { actions.setDone(r) },
                listOf(Swipe(stringResource(R.string.bubble_open), EuriseIcons.medical(2f), MaterialTheme.colorScheme.onSurfaceVariant) { actions.openMedicines() }),
            ) {
                BubbleRow(
                    EuriseIcons.medical(), r.title,
                    when {
                        late -> stringResource(R.string.bubble_meds_missed)
                        r.time != null -> stringResource(R.string.bubble_meds_at, r.time!!.format(TimeFormat))
                        else -> stringResource(R.string.bubble_meds_today)
                    },
                    tint = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    subColor = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = actions.openMedicines,
                    trailing = { ActionChip(stringResource(R.string.bubble_meds_taken), filled = true) { actions.setDone(r) } },
                )
            }
        } else {
            val d = r as eu.eurise.core.data.dates.ImportantDate
            val years = d.yearsOn(today)
            val title = stringResource(if (d.kind == eu.eurise.core.data.dates.ImportantDate.Kind.Birthday) R.string.bubble_birthday_of else R.string.bubble_anniversary_of, d.name)
            BubbleRow(
                EuriseIcons.gift(), title,
                if (years != null) stringResource(R.string.bubble_date_years, years) else stringResource(R.string.bubble_meds_today),
            )
        }
    }
}

// ---------------------------------------------------------------- Codici e consegne

/** Un codice di accesso trovato in una notifica. */
private data class FoundCode(val code: String, val item: MessageItem)

/**
 * Codici e consegne: il codice arrivato per SMS o da un'app si copia con un tocco e sparisce dopo dieci minuti;
 * i pacchi in arrivo si seguono senza cercare l'app. Legge i testi delle notifiche, quindi si accende solo
 * dall'utente, dopo una spiegazione; spegnerla non chiede nulla.
 */
@Composable
fun CodesPill(
    notifications: List<MessageItem>,
    notificationsOn: Boolean,
    enabled: Boolean,
    now: LocalDateTime,
    compact: Boolean,
    hazeState: HazeState,
    actions: BubbleActions,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val context = LocalContext.current
    var explain by remember { mutableStateOf(false) }
    Pill(hazeState, modifier, title = stringResource(R.string.bubble_codes_title), trailing = {
        if (enabled && notificationsOn) {
            Text(
                stringResource(R.string.bubble_turn_off), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { actions.setReadCodes(false) }.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }) {
        when {
            !notificationsOn -> BubbleRow(EuriseIcons.key(), stringResource(R.string.setup_notifications), stringResource(R.string.grant), onClick = actions.grantNotifications)
            !enabled -> BubbleRow(
                EuriseIcons.key(), stringResource(R.string.bubble_codes_off), stringResource(R.string.bubble_codes_off_sub),
                trailing = { ActionChip(stringResource(R.string.bubble_turn_on), filled = true) { explain = true } },
            )
            else -> {
                val nowMillis = now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val codes = notifications
                    .filter { nowMillis - it.postedAt < CodeLifeMinutes * 60_000 }
                    .mapNotNull { m -> BubbleText.findCode(m.title + " " + m.text)?.let { FoundCode(it, m) } }
                    .distinctBy { it.code }
                val deliveries = notifications.filter { m ->
                    codes.none { it.item.key == m.key } && BubbleText.isDelivery(m.packageName, m.title + " " + m.text)
                }
                val rows: List<Any> = codes + deliveries
                if (rows.isEmpty()) EmptyLine(stringResource(R.string.bubble_codes_empty))
                else RowList(rows, if (compact) 2 else 3, { (it as? FoundCode)?.item?.key?.let { k -> "c$k" } ?: (it as MessageItem).key }) { r ->
                    if (r is FoundCode) {
                        val ago = ((nowMillis - r.item.postedAt) / 60_000).coerceAtLeast(0)
                        val left = (CodeLifeMinutes - ago).coerceAtLeast(1)
                        val copied = stringResource(R.string.bubble_code_copied)
                        val copy = { copySecret(context, r.code); Toast.makeText(context, copied, Toast.LENGTH_SHORT).show() }
                        SwipeRow(
                            Swipe(stringResource(R.string.bubble_copy), EuriseIcons.key(2f), MaterialTheme.colorScheme.primary) { copy() },
                            listOf(Swipe(stringResource(R.string.comms_hide), EuriseIcons.mask(1.8f), MaterialTheme.colorScheme.onSurfaceVariant) { NotificationStore.hide(r.item) }),
                        ) {
                            BubbleRow(
                                EuriseIcons.key(), "${r.code.chunked(3).joinToString(" ")} · ${r.item.appLabel}",
                                stringResource(R.string.bubble_code_sub, ago, left),
                                trailing = { ActionChip(stringResource(R.string.bubble_copy), filled = true) { copy() } },
                            )
                        }
                    } else {
                        val m = r as MessageItem
                        SwipeRow(
                            Swipe(stringResource(R.string.bubble_track), EuriseIcons.parcel(2f), MaterialTheme.colorScheme.primary) { m.contentIntent?.sendSafely() },
                            listOf(Swipe(stringResource(R.string.comms_hide), EuriseIcons.mask(1.8f), MaterialTheme.colorScheme.onSurfaceVariant) { NotificationStore.hide(m) }),
                        ) {
                            BubbleRow(
                                EuriseIcons.parcel(), m.title, m.text.ifBlank { m.appLabel },
                                trailing = { ActionChip(stringResource(R.string.bubble_track)) { m.contentIntent?.sendSafely() } },
                            )
                        }
                    }
                }
            }
        }
    }
    if (explain) {
        PrivacyExplain(
            title = stringResource(R.string.bubble_codes_privacy_title),
            lines = listOf(
                stringResource(R.string.bubble_codes_privacy_read),
                stringResource(R.string.bubble_codes_privacy_where),
                stringResource(R.string.bubble_codes_privacy_who),
                stringResource(R.string.bubble_codes_privacy_back),
            ),
            onConfirm = { explain = false; actions.setReadCodes(true) },
            onDismiss = { explain = false },
        )
    }
}

/** Spiegazione breve prima di accendere una funzione che cambia la privacy: cosa, dove, chi, come tornare indietro. */
@Composable
internal fun PrivacyExplain(title: String, lines: List<String>, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(EuriseIcons.shield(2f), null) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lines.forEach { Text(it, fontSize = 14.sp, lineHeight = 19.sp) }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.bubble_turn_on), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/**
 * Copia [code] negli appunti segnandolo come riservato (la tastiera non lo mostra in anteprima) e lo toglie dopo
 * dieci minuti, se nel frattempo non è stato copiato altro.
 */
private fun copySecret(context: Context, code: String) {
    val cm = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText("code", code)
    if (Build.VERSION.SDK_INT >= 24) {
        clip.description.extras = android.os.PersistableBundle().apply {
            putBoolean(if (Build.VERSION.SDK_INT >= 33) ClipDescription.EXTRA_IS_SENSITIVE else "android.content.extra.IS_SENSITIVE", true)
        }
    }
    cm.setPrimaryClip(clip)
    Handler(Looper.getMainLooper()).postDelayed({
        runCatching {
            val now = cm.primaryClip?.getItemAt(0)?.text?.toString()
            if (now == code && Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip()
        }
    }, CodeLifeMinutes * 60_000)
}

private fun PendingIntent.sendSafely() {
    runCatching {
        if (Build.VERSION.SDK_INT >= 34) {
            send(null, 0, null, null, null, null, android.app.ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle())
        } else {
            send()
        }
    }
}

// ---------------------------------------------------------------- Farmaci

/** Farmaci: le dosi di oggi e quelle non segnate di ieri; "Presa" le spunta e spegne il promemoria. */
@Composable
fun MedsPill(
    tasks: List<Task>,
    today: LocalDate,
    compact: Boolean,
    hazeState: HazeState,
    actions: BubbleActions,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val doses = tasks.filter { it.listId == TaskList.MEDICINES }.sortedWith(compareBy({ it.due }, { it.time }))
    Pill(hazeState, modifier, title = stringResource(R.string.bubble_meds_title), trailing = {
        SmallRound(EuriseIcons.medical(2f), stringResource(R.string.bubble_meds_open), actions.openMedicines)
        Spacer(Modifier.width(2.dp))
    }) {
        if (doses.isEmpty()) EmptyLine(stringResource(R.string.bubble_meds_empty))
        else RowList(doses, if (compact) 2 else 3, { it.id }) { t ->
            val late = t.due?.isBefore(today) == true
            SwipeRow(
                Swipe(stringResource(R.string.bubble_meds_taken), EuriseIcons.check(2.4f), MaterialTheme.colorScheme.primary) { actions.setDone(t) },
                listOf(Swipe(stringResource(R.string.bubble_open), EuriseIcons.medical(2f), MaterialTheme.colorScheme.onSurfaceVariant) { actions.openMedicines() }),
            ) {
            BubbleRow(
                EuriseIcons.medical(), t.title,
                when {
                    late -> stringResource(R.string.bubble_meds_missed)
                    t.time != null -> stringResource(R.string.bubble_meds_at, t.time!!.format(TimeFormat))
                    else -> t.notes.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() } ?: stringResource(R.string.bubble_meds_today)
                },
                tint = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                subColor = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = actions.openMedicines,
                trailing = { ActionChip(stringResource(R.string.bubble_meds_taken), filled = true) { actions.setDone(t) } },
            )
            }
        }
    }
}

// ---------------------------------------------------------------- Timer e sveglie

/**
 * Timer e sveglie: i timer in corso nell'app Orologio con i loro comandi (quelli che l'app mette nella notifica),
 * la prossima sveglia e i timer rapidi, che partono senza aprire l'Orologio.
 */
@Composable
fun ClockPill(
    notifications: List<MessageItem>,
    nextAlarm: LocalDateTime?,
    now: LocalDateTime,
    hazeState: HazeState,
    actions: BubbleActions,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val context = LocalContext.current
    val running = notifications.filter { BubbleText.isClock(it.packageName) }.take(3)
    val started = stringResource(R.string.bubble_timer_started)
    Pill(hazeState, modifier, title = stringResource(R.string.bubble_clock_title), trailing = {
        SmallRound(EuriseIcons.clock(2f), stringResource(R.string.bubble_clock_open), actions.openClock)
        Spacer(Modifier.width(2.dp))
    }) {
        running.forEachIndexed { i, m ->
            if (i > 0) RowDivider()
            // Verso destra il primo comando del timer (di solito +1 min), verso sinistra gli altri.
            val scheme = MaterialTheme.colorScheme
            SwipeRow(
                m.actions.firstOrNull()?.let { a -> Swipe(a.title, EuriseIcons.plus(2f), scheme.primary) { a.intent.sendSafely() } },
                m.actions.drop(1).map { a -> Swipe(a.title, EuriseIcons.close(2f), scheme.onSurfaceVariant) { a.intent.sendSafely() } },
            ) {
                BubbleRow(
                    EuriseIcons.alarm(), m.title, m.text,
                    onClick = { m.contentIntent?.sendSafely() },
                    trailing = { m.actions.take(2).forEach { a -> ActionChip(a.title) { a.intent.sendSafely() } } },
                )
            }
        }
        if (running.isNotEmpty()) RowDivider()
        if (nextAlarm != null) {
            val day = when (nextAlarm.toLocalDate()) {
                now.toLocalDate() -> stringResource(R.string.bubble_alarm_today)
                now.toLocalDate().plusDays(1) -> stringResource(R.string.bubble_alarm_tomorrow)
                else -> nextAlarm.format(DateTimeFormatter.ofPattern("EEEE d", Locale.ITALIAN))
            }
            // "Salta" c'è quando la sveglia è di Eurise Orologio: con le altre app non si può saltare da fuori.
            val ours = remember(nextAlarm) { ClockContract.nextAlarmIsOurs(context) }
            val skipped = stringResource(R.string.bubble_alarm_skipped)
            BubbleRow(
                EuriseIcons.clock(), stringResource(R.string.bubble_alarm_main, nextAlarm.format(TimeFormat)), day,
                onClick = actions.openClock,
                trailing = {
                    if (ours) ActionChip(stringResource(R.string.bubble_alarm_skip)) {
                        ClockContract.skipNext(context)
                        Toast.makeText(context, skipped, Toast.LENGTH_SHORT).show()
                    }
                },
            )
            RowDivider()
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.bubble_timer), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(1, 5, 10, 25).forEach { min ->
                ActionChip(stringResource(R.string.bubble_minutes, min)) {
                    val ok = runCatching {
                        // Nell'Orologio di Eurise, che sta nella stessa app: nessuna scelta da fare.
                        context.startActivity(ClockContract.timerIntent(context, min * 60))
                    }.isSuccess
                    if (ok) Toast.makeText(context, started.format(min), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Appunto al volo

/**
 * Appunto al volo: una riga scritta o dettata diventa un'attività se dice quando ("domani alle 10"), altrimenti
 * una nota. Sotto, l'ultima nota, da riaprire con un tocco.
 */
@Composable
fun QuickNotePill(
    lastNote: Note?,
    hazeState: HazeState,
    actions: BubbleActions,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    val noRecognizer = stringResource(R.string.bubble_no_voice)
    val dictate = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { heard ->
            text = if (text.isBlank()) heard else "$text $heard"
        }
    }
    val dictateLabel = stringResource(R.string.bubble_dictate)
    Pill(
        hazeState, modifier, title = stringResource(R.string.bubble_memo_title),
        trailing = {
            SmallRound(EuriseIcons.note(2f), stringResource(R.string.bubble_memo_open_notes), onClick = actions.openNotes)
            Spacer(Modifier.width(5.dp))
            SmallRound(EuriseIcons.mic(2f), stringResource(R.string.bubble_memo_voice_note), onClick = actions.newVoiceNote)
            Spacer(Modifier.width(5.dp))
            SmallRound(EuriseIcons.plus(2f), stringResource(R.string.bubble_memo_new_note), onClick = actions.newNote)
            Spacer(Modifier.width(2.dp))
        },
    ) {
        BubbleField(stringResource(R.string.bubble_memo_hint), actions.capture, text, { text = it }) {
            SmallRound(EuriseIcons.mic(2f), dictateLabel) {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                if (runCatching { dictate.launch(intent) }.isFailure) Toast.makeText(context, noRecognizer, Toast.LENGTH_SHORT).show()
            }
        }
        if (lastNote != null) {
            RowDivider()
            val ago = Duration.between(Instant.ofEpochMilli(lastNote.updatedAt), Instant.now()).toMinutes()
            BubbleRow(
                EuriseIcons.note(), lastNote.title.ifBlank { lastNote.body.lineSequence().firstOrNull().orEmpty() },
                stringResource(R.string.bubble_memo_last, agoText(ago)),
                onClick = { actions.openNote(lastNote) },
                trailing = { ActionChip(stringResource(R.string.bubble_open)) { actions.openNote(lastNote) } },
            )
        }
    }
}

@Composable
private fun agoText(minutes: Long): String = when {
    minutes < 1 -> stringResource(R.string.time_now)
    minutes < 60 -> "$minutes min"
    minutes < 24 * 60 -> "${minutes / 60} h"
    else -> "${minutes / (24 * 60)} g"
}
