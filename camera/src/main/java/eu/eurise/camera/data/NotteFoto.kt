package eu.eurise.camera.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.util.Log
import eu.eurise.camera.TAG
import java.io.File
import kotlin.math.abs

/**
 * Dalla raffica di JPEG alla foto di [Notte]: decodifica un fotogramma alla volta (in memoria restano il primo, quello in
 * lavoro e le somme), allinea, somma, poi passa la foto fusa al [Ritocco] e scrive il JPEG con i dati del primo scatto.
 */
object NotteFoto {
    /** Fonde [frames] (JPEG) nel file [out]. [iso] è quello del primo fotogramma. False se non riesce. */
    fun merge(frames: List<ByteArray>, out: File, iso: Int, cache: File): Boolean {
        if (frames.isEmpty()) return false
        val start = System.currentTimeMillis()
        var how = "Eurise Fotocamera · Notte"
        val opts = BitmapFactory.Options().apply { inMutable = true }
        val ref = BitmapFactory.decodeByteArray(frames[0], 0, frames[0].size, opts) ?: return false
        try {
            val w = ref.width; val h = ref.height
            val notte = Notte(w, h)
            val row = IntArray(w)
            for (y in 0 until h) { ref.getPixels(row, 0, w, 0, y, w, 1); notte.addReference(y, row) }
            val small = smallLuma(frames[0]) ?: return false
            var used = 1
            val ghosts = ArrayList<Int>()
            var rejected = 0
            for (i in 1 until minOf(frames.size, Notte.MAX_FRAMES)) {
                val s = smallLuma(frames[i]) ?: continue
                if (s.w != small.w || s.h != small.h) continue
                val (sx, sy) = Notte.shift(small.luma, s.luma, small.w, small.h, range = 12)
                val f = BitmapFactory.decodeByteArray(frames[i], 0, frames[i].size) ?: continue
                try {
                    if (f.width != w || f.height != h) continue
                    val (dx, dy, meanAbs) = refine(ref, f, sx * small.scale, sy * small.scale, small.scale)
                    val ghost = Notte.ghostFor(meanAbs)
                    ghosts += ghost
                    val scartati = addTiled(notte, ref, f, dx, dy, meanAbs, ghost)
                    rejected += scartati
                    used++
                    Log.i(TAG, "Notte: fotogramma $i spostato di $dx, $dy, soglia $ghost, riquadri scartati $scartati")
                } finally {
                    f.recycle()
                }
            }
            for (y in 0 until h) { notte.result(y, row); ref.setPixels(row, 0, w, 0, y, w, 1) }
            val mean = notte.meanCount()
            how = String.format(java.util.Locale.ITALY, "Eurise Fotocamera · Notte %d/%d fotogrammi · in media %.1f per pixel · soglie %s · riquadri scartati %d · ISO %d",
                used, frames.size, mean, ghosts.joinToString("/"), rejected, iso)
            // Il filtro della grana sa quanto rumore ha già tolto la fusione.
            Ritocco.process(ref, iso, frames = maxOf(1, mean.toInt()))
            out.outputStream().use { ref.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            Log.i(TAG, "Notte: $used fotogrammi fusi in ${System.currentTimeMillis() - start} ms")
        } finally {
            ref.recycle()
        }
        // I dati dello scatto dal primo fotogramma (orientamento compreso).
        val first = File(cache, "notte-primo.jpg")
        runCatching {
            first.writeBytes(frames[0])
            Ritocco.copyExif(first, out, how)
        }
        first.delete()
        return true
    }

    /**
     * Il fotogramma [f] sommato a riquadri di [Notte.TILE] pixel: ogni riquadro parte dallo spostamento di tutto il
     * fotogramma ([gdx], [gdy]) e si affina entro ±[Notte.LOCAL] pixel per conto suo (la mano ruota un poco, gli angoli
     * della foto si spostano più del centro). Un riquadro che non si allinea si lascia al primo fotogramma: niente
     * fantasmi. Torna quanti riquadri sono stati scartati.
     */
    private fun addTiled(notte: Notte, ref: Bitmap, f: Bitmap, gdx: Int, gdy: Int, frameMean: Double, ghost: Int): Int {
        val w = ref.width; val h = ref.height
        val t = Notte.TILE; val r = Notte.LOCAL
        var rejected = 0
        val refBand = IntArray(w * t)
        val srcBand = IntArray(w * (t + 2 * (abs(gdy) + r) + 2))
        var y0 = 0
        while (y0 < h) {
            val y1 = minOf(h, y0 + t)
            ref.getPixels(refBand, 0, w, 0, y0, w, y1 - y0)
            val fy0 = (y0 + gdy - r).coerceIn(0, h); val fy1 = (y1 + gdy + r).coerceIn(0, h)
            if (fy1 > fy0) f.getPixels(srcBand, 0, w, 0, fy0, w, fy1 - fy0)
            var x0 = 0
            while (x0 < w) {
                val x1 = minOf(w, x0 + t)
                // Il miglior spostamento del riquadro, su un pixel ogni quattro.
                var bestMean = Double.MAX_VALUE; var bdx = 0; var bdy = 0
                for (ly in -r..r) for (lx in -r..r) {
                    var sad = 0L; var n = 0
                    var y = y0 + 2
                    while (y < y1) {
                        val ys = y + gdy + ly
                        if (ys in fy0 until fy1) {
                            val ro = (y - y0) * w; val so = (ys - fy0) * w
                            var x = x0 + 2
                            while (x < x1) {
                                val xs = x + gdx + lx
                                if (xs in 0 until w) { sad += abs(Notte.luma(refBand[ro + x]) - Notte.luma(srcBand[so + xs])); n++ }
                                x += 4
                            }
                        }
                        y += 4
                    }
                    if (n > 0 && sad.toDouble() / n < bestMean) { bestMean = sad.toDouble() / n; bdx = lx; bdy = ly }
                }
                if (bestMean == Double.MAX_VALUE || Notte.tileRejected(bestMean, frameMean)) {
                    rejected++
                } else {
                    for (y in y0 until y1) {
                        val ys = y + gdy + bdy
                        if (ys !in fy0 until fy1) continue
                        notte.addSpan(y, refBand, (y - y0) * w, srcBand, (ys - fy0) * w, x0, x1, gdx + bdx, ghost)
                    }
                }
                x0 = x1
            }
            y0 = y1
        }
        notte.endFrame()
        return rejected
    }

    fun isoOf(jpeg: ByteArray, cache: File): Int {
        val f = File(cache, "notte-iso.jpg")
        return runCatching { f.writeBytes(jpeg); ExifInterface(f.path).getAttributeInt("ISOSpeedRatings", 0) }
            .getOrDefault(0).also { f.delete() }
    }

    private class Small(val luma: ByteArray, val w: Int, val h: Int, val scale: Int)

    private fun smallLuma(jpeg: ByteArray): Small? {
        val scale = 4
        val b = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, BitmapFactory.Options().apply { inSampleSize = scale }) ?: return null
        try {
            val w = b.width; val h = b.height
            val px = IntArray(w * h)
            b.getPixels(px, 0, w, 0, 0, w, h)
            return Small(ByteArray(w * h) { Notte.luma(px[it]).toByte() }, w, h, scale)
        } finally {
            b.recycle()
        }
    }

