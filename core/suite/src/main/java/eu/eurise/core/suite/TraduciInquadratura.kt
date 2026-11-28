package eu.eurise.core.suite

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import java.io.Closeable

/**
 * Traduzione dal mirino ([ReadContract.MSG_TRANSLATE_FRAME]): tiene aperto il collegamento con il servizio di Eurise
 * Leggi finché il modo «Traduci» è acceso, così ogni inquadratura costa solo la lettura e la traduzione. Il servizio
 * risponde solo alle app con la stessa firma (permesso della suite); l'immagine passa in memoria e non si salva.
 * Le risposte arrivano sul thread principale. Senza Leggi, [apri] restituisce false e il modo non si offre.
 */
class TraduciInquadratura(context: Context) : Closeable {
    /** Un paragrafo letto e tradotto; il riquadro è nei pixel dell'immagine mandata. */
    class Paragrafo(val sinistra: Int, val alto: Int, val destra: Int, val basso: Int, val testo: String, val tradotto: String)

    sealed interface Esito {
        class Fatto(val larghezza: Int, val altezza: Int, val paragrafi: List<Paragrafo>) : Esito
        /** Manca la lingua per leggere o per tradurre: si scarica in Leggi. */
        data object MancaLingua : Esito
        data object Errore : Esito
    }

    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var servizio: Messenger? = null
    private var collegato = false
    private val inAttesa = ArrayList<() -> Unit>()

    private val connessione = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder) {
            servizio = Messenger(service)
            inAttesa.toList().also { inAttesa.clear() }.forEach { it() }
        }
        override fun onServiceDisconnected(name: ComponentName?) { servizio = null }
    }

    /** Il pacchetto di Leggi che va con questa app (prova o ufficiale). */
    val pacchetto: String get() = "eu.eurise.read" + if (SuiteAccess.isDebug(app)) ".debug" else ""

    /** Vero se Leggi c'è ed è della suite (stessa firma). */
    fun disponibile(): Boolean = SuiteAccess.isSuitePackage(app, pacchetto)

    /** Si collega a Leggi; false se Leggi non c'è. */
    fun apri(): Boolean {
        if (collegato) return true
        if (!disponibile()) return false
        collegato = runCatching {
            app.bindService(Intent(ReadContract.ACTION_READ).setPackage(pacchetto), connessione, Context.BIND_AUTO_CREATE)
        }.getOrDefault(false)
        return collegato
    }

    /** Traduce l'inquadratura [jpeg] da [da] ad [a]; [fatto] arriva una volta sola, sul thread principale. */
    fun traduci(jpeg: ByteArray, da: String, a: String, fatto: (Esito) -> Unit) {
        if (jpeg.size > ReadContract.MAX_IMAGE_BYTES || !apri()) return fatto(Esito.Errore)
        var finito = false
        fun fine(e: Esito) { if (!finito) { finito = true; fatto(e) } }
        val risposta = Messenger(Handler(Looper.getMainLooper()) { msg -> fine(leggi(msg.data)); true })
        val manda = {
            val msg = Message.obtain(null, ReadContract.MSG_TRANSLATE_FRAME).apply {
                data = Bundle().apply {
                    putByteArray(ReadContract.KEY_IMAGE, jpeg)
                    putString(ReadContract.KEY_FROM, da)
                    putString(ReadContract.KEY_TO, a)
                }
                replyTo = risposta
            }
            val s = servizio
            if (s == null || runCatching { s.send(msg) }.isFailure) fine(Esito.Errore)
        }
        if (servizio != null) manda() else inAttesa += manda
        main.postDelayed({ fine(Esito.Errore) }, 20_000)
    }

    private fun leggi(data: Bundle): Esito {
        when (data.getString(ReadContract.KEY_ERROR)) {
            null -> Unit
            ReadContract.ERROR_NO_MODEL, ReadContract.ERROR_NO_TRANSLATION -> return Esito.MancaLingua
            else -> return Esito.Errore
        }
        val riquadri = data.getIntArray(ReadContract.KEY_BOXES) ?: return Esito.Errore
        val testi = data.getStringArrayList(ReadContract.KEY_TEXTS).orEmpty()
        val tradotti = data.getStringArrayList(ReadContract.KEY_TRANSLATIONS).orEmpty()
        val misure = data.getIntArray(ReadContract.KEY_SIZES) ?: return Esito.Errore
        if (misure.size < 2 || riquadri.size != tradotti.size * 4 || testi.size != tradotti.size) return Esito.Errore
        val paragrafi = tradotti.indices.map { i ->
            Paragrafo(riquadri[4 * i], riquadri[4 * i + 1], riquadri[4 * i + 2], riquadri[4 * i + 3], testi[i], tradotti[i])
        }
        return Esito.Fatto(misure[0], misure[1], paragrafi)
    }

    /** Apre in Leggi la scelta delle lingue da scaricare. */
    fun apriLingue(context: Context) = runCatching {
        context.startActivity(Intent(TranslateContract.ACTION_LANGUAGES).setPackage(pacchetto).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    override fun close() {
        inAttesa.clear()
        if (collegato) runCatching { app.unbindService(connessione) }
        collegato = false
        servizio = null
    }
}
