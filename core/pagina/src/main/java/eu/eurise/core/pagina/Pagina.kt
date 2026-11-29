package eu.eurise.core.pagina

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** Il foglio trovato portato in piano, e la luminosità ridotta per cercarlo: solo la grafica di sistema. */
object Pagina {
    /** Ritaglia [quad] e lo porta in piano, al massimo [maxSide] pixel di lato; senza angoli tiene l'immagine intera. */
    fun straighten(source: Bitmap, quad: Quad?, maxSide: Int = 2000): Bitmap {
        if (quad == null) return source
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val p = quad.points.flatMap { listOf(it.x * w, it.y * h) }.toFloatArray()
        val outW = max(hypot(p[2] - p[0], p[3] - p[1]), hypot(p[4] - p[6], p[5] - p[7]))
        val outH = max(hypot(p[6] - p[0], p[7] - p[1]), hypot(p[4] - p[2], p[5] - p[3]))
        val scale = minOf(1f, maxSide / max(outW, outH))
        val width = (outW * scale).roundToInt().coerceAtLeast(1)
        val height = (outH * scale).roundToInt().coerceAtLeast(1)
        val dst = floatArrayOf(0f, 0f, width.toFloat(), 0f, width.toFloat(), height.toFloat(), 0f, height.toFloat())
        val matrix = Matrix().apply { setPolyToPoly(p, 0, dst, 0, 4) }
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }

    /** Luminosità ridotta a circa [columns] colonne: una riga dopo l'altra, valori da 0 a 255. */
    fun luma(page: Bitmap, columns: Int = 600): Triple<IntArray, Int, Int> {
        val w = minOf(columns, page.width)
        val h = (page.height.toLong() * w / page.width).toInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(page, w, h, true)
        val px = IntArray(w * h).also { small.getPixels(it, 0, w, 0, 0, w, h) }
        if (small !== page) small.recycle()
        return Triple(IntArray(w * h) { i -> val c = px[i]; (299 * ((c shr 16) and 0xFF) + 587 * ((c shr 8) and 0xFF) + 114 * (c and 0xFF)) / 1000 }, w, h)
    }

    /** La pagina pulita come nello Scanner («Perfetta»): carta bianca, ombre tolte, testo nero, colori veri tenuti. */
    fun pulisci(page: Bitmap): Bitmap {
        val w = page.width
        val h = page.height
        val px = IntArray(w * h)
        page.getPixels(px, 0, w, 0, 0, w, h)
        return Bitmap.createBitmap(DocumentFilter.document(px, w, h), w, h, Bitmap.Config.ARGB_8888)
    }
}
