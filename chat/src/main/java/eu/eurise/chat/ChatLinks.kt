package eu.eurise.chat

/**
 * I link web dentro il testo di un messaggio (6 dicembre 2026: prima non si potevano toccare, solo copiare). Solo
 * `http`, `https` e `www.…`: mai altri schemi, e sempre dal testo semplice del messaggio (`body`), dove l'indirizzo che si
 * apre è quello che si legge (nell'HTML di Matrix un link può mostrare un sito e portare a un altro). Senza Android.
 */
object ChatLinks {
    private val WEB = Regex("""(?i)\b(?:https?://|www\.)[^\s<>"]+""")
    private const val TRAILING = ".,;:!?'\")]}»…"

    /** Ogni link: dove sta nel testo e l'indirizzo da aprire. */
    fun find(text: String): List<Pair<IntRange, String>> = WEB.findAll(text).mapNotNull { m ->
        var shown = m.value
        // La punteggiatura in fondo è della frase, non del link («vedi https://x.it/a.»); una parentesi chiusa resta se
        // il link ne ha aperta una (Wikipedia).
        while (shown.isNotEmpty() && shown.last() in TRAILING &&
            !(shown.last() == ')' && shown.count { it == '(' } >= shown.count { it == ')' })) shown = shown.dropLast(1)
        if (shown.length < 5 || shown.equals("www.", ignoreCase = true)) return@mapNotNull null
        val url = if (shown.startsWith("www.", ignoreCase = true)) "https://$shown" else shown
        IntRange(m.range.first, m.range.first + shown.length - 1) to url
    }.toList()
}
