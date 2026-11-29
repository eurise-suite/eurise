package eu.eurise.core.bilancio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

/**
 * Dove sta il Bilancio: le preferenze «eurise_bilancio» dell'app Eurise, quindi nel backup cifrato della suite e mai
 * fuori dal telefono. Movimenti, tetti per categoria, negozi già categorizzati, fonti accese e mittenti riconosciuti.
 */
class BilancioStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = context.applicationContext.getSharedPreferences("eurise_bilancio", Context.MODE_PRIVATE)

    fun movimenti(): List<Movimento> = runCatching {
        val a = JSONArray(prefs.getString("movimenti", "[]"))
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let(::leggi) }
    }.getOrDefault(emptyList())

    private fun leggi(o: JSONObject): Movimento? = runCatching {
        Movimento(
            o.getString("id"), LocalDate.parse(o.getString("g")), o.getLong("c"),
            Categoria.entries.firstOrNull { it.name == o.optString("k") } ?: Categoria.AltreUscite,
            o.optString("d"), o.optString("f", "mano"), o.optBoolean("fam"), o.optBoolean("ric"),
        )
    }.getOrNull()

    private fun scrivi(l: List<Movimento>) {
        val a = JSONArray()
        l.forEach { m ->
            a.put(JSONObject().put("id", m.id).put("g", m.giorno.toString()).put("c", m.centesimi).put("k", m.categoria.name)
                .put("d", m.descrizione).put("f", m.fonte).put("fam", m.famiglia).put("ric", m.ricorrente))
        }
        prefs.edit().putString("movimenti", a.toString()).apply()
    }

    /**
     * Aggiunge (o corregge) un movimento. Se è «Famiglia» va anche alla Chat (bilancio di famiglia, cifrato); se prima lo
     * era e adesso non più, dalla famiglia si toglie.
     */
    @Synchronized
    fun aggiungi(m: Movimento): Movimento {
        val nuovo = if (m.id.isBlank()) m.copy(id = UUID.randomUUID().toString()) else m
        val prima = movimenti().firstOrNull { it.id == nuovo.id }
        scrivi(movimenti().filter { it.id != nuovo.id } + nuovo)
        if (nuovo.descrizione.isNotBlank()) ricorda(nuovo.descrizione, nuovo.categoria)
        if (nuovo.famiglia) Famiglia.manda(app, nuovo) else if (prima?.famiglia == true) Famiglia.manda(app, prima, tolto = true)
        return nuovo
    }

    @Synchronized
    fun togli(id: String) {
        val prima = movimenti().firstOrNull { it.id == id }
        scrivi(movimenti().filter { it.id != id })
        if (prima?.famiglia == true) Famiglia.manda(app, prima, tolto = true)
    }

    /** I tetti del mese per categoria, in centesimi (0 = nessun tetto). */
    fun tetti(): Map<Categoria, Long> = Categoria.entries.associateWith { prefs.getLong("tetto_" + it.name, 0L) }.filterValues { it > 0 }
    fun tetto(c: Categoria, centesimi: Long) = prefs.edit().putLong("tetto_" + c.name, centesimi.coerceAtLeast(0)).apply()

    /** La categoria scelta l'ultima volta per questo negozio («Esselunga sempre in Spesa»). */
    fun categoriaDi(negozio: String): Categoria? = Conti.chiave(negozio).takeIf { it.isNotBlank() }
        ?.let { prefs.getString("regola_$it", null) }?.let { n -> Categoria.entries.firstOrNull { it.name == n } }
    fun ricorda(negozio: String, c: Categoria) { Conti.chiave(negozio).takeIf { it.isNotBlank() }?.let { prefs.edit().putString("regola_$it", c.name).apply() } }

    /** «Sempre, senza chiedere» per questo negozio. */
    fun automatico(negozio: String): Boolean = prefs.getBoolean("auto_" + Conti.chiave(negozio), false)
    fun automatico(negozio: String, si: Boolean) = prefs.edit().putBoolean("auto_" + Conti.chiave(negozio), si).apply()

    /** Le fonti, tutte spente di base (tavola BilancioFamiglia, «Fonti»). */
    enum class Fonte { Notifiche, Sms, Email, Scontrini }
    fun accesa(f: Fonte): Boolean = prefs.getBoolean("fonte_" + f.name, false)
    fun accendi(f: Fonte, on: Boolean) = prefs.edit().putBoolean("fonte_" + f.name, on).apply()

    /** I pacchetti delle app di banche e pagamenti di cui si leggono le notifiche (solo questi). */
    fun mittenti(): Set<String> = prefs.getStringSet("mittenti", null) ?: MITTENTI
    fun mittenti(s: Set<String>) = prefs.edit().putStringSet("mittenti", s).apply()

    /** Il tipo di grafico scelto (Torta, Barre, Linee, Aree, Tabella): resta per tutte le viste. */
    var grafico: String
        get() = prefs.getString("grafico", "Torta") ?: "Torta"
        set(v) { prefs.edit().putString("grafico", v).apply() }

    /** Il movimento proposto dalla notifica e non ancora deciso (uno solo: l'ultimo). */
    fun inAttesa(): Movimento? = prefs.getString("attesa", null)?.let { runCatching { leggi(JSONObject(it)) }.getOrNull() }
    fun inAttesa(m: Movimento?) {
        if (m == null) { prefs.edit().remove("attesa").apply(); return }
        prefs.edit().putString("attesa", JSONObject().put("id", m.id).put("g", m.giorno.toString()).put("c", m.centesimi).put("k", m.categoria.name)
            .put("d", m.descrizione).put("f", m.fonte).put("fam", m.famiglia).put("ric", m.ricorrente).toString()).apply()
    }

    companion object {
        /** Le app più usate in Italia per banca e pagamenti; l'utente ne aggiunge altre dalla schermata «Fonti». */
        val MITTENTI = setOf(
            "com.latuabancaperandroid", "it.bnl.apps.banking", "com.unicredit", "it.fineco.mobile", "posteitaliane.posteapp.appbpol",
            "posteitaliane.posteapp.apppostepay", "com.paypal.android.p2pmobile", "com.satispay.customer", "com.revolut.revolut",
            "de.number26.android", "it.hype.app", "com.bancobpm.mobile", "it.bper.mobile", "com.mediolanum.android", "it.ingdirect.app",
        )
    }
}
