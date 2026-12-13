package eu.eurise.read.traduttore

import eu.eurise.core.designsystem.component.accentSatin

import eu.eurise.core.designsystem.component.RoundButton
import eu.eurise.core.designsystem.component.ScreenTitle

import eu.eurise.core.designsystem.component.satin
import eu.eurise.core.designsystem.component.ground
import eu.eurise.core.designsystem.component.EuriseMenu
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import eu.eurise.core.designsystem.component.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import eu.eurise.core.designsystem.component.RiquadroTradotto
import eu.eurise.core.designsystem.component.TraduzioneSopra
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.designsystem.theme.EuriseTheme
import eu.eurise.core.suite.AppearanceContract
import eu.eurise.core.suite.SuiteAccess
import eu.eurise.read.R
import eu.eurise.read.translate.LettoreVivo
import eu.eurise.read.translate.Models
import eu.eurise.read.translate.TranslateActivity
import eu.eurise.read.translate.TranslateEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Il Traduttore (icona sua nel cassetto, dentro Eurise Leggi): testo, voce e foto, tutto sul telefono con i modelli
 * scaricati in Leggi. Arriva anche da «Traduci» sul testo selezionato e da «Condividi» (testo, audio, immagini).
 * Lingue e schede stanno in basso, sotto il pollice.
 */
class TraduttoreActivity : ComponentActivity() {
    sealed interface Arrivo {
        class Testo(val testo: String) : Arrivo
        class Audio(val uri: Uri) : Arrivo
        class Immagini(val uri: List<Uri>) : Arrivo
    }

    private val arrivo = mutableStateOf<Arrivo?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        leggi(intent)
        setContent { EuriseTheme { Surface(Modifier.fillMaxSize()) { Traduttore(arrivo) } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        leggi(intent)
    }

    /** Ciò che arriva da fuori: testo selezionato o condiviso, un audio o un'immagine (mai un nostro file). */
    private fun leggi(intent: Intent?) {
        intent ?: return
        val testo = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            ?: intent.getStringExtra(Intent.EXTRA_TEXT).takeIf { intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true }
        if (!testo.isNullOrBlank()) { arrivo.value = Arrivo.Testo(testo.take(5_000)); return }
        val tipo = intent.type.orEmpty()
        // Più foto insieme da Condividi (29 novembre 2026): ognuna passa dallo stesso controllo, al massimo 20.
        if (intent.action == Intent.ACTION_SEND_MULTIPLE && tipo.startsWith("image/")) {
            @Suppress("DEPRECATION")
            val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                .filter { SuiteAccess.isForeignUri(this, it) }.take(MAX_FOTO)
            if (uris.isNotEmpty()) arrivo.value = Arrivo.Immagini(uris)
            return
        }
        if (intent.action != Intent.ACTION_SEND) return
        @Suppress("DEPRECATION")
        val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.takeIf { SuiteAccess.isForeignUri(this, it) } ?: return
        arrivo.value = when {
            tipo.startsWith("audio/") || tipo == "application/ogg" -> Arrivo.Audio(uri)
            tipo.startsWith("image/") -> Arrivo.Immagini(listOf(uri))
            else -> null
        }
    }
}

private enum class Scheda { Testo, Voce, Foto }

/** Quante foto si traducono in una volta (scelte o condivise). */
private const val MAX_FOTO = 20

private fun nome(code: String): String = Locale.forLanguageTag(code).getDisplayLanguage(Locale.ITALIAN).replaceFirstChar { it.uppercase() }

private class Battuta(val mia: Boolean, val originale: String, val tradotta: String)

@Composable
private fun Traduttore(arrivo: MutableState<TraduttoreActivity.Arrivo?>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Un thread solo per i motori (Tesseract e traduzione non vanno usati da più thread insieme).
    val esecutore = remember { Executors.newSingleThreadExecutor() }
    val motore = remember { esecutore.asCoroutineDispatcher() }
    val traduttore = remember { TranslateEngine(context.applicationContext) }
    val lettore = remember { LettoreVivo(context.applicationContext) }
    val voce = remember { ConVoce(context) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val t = TextToSpeech(context.applicationContext) { }
        tts = t
        onDispose {
            t.shutdown()
            voce.chiudi()
            esecutore.execute { traduttore.close(); lettore.close() }
            esecutore.shutdown()
        }
    }
    var pronte by remember { mutableStateOf(Models.languages(context)) }
    // Di ritorno da «Lingue» le lingue scaricate sono subito pronte.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        pronte = Models.languages(context)
        onPauseOrDispose { }
    }
    var da by remember { mutableStateOf("en") }
    var a by remember { mutableStateOf(Locale.getDefault().language.takeIf { it in Models.LANGUAGES } ?: "it") }
    var scheda by remember { mutableStateOf(Scheda.Testo) }
    var testo by remember { mutableStateOf("") }
    var tradotto by remember { mutableStateOf("") }
    var avviso by remember { mutableStateOf<String?>(null) }
    val battute = remember { mutableStateListOf<Battuta>() }
    var foto by remember { mutableStateOf<Bitmap?>(null) }
    var riquadri by remember { mutableStateOf<Pair<Pair<Int, Int>, List<RiquadroTradotto>>?>(null) }
    // Più foto (scelte dalla Galleria o condivise): si sfogliano una alla volta; le traduzioni fatte restano finché
    // non cambiano le lingue, le immagini no (si ricaricano, così la memoria resta piccola).
    var coda by remember { mutableStateOf(listOf<Uri>()) }
    var indice by remember { mutableIntStateOf(0) }
    val tradotte = remember { mutableStateMapOf<Uri, Pair<Pair<Int, Int>, List<RiquadroTradotto>>>() }
    LaunchedEffect(da, a) { tradotte.clear() }

