package eu.eurise.chat

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/**
 * Il bilancio di famiglia nella Chat (tavola BilancioFamiglia, approvata il 29 novembre 2026), senza Android: si prova con
 * i test. Ogni movimento è un **messaggio cifrato** della chat di famiglia con `msgtype` [MOVE] (come le Spese di gruppo):
 * il server non vede importi né negozi, e due persone che scrivono insieme non si cancellano a vicenda. I tetti sono un
 * messaggio [CAPS]: vale l'ultimo. Un movimento corretto o tolto è un messaggio nuovo con lo stesso id, valido solo se
 * viene da chi l'ha scritto. Il conto si fa sul telefono di ognuno.
 */
object BilancioFam {
    const val MOVE = "eu.eurise.budget"
    const val CAPS = "eu.eurise.budget.caps"
    private const val MAX_CENTS = 100_000_000_00L

    /** [centesimi]: negativi le uscite, positivi le entrate. [chi]: l'id Matrix di chi l'ha scritto. */
    data class Voce(
        val id: String, val giorno: LocalDate, val centesimi: Long, val categoria: String, val descrizione: String,
        val chi: String, val time: Long, val tolta: Boolean = false,
    )

    data class Tetti(val mese: Long, val perCategoria: Map<String, Long>, val time: Long = 0L)

    data class Conto(
        val mese: YearMonth, val entrate: Long, val uscite: Long,
        val perCategoria: Map<String, Long>, val perPersona: Map<String, Long>,
    )

    // --- Messaggi ---

    fun content(v: Voce, body: String): JSONObject = JSONObject().put("msgtype", MOVE).put("body", body).put(MOVE, encode(v))

    fun content(t: Tetti, body: String): JSONObject = JSONObject().put("msgtype", CAPS).put("body", body)
        .put(CAPS, JSONObject().put("month", t.mese).put("cat", JSONObject().apply { t.perCategoria.forEach { (k, c) -> if (c > 0) put(k, c) } }))

    /** Un movimento dal contenuto di un messaggio di [sender]; null se manca qualcosa o i valori sono fuori misura. */
    fun voce(content: JSONObject, sender: String, time: Long): Voce? = runCatching {
        val o = content.getJSONObject(MOVE)
        val c = o.getLong("cents")
        val id = o.getString("id")
        if (id.isBlank() || id.length > 80 || abs(c) > MAX_CENTS) return null
        Voce(
            id, LocalDate.parse(o.getString("day")), c, o.optString("cat").take(40), o.optString("text").take(200),
            sender, time, o.optBoolean("removed"),
        )
    }.getOrNull()

    fun tetti(content: JSONObject, time: Long): Tetti? = runCatching {
        val o = content.getJSONObject(CAPS)
        val cat = o.optJSONObject("cat")
        Tetti(
            o.optLong("month").coerceIn(0, MAX_CENTS),
            cat?.keys()?.asSequence()?.associateWith { cat.getLong(it).coerceIn(0, MAX_CENTS) }?.filterValues { it > 0 }.orEmpty(), time,
        )
    }.getOrNull()

    /** «Bilancio di famiglia: −42,30 € · Spesa · Esselunga», per chi legge la chat con Element o FluffyChat. */
    fun body(v: Voce, nomeCategoria: String): String =
        if (v.tolta) "Bilancio di famiglia: movimento tolto"
        else "Bilancio di famiglia: " + euro(v.centesimi, true) + " · " + nomeCategoria + (if (v.descrizione.isNotBlank()) " · " + v.descrizione else "")

    // --- Conti ---

    /** Per ogni id l'ultima versione scritta da chi l'ha creato; senza quelle tolte. */
    fun correnti(tutte: List<Voce>): List<Voce> = tutte.groupBy { it.id }.values.mapNotNull { l ->
        val autore = l.minBy { it.time }.chi
        l.filter { it.chi == autore }.maxByOrNull { it.time }?.takeIf { !it.tolta }
    }.sortedByDescending { it.giorno }

    fun conto(voci: List<Voce>, m: YearMonth): Conto {
        val del = voci.filter { YearMonth.from(it.giorno) == m }
        val uscite = del.filter { it.centesimi < 0 }
        return Conto(
            m, del.filter { it.centesimi > 0 }.sumOf { it.centesimi }, uscite.sumOf { -it.centesimi },
            uscite.groupBy { it.categoria }.mapValues { (_, l) -> l.sumOf { -it.centesimi } },
            uscite.groupBy { it.chi }.mapValues { (_, l) -> l.sumOf { -it.centesimi } },
        )
    }

    /** I dodici mesi fino a [fino] compreso, dal più vecchio. */
    fun anno(voci: List<Voce>, fino: YearMonth): List<Conto> = (11 downTo 0).map { conto(voci, fino.minusMonths(it.toLong())) }

    // --- Archivio sul telefono ---

    fun encode(v: Voce): JSONObject = JSONObject().put("id", v.id).put("day", v.giorno.toString()).put("cents", v.centesimi)
        .put("cat", v.categoria).put("text", v.descrizione).apply { if (v.tolta) put("removed", true) }

    fun encodeAll(l: List<Voce>): String = JSONArray().apply {
        l.forEach { put(encode(it).put("who", it.chi).put("time", it.time)) }
    }.toString()

    fun decodeAll(s: String?): List<Voce> = runCatching {
        val a = JSONArray(s ?: "[]")
        (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i)
            voce(JSONObject().put(MOVE, o), o.getString("who"), o.getLong("time"))
        }
    }.getOrDefault(emptyList())

    /** Le voci nuove si aggiungono (stesso id e stesso istante = la stessa); si tengono gli ultimi 25 mesi. */
    fun unisci(vecchie: List<Voce>, nuove: List<Voce>, oggi: LocalDate): List<Voce> {
        val limite = oggi.minusMonths(25)
        return (vecchie + nuove).distinctBy { it.id + "|" + it.time + "|" + it.chi }.filter { it.giorno > limite }.sortedBy { it.time }
    }

    fun euro(c: Long, conSegno: Boolean = false): String {
        val a = abs(c)
        val intero = (a / 100).toString().reversed().chunked(3).joinToString(".").reversed()
        val s = intero + "," + (a % 100).toString().padStart(2, '0') + " €"
        return if (!conSegno) s else (if (c < 0) "−" else "+") + s
    }
}
