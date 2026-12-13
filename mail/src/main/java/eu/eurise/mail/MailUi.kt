package eu.eurise.mail

import eu.eurise.core.designsystem.component.ScreenTitle
import eu.eurise.core.designsystem.component.FilterGroup
import eu.eurise.core.designsystem.component.FilterPill
import eu.eurise.core.designsystem.component.bleed
import eu.eurise.core.designsystem.component.ground
import eu.eurise.core.designsystem.component.satin
import eu.eurise.core.designsystem.component.accentSatin
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import eu.eurise.core.designsystem.component.SecretEye
import eu.eurise.core.designsystem.component.secretText
import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import dev.chrisbanes.haze.HazeState
import eu.eurise.core.designsystem.component.GlassDefaults
import eu.eurise.core.designsystem.component.glass
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import eu.eurise.core.designsystem.icon.EuriseIcons
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** Cosa si scrive: destinatari, oggetto, testo, allegati e, per una risposta, il messaggio a cui si risponde. */
data class Draft(
    val to: String = "",
    val cc: String = "",
    val subject: String = "",
    val body: String = "",
    val inReplyTo: String? = null,
    val from: String? = null,
    val attachments: List<android.net.Uri> = emptyList(),
)

/** Le azioni che passano dall'attività (file, altre app della suite, permessi, avvisi). */
interface MailActions {
    fun openFile(file: java.io.File)
    fun toast(text: String)
    fun text(id: Int): String
    fun askNotifications()
    /** Il permesso del calendario (Disponibilità, appuntamenti condivisi); true se c'è. */
    fun askCalendar(done: (Boolean) -> Unit)
    fun finish()
    /** Apre un'altra app (Calendario, Rubrica, Telefono, Mappe…); falso se nessuna lo sa fare. */
    fun start(intent: android.content.Intent?): Boolean
    /** In Attività ([task]) o in Note, nell'app Eurise. */
    fun toHub(task: Boolean, text: String)
    /** «Salva in…» di Eurise File: telefono o cloud. */
    fun saveIn(file: java.io.File)
    /** «Allega»: da Eurise File («Apri da…») o dal selettore di Android. */
    fun pickAttachments(onPicked: (List<android.net.Uri>) -> Unit)
    /** Il link per creare la password per le app (servizi chiusi). */
    fun openLink(url: String)
    /** La password della casella in Eurise Password, come voce da confermare; falso se Password non c'è o è vecchia. */
    fun toPassword(title: String, username: String, secret: String, url: String): Boolean
    /** Eurise Password è installata e riceve voci dalla suite. */
    fun hasPassword(): Boolean
}

private enum class Screen { Inbox, Accounts }

@Composable
fun MailApp(model: MailModel, actions: MailActions, startDraft: Draft?, incoming: Draft? = null, onIncomingUsed: () -> Unit = {}) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var screen by remember { mutableStateOf(if (model.accounts.isEmpty()) Screen.Accounts else Screen.Inbox) }
    var draft by remember { mutableStateOf(startDraft) }
    val opened = model.opened
    // Arrivato con l'app già aperta: diventa la bozza; se ne stai già scrivendo una, i suoi file si aggiungono a quella.
    androidx.compose.runtime.LaunchedEffect(incoming) {
        val n = incoming ?: return@LaunchedEffect
        val d = draft
        draft = if (d == null) n else d.copy(attachments = d.attachments + n.attachments.filter { it !in d.attachments })
        onIncomingUsed()
    }

    BackHandler {
        when {
            draft != null -> draft = null
            opened != null || model.opening -> model.close()
            screen == Screen.Accounts && model.accounts.isNotEmpty() -> screen = Screen.Inbox
            else -> actions.finish()
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (screen) {
            Screen.Inbox -> Inbox(model, actions, onAccounts = { screen = Screen.Accounts }, onWrite = { draft = Draft() })
            Screen.Accounts -> AccountsScreen(model, actions, onBack = { if (model.accounts.isNotEmpty()) screen = Screen.Inbox else actions.finish() })
        }
        if (opened != null || model.opening) Reader(model, actions, onForward = { o ->
            draft = Draft(
                subject = MailText.forwardSubject(o.summary.subject),
                body = MailText.quote(o.text, forwardHeader(context, o)),
                from = o.summary.accountId,
            )
            // Gli allegati dell'originale arrivano con l'inoltro (prima si perdevano), appena scaricati.
            model.forwardAttachments(o) { uris -> draft = draft?.let { it.copy(attachments = it.attachments + uris) } }
        }, onReply = { o ->
            draft = Draft(
                to = o.summary.fromAddress,
                subject = MailText.replySubject(o.summary.subject),
                body = MailText.quote(o.text, "${o.summary.fromName} (${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(o.summary.date))}):"),
                inReplyTo = o.messageId, from = o.summary.accountId,
            )
        })
        // Risposta in un tocco: appena l'email è aperta nasce la bozza con il testo scelto in cima.
        androidx.compose.runtime.LaunchedEffect(opened, model.quick) {
            val o = opened ?: return@LaunchedEffect
            val text = model.quick ?: return@LaunchedEffect
            model.quick = null
            draft = Draft(
                to = o.summary.fromAddress,
                subject = MailText.replySubject(o.summary.subject),
                body = text + "\n" + MailText.quote(o.text, "${o.summary.fromName} (${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(o.summary.date))}):"),
                inReplyTo = o.messageId, from = o.summary.accountId,
            )
        }
        draft?.let { d -> Writer(model, actions, d, onClose = { draft = null }) }
    }
}

// --- Posta (tavola MailPosta) ---