    // Mirino dal vivo: ogni secondo circa l'inquadratura si legge e si traduce, e i foglietti compaiono sopra il testo.
    var vistaFoto by remember { mutableStateOf<PreviewView?>(null) }
    var vivi by remember { mutableStateOf<Pair<Pair<Int, Int>, List<RiquadroTradotto>>?>(null) }
    LaunchedEffect(scheda, foto, vistaFoto, da, a) {
        vivi = null
        val v = vistaFoto
        if (scheda != Scheda.Foto || foto != null || v == null) return@LaunchedEffect
        while (true) {
            delay(900)
            val b = v.bitmap ?: continue
            val r = withContext(motore) { runCatching { lettore.traduci(b, da, a) }.getOrNull() }
            if (r == null) { avviso = context.getString(R.string.trd_manca_lingua); continue }
            avviso = null
            vivi = (b.width to b.height) to r.map { (p, t) -> RiquadroTradotto(p.sinistra, p.alto, p.destra, p.basso, t, p.testo) }
        }
    }

    fun parla(t: String, lingua: String) {
        tts?.let { runCatching { it.language = Locale.forLanguageTag(lingua); it.speak(t, TextToSpeech.QUEUE_FLUSH, null, "eurise-traduttore") } }
    }
    suspend fun traduci(t: String, from: String, to: String): String? = withContext(motore) {
        runCatching { traduttore.translate(t, from, to) }.onFailure {
            avviso = context.getString(if (it is TranslateEngine.MissingModel) R.string.trd_manca_lingua else R.string.tr_failed)
        }.getOrNull()
    }
    fun traduciImmagine(b: Bitmap, fatto: (Pair<Pair<Int, Int>, List<RiquadroTradotto>>) -> Unit = {}) {
        foto = b
        riquadri = null
        avviso = context.getString(R.string.trd_leggo)
        scope.launch {
            val r = withContext(motore) {
                runCatching { lettore.traduci(b, da, a) }.onFailure {
                    avviso = context.getString(
                        when (it) {
                            is LettoreVivo.MancaLettura, is TranslateEngine.MissingModel -> R.string.trd_manca_lingua
                            else -> R.string.tr_failed
                        },
                    )
                }.getOrNull()
            } ?: return@launch
            val pronta = (b.width to b.height) to r.map { (p, t) -> RiquadroTradotto(p.sinistra, p.alto, p.destra, p.basso, t, p.testo) }
            fatto(pronta)
            // Nel frattempo si è passati a un'altra foto: questa traduzione resta da parte, non si mostra.
            if (foto !== b) return@launch
            avviso = if (r.isEmpty()) context.getString(R.string.trd_niente_testo) else null
            riquadri = pronta
        }
    }
    fun apriFoto(i: Int) {
        val u = coda.getOrNull(i) ?: return
        indice = i
        scope.launch {
            val b = withContext(Dispatchers.IO) { carica(context, u) } ?: run { avviso = context.getString(R.string.tr_failed); return@launch }
            val pronta = tradotte[u]
            if (pronta != null) { foto = b; riquadri = pronta; avviso = null } else traduciImmagine(b) { tradotte[u] = it }
        }
    }
    fun apriCoda(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scheda = Scheda.Foto
        coda = uris.take(MAX_FOTO)
        tradotte.clear()
        apriFoto(0)
    }
    fun ascoltaAudio(uri: Uri) {
        scheda = Scheda.Voce
        avviso = context.getString(R.string.trd_ascolto_audio)
        voce.trascrivi(uri, da) { e ->
            when (e) {
                is ConVoce.Esito.Testo -> scope.launch {
                    avviso = null
                    traduci(e.testo, da, a)?.let { battute += Battuta(false, e.testo, it) }
                }
                ConVoce.Esito.MancaVoce -> avviso = context.getString(R.string.trd_manca_voce)
                ConVoce.Esito.MancaModello -> { avviso = context.getString(R.string.trd_manca_whisper); voce.apriModelli(context) }
                ConVoce.Esito.Niente -> avviso = context.getString(R.string.trd_niente_audio)
                ConVoce.Esito.Errore -> avviso = context.getString(R.string.trd_audio_errore)
            }
        }
    }

