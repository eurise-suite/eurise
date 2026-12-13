package app.organicmaps.eurise.ui

import android.app.Activity
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.organicmaps.R
import app.organicmaps.eurise.EuriseReportActivity
import app.organicmaps.maplayer.MapButtonsController.MapButtonClickListener
import app.organicmaps.maplayer.MapButtonsController.MapButtons
import app.organicmaps.sdk.Framework
import app.organicmaps.util.ThemeUtils

/**
 * La schermata della mappa di Eurise Mappe, passo a) del piano (tavole della suite): in basso la barra satinata con
 * Segnala, Livelli, Posizione, Salvati e Menu; a destra, in colonna, i cerchi satinati di zoom (+ e −, se accesi nelle
 * impostazioni) e la lente per cercare dove andare (correzione del proprietario, 13 novembre). Prende il posto
 * dei pulsanti di CoMaps in basso; i comandi passano da [MapButtonClickListener] (MwmActivity), come prima: il motore
 * non cambia. Compose vive solo in questo [ComposeView].
 */
object EuriseMapBar {

    @JvmStatic
    fun attach(view: View?, listener: MapButtonClickListener) {
        val compose = view as? ComposeView ?: return
        compose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        compose.setContent {
            Bar(
                night = ThemeUtils.isNightTheme(),
                onSearch = { listener.onMapButtonClick(MapButtons.search) },
                zoom = runCatching { app.organicmaps.sdk.util.Config.showZoomButtons() }.getOrDefault(true),
                onZoomIn = { listener.onMapButtonClick(MapButtons.zoomIn) },
                onZoomOut = { listener.onMapButtonClick(MapButtons.zoomOut) },
                onLayers = { listener.onMapButtonClick(MapButtons.toggleMapLayer) },
                onPosition = { listener.onMapButtonClick(MapButtons.myPosition) },
                onSaved = { listener.onMapButtonClick(MapButtons.bookmarks) },
                onMenu = { listener.onMapButtonClick(MapButtons.menu) },
                onReport = { report(compose) },
            )
        }
    }

    /** «Segnala qui»: il punto al centro della mappa (dove si sta guardando). */
    private fun report(view: View) {
        val activity = view.context as? Activity ?: return
        val center = runCatching { Framework.nativeGetScreenRectCenter() }.getOrNull() ?: return
        if (center.size < 2) return
        EuriseReportActivity.open(activity, center[0], center[1], null)
    }
}

private class Palette(val glass: Color, val edge: Color, val ink: Color, val muted: Color, val accent: Color, val onAccent: Color)

// Design unico: vetro senza contorno, inchiostro della suite, accento blu.
private val BarPerla = Palette(Color(0xEBFFFFFF), Color(0x00000000), Color(0xFF1E1D1B), Color(0xFF56564F), Color(0xFF2E5AA6), Color.White)
private val BarNotte = Palette(Color(0xEB1C2027), Color(0x00000000), Color(0xFFECE9E3), Color(0xFFA4A9B2), Color(0xFFA6C3F7), Color(0xFF14203A))

@Composable
private fun Bar(
    night: Boolean,
    onSearch: () -> Unit,
    zoom: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onLayers: () -> Unit,
    onPosition: () -> Unit,
    onSaved: () -> Unit,
    onMenu: () -> Unit,
    onReport: () -> Unit,
) {
    val p = if (night) BarNotte else BarPerla
    if (androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
        Landscape(p, night, onSearch, zoom, onZoomIn, onZoomOut, onLayers, onPosition, onSaved, onMenu, onReport)
        return
    }
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // «Dove sei» (tavola MapEsplora) sopra la barra, nello spazio libero accanto a zoom e lente.
        Column(Modifier.weight(1f).widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DoveSei(night)
        Row(
            Modifier.fillMaxWidth().height(64.dp)
                .shadow(14.dp, RoundedCornerShape(32.dp), clip = false)
                .clip(RoundedCornerShape(32.dp)).background(p.glass).border(1.dp, p.edge, RoundedCornerShape(32.dp))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Item(Icons.report, R.string.eurise_bar_report_short, p, active = false, onReport)
            Item(Icons.layers, R.string.eurise_bar_layers, p, active = false, onLayers)
            Item(Icons.position, R.string.eurise_bar_position, p, active = false, onPosition)
            Item(Icons.star, R.string.eurise_bar_saved, p, active = false, onSaved)
            Item(Icons.menu, R.string.eurise_bar_menu, p, active = false, onMenu)
        }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (zoom) {
                Round(Icons.plus, androidx.compose.ui.res.stringResource(R.string.eurise_bar_zoom_in), p, p.ink, onZoomIn)
                Round(Icons.minus, androidx.compose.ui.res.stringResource(R.string.eurise_bar_zoom_out), p, p.ink, onZoomOut)
            }
            Round(Icons.search, androidx.compose.ui.res.stringResource(R.string.eurise_bar_search), p, p.accent, onSearch)
        }
    }
}