@Composable
private fun Inbox(model: MailModel, actions: MailActions, onAccounts: () -> Unit, onWrite: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var view by remember { mutableStateOf(MailView.ForYou) }
    var ballsOpen by remember { mutableStateOf(false) }
    var approvalsOpen by remember { mutableStateOf(false) }
    var cardsOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // Gli spazi (tavola SpaSpazi): dalla casella (quelle di lavoro → Lavoro) o dal ruolo in Rubrica di chi scrive.
    var space by remember { mutableStateOf<eu.eurise.core.insieme.Ruoli.Space?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) { model.loadRoles() }
    fun spaceOf(m: Summary) = if (m.accountId in model.offRules.work) eu.eurise.core.insieme.Ruoli.Space.Lavoro
        else model.roleOf(m.fromAddress)?.let(eu.eurise.core.insieme.Ruoli::space)
    val q = query.trim().lowercase()
    val mine = model.accounts.map { it.email.lowercase() }.toSet()
    val now = System.currentTimeMillis()
    // Email da lavoro (tavola MailSmart): Per te, Aspetti, Squadra; poi le tre di sempre.
    val forYou = MailWork.forYou(model.messages, mine, now)
    val team = model.messages.filter { m -> m.kind == Kind.People && model.roleOf(m.fromAddress)?.let(eu.eurise.core.insieme.Ruoli::space) == eu.eurise.core.insieme.Ruoli.Space.Lavoro &&
        now - m.date <= 14 * 86_400_000L }
    val shown = if (q.isNotEmpty()) model.messages.filter { m -> m.subject.lowercase().contains(q) || m.fromName.lowercase().contains(q) || m.fromAddress.lowercase().contains(q) }
    else when (view) {
        MailView.ForYou -> forYou
        MailView.Waiting -> emptyList()
        MailView.Team -> team
        MailView.People -> model.messages.filter { it.kind == Kind.People }
        MailView.Alerts -> model.messages.filter { it.kind == Kind.Alerts }
        MailView.Newsletters -> model.messages.filter { it.kind == Kind.Newsletters }
    }.filter { m -> space == null || spaceOf(m) == space }
        // Le rimandate spariscono fino alla loro ora (tornano con una notifica).
        .let { l -> val via = MailSnooze.hidden(model.snoozed); if (via.isEmpty()) l else l.filter { MailSnooze.key(it) !in via } }
    var snoozeList by remember { mutableStateOf(false) }
    if (snoozeList) SnoozedDialog(model) { snoozeList = false }
    Column(Modifier.fillMaxSize().ground().statusBarsPadding()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Design unico (tavola F2 · Email): titolo con da leggere e caselle, tasti tondi, ricerca di vetro; le tre viste
            // di lavoro in una capsula, persone, avvisi e newsletter come linguette di testo sotto.
            val unread = model.messages.count { !it.seen }
            val status = listOfNotNull(
                pluralStringResource(R.plurals.ml_to_read, unread, unread).takeIf { unread > 0 },
                pluralStringResource(R.plurals.ml_boxes, model.accounts.size, model.accounts.size).takeIf { model.accounts.isNotEmpty() },
            ).joinToString(" · ")
            ScreenTitle(stringResource(R.string.ml_title), status, Modifier.bleed(16.dp)) {
                RoundIcon(EuriseIcons.refresh(2.2f), stringResource(R.string.ml_refresh), onClick = { model.refresh() })
                RoundIcon(EuriseIcons.gear(2.2f), stringResource(R.string.ml_accounts), onClick = onAccounts)
            }
            SearchField(query, stringResource(R.string.ml_search)) { query = it }
            val primary = setOf(MailView.ForYou, MailView.Waiting, MailView.Team)
            val viewLabel: @Composable (MailView) -> String? = { v ->
                val count = when (v) {
                    MailView.ForYou -> forYou.count { !it.seen }
                    MailView.Waiting -> MailWork.open(model.waiting, model.messages).size + model.outbox.size
                    MailView.Team -> team.count { !it.seen }
                    MailView.People -> 0
                    MailView.Alerts -> model.messages.count { it.kind == Kind.Alerts && !it.seen }
                    MailView.Newsletters -> model.messages.count { it.kind == Kind.Newsletters && !it.seen }
                }
                if (v == MailView.Team && team.isEmpty() && model.roles.isEmpty()) null
                else stringResource(when (v) {
                    MailView.ForYou -> R.string.ml_v_foryou; MailView.Waiting -> R.string.ml_v_waiting; MailView.Team -> R.string.ml_v_team
                    MailView.People -> R.string.ml_people; MailView.Alerts -> R.string.ml_alerts; MailView.Newsletters -> R.string.ml_newsletters
                }) + if (count > 0) " · $count" else ""
            }
            FilterGroup {
                MailView.entries.filter { it in primary }.forEach { v ->
                    viewLabel(v)?.let { label -> FilterPill(label, null, q.isEmpty() && view == v) { view = v; query = "" } }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 2.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MailView.entries.filter { it !in primary }.forEach { v ->
                    val label = viewLabel(v) ?: return@forEach
                    val on = q.isEmpty() && view == v
                    Text(
                        label, fontSize = 13.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (on) scheme.primary else scheme.onSurfaceVariant, maxLines = 1,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Tab) { view = v; query = "" }.padding(vertical = 4.dp, horizontal = 2.dp),
                    )
                }
            }
            if (model.roles.isNotEmpty() || model.offRules.work.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip(stringResource(R.string.ml_sp_all), selected = space == null) { space = null }
                eu.eurise.core.insieme.Ruoli.Space.entries.forEach { sp -> Chip(stringResource(eu.eurise.core.insieme.Ruoli.label(sp)), selected = space == sp) { space = sp } }
            }
        }
        if (model.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
        model.error?.let { e ->
            Text(e, fontSize = 12.5.sp, color = scheme.error, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp).clickable { model.error = null })
        }
        Box(Modifier.weight(1f)) {
            // Per te ha il punto in cima, Aspetti e Squadra il loro elenco: lì la riga «vuota» non serve.
            if (shown.isEmpty() && (q.isNotEmpty() || view !in setOf(MailView.ForYou, MailView.Waiting, MailView.Team))) {
                Text(
                    stringResource(if (model.refreshing) R.string.ml_loading else R.string.ml_empty),
                    fontSize = 14.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(24.dp),
                )
            }
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                // Il punto del mattino (tavola MailSmart), chiuso fino a domani con la ✕.
                if (q.isEmpty() && view == MailView.ForYou && model.digestClosed != java.time.LocalDate.now().toEpochDay()) item(key = "punto") { DigestCard(model, mine) }
                if (q.isEmpty() && view == MailView.Waiting) item(key = "aspetti") { WaitingList(model, actions) }
                if (q.isEmpty() && view == MailView.Team && shown.isEmpty()) item(key = "squadra") {
                    Text(stringResource(R.string.ml_team_empty), fontSize = 14.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                }
                itemsIndexed(shown, key = { _, it -> "${it.accountId}/${it.uid}" }) { i, m ->
                    Box(Modifier.sheetPiece(i, shown.size).padding(horizontal = 12.dp)) {
                        MessageRow(model, m, extra = if (view == MailView.ForYou && q.isEmpty()) ({ AskLine(model, m) }) else null) { model.open(m) }
                    }
                }
                // Ricerca sul server: anche le email più vecchie di quelle scaricate sul telefono.
                if (q.length >= 2) {
                    val dalServer = model.serverResults?.takeIf { model.serverQuery == query.trim() }
                    val visti = shown.map { "${it.accountId}/${it.uid}" }.toSet()
                    if (dalServer == null) item(key = "server") {
                        Text(
                            stringResource(if (model.serverSearching) R.string.ml_server_searching else R.string.ml_server_search),
                            fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = scheme.primary,
                            modifier = Modifier.padding(vertical = 10.dp).clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !model.serverSearching, role = Role.Button) { model.searchServer(query.trim()) }.padding(8.dp),
                        )
                    } else {
                        val nuovi = dalServer.filter { "${it.accountId}/${it.uid}" !in visti }
                        item(key = "server-titolo") {
                            Text(stringResource(R.string.ml_server_found, nuovi.size), fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                                color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                        }
                        items(nuovi, key = { "s/${it.accountId}/${it.uid}" }) { m -> MessageRow(model, m, extra = null) { model.open(m) } }
                    }
                }
                item {
                    // Le palle passate per email (tavola InsPalla).
                    if (model.balls.isNotEmpty()) Text(stringResource(R.string.ml_balls_list, model.balls.count { !it.done && !it.taken }), fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, color = scheme.primary,
                        modifier = Modifier.padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { ballsOpen = true }.padding(8.dp))
                    // Le rimandate: tornano da sole, o subito da qui.
                    val rimandate = model.snoozed.filter { it.until > System.currentTimeMillis() }
                    if (rimandate.isNotEmpty()) Text(stringResource(R.string.ml_snoozed_list, rimandate.size), fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, color = scheme.primary,
                        modifier = Modifier.padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { snoozeList = true }.padding(8.dp))
                    // Le richieste di approvazione (tavola LavApprova).
                    if (model.approvals.isNotEmpty()) Text(stringResource(R.string.ml_ap_list_n, model.approvals.count { !it.confirmed }), fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, color = scheme.primary,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { approvalsOpen = true }.padding(8.dp))
                    // Le schede mandate per email (tavola InsStessaScheda).
                    val openCards = model.cards.count { !it.closed }
                    if (openCards > 0) Text(stringResource(R.string.ml_cd_list_n, openCards), fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, color = scheme.primary,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { cardsOpen = true }.padding(8.dp))
                    if (model.accounts.size > 1) Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        model.accounts.forEach { a -> AccountDot(a) }
                    }
                    Text(stringResource(R.string.ml_inbox_note), fontSize = 12.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 100.dp))
                }
            }
            Row(
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp).height(56.dp)
                    .accentSatin(RoundedCornerShape(28.dp)).clickable(role = Role.Button, onClick = onWrite)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(EuriseIcons.pen(2.4f), null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ml_write), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = scheme.onPrimary)
            }
        }
    }
    if (ballsOpen) MailBallsList(model) { ballsOpen = false }
    if (approvalsOpen) MailApprovalsList(model) { approvalsOpen = false }
    if (cardsOpen) MailCardsList(model, actions) { cardsOpen = false }
    // Prima apertura: la posta si aggiorna da sola.
    androidx.compose.runtime.LaunchedEffect(model.accounts.size) { model.refresh() }
}

