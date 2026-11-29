package eu.eurise.core.suite

import java.time.LocalDate
import java.time.MonthDay

/** Una massima e chi l'ha detta (con l'opera, dove si sa). */
data class Massima(val testo: String, val autore: String)

/**
 * La pagina del giorno come nelle vecchie agende, uguale nell'Agenda dell'app Eurise e nella Postazione: la massima del
 * giorno (raccolta piccola dentro l'APK, autori antichi e italiani di pubblico dominio, traduzioni nostre, proverbi;
 * nessuna rete) e i giorni festivi italiani. Logica pura, provata dai test.
 */
object Giorno {
    val massime = listOf(
        Massima("Non è che abbiamo poco tempo: è che ne perdiamo molto.", "Seneca, La brevità della vita"),
        Massima("Mentre si rimanda, la vita passa.", "Seneca, Lettere a Lucilio"),
        Massima("Nessun vento è favorevole per chi non sa a quale porto vuole andare.", "Seneca, Lettere a Lucilio"),
        Massima("Non è povero chi ha poco, ma chi desidera di più.", "Seneca, Lettere a Lucilio"),
        Massima("Mentre insegnano, gli uomini imparano.", "Seneca, Lettere a Lucilio"),
        Massima("Considera ogni giorno come una vita a sé.", "Seneca, Lettere a Lucilio"),
        Massima("Come sono i tuoi pensieri abituali, così sarà la tua mente.", "Marco Aurelio, Pensieri"),
        Massima("Fa' ogni cosa come se fosse l'ultima della tua vita.", "Marco Aurelio, Pensieri"),
        Massima("Il modo migliore di difendersi è non somigliare a chi ti ha fatto torto.", "Marco Aurelio, Pensieri"),
        Massima("Ciò che non giova all'alveare non giova neppure all'ape.", "Marco Aurelio, Pensieri"),
        Massima("Non sono le cose a turbarci, ma i giudizi che diamo delle cose.", "Epitteto, Manuale"),
        Massima("Di alcune cose siamo padroni, di altre no.", "Epitteto, Manuale"),
        Massima("Cogli il giorno, e fidati il meno possibile del domani.", "Orazio, Odi"),
        Massima("Chi ha cominciato è a metà dell'opera.", "Orazio, Epistole"),
        Massima("Finché c'è vita, si dice, c'è speranza.", "Cicerone, Lettere ad Attico"),
        Massima("Possono, perché credono di potere.", "Virgilio, Eneide"),
        Massima("La fortuna aiuta chi osa.", "Virgilio, Eneide"),
        Massima("Il tempo fugge, e non torna.", "Virgilio, Georgiche"),
        Massima("La goccia scava la pietra.", "Ovidio, Epistole dal Ponto"),
        Massima("Fatti non foste a viver come bruti, ma per seguir virtute e canoscenza.", "Dante, Inferno XXVI"),
        Massima("Vien dietro a me, e lascia dir le genti.", "Dante, Purgatorio V"),
        Massima("Sì come una giornata bene spesa dà lieto dormire, così una vita bene usata dà lieto morire.", "Leonardo da Vinci"),
        Massima("Chi poco pensa, molto erra.", "Leonardo da Vinci"),
        Massima("Non si scende due volte nello stesso fiume.", "Eraclito"),
        Massima("Una vita senza ricerca non è degna di essere vissuta.", "Socrate, nell'Apologia di Platone"),
        Massima("È cattivo il piano che non si può cambiare.", "Publilio Siro, Sentenze"),
        Massima("Nessun giorno senza una linea.", "Plinio il Vecchio, sul pittore Apelle"),
        Massima("Sono un uomo: niente di ciò che è umano mi è estraneo.", "Terenzio"),
        Massima("Mente sana in corpo sano.", "Giovenale, Satire"),
        Massima("Abbiamo due orecchie e una bocca sola, per ascoltare più di quanto parliamo.", "Zenone di Cizio"),
        Massima("Possiedi l'argomento: le parole verranno.", "Catone il Vecchio"),
        Massima("Chi va piano va sano e va lontano.", "Proverbio"),
        Massima("Il mattino ha l'oro in bocca.", "Proverbio"),
        Massima("Non rimandare a domani quello che puoi fare oggi.", "Proverbio"),
    )

    /** La massima di [data]: cambia ogni giorno e ricomincia dopo l'ultima. */
    fun massima(data: LocalDate): Massima = massime[Math.floorMod(data.toEpochDay(), massime.size.toLong()).toInt()]

    private val fisse = listOf(
        MonthDay.of(1, 1), MonthDay.of(1, 6), MonthDay.of(4, 25), MonthDay.of(5, 1), MonthDay.of(6, 2),
        MonthDay.of(8, 15), MonthDay.of(11, 1), MonthDay.of(12, 8), MonthDay.of(12, 25), MonthDay.of(12, 26),
    )

    /** Festività nazionali italiane, con Pasqua e Pasquetta. */
    fun festa(giorno: LocalDate): Boolean {
        if (MonthDay.from(giorno) in fisse) return true
        val p = pasqua(giorno.year)
        return giorno == p || giorno == p.plusDays(1)
    }

    /** Pasqua secondo il calendario gregoriano (algoritmo anonimo, Meeus/Jones/Butcher). */
    fun pasqua(anno: Int): LocalDate {
        val a = anno % 19
        val b = anno / 100
        val c = anno % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val mese = (h + l - 7 * m + 114) / 31
        val giorno = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate.of(anno, mese, giorno)
    }

    /** Feriale, prefestivo o festivo: decide il colore del numero nella pagina d'agenda (tavola AgePagina). */
    enum class Tipo { Feriale, Prefestivo, Festivo }

    /** Festivi le domeniche e le feste; prefestivi i sabati e le vigilie delle feste; gli altri feriali. */
    fun tipo(giorno: LocalDate): Tipo = when {
        giorno.dayOfWeek == java.time.DayOfWeek.SUNDAY || festa(giorno) -> Tipo.Festivo
        giorno.dayOfWeek == java.time.DayOfWeek.SATURDAY || festa(giorno.plusDays(1)) -> Tipo.Prefestivo
        else -> Tipo.Feriale
    }
}
