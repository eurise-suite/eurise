package eu.eurise.core.suite

import java.text.Normalizer

/**
 * «Togli dati personali» (tavole approvate il 19 dicembre 2026): trova nel testo di una foto o di un documento i dati
 * che riconoscono una persona, prima di condividere. Tutto sul telefono, nessun servizio esterno.
 *
 * Trova: i dati della persona presi da «I miei dati» ([Regole.tuoi]: nome e cognome, nascita, indirizzo, codici), i
 * codici fiscali e le partite IVA (con il carattere di controllo), IBAN (modulo 97) e carte (Luhn), telefoni ed email,
 * date di nascita scritte vicino a «nato», «nata», «nascita», indirizzi («via», «piazza»… con il numero), i nomi della
 * rubrica e le parole scelte dalla persona. I controlli delle cifre evitano i falsi allarmi su sigle e numeri qualsiasi.
 */
object Sensibili {
    enum class Tipo { Nome, Nascita, CodiceFiscale, PartitaIva, Iban, Carta, Telefono, Email, Indirizzo, Parola }

    /** Un dato trovato: [start] e [end] nel testo dato a [cerca]; [tuo] se viene da «I miei dati». */
    data class Trovato(val tipo: Tipo, val start: Int, val end: Int, val testo: String, val tuo: Boolean = false)

    /**
     * Cosa cercare. [tuoi]: i dati della persona con il loro tipo (Nome per nome e cognome, Nascita per la data, ecc.).
     * [fiscali]: codici fiscali e partite IVA; [conti]: IBAN e carte; [contatti]: telefoni ed email; [nomi]: i nomi
     * della rubrica (nome e cognome); [parole]: parole o frasi da coprire sempre.
     */
    data class Regole(
        val tuoi: List<Pair<Tipo, String>> = emptyList(),
        val fiscali: Boolean = true,
        val conti: Boolean = true,
        val contatti: Boolean = true,
        val nomi: List<String> = emptyList(),
        val parole: List<String> = emptyList(),
    )

    fun cerca(testo: String, regole: Regole = Regole()): List<Trovato> {
        if (testo.isBlank()) return emptyList()
        val tutti = mutableListOf<Trovato>()
        if (regole.conti) tutti += iban(testo)
        if (regole.fiscali) tutti += codiciFiscali(testo)
        if (regole.conti) tutti += carte(testo)
        if (regole.fiscali) tutti += partiteIva(testo)
        if (regole.contatti) tutti += email(testo)
        for ((tipo, valore) in regole.tuoi) tutti += tuoi(testo, tipo, valore)
        if (regole.contatti) tutti += telefoni(testo)
        tutti += nascite(testo)
        tutti += indirizzi(testo)
        for (n in regole.nomi) tutti += letterale(testo, n, Tipo.Nome, tuo = false, minimo = 5)
        for (p in regole.parole) tutti += letterale(testo, p, Tipo.Parola, tuo = false, minimo = 2)
        // Nell'ordine di sopra vince il primo: un IBAN non diventa anche un telefono, un codice fiscale non un nome.
        val scelti = mutableListOf<Trovato>()
        for (t in tutti) if (scelti.none { it.start < t.end && t.start < it.end }) scelti += t
        return scelti.sortedBy { it.start }
    }

    // ---- codici con controllo

    private val fiscale = Regex("""(?<![A-Za-z0-9])[A-Z]{6}[0-9LMNPQRSTUV]{2}[A-EHLMPR-T][0-9LMNPQRSTUV]{2}[A-Z][0-9LMNPQRSTUV]{3}[A-Z](?![A-Za-z0-9])""", RegexOption.IGNORE_CASE)
    private val ibanRx = Regex("""(?<![A-Za-z0-9])[A-Z]{2}[0-9]{2}(?: ?[A-Z0-9]){11,30}""", RegexOption.IGNORE_CASE)
    private val carta = Regex("""(?<![\d])(?:\d[ -]?){12,18}\d(?![\d])""")
    private val piva = Regex("""(?<![\d])\d{11}(?![\d])""")

    private fun codiciFiscali(t: String) = fiscale.findAll(t).filter { fiscalCheck(it.value.uppercase()) }
        .map { Trovato(Tipo.CodiceFiscale, it.range.first, it.range.last + 1, it.value) }.toList()