@Composable
private fun MessageRow(model: MailModel, m: Summary, extra: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val tint = model.account(m.accountId)?.let { Color(ACCOUNT_TINTS[it.tint % ACCOUNT_TINTS.size]) } ?: scheme.primary
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Text(MailText.initials(m.fromName, m.fromAddress), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = tint)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.fromName, fontSize = 15.sp, fontWeight = if (m.seen) FontWeight.SemiBold else FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Text(shortDate(m.date), fontSize = 12.sp, fontWeight = if (m.seen) FontWeight.Normal else FontWeight.Bold,
                    color = if (m.seen) scheme.onSurfaceVariant else scheme.primary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Paziente dello Studio medico (riconosciuto dalla Chat, sul telefono).
                if (model.studio.email(m.fromAddress)) {
                    Text(stringResource(R.string.ml_patient), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = scheme.primary,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(scheme.primary.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 1.dp))
                    Spacer(Modifier.width(6.dp))
                }
                if (m.answered) {
                    Icon(EuriseIcons.reply(2.4f), null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(m.subject.ifBlank { stringResource(R.string.ml_no_subject) }, fontSize = 13.sp,
                    color = if (m.seen) scheme.onSurfaceVariant else scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f))
                if (!m.seen) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(scheme.primary))
                }
            }
            extra?.invoke()
        }
    }
    HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
}

private fun shortDate(time: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = time }
    val now = Calendar.getInstance()
    return if (c.get(Calendar.YEAR) == now.get(Calendar.YEAR) && c.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)) {
        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(time))
    } else DateFormat.getDateInstance(DateFormat.SHORT).format(Date(time))
}

