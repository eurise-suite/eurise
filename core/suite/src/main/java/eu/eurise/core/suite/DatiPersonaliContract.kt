package eu.eurise.core.suite

import android.content.Context
import android.net.Uri
import android.os.Bundle

/**
 * «Togli dati personali» (tavole del 19 dicembre 2026): cosa cercare prima di condividere. Le regole si scelgono una
 * volta sola nell'app Eurise (centro privacy › Dati personali) e le chiedono Galleria, Chat, Fotocamera e Office.
 * Le serve l'app Eurise con un ContentProvider (metodo `call`) aperto solo alle app con la stessa firma: dentro ci sono
 * i dati della persona presi da «I miei dati», che non escono mai dalla suite e dal telefono.
 *
 * Senza l'app Eurise, o se la richiesta non va, [regole] dà quelle di base (codici, conti e contatti, senza dati della
 * persona né rubrica): la funzione resta utile anche in un'app installata da sola.
 */
object DatiPersonaliContract {
    fun hubPackage(context: Context) = "eu.eurise.hub" + if (context.packageName.endsWith(".debug")) ".debug" else ""
    fun authority(hubPackage: String) = "$hubPackage.datipersonali"

    /** Risposta: [KEY_TIPI] e [KEY_VALORI] (dati della persona, stesso ordine), [KEY_FISCALI], [KEY_CONTI], [KEY_CONTATTI], [KEY_NOMI], [KEY_PAROLE]. */
    const val METHOD_REGOLE = "regole"

    const val KEY_TIPI = "tipi"
    const val KEY_VALORI = "valori"
    const val KEY_FISCALI = "fiscali"
    const val KEY_CONTI = "conti"
    const val KEY_CONTATTI = "contatti"
    const val KEY_NOMI = "nomi"
    const val KEY_PAROLE = "parole"

    fun toBundle(r: Sensibili.Regole) = Bundle().apply {
        putStringArray(KEY_TIPI, r.tuoi.map { it.first.name }.toTypedArray())
        putStringArray(KEY_VALORI, r.tuoi.map { it.second }.toTypedArray())
        putBoolean(KEY_FISCALI, r.fiscali)
        putBoolean(KEY_CONTI, r.conti)
        putBoolean(KEY_CONTATTI, r.contatti)
        putStringArray(KEY_NOMI, r.nomi.toTypedArray())
        putStringArray(KEY_PAROLE, r.parole.toTypedArray())
    }

    fun fromBundle(b: Bundle?): Sensibili.Regole {
        if (b == null) return Sensibili.Regole()
        val tipi = b.getStringArray(KEY_TIPI).orEmpty()
        val valori = b.getStringArray(KEY_VALORI).orEmpty()
        val tuoi = tipi.indices.mapNotNull { i ->
            val t = Sensibili.Tipo.entries.firstOrNull { it.name == tipi[i] } ?: return@mapNotNull null
            valori.getOrNull(i)?.takeIf { it.isNotBlank() }?.let { t to it }
        }
        return Sensibili.Regole(
            tuoi = tuoi,
            fiscali = b.getBoolean(KEY_FISCALI, true),
            conti = b.getBoolean(KEY_CONTI, true),
            contatti = b.getBoolean(KEY_CONTATTI, true),
            nomi = b.getStringArray(KEY_NOMI).orEmpty().toList(),
            parole = b.getStringArray(KEY_PAROLE).orEmpty().toList(),
        )
    }

    /** Le regole dall'app Eurise, solo se il fornitore è della suite; altrimenti quelle di base. Da chiamare fuori dal thread principale. */
    fun regole(context: Context): Sensibili.Regole = runCatching {
        val uri = Uri.parse("content://" + authority(hubPackage(context)))
        fromBundle(SuiteAccess.call(context, uri, METHOD_REGOLE, null, null))
    }.getOrDefault(Sensibili.Regole())
}
