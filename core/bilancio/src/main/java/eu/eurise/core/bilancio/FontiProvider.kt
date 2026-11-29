package eu.eurise.core.bilancio

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import eu.eurise.core.suite.BilancioContract as C
import eu.eurise.core.suite.SuiteAccess
import java.time.LocalDate

/**
 * Le fonti del Bilancio nelle altre app della suite ([C]): Eurise Email chiede se la fonte «Email» è accesa e propone
 * bollette e ricevute. Solo app della suite; con la fonte spenta non si propone nulla.
 */
class FontiProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        if (!SuiteAccess.callerAllowed(ctx)) throw SecurityException("Eurise: solo le app della suite")
        val store = BilancioStore(ctx)
        return when (method) {
            C.METHOD_SOURCE -> Bundle().apply { putBoolean(C.KEY_ON, arg == C.SOURCE_EMAIL && store.accesa(BilancioStore.Fonte.Email)) }
            C.METHOD_PROPOSE -> Bundle().apply {
                val ok = store.accesa(BilancioStore.Fonte.Email) && extras != null && run {
                    val c = extras.getLong(C.EXTRA_CENTS)
                    val giorno = runCatching { LocalDate.parse(extras.getString(C.EXTRA_DAY)) }.getOrNull()
                    if (c == 0L || kotlin.math.abs(c) > C.MAX_CENTS || giorno == null) return@run false
                    val negozio = extras.getString(C.EXTRA_MERCHANT).orEmpty().take(C.MAX_MERCHANT).replace('\n', ' ')
                    Cattura.proponi(ctx, Letto(c, negozio, Lettore.categoria(negozio, c > 0)), "email", giorno)
                    true
                }
                putBoolean(C.KEY_OK, ok)
            }
            else -> null
        }
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}