    private fun iban(t: String): List<Trovato> = ibanRx.findAll(t).mapNotNull { m ->
        // La corrispondenza può portarsi dietro la parola dopo («… 456 per»): si accorcia finché il controllo torna.
        var v = m.value
        while (v.replace(" ", "").length >= 15 && !ibanCheck(v.replace(" ", "").uppercase())) v = v.dropLast(1).trimEnd()
        if (v.replace(" ", "").length >= 15 && ibanCheck(v.replace(" ", "").uppercase())) Trovato(Tipo.Iban, m.range.first, m.range.first + v.length, v) else null
    }.toList()

    private fun carte(t: String) = carta.findAll(t).filter { m ->
        val d = m.value.filter(Char::isDigit)
        d.length in 13..19 && luhn(d)
    }.map { Trovato(Tipo.Carta, it.range.first, it.range.last + 1, it.value) }.toList()

    private fun partiteIva(t: String) = piva.findAll(t).filter { pivaCheck(it.value) }
        .map { Trovato(Tipo.PartitaIva, it.range.first, it.range.last + 1, it.value) }.toList()

    fun fiscalCheck(code: String): Boolean {
        if (code.length != 16) return false
        val odd = intArrayOf(1, 0, 5, 7, 9, 13, 15, 17, 19, 21, 2, 4, 18, 20, 11, 3, 6, 8, 12, 14, 16, 10, 22, 25, 24, 23)
        var sum = 0
        for (i in 0 until 15) {
            val c = code[i]
            val n = if (c.isDigit()) c - '0' else c - 'A'
            if (n !in 0..25) return false
            sum += if (i % 2 == 0) odd[n] else n
        }
        return code[15] == 'A' + sum % 26
    }

    fun ibanCheck(code: String): Boolean {
        if (code.length < 15 || code.length > 34 || !code.all { it.isLetterOrDigit() } || !code[2].isDigit() || !code[3].isDigit()) return false
        val moved = code.substring(4) + code.substring(0, 4)
        var rest = 0
        for (c in moved) {
            val value = if (c.isDigit()) (c - '0') else (c.uppercaseChar() - 'A' + 10)
            rest = if (value >= 10) (rest * 100 + value) % 97 else (rest * 10 + value) % 97
        }
        return rest == 1
    }

    fun luhn(digits: String): Boolean {
        var sum = 0
        var double = false
        for (i in digits.indices.reversed()) {
            var n = digits[i] - '0'
            if (double) { n *= 2; if (n > 9) n -= 9 }
            sum += n
            double = !double
        }
        return digits.length >= 13 && sum % 10 == 0 && digits.toSet().size > 1
    }

    /** Partita IVA italiana: 11 cifre con l'ultima di controllo (le cifre tutte uguali non valgono). */
    fun pivaCheck(code: String): Boolean {
        if (code.length != 11 || !code.all(Char::isDigit) || code.toSet().size == 1) return false
        var sum = 0
        for (i in 0 until 10) {
            var n = code[i] - '0'
            if (i % 2 == 1) { n *= 2; if (n > 9) n -= 9 }
            sum += n
        }
        return (10 - sum % 10) % 10 == code[10] - '0'
    }

    // ---- contatti

    private val emailRx = Regex("""(?<![\w.+-])[\w.+-]{1,64}@[\w-]{1,63}(?:\.[\w-]{1,63})+""")
    private val telefonoRx = Regex("""(?<![\d+])(?:(?:\+|00)\d{2}[\s.-]?)?(?:3\d{2}|0\d{1,3})(?:[\s./-]?\d){5,8}(?![\d])""")

    private fun email(t: String) = emailRx.findAll(t).map { Trovato(Tipo.Email, it.range.first, it.range.last + 1, it.value) }.toList()

    private fun telefoni(t: String) = telefonoRx.findAll(t).filter { m -> m.value.count(Char::isDigit) in 8..13 && m.value.filter(Char::isDigit).toSet().size >= 3 }
        .map { Trovato(Tipo.Telefono, it.range.first, it.range.last + 1, it.value.trimEnd()) }.toList()

    // ---- date di nascita e indirizzi

    private val mesi = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")
    private val dataRx = Regex("""(?<!\d)(\d{1,2})(?:[./-](\d{1,2})[./-]|\s+(""" + mesi.joinToString("|") + """)\s+)(\d{4}|\d{2})(?!\d)""", RegexOption.IGNORE_CASE)
    private val nascitaVicino = Regex("""(?:nat[oa]|nascita|born|birth|dob)\W{0,3}(?:\p{L}+\W+){0,6}$""", RegexOption.IGNORE_CASE)

