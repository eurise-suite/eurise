package eu.eurise.feature.bilancio

import eu.eurise.core.designsystem.component.ground
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import eu.eurise.core.designsystem.component.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.bilancio.BilancioStore
import eu.eurise.core.bilancio.Categoria
import eu.eurise.core.bilancio.Cattura
import eu.eurise.core.bilancio.Conti
import eu.eurise.core.bilancio.Lettore
import eu.eurise.core.bilancio.Mese
import eu.eurise.core.bilancio.Movimento
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.designsystem.theme.CalendarTint
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

private enum class Vista { Home, Grafici, Andamento, Ricorrenti, Archivio, Fonti }

/** I tipi di grafico a scelta (tavola BilancioAndamento, «Grafici»): la scelta resta per tutte le viste. */
private val Grafici = listOf("Torta", "Barre", "Linee", "Aree", "Tabella")

@Composable
private fun tinta(c: Categoria): Color = CalendarTint.named(c.tinta).let { if (isSystemInDarkTheme()) it.dark else it.light }

private fun euro(c: Long, segno: Boolean = false) = Conti.euro(c, segno) + " €"

/**
 * Il Bilancio nelle Note (tavole approvate il 29 novembre 2026): Mio e Famiglia, il mese, dodici mesi, dove vanno i soldi
 * rispetto ai tetti, i grafici a scelta, l'andamento per categoria, i ricorrenti, l'archivio mensile e annuale e le fonti.
 * [attesa] apre subito la spesa arrivata dalla notifica, da confermare.
 */
