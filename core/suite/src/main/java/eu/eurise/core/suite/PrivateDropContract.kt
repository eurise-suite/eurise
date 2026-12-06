package eu.eurise.core.suite

import android.content.Context
import android.net.Uri
import android.os.Bundle
import java.security.PublicKey
import java.util.UUID

/**
 * La porta delle foto «Private» della Galleria ([PrivateBox]): la Fotocamera chiede la chiave pubblica della cartella
 * protetta, cifra la foto in memoria e la scrive qui; la Galleria la mette nella cartella quando la apri (o subito, se è
 * aperta). Solo app della suite (permesso di firma); prima di scrivere la Fotocamera controlla che il fornitore sia
 * davvero della suite ([SuiteAccess.providerTrusted]), così un'app che si prendesse lo stesso indirizzo non riceve nulla.
 */
object PrivateDropContract {
    fun authority(debug: Boolean) = AppHubContract.galleryPackage(debug) + ".privata"

    const val METHOD_KEY = "chiave"
    const val METHOD_DELIVER = "consegna"
    const val KEY_PUBLIC = "pubblica"
    const val KEY_OK = "ok"
    const val PATH = "arrivo"

    /** Il nome di una consegna: 32 cifre esadecimali (nessuna cartella, nessun punto). */
    val NAME = Regex("^[0-9a-f]{32}$")

    fun newName(): String = UUID.randomUUID().toString().replace("-", "")

    /** La chiave pubblica della cartella protetta, o null se la Galleria non c'è, non è della suite o la cartella non esiste. */
    fun publicKey(context: Context): PublicKey? {
        val auth = authority(SuiteAccess.isDebug(context))
        if (!SuiteAccess.providerTrusted(context, auth)) return null
        val bytes = runCatching {
            context.contentResolver.call(Uri.parse("content://$auth"), METHOD_KEY, null, null)?.getByteArray(KEY_PUBLIC)
        }.getOrNull() ?: return null
        return runCatching { PrivateBox.publicKey(bytes) }.getOrNull()
    }

    /** Consegna un pacchetto già cifrato; vero se la Galleria l'ha preso. */
    fun deliver(context: Context, box: ByteArray): Boolean {
        val auth = authority(SuiteAccess.isDebug(context))
        if (!SuiteAccess.providerTrusted(context, auth)) return false
        val name = newName()
        return runCatching {
            val uri = Uri.parse("content://$auth/$PATH/$name")
            context.contentResolver.openOutputStream(uri, "w")!!.use { it.write(box) }
            context.contentResolver.call(Uri.parse("content://$auth"), METHOD_DELIVER, name, Bundle())?.getBoolean(KEY_OK) == true
        }.getOrDefault(false)
    }
}
