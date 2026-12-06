package eu.eurise.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 6 dicembre 2026: le scelte per fotocamera e microfono si ricordano per origine (schema, nome, porta). */
class SitePermissionsTest {
    @Test
    fun origins() {
        assertEquals("https://meet.jit.si", SitePermissions.origin("https://meet.jit.si/StanzaProva#config"))
        assertEquals("https://meet.jit.si", SitePermissions.origin("https://MEET.jit.si:443/x"))
        assertEquals("https://esempio.it:8443", SitePermissions.origin("https://esempio.it:8443/a?b=c"))
        assertEquals("http://192.168.1.10:8080", SitePermissions.origin("http://192.168.1.10:8080/"))
        // Un sottodominio è un altro sito: la scelta non passa da uno all'altro.
        assertEquals("https://www.esempio.it", SitePermissions.origin("https://www.esempio.it/"))
    }

    @Test
    fun notWebPages() {
        assertNull(SitePermissions.origin("about:blank"))
        assertNull(SitePermissions.origin("file:///sdcard/a.html"))
        assertNull(SitePermissions.origin("data:text/html,ciao"))
        assertNull(SitePermissions.origin("moz-extension://abc/pagina.html"))
        assertNull(SitePermissions.origin(null))
        assertNull(SitePermissions.origin("https:///senza-nome"))
    }
}
