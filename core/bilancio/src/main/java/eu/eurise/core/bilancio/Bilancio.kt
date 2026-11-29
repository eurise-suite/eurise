package eu.eurise.core.bilancio

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/**
 * Le categorie del Bilancio (tavole BilancioNote e BilancioAndamento). [entrata] vero per quelle delle entrate; [tinta] è
 * una delle otto della suite (nome di `CalendarTint`), così grafici e tetti hanno gli stessi colori ovunque.
 */
enum class Categoria(val entrata: Boolean, val tinta: String) {
    CasaMutuo(false, "BluNotte"), Spesa(false, "Salvia"), Auto(false, "Ottone"), Bollette(false, "Terracotta"),
    Tasse(false, "Prugna"), Assicurazioni(false, "Grafite"), Salute(false, "Borgogna"), Svago(false, "Petrolio"),
    AltreUscite(false, "Grafite"),
    Stipendio(true, "Salvia"), Rimborsi(true, "Petrolio"), AltreEntrate(true, "Ottone"),
}

/**
 * Un movimento: [centesimi] negativi per le uscite, positivi per le entrate. [famiglia] vero se va anche nel bilancio di
 * famiglia (Chat). [fonte]: "mano", "notifica", "sms", "email", "scontrino".
 */
data class Movimento(
    val id: String,
    val giorno: LocalDate,
    val centesimi: Long,
    val categoria: Categoria,
    val descrizione: String,
    val fonte: String = "mano",
    val famiglia: Boolean = false,
    val ricorrente: Boolean = false,
)

/** Il conto di un mese: entrate, uscite (positive), quanto resta, e le uscite per categoria. */
data class Mese(val mese: YearMonth, val entrate: Long, val uscite: Long, val perCategoria: Map<Categoria, Long>) {
    val resta: Long get() = entrate - uscite
}

/** Un ricorrente riconosciuto: stesso negozio quasi ogni mese con un importo simile. */
data class Ricorrente(val descrizione: String, val categoria: Categoria, val medio: Long, val giornoDelMese: Int, val mesi: Int)

object Conti {
    fun mese(movimenti: List<Movimento>, m: YearMonth): Mese {
        val del = movimenti.filter { YearMonth.from(it.giorno) == m }
        val uscite = del.filter { it.centesimi < 0 }
        return Mese(
            m, del.filter { it.centesimi > 0 }.sumOf { it.centesimi }, uscite.sumOf { -it.centesimi },
            uscite.groupBy { it.categoria }.mapValues { (_, l) -> l.sumOf { -it.centesimi } },
        )
    }

    /** Gli ultimi [n] mesi fino a [fino] compreso, dal più vecchio. */
    fun mesi(movimenti: List<Movimento>, fino: YearMonth, n: Int): List<Mese> = (n - 1 downTo 0).map { mese(movimenti, fino.minusMonths(it.toLong())) }

    /** L'anno: entrate e uscite di tutti i suoi mesi. */
    fun anno(movimenti: List<Movimento>, anno: Int): Mese {
        val del = movimenti.filter { it.giorno.year == anno }
        val uscite = del.filter { it.centesimi < 0 }
        return Mese(YearMonth.of(anno, 1), del.filter { it.centesimi > 0 }.sumOf { it.centesimi }, uscite.sumOf { -it.centesimi },
            uscite.groupBy { it.categoria }.mapValues { (_, l) -> l.sumOf { -it.centesimi } })
    }

    /** I mesi chiusi (prima di [oggi]) che hanno movimenti, dal più recente: l'archivio mensile. */
    fun archivioMesi(movimenti: List<Movimento>, oggi: LocalDate): List<Mese> =
        movimenti.map { YearMonth.from(it.giorno) }.distinct().filter { it < YearMonth.from(oggi) }.sortedDescending().map { mese(movimenti, it) }

    fun archivioAnni(movimenti: List<Movimento>): List<Mese> = movimenti.map { it.giorno.year }.distinct().sortedDescending().map { anno(movimenti, it) }

    /**
     * I ricorrenti: stessa descrizione (senza numeri e maiuscole) in almeno tre mesi diversi degli ultimi sei, importi che
     * non si scostano più del 15% dalla media. Il mutuo, le bollette, gli abbonamenti si riconoscono da soli.
     */
    fun ricorrenti(movimenti: List<Movimento>, oggi: LocalDate): List<Ricorrente> {
        val da = oggi.minusMonths(6)
        return movimenti.filter { it.centesimi < 0 && it.giorno > da }
            .groupBy { chiave(it.descrizione) }.filterKeys { it.isNotBlank() }
            .mapNotNull { (_, l) ->
                val mesi = l.map { YearMonth.from(it.giorno) }.distinct().size
                if (mesi < 3) return@mapNotNull null
                val medio = l.sumOf { -it.centesimi } / l.size
                if (l.any { abs(-it.centesimi - medio) > medio * 15 / 100 }) return@mapNotNull null
                Ricorrente(l.maxBy { it.giorno }.descrizione, l.groupBy { it.categoria }.maxBy { it.value.size }.key, medio,
                    l.map { it.giorno.dayOfMonth }.sorted()[l.size / 2], mesi)
            }.sortedByDescending { it.medio }
    }

    fun chiave(descrizione: String) = descrizione.lowercase().replace(Regex("[^a-zà-ù ]"), " ").replace(Regex("\\s+"), " ").trim()

