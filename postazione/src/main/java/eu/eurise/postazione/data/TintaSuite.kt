package eu.eurise.postazione.data

import android.content.Context
import android.net.Uri
import eu.eurise.core.suite.AppearanceContract as C
import eu.eurise.core.suite.SuiteAccess

/**
 * L'accento della suite, lo stesso della Scrivania e delle altre app (29 novembre 2026: «uniforma conservandoli
 * entrambi»). Lo tiene l'app Eurise; la Postazione lo legge e lo sceglie con la porta dell'aspetto, solo suite. Senza
 * l'app Eurise la Postazione torna ai suoi tre accenti ([eu.eurise.postazione.ui.Accento]).
 */
class TintaSuite(val nome: String, val etichetta: String, val chiaro: Int, val scuro: Int, val sfumaChiaro: List<Int>?, val sfumaScuro: List<Int>?)

object AccentoSuite {
    private fun uri(hub: String) = Uri.parse("content://" + C.authority(hub))

    /** L'accento scelto nella suite, o null se l'app Eurise non c'è o non risponde. */
    fun leggi(context: Context, hub: String): TintaSuite? = runCatching {
        SuiteAccess.call(context, uri(hub), C.METHOD_ACCENT, null, null)?.let { b ->
            TintaSuite(
                b.getString(C.KEY_NAME) ?: return@let null, "", b.getInt(C.KEY_LIGHT), b.getInt(C.KEY_DARK),
                b.getIntArray(C.KEY_GRADIENT_LIGHT)?.toList(), b.getIntArray(C.KEY_GRADIENT_DARK)?.toList(),
            )
        }
    }.getOrNull()

    /** Le tinte tra cui scegliere (quelle della suite e i cangianti), o vuota senza l'app Eurise. */
    fun tavolozza(context: Context, hub: String): List<TintaSuite> = runCatching {
        val b = SuiteAccess.call(context, uri(hub), C.METHOD_PALETTE, null, null) ?: return@runCatching emptyList()
        val nomi = b.getStringArray(C.KEY_NAMES) ?: return@runCatching emptyList()
        val etichette = b.getStringArray(C.KEY_LABELS)
        val chiari = b.getIntArray(C.KEY_LIGHTS)
        val scuri = b.getIntArray(C.KEY_DARKS)
        val sc = b.getIntArray(C.KEY_GRADIENT_LIGHT)
        val ss = b.getIntArray(C.KEY_GRADIENT_DARK)
        fun sfuma(a: IntArray?, i: Int) = a?.takeIf { it.size >= (i + 1) * 3 }?.let { listOf(it[i * 3], it[i * 3 + 1], it[i * 3 + 2]) }?.takeIf { it.any { c -> c != 0 } }
        nomi.indices.mapNotNull { i ->
            TintaSuite(nomi[i], etichette?.getOrNull(i).orEmpty(), chiari?.getOrNull(i) ?: return@mapNotNull null, scuri?.getOrNull(i) ?: return@mapNotNull null, sfuma(sc, i), sfuma(ss, i))
        }
    }.getOrDefault(emptyList())

    /** Sceglie l'accento per tutta la suite; risponde con l'accento salvato. */
    fun scegli(context: Context, hub: String, nome: String): TintaSuite? = runCatching {
        SuiteAccess.call(context, uri(hub), C.METHOD_SET_ACCENT, nome, null)?.let { leggi(context, hub) }
    }.getOrNull()
}
