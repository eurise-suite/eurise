package eu.eurise.core.bilancio

import java.time.LocalDate

/**
 * Le altre due fonti del Bilancio (tavola BilancioFamiglia, «Fonti», spente di base): le email di bollette, fatture e
 * ricevute, e gli scontrini fotografati. Si leggono sul telefono e si tengono solo importo, negozio e data. Senza Android:
 * si provano in `LettureTest`.
 */
object LettoreEmail {
    /** Oggetti che valgono la lettura del testo (le altre email non si aprono nemmeno). */
    private val candidato = Regex(
        """(?i)fattur|bollett|ricevut|scontrino|conferma (?:d(?:el|ell'|i) ?)?(?:ordine|pagamento|acquisto)|il tuo ordine|ordine n|pagamento|addebit|""" +
            """ricarica|rinnovo|abbonamento|importo|da pagare|rimborso|accredit|transazione|hai (?:pagato|inviato|ricevuto)""",
    )
    private const val NUMERO = """(\d{1,3}(?:[.\s]\d{3})*(?:,\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""
    /** L'importo accanto alle parole che lo annunciano: così i prezzi delle pubblicità restano fuori. */
    private val annunciato = Regex(
        """(?i)(totale(?: (?:da pagare|complessivo|ordine|fattura|bolletta|pagato))?|importo(?: (?:da pagare|totale|addebitato|pagato|della bolletta|del pagamento))?|""" +
            """da pagare|addebit\w*|hai pagato|hai inviato|hai ricevuto|ti ha (?:inviato|pagato)|pagamento di|rimborso di|accredit\w*|ammontare)""" +
            """[^\d€\n]{0,40}(?:€|eur(?:o)?)?\s*""" + NUMERO + """\s*(?:€|eur(?:o)?)?""",
    )
    private val entrata = Regex("""(?i)rimbors|accredit|hai ricevuto|ti ha (?:inviato|pagato)|incasso|bonifico in entrata""")
    private val pubblicita = Regex("""(?i)newsletter|offerta|promozion|coupon|risparmia fino|disiscriv""")

    /** Vale la pena scaricare il testo di questa email? Solo dall'oggetto e dal mittente. */
    fun candidata(oggetto: String, mittente: String): Boolean =
        candidato.containsMatchIn(oggetto) && !pubblicita.containsMatchIn(oggetto) && !mittente.contains("newsletter", true)

    /** Null se non è una bolletta, una fattura o una ricevuta con un importo chiaro. */
    fun leggi(nome: String, indirizzo: String, oggetto: String, testo: String): Letto? {
        if (!candidata(oggetto, "$nome $indirizzo")) return null
        val t = oggetto + "\n" + testo.take(20_000)
        val m = annunciato.find(t) ?: return null
        val cent = Lettore.centesimi(m.groupValues[2]) ?: return null
        if (cent <= 0 || cent > 100_000_000L) return null
        val isEntrata = entrata.containsMatchIn(oggetto) || entrata.containsMatchIn(m.value)
        val negozio = negozio(nome, indirizzo)
        return Letto(if (isEntrata) cent else -cent, negozio, Lettore.categoria("$negozio $oggetto", isEntrata))
    }

    /** «Enel Energia», o dal dominio «amazon.it» → «Amazon»; mai «noreply». */
    fun negozio(nome: String, indirizzo: String): String {
        val n = nome.trim().trim('"', '\'').replace(Regex("""(?i)\b(no-?reply|noreply|notifiche|notifications?|info|servizio clienti)\b"""), "").trim(' ', '-', '|', '·')
        if (n.length >= 2 && n.any { it.isLetter() }) return n.split(Regex("\\s+")).take(4).joinToString(" ")
        val dominio = indirizzo.substringAfter('@', "").split('.').let { p -> if (p.size >= 2) p[p.size - 2] else p.firstOrNull().orEmpty() }
        return dominio.replaceFirstChar { it.uppercase() }
    }
}

object LettoreScontrino {
    private const val NUMERO = """(\d{1,3}(?:[.\s]\d{3})*,\d{2}|\d+[.,]\d{2})"""
    /** Le righe del totale, dalla più sicura: «TOTALE COMPLESSIVO», «TOTALE EURO», «IMPORTO PAGATO», «TOTALE». */
    private val totali = listOf(
        Regex("""(?i)totale\s+complessivo[^\d\n]{0,20}$NUMERO"""),
        Regex("""(?i)(?:importo|totale)\s+(?:pagato|da pagare|euro|eur)[^\d\n]{0,20}$NUMERO"""),
        Regex("""(?i)\btotale\b(?!\s+(?:iva|imponibile|sconti|articoli|pezzi))[^\d\n]{0,20}$NUMERO"""),
        Regex("""(?i)(?:pagamento\s+(?:elettronico|contante|carta|bancomat)|contanti|carta di credito)[^\d\n]{0,20}$NUMERO"""),
    )
    private val data = Regex("""\b(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{2}|\d{4})\b""")
    private val nonNegozio = Regex("""(?i)documento commerciale|scontrino|vendita o prestazione|p\.?\s?iva|c\.?f\.|tel\b|via |piazza|corso |www\.|@|^\d""")

    /** Il risultato dello scontrino: [letto] (uscita) e la data stampata, se c'è. */
    data class Scontrino(val letto: Letto, val giorno: LocalDate?)

    fun leggi(testo: String, oggi: LocalDate = LocalDate.now()): Scontrino? {
        val righe = testo.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val cent = totali.firstNotNullOfOrNull { r -> righe.firstNotNullOfOrNull { riga -> r.find(riga)?.groupValues?.get(1) } }
            ?.let(Lettore::centesimi) ?: return null
        if (cent <= 0 || cent > 10_000_000L) return null
        val negozio = righe.take(6).firstOrNull { r -> r.count { it.isLetter() } >= 3 && !nonNegozio.containsMatchIn(r) }
            ?.split(Regex("\\s+"))?.take(4)?.joinToString(" ")?.lowercase()?.split(' ')?.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }.orEmpty()
        val giorno = righe.firstNotNullOfOrNull { r -> data.find(r) }?.let { m ->
            val (g, me, a) = m.destructured
            val anno = if (a.length == 2) 2000 + a.toInt() else a.toInt()
            runCatching { LocalDate.of(anno, me.toInt(), g.toInt()) }.getOrNull()?.takeIf { !it.isAfter(oggi) && it.isAfter(oggi.minusYears(2)) }
        }
        return Scontrino(Letto(-cent, negozio, Lettore.categoria(negozio + " " + testo.take(400), false)), giorno)
    }
}
