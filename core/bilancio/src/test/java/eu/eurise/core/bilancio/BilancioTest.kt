package eu.eurise.core.bilancio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BilancioTest {
    @Test fun leggeUnaSpesaDallaNotificaDellaBanca() {
        val l = Lettore.leggi("Intesa Sanpaolo", "Pagamento carta 42,80 € presso ESSELUNGA MILANO")!!
        assertEquals(-4280L, l.centesimi)
        assertEquals("ESSELUNGA MILANO", l.negozio)
        assertEquals(Categoria.Spesa, l.categoria)
    }

    @Test fun leggeUnEntrataEIgnoraICodici() {
        val l = Lettore.leggi("Bonifico", "Hai ricevuto un bonifico di EUR 1.850,00 da ACME SRL - stipendio novembre")!!
        assertEquals(185000L, l.centesimi)
        assertEquals(Categoria.Stipendio, l.categoria)
        assertNull(Lettore.leggi("Banca", "Il tuo codice di accesso è 482913"))
        assertNull(Lettore.leggi("Offerta", "Scopri il nuovo conto"))
    }

    @Test fun importiScrittiInTanteManiere() {
        assertEquals(123456L, Lettore.centesimi("1.234,56"))
        assertEquals(123456L, Lettore.centesimi("1234.56"))
        assertEquals(4200L, Lettore.centesimi("42"))
        assertEquals("1.234,56", Conti.euro(123456))
        assertEquals("−42,80", Conti.euro(-4280, conSegno = true))
    }

    private fun m(g: String, c: Long, k: Categoria, d: String = "") = Movimento(g + c + d, LocalDate.parse(g), c, k, d)

    @Test fun contiDelMeseEArchivio() {
        val l = listOf(
            m("2026-10-01", 284000, Categoria.Stipendio), m("2026-10-01", -61200, Categoria.CasaMutuo, "Rata mutuo"),
            m("2026-11-01", 284000, Categoria.Stipendio), m("2026-11-03", -4280, Categoria.Spesa, "Esselunga"),
            m("2026-11-05", -18600, Categoria.Bollette, "Enel"),
        )
        val nov = Conti.mese(l, YearMonth.of(2026, 11))
        assertEquals(284000L, nov.entrate)
        assertEquals(22880L, nov.uscite)
        assertEquals(261120L, nov.resta)
        assertEquals(18600L, nov.perCategoria[Categoria.Bollette])
        val arch = Conti.archivioMesi(l, LocalDate.parse("2026-11-29"))
        assertEquals(listOf(YearMonth.of(2026, 10)), arch.map { it.mese })
        assertEquals(1, Conti.archivioAnni(l).size)
    }

    @Test fun riconosceIRicorrenti() {
        val l = (6..11).map { mese -> m("2026-%02d-01".format(mese), -61200, Categoria.CasaMutuo, "Rata mutuo n.$mese") } +
            listOf(m("2026-09-10", -1000, Categoria.Svago, "Cinema"), m("2026-11-10", -5000, Categoria.Svago, "Cinema"))
        val r = Conti.ricorrenti(l, LocalDate.parse("2026-11-29"))
        assertEquals(1, r.size)
        assertEquals(61200L, r[0].medio)
        assertTrue(Conti.csv(l).startsWith("Data;Importo;Categoria;Descrizione;Famiglia\n"))
    }
}
