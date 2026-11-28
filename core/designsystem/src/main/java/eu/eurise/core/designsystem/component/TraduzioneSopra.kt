package eu.eurise.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Un paragrafo tradotto da disegnare sopra l'immagine: il riquadro è nei pixel dell'immagine letta. */
class RiquadroTradotto(val sinistra: Int, val alto: Int, val destra: Int, val basso: Int, val tradotto: String, val originale: String)

/**
 * La traduzione sopra il testo vero, come un foglietto incollato su ogni paragrafo: fondo chiaro quasi pieno, testo scuro
 * che si restringe per stare nel riquadro e non ne esce mai. Va messo sopra un'immagine (o un mirino) che riempie lo stesso spazio con le
 * stesse proporzioni di [larghezza] × [altezza]. Il tocco su un foglietto lo passa a [onTocco] (per copiarlo).
 */
@Composable
fun TraduzioneSopra(
    larghezza: Int,
    altezza: Int,
    riquadri: List<RiquadroTradotto>,
    modifier: Modifier = Modifier,
    onTocco: ((RiquadroTradotto) -> Unit)? = null,
) {
    if (larghezza <= 0 || altezza <= 0) return
    BoxWithConstraints(modifier) {
        val sx = maxWidth / larghezza.toFloat()
        val sy = maxHeight / altezza.toFloat()
        riquadri.forEach { r ->
            val w = (r.destra - r.sinistra).coerceAtLeast(8)
            val h = (r.basso - r.alto).coerceAtLeast(8)
            Box(
                Modifier.offset(sx * r.sinistra - 2.dp, sy * r.alto - 2.dp)
                    .size(sx * w + 4.dp, sy * h + 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xF2FBF8F2))
                    .then(if (onTocco != null) Modifier.clickable { onTocco(r) } else Modifier)
                    .padding(horizontal = 2.dp),
            ) {
                BasicText(
                    r.tradotto,
                    style = TextStyle(color = Color(0xFF1B1D22), fontWeight = FontWeight.Medium, lineHeight = 1.15.em),
                    // Se anche al carattere più piccolo non ci sta, finisce con «…» dentro il foglietto (il tocco
                    // copia tutto): prima usciva dal riquadro e copriva i foglietti vicini.
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 28.sp, stepSize = 0.5.sp),
                )
            }
        }
    }
}
