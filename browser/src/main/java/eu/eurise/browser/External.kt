package eu.eurise.browser

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

/** Un link della pagina verso un'altra app, pronto da aprire: l'app che lo apre (se si conosce) e il sito di ripiego. */
class ExternalLink(val intent: Intent, val app: String?, val fallback: String?, val from: String? = null)

/**
 * I link delle pagine che non sono pagine web (`tel:`, `mailto:`, `sms:`, `geo:`, `intent:`, il ritorno dell'accesso di
 * un'app come `eurisechat://login`). Prima del 6 dicembre 2026 il motore li scartava: «Chiama» o «Scrivici» di un sito
 * non facevano nulla e l'accesso SSO della Chat non tornava all'app.
 *
 * Difese, come Chrome e Firefox: la pagina non sceglie mai un'attività precisa (componente e selettore tolti), si aprono
 * solo le attività che si dichiarano apribili dal browser (`BROWSABLE`), nessun permesso sui file passa, mai il Browser
 * stesso. Se il link non l'hai toccato tu (rimando automatico della pagina) si chiede prima ([Tab.externalAsk]).
 */
object External {
    fun of(context: Context, uri: String, from: String? = null): ExternalLink? = build(context, uri)?.let { ExternalLink(it.intent, it.app, it.fallback, from) }

    private fun build(context: Context, uri: String): ExternalLink? {
        val isIntent = uri.startsWith("intent:", ignoreCase = true)
        val intent = runCatching {
            if (isIntent) Intent.parseUri(uri, Intent.URI_INTENT_SCHEME) else Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        }.getOrNull() ?: return null
        val fallback = if (isIntent) intent.getStringExtra("browser_fallback_url")?.takeIf(Links::isWeb) else null
        intent.component = null
        intent.selector = null
        intent.clipData = null
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        intent.addCategory(Intent.CATEGORY_BROWSABLE)
        // Un intent: che porta a una pagina web resta nel Browser (il ripiego, o la pagina stessa).
        val data = intent.dataString
        if (data != null && Links.isWeb(data)) return webOnly(data, fallback)
        val pm = context.packageManager
        val found = runCatching { pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull()
        if (found?.activityInfo?.packageName == context.packageName) return fallback?.let { webOnly(it, null) }
        val app = found?.takeUnless { it.activityInfo?.name == "com.android.internal.app.ResolverActivity" }?.loadLabel(pm)?.toString()
        return ExternalLink(intent, app, fallback)
    }

    /** Solo il sito: nessuna app da aprire, il Browser carica [url]. */
    private fun webOnly(url: String, fallback: String?) = ExternalLink(Intent(), null, fallback ?: url)

    /** Apre il link; senza un'app che lo apre, il sito di ripiego nella scheda o un avviso. */
    fun open(context: Context, link: ExternalLink, tab: Tab) {
        val opened = link.intent.action != null && try {
            context.startActivity(link.intent); true
        } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }
        if (opened) return
        val fallback = link.fallback
        if (fallback != null) tab.load(fallback)
        else Toast.makeText(context, R.string.brw_external_none, Toast.LENGTH_LONG).show()
    }
}