    private fun nascite(t: String) = dataRx.findAll(t).filter { m ->
        val prima = t.substring(maxOf(0, m.range.first - 50), m.range.first)
        nascitaVicino.containsMatchIn(prima)
    }.map { Trovato(Tipo.Nascita, it.range.first, it.range.last + 1, it.value) }.toList()

    private val indirizzoRx = Regex(
        """(?<!\p{L})(?:via|viale|v\.le|piazza|p\.zza|p\.za|piazzale|corso|c\.so|largo|vicolo|strada|contrada|località|loc\.|borgo|lungomare|lungotevere)\s+[\p{L}'.]+(?:\s+[\p{L}'.]+){0,4}?,?\s*(?:n\.?\s*)?\d{1,4}(?:\s?[a-zA-Z](?!\p{L}))?(?:/\d{1,3})?""",
        RegexOption.IGNORE_CASE,
    )

    private fun indirizzi(t: String) = indirizzoRx.findAll(t).map { Trovato(Tipo.Indirizzo, it.range.first, it.range.last + 1, it.value) }.toList()

    // ---- dati della persona, nomi e parole

    private fun tuoi(t: String, tipo: Tipo, valore: String): List<Trovato> {
        val v = valore.trim()
        if (v.isEmpty()) return emptyList()
        if (tipo == Tipo.Nascita) {
            val d = leggiData(v) ?: return letterale(t, v, tipo, tuo = true, minimo = 6)
            return dataRx.findAll(t).filter { m ->
                val g = m.groupValues
                val giorno = g[1].toIntOrNull()
                val mese = g[2].toIntOrNull() ?: (mesi.indexOf(g[3].lowercase()) + 1).takeIf { it > 0 }
                val anno = g[4].toIntOrNull()?.let { if (it < 100) (if (it + 2000 > d.third) it + 1900 else it + 2000) else it }
                giorno == d.first && mese == d.second && anno == d.third
            }.map { Trovato(tipo, it.range.first, it.range.last + 1, it.value, tuo = true) }.toList()
        }
        return letterale(t, v, tipo, tuo = true, minimo = if (tipo == Tipo.Nome) 2 else 4)
    }

    /** Giorno, mese e anno da «12/03/1984», «12-03-1984», «1984-03-12» o «12 marzo 1984». */
    fun leggiData(s: String): Triple<Int, Int, Int>? {
        Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""").find(s.trim())?.let { m -> return Triple(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt()) }
        dataRx.find(s.trim())?.let { m ->
            val g = m.groupValues
            val mese = g[2].toIntOrNull() ?: (mesi.indexOf(g[3].lowercase()) + 1)
            val anno = g[4].toInt().let { if (it < 100) it + 1900 else it }
            if (mese in 1..12) return Triple(g[1].toInt(), mese, anno)
        }
        return null
    }

    /**
     * Un valore scritto come lo scrive la persona, trovato anche con spazi, punti o trattini diversi, maiuscole e accenti
     * («Via Saffi 12» trova «VIA SAFFI, 12»; «Mario Rossi» trova «ROSSI MARIO» solo se scritto anche così: i due ordini si
     * cercano entrambi per nome e cognome).
     */
    private fun letterale(t: String, valore: String, tipo: Tipo, tuo: Boolean, minimo: Int): List<Trovato> {
        val pezzi = senzaAccenti(valore).split(Regex("""[^\p{L}\p{N}]+""")).filter { it.isNotEmpty() }
        if (pezzi.isEmpty() || pezzi.sumOf { it.length } < minimo) return emptyList()
        val ordini = if (tipo == Tipo.Nome && pezzi.size == 2) listOf(pezzi, pezzi.reversed()) else listOf(pezzi)
        val base = senzaAccenti(t)
        return ordini.flatMap { p ->
            val rx = Regex("""(?<![\p{L}\p{N}])""" + p.joinToString("""[^\p{L}\p{N}]{0,3}""") { Regex.escape(it) } + """(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
            rx.findAll(base).map { Trovato(tipo, it.range.first, it.range.last + 1, t.substring(it.range.first, it.range.last + 1), tuo) }.toList()
        }
    }

    /** Toglie gli accenti senza cambiare la lunghezza del testo (le posizioni restano quelle dell'originale). */
    fun senzaAccenti(s: String): String = buildString(s.length) {
        for (c in s) {
            val n = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).replace(Regex("""\p{M}+"""), "")
            append(if (n.length == 1) n[0] else c)
        }
    }
}
