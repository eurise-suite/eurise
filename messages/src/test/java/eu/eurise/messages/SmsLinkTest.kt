package eu.eurise.messages

import eu.eurise.messages.data.SmsLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmsLinkTest {
    @Test fun numeroETesto() {
        assertEquals(SmsLink(listOf("+39 333 1234567"), "ciao a tutti"), SmsLink.leggi("sms", "+39%20333%201234567?body=ciao%20a%20tutti"))
        assertEquals(SmsLink(listOf("123", "456"), "a+b"), SmsLink.leggi("SMSTO", "123,456?subject=x&body=a+b"))
        assertEquals(SmsLink(listOf("123"), ""), SmsLink.leggi("mms", "//123"))
    }

    @Test fun soloTestoONiente() {
        assertEquals(SmsLink(emptyList(), "solo testo"), SmsLink.leggi("sms", "?body=solo%20testo"))
        assertEquals(SmsLink(emptyList(), ""), SmsLink.leggi("smsto", null))
    }

    @Test fun indirizziStortiNonChiudono() {
        assertEquals(SmsLink(listOf("12%zz"), "%"), SmsLink.leggi("sms", "12%zz?body=%"))
        assertNull(SmsLink.leggi("content", "//mms-sms/conversations/3"))
        assertNull(SmsLink.leggi(null, "123"))
        assertEquals(5_000, SmsLink.leggi("sms", "1?body=" + "x".repeat(9_000))!!.body.length)
        assertEquals(20, SmsLink.leggi("sms", (1..50).joinToString(","))!!.to.size)
    }
}
