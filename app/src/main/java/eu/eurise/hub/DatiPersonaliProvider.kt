package eu.eurise.hub

import android.Manifest
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.provider.ContactsContract
import eu.eurise.core.suite.DatiPersonaliContract
import eu.eurise.core.suite.SuiteAccess
import eu.eurise.feature.privacy.DatiPersonaliStore

/**
 * Le regole di «Togli dati personali» per Galleria, Chat, Fotocamera e Office ([DatiPersonaliContract]). Dentro ci
 * sono i dati della persona: solo le app con la stessa firma, controllate qui (`call` non guarda il manifesto). Non si
 * scrive nulla da fuori: le scelte si fanno solo nel centro privacy di questa app.
 */
class DatiPersonaliProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val context = context ?: return null
        if (!SuiteAccess.callerAllowed(context)) throw SecurityException("Eurise: solo le app della suite")
        if (method != DatiPersonaliContract.METHOD_REGOLE) return null
        // La rubrica si legge con l'identità di questa app, non di chi chiede.
        val token = Binder.clearCallingIdentity()
        try {
            return DatiPersonaliContract.toBundle(DatiPersonaliStore.regole(context) { nomiRubrica(context) })
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    /** Nome e cognome di chi è in rubrica (almeno due parole: un nome solo coprirebbe troppo), al massimo 3000. */
    private fun nomiRubrica(context: Context): List<String> {
        if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
        val out = LinkedHashSet<String>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY), null, null, null,
            )?.use { c ->
                while (c.moveToNext() && out.size < 3000) {
                    val n = c.getString(0)?.trim().orEmpty()
                    if (n.split(Regex("\\s+")).count { it.length >= 2 } >= 2 && !n.any(Char::isDigit)) out += n
                }
            }
        }
        return out.toList()
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<out String>?) = 0
}
