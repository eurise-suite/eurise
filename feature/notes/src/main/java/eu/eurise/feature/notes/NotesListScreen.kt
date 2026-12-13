package eu.eurise.feature.notes

import eu.eurise.core.designsystem.component.ground
import eu.eurise.core.designsystem.component.GroundPattern
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import eu.eurise.core.cloud.CloudSync
import eu.eurise.core.data.NoteRepository
import eu.eurise.core.data.NotebookRepository
import eu.eurise.core.data.model.Note
import eu.eurise.core.data.model.NotebookSummary
import eu.eurise.core.designsystem.component.EmptyState
import eu.eurise.core.designsystem.component.LocalDockClearance
import eu.eurise.core.designsystem.component.glass
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.feature.notes.doc.DrawingBlock
import eu.eurise.feature.notes.doc.NoteHtml
import eu.eurise.feature.notes.ui.DrawingThumbnail
import eu.eurise.feature.notes.ui.NotebookPickerSheet
import eu.eurise.feature.notes.ui.inkColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import eu.eurise.core.designsystem.component.FilterPill
import eu.eurise.core.designsystem.component.FilterGroup
import eu.eurise.core.designsystem.component.ActionPill
import eu.eurise.core.designsystem.component.RoundButton
import eu.eurise.core.designsystem.component.ScreenTitle
import eu.eurise.core.designsystem.component.sheetRow
import eu.eurise.core.designsystem.component.satin
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.key
import eu.eurise.core.designsystem.component.SectionLabel
import eu.eurise.feature.notes.lock.NoteLock
import eu.eurise.feature.notes.voice.VoicePlaceSheet
import eu.eurise.feature.notes.voice.VoicePlaces
import eu.eurise.core.designsystem.component.GlassDefaults
import androidx.compose.ui.semantics.contentDescription

/**
 * Elenco delle note con taccuini, ricerca e note fissate in alto.
 * [onOpenNote] riceve l'id della nota (null per una nuova) e il taccuino in cui farla nascere.
 */
