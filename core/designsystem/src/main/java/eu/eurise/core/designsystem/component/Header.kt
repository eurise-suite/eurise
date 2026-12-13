package eu.eurise.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.drawBehind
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
    large: Boolean = leading == null,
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
                fontSize = if (large) 28.sp else 22.sp,
                lineHeight = if (large) 32.sp else 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (large) (-0.6).sp else (-0.2).sp,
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

/**
 * Capsula di vetro con icona e testo per un'azione secondaria accanto alla testata o ai filtri («€ Bilancio», «Scanner»,
 * «Scegli»): più leggera del blu pieno, che resta all'azione principale.
 */
@Composable
fun ActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentText: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .heightIn(min = 40.dp)
            .satin(CircleShape, 4.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        val ink = if (accentText) scheme.primary else LocalContentColor.current
        if (icon != null) Icon(icon, null, tint = ink, modifier = Modifier.size(17.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
    }
}

/**
 * Riga di un elenco disegnato come un solo foglio (note, voci, conversazioni) quando ogni riga è un elemento a sé di una
 * lista pigra: la prima ha gli angoli in alto, l'ultima quelli in basso, quelle in mezzo nessuno; tra una riga e l'altra
 * una linea sottile ([dividerStart] dal bordo sinistro del foglio). Il foglio non ha ombra: le ombre delle righe vicine
 * si sovrapporrebbero.
 */
@Composable
fun Modifier.sheetRow(index: Int, count: Int, dividerStart: Dp = 16.dp): Modifier {
    val top = if (index == 0) 24.dp else 0.dp
    val bottom = if (index == count - 1) 24.dp else 0.dp
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    return this
        .padding(horizontal = 16.dp)
        .satin(RoundedCornerShape(top, top, bottom, bottom), elevation = 0.dp)
        .then(
            if (index == 0) Modifier else Modifier.drawBehind {
                val x = dividerStart.toPx()
                drawLine(line, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
            },
        )
}

/**
 * Campo di ricerca della suite (tavole F2 di Messaggi, Email, Password, Office): una capsula di vetro con la lente, senza
 * contorno; la crocetta appare quando c'è testo.
 */
@Composable
fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    clearLabel: String? = null,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .heightIn(min = 48.dp)
            .satin(CircleShape, 4.dp)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(eu.eurise.core.designsystem.icon.EuriseIcons.search(), null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
            if (query.isEmpty()) Text(placeholder, fontSize = 15.sp, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = scheme.onSurface, fontFamily = MaterialTheme.typography.bodyLarge.fontFamily),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
                modifier = Modifier.fillMaxWidth().then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            )
        }
        if (query.isNotEmpty()) Box(
            Modifier.size(36.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = clearLabel) { onQuery("") },
            contentAlignment = Alignment.Center,
        ) { Icon(eu.eurise.core.designsystem.icon.EuriseIcons.close(), clearLabel, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp)) }
        else Spacer(Modifier.size(10.dp))
    }
}

