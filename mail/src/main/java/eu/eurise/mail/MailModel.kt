package eu.eurise.mail

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import eu.eurise.core.studio.Channel
import eu.eurise.core.studio.StudioContract
import org.json.JSONArray
import org.json.JSONObject

/** Esito del collegamento di una casella. */
sealed interface LinkResult {
    data class Done(val account: Account) : LinkResult
    data class Failed(val reason: Int) : LinkResult
}

/**
 * Lo stato di Email: caselle, posta di tutte le caselle in una (dalla cache sul telefono, poi aggiornata), messaggio
 * aperto. Le operazioni di rete vanno su [Dispatchers.IO].
 */
class MailModel(private val context: Context, private val scope: CoroutineScope) {
    private val store = AccountStore(context)
    private val prefs = context.getSharedPreferences("mail", Context.MODE_PRIVATE)

    val accounts = mutableStateListOf<Account>().apply { addAll(store.load()) }
    val messages = mutableStateListOf<Summary>()
    var refreshing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var opened by mutableStateOf<Opened?>(null)
        private set
    var opening by mutableStateOf(false)
        private set
    /** I pazienti dello Studio (nella Chat), per riconoscerli: vuoto con lo Studio spento o senza la Chat. */
    var studio by mutableStateOf(StudioContract.Known(emptySet(), emptySet()))
        private set
    /** Il paziente del messaggio aperto, se lo è. */
    var openedPatient by mutableStateOf<String?>(null)
        private set
    /** Immagini remote: bloccate (tavola MailCaselle: «Blocca chi spia l'apertura»). */
    var blockImages by mutableStateOf(prefs.getBoolean("block_images", true))
        private set

    init {
        messages.addAll(accounts.flatMap { readCache(it.id) }.sortedByDescending { it.date })
    }

    @JvmName("changeBlockImages") fun setBlockImages(on: Boolean) {
        blockImages = on
        prefs.edit().putBoolean("block_images", on).apply()
    }

    // --- Rispondi come e firme (tavola MailRispondiFirme, 3 dicembre 2026) ---

    /** Il tuo nome nelle firme delle caselle condivise; di base quello della prima casella non condivisa. */
    var myName by mutableStateOf(prefs.getString("my_name", null) ?: "")
        private set

    fun nameForSignatures(): String = myName.ifBlank { accounts.firstOrNull { !it.replier && it.name.isNotBlank() }?.name.orEmpty() }

    @JvmName("changeMyName") fun setMyName(name: String) {
        myName = name.take(80)
        prefs.edit().putString("my_name", myName).apply()
    }

    /** Rispondere: dalla casella a cui è arrivata (di base) o chiedere ogni volta. */
    var replyAsk by mutableStateOf(prefs.getBoolean("reply_ask", false))
        private set

    @JvmName("changeReplyAsk") fun setReplyAsk(on: Boolean) {
        replyAsk = on
        prefs.edit().putBoolean("reply_ask", on).apply()
    }

    /** Salva nome, firme e scelte di una casella (la password non cambia). */
    fun saveAccount(a: Account) {
        val i = accounts.indexOfFirst { it.id == a.id }
        if (i < 0) return
        accounts[i] = a.copy(signature = a.signature.take(MAX_FIRMA), shortSignature = a.shortSignature.take(MAX_FIRMA), name = a.name.take(120))
        store.save(accounts.toList())
    }

