package eu.eurise.camera.data

import kotlin.math.abs

/**
 * Notte con più fotogrammi (22 novembre 2026): con poca luce lo scatto prende alcuni fotogrammi di fila e qui si
 * fondono. Ogni fotogramma si allinea al primo (spostamento della mano, cercato prima su una versione piccola e poi
 * affinato a piena risoluzione) e si somma pixel per pixel; dove un pixel è troppo diverso dal primo (qualcosa si è mosso)
 * si tiene solo il primo, così niente fantasmi. Il rumore cala come la radice del numero di fotogrammi: con 4 la metà.
 *
 * Il cuore lavora su righe di pixel ARGB, senza Bitmap: si prova anche senza telefono.
 */
class Notte(private val w: Int, private val h: Int) {
    private val sr = ShortArray(w * h)
    private val sg = ShortArray(w * h)
    private val sb = ShortArray(w * h)
    private val count = ByteArray(w * h)
    var frames = 0
        private set

    /** Il primo fotogramma, riga per riga: è il riferimento. */
    fun addReference(y: Int, row: IntArray) {
        val o = y * w
        for (x in 0 until w) {
            val c = row[x]
            sr[o + x] = (c shr 16 and 0xFF).toShort(); sg[o + x] = (c shr 8 and 0xFF).toShort(); sb[o + x] = (c and 0xFF).toShort()
            count[o + x] = 1
        }
        if (y == h - 1) frames = 1
    }

    /**
     * Una riga di un altro fotogramma, già spostata: [row] è la riga y+[dy] del fotogramma, [ref] la riga y del primo.
     * [last] dice che è l'ultima riga del fotogramma.
     */
    fun add(y: Int, ref: IntArray, row: IntArray?, dx: Int, last: Boolean, ghost: Int = GHOST) {
        if (row != null) {
            val o = y * w
            for (x in 0 until w) {
                val xs = x + dx
                if (xs < 0 || xs >= w) continue
                val c = row[xs]; val r0 = ref[x]
                if (abs(luma(c) - luma(r0)) > ghost) continue
                sr[o + x] = (sr[o + x] + (c shr 16 and 0xFF)).toShort()
                sg[o + x] = (sg[o + x] + (c shr 8 and 0xFF)).toShort()
                sb[o + x] = (sb[o + x] + (c and 0xFF)).toShort()
                count[o + x]++
            }
        }
        if (last) frames++
    }

    /**
     * Un pezzo della riga y di un altro fotogramma (colonne da [x0] a [x1] escluso): [ref] e [src] sono righe dentro due
     * fasce di pixel, a partire da [refAt] e [srcAt]; [dx] è lo spostamento di questo riquadro. Allineamento a riquadri
     * (29 novembre 2026): ogni pezzo della foto segue la mano per conto suo, anche quando il telefono ruota un poco.
     */
    fun addSpan(y: Int, ref: IntArray, refAt: Int, src: IntArray, srcAt: Int, x0: Int, x1: Int, dx: Int, ghost: Int) {
        val o = y * w
        for (x in x0 until x1) {
            val xs = x + dx
            if (xs < 0 || xs >= w) continue
            val c = src[srcAt + xs]; val r0 = ref[refAt + x]
            if (abs(luma(c) - luma(r0)) > ghost) continue
            sr[o + x] = (sr[o + x] + (c shr 16 and 0xFF)).toShort()
            sg[o + x] = (sg[o + x] + (c shr 8 and 0xFF)).toShort()
            sb[o + x] = (sb[o + x] + (c and 0xFF)).toShort()
            count[o + x]++
        }
    }

    /** Un fotogramma aggiunto a pezzi con [addSpan] è finito. */
    fun endFrame() { frames++ }

    /** Quanti fotogrammi sono entrati in media in ogni pixel (1 = solo il primo). */
    fun meanCount(): Float {
        var sum = 0L
        for (c in count) sum += c
        return sum.toFloat() / count.size
    }

    /** La riga y del risultato, in [out] (ARGB opaco). */
    fun result(y: Int, out: IntArray) {
        val o = y * w
        for (x in 0 until w) {
            val n = count[o + x].toInt().coerceAtLeast(1)
            val half = n / 2
            out[x] = (0xFF shl 24) or (((sr[o + x] + half) / n) shl 16) or (((sg[o + x] + half) / n) shl 8) or ((sb[o + x] + half) / n)
        }
    }

    companion object {
        /** Differenza di luminosità (0-255) oltre la quale un pixel si considera mosso, con poco rumore. */
        const val GHOST = 28
        /** Con tanto rumore la soglia sale con la grana misurata, fino a qui. */
        const val MAX_GHOST = 56

        /**
         * Soglia dei fantasmi per un fotogramma: tre volte la deviazione della differenza dal primo, stimata dalla
         * differenza media [meanAbs] (per una gaussiana è 0,8 volte la deviazione), tra [GHOST] e [MAX_GHOST].
         * Una soglia fissa di 28 a ISO 2000 scartava anche la grana, e la Notte non toglieva rumore.
         */
        fun ghostFor(meanAbs: Double): Int = (3.0 * meanAbs / 0.8).toInt().coerceIn(GHOST, MAX_GHOST)
        /** Lato dei riquadri dell'allineamento a pezzi, in pixel, e quanto ogni riquadro può spostarsi in più. */
        const val TILE = 128
        const val LOCAL = 3

        /**
         * Un riquadro è da scartare (qualcosa si è mosso o non si allinea) se dopo l'allineamento la differenza media resta
         * molto sopra quella di tutto il fotogramma.
         */
        fun tileRejected(tileMean: Double, frameMean: Double): Boolean = tileMean > 1.5 * frameMean + 6.0

        /** Al massimo 12 fotogrammi (12 × 255 sta largo in uno Short). */
        const val MAX_FRAMES = 12

        fun luma(c: Int): Int = ((c shr 16 and 0xFF) * 77 + (c shr 8 and 0xFF) * 150 + (c and 0xFF) * 29) shr 8

        /**
         * Lo spostamento (dx, dy) che porta [frame] su [ref], immagini di luminosità [w]×[h] (una riga dopo l'altra),
         * cercato entro ±[range] pixel con la somma delle differenze su un pixel ogni [step].
         */
        fun shift(ref: ByteArray, frame: ByteArray, w: Int, h: Int, range: Int, step: Int = 2, cx: Int = 0, cy: Int = 0): Pair<Int, Int> {
            var best = Long.MAX_VALUE; var bx = cx; var by = cy
            val m = range + maxOf(abs(cx), abs(cy))
            for (dy in cy - range..cy + range) for (dx in cx - range..cx + range) {
                var sad = 0L
                var y = m
                while (y < h - m) {
                    val ro = y * w; val fo = (y + dy) * w
                    var x = m
                    while (x < w - m) {
                        sad += abs((ref[ro + x].toInt() and 0xFF) - (frame[fo + x + dx].toInt() and 0xFF))
                        x += step
                    }
                    y += step
                }
                if (sad < best) { best = sad; bx = dx; by = dy }
            }
            return bx to by
        }
    }
}
