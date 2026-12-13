package eu.eurise.feature.notes.meeting

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.statusBarsPadding
import eu.eurise.core.designsystem.component.RoundButton
import eu.eurise.core.designsystem.component.ground

import eu.eurise.core.designsystem.component.EuriseMenu
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import eu.eurise.core.designsystem.component.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import eu.eurise.core.designsystem.component.ModalBottomSheet
import eu.eurise.core.designsystem.component.OutlinedButton
import eu.eurise.core.designsystem.component.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import eu.eurise.core.data.EuriseData
import eu.eurise.core.data.meetings.MeetingActions
import eu.eurise.core.data.meetings.MeetingStore
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.feature.notes.R
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * La riunione di un'occorrenza di un evento: presenti da toccare, ordine del giorno da spuntare, appunti.
 * Alla chiusura le righe con @persona e una data diventano attività collegate all'evento.
 */
@Composable
fun MeetingRoute(
    data: EuriseData,
    eventId: Long,
    beginMillis: Long,
    onClose: () -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val context = LocalContext.current
    val labels = MeetingLabels(
        people = stringResource(R.string.meeting_people),
        absent = stringResource(R.string.meeting_absent),
        agenda = stringResource(R.string.meeting_agenda),
        notes = stringResource(R.string.meeting_notes),
        actions = stringResource(R.string.meeting_actions),
    )
    val viewModel = viewModel(key = "meeting:$eventId:$beginMillis") {
        MeetingViewModel(
            data, MeetingStore(context), labels, eventId, beginMillis,
            taskNote = { title -> context.getString(R.string.meeting_task_note, title) },
            personList = { name -> context.getString(R.string.meeting_person_list, name) },
            appContext = context.applicationContext,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val close = { viewModel.flush(onClose) }
    BackHandler(onBack = close)
    MeetingScreen(
        state = state,
        onClose = close,
        onTogglePerson = viewModel::togglePerson,
        onAddPerson = viewModel::addPerson,
        onRemovePerson = viewModel::removePerson,
        onToggleAgenda = viewModel::toggleAgenda,
        onAddAgenda = viewModel::addAgenda,
        onRemoveAgenda = viewModel::removeAgenda,
        onNotes = viewModel::onNotes,
        onCloseMeeting = { chosen -> viewModel.close(chosen) },
        assigneeFor = { viewModel.assigneeFor(it)?.let { a -> a.name.ifBlank { a.email } } },
        onShare = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, state.title)
                .putExtra(Intent.EXTRA_TEXT, viewModel.summary())
            runCatching { context.startActivity(Intent.createChooser(send, null)) }
        },
        onOpenNote = { viewModel.noteId(onOpenNote) },
    )
}

