package eu.eurise.feature.calendar

import androidx.compose.foundation.layout.statusBarsPadding
import eu.eurise.core.designsystem.component.EuriseMenu
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import eu.eurise.core.designsystem.component.AlertDialog
import eu.eurise.core.designsystem.component.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import eu.eurise.core.designsystem.component.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import eu.eurise.core.designsystem.component.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import eu.eurise.core.data.calendar.CalendarRepository
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.designsystem.theme.CalendarTint
import eu.eurise.core.designsystem.theme.colors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.runtime.remember
import eu.eurise.core.designsystem.component.rememberCaretInView
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Nuovo appuntamento o modifica di uno esistente.
 *
 * @param eventId e [beginMillis]: l'occorrenza da aprire; nulli per un appuntamento nuovo.
 * @param startMillis inizio proposto per un appuntamento nuovo.
 */
@Composable
fun EventEditorRoute(
    repository: CalendarRepository,
    eventId: Long?,
    beginMillis: Long?,
    startMillis: Long?,
    onClose: () -> Unit,
    linked: @Composable (eventId: Long, title: String) -> Unit = { _, _ -> },
    onMeeting: ((eventId: Long, beginMillis: Long) -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val viewModel = viewModel {
        EventEditorViewModel(repository, eventId, beginMillis, startMillis, trash = eu.eurise.core.data.EuriseData.create(context).trash)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val localName = stringResource(R.string.cal_local_name)
    // Le persone scelte dai suggerimenti mentre si scrive il titolo: si collegano all'appuntamento quando si salva.
    val picked = eu.eurise.core.links.rememberPickedPeople()
    BackHandler(onBack = onClose)
    EventEditorScreen(
        state = state,
        onTitle = viewModel::onTitle,
        onLocation = viewModel::onLocation,
        onDescription = viewModel::onDescription,
        onAllDay = viewModel::onAllDay,
        onCalendar = viewModel::onCalendar,
        onStartDate = viewModel::onStartDate,
        onStartTime = viewModel::onStartTime,
        onEndDate = viewModel::onEndDate,
        onEndTime = viewModel::onEndTime,
        onCreateLocal = { viewModel.createLocalCalendar(localName, CalendarTint.BluNotte.light.toArgb()) },
        onSave = {
            val title = state.title
            viewModel.save(onClose) { id ->
                picked.linkAll(eu.eurise.core.data.EuriseData.create(context).links, eu.eurise.core.data.model.LinkRef.event(id), title)
            }
        },
        onDelete = { viewModel.delete(onClose) },
        onClose = onClose,
        linked = { if (eventId != null) linked(eventId, state.title) },
        onMeeting = if (eventId != null && beginMillis != null && onMeeting != null) ({ onMeeting(eventId, beginMillis) }) else null,
        picked = picked,
        onInvite = viewModel::addInvitee,
        onUninvite = viewModel::removeInvitee,
    )
}

private val DateChip = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventEditorScreen(
    state: EventEditorState,
    onTitle: (String) -> Unit,
    onLocation: (String) -> Unit,
    onDescription: (String) -> Unit,
    onAllDay: (Boolean) -> Unit,
    onCalendar: (Long) -> Unit,
    onStartDate: (LocalDate) -> Unit,
    onStartTime: (LocalTime) -> Unit,
    onEndDate: (LocalDate) -> Unit,
    onEndTime: (LocalTime) -> Unit,
    onCreateLocal: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    linked: @Composable () -> Unit = {},
    onMeeting: (() -> Unit)? = null,
    picked: eu.eurise.core.links.PickedPeople? = null,
    onInvite: (String, String) -> Unit = { _, _ -> },
    onUninvite: (String) -> Unit = {},
) {
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val editable = !state.readOnly
    Scaffold(
        topBar = {
            // Design unico: Chiudi tondo accanto al titolo, sul fondo comune.
            eu.eurise.core.designsystem.component.ScreenTitle(
                stringResource(
                    when {
                        state.readOnly -> R.string.cal_event_details
                        state.isNew -> R.string.cal_new_event
                        else -> R.string.cal_edit_event
                    }
                ),
                null,
                Modifier.statusBarsPadding().padding(top = 8.dp, bottom = 4.dp),
                leading = { eu.eurise.core.designsystem.component.RoundButton(EuriseIcons.close(), stringResource(R.string.cal_close), onClick = onClose) },
            )
        },
        // Salva ed Elimina in fondo, fermi e sempre a portata di pollice (richiesta del proprietario, 29 novembre 2026:
        // Elimina stava in fondo al modulo, a sinistra, raggiungibile solo scorrendo tutto). Stessa larghezza; Salva dal
        // lato della mano. Eliminare chiede sempre conferma.
        bottomBar = {
            if (editable) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val leftHanded = remember { context.getSharedPreferences("eurise_launcher", android.content.Context.MODE_PRIVATE).getBoolean("left_handed", false) }
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val save: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                            Button(
                                onClick = onSave,
                                enabled = state.loaded && !state.busy && state.calendarId != null,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text(stringResource(R.string.cal_save)) }
                        }
                        val delete: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                            OutlinedButton(
                                onClick = { confirmDelete = true },
                                enabled = !state.busy,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text(stringResource(R.string.cal_delete), color = MaterialTheme.colorScheme.error) }
                        }
                        val canDelete = state.loaded && !state.isNew
                        if (leftHanded) { save(); if (canDelete) delete() } else { if (canDelete) delete(); save() }
                    }
                }
            }
        },
    ) { padding ->
        if (!state.loaded) return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PlainField(
                value = state.title,
                onValueChange = onTitle,
                placeholder = stringResource(R.string.cal_field_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                enabled = editable,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            // Scrivendo «con Ma» o «@Ma» compaiono i contatti del telefono (tavola AgeScrivi).
            if (editable && picked != null) {
                eu.eurise.core.links.ContactSuggestions(
                    text = state.title,
                    caret = state.title.length,
                    onText = { text, _ -> onTitle(text) },
                    picked = picked,
                    keepAt = false,
                    byName = true,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            state.error?.let { err ->
                Text(
                    stringResource(
                        when (err) {
                            EditorError.Title -> R.string.cal_error_title
                            EditorError.End -> R.string.cal_error_end
                            EditorError.Save -> R.string.cal_error_save
                        }
                    ),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            FieldCard {
                FieldRow(stringResource(R.string.cal_field_all_day)) {
                    Switch(checked = state.allDay, onCheckedChange = onAllDay, enabled = editable)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FieldRow(stringResource(R.string.cal_field_start)) {
                    Chip(state.startDate.format(DateChip), editable) { picking = "startDate" }
                    if (!state.allDay) Chip(state.startTime.format(TimeFormat), editable) { picking = "startTime" }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FieldRow(stringResource(R.string.cal_field_end)) {
                    Chip(state.endDate.format(DateChip), editable) { picking = "endDate" }
                    if (!state.allDay) Chip(state.endTime.format(TimeFormat), editable) { picking = "endTime" }
                }
            }

            if (state.calendars.none { it.writable } && editable) {
                FieldCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.cal_no_calendar_title), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.cal_no_calendar_message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = onCreateLocal) { Text(stringResource(R.string.cal_create_local)) }
                    }
                }
            }

            FieldCard {
                CalendarPicker(state, editable, onCalendar)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PlainField(
                    value = state.location,
                    onValueChange = onLocation,
                    placeholder = stringResource(R.string.cal_field_location),
                    style = MaterialTheme.typography.bodyLarge,
                    enabled = editable,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PlainField(
                    value = state.description,
                    onValueChange = onDescription,
                    placeholder = stringResource(R.string.cal_field_notes),
                    style = MaterialTheme.typography.bodyLarge,
                    enabled = editable,
                    singleLine = false,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp).heightIn(min = 48.dp),
                )
            }

            Invitees(state, editable, onInvite, onUninvite)

            if (!state.isNew && !state.allDay && onMeeting != null) {
                OutlinedButton(onClick = onMeeting, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Icon(EuriseIcons.note(), contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.cal_meeting_note), modifier = Modifier.padding(start = 8.dp))
                }
            }

            if (!state.isNew) linked()

            Text(
                stringResource(
                    when {
                        state.recurring -> R.string.cal_recurring_note
                        state.readOnly -> R.string.cal_readonly_note
                        state.selectedCalendar?.local == true -> R.string.cal_local_note
                        else -> R.string.cal_sync_note
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )

        }
    }

    when (picking) {
        "startDate" -> DateDialog(state.startDate, { onStartDate(it); picking = null }) { picking = null }
        "endDate" -> DateDialog(state.endDate, { onEndDate(it); picking = null }) { picking = null }
        "startTime" -> TimeDialog(state.startTime, { onStartTime(it); picking = null }) { picking = null }
        "endTime" -> TimeDialog(state.endTime, { onEndTime(it); picking = null }) { picking = null }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.cal_delete_title)) },
            text = { Text(stringResource(R.string.cal_delete_message)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text(stringResource(R.string.cal_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cal_cancel)) } },
        )
    }
}

