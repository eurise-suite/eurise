package eu.eurise.camera

import eu.eurise.camera.data.Notte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotteRiquadriTest {
    private fun grigio(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v

    @Test fun addSpanSommaSoloLaParteChiesta() {
        val w = 8; val h = 1
        val n = Notte(w, h)
        val ref = IntArray(w) { grigio(100) }
        n.addReference(0, ref)
        val src = IntArray(w) { grigio(110) }
        n.addSpan(0, ref, 0, src, 0, 2, 6, dx = 0, ghost = 28)
        n.endFrame()
        val out = IntArray(w)
        n.result(0, out)
        assertEquals(100, out[0] and 0xFF)
        assertEquals(105, out[3] and 0xFF)
        assertEquals(2, n.frames)
    }

    @Test fun addSpanScartaIFantasmi() {
        val n = Notte(4, 1)
        val ref = IntArray(4) { grigio(50) }
        n.addReference(0, ref)
        n.addSpan(0, ref, 0, IntArray(4) { grigio(200) }, 0, 0, 4, dx = 0, ghost = 28)
        val out = IntArray(4)
        n.result(0, out)
        assertEquals(50, out[1] and 0xFF)
    }

    @Test fun riquadroScartato() {
        assertFalse(Notte.tileRejected(8.0, 6.0))
        assertTrue(Notte.tileRejected(30.0, 6.0))
    }
}
