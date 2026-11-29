package eu.eurise.core.contacts

/**
 * I controlli dei dati fiscali italiani mentre si scrivono (tavola RubNuovo): codice fiscale delle persone (16 caratteri,
 * con il carattere di controllo) e partita IVA (11 cifre, con la cifra di controllo; «IT» davanti si accetta). Tutto sul
 * telefono, nessun servizio. Senza Android: si provano in `FiscaleTest`.
 */
object Fiscale {
    enum class Esito { Vuoto, Valido, NonValido }

    private val DISPARI = intArrayOf(1, 0, 5, 7, 9, 13, 15, 17, 19, 21, 2, 4, 18, 20, 11, 3, 6, 8, 12, 14, 16, 10, 22, 25, 24, 23)

    /** Il codice fiscale ripulito: maiuscolo, senza spazi. */
    fun pulisciCf(cf: String): String = cf.filter { !it.isWhitespace() }.uppercase()

    /** La partita IVA ripulita: solo le 11 cifre (senza «IT» e senza spazi). */
    fun pulisciIva(iva: String): String = iva.filter { !it.isWhitespace() }.uppercase().removePrefix("IT")

    fun codiceFiscale(cf: String): Esito {
        val c = pulisciCf(cf)
        if (c.isEmpty()) return Esito.Vuoto
        // Le società hanno come codice fiscale la partita IVA.
        if (c.length == 11 && c.all(Char::isDigit)) return partitaIva(c)
        if (c.length != 16 || !c.all { it in 'A'..'Z' || it in '0'..'9' }) return Esito.NonValido
        var somma = 0
        for (i in 0 until 15) {
            val ch = c[i]
            val v = if (ch.isDigit()) ch - '0' else ch - 'A'
            somma += if (i % 2 == 0) DISPARI[v] else v
        }
        return if ('A' + somma % 26 == c[15]) Esito.Valido else Esito.NonValido
    }

    fun partitaIva(iva: String): Esito {
        val p = pulisciIva(iva)
        if (p.isEmpty()) return Esito.Vuoto
        if (p.length != 11 || !p.all(Char::isDigit)) return Esito.NonValido
        var somma = 0
        for (i in 0 until 10) {
            var d = p[i] - '0'
            if (i % 2 == 1) { d *= 2; if (d > 9) d -= 9 }
            somma += d
        }
        return if ((10 - somma % 10) % 10 == p[10] - '0') Esito.Valido else Esito.NonValido
    }

    /**
     * Una posta certificata riconosciuta dall'indirizzo (pec.it, legalmail.it, pec.ordine…, postacert…), per proporre
     * l'etichetta «PEC» da sola. Si può sempre cambiare a mano.
     */
    fun sembraPec(email: String): Boolean {
        val dominio = email.substringAfter('@', "").lowercase()
        if (dominio.isEmpty()) return false
        val parti = dominio.split('.')
        return "pec" in parti || dominio.startsWith("legalmail.") || dominio.contains("postacert") || dominio.startsWith("cert.")
    }
}
