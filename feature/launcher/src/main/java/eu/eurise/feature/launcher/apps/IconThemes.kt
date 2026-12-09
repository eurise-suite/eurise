package eu.eurise.feature.launcher.apps

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Drawable
import eu.eurise.core.designsystem.icon.IconPacks

/** Un tema di icone installato sul telefono (pacchetto di icone per launcher). */
data class IconTheme(val packageName: String, val label: String)

/**
 * Temi delle icone: i tondi della suite, le icone originali di sistema oppure un pacchetto di icone installato.
 * I pacchetti seguono il formato comune ai launcher (ADW, Nova, Lawnchair…): un `appfilter.xml` che lega ogni
 * attività al nome di un disegno del pacchetto (lettura in `IconPacks`, comune con la Postazione). Le app che il tema non
 * copre tengono l'icona originale.
 */
object IconThemes {
    const val EURISE = "eurise"
    /** Stessi simboli della suite su un tondo chiaro nella tinta dell'app: per chi non vuole le icone scure. */
    const val EURISE_COLOR = "eurise_color"

    /** Serie nuove (tela, pagina Icone, 16 novembre 2026), in prova accanto alle vecchie: bolle chiare, bolle scure, colorate. */
    const val GLASS_LIGHT = "eurise_glass_light"
    const val GLASS_DARK = "eurise_glass_dark"
    const val VIVID = "eurise_vivid"

    /**
     * «Come le bolle» (tavola IcoColoreBolle, approvata il 17 novembre 2026; tema di base): la bolla dell'icona prende il
     * colore delle bolle della Scrivania (il colore scelto in Aspetto), un po' più piena; il simbolo chiaro o scuro per
     * leggersi sempre. Le bolle della Scrivania prendono un velo della stessa tinta.
     */
    const val BUBBLES = "eurise_bubbles"

    /**
     * «Sfondo delle bolle» (chiesto dal proprietario il 17 novembre 2026): la bolla dell'icona è il vetro delle bolle
     * della Scrivania (e ne segue i cambi di colore, se si vuole); il disegno nei colori cangianti delle nostre icone, e
     * per le altre app nel colore dominante della loro icona originale (WhatsApp verde, Telegram azzurro) con una sfumatura.
     */
    const val BUBBLE_GLASS = "eurise_bubble_glass"

    /** Vero per le tre serie nuove. */
    fun isNewSeries(theme: String) = theme == GLASS_LIGHT || theme == GLASS_DARK || theme == VIVID || theme == BUBBLE_GLASS

    /** Vero per i temi disegnati dalla suite (simboli nella forma): Eurise, a colori, iOS, Android, /e/OS. */
    fun isSuite(theme: String) = theme == BUBBLES || theme == EURISE || theme == EURISE_COLOR || isNewSeries(theme) || IconStyles.isStyle(theme)
    const val SYSTEM = "system"

    /** I pacchetti di icone installati, per nome (lettura comune in `core/designsystem`, `IconPacks`). */
    fun installed(context: Context): List<IconTheme> =
        IconPacks.installed(context).map { IconTheme(it.packageName, it.label) }

    /** Il disegno del tema [packageName] per [component]; nullo se il tema non lo copre. */
    fun drawable(context: Context, packageName: String, component: ComponentName): Drawable? =
        IconPacks.drawable(context, packageName, component)

    /** Vero se il pacchetto del tema è ancora installato. */
    fun exists(context: Context, theme: String): Boolean = theme == BUBBLES || theme == EURISE || theme == EURISE_COLOR || theme == SYSTEM || isNewSeries(theme) || IconStyles.isStyle(theme) ||
        runCatching { context.packageManager.getApplicationInfo(theme, 0); true }.getOrDefault(false)
}
