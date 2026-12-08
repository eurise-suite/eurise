package eu.eurise.postazione

import android.app.Activity
import android.content.pm.LauncherApps
import android.os.Bundle
import android.widget.Toast
import eu.eurise.core.suite.SuiteAccess
import eu.eurise.postazione.data.nomeWebapp

/**
 * Riceve da Android la richiesta di un browser di installare una webapp («In home» del Browser di Eurise, «Installa» di
 * Firefox, «Aggiungi a schermata Home» di Vivaldi, Brave, Chrome). La webapp va sulla Home, tra le icone sotto le schede,
 * e tra tutte le app dalla A alla Z.
 *
 * Si accetta subito, come faceva la Scrivania dell'app Eurise (prova del proprietario, 8 dicembre 2026: con la Postazione
 * le webapp di Vivaldi e Brave «non compaiono»). Fino al giro 1339 le app fuori dalla suite passavano da una conferma, in
 * questa attività senza storia: Chromium torna davanti appena ha chiesto, la conferma finiva dietro e Android la chiudeva
 * senza che nessuno la vedesse, e la webapp non entrava mai.
 *
 * Sicurezza: la richiesta vera la crea solo Android (`getPinItemRequest`), un'app non può fingerla; Android la accetta
 * solo dall'app in primo piano (quella che si sta usando), e i browser chiedono già conferma prima di mandarla. L'avviso
 * dice quale app l'ha aggiunta, e un'icona si toglie trascinandola su «Togli dalla Home».
 */
class WebappActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val richiesta = runCatching { getSystemService(LauncherApps::class.java)?.getPinItemRequest(intent) }.getOrNull()
        val info = richiesta?.takeIf { it.isValid && it.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT }?.shortcutInfo
        if (richiesta == null || info == null) { finish(); return }
        val nome = nomeWebapp(info)
        if (runCatching { richiesta.accept() }.getOrDefault(false)) {
            eu.eurise.postazione.data.Webapp.daMettereInHome(this, eu.eurise.postazione.data.Webapp.chiave(info.`package`, info.id))
            val chi = if (SuiteAccess.isSuitePackage(this, info.`package`)) null else runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(info.`package`, 0)).toString()
            }.getOrDefault(info.`package`)
            Toast.makeText(this, if (chi == null) getString(R.string.webapp_aggiunta, nome) else getString(R.string.webapp_aggiunta_da, nome, chi), Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
