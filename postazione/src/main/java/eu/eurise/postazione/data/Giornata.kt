package eu.eurise.postazione.data

import android.content.Context
import android.net.Uri
import eu.eurise.core.suite.PostazioneContract as C
import eu.eurise.core.suite.SuiteAccess

/** Un impegno: [id] per aprirlo nel Calendario; [eliminabile] se il calendario si può scrivere e non si ripete. */
data class Impegno(
    val titolo: String, val luogo: String, val inizio: Long, val fine: Long, val tuttoIlGiorno: Boolean,
    val id: Long = 0L, val eliminabile: Boolean = false,
)

/** Una cosa da fare; [farmaco] se è la dose di un farmaco (si prende o si salta, non va a domani). */
data class Cosa(val id: Long, val titolo: String, val scadenza: Long, val scaduta: Boolean, val farmaco: Boolean = false)

/** Una cosa trovata dalla lente nell'app Eurise. */
data class Trovata(val tipo: String, val id: Long, val titolo: String, val dettaglio: String, val quando: Long)

/** L'oroscopo dall'app Eurise: [acceso] è il servizio «Oroscopo» del centro privacy. */
data class Oroscopo(val acceso: Boolean, val segno: Int, val segni: List<String>, val testo: String, val fonte: String, val link: String)

/** Il meteo già sul telefono (copia dell'app Eurise): gradi, cielo (nome di `Sky`) e prima ora di pioggia (0 = niente). */
/**
 * Il meteo dall'app Eurise (copia già sul telefono). Dal 29 novembre 2026, notte, anche [percepita], [vento] e [raffiche]
 * (km/h) con la direzione [daVento] (gradi), la probabilità di pioggia di oggi [pioggiaOggi] (%) e i pollini
 * ([pollini] 0–3 con le specie [specie]; [polliniSpenti] se il servizio è spento). Null dove un'app Eurise più vecchia
 * non li manda.
 */
data class Meteo(
    val gradi: Int, val cielo: String, val pioggia: Long, val minima: Int? = null, val massima: Int? = null,
    val percepita: Int? = null, val vento: Int? = null, val raffiche: Int? = null, val daVento: Int? = null,
    val pioggiaOggi: Int? = null, val pollini: Int? = null, val specie: List<String> = emptyList(), val polliniSpenti: Boolean = false,
)

/** Da dove viene il vento, in otto punti: «N», «NE», «E», «SE», «S», «SO», «O», «NO». */
fun puntoCardinale(gradi: Int): String = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")[Math.floorMod(Math.round(gradi / 45f), 8)]

/** Una notizia dalle fonti scelte nell'app Eurise. */
data class Notizia(val titolo: String, val fonte: String, val link: String, val quando: Long)

/** La giornata dall'app Eurise; [collegata] è falso se l'app Eurise non c'è (la Postazione funziona anche da sola). */
data class Giornata(
    val collegata: Boolean = false,
    val impegni: List<Impegno> = emptyList(),
    val cose: List<Cosa> = emptyList(),
    val aperte: Int = 0,
    val fatte: Int = 0,
    val meteo: Meteo? = null,
    /** L'app Eurise vede il calendario (senza il suo permesso gli impegni non arrivano). */
    val calendario: Boolean = true,
    /** Le cose chiuse oggi: si vedono barrate, come nell'Agenda; il quadratino le riapre. */
    val chiuse: List<Cosa> = emptyList(),
)

/** Una riga di una bolla della Scrivania: [tipo] da riaprire nell'app Eurise, o "link" con [link], o "none". */
/**
 * Una riga di una bolla della Scrivania. Per il Calendario anche [fine], [tutto] il giorno e [luogo] (dall'app Eurise
 * del 29 novembre 2026 in poi; [fine] 0 da una più vecchia: allora si mostra [sotto]).
 */
data class RigaSuite(
    val titolo: String, val sotto: String, val tipo: String, val id: Long, val inizio: Long, val link: String,
    val fine: Long = 0L, val tutto: Boolean = false, val luogo: String = "",
)

