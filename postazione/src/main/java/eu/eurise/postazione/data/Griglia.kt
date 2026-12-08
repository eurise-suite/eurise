package eu.eurise.postazione.data

/**
 * Come si vede la griglia di una pagina a sinistra della Home (richiesta del proprietario, 30 novembre 2026: «massima
 * personalizzazione»): quante colonne, quante righe stanno in uno schermo, quanto sono grandi le icone, se si leggono i
 * nomi. Oltre le righe la griglia scorre.
 */
data class Disposizione(
    val colonne: Int = 4,
    val righe: Int = 6,
    val icona: Int = 52,
    val nomi: Boolean = true,
) {
    companion object {
        val COLONNE = 3..7
        val RIGHE = 3..9
        /** Dimensione dell'icona in dp. */
        val ICONA = 36..72

        /** La bolla «Le mie app»: di partenza due righe da quattro; le righe vanno da una a sei (oltre la bolla si apre). */
        val BOLLA = Disposizione(colonne = 4, righe = 2, icona = 48)
        val RIGHE_BOLLA = 1..6

        /**
         * Le icone sopra lo sfondo della Home, sotto le schede (richiesta del proprietario, 8 dicembre 2026): di partenza
         * cinque colonne e due righe; le righe vanno da una a sei e si dividono lo spazio lasciato libero dalle schede.
         * Di base senza i nomi sotto le icone (richiesta del proprietario, 8 dicembre 2026, notte): si accendono da
         * «Griglia…» o da Impostazioni › Icone della Home; TalkBack legge comunque il nome.
         */
        val HOME = Disposizione(colonne = 5, righe = 2, icona = 48, nomi = false)

        fun leggi(testo: String?, d: Disposizione = Disposizione(), righe: IntRange = RIGHE): Disposizione {
            val p = testo.orEmpty().split('\t')
            return Disposizione(
                colonne = (p.getOrNull(0)?.toIntOrNull() ?: d.colonne).coerceIn(COLONNE),
                righe = (p.getOrNull(1)?.toIntOrNull() ?: d.righe).coerceIn(righe),
                icona = (p.getOrNull(2)?.toIntOrNull() ?: d.icona).coerceIn(ICONA),
                nomi = p.getOrNull(3)?.let { it != "0" } ?: d.nomi,
            )
        }

        fun scrivi(d: Disposizione): String = listOf(d.colonne, d.righe, d.icona, if (d.nomi) 1 else 0).joinToString("\t")
    }
}

/** Una casella della griglia: un'app (o un sito) oppure una cartella con dentro altre app. */
sealed interface Casella {
    val id: String

    data class App(val chiave: String) : Casella {
        override val id: String get() = chiave
    }

    /** [id] comincia sempre con [Griglia.CARTELLA]. */
    data class Cartella(override val id: String, val nome: String, val chiavi: List<String>) : Casella
}

/**
 * La griglia di una pagina, salvata una casella per riga: la chiave dell'app, oppure `dir:` più un numero, il nome e le
 * chiavi dentro, separati da tabulazioni (le chiavi non hanno spazi: [Siti.normalizza] li rifiuta). Le pagine salvate
 * prima delle cartelle (una chiave per riga) si leggono uguali.
 */
object Griglia {
    const val CARTELLA = "dir:"
    private const val BOLLA = "bolla."

    /** La griglia della Home, sotto le schede: si salva come una pagina con questo id. */
    const val HOME = "home"

    fun eHome(id: String) = id == HOME

    /** Il foglio delle bolle sopra la griglia della Home non scende sotto un quarto dello spazio. */
    const val FOGLIO_MIN = 0.25f

    /** Le griglie piccole (bolla «Le mie app» e Home): righe da una a sei, misure di partenza loro. */
    fun piccola(id: String) = eBolla(id) || eHome(id)

    /**
     * La griglia della bolla «Le mie app» di una linguetta: si salva come una pagina con questo id (stesse chiavi
     * `pagina.app.` e `pagina.griglia.`), così la scelta delle app e le misure sono le stesse delle pagine a sinistra.
     */
    fun bolla(linguetta: String) = BOLLA + linguetta

    fun eBolla(id: String) = id.startsWith(BOLLA)

    fun eCartella(id: String) = id.startsWith(CARTELLA)

    /** Le caselle salvate; tiene solo le app ancora installate e i siti; le cartelle rimaste vuote spariscono. */
    fun leggi(testo: String?, installate: Collection<String>): List<Casella>? {
        if (testo == null) return null
        val vale = { k: String -> k.isNotEmpty() && (k in installate || Siti.eSito(k)) }
        val visti = HashSet<String>()
        return testo.lines().mapNotNull { riga ->
            val r = riga.trim()
            if (eCartella(r)) {
                val p = r.split('\t')
                val chiavi = p.drop(2).map { it.trim() }.filter { vale(it) && visti.add(it) }
                if (chiavi.isEmpty() || !visti.add(p[0])) null else Casella.Cartella(p[0], p.getOrNull(1).orEmpty().trim().take(24), chiavi)
            } else if (vale(r) && visti.add(r)) Casella.App(r) else null
        }
    }

    fun scrivi(l: List<Casella>): String = l.joinToString("\n") { c ->
        when (c) {
            is Casella.App -> c.chiave
            is Casella.Cartella -> (listOf(c.id, c.nome.replace('\t', ' ').replace('\n', ' ')) + c.chiavi).joinToString("\t")
        }
    }

    /** Tutte le app della pagina, anche quelle nelle cartelle. */
    fun tutte(l: List<Casella>): List<String> = l.flatMap { c -> if (c is Casella.Cartella) c.chiavi else listOf((c as Casella.App).chiave) }

