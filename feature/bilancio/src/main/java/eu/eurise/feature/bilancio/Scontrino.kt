package eu.eurise.feature.bilancio

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import eu.eurise.core.bilancio.LettoreScontrino
import eu.eurise.core.bilancio.Movimento
import eu.eurise.core.data.docs.ReadClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** Il file della foto scattata per lo scontrino (solo questa app, permesso temporaneo alla fotocamera). */
class ScontrinoFiles : FileProvider()

/**
 * Scontrini fotografati (fonte «Scontrini», spenta di base): la foto si riduce in un file della cache, Eurise Leggi la
 * legge sul telefono (porta solo suite), se ne tengono totale, negozio e data e il file si cancella subito. La foto non si
 * conserva.
 */
internal object Scontrino {
    sealed interface Esito {
        data class Letto(val m: Movimento) : Esito
        data object SenzaLeggi : Esito
        data object SenzaLingua : Esito
        data object NonLetto : Esito
    }

    private fun cartella(ctx: Context) = File(ctx.cacheDir, "scontrini").apply { mkdirs() }

    /** Il file dove la fotocamera scrive la foto, e il suo indirizzo da darle. */
    fun nuovo(ctx: Context): Pair<File, Uri> {
        cartella(ctx).listFiles()?.forEach { it.delete() }
        val f = File(cartella(ctx), "scatto.jpg")
        return f to FileProvider.getUriForFile(ctx, ctx.packageName + ".scontrini", f)
    }

    /** Legge lo scontrino nella foto [sorgente] (scattata qui o scelta dalla galleria) e cancella ogni copia. */
    suspend fun leggi(ctx: Context, sorgente: Uri): Esito {
        val pagina = withContext(Dispatchers.IO) { riduci(ctx, sorgente) } ?: return Esito.NonLetto
        try {
            return when (val r = ReadClient.read(ctx, listOf(pagina))) {
                is ReadClient.Result.Pages -> {
                    val testo = r.pages.firstOrNull()?.text.orEmpty()
                    val s = LettoreScontrino.leggi(testo) ?: return Esito.NonLetto
                    Esito.Letto(Movimento("", s.giorno ?: LocalDate.now(), s.letto.centesimi, s.letto.categoria, s.letto.negozio, "scontrino"))
                }
                ReadClient.Result.NotInstalled -> Esito.SenzaLeggi
                ReadClient.Result.NoModel -> Esito.SenzaLingua
                ReadClient.Result.Failed -> Esito.NonLetto
            }
        } finally {
            withContext(Dispatchers.IO) { cartella(ctx).listFiles()?.forEach { it.delete() } }
        }
    }

    /** JPEG di al più 2000 pixel di lato (basta per leggere), senza i dati dello scatto. */
    private fun riduci(ctx: Context, uri: Uri): File? = runCatching {
        val src = android.graphics.ImageDecoder.createSource(ctx.contentResolver, uri)
        val bmp = android.graphics.ImageDecoder.decodeBitmap(src) { d, info, _ ->
            val lato = maxOf(info.size.width, info.size.height)
            if (lato > 2000) d.setTargetSize(info.size.width * 2000 / lato, info.size.height * 2000 / lato)
            d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val out = File(cartella(ctx), "pagina.jpg")
        out.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }
        out
    }.getOrNull()
}
