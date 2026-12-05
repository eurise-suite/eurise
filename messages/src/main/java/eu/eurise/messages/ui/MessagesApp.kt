package eu.eurise.messages.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.RectangleShape
import eu.eurise.core.designsystem.component.FolderTabs
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.contacts.Avatar
import eu.eurise.core.contacts.Contact
import eu.eurise.core.contacts.Contacts
import eu.eurise.core.data.messages.MessageInsights
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.messages.R
import eu.eurise.messages.data.SmsStore
import eu.eurise.messages.data.Thread
import eu.eurise.messages.system.Codes
import java.time.LocalDateTime
import kotlinx.coroutines.launch
import androidx.compose.foundation.combinedClickable
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Che cosa aprire quando arriva un'intenzione da fuori (notifica, sms:, Condividi). */
sealed interface Open {
    /** Solo il numero della conversazione: chi c'è dentro si legge dal database, non da chi la apre. */
    data class Thread(val id: Long) : Open
    data class New(val to: List<String>, val text: String, val attachment: Uri?, val mime: String?) : Open
}

private sealed interface Screen {
    data object List : Screen
    data class Conversation(val threadId: Long, val addresses: kotlin.collections.List<String>, val draft: String = "", val attachment: Uri? = null, val mime: String? = null) : Screen
    data class New(val text: String, val attachment: Uri?, val mime: String?) : Screen
}

/** Una riga dell'elenco con quel che serve a mostrarla. */
private data class Entry(val thread: Thread, val contact: Contact?, val category: MessageInsights.Category, val proposal: MessageInsights.Insight.Event?, val code: String?)

