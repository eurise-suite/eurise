package eu.eurise.core.suite

import android.content.Context
import android.net.Uri
import android.os.Bundle

/**
 * Le fonti del Bilancio che stanno in altre app della suite (tavola BilancioFamiglia, «Fonti»): Eurise Email chiede
 * all'app Eurise se la fonte «Email» è accesa ([METHOD_SOURCE]) e, solo allora, propone le bollette e le ricevute che
 * trova ([METHOD_PROPOSE]: importo, negozio, data; mai il testo). L'app Eurise chiede «Aggiungo al bilancio?» con la sua
 * notifica. Solo app della suite (controllo in cima a `call`); tutto resta sul telefono.
 */
object BilancioContract {
    fun hubPackage(context: Context) = "eu.eurise.hub" + if (context.packageName.endsWith(".debug")) ".debug" else ""
    fun authority(hub: String) = "$hub.bilancio"

    /** arg [SOURCE_EMAIL]: risposta [KEY_ON]. */
    const val METHOD_SOURCE = "source"
    const val SOURCE_EMAIL = "email"

    /** [EXTRA_CENTS] (negativi le uscite, al più [MAX_CENTS] in valore), [EXTRA_MERCHANT] (al più [MAX_MERCHANT]), [EXTRA_DAY] («aaaa-mm-gg»). */
    const val METHOD_PROPOSE = "propose"
    const val EXTRA_CENTS = "cents"
    const val EXTRA_MERCHANT = "merchant"
    const val EXTRA_DAY = "day"
    const val KEY_ON = "on"
    const val KEY_OK = "ok"
    const val MAX_CENTS = 100_000_000L
    const val MAX_MERCHANT = 60

    private fun uri(context: Context) = Uri.parse("content://" + authority(hubPackage(context)))

    /** Da chiamare fuori dal thread principale. */
    fun emailOn(context: Context): Boolean =
        runCatching { SuiteAccess.call(context, uri(context), METHOD_SOURCE, SOURCE_EMAIL, null)?.getBoolean(KEY_ON) == true }.getOrDefault(false)

    fun propose(context: Context, cents: Long, merchant: String, day: String): Boolean = runCatching {
        SuiteAccess.call(context, uri(context), METHOD_PROPOSE, null, Bundle().apply {
            putLong(EXTRA_CENTS, cents); putString(EXTRA_MERCHANT, merchant.take(MAX_MERCHANT)); putString(EXTRA_DAY, day)
        })?.getBoolean(KEY_OK) == true
    }.getOrDefault(false)
}