@Composable
fun BilancioRoute(onBack: () -> Unit, attesa: Boolean = false) {
    val context = LocalContext.current
    val store = remember { BilancioStore(context) }
    var giro by remember { mutableIntStateOf(0) }
    val tutti = remember(giro) { store.movimenti() }
    var famiglia by remember { mutableStateOf(false) }
    val movimenti = if (famiglia) tutti.filter { it.famiglia } else tutti
    // Il conto di famiglia dalla Chat (cifrato nella chat di famiglia); senza la Chat la vista Famiglia non c'è.
    var statoFam by remember { mutableStateOf<eu.eurise.core.bilancio.Famiglia.Stato?>(null) }
    LaunchedEffect(famiglia, giro) {
        statoFam = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            eu.eurise.core.bilancio.Famiglia.stato(context, YearMonth.now())
        }
    }
    val conChat = statoFam != null && statoFam !is eu.eurise.core.bilancio.Famiglia.Stato.SenzaChat
    var vista by remember { mutableStateOf(Vista.Home) }
    var nuovo by remember { mutableStateOf(if (attesa) store.inAttesa() else null) }
    var tettoDi by remember { mutableStateOf<Categoria?>(null) }
    BackHandler { if (vista != Vista.Home) vista = Vista.Home else onBack() }
    val oggi = LocalDate.now()
    // Scontrini fotografati (fonte «Scontrini»): la foto la legge Eurise Leggi e poi si cancella.
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var leggendo by remember { mutableStateOf(false) }
    var sceltaScontrino by remember { mutableStateOf(false) }
    var scatto by remember { mutableStateOf<android.net.Uri?>(null) }
    fun dopoScontrino(uri: android.net.Uri?) {
        if (uri == null) return
        leggendo = true
        scope.launch {
            when (val e = Scontrino.leggi(context, uri)) {
                is Scontrino.Esito.Letto -> nuovo = e.m.copy(famiglia = famiglia)
                Scontrino.Esito.SenzaLeggi -> android.widget.Toast.makeText(context, R.string.bl_sc_senza_leggi, android.widget.Toast.LENGTH_LONG).show()
                Scontrino.Esito.SenzaLingua -> {
                    android.widget.Toast.makeText(context, R.string.bl_sc_lingua, android.widget.Toast.LENGTH_LONG).show()
                    eu.eurise.core.data.docs.ReadClient.setupIntent(context)?.let { runCatching { context.startActivity(it) } }
                }
                Scontrino.Esito.NonLetto -> android.widget.Toast.makeText(context, R.string.bl_sc_non_letto, android.widget.Toast.LENGTH_LONG).show()
            }
            leggendo = false
        }
    }
    val fotocamera = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicture()) { ok ->
        dopoScontrino(if (ok) scatto else null)
    }
    // L'app Eurise dichiara la fotocamera (Scanner): senza il permesso Android non la lascerebbe aprire per lo scontrino.
    fun scatta() {
        val (_, uri) = Scontrino.nuovo(context)
        scatto = uri
        runCatching { fotocamera.launch(uri) }
    }
    val permesso = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) scatta()
    }
    val galleria = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        dopoScontrino(uri)
    }
    val mese = Conti.mese(movimenti, YearMonth.from(oggi))

    Column(Modifier.fillMaxSize().ground().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { if (vista != Vista.Home) vista = Vista.Home else onBack() }, contentAlignment = Alignment.Center) {
                Icon(EuriseIcons.chevronLeft(), stringResource(R.string.bl_indietro), Modifier.size(22.dp))
            }
            Text(stringResource(titolo(vista)), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            if (vista == Vista.Home && (conChat || famiglia)) Seg(listOf(stringResource(R.string.bl_mio), stringResource(R.string.bl_famiglia)), if (famiglia) 1 else 0) { famiglia = it == 1 }
        }
        Box(Modifier.weight(1f)) {
            when (vista) {
                Vista.Home -> {
                    val f = statoFam
                    if (famiglia && f is eu.eurise.core.bilancio.Famiglia.Stato.Pronto) FamigliaHome(f.conto)
                    else Home(store, movimenti, mese, famiglia, onVista = { vista = it }, onTetto = { tettoDi = it }, onTogli = { store.togli(it.id); giro++ },
                        senzaStanza = famiglia && f is eu.eurise.core.bilancio.Famiglia.Stato.SenzaStanza)
                }
                Vista.Grafici -> GraficiVista(store, movimenti)
                Vista.Andamento -> AndamentoVista(movimenti)
                Vista.Ricorrenti -> RicorrentiVista(movimenti)
                Vista.Archivio -> ArchivioVista(movimenti) { testo ->
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_TEXT, testo), null))
                }
                Vista.Fonti -> FontiVista(store)
            }
        }
        if (vista == Vista.Home) Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            if (store.accesa(BilancioStore.Fonte.Scontrini)) Bottone(stringResource(if (leggendo) R.string.bl_sc_leggo else R.string.bl_scontrino), pieno = false) {
                if (!leggendo) sceltaScontrino = true
            }
            Bottone(stringResource(R.string.bl_entrata), pieno = false) { nuovo = Movimento("", oggi, 1, Categoria.Stipendio, "", famiglia = famiglia) }
            Bottone(stringResource(R.string.bl_spesa), pieno = true) { nuovo = Movimento("", oggi, -1, Categoria.Spesa, "", famiglia = famiglia) }
        }
    }
    nuovo?.let { m ->
        Aggiungi(m, onChiudi = { if (attesa) store.inAttesa(null); nuovo = null }) { salvato, sempre ->
            store.aggiungi(salvato)
            if (salvato.descrizione.isNotBlank()) store.automatico(salvato.descrizione, sempre)
            store.inAttesa(null)
            context.getSystemService(android.app.NotificationManager::class.java)?.cancel(Cattura.ID)
            nuovo = null; giro++
        }
    }
    if (sceltaScontrino) AlertDialog(
        onDismissRequest = { sceltaScontrino = false },
        title = { Text(stringResource(R.string.bl_scontrino)) },
        text = { Text(stringResource(R.string.bl_sc_aiuto)) },
        confirmButton = {
            TextButton({
                sceltaScontrino = false
                if (context.checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) scatta()
                else permesso.launch(android.Manifest.permission.CAMERA)
            }) { Text(stringResource(R.string.bl_sc_foto)) }
        },
        dismissButton = {
            TextButton({
                sceltaScontrino = false
                galleria.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Text(stringResource(R.string.bl_sc_galleria)) }
        },
    )
    tettoDi?.let { c ->
        Tetto(c, store.tetti()[c] ?: 0L, onChiudi = { tettoDi = null }) { store.tetto(c, it); tettoDi = null; giro++ }
    }
}

private fun titolo(v: Vista) = when (v) {
    Vista.Home -> R.string.bl_titolo; Vista.Grafici -> R.string.bl_grafici; Vista.Andamento -> R.string.bl_andamento
    Vista.Ricorrenti -> R.string.bl_ricorrenti; Vista.Archivio -> R.string.bl_archivio; Vista.Fonti -> R.string.bl_fonti
}