    /** C'è già una risposta al messaggio [messageId] nella casella [a]? ([MailClient.replyIn]). Null se no o se non si sa. */
    fun alreadyAnswered(a: Account, messageId: String, done: (MailClient.Reply?) -> Unit) {
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { MailClient(a).replyIn(messageId) }.getOrNull() }
            done(r)
        }
    }

    private fun cacheFile(id: String) = MailCache.file(context, id)

    private fun readCache(id: String): List<Summary> = MailCache.read(context, id)

    private fun writeCache(id: String, list: List<Summary>) {
        val a = JSONArray()
        list.forEach { m ->
            a.put(JSONObject().put("uid", m.uid).put("fn", m.fromName).put("fa", m.fromAddress).put("s", m.subject).put("d", m.date)
                .put("seen", m.seen).put("k", m.kind.name).put("ans", m.answered))
        }
        runCatching { cacheFile(id).writeText(a.toString()) }
    }

    /** Aggiorna la posta di tutte le caselle. */
    fun refresh() {
        if (refreshing || accounts.isEmpty()) return
        refreshing = true
        error = null
        scope.launch {
            val failures = mutableListOf<String>()
            val all = accounts.toList().flatMap { a ->
                withContext(Dispatchers.IO) {
                    runCatching { MailClient(a).latest() }
                        .onSuccess { list -> writeCache(a.id, list); SyncWorker.remember(context, a.id, list.maxOfOrNull { it.uid } ?: 0L) }
                        .onFailure { failures += a.label }
                        .getOrElse { readCache(a.id) }
                }
            }
            messages.clear()
            messages.addAll(all.sortedByDescending { it.date })
            refreshBalls()
            refreshApprovals()
            refreshCards()
            checkWatches()
            refreshing = false
            studio = withContext(Dispatchers.IO) { StudioContract.known(context).also { offerToStudio(context, it, all) } }
            if (failures.isNotEmpty()) error = context.getString(R.string.ml_refresh_failed, failures.joinToString(", "))
        }
    }

    fun account(id: String) = accounts.firstOrNull { it.id == id }

    // --- Passa la palla (tavola InsPalla) ---

    private val ballPrefs get() = context.getSharedPreferences("mail_balls", Context.MODE_PRIVATE)
    /** Le palle passate per email, sul telefono; fatte quando il collega risponde sullo stesso oggetto. */
    var balls by mutableStateOf(MailBalls.decode(ballPrefs.getString("list", null)))
        private set

    private fun saveBalls(list: List<MailBalls.Ball>) { balls = list; ballPrefs.edit().putString("list", MailBalls.encode(list)).apply() }

    fun refreshBalls() { val next = MailBalls.update(balls, messages); if (next != balls) saveBalls(next) }

    /** Inoltra l'email aperta a [to] con la riga sul da farsi in cima, e la segna tra le palle passate. */
    fun passBall(o: Opened, to: String, task: String, copyMe: String?, header: String, done: (Boolean) -> Unit) {
        val from = account(o.summary.accountId) ?: accounts.firstOrNull() ?: return done(false)
        val subject = MailText.forwardSubject(o.summary.subject)
        send(from, to.trim(), "", subject, MailBalls.body(task, copyMe, header, o.text), null, emptyList()) { ok ->
            if (ok) saveBalls(balls + MailBalls.Ball("m" + System.nanoTime(), to.trim(), o.summary.subject, task.trim(), System.currentTimeMillis()))
            done(ok)
        }
    }

    fun retakeBall(id: String) = saveBalls(balls.map { if (it.id == id) it.copy(taken = true) else it })

    // --- La stessa scheda in Chat e in Email (tavola InsStessaScheda): Affida, Uscita… per email ---

    /** Le schede mandate per email (anche quelle della Chat), con le risposte lette. */
    var cards by mutableStateOf(CardStore.load(context))
        private set

    private fun reloadCards() { cards = CardStore.load(context) }

    /** Le risposte arrivate alle schede: si aprono una volta e si leggono. */
    fun refreshCards() {
        val inbox = messages.toList()
        val all = accounts.toList()
        scope.launch {
            val changed = withContext(Dispatchers.IO) { runCatching { CardStore.collect(context, all, inbox) }.getOrDefault(false) }
            if (changed || cards.size != CardStore.load(context).size) reloadCards()
        }
    }

    /** Manda la scheda a ognuno degli indirizzi in [to] (separati da virgola), dalla casella [from]. */
    fun sendCard(from: Account, to: String, card: eu.eurise.core.insieme.Scheda.Card, done: (Boolean) -> Unit) {
        val list = to.split(',', ';', ' ', '\n').map { it.trim() }.filter { it.contains('@') }
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { CardStore.send(context, from, card.copy(origin = card.origin.ifEmpty { "mail" }), list) }.getOrDefault(false) }
            reloadCards()
            done(ok)
        }
    }

    /** Gli orari liberi della settimana prossima dal calendario (tavola InsDisponibilitaMail). */
    fun freeSlots(durationMin: Int, done: (List<eu.eurise.core.insieme.Disponibilita.Slot>) -> Unit) {
        scope.launch {
            val zone = java.time.ZoneId.systemDefault()
            val from = eu.eurise.core.insieme.Disponibilita.nextWeek(java.time.LocalDate.now())
            val start = from.atStartOfDay(zone).toInstant().toEpochMilli()
            done(withContext(Dispatchers.IO) {
                eu.eurise.core.insieme.Disponibilita.free(eu.eurise.core.insieme.Agenda.busy(context, start, start + 7 * 86_400_000L), from, 5, durationMin, zone,
                    System.currentTimeMillis())
            })
        }
    }

    /** Gli impegni dei prossimi 14 giorni (tavola InsCondividi). */
    fun upcoming(done: (List<eu.eurise.core.insieme.Agenda.Item>) -> Unit) {
        scope.launch {
            val now = System.currentTimeMillis()
            done(withContext(Dispatchers.IO) { eu.eurise.core.insieme.Agenda.items(context, now, now + 14 * 86_400_000L).filter { !it.allDay }.take(40) })
        }
    }

    /** Le cose da fare della nota (tavola InsRiunione) a ognuno per email, come «Affida»; [people]: (indirizzo, nome). */
    fun assignTasks(from: Account, tasks: List<eu.eurise.core.insieme.Riunione.Task>, title: String, done: (Int) -> Unit) {
        val zone = java.time.ZoneId.systemDefault()
        val fmt = java.time.format.DateTimeFormatter.ofPattern("EEE d", java.util.Locale.getDefault())
        scope.launch {
            val n = withContext(Dispatchers.IO) {
                tasks.filter { it.who != null && it.who != from.email }.count { t ->
                    val card = eu.eurise.core.insieme.Scheda.Card("m" + System.nanoTime(), eu.eurise.core.insieme.Scheda.Kind.Affida, t.text,
                        if (title.isNotBlank()) context.getString(R.string.ml_cd_from_note, title) else "", t.due?.format(fmt).orEmpty(),
                        t.due?.atTime(12, 0)?.atZone(zone)?.toInstant()?.toEpochMilli() ?: 0L, from.name, from.email, origin = "mail")
                    runCatching { CardStore.send(context, from, card, listOf(t.who!!)) }.getOrDefault(false)
                }
            }
            reloadCards()
            done(n)
        }
    }

    /** Una scadenza da un'email (tavola FamScadenze): nelle Attività tre giorni prima. Falso senza l'app Eurise. */
    fun remindBill(title: String, cents: Long, due: java.time.LocalDate): Boolean =
        eu.eurise.core.suite.HubBridge.send(context, BuildConfig.HUB_PACKAGE, BuildConfig.SUITE_PERMISSION, eu.eurise.core.suite.HubBridge.ACTION_TASK,
            title + (if (cents > 0) " · %d,%02d €".format(cents / 100, cents % 100) else ""), due = due.minusDays(3),
            notes = context.getString(R.string.ml_fs_due_note, due.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.getDefault()))))

    /** Ricordamelo (tavola LavRicordami): un'attività con data e ora, il testo e chi l'ha mandata. Falso senza l'app Eurise. */
    fun remindMail(o: Opened, at: java.time.LocalDateTime): Boolean =
        eu.eurise.core.suite.HubBridge.send(context, BuildConfig.HUB_PACKAGE, BuildConfig.SUITE_PERMISSION, eu.eurise.core.suite.HubBridge.ACTION_TASK,
            context.getString(R.string.ml_rm_title, o.summary.fromName.ifBlank { o.summary.fromAddress }, MailBalls.core(o.summary.subject)),
            due = at.toLocalDate(), time = at.toLocalTime(), notes = o.text.take(400))

    private val watchPrefs get() = context.getSharedPreferences("mail_watch", Context.MODE_PRIVATE)

    /** «Se non risponde entro…»: se fino a quel giorno da lui non arriva niente sullo stesso oggetto, diventa un'attività. */
    fun watchReply(o: Opened, by: java.time.LocalDate) =
        wait(o.summary.fromAddress, o.summary.fromName, o.summary.subject, o.summary.date, by)

    // --- Email da lavoro (tavole MailSmart e MailScriviLavoro) ---

    private val waitPrefs get() = context.getSharedPreferences("mail_waiting", Context.MODE_PRIVATE)
    /** Le risposte che aspetti («Aspetti»): da chi, su cosa, da quando; il giorno del promemoria. */
    var waiting by mutableStateOf(MailWork.decode(waitPrefs.getString("list", null)))
        private set
    /** Le email in uscita all'ora giusta. */
    var outbox by mutableStateOf<List<MailOutbox.Item>>(emptyList())
        private set
    /** Il punto del mattino chiuso oggi (epoch day). */
    var digestClosed by mutableStateOf(prefs.getLong("digest_closed", -1L))
        private set
    /** Risposta in un tocco: il testo che aspetta l'email aperta per diventare la bozza della risposta. */
    var quick by mutableStateOf<String?>(null)

    private fun saveWaiting(list: List<MailWork.Waiting>) { waiting = list; waitPrefs.edit().putString("list", MailWork.encode(list)).apply() }

    fun wait(to: String, name: String, subject: String, since: Long, by: java.time.LocalDate) {
        val fresh = MailWork.decode(waitPrefs.getString("list", null))
        saveWaiting(fresh.filterNot { it.to.equals(to, true) && MailBalls.core(it.subject) == MailBalls.core(subject) } +
            MailWork.Waiting("w" + System.nanoTime(), to.trim(), name, subject, since, by.toEpochDay()))
    }

    fun forgetWaiting(id: String) = saveWaiting(waiting.filterNot { it.id == id })

    /** «Ricordamelo domani»: un'attività per domani mattina con chi e cosa; falso senza l'app Eurise. */
    fun remindWaiting(w: MailWork.Waiting): Boolean {
        val at = MailWork.nextMorning(java.time.LocalDateTime.now())
        return eu.eurise.core.suite.HubBridge.send(context, BuildConfig.HUB_PACKAGE, BuildConfig.SUITE_PERMISSION, eu.eurise.core.suite.HubBridge.ACTION_TASK,
            context.getString(R.string.ml_rm_nudge, w.name.ifBlank { w.to }, MailBalls.core(w.subject)), due = at.toLocalDate(), time = at.toLocalTime())
    }

    fun closeDigest() { digestClosed = java.time.LocalDate.now().toEpochDay(); prefs.edit().putLong("digest_closed", digestClosed).apply() }

    fun refreshOutbox() { scope.launch { outbox = withContext(Dispatchers.IO) { MailOutbox.list(context) } } }

    fun cancelOutgoing(id: String) { scope.launch { withContext(Dispatchers.IO) { MailOutbox.cancel(context, id) }; refreshOutbox() } }

    fun sendNow(id: String) { scope.launch { withContext(Dispatchers.IO) { MailOutbox.now(context, id) }; refreshOutbox() } }

    /** Risposta in un tocco: apre l'email; la bozza con [text] in cima nasce appena è aperta (la si rilegge prima di mandarla). */
    fun quickReply(s: Summary, text: String) { quick = text; open(s) }

    /** I promemoria «se non risponde» scaduti senza risposta: nelle Attività, poi via. */
    fun checkWatches() {
        // Le attese: via quelle con risposta; scadute, un'attività una volta sola (restano in «Aspetti»).
        val today0 = java.time.LocalDate.now().toEpochDay()
        val stored = MailWork.decode(waitPrefs.getString("list", null))
        val next = stored.filterNot { MailWork.answered(it, messages) }.map { w ->
            if (!w.nudged && w.by < today0 && eu.eurise.core.suite.HubBridge.send(context, BuildConfig.HUB_PACKAGE, BuildConfig.SUITE_PERMISSION,
                    eu.eurise.core.suite.HubBridge.ACTION_TASK, context.getString(R.string.ml_rm_nudge, w.name.ifBlank { w.to }, MailBalls.core(w.subject)),
                    due = java.time.LocalDate.now())) w.copy(nudged = true) else w
        }
        if (next != waiting) saveWaiting(next)
        refreshOutbox()
        val a = runCatching { org.json.JSONArray(watchPrefs.getString("list", "[]")) }.getOrNull() ?: return
        val today = java.time.LocalDate.now().toEpochDay()
        val keep = org.json.JSONArray()
        for (i in 0 until a.length()) {
            val w = a.optJSONObject(i) ?: continue
            val answered = messages.any { it.fromAddress.equals(w.optString("from"), true) && it.date > w.optLong("since") &&
                MailBalls.core(it.subject) == MailBalls.core(w.optString("subject")) }
            when {
                answered -> {}
                w.optLong("by") < today -> eu.eurise.core.suite.HubBridge.send(context, BuildConfig.HUB_PACKAGE, BuildConfig.SUITE_PERMISSION,
                    eu.eurise.core.suite.HubBridge.ACTION_TASK, context.getString(R.string.ml_rm_nudge, w.optString("name").ifBlank { w.optString("from") },
                        MailBalls.core(w.optString("subject"))), due = java.time.LocalDate.now())
                else -> keep.put(w)
            }
        }
        watchPrefs.edit().putString("list", keep.toString()).apply()
    }

    /** «Sollecita»: la stessa scheda di nuovo a chi non ha risposto. */
    fun remindCard(id: String, done: (Boolean) -> Unit) {
        val s = cards.firstOrNull { it.card.id == id } ?: return
        val from = accounts.firstOrNull { it.email.equals(s.card.fromAddress, true) } ?: accounts.firstOrNull() ?: return done(false)
        val silent = MailCards.silent(s, System.currentTimeMillis())
        if (silent.isEmpty()) return done(true)
        scope.launch {
            val w = eu.eurise.core.insieme.SchedaMail.words(context)
            val ok = withContext(Dispatchers.IO) {
                silent.count { addr -> runCatching { MailClient(from).send(addr, "", MailText.replySubject(s.subject),
                    context.getString(R.string.ml_cd_remind_body) + "\n\n" + eu.eurise.core.insieme.SchedaMail.text(s.card, w), null, emptyList(),
                    eu.eurise.core.insieme.SchedaMail.html(s.card, w, from.email)) }.isSuccess } > 0
            }
            if (ok) { CardStore.update(context) { l -> l.map { if (it.card.id == id) it.copy(sentAt = System.currentTimeMillis()) else it } }; reloadCards() }
            done(ok)
        }
    }

    /** Uscita: «Fissa» la data scelta e lo dice a tutti con un'email. */
    fun fixCard(id: String, option: Int, done: (Boolean) -> Unit) {
        val s = cards.firstOrNull { it.card.id == id } ?: return
        val label = s.card.options.getOrNull(option) ?: return
        val from = accounts.firstOrNull { it.email.equals(s.card.fromAddress, true) } ?: accounts.firstOrNull() ?: return done(false)
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                s.to.count { addr -> runCatching { MailClient(from).send(addr, "", MailText.replySubject(s.subject),
                    context.getString(R.string.ml_cd_fixed_body, s.card.title, label), null) }.isSuccess } > 0
            }
            if (ok) { CardStore.update(context) { l -> l.map { if (it.card.id == id) it.copy(fixed = option) else it } }; reloadCards() }
            done(ok)
        }
    }

    fun closeCard(id: String) { CardStore.update(context) { l -> l.map { if (it.card.id == id) it.copy(closed = true) else it } }; reloadCards() }

    /** Chi riceve una scheda in Eurise risponde con i tasti: le stesse parole dei pulsanti dell'email. */
    fun answerCard(o: Opened, word: String, done: (Boolean) -> Unit) {
        val from = account(o.summary.accountId) ?: return done(false)
        send(from, o.summary.fromAddress, "", MailText.replySubject(o.summary.subject), word + "\n\n" + MailText.quote(o.text, o.summary.fromName + ":"),
            o.messageId, emptyList(), done)
    }

    // --- Persone e ruoli (tavola InsRuoli): dalla Rubrica ---

    var roles by mutableStateOf(emptyList<eu.eurise.core.insieme.Ruoli.Person>())
        private set

    fun loadRoles() { scope.launch { roles = withContext(Dispatchers.IO) { eu.eurise.core.insieme.RuoliContract.all(context) } } }

    fun roleOf(address: String) = eu.eurise.core.insieme.Ruoli.find(roles, address)?.role

    fun setRole(address: String, name: String, role: eu.eurise.core.insieme.Ruoli.Role?, failed: () -> Unit) {
        val existing = eu.eurise.core.insieme.Ruoli.find(roles, address)
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                eu.eurise.core.insieme.RuoliContract.set(context, existing?.key ?: ("mail:" + address.lowercase()), existing?.name ?: name, role, existing?.level,
                    (existing?.addresses.orEmpty() + address).distinct())
            }
            if (!ok) failed()
            roles = withContext(Dispatchers.IO) { eu.eurise.core.insieme.RuoliContract.all(context) }
        }
    }

    // --- Fuori orario (tavola SpaFuoriOrario) ---

    var offRules by mutableStateOf(SyncWorker.rules(context))
        private set

    fun changeOff(r: MailOffHours.Rules) { offRules = r; SyncWorker.setRules(context, r) }

    // --- Approvazioni (tavola LavApprova) ---

    private val approvalPrefs get() = context.getSharedPreferences("mail_approvals", Context.MODE_PRIVATE)
    /** Le richieste di approvazione mandate per email, sul telefono. */
    var approvals by mutableStateOf(MailApprovals.decode(approvalPrefs.getString("list", null)))
        private set

    private fun saveApprovals(list: List<MailApprovals.Request>) { approvals = list; approvalPrefs.edit().putString("list", MailApprovals.encode(list)).apply() }

    /** Manda la richiesta: oggetto «Richiesta di approvazione: …» e in fondo come rispondere. */
    fun askApproval(from: Account, to: String, title: String, text: String, files: List<android.net.Uri>, done: (Boolean) -> Unit) {
        val clean = title.trim()
        send(from, to.trim(), "", MailApprovals.subject(clean), MailApprovals.body(text, context.getString(R.string.ml_ap_howto)), null, files) { ok ->
            if (ok) saveApprovals(approvals + MailApprovals.Request("a" + System.nanoTime(), to.trim(), clean, System.currentTimeMillis()))
            done(ok)
        }
    }

    /** Le risposte arrivate: Eurise le apre e propone il verdetto (da confermare). */
    fun refreshApprovals() {
        val todo = MailApprovals.candidates(approvals, messages)
        if (todo.isEmpty()) return
        scope.launch {
            var next = approvals
            todo.forEach { (r, s) ->
                val a = account(s.accountId) ?: return@forEach
                val text = withContext(Dispatchers.IO) { runCatching { MailClient(a).open(s.uid)?.text }.getOrNull() } ?: return@forEach
                val v = MailApprovals.verdict(text)
                next = next.map { if (it.id == r.id) it.copy(verdict = v?.first ?: it.verdict, note = v?.second ?: it.note, answerUid = s.uid) else it }
            }
            if (next != approvals) saveApprovals(next)
        }
    }

    /** «Conferma»: il verdetto letto dalla risposta diventa definitivo. */
    fun confirmApproval(id: String) = saveApprovals(approvals.map { if (it.id == id) it.copy(confirmed = true) else it })

    fun forgetApproval(id: String) = saveApprovals(approvals.filterNot { it.id == id })

    /** «Sollecita»: un'email gentile sullo stesso oggetto. */
    fun remindApproval(id: String, done: (Boolean) -> Unit) {
        val r = approvals.firstOrNull { it.id == id } ?: return
        val from = accounts.firstOrNull() ?: return done(false)
        send(from, r.to, "", MailText.replySubject(MailApprovals.subject(r.title)), context.getString(R.string.ml_ap_remind_body, r.title) + "\n\n—\n" +
            context.getString(R.string.ml_ap_howto), null, emptyList()) { ok ->
            if (ok) saveApprovals(approvals.map { if (it.id == id) it.copy(sentAt = System.currentTimeMillis()) else it })
            done(ok)
        }
    }

    /** Chi riceve la richiesta in Eurise: Approva o Chiedi modifica rispondono con le parole che l'altro riconosce. */
    fun answerApproval(o: Opened, approve: Boolean, note: String, done: (Boolean) -> Unit) {
        val from = account(o.summary.accountId) ?: return done(false)
        val body = if (approve) context.getString(R.string.ml_ap_ok_body) else note.trim()
        send(from, o.summary.fromAddress, "", MailText.replySubject(o.summary.subject), body + "\n\n" + MailText.quote(o.text, o.summary.fromName + ":"), o.messageId, emptyList(), done)
    }

    fun open(s: Summary) {
        val a = account(s.accountId) ?: return
        opening = true
        opened = null
        scope.launch {
            val o = withContext(Dispatchers.IO) { runCatching { MailClient(a).open(s.uid) }.getOrNull() }
            opening = false
            if (o == null) { error = context.getString(R.string.ml_open_failed); return@launch }
            opened = o
            openedPatient = null
            // Un paziente: il testo intero va allo Studio (la coda aveva solo l'oggetto) e qui compare «Apri nello Studio».
            if (studio.email(s.fromAddress)) openedPatient = withContext(Dispatchers.IO) {
                StudioContract.offer(context, Channel.Email, s.fromAddress, s.subject + "\n" + o.text.take(4000), studioRef(s), s.date)?.patientId
            }
            val i = messages.indexOfFirst { it.accountId == s.accountId && it.uid == s.uid }
            if (i >= 0) messages[i] = messages[i].copy(seen = true)
            writeCache(a.id, messages.filter { it.accountId == a.id })
        }
    }

    fun close() { opened = null; opening = false; openedPatient = null }

    /** Archivia, cestina o segna come spam il messaggio aperto. */
    fun move(s: Summary, target: MailClient.Target, done: (Boolean) -> Unit) = relocate(s, done) { it.move(s.uid, target) }

    /** «Sposta in…»: nella cartella scelta. */
    fun moveTo(s: Summary, folder: String, done: (Boolean) -> Unit) = relocate(s, done) { it.moveTo(s.uid, folder) }

    private fun relocate(s: Summary, done: (Boolean) -> Unit, action: (MailClient) -> Boolean) {
        val a = account(s.accountId) ?: return
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { action(MailClient(a)) }.getOrDefault(false) }
            if (ok) {
                messages.removeAll { it.accountId == s.accountId && it.uid == s.uid }
                writeCache(a.id, messages.filter { it.accountId == a.id })
                opened = null
            }
            done(ok)
        }
    }

    /** Le cartelle della casella del messaggio, per «Sposta in…». */
    fun folders(s: Summary, done: (List<String>) -> Unit) {
        val a = account(s.accountId) ?: return done(emptyList())
        scope.launch {
            done(withContext(Dispatchers.IO) { runCatching { MailClient(a).folders() }.getOrDefault(emptyList()) })
        }
    }

    /** Le email rimandate (tornano da sole all'ora scelta). */
    var snoozed by androidx.compose.runtime.mutableStateOf(MailSnooze.all(context)); private set

    fun snooze(s: Summary, w: MailSnooze.When) {
        MailSnooze.snooze(context, s, MailSnooze.millis(MailSnooze.at(w)))
        snoozed = MailSnooze.all(context)
        close()
    }

    fun unsnooze(key: String) { MailSnooze.wake(context, key); snoozed = MailSnooze.all(context) }

    /** Risultati della ricerca sul server (null = non cercato), per la parola [serverQuery]. */
    var serverResults by androidx.compose.runtime.mutableStateOf<List<Summary>?>(null); private set
    var serverQuery by androidx.compose.runtime.mutableStateOf(""); private set
    var serverSearching by androidx.compose.runtime.mutableStateOf(false); private set

    /** Cerca [q] sul server di ogni casella (posta in arrivo), anche tra le email non scaricate sul telefono. */
    fun searchServer(q: String) {
        serverQuery = q; serverSearching = true; serverResults = null
        scope.launch {
            val found = withContext(Dispatchers.IO) {
                accounts.flatMap { a -> runCatching { MailClient(a).search(q) }.getOrDefault(emptyList()) }
            }.sortedByDescending { it.date }
            if (serverQuery == q) { serverResults = found; serverSearching = false }
        }
    }

    /**
     * Gli allegati dell'email da inoltrare, scaricati in una cartella della cache (si svuota a ogni inoltro): così
     * l'inoltro li porta con sé come le altre app di posta.
     */
    fun forwardAttachments(o: Opened, done: (List<android.net.Uri>) -> Unit) {
        if (o.attachments.isEmpty()) return
        val a = account(o.summary.accountId) ?: return
        scope.launch {
            val files = withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "inoltro").apply { deleteRecursively(); mkdirs() }
                val c = MailClient(a)
                o.attachments.mapNotNull { at -> runCatching { c.attachment(o.summary.uid, at.index, dir) }.getOrNull() }
            }
            done(files.map { android.net.Uri.fromFile(it) })
        }
    }

    fun attachment(s: Summary, index: Int, done: (File?) -> Unit) {
        val a = account(s.accountId) ?: return
        scope.launch {
            val f = withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "allegati").apply { deleteRecursively(); mkdirs() }
                runCatching { MailClient(a).attachment(s.uid, index, dir) }.getOrNull()
            }
            done(f)
        }
    }

    fun send(from: Account, to: String, cc: String, subject: String, body: String, inReplyTo: String?, files: List<android.net.Uri>, done: (Boolean) -> Unit) =
        send(from, to, cc, subject, body, inReplyTo, files, null, 0, "", done)

    /**
     * Manda subito, o all'ora [at] (millisecondi) dalla posta in uscita. Con [waitDays] > 0 la risposta va in «Aspetti» e,
     * se non arriva entro quei giorni, diventa un'attività.
     */
    fun send(from: Account, to: String, cc: String, subject: String, body: String, inReplyTo: String?, files: List<android.net.Uri>,
             at: Long?, waitDays: Int, name: String, done: (Boolean) -> Unit) {
        if (at != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val id = "u" + System.currentTimeMillis()
                        val dir = MailOutbox.attachmentDir(context, id)
                        files.forEachIndexed { i, uri ->
                            val out = File(dir, "%02d-%s".format(i, (displayName(uri) ?: "allegato-${i + 1}").replace('/', '-')))
                            context.contentResolver.openInputStream(uri)!!.use { input -> out.outputStream().use { input.copyTo(it) } }
                        }
                        MailOutbox.schedule(context, MailOutbox.Item(id, from.id, to, cc, subject, body, inReplyTo, at, waitDays, name))
                    }.isSuccess
                }
                refreshOutbox()
                done(ok)
            }
            return
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    // Gli allegati (da File, Office, Galleria…) copiati qui, con il loro nome.
                    val dir = File(context.cacheDir, "da_inviare").apply { deleteRecursively(); mkdirs() }
                    val copies = files.mapIndexed { i, uri ->
                        val name = displayName(uri) ?: "allegato-${i + 1}"
                        val out = File(dir, name.replace('/', '-'))
                        context.contentResolver.openInputStream(uri)!!.use { input -> out.outputStream().use { input.copyTo(it) } }
                        out
                    }
                    MailClient(from).send(to, cc, subject, body, inReplyTo, copies)
                }.isSuccess
            }
            if (ok && waitDays > 0) wait(to.split(',').first().trim(), name, subject, System.currentTimeMillis(), java.time.LocalDate.now().plusDays(waitDays.toLong()))
            done(ok)
        }
    }

    /**
     * Le foto tra gli allegati (JPEG e HEIF: è lì che la fotocamera scrive posizione, seriali e proprietario). Decisione
     * del proprietario (6 dicembre 2026): di base partono originali, come in Gmail e Thunderbird, perché a chi lavora
     * data e luogo di un sopralluogo servono; un pulsante in Scrivi le pulisce ([cleanPhotos]).
     */
    fun photos(files: List<android.net.Uri>, done: (Set<android.net.Uri>) -> Unit) {
        scope.launch {
            done(withContext(Dispatchers.IO) { files.filter { isPhoto(it) }.toSet() })
        }
    }

    private fun isPhoto(uri: android.net.Uri): Boolean {
        val type = runCatching { context.contentResolver.getType(uri) }.getOrNull()?.lowercase()
        if (type != null && type in setOf("image/jpeg", "image/jpg", "image/heic", "image/heif")) return true
        val ext = (displayName(uri) ?: "").substringAfterLast('.', "").lowercase()
        return ext in setOf("jpg", "jpeg", "heic", "heif")
    }

    /**
     * Copie pulite delle foto [files] ([eu.eurise.core.suite.CleanMedia], come Galleria, Fotocamera e Chat): via
     * posizione, numeri di serie, proprietario, identificativo unico; restano data e dati di scatto. Gli originali non si
     * toccano. Restituisce originale → copia, o null se anche una sola non si pulisce (meglio non promettere una foto
     * pulita che non lo è).
     */
    fun cleanPhotos(files: List<android.net.Uri>, done: (Map<android.net.Uri, android.net.Uri>?) -> Unit) {
        scope.launch {
            done(withContext(Dispatchers.IO) {
                runCatching {
                    val root = File(context.cacheDir, "foto-pulite").apply { mkdirs() }
                    // Le copie di ieri non servono più (la bozza è stata mandata o chiusa).
                    root.listFiles().orEmpty().filter { it.lastModified() < System.currentTimeMillis() - 86_400_000L }.forEach { it.deleteRecursively() }
                    files.associateWith { uri ->
                        val dir = File(root, System.nanoTime().toString()).apply { mkdirs() }
                        val name = MailText.fileName(displayName(uri))
                        val copy = File(dir, name)
                        context.contentResolver.openInputStream(uri)!!.use { input -> copy.outputStream().use { input.copyTo(it) } }
                        val out = eu.eurise.core.suite.CleanMedia.image(copy)
                        // Ricodificata in JPEG (HEIF, metadati non riscrivibili): stesso nome, estensione giusta.
                        val final = if (out == copy) copy else File(dir, name.substringBeforeLast('.') + ".jpg").also { out.renameTo(it) }
                        android.net.Uri.fromFile(final)
                    }
                }.getOrNull()
            })
        }
    }

    private fun displayName(uri: android.net.Uri): String? = if (uri.scheme == "file") uri.lastPathSegment else runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')

    // --- Collegare una casella (tavola MailCaselle: «Collega», accedi, approva; server e porte li trova Eurise) ---

    /** Le caselle arrivate dal backup, da ricollegare: indirizzo e nome (i server li ricorda [restoredSettings]). */
    fun restoredAccounts(): List<Pair<String, String>> = restored().map { it.optString("email") to it.optString("name") }

    private fun restored(): List<org.json.JSONObject> = runCatching {
        val a = org.json.JSONArray(java.io.File(context.filesDir, eu.eurise.mail.backup.MailBackupProvider.PENDING).readText())
        (0 until a.length()).map { a.getJSONObject(it) }
    }.getOrDefault(emptyList())

    /** I server e le scelte di una casella arrivata dal backup, per provarli per primi. */
    private fun restoredSettings(address: String): Pair<ServerSettings, Int>? = restored().firstOrNull { it.optString("email").equals(address, ignoreCase = true) }?.let { o ->
        runCatching {
            fun srv(j: org.json.JSONObject) = Server(j.getString("host"), j.getInt("port"), Security.valueOf(j.getString("sec")))
            ServerSettings(srv(o.getJSONObject("imap")), srv(o.getJSONObject("smtp")), o.optString("user").ifBlank { null }) to o.optInt("tint")
        }.getOrNull()
    }

    private fun forgetRestored(address: String) {
        val file = java.io.File(context.filesDir, eu.eurise.mail.backup.MailBackupProvider.PENDING)
        val left = restored().filterNot { it.optString("email").equals(address, ignoreCase = true) }
        if (left.isEmpty()) file.delete() else file.writeText(org.json.JSONArray(left).toString())
    }

    /** Collega: trova i server, prova l'accesso, salva la casella con la password cifrata. */
    fun link(email: String, password: String, name: String, done: (LinkResult) -> Unit) {
        val address = email.trim()
        val domain = Providers.domainOf(address)
        when {
            !Providers.isValidEmail(address) -> return done(LinkResult.Failed(R.string.ml_err_address))
            domain in Providers.NEEDS_OAUTH -> return done(LinkResult.Failed(R.string.ml_err_oauth))
            domain in Providers.CLOSED -> return done(LinkResult.Failed(R.string.ml_err_closed))
            accounts.any { it.email.equals(address, ignoreCase = true) } -> return done(LinkResult.Failed(R.string.ml_err_exists))
        }
        scope.launch {
            val result = withContext<LinkResult>(Dispatchers.IO) {
                val secret = Vault.seal(password)
                val fromBackup = restoredSettings(address)
                // Dominio personale (es. il proprio su Infomaniak): chi riceve la posta lo dice il record MX, chiesto al
                // DNS del telefono e prima di Thunderbird.
                val mx = if (fromBackup == null && Providers.known(address) == null) Mx.hosts(domain) else emptyList()
                if (Providers.closedByMx(mx)) return@withContext LinkResult.Failed(R.string.ml_err_closed)
                val viaMx = Providers.byMx(mx)
                val candidates = buildList {
                    fromBackup?.let { add(it.first) }
                    Providers.known(address)?.let { add(it.settings) }
                    viaMx?.let { add(it.settings) }
                    if (viaMx == null) autoconfig(address)?.let { add(it) }
                    addAll(Providers.guesses(address))
                }.distinct()
                var lastAuth = false
                for (settings in candidates) {
                    val tint = fromBackup?.second ?: ((accounts.size) % ACCOUNT_TINTS.size)
                    val label = Providers.known(address)?.name ?: viaMx?.name ?: domain.substringBefore('.').replaceFirstChar { it.uppercase() }
                    val account = Account(UUID.randomUUID().toString(), address, name.trim(), label, settings, secret, tint)
                    val outcome = runCatching { MailClient(account).check() }
                    if (outcome.isSuccess) return@withContext LinkResult.Done(account)
                    val e = outcome.exceptionOrNull()
                    if (e is javax.mail.AuthenticationFailedException) { lastAuth = true; break }
                }
                LinkResult.Failed(if (lastAuth) R.string.ml_err_password else R.string.ml_err_servers)
            }
            if (result is LinkResult.Done) {
                // Dal backup tornano anche le firme e le scelte della casella.
                val extras = restored().firstOrNull { it.optString("email").equals(address, ignoreCase = true) }
                forgetRestored(address)
                accounts += extras?.let { result.account.withExtras(it) } ?: result.account
                store.save(accounts.toList())
                SyncWorker.schedule(context)
                refresh()
            }
            done(result)
        }
    }

    fun remove(a: Account) {
        accounts.remove(a)
        store.save(accounts.toList())
        messages.removeAll { it.accountId == a.id }
        cacheFile(a.id).delete()
        if (accounts.isEmpty()) SyncWorker.cancel(context)
    }

    /**
     * Le impostazioni pubbliche di Thunderbird per il dominio (riceve solo il dominio, mai l'indirizzo), poi quelle che il
     * dominio pubblica da sé.
     */
    private fun autoconfig(email: String): ServerSettings? {
        val d = Providers.domainOf(email)
        val urls = listOf("https://autoconfig.thunderbird.net/v1.1/$d", "https://autoconfig.$d/mail/config-v1.1.xml")
        for (u in urls) {
            val xml = runCatching {
                val c = URL(u).openConnection() as HttpURLConnection
                c.connectTimeout = 8000
                c.readTimeout = 8000
                c.instanceFollowRedirects = true
                c.setRequestProperty("User-Agent", "EuriseEmail")
                try { if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null } finally { c.disconnect() }
            }.getOrNull() ?: continue
            Providers.parseAutoconfig(xml, email)?.let { return it }
        }
        return null
    }
}

