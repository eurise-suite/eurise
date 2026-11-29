package eu.eurise.feature.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import eu.eurise.core.data.docs.ReadPage
import eu.eurise.core.pagina.DocumentFilter
import eu.eurise.core.pagina.Pagina
import eu.eurise.core.pagina.Quad
import eu.eurise.core.data.docs.SearchablePdf
import android.graphics.pdf.PdfDocument
import java.io.File
import kotlin.math.roundToInt

/** Aspetti della pagina (tavole ScanPagine e ScanPagina): Foto, Perfetta (Document), Grigi, Bianco e nero, Colore. */
enum class ScanMode { Document, BlackWhite, Photo, Qr, Gray, Color }

/** Raddrizza, migliora e mette le pagine in PDF, usando solo la grafica di sistema. */
object PageProcessor {
    private const val MAX_SIDE = 2000
    private const val PDF_WIDTH = 595

    /** Ritaglia [quad] e lo porta in piano; senza angoli tiene l'immagine intera (in comune con la Fotocamera). */
    fun straighten(source: Bitmap, quad: Quad?): Bitmap = Pagina.straighten(source, quad, MAX_SIDE)

    /** [strength] è «Carta più bianca» (0–1) per Perfetta, Grigi e Colore. */
    fun applyMode(page: Bitmap, mode: ScanMode, strength: Float = 1f): Bitmap = when (mode) {
        ScanMode.Photo, ScanMode.Qr -> page
        // Carta bianca e neutra, ombre tolte, testo nero, colori veri tenuti (DocumentFilter, provato senza telefono).
        ScanMode.Document -> filtered(page) { p, w, h -> DocumentFilter.document(p, w, h, strength) }
        ScanMode.Gray -> filtered(page) { p, w, h -> DocumentFilter.gray(p, w, h, strength) }
        ScanMode.Color -> filtered(page) { p, w, h -> DocumentFilter.color(p, w, h, strength) }
        ScanMode.BlackWhite -> filtered(page) { p, w, h -> DocumentFilter.blackWhite(p, w, h) }
    }

    /** Gira la pagina di [turns] quarti di giro in senso orario. */
    fun rotate(page: Bitmap, turns: Int): Bitmap {
        val t = ((turns % 4) + 4) % 4
        if (t == 0) return page
        return Bitmap.createBitmap(page, 0, 0, page.width, page.height, Matrix().apply { postRotate(90f * t) }, true)
    }

    /** Luminosità ridotta a circa [columns] colonne, per [Sharpness]. */
    fun luma(page: Bitmap, columns: Int = 600): Triple<IntArray, Int, Int> = Pagina.luma(page, columns)

    private fun filtered(page: Bitmap, filter: (IntArray, Int, Int) -> IntArray): Bitmap {
        val w = page.width
        val h = page.height
        val pixels = IntArray(w * h)
        page.getPixels(pixels, 0, w, 0, 0, w, h)
        return Bitmap.createBitmap(filter(pixels, w, h), w, h, Bitmap.Config.ARGB_8888)
    }

    /** Una pagina per immagine, larga come un A4 (595 punti). */
    fun writePdf(pages: List<File>, target: File) {
        val document = PdfDocument()
        try {
            pages.forEachIndexed { i, file ->
                val bitmap = BitmapFactory.decodeFile(file.path) ?: return@forEachIndexed
                val height = (PDF_WIDTH * bitmap.height.toFloat() / bitmap.width).roundToInt().coerceAtLeast(1)
                val page = document.startPage(PdfDocument.PageInfo.Builder(PDF_WIDTH, height, i + 1).create())
                page.canvas.drawBitmap(bitmap, null, android.graphics.Rect(0, 0, PDF_WIDTH, height), Paint(Paint.FILTER_BITMAP_FLAG))
                document.finishPage(page)
                bitmap.recycle()
            }
            target.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }

    /**
     * PDF cercabile: le pagine come sono (JPEG) con il testo letto da Eurise Leggi sopra, invisibile. False se una
     * pagina non si può usare (allora si ripiega sul PDF di sole immagini).
     */
    fun writeSearchablePdf(pages: List<File>, read: List<ReadPage>, target: File, title: String): Boolean {
        if (pages.size != read.size) return false
        val built = pages.mapIndexed { i, file ->
            SearchablePdf.pageFromJpeg(file.readBytes(), read[i].words, read[i].width) ?: return false
        }
        target.outputStream().buffered().use { SearchablePdf.write(built, it, title) }
        return true
    }

}