/** Il contenuto di una bolla della Scrivania: [stato] "ok", "off" (spento nel centro privacy) o "perm" (manca un permesso). */
data class BollaSuite(val stato: String, val righe: List<RigaSuite>, val giorni: Set<java.time.LocalDate> = emptySet(), val salute: Salute? = null)

/**
 * La bolla Salute disegnata (29 novembre 2026, notte): passi e kcal di oggi, battito (ultimo, con l'ora, minimo e
 * massimo di oggi), l'ultima notte (minuti, inizio, fine, fasi: profondo, leggero, REM, sveglio) e i passi degli ultimi
 * sette giorni. Ogni valore null se Health Connect non lo ha.
 */
data class Salute(
    val passi: Long?, val kcal: Int?, val battito: Int?, val battitoAlle: Long?, val battitoMin: Int?, val battitoMax: Int?,
    val sonno: Int?, val sonnoDa: Long?, val sonnoA: Long?, val fasi: List<Int>?, val settimana: List<Long>,
) {
    val vuota: Boolean get() = passi == null && battito == null && sonno == null && kcal == null

    companion object {
        const val OBIETTIVO_PASSI = 8_000L
        const val OBIETTIVO_SONNO = 8 * 60
    }
}

private fun intero(b: android.os.Bundle, k: String): Int? = if (b.containsKey(k)) b.getInt(k) else null

object LettoreGiornata {
    /** Una bolla della Scrivania dall'app Eurise (solo suite); null se l'app Eurise non risponde. */
    fun bolla(context: Context, hub: String, tipo: String): BollaSuite? {
        val uri = Uri.parse("content://" + C.authority(hub))
        val b = runCatching { SuiteAccess.call(context, uri, C.METHOD_BUBBLE, tipo, null) }.getOrNull() ?: return null
        val t = b.getStringArray(C.KEY_B_TITLE) ?: return BollaSuite(b.getString(C.KEY_B_STATE) ?: C.B_OK, emptyList())
        val s = b.getStringArray(C.KEY_B_SUB); val k = b.getStringArray(C.KEY_B_KIND); val l = b.getStringArray(C.KEY_B_LINK)
        val id = b.getLongArray(C.KEY_B_ID); val ini = b.getLongArray(C.KEY_B_BEGIN)
        val fine = b.getLongArray(C.KEY_B_END); val tutti = b.getBooleanArray(C.KEY_B_ALLDAY); val luoghi = b.getStringArray(C.KEY_B_PLACE)
        val giorni = b.getLongArray(C.KEY_B_DAYS)?.take(31)?.map { java.time.LocalDate.ofEpochDay(it) }?.toSet().orEmpty()
        val salute = if (tipo == C.BUBBLE_HEALTH && (b.containsKey(C.KEY_H_STEPS) || b.containsKey(C.KEY_H_BPM) || b.containsKey(C.KEY_H_SLEEP) || b.containsKey(C.KEY_H_KCAL))) {
            fun i(k: String) = if (b.containsKey(k)) b.getInt(k) else null
            fun l(k: String) = if (b.containsKey(k)) b.getLong(k) else null
            Salute(
                l(C.KEY_H_STEPS)?.coerceAtLeast(0), i(C.KEY_H_KCAL)?.coerceAtLeast(0), i(C.KEY_H_BPM), l(C.KEY_H_BPM_AT), i(C.KEY_H_BPM_MIN), i(C.KEY_H_BPM_MAX),
                i(C.KEY_H_SLEEP)?.coerceIn(0, 24 * 60), l(C.KEY_H_SLEEP_START), l(C.KEY_H_SLEEP_END),
                b.getIntArray(C.KEY_H_PHASES)?.takeIf { it.size == 4 }?.map { it.coerceAtLeast(0) },
                b.getLongArray(C.KEY_H_WEEK)?.takeIf { it.size == 7 }?.map { it.coerceAtLeast(0) }.orEmpty(),
            )
        } else null
        return BollaSuite(b.getString(C.KEY_B_STATE) ?: C.B_OK, t.indices.map { i ->
            RigaSuite(
                t[i], s?.getOrNull(i).orEmpty(), k?.getOrNull(i) ?: C.B_NONE, id?.getOrNull(i) ?: 0L, ini?.getOrNull(i) ?: 0L, l?.getOrNull(i).orEmpty(),
                fine?.getOrNull(i) ?: 0L, tutti?.getOrNull(i) ?: false, luoghi?.getOrNull(i).orEmpty().take(120),
            )
        }, giorni, salute)
    }