@Composable
private fun FieldCard(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) { Column { content() } }
}

@Composable
private fun FieldRow(label: String, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun Chip(text: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

@Composable
private fun CalendarPicker(state: EventEditorState, enabled: Boolean, onCalendar: (Long) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val selected = state.selectedCalendar
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(enabled = enabled) { open = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (selected != null) {
                Box(Modifier.size(10.dp).background(CalendarTint.nearest(selected.color).colors().dot, CircleShape))
                Text(selected.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(selected.accountName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.cal_field_calendar), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        EuriseMenu(expanded = open, onDismissRequest = { open = false }) {
            state.calendars.filter { it.writable }.forEach { cal ->
                DropdownMenuItem(
                    text = { Text(cal.name) },
                    leadingIcon = { Box(Modifier.size(10.dp).background(CalendarTint.nearest(cal.color).colors().dot, CircleShape)) },
                    onClick = { onCalendar(cal.id); open = false },
                )
            }
        }
    }
}

@Composable
private fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    style: TextStyle,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) {
    val color = MaterialTheme.colorScheme.onSurface
    // Il cursore resta in vista sopra la tastiera anche quando il testo si allunga.
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (field.text == value) field else TextFieldValue(value, TextRange(value.length))
    val caret = rememberCaretInView()
    var focused by remember { mutableStateOf(false) }
    caret.Follow(focused, shown.text, shown.selection.end)
    BasicTextField(
        value = shown,
        onValueChange = { field = it; if (it.text != value) onValueChange(it.text) },
        enabled = enabled,
        singleLine = singleLine,
        textStyle = style.copy(color = color),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        onTextLayout = caret::onLayout,
        modifier = modifier.fillMaxWidth().then(caret.modifier).onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            if (value.isEmpty()) Text(placeholder, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
            inner()
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // Il selettore lavora in millisecondi UTC a mezzanotte.
    val picker = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                picker.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
            }) { Text(stringResource(R.string.cal_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cal_cancel)) } },
    ) { DatePicker(state = picker) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val picker = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(LocalTime.of(picker.hour, picker.minute)) }) { Text(stringResource(R.string.cal_ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cal_cancel)) } },
        text = { TimePicker(state = picker) },
    )
}