    private data class Fit(val dx: Int, val dy: Int, val meanAbs: Double)

    /** Affina a piena risoluzione, entro ±[scale] pixel, su alcune righe sparse; dice anche la differenza media rimasta. */
    private fun refine(ref: Bitmap, f: Bitmap, cx: Int, cy: Int, scale: Int): Fit {
        val w = ref.width; val h = ref.height
        val margin = abs(cx) + abs(cy) + scale + 8
        if (h <= 2 * margin + 32 || w <= 2 * margin + 32) return Fit(cx, cy, 0.0)
        val rows = 24
        val r = IntArray(w); val o = IntArray(w)
        val refRows = Array(rows) { i ->
            val y = margin + (h - 2 * margin) * i / rows
            ref.getPixels(r, 0, w, 0, y, w, 1)
            IntArray(w) { Notte.luma(r[it]) }
        }
        var best = Long.MAX_VALUE; var bx = cx; var by = cy
        var samples = 0L
        for (dy in cy - scale..cy + scale) {
            val frameRows = Array(rows) { i ->
                val y = margin + (h - 2 * margin) * i / rows + dy
                f.getPixels(o, 0, w, 0, y, w, 1)
                IntArray(w) { Notte.luma(o[it]) }
            }
            for (dx in cx - scale..cx + scale) {
                var sad = 0L
                for (i in 0 until rows) {
                    val a = refRows[i]; val b = frameRows[i]
                    var x = margin
                    while (x < w - margin) { sad += abs(a[x] - b[x + dx]); x += 3 }
                }
                if (samples == 0L) samples = rows.toLong() * ((w - 2 * margin + 2) / 3)
                if (sad < best) { best = sad; bx = dx; by = dy }
            }
        }
        return Fit(bx, by, if (samples > 0) best.toDouble() / samples else 0.0)
    }
}
