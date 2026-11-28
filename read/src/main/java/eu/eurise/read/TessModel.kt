package eu.eurise.read

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Le lingue di Tesseract (tessdata_fast): l'italiano, e a scelta l'inglese, scaricate una volta a richiesta e tenute nei
 * file dell'app. Si scaricano da GitHub (progetto tesseract-ocr); nulla del telefono viene inviato.
 */
internal object TessModel {
    /** Versione fissata con la sua impronta (Contents): Tesseract legge questi file con codice C. */
    private fun pinned(lang: String) = eu.eurise.core.suite.Contents.tesseract[lang] ?: error("lingua non prevista: $lang")
    private fun source(lang: String) = pinned(lang).url

    /** Cartella dei modelli, da dare a [eu.eurise.read.ocr.Ocr.open]. */
    fun dataDir(context: Context) = File(context.filesDir, "tesseract/tessdata")
    fun file(context: Context, lang: String = "ita") = File(dataDir(context), "$lang.traineddata")
    fun ready(context: Context) = file(context).exists()

    /** Le lingue da usare insieme («ita» o «ita+eng»), o null se manca l'italiano. */
    fun languages(context: Context): String? =
        if (!ready(context)) null else listOf("ita", "eng").filter { file(context, it).exists() }.joinToString("+")

    /** Il codice di Tesseract per una lingua della traduzione («fr» → «fra»), o null se non c'è. */
    fun codice(lingua: String): String? = mapOf(
        "it" to "ita", "en" to "eng", "fr" to "fra", "de" to "deu", "es" to "spa", "pt" to "por", "nl" to "nld",
        "pl" to "pol", "ro" to "ron", "cs" to "ces", "el" to "ell", "sv" to "swe", "da" to "dan", "uk" to "ukr", "ru" to "rus",
    )[lingua]?.takeIf { eu.eurise.core.suite.Contents.tesseract.containsKey(it) }

    /** Vero se si può leggere il testo scritto in [lingua] (codice di due lettere). */
    fun pronta(context: Context, lingua: String): Boolean = codice(lingua)?.let { file(context, it).exists() } == true

    /** Scarica, se manca, il modello per leggere [lingua] (con le lingue della traduzione). */
    fun scarica(context: Context, lingua: String) {
        val c = codice(lingua) ?: return
        val f = file(context, c)
        if (!f.exists()) download(context, f)
    }

    /** Toglie il modello di lettura di [lingua], tranne l'italiano e l'inglese che servono anche a Leggi e allo Scanner. */
    fun togli(context: Context, lingua: String) {
        val c = codice(lingua) ?: return
        if (c != "ita" && c != "eng") file(context, c).delete()
    }

    /** Scarica la lingua; nulla del telefono viene inviato. Il contatto va nel centro privacy dell'app Eurise. */
    fun download(context: Context, target: File) {
        eu.eurise.core.suite.PrivacyContract.downloadStarted(context, eu.eurise.core.suite.PrivacyService.ReadModels)
        target.parentFile?.mkdirs()
        var url = URL(source(target.name.removeSuffix(".traineddata")))
        repeat(5) {
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "EuriseLeggi")
            when (c.responseCode) {
                in 300..399 -> { url = URL(url, c.getHeaderField("Location")); c.disconnect() }
                200 -> {
                    val tmp = File(target.parentFile, target.name + ".part")
                    c.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                    if (!eu.eurise.core.suite.Contents.matches(tmp, pinned(target.name.removeSuffix(".traineddata")))) {
                        tmp.delete()
                        error("impronta diversa da quella attesa")
                    }
                    check(tmp.renameTo(target))
                    return
                }
                else -> error("HTTP ${c.responseCode}")
            }
        }
        error("troppi rinvii")
    }
}
