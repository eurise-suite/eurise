package eu.eurise.feature.drive

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject

/**
 * File aperti da app che non si lasciano sfogliare come cartella (Proton Drive, 17 dicembre 2026: la sua radice non
 * dichiara `FLAG_SUPPORTS_IS_CHILD`, quindi Android non la offre a «Scegli una cartella»). Si scelgono uno alla volta
 * dal selettore di Android, si tiene il permesso di lettura che Android dà (persistente) e il cassetto di File li
 * elenca sotto il nome dell'app. Nessuna copia: il file resta nell'app che lo custodisce.
 */
internal object AltreApp {
    const val PROTON = "me.proton.android.drive"
    const val KDRIVE = "com.infomaniak.drive"
    private const val PREFS = "eurise_drive_altre_app"
    private const val MAX = 200

    class Aperto(val uri: Uri, val nome: String, val app: String, val misura: Long)

    fun installata(context: Context, pkg: String) = runCatching { context.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    fun elenco(context: Context): List<Aperto> = runCatching {
        val a = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("aperti", "[]"))
        List(a.length()) { i -> a.getJSONObject(i).let { Aperto(Uri.parse(it.getString("u")), it.getString("n"), it.getString("a"), it.optLong("s")) } }
    }.getOrDefault(emptyList())

    private fun salva(context: Context, l: List<Aperto>) {
        val a = JSONArray(l.take(MAX).map { JSONObject().put("u", it.uri.toString()).put("n", it.nome).put("a", it.app).put("s", it.misura) })
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("aperti", a.toString()).apply()
    }

    /** Aggiunge i file scelti: solo `content://` di altre app (mai i nostri), tenendo il permesso di lettura. */
    fun aggiungi(context: Context, uris: List<Uri>) {
        val nuovi = uris.filter { it.scheme == "content" && eu.eurise.core.suite.SuiteAccess.isForeignUri(context, it) }.mapNotNull { u ->
            runCatching { context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val (nome, misura) = runCatching {
                context.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) (c.getString(0) ?: u.lastPathSegment.orEmpty()) to (if (c.isNull(1)) 0L else c.getLong(1)) else null
                }
            }.getOrNull() ?: (u.lastPathSegment.orEmpty() to 0L)
            Aperto(u, nome, appDi(context, u), misura)
        }
        salva(context, nuovi + elenco(context).filter { v -> nuovi.none { it.uri == v.uri } })
    }

    fun togli(context: Context, a: Aperto) {
        runCatching { context.contentResolver.releasePersistableUriPermission(a.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        salva(context, elenco(context).filter { it.uri != a.uri })
    }

    /** L'app che custodisce il file, dal fornitore del suo indirizzo («Proton Drive», «kDrive»…). */
    private fun appDi(context: Context, u: Uri): String {
        val info = runCatching { context.packageManager.resolveContentProvider(u.authority.orEmpty(), 0) }.getOrNull()
        return info?.applicationInfo?.loadLabel(context.packageManager)?.toString() ?: u.authority.orEmpty()
    }

    /** Apre il file con l'app scelta da Android, passandole solo il permesso di lettura. */
    fun apri(context: Context, a: Aperto) {
        val tipo = context.contentResolver.getType(a.uri) ?: "*/*"
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(a.uri, tipo).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(i, a.nome).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
