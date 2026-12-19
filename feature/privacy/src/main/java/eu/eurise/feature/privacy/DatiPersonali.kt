package eu.eurise.feature.privacy

import android.app.Activity
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.component.FilledTonalButton
import eu.eurise.core.designsystem.component.PrivacyMeter
import eu.eurise.core.designsystem.component.RoundButton
import eu.eurise.core.designsystem.component.ScreenTitle
import eu.eurise.core.designsystem.component.Switch
import eu.eurise.core.designsystem.component.ground
import eu.eurise.core.designsystem.component.satin
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.suite.CopriDati
import eu.eurise.core.suite.PasswordContract
import eu.eurise.core.suite.SecureKeys
import eu.eurise.core.suite.Sensibili
import eu.eurise.core.suite.Sensibili.Tipo
import eu.eurise.core.suite.SuiteAccess
import org.json.JSONArray
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Le regole di «Togli dati personali» (tavola 5 del 19 dicembre 2026), scelte qui una volta per tutta la suite e date
 * alle altre app dal fornitore dell'app Eurise ([eu.eurise.core.suite.DatiPersonaliContract]). I dati della persona
 * (presi da «I miei dati» di Password, dopo il suo tocco) si salvano cifrati con una chiave del telefono che non esce
 * dall'area protetta; le scelte sono semplici preferenze.
 */
object DatiPersonaliStore {
    private const val PREFS = "eurise_dati_personali"
    private const val ALIAS = "eurise_dati_personali_v1"

    class Scelte(val tuoi: Boolean, val fiscali: Boolean, val conti: Boolean, val contatti: Boolean, val rubrica: Boolean, val parole: List<String>)

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun scelte(c: Context): Scelte = prefs(c).let { p ->
        Scelte(
            p.getBoolean("tuoi", true), p.getBoolean("fiscali", true), p.getBoolean("conti", true), p.getBoolean("contatti", true),
            p.getBoolean("rubrica", false),
            runCatching { JSONArray(p.getString("parole", "[]")).let { a -> List(a.length()) { a.getString(it) } } }.getOrDefault(emptyList()),
        )
    }

    fun imposta(c: Context, chiave: String, valore: Boolean) = prefs(c).edit().putBoolean(chiave, valore).apply()

    fun parole(c: Context, parole: List<String>) =
        prefs(c).edit().putString("parole", JSONArray(parole.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(200)).toString()).apply()

    /** I dati della persona: tipo e valore. Vuoto se non ne ha presi o se la chiave non c'è più. */
    fun tuoi(c: Context): List<Pair<Tipo, String>> = runCatching {
        val blob = prefs(c).getString("tuoi_cifrati", null) ?: return emptyList()
        val raw = Base64.decode(blob, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, chiave(), GCMParameterSpec(128, raw, 0, 12)) }
        val a = JSONArray(String(cipher.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8))
        List(a.length()) { i -> a.getJSONArray(i).let { Tipo.valueOf(it.getString(0)) to it.getString(1) } }
    }.getOrDefault(emptyList())

    fun salvaTuoi(c: Context, dati: List<Pair<Tipo, String>>) {
        if (dati.isEmpty()) { prefs(c).edit().remove("tuoi_cifrati").apply(); return }
        val json = JSONArray(dati.map { JSONArray(listOf(it.first.name, it.second)) }).toString()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, chiave()) }
        val out = cipher.iv + cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        prefs(c).edit().putString("tuoi_cifrati", Base64.encodeToString(out, Base64.NO_WRAP)).apply()
    }

    private fun chiave(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        return SecureKeys.generateAes({
            setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256)
        }, ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
    }

    /**
     * Dai campi di un profilo di «I miei dati» (nomi come li salva Password) ai dati da cercare: nome e cognome insieme
     * e anche da soli (sulla carta d'identità stanno su righe diverse), nascita, indirizzo, codici, telefono, email.
     */
    fun daMieiDati(nomi: Array<out String>, valori: Array<out String>): List<Pair<Tipo, String>> {
        val m = nomi.indices.associate { nomi[it] to valori.getOrElse(it) { "" }.trim() }.filterValues { it.isNotEmpty() }
        return buildList {
            val nome = m["Nome"]; val cognome = m["Cognome"]
            if (nome != null && cognome != null) add(Tipo.Nome to "$nome $cognome")
            cognome?.let { add(Tipo.Nome to it) }
            nome?.let { add(Tipo.Nome to it) }
            m["Data di nascita"]?.let { add(Tipo.Nascita to it) }
            m["Indirizzo"]?.let { add(Tipo.Indirizzo to it) }
            m["Codice fiscale"]?.let { add(Tipo.CodiceFiscale to it) }
            m["Partita IVA"]?.let { add(Tipo.PartitaIva to it) }
            m["IBAN"]?.let { add(Tipo.Iban to it) }
            m["Telefono"]?.let { add(Tipo.Telefono to it) }
            m["Email"]?.let { add(Tipo.Email to it) }
            m["PEC"]?.let { add(Tipo.Email to it) }
            m["Documento"]?.let { add(Tipo.Parola to it) }
            m["Ragione sociale"]?.let { add(Tipo.Parola to it) }
        }
    }

    /** Le regole per le altre app; [nomiRubrica] si chiede solo se la rubrica è accesa. */
    fun regole(c: Context, nomiRubrica: () -> List<String>): Sensibili.Regole {
        val s = scelte(c)
        return Sensibili.Regole(
            tuoi = if (s.tuoi) tuoi(c) else emptyList(),
            fiscali = s.fiscali, conti = s.conti, contatti = s.contatti,
            nomi = if (s.rubrica) nomiRubrica() else emptyList(),
            parole = s.parole,
        )
    }
}

