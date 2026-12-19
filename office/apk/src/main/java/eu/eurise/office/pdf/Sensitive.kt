package eu.eurise.office.pdf

import eu.eurise.core.suite.Sensibili

/** Un codice fiscale o un IBAN trovato nel testo di una pagina. */
data class SensitiveHit(val kind: Kind, val start: Int, val end: Int, val text: String) {
    enum class Kind { FiscalCode, Iban }
}

/**
 * Codici fiscali e IBAN, con i controlli delle cifre: ora è un pezzo di [Sensibili] (core/suite, 19 dicembre 2026), che
 * «Prima di condividere» usa per intero con le regole del centro privacy. Resta per chi cerca solo questi due.
 */
object Sensitive {
    fun find(text: String): List<SensitiveHit> =
        Sensibili.cerca(text, Sensibili.Regole(contatti = false)).mapNotNull { t ->
            when (t.tipo) {
                Sensibili.Tipo.CodiceFiscale -> SensitiveHit(SensitiveHit.Kind.FiscalCode, t.start, t.end, t.testo)
                Sensibili.Tipo.Iban -> SensitiveHit(SensitiveHit.Kind.Iban, t.start, t.end, t.testo)
                else -> null
            }
        }

    fun fiscalCheck(code: String) = Sensibili.fiscalCheck(code)
    fun ibanCheck(code: String) = Sensibili.ibanCheck(code)
}
