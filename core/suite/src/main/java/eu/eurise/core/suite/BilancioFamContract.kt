package eu.eurise.core.suite

import android.content.Context
import android.net.Uri
import android.os.Bundle

/**
 * Il bilancio di famiglia tra le Note (app Eurise) e la Chat (tavola BilancioFamiglia, approvata il 29 novembre 2026).
 * Ognuno tiene il suo bilancio nelle Note; i movimenti segnati «Famiglia» vanno alla Chat, che li manda nella chat di
 * famiglia scelta come **messaggi cifrati end-to-end** (mai come stato della stanza, che il server legge in chiaro); dagli
 * altri arrivano allo stesso modo. Le Note leggono dalla Chat il conto di famiglia. Porta solo per le app della suite
 * (controllo in cima a `call`); senza la Chat la vista Famiglia non c'è e il bilancio personale funziona da solo.
 */
object BilancioFamContract {
    private fun debug(context: Context) = context.packageName.endsWith(".debug")
    fun chatPackage(context: Context) = "eu.eurise.chat" + if (debug(context)) ".debug" else ""
    fun authority(chatPackage: String) = "$chatPackage.bilancio"

    /**
     * Un movimento per la famiglia (nuovo, corretto o tolto): [EXTRA_ID], [EXTRA_DAY] («aaaa-mm-gg»), [EXTRA_CENTS]
     * (negativi le uscite, al più [MAX_CENTS] in valore), [EXTRA_CATEGORY], [EXTRA_TEXT] (al più [MAX_TEXT]), [EXTRA_REMOVED].
     * Risposta [KEY_OK]: falso se nella Chat non c'è una chat di famiglia scelta (o non è cifrata).
     */
    const val METHOD_SEND = "send"

    /**
     * Il conto di famiglia del mese [EXTRA_MONTH] («aaaa-mm»): [KEY_STATE] ([STATE_OK], [STATE_NONE] senza chat di
     * famiglia), [KEY_ROOM] (nome della chat), entrate e uscite del mese, il tetto, i tetti per categoria e le uscite per
     * categoria (array paralleli), chi ha speso quanto, gli ultimi movimenti (al più [MAX_ITEMS]) e i dodici mesi fino a
     * quello chiesto (uscite ed entrate, dal più vecchio).
     */
    const val METHOD_STATE = "state"

    const val EXTRA_ID = "id"
    const val EXTRA_DAY = "day"
    const val EXTRA_CENTS = "cents"
    const val EXTRA_CATEGORY = "category"
    const val EXTRA_TEXT = "text"
    const val EXTRA_REMOVED = "removed"
    const val EXTRA_MONTH = "month"

    const val KEY_OK = "ok"
    const val KEY_STATE = "state"
    const val STATE_OK = "ok"
    const val STATE_NONE = "none"
    const val KEY_ROOM = "room"
    const val KEY_IN = "in"
    const val KEY_OUT = "out"
    const val KEY_CAP = "cap"
    /** Array di String / LongArray: le categorie con le uscite del mese e il loro tetto (0 = nessuno). */
    const val KEY_CAT = "cat"
    const val KEY_CAT_OUT = "catOut"
    const val KEY_CAT_CAP = "catCap"
    /** Array di String / LongArray: chi (nome) e quanto ha speso nel mese. */
    const val KEY_WHO = "who"
    const val KEY_WHO_OUT = "whoOut"
    /** Gli ultimi movimenti: giorno, centesimi, categoria, descrizione, chi (array paralleli). */
    const val KEY_I_DAY = "iDay"
    const val KEY_I_CENTS = "iCents"
    const val KEY_I_CAT = "iCat"
    const val KEY_I_TEXT = "iText"
    const val KEY_I_WHO = "iWho"
    /** LongArray: uscite ed entrate dei dodici mesi fino a quello chiesto, dal più vecchio. */
    const val KEY_Y_OUT = "yOut"
    const val KEY_Y_IN = "yIn"

    const val MAX_CENTS = 100_000_000_00L
    const val MAX_TEXT = 200
    const val MAX_ITEMS = 60

    private fun uri(context: Context) = Uri.parse("content://" + authority(chatPackage(context)))

    /** Da chiamare fuori dal thread principale. Null se la Chat non c'è o non è della suite. */
    fun call(context: Context, method: String, extras: Bundle): Bundle? =
        runCatching { SuiteAccess.call(context, uri(context), method, null, extras) }.getOrNull()
}
