package eu.eurise.feature.launcher.settings

import eu.eurise.feature.launcher.home.decodePageSlots
import eu.eurise.feature.launcher.home.decodePages
import eu.eurise.feature.launcher.home.encodePageSlots
import eu.eurise.feature.launcher.home.encodePages
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import eu.eurise.core.designsystem.theme.CalendarTint
import eu.eurise.feature.launcher.apps.BarCategory
import eu.eurise.feature.launcher.apps.DefaultBarCategories
import eu.eurise.feature.launcher.home.toHomeSlot
import eu.eurise.feature.launcher.apps.decodeAppOrder
import eu.eurise.feature.launcher.apps.decodeCategories
import eu.eurise.feature.launcher.apps.encodeAppOrder
import eu.eurise.feature.launcher.apps.encodeCategories
import eu.eurise.feature.launcher.folders.AppFolder
import eu.eurise.feature.launcher.folders.decodeFolders
import eu.eurise.feature.launcher.folders.encodeFolders
import eu.eurise.feature.launcher.summary.CardKind
import eu.eurise.feature.launcher.summary.DefaultLeftCards
import eu.eurise.feature.launcher.summary.PlacedCard
import eu.eurise.feature.launcher.summary.decodeCards
import eu.eurise.feature.launcher.summary.encode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Colore d'accento della Scrivania: una delle otto tinte della suite oppure un colore scelto dall'utente.
 * Ogni tinta ha una versione per il giorno e una più chiara per la sera.
 */
/**
 * Tinte in più rispetto a quelle dei calendari: completano i colori secondari (un arancio vero e un viola
 * bluastro) e aggiungono cuoio, verde inglese e azzurro costiera. Servono per l'accento e per le icone.
 */
enum class ExtraTint(
    val light: Color,
    val dark: Color,
    /** Una sfumatura al posto del colore pieno, dove l'accento riempie una forma (bolle delle icone, campione). */
    val gradientLight: List<Color>? = null,
    val gradientDark: List<Color>? = null,
    /** Fuori dai colori «Vario» delle icone e delle categorie: aggiungerla non cambia i colori già assegnati. */
    val inPalette: Boolean = true,
) {
    Arancio(Color(0xFFB8621E), Color(0xFFF2A866)),
    Viola(Color(0xFF5A4BA0), Color(0xFFB3A6F0)),
    Cuoio(Color(0xFF7A4A2A), Color(0xFFC9956B)),
    VerdeInglese(Color(0xFF1F4D3A), Color(0xFF7FB59A)),
    AzzurroCostiera(Color(0xFF1E78A8), Color(0xFF7CC4EA)),

    /**
     * Il ceruleo del gufo del Browser (17 novembre 2026), con la stessa sfumatura del suo tondo: dal ceruleo chiaro in
     * alto al blu profondo in basso; di sera più chiaro, perché si legga sul fondo scuro.
     */
    Ceruleo(
        // Pieno (scelto dal proprietario sulle tavole IcoCeruleo e IcoCeruleoNotte, 17 novembre): di giorno il blu E,
        // verso l'intenso del gufo; di sera la versione schiarita del blu F, che sul fondo Notte si legge.
        Color(0xFF0552DC), Color(0xFF85A4F1),
        gradientLight = listOf(Color(0xFF2AA2E2), Color(0xFF1298DF), Color(0xFF003AC7)),
        gradientDark = listOf(Color(0xFF7CC8F0), Color(0xFF5EB9E9), Color(0xFF4F7FEA)),
        inPalette = false,
    ),

    /**
     * I due cangianti della Postazione (29 novembre 2026, «uniforma conservandoli entrambi»): petrolio e ottone con la
     * loro sfumatura, ora scelte della suite come il Ceruleo, così Scrivania, Postazione e le altre app hanno lo stesso
     * accento qualunque sia il punto da cui lo si sceglie.
     */
    PetrolioCangiante(
        Color(0xFF0E6E74), Color(0xFF8CC3C0),
        gradientLight = listOf(Color(0xFF2BA3A0), Color(0xFF13858A), Color(0xFF0B4F6C)),
        gradientDark = listOf(Color(0xFF5E9E9C), Color(0xFF3F7F84), Color(0xFF2B5A6A)),
        inPalette = false,
    ),
    OttoneCangiante(
        Color(0xFF8A6420), Color(0xFFD6B572),
        gradientLight = listOf(Color(0xFFD9A441), Color(0xFFB98429), Color(0xFF8A6420)),
        gradientDark = listOf(Color(0xFFC9A35A), Color(0xFFA8843F), Color(0xFF7C6130)),
        inPalette = false,
    ),
}

