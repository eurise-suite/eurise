package eu.eurise.browser

import android.os.Handler
import android.os.Looper
import android.util.Log
import org.mozilla.geckoview.GeckoPreferenceController

/**
 * Niente collegamenti «in anticipo» (13 dicembre 2026). Le pagine con la pubblicità all'asta chiedono al motore di
 * preparare decine di indirizzi di agenzie (`<link rel="dns-prefetch">`, `preconnect`, previsione dei link). La
 * protezione blocca le richieste, ma la sola domanda al DNS esce lo stesso, e il telefono la vede: per questo Advanced
 * Privacy di /e/OS contava 25 tracciatori nel Browser anche con la protezione stretta accesa. Con questi valori il motore
 * contatta solo gli indirizzi che la pagina carica davvero, dopo il controllo della protezione. Sono le stesse scelte di
 * arkenfox e di Mullvad Browser; la pagina si apre appena più lenta solo sul primo collegamento a un sito nuovo.
 */
internal object Hardening {
    private val bools = listOf(
        "network.dns.disablePrefetch" to true,
        "network.dns.disablePrefetchFromHTTPS" to true,
        "network.prefetch-next" to false,
        "network.predictor.enabled" to false,
        "network.predictor.enable-prefetch" to false,
        "network.preconnect" to false,
        "network.early-hints.enabled" to false,
        "browser.places.speculativeConnect.enabled" to false,
    )
    private val ints = listOf(
        "network.http.speculative-parallel-limit" to 0,
    )

    /** Da chiamare appena il motore è nato; le chiamate vanno fatte su un thread con il suo Looper. */
    fun apply() {
        Handler(Looper.getMainLooper()).post {
            runCatching {
                val user = GeckoPreferenceController.PREF_BRANCH_USER
                bools.forEach { (name, value) -> GeckoPreferenceController.setGeckoPref(name, value, user) }
                ints.forEach { (name, value) -> GeckoPreferenceController.setGeckoPref(name, value, user) }
            }.onFailure { Log.w("EuriseBrowser", "Collegamenti anticipati non spenti", it) }
        }
    }
}
