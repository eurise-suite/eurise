package eu.eurise.core.suite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GiornoTest {
    @Test fun pasqua() {
        assertEquals(LocalDate.of(2026, 4, 5), Giorno.pasqua(2026))
        assertEquals(LocalDate.of(2027, 3, 28), Giorno.pasqua(2027))
    }

    @Test fun tipi() {
        assertEquals(Giorno.Tipo.Festivo, Giorno.tipo(LocalDate.of(2026, 11, 29)))   // domenica
        assertEquals(Giorno.Tipo.Prefestivo, Giorno.tipo(LocalDate.of(2026, 11, 28))) // sabato
        assertEquals(Giorno.Tipo.Prefestivo, Giorno.tipo(LocalDate.of(2026, 12, 24))) // vigilia di Natale
        assertEquals(Giorno.Tipo.Festivo, Giorno.tipo(LocalDate.of(2026, 4, 6)))      // Pasquetta
        assertEquals(Giorno.Tipo.Feriale, Giorno.tipo(LocalDate.of(2026, 11, 30)))
    }

    @Test fun massimaCambiaOgniGiorno() {
        val d = LocalDate.of(2026, 11, 29)
        assertTrue(Giorno.massima(d).testo.isNotBlank())
        assertNotEquals(Giorno.massima(d), Giorno.massima(d.plusDays(1)))
        assertEquals(Giorno.massima(d), Giorno.massima(d.plusDays(Giorno.massime.size.toLong())))
    }
}
