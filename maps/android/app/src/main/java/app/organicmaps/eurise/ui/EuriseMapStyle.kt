package app.organicmaps.eurise.ui

import app.organicmaps.eurise.EuriseSuite
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Colori Perla e Notte delle schermate di Mappe in Compose, e gli impegni con un luogo dall'app Eurise. */
internal class Colors(
    val bg: Color, val card: Color, val ink: Color, val muted: Color, val line: Color,
    val accent: Color, val onAccent: Color, val chip: Color, val ok: Color,
)

// Design unico (13 dicembre 2026): gli stessi valori di core/designsystem (Perla e Notte, accento blu della suite).
internal val Perla = Colors(
    Color(0xFFF4F4F1), Color.White, Color(0xFF1E1D1B), Color(0xFF56564F), Color(0x121E1D1B),
    Color(0xFF2E5AA6), Color.White, Color(0xFFE9E9E3), Color(0xFF4F6B5A),
)
internal val Notte = Colors(
    Color(0xFF14171C), Color(0xFF1C2027), Color(0xFFECE9E3), Color(0xFFA4A9B2), Color(0x1FFFFFFF),
    Color(0xFFA6C3F7), Color(0xFF14203A), Color(0xFF262B33), Color(0xFF93BBA0),
)

/**
 * Vetro satinato delle schede di Mappe, come `satin` di core/designsystem (qui non c'è il modulo della suite): sfumatura
 * chiara quasi piena e ombra morbida senza contorno. Quasi piena perché sotto spesso c'è la mappa.
 */
internal fun Modifier.mapSatin(shape: Shape, c: Colors, elevation: Dp = 5.dp): Modifier {
    val night = c === Notte
    val tint = if (night) Color(0x66000000) else Color(0x2E1E1D1B)
    return this
        .shadow(elevation, shape, clip = false, ambientColor = tint, spotColor = tint)
        .clip(shape)
        .background(Brush.verticalGradient(if (night) listOf(Color(0xF5262B33), Color(0xF020252C)) else listOf(Color(0xF7FFFFFF), Color(0xF0FCFCFA))))
}

/** Superficie d'accento (azione principale): sfumatura in diagonale del blu della suite. */
internal fun Modifier.mapAccent(shape: Shape, c: Colors): Modifier {
    val night = c === Notte
    return this
        .shadow(6.dp, shape, clip = false, ambientColor = c.accent.copy(alpha = 0.4f), spotColor = c.accent.copy(alpha = 0.4f))
        .clip(shape)
        // Accento della suite (19 dicembre 2026): di giorno la «Decisa», di notte la «Media».
        .background(Brush.linearGradient(if (night) listOf(Color(0xFFC3D7FA), Color(0xFFA6C3F7), Color(0xFF7FA5E8)) else listOf(Color(0xFF4A7DD1), Color(0xFF2E5AA6), Color(0xFF1A3A70))))
}

internal class Destination(val title: String, val place: String, val start: Long)
internal class Destinations(val hub: Boolean, val calendar: Boolean, val items: List<Destination>)

internal val HUBS: Array<String> = EuriseSuite.HUBS

/** Gli impegni con un luogo dall'app Eurise (DestinationsContract in core/suite), fuori dal thread principale. */
internal suspend fun loadDestinations(context: Context): Destinations = withContext(Dispatchers.IO) {
    var b: Bundle? = null
    for (h in HUBS) {
        b = runCatching { EuriseSuite.call(context, Uri.parse("content://$h.destinations"), "list", null, null) }.getOrNull()
        if (b != null) break
    }
    val bundle = b ?: return@withContext Destinations(hub = false, calendar = false, items = emptyList())
    val titles = bundle.getStringArray("title").orEmpty()
    val places = bundle.getStringArray("place").orEmpty()
    val starts = bundle.getLongArray("start") ?: LongArray(0)
    val n = minOf(titles.size, places.size, starts.size)
    Destinations(true, bundle.getBoolean("calendar"), List(n) { Destination(titles[it], places[it], starts[it]) })
}

