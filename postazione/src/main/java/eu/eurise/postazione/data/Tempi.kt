package eu.eurise.postazione.data

/**
 * I calcoli della bolla della musica, senza Android (si provano in `TempiTest`): i tempi «1:42», dove è la canzone adesso
 * e le righe del testo sincronizzato (LRC, «[01:42.30] parole»). Gli stessi di Eurise Mappe (`NowPlayingText`).
 */
object Tempi {
    /** 102_000 → «1:42»; oltre l'ora «1:02:05». Negativo → «0:00». */
    fun orologio(ms: Long): String {
        var s = ms.coerceAtLeast(0) / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        s %= 60
        return if (h > 0) "$h:${due(m)}:${due(s)}" else "$m:${due(s)}"
    }

    /**
     * Dove è la canzone adesso: la posizione data dall'app [posizione] al momento [aggiornata] (stesso orologio di [ora]),
     * più il tempo passato per la velocità, se suona. Mai oltre la durata, se è nota.
     */
    fun posizioneA(posizione: Long, aggiornata: Long, velocita: Float, suona: Boolean, durata: Long, ora: Long): Long {
        var p = posizione
        if (suona && aggiornata > 0 && ora > aggiornata) p += ((ora - aggiornata) * (if (velocita > 0f) velocita else 1f)).toLong()
        if (durata > 0) p = minOf(p, durata)
        return p.coerceAtLeast(0)
    }

    /** Le righe di un testo sincronizzato, in ordine di tempo. */
    class Testo(val tempi: LongArray, val righe: List<String>) {
        val vuoto: Boolean get() = tempi.isEmpty()

        /** La riga che si canta a [ms], -1 prima della prima. */
        fun indice(ms: Long): Int {
            var lo = 0; var hi = tempi.size - 1; var trovata = -1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                if (tempi[mid] <= ms) { trovata = mid; lo = mid + 1 } else hi = mid - 1
            }
            return trovata
        }

        fun riga(i: Int): String? = righe.getOrNull(i)
    }

    private val STAMPA = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")

    /**
     * Legge un testo LRC. Una riga può avere più tempi («[00:12.00][01:30.00] ritornello»); le righe senza tempo (titolo,
     * autore) si saltano. Null o vuoto → testo vuoto.
     */
    fun leggiLrc(lrc: String?): Testo {
        val coppie = ArrayList<Pair<Long, String>>()
        lrc.orEmpty().lineSequence().forEach { grezza ->
            var fine = 0
            val miei = ArrayList<Long>()
            for (m in STAMPA.findAll(grezza)) {
                if (m.range.first != fine) break
                val (min, sec, f) = m.destructured
                val frazione = when (f.length) { 0 -> 0L; 1 -> f.toLong() * 100; 2 -> f.toLong() * 10; else -> f.toLong() }
                miei += min.toLong() * 60_000 + sec.toLong() * 1000 + frazione
                fine = m.range.last + 1
            }
            if (miei.isEmpty()) return@forEach
            val testo = grezza.substring(fine).trim()
            miei.forEach { coppie += it to testo }
        }
        // sortedBy è stabile: a pari tempo resta l'ordine del file.
        val ordinate = coppie.sortedBy { it.first }
        return Testo(ordinate.map { it.first }.toLongArray(), ordinate.map { it.second })
    }

    /**
     * L'autore per cercare il testo: molte app ci aggiungono la playlist o la radio («Il Volo • Consigliati per te»,
     * «Artista · Album»): si tiene solo il primo pezzo.
     */
    fun pulisciAutore(a: String): String = a.split(" • ", " · ", " — ", " | ").first().trim()

    /** Il titolo senza le aggiunte delle app («– Remastered 2011», «(Live)», «[Official Video]»). */
    fun pulisciTitolo(t: String): String =
        t.replace(Regex("""\s*[\[(][^\])]*(remaster|live|official|video|audio|lyric|testo)[^\])]*[\])]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+[-–]\s+.*(remaster|version|versione|live|edit).*$""", RegexOption.IGNORE_CASE), "").trim().ifEmpty { t }

    private fun due(v: Long) = if (v < 10) "0$v" else v.toString()
}
