package eu.eurise.mail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Il nome degli allegati lo sceglie chi manda l'email: non deve uscire dalla cartella né rompere il salvataggio. */
class MailFileNameTest {
    @Test fun nomiNormali() {
        assertEquals("Fattura marzo.pdf", MailText.fileName("Fattura marzo.pdf"))
        assertEquals("allegato", MailText.fileName(null))
        assertEquals("allegato", MailText.fileName("   "))
    }

    @Test fun niente_cartelle_ne_nascosti() {
        assertEquals("passwd", MailText.fileName("../../etc/passwd"))
        assertEquals("x.pdf", MailText.fileName("..\\..\\x.pdf"))
        assertEquals("allegato", MailText.fileName(".."))
        assertEquals("allegato", MailText.fileName("."))
        assertEquals("profilo.xml", MailText.fileName(".profilo.xml"))
        assertEquals("ab.txt", MailText.fileName("a\u0000b\n.txt"))
        assertEquals("ab.pdf", MailText.fileName("a:b?.pdf"))
    }

    @Test fun nomiLunghiTengonoLEstensione() {
        val n = MailText.fileName("è".repeat(400) + ".docx")
        assertTrue(n.endsWith(".docx"))
        assertTrue(n.toByteArray(Charsets.UTF_8).size <= 200)
    }
}
