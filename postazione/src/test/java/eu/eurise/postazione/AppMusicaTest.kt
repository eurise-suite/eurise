package eu.eurise.postazione

import eu.eurise.postazione.data.AppMusica
import org.junit.Assert.assertEquals
import org.junit.Test

class AppMusicaTest {
    @Test
    fun gruppoPrimaPoiNotePoiLettoriUnaPerPacchetto() {
        val chiavi = listOf(
            "org.videolan.vlc/.Main", "com.spotify.music/.Main", "com.github.libretube/.Main", "it.altro.lettore/.Main",
            "com.esempio.note/.Main", "com.spotify.music/.Altra",
        )
        val scelte = AppMusica.scegli(chiavi, gruppo = listOf("com.github.libretube/.Main", "non.installata/.X"), lettori = setOf("it.altro.lettore"))
        assertEquals(
            listOf("com.github.libretube/.Main", "org.videolan.vlc/.Main", "com.spotify.music/.Main", "it.altro.lettore/.Main"),
            scelte,
        )
    }

    @Test
    fun nienteSeNonCeNeSono() {
        assertEquals(emptyList<String>(), AppMusica.scegli(listOf("com.esempio.note/.Main"), emptyList(), emptySet()))
    }
}
