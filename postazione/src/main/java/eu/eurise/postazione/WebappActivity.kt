package eu.eurise.postazione

import android.app.Activity
import android.app.AlertDialog
import android.content.pm.LauncherApps
import android.os.Bundle
import android.widget.Toast
import eu.eurise.core.suite.SuiteAccess
import eu.eurise.postazione.data.nomeWebapp

/**
 * Riceve da Android la richiesta di un browser di installare una webapp («In home» del Browser di Eurise, «Installa» di
 * Firefox, «Aggiungi a schermata Home»). La webapp finisce tra tutte le app, dalla A alla Z (richiesta del proprietario,
 * 30 novembre 2026), e dall'8 dicembre anche sulla Home, tra le icone sotto le schede (non si trovava: «non compaiono da
 * nessuna parte»).
 *
 * Sicurezza: la richiesta vera la crea solo Android (`getPinItemRequest`), un'app non può fingerla. Le app della suite
 * (permesso di firma) le aggiungono subito: la persona ha appena toccato «In home». Le altre app passano da una conferma
 * con il nome di chi chiede, perché un'app qualsiasi potrebbe provare a mettere un'icona falsa («Password», «Banca»)
 * senza che la persona abbia chiesto nulla.
 */
class WebappActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val richiesta = runCatching { getSystemService(LauncherApps::class.java)?.getPinItemRequest(intent) }.getOrNull()
        val info = richiesta?.takeIf { it.isValid && it.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT }?.shortcutInfo
        if (richiesta == null || info == null) { finish(); return }
        val nome = nomeWebapp(info)
        val accetta = {
            if (runCatching { richiesta.accept() }.getOrDefault(false)) {
                eu.eurise.postazione.data.Webapp.daMettereInHome(this, eu.eurise.postazione.data.Webapp.chiave(info.`package`, info.id))
                Toast.makeText(this, getString(R.string.webapp_aggiunta, nome), Toast.LENGTH_LONG).show()
            }
            finish()
        }
        if (SuiteAccess.isSuitePackage(this, info.`package`)) { accetta(); return }
        val chi = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(info.`package`, 0)).toString()
        }.getOrDefault(info.`package`)
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(getString(R.string.webapp_chiede, chi))
            .setMessage(getString(R.string.webapp_conferma, nome))
            .setPositiveButton(R.string.webapp_aggiungi) { _, _ -> accetta() }
            .setNegativeButton(R.string.annulla) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
