package eu.eurise.browser

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.ContentPermission
import org.mozilla.geckoview.TranslationsController
import org.mozilla.geckoview.WebExtension

/**
 * Il motore Gecko, uno per l'app: protezione dai tracciatori «rigorosa» (la stessa di Firefox), cookie di terze parti
 * isolati, l'estensione Eurise integrata. Niente telemetria: GeckoView da solo non ne manda.
 */
object Gecko {
    private const val TAG = "EuriseBrowser"
    private const val EXTENSION_ID = "eurise@eurise.eu"
    private const val EXTENSION_URL = "resource://android/assets/eurise/"

    @Volatile private var runtime: GeckoRuntime? = null

    /** L'estensione Eurise, quando GeckoView l'ha caricata. */
    var extension: WebExtension? = null
        private set
    private val waiting = mutableListOf<(WebExtension) -> Unit>()

    /** Tracciatori bloccati da quando l'app è aperta (la nuova scheda lo dice). */
    var blockedTotal by mutableIntStateOf(0)
    /** Chiamata a ogni tracciatore fermato (il conteggio della settimana sta nel modello). */
    var onBlocked: () -> Unit = {}

    /** La vista di Gecko sullo schermo (per «Cattura»). */
    var view: org.mozilla.geckoview.GeckoView? = null
    /** Le viste vive (due con le schede affiancate): una sessione sta in una vista sola alla volta. */
    val views = java.util.Collections.newSetFromMap(java.util.WeakHashMap<org.mozilla.geckoview.GeckoView, Boolean>())

    /** Le impostazioni da applicare al motore appena nasce (le fissa il modello prima della prima scheda). */
    var settings: BrowserSettings? = null

    /** Riapplica le impostazioni al motore già acceso (dopo un cambio nelle Impostazioni). */
    fun apply(context: Context) {
        val rt = runtime(context)
        settings?.applyTo(rt.settings)
    }

    fun runtime(context: Context): GeckoRuntime = runtime ?: synchronized(this) {
        runtime ?: GeckoRuntime.create(
            context.applicationContext,
            GeckoRuntimeSettings.Builder()
                .contentBlocking(
                    ContentBlocking.Settings.Builder()
                        .antiTracking(ContentBlocking.AntiTracking.STRICT)
                        .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
                        .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)
                        .build(),
                )
                .aboutConfigEnabled(false)
                .consoleOutput(false)
                .loginAutofillEnabled(true)
                .build(),
        ).also { rt ->
            runtime = rt
            // Nessuna domanda al DNS per indirizzi che la pagina non carica (Hardening.kt).
            Hardening.apply()
            // Gli accessi ai siti vengono da Eurise Password (Logins).
            rt.autocompleteStorageDelegate = Logins
            // Estensioni di Firefox scelte dall'utente (tavola BrwEstensioni): prima di installarne una, i permessi.
            Extensions.attach(rt)
            settings?.applyTo(rt.settings)
            // Posizioni date «solo questa volta» prima di una chiusura dell'app: tornano «da chiedere».
            SitePermissions.resetOnce(context) { p -> rt.storageController.setPermission(p, GeckoSession.PermissionDelegate.ContentPermission.VALUE_PROMPT) }
            rt.webExtensionController.ensureBuiltIn(EXTENSION_URL, EXTENSION_ID).accept(
                { ext -> if (ext != null) synchronized(waiting) { extension = ext; waiting.forEach { it(ext) }; waiting.clear() } },
                { e -> Log.w(TAG, "Estensione Eurise non caricata", e) },
            )
        }
    }

    /** Chiama [block] con l'estensione appena è pronta (subito, se lo è già). */
    fun withExtension(block: (WebExtension) -> Unit) {
        val ext = synchronized(waiting) { extension ?: run { waiting += block; null } }
        if (ext != null) block(ext)
    }
}

