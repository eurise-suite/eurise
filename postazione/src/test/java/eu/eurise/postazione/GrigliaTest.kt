package eu.eurise.postazione

import eu.eurise.postazione.data.Casella
import eu.eurise.postazione.data.Disposizione
import eu.eurise.postazione.data.Griglia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class GrigliaTest {
    private val inst = setOf("a/A", "b/B", "c/C", "d/D")
    private fun app(k: String) = Casella.App(k)

    /** Di base la Home non mostra i nomi sotto le icone (8 dicembre 2026); una griglia salvata senza il campo resta così. */
    @Test fun homeSenzaNomiDiBase() {
        assertFalse(Disposizione.HOME.nomi)
        assertFalse(Disposizione.leggi("5\t2\t48", Disposizione.HOME).nomi)
    }

    /** Trascinata su «Togli»: l'app sparisce (anche da una cartella), una cartella sparisce intera. */
    @Test fun togliCasella() {
        val l = listOf(app("a/A"), Casella.Cartella("dir:1", "Foto", listOf("b/B", "c/C")), app("d/D"))
        assertEquals(listOf(Casella.Cartella("dir:1", "Foto", listOf("b/B", "c/C")), app("d/D")), Griglia.togliCasella(l, "a/A"))
        assertEquals(listOf(app("a/A"), app("d/D")), Griglia.togliCasella(l, "dir:1"))
        assertEquals(l, Griglia.togliCasella(l, "z/Z"))
    }

    @Test fun leggePagineVecchieERiscrive() {
        val l = Griglia.leggi("a/A\nb/B\nx/X\nweb:https://eurise.eu\na/A", inst)!!
        assertEquals(listOf(app("a/A"), app("b/B"), app("web:https://eurise.eu")), l)
        assertEquals(l, Griglia.leggi(Griglia.scrivi(l), inst))
        assertNull(Griglia.leggi(null, inst))
    }

    @Test fun cartelleSalvateEFiltrate() {
        val l = Griglia.leggi("a/A\ndir:1\tLavoro\tb/B\tx/X\tc/C\ndir:2\tVuota\tx/X", inst)!!
        assertEquals(listOf(app("a/A"), Casella.Cartella("dir:1", "Lavoro", listOf("b/B", "c/C"))), l)
        assertEquals(l, Griglia.leggi(Griglia.scrivi(l), inst))
    }

    @Test fun cartellaNuovaDentroFuoriSciogli() {
        var l: List<Casella> = listOf(app("a/A"), app("b/B"), app("c/C"))
        l = Griglia.nuovaCartella(l, "b/B", "Foto", "dir:9")
        assertEquals(listOf(app("a/A"), Casella.Cartella("dir:9", "Foto", listOf("b/B")), app("c/C")), l)
        l = Griglia.inCartella(l, "a/A", "dir:9")
        l = Griglia.inCartella(l, "c/C", "dir:9")
        assertEquals(listOf(Casella.Cartella("dir:9", "Foto", listOf("b/B", "a/A", "c/C"))), l)
        assertEquals(listOf("b/B", "a/A", "c/C"), Griglia.tutte(l))
        l = Griglia.spostaDentro(l, "dir:9", "c/C", -1)
        assertEquals(listOf("b/B", "c/C", "a/A"), Griglia.tutte(l))
        l = Griglia.fuori(l, "dir:9", "b/B")
        assertEquals(listOf(Casella.Cartella("dir:9", "Foto", listOf("c/C", "a/A")), app("b/B")), l)
        assertEquals(listOf(app("c/C"), app("a/A"), app("b/B")), Griglia.sciogli(l, "dir:9"))
        // L'ultima app che esce prende il posto della cartella.
        val sola = listOf(Casella.Cartella("dir:1", "X", listOf("d/D")))
        assertEquals(listOf(app("d/D")), Griglia.fuori(sola, "dir:1", "d/D"))
        assertEquals(sola, Griglia.inCartella(sola, "d/D", "dir:1"))
    }

    @Test fun aggiungiTogliRiempi() {
        var l: List<Casella> = listOf(Casella.Cartella("dir:1", "X", listOf("a/A")))
        l = Griglia.aggiungi(l, "a/A")
        assertEquals(1, l.size)
        l = Griglia.riempi(l, listOf("b/B", "a/A", "c/C"))
        assertEquals(listOf("a/A", "b/B", "c/C"), Griglia.tutte(l))
        l = Griglia.togli(l, "a/A")
        assertEquals(listOf(app("b/B"), app("c/C")), l)
        assertEquals(listOf(app("c/C"), app("b/B")), Griglia.sposta(l, "c/C", -1))
    }

    @Test fun disposizioneNeiLimiti() {
        assertEquals(Disposizione(), Disposizione.leggi(null))
        assertEquals(Disposizione(7, 3, 36, false), Disposizione.leggi("12\t1\t10\t0"))
        val d = Disposizione(5, 7, 60, true)
        assertEquals(d, Disposizione.leggi(Disposizione.scrivi(d)))
    }

    @Test fun bollaLeMieApp() {
        val id = Griglia.bolla("lavoro")
        assertEquals("bolla.lavoro", id)
        assertEquals(true, Griglia.eBolla(id))
        assertEquals(false, Griglia.eBolla("lavoro"))
        // Senza misure salvate: quelle della bolla; una riga sola è permessa nella bolla, non nelle pagine.
        assertEquals(Disposizione.BOLLA, Disposizione.leggi(null, Disposizione.BOLLA, Disposizione.RIGHE_BOLLA))
        val una = Disposizione.BOLLA.copy(righe = 1)
        assertEquals(una, Disposizione.leggi(Disposizione.scrivi(una), Disposizione.BOLLA, Disposizione.RIGHE_BOLLA))
        assertEquals(3, Disposizione.leggi(Disposizione.scrivi(una)).righe)
        assertEquals(6, Disposizione.leggi("4\t40\t48\t1", Disposizione.BOLLA, Disposizione.RIGHE_BOLLA).righe)
    }

    @Test fun trascinaAlPostoDiUnAltra() {
        val l = listOf(app("a/A"), app("b/B"), app("c/C"), app("d/D"))
        assertEquals(listOf(app("b/B"), app("c/C"), app("a/A"), app("d/D")), Griglia.metti(l, "a/A", 2))
        assertEquals(listOf(app("a/A"), app("d/D"), app("b/B"), app("c/C")), Griglia.metti(l, "d/D", 1))
        assertEquals(listOf(app("b/B"), app("c/C"), app("d/D"), app("a/A")), Griglia.metti(l, "a/A", 99))
        assertEquals(l, Griglia.metti(l, "x/X", 0))
    }

    @Test fun trascinaSopraFaLaCartella() {
        val l = listOf(app("a/A"), app("b/B"), app("c/C"))
        // a sopra c: la cartella nasce al posto di c, con prima c e poi a.
        assertEquals(listOf(app("b/B"), Casella.Cartella("dir:5", "", listOf("c/C", "a/A"))), Griglia.unisci(l, "a/A", "c/C", "dir:5"))
        val conCartella = listOf(app("a/A"), Casella.Cartella("dir:1", "Foto", listOf("b/B")), app("c/C"))
        assertEquals(listOf(Casella.Cartella("dir:1", "Foto", listOf("b/B", "c/C")), app("a/A")).toSet(),
            Griglia.unisci(conCartella, "c/C", "dir:1", "dir:5").toSet())
        // Sé stessa o una cartella trascinata: niente.
        assertEquals(l, Griglia.unisci(l, "a/A", "a/A", "dir:5"))
        assertEquals(conCartella, Griglia.unisci(conCartella, "dir:1", "a/A", "dir:5"))
        assertEquals(Disposizione(5, 2, 48, nomi = false), Disposizione.HOME)
    }
}