    /**
     * Il testo sincronizzato della canzone [b], dall'app Eurise (servizio «Testi delle canzoni», solo suite). Risposta:
     * null se l'app Eurise non risponde, [C.B_OFF] con il servizio spento, altrimenti [C.B_OK] e il testo (vuoto se non
     * c'è). Fuori dal thread principale: l'app Eurise può andare in rete.
     */
    fun testo(context: Context, hub: String, b: Brano): Pair<String, String>? {
        val uri = Uri.parse("content://" + C.authority(hub))
        val extra = android.os.Bundle().apply {
            putString(C.EXTRA_L_TITLE, Tempi.pulisciTitolo(b.titolo).take(C.MAX_LYRICS_FIELD))
            putString(C.EXTRA_L_ARTIST, Tempi.pulisciAutore(b.artista).take(C.MAX_LYRICS_FIELD))
            putString(C.EXTRA_L_ALBUM, b.album.take(C.MAX_LYRICS_FIELD))
            putLong(C.EXTRA_L_DURATION, b.durata)
        }
        val r = runCatching { SuiteAccess.call(context, uri, C.METHOD_LYRICS, null, extra) }.getOrNull() ?: return null
        return (r.getString(C.KEY_B_STATE) ?: return null) to r.getString(C.KEY_L_LRC).orEmpty()
    }

    fun aggiungiNota(context: Context, hub: String, testo: String): Boolean {
        val uri = Uri.parse("content://" + C.authority(hub))
        return runCatching { SuiteAccess.call(context, uri, C.METHOD_ADD_NOTE, testo.take(C.MAX_NOTE), null)?.getBoolean(C.KEY_OK) == true }.getOrDefault(false)
    }

