package eu.eurise.mail

/**
 * Firme per casella e «Rispondi come» (tavola MailRispondiFirme, approvata il 3 dicembre 2026). Senza Android: si prova
 * con i test. Le firme sono solo testo (un'immagine presa dal web direbbe a un server quando chi riceve apre l'email),
 * stanno nel file delle caselle sul telefono e nel backup cifrato.
 */
object Firme {
    /** Dove va il nome di chi risponde, in una casella condivisa (la segreteria). */
    const val NOME = "{nome}"

    /** Il separatore delle firme (RFC 3676): i programmi di posta lo riconoscono e non lo citano nelle risposte. */
    private const val SEPARATORE = "-- "

    /**
     * La firma da mettere: breve nelle risposte (se c'è, altrimenti la completa), completa nelle email nuove. Con
     * [Account.replier] il nome di chi risponde ([mioNome]) va al posto di [NOME], o in cima se la firma non lo ha.
     */
    fun testo(a: Account, risposta: Boolean, mioNome: String): String {
        val base = (if (risposta) a.shortSignature.ifBlank { a.signature } else a.signature).trim()
        val nome = mioNome.trim()
        val conNome = when {
            !a.replier -> base.replace(NOME, nome)
            nome.isEmpty() -> base.replace(NOME, "").trim()
            NOME in base -> base.replace(NOME, nome)
            base.isEmpty() -> nome
            else -> nome + "\n" + base
        }
        return conNome.lines().joinToString("\n") { it.trimEnd() }.trim()
    }

    /**
     * Il testo da inviare: [body] con la firma sotto il separatore; senza firma resta com'è. In una risposta o in un
     * inoltro la firma va sopra la citazione ([MailText.quote]: la riga «Nome (data):» e poi le righe «> …» fino in fondo).
     */
    fun conFirma(body: String, firma: String): String {
        if (firma.isBlank()) return body
        val blocco = SEPARATORE + "\n" + firma.trim()
        val righe = body.lines()
        var q = righe.size
        while (q > 0 && righe[q - 1].startsWith(">")) q--
        val citazione = q < righe.size && q >= 1 && righe[q - 1].trimEnd().endsWith(":")
        if (!citazione) return body.trimEnd() + "\n\n" + blocco
        val sopra = righe.subList(0, q - 1).joinToString("\n").trimEnd()
        val sotto = righe.subList(q - 1, righe.size).joinToString("\n")
        return (if (sopra.isEmpty()) "" else sopra + "\n\n") + blocco + "\n\n" + sotto
    }

    /**
     * Chi ha firmato una risposta: la prima riga dopo l'ultimo separatore, se c'è (le risposte mandate da Eurise con
     * «chi risponde nella firma» cominciano con il nome). Al più 60 caratteri.
     */
    fun chiDallaFirma(testo: String): String? {
        val righe = testo.replace("\r\n", "\n").lines()
        val i = righe.indexOfLast { it == SEPARATORE || it == "--" }
        if (i < 0) return null
        return righe.drop(i + 1).firstOrNull { it.isNotBlank() }?.trim()?.take(60)
    }
}
