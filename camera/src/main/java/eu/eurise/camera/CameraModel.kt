package eu.eurise.camera

import android.app.Application
import android.content.ClipData
import android.content.Intent
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.eurise.camera.data.MediaOut
import eu.eurise.camera.data.NotteFoto
import eu.eurise.camera.data.Ritocco
import eu.eurise.camera.data.CameraPrefs
import eu.eurise.camera.data.DestinationState
import eu.eurise.camera.data.PhotoLocation
import eu.eurise.camera.data.PrimaDopo
import eu.eurise.camera.data.Rapporto
import eu.eurise.core.suite.AppearanceContract
import eu.eurise.core.suite.CleanMedia
import eu.eurise.core.suite.LightMedia
import eu.eurise.core.suite.SuiteAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Una foto o un video di questa sessione (le sole che si vedono dal blocco schermo). */
data class Shot(val uri: Uri, val isVideo: Boolean, val thumb: ImageBitmap?)

class CameraModel(app: Application) : AndroidViewModel(app) {
    private val prefs = CameraPrefs(app)

    val destinations = mutableStateOf(prefs.destinations().atStart().also { prefs.save(it) })
    val locationOn = mutableStateOf(prefs.locationOn && PhotoLocation.permitted(app))
    val session = mutableStateListOf<Shot>()

    /** Mano dominante della suite (Scrivania): i mancini hanno la fila in basso specchiata. */
    fun translateFrom(): String = prefs.translateFrom
    fun setTranslateFrom(lang: String) { prefs.translateFrom = lang }