    /** Da chiamare fuori dal thread principale. */
    fun leggi(context: Context, hub: String): Giornata {
        val uri = Uri.parse("content://" + C.authority(hub))
        val b = runCatching { SuiteAccess.call(context, uri, C.METHOD_TODAY, null, null) }.getOrNull() ?: return Giornata()
        val titoli = b.getStringArray(C.KEY_EV_TITLE) ?: emptyArray()
        val luoghi = b.getStringArray(C.KEY_EV_PLACE) ?: emptyArray()
        val inizi = b.getLongArray(C.KEY_EV_BEGIN) ?: LongArray(0)
        val fini = b.getLongArray(C.KEY_EV_END) ?: LongArray(0)
        val interi = b.getBooleanArray(C.KEY_EV_ALLDAY) ?: BooleanArray(0)
        val evId = b.getLongArray(C.KEY_EV_ID) ?: LongArray(0)
        val evEdit = b.getBooleanArray(C.KEY_EV_EDIT) ?: BooleanArray(0)
        val impegni = titoli.indices.filter { it < inizi.size && it < fini.size }.map { i ->
            Impegno(titoli[i], luoghi.getOrElse(i) { "" }, inizi[i], fini[i], interi.getOrElse(i) { false }, evId.getOrElse(i) { 0L }, evEdit.getOrElse(i) { false })
        }
        val ids = b.getLongArray(C.KEY_TASK_ID) ?: LongArray(0)
        val cTitoli = b.getStringArray(C.KEY_TASK_TITLE) ?: emptyArray()
        val scad = b.getLongArray(C.KEY_TASK_DUE) ?: LongArray(0)
        val late = b.getBooleanArray(C.KEY_TASK_LATE) ?: BooleanArray(0)
        val med = b.getBooleanArray(C.KEY_TASK_MED) ?: BooleanArray(0)
        val cose = ids.indices.filter { it < cTitoli.size }.map { i ->
            Cosa(ids[i], cTitoli[i], scad.getOrElse(i) { 0L }, late.getOrElse(i) { false }, med.getOrElse(i) { false })
        }
        val meteo = if (b.getBoolean(C.KEY_W_OK)) Meteo(
            b.getInt(C.KEY_W_TEMP), b.getString(C.KEY_W_SKY).orEmpty(), b.getLong(C.KEY_W_RAIN),
            if (b.containsKey(C.KEY_W_MIN)) b.getInt(C.KEY_W_MIN) else null, if (b.containsKey(C.KEY_W_MAX)) b.getInt(C.KEY_W_MAX) else null,
            percepita = intero(b, C.KEY_W_FEELS), vento = intero(b, C.KEY_W_WIND)?.coerceAtLeast(0), raffiche = intero(b, C.KEY_W_GUST)?.coerceAtLeast(0),
            daVento = intero(b, C.KEY_W_WIND_FROM), pioggiaOggi = intero(b, C.KEY_W_RAIN_CHANCE)?.coerceIn(0, 100),
            pollini = intero(b, C.KEY_W_POLLEN)?.coerceIn(0, 3), specie = b.getStringArray(C.KEY_W_POLLEN_TOP)?.take(3)?.map { it.take(30) }.orEmpty(),
            polliniSpenti = b.getBoolean(C.KEY_W_POLLEN_OFF),
        ) else null
        // Le chiuse oggi (app Eurise dal 29 novembre, sera): chiavi a parte; un'app Eurise più vecchia non le manda.
        val dId = b.getLongArray(C.KEY_DONE_ID) ?: LongArray(0)
        val dTitoli = b.getStringArray(C.KEY_DONE_TITLE) ?: emptyArray()
        val dScad = b.getLongArray(C.KEY_DONE_DUE) ?: LongArray(0)
        val chiuse = dId.indices.filter { it < dTitoli.size }.take(C.MAX_TASKS).map { i -> Cosa(dId[i], dTitoli[i], dScad.getOrElse(i) { 0L }, false) }
        return Giornata(true, impegni, cose, b.getInt(C.KEY_TASK_OPEN), b.getInt(C.KEY_TASK_DONE), meteo, b.getBoolean(C.KEY_EV_PERM, true), chiuse)
    }

    /** «Chiudi la giornata»: le cose aperte passano a domani. Torna quante, o -1 se l'app Eurise non risponde. */
    fun rimanda(context: Context, hub: String): Int {
        val uri = Uri.parse("content://" + C.authority(hub))
        val b = runCatching { SuiteAccess.call(context, uri, C.METHOD_POSTPONE, null, null) }.getOrNull() ?: return -1
        return b.getInt(C.KEY_MOVED)
    }

    /** «Mettile lì»: un orario alle cose [ids], una ogni 25 minuti da [inizio]. Torna quante, o -1. */
    fun metti(context: Context, hub: String, ids: LongArray, inizio: Long): Int {
        val uri = Uri.parse("content://" + C.authority(hub))
        val extra = android.os.Bundle().apply { putLongArray(C.EXTRA_IDS, ids); putLong(C.EXTRA_START, inizio) }
        val b = runCatching { SuiteAccess.call(context, uri, C.METHOD_SCHEDULE, null, extra) }.getOrNull() ?: return -1
        return b.getInt(C.KEY_MOVED)
    }

    /** Le notizie le legge l'app Eurise (servizio «Notizie» del centro privacy); null se l'app Eurise non risponde. */
    fun notizie(context: Context, hub: String): List<Notizia>? {
        val uri = Uri.parse("content://" + C.authority(hub))
        val b = runCatching { SuiteAccess.call(context, uri, C.METHOD_NEWS, null, null) }.getOrNull() ?: return null
        val titoli = b.getStringArray(C.KEY_N_TITLE) ?: emptyArray()
        val fonti = b.getStringArray(C.KEY_N_SOURCE) ?: emptyArray()
        val link = b.getStringArray(C.KEY_N_LINK) ?: emptyArray()
        val quando = b.getLongArray(C.KEY_N_WHEN) ?: LongArray(0)
        return titoli.indices.filter { it < link.size }.map { i -> Notizia(titoli[i], fonti.getOrElse(i) { "" }, link[i], quando.getOrElse(i) { 0L }) }
    }