// --- Lettura (tavola MailLettura) ---

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Reader(model: MailModel, actions: MailActions, onForward: (Opened) -> Unit, onReply: (Opened) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val o = model.opened
    var showImages by remember(o?.summary?.uid) { mutableStateOf(!model.blockImages) }
    var chosen by remember(o?.summary?.uid) { mutableStateOf<Int?>(null) }
    val dark = isSystemInDarkTheme()
    val archived = stringResource(R.string.ml_archived)
    val trashed = stringResource(R.string.ml_trashed)
    val moveFailed = stringResource(R.string.ml_move_failed)
    val attachFailed = stringResource(R.string.ml_attachment_failed)
    val spammed = stringResource(R.string.ml_spammed)
    val moved = stringResource(R.string.ml_moved)
    var folders by remember(o?.summary?.uid) { mutableStateOf<List<String>?>(null) }
    var ballSheet by remember(o?.summary?.uid) { mutableStateOf(false) }
    var snoozeSheet by remember(o?.summary?.uid) { mutableStateOf(false) }
    if (snoozeSheet && o != null) SnoozeDialog(onDismiss = { snoozeSheet = false }) { w -> snoozeSheet = false; model.snooze(o.summary, w) }
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().ground().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(EuriseIcons.chevronLeft(2.2f), stringResource(R.string.ml_back), flat = true) { model.close() }
            Spacer(Modifier.weight(1f))
        }
        if (o == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
            return@Column
        }
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(o.summary.subject.ifBlank { stringResource(R.string.ml_no_subject) }, fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text(o.summary.fromName + if (o.summary.fromName != o.summary.fromAddress) " · ${o.summary.fromAddress}" else "",
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.ml_to_line, o.to.ifBlank { "—" }) + " · " +
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(o.summary.date)),
                fontSize = 12.sp, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (o.remoteImages > 0 && !showImages) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(scheme.primary.copy(alpha = 0.10f)).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(EuriseIcons.shield(2f), null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ml_images_blocked, o.remoteImages), fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                    Chip(stringResource(R.string.ml_show), selected = false) { showImages = true }
                }
            }
            model.openedPatient?.let { patient ->
                val ctx = androidx.compose.ui.platform.LocalContext.current
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(scheme.primary.copy(alpha = 0.10f)).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(EuriseIcons.medical(2f), null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ml_patient_queue), fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                    Chip(stringResource(R.string.ml_open_studio), selected = false) {
                        actions.start(eu.eurise.core.studio.StudioContract.openIntent(ctx, patient))
                    }
                }
            }
            SuiteProposals(o, actions)
            // Una richiesta di approvazione ricevuta (tavola LavApprova): Chiedi modifica, Approva.
            if (MailApprovals.isRequest(o.summary.subject) && model.accounts.none { it.email.equals(o.summary.fromAddress, true) }) ApprovalAnswer(model, actions, o)
            // Una scheda ricevuta (tavola InsStessaScheda): gli stessi tasti della Chat.
            if (model.accounts.none { it.email.equals(o.summary.fromAddress, true) }) CardAnswer(model, actions, o)
            // Traduzione con Eurise Leggi (tavola SpaTraduci).
            TranslateMail(actions, o)
            // Spese dall'email (tavola SpeEmail): biglietti e ricevute nelle spese di un gruppo della Chat.
            ExpenseFromMail(actions, o)
            // Scadenze e scuola dalle email (tavole FamScadenze, FamScuola).
            DeadlineFromMail(model, actions, o)
            // Una conferma di viaggio nell'itinerario del gruppo (tavola AmiViaggio).
            TravelFromMail(actions, o)
            // Ricordamelo e Deciso (tavole LavRicordami, LavDecisioni).
            WorkActions(model, actions, o)
            if (o.attachments.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    o.attachments.forEach { a ->
                        Chip("${a.name} · ${size(a.size)}", selected = chosen == a.index) { chosen = if (chosen == a.index) null else a.index }
                    }
                }
                o.attachments.firstOrNull { it.index == chosen }?.let { a ->
                    AttachmentChoice(
                        a.name,
                        onOpen = { model.attachment(o.summary, a.index) { f -> if (f != null) actions.openFile(f) else actions.toast(attachFailed) } },
                        onSave = { model.attachment(o.summary, a.index) { f -> if (f != null) actions.saveIn(f) else actions.toast(attachFailed) } },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val page = MailText.page(o.html, dark)
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.loadsImagesAutomatically = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                            // Solo un link toccato da te: un <meta refresh> o un rimando dentro l'email apriva da solo il
                            // browser (pixel spia o pagina truffa appena aperta la posta). Solo http, https, mailto, tel, sms e geo.
                            val scheme = request.url.scheme?.lowercase()
                            if (request.hasGesture() && request.isForMainFrame && scheme in setOf("http", "https", "mailto", "tel", "sms", "geo")) {
                                runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, request.url)) }
                            }
                            return true
                        }
                    }
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                }
            },
            update = { w ->
                // Immagini remote (e ogni altra richiesta in rete) bloccate finché non tocchi «Mostra».
                w.settings.blockNetworkLoads = !showImages
                w.settings.blockNetworkImage = !showImages
                if (w.tag != page + showImages) {
                    w.tag = page + showImages
                    w.loadDataWithBaseURL(null, page, "text/html", "utf-8", null)
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
        )
        // Lo spazio della pillola, perché la fine del messaggio non resti sotto.
        Spacer(Modifier.navigationBarsPadding().height(GlassDefaults.PillHeight + GlassDefaults.BottomMargin * 2))
    }
    // La pillola satinata delle azioni (come nelle altre app della suite): Rispondi, Inoltra, Archivia, Sposta in…,
    // Elimina, Spam.
    o?.let { m ->
        ActionPill(
            listOf(
                PillAction(EuriseIcons.reply(2.2f), stringResource(R.string.ml_reply), strong = true) { onReply(m) },
                PillAction(EuriseIcons.send(2.2f), stringResource(R.string.ml_forward)) { onForward(m) },
                // Passa la palla (tavola InsPalla): a un collega, con una riga sul da farsi.
                PillAction(EuriseIcons.ball(2.2f), stringResource(R.string.ml_ball)) { ballSheet = true },
                // Rimanda: sparisce fino all'ora scelta e torna con una notifica.
                PillAction(EuriseIcons.clock(2.2f), stringResource(R.string.ml_snooze)) { snoozeSheet = true },
                PillAction(EuriseIcons.folder(2.2f), stringResource(R.string.ml_archive)) {
                    model.move(m.summary, MailClient.Target.Archive) { ok -> actions.toast(if (ok) archived else moveFailed) }
                },
                PillAction(EuriseIcons.drag(2.2f), stringResource(R.string.ml_move_to)) { model.folders(m.summary) { folders = it } },
                PillAction(EuriseIcons.trash(2.2f), stringResource(R.string.ml_delete)) {
                    model.move(m.summary, MailClient.Target.Trash) { ok -> actions.toast(if (ok) trashed else moveFailed) }
                },
                PillAction(EuriseIcons.block(2.2f), stringResource(R.string.ml_spam)) {
                    model.move(m.summary, MailClient.Target.Junk) { ok -> actions.toast(if (ok) spammed else moveFailed) }
                },
            ),
            Modifier.align(Alignment.BottomCenter),
        )
        if (ballSheet) MailBallSheet(model, actions, m) { ballSheet = false }
        folders?.let { list ->
            FolderSheet(list, onPick = { f -> folders = null; model.moveTo(m.summary, f) { ok -> actions.toast(if (ok) moved else moveFailed) } }, onClose = { folders = null })
        }
    }
    }
}

private class PillAction(val icon: ImageVector, val label: String, val strong: Boolean = false, val onClick: () -> Unit)