/** Centro privacy › Dati personali: cosa cercare prima di condividere (tavola 5 del 19 dicembre 2026). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun DatiPersonaliScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val s = remember(tick) { DatiPersonaliStore.scelte(context) }
    val tuoi = remember(tick) { DatiPersonaliStore.tuoi(context) }
    val leggi = remember { CopriDati.leggiInstallata(context) }
    var nuova by remember { mutableStateOf<String?>(null) }
    val scheme = MaterialTheme.colorScheme
    val scegli = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val d = r.data
        if (r.resultCode == Activity.RESULT_OK && d != null) {
            val nomi = d.getStringArrayExtra(PasswordContract.KEY_FIELD_NAMES).orEmpty()
            val valori = d.getStringArrayExtra(PasswordContract.KEY_FIELD_VALUES).orEmpty()
            DatiPersonaliStore.salvaTuoi(context, DatiPersonaliStore.daMieiDati(nomi, valori))
            tick++
        }
    }
    val password = remember { PasswordContract.pickMyDataIntent(context, SuiteAccess.isDebug(context)) }

    @Composable
    fun riga(titolo: String, dettaglio: String, chiave: String, on: Boolean) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable { DatiPersonaliStore.imposta(context, chiave, !on); tick++ }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(titolo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(dettaglio, fontSize = 12.5.sp, lineHeight = 17.sp, color = scheme.onSurfaceVariant)
            }
            Switch(checked = on, onCheckedChange = { DatiPersonaliStore.imposta(context, chiave, it); tick++ })
        }
    }

    LazyColumn(Modifier.fillMaxSize().ground(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            ScreenTitle(
                stringResource(R.string.dp_title), stringResource(R.string.dp_subtitle), Modifier.statusBarsPadding().padding(top = 8.dp, bottom = 4.dp),
                leading = { RoundButton(EuriseIcons.chevronLeft(), stringResource(R.string.pv_back), onClick = onBack) },
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).satin(RoundedCornerShape(18.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dp_local), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.dp_local_d), fontSize = 12.5.sp, lineHeight = 17.sp, color = scheme.onSurfaceVariant)
                }
                PrivacyMeter(10)
            }
        }
        item { Text(stringResource(R.string.dp_find), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, top = 6.dp)) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).satin(RoundedCornerShape(18.dp)).padding(horizontal = 14.dp)) {
                riga(
                    stringResource(R.string.dp_yours),
                    if (tuoi.isEmpty()) stringResource(R.string.dp_yours_none) else pluralStringResource(R.plurals.dp_yours_some, tuoi.size, tuoi.size),
                    "tuoi", s.tuoi,
                )
                if (password != null || tuoi.isNotEmpty()) Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (password != null) FilledTonalButton(onClick = { runCatching { scegli.launch(password) } }, modifier = Modifier.height(36.dp)) {
                        Text(stringResource(if (tuoi.isEmpty()) R.string.dp_yours_take else R.string.dp_yours_update), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    if (tuoi.isNotEmpty()) TextButton(onClick = { DatiPersonaliStore.salvaTuoi(context, emptyList()); tick++ }) {
                        Text(stringResource(R.string.dp_yours_forget), fontSize = 13.sp)
                    }
                }
                HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
                riga(stringResource(R.string.dp_fiscal), stringResource(R.string.dp_fiscal_d), "fiscali", s.fiscali)
                HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
                riga(stringResource(R.string.dp_bank), stringResource(R.string.dp_bank_d), "conti", s.conti)
                HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
                riga(stringResource(R.string.dp_contacts), stringResource(R.string.dp_contacts_d), "contatti", s.contatti)
                HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.07f))
                riga(stringResource(R.string.dp_book), stringResource(R.string.dp_book_d), "rubrica", s.rubrica)
            }
        }
        item { Text(stringResource(R.string.dp_words), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, top = 6.dp)) }
        item {
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                s.parole.forEach { p ->
                    Text(
                        "$p  ×", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.satin(CircleShape, 2.dp).clickable { DatiPersonaliStore.parole(context, s.parole - p); tick++ }.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                FilledTonalButton(onClick = { nuova = "" }, modifier = Modifier.height(34.dp)) {
                    Text(stringResource(R.string.dp_words_add), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(stringResource(R.string.dp_words_d), fontSize = 12.5.sp, lineHeight = 17.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp))
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 6.dp).satin(RoundedCornerShape(18.dp)).padding(14.dp)) {
                Text(stringResource(if (leggi) R.string.dp_read_yes else R.string.dp_read_no), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.dp_read_d), fontSize = 12.5.sp, color = scheme.onSurfaceVariant)
            }
        }
    }

    nuova?.let { testo ->
        AlertDialog(
            onDismissRequest = { nuova = null },
            title = { Text(stringResource(R.string.dp_words_add)) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = testo, onValueChange = { nuova = it.take(80) }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.dp_words_hint)) },
                )
            },
            confirmButton = {
                TextButton(onClick = { if (testo.isNotBlank()) DatiPersonaliStore.parole(context, s.parole + testo); nuova = null; tick++ }) {
                    Text(stringResource(R.string.dp_words_ok))
                }
            },
            dismissButton = { TextButton(onClick = { nuova = null }) { Text(stringResource(R.string.dp_words_cancel)) } },
        )
    }
}
