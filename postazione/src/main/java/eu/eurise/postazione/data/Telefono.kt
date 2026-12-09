package eu.eurise.postazione.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.os.Process
import android.util.Log
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import eu.eurise.core.designsystem.icon.AppSymbols
import eu.eurise.core.designsystem.icon.IconPacks
import eu.eurise.core.designsystem.icon.SuiteDrawings
import eu.eurise.core.designsystem.icon.SuiteKeys
import java.text.Collator
import java.util.Locale

/**
 * Un'app che si può aprire: [chiave] è `pacchetto/attività`, come la salvano i gruppi; per una webapp installata da un
 * browser è `pin:pacchetto/id` ([Webapp]).
 */
data class App(val chiave: String, val nome: String) {
    val pacchetto get() = chiave.substringBefore('/')
    val attivita get() = chiave.substringAfter('/')
    val iniziale: Char get() = nome.firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() } ?: '#'
}

/**
 * L'icona di un'app come la mostra la Postazione (tavola «Le icone a bolle», 26 novembre 2026): fuori chiaro di giorno e
 * scuro di notte. Le nostre hanno il disegno della suite; le altre restano **come sono** (fondo, disegno e colori
 * originali, scelta del proprietario del 27 novembre) e prendono solo la forma tonda, il filo e l'ombra delle bolle.
 */
sealed interface Icona {
    class Nostra(val disegno: SuiteDrawings.Drawing) : Icona
    /** L'icona originale dell'app: a tutto tondo ([pieno]) con [fondo] sotto, oppure un disegno da mettere al centro. */
    class Originale(val immagine: ImageBitmap, val fondo: Color?, val pieno: Boolean) : Icona
    /** Temi «Originali» e pacchetti di icone (9 dicembre 2026): l'icona così com'è, senza la bolla. */
    class Libera(val immagine: ImageBitmap) : Icona
}