/**
 * Gli invitati dell'appuntamento («Condividi con…», collaborazione rapida): si scrive un nome o un'email, i contatti del
 * telefono con un'email si propongono; il calendario sincronizzato (Murena, Nextcloud) manda l'invito e l'appuntamento
 * nasce nel loro calendario. In un calendario solo sul telefono gli inviti non partono: lo si dice.
 */
@Composable
private fun Invitees(state: EventEditorState, editable: Boolean, onInvite: (String, String) -> Unit, onUninvite: (String) -> Unit) {
    if (!editable && state.invitees.isEmpty()) return
    val context = androidx.compose.ui.platform.LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var who by rememberSaveable { mutableStateOf("") }
    var hints by remember { mutableStateOf(emptyList<eu.eurise.core.links.MailContact>()) }
    androidx.compose.runtime.LaunchedEffect(who) {
        kotlinx.coroutines.delay(200)
        hints = eu.eurise.core.links.searchEmails(context, who)
    }
    val local = state.selectedCalendar?.local == true
    FieldCard {
        Text(
            stringResource(R.string.cal_invitees),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        )
        state.invitees.forEach { a ->
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(a.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                    Text(a.email, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
                }
                if (editable && !a.organizer) IconButton(onClick = { onUninvite(a.email) }) {
                    Icon(EuriseIcons.close(), contentDescription = stringResource(R.string.cal_invite_remove, a.name), modifier = Modifier.size(18.dp))
                }
            }
        }
        if (editable) {
            HorizontalDivider(color = scheme.outlineVariant)
            PlainField(
                value = who,
                onValueChange = { who = it },
                placeholder = stringResource(R.string.cal_invite_hint),
                style = MaterialTheme.typography.bodyLarge,
                enabled = true,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
            hints.forEach { h ->
                Row(
                    Modifier.fillMaxWidth().clickable { onInvite(h.name, h.email); who = ""; hints = emptyList() }.padding(horizontal = 16.dp).heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(h.name.ifBlank { h.email }, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                        Text(h.email, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
                    }
                    Icon(EuriseIcons.plus(), contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                }
            }
            val typed = who.trim()
            if ('@' in typed && '.' in typed.substringAfter('@') && hints.none { it.email.equals(typed, true) }) {
                TextButton(onClick = { onInvite("", typed); who = "" }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.cal_invite_add, typed))
                }
            }
            Text(
                stringResource(if (local) R.string.cal_invite_local else R.string.cal_invite_note),
                style = MaterialTheme.typography.bodySmall,
                color = if (local) scheme.error else scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        }
    }
}