/**
 * Il telefono in orizzontale (tavola MapOrizzontale, approvata): la barra in colonna a sinistra, vicino al pollice, con
 * Cerca in cima e il «+» di Segnala sotto; a destra «Dove sei» e lo zoom, così la strada davanti resta libera.
 */
@Composable
private fun Landscape(
    p: Palette, night: Boolean, onSearch: () -> Unit, zoom: Boolean, onZoomIn: () -> Unit, onZoomOut: () -> Unit,
    onLayers: () -> Unit, onPosition: () -> Unit, onSaved: () -> Unit, onMenu: () -> Unit, onReport: () -> Unit,
) {
    // Alta quanto serve (circa 310 dp), appoggiata in basso: entra anche nei telefoni bassi senza chiedere l'altezza al genitore.
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                Modifier.width(68.dp)
                    .shadow(14.dp, RoundedCornerShape(32.dp), clip = false)
                    .clip(RoundedCornerShape(32.dp)).background(p.glass).border(1.dp, p.edge, RoundedCornerShape(32.dp))
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Item(Icons.search, R.string.eurise_bar_search, p, active = true, onSearch, compact = true)
                Item(Icons.layers, R.string.eurise_bar_layers, p, active = false, onLayers, compact = true)
                Item(Icons.position, R.string.eurise_bar_position, p, active = false, onPosition, compact = true)
                Item(Icons.star, R.string.eurise_bar_saved, p, active = false, onSaved, compact = true)
                Item(Icons.menu, R.string.eurise_bar_menu, p, active = false, onMenu, compact = true)
            }
            Round(Icons.report, androidx.compose.ui.res.stringResource(R.string.eurise_bar_report_short), p, p.ink, onReport, size = 56)
        }
        Box(Modifier.weight(1f))
        Column(Modifier.width(320.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DoveSei(night)
            if (zoom) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Round(Icons.minus, androidx.compose.ui.res.stringResource(R.string.eurise_bar_zoom_out), p, p.ink, onZoomOut, size = 56)
                Round(Icons.plus, androidx.compose.ui.res.stringResource(R.string.eurise_bar_zoom_in), p, p.ink, onZoomIn, size = 56)
            }
        }
    }
}

/** Un cerchio satinato da 64 dp, come la lente: lo zoom e la ricerca hanno la stessa forma. */
@Composable
private fun Round(icon: ImageVector, label: String, p: Palette, tint: Color, onClick: () -> Unit, size: Int = 64) {
    Box(
        Modifier.size(size.dp).shadow(14.dp, CircleShape, clip = false).clip(CircleShape).background(p.glass)
            .border(1.dp, p.edge, CircleShape).clickable(onClick = onClick)
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { Glyph(icon, tint, 26) }
}

/**
 * Una voce della barra: simbolo ed etichetta; la voce principale (Cerca) ha tratto più marcato ed etichetta in
 * grassetto, senza alone, come nelle altre app della suite.
 */
@Composable
private fun Item(icon: ImageVector, label: Int, p: Palette, active: Boolean, onClick: () -> Unit, compact: Boolean = false) {
    val text = androidx.compose.ui.res.stringResource(label)
    Column(
        Modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick).padding(horizontal = if (compact) 4.dp else 10.dp, vertical = if (compact) 4.dp else 6.dp)
            .semantics(mergeDescendants = true) { role = Role.Button },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Glyph(icon, if (active) p.accent else p.ink, 22)
        BasicText(
            text,
            style = TextStyle(
                color = if (active) p.accent else p.muted, fontSize = 11.sp,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
            ),
        )
    }
}

@Composable
private fun Glyph(icon: ImageVector, tint: Color, size: Int) {
    Image(rememberVectorPainter(icon), null, Modifier.size(size.dp), colorFilter = ColorFilter.tint(tint))
}

/** Simboli a tratto della suite (gli stessi disegni di EuriseIcons), qui senza dipendere dal modulo della suite. */
private object Icons {
    private fun icon(name: String, stroke: Float, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { d ->
                addPath(
                    pathData = addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = stroke,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val search = icon("search", 2.4f, "M11 4.5a6.5 6.5 0 1 1 0 13 6.5 6.5 0 0 1 0-13z", "M16 16l4.5 4.5")
    val layers = icon("layers", 2.1f, "M12 3l9 5-9 5-9-5z", "M3 13l9 5 9-5")
    val position = icon("position", 2.1f, "M12 5a7 7 0 1 1 0 14 7 7 0 0 1 0-14z", "M12 2v3M12 19v3M2 12h3M19 12h3", "M12 10a2 2 0 1 1 0 4 2 2 0 0 1 0-4z")
    val star = icon("star", 2.1f, "M12 3.8l2.5 5.1 5.6.8-4 3.9.9 5.6-5-2.6-5 2.6.9-5.6-4-3.9 5.6-.8z")
    val menu = icon("menu", 2.3f, "M5 7h14M5 12h14M5 17h14")
    val plus = icon("plus", 2.4f, "M12 5v14M5 12h14")
    val minus = icon("minus", 2.4f, "M5 12h14")
    val report = icon("report", 2.1f, "M5 21V4", "M5 4h11l-2 4 2 4H5")
}
