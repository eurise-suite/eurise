package eu.eurise.messages.data

import java.net.URLDecoder

/**
 * Un indirizzo `sms:`, `smsto:`, `mms:` o `mmsto:` (link di una pagina web, «Scrivi un SMS» di un'altra app): destinatari
 * e testo già scritto. Sono indirizzi opachi (`sms:123?body=ciao`), su cui `Uri.getQueryParameter` lancia
 * un'eccezione e chiudeva Messaggi (1 dicembre 2026): qui si leggono a mano, e un indirizzo storto dà solo meno dati.
 */
data class SmsLink(val to: List<String>, val body: String) {
    companion object {
        private val SCHEMI = setOf("sms", "smsto", "mms", "mmsto")
        /** Limiti per un link scritto da altri: il testo si vede e si può cambiare prima di inviare, ma non all'infinito. */
        private const val MAX_DESTINATARI = 20
        private const val MAX_TESTO = 5_000

        /** [schema] e [resto] come da `Uri.getScheme()` e `Uri.getEncodedSchemeSpecificPart()`; null se non è un SMS. */
        fun leggi(schema: String?, resto: String?): SmsLink? {
            if (schema?.lowercase() !in SCHEMI) return null
            val r = resto.orEmpty().removePrefix("//")
            val numeri = r.substringBefore('?')
            val domanda = r.substringAfter('?', "")
            val to = numeri.split(',', ';').map { decodifica(it).trim() }.filter { it.isNotEmpty() }.take(MAX_DESTINATARI)
            val body = domanda.split('&').firstNotNullOfOrNull { p ->
                val k = p.substringBefore('=')
                if (k.equals("body", ignoreCase = true)) decodifica(p.substringAfter('=', "")) else null
            }.orEmpty().take(MAX_TESTO)
            return SmsLink(to, body)
        }

        /** Le sequenze `%xx`; il `+` resta un più (nei numeri è il prefisso internazionale). */
        private fun decodifica(s: String): String =
            runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)
    }
}