/** La pillola satinata in basso con le azioni del messaggio aperto; la voce principale ha il colore d'accento. */
@Composable
private fun ActionPill(items: List<PillAction>, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val haze = remember { HazeState() }
    Row(
        modifier.fillMaxWidth().navigationBarsPadding()
            .padding(horizontal = GlassDefaults.SideMargin, vertical = GlassDefaults.BottomMargin)
            .height(GlassDefaults.PillHeight).glass(haze, RoundedCornerShape(50), solid = true).padding(GlassDefaults.Padding),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { a ->
            val color = if (a.strong) scheme.primary else scheme.onSurfaceVariant
            Column(
                Modifier.weight(1f).height(GlassDefaults.ItemHeight).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = a.onClick),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Icon(a.icon, null, tint = color, modifier = Modifier.size(20.dp))
                Text(a.label, color = color, fontSize = 10.sp, fontWeight = if (a.strong) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** «Sposta in…»: le cartelle della casella. */
@Composable
private fun FolderSheet(folders: List<String>, onPick: (String) -> Unit, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.3f)).clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(scheme.surfaceContainer)
                .clickable(enabled = false) { }.navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.ml_move_to_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 6.dp))
            if (folders.isEmpty()) Text(stringResource(R.string.ml_no_folders), fontSize = 13.sp, color = scheme.onSurfaceVariant)
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                folders.forEach { f ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(f) }.padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(EuriseIcons.folder(2.2f), null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(f.replace('/', '›').replace(".", " › ").trim(), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun forwardHeader(context: android.content.Context, o: Opened): String = context.getString(
    R.string.ml_forward_header, o.summary.fromName, o.summary.fromAddress,
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(o.summary.date)), o.summary.subject,
)

private fun size(bytes: Int): String = when {
    bytes <= 0 -> "—"
    bytes < 1024 * 1024 -> "${(bytes / 1024).coerceAtLeast(1)} KB"
    else -> String.format(java.util.Locale.ITALY, "%.1f MB", bytes / 1048576.0)
}

// --- Scrivi (tavola MailScrivi) ---

@Composable
private fun Writer(model: MailModel, actions: MailActions, start: Draft, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val reply = start.inReplyTo != null
    // Rispondi come (tavola MailRispondiFirme): dalla casella a cui è arrivata, o nessuna finché non scegli («chiedi ogni volta»).
    var from by remember {
        mutableStateOf(if (reply && model.replyAsk && model.accounts.size > 1) null else model.account(start.from ?: "") ?: model.accounts.firstOrNull())
    }
    var breve by remember { mutableStateOf(reply) }
    var firmaDi by remember { mutableStateOf<Account?>(null) }
    var giaRisposta by remember { mutableStateOf<MailClient.Reply?>(null) }
    androidx.compose.runtime.LaunchedEffect(from?.id, from?.warnAnswered) {
        giaRisposta = null
        val a = from ?: return@LaunchedEffect
        val id = start.inReplyTo ?: return@LaunchedEffect
        if (a.warnAnswered) model.alreadyAnswered(a, id) { r -> if (from?.id == a.id) giaRisposta = r }
    }
    val firma = from?.let { Firme.testo(model.account(it.id) ?: it, breve, model.nameForSignatures()) }.orEmpty()
    var to by remember { mutableStateOf(start.to) }
    var cc by remember { mutableStateOf(start.cc) }
    var subject by remember { mutableStateOf(start.subject) }
    var body by remember { mutableStateOf(start.body) }
    val files = remember { androidx.compose.runtime.mutableStateListOf<android.net.Uri>().apply { addAll(start.attachments) } }
    // Allegati che arrivano dopo (quelli dell'inoltro appena scaricati, file condivisi mentre scrivi): prima la bozza li
    // riceveva ma lo Scrivi già aperto no, e l'inoltro partiva senza allegati.
    androidx.compose.runtime.LaunchedEffect(start.attachments) { start.attachments.filter { it !in files }.forEach { files.add(it) } }
    // Copia pulita → originale, e le foto ancora originali tra gli allegati.
    val cleaned = remember { androidx.compose.runtime.mutableStateMapOf<android.net.Uri, android.net.Uri>() }
    var photos by remember { mutableStateOf<Set<android.net.Uri>>(emptySet()) }
    var cleaning by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var approval by remember { mutableStateOf(false) }
    // Da lavoro (tavola MailScriviLavoro): «Se non risponde entro 3 giorni» acceso per le caselle di lavoro; «Quando parte».
    var waitDays by remember { mutableStateOf(if (from?.id?.let { it in model.offRules.work } == true) 3 else 0) }
    var sendAt by remember { mutableStateOf<java.time.LocalDateTime?>(null) }
    // La stessa scheda in Chat e in Email (tavola InsStessaScheda): Affida o Uscita, con i pulsanti per chi risponde.
    var cardKind by remember { mutableStateOf<eu.eurise.core.insieme.Scheda.Kind?>(null) }
    var cardDue by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val cardOptions = remember { androidx.compose.runtime.mutableStateListOf("", "", "") }
    // Disponibilità (tavola InsDisponibilitaMail) e Appuntamento (tavola InsCondividi).
    var slotDuration by remember { mutableStateOf(60) }
    var slots by remember { mutableStateOf<List<eu.eurise.core.insieme.Disponibilita.Slot>?>(null) }
    val slotsOff = remember { androidx.compose.runtime.mutableStateListOf<Long>() }
    var event by remember { mutableStateOf<eu.eurise.core.insieme.Agenda.Item?>(null) }
    // La nota della riunione (tavola InsRiunione): le righe «@Paolo cosa ven 22».
    val mine = model.accounts.map { it.email.lowercase() }.toSet()
    val known = remember(model.messages.size) { MailBalls.people(model.messages, mine, max = 40) }
    val tasks = remember(body, known.size) { eu.eurise.core.insieme.Riunione.tasks(body, known.map { it.first to it.second }, from?.email.orEmpty(), java.time.LocalDate.now()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val needTitle = stringResource(R.string.ml_cd_need_title)
    val sent = stringResource(R.string.ml_sent)
    val failed = stringResource(R.string.ml_send_failed)
    val noAccount = stringResource(R.string.ml_no_account)
    val pickBox = stringResource(R.string.ml_pick_box)
    Column(Modifier.fillMaxSize().ground().statusBarsPadding().windowInsetsPadding(WindowInsets.ime)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(EuriseIcons.close(2.2f), stringResource(R.string.ml_cancel), flat = true, onClick = onClose)
            Text(stringResource(if (start.inReplyTo != null) R.string.ml_reply else R.string.ml_write), fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f).padding(start = 6.dp))
            Row(
                Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(if (sending) scheme.primary.copy(alpha = 0.5f) else scheme.primary)
                    .clickable(enabled = !sending, role = Role.Button) {
                        val account = from ?: return@clickable actions.toast(if (model.accounts.isEmpty()) noAccount else pickBox)
                        if (to.isBlank()) return@clickable
                        val withSig = Firme.conFirma(body, firma)
                        sending = true
                        val after: (Boolean) -> Unit = { ok ->
                            sending = false
                            actions.toast(if (ok) sent else failed)
                            if (ok) onClose()
                        }
                        // Approvazioni (tavola LavApprova): l'oggetto diventa «Richiesta di approvazione: …».
                        if (approval && subject.isNotBlank()) model.askApproval(account, to, subject, withSig, files.toList(), after)
                        else if (cardKind != null) {
                            if (subject.isBlank() && cardKind != eu.eurise.core.insieme.Scheda.Kind.Condividi) { sending = false; return@clickable actions.toast(needTitle) }
                            val k = cardKind!!
                            val opts = cardOptions.map { it.trim() }.filter { it.isNotEmpty() }
                            if (k == eu.eurise.core.insieme.Scheda.Kind.Uscita && opts.size < 2) { sending = false; return@clickable actions.toast(needTitle) }
                            val zone = java.time.ZoneId.systemDefault()
                            val card = when (k) {
                                eu.eurise.core.insieme.Scheda.Kind.Orari -> {
                                    val chosen = slots.orEmpty().filter { it.start !in slotsOff }
                                    if (chosen.isEmpty()) { sending = false; return@clickable }
                                    eu.eurise.core.insieme.Scheda.Card("m" + System.nanoTime(), k, subject.trim(), body.trim(), dueAt = System.currentTimeMillis() + 7 * 86_400_000L,
                                        from = account.name, fromAddress = account.email, options = chosen.map { eu.eurise.core.insieme.Disponibilita.label(it.start, zone) },
                                        times = chosen.map { it.start }, durationMin = slotDuration)
                                }
                                eu.eurise.core.insieme.Scheda.Kind.Condividi -> {
                                    val ev = event ?: run { sending = false; return@clickable }
                                    eu.eurise.core.insieme.Scheda.Card("m" + System.nanoTime(), k, ev.title.ifBlank { subject.trim() },
                                        listOf(ev.place, body.trim()).filter { it.isNotBlank() }.joinToString(" · "), eu.eurise.core.insieme.Disponibilita.range(ev.start, ev.end, zone),
                                        ev.start, account.name, account.email, endAt = ev.end)
                                }
                                else -> eu.eurise.core.insieme.Scheda.Card("m" + System.nanoTime(), k, subject.trim(), body.trim(),
                                    cardDue?.first.orEmpty(), cardDue?.second ?: 0L, account.name, account.email,
                                    if (k == eu.eurise.core.insieme.Scheda.Kind.Uscita) opts else emptyList())
                            }
                            model.sendCard(account, to, card, after)
                        }
                        else {
                            val at = sendAt?.atZone(java.time.ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
                            val name = known.firstOrNull { it.first.equals(to.split(',').first().trim(), true) }?.second.orEmpty()
                            model.send(account, to, cc, subject, withSig, start.inReplyTo, files.toList(), at, waitDays, name) { ok ->
                                if (ok && sendAt != null) { sending = false; actions.toast(context.getString(R.string.ml_w_scheduled, whenText(sendAt!!))); onClose() }
                                else after(ok)
                            }
                        }
                    }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(EuriseIcons.send(2.2f), null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                // «Invia come Segreteria»: con più caselle, prima di inviare si legge da quale parte.
                val come = from?.takeIf { model.accounts.size > 1 }?.let { it.name.substringBefore(" · ").ifBlank { it.label } }?.takeIf { it.length <= 14 }
                Text(
                    when {
                        sendAt != null && !approval && cardKind == null -> stringResource(R.string.ml_w_send_at)
                        come != null -> stringResource(R.string.ml_send_as, come)
                        else -> stringResource(R.string.ml_send)
                    },
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = scheme.onPrimary,
                )
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            giaRisposta?.let { GiaRisposto(it) }
            if (model.accounts.size > 1) {
                RispondiCome(model, from, start.from, reply) { from = it }
            } else if (from != null) {
                Text(stringResource(R.string.ml_from_line, from!!.email), fontSize = 13.sp, color = scheme.onSurfaceVariant)
            }
            Field(stringResource(R.string.ml_to), to, KeyboardType.Email) { to = it }
            Field(stringResource(R.string.ml_cc), cc, KeyboardType.Email) { cc = it }
            Field(stringResource(R.string.ml_subject), subject, KeyboardType.Text) { subject = it }
            // Gli allegati in una fila loro, sopra le azioni: in fondo alla fila delle azioni restavano fuori dallo
            // schermo e non si vedeva che c'erano (5 dicembre 2026).
            if (files.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                files.forEach { u ->
                    Chip((u.lastPathSegment ?: "file").substringAfterLast('/') + "  ✕", selected = true) { files.remove(u); cleaned.remove(u) }
                }
            }
            // Foto allegate (decisione del proprietario, 6 dicembre 2026): partono originali; il pulsante le sostituisce
            // con copie senza posizione né dati del telefono, e toccato di nuovo rimette gli originali.
            androidx.compose.runtime.LaunchedEffect(files.toList()) {
                val todo = files.filter { it !in cleaned }
                if (todo.isEmpty()) photos = emptySet() else model.photos(todo) { photos = it }
            }
            if (photos.isNotEmpty() || cleaned.isNotEmpty()) {
                val stillRaw = photos.filter { it in files }
                Chip(
                    if (stillRaw.isNotEmpty()) stringResource(R.string.ml_photos_clean, stillRaw.size) else stringResource(R.string.ml_photos_cleaned),
                    selected = stillRaw.isEmpty(),
                ) {
                    if (cleaning) return@Chip
                    if (stillRaw.isNotEmpty()) {
                        cleaning = true
                        model.cleanPhotos(stillRaw) { map ->
                            cleaning = false
                            if (map == null) return@cleanPhotos actions.toast(context.getString(R.string.ml_photos_not_clean))
                            map.forEach { (orig, copy) ->
                                val i = files.indexOf(orig)
                                if (i >= 0) { files[i] = copy; cleaned[copy] = orig }
                            }
                        }
                    } else {
                        cleaned.toMap().forEach { (copy, orig) ->
                            val i = files.indexOf(copy)
                            if (i >= 0) files[i] = orig
                        }
                        cleaned.clear()
                    }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("+ " + stringResource(R.string.ml_attach), selected = false) { actions.pickAttachments { picked -> files.addAll(picked.filter { it !in files }) } }
                if (start.inReplyTo == null) Chip(stringResource(R.string.ml_ap_ask), selected = approval) { approval = !approval; if (approval) cardKind = null }
                if (start.inReplyTo == null) {
                    Chip(stringResource(R.string.ml_cd_affida), selected = cardKind == eu.eurise.core.insieme.Scheda.Kind.Affida) {
                        cardKind = if (cardKind == eu.eurise.core.insieme.Scheda.Kind.Affida) null else eu.eurise.core.insieme.Scheda.Kind.Affida; approval = false
                    }
                    Chip(stringResource(R.string.ml_cd_uscita), selected = cardKind == eu.eurise.core.insieme.Scheda.Kind.Uscita) {
                        cardKind = if (cardKind == eu.eurise.core.insieme.Scheda.Kind.Uscita) null else eu.eurise.core.insieme.Scheda.Kind.Uscita; approval = false
                    }
                    Chip(stringResource(R.string.ml_cd_slots), selected = cardKind == eu.eurise.core.insieme.Scheda.Kind.Orari) {
                        cardKind = if (cardKind == eu.eurise.core.insieme.Scheda.Kind.Orari) null else eu.eurise.core.insieme.Scheda.Kind.Orari; approval = false
                        if (cardKind != null && subject.isBlank()) subject = context.getString(R.string.ml_cd_slots_title, from?.name?.ifBlank { null } ?: from?.email.orEmpty(),
                            durationLabel(context, slotDuration))
                    }
                    Chip(stringResource(R.string.ml_cd_share), selected = cardKind == eu.eurise.core.insieme.Scheda.Kind.Condividi) {
                        cardKind = if (cardKind == eu.eurise.core.insieme.Scheda.Kind.Condividi) null else eu.eurise.core.insieme.Scheda.Kind.Condividi; approval = false
                    }
                    // La nota della riunione: le cose da fare trovate vanno a ognuno, ognuna nella sua email.
                    if (tasks.any { it.who != null && it.who != from?.email }) Chip(stringResource(R.string.ml_cd_tasks, tasks.count { it.who != null && it.who != from?.email }), selected = false) {
                        val account = from ?: return@Chip
                        tasks.filter { it.who == null }.forEach { actions.toast(context.getString(R.string.ml_cd_tasks_unknown, "@" + it.name)) }
                        model.assignTasks(account, tasks, subject) { n -> actions.toast(context.getString(R.string.ml_cd_tasks_done, n)) }
                    }
                }
            }
            when (cardKind) {
                eu.eurise.core.insieme.Scheda.Kind.Orari -> SlotsComposer(model, actions, slotDuration, { slotDuration = it }, slots, { slots = it }, slotsOff)
                eu.eurise.core.insieme.Scheda.Kind.Condividi -> EventComposer(model, actions, event) { event = it }
                null -> {}
                else -> CardComposer(cardKind!!, cardDue, { cardDue = it }, cardOptions)
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 260.dp).clip(RoundedCornerShape(16.dp)).background(scheme.surface).padding(14.dp)) {
                if (body.isEmpty()) Text(stringResource(R.string.ml_body), fontSize = 15.sp, color = scheme.onSurfaceVariant)
                BasicTextField(
                    value = body, onValueChange = { body = it },
                    textStyle = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, color = scheme.onSurface), cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (cardKind == null && from != null) {
                val a = model.account(from!!.id) ?: from!!
                FirmaAnteprima(firma, breve, puoiCambiare = a.shortSignature.isNotBlank() && a.signature.isNotBlank(),
                    onCambia = { breve = !breve }, onScrivi = { firmaDi = a })
            }
            if (!approval && cardKind == null) WriterWork(model, to, waitDays, { waitDays = it }, sendAt) { sendAt = it }
            Spacer(Modifier.height(24.dp))
        }
    }
    firmaDi?.let { a -> FirmaSheet(model, a) { firmaDi = null } }
}

// --- Caselle (tavola MailCaselle) ---

@Composable
private fun AccountsScreen(model: MailModel, actions: MailActions, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var linking by remember { mutableStateOf<String?>(null) }
    var warning by remember { mutableStateOf(false) }
    var roles by remember { mutableStateOf(false) }
    var firmaDi by remember { mutableStateOf<Account?>(null) }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (model.accounts.isNotEmpty()) {
                RoundIcon(EuriseIcons.chevronLeft(2.2f), stringResource(R.string.ml_back), flat = true, onClick = onBack)
                Spacer(Modifier.width(6.dp))
            }
            Text(stringResource(R.string.ml_accounts), fontSize = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp)
        }
        Text(stringResource(R.string.ml_accounts_intro), fontSize = 14.sp, lineHeight = 21.sp, color = scheme.onSurface)
        if (model.accounts.isNotEmpty()) Card {
            model.accounts.forEachIndexed { i, a ->
                if (i > 0) HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
                Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBox(EuriseIcons.mail(2.2f))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.label, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text(a.email, fontSize = 12.sp, color = scheme.onSurfaceVariant)
                    }
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(ACCOUNT_TINTS[a.tint % ACCOUNT_TINTS.size])))
                    Spacer(Modifier.width(6.dp))
                    // Fuori orario (tavola SpaFuoriOrario): la casella di lavoro aspetta la mattina.
                    val work = a.id in model.offRules.work
                    Chip(stringResource(R.string.ml_off_work), selected = work) {
                        model.changeOff(model.offRules.copy(work = if (work) model.offRules.work - a.id else model.offRules.work + a.id))
                    }
                    Spacer(Modifier.width(6.dp))
                    Chip(stringResource(R.string.ml_sig_chip), selected = a.signature.isNotBlank() || a.shortSignature.isNotBlank()) { firmaDi = a }
                    Spacer(Modifier.width(6.dp))
                    Chip(stringResource(R.string.ml_remove), selected = false) { model.remove(a) }
                }
            }
        }
        if (model.offRules.work.isNotEmpty()) OffHoursCard(model)
        if (model.accounts.isNotEmpty()) RispostaCard(model)
        // Persone e ruoli (tavola InsRuoli): chi è chi, per le proposte e per gli spazi.
        if (model.accounts.isNotEmpty()) Card {
            AddRow(EuriseIcons.person(2.2f), stringResource(eu.eurise.core.insieme.R.string.ins_roles_title), stringResource(R.string.ml_roles_sub)) { roles = true }
        }
        // Stato e assenza (tavola LavStato): la risposta automatica delle caselle di lavoro.
        if (model.accounts.isNotEmpty()) AbsenceCard()
        SectionTitle(stringResource(R.string.ml_add))
        Card {
            AddRow(EuriseIcons.shield(2.2f), stringResource(R.string.ml_add_eu), stringResource(R.string.ml_add_eu_sub)) { linking = "" }
            HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
            AddRow(EuriseIcons.globe(2.2f), stringResource(R.string.ml_add_domain), stringResource(R.string.ml_add_domain_sub)) { linking = "" }
            HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
            // Servizi chiusi: si possono usare, ma in fondo, con valutazione bassa e prima l'avviso.
            AddRow(EuriseIcons.mail(2.2f), stringResource(R.string.ml_add_closed), stringResource(R.string.ml_add_closed_sub)) { warning = true }
        }
        Text(stringResource(R.string.ml_oauth_later), fontSize = 12.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant)
        SectionTitle(stringResource(R.string.ml_privacy))
        Card {
            Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Switch) { model.setBlockImages(!model.blockImages) },
                verticalAlignment = Alignment.CenterVertically) {
                IconBox(EuriseIcons.eye(2.2f))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ml_block_title), fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.ml_block_sub), fontSize = 12.sp, color = scheme.onSurfaceVariant)
                }
                Switch(checked = model.blockImages, onCheckedChange = { model.setBlockImages(it) })
            }
        }
        Text(stringResource(R.string.ml_privacy_note), fontSize = 12.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
    }
    linking?.let { LinkSheet(model, actions, onClose = { linking = null }, onLinked = { linking = null; onBack() }) }
    if (warning) ClosedWarning(onAccept = { warning = false; linking = "" }, onClose = { warning = false })
    if (roles) MailRolesList(model, actions) { roles = false }
    firmaDi?.let { a -> FirmaSheet(model, a) { firmaDi = null } }
}

