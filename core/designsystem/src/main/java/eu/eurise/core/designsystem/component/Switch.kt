package eu.eurise.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import eu.eurise.core.designsystem.theme.EuriseThemeExtras
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * L'interruttore della suite (tavola F2 · Impostazioni), con lo stesso nome e gli stessi parametri principali di quello
 * di Material: basta cambiare l'import. Acceso è il blu satinato della suite, spento è un incavo chiaro; la levetta è
 * una perla bianca con la sua ombra. Con [onCheckedChange] nullo si tocca la riga intorno (come in [SwitchRow]).
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(15.dp)
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, label = "levetta")
    val track = if (checked) {
        Modifier.shadow(6.dp, shape, ambientColor = MaterialTheme.colorScheme.primary, spotColor = MaterialTheme.colorScheme.primary)
            .clip(shape).background(EuriseThemeExtras.colors.let { c -> Brush.linearGradient(listOf(c.accentTop, c.accentMid, c.accentBottom)) })
    } else {
        Modifier.clip(shape).background(Brush.verticalGradient(if (dark) listOf(Color(0xFF2E333C), Color(0xFF282C34)) else listOf(Color(0xFFE6E6E1), Color(0xFFDCDCD6))))
    }
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else Modifier
    Box(
        modifier.size(width = 50.dp, height = 30.dp).alpha(if (enabled) 1f else 0.45f).then(toggle).then(track),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier.padding(start = 3.dp).offset(x = x).size(24.dp)
                .shadow(3.dp, CircleShape).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFECEEF2)))),
        )
    }
}
