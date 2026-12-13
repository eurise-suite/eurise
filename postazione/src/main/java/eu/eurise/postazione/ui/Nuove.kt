package eu.eurise.postazione.ui

import android.app.AlarmManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import android.provider.AlarmClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.postazione.PostazioneModel
import eu.eurise.postazione.R
import eu.eurise.postazione.data.Avviso
import eu.eurise.postazione.data.Misura
import eu.eurise.postazione.data.RigaSuite
import java.text.DateFormat
import java.util.Date
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.material3.Icon

/** Una riga di una bolla della Scrivania (documento, nota, impegno, ricetta, video, titolo, misura della salute). */
@Composable
internal fun RigaSuiteVista(r: RigaSuite, col: Colori, onApri: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(enabled = r.tipo != "none", onClick = onApri).padding(vertical = 2.dp)) {
        Text(r.titolo, color = col.inchiostro, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (r.sotto.isNotBlank()) Text(r.sotto, color = col.sotto, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * La bolla «Calendario» (richiesta del proprietario, 29 novembre 2026): il mese in sette colonne da lunedì, oggi
 * nell'accento e un puntino sui giorni con impegni, e accanto gli appuntamenti che vengono come nella bolla
 * Appuntamenti (orari, barretta, titolo, giorno e luogo; una linea tra l'uno e l'altro). Larga, la bolla è alta quanto il
 * mese e gli appuntamenti in più scorrono; stretta, il mese sopra e i primi appuntamenti sotto.
 * Tocco su un giorno (richiesta del proprietario, 8 dicembre 2026): il giorno si cerchia e sotto (o accanto) ci sono i
 * suoi appuntamenti, chiesti all'app Eurise; di nuovo sullo stesso giorno, o la × del titolo, si torna ai prossimi.
 * Pressione lunga su un giorno o tocco sul nome del mese: il Calendario. Tocco su un appuntamento: lo apre.
 */
@Composable
internal fun BollaCalendario(model: PostazioneModel, c: eu.eurise.postazione.data.BollaSuite, col: Colori, largo: Boolean, n: Int) {
    val oggi = model.adesso.toLocalDate()
    var scelto by remember { mutableStateOf<java.time.LocalDate?>(null) }
    var delGiorno by remember { mutableStateOf<List<RigaSuite>?>(null) }
    LaunchedEffect(scelto, c.righe) {
        val g = scelto
        delGiorno = null
        if (g != null) delGiorno = model.appuntamentiDel(g, c.righe)
    }
    val scegli: (java.time.LocalDate) -> Unit = { g -> scelto = if (scelto == g) null else g }
    val elenco: @Composable (Modifier, Int) -> Unit = { modifier, quante ->
        Column(modifier) {
            val g = scelto
            if (g != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    g.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", java.util.Locale.ITALIAN)).replaceFirstChar { it.uppercase() },
                    color = col.accento, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(EuriseIcons.close(), stringResource(R.string.cal_torna_prossimi), Modifier.size(32.dp).clickable { scelto = null }.padding(8.dp), tint = col.sotto)
            }
            val righe = if (g == null) c.righe else delGiorno
            when {
                righe == null -> Text(stringResource(R.string.cal_carico), color = col.sotto, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                righe.isEmpty() -> Text(
                    stringResource(if (g == null) R.string.b_niente else R.string.cal_giorno_libero), color = col.sotto, fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                else -> righe.take(if (g == null) quante else righe.size).forEachIndexed { i, r ->
                    if (i > 0) Box(Modifier.padding(start = 50.dp).fillMaxWidth().height(1.dp).background(col.riga))
                    RigaAppuntamento(r, model.adesso, col) { model.apriRigaSuite(r) }
                }
            }
        }
    }
    val mese: @Composable (Modifier) -> Unit = { m ->
        MiniMese(oggi, c.giorni, col, m, scelto, onGiorno = scegli, onApri = { g -> model.apriCalendarioIl(g) }, onMese = { model.apriSezione("calendar") })
    }
    if (largo) {
        val scorri = androidx.compose.foundation.rememberScrollState()
        // Il mese decide l'altezza: gli appuntamenti hanno la stessa e, se sono di più, scorrono dentro la bolla.
        androidx.compose.ui.layout.Layout(
            content = {
                mese(Modifier)
                elenco(Modifier.verticalScroll(scorri), c.righe.size)
            },
        ) { misure, vincoli ->
            val spazio = 14.dp.roundToPx()
            val larga = vincoli.maxWidth
            val wMese = ((larga - spazio) / 2.1f).toInt()
            val wElenco = (larga - spazio - wMese).coerceAtLeast(0)
            val mm = misure[0].measure(androidx.compose.ui.unit.Constraints.fixedWidth(wMese))
            val lista = misure[1].measure(androidx.compose.ui.unit.Constraints.fixed(wElenco, mm.height))
            layout(larga, mm.height) { mm.place(0, 0); lista.place(wMese + spazio, 0) }
        }
    } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        mese(Modifier.fillMaxWidth())
        elenco(Modifier.fillMaxWidth(), maxOf(n, 2))
    }
}

/** Un appuntamento come nella bolla Appuntamenti, in piccolo: inizio e fine, la barretta, titolo e sotto giorno e luogo. */
@Composable
private fun RigaAppuntamento(r: RigaSuite, adesso: java.time.LocalDateTime, col: Colori, onApri: () -> Unit) {
    val ora = System.currentTimeMillis()
    val inCorso = !r.tutto && r.fine > 0 && ora >= r.inizio && ora < r.fine
    Row(Modifier.fillMaxWidth().clickable(onClick = onApri).padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.width(38.dp)) {
            when {
                r.tutto -> Text(stringResource(R.string.tutto_il_giorno), color = col.inchiostro, fontSize = 10.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold)
                r.inizio > 0 -> {
                    Text(orario(r.inizio), color = col.inchiostro, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (r.fine > r.inizio) Text(orario(r.fine), color = col.sotto, fontSize = 12.5.sp, maxLines = 1)
                }
            }
        }
        Box(Modifier.width(4.dp).height(32.dp).background(if (inCorso) col.accento else col.accento.copy(alpha = 0.45f), RoundedCornerShape(2.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(r.titolo, color = col.inchiostro, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            // Dall'app Eurise di prima mancano fine e luogo: allora la riga che dava lei.
            val sotto = if (r.fine > 0) listOf(giornoImpegno(r.inizio, adesso).removeSuffix(" · "), r.luogo).filter { it.isNotBlank() }.joinToString(" · ") else r.sotto
            if (sotto.isNotEmpty()) Text(sotto, color = col.sotto, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Il mese corrente da lunedì: oggi nell'accento, un puntino sotto i giorni con impegni, il giorno [scelto] cerchiato.
 * Ogni giorno si tocca ([onGiorno]) o si tiene premuto ([onApri]); il nome del mese apre il Calendario ([onMese]).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MiniMese(
    oggi: java.time.LocalDate, impegnati: Set<java.time.LocalDate>, col: Colori, modifier: Modifier, scelto: java.time.LocalDate?,
    onGiorno: (java.time.LocalDate) -> Unit, onApri: (java.time.LocalDate) -> Unit, onMese: () -> Unit,
) {
    val primo = oggi.withDayOfMonth(1)
    val vuoti = primo.dayOfWeek.value - 1
    val giorni = oggi.lengthOfMonth()
    val formato = java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", java.util.Locale.ITALIAN)
    val impegniTesto = stringResource(R.string.cal_con_impegni)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            oggi.month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.ITALIAN).replaceFirstChar { it.uppercase() },
            color = col.inchiostro, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(onClickLabel = stringResource(R.string.calendario), onClick = onMese),
        )
        Row {
            java.time.DayOfWeek.entries.forEach { d ->
                Text(
                    d.getDisplayName(java.time.format.TextStyle.NARROW_STANDALONE, java.util.Locale.ITALIAN), color = col.sotto, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
        for (settimana in 0 until (vuoti + giorni + 6) / 7) Row {
            for (k in 0 until 7) {
                val g = settimana * 7 + k - vuoti + 1
                if (g !in 1..giorni) { Box(Modifier.weight(1f).aspectRatio(1f)); continue }
                val data = primo.withDayOfMonth(g)
                val eOggi = data == oggi
                val eScelto = data == scelto
                val descrizione = data.format(formato) + if (data in impegnati) ", $impegniTesto" else ""
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                        .combinedClickable(onClick = { onGiorno(data) }, onLongClick = { onApri(data) })
                        .semantics { contentDescription = descrizione; selected = eScelto },
                    contentAlignment = Alignment.Center,
                ) {
                    if (eOggi) Box(Modifier.size(22.dp).background(col.accento, CircleShape))
                    if (eScelto) Box(Modifier.size(24.dp).border(2.dp, if (eOggi) col.inchiostro else col.accento, CircleShape))
                    Text(
                        "$g", fontSize = 11.sp, fontWeight = if (eOggi || eScelto) FontWeight.Bold else FontWeight.Medium,
                        color = if (eOggi) Color.White else if (eScelto) col.accento else if (data < oggi) col.sotto else col.inchiostro,
                    )
                    if (!eOggi && data in impegnati) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(4.dp).background(col.accento, CircleShape))
                }
            }
        }
    }
}

/** Un bottoncino tondo della suite, come quelli delle altre bolle. */
@Composable
private fun Pastiglia(testo: String, col: Colori, onClick: () -> Unit) {
    Text(
        testo, color = col.accento, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.background(col.riquadro, RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/**
 * «Sveglia e timer» (richiesta del proprietario, 29 novembre 2026, al posto dell'ora nella testata): tre righe separate
 * da una linea. Sveglia: la prossima (del telefono) e «+» per una nuova; Cronometro: gira qui, con Avvia, Pausa, Giro e
 * Azzera; Timer: conti alla rovescia rapidi che suonano nell'app dell'orologio (Eurise Orologio se c'è), e il tempo che
 * resta mentre va. Nessun permesso nuovo: SET_ALARM era già dichiarato.
 */
@Composable
internal fun BollaOrologio(model: PostazioneModel, col: Colori, largo: Boolean) {
    val context = LocalContext.current
    val adesso = model.adesso
    val prossima = remember(adesso.minute) { (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).nextAlarmClock?.triggerTime }
    val crono = model.cronometro
    // Il tempo che scorre: un decimo di secondo mentre il cronometro va, un secondo per il timer, niente se è tutto fermo.
    var ora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val timer = model.timerFine
    androidx.compose.runtime.LaunchedEffect(crono.va, timer) {
        while (crono.va || timer > 0L) {
            ora = System.currentTimeMillis()
            if (timer in 1..ora) { model.timerFinito(); break }
            kotlinx.coroutines.delay(if (crono.va) 100L else 1000L)
        }
        ora = System.currentTimeMillis()
    }
    Column {
        // Sveglia
        RigaOrologio(EuriseIcons.alarm(), stringResource(R.string.b_sveglia), col, onApri = { model.telefono.avvia(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }, valore = {
            if (prossima == null) Text(stringResource(R.string.b_sveglia_nessuna), color = col.sotto, fontSize = 14.sp)
            else {
                val quando = java.time.Instant.ofEpochMilli(prossima).atZone(java.time.ZoneId.systemDefault())
                Text(orario(prossima), color = col.inchiostro, fontSize = 22.sp, fontWeight = FontWeight.Light)
                Text(" " + giornoSveglia(quando.toLocalDate(), adesso.toLocalDate()), color = col.sotto, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }) {
            Pastiglia("+", col) { model.telefono.avvia(Intent(AlarmClock.ACTION_SET_ALARM)) }
        }
        Linea(col)
        // Cronometro
        RigaOrologio(EuriseIcons.clock(), stringResource(R.string.b_cronometro), col, onApri = null, valore = {
            Text(
                eu.eurise.postazione.data.Cronometro.testo(crono.tempo(ora)), color = if (crono.vuoto) col.sotto else col.inchiostro,
                fontSize = 22.sp, fontWeight = FontWeight.Light, style = TextStyle(fontFeatureSettings = "tnum"),
            )
            if (crono.giri.isNotEmpty()) Text(
                " " + stringResource(R.string.b_giro_n, crono.giri.size, eu.eurise.postazione.data.Cronometro.testo(crono.giri.last() - crono.giri.getOrElse(crono.giri.size - 2) { 0L })),
                color = col.sotto, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }) {
            when {
                crono.va -> {
                    TastoTondo(EuriseIcons.flag(), stringResource(R.string.b_giro), col) { model.cronometro { it.giro(System.currentTimeMillis()) } }
                    TastoTondo(EuriseIcons.pause(), stringResource(R.string.b_pausa), col) { model.cronometro { it.ferma(System.currentTimeMillis()) } }
                }
                crono.vuoto -> TastoTondo(EuriseIcons.play(), stringResource(R.string.b_avvia), col) { model.cronometro { it.avvia(System.currentTimeMillis()) } }
                else -> {
                    TastoTondo(EuriseIcons.refresh(), stringResource(R.string.b_azzera), col) { model.cronometro { eu.eurise.postazione.data.Cronometro() } }
                    TastoTondo(EuriseIcons.play(), stringResource(R.string.b_riprendi), col) { model.cronometro { it.avvia(System.currentTimeMillis()) } }
                }
            }
        }
        Linea(col)
        // Conto alla rovescia
        RigaOrologio(EuriseIcons.bell(), stringResource(R.string.b_timer), col, onApri = { model.telefono.avvia(Intent(AlarmClock.ACTION_SHOW_TIMERS)) }, valore = {
            if (timer > 0L) Text(
                eu.eurise.postazione.data.Cronometro.resta(timer - ora), color = col.accento, fontSize = 22.sp, fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }) {
            (if (largo) listOf(5, 10, 25) else listOf(5)).forEach { minuti ->
                Pastiglia(stringResource(R.string.b_timer_min, minuti), col) {
                    val ok = model.contoAllaRovescia(minuti * 60, context.getString(R.string.b_timer))
                    Toast.makeText(context, if (ok) context.getString(R.string.b_timer_partito, minuti) else context.getString(R.string.b_timer_no), Toast.LENGTH_SHORT).show()
                }
            }
            // Un tempo a scelta: lo chiede l'app dell'orologio.
            Pastiglia("…", col) { model.telefono.avvia(Intent(AlarmClock.ACTION_SET_TIMER)) }
        }
    }
}

/** Una riga di «Sveglia e timer»: simbolo, nome piccolo e valore a sinistra (il tocco apre l'orologio), tasti dal lato della mano. */
@Composable
private fun RigaOrologio(
    icona: androidx.compose.ui.graphics.vector.ImageVector, nome: String, col: Colori, onApri: (() -> Unit)?,
    valore: @Composable () -> Unit, tasti: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).then(if (onApri != null) Modifier.clickable(onClick = onApri) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(icona, null, Modifier.padding(end = 10.dp).size(18.dp), tint = col.accento)
            Column {
                Text(nome, color = col.sotto, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Row(verticalAlignment = Alignment.Bottom) { valore() }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { tasti() }
    }
}

/** Un tasto tondo con un simbolo, tutti della stessa misura (Avvia, Pausa, Giro, Azzera). */
@Composable
private fun TastoTondo(icona: androidx.compose.ui.graphics.vector.ImageVector, descrizione: String, col: Colori, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).background(col.riquadro, CircleShape).clickable(onClickLabel = descrizione, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { androidx.compose.material3.Icon(icona, descrizione, Modifier.size(17.dp), tint = col.accento) }
}

@Composable
private fun Linea(col: Colori) = Box(Modifier.padding(start = 28.dp).fillMaxWidth().height(1.dp).background(col.riga))

/** «oggi», «domani», «lun 30». */
@Composable
private fun giornoSveglia(giorno: java.time.LocalDate, oggi: java.time.LocalDate): String = when (giorno) {
    oggi -> stringResource(R.string.b_oggi)
    oggi.plusDays(1) -> stringResource(R.string.b_domani)
    else -> giorno.format(java.time.format.DateTimeFormatter.ofPattern("EEE d", java.util.Locale.getDefault()))
}

/** «Promemoria»: scrivi e diventa una cosa da fare per oggi o una nota nell'app Eurise. */
@Composable
internal fun BollaPromemoria(model: PostazioneModel, col: Colori) {
    val context = LocalContext.current
    var testo by remember { mutableStateOf("") }
    BasicTextField(
        testo, { testo = it }, Modifier.fillMaxWidth().background(col.riquadro, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        textStyle = TextStyle(color = col.inchiostro, fontSize = 14.5.sp), cursorBrush = SolidColor(col.accento),
        decorationBox = { campo -> if (testo.isEmpty()) Text(stringResource(R.string.b_promemoria_scrivi), color = col.sotto, fontSize = 14.5.sp); campo() },
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, if (model.mancino) Alignment.Start else Alignment.End)) {
        fun salva(nota: Boolean) = model.promemoria(testo, nota) { ok ->
            if (ok) testo = ""
            Toast.makeText(context, if (ok) (if (nota) R.string.b_nota_salvata else R.string.b_cosa_salvata) else R.string.b_senza_eurise_breve, Toast.LENGTH_SHORT).show()
        }
        Pastiglia(stringResource(R.string.b_come_nota), col) { salva(true) }
        Pastiglia(stringResource(R.string.b_come_cosa), col) { salva(false) }
    }
}

/** I codici di verifica nelle notifiche arrivate (SMS, email, app): il tocco li copia come dato sensibile. */
internal fun codici(avvisi: List<Avviso>): List<Pair<String, Avviso>> {
    val parole = Regex("(?i)codice|code|otp|verifica|verification|password|pin")
    val numero = Regex("(?<![\\d.,])\\d{4,8}(?![\\d.,])")
    val ora = System.currentTimeMillis()
    return avvisi.filter { ora - it.quando < 15 * 60_000L && parole.containsMatchIn(it.testo + " " + it.titolo) }
        .mapNotNull { a -> numero.find(a.testo)?.value?.let { it to a } }
}

@Composable
internal fun BollaCodici(model: PostazioneModel, col: Colori, quante: Int) {
    val context = LocalContext.current
    val lista = codici(model.avvisi)
    if (!model.ascolto) { AccendiAscolto(col) { model.aggiorna() }; return }
    if (lista.isEmpty()) { Text(stringResource(R.string.b_codici_nessuno), color = col.sotto, fontSize = 13.sp); return }
    lista.take(maxOf(quante, 2)).forEach { (codice, a) ->
        Row(
            Modifier.fillMaxWidth().clickable {
                val clip = ClipData.newPlainText("codice", codice)
                clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
                Toast.makeText(context, R.string.b_codice_copiato, Toast.LENGTH_SHORT).show()
            }.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(codice, color = col.inchiostro, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 10.dp))
            Text(a.titolo, color = col.sotto, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.b_copia), color = col.accento, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * I widget delle altre app dentro una bolla (come nella Scrivania). Il widget lo disegna la sua app con le sue viste;
 * la Postazione resta senza rete. Uno per linguetta, ricordato con il suo numero.
 */
object Widget {
    private const val HOST = 4417
    private var host: AppWidgetHost? = null
    fun host(context: Context): AppWidgetHost = host ?: AppWidgetHost(context.applicationContext, HOST).also { host = it }
    private fun prefs(context: Context) = context.getSharedPreferences("postazione_widget", Context.MODE_PRIVATE)
    fun id(context: Context, linguetta: String): Int = prefs(context).getInt(linguetta, 0)
    fun salva(context: Context, linguetta: String, id: Int) = prefs(context).edit().putInt(linguetta, id).apply()
    fun togli(context: Context, linguetta: String) {
        val id = id(context, linguetta)
        if (id != 0) runCatching { host(context).deleteAppWidgetId(id) }
        prefs(context).edit().remove(linguetta).apply()
    }
}

@Composable
internal fun BollaWidget(linguetta: String, misura: Misura, col: Colori) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    var id by remember(linguetta) { mutableIntStateOf(Widget.id(context, linguetta)) }
    var inAttesa by remember { mutableIntStateOf(0) }
    val configura = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) { Widget.salva(context, linguetta, inAttesa); id = inAttesa }
        else runCatching { Widget.host(context).deleteAppWidgetId(inAttesa) }
    }
    val scegli = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val nuovo = r.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, inAttesa) ?: inAttesa
        if (r.resultCode != android.app.Activity.RESULT_OK) { runCatching { Widget.host(context).deleteAppWidgetId(nuovo) }; return@rememberLauncherForActivityResult }
        inAttesa = nuovo
        val info = manager.getAppWidgetInfo(nuovo)
        if (info?.configure != null) {
            runCatching {
                configura.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setComponent(info.configure).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, nuovo))
            }.onFailure { Widget.salva(context, linguetta, nuovo); id = nuovo }
        } else { Widget.salva(context, linguetta, nuovo); id = nuovo }
    }
    val info = if (id != 0) manager.getAppWidgetInfo(id) else null
    if (info == null) {
        Riga(stringResource(R.string.b_widget_vuoto), stringResource(R.string.b_widget_scegli), col) {
            val nuovo = Widget.host(context).allocateAppWidgetId()
            inAttesa = nuovo
            scegli.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, nuovo))
        }
        return
    }
    DisposableEffect(Unit) {
        runCatching { Widget.host(context).startListening() }
        onDispose { runCatching { Widget.host(context).stopListening() } }
    }
    val alto = when (misura) { Misura.Piccola -> 110.dp; Misura.Media -> 180.dp; Misura.Larga -> 130.dp; Misura.Grande -> 260.dp }
    AndroidView(
        factory = { ctx -> Widget.host(ctx).createView(ctx.applicationContext, id, info).apply { setAppWidget(id, info) } },
        modifier = Modifier.fillMaxWidth().height(alto),
    )
}
