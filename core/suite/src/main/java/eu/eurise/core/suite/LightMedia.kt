package eu.eurise.core.suite

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.ExifInterface
import android.os.Build
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Copie più leggere per condividere (16 dicembre 2026, richiesta del proprietario: si sceglie, non è di base). La foto si
 * riduce a [MAX_SIDE] pixel sul lato lungo e si salva in JPEG [QUALITY]. Restano data, ora e dati di scatto; con
 * `keepAll` restano anche la posizione e gli altri dati che [CleanMedia] toglierebbe. Lavora su un file già copiato in
 * cache: l'originale non si tocca mai. PNG, GIF e video restano come sono.
 */
object LightMedia {
    const val MAX_SIDE = 2048
    const val QUALITY = 85

    private val KEPT = listOf(
        ExifInterface.TAG_DATETIME, ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_DATETIME_DIGITIZED,
        "OffsetTime", "OffsetTimeOriginal", "OffsetTimeDigitized", "SubSecTimeOriginal",
        ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL, ExifInterface.TAG_EXPOSURE_TIME, ExifInterface.TAG_F_NUMBER,
        "PhotographicSensitivity", ExifInterface.TAG_FOCAL_LENGTH, "FocalLengthIn35mmFilm", ExifInterface.TAG_FLASH,
        ExifInterface.TAG_WHITE_BALANCE, "LensMake", "LensModel",
    )

    /** Si può alleggerire: foto JPEG o HEIF (le altre restano come sono). */
    fun handles(file: File): Boolean = file.extension.lowercase() in setOf("jpg", "jpeg", "heic", "heif")

    /**
     * La copia leggera di [file] (il file di partenza si cancella), o [file] stesso se è già piccolo o non è una foto
     * che si alleggerisce. Si ferma con un errore se non riesce a leggerla.
     */
    fun image(file: File, keepAll: Boolean): File {
        if (!handles(file)) return file
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth in 1..MAX_SIDE && bounds.outHeight in 1..MAX_SIDE) return file
        val old = runCatching { ExifInterface(file.path) }.getOrNull()
        val rotated: Boolean
        val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
            rotated = true
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { d, info, _ ->
                val side = max(info.size.width, info.size.height).coerceAtLeast(1)
                if (side > MAX_SIDE) {
                    val k = MAX_SIDE.toFloat() / side
                    d.setTargetSize((info.size.width * k).roundToInt().coerceAtLeast(1), (info.size.height * k).roundToInt().coerceAtLeast(1))
                }
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            rotated = false
            val side = max(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (side / (sample * 2) >= MAX_SIDE) sample *= 2
            val decoded = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: throw java.io.IOException("Foto illeggibile")
            val k = MAX_SIDE.toFloat() / max(decoded.width, decoded.height)
            if (k >= 1f) decoded
            else Bitmap.createScaledBitmap(decoded, (decoded.width * k).roundToInt(), (decoded.height * k).roundToInt(), true)
                .also { if (it !== decoded) decoded.recycle() }
        }
        val out = File(file.path.substringBeforeLast('.') + "-leggera.jpg")
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        bitmap.recycle()
        // Bitmap.compress non scrive EXIF: si rimettono i dati da tenere (l'orientamento solo se la foto non è già girata).
        if (old != null) runCatching {
            val exif = ExifInterface(out.path)
            val tags = if (keepAll) KEPT + CleanMedia.REMOVED_TAGS else KEPT
            tags.forEach { t -> runCatching { old.getAttribute(t)?.let { exif.setAttribute(t, it) } } }
            if (!rotated) old.getAttribute(ExifInterface.TAG_ORIENTATION)?.let { exif.setAttribute(ExifInterface.TAG_ORIENTATION, it) }
            exif.saveAttributes()
        }
        file.delete()
        return out
    }
}
