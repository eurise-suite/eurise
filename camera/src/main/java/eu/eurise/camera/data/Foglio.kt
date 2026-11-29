package eu.eurise.camera.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import eu.eurise.core.pagina.EdgeDetector
import eu.eurise.core.pagina.Pagina
import eu.eurise.core.pagina.Quad
import eu.eurise.core.pagina.SideRefiner
import java.io.ByteArrayInputStream

/**
 * Un foglio da scansionare riconosciuto da solo nel mirino (29 novembre 2026, richiesta del proprietario): stesso codice
 * dello Scanner dell'app Eurise (`core:pagina`), tutto sul telefono, nessun permesso. La Fotocamera propone «Scansiona»;
 * la pagina si cerca di nuovo sulla foto vera, si porta in piano e si pulisce come «Perfetta» dello Scanner.
 */
object Foglio {
    /** Sotto questa parte dell'inquadratura il foglio è troppo piccolo per proporre la scansione. */
    private const val AREA_MINIMA = 0.2f

    /** Il foglio nell'inquadratura del mirino (angoli in frazioni), o null. */
    fun cerca(frame: Bitmap): Quad? {
        val (luma, w, h) = Pagina.luma(frame, 360)
        return EdgeDetector.find(luma, w, h)?.takeIf { EdgeDetector.area(it) >= AREA_MINIMA }
    }

    /**
     * Dalla foto (JPEG in memoria) alla pagina pulita: girata come dice l'EXIF, foglio cercato sulla foto e affinato sui
     * lati, portato in piano (al massimo 2400 pixel), carta bianca. Se sulla foto non si trova, vale [suggerito] (quello
     * del mirino); senza nessuno dei due, null.
     */
    fun pagina(jpeg: ByteArray, suggerito: Quad?): Bitmap? {
        val misure = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, misure)
        var passo = 1
        while (maxOf(misure.outWidth, misure.outHeight) / (passo * 2) >= 2400) passo *= 2
        var foto = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, BitmapFactory.Options().apply { inSampleSize = passo }) ?: return null
        val gradi = when (runCatching { ExifInterface(ByteArrayInputStream(jpeg)).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (gradi != 0f) {
            val girata = Bitmap.createBitmap(foto, 0, 0, foto.width, foto.height, Matrix().apply { postRotate(gradi) }, true)
            if (girata !== foto) foto.recycle()
            foto = girata
        }
        val (luma, w, h) = Pagina.luma(foto, 600)
        val quad = EdgeDetector.find(luma, w, h)?.takeIf { EdgeDetector.area(it) >= AREA_MINIMA }?.let { SideRefiner.refine(luma, w, h, it) }
            ?: suggerito ?: return null
        val piano = Pagina.straighten(foto, quad, 2400)
        if (piano !== foto) foto.recycle()
        return Pagina.pulisci(piano).also { if (it !== piano) piano.recycle() }
    }
}