/**
 * Una scheda: la sessione Gecko e ciò che l'interfaccia mostra (indirizzo, titolo, avanzamento, tracciatori bloccati).
 * Le schede private non lasciano cronologia né cookie dopo la chiusura.
 */
class Tab(
    context: Context,
    val id: Long,
    val private: Boolean,
    onNewTab: (String) -> Unit,
    /** La cronologia (null nelle schede private: lì non si annota nulla). */
    private val history: HistoryStore? = null,
    /** Pagine scure accese? Lo chiede l'estensione a ogni pagina. */
    private val dark: () -> Boolean = { false },
    /** Immagini caricate? (Strumenti › Immagini sì/no: senza, le pagine pesano meno). */
    private val images: () -> Boolean = { true },
    /**
     * Apri subito la sessione nel motore? Le schede riaperte all'avvio no: ogni sessione aperta costa memoria e lavoro al
     * motore anche se non si vede, quindi si apre quando la scheda va in vista ([ensureOpen]).
     */
    startOpen: Boolean = true,
) {
    private val appContext = context.applicationContext

    val session: GeckoSession = GeckoSession(
        GeckoSessionSettings.Builder().usePrivateMode(private).allowJavascript(true).build(),
    )

    var url by mutableStateOf("")
    var title by mutableStateOf("")
    var progress by mutableIntStateOf(100)
    var canBack by mutableStateOf(false)
    var canForward by mutableStateOf(false)
    var secure by mutableStateOf(true)
    var blocked by mutableIntStateOf(0)
    var fullscreen by mutableStateOf(false)
    /** Il permesso «protezione dai tracciatori» di questo sito, per lo sblocco rapido (BrwSblocca). */
    var trackingPermission: ContentPermission? = null
        private set
    var protectionOn by mutableStateOf(true)
    /** Bolla «Accedi come…» (più accessi per il sito) e bolla «Salvo l'accesso?»: le risposte vanno a Gecko. */
    var loginChoice by mutableStateOf<LoginChoice?>(null)
    var loginSave by mutableStateOf<LoginSave?>(null)
    /** La richiesta della pagina in corso (avviso, conferma, menu a tendina, data…): la mostra [PagePromptDialog]. */
    var pagePrompt by mutableStateOf<PageAsk?>(null)
    /** Un link verso un'altra app aperto dalla pagina da sola (non toccato da te): si chiede prima ([External]). */
    var externalAsk by mutableStateOf<ExternalLink?>(null)
    /** «Scegli un file» della pagina: lo apre l'attività ([FilePicker]). */
    var onFiles: (PageAsk) -> Unit = { it.cancel() }
    /** Un sito chiede fotocamera, microfono o posizione ([SitePermissions]): la domanda la mostra [PagePromptDialog]. */
    var permissionAsk by mutableStateOf<SiteAsk?>(null)
    /** Chiede ad Android i suoi permessi (lo fa l'attività); risponde vero se concessi. */
    var onAndroidPermissions: (List<String>, (Boolean) -> Unit) -> Unit = { _, done -> done(false) }
    /** Un file da scaricare (risposta che Gecko non mostra): si salva la risposta già ricevuta (vedi [Downloads]). */
    var onDownload: (org.mozilla.geckoview.WebResponse) -> Unit = {}
    /** «Sito PC»: la versione per il computer di questo sito. */
    var desktop by mutableStateOf(false)
        private set
    /** La lingua della pagina riconosciuta dal motore (per «Traduci») e se la pagina è tradotta. */
    var pageLanguage by mutableStateOf<String?>(null)
        private set
    var translated by mutableStateOf(false)
        private set
    /** Risultati di «Trova nella pagina»: posizione e totale. */
    var findCurrent by mutableIntStateOf(0)
    var findTotal by mutableIntStateOf(0)
    /** Ultima volta che la scheda era in vista (per chiudere da sole quelle dimenticate). */
    var lastActive: Long = System.currentTimeMillis()
    /** Il gruppo colorato della scheda (tavola BrwSessioni), o nessuno. */
    var group by mutableStateOf<String?>(null)
    /** Miniatura della pagina per la griglia delle schede (solo in memoria). */
    var thumb by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    /** Indirizzo da caricare quando la scheda torna in vista (schede riaperte all'avvio). */
    var pending: String? = null
    /**
     * Lo stato della scheda nel motore (cronologia avanti e indietro, punto di lettura, moduli), come lo salva Firefox.
     * Serve a riprendere la scheda dov'era, dalla cache, invece di ricaricarla da zero (prova del 23 novembre).
     */
    var state: GeckoSession.SessionState? = null
    /** Lo stato da riprendere quando la scheda torna in vista (riaperta all'avvio o chiusa dal sistema). */
    var pendingState: GeckoSession.SessionState? = null
    /** La scheda è in vista adesso ([setVisible]). */
    private var visible = false
    /** La sessione è stata chiusa dal sistema mentre la scheda era a riposo: al ritorno la vista si ricollega. */
    private var closedBySystem = false

    /** La sessione è aperta nel motore (dichiarata prima di init: lì [ensureOpen] la mette a true). */
    private var opened = false

    private var port: WebExtension.Port? = null
    private var pageRequest: ((PageInfo?) -> Unit)? = null

    init {
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<ContentPermission>,
                hasUserGesture: Boolean,
            ) {
                this@Tab.url = url.orEmpty()
                trackingPermission = perms.firstOrNull { it.permission == GeckoSession.PermissionDelegate.PERMISSION_TRACKING }
                protectionOn = trackingPermission?.value != ContentPermission.VALUE_ALLOW
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) { canBack = canGoBack }
            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) { canForward = canGoForward }

            // tel:, mailto:, intent:, il ritorno dell'accesso di un'app: a un'altra app ([External]), con il tuo tocco
            // subito, per un rimando della pagina dopo una domanda. Prima il motore li scartava (6 dicembre 2026).
            override fun onLoadRequest(session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest): GeckoResult<AllowOrDeny>? {
                if (Links.opensInEngine(request.uri)) return null
                val link = External.of(appContext, request.uri, from = request.triggerUri ?: url) ?: return GeckoResult.deny()
                if (request.hasUserGesture) External.open(appContext, link, this@Tab) else externalAsk = link
                return GeckoResult.deny()
            }

            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                onNewTab(uri)
                return null
            }
        }
        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                progress = 5; blocked = 0; this@Tab.url = url
                // Una posizione data «solo questa volta» vale fino alla pagina dopo ([SitePermissions]).
                SitePermissions.resetOnce(appContext) { p -> Gecko.runtime(appContext).storageController.setPermission(p, ContentPermission.VALUE_PROMPT) }
                permissionAsk?.answer(SitePermissions.Answer.Never)
                loginChoice?.dismiss(); loginChoice = null
            }
            override fun onPageStop(session: GeckoSession, success: Boolean) { progress = 100 }
            override fun onProgressChange(session: GeckoSession, progress: Int) { this@Tab.progress = progress }
            override fun onSecurityChange(session: GeckoSession, securityInfo: GeckoSession.ProgressDelegate.SecurityInformation) {
                secure = securityInfo.isSecure
            }
            override fun onSessionStateChange(session: GeckoSession, sessionState: GeckoSession.SessionState) {
                state = sessionState
            }
        }
        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                this@Tab.title = title.orEmpty()
                if (title != null && url.startsWith("http")) history?.let { h -> Thread { h.title(url, title) }.start() }
            }
            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) { fullscreen = fullScreen }
            // Il processo della pagina si è chiuso (memoria, errore del motore): senza riaprire la sessione la scheda
            // restava nera (prova del 14 novembre). Si riapre solo la scheda in vista, dal suo stato; le altre aspettano di
            // tornare in vista (prima si ricaricavano tutte insieme da zero, lentissimo: prova del 23 novembre).
            override fun onCrash(session: GeckoSession) = revive(context)
            override fun onKill(session: GeckoSession) = revive(context)
            override fun onExternalResponse(session: GeckoSession, response: org.mozilla.geckoview.WebResponse) {
                // Un'estensione di Firefox (pulsante «Aggiungi» su addons.mozilla.org): la installa il motore, che prima
                // chiede il permesso con la scheda dei permessi (Extensions.prompt).
                val type = response.headers["Content-Type"] ?: response.headers["content-type"]
                if (type?.startsWith("application/x-xpinstall") == true || response.uri.substringBefore('?').endsWith(".xpi")) {
                    Extensions.install(response.uri)
                    return
                }
                onDownload(response)
            }
        }
        session.historyDelegate = object : GeckoSession.HistoryDelegate {
            override fun onVisited(session: GeckoSession, url: String, lastVisitedURL: String?, flags: Int): GeckoResult<Boolean>? {
                val h = history ?: return null
                val skip = GeckoSession.HistoryDelegate.VISIT_REDIRECT_SOURCE or GeckoSession.HistoryDelegate.VISIT_REDIRECT_SOURCE_PERMANENT or
                    GeckoSession.HistoryDelegate.VISIT_UNRECOVERABLE_ERROR
                if ((flags and GeckoSession.HistoryDelegate.VISIT_TOP_LEVEL) == 0 || (flags and skip) != 0) return GeckoResult.fromValue(false)
                val t = title
                Thread { h.add(url, t) }.start()
                return GeckoResult.fromValue(true)
            }
        }
        session.setTranslationsSessionDelegate(object : TranslationsController.SessionTranslation.Delegate {
            override fun onTranslationStateChange(session: GeckoSession, translationState: TranslationsController.SessionTranslation.TranslationState?) {
                translationState?.detectedLanguages?.docLangTag?.let { pageLanguage = it }
                translated = translationState?.requestedTranslationPair != null
            }
        })
        // Accessi ai siti: quale accesso usare e se salvarne uno nuovo (bolle sopra la barra; Logins per i dati).
        session.promptDelegate = object : GeckoSession.PromptDelegate {
            private fun ask(p: GeckoSession.PromptDelegate.BasePrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                pagePrompt?.cancel()
                pagePrompt = PageAsk(p, result).also { a -> a.onGone { if (pagePrompt === a) pagePrompt = null } }
                return result
            }
            override fun onAlertPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.AlertPrompt) = ask(prompt)
            override fun onButtonPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.ButtonPrompt) = ask(prompt)
            override fun onTextPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.TextPrompt) = ask(prompt)
            override fun onChoicePrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.ChoicePrompt) = ask(prompt)
            override fun onDateTimePrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.DateTimePrompt) = ask(prompt)
            override fun onColorPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.ColorPrompt) = ask(prompt)
            override fun onAuthPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.AuthPrompt) = ask(prompt)
            override fun onBeforeUnloadPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.BeforeUnloadPrompt) = ask(prompt)
            override fun onRepostConfirmPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.RepostConfirmPrompt) = ask(prompt)
            override fun onFilePrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.FilePrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                onFiles(PageAsk(prompt, result))
                return result
            }
            override fun onLoginSelect(
                session: GeckoSession,
                request: GeckoSession.PromptDelegate.AutocompleteRequest<org.mozilla.geckoview.Autocomplete.LoginSelectOption>,
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                loginChoice?.dismiss()
                loginChoice = LoginChoice(request.options.toList(), request, result).also { c ->
                    c.onGone { if (loginChoice === c) loginChoice = null }
                }
                return result
            }

            override fun onLoginSave(
                session: GeckoSession,
                request: GeckoSession.PromptDelegate.AutocompleteRequest<org.mozilla.geckoview.Autocomplete.LoginSaveOption>,
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse>? {
                // Nelle schede private non si salva nulla.
                if (private) return GeckoResult.fromValue(request.dismiss())
                val option = request.options.firstOrNull() ?: return GeckoResult.fromValue(request.dismiss())
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                loginSave?.dismiss()
                loginSave = LoginSave(option.value, update = option.value.guid != null, request = request, result = result).also { c ->
                    c.onGone { if (loginSave === c) loginSave = null }
                }
                return result
            }
        }
        session.permissionDelegate = permissions()
        session.contentBlockingDelegate = object : ContentBlocking.Delegate {
            override fun onContentBlocked(session: GeckoSession, event: ContentBlocking.BlockEvent) {
                blocked++
                Gecko.blockedTotal++
                Gecko.onBlocked()
            }
        }
        if (startOpen) ensureOpen()
    }

    /**
     * Fotocamera, microfono e posizione chiesti sito per sito ([SitePermissions]); notifiche dei siti negate; gli altri
     * permessi (memoria, riproduzione automatica, DRM, rete locale) come prima, cioè a giudizio del motore senza domande.
     */
    private fun permissions() = object : GeckoSession.PermissionDelegate {
        override fun onAndroidPermissionsRequest(
            session: GeckoSession, permissions: Array<out String>?, callback: GeckoSession.PermissionDelegate.Callback,
        ) {
            val asked = permissions.orEmpty().toList()
            if (asked.isEmpty() || !asked.all { it in SitePermissions.ANDROID }) { callback.reject(); return }
            if (asked.all { appContext.checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }) { callback.grant(); return }
            // Fotocamera e microfono: il motore li chiede prima di sapere quale sito li vuole (per elencare i dispositivi).
            // Android li chiede dopo il tuo sì al sito (onMediaPermissionRequest), quindi qui non si apre nessuna finestra.
            if (asked.none { it.contains("LOCATION") }) { callback.grant(); return }
            // La posizione: il motore la chiede dopo il tuo sì al sito (onContentPermissionRequest).
            onAndroidPermissions(SitePermissions.Kind.Location.android) { ok -> if (ok) callback.grant() else callback.reject() }
        }

        override fun onContentPermissionRequest(session: GeckoSession, perm: ContentPermission): GeckoResult<Int>? {
            val deny = GeckoResult.fromValue(ContentPermission.VALUE_DENY)
            return when (perm.permission) {
                // Decisione del proprietario: le notifiche dei siti restano spente, senza domande.
                GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> deny
                GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> {
                    val origin = SitePermissions.origin(perm.uri) ?: return deny
                    val result = GeckoResult<Int>()
                    ask(origin, listOf(SitePermissions.Kind.Location)) { a ->
                        when (a) {
                            SitePermissions.Answer.Never -> result.complete(ContentPermission.VALUE_DENY)
                            SitePermissions.Answer.Always -> result.complete(ContentPermission.VALUE_ALLOW)
                            SitePermissions.Answer.Once -> {
                                if (!perm.privateMode) SitePermissions.rememberOnce(appContext, perm)
                                result.complete(ContentPermission.VALUE_ALLOW)
                            }
                        }
                    }
                    result
                }
                else -> GeckoResult.fromValue(ContentPermission.VALUE_PROMPT)
            }
        }

        override fun onMediaPermissionRequest(
            session: GeckoSession, uri: String,
            video: Array<out GeckoSession.PermissionDelegate.MediaSource>?, audio: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
            callback: GeckoSession.PermissionDelegate.MediaCallback,
        ) {
            // Solo fotocamera e microfono veri: niente schermo né audio del sistema.
            val cam = video?.firstOrNull { it.source == GeckoSession.PermissionDelegate.MediaSource.SOURCE_CAMERA }
            val mic = audio?.firstOrNull { it.source == GeckoSession.PermissionDelegate.MediaSource.SOURCE_MICROPHONE }
            val origin = SitePermissions.origin(uri)
            // Solo la pagina principale: un riquadro di un altro sito non riceve fotocamera né microfono.
            if ((cam == null && mic == null) || origin == null || origin != SitePermissions.origin(url)) { callback.reject(); return }
            val kinds = listOfNotNull(cam?.let { SitePermissions.Kind.Camera }, mic?.let { SitePermissions.Kind.Microphone })
            val stored = if (private) emptyList() else kinds.map { SitePermissions.stored(appContext, origin, it) }
            val go = {
                onAndroidPermissions(kinds.flatMap { it.android }) { ok -> if (ok) callback.grant(cam, mic) else callback.reject() }
            }
            when {
                stored.any { it == false } -> callback.reject()
                stored.isNotEmpty() && stored.all { it == true } -> go()
                else -> ask(origin, kinds) { a ->
                    if (a == SitePermissions.Answer.Never) {
                        if (!private) kinds.forEach { SitePermissions.store(appContext, origin, it, false) }
                        callback.reject()
                    } else {
                        if (a == SitePermissions.Answer.Always && !private) kinds.forEach { SitePermissions.store(appContext, origin, it, true) }
                        go()
                    }
                }
            }
        }
    }

    /** Mostra la domanda del sito; una domanda ancora aperta della stessa scheda vale «No». */
    private fun ask(origin: String, kinds: List<SitePermissions.Kind>, then: (SitePermissions.Answer) -> Unit) {
        permissionAsk?.answer(SitePermissions.Answer.Never)
        permissionAsk = SiteAsk(origin, kinds, private) { a ->
            permissionAsk = null
            then(a)
        }
    }

    /** Apre la sessione nel motore, se non lo è già, e la collega all'estensione Eurise. */
    fun ensureOpen() {
        if (opened) return
        opened = true
        session.open(Gecko.runtime(appContext))
        Gecko.withExtension { ext ->
            session.webExtensionController.setMessageDelegate(ext, object : WebExtension.MessageDelegate {
                override fun onConnect(port: WebExtension.Port) {
                    this@Tab.port = port
                    runCatching { port.postMessage(JSONObject().put("type", "dark").put("on", dark())) }
                    runCatching { port.postMessage(JSONObject().put("type", "images").put("on", images())) }
                    port.setDelegate(object : WebExtension.PortDelegate {
                        override fun onPortMessage(message: Any, port: WebExtension.Port) {
                            val o = message as? JSONObject ?: return
                            if (o.optString("type") == "icon") {
                                SiteIcons.offer(appContext, o.optString("host"), o.optString("url"), private)
                                return
                            }
                            if (o.optString("type") == "page") {
                                pageRequest?.invoke(PageInfo.from(o))
                                pageRequest = null
                            }
                        }

                        override fun onDisconnect(port: WebExtension.Port) {
                            if (this@Tab.port === port) this@Tab.port = null
                        }
                    })
                }
            }, "browser")
        }
    }

    /**
     * La scheda è in vista o no. Quelle che non si vedono vanno a riposo nel motore (niente disegno, timer rallentati,
     * priorità bassa): prima restavano tutte attive e le pagine in secondo piano rubavano processore e memoria a quella
     * che si guarda. Quella in vista ha la priorità alta.
     */
    fun setVisible(on: Boolean) {
        visible = on
        if (!opened) return
        runCatching {
            session.setActive(on)
            session.setPriorityHint(if (on) GeckoSession.PRIORITY_HIGH else GeckoSession.PRIORITY_DEFAULT)
        }
    }

    /** Cresce a ogni riapertura della sessione: la vista della pagina si ricollega (GeckoHost). */
    var revived by mutableStateOf(0)
        private set

    private fun revive(context: Context) {
        val address = url
        val saved = state
        runCatching { if (session.isOpen) session.close() }
        if (!visible) {
            // A riposo: si riprende quando torna in vista ([resume]), senza caricare nulla adesso.
            opened = false
            closedBySystem = true
            pendingState = saved
            if (saved == null && address.isNotBlank() && address != "about:blank") pending = address
            return
        }
        runCatching {
            session.open(Gecko.runtime(context))
            if (saved != null) session.restoreState(saved)
            else if (address.isNotBlank() && address != "about:blank") session.loadUri(address)
        }
        revived++
    }

    /**
     * Riporta in vita la scheda che torna in vista: dal suo stato salvato (cronologia, punto di lettura, cache) o, se non
     * c'è, dall'indirizzo. Restituisce falso se non c'era niente da riprendere.
     */
    fun resume(): Boolean {
        val saved = pendingState
        val address = pending
        if (saved == null && address == null) return false
        pendingState = null
        pending = null
        ensureOpen()
        if (saved != null) runCatching { session.restoreState(saved) } else if (address != null) session.loadUri(address)
        if (closedBySystem) { closedBySystem = false; revived++ }
        return true
    }

    /** Titolo, selezione e testo della pagina, letti dall'estensione Eurise solo quando servono (In Note, Ascolta). */
    fun page(callback: (PageInfo?) -> Unit) {
        val p = port
        if (p == null) { callback(PageInfo(url, title, "", "", "")); return }
        pageRequest = callback
        runCatching { p.postMessage(JSONObject().put("type", "page")) }.onFailure { pageRequest = null; callback(PageInfo(url, title, "", "", "")) }
    }

    fun load(address: String) { ensureOpen(); session.loadUri(address) }

    /** Pagine scure: l'estensione scurisce la pagina che non ha un suo tema scuro (o la riporta com'era). */
    fun setDark(on: Boolean) {
        runCatching { port?.postMessage(JSONObject().put("type", "dark").put("on", on)) }
    }

    /** Immagini sì/no: lo dice all'estensione, che le blocca prima che si scarichino. */
    fun setImages(on: Boolean) {
        runCatching { port?.postMessage(JSONObject().put("type", "images").put("on", on)) }
    }

    /** «Sito PC»: chiede la versione per il computer (o torna a quella per il telefono) e ricarica. */
    @JvmName("changeDesktop") fun setDesktop(on: Boolean) {
        desktop = on
        session.settings.setUserAgentMode(if (on) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP else GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
        session.settings.setViewportMode(if (on) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP else GeckoSessionSettings.VIEWPORT_MODE_MOBILE)
        session.reload()
    }

    /** Trova nella pagina; vuoto toglie l'evidenziazione. */
    fun find(text: String, backwards: Boolean = false) {
        if (text.isEmpty()) { session.finder.clear(); findCurrent = 0; findTotal = 0; return }
        session.finder.find(text, if (backwards) GeckoSession.FINDER_FIND_BACKWARDS else 0).accept { r ->
            if (r != null) { findCurrent = r.current; findTotal = r.total }
        }
    }

    fun stopFind() { session.finder.clear(); findCurrent = 0; findTotal = 0 }

    /**
     * Traduce la pagina sul telefono (Firefox Translations: il modello della lingua si scarica una volta da Mozilla, il
     * testo della pagina non esce). Se è già tradotta, torna all'originale. [onError] riceve il motivo.
     */
    fun translate(to: String, onError: (String) -> Unit) {
        val t = session.sessionTranslation ?: return onError("engine")
        if (translated) { t.restoreOriginalPage(); return }
        val from = pageLanguage ?: return onError("language")
        if (from.substringBefore('-') == to) return onError("same")
        t.translate(from, to, null).accept({ }, { e -> onError(e?.message ?: "error") })
    }

    fun close() = runCatching { session.close() }
}

/** Ciò che l'estensione dice della pagina. */
data class PageInfo(val url: String, val title: String, val selection: String, val description: String, val text: String) {
    companion object {
        fun from(o: JSONObject) = PageInfo(
            o.optString("url"), o.optString("title"), o.optString("selection"), o.optString("description"), o.optString("text"),
        )
    }
}
