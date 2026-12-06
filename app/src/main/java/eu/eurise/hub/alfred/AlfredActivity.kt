package eu.eurise.hub.alfred

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import eu.eurise.core.designsystem.theme.EuriseTheme
import eu.eurise.feature.assistant.AlfredPanel
import eu.eurise.feature.assistant.BriefingPanel
import eu.eurise.feature.assistant.Dictation

/**
 * Alfred sopra l'app in cui si è: dal tasto home tenuto premuto (assistente digitale di Android o ACTION_ASSIST),
 * dalla dock (Ricerca AI tenuta premuta) o dalla sua icona. Con [Intent.EXTRA_TEXT] parte già dalla frase; con
 * [EXTRA_BRIEFING] apre il punto della giornata (pulsante «Il punto» in «I tuoi impegni»).
 */
class AlfredActivity : ComponentActivity() {
    private lateinit var dictation: Dictation
    private var session by mutableStateOf(0)
    private var initial by mutableStateOf<String?>(null)
    /** Vero se la frase viene da fuori dell'app Eurise: si mette nel campo, non si esegue ([AlfredTrust]). */
    private var prefill by mutableStateOf(false)
    private var briefing by mutableStateOf(false)
    private var listen by mutableStateOf(false)
    /** Il nome dell'app che ha aperto Alfred se non l'hai aperto tu ([AlfredOrigin]); null se l'hai aperto tu. */
    private var outside by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Dalla schermata di blocco (tavola AlfAvvio): Alfred si apre sopra; ciò che tocca i dati chiede lo sblocco.
        if (android.os.Build.VERSION.SDK_INT >= 27) setShowWhenLocked(eu.eurise.core.data.alfred.AlfredPrefs(this).lockScreen)
        dictation = Dictation(this)
        initial = intent?.getStringExtra(Intent.EXTRA_TEXT)
        prefill = !trusted(intent)
        briefing = intent?.getBooleanExtra(EXTRA_BRIEFING, false) == true
        listen = startsListening(intent)
        outside = outsideApp(intent)
        val source = SuiteBriefingSource(applicationContext)
        setContent {
            EuriseTheme {
                key(session) {
                    if (briefing) BriefingPanel(source, onClose = ::finish)
                    else AlfredPanel(dictation, initial, onClose = ::finish, listenNow = listen, prefillOnly = prefill, openedBy = outside)
                }
            }
        }
    }

    /** Richiamato mentre è aperto: si riparte da capo (o dalla frase nuova). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Il pacchetto di chi lancia vale solo dentro onNewIntent (Android lo cambia per la durata della chiamata).
        setIntent(intent)
        outside = outsideApp(intent)
        initial = intent.getStringExtra(Intent.EXTRA_TEXT)
        prefill = !trusted(intent)
        briefing = intent.getBooleanExtra(EXTRA_BRIEFING, false)
        listen = startsListening(intent)
        session++
    }

    private fun outsideApp(intent: Intent?): String? {
        if (trusted(intent)) return null
        val pkg = AlfredOrigin.launcher(this)
        if (eu.eurise.core.suite.SuiteAccess.isDebug(this)) android.util.Log.i("EURISE-ALFRED", "aperto da ${pkg ?: "?"}")
        return if (AlfredOrigin.byUser(this, pkg)) null else AlfredOrigin.label(this, pkg)
    }

    private fun trusted(intent: Intent?) = intent?.getStringExtra(eu.eurise.core.data.alfred.AlfredTrust.EXTRA) == eu.eurise.core.data.alfred.AlfredTrust.token

    /** Dal tasto home tenuto premuto o da un comando vocale si comincia ad ascoltare senza altri tocchi. */
    private fun startsListening(intent: Intent?): Boolean =
        intent?.action == Intent.ACTION_ASSIST || intent?.action == Intent.ACTION_VOICE_COMMAND || intent?.getBooleanExtra(EXTRA_LISTEN, false) == true

    companion object {
        /** Apri Alfred già in ascolto (per esempio dal microfono della dock). */
        const val EXTRA_LISTEN = "eu.eurise.extra.ALFRED_LISTEN"
        /** Il punto della giornata invece del pannello dei comandi; lo stesso nome usa la Scrivania. */
        const val EXTRA_BRIEFING = "eu.eurise.extra.ALFRED_BRIEFING"
    }

    override fun onDestroy() {
        dictation.release()
        super.onDestroy()
    }
}
