package eu.eurise.mail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FirmeTest {
    private val server = Server("mail.infomaniak.com", 993, Security.Ssl)
    private val base = Account("1", "segreteria@studio.ch", "Segreteria · Studio", "Studio", ServerSettings(server, server), "x", 0)

    @Test fun breveNelleRisposteCompletaNelleNuove() {
        val a = base.copy(signature = "Studio Villa\nVia Roma 1", shortSignature = "Studio Villa · 091 000 00 00")
        assertEquals("Studio Villa\nVia Roma 1", Firme.testo(a, risposta = false, mioNome = "Laura"))
        assertEquals("Studio Villa · 091 000 00 00", Firme.testo(a, risposta = true, mioNome = "Laura"))
        // Senza firma breve, nelle risposte va la completa.
        assertEquals("Studio Villa\nVia Roma 1", Firme.testo(a.copy(shortSignature = ""), risposta = true, mioNome = "Laura"))
    }

    @Test fun chiRispondeNellaCasellaCondivisa() {
        val a = base.copy(signature = "Studio Villa", shortSignature = "{nome} per la Segreteria · 091", replier = true)
        assertEquals("Laura per la Segreteria · 091", Firme.testo(a, true, "Laura"))
        assertEquals("Laura\nStudio Villa", Firme.testo(a, false, "Laura"))
        assertEquals("Laura", Firme.testo(a.copy(signature = ""), false, "Laura"))
        // Senza nome il segnaposto sparisce; senza «chi risponde» il nome non si aggiunge in cima.
        assertEquals("per la Segreteria · 091", Firme.testo(a, true, ""))
        assertEquals("Studio Villa", Firme.testo(a.copy(replier = false), false, "Laura"))
    }

    @Test fun firmaSottoIlTestoESopraLaCitazione() {
        assertEquals("Ciao\n\n-- \nLaura", Firme.conFirma("Ciao\n", "Laura"))
        assertEquals("Ciao", Firme.conFirma("Ciao", "  "))
        val risposta = "Va bene giovedì." + MailText.quote("Possiamo spostare?\nGrazie", "Marco (2 dic 2026, 10:00):")
        assertEquals(
            "Va bene giovedì.\n\n-- \nLaura\n\nMarco (2 dic 2026, 10:00):\n> Possiamo spostare?\n> Grazie",
            Firme.conFirma(risposta, "Laura"),
        )
        // Solo la citazione (non hai ancora scritto): firma in cima.
        assertEquals("-- \nLaura\n\nMarco:\n> Ciao", Firme.conFirma(MailText.quote("Ciao", "Marco:"), "Laura"))
    }

    @Test fun chiHaFirmato() {
        assertEquals("Laura per la Segreteria", Firme.chiDallaFirma("Fatto.\n\n-- \nLaura per la Segreteria\nStudio"))
        assertEquals("Paolo", Firme.chiDallaFirma("Ok\r\n--\r\n\r\nPaolo\r\n"))
        assertNull(Firme.chiDallaFirma("Nessuna firma qui -- davvero"))
    }

    @Test fun firmeNelFileDelleCaselle() {
        val o = org.json.JSONObject().put("sig", "A").put("sig_short", "B").put("replier", true).put("warn_ans", false)
        val a = base.withExtras(o)
        assertEquals(listOf("A", "B"), listOf(a.signature, a.shortSignature))
        assertEquals(true to false, a.replier to a.warnAnswered)
        // Un JSON vecchio (senza i campi) lascia le scelte di partenza.
        assertEquals(base, base.withExtras(org.json.JSONObject()))
    }
}
