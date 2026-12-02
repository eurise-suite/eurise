package eu.eurise.mail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MxTest {
    private fun nome(n: String): List<Int> = n.split('.').flatMap { listOf(it.length) + it.map { c -> c.code } } + 0

    /** Risposta a «studio.ch MX»: due record, il secondo con il nome compresso (puntatore al primo server). */
    private fun risposta(): ByteArray {
        val b = mutableListOf(0x12, 0x34, 0x81, 0x80, 0, 1, 0, 2, 0, 0, 0, 0)
        b += nome("studio.ch"); b += listOf(0, 15, 0, 1)
        // Primo: preferenza 20, mta-gw.infomaniak.ch (il nome del dominio con puntatore all'offset 12).
        val primo = listOf(0, 20) + nome("mta-gw.infomaniak.ch")
        b += listOf(0xC0, 12, 0, 15, 0, 1, 0, 0, 0x0E, 0x10, 0, primo.size); val inizio = b.size + 2; b += primo
        // Secondo: preferenza 10, «mx2.» più il resto del primo nome (puntatore a «infomaniak.ch»).
        val secondo = listOf(0, 10, 3) + "mx2".map { it.code } + listOf(0xC0, inizio + 7)
        b += listOf(0xC0, 12, 0, 15, 0, 1, 0, 0, 0x0E, 0x10, 0, secondo.size); b += secondo
        return b.map { it.toByte() }.toByteArray()
    }

    @Test fun leggeMxConNomiCompressi() {
        assertEquals(listOf("mx2.infomaniak.ch", "mta-gw.infomaniak.ch"), Dns.mx(risposta()))
    }

    @Test fun risposteStorteNonFannoDanni() {
        val r = risposta()
        assertEquals(emptyList<String>(), Dns.mx(ByteArray(0)))
        assertEquals(emptyList<String>(), Dns.mx(r.copyOf(r.size - 5)))
        // Un puntatore che punta a sé stesso: nessun giro infinito.
        val giro = r.copyOf().also { it[it.size - 2] = 0xC0.toByte(); it[it.size - 1] = (r.size - 2).toByte() }
        assertTrue(Dns.mx(giro).size <= 1)
    }

    @Test fun fornitoreDalMx() {
        assertEquals("Infomaniak", Providers.byMx(listOf("mta-gw.infomaniak.ch."))?.name)
        assertEquals("mail.infomaniak.com", Providers.byMx(listOf("mta-gw.infomaniak.ch"))?.settings?.imap?.host)
        assertEquals("mailbox.org", Providers.byMx(listOf("mxext1.mailbox.org"))?.name)
        assertNull(Providers.byMx(listOf("mail.notinfomaniak.ch", "mx.example.com")))
        assertTrue(Providers.closedByMx(listOf("mail.protonmail.ch")))
        assertTrue(!Providers.closedByMx(listOf("mta-gw.infomaniak.ch")))
    }
}