    // Ciò che arriva da fuori (Traduci sul testo selezionato, Condividi).
    LaunchedEffect(arrivo.value) {
        when (val x = arrivo.value) {
            is TraduttoreActivity.Arrivo.Testo -> { scheda = Scheda.Testo; testo = x.testo }
            is TraduttoreActivity.Arrivo.Audio -> ascoltaAudio(x.uri)
            is TraduttoreActivity.Arrivo.Immagini -> apriCoda(x.uri)
            null -> Unit
        }
        arrivo.value = null
    }
    // Il testo si traduce mentre si scrive, dopo una breve pausa.
    LaunchedEffect(testo, da, a) {
        if (testo.isBlank()) { tradotto = ""; return@LaunchedEffect }
        delay(450)
        traduci(testo.trim(), da, a)?.let { tradotto = it; avviso = null }
    }

    // Più foto insieme: GET_CONTENT con la scelta multipla, che la Galleria della suite (e le altre) rispetta. Prima la
    // scelta era di una foto sola e, scelte più foto, ne arrivava una (prova del proprietario, 29 novembre 2026).
    val scegliFoto = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> apriCoda(uris) }
    val scegliAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) ascoltaAudio(uri) }

    // Mano dominante della suite (dalla Scrivania dell'app Eurise, solo se è della suite); senza, destra.
    var sinistra by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val hub = if (context.packageName.endsWith(".debug")) "eu.eurise.hub.debug" else "eu.eurise.hub"
        sinistra = withContext(Dispatchers.IO) {
            runCatching {
                SuiteAccess.call(context, Uri.parse("content://" + AppearanceContract.authority(hub)), AppearanceContract.METHOD_HAND, null, null)
            }.getOrNull()?.getBoolean(AppearanceContract.KEY_LEFT)
        } ?: false
    }
    // In orizzontale il contenuto prende tutta l'altezza e lingue e schede vanno di lato (dal lato della mano): prima
    // stavano sotto e il mirino restava una striscia (prova del proprietario, 29 novembre 2026).
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
    val orizzontale = maxWidth > maxHeight && maxHeight < 600.dp
    val comandi: @Composable () -> Unit = {
        avviso?.let { Text(it, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
        if (pronte.size >= 2) {
            // Le lingue: «da» ⇄ «a», sotto il pollice.
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                SceltaLingua(da, pronte, Modifier.weight(1f)) { da = it }
                Tondo(EuriseIcons.repeat(), stringResource(R.string.trd_scambia)) {
                    val x = da; da = a; a = x
                    if (tradotto.isNotEmpty()) { testo = tradotto }
                }
                SceltaLingua(a, pronte, Modifier.weight(1f)) { a = it }
            }
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Scheda.entries.forEach { s ->
                    val (icona, etichetta) = when (s) {
                        Scheda.Testo -> EuriseIcons.text() to R.string.trd_testo
                        Scheda.Voce -> EuriseIcons.mic() to R.string.trd_voce
                        Scheda.Foto -> EuriseIcons.camera() to R.string.trd_foto
                    }
                    Column(
                        Modifier.clip(RoundedCornerShape(16.dp)).clickable { scheda = s; avviso = null }.padding(horizontal = 22.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(icona, null, Modifier.size(24.dp), tint = if (scheda == s) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(etichetta), fontSize = 11.5.sp, fontWeight = if (scheda == s) FontWeight.Bold else FontWeight.Normal,
                            color = if (scheda == s) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    // Foto in orizzontale: a tutto schermo (senza titolo né barre di sistema), il mirino riempie lo schermo e i comandi
    // stanno sopra, di lato, su un velo scuro.
    val pieno = orizzontale && scheda == Scheda.Foto
    val vista = LocalView.current
    DisposableEffect(pieno) {
        val finestra = (context as? android.app.Activity)?.window
        val barre = finestra?.let { WindowCompat.getInsetsController(it, vista) }
        if (pieno) {
            barre?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            barre?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { barre?.show(WindowInsetsCompat.Type.systemBars()) }
    }
    Box(Modifier.fillMaxSize().then(if (pieno) Modifier else Modifier.ground())) {
    Row(Modifier.fillMaxSize()) {
    if (orizzontale && sinistra && !pieno) Column(Modifier.width(320.dp).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) { comandi() }
    Column(Modifier.weight(1f).fillMaxHeight()) {
        // Design unico: titolo grande e le lingue in un tasto tondo di vetro.
        if (!pieno) eu.eurise.core.designsystem.component.ScreenTitle(
            stringResource(R.string.trd_titolo), null, Modifier.padding(top = if (orizzontale) 0.dp else 8.dp),
        ) {
            eu.eurise.core.designsystem.component.RoundButton(EuriseIcons.download(), stringResource(R.string.trd_lingue), onClick = {
                context.startActivity(Intent(context, TranslateActivity::class.java))
            })
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (pronte.size < 2) {
                Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.trd_vuoto), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { context.startActivity(Intent(context, TranslateActivity::class.java)) }) { Text(stringResource(R.string.trd_lingue)) }
                }
            } else when (scheda) {
                Scheda.Testo -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        testo, { testo = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp),
                        label = { Text(nome(da)) }, textStyle = MaterialTheme.typography.titleMedium,
                    )
                    if (tradotto.isNotEmpty()) {
                        Column(Modifier.fillMaxWidth().satin(RoundedCornerShape(24.dp)).padding(16.dp)) {
                            Text(nome(a), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            SelectionContainer { Text(tradotto, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp)) }
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                                Tondo(EuriseIcons.volume(), stringResource(R.string.trd_ascolta)) { parla(tradotto, a) }
                                Tondo(EuriseIcons.copy(), stringResource(R.string.trd_copia)) { copia(context, tradotto) }
                                Tondo(EuriseIcons.share(), stringResource(R.string.trd_condividi)) {
                                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, tradotto), null))
                                }
                            }
                        }
                    }
                }
                Scheda.Voce -> Column(Modifier.fillMaxSize()) {
                    val lista = rememberLazyListState()
                    LaunchedEffect(battute.size) { if (battute.isNotEmpty()) lista.animateScrollToItem(battute.lastIndex) }
                    if (battute.isEmpty()) Text(stringResource(R.string.trd_voce_aiuto), Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge)
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = lista, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(battute) { b ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (b.mia) Arrangement.End else Arrangement.Start) {
                                Column(
                                    Modifier.fillMaxWidth(0.85f).clip(RoundedCornerShape(18.dp))
                                        .background(if (b.mia) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { parla(b.tradotta, if (b.mia) a else da) }.padding(14.dp),
                                ) {
                                    Text(b.tradotta, style = MaterialTheme.typography.titleMedium)
                                    Text(b.originale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                    // Due microfoni: io (nella mia lingua, dal lato della mano) e chi mi parla; più un audio da file.
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tondo(EuriseIcons.attach(), stringResource(R.string.trd_audio)) { scegliAudio.launch(arrayOf("audio/*", "application/ogg")) }
                        Microfono(nome(da), Modifier.weight(1f)) {
                            if (!voce.detta(context, da) { t -> scope.launch { traduci(t, da, a)?.let { battute += Battuta(false, t, it); parla(it, a) } } }) avviso = context.getString(R.string.trd_manca_voce)
                        }
                        Microfono(nome(a), Modifier.weight(1f), mio = true) {
                            if (!voce.detta(context, a) { t -> scope.launch { traduci(t, a, da)?.let { battute += Battuta(true, t, it); parla(it, da) } } }) avviso = context.getString(R.string.trd_manca_voce)
                        }
                    }
                }
                Scheda.Foto -> Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        val f = foto
                        if (f == null) Mirino(Modifier.fillMaxSize(), vivi, riempi = pieno, onVista = { vistaFoto = it }) { b ->
                            foto = b; riquadri = vivi
                        }
                        else Box(Modifier.aspectRatio(f.width / f.height.toFloat(), matchHeightConstraintsFirst = orizzontale || f.height > f.width)) {
                            Image(f.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                            riquadri?.let { (misure, r) ->
                                TraduzioneSopra(misure.first, misure.second, r, Modifier.fillMaxSize()) { q -> copia(context, q.tradotto) }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (orizzontale) 6.dp else 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                        // Più foto: «‹ 2 di 5 ›» per sfogliarle.
                        if (foto != null && coda.size > 1) {
                            Tondo(EuriseIcons.chevronLeft(), stringResource(R.string.trd_foto_prima)) { if (indice > 0) apriFoto(indice - 1) }
                            Text(stringResource(R.string.trd_foto_n, indice + 1, coda.size), style = MaterialTheme.typography.titleSmall)
                            Tondo(EuriseIcons.chevronRight(), stringResource(R.string.trd_foto_dopo)) { if (indice < coda.lastIndex) apriFoto(indice + 1) }
                            Spacer(Modifier.weight(1f))
                        }
                        Tondo(EuriseIcons.image(), stringResource(R.string.trd_scegli_foto)) { scegliFoto.launch("image/*") }
                        if (foto != null) Tondo(EuriseIcons.camera(), stringResource(R.string.trd_riprendi)) { foto = null; riquadri = null; avviso = null; coda = emptyList() }
                    }
                }
            }
        }
        if (!orizzontale) comandi()
    }
    if (orizzontale && !sinistra && !pieno) Column(Modifier.width(320.dp).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) { comandi() }
    }
    if (pieno) Column(
        Modifier.align(if (sinistra) Alignment.BottomStart else Alignment.BottomEnd).width(300.dp)
            .padding(8.dp).clip(RoundedCornerShape(24.dp)).background(Color.Black.copy(alpha = 0.55f)).padding(vertical = 4.dp),
    ) { CompositionLocalProvider(LocalContentColor provides Color.White) { comandi() } }
    }
    }
}

@Composable
private fun SceltaLingua(lingua: String, pronte: List<String>, modifier: Modifier, onScelta: (String) -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    Box(modifier) {
        Text(
            nome(lingua), Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { aperto = true }.padding(vertical = 12.dp),
            style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        EuriseMenu(aperto, onDismissRequest = { aperto = false }) {
            pronte.sortedBy { nome(it) }.forEach { l -> DropdownMenuItem(text = { Text(nome(l)) }, onClick = { aperto = false; onScelta(l) }) }
        }
    }
}

@Composable
private fun Tondo(icona: ImageVector, nome: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).satin(CircleShape, 3.dp).clickable(onClickLabel = nome, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icona, nome, Modifier.size(21.dp)) }
}

