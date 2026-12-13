package eu.eurise.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Testata comune del design unico (proposta F2, tela «Eurise · un solo design»): in alto a sinistra il titolo grande con
 * una riga di stato sotto («3 oggi · 1 in ritardo»), a destra al massimo due o tre tasti tondi di vetro (Cerca, «Altro»…);
 * sotto, i filtri in una sola capsula di vetro.
 */

/** Titolo della schermata con la riga sotto e i tasti tondi a destra ([actions], di solito [RoundButton]). */
@Composable
fun ScreenTitle(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.padding(horizontal = 16.dp).heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                fontSize = if (leading == null) 28.sp else 20.sp,
                lineHeight = if (leading == null) 32.sp else 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (leading == null) (-0.6).sp else (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (!subtitle.isNullOrBlank()) Text(
                subtitle,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        actions()
    }
}

/**
 * Tasto tondo di vetro da 44 dp (Cerca, «Altro», Indietro…): lo stesso vetro satinato delle schede, senza contorno.
 * [accent] lo fa blu pieno, solo per l'azione principale.
 */
@Composable
fun RoundButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    accent: Boolean = false,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .size(size)
            .then(if (accent) Modifier.accentSatin(CircleShape, 5.dp) else Modifier.satin(CircleShape, 4.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription,
            tint = when {
                tint != Color.Unspecified -> tint
                accent -> scheme.onPrimary
                else -> LocalContentColor.current
            },
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Dice a [FilterPill] che sta dentro una [FilterGroup]: allora le voci non scelte sono trasparenti e più basse. */
internal val LocalInFilterGroup = compositionLocalOf { false }

/**
 * Capsula di vetro che raccoglie i filtri o le viste di una schermata (Oggi · Programmate · Importanti · Tutte): la voce
 * scelta è una capsula bianca con il testo in accento, le altre restano sul vetro. Scorre di lato se non ci sta.
 */
@Composable
fun FilterGroup(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .satin(RoundedCornerShape(20.dp), 4.dp)
            .horizontalScroll(rememberScrollState())
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalInFilterGroup provides true) { content() }
    }
}

/** Riga cliccabile del testo in accento («Calendario», «Seleziona»): un collegamento leggero accanto a un titolo. */
@Composable
fun AccentLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
    )
}
