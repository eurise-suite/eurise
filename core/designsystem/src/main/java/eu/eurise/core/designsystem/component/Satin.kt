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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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

/** Scheda, tasto, chip o barra satinati: sfumatura verticale leggera, ombra morbida, nessun contorno. */
@Composable
fun Modifier.satin(shape: Shape, elevation: Dp = 6.dp): Modifier {
    val c = EuriseThemeExtras.colors
    return this
        .shadow(elevation, shape, clip = false, ambientColor = c.satinShadow, spotColor = c.satinShadow)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(c.satinTop, c.satinBottom)))
}

/** Superficie d'accento (azione principale, voce scelta): sfumatura in diagonale e ombra del suo colore, nessun contorno. */
@Composable
fun Modifier.accentSatin(shape: Shape, elevation: Dp = 6.dp): Modifier {
    val c = EuriseThemeExtras.colors
    return this
        .shadow(elevation, shape, clip = false, ambientColor = c.accentShadow, spotColor = c.accentShadow)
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
