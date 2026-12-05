package eu.eurise.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatLinksTest {
    private fun urls(t: String) = ChatLinks.find(t).map { it.second }

    @Test
    fun linksInMessages() {
        assertEquals(listOf("https://eurise.eu/a"), urls("vedi https://eurise.eu/a."))
        assertEquals(listOf("https://www.comune.it/orari"), urls("orari su www.comune.it/orari, ciao"))
        assertEquals(listOf("https://it.wikipedia.org/wiki/Monza_(Italia)"), urls("(https://it.wikipedia.org/wiki/Monza_(Italia))"))
        assertEquals(listOf("http://192.168.1.10:8080/"), urls("http://192.168.1.10:8080/"))
        assertEquals(emptyList<String>(), urls("javascript:alert(1) file:///sdcard intent://x tel:123"))
        assertEquals(emptyList<String>(), urls("niente link qui, www. e basta"))
        val t = "a https://x.it b"
        val (range, _) = ChatLinks.find(t).single()
        assertEquals("https://x.it", t.substring(range))
    }
}
