package eu.eurise.read.translate

import org.junit.Assert.assertEquals
import org.junit.Test

class ParagrafiTest {
    private fun parola(block: Int, par: Int, line: Int, l: Int, t: Int, w: Int, h: Int, conf: Int, testo: String) =
        "5\t1\t$block\t$par\t$line\t1\t$l\t$t\t$w\t$h\t$conf\t$testo"

    @Test
    fun righeUniteEParoleConIlTrattino() {
        val tsv = listOf(
            "level\tpage_num\tblock_num\tpar_num\tline_num\tword_num\tleft\ttop\twidth\theight\tconf\ttext",
            parola(1, 1, 1, 10, 10, 50, 20, 90, "Sortie"),
            parola(1, 1, 1, 70, 10, 40, 20, 91, "de"),
            parola(1, 1, 2, 10, 40, 80, 20, 88, "secou-"),
            parola(1, 1, 3, 10, 70, 60, 20, 87, "rs"),
            parola(2, 1, 1, 200, 300, 30, 15, 20, "ç£"),
            parola(3, 1, 1, 200, 400, 30, 15, 95, "+++"),
        ).joinToString("\n")
        val p = Paragrafi.daTsv(tsv)
        assertEquals(1, p.size)
        assertEquals("Sortie de secours", p[0].testo)
        assertEquals(listOf(10, 10, 110, 90), listOf(p[0].sinistra, p[0].alto, p[0].destra, p[0].basso))
    }
}
