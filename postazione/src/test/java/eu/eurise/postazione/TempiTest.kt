package eu.eurise.postazione

import eu.eurise.postazione.data.Tempi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TempiTest {
    @Test
    fun orologio() {
        assertEquals("0:00", Tempi.orologio(-5))
        assertEquals("0:09", Tempi.orologio(9_400))
        assertEquals("1:42", Tempi.orologio(102_000))
        assertEquals("1:02:05", Tempi.orologio(3_725_000))
    }

    @Test
    fun posizioneCheScorre() {
        // Suona da 3 secondi a velocità 1: avanza di 3 secondi.
        assertEquals(13_000, Tempi.posizioneA(10_000, 1_000, 1f, true, 200_000, 4_000))
        // In pausa resta ferma.
        assertEquals(10_000, Tempi.posizioneA(10_000, 1_000, 1f, false, 200_000, 4_000))
        // Mai oltre la fine; velocità 1,5.
        assertEquals(200_000, Tempi.posizioneA(199_000, 1_000, 1.5f, true, 200_000, 4_000))
        assertEquals(14_500, Tempi.posizioneA(10_000, 1_000, 1.5f, true, 0, 4_000))
    }

    @Test
    fun testoSincronizzato() {
        val t = Tempi.leggiLrc("[ti:Titolo]\n[00:12.00][01:30.5] ritornello\n[00:05.20] prima riga\n[00:20.123]\nsenza tempo")
        assertEquals(listOf(5_200L, 12_000L, 20_123L, 90_500L), t.tempi.toList())
        assertEquals(listOf("prima riga", "ritornello", "", "ritornello"), t.righe)
        assertEquals(-1, t.indice(1_000))
        assertEquals(0, t.indice(5_200))
        assertEquals(1, t.indice(19_999))
        assertEquals(3, t.indice(500_000))
        assertTrue(Tempi.leggiLrc(null).vuoto)
        assertTrue(Tempi.leggiLrc("[ar:Nessuno]").vuoto)
    }

    @org.junit.Test fun pulisce() {
        org.junit.Assert.assertEquals("Il Volo", eu.eurise.postazione.data.Tempi.pulisciAutore("Il Volo • Consigliati per te"))
        org.junit.Assert.assertEquals("Let It Be", eu.eurise.postazione.data.Tempi.pulisciTitolo("Let It Be - Remastered 2009"))
        org.junit.Assert.assertEquals("Bianco Natale", eu.eurise.postazione.data.Tempi.pulisciTitolo("Bianco Natale"))
        org.junit.Assert.assertEquals("Song", eu.eurise.postazione.data.Tempi.pulisciTitolo("Song (Official Video)"))
    }
}
