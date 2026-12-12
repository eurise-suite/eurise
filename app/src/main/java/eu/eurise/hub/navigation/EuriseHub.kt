package eu.eurise.hub.navigation

import eu.eurise.core.designsystem.component.ground
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import eu.eurise.core.data.EuriseData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import eu.eurise.core.designsystem.component.DockItem
import eu.eurise.core.designsystem.component.EuriseDock
import eu.eurise.core.designsystem.component.GlassDefaults
import eu.eurise.core.designsystem.component.LocalDockClearance
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.feature.calendar.CalendarRoute
import eu.eurise.feature.calendar.EventEditorRoute
import eu.eurise.feature.cloud.CloudRoute
import eu.eurise.feature.notes.NoteEditorRoute
import eu.eurise.feature.notes.NotesFilterRequest
import eu.eurise.feature.notes.NotesListRoute
import eu.eurise.feature.notes.OrganizeRoute
import eu.eurise.feature.notes.TrashRoute
import eu.eurise.feature.tasks.TasksRoute
import eu.eurise.hub.R
import eu.eurise.core.data.model.LinkRef
import eu.eurise.core.links.LinkItem
import eu.eurise.core.links.LinkedSection

/** Le sezioni dell'hub nella barra in basso (al massimo quattro, come da design system). */
private enum class Section(val route: String, @StringRes val label: Int, val icon: (Float) -> ImageVector, @StringRes val action: Int?) {
    Today("today", R.string.section_today, { EuriseIcons.agenda(it) }, R.string.action_quick_add),
    Calendar("calendar", R.string.section_calendar, { EuriseIcons.calendar(it) }, R.string.action_new_event),
    Clock("clock", R.string.section_clock, { EuriseIcons.clock(it) }, R.string.action_new_clock),
    Notes("notes", R.string.section_notes, { EuriseIcons.note(it) }, R.string.action_new_note),
    Tasks("tasks", R.string.section_tasks, { EuriseIcons.task(it) }, R.string.action_new_task),
}

/** Richiesta di aprire una sezione arrivata da fuori (la Scrivania); [id] distingue due richieste uguali. */
data class HubRequest(val section: String, val id: Int)

private const val NOTE_ROUTE = "note?id={id}&nb={nb}&voice={voice}"
private const val EVENT_ROUTE = "event?id={id}&begin={begin}&start={start}"
private const val PERSON_ROUTE = "person/{key}"
private const val MEETING_ROUTE = "meeting/{id}/{begin}"
private const val TRIP_ROUTE = "trip/{kind}/{value}"
private const val NO_ID = -1L

private fun NavHostController.openNote(id: Long?, notebook: Long? = null, voice: Boolean = false) =
    navigate("note?id=${id ?: NO_ID}&nb=${notebook ?: NO_ID}&voice=$voice")

private fun NavHostController.openEvent(id: Long?, begin: Long?, start: Long?) =
    navigate("event?id=${id ?: NO_ID}&begin=${begin ?: NO_ID}&start=${start ?: NO_ID}")

private fun NavHostController.openMeeting(eventId: Long, beginMillis: Long) =
    navigate("meeting/$eventId/$beginMillis") { launchSingleTop = true }

private fun NavHostController.openPerson(lookupKey: String) =
    navigate("person/${android.net.Uri.encode(lookupKey)}")

/** Torna indietro solo se la schermata in cima è ancora [route]: evita doppi ritorni con tocchi ripetuti. */
private fun NavHostController.closeIfOn(route: String) {
    if (currentBackStackEntry?.destination?.route == route) popBackStack()
}

/**
 * Il guscio dell'app: le sezioni e la barra flottante satinata con il pulsante + accanto.
 * Il contenuto scorre sotto la barra, che lo sfoca.
 */
