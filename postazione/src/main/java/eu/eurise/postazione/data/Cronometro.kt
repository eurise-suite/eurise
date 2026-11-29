package eu.eurise.postazione.data

/**
 * Il cronometro della bolla «Sveglia e timer» (richiesta del proprietario, 29 novembre 2026). Gira nella Postazione e
 * resta nelle sue preferenze private: [partito] è l'ora (ms, orologio del telefono) in cui è ripartito, 0 se è fermo;
 * [fermo] il tempo già contato prima; [giri] i tempi dei giri presi, dal primo.
 */
data class Cronometro(val partito: Long = 0L, val fermo: Long = 0L, val giri: List<Long> = emptyList()) {
    val va: Boolean get() = partito > 0L
    val vuoto: Boolean get() = !va && fermo == 0L && giri.isEmpty()

    fun tempo(ora: Long): Long = fermo + if (va) (ora - partito).coerceAtLeast(0L) else 0L
    fun avvia(ora: Long): Cronometro = if (va) this else copy(partito = ora)
    fun ferma(ora: Long): Cronometro = if (!va) this else Cronometro(0L, tempo(ora), giri)
    fun giro(ora: Long): Cronometro = if (!va) this else copy(giri = (giri + tempo(ora)).takeLast(MAX_GIRI))

    fun scrivi(): String = "$partito,$fermo;" + giri.joinToString(",")

    companion object {
        const val MAX_GIRI = 20

        /** Quello salvato; fermo e vuoto se manca o non si legge. */
        fun leggi(testo: String?): Cronometro {
            if (testo.isNullOrBlank()) return Cronometro()
            val (testa, coda) = testo.split(';', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
            val p = testa.split(',').mapNotNull { it.toLongOrNull() }
            if (p.size != 2 || p.any { it < 0L }) return Cronometro()
            val giri = coda.split(',').mapNotNull { it.toLongOrNull()?.takeIf { g -> g >= 0L } }.takeLast(MAX_GIRI)
            return Cronometro(p[0], p[1], giri)
        }

        /** «0:07,4», «12:30,0»; da un'ora in su «1:02:03». */
        fun testo(ms: Long): String {
            val t = ms.coerceAtLeast(0L)
            val ore = t / 3_600_000L
            val min = t / 60_000L % 60
            val sec = t / 1000L % 60
            return if (ore > 0) "%d:%02d:%02d".format(ore, min, sec) else "%d:%02d,%d".format(min, sec, t / 100L % 10)
        }

        /** Il conto alla rovescia che resta: «4:59», «1:00:00»; arrotondato in su, come gli orologi. */
        fun resta(ms: Long): String {
            val s = (ms.coerceAtLeast(0L) + 999L) / 1000L
            return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
        }
    }
}
