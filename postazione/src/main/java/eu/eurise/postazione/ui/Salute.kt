package eu.eurise.postazione.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.postazione.R
import eu.eurise.postazione.data.Salute
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Il rosso caldo del battito e il viola del sonno REM: le sole tinte fuori dall'accento, come negli orologi da polso. */
private val Battito = Color(0xFFE0606E)
private val Rem = Color(0xFF9B8CE0)

/**
 * La bolla Salute (rifatta il 29 novembre 2026, notte, su richiesta del proprietario: erano diventate righe di testo).
 * Larga: l'anello dei passi verso l'obiettivo con le kcal, accanto l'ultima notte (durata, da quando a quando, fasi in
 * una barra) e il battito (ultimo, con l'ora e il minimo e massimo di oggi); sotto i passi dei sette giorni, oggi
 * nell'accento e la linea dell'obiettivo. Stretta: l'anello e sotto sonno e battito in breve. Tutto da Health Connect,
 * letto dall'app Eurise, sul telefono.
 */
@Composable
internal fun BollaSalute(s: Salute, col: Colori, largo: Boolean) {
    if (largo) Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnelloPassi(s, col, 104.dp)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Sonno(s, col)
                Cuore(s, col)
            }
        }
        if (s.settimana.isNotEmpty()) Settimana(s.settimana, col)
    } else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AnelloPassi(s, col, 96.dp)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            s.sonno?.let { Breve(EuriseIcons.moon(), col.accento, durata(it), col) }
            s.battito?.let { Breve(EuriseIcons.heart(), Battito, stringResource(R.string.sal_bpm, it), col) }
        }
    }
}

/** L'anello dei passi: si chiude all'obiettivo e, oltre, ricomincia più chiaro sopra il primo giro. */
@Composable
private fun AnelloPassi(s: Salute, col: Colori, misura: Dp) {
    val passi = s.passi ?: 0L
    val parte = passi.toFloat() / Salute.OBIETTIVO_PASSI
    Box(Modifier.size(misura), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(misura)) {
            val tratto = size.minDimension * 0.095f
            val lato = size.minDimension - tratto
            val alto = Offset(tratto / 2, tratto / 2)
            drawArc(col.riquadro, 0f, 360f, false, alto, Size(lato, lato), style = Stroke(tratto))
            drawArc(col.accento, -90f, 360f * parte.coerceAtMost(1f), false, alto, Size(lato, lato), style = Stroke(tratto, cap = StrokeCap.Round))
            if (parte > 1f) drawArc(
                Color.White.copy(alpha = 0.35f), -90f, 360f * (parte - 1f).coerceAtMost(1f), false, alto, Size(lato, lato),
                style = Stroke(tratto * 0.45f, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (s.passi == null) "—" else String.format(Locale.ITALIAN, "%,d", passi), color = col.inchiostro,
                fontSize = 20.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            )
            Text(stringResource(R.string.sal_passi), color = col.sotto, fontSize = 11.sp, lineHeight = 13.sp)
            s.kcal?.let { Text(stringResource(R.string.sal_kcal, String.format(Locale.ITALIAN, "%,d", it)), color = col.sotto, fontSize = 10.5.sp, lineHeight = 13.sp, maxLines = 1) }
        }
    }
}

/** L'ultima notte: durata e obiettivo, da quando a quando, e le fasi in una barra (o quanto manca alle 8 ore). */
@Composable
private fun Sonno(s: Salute, col: Colori) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Testa(EuriseIcons.moon(), col.accento, s.sonno?.let { durata(it) } ?: "—", stringResource(R.string.sal_sonno), col)
        val da = s.sonnoDa; val a = s.sonnoA
        if (da != null && a != null) Text(
            stringResource(R.string.sal_notte, orario(da), orario(a)), color = col.sotto, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        val fasi = s.fasi
        if (fasi != null && fasi.sum() > 0) {
            Row(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))) {
                listOf(col.accento, col.accento.copy(alpha = 0.5f), Rem, col.sotto.copy(alpha = 0.45f)).forEachIndexed { i, c ->
                    if (fasi[i] > 0) Box(Modifier.weight(fasi[i].toFloat()).fillMaxHeight().background(c))
                }
            }
            Text(
                listOfNotNull(
                    fasi[0].takeIf { it > 0 }?.let { stringResource(R.string.sal_profondo, durata(it)) },
                    fasi[2].takeIf { it > 0 }?.let { stringResource(R.string.sal_rem, durata(it)) },
                    fasi[3].takeIf { it > 0 }?.let { stringResource(R.string.sal_sveglio, durata(it)) },
                ).joinToString(" · "),
                color = col.sotto, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        } else s.sonno?.let { min ->
            Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(col.riquadro)) {
                Box(Modifier.fillMaxWidth((min.toFloat() / Salute.OBIETTIVO_SONNO).coerceIn(0f, 1f)).fillMaxHeight().background(col.accento, RoundedCornerShape(4.dp)))
            }
        }
    }
}

