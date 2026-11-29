package eu.eurise.postazione

import eu.eurise.postazione.data.puntoCardinale
import org.junit.Assert.assertEquals
import org.junit.Test

class VentoTest {
    @Test
    fun ottoPunti() {
        assertEquals("N", puntoCardinale(0))
        assertEquals("N", puntoCardinale(359))
        assertEquals("N", puntoCardinale(360))
        assertEquals("NE", puntoCardinale(40))
        assertEquals("E", puntoCardinale(95))
        assertEquals("S", puntoCardinale(180))
        assertEquals("SO", puntoCardinale(225))
        assertEquals("O", puntoCardinale(270))
        assertEquals("NO", puntoCardinale(320))
        assertEquals("NO", puntoCardinale(-30))
    }
}