/** Il riferimento di un messaggio nella coda dello Studio. */
internal fun studioRef(m: Summary) = "mail:${m.accountId}:${m.uid}"

/** Le email non lette dei pazienti vanno nella coda dello Studio (con l'oggetto; il testo quando le apri). */
internal fun offerToStudio(context: Context, known: StudioContract.Known, list: List<Summary>) {
    list.filter { !it.seen && known.email(it.fromAddress) }.forEach { m ->
        StudioContract.offer(context, Channel.Email, m.fromAddress, m.subject.ifBlank { "—" }, studioRef(m), m.date)
    }
}

/** La posta ricevuta tenuta sul telefono (solo intestazioni), per l'elenco e per la Chat («Una persona, tutti i canali»). */
object MailCache {
    fun file(context: Context, id: String) = File(context.cacheDir, "posta_$id.json")

    /**
     * Segna come letta un'email chiesta dalla Postazione («casella:uid»): subito nella copia sul telefono, poi nella casella
     * (in un thread a parte: la rete la usa l'app Email, non la Postazione). Falso se la casella non c'è.
     */
    fun markSeen(context: Context, ref: String): Boolean {
        val id = ref.substringBeforeLast(':', "")
        val uid = ref.substringAfterLast(':').toLongOrNull() ?: return false
        val account = AccountStore(context).load().firstOrNull { it.id == id } ?: return false
        val list = read(context, id)
        if (list.none { it.uid == uid }) return false
        write(context, id, list.map { if (it.uid == uid) it.copy(seen = true) else it })
        Thread { runCatching { MailClient(account).markSeen(uid) } }.start()
        return true
    }

