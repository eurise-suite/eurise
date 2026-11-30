package eu.eurise.postazione

import eu.eurise.postazione.data.Casella
import eu.eurise.postazione.data.Griglia
import eu.eurise.postazione.data.Webapp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebappTest {
    @Test fun chiaveAndataERitorno() {
        val k = Webapp.chiave("eu.eurise.browser", "site:mail.proton.me")
        assertTrue(Webapp.eWebapp(k))
        assertEquals("eu.eurise.browser" to "site:mail.proton.me", Webapp.parti(k))
    }

    @Test fun idStraniNonRomponoLeRighe() {
        val id = "a b\tc\nd/e"
        val k = Webapp.chiave("org.mozilla.firefox", id)
        assertFalse(k.any { it.isWhitespace() })
        assertEquals("org.mozilla.firefox" to id, Webapp.parti(k))
        // Si salva in una griglia e si rilegge uguale.
        val l = Griglia.leggi(Griglia.scrivi(listOf(Casella.App(k))), setOf(k))
        assertEquals(listOf(Casella.App(k)), l)
    }

    @Test fun chiaviNonValide() {
        assertNull(Webapp.parti("pacchetto/attivita"))
        assertNull(Webapp.parti("pin:solo"))
        assertNull(Webapp.parti("pin:/id"))
        assertFalse(Webapp.eWebapp("web:https://eurise.eu"))
    }
}