/** Colori per i simboli delle icone quando si sceglie "Vario": tutte le tinte tranne la Grafite. */
val IconPalette: List<Color> =
    CalendarTint.entries.filter { it != CalendarTint.Grafite }.map { it.dark } + ExtraTint.entries.filter { it.inPalette }.map { it.dark }

sealed interface Accent {
    data class Suite(val tint: CalendarTint) : Accent
    data class Extra(val tint: ExtraTint) : Accent
    data class Custom(val argb: Int) : Accent

    fun color(dark: Boolean): Color = when (this) {
        is Suite -> if (dark) tint.dark else tint.light
        is Extra -> if (dark) tint.dark else tint.light
        is Custom -> Color(argb).let { if (dark) lighten(it) else it }
    }

    /** La sfumatura dell'accento, se ne ha una (Ceruleo, come il gufo del Browser); null per i colori pieni. */
    fun gradient(dark: Boolean): List<Color>? = (this as? Extra)?.tint?.let { if (dark) it.gradientDark else it.gradientLight }

    fun encode(): String = when (this) {
        is Suite -> "suite:${tint.name}"
        is Extra -> "extra:${tint.name}"
        is Custom -> "custom:$argb"
    }

    companion object {
        val Default: Accent = Suite(CalendarTint.Ottone)

        fun decode(raw: String?): Accent = when {
            raw == null -> Default
            raw.startsWith("suite:") -> CalendarTint.entries.firstOrNull { it.name == raw.removePrefix("suite:") }?.let { Suite(it) } ?: Default
            raw.startsWith("extra:") -> ExtraTint.entries.firstOrNull { it.name == raw.removePrefix("extra:") }?.let { Extra(it) } ?: Default
            raw.startsWith("custom:") -> raw.removePrefix("custom:").toIntOrNull()?.let { Custom(it) } ?: Default
            else -> Default
        }

        /** Sopra le scene scure il colore scelto si schiarisce perché resti leggibile. */
        private fun lighten(c: Color): Color {
            val l = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
            if (l > 0.55f) return c
            val k = 0.5f
            return Color(c.red + (1 - c.red) * k, c.green + (1 - c.green) * k, c.blue + (1 - c.blue) * k)
        }
    }
}

