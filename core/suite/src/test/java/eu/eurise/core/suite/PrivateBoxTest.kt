package eu.eurise.core.suite

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

/** Foto «Private» (6 dicembre 2026): solo la chiave della Galleria apre il pacchetto, e ogni ritocco lo rompe. */
class PrivateBoxTest {
    private val gallery = PrivateBox.newKeyPair()
    private val photo = ByteArray(300_000) { (it * 31 + 7).toByte() }.also { it[0] = 0xFF.toByte(); it[1] = 0xD8.toByte() }
    private val meta = """{"name":"IMG_20261206_101500_000.jpg","taken":1796552100000,"mime":"image/jpeg"}"""

    @Test
    fun roundTrip() {
        val box = PrivateBox.seal(PrivateBox.publicKey(gallery.public.encoded), meta, photo)
        val opened = PrivateBox.open(PrivateBox.privateKey(gallery.private.encoded), box)
        assertEquals(meta, opened.meta)
        assertArrayEquals(photo, opened.data)
    }

    @Test
    fun noPlainPhotoInside() {
        val box = PrivateBox.seal(gallery.public, meta, photo)
        // Né l'inizio di un JPEG né il nome della foto si leggono nel pacchetto.
        assertFalse(containsPlain(box, photo.copyOfRange(0, 64)))
        assertFalse(String(box, Charsets.ISO_8859_1).contains("IMG_2026"))
    }

    @Test
    fun everyPacketIsDifferent() {
        val a = PrivateBox.seal(gallery.public, meta, photo)
        val b = PrivateBox.seal(gallery.public, meta, photo)
        assertFalse(a.contentEquals(b))
    }

    @Test
    fun otherKeyCannotOpen() {
        val box = PrivateBox.seal(gallery.public, meta, photo)
        assertThrows(PrivateBox.Broken::class.java) { PrivateBox.open(PrivateBox.newKeyPair().private, box) }
    }

    @Test
    fun tamperingIsRefused() {
        val box = PrivateBox.seal(gallery.public, meta, photo)
        for (i in listOf(3, 7, 40, box.size / 2, box.size - 1)) {
            val bad = box.copyOf().also { it[i] = (it[i].toInt() xor 1).toByte() }
            assertThrows(PrivateBox.Broken::class.java) { PrivateBox.open(gallery.private, bad) }
        }
        assertThrows(PrivateBox.Broken::class.java) { PrivateBox.open(gallery.private, box.copyOf(box.size - 10)) }
        assertThrows(PrivateBox.Broken::class.java) { PrivateBox.open(gallery.private, box + byteArrayOf(0)) }
        assertThrows(PrivateBox.Broken::class.java) { PrivateBox.open(gallery.private, ByteArray(10)) }
    }

    private fun containsPlain(hay: ByteArray, needle: ByteArray): Boolean =
        (0..hay.size - needle.size).any { i -> needle.indices.all { hay[i + it] == needle[it] } }
}
