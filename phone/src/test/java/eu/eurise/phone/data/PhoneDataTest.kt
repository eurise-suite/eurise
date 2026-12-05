package eu.eurise.phone.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneDataTest {
    @Test fun numeriDelRegistroComeSiMostrano() {
        assertEquals("", PhoneData.visible("-1"))
        assertEquals("", PhoneData.visible("-2"))
        assertEquals("", PhoneData.visible(" -3 "))
        assertEquals("3331234567", PhoneData.visible("#31#3331234567"))
        assertEquals("+393331234567", PhoneData.visible("+393331234567"))
        assertEquals("-12", PhoneData.visible("-12"))
    }
}
