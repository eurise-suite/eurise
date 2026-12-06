package eu.eurise.hub.alfred

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import eu.eurise.core.suite.SuiteAccess

/**
 * Chi ha aperto Alfred (decisione del proprietario, 6 dicembre 2026). Alfred risponde ad ACTION_ASSIST, che qualunque app
 * può lanciare, e parte già in ascolto: un'app in primo piano che riproduce «manda a Marco…» e poi «sì» lo farebbe agire.
 * Se non l'hai aperto tu, le azioni si confermano solo con un tocco e i tuoi dati non si leggono ad alta voce.
 *
 * «L'hai aperto tu» vuol dire: tasto home tenuto premuto o gesto dell'assistente (Android, SystemUI, schermata Home),
 * riquadro nella tendina e parti dell'app Eurise (segno [eu.eurise.core.data.alfred.AlfredTrust]), dock della
 * Postazione e altre app della suite (permesso di firma). Il pacchetto di chi lancia lo dà Android ([Activity.getReferrer]
 * senza gli extra EXTRA_REFERRER, che chi lancia può scrivere a piacere); da Android 11 il sistema lo controlla contro
 * l'uid di chi chiama. Prima di Android 11 vale solo il segno dell'app Eurise.
 */
internal object AlfredOrigin {
    /** Il pacchetto che ha lanciato l'attività con l'intent corrente, come lo registra Android. */
    fun launcher(activity: Activity): String? {
        activity.intent?.removeExtra(Intent.EXTRA_REFERRER)
        activity.intent?.removeExtra(Intent.EXTRA_REFERRER_NAME)
        val r = activity.referrer ?: return null
        return r.takeIf { it.scheme == "android-app" }?.host?.takeIf { it.isNotBlank() }
    }

    /** Vero se [pkg] apre Alfred per conto di chi usa il telefono. */
    fun byUser(activity: Activity, pkg: String?): Boolean {
        if (pkg.isNullOrBlank() || Build.VERSION.SDK_INT < 30) return false
        if (SuiteAccess.isSuitePackage(activity, pkg)) return true
        val pm = activity.packageManager
        val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return false
        if (info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) return true
        // La schermata Home scelta da chi usa il telefono (il gesto dell'assistente può partire da lì).
        val home = runCatching {
            pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
        }.getOrNull()
        return home == pkg
    }

    /** Il nome dell'app che ha aperto Alfred, da mostrare. */
    fun label(activity: Activity, pkg: String?): String = pkg?.let {
        runCatching { activity.packageManager.getApplicationLabel(activity.packageManager.getApplicationInfo(it, 0)).toString() }.getOrNull() ?: it
    } ?: "?"
}