@Composable
private fun LinkSheet(model: MailModel, actions: MailActions, onClose: () -> Unit, onLinked: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Le caselle arrivate dal backup: la prima è già scritta, basta la password (tavola del backup, 21 novembre).
    val restored = remember { model.restoredAccounts() }
    var email by remember { mutableStateOf(restored.firstOrNull()?.first.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(restored.firstOrNull()?.second.orEmpty()) }
    var working by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Int?>(null) }
    val canKeep = remember { actions.hasPassword() }
    var keep by remember { mutableStateOf(canKeep) }
    val provider = Providers.known(email)
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)).clickable(enabled = !working, onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(scheme.surfaceContainer)
                .pointerInput(Unit) { detectTapGestures { } }.navigationBarsPadding().windowInsetsPadding(WindowInsets.ime)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.ml_link_title), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            if (restored.isNotEmpty()) {
                Text(stringResource(R.string.ml_link_restored), fontSize = 12.5.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant)
                if (restored.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    restored.forEach { (e, n) -> Chip(e, selected = e == email) { email = e; name = n; problem = null } }
                }
            }
            Field(stringResource(R.string.ml_link_email), email, KeyboardType.Email) { email = it; problem = null }
            Field(stringResource(R.string.ml_link_password), password, KeyboardType.Password, secret = true) { password = it; problem = null }
            Field(stringResource(R.string.ml_link_name), name, KeyboardType.Text) { name = it }
            Text(
                if (provider != null) stringResource(R.string.ml_link_known, provider.name, provider.where)
                else stringResource(R.string.ml_link_find),
                fontSize = 12.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant,
            )
            provider?.appPasswordUrl?.let { url ->
                Text(stringResource(R.string.ml_app_password, provider.name), fontSize = 12.5.sp, lineHeight = 18.sp, color = scheme.onSurface)
                Chip(stringResource(R.string.ml_app_password_go, provider.name), selected = false) { actions.openLink(url) }
            }
            // La password anche in Eurise Password (la voce si salva là solo se confermi).
            if (canKeep) Row(Modifier.fillMaxWidth().clickable(role = Role.Switch) { keep = !keep }, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ml_keep_password), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.ml_keep_password_sub), fontSize = 12.sp, lineHeight = 17.sp, color = scheme.onSurfaceVariant)
                }
                Switch(checked = keep, onCheckedChange = { keep = it })
            }
            problem?.let { Text(stringResource(it), fontSize = 13.sp, lineHeight = 19.sp, color = scheme.error) }
            Pill(
                stringResource(if (working) R.string.ml_link_working else R.string.ml_link_go), EuriseIcons.link(2.2f),
                Modifier.fillMaxWidth(), strong = !working && email.isNotBlank() && password.isNotEmpty(),
            ) {
                if (working || email.isBlank() || password.isEmpty()) return@Pill
                working = true
                model.link(email, password, name) { r ->
                    working = false
                    when (r) {
                        is LinkResult.Done -> {
                            if (keep) actions.toPassword(r.account.label, r.account.email, password, "https://" + Providers.domainOf(r.account.email))
                            else actions.askNotifications()
                            onLinked()
                        }
                        is LinkResult.Failed -> problem = r.reason
                    }
                }
            }
        }
    }
}

