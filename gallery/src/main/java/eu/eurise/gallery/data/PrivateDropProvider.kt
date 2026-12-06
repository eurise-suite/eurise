package eu.eurise.gallery.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import eu.eurise.core.suite.PrivateBox
import eu.eurise.core.suite.PrivateDropContract as C
import eu.eurise.core.suite.SuiteAccess
import java.io.FileNotFoundException

/**
 * La porta delle foto «Private» ([C]): la chiave pubblica della cartella protetta e la consegna di una foto già cifrata.
 * Solo app della suite (permesso di firma nel manifesto e controllo qui). Non si legge nulla: si scrive soltanto, e solo
 * un file nuovo con un nome di 32 cifre esadecimali nella cartella degli arrivi; la consegna lo rende visibile alla
 * cartella, che lo apre quando la apri tu (o subito, se è già aperta).
 */
class PrivateDropProvider : ContentProvider() {
    override fun onCreate() = true

    private fun folder() = SecureFolder.get(context!!)

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val context = context ?: return null
        SuiteAccess.enforceCaller(context)
        return when (method) {
            C.METHOD_KEY -> folder().inboxPublicKey()?.let { Bundle().apply { putByteArray(C.KEY_PUBLIC, it) } }
            C.METHOD_DELIVER -> {
                val name = arg?.takeIf { C.NAME.matches(it) } ?: return Bundle().apply { putBoolean(C.KEY_OK, false) }
                val part = folder().arrivalFile(name, ready = false)
                val ok = part.exists() && part.length() in 1..PrivateBox.MAX_BYTES && part.renameTo(folder().arrivalFile(name, ready = true))
                if (!ok) part.delete()
                // Cartella aperta: la foto entra subito, fuori dal thread della chiamata.
                if (ok && folder().isOpen) Thread { runCatching { folder().importArrivals(); folder().refresh() } }.start()
                Bundle().apply { putBoolean(C.KEY_OK, ok) }
            }
            else -> null
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val context = context ?: throw FileNotFoundException()
        SuiteAccess.enforceCaller(context)
        val segments = uri.pathSegments
        if (mode !in setOf("w", "wt") || segments.size != 2 || segments[0] != C.PATH || !C.NAME.matches(segments[1])) throw FileNotFoundException("no")
        val file = folder().arrivalFile(segments[1], ready = false)
        if (file.exists() || folder().arrivalFile(segments[1], ready = true).exists()) throw FileNotFoundException("già consegnata")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE)
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
