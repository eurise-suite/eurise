package eu.eurise.camera.ui

import eu.eurise.core.designsystem.component.satin

import eu.eurise.core.designsystem.component.EuriseMenu
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ZoomState
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import eu.eurise.camera.CameraActivity
import eu.eurise.camera.CameraModel
import eu.eurise.camera.R
import eu.eurise.camera.data.MediaOut
import eu.eurise.camera.data.Foglio
import eu.eurise.camera.data.Qr
import eu.eurise.camera.data.Ritocco
import eu.eurise.core.designsystem.component.Jurisdiction
import eu.eurise.core.designsystem.component.PrivacyConsentSheet
import eu.eurise.core.designsystem.icon.EuriseIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/** Come si apre la Fotocamera: avvio normale, dal blocco schermo, o per restituire una foto a un'altra app. */
data class CameraSetup(
    val startVideo: Boolean = false,
    val locked: Boolean = false,
    val capture: Boolean = false,
    /** Dalle scorciatoie dell'icona: Selfie e Notte. */
    val startFront: Boolean = false,
    val startNight: Boolean = false,
)

private enum class Mode { Photo, Night, Video, Translate }

internal val Veil = Color(0xB314171C)
internal val Ground = Color(0xFF14171C)
internal val Accent = Color(0xFFA9C1F2)
internal val OnAccent = Color(0xFF14203A)
internal val Soft = Color(0xFFC9C6BF)

