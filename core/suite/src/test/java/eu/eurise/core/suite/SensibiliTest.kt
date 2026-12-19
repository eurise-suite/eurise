package eu.eurise.core.suite

import eu.eurise.core.suite.Sensibili.Tipo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensibiliTest {
    private val fattura = """Fattura n. 148 del 2 dicembre 2026
Cliente: Mario Rossi, nato il 12/03/1984 a Forlì
Residente in Via Aurelio Saffi 12, 47121 Forlì
C.F. RSSMRA84C12D704R  P.IVA 01234567897
IBAN: IT60 X054 2811 1010 0000 0123 456 per il bonifico
Carta 4111 1111 1111 1111 · tel. +39 347 123 4567 · mario.rossi@example.it
Studio Bianchi · pratica 2026/114 · totale 1.234,56 euro · 12 dicembre 2026"""

    private fun tipi(testo: String, regole: Sensibili.Regole = Sensibili.Regole()) = Sensibili.cerca(testo, regole).map { it.tipo to it.testo }

    @Test fun trovaTuttoInUnaFattura() {
        val r = Sensibili.Regole(
            tuoi = listOf(Tipo.Nome to "Mario Rossi", Tipo.Nascita to "1984-03-12", Tipo.Indirizzo to "Via Aurelio Saffi 12"),
            parole = listOf("pratica 2026/114"),
        )
        val trovati = Sensibili.cerca(fattura, r)
        assertEquals(
            listOf(Tipo.Nome, Tipo.Nascita, Tipo.Indirizzo, Tipo.CodiceFiscale, Tipo.PartitaIva, Tipo.Iban, Tipo.Carta, Tipo.Telefono, Tipo.Email, Tipo.Parola),
            trovati.map { it.tipo },
        )
        assertTrue(trovati.first().tuo)
        assertEquals("IT60 X054 2811 1010 0000 0123 456", trovati.first { it.tipo == Tipo.Iban }.testo)
        trovati.forEach { assertEquals(it.testo, fattura.substring(it.start, it.end)) }
    }

    @Test fun nienteFalsiAllarmi() {
        assertTrue(tipi("Totale 1.234,56 euro, ordine 20261214, codice ABC123, 12 dicembre 2026, ore 10:30, CAP 47121").isEmpty())
        assertTrue(tipi("Codice ABCDEF12G34H567I sbagliato, IBAN IT00 0000 0000 0000 0000 0000 000").isEmpty())
        assertTrue(tipi("Ordine 4111 1111 1111 1112").isEmpty())
    }

    @Test fun cartaDIdentita() {
        val t = "COGNOME E NOME ROSSI MARIO\nNATO IL 12.03.1984 A FORLÌ\nRESIDENZA VIA SAFFI, 12 - FORLÌ\nTel. ufficio 0543 123456"
        assertEquals(
            listOf(Tipo.Nome to "ROSSI MARIO", Tipo.Nascita to "12.03.1984", Tipo.Indirizzo to "VIA SAFFI, 12", Tipo.Telefono to "0543 123456"),
            tipi(t, Sensibili.Regole(tuoi = listOf(Tipo.Nome to "Mario Rossi"))),
        )
    }

    @Test fun categorieSpente() {
        val r = Sensibili.Regole(fiscali = false, conti = false, contatti = false)
        assertTrue(tipi("C.F. RSSMRA84C12D704R IBAN IT60X0542811101000000123456 tel. 347 1234567", r).isEmpty())
    }

    @Test fun controlli() {
        assertTrue(Sensibili.fiscalCheck("RSSMRA84C12D704R"))
        assertFalse(Sensibili.fiscalCheck("RSSMRA84C12D704A"))
        assertTrue(Sensibili.ibanCheck("IT60X0542811101000000123456"))
        assertTrue(Sensibili.luhn("4111111111111111"))
        assertTrue(Sensibili.pivaCheck("01234567897"))
        assertFalse(Sensibili.pivaCheck("11111111111"))
        assertEquals(Triple(3, 4, 1990), Sensibili.leggiData("3 aprile 1990"))
    }
}