/** Impostazioni della home: griglia dei preferiti, icone, accento e schede del Riepilogo. */
data class LauncherSettings(
    val columns: Int = 5,
    val rows: Int = 1,
    val iconSize: Int = 56,
    val showLabels: Boolean = true,
    /**
     * Bolle che si adattano (tavole ScrBolleAdatta*): quelle a elenco seguono il contenuto, si accorciano quando c'è poco e
     * si allungano quando c'è tanto. [adaptiveMax] 0 = senza limite, altrimenti al massimo 1/[adaptiveMax] dello schermo.
     */
    val adaptiveBubbles: Boolean = true,
    val adaptiveMax: Int = 0,
    /** Il numero del giorno nell'Agenda col carattere della suite invece che arrotondato (lo legge l'Agenda). */
    val agendaNumberOurs: Boolean = false,
    /** Simboli delle icone colorati per categoria (falso) o con colori vari per app (vero). */
    val variedIcons: Boolean = false,
    /** Colore del simbolo preso dall'icona originale dell'app e portato alla tinta della suite più vicina. */
    val appIconColors: Boolean = true,
    /** Tema «Sfondo delle bolle»: la bolla delle icone segue il colore delle bolle (di sera scura); falso: sempre chiara. */
    val iconsFollowBubbles: Boolean = true,
    /** Tema delle icone: [IconThemes.EURISE] (tondi della suite), [IconThemes.SYSTEM] (icone originali) o il pacchetto di un tema installato. */
    val iconTheme: String = eu.eurise.feature.launcher.apps.IconThemes.BUBBLE_GLASS,
    /** Forma delle icone: «auto» (quella dello stile) o una delle [eu.eurise.feature.launcher.apps.IconStyles.shapes]. */
    val iconShape: String = eu.eurise.feature.launcher.apps.IconStyles.SHAPE_AUTO,
    /** Nome per il saluto della home ("Buongiorno, …!"); vuoto per il solo saluto. */
    val userName: String = "",
    val accent: Accent = Accent.Default,
    val cards: List<PlacedCard> = decodeCards(null),
    /** Schede della pagina a sinistra della home. */
    val leftCards: List<PlacedCard> = DefaultLeftCards,
    /** Le schede (bolle) della home, nell'ordine, con larghezza, altezza e legame. */
    val homeSlots: List<eu.eurise.feature.launcher.home.HomeSlot> = eu.eurise.feature.launcher.home.DefaultHomeSlots,
    /** Categorie della barra in basso, da 2 a 9, nell'ordine scelto. */
    val categories: List<BarCategory> = DefaultBarCategories,
    /** App spostate a mano in un'altra categoria: chiave dell'app → id della categoria. */
    val categoryOverrides: Map<String, String> = emptyMap(),
    /** Ordine delle app dentro ogni categoria, scelto trascinandole: id della categoria → chiavi delle app. */
    val appOrder: Map<String, List<String>> = emptyMap(),
    /** App scelte per i pulsanti accanto all'ora (chiave dell'app); nulle per quelle predefinite. */
    /** Le bolle delle pagine a destra e a sinistra della home: stesso modello della home. */
    val rightSlots: List<eu.eurise.feature.launcher.home.HomeSlot> = emptyList(),
    val leftSlots: List<eu.eurise.feature.launcher.home.HomeSlot> = emptyList(),
    /** Scorrere in giù apre il Pannello Eurise; spento non succede nulla e resta la tendina di sistema, dal bordo in alto. */
    val pullPanel: Boolean = false,
    /** Scorrere in su apre la ricerca universale (c'è sempre la lente nella barra). */
    val swipeSearch: Boolean = false,
    /** Ricerca per mancini: contatti e app partono da sinistra invece che da destra. */
    val leftHanded: Boolean = false,
    /** Web app di AI aggiunte dall'utente: nome e indirizzo, con %s al posto della domanda se il sito lo consente. */
    val aiWebApps: List<Pair<String, String>> = emptyList(),
    val quickGallery: String? = null,
    val quickCamera: String? = null,
    /** Cartelle di app, sulla home o nelle categorie. */
    val folders: List<AppFolder> = emptyList(),
    /** Cosa fa cambiare lo sfondo. */
    val wallpaper: eu.eurise.feature.launcher.home.WallpaperOptions = eu.eurise.feature.launcher.home.WallpaperOptions(),
    /** Tema: 0 segue lo sfondo, 1 sempre chiaro, 2 sempre scuro. */
    val themeMode: Int = 0,
    /** Bolla Codici e consegne: legge i testi delle notifiche per trovarli (spenta finché l'utente non la accende). */
    val readCodes: Boolean = false,
    /** Le pagine della Scrivania nell'ordine scelto (tavole ScrPag*): le tre di sempre più quelle dell'utente. */
    val pages: List<eu.eurise.feature.launcher.home.DeskPage> = eu.eurise.feature.launcher.home.DeskPage.Defaults,
    /** La pagina da cui parte la Scrivania (e dove porta il tasto Home). */
    val startPage: String = eu.eurise.feature.launcher.home.DeskPage.HOME,
    /** La pagina con la stella: dove va un'app con «Aggiungi alla Scrivania» al primo tocco. */
    val addPage: String = eu.eurise.feature.launcher.home.DeskPage.HOME,
    /** Le bolle (e le app) delle pagine create dall'utente: id della pagina → bolle. */
    val pageSlots: Map<String, List<eu.eurise.feature.launcher.home.HomeSlot>> = emptyMap(),
) {
    /** Le bolle di una pagina qualsiasi; nulle per la home, che ha i suoi preferiti e le sue bolle. */
    fun slotsOf(page: String): List<eu.eurise.feature.launcher.home.HomeSlot> = when (page) {
        eu.eurise.feature.launcher.home.DeskPage.LEFT -> leftSlots
        eu.eurise.feature.launcher.home.DeskPage.RIGHT -> rightSlots
        eu.eurise.feature.launcher.home.DeskPage.HOME -> homeSlots
        else -> pageSlots[page].orEmpty()
    }

    fun withSlots(page: String, slots: List<eu.eurise.feature.launcher.home.HomeSlot>): LauncherSettings = when (page) {
        eu.eurise.feature.launcher.home.DeskPage.LEFT -> copy(leftSlots = slots)
        eu.eurise.feature.launcher.home.DeskPage.RIGHT -> copy(rightSlots = slots)
        eu.eurise.feature.launcher.home.DeskPage.HOME -> copy(homeSlots = slots)
        else -> copy(pageSlots = pageSlots + (page to slots))
    }

    val maxFavorites: Int get() = columns * rows

    companion object {
        val ColumnChoices = 4..6
        val RowChoices = 1..4
        val IconSizes = 44..68
    }
}

