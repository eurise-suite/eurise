package eu.eurise.postazione

import eu.eurise.postazione.data.Cronometro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CronometroTest {
    @Test
    fun contaSoloQuandoVa() {
        var c = Cronometro().avvia(1_000L)
        assertTrue(c.va)
        assertEquals(500L, c.tempo(1_500L))
        c = c.ferma(2_000L)
        assertFalse(c.va)
        assertEquals(1_000L, c.tempo(9_000L))
        c = c.avvia(10_000L)
        assertEquals(1_250L, c.tempo(10_250L))
    }

    @Test
    fun giriSoloInCorsaEAlPiuVenti() {
        var c = Cronometro()
        assertEquals(c, c.giro(5L))
        c = c.avvia(1L)
        repeat(25) { c = c.giro((it + 1) * 1000L + 1L) }
        assertEquals(Cronometro.MAX_GIRI, c.giri.size)
        assertEquals(25_000L, c.giri.last())
    }

    @Test
    fun siSalvaESiRilegge() {
        val c = Cronometro(123L, 456L, listOf(1L, 2L))
        assertEquals(c, Cronometro.leggi(c.scrivi()))
        assertEquals(Cronometro(), Cronometro.leggi(null))
        assertEquals(Cronometro(), Cronometro.leggi("x,y;"))
        assertEquals(Cronometro(), Cronometro.leggi("-5,0;"))
        assertEquals(Cronometro(0L, 7L), Cronometro.leggi("0,7;"))
    }

    @Test
    fun testi() {
        assertEquals("0:07,4", Cronometro.testo(7_450L))
        assertEquals("12:30,0", Cronometro.testo(750_000L))
        assertEquals("1:02:03", Cronometro.testo(3_723_000L))
        assertEquals("5:00", Cronometro.resta(300_000L))
        assertEquals("5:00", Cronometro.resta(299_500L))
        assertEquals("0:00", Cronometro.resta(-5L))
        assertEquals("1:00:00", Cronometro.resta(3_600_000L))
    }
}