    val leftHanded = mutableStateOf(false)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val left = runCatching {
                SuiteAccess.call(app, Uri.parse("content://" + AppearanceContract.authority(BuildConfig.HUB_PACKAGE)),
                    AppearanceContract.METHOD_HAND, null, null)
            }.getOrNull()?.takeIf { it.containsKey(AppearanceContract.KEY_LEFT) }?.getBoolean(AppearanceContract.KEY_LEFT)
            if (left != null) withContext(Dispatchers.Main) { leftHanded.value = left }
        }
        if (locationOn.value) PhotoLocation.warm(app)
    }

    fun update(change: (DestinationState) -> DestinationState) {
        val next = change(destinations.value)
        destinations.value = next
        prefs.save(next)
    }

    fun setLocation(on: Boolean) {
        prefs.locationOn = on
        locationOn.value = on
        if (on) PhotoLocation.warm(getApplication())
    }

    fun location() = if (locationOn.value) PhotoLocation.latest(getApplication()) else null

    /** Notte in corso: null, [NightStep.Hold] mentre scatta, [NightStep.Working] mentre fonde. */
    val night = mutableStateOf<NightStep?>(null)

    enum class NightStep { Hold, Working }

    /** Prima/dopo: la copia della foto di prima (già dritta e ridotta) e la sua data, o null. */
    val before = mutableStateOf<ImageBitmap?>(null)
    private var beforeFile: File? = null
    private var beforeTaken = 0L

    /** Sceglie la foto di prima (dal selettore di Android, nessun permesso): resta sul mirino finché la si toglie. */
    fun pickBefore(uri: Uri, failed: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val file = File(app.cacheDir, "prima.jpg")
            val taken = runCatching {
                app.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATE_TAKEN), null, null, null)?.use { c ->
                    if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else 0L
                }
            }.getOrNull() ?: 0L
            val bitmap = if (PrimaDopo.keep(app.contentResolver, uri, file)) {
                runCatching { android.graphics.BitmapFactory.decodeFile(file.path)?.asImageBitmap() }.getOrNull()
            } else null
            withContext(Dispatchers.Main) {
                if (bitmap == null) { failed(); return@withContext }
                beforeFile = file; beforeTaken = taken; before.value = bitmap
            }
        }
    }

    fun clearBefore() {
        before.value = null
        beforeFile?.delete(); beforeFile = null
    }

    /** L'affiancata prima/dopo, nella stessa cartella della foto nuova [after]. */
    private fun pair(after: Uri, dest: String?) {
        val file = beforeFile ?: return
        val app = getApplication<Application>()
        val day = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.ITALY)
        val first = app.getString(R.string.before_label, if (beforeTaken > 0) day.format(java.util.Date(beforeTaken)) else "")
            .trimEnd(' ', '·')
        val second = app.getString(R.string.after_label, day.format(java.util.Date()))
        val uri = runCatching {
            val target = app.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaOut.pair(dest))!!
            app.contentResolver.openOutputStream(target, "w")!!.use { PrimaDopo.compose(app.contentResolver, file, after, first, second, it) }
            target
        }.onFailure { android.util.Log.w(TAG, "Prima/dopo non riuscita", it) }.getOrNull() ?: return
        val thumb = runCatching { app.contentResolver.loadThumbnail(uri, Size(240, 240), null).asImageBitmap() }.getOrNull()
        viewModelScope.launch(Dispatchers.Main) { session.add(0, Shot(uri, false, thumb)) }
    }

    /** Il rapporto fotografico in PDF della cartella [dest]: restituisce il foglio Condividi, o null se non ci sono foto. */
    suspend fun report(dest: String): Intent? = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        val photos = Rapporto.photos(app.contentResolver, dest)
        val uri = runCatching {
            Rapporto.write(
                app.contentResolver, dest, photos, app.getString(R.string.report_title),
                countLabel = { app.resources.getQuantityString(R.plurals.report_count, it, it) },
                periodLabel = { a, b -> if (a == b) a else app.getString(R.string.report_period, a, b) },
            )
        }.onFailure { android.util.Log.w(TAG, "Rapporto non riuscito", it) }.getOrNull() ?: return@withContext null
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        Intent.createChooser(send, null)
    }

    // --- Foto «Private» (6 dicembre 2026): cifrate in memoria per la cartella protetta della Galleria ---

    /** La Galleria ha la chiave della cartella protetta: si può scattare in «Private». */
    val privateReady = mutableStateOf(false)
    /** Quante foto «Private» sono partite in questa sessione (il mirino lo dice al posto della miniatura). */
    val privateSaved = mutableStateOf(0)

    /** Si chiede alla Galleria la chiave (e si riprova a consegnare ciò che era rimasto in coda). */
    fun checkPrivate() {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = eu.eurise.core.suite.PrivateDropContract.publicKey(getApplication()) != null
            withContext(Dispatchers.Main) { privateReady.value = ok }
            if (ok) retryPending()
        }
    }

    /** Pacchetti già cifrati che la Galleria non ha preso (chiusa dal sistema, aggiornamento): la Fotocamera non li legge. */
    private fun pendingDir() = File(getApplication<Application>().filesDir, "private-in-coda").apply { mkdirs() }

    private fun retryPending() {
        val app = getApplication<Application>()
        pendingDir().listFiles().orEmpty().forEach { f ->
            if (eu.eurise.core.suite.PrivateDropContract.deliver(app, f.readBytes())) f.delete()
        }
    }

    /**
     * Una foto «Privata»: ritocco come le altre, poi cifrata per la Galleria e consegnata; il file in chiaro (nella cache
     * privata della Fotocamera) si cancella subito. Non entra in MediaStore e qui non si rivede. Se la Galleria non la
     * prende, il pacchetto già cifrato resta in coda e riparte al prossimo scatto in «Private».
     */
    fun onPrivate(file: File, retouched: Boolean, done: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val fixed = File(file.parentFile, "privata-ritocco.jpg")
            val ok = runCatching {
                val src = if (!retouched && Ritocco.correctFile(file, fixed)) fixed else file
                val bytes = src.readBytes()
                val key = checkNotNull(eu.eurise.core.suite.PrivateDropContract.publicKey(app)) { "Galleria senza cartella protetta" }
                val now = System.currentTimeMillis()
                val meta = org.json.JSONObject().put("name", MediaOut.fileName("IMG", "jpg", now)).put("taken", now).put("mime", "image/jpeg").toString()
                val box = eu.eurise.core.suite.PrivateBox.seal(key, meta, bytes)
                bytes.fill(0)
                if (!eu.eurise.core.suite.PrivateDropContract.deliver(app, box)) {
                    File(pendingDir(), eu.eurise.core.suite.PrivateDropContract.newName()).writeBytes(box)
                }
                retryPending()
            }.onFailure { android.util.Log.w(TAG, "Foto privata non consegnata", it) }.isSuccess
            if (eu.eurise.core.suite.SuiteAccess.isDebug(app)) android.util.Log.i("EURISE-FOTOCAMERA", "privata consegnata=$ok")
            file.delete()
            fixed.delete()
            withContext(Dispatchers.Main) { done(ok) }
        }
    }

    /** I fotogrammi della Notte: si fondono in sottofondo e la foto finisce dove andrebbe uno scatto normale. */
    fun onNight(frames: List<ByteArray>, dest: String?, failed: () -> Unit) {
        night.value = NightStep.Working
        val where = location()
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val out = File(app.cacheDir, "notte.jpg")
            val uri = runCatching {
                val iso = NotteFoto.isoOf(frames[0], app.cacheDir)
                check(NotteFoto.merge(frames, out, iso, app.cacheDir))
                if (where != null) ExifInterface(out.path).apply { MediaOut.writeGps(this, where); saveAttributes() }
                if (dest == eu.eurise.camera.data.Destinations.PRIVATE) {
                    // «Private»: niente MediaStore; la foto cifrata va alla Galleria (onPrivate cancella il file).
                    val copy = File(app.cacheDir, "notte-privata.jpg").also { out.renameTo(it) }
                    withContext(Dispatchers.Main) {
                        night.value = null
                        onPrivate(copy, retouched = true) { ok -> if (!ok) failed() else privateSaved.value++ }
                    }
                    return@launch
                }
                val target = app.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaOut.photo(dest))!!
                app.contentResolver.openOutputStream(target, "w")!!.use { sink -> out.inputStream().use { it.copyTo(sink) } }
                target
            }.onFailure { android.util.Log.w(TAG, "Notte non riuscita", it) }.getOrNull()
            out.delete()
            withContext(Dispatchers.Main) {
                night.value = null
                if (uri != null) onShot(uri, false, retouched = true, dest = dest) else failed()
            }
        }
    }

    /** La scansione dal mirino: pagina in piano e pulita, salvata come DOC_….jpg (senza posizione né dati dello scatto). */
    val scanning = mutableStateOf(false)
    fun onScan(jpeg: ByteArray, hint: eu.eurise.core.pagina.Quad?, dest: String?, failed: () -> Unit) {
        scanning.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val uri = runCatching {
                val page = checkNotNull(eu.eurise.camera.data.Foglio.pagina(jpeg, hint))
                val target = app.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaOut.scan(dest))!!
                app.contentResolver.openOutputStream(target, "w")!!.use { page.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }
                page.recycle()
                target
            }.getOrNull()
            withContext(Dispatchers.Main) {
                scanning.value = false
                if (uri != null) onShot(uri, false, retouched = true, dest = dest) else failed()
            }
        }
    }

    fun onShot(uri: Uri, isVideo: Boolean, retouched: Boolean = false, dest: String? = null) {
        val shot = Shot(uri, isVideo, null)
        session.add(0, shot)
        val pairing = !isVideo && beforeFile != null
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            // Prima della miniatura, così anche lei ha i colori corretti.
            if (!isVideo && !retouched) Ritocco.correct(app.contentResolver, uri, app.cacheDir)
            if (pairing) pair(uri, dest)
            val thumb = runCatching {
                getApplication<Application>().contentResolver.loadThumbnail(uri, Size(240, 240), null).asImageBitmap()
            }.getOrNull() ?: return@launch
            withContext(Dispatchers.Main) {
                val i = session.indexOfFirst { it.uri == uri }
                if (i >= 0) session[i] = shot.copy(thumb = thumb)
            }
        }
    }

    fun delete(shot: Shot) {
        session.remove(shot)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { getApplication<Application>().contentResolver.delete(shot.uri, null as Bundle?) }
        }
    }

    /**
     * Il foglio Condividi: di base le foto così come sono (decisione del proprietario, 16 dicembre 2026); [clean] toglie
     * posizione e dati del telefono, [lighter] riduce il peso delle foto, sempre su copie. Null se una copia non riesce.
     */
    suspend fun share(shots: List<Shot>, clean: Boolean, lighter: Boolean): Intent? = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        val dir = File(app.cacheDir, "share").apply { deleteRecursively(); mkdirs() }
        val uris = ArrayList<Uri>()
        for ((i, shot) in shots.withIndex()) {
            val raw = File(dir, "eurise-$i." + if (shot.isVideo) "mp4" else "jpg")
            val copied = runCatching {
                app.contentResolver.openInputStream(shot.uri)?.use { input -> raw.outputStream().use { input.copyTo(it) } } != null
            }.getOrDefault(false)
            if (!copied) return@withContext null
            val ready = runCatching {
                val light = if (lighter && !shot.isVideo) LightMedia.image(raw, keepAll = !clean) else raw
                if (!clean) light else if (shot.isVideo) CleanMedia.video(light) else CleanMedia.image(light)
            }.getOrNull() ?: return@withContext null
            uris += FileProvider.getUriForFile(app, app.packageName + ".files", ready)
        }
        if (uris.isEmpty()) return@withContext null
        val type = when {
            shots.all { it.isVideo } -> "video/*"
            shots.none { it.isVideo } -> "image/*"
            else -> "*/*"
        }
        val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
        else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        send.clipData = ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        send.setType(type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        Intent.createChooser(send, null)
    }

    /** La Galleria della suite, se c'è; altrimenti null (chi chiama offre «Apri con»). */
    fun galleryIntent(shot: Shot): Intent? {
        val app = getApplication<Application>()
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(shot.uri, if (shot.isVideo) "video/*" else "image/*")
            .setPackage(BuildConfig.GALLERY_PACKAGE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return SuiteAccess.trusted(app, view)?.takeIf { app.packageManager.resolveActivity(it, 0) != null }
    }

    /** Lo Scanner dell'app Eurise (modalità Documento), solo se l'app Eurise c'è ed è della suite. */
    fun scannerIntent(): Intent? {
        val app = getApplication<Application>()
        val intent = Intent(Intent.ACTION_MAIN).setClassName(BuildConfig.HUB_PACKAGE, BuildConfig.HUB_PACKAGE.removeSuffix(".debug") + ".ScannerApp")
        return SuiteAccess.trusted(app, intent)?.takeIf { app.packageManager.resolveActivity(it, 0) != null }
    }
}
