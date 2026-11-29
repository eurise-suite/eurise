package eu.eurise.core.contacts

import java.time.LocalDate
import java.time.MonthDay

/**
 * Le date della rubrica come si scrivono a mano: «21/01/1980» o «21/1» (senza l'anno) ↔ come le tiene Android
 * («1980-01-21», «--01-21»). Senza Android: si provano in `DateFieldTest`.
 */
object DateField {
    /** «1980-01-21» → «21/01/1980»; «--01-21» → «21/01»; altrimenti com'è. */
    fun toField(stored: String): String {
        Regex("""^(\d{4})-(\d{2})-(\d{2})""").find(stored)?.let { val (y, m, d) = it.destructured; return "$d/$m/$y" }
        Regex("""^--(\d{2})-(\d{2})""").find(stored)?.let { val (m, d) = it.destructured; return "$d/$m" }
        return stored
    }

    /** «21/1/1980», «21-01-80», «21.1», «21/01» → «1980-01-21» o «--01-21»; null se non è una data vera. */
    fun fromField(text: String): String? {
        val p = text.trim().split('/', '-', '.', ' ').filter { it.isNotEmpty() }
        if (p.size !in 2..3 || p.any { s -> !s.all(Char::isDigit) }) return null
        val d = p[0].toInt(); val m = p[1].toInt()
        if (p.size == 2) return runCatching { MonthDay.of(m, d) }.getOrNull()?.let { "--%02d-%02d".format(m, d) }
        var y = p[2].toInt()
        if (p[2].length == 2) y += if (y > LocalDate.now().year % 100) 1900 else 2000
        return runCatching { LocalDate.of(y, m, d) }.getOrNull()?.toString()
    }

    /** Quanti giorni mancano alla prossima volta (0 = oggi); null se la data non si legge. Il 29 febbraio cade il 28 negli anni normali. */
    fun daysUntil(stored: String, today: LocalDate = LocalDate.now()): Int? {
        val md = Regex("""(\d{2})-(\d{2})$""").find(stored)?.destructured?.let { (m, d) -> runCatching { MonthDay.of(m.toInt(), d.toInt()) }.getOrNull() } ?: return null
        var next = if (md.isValidYear(today.year)) md.atYear(today.year) else LocalDate.of(today.year, 2, 28)
        if (next.isBefore(today)) next = if (md.isValidYear(today.year + 1)) md.atYear(today.year + 1) else LocalDate.of(today.year + 1, 2, 28)
        return java.time.temporal.ChronoUnit.DAYS.between(today, next).toInt()
    }
}
