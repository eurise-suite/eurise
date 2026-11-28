package eu.eurise.read.traduttore

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.ParcelFileDescriptor
import androidx.core.content.ContextCompat
import eu.eurise.core.suite.SuiteAccess
import eu.eurise.core.suite.VoiceContract
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

/**
 * La voce del Traduttore passa da Eurise Voce, così Leggi non chiede il microfono:
 * - **chi parla**: si apre il foglio di dettatura di Voce nella lingua scelta; Voce registra, trascrive sul telefono e
 *   manda il testo solo a Leggi (trasmissione con il permesso della suite, ricevitore che accetta solo la suite);
 * - **un audio** (vocale, registrazione): Leggi lo decodifica in memoria con i codec del telefono e lo manda a pezzi di
 *   28 secondi al servizio di trascrizione di Voce (solo suite). L'audio non si salva.
 */
class ConVoce(context: Context) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    /** Il pacchetto di Voce della suite installato, o null. */
    val voce: String? get() = VoiceContract.PACKAGES.firstOrNull { SuiteAccess.isSuitePackage(app, it) && it.endsWith(".debug") == SuiteAccess.isDebug(app) }

    sealed interface Esito {
        class Testo(val testo: String) : Esito
        data object Niente : Esito
        data object MancaModello : Esito
        data object MancaVoce : Esito
        data object Errore : Esito
    }

    // --- Chi parla: dettatura di Voce ---

    private var ricevitore: BroadcastReceiver? = null

    /** Apre la dettatura di Voce in [lingua]; il testo arriva a [fatto] (una volta). False se Voce non c'è. */
    fun detta(context: Context, lingua: String, fatto: (String) -> Unit): Boolean {
        val pkg = voce ?: return false
        smetti()
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val t = i.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
                smetti()
                if (t.isNotEmpty()) fatto(t)
            }
        }
        ricevitore = r
        // Solo chi ha il permesso della suite può consegnare il testo dettato.
        ContextCompat.registerReceiver(app, r, IntentFilter(ACTION_DETTATURA), SuiteAccess.permission(app), null, ContextCompat.RECEIVER_EXPORTED)
        val intent = Intent().setClassName(pkg, "eu.eurise.voice.DictateActivity")
            .putExtra("reply_to", app.packageName)
            .putExtra("language", lingua)
        return runCatching { context.startActivity(intent) }.onFailure { smetti() }.isSuccess
    }

    fun smetti() {
        ricevitore?.let { runCatching { app.unregisterReceiver(it) } }
        ricevitore = null
    }

    // --- Un audio: decodifica e trascrizione a pezzi ---

    private var servizio: Messenger? = null
    private var connessione: ServiceConnection? = null

    /** Trascrive l'audio [uri] (al massimo 10 minuti) in [lingua] («auto» se non si sa); [fatto] sul thread principale. */
    fun trascrivi(uri: Uri, lingua: String, fatto: (Esito) -> Unit) {
        if (voce == null) return fatto(Esito.MancaVoce)
        thread(name = "traduttore-audio") {
            val pcm = runCatching { decodifica(uri) }.getOrNull()
            main.post {
                if (pcm == null || pcm.isEmpty()) fatto(Esito.Errore) else aPezzi(pcm, lingua, fatto)
            }
        }
    }

    private fun aPezzi(pcm: ShortArray, lingua: String, fatto: (Esito) -> Unit) {
        val pezzo = RATE * 28
        val pezzi = (pcm.indices step pezzo).map { it until minOf(pcm.size, it + pezzo) }.filter { it.count() >= RATE / 4 }
        val testi = ArrayList<String>()
        fun passo(i: Int) {
            if (i >= pezzi.size) return fatto(if (testi.isEmpty()) Esito.Niente else Esito.Testo(testi.joinToString(" ")))
            uno(byte(pcm, pezzi[i]), lingua) { e ->
                when (e) {
                    is Esito.Testo -> { testi += e.testo; passo(i + 1) }
                    Esito.Niente -> passo(i + 1)
                    else -> fatto(e)
                }
            }
        }
        passo(0)
    }

    private fun uno(bytes: ByteArray, lingua: String, fatto: (Esito) -> Unit) {
        collega { m ->
            if (m == null) return@collega fatto(Esito.MancaVoce)
            val risposta = Messenger(Handler(Looper.getMainLooper()) { msg ->
                val t = msg.data.getString(VoiceContract.KEY_TEXT)
                fatto(when {
                    !t.isNullOrBlank() -> Esito.Testo(t.trim())
                    msg.data.getString(VoiceContract.KEY_ERROR) == VoiceContract.ERROR_NO_MODEL -> Esito.MancaModello
                    msg.data.getString(VoiceContract.KEY_ERROR) == VoiceContract.ERROR_FAILED -> Esito.Errore
                    else -> Esito.Niente
                })
                true
            })
            val (leggi, scrivi) = ParcelFileDescriptor.createPipe()
            val msg = Message.obtain(null, VoiceContract.MSG_TRANSCRIBE).apply {
                data = Bundle().apply {
                    putParcelable(VoiceContract.KEY_AUDIO, leggi)
                    putString(VoiceContract.KEY_LANGUAGE, lingua)
                }
                replyTo = risposta
            }
            val mandato = runCatching { m.send(msg) }.isSuccess
            runCatching { leggi.close() }
            if (!mandato) { runCatching { scrivi.close() }; servizio = null; return@collega fatto(Esito.Errore) }
            thread(name = "traduttore-voce") { runCatching { ParcelFileDescriptor.AutoCloseOutputStream(scrivi).use { it.write(bytes) } } }
        }
    }

    private fun collega(poi: (Messenger?) -> Unit) {
        servizio?.let { return poi(it) }
        val pkg = voce ?: return poi(null)
        val c = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder) { Messenger(binder).also { servizio = it; poi(it) } }
            override fun onServiceDisconnected(name: ComponentName?) { servizio = null }
        }
        connessione = c
        val ok = runCatching { app.bindService(Intent(VoiceContract.ACTION_TRANSCRIBE).setPackage(pkg), c, Context.BIND_AUTO_CREATE) }.getOrDefault(false)
        if (!ok) { connessione = null; poi(null) }
    }

    /** Apre in Voce la pagina dei modelli (manca Whisper). */
    fun apriModelli(context: Context) = voce?.let { pkg ->
        runCatching { context.startActivity(Intent(VoiceContract.ACTION_MODELS).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun chiudi() {
        smetti()
        connessione?.let { runCatching { app.unbindService(it) } }
        connessione = null
        servizio = null
    }

    /** Da un file audio qualsiasi (Opus, AAC, MP3…) a PCM mono a 16 kHz, al massimo [MAX_MS]. */
    private fun decodifica(uri: Uri): ShortArray? {
        val ex = MediaExtractor()
        ex.setDataSource(app, uri, null)
        val t = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
            ?: run { ex.release(); return null }
        ex.selectTrack(t)
        val formato = ex.getTrackFormat(t)
        var rate = formato.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var canali = formato.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val codec = MediaCodec.createDecoderByType(formato.getString(MediaFormat.KEY_MIME)!!)
        codec.configure(formato, null, null, 0)
        codec.start()
        val out = java.io.ByteArrayOutputStream()
        val info = MediaCodec.BufferInfo()
        var finito = false
        try {
            while (true) {
                if (!finito) {
                    val i = codec.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val n = ex.readSampleData(codec.getInputBuffer(i)!!, 0)
                        if (n < 0 || ex.sampleTime > MAX_MS * 1000) { codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); finito = true }
                        else { codec.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val o = codec.dequeueOutputBuffer(info, 10_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    codec.outputFormat.let { rate = it.getInteger(MediaFormat.KEY_SAMPLE_RATE); canali = it.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                } else if (o >= 0) {
                    if (info.size > 0) {
                        val b = ByteArray(info.size)
                        codec.getOutputBuffer(o)!!.apply { position(info.offset); get(b) }
                        out.write(b)
                    }
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
        } finally {
            runCatching { codec.stop() }; codec.release(); ex.release()
        }
        val b = out.toByteArray()
        val pcm = ShortArray(b.size / 2)
        ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm)
        return mono16k(pcm, canali.coerceAtLeast(1), rate)
    }

    companion object {
        const val ACTION_DETTATURA = "eu.eurise.action.DICTATION_RESULT"
        const val RATE = VoiceContract.SAMPLE_RATE
        const val MAX_MS = 600_000L

        /** Media dei canali e ricampionamento lineare a 16 kHz. */
        fun mono16k(pcm: ShortArray, canali: Int, rate: Int): ShortArray {
            val frames = pcm.size / canali
            val mono = FloatArray(frames) { f -> var s = 0f; for (c in 0 until canali) s += pcm[f * canali + c]; s / canali }
            if (rate == RATE) return ShortArray(frames) { mono[it].toInt().toShort() }
            val n = (frames.toLong() * RATE / rate).toInt()
            return ShortArray(n) { i ->
                val pos = i.toDouble() * rate / RATE
                val a = pos.toInt().coerceAtMost(frames - 1)
                val b = (a + 1).coerceAtMost(frames - 1)
                val f = (pos - a).toFloat()
                (mono[a] * (1 - f) + mono[b] * f).toInt().coerceIn(-32768, 32767).toShort()
            }
        }

        fun byte(pcm: ShortArray, r: IntRange): ByteArray {
            val out = ByteArray(r.count() * 2)
            var k = 0
            for (i in r) { val v = pcm[i].toInt(); out[k++] = v.toByte(); out[k++] = (v shr 8).toByte() }
            return out
        }
    }
}