@Composable
private fun Microfono(lingua: String, modifier: Modifier, mio: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier.height(56.dp).clip(RoundedCornerShape(28.dp))
            .background(if (mio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        val tinta = if (mio) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
        Icon(EuriseIcons.mic(), null, Modifier.size(20.dp), tint = tinta)
        Spacer(Modifier.size(8.dp))
        Text(lingua, color = tinta, style = MaterialTheme.typography.titleSmall)
    }
}

/**
 * Il mirino del Traduttore: la traduzione compare sopra il testo inquadrato ([vivi], aggiornata dal chiamante); il
 * pulsante ferma l'inquadratura con i suoi foglietti (si legge con calma, si tocca un paragrafo per copiarlo).
 */
@Composable
private fun Mirino(
    modifier: Modifier,
    vivi: Pair<Pair<Int, Int>, List<RiquadroTradotto>>?,
    riempi: Boolean = false,
    onVista: (PreviewView?) -> Unit,
    onFerma: (Bitmap) -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var permesso by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val chiedi = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permesso = it }
    LaunchedEffect(Unit) { if (!permesso) chiedi.launch(Manifest.permission.CAMERA) }
    if (!permesso) {
        Text(stringResource(R.string.card_need_camera), modifier.padding(24.dp))
        return
    }
    var vista by remember { mutableStateOf<PreviewView?>(null) }
    Box(modifier) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FIT_CENTER
                    vista = this
                    onVista(this)
                    val futuro = ProcessCameraProvider.getInstance(ctx)
                    futuro.addListener({
                        val provider = futuro.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                        runCatching { provider.unbindAll(); provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview) }
                    }, ContextCompat.getMainExecutor(ctx))
                }
            },
            modifier = Modifier.fillMaxSize(),
            // A tutto schermo il mirino riempie (taglia un poco sopra e sotto); l'immagine letta è quella mostrata, quindi
            // i foglietti restano al loro posto.
            update = { it.scaleType = if (riempi) PreviewView.ScaleType.FILL_CENTER else PreviewView.ScaleType.FIT_CENTER },
        )
        DisposableEffect(Unit) { onDispose { onVista(null) } }
        vivi?.let { (misure, r) -> TraduzioneSopra(misure.first, misure.second, r, Modifier.fillMaxSize()) }
        Box(
            Modifier.align(if (riempi) Alignment.CenterEnd else Alignment.BottomCenter).padding(16.dp).size(72.dp).accentSatin(CircleShape)
                .clickable { vista?.bitmap?.let(onFerma) },
            contentAlignment = Alignment.Center,
        ) { Icon(EuriseIcons.translate(), stringResource(R.string.trd_traduci_inquadratura), Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onPrimary) }
    }
}

/** Un'immagine scelta o condivisa, ridotta a 2000 pixel sul lato lungo (oltre la lettura non migliora). */
private fun carica(context: Context, uri: Uri): Bitmap? = runCatching {
    val misure = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, misure) }
    var passo = 1
    while (maxOf(misure.outWidth, misure.outHeight) / (passo * 2) >= 2000) passo *= 2
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = passo; inPreferredConfig = Bitmap.Config.ARGB_8888 })
    }
}.getOrNull()

private fun copia(context: Context, testo: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Traduttore", testo))
    Toast.makeText(context, R.string.trd_copiato, Toast.LENGTH_SHORT).show()
}
