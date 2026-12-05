package eu.eurise.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinksTest {
    private val brave = Links.engine(null)

    @Test
    fun addressesAndSearches() {
        assertEquals("https://eurise.eu", Links.resolve("eurise.eu", brave))
        assertEquals("https://www.comune.monza.it/orari", Links.resolve("www.comune.monza.it/orari", brave))
        assertEquals("https://search.brave.com/search?q=sushi%20via%20Italia", Links.resolve("sushi via Italia", brave))
        assertEquals("https://search.brave.com/search?q=meteo", Links.resolve("meteo", brave))
        assertEquals("http://192.168.1.10:8080/", Links.resolve("http://192.168.1.10:8080/", brave))
        assertEquals("https://192.168.1.10:8080", Links.resolve("192.168.1.10:8080", brave))
    }

    /** 5 dicembre 2026: da un'altra app solo siti web; file:, data:, javascript: diventano ricerche. */
    @Test
    fun fromOtherApps() {
        assertEquals("https://eurise.eu/x", Links.fromOtherApp("https://eurise.eu/x", brave))
        assertEquals("https://eurise.eu", Links.fromOtherApp("eurise.eu", brave))
        assertEquals("https://eurise.eu/articolo", Links.fromOtherApp("Guarda qui: https://eurise.eu/articolo", brave))
        assertEquals("https://localhost:8080", Links.fromOtherApp("localhost:8080", brave))
        assertEquals(true, Links.fromOtherApp("file:///data/data/eu.eurise.browser/files/x", brave).startsWith("https://search.brave.com/"))
        assertEquals(true, Links.fromOtherApp("data:text/html,<h1>finta</h1>", brave).startsWith("https://search.brave.com/"))
        assertEquals(true, Links.fromOtherApp("javascript:alert(1)", brave).startsWith("https://search.brave.com/"))
        assertEquals(true, Links.fromOtherApp("about:config", brave).startsWith("https://search.brave.com/"))
        // Dalla barra, scritto da te, file: e about: restano possibili.
        assertEquals("about:config", Links.resolve("about:config", brave))
    }

    @Test
    fun queryShownInTheBar() {
        assertEquals("sushi via Italia", Links.queryOf("https://search.brave.com/search?q=sushi%20via%20Italia"))
        assertEquals("treni", Links.queryOf("https://www.qwant.com/?q=treni&t=web"))
        assertNull(Links.queryOf("https://example.org/?q=altro"))
    }

    @Test
    fun cleanLinks() {
        assertEquals(
            "https://example.org/articolo?id=7#parte",
            Links.clean("https://example.org/articolo?utm_source=x&id=7&fbclid=abc&utm_medium=y#parte"),
        )
        assertEquals("https://example.org/p", Links.clean("https://example.org/p?gclid=1&utm_campaign=2"))
        assertEquals("https://youtu.be/abc?t=30", Links.clean("https://youtu.be/abc?si=XYZ&t=30"))
        assertEquals("https://shop.example/?si=12", Links.clean("https://shop.example/?si=12"))
        assertEquals("https://example.org/", Links.clean("https://example.org/"))
    }

    @Test
    fun hostName() {
        assertEquals("eurise.eu", Links.host("https://www.eurise.eu/chi-siamo"))
    }

    /** 6 dicembre 2026: i link delle pagine che vanno a un'altra app e quelli che apre il motore. */
    @Test
    fun pageLinksToOtherApps() {
        listOf("https://eurise.eu", "http://x.it", "about:blank", "data:text/html,x", "blob:https://a.it/1", "javascript:void(0)", "/relativo", "moz-extension://x/p.html")
            .forEach { assertEquals(it, true, Links.opensInEngine(it)) }
        listOf("tel:+390212345", "mailto:a@b.it", "sms:123", "geo:45,9", "intent://x#Intent;scheme=y;end", "eurisechat://login?loginToken=1", "market://details?id=x")
            .forEach { assertEquals(it, false, Links.opensInEngine(it)) }
        assertEquals(true, Links.isWeb("HTTPS://a.it"))
        assertEquals(false, Links.isWeb("javascript:alert(1)"))
    }
}
