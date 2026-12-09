package eu.eurise.postazione

import eu.eurise.postazione.data.TemaIcone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TemaIconeTest {
    @Test
    fun diBaseLeBolle() {
        assertEquals(TemaIcone.BOLLE, TemaIcone.valido(null))
        assertEquals(TemaIcone.BOLLE, TemaIcone.valido("qualcosa"))
        assertEquals(TemaIcone.BOLLE, TemaIcone.valido("pack:"))
        assertEquals(TemaIcone.ORIGINALI, TemaIcone.valido(TemaIcone.ORIGINALI))
    }

    @Test
    fun pacchetto() {
        val t = TemaIcone.pacchetto("com.esempio.icone")
        assertEquals(t, TemaIcone.valido(t))
        assertEquals("com.esempio.icone", TemaIcone.pacchettoDi(t))
        assertNull(TemaIcone.pacchettoDi(TemaIcone.BOLLE))
        assertFalse(TemaIcone.aBolle(t))
    }

    @Test
    fun bollaScura() {
        assertTrue(TemaIcone.scura(TemaIcone.BOLLE, notte = true))
        assertFalse(TemaIcone.scura(TemaIcone.BOLLE, notte = false))
        assertFalse(TemaIcone.scura(TemaIcone.CHIARE, notte = true))
        assertTrue(TemaIcone.scura(TemaIcone.SCURE, notte = false))
        // I siti negli altri temi seguono la notte.
        assertTrue(TemaIcone.scura(TemaIcone.ORIGINALI, notte = true))
    }
}
