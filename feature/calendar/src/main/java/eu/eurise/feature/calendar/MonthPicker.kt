package eu.eurise.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import eu.eurise.core.designsystem.component.accentSatin
import eu.eurise.core.designsystem.component.satin
import eu.eurise.core.designsystem.icon.EuriseIcons
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Cento anni prima e dopo oggi: abbastanza per qualsiasi data, senza una lista infinita. */
private const val MONTHS_AROUND = 1200

/**
 * Il mese toccato nella testata del Calendario apre questo calendario mensile (richiesta del proprietario, 12 dicembre
 * 2026): si scorre di lato tra i mesi precedenti e successivi (o con le frecce) e si tocca un giorno per andarci, nella
 * vista in cui si è. [selected] è il giorno di riferimento della vista, cerchiato; oggi è pieno nell'accento.
 */
@Composable
internal fun MonthPickerDialog(selected: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val start = YearMonth.from(today)
    val pager = rememberPagerState(initialPage = MONTHS_AROUND + monthsBetween(start, YearMonth.from(selected))) { MONTHS_AROUND * 2 + 1 }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val shown = start.plusMonths((pager.currentPage - MONTHS_AROUND).toLong())
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().satin(RoundedCornerShape(28.dp), 10.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.surface).padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Arrow(false, stringResource(R.string.cal_previous)) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
                Text(
                    shown.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.ITALIAN)).replaceFirstChar { it.titlecase(Locale.ITALIAN) },
                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Arrow(true, stringResource(R.string.cal_next)) { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp)) {
                DayOfWeek.values().forEach { d ->
                    Text(
                        d.getDisplayName(TextStyle.NARROW, Locale.ITALIAN), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                    )
                }
            }
            HorizontalPager(state = pager, verticalAlignment = Alignment.Top) { page ->
                MonthGrid(start.plusMonths((page - MONTHS_AROUND).toLong()), selected, today, onPick)
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { onPick(today) }) { Text(stringResource(R.string.cal_today)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cal_close)) }
            }
        }
    }
}

private fun monthsBetween(a: YearMonth, b: YearMonth): Int = (b.year - a.year) * 12 + (b.monthValue - a.monthValue)

@Composable
private fun Arrow(forward: Boolean, label: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(if (forward) EuriseIcons.chevronRight() else EuriseIcons.chevronLeft(), label, modifier = Modifier.size(20.dp))
    }
}

/** Sei righe sempre, così il foglio non cambia altezza scorrendo; i giorni dei mesi accanto sono più tenui. */
@Composable
private fun MonthGrid(month: YearMonth, selected: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val first = month.atDay(1)
    val gridStart = first.minusDays((first.dayOfWeek.value - 1).toLong())
    val label = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN)
    Column {
        repeat(6) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { i ->
                    val day = gridStart.plusDays((week * 7 + i).toLong())
                    val inMonth = day.month == month.month
                    val isToday = day == today
                    val isSelected = day == selected && !isToday
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .fillMaxWidth().aspectRatio(1f)
                                .then(
                                    when {
                                        isToday -> Modifier.accentSatin(CircleShape, 3.dp)
                                        isSelected -> Modifier.border(1.6.dp, scheme.primary, CircleShape)
                                        else -> Modifier
                                    },
                                )
                                .clip(CircleShape)
                                .clickable { onPick(day) }
                                .semantics { contentDescription = day.format(label) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${day.dayOfMonth}", fontSize = 15.sp,
                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isToday -> scheme.onPrimary
                                    isSelected -> scheme.primary
                                    inMonth -> scheme.onSurface
                                    else -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