/** Il battito più recente, con l'ora e il minimo e massimo di oggi. */
@Composable
private fun Cuore(s: Salute, col: Colori) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Testa(EuriseIcons.heart(), Battito, s.battito?.toString() ?: "—", stringResource(R.string.sal_bpm_breve), col)
        val sotto = listOfNotNull(
            s.battitoAlle?.let { stringResource(R.string.sal_alle, orario(it)) },
            if (s.battitoMin != null && s.battitoMax != null && s.battitoMax > s.battitoMin) stringResource(R.string.sal_oggi_da_a, s.battitoMin, s.battitoMax) else null,
        ).joinToString(" · ")
        if (sotto.isNotEmpty()) Text(sotto, color = col.sotto, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Simbolo nel tondino, valore grande e unità piccola. */
@Composable
private fun Testa(icona: ImageVector, tinta: Color, valore: String, unita: String, col: Colori) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(26.dp).background(tinta.copy(alpha = 0.16f), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
            Icon(icona, null, Modifier.size(15.dp), tint = tinta)
        }
        Text(valore, color = col.inchiostro, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 9.dp))
        Text(" $unita", color = col.sotto, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Breve(icona: ImageVector, tinta: Color, testo: String, col: Colori) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icona, null, Modifier.size(15.dp), tint = tinta)
        Text(testo, color = col.inchiostro, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 7.dp))
    }
}

/** I passi dei sette giorni fino a oggi: barrette con l'iniziale del giorno, oggi nell'accento, la linea dell'obiettivo. */
@Composable
private fun Settimana(passi: List<Long>, col: Colori) {
    val alto = maxOf(passi.max(), Salute.OBIETTIVO_PASSI).toFloat()
    val oggi = LocalDate.now()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().height(46.dp)) {
            Row(Modifier.fillMaxWidth().fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                passi.forEachIndexed { i, p ->
                    val tinta = when {
                        i == passi.lastIndex -> col.accento
                        p >= Salute.OBIETTIVO_PASSI -> col.accento.copy(alpha = 0.7f)
                        else -> col.accento.copy(alpha = 0.3f)
                    }
                    Box(
                        Modifier.weight(1f).fillMaxHeight((p / alto).coerceIn(0.04f, 1f))
                            .background(tinta, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp)),
                    )
                }
            }
            // La linea dell'obiettivo.
            Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
                val y = size.height * (1f - Salute.OBIETTIVO_PASSI / alto)
                drawLine(col.sotto.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            passi.indices.forEach { i ->
                val giorno: DayOfWeek = oggi.minusDays((passi.lastIndex - i).toLong()).dayOfWeek
                Text(
                    giorno.getDisplayName(TextStyle.NARROW_STANDALONE, Locale.ITALIAN), color = if (i == passi.lastIndex) col.accento else col.sotto,
                    fontSize = 10.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            stringResource(R.string.sal_media, String.format(Locale.ITALIAN, "%,d", passi.dropLast(1).takeIf { it.isNotEmpty() }?.average()?.toLong() ?: 0L), String.format(Locale.ITALIAN, "%,d", Salute.OBIETTIVO_PASSI)),
            color = col.sotto, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** «3 h 20 min», «45 min». */
@Composable
private fun durata(minuti: Int): String =
    if (minuti >= 60) stringResource(R.string.sal_ore_min, minuti / 60, minuti % 60) else stringResource(R.string.sal_min, minuti)