// --- Pezzi comuni ---

@Composable
internal fun Card(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp), content = content)
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text.uppercase(), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
}

@Composable
internal fun IconBox(icon: ImageVector) {
    Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun AddRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClick = onClick).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBox(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Chip(stringResource(R.string.ml_link), selected = false, onClick = onClick)
    }
}

@Composable
private fun AccountDot(a: Account) {
    Row(
        Modifier.clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(Color(ACCOUNT_TINTS[a.tint % ACCOUNT_TINTS.size])))
        Spacer(Modifier.width(5.dp))
        Text(a.label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Design unico: la scelta è una capsula chiara con il testo in accento, il blu pieno resta all'azione principale.
    Box(
        Modifier.height(32.dp)
            .then(if (selected) Modifier.satin(RoundedCornerShape(16.dp), 4.dp) else Modifier.clip(RoundedCornerShape(16.dp)).background(scheme.onSurface.copy(alpha = 0.05f)))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) scheme.primary else scheme.onSurface, maxLines = 1)
    }
}

/** Pezzo di un foglio unico in un elenco con i propri margini: angoli solo al primo e all'ultimo, una linea tra i pezzi. */
@Composable
private fun Modifier.sheetPiece(index: Int, count: Int): Modifier {
    val top = if (index == 0) 24.dp else 0.dp
    val bottom = if (index == count - 1) 24.dp else 0.dp
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    return fillMaxWidth().satin(RoundedCornerShape(top, top, bottom, bottom), 0.dp).then(
        if (index == 0) Modifier else Modifier.drawBehind { drawLine(line, Offset(66.dp.toPx(), 0f), Offset(size.width, 0f), 1.dp.toPx()) },
    )
}