    /** Il CSV dei movimenti (separatore «;», importi con la virgola, come li apre un foglio in italiano). */
    fun csv(movimenti: List<Movimento>): String = buildString {
        append("Data;Importo;Categoria;Descrizione;Famiglia\n")
        movimenti.sortedBy { it.giorno }.forEach { m ->
            append(m.giorno).append(';').append(euro(m.centesimi, conSegno = true)).append(';').append(m.categoria.name).append(';')
                .append(m.descrizione.replace(';', ',').replace('\n', ' ')).append(';').append(if (m.famiglia) "sì" else "").append('\n')
        }
    }

    /** «1.234,56» (con «+» o «−» se [conSegno]). */
    fun euro(centesimi: Long, conSegno: Boolean = false): String {
        val a = abs(centesimi)
        val intero = (a / 100).toString().reversed().chunked(3).joinToString(".").reversed()
        val s = intero + "," + (a % 100).toString().padStart(2, '0')
        return if (!conSegno) s else (if (centesimi < 0) "−" else "+") + s
    }
}

/**
 * La spesa o l'entrata letta in una notifica di banca o di pagamento (o in un SMS della banca): importo, negozio e se è
 * un'uscita. Si tengono solo questi dati, mai il testo intero.
 */
data class Letto(val centesimi: Long, val negozio: String, val categoria: Categoria)

object Lettore {
    private val importo = Regex("""(?:€|eur(?:o)?)\s*(\d{1,3}(?:[.\s]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)|(\d{1,3}(?:[.\s]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)\s*(?:€|eur(?:o)?\b)""", RegexOption.IGNORE_CASE)
    private val entrata = Regex("""(?i)accredit|ricevut|bonifico in entrata|hai ricevuto|stipendio|rimborso|ti ha inviato|incasso""")
    private val uscita = Regex("""(?i)pagament|addebit|acquist|prelievo|hai pagato|hai speso|transazione|spesa|bonifico (?:disposto|eseguito|inviato)|ricarica""")
    private val negozioDopo = Regex("""(?i)\b(?:presso|da|a favore di|at|a|per|merchant|esercente)[:\s]+([A-Za-z0-9&'.\- ]{2,40})""")

    /** Null se non è un movimento (codici, avvisi, pubblicità). */
    fun leggi(titolo: String, testo: String): Letto? {
        val t = "$titolo. $testo"
        val m = importo.find(t) ?: return null
        val num = (m.groupValues[1].ifEmpty { m.groupValues[2] })
        val cent = centesimi(num) ?: return null
        if (cent <= 0 || cent > 100_000_000L) return null
        val isEntrata = entrata.containsMatchIn(t)
        if (!isEntrata && !uscita.containsMatchIn(t)) return null
        val negozio = negozioDopo.findAll(testo).map { it.groupValues[1].trim().trimEnd('.', ',') }
            .firstOrNull { n -> n.any { it.isLetter() } && !n.contains(Regex("(?i)€|eur|carta|conto")) }
            ?.split(Regex("\\s+"))?.take(4)?.joinToString(" ").orEmpty()
        val cat = categoria(negozio + " " + t, isEntrata)
        return Letto(if (isEntrata) cent else -cent, negozio, cat)
    }

    /** «1.234,56», «1234.56», «42,80», «42» in centesimi. */
    fun centesimi(s: String): Long? {
        val pulito = s.replace(" ", "")
        val decimali = Regex("""[.,](\d{1,2})$""").find(pulito)
        val intero = (if (decimali != null) pulito.substring(0, decimali.range.first) else pulito).replace(".", "").replace(",", "")
        val i = intero.toLongOrNull() ?: return null
        val d = decimali?.groupValues?.get(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
        return i * 100 + d
    }

    private val regole: List<Pair<Regex, Categoria>> = listOf(
        Regex("(?i)esselunga|coop|conad|carrefour|lidl|eurospin|pam|despar|iper|supermerc|aldi|penny|md |naturasì|tigre") to Categoria.Spesa,
        Regex("(?i)enel|a2a|hera|iren|acea|edison|eni plenitude|sorgenia|gas|luce|acqua|tim|vodafone|windtre|iliad|fastweb|bolletta") to Categoria.Bollette,
        Regex("(?i)\\beni\\b|q8|tamoil|esso|ip |api |carburant|telepass|autostrad|parcheggi|officina|gomm|bollo") to Categoria.Auto,
        Regex("(?i)agenzia (?:delle )?entrate|f24|imu|tari|tasse|tributi|pagopa") to Categoria.Tasse,
        Regex("(?i)assicura|unipol|generali|allianz|axa|zurich|polizza|reale mutua") to Categoria.Assicurazioni,
        Regex("(?i)farmac|medic|ospedal|dentist|ticket sanit|ssn|analisi") to Categoria.Salute,
        Regex("(?i)mutuo|affitto|condominio|rata casa") to Categoria.CasaMutuo,
        Regex("(?i)netflix|spotify|disney|prime video|cinema|ristorant|pizzeri|bar |trattoria|steam|playstation|amazon") to Categoria.Svago,
    )

    /** La categoria proposta dal negozio (o dal testo); le regole dell'utente vengono prima, in [Regole]. */
    fun categoria(testo: String, entrata: Boolean): Categoria = if (entrata) {
        when {
            Regex("(?i)stipendio|emolument|retribuz").containsMatchIn(testo) -> Categoria.Stipendio
            Regex("(?i)rimborso|storno").containsMatchIn(testo) -> Categoria.Rimborsi
            else -> Categoria.AltreEntrate
        }
    } else regole.firstOrNull { it.first.containsMatchIn(testo) }?.second ?: Categoria.AltreUscite
}