@Composable
fun CameraRoute(setup: CameraSetup, shutterKeys: Flow<Unit>, onCaptured: (File) -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(has(context, Manifest.permission.CAMERA)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }
    Box(Modifier.fillMaxSize().background(Ground)) {
        if (granted) CameraScreen(setup, shutterKeys, onCaptured)
        else PermissionScreen { ask.launch(Manifest.permission.CAMERA) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@SuppressLint("MissingPermission")
@Composable
private fun CameraScreen(setup: CameraSetup, shutterKeys: Flow<Unit>, onCaptured: (File) -> Unit) {
    val context = LocalContext.current
    val activity = context as? CameraActivity
    val owner = LocalLifecycleOwner.current
    val model: CameraModel = viewModel()
    val scope = rememberCoroutineScope()
    val executor = remember { ContextCompat.getMainExecutor(context) }

    var mode by remember {
        mutableStateOf(
            when {
                setup.startVideo && !setup.capture -> Mode.Video
                setup.startNight && !setup.capture -> Mode.Night
                else -> Mode.Photo
            },
        )
    }
    val controller = remember {
        CameraEngine(context).also { if (setup.startFront) it.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA }
    }
    DisposableEffect(owner) {
        controller.bind(owner, video = !setup.capture && mode == Mode.Video)
        onDispose { controller.unbind() }
    }
    val camera = controller.camera
    var zoom by remember { mutableStateOf<ZoomState?>(null) }
    DisposableEffect(owner, camera) {
        val live = camera?.cameraInfo?.zoomState
        val obs = Observer<ZoomState> { zoom = it }
        live?.observe(owner, obs)
        onDispose { live?.removeObserver(obs) }
    }

    var flash by remember { mutableStateOf(ImageCapture.FLASH_MODE_OFF) }
    var torch by remember { mutableStateOf(false) }
    var front by remember { mutableStateOf(setup.startFront) }
    // In Foto l'esposizione può allungarsi fino a 1/15 s invece di alzare gli ISO; in Video 30 fotogrammi fissi.
    LaunchedEffect(mode, camera) { controller.setStill(mode != Mode.Video) }
    LaunchedEffect(mode) { controller.setNight(mode == Mode.Night) }
    // Il video si lega solo in Video: in Foto e Notte la foto resta alla risoluzione piena.
    LaunchedEffect(mode) { if (!setup.capture) controller.setVideo(mode == Mode.Video) }
    var showExposure by remember { mutableStateOf(false) }
    var exposure by remember { mutableFloatStateOf(0f) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var recordedMs by remember { mutableLongStateOf(0L) }
    var blink by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var focusTick by remember { mutableStateOf(0) }
    LaunchedEffect(focusTick) { if (focusTick > 0) { delay(1200); focusPoint = null } }
    var review by remember { mutableStateOf(false) }
    var destSheet by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<File?>(null) }
    val left = model.leftHanded.value
    val dest = if (setup.locked || setup.capture) null else model.destinations.value.current
    val inPrivate = dest == eu.eurise.camera.data.Destinations.PRIVATE
    /**
     * La destinazione nel momento dello scatto, letta dallo stato del modello: le funzioni di scatto possono essere quelle
     * di una composizione vecchia (il tasto del volume, e Compose ricorda i riferimenti alle funzioni locali), e con la
     * destinazione catturata allora una foto in «Private» finiva nel Rullino (prova sull'emulatore, 6 dicembre 2026).
     */
    fun destNow(): String? = if (setup.locked || setup.capture) null else model.destinations.value.current
    // «Private»: si chiede alla Galleria se la cartella protetta è pronta (e si consegna ciò che era rimasto in coda).
    LaunchedEffect(inPrivate) { if (inPrivate) model.checkPrivate() }

    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) model.setLocation(true)
    }
    val askAudio = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // Prima/dopo: la foto di prima dal selettore di Android (nessun permesso sulle foto).
    val pickBefore = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) model.pickBefore(uri) { toast(context, R.string.before_error) }
    }

    // Il mirino e il modo Traduci (sotto): servono anche allo scatto.
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var traduzione by remember { mutableStateOf<Traduzione?>(null) }
    var fermo by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    fun takePhoto() {
        val dest = destNow()
        val inPrivate = dest == eu.eurise.camera.data.Destinations.PRIVATE
        if (recording != null || model.night.value == CameraModel.NightStep.Hold) return
        blink = true
        if (setup.capture) {
            val file = File(context.cacheDir, "capture/scatto.jpg").apply { parentFile?.mkdirs(); delete() }
            controller.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(), zoom?.zoomRatio ?: 1f, executor, object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            val out = File(file.parentFile, "scatto-ritocco.jpg")
                            if (Ritocco.correctFile(file, out)) out.renameTo(file)
                        }
                        confirm = file
                    }
                }
                override fun onError(exception: ImageCaptureException) = toast(context, R.string.error_save)
            })
            return
        }
        // Solo nelle versioni di prova: dove va lo scatto (la prova sull'emulatore lo legge).
        if (eu.eurise.core.suite.SuiteAccess.isDebug(context)) android.util.Log.i("EURISE-FOTOCAMERA", "scatto destinazione=$dest privata=$inPrivate pronta=${model.privateReady.value} modo=$mode")
        if (inPrivate && !model.privateReady.value) { blink = false; model.checkPrivate(); toast(context, R.string.private_no_folder); return }
        val phone = mode == Mode.Night && controller.phoneNight
        val frames = when {
            phone -> null
            mode == Mode.Night -> controller.nightModeFrames()
            else -> controller.nightFrames()
        }
        if (frames != null) {
            model.night.value = CameraModel.NightStep.Hold
            controller.takeBurst(frames, zoom?.zoomRatio ?: 1f,
                done = { model.onNight(it, dest) { toast(context, R.string.error_save) } },
                failed = { model.night.value = null; toast(context, R.string.error_save) })
            return
        }
        val meta = ImageCapture.Metadata().apply { location = model.location() }
        if (inPrivate) {
            // Nella cache privata della Fotocamera, mai in MediaStore: onPrivate la cifra per la Galleria e la cancella.
            val file = File(context.cacheDir, "privata/" + System.nanoTime() + ".jpg").apply { parentFile?.mkdirs() }
            controller.takePicture(ImageCapture.OutputFileOptions.Builder(file).setMetadata(meta).build(), zoom?.zoomRatio ?: 1f, executor,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        model.onPrivate(file, retouched = phone) { ok ->
                            if (ok) { model.privateSaved.value++; toast(context, R.string.private_saved) } else toast(context, R.string.error_save)
                        }
                    }
                    override fun onError(exception: ImageCaptureException) { file.delete(); toast(context, R.string.error_save) }
                })
            return
        }
        val options = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaOut.photo(dest))
            .setMetadata(meta).build()
        controller.takePicture(options, zoom?.zoomRatio ?: 1f, executor, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) { output.savedUri?.let { model.onShot(it, false, retouched = phone, dest = dest) } }
            override fun onError(exception: ImageCaptureException) = toast(context, R.string.error_save)
        })
    }

    fun startVideo() {
        val dest = destNow()
        val inPrivate = dest == eu.eurise.camera.data.Destinations.PRIVATE
        if (recording != null || setup.capture) return
        if (inPrivate) { toast(context, R.string.private_photos_only); return }
        val audio = has(context, Manifest.permission.RECORD_AUDIO)
        if (!audio) askAudio.launch(Manifest.permission.RECORD_AUDIO)
        val options = MediaStoreOutputOptions.Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .setContentValues(MediaOut.video(dest))
            .apply { model.location()?.let { setLocation(it) } }
            .build()
        recordedMs = 0
        recording = runCatching {
            controller.startRecording(options, audio, executor) { event ->
                when (event) {
                    is VideoRecordEvent.Status -> recordedMs = event.recordingStats.recordedDurationNanos / 1_000_000
                    is VideoRecordEvent.Finalize -> {
                        recording = null
                        // Il video tenuto premuto in Foto è finito: si torna alla foto a risoluzione piena.
                        if (mode != Mode.Video) controller.setVideo(false)
                        if (!event.hasError()) model.onShot(event.outputResults.outputUri, true)
                        else if (event.outputResults.outputUri != Uri.EMPTY) model.onShot(event.outputResults.outputUri, true)
                    }
                    else -> Unit
                }
            }
        }.getOrNull()
    }

    fun stopVideo() {
        recording?.stop()
    }

    fun shutter() = when {
        mode == Mode.Video -> if (recording == null) startVideo() else stopVideo()
        // In Traduci lo scatto ferma l'inquadratura con la sua traduzione (e la riprende al tocco dopo).
        mode == Mode.Translate -> { fermo = if (fermo == null) traduzione?.frame ?: previewView?.bitmap else null }
        else -> takePhoto()
    }

    // Il tasto del volume: la funzione può essere quella della prima apertura, ma la destinazione la legge al momento
    // ([destNow]); prima uno scatto col volume dopo aver scelto un'altra destinazione finiva in quella di partenza.
    LaunchedEffect(Unit) { shutterKeys.collect { if (confirm == null && !review) shutter() } }
    LaunchedEffect(blink) { if (blink) { delay(90); blink = false } }

    // Codici QR: un'occhiata al mirino ogni 0,7 s in Foto, sul telefono.
    var qr by remember { mutableStateOf<String?>(null) }
    var qrDismissed by remember { mutableStateOf<String?>(null) }
    val scanning = mode == Mode.Photo && recording == null && model.night.value == null && !review && confirm == null &&
        model.before.value == null
    // Foglio da scansionare (29 novembre 2026): nella stessa occhiata si cerca anche un foglio; se resta fermo per due
    // occhiate si disegnano i bordi e compare «Scansiona». Non c'è quando c'è un codice QR o un'altra app chiede la foto.
    var foglio by remember { mutableStateOf<eu.eurise.core.pagina.Quad?>(null) }
    var foglioScartato by remember { mutableStateOf(false) }
    LaunchedEffect(scanning, previewView) {
        qr = null
        foglio = null
        val view = previewView
        if (!scanning || view == null) return@LaunchedEffect
        var seen = 0L
        var prima: eu.eurise.core.pagina.Quad? = null
        var foglioVisto = 0L
        while (true) {
            delay(700)
            val frame = view.bitmap ?: continue
            val cerca = !setup.capture && !foglioScartato
            val (text, quad) = withContext(Dispatchers.Default) {
                val q = if (cerca) runCatching { Foglio.cerca(frame) }.getOrNull() else null
                readQr(frame) to q
            }
            val now = System.currentTimeMillis()
            if (text != null && text != qrDismissed) { qr = text; seen = now }
            else if (now - seen > 3000) qr = null
            // Il foglio vale se è quasi nello stesso posto dell'occhiata prima (mano ferma, non un riflesso).
            if (quad != null && qr == null && prima?.let { it.distance(quad) < 0.06f } == true) { foglio = quad; foglioVisto = now }
            else if (now - foglioVisto > 1500) foglio = null
            prima = quad
        }
    }
    fun scansiona() {
        val dest = destNow()
        val inPrivate = dest == eu.eurise.camera.data.Destinations.PRIVATE
        val hint = foglio ?: return
        if (model.scanning.value) return
        if (inPrivate) { toast(context, R.string.private_photos_only); return }
        blink = true
        controller.takeBurst(1, zoom?.zoomRatio ?: 1f,
            done = { frames -> model.onScan(frames[0], hint, dest) { toast(context, R.string.scan_failed) } },
            failed = { toast(context, R.string.error_save) })
    }

    // Traduci (28 novembre 2026): l'inquadratura va a Eurise Leggi (servizio della suite, in memoria) e la traduzione
    // compare sopra il testo. Lo scatto ferma l'inquadratura con i suoi foglietti; un tocco su un foglietto lo copia.
    val traduttore = remember { eu.eurise.core.suite.TraduciInquadratura(context) }
    val traduciPossibile = remember { !setup.capture && traduttore.disponibile() }
    DisposableEffect(Unit) { onDispose { traduttore.close() } }
    var traduciDa by remember { mutableStateOf(model.translateFrom()) }
    val traduciA = remember { java.util.Locale.getDefault().language.takeIf { it in TRADUCI_LINGUE } ?: "it" }
    var mancaLingua by remember { mutableStateOf(false) }
    LaunchedEffect(mode, fermo, previewView, traduciDa) {
        if (mode != Mode.Translate) { traduzione = null; fermo = null; mancaLingua = false }
        val view = previewView
        if (mode != Mode.Translate || fermo != null || view == null) return@LaunchedEffect
        while (true) {
            delay(500)
            val frame = view.bitmap ?: continue
            val jpeg = withContext(Dispatchers.Default) { inquadraturaJpeg(frame) } ?: continue
            val esito = kotlinx.coroutines.suspendCancellableCoroutine<eu.eurise.core.suite.TraduciInquadratura.Esito> { cont ->
                traduttore.traduci(jpeg, traduciDa, traduciA) { if (cont.isActive) cont.resumeWith(Result.success(it)) }
            }
            when (esito) {
                is eu.eurise.core.suite.TraduciInquadratura.Esito.Fatto -> {
                    mancaLingua = false
                    traduzione = Traduzione(frame, esito.larghezza, esito.altezza, esito.paragrafi.map {
                        eu.eurise.core.designsystem.component.RiquadroTradotto(it.sinistra, it.alto, it.destra, it.basso, it.tradotto, it.testo)
                    })
                }
                eu.eurise.core.suite.TraduciInquadratura.Esito.MancaLingua -> { mancaLingua = true; traduzione = null; delay(2000) }
                eu.eurise.core.suite.TraduciInquadratura.Esito.Errore -> delay(1000)
            }
        }
    }

    // Il mirino: 3:4 come la foto, sotto la barra in alto.
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Spacer(Modifier.height(56.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f)) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        controller.surface(this)
                        previewView = this
                        // Tocca per mettere a fuoco ed esporre su quel punto (torna all'automatico dopo 5 secondi).
                        setOnTouchListener { v, e ->
                            if (e.action == android.view.MotionEvent.ACTION_UP) {
                                controller.focusAt(this, e.x, e.y)
                                focusPoint = androidx.compose.ui.geometry.Offset(e.x, e.y)
                                focusTick++
                                v.performClick()
                            }
                            true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            focusPoint?.let { p ->
                val density = androidx.compose.ui.platform.LocalDensity.current
                Box(
                    Modifier.offset(with(density) { (p.x).toDp() - 32.dp }, with(density) { (p.y).toDp() - 32.dp })
                        .size(64.dp).border(1.5.dp, Color.White, CircleShape),
                )
            }
            model.before.value?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.45f) }
            if (model.before.value != null) {
                BeforeChip(Modifier.align(Alignment.TopStart).padding(12.dp)) { model.clearBefore() }
            }
            if (mode == Mode.Translate) {
                fermo?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                traduzione?.let { t ->
                    eu.eurise.core.designsystem.component.TraduzioneSopra(t.larghezza, t.altezza, t.riquadri, Modifier.fillMaxSize()) { r ->
                        // Dal blocco schermo si copia solo dopo lo sblocco, come per i codici QR.
                        val copia = { copy(context, r.tradotto, sensitive = false); toast(context, R.string.translate_copied) }
                        activity?.afterUnlock(copia) ?: copia()
                    }
                }
                TranslateChip(
                    da = traduciDa, a = traduciA, manca = mancaLingua,
                    modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
                    onLingua = { traduciDa = it; model.setTranslateFrom(it); traduzione = null },
                    onScarica = { traduttore.apriLingue(context) },
                )
            }
            foglio?.let { q ->
                if (qr == null) {
                    val linea = MaterialTheme.colorScheme.primary
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val path = androidx.compose.ui.graphics.Path().apply {
                            q.points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x * size.width, p.y * size.height) else lineTo(p.x * size.width, p.y * size.height) }
                            close()
                        }
                        drawPath(path, linea.copy(alpha = 0.18f))
                        drawPath(path, linea, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                    }
                    ScanChip(
                        working = model.scanning.value,
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                        onScan = { scansiona() },
                        onClose = { foglioScartato = true; foglio = null },
                    )
                }
            }
            qr?.let { text ->
                QrChip(
                    text,
                    Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                    onUse = { activity?.afterUnlock { useQr(context, text) } ?: useQr(context, text) },
                    onClose = { qrDismissed = text; qr = null },
                )
            }
            if (blink) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)))
            ZoomRow(zoom, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) { controller.setZoomRatio(it) }
            if (!setup.capture) {
                DestinationPill(
                    name = when (dest) {
                        null -> stringResource(R.string.dest_roll)
                        eu.eurise.camera.data.Destinations.PRIVATE -> stringResource(R.string.dest_private)
                        else -> dest
                    },
                    modifier = Modifier.align(if (left) Alignment.BottomStart else Alignment.BottomEnd).padding(start = 12.dp, end = 12.dp, bottom = 64.dp),
                    onClick = { if (setup.locked) toast(context, R.string.dest_locked) else model.update { it.toggle() } },
                    onLongClick = { if (setup.locked) toast(context, R.string.dest_locked) else destSheet = true },
                    locked = inPrivate,
                )
            }
            if (showExposure) {
                val range = camera?.cameraInfo?.exposureState?.exposureCompensationRange
                if (range != null && range.lower < range.upper) {
                    Row(
                        Modifier.align(Alignment.TopCenter).padding(12.dp).clip(RoundedCornerShape(22.dp)).background(Veil).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.exposure), color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Slider(
                            value = exposure,
                            onValueChange = { v -> exposure = v; controller.setExposureIndex(v.toInt()) },
                            valueRange = range.lower.toFloat()..range.upper.toFloat(),
                            steps = (range.upper - range.lower - 1).coerceAtLeast(0),
                            modifier = Modifier.width(200.dp).padding(start = 10.dp),
                            colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent),
                        )
                        if (controller.meter.isNotEmpty()) Text(controller.meter, color = Soft, fontSize = 11.5.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }

    // In alto: flash, posizione (o stato del blocco schermo), esposizione.
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        RoundButton(
            EuriseIcons.flash(),
            stringResource(
                when {
                    mode == Mode.Video -> if (torch) R.string.torch_on else R.string.torch_off
                    flash == ImageCapture.FLASH_MODE_AUTO -> R.string.flash_auto
                    flash == ImageCapture.FLASH_MODE_ON -> R.string.flash_on
                    else -> R.string.flash_off
                },
            ),
            active = (mode == Mode.Video && torch) || (mode == Mode.Photo && flash != ImageCapture.FLASH_MODE_OFF),
        ) {
            if (mode == Mode.Video) { torch = !torch; controller.enableTorch(torch) }
            else if (mode == Mode.Night) toast(context, R.string.night_no_flash)
            else {
                flash = when (flash) {
                    ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                    else -> ImageCapture.FLASH_MODE_OFF
                }
                controller.flashMode = flash
            }
        }
        when {
            recording != null -> StatusChip(stringResource(R.string.recording, clock(recordedMs)), dot = Color(0xFFE46F5A))
            model.night.value == CameraModel.NightStep.Hold -> StatusChip(stringResource(R.string.night_hold), dot = Accent)
            model.night.value == CameraModel.NightStep.Working -> StatusChip(stringResource(R.string.night_working), dot = Accent)
            mode == Mode.Night && controller.phoneNight -> StatusChip(stringResource(R.string.night_phone), dot = Accent)
            setup.locked -> StatusChip(stringResource(R.string.locked_status), icon = EuriseIcons.lock())
            setup.capture -> Spacer(Modifier.size(1.dp))
            else -> LocationChip(model.locationOn.value) {
                if (model.locationOn.value) model.setLocation(false) else consent = true
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!setup.capture && !setup.locked) {
                RoundButton(EuriseIcons.history(), stringResource(R.string.before_button), active = model.before.value != null) {
                    if (model.before.value != null) model.clearBefore()
                    else pickBefore.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            RoundButton(EuriseIcons.sun(), stringResource(R.string.exposure), active = showExposure) { showExposure = !showExposure }
        }
    }

    // In basso: modalità e la fila dello scatto (specchiata per i mancini).
    Column(
        Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 18.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (!setup.capture) {
            val scanner = remember(setup.locked) { if (setup.locked) null else model.scannerIntent() }
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.Center) {
                ModeChip(stringResource(R.string.mode_video), mode == Mode.Video) { if (recording == null) { mode = Mode.Video; flashOffFor(controller) } }
                ModeChip(stringResource(R.string.mode_photo), mode == Mode.Photo) { if (recording == null) { mode = Mode.Photo; torch = false; controller.enableTorch(false) } }
                ModeChip(stringResource(R.string.mode_night), mode == Mode.Night) { if (recording == null) { mode = Mode.Night; torch = false; controller.enableTorch(false); flash = ImageCapture.FLASH_MODE_OFF; flashOffFor(controller) } }
                if (traduciPossibile) ModeChip(stringResource(R.string.mode_translate), mode == Mode.Translate) {
                    if (recording == null) { mode = Mode.Translate; flash = ImageCapture.FLASH_MODE_OFF; flashOffFor(controller) }
                }
                if (scanner != null) ModeChip(stringResource(R.string.mode_document), false) { runCatching { context.startActivity(scanner) } }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val thumb: @Composable () -> Unit = {
                val last = model.session.firstOrNull()
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).border(2.dp, Color.White, RoundedCornerShape(12.dp))
                        .background(Color(0xFF2A2D33))
                        .semantics { contentDescription = context.getString(R.string.last_photo) }
                        .pointerInput(last) { detectTapGestures { if (last != null) review = true } },
                ) {
                    last?.thumb?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                }
            }
            val flip: @Composable () -> Unit = {
                RoundButton(EuriseIcons.rotate(), stringResource(R.string.flip), size = 54) {
                    val next = if (front) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                    if (recording == null && runCatching { controller.hasCamera(next) }.getOrDefault(false)) {
                        controller.cameraSelector = next
                        front = !front
                    }
                }
            }
            if (left) flip() else if (setup.capture) Spacer(Modifier.size(54.dp)) else thumb()
            Shutter(
                video = mode == Mode.Video,
                recording = recording != null,
                onTap = { shutter() },
                onHoldStart = { if (mode == Mode.Photo && !setup.capture) { controller.setVideo(true); startVideo() } },
                onHoldEnd = { if (mode == Mode.Photo) stopVideo() },
                scope = scope,
            )
            if (left) { if (setup.capture) Spacer(Modifier.size(54.dp)) else thumb() } else flip()
        }
    }

    if (review) {
        ReviewScreen(
            model = model,
            locked = setup.locked,
            onClose = { review = false },
            onUnlockThen = { action -> activity?.afterUnlock(action) ?: action() },
        )
    }
    confirm?.let { file ->
        CaptureConfirm(file, onRetake = { file.delete(); confirm = null }, onUse = { confirm = null; onCaptured(file) })
    }
    if (destSheet) DestinationSheet(model, onDismiss = { destSheet = false })
    if (consent) {
        PrivacyConsentSheet(
            title = stringResource(R.string.location_title),
            read = stringResource(R.string.location_read),
            out = stringResource(R.string.location_out),
            who = stringResource(R.string.location_who),
            back = stringResource(R.string.location_back),
            score = 7,
            where = Jurisdiction.Phone,
            onDismiss = { consent = false },
            onAccept = {
                consent = false
                askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            },
        )
    }
}

