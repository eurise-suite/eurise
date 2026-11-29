package eu.eurise.core.bilancio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LettureTest {
    @Test
    fun bolletta() {
        val l = LettoreEmail.leggi(
            "Enel Energia", "noreply@enel.com", "La tua bolletta di novembre è disponibile",
            "Gentile cliente, l'importo da pagare è di 84,30 € con scadenza 15/12/2026. Grazie.",
        )!!
        assertEquals(-8430L, l.centesimi)
        assertEquals("Enel Energia", l.negozio)
        assertEquals(Categoria.Bollette, l.categoria)
    }

    @Test
    fun ordineEPagamento() {
        val o = LettoreEmail.leggi("", "conferma-ordine@amazon.it", "Conferma del tuo ordine n. 402-123",
            "Articoli: 2. Spedizione gratuita. Totale ordine: EUR 1.234,50")!!
        assertEquals(-123450L, o.centesimi)
        assertEquals("Amazon", o.negozio)
        val r = LettoreEmail.leggi("PayPal", "service@paypal.it", "Hai ricevuto un pagamento", "Marco ti ha inviato 25,00 € EUR")!!
        assertEquals(2500L, r.centesimi)
    }

    @Test
    fun pubblicitaENotizie() {
        assertNull(LettoreEmail.leggi("Negozio", "news@negozio.it", "Offerta: pagamento in 3 rate", "Prezzi da 19,99 €"))
        assertNull(LettoreEmail.leggi("Anna", "anna@posteo.de", "Cena di sabato", "Ho speso 40 € per la torta"))
        // C'è la parola giusta ma nessun importo annunciato.
        assertNull(LettoreEmail.leggi("Banca", "info@banca.it", "Pagamento in scadenza", "Ricordati di pagare entro venerdì"))
    }

    @Test
    fun scontrino() {
        val testo = """
            ESSELUNGA S.P.A.
            Via Morgagni 28 Milano
            P.IVA 01255720169
            DOCUMENTO COMMERCIALE
            di vendita o prestazione
            PANE 2,10
            LATTE 1,49
            TOTALE COMPLESSIVO 23,45
            di cui IVA 2,13
            PAGAMENTO ELETTRONICO 23,45
            27-11-2026 18:42
        """.trimIndent()
        val s = LettoreScontrino.leggi(testo, LocalDate.of(2026, 11, 29))!!
        assertEquals(-2345L, s.letto.centesimi)
        assertEquals("Esselunga S.p.a.", s.letto.negozio)
        assertEquals(Categoria.Spesa, s.letto.categoria)
        assertEquals(LocalDate.of(2026, 11, 27), s.giorno)
        assertNull(LettoreScontrino.leggi("Grazie e arrivederci", LocalDate.of(2026, 11, 29)))
    }
}