@Composable
private fun Home(
    store: BilancioStore, movimenti: List<Movimento>, mese: Mese, famiglia: Boolean,
    onVista: (Vista) -> Unit, onTetto: (Categoria) -> Unit, onTogli: (Movimento) -> Unit, senzaStanza: Boolean = false,
) {
    val oggi = LocalDate.now()
    val tetti = remember(movimenti) { store.tetti() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Scheda {
                Text(stringResource(R.string.bl_resta_mese, oggi.month.getDisplayName(TextStyle.FULL, Locale.ITALIAN).uppercase()), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(euro(mese.resta, true), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = if (mese.resta >= 0) Verde else Rosso)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Cifra(stringResource(R.string.bl_entrate), euro(mese.entrate), Verde, Modifier.weight(1f))
                    Cifra(stringResource(R.string.bl_uscite), euro(mese.uscite), Rosso, Modifier.weight(1f))
                }
                if (famiglia) Text(stringResource(if (senzaStanza) R.string.bl_famiglia_scegli else R.string.bl_famiglia_nota), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Vista.Grafici, Vista.Andamento, Vista.Ricorrenti, Vista.Archivio, Vista.Fonti).forEach { v ->
                    Pillola(stringResource(titolo(v)), false) { onVista(v) }
                }
            }
        }
        item {
            Scheda {
                Text(stringResource(R.string.bl_12_mesi), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Linee(Conti.mesi(movimenti, YearMonth.from(oggi), 12))
            }
        }
        item {
            Scheda {
                Text(stringResource(R.string.bl_dove_vanno), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val righe = Categoria.entries.filter { !it.entrata }.map { it to (mese.perCategoria[it] ?: 0L) }.filter { (c, v) -> v > 0 || (tetti[c] ?: 0) > 0 }
                if (righe.isEmpty()) Text(stringResource(R.string.bl_vuoto), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                righe.sortedByDescending { it.second }.forEach { (c, v) ->
                    val tetto = tetti[c] ?: 0L
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onTetto(c) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(tinta(c)))
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(stringResource(Cattura.nomeCategoria(c)), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            if (tetto > 0) Barra(v.toFloat() / tetto, if (v > tetto) Rosso else tinta(c))
                        }
                        Text(euro(v) + if (tetto > 0) " / " + Conti.euro(tetto) else "", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (tetto in 1 until v) Rosso else MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text(stringResource(R.string.bl_tocca_tetto), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val ultimi = movimenti.sortedByDescending { it.giorno }.take(30)
        if (ultimi.isNotEmpty()) item { Text(stringResource(R.string.bl_ultimi), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(ultimi, key = { it.id }) { m -> RigaMovimento(m, onTogli) }
    }
}

/**
 * La famiglia (tavola BilancioFamiglia): il mese di tutti dalla Chat, cifrato nella chat di famiglia: quanto speso sul
 * tetto, chi ha speso quanto, dove vanno i soldi con i tetti comuni, dodici mesi e gli ultimi movimenti con chi li ha fatti.
 * I tetti comuni si cambiano nella Chat (scheda Bilancio).
 */
@Composable
private fun FamigliaHome(c: eu.eurise.core.bilancio.Famiglia.Conto) {
    val oggi = LocalDate.now()
    fun cat(n: String) = Categoria.entries.firstOrNull { it.name == n }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Scheda {
                Text(stringResource(R.string.bl_fam_mese, oggi.month.getDisplayName(TextStyle.FULL, Locale.ITALIAN).uppercase(), c.stanza), fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(euro(c.uscite), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = if (c.tetto in 1 until c.uscite) Rosso else MaterialTheme.colorScheme.onSurface)
                if (c.tetto > 0) {
                    Barra(c.uscite.toFloat() / c.tetto, if (c.uscite > c.tetto) Rosso else Verde)
                    Text(if (c.uscite <= c.tetto) stringResource(R.string.bl_fam_resta, euro(c.tetto - c.uscite), euro(c.tetto))
                        else stringResource(R.string.bl_fam_oltre, euro(c.uscite - c.tetto), euro(c.tetto)), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (c.entrate > 0) Cifra(stringResource(R.string.bl_entrate), euro(c.entrate), Verde, Modifier.fillMaxWidth())
            }
        }
        if (c.chi.isNotEmpty()) item {
            Scheda {
                Text(stringResource(R.string.bl_fam_chi), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                c.chi.forEach { (chi, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(chi, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text(euro(v), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Scheda {
                Text(stringResource(R.string.bl_12_mesi), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val m = YearMonth.from(oggi)
                Linee(c.anno.mapIndexed { i, (u, e) -> Mese(m.minusMonths((c.anno.size - 1 - i).toLong()), e, u, emptyMap()) })
            }
        }
        if (c.categorie.isNotEmpty()) item {
            Scheda {
                Text(stringResource(R.string.bl_dove_vanno), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                c.categorie.forEach { (n, v, tetto) ->
                    val k = cat(n)
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(k?.let { tinta(it) } ?: Color.Gray))
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(k?.let { stringResource(Cattura.nomeCategoria(it)) } ?: n, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            if (tetto > 0) Barra(v.toFloat() / tetto, if (v > tetto) Rosso else (k?.let { tinta(it) } ?: Color.Gray))
                        }
                        Text(euro(v) + if (tetto > 0) " / " + Conti.euro(tetto) else "", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = if (tetto in 1 until v) Rosso else MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text(stringResource(R.string.bl_fam_tetti), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (c.ultimi.isNotEmpty()) item { Text(stringResource(R.string.bl_ultimi), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(c.ultimi.size) { i ->
            val v = c.ultimi[i]
            val k = cat(v.categoria)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(k?.let { tinta(it) } ?: Color.Gray))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    val nome = k?.let { stringResource(Cattura.nomeCategoria(it)) } ?: v.categoria
                    Text(v.descrizione.ifBlank { nome }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val g = runCatching { LocalDate.parse(v.giorno).format(DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)) }.getOrDefault(v.giorno)
                    Text(listOf(v.chi, nome, g).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(euro(v.centesimi, true), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (v.centesimi >= 0) Verde else Rosso)
            }
        }
        item { Text(stringResource(R.string.bl_fam_privacy), fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RigaMovimento(m: Movimento, onTogli: (Movimento) -> Unit) {
    var chiedi by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = {}, onLongClick = { chiedi = true })
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(tinta(m.categoria)))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(m.descrizione.ifBlank { stringResource(Cattura.nomeCategoria(m.categoria)) }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(m.giorno.format(DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)) + " · " + stringResource(Cattura.nomeCategoria(m.categoria)) +
                if (m.famiglia) " · " + stringResource(R.string.bl_famiglia) else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(euro(m.centesimi, true), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (m.centesimi >= 0) Verde else Rosso)
    }
    if (chiedi) AlertDialog(
        onDismissRequest = { chiedi = false },
        title = { Text(stringResource(R.string.bl_togli_titolo)) },
        text = { Text(m.descrizione + " · " + euro(m.centesimi, true)) },
        confirmButton = { TextButton({ chiedi = false; onTogli(m) }) { Text(stringResource(R.string.bl_togli)) } },
        dismissButton = { TextButton({ chiedi = false }) { Text(stringResource(R.string.bl_annulla)) } },
    )
}

/** Nuova spesa o entrata (o quella arrivata dalla notifica, da confermare). */
@Composable
private fun Aggiungi(iniziale: Movimento, onChiudi: () -> Unit, onSalva: (Movimento, Boolean) -> Unit) {
    var entrata by remember { mutableStateOf(iniziale.centesimi > 0) }
    var importo by remember { mutableStateOf(if (kotlin.math.abs(iniziale.centesimi) > 1) Conti.euro(iniziale.centesimi) else "") }
    var categoria by remember { mutableStateOf(iniziale.categoria) }
    var descrizione by remember { mutableStateOf(iniziale.descrizione) }
    var famiglia by remember { mutableStateOf(iniziale.famiglia) }
    var sempre by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text(stringResource(if (iniziale.fonte != "mano") R.string.bl_chiedi else if (entrata) R.string.bl_nuova_entrata else R.string.bl_nuova_spesa)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Seg(listOf(stringResource(R.string.bl_spesa), stringResource(R.string.bl_entrata)), if (entrata) 1 else 0) {
                    entrata = it == 1
                    if (categoria.entrata != entrata) categoria = if (entrata) Categoria.AltreEntrate else Categoria.AltreUscite
                }
                OutlinedTextField(importo, { importo = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12) }, label = { Text(stringResource(R.string.bl_importo)) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), suffix = { Text("€") })
                OutlinedTextField(descrizione, { descrizione = it.take(80) }, label = { Text(stringResource(R.string.bl_descrizione)) }, singleLine = true)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Categoria.entries.filter { it.entrata == entrata }.forEach { c -> Pillola(stringResource(Cattura.nomeCategoria(c)), categoria == c) { categoria = c } }
                }
                Interruttore(stringResource(R.string.bl_anche_famiglia), famiglia) { famiglia = it }
                if (descrizione.isNotBlank()) Interruttore(stringResource(R.string.bl_sempre, descrizione.take(24)), sempre) { sempre = it }
            }
        },
        confirmButton = {
            TextButton({
                val c = Lettore.centesimi(importo) ?: return@TextButton
                if (c <= 0) return@TextButton
                onSalva(iniziale.copy(centesimi = if (entrata) c else -c, categoria = categoria, descrizione = descrizione.trim(), famiglia = famiglia), sempre)
            }) { Text(stringResource(R.string.bl_aggiungi)) }
        },
        dismissButton = { TextButton(onChiudi) { Text(stringResource(if (iniziale.fonte != "mano") R.string.bl_no else R.string.bl_annulla)) } },
    )
}

@Composable
private fun Tetto(c: Categoria, attuale: Long, onChiudi: () -> Unit, onSalva: (Long) -> Unit) {
    var testo by remember { mutableStateOf(if (attuale > 0) Conti.euro(attuale) else "") }
    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text(stringResource(R.string.bl_tetto_di, stringResource(Cattura.nomeCategoria(c)))) },
        text = {
            OutlinedTextField(testo, { testo = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' }.take(12) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), suffix = { Text("€") }, label = { Text(stringResource(R.string.bl_tetto_mese)) })
        },
        confirmButton = { TextButton({ onSalva(Lettore.centesimi(testo) ?: 0L) }) { Text(stringResource(R.string.bl_salva)) } },
        dismissButton = { TextButton({ onSalva(0L) }) { Text(stringResource(R.string.bl_nessun_tetto)) } },
    )
}

/** «Grafici»: torta, barre, linee, aree o tabella, uscite o entrate del mese (la scelta resta). */
@Composable
private fun GraficiVista(store: BilancioStore, movimenti: List<Movimento>) {
    var tipo by remember { mutableStateOf(store.grafico) }
    var entrate by remember { mutableStateOf(false) }
    val oggi = YearMonth.now()
    val del = movimenti.filter { YearMonth.from(it.giorno) == oggi && (it.centesimi > 0) == entrate }
    val fette = del.groupBy { it.categoria }.mapValues { (_, l) -> l.sumOf { kotlin.math.abs(it.centesimi) } }.toList().sortedByDescending { it.second }
    val totale = fette.sumOf { it.second }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Grafici.forEach { g -> Pillola(stringResource(nomeGrafico(g)), tipo == g) { tipo = g; store.grafico = g } }
            }
        }
        item { Seg(listOf(stringResource(R.string.bl_uscite), stringResource(R.string.bl_entrate)), if (entrate) 1 else 0) { entrate = it == 1 } }
        item {
            Scheda {
                if (fette.isEmpty()) Text(stringResource(R.string.bl_vuoto), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else {
                    val colori = fette.map { tinta(it.first) }
                    when (tipo) {
                        "Torta" -> Torta(fette.map { it.second }, colori, euro(totale))
                        "Barre" -> BarreOrizzontali(fette.map { it.second }, colori)
                        "Linee", "Aree" -> {
                            // L'andamento dei mesi per le prime categorie, linee o aree.
                            val mesi = Conti.mesi(movimenti, oggi, 6)
                            Serie(fette.take(4).map { (c, _) -> mesi.map { m -> if (entrate) 0L else m.perCategoria[c] ?: 0L } to tinta(c) }, aree = tipo == "Aree")
                        }
                        else -> Unit
                    }
                }
            }
        }
        items(fette, key = { it.first.name }) { (c, v) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(tinta(c)))
                Text(stringResource(Cattura.nomeCategoria(c)), fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
                Text((if (totale > 0) (v * 100 / totale).toString() + "%  " else ""), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(euro(v), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun nomeGrafico(g: String) = when (g) {
    "Torta" -> R.string.bl_g_torta; "Barre" -> R.string.bl_g_barre; "Linee" -> R.string.bl_g_linee; "Aree" -> R.string.bl_g_aree; else -> R.string.bl_g_tabella
}

/** «Andamento»: uscite per categoria mese per mese, e cosa cambia rispetto all'anno prima. */
@Composable
private fun AndamentoVista(movimenti: List<Movimento>) {
    var periodo by remember { mutableIntStateOf(6) }
    val oggi = YearMonth.now()
    val mesi = Conti.mesi(movimenti, oggi, periodo)
    val categorie = Categoria.entries.filter { !it.entrata && mesi.any { m -> (m.perCategoria[it] ?: 0) > 0 } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Seg(listOf("3", "6", "12", "24").map { stringResource(R.string.bl_mesi_n, it.toInt()) }, listOf(3, 6, 12, 24).indexOf(periodo)) { periodo = listOf(3, 6, 12, 24)[it] } }
        item {
            Scheda {
                val colori = categorie.map { tinta(it) }
                Pile(mesi.map { m -> categorie.map { m.perCategoria[it] ?: 0L } }, colori, mesi.map { it.mese.month.getDisplayName(TextStyle.SHORT, Locale.ITALIAN) })
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    categorie.forEach { c -> Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).clip(CircleShape).background(tinta(c))); Text(" " + stringResource(Cattura.nomeCategoria(c)), fontSize = 11.5.sp) } }
                }
            }
        }
        // Cosa cambia: la stessa categoria negli ultimi 12 mesi contro i 12 prima.
        val ora = Conti.mesi(movimenti, oggi, 12); val prima = Conti.mesi(movimenti, oggi.minusMonths(12), 12)
        val cambi = Categoria.entries.filter { !it.entrata }.mapNotNull { c ->
            val a = ora.sumOf { it.perCategoria[c] ?: 0L }; val b = prima.sumOf { it.perCategoria[c] ?: 0L }
            if (a == 0L || b == 0L) null else Triple(c, a, (a - b) * 100 / b)
        }.sortedByDescending { kotlin.math.abs(it.third) }.take(4)
        if (cambi.isNotEmpty()) item {
            Scheda {
                Text(stringResource(R.string.bl_cosa_cambia), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                cambi.forEach { (c, a, p) ->
                    Text(stringResource(R.string.bl_cambio, stringResource(Cattura.nomeCategoria(c)), (if (p >= 0) "+" else "") + p, Conti.euro(a / 12)), fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
private fun RicorrentiVista(movimenti: List<Movimento>) {
    val r = Conti.ricorrenti(movimenti, LocalDate.now())
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(stringResource(R.string.bl_ricorrenti_totale, euro(r.sumOf { it.medio })), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
        if (r.isEmpty()) item { Text(stringResource(R.string.bl_ricorrenti_vuoto), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(r, key = { it.descrizione }) { x ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(tinta(x.categoria)))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(x.descrizione, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.bl_ogni_mese_il, x.giornoDelMese, x.mesi), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(euro(x.medio), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** L'archivio: mesi chiusi e anni, con il confronto; «Esporta» manda il CSV dove si vuole. */
@Composable
private fun ArchivioVista(movimenti: List<Movimento>, onEsporta: (String) -> Unit) {
    var anni by remember { mutableStateOf(false) }
    val righe = if (anni) Conti.archivioAnni(movimenti) else Conti.archivioMesi(movimenti, LocalDate.now())
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Seg(listOf(stringResource(R.string.bl_mesi), stringResource(R.string.bl_anni)), if (anni) 1 else 0) { anni = it == 1 }
                Spacer(Modifier.weight(1f))
                Pillola(stringResource(R.string.bl_esporta), false) { onEsporta(Conti.csv(movimenti)) }
            }
        }
        if (righe.isEmpty()) item { Text(stringResource(R.string.bl_archivio_vuoto), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(righe, key = { it.mese.toString() + anni }) { m ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (anni) m.mese.year.toString() else m.mese.month.getDisplayName(TextStyle.FULL, Locale.ITALIAN).replaceFirstChar { it.uppercase() } + " " + m.mese.year,
                        fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.bl_entrate_uscite, euro(m.entrate), euro(m.uscite)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(euro(m.resta, true), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (m.resta >= 0) Verde else Rosso)
            }
        }
    }
}

/** Le fonti, tutte spente di base: accendendo si legge prima cosa viene letto e dove resta. */
@Composable
private fun FontiVista(store: BilancioStore) {
    val context = LocalContext.current
    var giro by remember { mutableIntStateOf(0) }
    var chiedi by remember { mutableStateOf<BilancioStore.Fonte?>(null) }
    val mittenti = remember(giro) { store.mittenti() }
    val app = remember {
        val pm = context.packageManager
        pm.getInstalledApplications(0).filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .map { it.packageName to pm.getApplicationLabel(it).toString() }.sortedBy { it.second.lowercase() }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(stringResource(R.string.bl_fonti_aiuto), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(BilancioStore.Fonte.entries.toList(), key = { it.name }) { f ->
            val pronta = true
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(nomeFonte(f)), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(if (pronta) descrFonte(f) else R.string.bl_f_presto), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Tacchette(10)
                }
                Switch(store.accesa(f), enabled = pronta, onCheckedChange = { on -> if (on) chiedi = f else { store.accendi(f, false); giro++ } })
            }
        }
        item { Text(stringResource(R.string.bl_mittenti), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(app, key = { it.first }) { (pkg, nome) ->
            val dentro = pkg in mittenti
            if (dentro || BilancioStore.MITTENTI.any { pkg.startsWith(it.substringBeforeLast('.')) } || nome.contains(Regex("(?i)banca|bank|pay|poste|carta|fineco|satispay|revolut|hype|n26|ing"))) {
                Interruttore(nome, dentro) { on -> store.mittenti(if (on) mittenti + pkg else mittenti - pkg); giro++ }
            }
        }
    }
    chiedi?.let { f ->
        AlertDialog(
            onDismissRequest = { chiedi = null },
            title = { Text(stringResource(nomeFonte(f))) },
            text = { Text(stringResource(R.string.bl_f_avviso)) },
            confirmButton = { TextButton({ store.accendi(f, true); chiedi = null; giro++ }) { Text(stringResource(R.string.bl_accendi)) } },
            dismissButton = { TextButton({ chiedi = null }) { Text(stringResource(R.string.bl_annulla)) } },
        )
    }
}

private fun nomeFonte(f: BilancioStore.Fonte) = when (f) {
    BilancioStore.Fonte.Notifiche -> R.string.bl_f_notifiche; BilancioStore.Fonte.Sms -> R.string.bl_f_sms
    BilancioStore.Fonte.Email -> R.string.bl_f_email; BilancioStore.Fonte.Scontrini -> R.string.bl_f_scontrini
}

private fun descrFonte(f: BilancioStore.Fonte) = when (f) {
    BilancioStore.Fonte.Notifiche -> R.string.bl_f_notifiche_d; BilancioStore.Fonte.Sms -> R.string.bl_f_sms_d
    BilancioStore.Fonte.Email -> R.string.bl_f_email_d; BilancioStore.Fonte.Scontrini -> R.string.bl_f_scontrini_d
}

// --- Pezzi comuni ---

private val Verde = Color(0xFF3F7A4C)
private val Rosso = Color(0xFFA4502E)

@Composable
private fun Scheda(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun Cifra(nome: String, valore: String, colore: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.background).padding(10.dp)) {
        Text(nome, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valore, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = colore)
    }
}

@Composable
private fun Barra(frazione: Float, colore: Color) {
    Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.outlineVariant)) {
        Box(Modifier.fillMaxWidth(frazione.coerceIn(0f, 1f)).height(7.dp).clip(RoundedCornerShape(4.dp)).background(colore))
    }
}

@Composable
private fun Pillola(testo: String, scelta: Boolean, onClick: () -> Unit) {
    Text(
        testo, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        color = if (scelta) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (scelta) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@Composable
private fun Bottone(testo: String, pieno: Boolean, onClick: () -> Unit) {
    Text(
        "+ $testo", fontSize = 14.5.sp, fontWeight = FontWeight.Bold,
        color = if (pieno) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
        modifier = Modifier.clip(RoundedCornerShape(24.dp)).background(if (pieno) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
    )
}

@Composable
private fun Seg(voci: List<String>, scelta: Int, onScelta: (Int) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(3.dp)) {
        voci.forEachIndexed { i, v ->
            Text(
                v, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                color = if (i == scelta) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(11.dp)).background(if (i == scelta) MaterialTheme.colorScheme.background else Color.Transparent)
                    .clickable { onScelta(i) }.padding(horizontal = 11.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun Interruttore(testo: String, acceso: Boolean, onCambia: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(testo, fontSize = 13.5.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(acceso, onCheckedChange = onCambia)
    }
}

/** Le 10 tacchette della privacy (regola della suite): tutto resta sul telefono, quindi piene. */
@Composable
private fun Tacchette(n: Int) {
    Row(Modifier.padding(top = 4.dp).semantics { contentDescription = "$n su 10" }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(10) { i -> Box(Modifier.width(4.dp).height(10.dp).clip(RoundedCornerShape(2.dp)).background(if (i < n) Verde else MaterialTheme.colorScheme.outlineVariant)) }
    }
}

// --- Grafici, disegnati qui (nessuna libreria) ---

@Composable
private fun Linee(mesi: List<Mese>) {
    val linea = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        val alto = mesi.maxOfOrNull { max(it.entrate, it.uscite) }?.takeIf { it > 0 } ?: return@Canvas
        val passo = size.width / (mesi.size - 1).coerceAtLeast(1)
        fun y(v: Long) = size.height - v.toFloat() / alto * size.height * 0.92f
        drawLine(linea, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        listOf(Verde to mesi.map { it.entrate }, Rosso to mesi.map { it.uscite }).forEach { (c, valori) ->
            val p = Path()
            valori.forEachIndexed { i, v -> if (i == 0) p.moveTo(0f, y(v)) else p.lineTo(i * passo, y(v)) }
            drawPath(p, c, style = Stroke(2.4.dp.toPx()))
        }
    }
}

@Composable
private fun Torta(valori: List<Long>, colori: List<Color>, centro: String) {
    val fondo = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(210.dp)) {
            val tot = valori.sum().toFloat().takeIf { it > 0 } ?: return@Canvas
            var inizio = -90f
            valori.forEachIndexed { i, v ->
                val ampiezza = v / tot * 360f
                drawArc(colori[i], inizio, ampiezza, useCenter = false, style = Stroke(42.dp.toPx()), topLeft = Offset(21.dp.toPx(), 21.dp.toPx()),
                    size = Size(size.width - 42.dp.toPx(), size.height - 42.dp.toPx()))
                drawArc(fondo, inizio + ampiezza - 0.6f, 0.6f, useCenter = false, style = Stroke(42.dp.toPx()), topLeft = Offset(21.dp.toPx(), 21.dp.toPx()),
                    size = Size(size.width - 42.dp.toPx(), size.height - 42.dp.toPx()))
                inizio += ampiezza
            }
        }
        Text(centro, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun BarreOrizzontali(valori: List<Long>, colori: List<Color>) {
    val alto = valori.maxOrNull()?.takeIf { it > 0 } ?: return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        valori.forEachIndexed { i, v -> Box(Modifier.fillMaxWidth(v.toFloat() / alto).height(16.dp).clip(RoundedCornerShape(5.dp)).background(colori[i])) }
    }
}

@Composable
private fun Serie(serie: List<Pair<List<Long>, Color>>, aree: Boolean) {
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val alto = serie.flatMap { it.first }.maxOrNull()?.takeIf { it > 0 } ?: return@Canvas
        val n = serie.firstOrNull()?.first?.size ?: return@Canvas
        val passo = size.width / (n - 1).coerceAtLeast(1)
        fun y(v: Long) = size.height - v.toFloat() / alto * size.height * 0.92f
        serie.forEach { (valori, c) ->
            val p = Path()
            valori.forEachIndexed { i, v -> if (i == 0) p.moveTo(0f, y(v)) else p.lineTo(i * passo, y(v)) }
            if (aree) {
                val area = Path().apply { addPath(p); lineTo((n - 1) * passo, size.height); lineTo(0f, size.height); close() }
                drawPath(area, c.copy(alpha = 0.22f))
            }
            drawPath(p, c, style = Stroke(2.2.dp.toPx()))
        }
    }
}

@Composable
private fun Pile(mesi: List<List<Long>>, colori: List<Color>, etichette: List<String>) {
    Column {
        Canvas(Modifier.fillMaxWidth().height(160.dp)) {
            val alto = mesi.maxOfOrNull { it.sum() }?.takeIf { it > 0 } ?: return@Canvas
            val colonna = size.width / mesi.size
            mesi.forEachIndexed { i, pila ->
                var y = size.height
                pila.forEachIndexed { k, v ->
                    val h = v.toFloat() / alto * size.height * 0.95f
                    y -= h
                    drawRect(colori[k], Offset(i * colonna + colonna * 0.2f, y), Size(colonna * 0.6f, h))
                }
            }
        }
        Row(Modifier.fillMaxWidth()) { etichette.forEach { Text(it, fontSize = 10.5.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    }
}
