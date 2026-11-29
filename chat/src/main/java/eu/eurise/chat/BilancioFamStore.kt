package eu.eurise.chat

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import eu.eurise.core.suite.BilancioFamContract as C
import eu.eurise.core.suite.SuiteAccess
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

/**
 * Sul telefono, per il bilancio di famiglia: quale chat di famiglia (una, scelta nella Chat, solo se cifrata), i
 * movimenti visti nei suoi messaggi (gli ultimi 25 mesi), i tetti, i nomi di chi c'è e i messaggi da mandare. Tutto nelle
 * preferenze private della Chat; esce solo come messaggio cifrato nella chat scelta.
 */
object BilancioFamStore {
    private const val PREFS = "chat_bilancio"
    private fun p(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    data class Stanza(val account: Account, val roomId: String, val nome: String)

    fun stanza(ctx: Context): Stanza? = p(ctx).getString("stanza", null)?.split('\n')?.takeIf { it.size == 3 }?.let { (a, r, n) ->
        runCatching { Stanza(Account.valueOf(a), r, n) }.getOrNull()
    }

    /** Sceglie la chat di famiglia: i movimenti di prima (di un'altra chat) si dimenticano. */
    @Synchronized
    fun scegli(ctx: Context, s: Stanza?) {
        val e = p(ctx).edit().remove("voci").remove("tetti").remove("uscita")
        if (s == null) e.remove("stanza") else e.putString("stanza", s.account.name + "\n" + s.roomId + "\n" + s.nome.replace('\n', ' '))
        e.apply()
    }

    fun voci(ctx: Context): List<BilancioFam.Voce> = BilancioFam.decodeAll(p(ctx).getString("voci", null))

    @Synchronized
    fun aggiungi(ctx: Context, nuove: List<BilancioFam.Voce>) {
        if (nuove.isEmpty()) return
        p(ctx).edit().putString("voci", BilancioFam.encodeAll(BilancioFam.unisci(voci(ctx), nuove, LocalDate.now()))).apply()
    }

    fun tetti(ctx: Context): BilancioFam.Tetti = p(ctx).getString("tetti", null)?.let { s ->
        runCatching { val o = JSONObject(s); BilancioFam.tetti(JSONObject().put(BilancioFam.CAPS, o), o.optLong("time")) }.getOrNull()
    } ?: BilancioFam.Tetti(0, emptyMap())

    @Synchronized
    fun tetti(ctx: Context, t: BilancioFam.Tetti) {
        val vecchi = tetti(ctx)
        if (t.time < vecchi.time) return
        val o = BilancioFam.content(t, "").getJSONObject(BilancioFam.CAPS).put("time", t.time)
        p(ctx).edit().putString("tetti", o.toString()).apply()
    }

    fun nomi(ctx: Context): Map<String, String> = runCatching {
        val o = JSONObject(p(ctx).getString("nomi", "{}")!!)
        o.keys().asSequence().associateWith { o.getString(it) }
    }.getOrDefault(emptyMap())

    fun nomi(ctx: Context, n: Map<String, String>) {
        if (n.isNotEmpty() && n != nomi(ctx)) p(ctx).edit().putString("nomi", JSONObject(n).toString()).apply()
    }

    /** I messaggi da mandare (contenuti già pronti), nell'ordine. */
    fun uscita(ctx: Context): List<JSONObject> = runCatching {
        val a = JSONArray(p(ctx).getString("uscita", "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }
    }.getOrDefault(emptyList())

    @Synchronized
    fun metti(ctx: Context, content: JSONObject) {
        val a = JSONArray(p(ctx).getString("uscita", "[]")).put(content)
        p(ctx).edit().putString("uscita", a.toString()).apply()
    }

    @Synchronized
    fun prendi(ctx: Context): List<JSONObject> {
        val l = uscita(ctx)
        p(ctx).edit().remove("uscita").apply()
        return l
    }

    /** I movimenti e i tetti nei messaggi della chat di famiglia (visti da [ChatModel] o da [ChatWorker]). */
    fun raccogli(ctx: Context, account: Account, roomId: String, events: List<Event>) {
        val s = stanza(ctx) ?: return
        if (s.account != account || s.roomId != roomId) return
        val nuove = ArrayList<BilancioFam.Voce>()
        events.forEach { e ->
            if (e.id.startsWith("local:")) return@forEach
            val c = e.data?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return@forEach
            when (c.optString("msgtype")) {
                BilancioFam.MOVE -> BilancioFam.voce(c, e.sender, e.time)?.let(nuove::add)
                BilancioFam.CAPS -> BilancioFam.tetti(c, e.time)?.let { tetti(ctx, it) }
            }
        }
        aggiungi(ctx, nuove)
    }
}

/**
 * La porta del bilancio di famiglia per le Note dell'app Eurise ([C]): solo app della suite. «send» mette il movimento in
 * coda (parte come messaggio cifrato dalla Chat aperta o da [BilancioWorker]); «state» dà il conto del mese.
 */
class BilancioFamProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        if (!SuiteAccess.callerAllowed(ctx)) throw SecurityException("Eurise Chat: solo le app della suite")
        return when (method) {
            C.METHOD_SEND -> Bundle().apply { putBoolean(C.KEY_OK, send(ctx, extras)) }
            C.METHOD_STATE -> state(ctx, extras?.getString(C.EXTRA_MONTH))
            else -> null
        }
    }

    private fun send(ctx: Context, x: Bundle?): Boolean {
        val s = BilancioFamStore.stanza(ctx) ?: return false
        val me = SessionStore(ctx, s.account).userId() ?: return false
        x ?: return false
        val id = x.getString(C.EXTRA_ID).orEmpty().take(80).ifBlank { return false }
        val day = runCatching { LocalDate.parse(x.getString(C.EXTRA_DAY)) }.getOrNull() ?: return false
        val cents = x.getLong(C.EXTRA_CENTS)
        if (kotlin.math.abs(cents) > C.MAX_CENTS) return false
        val v = BilancioFam.Voce(
            id, day, cents, x.getString(C.EXTRA_CATEGORY).orEmpty().take(40), x.getString(C.EXTRA_TEXT).orEmpty().take(C.MAX_TEXT),
            me, System.currentTimeMillis(), x.getBoolean(C.EXTRA_REMOVED),
        )
        BilancioFamStore.metti(ctx, BilancioFam.content(v, BilancioFam.body(v, nomeCategoria(v.categoria))))
        // Si vede subito nel conto; il messaggio vero, quando arriva, è la stessa voce.
        BilancioFamStore.aggiungi(ctx, listOf(v))
        BilancioWorker.schedule(ctx)
        return true
    }

    private fun state(ctx: Context, month: String?): Bundle {
        val s = BilancioFamStore.stanza(ctx) ?: return Bundle().apply { putString(C.KEY_STATE, C.STATE_NONE) }
        val m = runCatching { YearMonth.parse(month) }.getOrNull() ?: YearMonth.now()
        val voci = BilancioFam.correnti(BilancioFamStore.voci(ctx))
        val conto = BilancioFam.conto(voci, m)
        val tetti = BilancioFamStore.tetti(ctx)
        val nomi = BilancioFamStore.nomi(ctx)
        fun nome(id: String) = nomi[id] ?: Matrix.localpart(id)
        val cat = (conto.perCategoria.keys + tetti.perCategoria.keys).distinct().sortedByDescending { conto.perCategoria[it] ?: 0 }
        val ultime = voci.filter { YearMonth.from(it.giorno) == m }.take(C.MAX_ITEMS)
        val anno = BilancioFam.anno(voci, m)
        return Bundle().apply {
            putString(C.KEY_STATE, C.STATE_OK)
            putString(C.KEY_ROOM, s.nome)
            putLong(C.KEY_IN, conto.entrate); putLong(C.KEY_OUT, conto.uscite); putLong(C.KEY_CAP, tetti.mese)
            putStringArray(C.KEY_CAT, cat.toTypedArray())
            putLongArray(C.KEY_CAT_OUT, cat.map { conto.perCategoria[it] ?: 0 }.toLongArray())
            putLongArray(C.KEY_CAT_CAP, cat.map { tetti.perCategoria[it] ?: 0 }.toLongArray())
            val chi = conto.perPersona.entries.sortedByDescending { it.value }
            putStringArray(C.KEY_WHO, chi.map { nome(it.key) }.toTypedArray())
            putLongArray(C.KEY_WHO_OUT, chi.map { it.value }.toLongArray())
            putStringArray(C.KEY_I_DAY, ultime.map { it.giorno.toString() }.toTypedArray())
            putLongArray(C.KEY_I_CENTS, ultime.map { it.centesimi }.toLongArray())
            putStringArray(C.KEY_I_CAT, ultime.map { it.categoria }.toTypedArray())
            putStringArray(C.KEY_I_TEXT, ultime.map { it.descrizione }.toTypedArray())
            putStringArray(C.KEY_I_WHO, ultime.map { nome(it.chi) }.toTypedArray())
            putLongArray(C.KEY_Y_OUT, anno.map { it.uscite }.toLongArray())
            putLongArray(C.KEY_Y_IN, anno.map { it.entrate }.toLongArray())
        }
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0

    companion object {
        /** Il nome italiano delle categorie del Bilancio (le stesse di `core:bilancio`), per la frase leggibile del messaggio. */
        fun nomeCategoria(k: String): String = when (k) {
            "CasaMutuo" -> "Casa e mutuo"; "Spesa" -> "Spesa"; "Auto" -> "Auto"; "Bollette" -> "Bollette"; "Tasse" -> "Tasse"
            "Assicurazioni" -> "Assicurazioni"; "Salute" -> "Salute"; "Svago" -> "Svago"; "AltreUscite" -> "Altre uscite"
            "Stipendio" -> "Stipendio"; "Rimborsi" -> "Rimborsi"; "AltreEntrate" -> "Altre entrate"; else -> k
        }
    }
}

/**
 * Manda i movimenti in coda, cifrati, nella chat di famiglia. Se la Chat è aperta su quell'account li manda lei (tiene lei
 * le chiavi); se la chat non è cifrata non parte nulla e la coda si svuota (il bilancio non esce mai in chiaro).
 */
class BilancioWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val s = BilancioFamStore.stanza(ctx) ?: return Result.success()
        if (ChatModel.active && ChatAccounts.active(ctx) == s.account) return Result.success()
        val session = SessionStore(ctx, s.account).load() ?: return Result.success()
        val client = ChatClient(session)
        val cifrata = runCatching { client.get("/_matrix/client/v3/rooms/${ChatClient.enc(s.roomId)}/state/m.room.encryption").has("algorithm") }
            .getOrElse { e -> if (e is MatrixException && e.status == 404) false else return Result.retry() }
        val coda = BilancioFamStore.prendi(ctx)
        if (!cifrata || coda.isEmpty()) return Result.success()
        val crypto = runCatching { ChatCrypto(ctx, session) }.getOrNull() ?: run { coda.forEach { BilancioFamStore.metti(ctx, it) }; return Result.retry() }
        var resto = coda
        try {
            for (c in coda) {
                client.sendEncrypted(s.roomId, crypto.encrypt(client, s.roomId, client.joinedMembers(s.roomId), "m.room.message", c))
                resto = resto.drop(1)
            }
        } catch (_: Exception) {
            resto.forEach { BilancioFamStore.metti(ctx, it) }
            return Result.retry()
        } finally {
            runCatching { crypto.flush(client) }
        }
        return Result.success()
    }

    companion object {
        private const val WORK = "eurise-chat-bilancio"
        fun schedule(ctx: Context) {
            val r = OneTimeWorkRequestBuilder<BilancioWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            WorkManager.getInstance(ctx).enqueueUniqueWork(WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, r)
        }
    }
}