@Composable
fun EuriseHub(data: EuriseData, request: HubRequest? = null) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val current = Section.entries.firstOrNull { s -> destination?.hierarchy?.any { it.route == s.route } == true }
    val hazeState = remember { HazeState() }
    var newTaskRequests by rememberSaveable { mutableIntStateOf(0) }
    var clockTab by rememberSaveable { mutableIntStateOf(0) }
    var clockAddRequests by rememberSaveable { mutableIntStateOf(0) }
    var notesFilter by remember { androidx.compose.runtime.mutableStateOf<NotesFilterRequest?>(null) }
    var calendarDay by remember { androidx.compose.runtime.mutableStateOf<java.time.LocalDate?>(null) }
    var taskToOpen by remember { androidx.compose.runtime.mutableStateOf<Long?>(null) }
    var capture by remember { androidx.compose.runtime.mutableStateOf<eu.eurise.core.links.CaptureStart?>(null) }

    // Una cosa collegata si apre sopra a quella da cui si parte: tornando indietro si ritrova dov'era.
    val openLinked: (LinkItem) -> Unit = { item ->
        val id = item.ref.key.toLongOrNull()
        when (item.ref.kind) {
            LinkRef.Kind.Note -> id?.let { navController.openNote(it) }
            LinkRef.Kind.Task -> id?.let {
                taskToOpen = it
                if (current != Section.Tasks) navController.navigate(Section.Tasks.route)
            }
            LinkRef.Kind.Event -> id?.let { navController.openEvent(it, item.beginMillis, null) }
            LinkRef.Kind.Contact -> navController.openPerson(item.ref.key)
        }
    }
    val linked: @Composable (LinkRef, String) -> Unit = { ref, title ->
        LinkedSection(from = ref, title = title, data = data, onOpen = openLinked)
    }

    fun goTo(section: Section) = navController.navigate(section.route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    /**
     * Una richiesta da fuori (icona di una sezione, Postazione, notifica): la sezione si apre pulita. Prima si usava lo
     * stesso passaggio della barra in basso, che salva e rimette le schermate aperte sopra la sezione: dopo Backup, Note e
     * Attività, l'icona Calendario riapriva Backup, e altre volte l'Agenda (5 dicembre 2026, trovato sull'emulatore).
     */
    fun open(section: Section) {
        val start = navController.graph.findStartDestination().id
        Section.entries.forEach { runCatching { navController.clearBackStack(it.route) } }
        if (section == Section.Today) {
            navController.popBackStack(start, inclusive = false)
            return
        }
        navController.navigate(section.route) {
            popUpTo(start)
            launchSingleTop = true
        }
    }

    /** Una schermata che non è una sezione (Drive, Scanner, Backup…), chiesta da fuori: sopra l'Agenda, senza resti vecchi. */
    fun openOver(route: String) {
        val start = navController.graph.findStartDestination().id
        Section.entries.forEach { runCatching { navController.clearBackStack(it.route) } }
        navController.navigate(route) {
            popUpTo(start)
            launchSingleTop = true
        }
    }

    val ponteContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(request) {
        val section = request?.section ?: return@LaunchedEffect
        when {
            section == "today" -> open(Section.Today)
            section == "calendar" -> open(Section.Calendar)
            section == "dates" -> openOver("dates")
            section == "medicines" -> openOver("medicines")
            // Dall'avviso di una proposta dell'assistente.
            section == "proposals" -> openOver("calendar/assistant")
            section.startsWith("day:") -> {
                calendarDay = runCatching { java.time.LocalDate.parse(section.removePrefix("day:")) }.getOrNull()
                open(Section.Calendar)
            }
            section == "backup" -> openOver("cloud/backup")
            // Dalla Scrivania: «Telefono nuovo? Ripristina» e il promemoria annuale della frase.
            section == "backup_restore" -> openOver("cloud/backup?start=restore")
            section == "backup_check" -> openOver("cloud/backup?start=check")
            // «Collega un cloud» dalla dock di Eurise Office.
            section == "cloud" -> openOver("cloud")
            section == "clock" -> open(Section.Clock)
            // Dalla riga della sveglia nella home: 0 sveglie, 1 conto alla rovescia, 2 cronometro.
            section.startsWith("clock:") -> { section.removePrefix("clock:").toIntOrNull()?.let { clockTab = it }; open(Section.Clock) }
            section == "drive" -> openOver("drive")
            section == "trash" -> openOver("trash")
            section == "scanner" -> openOver("scanner")
            section == "calculator" -> openOver("calculator")
            section == "weather" -> openOver("weather")
            section == "qr" -> openOver("qr")
            section == "privacy" -> openOver("privacy")
            section == "ponte" -> ponteContext.startActivity(android.content.Intent(ponteContext, eu.eurise.feature.ponte.PonteActivity::class.java))
            section == "notes" -> open(Section.Notes)
            // Il Bilancio (tavole approvate il 29 novembre 2026); «bilancio:attesa» dalla notifica «Aggiungo al bilancio?».
            section == "bilancio" -> openOver("bilancio")
            section == eu.eurise.core.bilancio.Cattura.SEZIONE -> openOver("bilancio/attesa")
            section == "tasks" -> open(Section.Tasks)
            section == "new_event" -> navController.openEvent(null, null, null)
            section == "new_note" -> navController.openNote(null)
            section == "new_voice_note" -> navController.openNote(null, voice = true)
            section == "new_task" -> { open(Section.Tasks); newTaskRequests++ }
            section.startsWith("person:") -> navController.openPerson(section.removePrefix("person:"))
            // Dalla Postazione: un impegno («event:<id>:<inizio>») o una cosa da fare («task:<id>»).
            section.startsWith("event:") -> {
                val parts = section.removePrefix("event:").split(':').mapNotNull { it.toLongOrNull() }
                parts.getOrNull(0)?.let { navController.openEvent(it, parts.getOrNull(1)?.takeIf { b -> b > 0 }, null) }
            }
            section.startsWith("task:") -> section.removePrefix("task:").toLongOrNull()?.let {
                taskToOpen = it
                open(Section.Tasks)
            }
            section.startsWith("note:") -> section.removePrefix("note:").toLongOrNull()?.let { navController.openNote(it) }
            // "trip:uri:<content uri>", "trip:file:<percorso>", "trip:raw:<testo della carta d'imbarco>" (già codificati).
            section.startsWith("trip:") -> {
                val kind = section.removePrefix("trip:").substringBefore(':')
                val value = section.removePrefix("trip:$kind:")
                if (kind.isNotEmpty() && value.isNotEmpty()) navController.navigate("trip/$kind/$value")
            }
            section.startsWith("meeting:") -> {
                val parts = section.removePrefix("meeting:").split(':').mapNotNull { it.toLongOrNull() }
                if (parts.size == 2) navController.openMeeting(parts[0], parts[1])
            }
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val clearance = if (current != null) GlassDefaults.PillHeight + GlassDefaults.BottomMargin * 2 + navBottom else 0.dp

    Box(Modifier.fillMaxSize().ground()) {
        CompositionLocalProvider(LocalDockClearance provides clearance) {
            NavHost(
                navController = navController,
                startDestination = Section.Today.route,
                modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            ) {
                composable(Section.Today.route) {
                    eu.eurise.feature.today.AgendaRoute(
                        data = data,
                        onOpenEvent = { id, begin -> navController.openEvent(id, begin, null) },
                        onShowCalendar = { goTo(Section.Calendar) },
                        onShowTasks = { goTo(Section.Tasks) },
                        onOpenPerson = { navController.openPerson(it) },
                        onOpenWeather = { navController.navigate("weather") { launchSingleTop = true } },
                        onCapture = { capture = it },
                        onVoiceNote = { navController.openNote(null, voice = true) },
                    )
                }
                composable(Section.Calendar.route) {
                    CalendarRoute(
                        calendar = data.calendar,
                        tasks = data.tasks,
                        onOpenEvent = { id, begin -> navController.openEvent(id, begin, null) },
                        onNewEvent = { start -> navController.openEvent(null, null, start) },
                        openDay = calendarDay,
                        onDates = { navController.navigate("dates") },
                        onMedicines = { navController.navigate("medicines") },
                        onAssistant = { navController.navigate("calendar/assistant") { launchSingleTop = true } },
                    )
                }
                composable("calendar/assistant") {
                    eu.eurise.feature.calendar.assistant.AssistantAgendaRoute(
                        calendar = data.calendar,
                        onBack = { navController.closeIfOn("calendar/assistant") },
                    )
                }
                composable("dates") { eu.eurise.feature.calendar.reminders.ImportantDatesRoute(onBack = { navController.popBackStack() }) }
                composable("medicines") { eu.eurise.feature.calendar.reminders.MedicinesRoute(onBack = { navController.popBackStack() }) }
                composable(Section.Clock.route) {
                    eu.eurise.feature.clock.ui.ClockSection(clockTab, onTab = { clockTab = it }, addRequests = clockAddRequests)
                }
                composable(Section.Notes.route) {
                    NotesListRoute(
                        repository = data.notes,
                        notebooks = data.notebooks,
                        filterRequest = notesFilter,
                        onOpenNote = { id, notebook -> navController.openNote(id, notebook) },
                        onOrganize = { navController.navigate("notes/organize") },
                        onVoiceNote = { notebook -> navController.openNote(null, notebook, voice = true) },
                        onBilancio = { navController.navigate("bilancio") { launchSingleTop = true } },
                    )
                }
                composable("bilancio") { eu.eurise.feature.bilancio.BilancioRoute(onBack = { navController.closeIfOn("bilancio") }) }
                composable("bilancio/attesa") { eu.eurise.feature.bilancio.BilancioRoute(onBack = { navController.closeIfOn("bilancio/attesa") }, attesa = true) }
                composable("notes/organize") {
                    OrganizeRoute(
                        notes = data.notes,
                        notebooks = data.notebooks,
                        onBack = { navController.closeIfOn("notes/organize") },
                        onFilter = { filter ->
                            notesFilter = NotesFilterRequest(filter, (notesFilter?.serial ?: 0) + 1)
                            navController.closeIfOn("notes/organize")
                        },
                        onTrash = { navController.navigate("trash") },
                        onCloud = { navController.navigate("cloud") },
                    )
                }
                composable("privacy") {
                    eu.eurise.feature.privacy.PrivacyRoute(onBack = { navController.closeIfOn("privacy") })
                }
                composable(PERSON_ROUTE, arguments = listOf(navArgument("key") { type = NavType.StringType })) { entry ->
                    eu.eurise.feature.people.PersonRoute(
                        lookupKey = entry.arguments?.getString("key").orEmpty(),
                        data = data,
                        onBack = { navController.closeIfOn(PERSON_ROUTE) },
                        onOpen = openLinked,
                        onInvite = { name, contact -> capture = eu.eurise.core.links.CaptureStart.invite(name, contact) },
                    )
                }
                composable("drive") {
                    eu.eurise.feature.drive.DriveRoute(
                        onBack = { navController.closeIfOn("drive") },
                        onScan = { navController.navigate("scanner") },
                        onCloud = { navController.navigate("cloud") },
                        onNewPhone = { navController.navigate("cloud/backup") },
                    )
                }
                // Il cestino unico: note, attività, eventi, file e foto (File › Cestino).
                composable("trash") {
                    eu.eurise.feature.drive.DriveRoute(
                        onBack = { navController.closeIfOn("trash") },
                        onScan = { navController.navigate("scanner") },
                        onCloud = { navController.navigate("cloud") },
                        onNewPhone = { navController.navigate("cloud/backup") },
                        startInTrash = true,
                    )
                }
                composable("calculator") {
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    eu.eurise.feature.calculator.CalculatorRoute(
                        onBack = { navController.closeIfOn("calculator") },
                        onSaveNote = { title, body -> scope.launch { data.notes.save(null, title, body) } },
                    )
                }
                composable("weather") {
                    eu.eurise.feature.weather.WeatherRoute(
                        onBack = { navController.closeIfOn("weather") },
                        touched = { from, to ->
                            val zone = java.time.ZoneId.systemDefault()
                            val events = data.calendar.startingBetween(from.atZone(zone).toInstant().toEpochMilli(), to.atZone(zone).toInstant().toEpochMilli())
                                .filter { !it.allDay }
                                .map { e -> eu.eurise.feature.weather.Touched(e.title, e.start, false) { navController.openEvent(e.eventId, e.beginMillis, null) } }
                            val days = generateSequence(from.toLocalDate()) { it.plusDays(1) }.takeWhile { !it.isAfter(to.toLocalDate()) }.toSet()
                            val tasks = data.tasks.observeOpen().first()
                                .filter { t -> t.due in days }
                                .map { t ->
                                    eu.eurise.feature.weather.Touched(t.title, t.time?.let { t.due?.atTime(it) }, true) {
                                        taskToOpen = t.id
                                        navController.navigate(Section.Tasks.route)
                                    }
                                }
                            events + tasks
                        },
                    )
                }
                composable("qr") {
                    eu.eurise.feature.scanner.ScannerRoute(onClose = { navController.closeIfOn("qr") }, startQr = true)
                }
                composable("scanner") {
                    eu.eurise.feature.scanner.ScannerRoute(onClose = { navController.closeIfOn("scanner") })
                }
                composable("cloud") {
                    CloudRoute(
                        onBack = { navController.closeIfOn("cloud") },
                        onBackup = { navController.navigate("cloud/backup") },
                        onAssistant = { navController.navigate("calendar/assistant") { launchSingleTop = true } },
                    )
                }
                composable("cloud/backup") {
                    eu.eurise.feature.cloud.BackupRoute(
                        onBack = { navController.closeIfOn("cloud/backup") },
                        onConnectCloud = { navController.navigate("cloud") { launchSingleTop = true } },
                    )
                }
                composable(
                    "cloud/backup?start={start}",
                    arguments = listOf(navArgument("start") { type = NavType.StringType; nullable = true; defaultValue = null }),
                ) { entry ->
                    eu.eurise.feature.cloud.BackupRoute(
                        onBack = { navController.closeIfOn("cloud/backup?start={start}") },
                        onConnectCloud = { navController.navigate("cloud") { launchSingleTop = true } },
                        start = entry.arguments?.getString("start"),
                    )
                }
                composable("notes/trash") {
                    TrashRoute(notes = data.notes, onBack = { navController.closeIfOn("notes/trash") })
                }
                composable(Section.Tasks.route) {
                    TasksRoute(
                        repository = data.tasks,
                        newTaskRequests = newTaskRequests,
                        onOpenNote = { navController.openNote(it) },
                        openTaskId = taskToOpen,
                        onTaskOpened = { taskToOpen = null },
                        linked = { id, title -> linked(LinkRef.task(id), title) },
                    )
                }
                composable(
                    route = NOTE_ROUTE,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = NO_ID },
                        navArgument("nb") { type = NavType.LongType; defaultValue = NO_ID },
                        navArgument("voice") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { entry ->
                    NoteEditorRoute(
                        notes = data.notes,
                        notebooks = data.notebooks,
                        tasks = data.tasks,
                        noteId = entry.arguments?.getLong("id")?.takeIf { it != NO_ID },
                        notebookId = entry.arguments?.getLong("nb")?.takeIf { it != NO_ID },
                        onClose = { navController.closeIfOn(NOTE_ROUTE) },
                        onOpenNote = { target ->
                            navController.closeIfOn(NOTE_ROUTE)
                            navController.openNote(target)
                        },
                        linked = { id, title -> linked(LinkRef.note(id), title) },
                        onBackup = { navController.navigate("cloud/backup") },
                        startVoice = entry.arguments?.getBoolean("voice") == true,
                    )
                }
                composable(
                    route = EVENT_ROUTE,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = NO_ID },
                        navArgument("begin") { type = NavType.LongType; defaultValue = NO_ID },
                        navArgument("start") { type = NavType.LongType; defaultValue = NO_ID },
                    ),
                ) { entry ->
                    val args = entry.arguments
                    EventEditorRoute(
                        repository = data.calendar,
                        eventId = args?.getLong("id")?.takeIf { it != NO_ID },
                        beginMillis = args?.getLong("begin")?.takeIf { it != NO_ID },
                        startMillis = args?.getLong("start")?.takeIf { it != NO_ID },
                        onClose = { navController.closeIfOn(EVENT_ROUTE) },
                        linked = { id, title -> linked(LinkRef.event(id), title) },
                        onMeeting = { id, begin -> navController.openMeeting(id, begin) },
                    )
                }
                composable(TRIP_ROUTE) { entry ->
                    val kind = entry.arguments?.getString("kind").orEmpty()
                    val value = entry.arguments?.getString("value").orEmpty()
                    val source = when (kind) {
                        "raw" -> eu.eurise.feature.calendar.trips.TripSource.Barcode(value)
                        "file" -> java.io.File(value).let { eu.eurise.feature.calendar.trips.TripSource.Pdf(android.net.Uri.fromFile(it), it.name) }
                        else -> android.net.Uri.parse(value).let { eu.eurise.feature.calendar.trips.TripSource.Pdf(it, it.lastPathSegment.orEmpty().substringAfterLast('/')) }
                    }
                    eu.eurise.feature.calendar.trips.TripRoute(source, onClose = { navController.closeIfOn(TRIP_ROUTE) })
                }
                composable(
                    route = MEETING_ROUTE,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType },
                        navArgument("begin") { type = NavType.LongType },
                    ),
                ) { entry ->
                    eu.eurise.feature.notes.meeting.MeetingRoute(
                        data = data,
                        eventId = entry.arguments?.getLong("id") ?: NO_ID,
                        beginMillis = entry.arguments?.getLong("begin") ?: NO_ID,
                        onClose = { navController.closeIfOn(MEETING_ROUTE) },
                        onOpenNote = { id -> navController.openNote(id) },
                    )
                }
            }
        }

        if (current != null) {
            EuriseDock(
                items = Section.entries.map { DockItem(stringResource(it.label), it.icon) },
                selected = current.ordinal,
                onSelect = { goTo(Section.entries[it]) },
                hazeState = hazeState,
                actionLabel = current.action?.takeUnless { current == Section.Clock && clockTab == 2 }?.let { stringResource(it) },
                onAction = when (current) {
                    Section.Today -> ({ capture = eu.eurise.core.links.CaptureStart() })
                    Section.Calendar -> ({ navController.openEvent(null, null, null) })
                    Section.Clock -> if (clockTab == 2) null else ({ clockAddRequests++ })
                    Section.Notes -> ({ navController.openNote(null) })
                    Section.Tasks -> ({ newTaskRequests++ })
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        capture?.let { start ->
            eu.eurise.core.links.QuickCaptureSheet(
                data = data,
                start = start,
                onDismiss = { capture = null },
                onScan = { capture = null; navController.navigate("scanner") { launchSingleTop = true } },
            )
        }
    }
}
