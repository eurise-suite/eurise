package eu.eurise.postazione.data

import java.net.URLDecoder
import java.net.URLEncoder

/** Le chiavi delle webapp: `pin:` più il pacchetto del browser e l'id della scorciatoia. */
object Webapp {
    const val PREFISSO = "pin:"

    fun eWebapp(chiave: String) = chiave.startsWith(PREFISSO)

    /** L'id codificato: niente spazi, a capo o barre nella chiave (gruppi e griglie la salvano una per riga). */
    fun chiave(pacchetto: String, id: String): String = PREFISSO + pacchetto + "/" + URLEncoder.encode(id, "UTF-8")

    /** Le webapp appena accettate, da mettere sulla Home alla prossima apertura della Postazione (8 dicembre 2026). */
    private const val K_IN_HOME = "webapp.in.home"

    fun daMettereInHome(context: android.content.Context, chiave: String) {
        val p = context.getSharedPreferences("postazione", android.content.Context.MODE_PRIVATE)
        val lista = p.getString(K_IN_HOME, "").orEmpty().lines().filter { it.isNotBlank() }
        if (chiave !in lista) p.edit().putString(K_IN_HOME, (lista + chiave).joinToString("\n")).apply()
    }

    /** Le prende e svuota l'elenco. */
    fun prendiDaMettere(p: android.content.SharedPreferences): List<String> {
        val lista = p.getString(K_IN_HOME, "").orEmpty().lines().filter { it.isNotBlank() }
        if (lista.isNotEmpty()) p.edit().remove(K_IN_HOME).apply()
        return lista
    }

    fun parti(chiave: String): Pair<String, String>? {
        if (!eWebapp(chiave)) return null
        val resto = chiave.removePrefix(PREFISSO)
        val pkg = resto.substringBefore('/', "")
        val id = runCatching { URLDecoder.decode(resto.substringAfter('/', ""), "UTF-8") }.getOrDefault("")
        return if (pkg.isEmpty() || id.isEmpty()) null else pkg to id
    }
}
