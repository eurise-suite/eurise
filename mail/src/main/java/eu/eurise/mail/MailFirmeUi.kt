package eu.eurise.mail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import eu.eurise.core.designsystem.component.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.icon.EuriseIcons

// --- Rispondi come e firme (tavola MailRispondiFirme, approvata il 3 dicembre 2026) ---

/**
 * Da quale casella parte l'email: una scheda per casella, quella a cui è arrivata segnata «arrivata qui». Sotto, il
 * nome con cui la vede chi riceve. Con [from] null (regola «chiedi ogni volta») nessuna è scelta finché non tocchi.
 */
@Composable
internal fun RispondiCome(model: MailModel, from: Account?, arrivedId: String?, reply: Boolean, onPick: (Account) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(if (reply) R.string.ml_reply_as else R.string.ml_send_from), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = scheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            model.accounts.forEach { a ->
                val on = from?.id == a.id
                Column(
                    Modifier.widthIn(min = 132.dp).heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (on) scheme.primary.copy(alpha = 0.10f) else scheme.surface)
                        .border(if (on) 2.dp else 1.dp, if (on) scheme.primary else scheme.onSurface.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                        .selectable(selected = on, role = Role.RadioButton) { onPick(a) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(a.name.ifBlank { a.label }, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = if (on) scheme.primary else scheme.onSurface, maxLines = 1)
                    Text(
                        when {
                            reply && a.id == arrivedId -> stringResource(R.string.ml_arrived_here)
                            a.replier -> stringResource(R.string.ml_shared_box)
                            else -> a.email
                        },
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurfaceVariant, maxLines = 1,
                    )
                }
            }
        }
        if (from != null) Text(
            stringResource(R.string.ml_seen_as, if (from.name.isBlank()) from.email else "${from.name} <${from.email}>"),
            fontSize = 11.5.sp, color = scheme.onSurfaceVariant,
        )
        else Text(stringResource(R.string.ml_pick_box), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = scheme.error)
    }
}

/** «Ha già risposto Laura, alle 10:12»: la risposta trovata nelle Inviate della casella; «Vedi» ne mostra il testo. */
@Composable
internal fun GiaRisposto(r: MailClient.Reply) {
    val scheme = MaterialTheme.colorScheme
    var open by remember(r) { mutableStateOf(false) }
    val time = r.date?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()) }
    val today = java.time.LocalDate.now()
    val whenText = time?.let {
        if (it.toLocalDate() == today) it.toLocalTime().withSecond(0).withNano(0).toString()
        else it.format(java.time.format.DateTimeFormatter.ofPattern("d MMM, HH:mm", java.util.Locale.ITALY))
    }
    val title = when {
        r.signer != null && whenText != null -> stringResource(R.string.ml_answered_by, r.signer, whenText)
        whenText != null -> stringResource(R.string.ml_answered_at, whenText)
        else -> stringResource(R.string.ml_answered_flag)
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(scheme.tertiaryContainer).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = scheme.onTertiaryContainer)
                Text(stringResource(if (r.date != null) R.string.ml_answered_where else R.string.ml_answered_flag_sub), fontSize = 11.5.sp, color = scheme.onTertiaryContainer)
            }
            if (r.text.isNotBlank()) TextButton({ open = !open }) {
                Text(stringResource(if (open) R.string.ml_close_short else R.string.ml_answered_see), fontWeight = FontWeight.ExtraBold, color = scheme.onTertiaryContainer)
            }
        }
        if (open) Text(r.text.trim(), fontSize = 12.5.sp, lineHeight = 18.sp, color = scheme.onTertiaryContainer,
            modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()))
    }
}

/** La firma che andrà sotto il testo: si vede prima di inviare; «Cambia» passa da breve a completa. */
@Composable
internal fun FirmaAnteprima(text: String, breve: Boolean, puoiCambiare: Boolean, onCambia: () -> Unit, onScrivi: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    if (text.isBlank()) {
        Text(stringResource(R.string.ml_sig_add), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = scheme.primary,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onScrivi).padding(vertical = 10.dp, horizontal = 4.dp))
        return
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(scheme.onSurface.copy(alpha = 0.05f)).padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp)) {
        Text("— \n$text", fontSize = 12.5.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(stringResource(if (breve) R.string.ml_sig_short_tag else R.string.ml_sig_full_tag), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
            TextButton(if (puoiCambiare) onCambia else onScrivi) { Text(stringResource(R.string.ml_sig_change), fontWeight = FontWeight.ExtraBold) }
        }
    }
}

/** Caselle e firme di una casella: nome per chi riceve, firma completa e breve, casella condivisa, avviso «già risposto». */
@Composable
internal fun FirmaSheet(model: MailModel, a: Account, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(a.name) }
    var sig by remember { mutableStateOf(a.signature) }
    var short by remember { mutableStateOf(a.shortSignature) }
    var replier by remember { mutableStateOf(a.replier) }
    var warn by remember { mutableStateOf(a.warnAnswered) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.ml_sig_title, a.email), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(120) }, label = { Text(stringResource(R.string.ml_sig_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sig, { sig = it.take(MAX_FIRMA) }, label = { Text(stringResource(R.string.ml_sig_full)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(short, { short = it.take(MAX_FIRMA) }, label = { Text(stringResource(R.string.ml_sig_short)) }, minLines = 1, modifier = Modifier.fillMaxWidth())
                Interruttore(stringResource(R.string.ml_sig_replier), stringResource(R.string.ml_sig_replier_sub, Firme.NOME), replier) { replier = it }
                Interruttore(stringResource(R.string.ml_sig_warn), stringResource(R.string.ml_sig_warn_sub), warn) { warn = it }
                Text(stringResource(R.string.ml_sig_privacy), fontSize = 11.5.sp, lineHeight = 16.sp, color = scheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton({
                model.saveAccount(a.copy(name = name.trim(), signature = sig.trimEnd(), shortSignature = short.trimEnd(), replier = replier, warnAnswered = warn))
                onClose()
            }) { Text(stringResource(R.string.ml_sig_save), fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.ml_cancel_short)) } },
    )
}

@Composable
private fun Interruttore(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Switch) { onChange(!on) }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Text(sub, fontSize = 11.5.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = on, onCheckedChange = onChange)
    }
}

/** Nelle Caselle: il tuo nome per le caselle condivise e da dove si risponde. */
@Composable
internal fun RispostaCard(model: MailModel) {
    val scheme = MaterialTheme.colorScheme
    SectionTitle(stringResource(R.string.ml_reply_section))
    Card {
        Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Field(stringResource(R.string.ml_my_name), model.myName, KeyboardType.Text) { model.setMyName(it) }
            if (model.myName.isBlank() && model.nameForSignatures().isNotBlank())
                Text(stringResource(R.string.ml_my_name_default, model.nameForSignatures()), fontSize = 11.5.sp, color = scheme.onSurfaceVariant)
        }
        HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Switch) { model.setReplyAsk(!model.replyAsk) }, verticalAlignment = Alignment.CenterVertically) {
            IconBox(EuriseIcons.mail(2.2f))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ml_reply_from), fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(if (model.replyAsk) R.string.ml_reply_from_ask else R.string.ml_reply_from_arrived), fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
            Switch(checked = model.replyAsk, onCheckedChange = { model.setReplyAsk(it) })
        }
    }
}
