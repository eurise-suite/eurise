package eu.eurise.hub

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import eu.eurise.core.data.EuriseData
import eu.eurise.core.data.weather.MeteoRepository
import eu.eurise.feature.launcher.news.NewsRepository
import eu.eurise.core.suite.SuiteAccess
import eu.eurise.core.suite.PrivacyCenter
import eu.eurise.core.suite.PrivacyService
import eu.eurise.core.data.model.TaskList
import eu.eurise.feature.launcher.feeds.DailyRepository
import eu.eurise.feature.launcher.feeds.Sign
import eu.eurise.feature.launcher.files.RecentFilesRepository
import eu.eurise.feature.notes.lock.NoteLock
import eu.eurise.core.suite.PostazioneContract as C
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * «La tua giornata» per Eurise Postazione ([C]): prossimi impegni e cose da fare fino a oggi. Solo per le app della suite;
 * nulla esce dal telefono. `call` arriva su un thread del Binder: leggere qui è lecito.
 */
class PostazioneProvider : ContentProvider() {
    /** Tenuto finché vive l'app: così la copia delle notizie (venti minuti) vale anche tra una chiamata e l'altra. */
    private var newsRepo: NewsRepository? = null

    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val context = context ?: return null
        if (!SuiteAccess.callerAllowed(context)) throw SecurityException("Eurise: solo le app della suite")
        return when (method) {
            C.METHOD_TODAY -> today(context)
            C.METHOD_POSTPONE -> postpone(context)
            C.METHOD_SCHEDULE -> schedule(context, extras)
            C.METHOD_NEWS -> news(context)
            C.METHOD_TASK -> task(context, arg, extras)
            C.METHOD_ADD_TASK -> addTask(context, arg)
            C.METHOD_EVENT -> event(context, arg, extras)
            C.METHOD_SEARCH -> search(context, arg)
            C.METHOD_HOROSCOPE -> horoscope(context, extras)
            C.METHOD_BUBBLE -> bubble(context, arg)
            C.METHOD_ADD_NOTE -> addNote(context, arg)
            C.METHOD_LYRICS -> lyrics(extras)
            else -> null
        }
    }

    /** «Mettile lì»: un orario alle attività indicate, una ogni 25 minuti dall'inizio dello spazio libero. */
    private fun schedule(context: android.content.Context, extras: Bundle?): Bundle {
        val ids = extras?.getLongArray(C.EXTRA_IDS) ?: LongArray(0)
        val start = extras?.getLong(C.EXTRA_START) ?: 0L
        val now = System.currentTimeMillis()
        var moved = 0
        if (ids.isNotEmpty() && ids.size <= C.MAX_TASKS && start > now - 3_600_000L && start < now + C.HOURS * 3_600_000L) {
            val data = EuriseData.create(context)
            val first = Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).toLocalDateTime().withSecond(0).withNano(0)
            runBlocking {
                ids.forEachIndexed { i, id ->
                    val task = runCatching { data.tasks.get(id) }.getOrNull()
                    if (task != null && !task.done) {
                        val at = first.plusMinutes(25L * i)
                        runCatching { data.tasks.update(task.copy(due = at.toLocalDate(), time = at.toLocalTime())) }.onSuccess { moved++ }
                    }
                }
            }
        }
        return Bundle().apply { putInt(C.KEY_MOVED, moved) }
    }

    /**
     * Fatta, a domani o eliminata: solo attività vere (non i passi), aperte. Le dosi dei farmaci non vanno a domani: si
     * prendono o si saltano (eliminate, come fa l'elenco dei Farmaci).
     */
    private fun task(context: android.content.Context, action: String?, extras: Bundle?): Bundle {
        val id = extras?.getLong(C.EXTRA_ID) ?: 0L
        val data = EuriseData.create(context)
        val ok = runCatching {
            runBlocking {
                val t = data.tasks.get(id)?.takeIf { it.parentId == null } ?: return@runBlocking false
                // Riaprire: solo una cosa chiusa oggi (quelle che la Postazione mostra barrate); il resto solo se aperta.
                if (action == C.ACT_UNDONE) {
                    val oggi = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    return@runBlocking if (t.done && (t.completedAt ?: 0L) >= oggi) { data.tasks.setDone(id, false); true } else false
                }
                if (t.done) return@runBlocking false
                when (action) {
                    C.ACT_DONE -> { data.tasks.setDone(id, true); true }
                    C.ACT_TOMORROW -> if (t.listId == TaskList.MEDICINES) false
                        else { data.tasks.update(t.copy(due = LocalDate.now().plusDays(1))); true }
                    C.ACT_DELETE -> { data.tasks.delete(id); true }
                    else -> false
                }
            }
        }.getOrDefault(false)
        return Bundle().apply { putBoolean(C.KEY_OK, ok) }
    }

    /** Una cosa da fare per oggi con il titolo dato (ripulito: una riga, al più [C.MAX_TITLE] caratteri). */
    private fun addTask(context: android.content.Context, title: String?): Bundle {
        val t = title.orEmpty().lineSequence().firstOrNull().orEmpty().trim().take(C.MAX_TITLE)
        val ok = t.isNotEmpty() && runCatching { runBlocking { EuriseData.create(context).tasks.add(t, due = LocalDate.now()) > 0 } }.getOrDefault(false)
        return Bundle().apply { putBoolean(C.KEY_OK, ok) }
    }

    private fun addNote(context: android.content.Context, text: String?): Bundle {
        val body = text.orEmpty().trim().take(C.MAX_NOTE)
        val title = body.lineSequence().firstOrNull().orEmpty().take(C.MAX_TITLE)
        val ok = body.isNotEmpty() && runCatching { runBlocking { EuriseData.create(context).notes.save(null, title, body) > 0 } }.getOrDefault(false)
        return Bundle().apply { putBoolean(C.KEY_OK, ok) }
    }

    /**
     * Le bolle della Scrivania per la Postazione: gli stessi dati e gli stessi interruttori del centro privacy (spento,
     * la bolla lo dice e non si contatta nulla). Ogni risposta ha al massimo [C.MAX_BUBBLE] righe.
     */
    private fun bubble(context: android.content.Context, request: String?): Bundle {
        // «calendar:<giorno>»: gli appuntamenti di un giorno toccato nel mese della bolla Calendario.
        val day = request?.takeIf { it.startsWith(C.BUBBLE_CALENDAR_DAY) }?.removePrefix(C.BUBBLE_CALENDAR_DAY)?.toLongOrNull()
            ?.let { runCatching { java.time.LocalDate.ofEpochDay(it) }.getOrNull() }
        val kind = if (day != null) C.BUBBLE_CALENDAR else request
        val app = context.applicationContext
        val titles = ArrayList<String>(); val subs = ArrayList<String>(); val kinds = ArrayList<String>()
        val ids = ArrayList<Long>(); val begins = ArrayList<Long>(); val links = ArrayList<String>()
        var state = C.B_OK
        val busyDays = ArrayList<Long>()
        var healthExtra: Bundle? = null
        val ends = ArrayList<Long>(); val allDays = ArrayList<Boolean>(); val places = ArrayList<String>()
        val max = if (kind == C.BUBBLE_CALENDAR) C.MAX_BUBBLE_CALENDAR else C.MAX_BUBBLE
        fun row(t: String, s: String, k: String = C.B_NONE, id: Long = 0L, begin: Long = 0L, link: String = ""): Boolean {
            if (titles.size >= max) return false
            titles += t; subs += s; kinds += k; ids += id; begins += begin; links += link
            return true
        }
        fun <T> wait(ms: Long, block: suspend () -> T): T? = runCatching { runBlocking { withTimeoutOrNull(ms) { block() } } }.getOrNull()
        val zone = ZoneId.systemDefault()
        val ora = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM HH:mm", java.util.Locale.ITALIAN)
        val giorno = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ITALIAN)
        when (kind) {
            C.BUBBLE_FILES -> {
                val files = RecentFilesRepository(app)
                if (!files.hasAccess()) state = C.B_PERM
                else wait(4_000L) { files.recent(C.MAX_BUBBLE) }.orEmpty().forEach { f ->
                    row(f.name, f.folder, C.KIND_FILE, android.content.ContentUris.parseId(f.uri))
                }
            }
            C.BUBBLE_NOTES -> {
                val data = EuriseData.create(context)
                wait(3_000L) { data.notes.observeRecent(200).first() }.orEmpty()
                    .filter { it.pinned && it.trashedAt == null && !NoteLock.isLocked(it) }
                    .forEach { n -> row(n.title.ifBlank { n.body.lineSequence().firstOrNull().orEmpty().take(80) }, n.body.lineSequence().drop(if (n.title.isBlank()) 1 else 0).firstOrNull().orEmpty().take(100), C.KIND_NOTE, n.id) }
            }
            C.BUBBLE_CALENDAR -> {
                val data = EuriseData.create(context)
                if (!data.calendar.hasPermission()) state = C.B_PERM
                else if (day != null) {
                    // Il giorno scelto: ciò che lo tocca, anche se è cominciato prima (fino a un mese) o è già passato.
                    val inizio = day.atStartOfDay(zone).toInstant().toEpochMilli()
                    val fine = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    wait(4_000L) { data.calendar.startingBetween(inizio - 31 * 86_400_000L, fine) }.orEmpty().sortedBy { it.start }
                        .filter { it.end.atZone(zone).toInstant().toEpochMilli() > inizio || it.start.atZone(zone).toInstant().toEpochMilli() >= inizio }
                        .forEach { e ->
                            val begin = e.start.atZone(zone).toInstant().toEpochMilli()
                            if (row(e.title, (if (e.allDay) giorno.format(e.start) else ora.format(e.start)) + if (e.location.isNotBlank()) " · " + e.location else "", C.KIND_EVENT, e.eventId, begin)) {
                                ends += e.end.atZone(zone).toInstant().toEpochMilli(); allDays += e.allDay; places += e.location
                            }
                        }
                } else {
                    val now = System.currentTimeMillis()
                    // Dal primo del mese (per i puntini del mese nella bolla) fino a fine mese o almeno due settimane avanti.
                    val today = java.time.LocalDate.now(zone)
                    val from = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    val to = maxOf(today.plusMonths(1).withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli(), now + 14 * 86_400_000L)
                    val all = wait(4_000L) { data.calendar.startingBetween(from, to) }.orEmpty().sortedBy { it.start }
                    all.map { it.firstDay }.filter { it.month == today.month && it.year == today.year }.distinct().forEach { busyDays += it.toEpochDay() }
                    all.filter { it.start.atZone(zone).toInstant().toEpochMilli() >= now || it.end.atZone(zone).toInstant().toEpochMilli() > now }
                        .filter { it.start.atZone(zone).toInstant().toEpochMilli() <= now + 14 * 86_400_000L }.forEach { e ->
                        val begin = e.start.atZone(zone).toInstant().toEpochMilli()
                        if (row(e.title, (if (e.allDay) giorno.format(e.start) else ora.format(e.start)) + if (e.location.isNotBlank()) " · " + e.location else "", C.KIND_EVENT, e.eventId, begin)) {
                            ends += e.end.atZone(zone).toInstant().toEpochMilli(); allDays += e.allDay; places += e.location
                        }
                    }
                }
            }
            C.BUBBLE_RECIPE -> {
                if (!PrivacyCenter.allowed(PrivacyService.News)) state = C.B_OFF
                else wait(15_000L) { DailyRepository(app).recipesOfDay() }.orEmpty().forEach { r -> row(r.title, r.source, C.B_LINK, link = r.link) }
            }
            C.BUBBLE_VIDEOS -> {
                if (!PrivacyCenter.allowed(PrivacyService.Videos)) state = C.B_OFF
                else wait(15_000L) { eu.eurise.feature.launcher.videos.VideosRepository(app).latest() }.orEmpty().forEach { v -> row(v.title, v.channel, C.B_LINK, link = v.link) }
            }
            C.BUBBLE_STOCKS -> {
                if (!PrivacyCenter.allowed(PrivacyService.Markets)) state = C.B_OFF
                else wait(15_000L) { eu.eurise.feature.launcher.markets.MarketsRepository(app).quotes() }.orEmpty().forEach { q ->
                    row(q.name.ifBlank { q.symbol }, String.format(java.util.Locale.ITALIAN, "%.2f %s · %+.2f%%", q.price, q.currency, q.changePercent))
                }
            }
            C.BUBBLE_HEALTH -> {
                val health = eu.eurise.feature.launcher.health.HealthRepository(app)
                val ready = wait(4_000L) { health.state() } == eu.eurise.feature.launcher.health.HealthState.Ready
                if (!ready) state = C.B_PERM
                else wait(6_000L) { health.today() }?.let { h ->
                    healthExtra = Bundle().apply {
                        h.steps?.let { putLong(C.KEY_H_STEPS, it) }
                        h.kcal?.let { putInt(C.KEY_H_KCAL, it.toInt()) }
                        h.heartRate?.let { putInt(C.KEY_H_BPM, it.toInt()) }
                        h.updatedAt?.let { putLong(C.KEY_H_BPM_AT, it.toEpochMilli()) }
                        h.heartMin?.let { putInt(C.KEY_H_BPM_MIN, it.toInt()) }
                        h.heartMax?.let { putInt(C.KEY_H_BPM_MAX, it.toInt()) }
                        h.sleep?.let { putInt(C.KEY_H_SLEEP, it.toMinutes().toInt()) }
                        h.sleepStart?.let { putLong(C.KEY_H_SLEEP_START, it.toEpochMilli()) }
                        h.sleepEnd?.let { putLong(C.KEY_H_SLEEP_END, it.toEpochMilli()) }
                        h.sleepPhases?.let { putIntArray(C.KEY_H_PHASES, intArrayOf(it.deep, it.light, it.rem, it.awake)) }
                        if (h.weekSteps.size == 7) putLongArray(C.KEY_H_WEEK, h.weekSteps.toLongArray())
                    }
                    h.steps?.let { row(app.getString(R.string.pz_passi, it), "") }
                    h.heartRate?.let { row(app.getString(R.string.pz_battito, it), "") }
                    h.sleep?.let { row(app.getString(R.string.pz_sonno, it.toHours(), it.toMinutes() % 60), "") }
                    h.kcal?.let { row(app.getString(R.string.pz_kcal, it.toInt()), "") }
                }
            }
            else -> return Bundle()
        }
        return Bundle().apply {
            putString(C.KEY_B_STATE, state)
            putStringArray(C.KEY_B_TITLE, titles.toTypedArray())
            putStringArray(C.KEY_B_SUB, subs.toTypedArray())
            putStringArray(C.KEY_B_KIND, kinds.toTypedArray())
            putLongArray(C.KEY_B_ID, ids.toLongArray())
            putLongArray(C.KEY_B_BEGIN, begins.toLongArray())
            putStringArray(C.KEY_B_LINK, links.toTypedArray())
            if (busyDays.isNotEmpty()) putLongArray(C.KEY_B_DAYS, busyDays.toLongArray())
            healthExtra?.let { putAll(it) }
            if (ends.isNotEmpty()) {
                putLongArray(C.KEY_B_END, ends.toLongArray()); putBooleanArray(C.KEY_B_ALLDAY, allDays.toBooleanArray())
                putStringArray(C.KEY_B_PLACE, places.toTypedArray())
            }
        }
    }

    /** Elimina un impegno solo se si poteva già dalla Postazione: calendario scrivibile ed evento non ricorrente. */
    private fun event(context: android.content.Context, action: String?, extras: Bundle?): Bundle {
        val id = extras?.getLong(C.EXTRA_ID) ?: 0L
        val data = EuriseData.create(context)
        val ok = action == C.ACT_DELETE && data.calendar.hasPermission() && runCatching {
            runBlocking {
                val e = data.calendar.getForLink(id) ?: return@runBlocking false
                e.writable && !e.recurring && data.calendar.delete(id)
            }
        }.getOrDefault(false)
        return Bundle().apply { putBoolean(C.KEY_OK, ok) }
    }

    /**
     * La ricerca della lente: impegni, cose da fare, note (mai quelle bloccate) e documenti (solo il nome, e solo se l'app
     * Eurise ha già l'accesso ai file). Ogni ricerca resta sul telefono.
     */
    private fun search(context: android.content.Context, query: String?): Bundle {
        val q = query?.trim().orEmpty()
        val kinds = mutableListOf<String>(); val ids = mutableListOf<Long>(); val titles = mutableListOf<String>()
        val details = mutableListOf<String>(); val whens = mutableListOf<Long>()
        fun add(kind: String, id: Long, title: String, detail: String, at: Long) {
            kinds += kind; ids += id; titles += title; details += detail; whens += at
        }
        if (q.length in 2..C.MAX_QUERY) {
            val data = EuriseData.create(context)
            val zone = ZoneId.systemDefault()
            runCatching { runBlocking { withTimeoutOrNull(4_000L) { data.calendar.search(q, C.MAX_FOUND) } } }.getOrNull().orEmpty()
                .forEach { e -> add(C.KIND_EVENT, e.eventId, e.title, e.location.ifBlank { e.calendarName }, e.beginMillis) }
            runCatching { runBlocking { data.tasks.search(q, C.MAX_FOUND * 2) } }.getOrDefault(emptyList())
                .filter { !it.done }.take(C.MAX_FOUND)
                .forEach { t ->
                    val at = t.due?.let { d -> (t.time?.let { d.atTime(it) } ?: d.atStartOfDay()).atZone(zone).toInstant().toEpochMilli() } ?: 0L
                    add(C.KIND_TASK, t.id, t.title, "", at)
                }
            runCatching { runBlocking { withTimeoutOrNull(3_000L) { data.notes.observe(q).first() } } }.getOrNull().orEmpty()
                .filter { !NoteLock.isLocked(it) }.take(C.MAX_FOUND)
                .forEach { n -> add(C.KIND_NOTE, n.id, n.title.ifBlank { n.body.lineSequence().firstOrNull().orEmpty().take(80) }, "", n.updatedAt) }
            val files = RecentFilesRepository(context)
            if (files.hasAccess()) {
                runCatching { runBlocking { withTimeoutOrNull(4_000L) { files.search(q, C.MAX_FOUND) } } }.getOrNull().orEmpty()
                    .forEach { f -> add(C.KIND_FILE, android.content.ContentUris.parseId(f.uri), f.name, f.folder, f.modified) }
            }
        }
        return Bundle().apply {
            putStringArray(C.KEY_S_KIND, kinds.toTypedArray())
            putLongArray(C.KEY_S_ID, ids.toLongArray())
            putStringArray(C.KEY_S_TITLE, titles.toTypedArray())
            putStringArray(C.KEY_S_DETAIL, details.toTypedArray())
            putLongArray(C.KEY_S_WHEN, whens.toLongArray())
        }
    }

    /** L'oroscopo con il servizio «Oroscopo» del centro privacy: spento, solo [C.KEY_H_ON] falso e i nomi dei segni. */
    private fun horoscope(context: android.content.Context, extras: Bundle?): Bundle {
        val daily = DailyRepository(context.applicationContext)
        val signs = Sign.entries
        extras?.takeIf { it.containsKey(C.EXTRA_SIGN) }?.getInt(C.EXTRA_SIGN)?.let { i -> signs.getOrNull(i)?.let { daily.sign = it } }
        val sign = daily.sign
        val on = PrivacyCenter.allowed(PrivacyService.Horoscope)
        val entry = if (on) runCatching { runBlocking { withTimeoutOrNull(15_000L) { daily.horoscopeFor(sign, context.getString(sign.label)) } } }.getOrNull() else null
        return Bundle().apply {
            putBoolean(C.KEY_H_ON, on)
            putInt(C.KEY_H_SIGN, sign.ordinal)
            putStringArray(C.KEY_H_SIGNS, signs.map { context.getString(it.label) }.toTypedArray())
            if (entry != null) {
                putString(C.KEY_H_TEXT, entry.text)
                putString(C.KEY_H_SOURCE, entry.source)
                putString(C.KEY_H_LINK, entry.link)
            }
        }
    }

    /** Il testo della canzone per la bolla della musica: [Testi], con il servizio «Testi delle canzoni». */
    private fun lyrics(extras: Bundle?): Bundle {
        fun campo(k: String) = extras?.getString(k).orEmpty().trim().take(C.MAX_LYRICS_FIELD)
        val titolo = campo(C.EXTRA_L_TITLE)
        val durata = (extras?.getLong(C.EXTRA_L_DURATION) ?: 0L).coerceIn(0L, 6 * 3_600_000L)
        val testo = if (titolo.isBlank()) "" else Testi.cerca(titolo, campo(C.EXTRA_L_ARTIST), campo(C.EXTRA_L_ALBUM), durata)
        return Bundle().apply {
            putString(C.KEY_B_STATE, if (testo == null) C.B_OFF else C.B_OK)
            if (!testo.isNullOrEmpty()) putString(C.KEY_L_LRC, testo.take(C.MAX_LRC))
        }
    }

    /** Le notizie le legge l'app Eurise, con il servizio «Notizie» del centro privacy: spento, la lista è vuota. */
    private fun news(context: android.content.Context): Bundle {
        val repo = newsRepo ?: NewsRepository(context.applicationContext).also { newsRepo = it }
        val items = runCatching { runBlocking { withTimeoutOrNull(12_000L) { repo.latest() } } }.getOrNull().orEmpty().take(C.MAX_NEWS)
        return Bundle().apply {
            putStringArray(C.KEY_N_TITLE, items.map { it.title }.toTypedArray())
            putStringArray(C.KEY_N_SOURCE, items.map { it.source }.toTypedArray())
            putStringArray(C.KEY_N_LINK, items.map { it.link }.toTypedArray())
            putLongArray(C.KEY_N_WHEN, items.map { it.publishedAt }.toLongArray())
        }
    }

    /** Le attività aperte con scadenza fino a oggi passano a domani (i passi seguono la loro attività). */
    private fun postpone(context: android.content.Context): Bundle {
        val data = EuriseData.create(context)
        val today = LocalDate.now()
        val open = runCatching { runBlocking { data.tasks.observeDueBy(today).first() } }.getOrDefault(emptyList())
            .filter { !it.done && it.parentId == null }
        var moved = 0
        runBlocking {
            open.forEach { t -> runCatching { data.tasks.update(t.copy(due = today.plusDays(1))) }.onSuccess { moved++ } }
        }
        return Bundle().apply { putInt(C.KEY_MOVED, moved) }
    }

    private fun today(context: android.content.Context): Bundle {
        val data = EuriseData.create(context)
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        fun leggi(da: Long, a: Long) = runCatching { runBlocking { data.calendar.startingBetween(da, a) } }
            .getOrDefault(emptyList())
            .map { e -> Triple(e, e.start.atZone(zone).toInstant().toEpochMilli(), e.end.atZone(zone).toInstant().toEpochMilli()) }
            .filter { (_, _, end) -> end > now }
        val events = if (data.calendar.hasPermission()) {
            val vicini = leggi(now - 15 * 60_000L, now + C.HOURS * 3_600_000L)
                // Prima gli impegni con un orario, poi quelli di tutto il giorno.
                .sortedWith(compareBy({ it.first.allDay }, { it.second }))
            // Niente nelle prossime ore: il primo giorno con impegni, anche fra qualche giorno (fino a [C.AVANTI_GIORNI]).
            vicini.ifEmpty {
                val dopo = leggi(now, now + C.AVANTI_GIORNI * 86_400_000L).sortedBy { it.second }
                val giorno = dopo.firstOrNull()?.let { Instant.ofEpochMilli(it.second).atZone(zone).toLocalDate() }
                dopo.filter { Instant.ofEpochMilli(it.second).atZone(zone).toLocalDate() == giorno }
                    .sortedWith(compareBy({ it.first.allDay }, { it.second }))
            }.take(C.MAX_EVENTS)
        } else emptyList()
        val today = LocalDate.now()
        val startOfDay = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val tasks = runCatching { runBlocking { data.tasks.observeDueBy(today).first() } }.getOrDefault(emptyList())
        val open = tasks.filter { !it.done }
        val doneToday = tasks.count { it.done && (it.completedAt ?: 0L) >= startOfDay }
        val shown = open.sortedWith(compareBy({ it.due }, { it.time })).take(C.MAX_TASKS)
        val closed = tasks.filter { it.done && it.parentId == null && (it.completedAt ?: 0L) >= startOfDay }
            .sortedByDescending { it.completedAt ?: 0L }.take(C.MAX_TASKS)
        fun dueOf(t: eu.eurise.core.data.model.Task): Long {
            val day = t.due ?: return 0L
            return (t.time?.let { day.atTime(it) } ?: day.atStartOfDay()).atZone(zone).toInstant().toEpochMilli()
        }
        return Bundle().apply {
            putBoolean(C.KEY_EV_PERM, data.calendar.hasPermission())
            putStringArray(C.KEY_EV_TITLE, events.map { it.first.title }.toTypedArray())
            putStringArray(C.KEY_EV_PLACE, events.map { it.first.location }.toTypedArray())
            putLongArray(C.KEY_EV_BEGIN, events.map { it.second }.toLongArray())
            putLongArray(C.KEY_EV_END, events.map { it.third }.toLongArray())
            putBooleanArray(C.KEY_EV_ALLDAY, events.map { it.first.allDay }.toBooleanArray())
            putLongArray(C.KEY_EV_ID, events.map { it.first.eventId }.toLongArray())
            putBooleanArray(C.KEY_EV_EDIT, events.map { it.first.writable && !it.first.recurring }.toBooleanArray())
            putLongArray(C.KEY_TASK_ID, shown.map { it.id }.toLongArray())
            putStringArray(C.KEY_TASK_TITLE, shown.map { it.title }.toTypedArray())
            putLongArray(C.KEY_TASK_DUE, shown.map { t ->
                val day = t.due ?: return@map 0L
                (t.time?.let { day.atTime(it) } ?: day.atStartOfDay()).atZone(zone).toInstant().toEpochMilli()
            }.toLongArray())
            putBooleanArray(C.KEY_TASK_LATE, shown.map { t -> t.due?.isBefore(today) == true }.toBooleanArray())
            putBooleanArray(C.KEY_TASK_MED, shown.map { t -> t.listId == TaskList.MEDICINES }.toBooleanArray())
            putInt(C.KEY_TASK_OPEN, open.size)
            putInt(C.KEY_TASK_DONE, doneToday)
            putLongArray(C.KEY_DONE_ID, closed.map { it.id }.toLongArray())
            putStringArray(C.KEY_DONE_TITLE, closed.map { it.title }.toTypedArray())
            putLongArray(C.KEY_DONE_DUE, closed.map { dueOf(it) }.toLongArray())
            // Il meteo già sul telefono (copia dell'app Eurise, al più di tre ore fa): questa chiamata non va in rete.
            val meteo = runCatching { runBlocking { MeteoRepository(context).cached() } }.getOrNull()
            val forecast = meteo?.forecast?.takeIf { meteo.updated > 0 && now - meteo.updated < 3 * 3_600_000L }
            putBoolean(C.KEY_W_OK, forecast != null)
            if (forecast != null) {
                putInt(C.KEY_W_TEMP, forecast.now.temp)
                putString(C.KEY_W_SKY, forecast.now.sky.name)
                val here = LocalDateTime.now(forecast.zone)
                val rain = forecast.hours.firstOrNull { it.time.isAfter(here) && it.rainChance >= 50 }
                putLong(C.KEY_W_RAIN, rain?.time?.atZone(forecast.zone)?.toInstant()?.toEpochMilli() ?: 0L)
                forecast.days.firstOrNull { it.date == here.toLocalDate() }?.let { d ->
                    putInt(C.KEY_W_MIN, d.min); putInt(C.KEY_W_MAX, d.max); putInt(C.KEY_W_RAIN_CHANCE, d.rainChance)
                }
                putInt(C.KEY_W_FEELS, forecast.now.feels)
                putInt(C.KEY_W_WIND, forecast.now.windKmh); putInt(C.KEY_W_GUST, forecast.now.gustKmh); putInt(C.KEY_W_WIND_FROM, forecast.now.windFrom)
                // Pollini solo con il loro servizio acceso (spento di base); la copia sul telefono, mai la rete.
                if (!eu.eurise.core.suite.PrivacyCenter.allowed(eu.eurise.core.suite.PrivacyService.Pollen)) putBoolean(C.KEY_W_POLLEN_OFF, true)
                else meteo?.pollen?.let { putInt(C.KEY_W_POLLEN, it.level.coerceIn(0, 3)); putStringArray(C.KEY_W_POLLEN_TOP, it.top.take(3).toTypedArray()) }
            }
        }
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}