    /** Fatta, a domani o eliminata ([C.ACT_DONE], [C.ACT_TOMORROW], [C.ACT_DELETE]); vero se l'app Eurise l'ha fatto. */
    fun cosa(context: Context, hub: String, id: Long, azione: String): Boolean {
        val uri = Uri.parse("content://" + C.authority(hub))
        val extra = android.os.Bundle().apply { putLong(C.EXTRA_ID, id) }
        return runCatching { SuiteAccess.call(context, uri, C.METHOD_TASK, azione, extra)?.getBoolean(C.KEY_OK) == true }.getOrDefault(false)
    }

    /** Una cosa da fare per oggi nell'app Eurise («Richiamare Giulia»); vero se l'ha scritta. */
    fun aggiungiCosa(context: Context, hub: String, titolo: String): Boolean {
        val uri = Uri.parse("content://" + C.authority(hub))
        return runCatching { SuiteAccess.call(context, uri, C.METHOD_ADD_TASK, titolo.take(C.MAX_TITLE), null)?.getBoolean(C.KEY_OK) == true }.getOrDefault(false)
    }

    fun eliminaImpegno(context: Context, hub: String, id: Long): Boolean {
        val uri = Uri.parse("content://" + C.authority(hub))
        val extra = android.os.Bundle().apply { putLong(C.EXTRA_ID, id) }
        return runCatching { SuiteAccess.call(context, uri, C.METHOD_EVENT, C.ACT_DELETE, extra)?.getBoolean(C.KEY_OK) == true }.getOrDefault(false)
    }

    /** La ricerca nell'app Eurise (impegni, cose da fare, note, documenti); vuota se l'app Eurise manca. */
    fun cerca(context: Context, hub: String, testo: String): List<Trovata> {
        val q = testo.trim().take(C.MAX_QUERY)
        if (q.length < 2) return emptyList()
        val uri = Uri.parse("content://" + C.authority(hub))
        val b = runCatching { SuiteAccess.call(context, uri, C.METHOD_SEARCH, q, null) }.getOrNull() ?: return emptyList()
        val tipi = b.getStringArray(C.KEY_S_KIND) ?: emptyArray()
        val ids = b.getLongArray(C.KEY_S_ID) ?: LongArray(0)
        val titoli = b.getStringArray(C.KEY_S_TITLE) ?: emptyArray()
        val dett = b.getStringArray(C.KEY_S_DETAIL) ?: emptyArray()
        val quando = b.getLongArray(C.KEY_S_WHEN) ?: LongArray(0)
        return tipi.indices.filter { it < ids.size && it < titoli.size }.map { i ->
            Trovata(tipi[i], ids[i], titoli[i], dett.getOrElse(i) { "" }, quando.getOrElse(i) { 0L })
        }
    }

    /** L'oroscopo; [segno] (facoltativo) cambia il segno. Null se l'app Eurise non risponde. */
    fun oroscopo(context: Context, hub: String, segno: Int? = null): Oroscopo? {
        val uri = Uri.parse("content://" + C.authority(hub))
        val extra = segno?.let { android.os.Bundle().apply { putInt(C.EXTRA_SIGN, it) } }
        val b = runCatching { SuiteAccess.call(context, uri, C.METHOD_HOROSCOPE, null, extra) }.getOrNull() ?: return null
        return Oroscopo(
            b.getBoolean(C.KEY_H_ON), b.getInt(C.KEY_H_SIGN), b.getStringArray(C.KEY_H_SIGNS)?.toList().orEmpty(),
            b.getString(C.KEY_H_TEXT).orEmpty(), b.getString(C.KEY_H_SOURCE).orEmpty(), b.getString(C.KEY_H_LINK).orEmpty(),
        )
    }
}
