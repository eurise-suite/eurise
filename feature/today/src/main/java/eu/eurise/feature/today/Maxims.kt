package eu.eurise.feature.today

import eu.eurise.core.suite.Giorno
import java.time.LocalDate

/** Una massima e chi l'ha detta (con l'opera, dove si sa). */
data class Maxim(val text: String, val author: String)

/**
 * La massima del giorno: la raccolta sta in `core:suite` ([Giorno]), così l'Agenda e la Postazione mostrano la stessa
 * ogni giorno, senza Internet.
 */
object Maxims {
    /** La massima di [date]: cambia ogni giorno e ricomincia dopo l'ultima. */
    fun forDay(date: LocalDate): Maxim = Giorno.massima(date).let { Maxim(it.testo, it.autore) }
}
