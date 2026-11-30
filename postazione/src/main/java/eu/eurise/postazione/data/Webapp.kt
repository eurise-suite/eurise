package eu.eurise.postazione.data

import java.net.URLDecoder
import java.net.URLEncoder

/** Le chiavi delle webapp: `pin:` più il pacchetto del browser e l'id della scorciatoia. */
object Webapp {
    const val PREFISSO = "pin:"

    fun eWebapp(chiave: String) = chiave.startsWith(PREFISSO)

    /** L'id codificato: niente spazi, a capo o barre nella chiave (gruppi e griglie la salvano una per riga). */
    fun chiave(pacchetto: String, id: String): String = PREFISSO + pacchetto + "/" + URLEncoder.encode(id, "UTF-8")

    fun parti(chiave: String): Pair<String, String>? {
        if (!eWebapp(chiave)) return null
        val resto = chiave.removePrefix(PREFISSO)
        val pkg = resto.substringBefore('/', "")
        val id = runCatching { URLDecoder.decode(resto.substringAfter('/', ""), "UTF-8") }.getOrDefault("")
        return if (pkg.isEmpty() || id.isEmpty()) null else pkg to id
    }
}
