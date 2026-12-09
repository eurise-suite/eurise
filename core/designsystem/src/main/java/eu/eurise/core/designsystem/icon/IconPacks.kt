package eu.eurise.core.designsystem.icon

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.concurrent.ConcurrentHashMap

/** Un pacchetto di icone installato sul telefono (per launcher). */
data class IconPack(val packageName: String, val label: String)

/**
 * I pacchetti di icone per launcher (ADW, Nova, Lawnchair…): un `appfilter.xml` che lega ogni attività al nome di un
 * disegno del pacchetto. Usati dalla Scrivania e dalla Postazione (9 dicembre 2026: spostati qui dalla Scrivania).
 *
 * Sicurezza: del pacchetto si leggono solo risorse (l'XML e i disegni), nessun codice. I disegni si gonfiano con il
 * caricatore di classi di chi li chiede, quindi un disegno «personalizzato» del pacchetto non può far partire codice suo.
 * Un disegno troppo grande o rotto non fa cadere chi lo chiede: [drawable] restituisce null (anche per OutOfMemoryError).
 * Chi lo usa deve dichiarare in `<queries>` le azioni di [actions], altrimenti da Android 11 non vede i pacchetti.
 */
object IconPacks {
    /** Le azioni con cui i pacchetti di icone si fanno trovare dai launcher. */
    val actions = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "com.anddoes.launcher.THEME",
        "com.gau.go.launcherex.theme",
        "app.lawnchair.icons.THEMED_ICON",
    )

    /** I pacchetti di icone installati, per nome. */
    fun installed(context: Context): List<IconPack> {
        val pm = context.packageManager
        return actions.flatMap { action -> runCatching { pm.queryIntentActivities(Intent(action), 0) }.getOrDefault(emptyList()) }
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .filter { it.first != context.packageName }
            .map { IconPack(it.first, it.second) }
            .sortedBy { it.label.lowercase() }
    }

    private class Pack(val resources: Resources, val packageName: String, val map: Map<String, String>)

    private val packs = ConcurrentHashMap<String, Pack>()

    private fun pack(context: Context, packageName: String): Pack? = packs[packageName] ?: runCatching {
        val res = context.packageManager.getResourcesForApplication(packageName)
        Pack(res, packageName, readFilter(res, packageName)).also { packs[packageName] = it }
    }.getOrNull()

    /** Da chiamare quando un pacchetto si aggiorna o si toglie: la sua mappa si rilegge alla prossima richiesta. */
    fun forget(packageName: String) {
        packs.remove(packageName)
    }

    /** Legge `appfilter.xml` (tra le risorse xml o negli assets): componente → nome del disegno. */
    private fun readFilter(res: Resources, packageName: String): Map<String, String> {
        val id = res.getIdentifier("appfilter", "xml", packageName)
        val parser: XmlPullParser = if (id != 0) res.getXml(id) else {
            val stream = runCatching { res.assets.open("appfilter.xml") }.getOrNull() ?: return emptyMap()
            XmlPullParserFactory.newInstance().newPullParser().apply { setInput(stream, "UTF-8") }
        }
        return parseFilter(parser)
    }

    /** Al massimo tante voci: un `appfilter.xml` enorme non riempie la memoria (i pacchetti veri ne hanno qualche migliaio). */
    private const val MAX_ITEMS = 50_000

    fun parseFilter(parser: XmlPullParser): Map<String, String> {
        val out = HashMap<String, String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && out.size < MAX_ITEMS) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                componentKey(component)?.let { key -> if (!drawable.isNullOrBlank()) out.putIfAbsent(key, drawable) }
            }
            event = parser.next()
        }
        return out
    }

    /** `ComponentInfo{pacchetto/classe}` → `pacchetto/classe`, con la classe sempre scritta per intero. */
    fun componentKey(raw: String?): String? {
        val inner = raw?.substringAfter('{', "")?.substringBefore('}')?.trim().orEmpty()
        val pkg = inner.substringBefore('/', "").takeIf { it.isNotEmpty() } ?: return null
        val cls = inner.substringAfter('/', "").takeIf { it.isNotEmpty() } ?: return null
        return "$pkg/${if (cls.startsWith('.')) pkg + cls else cls}"
    }

    /** Il disegno del pacchetto [packageName] per [component]; nullo se il pacchetto non lo copre o il disegno non si legge. */
    fun drawable(context: Context, packageName: String, component: ComponentName): Drawable? {
        val pack = pack(context, packageName) ?: return null
        val name = pack.map["${component.packageName}/${component.className}"] ?: return null
        return try {
            val id = pack.resources.getIdentifier(name, "drawable", pack.packageName).takeIf { it != 0 }
                ?: pack.resources.getIdentifier(name, "mipmap", pack.packageName).takeIf { it != 0 }
                ?: return null
            pack.resources.getDrawableForDensity(id, context.resources.displayMetrics.densityDpi, null)
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** Vero se il pacchetto è ancora installato. */
    fun exists(context: Context, packageName: String): Boolean =
        runCatching { context.packageManager.getApplicationInfo(packageName, 0); true }.getOrDefault(false)
}