private fun flashOffFor(controller: CameraEngine) {
    controller.flashMode = ImageCapture.FLASH_MODE_OFF
}

/** Il pulsante di scatto: tocco = foto (o avvio e fine del video), pressione lunga in Foto = video finché tieni. */
@Composable
private fun Shutter(
    video: Boolean,
    recording: Boolean,
    onTap: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val label = stringResource(if (video) (if (recording) R.string.shutter_video_stop else R.string.shutter_video_start) else R.string.shutter)
    val ring = if (video || recording) Color(0xFFE46F5A) else Color.White
    Box(
        Modifier.size(80.dp).clip(CircleShape).border(4.dp, ring, CircleShape).padding(7.dp)
            .semantics { role = Role.Button; contentDescription = label; onClick(label) { onTap(); true } }
            .pointerInput(video) {
                detectTapGestures(onPress = {
                    if (video) {
                        if (tryAwaitRelease()) onTap()
                        return@detectTapGestures
                    }
                    var held = false
                    val timer = scope.launch { delay(380); held = true; onHoldStart() }
                    val released = tryAwaitRelease()
                    timer.cancel()
                    if (held) onHoldEnd() else if (released) onTap()
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(if (recording) 28.dp else 62.dp)
                .clip(if (recording) RoundedCornerShape(6.dp) else CircleShape)
                .background(if (video || recording) Color(0xFFE46F5A) else Color.White),
        )
    }
}

@Composable
private fun ZoomRow(zoom: ZoomState?, modifier: Modifier, onZoom: (Float) -> Unit) {
    val z = zoom ?: return
    val stops = zoomStops(z.minZoomRatio, z.maxZoomRatio)
    if (stops.size < 2) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        stops.forEach { stop ->
            val near = nearestStop(stops, z.zoomRatio) == stop
            val label = if (near) zoomLabel(z.zoomRatio) else zoomLabel(stop)
            Box(
                Modifier.size(if (near) 44.dp else 38.dp).clip(CircleShape).background(if (near) Color(0xD914171C) else Veil)
                    .semantics { role = Role.Button; contentDescription = label + "×" }
                    .pointerInput(stop) { detectTapGestures { onZoom(stop) } },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (near) label + "×" else label, color = if (near) Accent else Color(0xFFECE9E3), fontSize = if (near) 13.5.sp else 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DestinationPill(name: String, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit, locked: Boolean = false) {
    val label = stringResource(R.string.dest_label, name)
    Row(
        modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(Veil)
            .combinedClickable(onClickLabel = label, onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(if (locked) EuriseIcons.lock() else EuriseIcons.folder(), null, tint = Accent, modifier = Modifier.size(18.dp))
        Text(name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Icon(EuriseIcons.chevronDown(), null, tint = Soft, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun LocationChip(on: Boolean, onClick: () -> Unit) {
    val text = stringResource(if (on) R.string.location_on else R.string.location_off)
    Row(
        Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(if (on) Color(0xFF2C3A57) else Veil)
            .semantics { role = Role.Switch; contentDescription = text; onClick(text) { onClick(); true } }
            .pointerInput(on) { detectTapGestures { onClick() } }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(EuriseIcons.place(), null, tint = if (on) Accent else Color(0xFFECE9E3), modifier = Modifier.size(15.dp))
        Text(text, color = if (on) Accent else Color(0xFFECE9E3), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun StatusChip(text: String, icon: ImageVector? = null, dot: Color? = null) {
    Row(
        Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(Veil).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (dot != null) Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(15.dp))
        Text(text, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun ModeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.padding(horizontal = 3.dp).height(34.dp).clip(RoundedCornerShape(17.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .semantics { role = Role.RadioButton; contentDescription = text; onClick(text) { onClick(); true } }
            .pointerInput(text) { detectTapGestures { onClick() } }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Color(0xFF1E1D1B) else Soft, fontSize = 13.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold)
    }
}

@Composable
internal fun RoundButton(icon: ImageVector, label: String, active: Boolean = false, size: Int = 44, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(size.dp).clip(CircleShape).background(if (active) Color(0xFF2C3A57) else Veil),
    ) {
        Icon(icon, label, tint = if (active) Accent else Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PermissionScreen(onAllow: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(EuriseIcons.camera(), null, tint = Accent, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.permission_title), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.permission_text), color = Soft, fontSize = 14.sp)
        Spacer(Modifier.height(20.dp))
        PillButton(stringResource(R.string.permission_allow), primary = true, onClick = onAllow)
    }
}

@Composable
internal fun PillButton(text: String, primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(24.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = if (primary) Accent else Color(0x1FFFFFFF),
            contentColor = if (primary) OnAccent else Color.White,
        ),
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
}

/** Le pillole dello zoom: il grandangolo se c'è, 1×, 2× e 5× dove il telefono ci arriva. */
internal fun zoomStops(min: Float, max: Float): List<Float> = buildList {
    if (min < 0.95f) add(min)
    add(1f)
    if (max >= 2f) add(2f)
    if (max >= 5f) add(5f)
}

internal fun nearestStop(stops: List<Float>, ratio: Float): Float = stops.minBy { kotlin.math.abs(it - ratio) }

internal fun zoomLabel(r: Float): String {
    val rounded = Math.round(r * 10) / 10f
    return if (rounded % 1f == 0f) rounded.toInt().toString() else String.format(Locale.ITALY, "%.1f", rounded)
}

private fun clock(ms: Long): String {
    val s = ms / 1000
    return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60)
}

private fun has(context: Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/** Il codice QR nel mirino, ridotto a 720 pixel di lato lungo. */
private fun readQr(frame: android.graphics.Bitmap): String? {
    val k = 720f / maxOf(frame.width, frame.height)
    val small = if (k < 1f) android.graphics.Bitmap.createScaledBitmap(frame, (frame.width * k).toInt(), (frame.height * k).toInt(), true) else frame
    val px = IntArray(small.width * small.height)
    small.getPixels(px, 0, small.width, 0, 0, small.width, small.height)
    if (small !== frame) small.recycle()
    frame.recycle()
    return Qr.decode(px, small.width, small.height)
}

/** Apre un indirizzo web (solo http e https) o copia: il testo, o la password di un Wi-Fi (come dato sensibile). */
private fun useQr(context: Context, text: String) {
    when (Qr.kind(text)) {
        Qr.Kind.Link -> runCatching {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(text.trim()))
                .addCategory(android.content.Intent.CATEGORY_BROWSABLE))
        }.onFailure { toast(context, R.string.qr_no_app) }
        Qr.Kind.Wifi -> {
            val password = Qr.wifiPassword(text)
            if (password == null) { toast(context, R.string.qr_wifi_open); return }
            copy(context, password, sensitive = true)
            toast(context, R.string.qr_password_copied)
        }
        Qr.Kind.Text -> { copy(context, text, sensitive = false); toast(context, R.string.qr_copied) }
    }
}

private fun copy(context: Context, text: String, sensitive: Boolean) {
    val clip = android.content.ClipData.newPlainText("QR", text)
    if (sensitive) clip.description.extras = android.os.PersistableBundle().apply {
        putBoolean("android.content.extra.IS_SENSITIVE", true)
    }
    context.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(clip)
}

/** «Foglio trovato · Scansiona»: la pagina viene salvata in piano e pulita, come nello Scanner. La × la nasconde finché si resta qui. */
@Composable
private fun ScanChip(working: Boolean, modifier: Modifier, onScan: () -> Unit, onClose: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(24.dp)).background(Color.Black.copy(alpha = 0.72f)).padding(start = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(if (working) R.string.scan_working else R.string.scan_found), color = Color.White, fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
        )
        if (!working) Text(
            stringResource(R.string.scan_do), color = MaterialTheme.colorScheme.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.primary).clickable(onClick = onScan)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
        Box(Modifier.size(40.dp).satin(CircleShape, 3.dp).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
            Icon(EuriseIcons.close(), stringResource(R.string.scan_hide), tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

/** Il codice trovato: cosa contiene (per un indirizzo, il dominio) e cosa fa il tocco. */
@Composable
private fun QrChip(text: String, modifier: Modifier, onUse: () -> Unit, onClose: () -> Unit) {
    val kind = Qr.kind(text)
    val line = when (kind) {
        Qr.Kind.Link -> stringResource(R.string.qr_link, Qr.host(text))
        Qr.Kind.Wifi -> stringResource(R.string.qr_wifi, Qr.wifiName(text) ?: "?")
        Qr.Kind.Text -> stringResource(R.string.qr_text, text.replace('\n', ' ').take(40) + if (text.length > 40) "…" else "")
    }
    val action = stringResource(
        when (kind) {
            Qr.Kind.Link -> R.string.qr_open
            Qr.Kind.Wifi -> R.string.qr_copy_password
            Qr.Kind.Text -> R.string.qr_copy
        },
    )
    Row(
        modifier.clip(RoundedCornerShape(22.dp)).background(Ground).border(1.dp, Accent, RoundedCornerShape(22.dp))
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(EuriseIcons.qr(), null, tint = Accent, modifier = Modifier.size(18.dp))
        Text(line, color = Color.White, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false))
        androidx.compose.material3.TextButton(onClick = onUse) { Text(action, color = Accent, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
        IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
            Icon(EuriseIcons.close(), stringResource(R.string.qr_dismiss), tint = Soft, modifier = Modifier.size(16.dp))
        }
    }
}

/** Prima/dopo acceso: si vede la foto di prima in trasparenza; il tocco la toglie. */
@Composable
private fun BeforeChip(modifier: Modifier, onClose: () -> Unit) {
    Row(
        modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(Veil)
            .pointerInput(Unit) { detectTapGestures { onClose() } }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(EuriseIcons.history(), null, tint = Accent, modifier = Modifier.size(16.dp))
        Text(stringResource(R.string.before_on), color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 6.dp))
        Icon(EuriseIcons.close(), stringResource(R.string.before_off), tint = Soft, modifier = Modifier.padding(start = 6.dp).size(14.dp))
    }
}

internal fun toast(context: Context, text: Int) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

/** Le lingue che Leggi sa tradurre (scaricate a richiesta lì). */
private val TRADUCI_LINGUE = listOf("en", "fr", "de", "es", "pt", "nl", "pl", "ro", "cs", "el", "sv", "da", "uk", "ru", "it")

/** Un'inquadratura tradotta: il fotogramma (per fermarlo) e i foglietti nei pixel dell'immagine mandata. */
private class Traduzione(val frame: android.graphics.Bitmap, val larghezza: Int, val altezza: Int, val riquadri: List<eu.eurise.core.designsystem.component.RiquadroTradotto>)

/**
 * Il fotogramma del mirino in JPEG per Leggi: lato lungo fino a 1280 pixel (la lettura non migliora oltre e il Binder ha
 * un limite), qualità che scende finché sta in [eu.eurise.core.suite.ReadContract.MAX_IMAGE_BYTES]. Le misure restano
 * proporzionali al mirino, così i riquadri tornano al loro posto. Solo in memoria.
 */
private fun inquadraturaJpeg(frame: android.graphics.Bitmap): ByteArray? {
    val lato = maxOf(frame.width, frame.height)
    val piccola = if (lato > 1280) {
        val k = 1280f / lato
        android.graphics.Bitmap.createScaledBitmap(frame, (frame.width * k).toInt(), (frame.height * k).toInt(), true)
    } else frame
    for (q in intArrayOf(80, 65, 50)) {
        val out = java.io.ByteArrayOutputStream()
        piccola.compress(android.graphics.Bitmap.CompressFormat.JPEG, q, out)
        if (out.size() <= eu.eurise.core.suite.ReadContract.MAX_IMAGE_BYTES) {
            if (piccola !== frame) piccola.recycle()
            return out.toByteArray()
        }
    }
    if (piccola !== frame) piccola.recycle()
    return null
}

/** In alto sul mirino: «Inglese → Italiano» (il tocco sceglie la lingua del testo), o l'invito a scaricarla in Leggi. */
@Composable
private fun TranslateChip(da: String, a: String, manca: Boolean, modifier: Modifier, onLingua: (String) -> Unit, onScarica: () -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    fun nome(c: String) = java.util.Locale.forLanguageTag(c).getDisplayLanguage(java.util.Locale.ITALIAN).replaceFirstChar { it.uppercase() }
    Box(modifier) {
        Row(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Veil).clickable { if (manca) onScarica() else aperto = true }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(EuriseIcons.translate(), null, Modifier.size(16.dp), tint = Accent)
            Text(
                if (manca) stringResource(R.string.translate_download, nome(da)) else "  " + nome(da) + " → " + nome(a),
                color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp),
            )
        }
        EuriseMenu(aperto, onDismissRequest = { aperto = false }) {
            TRADUCI_LINGUE.filter { it != a }.sortedBy { nome(it) }.forEach { l ->
                androidx.compose.material3.DropdownMenuItem(text = { Text(nome(l)) }, onClick = { aperto = false; onLingua(l) })
            }
        }
    }
}

