package eu.eurise.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.theme.EuriseThemeExtras
import eu.eurise.core.designsystem.theme.PlusJakartaSans

/*
 * Design unico della suite (proposta F2, 12 dicembre 2026): la trama del fondo e la testata del giorno.
 */

/** Posto, rotazione e misura (dp) dei sedici disegni in una piastrella di 168 dp: quattro file sfalsate, mai allineate. */
private val Slots = listOf(
    floatArrayOf(4f, 3f, -14f, 20f), floatArrayOf(47f, 9f, 12f, 18f), floatArrayOf(90f, 2f, -8f, 20f), floatArrayOf(131f, 10f, 16f, 18f),
    floatArrayOf(24f, 46f, 18f, 19f), floatArrayOf(67f, 51f, -12f, 20f), floatArrayOf(109f, 44f, 9f, 18f), floatArrayOf(150f, 52f, -16f, 19f),
    floatArrayOf(3f, 88f, 10f, 18f), floatArrayOf(45f, 94f, -18f, 20f), floatArrayOf(88f, 86f, 14f, 19f), floatArrayOf(130f, 93f, -9f, 20f),
    floatArrayOf(25f, 131f, -11f, 20f), floatArrayOf(66f, 136f, 15f, 18f), floatArrayOf(110f, 129f, -15f, 20f), floatArrayOf(149f, 137f, 8f, 18f),
)
private val Order = intArrayOf(0, 1, 2, 3, 4, 5, 6, 2, 5, 0, 6, 1, 3, 4, 1, 6)

/**
 * Trama appena accennata sul fondo di una schermata: i disegni dell'app ([icons], della famiglia `EuriseIcons`) ripetuti
 * colore su colore, come il fondo di una chat. Sfuma verso l'alto, così l'intestazione resta pulita (proprietario, 12
 * dicembre 2026). Va messa come primo figlio del contenitore, grande quanto lui; sta in un suo strato e non si ridisegna
 * quando il contenuto scorre. Mai nella Postazione (lì il fondo è il cielo) né nel Calendario.
 */
@Composable
fun GroundPattern(icons: List<ImageVector>, modifier: Modifier = Modifier) {
    if (icons.isEmpty()) return
    val painters = icons.map { rememberVectorPainter(it) }
    val dark = EuriseThemeExtras.colors.isDark
    val filter = remember(dark) { ColorFilter.tint(if (dark) Color.White else Color(0xFF1E1D1B)) }
    val strength = if (dark) 0.05f else 0.042f
    Spacer(
        modifier.graphicsLayer().drawBehind {
            val tile = 168.dp.toPx()
            val from = 110.dp.toPx()
            val to = 320.dp.toPx()
            val unit = 20.dp.toPx()
            var ty = 0f
            while (ty < size.height) {
                var tx = 0f
                while (tx < size.width) {
                    Slots.forEachIndexed { i, s ->
                        val x = tx + s[0].dp.toPx()
                        val y = ty + s[1].dp.toPx()
                        val side = s[3].dp.toPx()
                        val fade = ((y + side / 2 - from) / (to - from)).coerceIn(0f, 1f)
                        if (fade > 0f) translate(x, y) {
                            rotate(s[2], Offset(side / 2, side / 2)) {
                                scale(side / unit, Offset.Zero) {
                                    with(painters[Order[i] % painters.size]) { draw(Size(unit, unit), alpha = strength * fade, colorFilter = filter) }
                                }
                            }
                        }
                    }
                    tx += tile
                }
                ty += tile
            }
        },
    )
}

/**
 * La testata del giorno di Agenda e Postazione: numero grande e leggero, un filo verticale, accanto il giorno e sotto
 * mese, anno e settimana. [ink] è il colore del testo (sul cielo della Postazione cambia con l'ora); [numberColor] e
 * [weekdayColor] servono a prefestivi e festivi; [aside] è una nota piccola in fondo alla riga del giorno («346° giorno»).
 */
@Composable
fun DayHead(
    day: Int,
    weekday: String,
    line: String,
    ink: Color,
    modifier: Modifier = Modifier,
    numberColor: Color = ink,
    weekdayColor: Color = ink,
    aside: String? = null,
    /** Il giorno della settimana dentro una capsula di questo colore, con il testo bianco (date sui cieli colorati). */
    weekdayCapsule: Color? = null,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            day.toString(), maxLines = 1,
            style = TextStyle(
                fontFamily = PlusJakartaSans, fontWeight = FontWeight.Light, fontSize = 64.sp, lineHeight = 56.sp,
                letterSpacing = (-3.5).sp, color = numberColor, fontFeatureSettings = "lnum, tnum",
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
        )
        Box(Modifier.padding(horizontal = 14.dp).width(1.dp).height(40.dp).background(ink.copy(alpha = 0.14f)))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                if (weekdayCapsule != null) Box(Modifier.weight(1f)) {
                    Text(
                        weekday, color = Color.White, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(weekdayCapsule).padding(horizontal = 11.dp, vertical = 2.dp),
                    )
                } else Text(weekday, color = weekdayColor, fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (aside != null) Text(aside, color = ink.copy(alpha = 0.6f), fontSize = 11.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
            Text(line, color = ink.copy(alpha = 0.7f), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
        }
    }
}