/** Le app del telefono e le loro icone, solo con le API di Android (nessuna lettura di dati delle app). */
class Telefono(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val icone = LruCache<String, Icona>(160)

    private val lanciatore: LauncherApps? = context.getSystemService(LauncherApps::class.java)

    /**
     * Solo le versioni di prova scrivono nel log quante webapp leggono (per la prova delle porte). La variante si legge
     * dal nome del pacchetto: gli APK di prova non sono «debuggable» e BuildConfig.DEBUG è falso anche lì.
     */
    private val prova = context.packageName.endsWith(".debug")

    /** Le app del telefono e le webapp installate, in ordine alfabetico: è l'elenco A–Z. */
    fun app(): List<App> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val collator = Collator.getInstance(Locale.ITALIAN).apply { strength = Collator.PRIMARY }
        return (pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map { App("${it.activityInfo.packageName}/${it.activityInfo.name}", it.loadLabel(pm).toString()) } + webapp())
            .distinctBy { it.chiave }
            .sortedWith { a, b -> collator.compare(a.nome, b.nome) }
    }

    /**
     * Le webapp installate da un browser (Eurise Browser «In home», Firefox «Installa», «Aggiungi a schermata Home»):
     * Android le dà come scorciatoie fissate, leggibili solo dalla schermata Home predefinita.
     */
    private fun webapp(): List<App> = fissate(null).map { App(Webapp.chiave(it.`package`, it.id), nomeWebapp(it)) }
        .also { if (prova) Log.i("EURISE-POSTAZIONE", "webapp=${it.size} da=${it.map { a -> a.pacchetto }.distinct()}") }

    private fun fissate(chiave: String?): List<ShortcutInfo> {
        val la = lanciatore ?: return emptyList()
        val ospite = runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)
        if (!ospite) {
            if (prova) Log.i("EURISE-POSTAZIONE", "webapp: non sono la schermata Home predefinita")
            return emptyList()
        }
        val q = LauncherApps.ShortcutQuery().setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        if (chiave != null) {
            val (pkg, id) = Webapp.parti(chiave) ?: return emptyList()
            q.setPackage(pkg).setShortcutIds(listOf(id))
        }
        return runCatching { la.getShortcuts(q, Process.myUserHandle()) }.getOrNull().orEmpty().filter { it.isEnabled }
    }

    /** Toglie la webapp dalla Postazione: resta nel browser che l'ha creata, con i dati del sito. */
    fun togliWebapp(chiave: String): Boolean {
        val la = lanciatore ?: return false
        val (pkg, id) = Webapp.parti(chiave) ?: return false
        val q = LauncherApps.ShortcutQuery().setPackage(pkg).setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        val resto = runCatching { la.getShortcuts(q, Process.myUserHandle()) }.getOrNull().orEmpty().map { it.id } - id
        return runCatching { la.pinShortcuts(pkg, resto, Process.myUserHandle()) }.isSuccess
    }

    /** Il pacchetto che il telefono usa per ogni compito, per i gruppi quando l'app della suite manca. */
    fun ruoli(): Map<String, String> {
        val intenti = mapOf(
            "dialer" to Intent(Intent.ACTION_DIAL),
            "sms" to Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            "email" to Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")),
            "browser" to Intent(Intent.ACTION_VIEW, Uri.parse("https://")),
            "maps" to Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")),
            "camera" to Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            "music" to Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC),
        )
        return intenti.mapNotNull { (ruolo, intent) ->
            val pkg = runCatching { pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }.getOrNull()
            // «android» è la finestra di scelta: nessuna app predefinita per quel compito.
            pkg?.takeIf { it != "android" }?.let { ruolo to it }
        }.toMap()
    }

    /**
     * Da chiamare fuori dal thread principale: l'icona di [chiave] nel tema [tema] ([TemaIcone]). Nei temi a bolle legge
     * l'icona che Android già mostra e ne ricava simbolo e colore; negli altri la dà così com'è.
     */
    fun icona(chiave: String, px: Int, tema: String = TemaIcone.BOLLE): Icona? {
        if (!TemaIcone.aBolle(tema)) return libera(chiave, px, tema)
        icone.get("$chiave@$px")?.let { return it }
        if (Webapp.eWebapp(chiave)) {
            val info = fissate(chiave).firstOrNull() ?: return null
            val d = runCatching { lanciatore?.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi) }.getOrNull() ?: return null
            val o = runCatching { AppSymbols.original(d, px) }.getOrNull() ?: return null
            return Icona.Originale(o.bitmap, o.fill, o.fullBleed).also { icone.put("$chiave@$px", it) }
        }
        val cn = ComponentName.unflattenFromString(chiave) ?: return null
        val letta = SuiteKeys.drawing(cn.packageName, cn.className)?.let { Icona.Nostra(it) } ?: runCatching {
            // Le app non nostre restano come sono (fondo, disegno, colori): prendono solo la forma della bolla.
            val o = AppSymbols.original(pm.getActivityIcon(cn), px)
            Icona.Originale(o.bitmap, o.fill, o.fullBleed)
        }.getOrNull() ?: return null
        icone.put("$chiave@$px", letta)
        return letta
    }

    /**
     * L'icona senza bolla: quella del pacchetto di icone se il tema è un pacchetto e copre l'app, altrimenti quella che
     * Android mostra (per le webapp, quella data dal browser). Un pacchetto rotto o tolto non fa cadere nulla: si torna
     * all'originale.
     */
    private fun libera(chiave: String, px: Int, tema: String): Icona? {
        val k = "$chiave@$px@$tema"
        icone.get(k)?.let { return it }
        val d = if (Webapp.eWebapp(chiave)) {
            val info = fissate(chiave).firstOrNull() ?: return null
            runCatching { lanciatore?.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi) }.getOrNull()
        } else {
            val cn = ComponentName.unflattenFromString(chiave) ?: return null
            TemaIcone.pacchettoDi(tema)?.let { IconPacks.drawable(context, it, cn) }
                ?: runCatching { pm.getActivityIcon(cn) }.getOrNull()
        } ?: return null
        val b = try {
            d.toBitmap(px, px).asImageBitmap()
        } catch (e: Exception) {
            return null
        } catch (e: OutOfMemoryError) {
            return null
        }
        return Icona.Libera(b).also { icone.put(k, it) }
    }

    /** I pacchetti di icone installati (per la scelta del tema). */
    fun pacchettiDiIcone() = IconPacks.installed(context)

    /** Vero se il pacchetto di icone c'è ancora. */
    fun pacchettoPresente(nome: String) = IconPacks.exists(context, nome)

    fun apri(chiave: String): Boolean {
        if (Webapp.eWebapp(chiave)) {
            val (pkg, id) = Webapp.parti(chiave) ?: return false
            return runCatching { lanciatore?.startShortcut(pkg, id, null, null, Process.myUserHandle()) ?: error("") }.isSuccess
        }
        val cn = ComponentName.unflattenFromString(chiave) ?: return false
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(cn)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun avvia(intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    /** Un sito messo in un gruppo: nel Browser di Eurise se c'è, altrimenti nel browser del telefono. */
    fun apriSito(indirizzo: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(indirizzo)).addCategory(Intent.CATEGORY_BROWSABLE)
        val eurise = listOf("eu.eurise.browser", "eu.eurise.browser.debug").firstOrNull { pm.getLaunchIntentForPackage(it) != null }
        if (eurise != null && avvia(Intent(intent).setPackage(eurise))) return true
        return avvia(intent)
    }

    /** Il Browser Eurise installato (della variante giusta), se c'è. */
    fun browserEurise(): String? = listOf("eu.eurise.browser", "eu.eurise.browser.debug").firstOrNull { pm.getLaunchIntentForPackage(it) != null }

    /**
     * Un sito come webapp (8 dicembre 2026): nella finestra sua del Browser Eurise, senza barra degli indirizzi, con il suo
     * posto tra le app recenti. Senza il Browser Eurise, il sito nel browser del telefono.
     */
    fun apriWebapp(indirizzo: String, nome: String): Boolean {
        val b = browserEurise() ?: return apriSito(indirizzo)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(indirizzo)).setClassName(b, "eu.eurise.browser.WebAppActivity")
            .putExtra("name", nome).addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT)
        return avvia(intent) || apriSito(indirizzo)
    }

    fun avviaPacchetto(pkg: String): Intent? = pm.getLaunchIntentForPackage(pkg)

    /** Prima l'app della suite (attività esatta), se c'è; altrimenti [riserva]. */
    fun apriSuiteO(hub: String, attivita: String, riserva: Intent?): Boolean {
        val chiave = "$hub/$attivita"
        val c = ComponentName.unflattenFromString(chiave)
        val c2 = c?.let { runCatching { pm.getActivityInfo(it, 0) }.getOrNull() }
        if (c2 != null && apri(chiave)) return true
        return riserva != null && avvia(riserva)
    }
}

/** Il nome di una webapp: quello lungo se è corto abbastanza, se no quello breve. */
fun nomeWebapp(info: ShortcutInfo): String =
    (info.longLabel?.takeIf { it.length <= 30 } ?: info.shortLabel ?: info.id).toString()
