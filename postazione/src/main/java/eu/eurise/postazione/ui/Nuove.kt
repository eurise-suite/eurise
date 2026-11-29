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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import eu.eurise.postazione.PostazioneModel
import eu.eurise.postazione.R
import eu.eurise.postazione.data.Avviso
import eu.eurise.postazione.data.Misura
import eu.eurise.postazione.data.RigaSuite
import java.text.DateFormat
import java.util.Date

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
 * nell'accento e un puntino sui giorni con impegni, e accanto gli appuntamenti che vengono (larga); stretta, il mese sopra
 * e i primi appuntamenti sotto. Tocco sul mese: apre il Calendario.
 */
@Composable
internal fun BollaCalendario(model: PostazioneModel, c: eu.eurise.postazione.data.BollaSuite, col: Colori, largo: Boolean, n: Int) {
    val oggi = model.adesso.toLocalDate()
    val elenco: @Composable (Int) -> Unit = { quante ->
        if (c.righe.isEmpty()) Text(stringResource(R.string.b_niente), color = col.sotto, fontSize = 13.sp)
        else c.righe.take(quante).forEach { r -> RigaSuiteVista(r, col) { model.apriRigaSuite(r) } }
    }
    if (largo) Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        MiniMese(oggi, c.giorni, col, Modifier.weight(1f).clickable { model.apriSezione("calendar") })
        Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { elenco(maxOf(n, 4)) }
    } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MiniMese(oggi, c.giorni, col, Modifier.fillMaxWidth().clickable { model.apriSezione("calendar") })
        elenco(maxOf(n, 2))
    }
}

/** Il mese corrente da lunedì: oggi nell'accento, un puntino sotto i giorni con impegni. */
@Composable
private fun MiniMese(oggi: java.time.LocalDate, impegnati: Set<java.time.LocalDate>, col: Colori, modifier: Modifier) {
    val primo = oggi.withDayOfMonth(1)
    val vuoti = primo.dayOfWeek.value - 1
    val giorni = oggi.lengthOfMonth()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            oggi.month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.ITALIAN).replaceFirstChar { it.uppercase() },
            color = col.inchiostro, fontSize = 14.sp, fontWeight = FontWeight.Bold,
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
                Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                    if (g in 1..giorni) {
                        val data = primo.withDayOfMonth(g)
                        val eOggi = data == oggi
                        if (eOggi) Box(Modifier.size(22.dp).background(col.accento, CircleShape))
                        Text(
                            "$g", fontSize = 11.sp, fontWeight = if (eOggi) FontWeight.Bold else FontWeight.Medium,
                            color = if (eOggi) Color.White else if (data < oggi) col.sotto else col.inchiostro,
                        )
                        if (!eOggi && data in impegnati) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(4.dp).background(col.accento, CircleShape))
                    }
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

/** «Orologio»: la prossima sveglia e i timer rapidi, con l'app dell'orologio del telefono (Eurise Orologio se c'è). */
@Composable
internal fun BollaOrologio(model: PostazioneModel, col: Colori) {
    val context = LocalContext.current
    val prossima = remember { (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).nextAlarmClock?.triggerTime }
    Text(
        prossima?.let { stringResource(R.string.b_sveglia_alle, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it))) } ?: stringResource(R.string.b_sveglia_nessuna),
        color = col.inchiostro, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(1, 5, 10, 25).forEach { minuti ->
            Pastiglia(stringResource(R.string.b_timer_min, minuti), col) {
                val ok = model.telefono.avvia(
                    Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, minuti * 60)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true).putExtra(AlarmClock.EXTRA_MESSAGE, context.getString(R.string.b_orologio)),
                )
                Toast.makeText(context, if (ok) context.getString(R.string.b_timer_partito, minuti) else context.getString(R.string.b_timer_no), Toast.LENGTH_SHORT).show()
            }
        }
    }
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
            Text(codice, color = col.inchiostro, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 10.dp))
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