@Composable
fun MessagesApp(open: Open?, onOpened: () -> Unit, refresh: Int, isDefault: Boolean, onBecomeDefault: () -> Unit, onAskPermissions: () -> Unit) {
    val context = LocalContext.current
    var stack by remember { mutableStateOf(listOf<Screen>(Screen.List)) }
    var rows by remember { mutableStateOf<List<Entry>>(emptyList()) }
    var tick by remember { mutableStateOf(0) }

    // Ogni cambio nel database dei messaggi (arrivi, invii) aggiorna l'elenco.
    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { tick++ }
        }
        runCatching { context.contentResolver.registerContentObserver(Uri.parse("content://mms-sms/"), true, observer) }
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    LaunchedEffect(refresh, tick) {
        val threads = SmsStore.threads(context)
        val names = Contacts.names(context, threads.mapNotNull { it.addresses.firstOrNull() })
        val now = LocalDateTime.now()
        rows = threads.map { t ->
            val address = t.addresses.firstOrNull().orEmpty()
            val contact = names[address]
            val last = if (t.unread || t.date > System.currentTimeMillis() - 3 * 86_400_000L) SmsStore.lastIncoming(context, t.id) else null
            val text = last?.body ?: t.snippet
            val category = if (contact != null) MessageInsights.Category.People else MessageInsights.category(address, text)
            val code = MessageInsights.code(text)?.takeIf { last != null && System.currentTimeMillis() - last.date < Codes.MINUTES * 60_000 }
            val proposal = last?.let { MessageInsights.analyze(it.body, now).filterIsInstance<MessageInsights.Insight.Event>().firstOrNull() }
            Entry(t, contact, category, proposal, code)
        }
    }
    LaunchedEffect(open) {
        when (open) {
            is Open.Thread -> {
                val addresses = SmsStore.addresses(context, open.id)
                stack = if (addresses.isEmpty()) listOf(Screen.List) else listOf(Screen.List, Screen.Conversation(open.id, addresses))
            }
            is Open.New -> stack = if (open.to.isNotEmpty()) {
                val id = runCatching { SmsStore.threadId(context, open.to.toSet()) }.getOrDefault(-1L)
                listOf(Screen.List, Screen.Conversation(id, open.to, open.text, open.attachment, open.mime))
            } else listOf(Screen.List, Screen.New(open.text, open.attachment, open.mime))
            null -> return@LaunchedEffect
        }
        onOpened()
    }
    BackHandler(stack.size > 1) { stack = stack.dropLast(1) }

    when (val s = stack.last()) {
        Screen.List -> ListScreen(rows, isDefault, onBecomeDefault, onAskPermissions,
            onOpen = { r: Entry -> stack = stack + Screen.Conversation(r.thread.id, r.thread.addresses) },
            onNew = { stack = stack + Screen.New("", null, null) })
        is Screen.Conversation -> ConversationScreen(s.threadId, s.addresses, s.draft, s.attachment, s.mime, isDefault, tick, onBecomeDefault, onBack = { stack = stack.dropLast(1) })
        is Screen.New -> NewScreen(onBack = { stack = stack.dropLast(1) }, onPick = { to ->
            val id = runCatching { SmsStore.threadId(context, to.toSet()) }.getOrDefault(-1L)
            stack = stack.dropLast(1) + Screen.Conversation(id, to, s.text, s.attachment, s.mime)
        })
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ListScreen(rows: List<Entry>, isDefault: Boolean, onBecomeDefault: () -> Unit, onAskPermissions: () -> Unit, onOpen: (Entry) -> Unit, onNew: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(MessageInsights.Category.People) }
    var query by remember { mutableStateOf("") }
    var settings by remember { mutableStateOf(false) }
    // Pressione lunga su una conversazione: segna come letta, elimina (con conferma), blocca il numero.
    var actionFor by remember { mutableStateOf<Entry?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val permitted = context.checkSelfPermission(android.Manifest.permission.READ_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val codesCount = rows.count { it.category == MessageInsights.Category.Codes && it.thread.unread }
    val shown = rows.filter { r ->
        val q = query.trim().lowercase()
        if (q.isNotEmpty()) (r.contact?.name ?: r.thread.addresses.joinToString()).lowercase().contains(q) || r.thread.snippet.lowercase().contains(q)
        else r.category == tab
    }
    // Ricerca in tutto il testo dei messaggi (non solo nell'ultimo di ogni conversazione), sul telefono.
    var hits by remember { mutableStateOf<List<eu.eurise.messages.data.SmsStore.Hit>>(emptyList()) }
    androidx.compose.runtime.LaunchedEffect(query, permitted) {
        kotlinx.coroutines.delay(250)
        hits = if (permitted && query.trim().length >= 2) eu.eurise.messages.data.SmsStore.search(context, query) else emptyList()
    }
    val freshCode = rows.firstOrNull { it.code != null }
    val sheet = MaterialTheme.colorScheme.surfaceContainerLow
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp)) {
            item(key = "head") {
                Column(Modifier.statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.ms_app_name), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        IconCircle(EuriseIcons.gear(), stringResource(R.string.ms_settings)) { settings = true }
                    }
                    OutlinedTextField(query, { query = it }, placeholder = { Text(stringResource(R.string.ms_search)) }, singleLine = true,
                        leadingIcon = { Icon(EuriseIcons.search(), null, modifier = Modifier.size(18.dp)) }, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth())
                }
            }
            if (!permitted) item(key = "perm") { Banner(stringResource(R.string.ms_need_permissions), stringResource(R.string.ms_allow), onAskPermissions) }
            else if (!isDefault) item(key = "role") { Banner(stringResource(R.string.ms_become_default), stringResource(R.string.ms_become_default_ok), onBecomeDefault) }
            freshCode?.let { r ->
                item(key = "code") {
                    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                            Text("123", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.ms_code_from, r.code.orEmpty(), name(r)), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text(stringResource(if (Codes.enabled(context)) R.string.ms_code_cleanup else R.string.ms_code_kept), fontSize = 12.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Pill(stringResource(R.string.ms_copy)) {
                            eu.eurise.messages.system.copySensitive(context, r.code.orEmpty())
                        }
                    }
                }
            }
            // Persone · Codici e consegne · Avvisi a schedario (tavola SchedarioProve, decisa il 22 novembre): la linguetta
            // aperta e l'elenco sotto sono un foglio solo.
            val tabs = listOf(MessageInsights.Category.People, MessageInsights.Category.Codes, MessageInsights.Category.Alerts)
            item(key = "tabs") {
                FolderTabs(
                    labels = listOf(
                        stringResource(R.string.ms_tab_people),
                        stringResource(R.string.ms_tab_codes) + if (codesCount > 0) " · $codesCount" else "",
                        stringResource(R.string.ms_tab_alerts),
                    ),
                    selected = tabs.indexOf(tab),
                    onSelect = { tab = tabs[it] },
                    sheet = sheet,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 12.dp).fillMaxWidth(),
                )
            }
            itemsIndexed(shown, key = { _, r -> r.thread.id }) { i, r ->
                val last = i == shown.lastIndex
                Box(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                        .background(sheet, if (last) RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp) else RectangleShape)
                        .padding(horizontal = 4.dp).padding(top = if (i == 0) 6.dp else 0.dp, bottom = if (last) 6.dp else 0.dp),
                ) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .combinedClickable(onClick = { onOpen(r) }, onLongClick = { actionFor = r }).padding(horizontal = 12.dp, vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (r.category == MessageInsights.Category.People || r.contact != null) Avatar(name(r), r.contact?.photo, 42.dp)
                    else Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                        Icon(if (r.category == MessageInsights.Category.Codes) EuriseIcons.parcel() else EuriseIcons.bell(), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name(r), fontSize = 15.sp, fontWeight = if (r.thread.unread) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(DateUtils.getRelativeTimeSpanString(r.thread.date, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString(),
                                fontSize = 12.sp, fontWeight = if (r.thread.unread) FontWeight.Bold else FontWeight.Normal,
                                color = if (r.thread.unread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(r.thread.snippet.replace('\n', ' '), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (r.thread.unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                        r.proposal?.let { p ->
                            Text(stringResource(R.string.ms_proposal, when2(p)), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                }
                }
            }
            if (query.isNotBlank() && hits.isNotEmpty()) {
                item(key = "hits-title") {
                    Text(stringResource(R.string.ms_in_messages), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp))
                }
                items(hits.size, key = { i -> "hit-${hits[i].threadId}-${hits[i].date}-$i" }) { i ->
                    val h = hits[i]
                    val r = rows.firstOrNull { it.thread.id == h.threadId }
                    val q = query.trim()
                    val at = h.body.indexOf(q, ignoreCase = true).coerceAtLeast(0)
                    val snippet = (if (at > 30) "…" else "") + h.body.substring((at - 30).coerceAtLeast(0)).replace('\n', ' ')
                    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = r != null) { r?.let(onOpen) }.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Text(r?.let { name(it) } ?: h.address, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(snippet, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (shown.isEmpty() && hits.isEmpty()) item(key = "empty") {
                Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(sheet, RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))) {
                    if (permitted) Text(stringResource(R.string.ms_empty), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
                    else Spacer(Modifier.height(24.dp))
                }
            }
            item(key = "privacy") {
                Text(stringResource(R.string.ms_privacy_note), fontSize = 12.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
            }
        }
        Row(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp).height(56.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.primary)
            .clickable(role = Role.Button, onClick = onNew).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(EuriseIcons.pen(), null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.ms_new), color = MaterialTheme.colorScheme.onPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
    actionFor?.let { r ->
        ModalBottomSheet(onDismissRequest = { actionFor = null }, containerColor = MaterialTheme.colorScheme.background) {
            var confirmDelete by remember { mutableStateOf(false) }
            val single = r.thread.addresses.singleOrNull()
            Column(Modifier.navigationBarsPadding().padding(start = 18.dp, end = 18.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name(r), fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!isDefault) Text(stringResource(R.string.ms_actions_need_default), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (r.thread.unread) SheetAction(stringResource(R.string.ms_mark_read), enabled = isDefault) {
                    scope.launch { SmsStore.markRead(context, r.thread.id); eu.eurise.messages.system.Notifications.cancel(context, r.thread.id) }; actionFor = null
                }
                SheetAction(stringResource(if (confirmDelete) R.string.ms_delete_thread_confirm else R.string.ms_delete_thread), enabled = isDefault, danger = true) {
                    if (!confirmDelete) confirmDelete = true
                    else { scope.launch { SmsStore.deleteThread(context, r.thread.id) }; eu.eurise.messages.system.Notifications.cancel(context, r.thread.id); actionFor = null }
                }
                if (single != null && r.contact == null && single.any(Char::isDigit)) SheetAction(stringResource(R.string.ms_block_number), enabled = isDefault, danger = true) {
                    val ok = runCatching {
                        context.contentResolver.insert(android.provider.BlockedNumberContract.BlockedNumbers.CONTENT_URI,
                            android.content.ContentValues().apply { put(android.provider.BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, single) })
                    }.isSuccess
                    android.widget.Toast.makeText(context, if (ok) R.string.ms_scam_blocked else R.string.ms_scam_block_failed, android.widget.Toast.LENGTH_SHORT).show()
                    actionFor = null
                }
            }
        }
    }
    if (settings) {
        ModalBottomSheet(onDismissRequest = { settings = false }, containerColor = MaterialTheme.colorScheme.background) {
            var cleanup by remember { mutableStateOf(Codes.enabled(context)) }
            Column(Modifier.navigationBarsPadding().padding(start = 18.dp, end = 18.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.ms_settings), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(stringResource(R.string.ms_set_cleanup), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.ms_set_cleanup_d), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(cleanup, onCheckedChange = { cleanup = it; Codes.setEnabled(context, it) })
                }
                if (!isDefault) Pill(stringResource(R.string.ms_become_default_ok), onClick = onBecomeDefault)
            }
        }
    }
}

/** Una voce del foglio della pressione lunga; spenta (grigia) quando Android non la permette. */
@Composable
private fun SheetAction(label: String, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit) {
    Text(label, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold,
        color = when { !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f); danger -> MaterialTheme.colorScheme.error; else -> MaterialTheme.colorScheme.onSurface },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp))
}

@Composable
private fun name(r: Entry): String = r.contact?.name ?: r.thread.addresses.joinToString(", ") { Contacts.format(it) }.ifEmpty { stringResource(R.string.ms_unknown) }

private fun when2(e: MessageInsights.Insight.Event): String {
    val day = e.date.format(DateTimeFormatter.ofPattern("EEEE d", Locale.ITALIAN))
    return e.time?.let { day + " " + it.format(DateTimeFormatter.ofPattern("H:mm")) } ?: day
}

/** Nuovo messaggio: un contatto dalla rubrica o un numero scritto. */
@Composable
private fun NewScreen(onBack: () -> Unit, onPick: (List<String>) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<Contact>>(emptyList()) }
    var numbers by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    LaunchedEffect(Unit) { contacts = Contacts.all(context); numbers = Contacts.firstNumbers(context) }
    val q = query.trim().lowercase()
    val shown = contacts.filter { c -> numbers[c.id] != null && (q.isEmpty() || c.name.lowercase().contains(q) || numbers[c.id]!!.filter(Char::isDigit).contains(q.filter(Char::isDigit).ifEmpty { "§" })) }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.ms_new), onBack) {}
        OutlinedTextField(query, { query = it }, placeholder = { Text(stringResource(R.string.ms_to)) }, singleLine = true, shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp))
        if (q.count(Char::isDigit) >= 3) {
            Row(Modifier.fillMaxWidth().clickable { onPick(listOf(query.trim())) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(EuriseIcons.send(), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.ms_write_to, query.trim()), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.id }) { c ->
                Row(Modifier.fillMaxWidth().clickable { numbers[c.id]?.let { onPick(listOf(it)) } }.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(c.name, c.photo, 40.dp)
                    Column {
                        Text(c.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(numbers[c.id].orEmpty(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Pezzi comuni

@Composable
internal fun TopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconCircle(EuriseIcons.chevronLeft(), stringResource(R.string.ms_back), onClick = onBack)
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
internal fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.clip(RoundedCornerShape(17.dp)).background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(role = Role.Tab, onClick = onClick).padding(horizontal = 13.dp, vertical = 8.dp))
}

@Composable
internal fun Banner(text: String, action: String, onClick: () -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text, fontSize = 13.5.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.weight(1f))
        Pill(action, onClick = onClick)
    }
}

@Composable
internal fun Pill(label: String, light: Boolean = false, onClick: () -> Unit) {
    Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
        color = if (light) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.heightIn(min = 34.dp).clip(RoundedCornerShape(17.dp)).background(if (light) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp))
}

@Composable
internal fun IconCircle(icon: ImageVector, label: String, tint: Color? = null, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = tint ?: MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
    }
}

