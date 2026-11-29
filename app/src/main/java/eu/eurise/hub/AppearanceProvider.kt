package eu.eurise.hub

import eu.eurise.core.suite.SuiteAccess
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import androidx.compose.ui.graphics.toArgb
import eu.eurise.core.designsystem.theme.CalendarTint
import eu.eurise.feature.launcher.settings.Accent
import eu.eurise.feature.launcher.settings.ExtraTint
import eu.eurise.core.suite.AppearanceContract as C

/**
 * L'aspetto della suite per le altre app ([C]): l'accento scelto sulla Scrivania e le tinte tra cui scegliere (le
 * sette della suite senza Grafite e quelle in più della Scrivania). Lo usa Eurise Office per le sue icone. Solo app con
 * la stessa firma: il controllo è qui, `call` non guarda il manifesto.
 */
class AppearanceProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val context = context ?: return null
        if (!SuiteAccess.callerAllowed(context)) {
            throw SecurityException("Eurise: solo le app della suite")
        }
        return when (method) {
            C.METHOD_ACCENT -> accent(context)
            C.METHOD_PALETTE -> palette()
            C.METHOD_SET_ACCENT -> setAccent(context, arg)
            C.METHOD_HAND -> Bundle().apply {
                putBoolean(C.KEY_LEFT, context.getSharedPreferences("eurise_launcher", Context.MODE_PRIVATE).getBoolean("left_handed", false))
            }
            else -> null
        }
    }

    private fun accent(context: Context): Bundle {
        val raw = context.getSharedPreferences("eurise_launcher", Context.MODE_PRIVATE).getString("accent", null)
        val accent = Accent.decode(raw)
        return Bundle().apply {
            putInt(C.KEY_LIGHT, accent.color(false).toArgb())
            putInt(C.KEY_DARK, accent.color(true).toArgb())
            putString(C.KEY_NAME, accent.encode())
            accent.gradient(false)?.let { g -> putIntArray(C.KEY_GRADIENT_LIGHT, g.map { it.toArgb() }.toIntArray()) }
            accent.gradient(true)?.let { g -> putIntArray(C.KEY_GRADIENT_DARK, g.map { it.toArgb() }.toIntArray()) }
        }
    }

    /** Salva l'accento solo se il nome è valido (una tinta della suite, una in più o un colore): nient'altro si scrive. */
    private fun setAccent(context: Context, raw: String?): Bundle? {
        val name = raw?.takeIf { it.length < 40 } ?: return null
        val accent = Accent.decode(name)
        if (accent.encode() != name) return null
        context.getSharedPreferences("eurise_launcher", Context.MODE_PRIVATE).edit().putString("accent", name).apply()
        return accent(context)
    }

    private fun palette(): Bundle {
        val suite = CalendarTint.entries.filter { it != CalendarTint.Grafite }.map { Accent.Suite(it) to it.name }
        val extra = ExtraTint.entries.map { Accent.Extra(it) to it.name }
        val all = suite + extra
        return Bundle().apply {
            putStringArray(C.KEY_NAMES, all.map { it.first.encode() }.toTypedArray())
            putStringArray(C.KEY_LABELS, all.map { label(it.second) }.toTypedArray())
            putIntArray(C.KEY_LIGHTS, all.map { it.first.color(false).toArgb() }.toIntArray())
            putIntArray(C.KEY_DARKS, all.map { it.first.color(true).toArgb() }.toIntArray())
            // Tre colori per tinta, uno dopo l'altro (0, 0, 0 = colore pieno, senza sfumatura).
            fun sfumature(dark: Boolean) = all.flatMap { (a, _) -> a.gradient(dark)?.take(3)?.map { it.toArgb() } ?: listOf(0, 0, 0) }.toIntArray()
            putIntArray(C.KEY_GRADIENT_LIGHT, sfumature(false))
            putIntArray(C.KEY_GRADIENT_DARK, sfumature(true))
        }
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0

    private companion object {

        /** «BluNotte» → «Blu notte», «AzzurroCostiera» → «Azzurro costiera». */
        fun label(name: String): String =
            name.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ").lowercase().replaceFirstChar { it.uppercase() }
    }
}