    /**
     * L'email «casella:uid» va nel Cestino della casella (come «Elimina» in Email) e sparisce dall'elenco sul telefono
     * solo se lo spostamento riesce; senza rete resta dov'era.
     */
    fun trash(context: Context, ref: String): Boolean {
        val id = ref.substringBeforeLast(':', "")
        val uid = ref.substringAfterLast(':').toLongOrNull() ?: return false
        val account = AccountStore(context).load().firstOrNull { it.id == id } ?: return false
        if (read(context, id).none { it.uid == uid }) return false
        Thread {
            val ok = runCatching { MailClient(account).move(uid, MailClient.Target.Trash) }.getOrDefault(false)
            if (ok) synchronized(this) { write(context, id, read(context, id).filter { it.uid != uid }) }
        }.start()
        return true
    }

    /** Tutte le email da leggere di questi indirizzi diventano lette (la Chat apre il filo di una persona). */
    fun markSeenFrom(context: Context, emails: List<String>): Boolean {
        val wanted = emails.map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        if (wanted.isEmpty()) return false
        var any = false
        AccountStore(context).load().forEach { account ->
            val list = read(context, account.id)
            val uids = list.filter { !it.seen && it.fromAddress.lowercase() in wanted }.map { it.uid }
            if (uids.isEmpty()) return@forEach
            any = true
            write(context, account.id, list.map { if (it.uid in uids) it.copy(seen = true) else it })
            Thread { uids.forEach { uid -> runCatching { MailClient(account).markSeen(uid) } } }.start()
        }
        return any
    }

    fun write(context: Context, id: String, list: List<Summary>) {
        val a = JSONArray()
        list.forEach { m ->
            a.put(JSONObject().put("uid", m.uid).put("fn", m.fromName).put("fa", m.fromAddress).put("s", m.subject).put("d", m.date)
                .put("seen", m.seen).put("k", m.kind.name).put("ans", m.answered))
        }
        runCatching { file(context, id).writeText(a.toString()) }
    }

    fun read(context: Context, id: String): List<Summary> = runCatching {
        val a = JSONArray(file(context, id).readText())
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Summary(
                id, o.getLong("uid"), o.optString("fn"), o.optString("fa"), o.optString("s"), o.getLong("d"),
                o.optBoolean("seen"), runCatching { Kind.valueOf(o.optString("k")) }.getOrDefault(Kind.People), o.optBoolean("ans"),
            )
        }
    }.getOrDefault(emptyList())
}