    /** L'app in fondo, se non c'è già (nemmeno in una cartella). */
    fun aggiungi(l: List<Casella>, chiave: String): List<Casella> = if (chiave in tutte(l)) l else l + Casella.App(chiave)

    /** Le app che mancano tra [chiavi], in fondo e nell'ordine. */
    fun riempi(l: List<Casella>, chiavi: List<String>): List<Casella> = chiavi.fold(l) { acc, k -> aggiungi(acc, k) }

    /** Toglie l'app dalla pagina, anche da dentro una cartella; la cartella rimasta vuota sparisce. */
    /**
     * Trascinata su «Togli» (8 dicembre 2026): un'app sparisce dalla griglia (resta installata), una cartella sparisce con
     * le sue icone, come nelle schermate Home di Android.
     */
    fun togliCasella(l: List<Casella>, id: String): List<Casella> =
        if (eCartella(id)) l.filterNot { it.id == id } else togli(l, id)

    fun togli(l: List<Casella>, chiave: String): List<Casella> = l.mapNotNull { c ->
        when (c) {
            is Casella.App -> c.takeIf { it.chiave != chiave }
            is Casella.Cartella -> c.copy(chiavi = c.chiavi - chiave).takeIf { it.chiavi.isNotEmpty() }
        }
    }

    /** Sposta la casella [id] di [verso] posti. */
    fun sposta(l: List<Casella>, id: String, verso: Int): List<Casella> {
        val i = l.indexOfFirst { it.id == id }
        return Pagine.sposta(l, i, verso)
    }

    /**
     * Trascinamento: la casella [id] va al posto [indice] (contato prima di toglierla); oltre la fine va in fondo.
     */
    fun metti(l: List<Casella>, id: String, indice: Int): List<Casella> {
        val da = l.indexOfFirst { it.id == id }
        if (da < 0) return l
        val c = l[da]
        val senza = l.toMutableList().apply { removeAt(da) }
        senza.add(indice.coerceIn(0, senza.size), c)
        return senza
    }

    /**
     * Trascinamento di un'app sopra un'altra casella: sopra un'app nasce una cartella al posto di quella, con dentro
     * prima lei e poi l'app trascinata; sopra una cartella l'app va in fondo alla cartella. Una cartella trascinata
     * sopra un'altra casella non si unisce (si sposta e basta: lo decide chi chiama).
     */
    fun unisci(l: List<Casella>, trascinata: String, su: String, idNuova: String): List<Casella> {
        val app = l.firstOrNull { it.id == trascinata } as? Casella.App ?: return l
        val bersaglio = l.firstOrNull { it.id == su } ?: return l
        if (bersaglio.id == app.id) return l
        return when (bersaglio) {
            is Casella.Cartella -> inCartella(l, app.chiave, bersaglio.id)
            is Casella.App -> l.mapNotNull { c ->
                when (c.id) {
                    app.id -> null
                    bersaglio.id -> Casella.Cartella(idNuova, "", listOf(bersaglio.chiave, app.chiave))
                    else -> c
                }
            }
        }
    }

    /** Una cartella nuova al posto dell'app [chiave], con dentro quell'app. */
    fun nuovaCartella(l: List<Casella>, chiave: String, nome: String, id: String): List<Casella> {
        val i = l.indexOfFirst { it is Casella.App && it.chiave == chiave }
        if (i < 0) return l
        return l.toMutableList().apply { this[i] = Casella.Cartella(id, nome.trim().take(24), listOf(chiave)) }
    }

    /** L'app [chiave] (della pagina o di un'altra cartella) va in fondo alla cartella [cartella]. */
    fun inCartella(l: List<Casella>, chiave: String, cartella: String): List<Casella> {
        if (l.none { it.id == cartella }) return l
        return togli(l, chiave).let { senza ->
            if (senza.none { it.id == cartella }) l // era l'ultima app della stessa cartella
            else senza.map { c -> if (c is Casella.Cartella && c.id == cartella) c.copy(chiavi = c.chiavi + chiave) else c }
        }
    }

    /** L'app esce dalla cartella e va subito dopo; la cartella rimasta vuota sparisce. */
    fun fuori(l: List<Casella>, cartella: String, chiave: String): List<Casella> {
        val i = l.indexOfFirst { it.id == cartella }
        val c = l.getOrNull(i) as? Casella.Cartella ?: return l
        if (chiave !in c.chiavi) return l
        val resto = c.chiavi - chiave
        return l.toMutableList().apply {
            if (resto.isEmpty()) this[i] = Casella.App(chiave)
            else { this[i] = c.copy(chiavi = resto); add(i + 1, Casella.App(chiave)) }
        }
    }

    /** Sposta l'app [chiave] di [verso] posti dentro la cartella. */
    fun spostaDentro(l: List<Casella>, cartella: String, chiave: String, verso: Int): List<Casella> = l.map { c ->
        if (c is Casella.Cartella && c.id == cartella) c.copy(chiavi = Pagine.sposta(c.chiavi, c.chiavi.indexOf(chiave), verso)) else c
    }

    /** Scioglie la cartella: le sue app tornano sulla pagina, al suo posto. */
    fun sciogli(l: List<Casella>, cartella: String): List<Casella> =
        l.flatMap { c -> if (c is Casella.Cartella && c.id == cartella) c.chiavi.map { Casella.App(it) } else listOf(c) }

    fun rinomina(l: List<Casella>, cartella: String, nome: String): List<Casella> =
        l.map { c -> if (c is Casella.Cartella && c.id == cartella) c.copy(nome = nome.trim().take(24)) else c }
}
