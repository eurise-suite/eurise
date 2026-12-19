package eu.eurise.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.component.Switch
import eu.eurise.core.designsystem.icon.EuriseIcons

/**
 * Prima di mandare una foto (16 dicembre 2026, decisione del proprietario): di base parte così com'è; «Togli posizione e
 * dati», «Riduci il peso» e «Togli dati personali» (19 dicembre, con Leggi) si accendono qui e valgono solo per questa foto.
 */
@Composable
internal fun PhotoSendSheet(name: String, onSend: (clean: Boolean, lighter: Boolean, personal: Boolean) -> Unit, onClose: () -> Unit) {
    var clean by remember { mutableStateOf(false) }
    var lighter by remember { mutableStateOf(false) }
    var personal by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    // Senza Leggi le foto non si leggono: la scelta non compare (tavole del 19 dicembre 2026).
    val canRead = remember { eu.eurise.core.suite.CopriDati.leggiInstallata(context) }
    Sheet(onClose) {
        Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Card {
            OptionRow(stringResource(R.string.ph_clean), stringResource(R.string.ph_clean_hint), clean) { clean = it }
            Divider()
            OptionRow(stringResource(R.string.ph_light), stringResource(R.string.ph_light_hint), lighter) { lighter = it }
            if (canRead) {
                Divider()
                OptionRow(stringResource(eu.eurise.core.designsystem.R.string.ds_dt_toggle), stringResource(R.string.ph_personal_hint), personal) { personal = it }
            }
        }
        Pill(stringResource(if (clean || lighter || personal) R.string.ph_send_copy else R.string.ph_send_as_is), EuriseIcons.send(2.2f),
            Modifier.fillMaxWidth(), strong = true) { onClose(); onSend(clean, lighter, personal) }
        if (!clean) Text(stringResource(R.string.ph_as_is_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun OptionRow(title: String, hint: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .toggleable(value = on, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(hint, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = on, onCheckedChange = null)
    }
}
