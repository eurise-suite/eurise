package eu.eurise.browser

import eu.eurise.core.designsystem.component.DataOut
import eu.eurise.core.designsystem.component.Jurisdiction
import eu.eurise.core.designsystem.component.privacyScore
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Indirizzi del Browser, senza Android (si provano con i test): cosa scritto nella barra diventa un sito o una
 * ricerca, e i link da condividere perdono i parametri che servono solo a tracciare (tavola BrwCondividi).
 */
object Links {

    /**
     * Motori di ricerca della barra (BrwMotore); Brave Search di base. Ricevono la domanda: [out] dice se anche chi sei;
     * [where]: il paese. [level]: grado di privacy su 10, con [hiddenIp] tacchette in più se la rete passa da VPN o Tor.
     */
    data class Engine(
        val id: String, val label: String, val url: String, val sub: String, val where: Jurisdiction,
        val out: DataOut = DataOut.Minimal, val closed: Boolean = false,
    ) {
        val level: Int get() = level(0)
        fun level(hiddenIp: Int) = privacyScore(out, where, closed = closed, hiddenIp = hiddenIp)
    }

    val ENGINES = listOf(
        Engine("brave", "Brave Search", "https://search.brave.com/search?q=%s", "indice proprio · USA", Jurisdiction.US),
        Engine("qwant", "Qwant", "https://www.qwant.com/?q=%s", "Francia, UE", Jurisdiction.EU),
        Engine("ecosia", "Ecosia", "https://www.ecosia.org/search?q=%s", "Germania, UE", Jurisdiction.EU),
        Engine("ddg", "DuckDuckGo", "https://duckduckgo.com/?q=%s", "risultati Bing · USA", Jurisdiction.US),
        Engine("startpage", "Startpage", "https://www.startpage.com/do/search?q=%s", "risultati Google anonimi · Paesi Bassi", Jurisdiction.EU),
        // Servizi chiusi: si possono scegliere, ma in fondo e con una tacchetta su dieci (regola del 12 novembre: decide la persona).
        Engine("google", "Google", "https://www.google.com/search?q=%s", "Google · USA · le ricerche legate a te e alla pubblicità", Jurisdiction.US, DataOut.Profiled, closed = true),
        Engine("bing", "Bing", "https://www.bing.com/search?q=%s", "Microsoft · USA · le ricerche legate a te e alla pubblicità", Jurisdiction.US, DataOut.Profiled, closed = true),
    )

    fun engine(id: String?): Engine = ENGINES.firstOrNull { it.id == id } ?: ENGINES.first()

    private val SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")
    private val HOST = Regex("^(localhost|(\\d{1,3}\\.){3}\\d{1,3}|([\\p{L}\\d-]+\\.)+[\\p{L}]{2,})(:\\d+)?(/.*)?$")

    /** Ciò che si scrive nella barra: un indirizzo («eurise.eu», «https://…») o una ricerca col motore [engine]. */
    fun resolve(input: String, engine: Engine): String {
        val t = input.trim()
        if (t.isEmpty()) return "about:blank"
        if (t.contains(' ')) return search(t, engine)
        if (SCHEME.containsMatchIn(t) && (t.startsWith("http") || t.startsWith("about:") || t.startsWith("file:") || t.startsWith("data:"))) return t
        if (HOST.matches(t)) return "https://$t"
        return search(t, engine)
    }

    private val WEB_LINK = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)

    /**
     * Un indirizzo che arriva da un'altra app (link toccato, «Condividi», ricerca): solo siti web. `file:`, `data:`,
     * `about:`, `javascript:`, `resource:` e gli altri schemi diventano una ricerca, perché un'app qualunque poteva far
     * aprire qui i file privati del Browser (profilo, cookie) o una pagina `data:` costruita da lei (5 dicembre 2026).
     * Un testo condiviso con dentro un link apre il link (prima diventava la ricerca di tutto il testo).
     */
    fun fromOtherApp(input: String, engine: Engine): String {
        val t = input.trim()
        if (t.isEmpty()) return "about:blank"
        val scheme = SCHEME.find(t)?.value?.dropLast(1)?.lowercase()
        if (scheme == "http" || scheme == "https") return if (t.contains(' ')) WEB_LINK.find(t)?.value ?: search(t, engine) else t
        WEB_LINK.find(t)?.let { return it.value }
        if (scheme != null && !HOST.matches(t)) return search(t, engine)
        return resolve(t, engine)
    }

    /** Vero per un indirizzo http o https. */
    fun isWeb(url: String): Boolean = url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

    /** Gli schemi che apre il motore stesso; tutti gli altri link di una pagina vanno a un'altra app ([External]). */
    private val ENGINE_SCHEMES = setOf("http", "https", "about", "data", "blob", "file", "resource", "moz-extension", "view-source", "javascript", "chrome", "jar", "moz-icon")

    /** Vero se un link della pagina lo apre il motore; falso se va a un'altra app (`tel:`, `mailto:`, `intent:`…). */
    fun opensInEngine(url: String): Boolean {
        val scheme = SCHEME.find(url.trim())?.value?.dropLast(1)?.lowercase() ?: return true
        return scheme in ENGINE_SCHEMES
    }

    fun search(q: String, engine: Engine) = engine.url.format(URLEncoder.encode(q.trim(), "UTF-8").replace("+", "%20"))

    /** Se [url] è una pagina di risultati di un nostro motore, la ricerca fatta (per mostrarla nella barra). */
    fun queryOf(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host ?: return null
        if (ENGINES.none { e -> runCatching { URI(e.url.replace("%s", "x")).host }.getOrNull() == host }) return null
        val q = uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("q=") }?.substringAfter("q=") ?: return null
        return runCatching { URLDecoder.decode(q, "UTF-8") }.getOrNull()
    }

    /** Il nome da mostrare: «eurise.eu» invece di «https://www.eurise.eu/…». */
    fun host(url: String): String = runCatching { URI(url).host?.removePrefix("www.") }.getOrNull() ?: url

    private val TRACKING = setOf(
        "fbclid", "gclid", "gclsrc", "dclid", "gbraid", "wbraid", "msclkid", "mc_eid", "mc_cid", "igshid", "igsh",
        "yclid", "twclid", "ttclid", "li_fat_id", "_hsenc", "_hsmi", "mkt_tok", "oly_anon_id", "oly_enc_id",
        "vero_id", "rb_clickid", "s_cid", "ref_src", "ref_url", "spm", "scm", "si", "feature", "pp",
    )

    /** Il link senza utm_* e gli altri parametri di tracciamento (tavola BrwCondividi). L'ancora resta. */
    fun clean(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull() ?: return url
        val query = uri.rawQuery ?: return url
        val host = uri.host.orEmpty()
        val kept = query.split('&').filter { p ->
            val key = p.substringBefore('=').lowercase()
            val youtubeSi = key == "si" || key == "feature" || key == "pp"
            !(key.startsWith("utm_") || (key in TRACKING && (!youtubeSi || host.contains("youtu"))))
        }
        val base = url.substringBefore('?')
        val fragment = uri.rawFragment?.let { "#$it" }.orEmpty()
        return if (kept.isEmpty()) base + fragment else base + "?" + kept.joinToString("&") + fragment
    }
}
