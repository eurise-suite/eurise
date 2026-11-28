package eu.eurise.read

import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import eu.eurise.core.suite.ReadContract
import eu.eurise.read.ocr.Ocr

/**
 * Servizio di lettura per l'app Eurise ([ReadContract]): riceve gli indirizzi delle pagine, le legge con Tesseract su un
 * thread suo e risponde. Protetto dal permesso della suite (solo app con la stessa firma). Le immagini non si salvano.
 */
class ReadService : Service() {
    private lateinit var thread: HandlerThread
    private lateinit var messenger: Messenger
    private var ocr: Ocr? = null
    private var lettore: eu.eurise.read.translate.LettoreVivo? = null

    override fun onCreate() {
        super.onCreate()
        thread = HandlerThread("eurise-read").apply { start() }
        messenger = Messenger(Handler(thread.looper) { msg ->
            when (msg.what) {
                ReadContract.MSG_READ -> handle(msg)
                ReadContract.MSG_TRANSLATE_FRAME -> traduciInquadratura(msg)
            }
            true
        })
    }

    override fun onBind(intent: Intent): IBinder = messenger.binder

    override fun onDestroy() {
        val engine = ocr
        ocr = null
        val vivo = lettore
        lettore = null
        Handler(thread.looper).post { engine?.close(); vivo?.close() }
        thread.quitSafely()
        super.onDestroy()
    }

    private fun handle(msg: Message) {
        val replyTo = msg.replyTo ?: return
        val data = msg.data.apply { classLoader = Uri::class.java.classLoader }
        @Suppress("DEPRECATION")
        val pages = data.getParcelableArrayList<Uri>(ReadContract.KEY_PAGES).orEmpty().take(ReadContract.MAX_PAGES)
        val out = Bundle()
        val engine = ocr ?: TessModel.languages(this)?.let { Ocr.open(TessModel.dataDir(this), it) }?.also { ocr = it }
        if (engine == null) {
            out.putString(ReadContract.KEY_ERROR, if (TessModel.ready(this)) ReadContract.ERROR_FAILED else ReadContract.ERROR_NO_MODEL)
        } else {
            val texts = ArrayList<String>()
            val words = ArrayList<String>()
            val sizes = IntArray(pages.size * 2)
            var failed = false
            pages.forEachIndexed { i, uri ->
                val bitmap = runCatching { decode(uri) }.getOrNull()
                if (bitmap == null) { failed = true; return@forEachIndexed }
                runCatching {
                    texts += engine.read(bitmap)
                    words += engine.words()
                    sizes[2 * i] = bitmap.width
                    sizes[2 * i + 1] = bitmap.height
                    engine.clear()
                }.onFailure { failed = true }
                bitmap.recycle()
            }
            if (failed || texts.size != pages.size) out.putString(ReadContract.KEY_ERROR, ReadContract.ERROR_FAILED)
            else {
                out.putStringArrayList(ReadContract.KEY_TEXTS, texts)
                out.putStringArrayList(ReadContract.KEY_WORDS, words)
                out.putIntArray(ReadContract.KEY_SIZES, sizes)
            }
        }
        try {
            replyTo.send(Message.obtain(null, ReadContract.MSG_RESULT).apply { this.data = out })
        } catch (_: RemoteException) {
            // L'app che ha chiesto non c'è più: niente da fare.
        }
    }

    /**
     * Un'inquadratura da tradurre (Fotocamera): il JPEG arriva in memoria, si legge nella lingua di partenza, si traduce
     * e si risponde con riquadri, testo e traduzione. Solo app della suite (permesso del servizio); nulla si salva.
     */
    private fun traduciInquadratura(msg: Message) {
        val replyTo = msg.replyTo ?: return
        val data = msg.data
        val out = Bundle()
        val jpeg = data.getByteArray(ReadContract.KEY_IMAGE)
        val da = data.getString(ReadContract.KEY_FROM).orEmpty()
        val a = data.getString(ReadContract.KEY_TO).orEmpty()
        val bitmap = jpeg?.takeIf { it.size <= ReadContract.MAX_IMAGE_BYTES }?.let {
            runCatching { BitmapFactory.decodeByteArray(it, 0, it.size, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }) }.getOrNull()
        }
        if (bitmap == null || da.length != 2 || a.length != 2 || maxOf(bitmap.width, bitmap.height) > 2_000) {
            bitmap?.recycle()
            out.putString(ReadContract.KEY_ERROR, ReadContract.ERROR_FAILED)
        } else {
            val vivo = lettore ?: eu.eurise.read.translate.LettoreVivo(this).also { lettore = it }
            try {
                val righe = vivo.traduci(bitmap, da, a)
                out.putIntArray(ReadContract.KEY_BOXES, righe.flatMap { (p, _) -> listOf(p.sinistra, p.alto, p.destra, p.basso) }.toIntArray())
                out.putStringArrayList(ReadContract.KEY_TEXTS, ArrayList(righe.map { it.first.testo }))
                out.putStringArrayList(ReadContract.KEY_TRANSLATIONS, ArrayList(righe.map { it.second }))
                out.putIntArray(ReadContract.KEY_SIZES, intArrayOf(bitmap.width, bitmap.height))
            } catch (_: eu.eurise.read.translate.LettoreVivo.MancaLettura) {
                out.putString(ReadContract.KEY_ERROR, ReadContract.ERROR_NO_MODEL)
            } catch (_: eu.eurise.read.translate.TranslateEngine.MissingModel) {
                out.putString(ReadContract.KEY_ERROR, ReadContract.ERROR_NO_TRANSLATION)
            } catch (_: Exception) {
                out.putString(ReadContract.KEY_ERROR, ReadContract.ERROR_FAILED)
            } finally {
                bitmap.recycle()
            }
        }
        try {
            replyTo.send(Message.obtain(null, ReadContract.MSG_RESULT).apply { this.data = out })
        } catch (_: RemoteException) {
        }
    }

    /** L'immagine ridotta se serve (lato lungo fino a [MAX_SIDE] pixel: oltre non migliora la lettura e pesa in memoria). */
    private fun decode(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (longSide <= 0) return null
        var sample = 1
        while (longSide / (sample * 2) >= MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        return contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private companion object {
        const val MAX_SIDE = 3500
    }
}