@Composable
fun NotesListRoute(
    repository: NoteRepository,
    notebooks: NotebookRepository,
    filterRequest: NotesFilterRequest?,
    onOpenNote: (Long?, Long?) -> Unit,
    onOrganize: () -> Unit,
    /** Nota vocale nuova (microfono sopra il +), nel taccuino aperto. */
    onVoiceNote: (Long?) -> Unit = {},
    /** Il Bilancio, in cima alle Note (tavole approvate il 29 novembre 2026). */
    onBilancio: () -> Unit = {},
) {
    val viewModel = viewModel { NotesListViewModel(repository, notebooks) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.queryText.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(filterRequest) { filterRequest?.let { viewModel.setFilter(it.filter) } }
    val synced = { CloudSync.get(context).requestSoon() }
    NotesListScreen(
        state = state,
        query = query,
        onQueryChange = viewModel::onQueryChange,
        onFilter = viewModel::setFilter,
        onOpenNote = { onOpenNote(it, (state.filter as? NotesFilter.Notebook)?.id) },
        onOrganize = onOrganize,
        onVoiceNote = { onVoiceNote((state.filter as? NotesFilter.Notebook)?.id) },
        onBilancio = onBilancio,
        onTrash = { viewModel.trash(it, synced) },
        onPin = { ids, pinned -> viewModel.setPinned(ids, pinned, synced) },
        onMove = { ids, notebook -> viewModel.moveToNotebook(ids, notebook, synced) },
        onMoveToNew = { ids, name, tint -> viewModel.moveToNewNotebook(ids, name, tint, synced) },
        onShare = { chosen ->
            val text = chosen.joinToString("\n\n") { note -> listOf(note.title, note.body).filter { it.isNotBlank() }.joinToString("\n") }
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            context.startActivity(Intent.createChooser(send, null))
        },
    )
}

@Composable
private fun NotesListScreen(
    state: NotesListState,
    query: String,
    onQueryChange: (String) -> Unit,
    onFilter: (NotesFilter) -> Unit,
    onOpenNote: (Long?) -> Unit,
    onOrganize: () -> Unit,
    onVoiceNote: () -> Unit,
    onBilancio: () -> Unit,
    onTrash: (Set<Long>) -> Unit,
    onPin: (Set<Long>, Boolean) -> Unit,
    onMove: (Set<Long>, Long?) -> Unit,
    onMoveToNew: (Set<Long>, String, String) -> Unit,
    onShare: (List<Note>) -> Unit,
) {
    val haze = remember { HazeState() }
    // Note scelte con la pressione lunga; finché ce n'è una, un tocco sceglie invece di aprire.
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var pickNotebook by remember { mutableStateOf(false) }
    var choosePlace by rememberSaveable { mutableStateOf(false) }
    val visible = state.notes.orEmpty().map { it.id }.toSet()
    if (selected.any { it !in visible } && state.notes != null) selected = selected intersect visible
    BackHandler(enabled = selected.isNotEmpty()) { selected = emptySet() }
    val toggle = { id: Long -> selected = if (id in selected) selected - id else selected + id }
    val tap = { id: Long -> if (selected.isNotEmpty()) toggle(id) else onOpenNote(id) }
    var searching by rememberSaveable { mutableStateOf(false) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // L'elenco parte sotto la testata misurata (titolo, riga di stato, capsula dei filtri): niente sotto la capsula a
    // riposo (prova del proprietario, 13 dicembre 2026).
    var headerPx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val headerTop = if (headerPx > 0) with(density) { headerPx.toDp() } + 6.dp else statusTop + 150.dp
    val books = state.notebooks.associateBy { it.notebook.id }
    val notes = state.notes
    val grouped = query.isBlank() && state.filter == NotesFilter.All
    val today = LocalDate.now()

    val pattern = remember { listOf(EuriseIcons.note(), EuriseIcons.pen(), EuriseIcons.bookmark(), EuriseIcons.book(), EuriseIcons.spark(), EuriseIcons.link(), EuriseIcons.leaf()) }
    Box(Modifier.fillMaxSize().ground()) {
        GroundPattern(pattern, Modifier.matchParentSize())
        LazyColumn(
            modifier = Modifier.fillMaxSize().hazeSource(haze),
            contentPadding = PaddingValues(top = headerTop, bottom = LocalDockClearance.current + GlassDefaults.PillHeight + 24.dp),
        ) {
            when {
                notes == null -> Unit
                notes.isEmpty() && query.isBlank() -> item(key = "empty") {
                    EmptyState(
                        icon = EuriseIcons.note(),
                        title = stringResource(R.string.notes_empty_title),
                        message = stringResource(R.string.notes_empty_message),
                    )
                }
                notes.isEmpty() -> item(key = "no-results") {
                    EmptyState(
                        icon = EuriseIcons.search(),
                        title = stringResource(R.string.notes_no_results_title),
                        message = stringResource(R.string.notes_no_results_message, query.trim()),
                    )
                }
                grouped -> {
                    val pinned = notes.filter { it.pinned }
                    val others = notes.filterNot { it.pinned }
                    if (pinned.isNotEmpty()) {
                        item(key = "h-pinned") { SectionLabel(stringResource(R.string.notes_section_pinned), Modifier.padding(bottom = 10.dp)) }
                        item(key = "pinned") {
                            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(0, 1).forEach { column ->
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        pinned.filterIndexed { i, _ -> i % 2 == column }.forEach { note ->
                                            PinnedCard(note, books[note.notebookId], note.id in selected, onClick = { tap(note.id) }, onLongClick = { toggle(note.id) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (others.isNotEmpty()) {
                        if (pinned.isNotEmpty()) item(key = "h-recent") { SectionLabel(stringResource(R.string.notes_section_recent), Modifier.padding(top = 14.dp, bottom = 10.dp)) }
                        itemsIndexed(others, key = { _, n -> n.id }) { i, note ->
                            NoteRow(note, books[note.notebookId], today, note.id in selected, onClick = { tap(note.id) }, onLongClick = { toggle(note.id) }, modifier = Modifier.animateItem(), index = i, count = others.size)
                        }
                    }
                }
                else -> itemsIndexed(notes, key = { _, n -> n.id }) { i, note ->
                    NoteRow(note, books[note.notebookId], today, note.id in selected, onClick = { tap(note.id) }, onLongClick = { toggle(note.id) }, modifier = Modifier.animateItem(), index = i, count = notes.size)
                }
            }
        }

        // Testata satinata con titolo, ricerca e taccuini.
        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { headerPx = it.height }
                // Testata piena: quello che scorre sotto non deve trasparire (prova del proprietario, 13 dicembre 2026).
                .glass(haze, RoundedCornerShape(0.dp), elevation = 0.dp, solid = true)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (selected.isNotEmpty()) {
                val chosen = notes.orEmpty().filter { it.id in selected }
                val allPinned = chosen.isNotEmpty() && chosen.all { it.pinned }
                val clear = { selected = emptySet() }
                Row(Modifier.padding(start = 4.dp, end = 8.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = clear) {
                        Icon(EuriseIcons.close(), contentDescription = stringResource(R.string.notes_selection_clear), modifier = Modifier.size(20.dp))
                    }
                    Text(
                        pluralStringResource(R.plurals.notes_selected, selected.size, selected.size),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onPin(selected, !allPinned); clear() }) {
                        Icon(EuriseIcons.pin(), contentDescription = stringResource(if (allPinned) R.string.notes_unpin else R.string.notes_pin), modifier = Modifier.size(21.dp))
                    }
                    IconButton(onClick = { pickNotebook = true }) {
                        Icon(EuriseIcons.notebook(), contentDescription = stringResource(R.string.notes_notebook_choose), modifier = Modifier.size(21.dp))
                    }
                    IconButton(onClick = { onShare(chosen); clear() }) {
                        Icon(EuriseIcons.share(), contentDescription = stringResource(R.string.notes_share), modifier = Modifier.size(21.dp))
                    }
                    IconButton(onClick = { onTrash(selected); clear() }) {
                        Icon(EuriseIcons.trash(), contentDescription = stringResource(R.string.notes_trash), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(21.dp))
                    }
                }
            } else if (searching) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                Row(Modifier.padding(start = 16.dp, end = 4.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text(stringResource(R.string.notes_search)) },
                        leadingIcon = { Icon(EuriseIcons.search(), contentDescription = null, modifier = Modifier.size(20.dp)) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier.weight(1f).focusRequester(focus),
                    )
                    IconButton(onClick = { onQueryChange(""); searching = false }) {
                        Icon(EuriseIcons.close(), contentDescription = stringResource(R.string.notes_search_clear), modifier = Modifier.size(20.dp))
                    }
                }
            } else {
                val all = notes.orEmpty()
                val pinnedCount = all.count { it.pinned }
                val status = if (notes == null) null else listOfNotNull(
                    pluralStringResource(R.plurals.notes_count, all.size, all.size),
                    pluralStringResource(R.plurals.notes_count_pinned, pinnedCount, pinnedCount).takeIf { pinnedCount > 0 },
                ).joinToString(" · ")
                ScreenTitle(stringResource(R.string.notes_title), status) {
                    RoundButton(EuriseIcons.search(), stringResource(R.string.notes_search), onClick = { searching = true })
                    RoundButton(EuriseIcons.notebook(), stringResource(R.string.notes_organize), onClick = onOrganize)
                }
            }
            FilterChips(state.filter, state.notebooks, onFilter, onBilancio)
        }

        // Microfono sopra il + della barra (tavola NoteVocaleEntra): tocco breve registra nel posto preferito, tenuto
        // premuto chiede dove salvare l'audio e poi registra.
        // Senza la barra (per esempio mentre si passa alla nota) il microfono non si mostra: il margine sarebbe negativo.
        val dock = LocalDockClearance.current
        if (selected.isEmpty() && dock > GlassDefaults.BottomMargin) VoiceNoteButton(
            haze = haze,
            onRecord = onVoiceNote,
            onChoose = { choosePlace = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = GlassDefaults.SideMargin, bottom = (dock - GlassDefaults.BottomMargin + 12.dp).coerceAtLeast(0.dp)),
        )
    }

    if (choosePlace) {
        val context = LocalContext.current
        VoicePlaceSheet(
            current = VoicePlaces.preferred(context),
            onChoose = { place ->
                VoicePlaces.setPreferred(context, place)
                choosePlace = false
                onVoiceNote()
            },
            onDismiss = { choosePlace = false },
        )
    }

    if (pickNotebook) {
        val close = { pickNotebook = false; selected = emptySet() }
        NotebookPickerSheet(
            notebooks = state.notebooks,
            selected = null,
            onPick = { onMove(selected, it); close() },
            onCreate = { name, tint -> onMoveToNew(selected, name, tint); close() },
            onDismiss = { pickNotebook = false },
        )
    }
}

/** Il tondo satinato del microfono, grande come il + che gli sta sotto. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VoiceNoteButton(haze: HazeState, onRecord: () -> Unit, onChoose: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.notes_voice_new)
    val chooseLabel = stringResource(R.string.notes_voice_where_title)
    Box(
        modifier
            .size(GlassDefaults.PillHeight)
            .glass(haze, CircleShape)
            .combinedClickable(onClick = onRecord, onLongClick = onChoose, onLongClickLabel = chooseLabel)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(EuriseIcons.mic(), contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(23.dp))
    }
}

/** Fondo, bordo e gesti di una nota nell'elenco: pressione lunga per sceglierla. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.noteCard(shape: RoundedCornerShape, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit): Modifier {
    val scheme = MaterialTheme.colorScheme
    return (if (selected) clip(shape).background(scheme.primaryContainer).border(2.dp, scheme.primary, shape) else satin(shape))
        .semantics { this.selected = selected }
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
}

@Composable
private fun FilterChips(filter: NotesFilter, notebooks: List<NotebookSummary>, onFilter: (NotesFilter) -> Unit, onBilancio: () -> Unit) {
    val ink = inkColors()
    // Design unico (tavola F2 · Note): taccuini in una capsula, il Bilancio a parte sulla destra.
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        FilterGroup(Modifier.weight(1f, fill = false)) {
            FilterPill(stringResource(R.string.notes_filter_all), null, filter == NotesFilter.All) { onFilter(NotesFilter.All) }
            if (filter == NotesFilter.Pinned) {
                FilterPill(stringResource(R.string.notes_section_pinned), null, true, closable = true) { onFilter(NotesFilter.All) }
            }
            if (filter is NotesFilter.Tag) {
                FilterPill("#${filter.tag}", null, true, closable = true) { onFilter(NotesFilter.All) }
            }
            notebooks.forEach { s ->
                key(s.notebook.id) {
                    val selected = filter == NotesFilter.Notebook(s.notebook.id)
                    FilterPill(s.notebook.name, ink.dot(s.notebook.tint), selected) {
                        onFilter(if (selected) NotesFilter.All else NotesFilter.Notebook(s.notebook.id))
                    }
                }
            }
        }
        ActionPill("€ " + stringResource(R.string.notes_bilancio), onBilancio, Modifier.padding(start = 8.dp))
    }
}

/** Avanzamento degli elenchi di controllo di una nota, letto dall'HTML: (fatte, totali). */
private fun checklistProgress(note: Note): Pair<Int, Int>? {
    if (note.content.isBlank()) return null
    val all = CHECK.findAll(note.content).map { it.groupValues[1] == "true" }.toList()
    return if (all.isEmpty()) null else all.count { it } to all.size
}

private val CHECK = Regex("""data-checked="(true|false)"""")

private fun Note.heading(): String = title.ifBlank { body.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() }

private fun Note.snippet(): String {
    val text = if (title.isBlank()) body.substringAfter(heading(), "") else body
    return text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" · ")
}

@Composable
private fun PinnedCard(note: Note, book: NotebookSummary?, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val ink = inkColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .noteCard(RoundedCornerShape(20.dp), selected, onClick, onLongClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        book?.let {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(ink.dot(it.notebook.tint)))
                Text(it.notebook.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Text(
            note.heading().ifBlank { stringResource(if (NoteLock.isLocked(note)) R.string.notes_locked else R.string.notes_untitled) },
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 20.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (NoteLock.isLocked(note)) LockedLine()
        val snippet = note.snippet()
        if (snippet.isNotEmpty()) {
            Text(snippet, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        val drawing = remember(note.content) {
            if ("data-eurise=\"drawing\"" in note.content) {
                var n = 0L
                NoteHtml.read(note.content) { ++n }.firstOrNull { it is DrawingBlock } as? DrawingBlock
            } else null
        }
        drawing?.let { DrawingThumbnail(it) }
        if (note.hasConflict) ConflictBadge()
        checklistProgress(note)?.let { (done, total) -> Progress(done, total) }
    }
}

/** Riga delle note bloccate nell'elenco: lucchetto e «Testo nascosto». */
@Composable
private fun LockedLine() {
    val color = MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(EuriseIcons.lock(), contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.notes_locked_preview), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

@Composable
private fun Progress(done: Int, total: Int) {
    val color = if (done == total) MaterialTheme.colorScheme.onSurfaceVariant else inkColors().text("Salvia")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(EuriseIcons.check(), contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.notes_progress, done, total), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteRow(
    note: Note,
    book: NotebookSummary?,
    today: LocalDate,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    val ink = inkColors()
    val scheme = MaterialTheme.colorScheme
    // Design unico (tavola F2 · Note): un solo foglio, una riga per nota, con la barretta del taccuino a sinistra.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .sheetRow(index, count, dividerStart = 32.dp)
            .then(if (selected) Modifier.background(scheme.primaryContainer) else Modifier)
            .semantics { this.selected = selected }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .heightIn(min = 60.dp)
            .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(book?.let { ink.dot(it.notebook.tint) } ?: scheme.outlineVariant),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Titolo e puntina insieme a sinistra (la puntina subito dopo il titolo), l'ora a destra.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        note.heading().ifBlank { stringResource(if (NoteLock.isLocked(note)) R.string.notes_locked else R.string.notes_untitled) },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (note.pinned) Icon(
                        EuriseIcons.pin(),
                        contentDescription = stringResource(R.string.notes_pinned),
                        tint = scheme.primary,
                        modifier = Modifier.padding(start = 5.dp).size(13.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(shortTime(note.updatedAt, today), fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
            if (NoteLock.isLocked(note)) LockedLine()
            val snippet = note.snippet()
            if (snippet.isNotEmpty()) {
                Text(snippet, fontSize = 13.sp, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val progress = checklistProgress(note)
            if (note.hasConflict) ConflictBadge()
            if (progress != null) Progress(progress.first, progress.second)
        }
    }
}

@Composable
private fun shortTime(millis: Long, today: LocalDate): String {
    val time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val day = time.toLocalDate()
    return when (day) {
        today -> time.format(DateTimeFormatter.ofPattern("H:mm"))
        today.minusDays(1) -> stringResource(R.string.notes_yesterday)
        else -> time.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }
}

/** Segno delle note cambiate in due posti, in attesa di una scelta. */
@Composable
private fun ConflictBadge() {
    Text(
        stringResource(R.string.notes_conflict_badge),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = inkColors().text("Borgogna"),
    )
}