private val DueFormat = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun MeetingScreen(
    state: MeetingState,
    onClose: () -> Unit,
    onTogglePerson: (String) -> Unit,
    onAddPerson: (String) -> Unit,
    onRemovePerson: (String) -> Unit,
    onToggleAgenda: (Int) -> Unit,
    onAddAgenda: (String) -> Unit,
    onRemoveAgenda: (Int) -> Unit,
    onNotes: (String) -> Unit,
    onCloseMeeting: (List<MeetingActions.Action>) -> Unit,
    onShare: () -> Unit,
    onOpenNote: () -> Unit,
    assigneeFor: (MeetingActions.Action) -> String? = { null },
) {
    var menu by remember { mutableStateOf(false) }
    var closing by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.ground(),
        topBar = {
            // Testata della suite (tavola F2): Chiudi tondo, titolo sul fondo, azioni tonde.
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RoundButton(EuriseIcons.close(), stringResource(R.string.meeting_close_screen), onClick = onClose, size = 40.dp, iconSize = 18.dp)
                Column(Modifier.weight(1f)) {
                    Text(state.title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.meeting_label), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.loaded && !state.missing) RoundButton(EuriseIcons.share(), stringResource(R.string.meeting_share), onClick = onShare, size = 40.dp, iconSize = 18.dp)
                Box {
                    RoundButton(EuriseIcons.more(), stringResource(R.string.meeting_more), onClick = { menu = true }, size = 40.dp, iconSize = 18.dp)
                    EuriseMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.meeting_open_note)) }, onClick = { menu = false; onOpenNote() })
                    }
                }
            }
        },
    ) { padding ->
        if (!state.loaded) return@Scaffold
        if (state.missing) {
            Text(
                stringResource(R.string.meeting_missing),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(padding).padding(24.dp),
            )
            return@Scaffold
        }
        val content = state.content
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (content.intro.isNotBlank()) {
                Text(content.intro, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SectionTitle(stringResource(R.string.meeting_people))
            if (content.people.isEmpty()) Hint(stringResource(R.string.meeting_people_empty))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                content.people.forEach { person ->
                    var personMenu by remember(person.name) { mutableStateOf(false) }
                    androidx.compose.foundation.layout.Box {
                        // Un tocco segna la presenza, una pressione lunga apre "Togli".
                        androidx.compose.material3.Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                            color = if (person.present) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            border = if (person.present) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.combinedClickable(onClick = { onTogglePerson(person.name) }, onLongClick = { personMenu = true }),
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (person.present) {
                                    Icon(EuriseIcons.check(), null, Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                }
                                Text(person.name, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        EuriseMenu(expanded = personMenu, onDismissRequest = { personMenu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.meeting_remove_person)) }, onClick = { personMenu = false; onRemovePerson(person.name) })
                        }
                    }
                }
            }
            AddField(stringResource(R.string.meeting_add_person), KeyboardCapitalization.Words, onAddPerson)

            SectionTitle(stringResource(R.string.meeting_agenda))
            content.agenda.forEachIndexed { index, item ->
                var itemMenu by remember(index, item.text) { mutableStateOf(false) }
                androidx.compose.foundation.layout.Box {
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(onClick = { onToggleAgenda(index) }, onLongClick = { itemMenu = true }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = item.done, onCheckedChange = { onToggleAgenda(index) })
                        Text(
                            item.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    EuriseMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.meeting_remove_item)) }, onClick = { itemMenu = false; onRemoveAgenda(index) })
                    }
                }
            }
            AddField(stringResource(R.string.meeting_add_item), KeyboardCapitalization.Sentences, onAddAgenda)

            SectionTitle(stringResource(R.string.meeting_notes))
            OutlinedTextField(
                value = content.notes,
                onValueChange = onNotes,
                placeholder = { Text(stringResource(R.string.meeting_notes_hint)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
            )
            if (state.pending.isNotEmpty()) {
                Hint(pluralStringResource(R.plurals.meeting_pending, state.pending.size, state.pending.size))
            }

            if (content.actions.isNotEmpty()) {
                SectionTitle(stringResource(R.string.meeting_actions))
                // Per ciascuna: a chi è affidata e come va (tavola CollRiunione), dalle Attività.
                content.actions.forEach { action ->
                    val task = action.taskId?.let { state.tasks[it] }
                    val c = task?.collab
                    Column {
                        Text("– " + action.title, style = MaterialTheme.typography.bodyLarge)
                        if (task != null && c != null && c.assigned) {
                            val step = c.step(task.done) ?: eu.eurise.core.data.model.Handoff.Assigned
                            Text(
                                stringResource(R.string.meeting_assigned_state, (c.assignee ?: c.assigneeEmail.orEmpty()).substringBefore(' '), stringResource(stepText(step))),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.size(4.dp))
            when {
                !state.closed -> Button(onClick = { closing = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.meeting_end))
                }
                state.pending.isNotEmpty() -> OutlinedButton(onClick = { closing = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.meeting_add_actions))
                }
            }
            Spacer(Modifier.navigationBarsPadding().size(24.dp))
        }
    }

    if (closing) {
        CloseSheet(
            assigneeFor = assigneeFor,
            pending = state.pending,
            onDismiss = { closing = false },
            onConfirm = { chosen -> closing = false; onCloseMeeting(chosen) },
            onShare = onShare,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloseSheet(
    assigneeFor: (MeetingActions.Action) -> String?,
    pending: List<MeetingActions.Action>,
    onDismiss: () -> Unit,
    onConfirm: (List<MeetingActions.Action>) -> Unit,
    onShare: () -> Unit,
) {
    val skipped = remember(pending) { mutableStateListOf<Int>() }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.meeting_end_title), style = MaterialTheme.typography.titleLarge)
            if (pending.isEmpty()) {
                Hint(stringResource(R.string.meeting_end_none))
            } else {
                Hint(stringResource(R.string.meeting_end_message))
                pending.forEach { action ->
                    val on = action.line !in skipped
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = on, onCheckedChange = { if (on) skipped += action.line else skipped -= action.line })
                        Column {
                            Text(action.title, style = MaterialTheme.typography.bodyLarge)
                            val to = assigneeFor(action)?.substringBefore(' ')
                            val due = action.due.format(DueFormat) + (action.time?.let { " · $it" } ?: "") +
                                " · " + (to?.let { stringResource(R.string.meeting_to_person, it) } ?: stringResource(R.string.meeting_to_you))
                            Text(due, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onShare) { Text(stringResource(R.string.meeting_share)) }
                Spacer(Modifier.weight(1f))
                val assigning = pending.any { it.line !in skipped && assigneeFor(it) != null }
                Button(onClick = { onConfirm(pending.filter { it.line !in skipped }) }) {
                    Text(stringResource(when {
                        pending.isEmpty() -> R.string.meeting_end_confirm_empty
                        assigning -> R.string.meeting_assign_all
                        else -> R.string.meeting_end_confirm
                    }))
                }
            }
            if (pending.any { assigneeFor(it) != null }) Hint(stringResource(R.string.meeting_assign_hint))
        }
    }
}

private fun stepText(step: eu.eurise.core.data.model.Handoff): Int = when (step) {
    eu.eurise.core.data.model.Handoff.Assigned -> R.string.meeting_step_assigned
    eu.eurise.core.data.model.Handoff.Seen -> R.string.meeting_step_seen
    eu.eurise.core.data.model.Handoff.Started -> R.string.meeting_step_started
    eu.eurise.core.data.model.Handoff.Done -> R.string.meeting_step_done
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))

@Composable
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun AddField(placeholder: String, capitalization: KeyboardCapitalization, onAdd: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val submit = { if (text.isNotBlank()) { onAdd(text); text = "" } }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = { Text(placeholder) },
        singleLine = true,
        trailingIcon = if (text.isNotBlank()) ({ IconButton(onClick = submit) { Icon(EuriseIcons.plus(), contentDescription = placeholder) } }) else null,
        keyboardOptions = KeyboardOptions(capitalization = capitalization, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        modifier = Modifier.fillMaxWidth(),
    )
}
