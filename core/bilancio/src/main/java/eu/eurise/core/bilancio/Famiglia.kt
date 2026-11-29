package eu.eurise.core.bilancio

import android.content.Context
import android.os.Bundle
import eu.eurise.core.suite.BilancioFamContract as C
import java.time.YearMonth

/**
 * Il bilancio di famiglia visto dalle Note: i movimenti «Famiglia» vanno alla Chat (che li manda cifrati nella chat di
 * famiglia) e il conto comune torna dalla Chat. Porta solo suite ([C]); senza la Chat non succede nulla e il bilancio
 * personale resta com'è.
 */
object Famiglia {
    /** Il conto di famiglia di un mese come lo dà la Chat. */
    data class Conto(
        val stanza: String, val entrate: Long, val uscite: Long, val tetto: Long,
        val categorie: List<Triple<String, Long, Long>>,
        val chi: List<Pair<String, Long>>,
        val ultimi: List<Voce>,
        val anno: List<Pair<Long, Long>>,
    )

    data class Voce(val giorno: String, val centesimi: Long, val categoria: String, val descrizione: String, val chi: String)

    sealed interface Stato {
        /** La Chat non c'è (o non è della suite). */
        data object SenzaChat : Stato
        /** C'è, ma nessuna chat di famiglia è stata scelta. */
        data object SenzaStanza : Stato
        data class Pronto(val conto: Conto) : Stato
    }

    /** Manda (o toglie) un movimento di famiglia, su un thread a parte: la Chat lo mette in coda e lo spedisce cifrato. */
    fun manda(context: Context, m: Movimento, tolto: Boolean = false) {
        val app = context.applicationContext
        Thread {
            C.call(app, C.METHOD_SEND, Bundle().apply {
                putString(C.EXTRA_ID, m.id); putString(C.EXTRA_DAY, m.giorno.toString()); putLong(C.EXTRA_CENTS, m.centesimi)
                putString(C.EXTRA_CATEGORY, m.categoria.name); putString(C.EXTRA_TEXT, m.descrizione.take(C.MAX_TEXT)); putBoolean(C.EXTRA_REMOVED, tolto)
            })
        }.start()
    }

    /** Da chiamare fuori dal thread principale. */
    fun stato(context: Context, mese: YearMonth): Stato {
        val b = C.call(context, C.METHOD_STATE, Bundle().apply { putString(C.EXTRA_MONTH, mese.toString()) }) ?: return Stato.SenzaChat
        if (b.getString(C.KEY_STATE) != C.STATE_OK) return Stato.SenzaStanza
        val cat = b.getStringArray(C.KEY_CAT).orEmpty()
        val catOut = b.getLongArray(C.KEY_CAT_OUT) ?: LongArray(0)
        val catCap = b.getLongArray(C.KEY_CAT_CAP) ?: LongArray(0)
        val who = b.getStringArray(C.KEY_WHO).orEmpty()
        val whoOut = b.getLongArray(C.KEY_WHO_OUT) ?: LongArray(0)
        val d = b.getStringArray(C.KEY_I_DAY).orEmpty()
        val c = b.getLongArray(C.KEY_I_CENTS) ?: LongArray(0)
        val k = b.getStringArray(C.KEY_I_CAT).orEmpty()
        val t = b.getStringArray(C.KEY_I_TEXT).orEmpty()
        val w = b.getStringArray(C.KEY_I_WHO).orEmpty()
        val yo = b.getLongArray(C.KEY_Y_OUT) ?: LongArray(0)
        val yi = b.getLongArray(C.KEY_Y_IN) ?: LongArray(0)
        return Stato.Pronto(Conto(
            b.getString(C.KEY_ROOM).orEmpty(), b.getLong(C.KEY_IN), b.getLong(C.KEY_OUT), b.getLong(C.KEY_CAP),
            cat.indices.map { Triple(cat[it], catOut.getOrElse(it) { 0 }, catCap.getOrElse(it) { 0 }) },
            who.indices.map { who[it] to whoOut.getOrElse(it) { 0 } },
            d.indices.map { Voce(d[it], c.getOrElse(it) { 0 }, k.getOrElse(it) { "" }, t.getOrElse(it) { "" }, w.getOrElse(it) { "" }) },
            yo.indices.map { yo[it] to yi.getOrElse(it) { 0 } },
        ))
    }
}
