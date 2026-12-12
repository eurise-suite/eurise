package eu.eurise.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.designsystem.theme.EuriseThemeExtras

/*
 * Design unico della suite (tela «Eurise · un solo design», proposta F2, 12 dicembre 2026): superfici opache satinate
 * senza bordi, staccate dal fondo solo da un'ombra morbida tutt'intorno; anche colore su colore.
 */

/**
 * Ombra morbida solo all'esterno della forma: una superficie semitrasparente non deve mostrare la propria ombra da
 * dentro (l'ombra di Compose sta sotto tutta la forma e sporcherebbe il vetro). Sotto Android 9 non si disegna.
 */
private fun Modifier.outerShadow(shape: Shape, color: Color, blur: Dp, dy: Dp): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val androidPath = path.asAndroidPath()
    val shadowArgb = color.toArgb()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.TRANSPARENT
        setShadowLayer(blur.toPx(), 0f, dy.toPx(), shadowArgb)
    }
    onDrawBehind {
        if (Build.VERSION.SDK_INT >= 28) clipPath(path, ClipOp.Difference) {
            drawIntoCanvas { it.nativeCanvas.drawPath(androidPath, paint) }
        }
    }
}

/**
 * Scheda, tasto, chip o barra satinati: come un vetro opaco. Lascia intravedere le variazioni di colore di ciò che ha
 * sotto (fondo sfumato, cielo della Postazione, sfondo), con una sfumatura verticale leggera e un'ombra morbida
 * intorno; nessun contorno. (Proprietario, 12 dicembre 2026.) Dove serve anche la sfocatura di ciò che scorre dietro
 * (barre flottanti) si usa [glass], che la fa con Haze.
 */
@Composable
fun Modifier.satin(shape: Shape, elevation: Dp = 6.dp): Modifier {
    val c = EuriseThemeExtras.colors
    return this
        .outerShadow(shape, c.satinShadow, elevation * 2.2f, elevation * 0.7f)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(c.satinTop, c.satinBottom)))
}

/** Superficie d'accento (azione principale, voce scelta): sfumatura in diagonale e ombra del suo colore, nessun contorno. */
@Composable
fun Modifier.accentSatin(shape: Shape, elevation: Dp = 6.dp): Modifier {
    val c = EuriseThemeExtras.colors
    return this
        .outerShadow(shape, c.accentShadow, elevation * 2.2f, elevation * 0.8f)
        .clip(shape)
        .background(Brush.linearGradient(listOf(c.accentTop, c.accentBottom), start = Offset.Zero, end = Offset.Infinite))
}

/** Fondo di una schermata: Perla (o Notte) con una sfumatura solo di chiaro-scuro, senza virare né sul caldo né sul freddo. */
@Composable
fun Modifier.ground(): Modifier {
    val c = EuriseThemeExtras.colors
    return background(Brush.verticalGradient(listOf(c.groundTop, c.groundBottom)))
}

/**
 * Cerchio da spuntare: piatto, solo il contorno; spuntato, contorno e spunta prendono [tint] (l'accento di base).
 * Occupa 44 dp toccabili se [onCheckedChange] non è nullo, altrimenti solo il cerchio (la riga intera è il tasto).
 */
@Composable
fun EuriseCheck(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    label: String? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    ring: Color = EuriseThemeExtras.colors.checkRing,
    size: Dp = 22.dp,
) {
    val circle: @Composable () -> Unit = {
        Box(Modifier.size(size).border(1.6.dp, if (checked) tint else ring, CircleShape), contentAlignment = Alignment.Center) {
            if (checked) Icon(EuriseIcons.check(2.8f), null, tint = tint, modifier = Modifier.size(size * 0.6f))
        }
    }
    if (onCheckedChange == null) Box(modifier) { circle() } else Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .semantics { if (label != null) contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { circle() }
}

/**
 * Menu che si apre (al posto di `DropdownMenu` di Material): lo stesso vetro opaco delle superfici satinate
 * (proprietario, 12 dicembre 2026). Da Android 12, dove il telefono lo permette, ciò che sta dietro si sfoca mentre il
 * menu è aperto e il menu è semitrasparente; altrimenti resta quasi pieno, perché senza sfocatura il testo sotto
 * disturberebbe la lettura.
 */
@Composable
fun EuriseMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val c = EuriseThemeExtras.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val blur = remember(context) {
        Build.VERSION.SDK_INT >= 31 && runCatching {
            (context.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager).isCrossWindowBlurEnabled
        }.getOrDefault(false)
    }
    val base = if (c.isDark) Color(0xFF242930) else Color(0xFFFDFDFB)
    androidx.compose.material3.DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        containerColor = base.copy(alpha = if (blur) 0.74f else 0.96f),
        tonalElevation = 0.dp,
        // Con il vetro semitrasparente l'ombra di Material si vedrebbe da dentro: la sfocatura dietro basta a staccarlo.
        shadowElevation = if (blur) 0.dp else 6.dp,
    ) {
        if (blur) {
            val view = androidx.compose.ui.platform.LocalView.current
            androidx.compose.runtime.DisposableEffect(view) {
                runCatching {
                    val root = view.rootView
                    val lp = root.layoutParams as? android.view.WindowManager.LayoutParams
                    if (lp != null && Build.VERSION.SDK_INT >= 31) {
                        lp.flags = lp.flags or android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                        lp.blurBehindRadius = 26
                        (context.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager).updateViewLayout(root, lp)
                    }
                }
                onDispose { }
            }
        }
        content()
    }
}
