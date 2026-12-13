@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package eu.eurise.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import eu.eurise.core.designsystem.component.AlertDialog
import androidx.compose.material3.MaterialTheme
import eu.eurise.core.designsystem.component.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ROSSO = Color(0xFFA4502E)

/**
 * La scheda «Bilancio» del gruppo (tavola BilancioFamiglia): il mese della famiglia con il tetto, chi ha speso quanto,
 * le categorie con il loro tetto e gli ultimi movimenti, arrivati dalle Note di ciascuno come messaggi cifrati. Qui si
 * sceglie la chat di famiglia (una, solo se cifrata) e si scrive il tetto del mese; i movimenti si aggiungono nelle Note.
 */
@Composable
internal fun BudgetPane(model: ChatModel, actions: ChatActions, roomId: String) {
    @Suppress("UNUSED_VARIABLE") val tick = model.relationsTick
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val failed = stringResource(R.string.ch_send_failed)
    val qui = model.bilancioRoom() == roomId
    var tetto by remember(roomId) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!qui) {
            Text(stringResource(R.string.bf_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Text(stringResource(R.string.bf_intro), fontSize = 13.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant)
            if (model.canHoldBudget(roomId)) {
                Chip(stringResource(if (model.bilancioRoom() == null) R.string.bf_use else R.string.bf_move), true) { model.chooseBudgetRoom(roomId) }
            } else Text(stringResource(R.string.bf_not_encrypted), fontSize = 12.5.sp, color = ROSSO)
            return@Column
        }
        val voci = BilancioFam.correnti(BilancioFamStore.voci(context))
        val mese = YearMonth.now()
        val conto = BilancioFam.conto(voci, mese)
        val tetti = BilancioFamStore.tetti(context)
        val me = model.session?.userId.orEmpty()
        val nome: (String) -> String = { id -> if (id == me) context.getString(R.string.fa_you) else model.nameOf(id).substringBefore(' ') }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(mese.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ITALIAN)).replaceFirstChar { it.uppercase() },
                fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.bf_cap_set), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = scheme.primary,
                modifier = Modifier.clickable(role = Role.Button) { tetto = true }.padding(4.dp))
        }
        Card {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.bf_spent, BilancioFam.euro(conto.uscite)), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                if (tetti.mese > 0) {
                    Barra(conto.uscite, tetti.mese)
                    val resta = tetti.mese - conto.uscite
                    Text(if (resta >= 0) stringResource(R.string.bf_left, BilancioFam.euro(resta), BilancioFam.euro(tetti.mese))
                        else stringResource(R.string.bf_over, BilancioFam.euro(-resta), BilancioFam.euro(tetti.mese)),
                        fontSize = 12.5.sp, color = if (resta >= 0) scheme.onSurfaceVariant else ROSSO)
                }
                if (conto.entrate > 0) Text(stringResource(R.string.bf_income, BilancioFam.euro(conto.entrate)), fontSize = 12.5.sp, color = scheme.onSurfaceVariant)
            }
        }
        if (conto.perPersona.isNotEmpty()) {
            Titoletto(stringResource(R.string.bf_who))
            Card {
                conto.perPersona.entries.sortedByDescending { it.value }.forEachIndexed { i, (chi, c) ->
                    if (i > 0) Divider()
                    Riga(nome(chi), BilancioFam.euro(c))
                }
            }
        }
        val categorie = (conto.perCategoria.keys + tetti.perCategoria.keys).distinct().sortedByDescending { conto.perCategoria[it] ?: 0 }
        if (categorie.isNotEmpty()) {
            Titoletto(stringResource(R.string.bf_categories))
            Card {
                categorie.forEachIndexed { i, k ->
                    if (i > 0) Divider()
                    val speso = conto.perCategoria[k] ?: 0
                    val max = tetti.perCategoria[k] ?: 0
                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Text(BilancioFamProvider.nomeCategoria(k), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(BilancioFam.euro(speso) + if (max > 0) " / " + BilancioFam.euro(max) else "", fontSize = 12.5.sp,
                                color = if (max in 1 until speso) ROSSO else scheme.onSurfaceVariant)
                        }
                        if (max > 0) Barra(speso, max)
                    }
                }
            }
        }
        val ultime = voci.filter { YearMonth.from(it.giorno) == mese }.take(30)
        Titoletto(stringResource(R.string.bf_moves))
        if (ultime.isEmpty()) Text(stringResource(R.string.bf_empty), fontSize = 12.5.sp, lineHeight = 17.sp, color = scheme.onSurfaceVariant)
        else Card {
            ultime.forEachIndexed { i, v ->
                if (i > 0) Divider()
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row {
                        Text(v.descrizione.ifBlank { BilancioFamProvider.nomeCategoria(v.categoria) }, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(BilancioFam.euro(v.centesimi, true), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(listOf(nome(v.chi), BilancioFamProvider.nomeCategoria(v.categoria), v.giorno.format(DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)))
                        .joinToString(" · "), fontSize = 11.5.sp, color = scheme.onSurfaceVariant)
                }
            }
        }
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(stringResource(R.string.bf_open_notes), true) {
                val hub = if (context.packageName.endsWith(".debug")) "eu.eurise.hub.debug" else "eu.eurise.hub"
                actions.launch(android.content.Intent().setClassName(hub, "eu.eurise.hub.MainActivity").putExtra("eu.eurise.extra.SECTION", "bilancio")
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            Chip(stringResource(R.string.bf_stop), false) { model.chooseBudgetRoom(null) }
        }
        Text(stringResource(R.string.bf_privacy), fontSize = 11.sp, lineHeight = 15.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 16.dp))
    }
    if (tetto) TettiDialog(BilancioFamStore.tetti(context), onDismiss = { tetto = false }) { t ->
        tetto = false
        model.budgetCaps(roomId, t) { actions.toast(failed) }
    }
}

