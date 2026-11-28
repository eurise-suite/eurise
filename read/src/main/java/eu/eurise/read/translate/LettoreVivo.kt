package eu.eurise.read.translate

import android.content.Context
import android.graphics.Bitmap
import eu.eurise.read.TessModel
import eu.eurise.read.ocr.Ocr
import java.io.Closeable

/** Un paragrafo letto in un'immagine: riquadro nei pixel dell'immagine e testo su una riga sola. */
class Paragrafo(val sinistra: Int, val alto: Int, val destra: Int, val basso: Int, val testo: String)

/** I paragrafi dal TSV di Tesseract: parole raggruppate per blocco e paragrafo, righe unite (anche le parole divise col trattino). */
object Paragrafi {
    fun daTsv(tsv: String, fiduciaMinima: Int = 35): List<Paragrafo> {
        class Parola(val riga: Int, val l: Int, val t: Int, val r: Int, val b: Int, val testo: String)
        val gruppi = LinkedHashMap<String, MutableList<Parola>>()
        tsv.lineSequence().forEach { row ->
            val c = row.split('\t')
            if (c.size < 12 || c[0] != "5") return@forEach
            val testo = c[11].trim()
            val conf = c[10].toFloatOrNull() ?: return@forEach
            if (testo.isEmpty() || conf < fiduciaMinima) return@forEach
            val l = c[6].toIntOrNull() ?: return@forEach
            val t = c[7].toIntOrNull() ?: return@forEach
            val w = c[8].toIntOrNull() ?: return@forEach
            val h = c[9].toIntOrNull() ?: return@forEach
            gruppi.getOrPut("${c[2]}.${c[3]}") { ArrayList() } += Parola(c[4].toIntOrNull() ?: 0, l, t, l + w, t + h, testo)
        }
        return gruppi.values.mapNotNull { parole ->
            // Un paragrafo di soli segni (rumore della lettura) non si traduce.
            if (parole.none { p -> p.testo.any { it.isLetter() } }) return@mapNotNull null
            val testo = StringBuilder()
            parole.groupBy { it.riga }.values.forEach { riga ->
                riga.forEach { p ->
                    if (testo.endsWith("-") && testo.length > 1 && testo[testo.length - 2].isLetter()) testo.setLength(testo.length - 1)
                    else if (testo.isNotEmpty()) testo.append(' ')
                    testo.append(p.testo)
                }
            }
            Paragrafo(parole.minOf { it.l }, parole.minOf { it.t }, parole.maxOf { it.r }, parole.maxOf { it.b }, testo.toString())
        }
    }
}

/**
 * Legge e traduce un'immagine (inquadratura della Fotocamera, foto o mirino del Traduttore): Tesseract nella lingua di
 * partenza, paragrafi, traduzione. Tiene aperti il motore di lettura dell'ultima lingua e i modelli di traduzione. Da
 * usare da un solo thread. Nulla si salva.
 */
class LettoreVivo(private val context: Context) : Closeable {
    class MancaLettura(val lingua: String) : Exception(lingua)

    private var ocr: Ocr? = null
    private var ocrLingua: String? = null
    private val traduttore = TranslateEngine(context)

    /** Paragrafi letti in [immagine] (lingua [da]) con la traduzione in [a]. Lancia [MancaLettura] o [TranslateEngine.MissingModel]. */
    fun traduci(immagine: Bitmap, da: String, a: String): List<Pair<Paragrafo, String>> {
        val paragrafi = leggi(immagine, da)
        if (paragrafi.isEmpty()) return emptyList()
        // Tutti i paragrafi in una volta, uno per riga: il motore traduce riga per riga e tiene aperti i modelli.
        val tradotti = traduttore.translate(paragrafi.joinToString("\n") { it.testo }, da, a).split('\n')
        return paragrafi.mapIndexed { i, p -> p to (tradotti.getOrNull(i) ?: p.testo) }
    }

    fun leggi(immagine: Bitmap, da: String): List<Paragrafo> {
        val codice = TessModel.codice(da) ?: throw MancaLettura(da)
        if (!TessModel.file(context, codice).exists()) throw MancaLettura(da)
        val motore = ocr?.takeIf { ocrLingua == codice } ?: run {
            ocr?.close()
            (Ocr.open(TessModel.dataDir(context), codice) ?: throw MancaLettura(da)).also { ocr = it; ocrLingua = codice }
        }
        motore.pageSeg = Ocr.PageSeg.AUTO
        motore.read(immagine)
        val tsv = motore.words()
        motore.clear()
        return Paragrafi.daTsv(tsv)
    }

    override fun close() {
        ocr?.close()
        ocr = null
        traduttore.close()
    }
}
