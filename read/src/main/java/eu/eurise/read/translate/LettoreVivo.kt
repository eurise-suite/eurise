package eu.eurise.read.translate

import android.content.Context
import android.graphics.Bitmap
import eu.eurise.read.TessModel
import eu.eurise.read.ocr.Ocr
import java.io.Closeable

/** Un paragrafo letto in un'immagine: riquadro nei pixel dell'immagine e testo su una riga sola. */
class Paragrafo(val sinistra: Int, val alto: Int, val destra: Int, val basso: Int, val testo: String)

/**
 * I paragrafi dal TSV di Tesseract: parole raggruppate per blocco e paragrafo, righe unite (anche le parole divise col
 * trattino). Poi i paragrafi che si toccano si uniscono (29 novembre 2026, dopo la prova del proprietario): su una
 * pagina fotografata storta Tesseract spezza spesso la stessa riga in due blocchi affiancati, o fa blocchi che si
 * accavallano, e i foglietti tradotti finivano uno sopra l'altro con mezze frasi. Uniti, i foglietti non si coprono
 * e la frase si traduce intera; il testo si rimette in ordine di lettura riga per riga.
 */
object Paragrafi {
    private class Riga(val l: Int, val t: Int, val r: Int, val b: Int, val testo: String) {
        val alta get() = b - t
        val centro get() = (t + b) / 2
    }

    private class Gruppo(val righe: List<Riga>) {
        val l = righe.minOf { it.l }
        val t = righe.minOf { it.t }
        val r = righe.maxOf { it.r }
        val b = righe.maxOf { it.b }
        /** Altezza tipica di una riga: misura delle distanze «vicine». */
        val riga = righe.map { it.alta }.sorted()[righe.size / 2].coerceAtLeast(4)
    }

    fun daTsv(tsv: String, fiduciaMinima: Int = 35): List<Paragrafo> {
        class Parola(val l: Int, val t: Int, val r: Int, val b: Int, val testo: String)
        val gruppi = LinkedHashMap<String, LinkedHashMap<String, MutableList<Parola>>>()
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
            gruppi.getOrPut("${c[2]}.${c[3]}") { LinkedHashMap() }.getOrPut(c[4]) { ArrayList() } += Parola(l, t, l + w, t + h, testo)
        }
        val iniziali = gruppi.values.mapNotNull { righe ->
            // Un paragrafo di soli segni (rumore della lettura) non si traduce.
            if (righe.values.flatten().none { p -> p.testo.any { it.isLetter() } }) return@mapNotNull null
            Gruppo(righe.values.map { parole ->
                Riga(parole.minOf { it.l }, parole.minOf { it.t }, parole.maxOf { it.r }, parole.maxOf { it.b }, parole.joinToString(" ") { it.testo })
            })
        }
        return unisci(iniziali).map { g -> Paragrafo(g.l, g.t, g.r, g.b, testo(g.righe)) }
    }

    /** Due gruppi vanno insieme se i riquadri si accavallano, o se sono la stessa riga spezzata in due accanto. */
    private fun insieme(a: Gruppo, b: Gruppo): Boolean {
        val oy = minOf(a.b, b.b) - maxOf(a.t, b.t)
        val ox = minOf(a.r, b.r) - maxOf(a.l, b.l)
        // Accavallati: un margine di un quarto di riga, perché i riquadri vicini si sfiorano senza coprirsi.
        val margine = minOf(a.riga, b.riga) / 4
        if (ox > margine && oy > margine) return true
        // Affiancati sulla stessa riga, con uno spazio piccolo (fino a una riga e mezza: più largo è lo spazio tra due
        // colonne, che restano separate) tra l'uno e l'altro.
        val riga = maxOf(a.riga, b.riga)
        val stessaRiga = a.righe.any { x -> b.righe.any { y -> minOf(x.b, y.b) - maxOf(x.t, y.t) > minOf(x.alta, y.alta) / 2 } }
        return stessaRiga && -ox <= riga * 3 / 2
    }

    private fun unisci(iniziali: List<Gruppo>): List<Gruppo> {
        val gruppi = iniziali.toMutableList()
        var cambiato = true
        while (cambiato) {
            cambiato = false
            loop@ for (i in gruppi.indices) for (j in i + 1 until gruppi.size) {
                if (insieme(gruppi[i], gruppi[j])) {
                    val u = Gruppo(gruppi[i].righe + gruppi[j].righe)
                    gruppi.removeAt(j)
                    gruppi[i] = u
                    cambiato = true
                    break@loop
                }
            }
        }
        return gruppi.sortedWith(compareBy({ it.t }, { it.l }))
    }

    /** Il testo in ordine di lettura: righe raggruppate per altezza, da sinistra a destra, poi dall'alto in basso. */
    private fun testo(righe: List<Riga>): String {
        val file = ArrayList<MutableList<Riga>>()
        righe.sortedBy { it.centro }.forEach { r ->
            val fila = file.lastOrNull()
            if (fila != null && kotlin.math.abs(r.centro - fila.map { it.centro }.average()) < r.alta / 2) fila += r else file += mutableListOf(r)
        }
        val testo = StringBuilder()
        file.forEach { fila ->
            fila.sortedBy { it.l }.forEach { r ->
                if (testo.endsWith("-") && testo.length > 1 && testo[testo.length - 2].isLetter()) testo.setLength(testo.length - 1)
                else if (testo.isNotEmpty()) testo.append(' ')
                testo.append(r.testo)
            }
        }
        return testo.toString()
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
