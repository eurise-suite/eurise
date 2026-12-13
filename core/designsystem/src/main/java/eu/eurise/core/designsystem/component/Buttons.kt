package eu.eurise.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Pulsanti della suite nel design unico (13 dicembre 2026), con gli stessi nomi e parametri di quelli di Material usati
 * nelle app: basta importare questi. `Button` è la capsula blu sfumata dell'azione principale; `FilledTonalButton` la
 * capsula chiara con il testo in accento; `OutlinedButton` la capsula di vetro, senza contorno. Chi passa colori propri
 * (per esempio il rosso di un'azione che cancella) tiene il pulsante di Material.
 */

@Composable
private fun Capsule(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape,
    surface: Modifier,
    ink: androidx.compose.ui.graphics.Color,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .heightIn(min = 46.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .then(surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(PaddingValues(horizontal = 20.dp, vertical = 8.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalTextStyle provides LocalTextStyle.current.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ink),
        ) { content() }
    }
}

/** Azione principale: capsula blu sfumata. */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (colors != null) {
        androidx.compose.material3.Button(onClick = onClick, modifier = modifier, enabled = enabled, shape = shape, colors = colors, content = content)
        return
    }
    Capsule(onClick, modifier, enabled, shape, Modifier.accentSatin(shape, 4.dp), MaterialTheme.colorScheme.onPrimary, content)
}

/** Azione accanto alla principale: capsula chiara con il testo in accento. */
@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Capsule(onClick, modifier, enabled, CircleShape, Modifier.clip(CircleShape).background(scheme.primaryContainer), scheme.primary, content)
}

/** Azione secondaria: capsula di vetro senza contorno. */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Capsule(onClick, modifier, enabled, CircleShape, Modifier.satin(CircleShape, 3.dp), MaterialTheme.colorScheme.onSurface, content)
}