@Composable
private fun Titoletto(t: String) =
    Text(t, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))

@Composable
private fun Riga(a: String, b: String) = Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp)) {
    Text(a, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
    Text(b, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
}

/** La barra del tetto: piena fino a quanto speso, rossa oltre. */
@Composable
private fun Barra(speso: Long, tetto: Long) {
    val q = (speso.toFloat() / tetto).coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))) {
        Box(Modifier.fillMaxWidth(q).height(6.dp).background(if (speso > tetto) ROSSO else MaterialTheme.colorScheme.primary))
    }
}

/** Il tetto del mese e quelli delle categorie di uscita, in euro. */
@Composable
private fun TettiDialog(start: BilancioFam.Tetti, onDismiss: () -> Unit, onSave: (BilancioFam.Tetti) -> Unit) {
    val cats = listOf("CasaMutuo", "Spesa", "Auto", "Bollette", "Tasse", "Assicurazioni", "Salute", "Svago", "AltreUscite")
    fun testo(c: Long) = if (c <= 0) "" else (c / 100).toString() + if (c % 100 != 0L) "," + (c % 100).toString().padStart(2, '0') else ""
    fun cent(s: String): Long = s.trim().replace(".", "").replace(',', '.').toDoubleOrNull()?.let { Math.round(it * 100) }?.coerceIn(0, 100_000_000_00L) ?: 0
    var mese by remember { mutableStateOf(testo(start.mese)) }
    var perCat by remember { mutableStateOf(cats.associateWith { testo(start.perCategoria[it] ?: 0) }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bf_cap_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(mese, { mese = it.take(12) }, label = { Text(stringResource(R.string.bf_cap_month)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                cats.forEach { k ->
                    OutlinedTextField(perCat[k].orEmpty(), { v -> perCat = perCat + (k to v.take(12)) }, label = { Text(BilancioFamProvider.nomeCategoria(k)) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(BilancioFam.Tetti(cent(mese), perCat.mapValues { cent(it.value) }.filterValues { it > 0 })) }) { Text(stringResource(R.string.bf_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.bf_cancel)) } },
    )
}
