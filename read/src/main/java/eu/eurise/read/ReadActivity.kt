package eu.eurise.read

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.designsystem.component.ground
import eu.eurise.core.designsystem.component.satin
import eu.eurise.core.designsystem.component.CardDivider
import eu.eurise.core.designsystem.component.GroupCard
import eu.eurise.core.designsystem.component.SectionLabel
import eu.eurise.core.designsystem.component.ScreenTitle
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import eu.eurise.core.designsystem.component.AlertDialog
import eu.eurise.core.designsystem.component.Button
import androidx.compose.material3.MaterialTheme
import eu.eurise.core.designsystem.component.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.eurise.core.designsystem.theme.EuriseTheme
import eu.eurise.read.ocr.Ocr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Prototipo di Eurise Leggi: si sceglie un'immagine (scansione, foto di un documento), si legge il testo in italiano
 * sul telefono e si vedono tempo e fiducia media. Serve a misurare, non è ancora l'app.
 */
class ReadActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { EuriseTheme { Surface(Modifier.fillMaxSize()) { ReadScreen() } } }
    }
}


@Composable
private fun ReadScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dataDir = remember { TessModel.dataDir(context) }
    val model = remember { TessModel.file(context) }
    val english = remember { TessModel.file(context, "eng") }
    var hasModel by remember { mutableStateOf(model.exists()) }
    var hasEnglish by remember { mutableStateOf(english.exists()) }
    var askDownload by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf("") }
    var stats by remember { mutableStateOf("") }

    fun read(uri: Uri) {
        busy = context.getString(R.string.read_reading)
        scope.launch {
            val (text, line) = withContext(Dispatchers.Default) {
                runCatching {
                    val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        ?: error("immagine")
                    val start = System.currentTimeMillis()
                    val ocr = Ocr.open(dataDir, TessModel.languages(context) ?: "ita") ?: error("modello")
                    ocr.use {
                        val out = it.read(bitmap)
                        val ms = System.currentTimeMillis() - start
                        out to context.getString(R.string.read_stats, ms / 1000.0, it.confidence(), bitmap.width, bitmap.height)
                    }
                }.getOrElse { "" to context.getString(R.string.read_failed, it.message.orEmpty()) }
            }
            result = text
            stats = line
            busy = null
        }
    }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let(::read) }

    val scheme = MaterialTheme.colorScheme
    val downloadEnglish = {
        busy = context.getString(R.string.read_downloading)
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { TessModel.download(context, english) }.isSuccess }
            hasEnglish = ok && english.exists()
            busy = if (ok) null else context.getString(R.string.read_download_failed)
        }
    }
    // Design unico (tavola F2 · Leggi): titolo con la riga sotto, la scheda per leggere un'immagine, le lingue in un foglio.
    Column(
        Modifier.fillMaxSize().ground().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.read_screen_title), stringResource(R.string.read_screen_sub), Modifier.padding(top = 10.dp))
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().satin(RoundedCornerShape(24.dp)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(EuriseIcons.image(), null, tint = scheme.primary, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.read_card_title), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.read_card_sub), fontSize = 12.5.sp, color = scheme.onSurfaceVariant)
            }
            if (hasModel) LangChip(stringResource(R.string.read_choose), strong = true, enabled = busy == null) { pick.launch("image/*") }
            else LangChip(stringResource(R.string.read_get), strong = true, enabled = busy == null) { askDownload = true }
        }
        SectionLabel(stringResource(R.string.read_langs))
        GroupCard {
            LangRow(stringResource(R.string.read_lang_it), stringResource(R.string.read_on_phone), hasModel) {
                if (hasModel) LangChip(stringResource(R.string.read_take_off), strong = false, enabled = busy == null) { model.delete(); hasModel = false }
                else LangChip(stringResource(R.string.read_get), strong = true, enabled = busy == null) { askDownload = true }
            }
            if (hasModel) {
                CardDivider()
                LangRow(stringResource(R.string.read_lang_en), stringResource(R.string.read_en_hint), hasEnglish) {
                    if (hasEnglish) LangChip(stringResource(R.string.read_take_off), strong = false, enabled = busy == null) { english.delete(); hasEnglish = false }
                    else LangChip(stringResource(R.string.read_get), strong = true, enabled = busy == null) { downloadEnglish() }
                }
            }
        }
        GroupCard {
            Row(
                Modifier.fillMaxWidth().clickable {
                    context.startActivity(android.content.Intent(context, eu.eurise.read.translate.TranslateActivity::class.java))
                }.padding(start = 2.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.read_translate), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.read_translate_sub), fontSize = 12.5.sp, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(EuriseIcons.chevronRight(), null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
        busy?.let { Text(it, fontSize = 13.5.sp, color = scheme.primary, modifier = Modifier.padding(horizontal = 22.dp)) }
        if (stats.isNotEmpty()) Text(stats, fontSize = 12.5.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 22.dp))
        if (result.isNotEmpty()) SelectionContainer {
            Text(result, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().satin(RoundedCornerShape(24.dp)).padding(16.dp))
        }
        Text(stringResource(R.string.read_privacy), fontSize = 12.5.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 22.dp))
    }

    if (askDownload) {
        AlertDialog(
            onDismissRequest = { askDownload = false },
            title = { Text(stringResource(R.string.read_download_title)) },
            text = { Text(stringResource(R.string.read_download_text)) },
            confirmButton = {
                TextButton(onClick = {
                    askDownload = false
                    busy = context.getString(R.string.read_downloading)
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { runCatching { TessModel.download(context, model) }.isSuccess }
                        hasModel = ok && model.exists()
                        busy = if (ok) null else context.getString(R.string.read_download_failed)
                    }
                }) { Text(stringResource(R.string.read_download_ok)) }
            },
            dismissButton = { TextButton(onClick = { askDownload = false }) { Text(stringResource(R.string.read_cancel)) } },
        )
    }
}

/** Una lingua: nome, dove sta, e a destra il suo comando (Togli o Scarica). */
@Composable
private fun LangRow(name: String, sub: String, ready: Boolean, action: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 2.dp, end = 14.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (ready) Icon(EuriseIcons.check(), null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
            }
            Text(sub, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action()
    }
}

/** Capsula di un comando: [strong] chiara con il testo in accento (Scarica, Scegli), altrimenti di vetro (Togli). */
@Composable
private fun LangChip(label: String, strong: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Text(
        label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
        color = if (strong) scheme.primary else scheme.onSurface,
        modifier = Modifier
            .then(if (strong) Modifier.clip(CircleShape).background(scheme.primaryContainer) else Modifier.satin(CircleShape, 3.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

