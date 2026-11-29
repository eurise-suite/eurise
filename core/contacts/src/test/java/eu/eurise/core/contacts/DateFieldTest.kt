package eu.eurise.core.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DateFieldTest {
    @Test
    fun scritteAMano() {
        assertEquals("1980-01-21", DateField.fromField("21/1/1980"))
        assertEquals("1980-01-21", DateField.fromField("21-01-80"))
        assertEquals("--06-14", DateField.fromField("14.6"))
        assertNull(DateField.fromField("31/02/1980"))
        assertNull(DateField.fromField("domani"))
        assertEquals("21/01/1980", DateField.toField("1980-01-21"))
        assertEquals("14/06", DateField.toField("--06-14"))
    }

    @Test
    fun giorniCheMancano() {
        val oggi = LocalDate.of(2026, 11, 16)
        assertEquals(5, DateField.daysUntil("1980-11-21", oggi))
        assertEquals(0, DateField.daysUntil("--11-16", oggi))
        assertEquals(364, DateField.daysUntil("--11-15", oggi))
        assertNull(DateField.daysUntil("boh", oggi))
    }
}
