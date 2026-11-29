package eu.eurise.core.bilancio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.time.LocalDate

/**
 * «Aggiungo al bilancio?» (tavola BilancioNote, approvata il 29 novembre 2026): quando una banca o un'app di pagamento
 * notifica una spesa o un'entrata, l'app Eurise la legge sul telefono (solo le app nell'elenco dei mittenti, solo con la
 * fonte accesa) e chiede con una notifica sua. Del testo si tengono importo, negozio e data; nient'altro esce.
 */
object Cattura {
    const val CANALE = "bilancio"
    const val ACTION_AGGIUNGI = "eu.eurise.bilancio.AGGIUNGI"
    const val ACTION_NO = "eu.eurise.bilancio.NO"
    /** La sezione dell'app Eurise che apre il Bilancio con il movimento in attesa. */
    const val SEZIONE = "bilancio:attesa"

    private val visti = LinkedHashMap<String, Long>()

    /** Dal lettore delle notifiche della Scrivania. */
    fun daNotifica(context: Context, pacchetto: String, n: Notification) {
        if (pacchetto == context.packageName || n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        val store = BilancioStore(context)
        val sms = pacchetto == runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
        val fonte = when {
            sms && store.accesa(BilancioStore.Fonte.Sms) -> "sms"
            !sms && store.accesa(BilancioStore.Fonte.Notifiche) && pacchetto in store.mittenti() -> "notifica"
            else -> return
        }
        val e = n.extras
        val titolo = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val testo = (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val letto = Lettore.leggi(titolo, testo) ?: return
        // La stessa notifica aggiornata o ripetuta non si chiede due volte (dieci minuti).
        val chiave = "${letto.centesimi}|${Conti.chiave(letto.negozio)}"
        val ora = System.currentTimeMillis()
        synchronized(visti) {
            visti.entries.removeAll { ora - it.value > 10 * 60_000L }
            if (chiave in visti) return
            visti[chiave] = ora
        }
        proponi(context, letto, fonte)
    }

    /** Propone il movimento: se per quel negozio si è scelto «sempre, senza chiedere», lo aggiunge subito. */
    fun proponi(context: Context, letto: Letto, fonte: String, giorno: LocalDate = LocalDate.now()) {
        val store = BilancioStore(context)
        val categoria = store.categoriaDi(letto.negozio) ?: letto.categoria
        val m = Movimento("", giorno, letto.centesimi, categoria, letto.negozio, fonte)
        if (letto.negozio.isNotBlank() && store.automatico(letto.negozio)) { store.aggiungi(m); return }
        store.inAttesa(m)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CANALE, context.getString(R.string.bil_canale), NotificationManager.IMPORTANCE_DEFAULT))
        fun azione(action: String, cod: Int) = PendingIntent.getBroadcast(
            context, cod, Intent(context, AzioneBilancio::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // L'attività principale dell'app Eurise (le altre icone del cassetto sono scorciatoie): apre il Bilancio.
        val apri: Intent? = Intent().setClassName(context.packageName, "eu.eurise.hub.MainActivity")
            .putExtra("eu.eurise.extra.SECTION", SEZIONE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val importo = Conti.euro(letto.centesimi, conSegno = true) + " €"
        val n = Notification.Builder(context, CANALE)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle(context.getString(R.string.bil_chiedi, importo))
            .setContentText(listOf(letto.negozio, context.getString(nomeCategoria(categoria))).filter { it.isNotBlank() }.joinToString(" · "))
            .setAutoCancel(true)
            .apply { if (apri != null) setContentIntent(PendingIntent.getActivity(context, 4417, apri, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)) }
            .addAction(Notification.Action.Builder(null, context.getString(R.string.bil_aggiungi), azione(ACTION_AGGIUNGI, 4418)).build())
            .addAction(Notification.Action.Builder(null, context.getString(R.string.bil_no), azione(ACTION_NO, 4419)).build())
            .build()
        runCatching { nm.notify(ID, n) }
    }

    const val ID = 4417

    fun nomeCategoria(c: Categoria): Int = when (c) {
        Categoria.CasaMutuo -> R.string.bil_k_casa; Categoria.Spesa -> R.string.bil_k_spesa; Categoria.Auto -> R.string.bil_k_auto
        Categoria.Bollette -> R.string.bil_k_bollette; Categoria.Tasse -> R.string.bil_k_tasse; Categoria.Assicurazioni -> R.string.bil_k_assicurazioni
        Categoria.Salute -> R.string.bil_k_salute; Categoria.Svago -> R.string.bil_k_svago; Categoria.AltreUscite -> R.string.bil_k_altre_uscite
        Categoria.Stipendio -> R.string.bil_k_stipendio; Categoria.Rimborsi -> R.string.bil_k_rimborsi; Categoria.AltreEntrate -> R.string.bil_k_altre_entrate
    }
}

/** «Aggiungi» o «No» dalla notifica: il movimento in attesa entra nel Bilancio o si scarta. */
class AzioneBilancio : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = BilancioStore(context)
        val m = store.inAttesa()
        if (intent.action == Cattura.ACTION_AGGIUNGI && m != null) store.aggiungi(m)
        store.inAttesa(null)
        context.getSystemService(NotificationManager::class.java)?.cancel(Cattura.ID)
    }
}
