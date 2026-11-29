package eu.eurise.mail

import android.content.Context
import eu.eurise.core.bilancio.LettoreEmail
import eu.eurise.core.suite.BilancioContract
import java.time.Instant
import java.time.ZoneId

/**
 * Bilancio, fonte «Email» (tavola BilancioFamiglia, spenta di base nell'app Eurise): tra le email nuove, quelle che
 * dall'oggetto sembrano bollette, fatture o ricevute si leggono **sul telefono e senza segnarle come lette**; se c'è un
 * importo chiaro, all'app Eurise vanno solo importo, negozio e data, e lei chiede «Aggiungo al bilancio?». Con la fonte
 * spenta non si apre nessuna email.
 */
object MailBilancio {
    private const val MAX = 5

    fun offer(ctx: Context, client: MailClient, fresh: List<Summary>) {
        val candidate = fresh.filter { LettoreEmail.candidata(it.subject, it.fromName + " " + it.fromAddress) }.take(MAX)
        if (candidate.isEmpty() || !BilancioContract.emailOn(ctx)) return
        candidate.forEach { s ->
            val text = runCatching { client.peekText(s.uid) }.getOrNull() ?: return@forEach
            val l = LettoreEmail.leggi(s.fromName, s.fromAddress, s.subject, text) ?: return@forEach
            val day = Instant.ofEpochMilli(s.date).atZone(ZoneId.systemDefault()).toLocalDate().toString()
            BilancioContract.propose(ctx, l.centesimi, l.negozio, day)
        }
    }
}
