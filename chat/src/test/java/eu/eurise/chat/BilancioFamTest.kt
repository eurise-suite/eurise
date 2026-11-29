package eu.eurise.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BilancioFamTest {
    private val anna = "@anna:murena.io"
    private val marco = "@marco:murena.io"
    private fun v(id: String, g: String, c: Long, cat: String, chi: String, t: Long, tolta: Boolean = false) =
        BilancioFam.Voce(id, LocalDate.parse(g), c, cat, "x", chi, t, tolta)

    @Test
    fun messaggioAndataERitorno() {
        val voce = v("a1", "2026-11-03", -4230, "Spesa", anna, 10)
        val content = BilancioFam.content(voce, BilancioFam.body(voce, "Spesa"))
        assertEquals("Bilancio di famiglia: −42,30 € · Spesa · x", content.getString("body"))
        assertEquals(voce, BilancioFam.voce(content, anna, 10))
        // Fuori misura o senza id: si scarta.
        assertNull(BilancioFam.voce(org.json.JSONObject().put(BilancioFam.MOVE, org.json.JSONObject().put("id", "").put("day", "2026-11-03").put("cents", 1)), anna, 1))
        assertNull(BilancioFam.voce(org.json.JSONObject().put(BilancioFam.MOVE, org.json.JSONObject().put("id", "z").put("day", "2026-11-03").put("cents", Long.MAX_VALUE)), anna, 1))
    }

    @Test
    fun valeLUltimaDiChiLHaScritta() {
        val tutte = listOf(
            v("a1", "2026-11-03", -4230, "Spesa", anna, 10),
            v("a1", "2026-11-03", -5000, "Spesa", anna, 20),
            // Marco non può correggere né togliere una spesa di Anna.
            v("a1", "2026-11-03", -1, "Spesa", marco, 30, tolta = true),
            v("m1", "2026-11-05", -12000, "Bollette", marco, 15),
            v("m2", "2026-11-06", -900, "Svago", marco, 16),
            v("m2", "2026-11-06", -900, "Svago", marco, 17, tolta = true),
            v("s1", "2026-11-27", 180000, "Stipendio", anna, 18),
        )
        val c = BilancioFam.correnti(tutte)
        assertEquals(setOf("a1", "m1", "s1"), c.map { it.id }.toSet())
        val conto = BilancioFam.conto(c, YearMonth.of(2026, 11))
        assertEquals(180000, conto.entrate)
        assertEquals(17000, conto.uscite)
        assertEquals(mapOf(anna to 5000L, marco to 12000L), conto.perPersona)
        assertEquals(mapOf("Spesa" to 5000L, "Bollette" to 12000L), conto.perCategoria)
    }

    @Test
    fun archivio() {
        val l = listOf(v("a1", "2026-11-03", -4230, "Spesa", anna, 10), v("old", "2024-01-03", -1, "Spesa", anna, 5))
        val letto = BilancioFam.decodeAll(BilancioFam.encodeAll(l))
        assertEquals(l, letto)
        val unite = BilancioFam.unisci(letto, listOf(l[0], v("b", "2026-11-04", -100, "Auto", marco, 11)), LocalDate.of(2026, 11, 29))
        assertEquals(listOf("a1", "b"), unite.map { it.id })
        val t = BilancioFam.tetti(BilancioFam.content(BilancioFam.Tetti(250000, mapOf("Spesa" to 60000L, "Auto" to 0L)), "Tetti"), 3)
        assertEquals(BilancioFam.Tetti(250000, mapOf("Spesa" to 60000L), 3), t)
    }
}
