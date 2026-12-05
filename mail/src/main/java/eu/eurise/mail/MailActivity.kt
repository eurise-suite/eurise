package eu.eurise.mail

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import eu.eurise.core.designsystem.theme.EuriseTheme
import eu.eurise.core.suite.FilesContract
import eu.eurise.core.suite.HubBridge
import java.io.File

/** Eurise Email: la posta di tutte le caselle in una. Si apre anche dai link «mailto:» delle altre app. */
class MailActivity : ComponentActivity(), MailActions {
    private lateinit var model: MailModel
    /** «mailto:» o «Condividi» arrivati con Email già aperta (singleTask: passano da onNewIntent, non da onCreate). */
    private val incoming = androidx.compose.runtime.mutableStateOf<Draft?>(null)
    private val notifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private var onPicked: ((List<Uri>) -> Unit)? = null
    // Il calendario (tavole InsDisponibilitaMail e InsCondividi): chiesto solo quando serve, letto solo sul telefono.
    private var onCalendar: ((Boolean) -> Unit)? = null
    private val calendar = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        onCalendar?.invoke(r[Manifest.permission.READ_CALENDAR] == true || eu.eurise.core.insieme.Agenda.canRead(this)); onCalendar = null
    }
    private val fromFiles = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.data?.let { onPicked?.invoke(listOf(it)) }
    }
    private val fromSystem = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) onPicked?.invoke(uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        model = MailModel(applicationContext, lifecycleScope)
        if (model.accounts.isNotEmpty()) SyncWorker.schedule(this)
        val draft = draftFrom(intent)
        openFrom(intent)
        setContent { EuriseTheme { MailApp(model, this, draft, incoming.value) { incoming.value = null } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // 5 dicembre 2026: con Email già aperta un indirizzo toccato in un'altra app o un file condiviso riportavano
        // davanti la posta senza aprire Scrivi (e i file si perdevano).
        draftFrom(intent)?.let { incoming.value = it }
        openFrom(intent)
    }

    /** Dalla Chat («Una persona, tutti i canali»): si apre l'email toccata nel filo della persona («casella:uid»). */
    private fun openFrom(intent: Intent?) {
        if (intent?.action != eu.eurise.core.suite.PeopleContract.ACTION_OPEN_MAIL) return
        val ref = intent.getStringExtra(eu.eurise.core.suite.PeopleContract.EXTRA_REF) ?: return
        val account = ref.substringBeforeLast(':')
        val uid = ref.substringAfterLast(':').toLongOrNull() ?: return
        if (model.account(account) == null) return
        val s = model.messages.firstOrNull { it.accountId == account && it.uid == uid } ?: Summary(account, uid, "", "", "", 0L, true, Kind.People)
        model.open(s)
    }

    /** «mailto:», «Invia email» e «Condividi» delle altre app: si apre Scrivi già compilato. */
    private fun draftFrom(intent: Intent?): Draft? {
        intent ?: return null
        return when (intent.action) {
            Intent.ACTION_SENDTO, Intent.ACTION_VIEW -> intent.data?.takeIf { it.scheme == "mailto" }?.let { uri ->
                val raw = uri.schemeSpecificPart.orEmpty()
                val to = raw.substringBefore('?')
                val query = raw.substringAfter('?', "")
                fun param(name: String) = query.split('&').firstOrNull { it.startsWith("$name=", ignoreCase = true) }
                    ?.substringAfter('=')?.let { Uri.decode(it) }.orEmpty()
                Draft(to = Uri.decode(to), cc = param("cc"), subject = param("subject"), body = param("body"))
            }
            // Da Office, File, Galleria, Scanner…: «Condividi» o «Invia per email» con i file allegati.
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> Draft(
                to = intent.getStringArrayExtra(Intent.EXTRA_EMAIL)?.joinToString(", ").orEmpty(),
                subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty(),
                body = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty(),
                attachments = streams(intent),
            )
            else -> null
        }
    }

    override fun openFile(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.allegati", file)
        val ext = file.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .also { it.clipData = ClipData.newRawUri(file.name, uri) }
        runCatching { startActivity(Intent.createChooser(view, file.name)) }.onFailure { toast(getString(R.string.ml_attachment_failed)) }
    }

    @Suppress("DEPRECATION")
    private fun streams(intent: Intent): List<Uri> = when (intent.action) {
        Intent.ACTION_SEND_MULTIPLE -> intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        else -> listOfNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
    }.filter { eu.eurise.core.suite.SuiteAccess.isForeignUri(this, it) } // mai i file della Posta stessa (account, cache) come allegato

    override fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    override fun text(id: Int): String = getString(id)

    override fun start(intent: Intent?): Boolean = intent != null && runCatching { startActivity(intent) }.isSuccess

    override fun toHub(task: Boolean, text: String) {
        val ok = HubBridge.send(this, BuildConfig.HUB_PACKAGE, BuildConfig.SUITE_PERMISSION,
            if (task) HubBridge.ACTION_TASK else HubBridge.ACTION_NOTE, text)
        if (!ok) toast(getString(R.string.ml_no_hub))
    }

    override fun saveIn(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.allegati", file)
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "application/octet-stream"
        val save = FilesContract.saveIn(this, BuildConfig.HUB_PACKAGE, uri, mime, file.name, "document", getString(R.string.ml_app_name))
        if (!start(save)) toast(getString(R.string.ml_no_hub))
    }

    override fun pickAttachments(onPicked: (List<Uri>) -> Unit) {
        this.onPicked = onPicked
        val files = FilesContract.openFrom(this, BuildConfig.HUB_PACKAGE, emptyList(), getString(R.string.ml_app_name))
        val ok = files != null && runCatching { fromFiles.launch(files) }.isSuccess
        if (!ok) runCatching { fromSystem.launch(arrayOf("*/*")) }
    }

    override fun toPassword(title: String, username: String, secret: String, url: String): Boolean {
        val add = eu.eurise.core.suite.PasswordContract.addIntent(this, packageName.endsWith(".debug"), title, secret, username, url)
            ?: return false
        return runCatching { startActivity(add) }.isSuccess
    }

    override fun hasPassword(): Boolean =
        eu.eurise.core.suite.PasswordContract.addIntent(this, packageName.endsWith(".debug"), "", "x") != null

    override fun openLink(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    override fun askCalendar(done: (Boolean) -> Unit) {
        if (eu.eurise.core.insieme.Agenda.canRead(this) && eu.eurise.core.insieme.Agenda.canWrite(this)) return done(true)
        onCalendar = done
        calendar.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
    }

    override fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
