package eu.eurise.browser

import android.Manifest
import android.content.Context
import org.json.JSONArray
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.ContentPermission

/**
 * Fotocamera, microfono e posizione per i siti (decisione del proprietario, 6 dicembre 2026): prima erano negati a tutti.
 * Ogni sito li chiede e decidi tu: «Solo questa volta», «Sempre su questo sito», «No». Le notifiche dei siti restano
 * negate (nessuna domanda). Android chiede il suo permesso solo dopo il tuo sì al sito, mai prima.
 *
 * - La posizione la ricorda il motore (con «Sempre» e «No»): si vede e si dimentica in Impostazioni › Siti. «Solo questa
 *   volta» vale fino alla pagina dopo: il motore la segnerebbe per sempre, quindi qui si annota e si rimette «da chiedere».
 * - Fotocamera e microfono il motore non li ricorda: le scelte «Sempre» e «No» stanno qui, per origine (schema, nome e
 *   porta). Nelle schede private non si ricorda nulla.
 * - Solo la pagina principale: un riquadro di un altro sito dentro la pagina non riceve fotocamera né microfono.
 */
object SitePermissions {
    enum class Kind(val label: Int, val android: List<String>) {
        Location(R.string.brw_perm_location, listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)),
        Camera(R.string.brw_perm_camera, listOf(Manifest.permission.CAMERA)),
        Microphone(R.string.brw_perm_microphone, listOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.MODIFY_AUDIO_SETTINGS)),
    }

    enum class Answer { Once, Always, Never }

    /** I permessi di Android che il motore può chiedere e che concediamo solo per una domanda di un sito. */
    val ANDROID: Set<String> = Kind.entries.flatMap { it.android }.toSet()

    private const val PREFS = "permessi_siti"
    private const val ONCE = "una_volta"

    /** «https://esempio.it» (porta compresa se non è quella solita); null se non è una pagina web. */
    fun origin(uri: String?): String? = runCatching {
        val u = java.net.URI(uri ?: return null)
        val scheme = u.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        val host = u.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        val port = if (u.port == -1 || (scheme == "https" && u.port == 443) || (scheme == "http" && u.port == 80)) "" else ":${u.port}"
        "$scheme://$host$port"
    }.getOrNull()

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** La scelta ricordata per fotocamera o microfono: true sì, false no, null da chiedere. */
    fun stored(c: Context, origin: String, kind: Kind): Boolean? {
        val v = prefs(c).getString("$origin|${kind.name}", null) ?: return null
        return v == "allow"
    }

    fun store(c: Context, origin: String, kind: Kind, allow: Boolean) {
        prefs(c).edit().putString("$origin|${kind.name}", if (allow) "allow" else "deny").apply()
    }

    fun forget(c: Context, origin: String, kind: Kind) { prefs(c).edit().remove("$origin|${kind.name}").apply() }

    /** Le scelte ricordate per fotocamera e microfono: origine, tipo, sì/no. */
    fun all(c: Context): List<Triple<String, Kind, Boolean>> = prefs(c).all.mapNotNull { (k, v) ->
        val origin = k.substringBeforeLast('|', "").ifBlank { return@mapNotNull null }
        val kind = Kind.entries.firstOrNull { it.name == k.substringAfterLast('|') } ?: return@mapNotNull null
        Triple(origin, kind, v == "allow")
    }.sortedBy { it.first }

    /** Una posizione data «solo questa volta»: si annota per rimetterla «da chiedere» (anche dopo un riavvio). */
    fun rememberOnce(c: Context, perm: ContentPermission) {
        val list = onceList(c)
        list.put(perm.toJson())
        prefs(c).edit().putString(ONCE, list.toString()).apply()
    }

    /** Rimette «da chiedere» le posizioni date una volta sola (alla pagina dopo, e all'avvio del motore). */
    fun resetOnce(c: Context, set: (ContentPermission) -> Unit) {
        val list = onceList(c)
        if (list.length() == 0) return
        for (i in 0 until list.length()) {
            list.optJSONObject(i)?.let { ContentPermission.fromJson(it) }?.let { runCatching { set(it) } }
        }
        prefs(c).edit().remove(ONCE).apply()
    }

    private fun onceList(c: Context): JSONArray = runCatching { JSONArray(prefs(c).getString(ONCE, "[]")) }.getOrDefault(JSONArray())
}

/** Una domanda di un sito in corso: la mostra [PagePromptDialog]. */
class SiteAsk(
    val origin: String,
    val kinds: List<SitePermissions.Kind>,
    /** Scheda privata: niente «Sempre» (non si ricorda nulla). */
    val private: Boolean,
    private val onAnswer: (SitePermissions.Answer) -> Unit,
) {
    private var done = false
    fun answer(a: SitePermissions.Answer) {
        if (done) return
        done = true
        onAnswer(a)
    }
}

/**
 * Chiede ad Android i permessi per un sito, dopo il tuo sì al sito. Per la posizione basta quella approssimativa
 * (Android 12+ la offre), più rispettosa; per fotocamera e microfono serve tutto ciò che si è chiesto.
 */
class AndroidAsk(private val activity: androidx.activity.ComponentActivity) {
    private var answer: ((Boolean) -> Unit)? = null
    private var asked: List<String> = emptyList()
    private val launcher = activity.registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) {
        val done = answer ?: return@registerForActivityResult
        answer = null
        done(ready(asked))
    }

    private fun granted(p: String) = activity.checkSelfPermission(p) == android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun ready(perms: List<String>): Boolean {
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
        return perms.all { granted(it) || (it == Manifest.permission.ACCESS_FINE_LOCATION && coarse in perms && granted(coarse)) }
    }

    fun ask(perms: List<String>, done: (Boolean) -> Unit) {
        if (ready(perms)) return done(true)
        answer?.invoke(false)
        answer = done
        asked = perms
        runCatching { launcher.launch(perms.filterNot(::granted).toTypedArray()) }.onFailure { answer = null; done(false) }
    }
}