/** Salva le impostazioni sul telefono; nessun account, nessuna sincronizzazione. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("eurise_launcher", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(migrate(load()))

    // L'accento si sceglie anche dalla Postazione (AppearanceProvider, metodo «setAccent», solo suite): la Scrivania lo
    // segue subito. Il riferimento resta qui perché le preferenze tengono gli ascoltatori solo debolmente.
    private val accentListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
        if (key == "accent") {
            val a = Accent.decode(p.getString("accent", null))
            if (a != _settings.value.accent) _settings.value = _settings.value.copy(accent = a)
        }
    }

    init { prefs.registerOnSharedPreferenceChangeListener(accentListener) }

    /** Con l'accoglienza la home ospita due righe di preferiti con icone un poco più piccole (una volta sola). */
    private fun migrate(s: LauncherSettings): LauncherSettings {
        if (prefs.getBoolean("welcome_v1", false)) return migrateDaily(s)
        prefs.edit().putBoolean("welcome_v1", true).putInt("grid_rows", maxOf(2, s.rows)).putInt("icon_size", minOf(48, s.iconSize)).apply()
        return migrateDaily(s.copy(rows = maxOf(2, s.rows), iconSize = minOf(48, s.iconSize)))
    }

    /** Le sei bolle nuove arrivano sulla home, dopo quelle che ci sono già (una volta sola; si tolgono dal catalogo). */
    private fun migrateBubbles(s: LauncherSettings): LauncherSettings {
        if (prefs.getBoolean("bubbles_v1", false)) return s
        val kinds = listOf("today_tasks", "next_event", "meds", "clock", "memo", "codes")
            .mapNotNull { eu.eurise.feature.launcher.home.HomeKind.byId(it) }
        val slots = s.homeSlots + kinds.filter { k -> s.homeSlots.none { it.kind == k } }
            .map { eu.eurise.feature.launcher.home.HomeSlot(it, it.defaultWidth) }
        prefs.edit().putBoolean("bubbles_v1", true)
            .putString("home_slots", eu.eurise.feature.launcher.home.encodeHomeSlots(slots)).apply()
        return s.copy(homeSlots = slots)
    }

    /** Oroscopo e Ricetta del giorno arrivano nella pagina a sinistra (una volta sola). */
    private fun migrateDaily(s: LauncherSettings): LauncherSettings {
        if (prefs.getBoolean("daily_v1", false)) return migrateBubbles(s)
        val added = s.leftCards + listOf(CardKind.Horoscope, CardKind.Recipe)
            .filter { k -> s.leftCards.none { it.kind == k } && s.cards.none { it.kind == k } }
            .map { PlacedCard(it, it.defaultSize) }
        prefs.edit().putBoolean("daily_v1", true).putString("left_cards", added.encode()).apply()
        return migrateBubbles(s.copy(leftCards = added))
    }
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value).let {
            it.copy(
                columns = it.columns.coerceIn(LauncherSettings.ColumnChoices),
                rows = it.rows.coerceIn(LauncherSettings.RowChoices),
                iconSize = it.iconSize.coerceIn(LauncherSettings.IconSizes),
            )
        }
        _settings.value = next
        prefs.edit()
            .putInt("grid_columns", next.columns)
            .putInt("grid_rows", next.rows)
            .putInt("icon_size", next.iconSize)
            .putBoolean("show_labels", next.showLabels)
            .putBoolean(ADAPTIVE_KEY, next.adaptiveBubbles)
            .putInt("adaptive_max", next.adaptiveMax)
            .putBoolean("agenda_number_ours", next.agendaNumberOurs)
            .putBoolean("varied_icons", next.variedIcons)
            .putBoolean("app_icon_colors", next.appIconColors)
            .putBoolean("icons_follow_bubbles", next.iconsFollowBubbles)
            .putString("icon_theme", next.iconTheme)
            .putString("icon_shape", next.iconShape)
            .putString("user_name", next.userName)
            .putString("accent", next.accent.encode())
            .putString("cards", next.cards.encode())
            .putString("left_cards", next.leftCards.encode())
            .putString("home_slots", eu.eurise.feature.launcher.home.encodeHomeSlots(next.homeSlots))
            .putString("bar_categories", next.categories.encodeCategories())
            .putString("category_overrides", next.categoryOverrides.entries.joinToString("\n") { "${it.key}=${it.value}" })
            .putString("app_order", next.appOrder.encodeAppOrder())
            .putString("right_slots", eu.eurise.feature.launcher.home.encodeHomeSlots(next.rightSlots))
            .putString("left_slots", eu.eurise.feature.launcher.home.encodeHomeSlots(next.leftSlots))
            .putBoolean("pull_panel", next.pullPanel)
            .putBoolean("swipe_search", next.swipeSearch)
            .putBoolean("left_handed", next.leftHanded)
            .putString("ai_web_apps", next.aiWebApps.joinToString("\n") { "${it.first}\t${it.second}" })
            .putString("quick_gallery", next.quickGallery)
            .putString("quick_camera", next.quickCamera)
            .putString("folders", next.folders.encodeFolders())
            .putBoolean("wp_season", next.wallpaper.season)
            .putBoolean("wp_weather", next.wallpaper.weather)
            .putBoolean("wp_holidays", next.wallpaper.holidays)
            .putBoolean("wp_moment", next.wallpaper.moment)
            .putString("wp_fixed", next.wallpaper.fixed)
            .putInt("theme_mode", next.themeMode)
            .putBoolean("read_codes", next.readCodes)
            .putString("desk_pages", next.pages.encodePages())
            .putString("start_page", next.startPage)
            .putString("add_page", next.addPage)
            .putString("page_slots", next.pageSlots.encodePageSlots())
            .apply()
    }

    /** Le pagine laterali usano ora le bolle della home: la prima volta si convertono le schede già disposte. */
    private fun sideSlots(key: String, cards: List<PlacedCard>): List<eu.eurise.feature.launcher.home.HomeSlot> =
        if (prefs.contains(key)) eu.eurise.feature.launcher.home.decodeHome(prefs.getString(key, ""))
        else cards.mapNotNull { it.toHomeSlot() }

    private fun load() = LauncherSettings(
        columns = prefs.getInt("grid_columns", 5),
        rows = prefs.getInt("grid_rows", 1),
        iconSize = prefs.getInt("icon_size", 56),
        showLabels = prefs.getBoolean("show_labels", true),
        adaptiveBubbles = prefs.getBoolean(ADAPTIVE_KEY, true),
        adaptiveMax = prefs.getInt("adaptive_max", 0),
        agendaNumberOurs = prefs.getBoolean("agenda_number_ours", false),
        variedIcons = prefs.getBoolean("varied_icons", false),
        appIconColors = prefs.getBoolean("app_icon_colors", true),
        iconsFollowBubbles = prefs.getBoolean("icons_follow_bubbles", true),
        iconTheme = prefs.getString("icon_theme", null) ?: eu.eurise.feature.launcher.apps.IconThemes.BUBBLE_GLASS,
        iconShape = prefs.getString("icon_shape", null) ?: eu.eurise.feature.launcher.apps.IconStyles.SHAPE_AUTO,
        userName = prefs.getString("user_name", "").orEmpty(),
        accent = Accent.decode(prefs.getString("accent", null)),
        cards = decodeCards(prefs.getString("cards", null)),
        leftCards = decodeCards(prefs.getString("left_cards", null), DefaultLeftCards),
        homeSlots = eu.eurise.feature.launcher.home.decodeHome(prefs.getString("home_slots", null)),
        categories = decodeCategories(prefs.getString("bar_categories", null)),
        categoryOverrides = prefs.getString("category_overrides", "").orEmpty().lines()
            .mapNotNull { line -> line.substringBeforeLast('=', "").takeIf { it.isNotEmpty() }?.let { it to line.substringAfterLast('=') } }
            .toMap(),
        appOrder = decodeAppOrder(prefs.getString("app_order", null)),
        rightSlots = sideSlots("right_slots", decodeCards(prefs.getString("cards", null))),
        leftSlots = sideSlots("left_slots", decodeCards(prefs.getString("left_cards", null), DefaultLeftCards)),
        pullPanel = prefs.getBoolean("pull_panel", false),
        swipeSearch = prefs.getBoolean("swipe_search", false),
        leftHanded = prefs.getBoolean("left_handed", false),
        aiWebApps = prefs.getString("ai_web_apps", "").orEmpty().lines().mapNotNull { l ->
            l.split('\t').takeIf { it.size == 2 }?.let { it[0] to it[1] }
        },
        quickGallery = prefs.getString("quick_gallery", null),
        quickCamera = prefs.getString("quick_camera", null),
        folders = decodeFolders(prefs.getString("folders", null)),
        wallpaper = eu.eurise.feature.launcher.home.WallpaperOptions(
            season = prefs.getBoolean("wp_season", true),
            weather = prefs.getBoolean("wp_weather", true),
            holidays = prefs.getBoolean("wp_holidays", true),
            moment = prefs.getBoolean("wp_moment", true),
            fixed = prefs.getString("wp_fixed", null),
        ),
        themeMode = prefs.getInt("theme_mode", 0),
        readCodes = prefs.getBoolean("read_codes", false),
        pages = decodePages(prefs.getString("desk_pages", null)),
        startPage = prefs.getString("start_page", null) ?: eu.eurise.feature.launcher.home.DeskPage.HOME,
        addPage = prefs.getString("add_page", null) ?: eu.eurise.feature.launcher.home.DeskPage.HOME,
        pageSlots = decodePageSlots(prefs.getString("page_slots", null)),
    )
}

/** Colore personale da tonalità (0–360) e luminosità (0–1), saturazione fissa per restare nello stile. */
fun customColor(hue: Float, light: Float): Int =
    Color.hsl(hue.coerceIn(0f, 360f), 0.45f, light.coerceIn(0.2f, 0.75f)).toArgb()

/**
 * Bolle che si adattano: accese di base dal 18 novembre 2026 (giro 837 e seguenti), su richiesta del proprietario. La
 * chiave è nuova perché la vecchia («adaptive_bubbles») era già salvata spenta su ogni telefono: così l'opzione si
 * accende una volta anche dove l'app c'era già; chi poi la spegne la ritrova spenta.
 */
private const val ADAPTIVE_KEY = "adaptive_bubbles_on"