@Composable
private fun Pill(label: String, icon: ImageVector, modifier: Modifier, strong: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.height(48.dp).then(if (strong) Modifier.accentSatin(RoundedCornerShape(24.dp)) else Modifier.satin(RoundedCornerShape(24.dp), 4.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (strong) scheme.onPrimary else scheme.onSurface, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = if (strong) scheme.onPrimary else scheme.onSurface)
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, label: String, flat: Boolean = false, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(if (flat) 40.dp else 44.dp).then(if (flat) Modifier.clip(CircleShape) else Modifier.satin(CircleShape, 4.dp))
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (flat) scheme.primary else scheme.onSurface, modifier = Modifier.size(19.dp)) }
}

@Composable
private fun SearchField(value: String, hint: String, onChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().height(48.dp).satin(RoundedCornerShape(24.dp), 4.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(EuriseIcons.search(2.3f), null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(hint, fontSize = 14.5.sp, color = scheme.onSurfaceVariant, maxLines = 1)
            BasicTextField(value = value, onValueChange = onChange, singleLine = true,
                textStyle = TextStyle(fontSize = 14.5.sp, color = scheme.onSurface), cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun Field(label: String, value: String, type: KeyboardType, secret: Boolean = false, onChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(scheme.surface).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = scheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = type, autoCorrectEnabled = false),
                visualTransformation = if (secret) secretText(shown) else VisualTransformation.None,
                textStyle = TextStyle(fontSize = 15.sp, color = scheme.onSurface), cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier.weight(1f).padding(top = 2.dp),
            )
            if (secret) SecretEye(shown, Modifier.size(36.dp)) { shown = !shown }
        }
    }
}


/** Prima di collegare un servizio chiuso: cosa vede, dove stanno i dati, come si torna indietro. */
@Composable
private fun ClosedWarning(onAccept: () -> Unit, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)).clickable(onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(scheme.surfaceContainer)
                .pointerInput(Unit) { detectTapGestures { } }.navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ml_closed_title), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.ml_closed_level), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8C2F39))
            }
            Text(stringResource(R.string.ml_closed_explain), fontSize = 13.5.sp, lineHeight = 20.sp)
            Text(stringResource(R.string.ml_closed_alternative), fontSize = 12.5.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(stringResource(R.string.ml_cancel), EuriseIcons.close(2f), Modifier.weight(1f), strong = false, onClick = onClose)
                Pill(stringResource(R.string.ml_closed_go), EuriseIcons.link(2f), Modifier.weight(1f), strong = true, onClick = onAccept)
            }
        }
    }
}

/** Quando torna l'email: stasera, domani mattina, lunedì, tra una settimana. */
@Composable
private fun SnoozeDialog(onDismiss: () -> Unit, onPick: (MailSnooze.When) -> Unit) {
    val fmt = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", java.util.Locale.ITALIAN)
    eu.eurise.core.designsystem.component.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ml_snooze_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MailSnooze.When.entries.forEach { w ->
                    val label = stringResource(when (w) {
                        MailSnooze.When.Evening -> R.string.ml_snooze_evening; MailSnooze.When.Tomorrow -> R.string.ml_snooze_tomorrow
                        MailSnooze.When.Monday -> R.string.ml_snooze_monday; MailSnooze.When.NextWeek -> R.string.ml_snooze_week
                    })
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onPick(w) }.padding(horizontal = 8.dp, vertical = 12.dp)) {
                        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(fmt.format(MailSnooze.at(w)), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onDismiss) { Text(stringResource(R.string.ml_cancel_short)) } },
    )
}

/** Le email rimandate, con l'ora in cui tornano; «Riporta ora» le rimette subito tra le altre. */
@Composable
private fun SnoozedDialog(model: MailModel, onDismiss: () -> Unit) {
    val fmt = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
    eu.eurise.core.designsystem.component.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ml_snoozed_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                model.snoozed.filter { it.until > System.currentTimeMillis() }.forEach { it ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(it.subject.ifBlank { it.from }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(it.from + " · " + fmt.format(java.util.Date(it.until)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Text(stringResource(R.string.ml_snooze_now), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { model.unsnooze(it.key) }.padding(8.dp))
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onDismiss) { Text(stringResource(R.string.ml_close_short)) } },
    )
}
