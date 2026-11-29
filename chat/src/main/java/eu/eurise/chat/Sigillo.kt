package eu.eurise.chat

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lo stato della stanza «sigillato» (sicurezza, 29 novembre 2026). In Matrix lo stato della stanza **non è cifrato**: il
 * server lo legge. Le funzioni di Eurise che ci tengono dati (scadenze di casa, farmaci, menu, elenchi, faccende, riunioni,
 * decisioni, assenza, orari, agenda, viaggio, regalo…: i tipi `eu.eurise.*`) nelle stanze cifrate ora ne cifrano il
 * contenuto con la sessione Megolm della stanza, come un messaggio, prima di mandarlo: al server arriva solo
 * `{"eu.eurise.sealed": <cifrato>}`. All'arrivo si decifra con la stessa chiave dei messaggi (e solo se il tipo cifrato
 * è quello dello stato e il mittente è chi l'ha cifrato). Gli stati standard (nome, membri, posizione dal vivo, fissati)
 * restano come li vogliono gli altri programmi Matrix. Chi entra dopo legge uno stato dal salvataggio successivo.
 */
object Sigillo {
    const val KEY = "eu.eurise.sealed"

    fun daSigillare(type: String) = type.startsWith("eu.eurise.")

    fun sigillato(content: JSONObject?) = content?.has(KEY) == true

    suspend fun sigilla(cr: ChatCrypto, c: ChatClient, roomId: String, type: String, content: JSONObject): JSONObject =
        JSONObject().put(KEY, cr.encrypt(c, roomId, c.joinedMembers(roomId), type, content))

    /** Il contenuto in chiaro di uno stato sigillato [e], o null (chiave non ancora arrivata, tipo diverso, falso). */
    suspend fun apri(cr: ChatCrypto, roomId: String, e: JSONObject): JSONObject? {
        val sealed = e.optJSONObject("content")?.optJSONObject(KEY) ?: return null
        val finto = JSONObject().put("type", "m.room.encrypted").put("event_id", e.optString("event_id"))
            .put("sender", e.optString("sender")).put("origin_server_ts", e.optLong("origin_server_ts"))
            .put("room_id", roomId).put("content", sealed)
        val clear = cr.decrypt(finto, roomId) ?: return null
        if (clear.optString("type") != e.optString("type")) return null
        return clear.optJSONObject("content")
    }

    /**
     * Scrive uno stato: sigillato se il tipo è di Eurise e la stanza è cifrata ([cifrata]); se serve sigillare e la
     * cifratura non c'è, non parte nulla (eccezione): mai in chiaro in una stanza cifrata.
     */
    suspend fun scrivi(c: ChatClient, cr: ChatCrypto?, cifrata: Boolean, roomId: String, type: String, content: JSONObject, key: String = ""): String {
        val body = if (daSigillare(type) && cifrata) sigilla(cr ?: error("crypto"), c, roomId, type, content) else content
        return c.setState(roomId, type, body, key)
    }
}

/**
 * Gli stati da scrivere quando la Chat non è aperta (la dose presa per SMS dal lavoro dei farmaci): partono dalla Chat
 * aperta su quell'account o da [SigilloWorker], sempre sigillati se la stanza è cifrata.
 */
object SigilloCoda {
    private const val PREFS = "chat_sigillo"

    data class Voce(val account: Account, val roomId: String, val type: String, val key: String, val content: JSONObject)

    @Synchronized
    fun metti(ctx: Context, v: Voce) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val a = runCatching { JSONArray(p.getString("coda", "[]")) }.getOrDefault(JSONArray())
        // Dello stesso stato vale solo l'ultimo.
        val nuovo = JSONArray()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            if (!(o.optString("a") == v.account.name && o.optString("r") == v.roomId && o.optString("t") == v.type && o.optString("k") == v.key)) nuovo.put(o)
        }
        nuovo.put(JSONObject().put("a", v.account.name).put("r", v.roomId).put("t", v.type).put("k", v.key).put("c", v.content))
        p.edit().putString("coda", nuovo.toString()).apply()
    }

    /** Toglie dalla coda e restituisce gli stati di [account]. */
    @Synchronized
    fun prendi(ctx: Context, account: Account): List<Voce> {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val a = runCatching { JSONArray(p.getString("coda", "[]")) }.getOrDefault(JSONArray())
        val miei = ArrayList<Voce>(); val resto = JSONArray()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            if (o.optString("a") == account.name) runCatching {
                miei += Voce(account, o.getString("r"), o.getString("t"), o.optString("k"), o.getJSONObject("c"))
            } else resto.put(o)
        }
        if (miei.isNotEmpty()) p.edit().putString("coda", resto.toString()).apply()
        return miei
    }

    fun vuota(ctx: Context, account: Account): Boolean =
        !ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("coda", "[]").orEmpty().contains("\"a\":\"${account.name}\"")
}

class SigilloWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        var riprova = false
        for (account in Account.entries) {
            if (SigilloCoda.vuota(ctx, account)) continue
            // La Chat aperta su questo account li manda lei, con le sue chiavi.
            if (ChatModel.active && ChatAccounts.active(ctx) == account) continue
            val session = SessionStore(ctx, account).load() ?: continue
            val c = ChatClient(session)
            val voci = SigilloCoda.prendi(ctx, account)
            val cr = runCatching { ChatCrypto(ctx, session) }.getOrNull()
            try {
                voci.forEach { v ->
                    val cifrata = runCatching { c.get("/_matrix/client/v3/rooms/${ChatClient.enc(v.roomId)}/state/m.room.encryption").has("algorithm") }
                        .getOrElse { e -> if (e is MatrixException && e.status == 404) false else throw e }
                    Sigillo.scrivi(c, cr, cifrata, v.roomId, v.type, v.content, v.key)
                }
            } catch (_: Exception) {
                voci.forEach { SigilloCoda.metti(ctx, it) }
                riprova = true
            } finally {
                cr?.let { runCatching { it.flush(c) } }
            }
        }
        return if (riprova) Result.retry() else Result.success()
    }

    companion object {
        fun schedule(ctx: Context) {
            val r = OneTimeWorkRequestBuilder<SigilloWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            WorkManager.getInstance(ctx).enqueueUniqueWork("eurise-chat-sigillo", ExistingWorkPolicy.APPEND_OR_REPLACE, r)
        }
    }
}
