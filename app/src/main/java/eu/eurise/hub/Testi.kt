package eu.eurise.hub

import android.net.Uri
import eu.eurise.core.suite.PrivacyCenter
import eu.eurise.core.suite.PrivacyService
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Il testo della canzone per la bolla della musica di Eurise Postazione (29 novembre 2026): lo stesso servizio
 * «Testi delle canzoni» (LRCLIB) che usa Eurise Mappe in guida, con lo stesso interruttore del centro privacy, spento
 * di base. Escono titolo, autore, album e durata; nessun identificativo. I testi trovati (o la loro assenza) restano in
 * memoria per le ultime 40 canzoni, così ogni canzone si chiede una volta sola.
 */
internal object Testi {
    private val cache = object : LinkedHashMap<String, String>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 40
    }

    /** null se il servizio è spento; "" se il testo non c'è (o la canzone è strumentale). Da un thread qualsiasi tranne il principale. */
    fun cerca(titolo: String, artista: String, album: String, durataMs: Long): String? {
        if (!PrivacyCenter.allowed(PrivacyService.Lyrics)) return null
        val chiave = listOf(titolo, artista, album, (durataMs / 1000).toString()).joinToString("|")
        synchronized(cache) { cache[chiave]?.let { return it } }
        PrivacyCenter.log(PrivacyService.Lyrics)
        val testo = scarica(titolo, artista, album, durataMs)
        // Una rete che manca non si ricorda: la prossima volta si riprova.
        if (testo != null) synchronized(cache) { cache[chiave] = testo }
        return testo.orEmpty()
    }

    private fun scarica(titolo: String, artista: String, album: String, durataMs: Long): String? = runCatching {
        val u = Uri.parse("https://lrclib.net/api/get").buildUpon()
            .appendQueryParameter("track_name", titolo)
            .appendQueryParameter("artist_name", artista)
        if (album.isNotBlank()) u.appendQueryParameter("album_name", album)
        if (durataMs > 0) u.appendQueryParameter("duration", Math.round(durataMs / 1000.0).toString())
        val conn = URL(u.build().toString()).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("User-Agent", "Eurise (https://github.com/eurise-suite/eurise)")
            when (conn.responseCode) {
                404 -> ""
                200 -> {
                    val out = ByteArrayOutputStream()
                    conn.inputStream.use { input ->
                        val buf = ByteArray(8192)
                        while (out.size() < 512 * 1024) { val n = input.read(buf); if (n <= 0) break; out.write(buf, 0, n) }
                    }
                    val o = JSONObject(out.toString(Charsets.UTF_8.name()))
                    if (o.optBoolean("instrumental") || o.isNull("syncedLyrics")) "" else o.optString("syncedLyrics")
                }
                else -> null
            }
        } finally { conn.disconnect() }
    }.getOrNull()
}
