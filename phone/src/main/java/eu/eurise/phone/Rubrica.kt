package eu.eurise.phone

import eu.eurise.core.designsystem.component.EuriseMenu
import eu.eurise.core.designsystem.component.satin
import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import eu.eurise.core.designsystem.component.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import eu.eurise.core.designsystem.component.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.contacts.Avatar
import eu.eurise.core.contacts.ContactAccount
import eu.eurise.core.contacts.ContactForm
import eu.eurise.core.contacts.ContactForms
import eu.eurise.core.contacts.DateField
import eu.eurise.core.contacts.Fiscale
import eu.eurise.core.contacts.Labeled
import eu.eurise.core.contacts.Postal
import eu.eurise.core.designsystem.component.PrivacyMeter
import eu.eurise.core.designsystem.component.SectionLabel
import eu.eurise.core.designsystem.icon.EuriseIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * La Rubrica completa (tavole RubNuovo e RubScheda, approvate il 17 novembre 2026): l'editor con tutti i campi e
 * «Dove lo salvo?», e i pezzi della scheda che mostrano i campi nuovi. I dati restano nella rubrica di Android, nel
 * contatto dell'account scelto: nessun servizio, nessun permesso in più (foto dal selettore di Android, suoneria dal
 * selettore delle suonerie).
 */

/** Un tipo di etichetta con il suo nome: il tipo di Android, oppure 0 (personalizzato) con l'etichetta. */
private data class Tipo(val type: Int, val label: String = "", val nome: Int)

private val TIPI_NUMERO = listOf(
    Tipo(Phone.TYPE_MOBILE, nome = R.string.rb_t_mobile), Tipo(Phone.TYPE_WORK, nome = R.string.rb_t_work),
    Tipo(Phone.TYPE_HOME, nome = R.string.rb_t_home), Tipo(Phone.TYPE_FAX_WORK, nome = R.string.rb_t_fax), Tipo(Phone.TYPE_OTHER, nome = R.string.rb_t_other),
)
private val TIPI_EMAIL = listOf(
    Tipo(Email.TYPE_HOME, nome = R.string.rb_t_personal), Tipo(Email.TYPE_WORK, nome = R.string.rb_t_work),
    Tipo(Email.TYPE_CUSTOM, ContactForm.PEC, R.string.rb_t_pec), Tipo(Email.TYPE_OTHER, nome = R.string.rb_t_other),
)
private val TIPI_INDIRIZZO = listOf(
    Tipo(StructuredPostal.TYPE_HOME, nome = R.string.rb_t_home), Tipo(StructuredPostal.TYPE_WORK, nome = R.string.rb_t_work),
    Tipo(StructuredPostal.TYPE_OTHER, nome = R.string.rb_t_other),
)
private val TIPI_DATA = listOf(
    Tipo(Event.TYPE_BIRTHDAY, nome = R.string.rb_t_birthday), Tipo(Event.TYPE_ANNIVERSARY, nome = R.string.rb_t_anniversary),
    Tipo(Event.TYPE_OTHER, nome = R.string.rb_t_other_date),
)
private val TIPI_SITO = listOf(
    Tipo(Website.TYPE_HOMEPAGE, nome = R.string.rb_t_site), Tipo(Website.TYPE_WORK, nome = R.string.rb_t_work),
    Tipo(Website.TYPE_CUSTOM, "LinkedIn", R.string.rb_t_linkedin), Tipo(Website.TYPE_CUSTOM, "Mastodon", R.string.rb_t_mastodon),
    Tipo(Website.TYPE_CUSTOM, "Matrix", R.string.rb_t_matrix), Tipo(Website.TYPE_PROFILE, nome = R.string.rb_t_profile),
)
private val TIPI_PERSONA = listOf(
    Tipo(Relation.TYPE_SPOUSE, nome = R.string.rb_t_spouse), Tipo(Relation.TYPE_PARTNER, nome = R.string.rb_t_partner),
    Tipo(Relation.TYPE_CHILD, nome = R.string.rb_t_child), Tipo(Relation.TYPE_PARENT, nome = R.string.rb_t_parent),
    Tipo(Relation.TYPE_ASSISTANT, nome = R.string.rb_t_assistant), Tipo(Relation.TYPE_CUSTOM, "Collega", R.string.rb_t_colleague),
    Tipo(Relation.TYPE_FRIEND, nome = R.string.rb_t_friend), Tipo(Relation.TYPE_RELATIVE, nome = R.string.rb_t_relative),
)

private fun tipoDi(tipi: List<Tipo>, v: Labeled): Tipo? =
    tipi.firstOrNull { it.type == v.type && (it.label.isEmpty() || it.label.equals(v.label, true)) }

/** Il nome dell'etichetta di un valore: quella nota, o la personalizzata com'è scritta. */
@Composable
private fun nomeDi(tipi: List<Tipo>, v: Labeled): String =
    tipoDi(tipi, v)?.let { stringResource(it.nome) } ?: v.label.ifBlank { stringResource(R.string.rb_t_other) }

private const val PREFS = "rubrica"
private const val K_ACCOUNT = "account"

/** L'account scelto con la stellina in «Dove lo salvo?» (chiave [ContactAccount.key]); null = nessuna scelta. */
private fun preferito(context: Context): String? = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_ACCOUNT, null)

/**
 * L'editor della Rubrica (tavola RubNuovo): foto, titolo a pillole, nome diviso e soprannome, numeri ed email con
 * l'etichetta (la PEC a parte), indirizzi in campi, lavoro, dati fiscali controllati mentre si scrivono, date, sito e
 * profili, persone legate, etichette, nota, suoneria e, per i contatti nuovi, «Dove lo salvo?».
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun ContactEditor(start: ContactForm, onBack: () -> Unit, onSaved: (Long?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Un indirizzo che c'era solo scritto tutto insieme va nel campo della via: così si vede e si può dividere.
    var f by remember(start) {
        mutableStateOf(start.copy(addresses = start.addresses.map { a ->
            if (listOf(a.street, a.postcode, a.city, a.region, a.country).all { it.isBlank() }) a.copy(street = a.formatted) else a
        }))
    }
    var errore by remember { mutableStateOf(false) }
    var avvisoChiuso by remember { mutableStateOf<ContactAccount?>(null) }
    val nuovo = start.rawId == null
    val accounts by produceState(emptyList<ContactAccount>()) { value = ContactForms.accounts(context) }
    var scelto by remember { mutableStateOf<ContactAccount?>(start.account) }
    LaunchedEffect(accounts) {
        if (nuovo && scelto == null && accounts.isNotEmpty()) {
            val pref = preferito(context)
            scelto = accounts.firstOrNull { it.key == pref } ?: accounts.first()
        }
    }
    val etichette by produceState(emptyList<String>(), scelto) { value = ContactForms.labelsOf(context, scelto) }
    // Date scritte a mano (gg/mm/aaaa): si tengono come testo finché non si salva.
    var dateTesto by remember(start) { mutableStateOf(start.dates.map { DateField.toField(it.value) }) }

    val foto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { riduci(context, uri)?.let { f = f.copy(newPhoto = it, photoRemoved = false) } }
    }
    val suoneria = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val u = r.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            f = f.copy(ringtone = u?.toString())
        }
    }

    fun salva() {
        if (f.empty) return
        val date = f.dates.mapIndexedNotNull { i, d -> DateField.fromField(dateTesto.getOrElse(i) { "" })?.let { d.copy(value = it) } }
        val pronto = f.copy(account = if (nuovo) scelto else f.account, dates = date,
            display = f.fullName.ifBlank { f.phones.firstOrNull { it.value.isNotBlank() }?.value ?: f.emails.firstOrNull()?.value.orEmpty() })
        scope.launch {
            val id = runCatching { ContactForms.save(context, pronto) }.getOrNull()
            if (id == null) errore = true else onSaved(id)
        }
    }

    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(bottom = 60.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "top") {
            TopBar(stringResource(if (nuovo) R.string.ph_new_contact else R.string.ph_edit_contact), onBack) {
                Pill(stringResource(R.string.ph_save)) {
                    val a = scelto
                    if (nuovo && a != null && ContactForms.closed(a)) avvisoChiuso = a else salva()
                }
            }
        }
        // Foto
        item(key = "foto") {
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val nuova = f.newPhoto
                val img = remember(nuova) { nuova?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                Box(Modifier.size(92.dp).clip(CircleShape).combinedClickable(
                    onClick = { foto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onLongClick = { f = f.copy(newPhoto = null, photoRemoved = true) },
                )) {
                    when {
                        img != null -> Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        !f.photoRemoved && f.photoUri != null -> Avatar(f.fullName, f.photoUri, 92.dp)
                        else -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                            Icon(EuriseIcons.camera(), null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(28.dp))
                        }
                    }
                }
                Text(stringResource(R.string.rb_photo), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }
        // Titolo a pillole
        item(key = "titolo") {
            Titolo(stringResource(R.string.rb_title))
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Pillola(stringResource(R.string.rb_none), f.prefix.isBlank()) { f = f.copy(prefix = "") }
                ContactForm.TITLES.forEach { t -> Pillola(t, f.prefix.equals(t, true)) { f = f.copy(prefix = t) } }
                if (f.prefix.isNotBlank() && ContactForm.TITLES.none { it.equals(f.prefix, true) }) Pillola(f.prefix, true) {}
            }
        }
        item(key = "nome") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(stringResource(R.string.rb_given), f.given, nome = true) { f = f.copy(given = it) }
                Campo(stringResource(R.string.rb_middle), f.middle, nome = true) { f = f.copy(middle = it) }
                Campo(stringResource(R.string.rb_family), f.family, nome = true) { f = f.copy(family = it) }
                Campo(stringResource(R.string.rb_nickname), f.nickname, nome = true) { f = f.copy(nickname = it) }
                if (f.fullName.isNotBlank()) Nota(stringResource(R.string.rb_shown_as, f.fullName))
            }
        }
        // Numeri
        item(key = "numeri") {
            Titolo(stringResource(R.string.rb_phones))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                f.phones.forEachIndexed { i, p ->
                    RigaEtichetta(TIPI_NUMERO, p, KeyboardType.Phone,
                        onTipo = { t -> f = f.copy(phones = f.phones.cambia(i) { it.copy(type = t.type, label = t.label) }) },
                        onValore = { v -> f = f.copy(phones = f.phones.cambia(i) { it.copy(value = v) }) },
                        onTogli = { f = f.copy(phones = f.phones.togli(i)) })
                }
                Aggiungi(stringResource(R.string.rb_add_phone)) { f = f.copy(phones = f.phones + Labeled("", if (f.phones.any { it.type == Phone.TYPE_MOBILE }) Phone.TYPE_WORK else Phone.TYPE_MOBILE)) }
            }
        }
        // Email e PEC
        item(key = "email") {
            Titolo(stringResource(R.string.rb_emails))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                f.emails.forEachIndexed { i, e ->
                    RigaEtichetta(TIPI_EMAIL, e, KeyboardType.Email,
                        onTipo = { t -> f = f.copy(emails = f.emails.cambia(i) { it.copy(type = t.type, label = t.label) }) },
                        onValore = { v ->
                            // La PEC si riconosce dall'indirizzo, finché l'etichetta non è stata scelta a mano.
                            f = f.copy(emails = f.emails.cambia(i) { it.copy(value = v, type = if (Fiscale.sembraPec(v) && it.type == Email.TYPE_HOME) Email.TYPE_CUSTOM else it.type,
                                label = if (Fiscale.sembraPec(v) && it.type == Email.TYPE_HOME) ContactForm.PEC else it.label) })
                        },
                        onTogli = { f = f.copy(emails = f.emails.togli(i)) })
                }
                if (f.emails.any { it.label.equals(ContactForm.PEC, true) }) Nota(stringResource(R.string.rb_pec_note))
                Aggiungi(stringResource(R.string.rb_add_email)) { f = f.copy(emails = f.emails + Labeled("", Email.TYPE_HOME)) }
            }
        }
        // Indirizzi
        item(key = "indirizzi") {
            Titolo(stringResource(R.string.rb_addresses))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                f.addresses.forEachIndexed { i, a ->
                    Indirizzo(a, onCambia = { n -> f = f.copy(addresses = f.addresses.cambia(i) { n }) }, onTogli = { f = f.copy(addresses = f.addresses.togli(i)) })
                }
                Aggiungi(stringResource(R.string.rb_add_address)) {
                    f = f.copy(addresses = f.addresses + Postal(type = if (f.addresses.isEmpty()) StructuredPostal.TYPE_HOME else StructuredPostal.TYPE_WORK, country = "Italia"))
                }
            }
        }
        // Lavoro
        item(key = "lavoro") {
            Titolo(stringResource(R.string.rb_work))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(stringResource(R.string.rb_company), f.company, nome = true) { f = f.copy(company = it) }
                Campo(stringResource(R.string.rb_department), f.department, nome = true) { f = f.copy(department = it) }
                Campo(stringResource(R.string.rb_job), f.jobTitle, nome = true) { f = f.copy(jobTitle = it) }
            }
        }
        // Dati fiscali
        item(key = "fisco") {
            Titolo(stringResource(R.string.rb_fiscal))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(stringResource(R.string.rb_tax_code), f.taxCode, maiuscolo = true, esito = Fiscale.codiceFiscale(f.taxCode)) { f = f.copy(taxCode = it.take(16)) }
                Campo(stringResource(R.string.rb_vat), f.vat, maiuscolo = true, esito = Fiscale.partitaIva(f.vat)) { f = f.copy(vat = it.take(16)) }
                Nota(stringResource(R.string.rb_fiscal_note))
            }
        }
        // Date
        item(key = "date") {
            Titolo(stringResource(R.string.rb_dates))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                f.dates.forEachIndexed { i, d ->
                    val testo = dateTesto.getOrElse(i) { "" }
                    RigaEtichetta(TIPI_DATA, d.copy(value = testo), KeyboardType.Number,
                        esito = if (testo.isBlank()) null else DateField.fromField(testo) != null,
                        onTipo = { t -> f = f.copy(dates = f.dates.cambia(i) { it.copy(type = t.type, label = t.label) }) },
                        onValore = { v -> dateTesto = dateTesto.toMutableList().also { l -> while (l.size <= i) l.add(""); l[i] = v } },
                        onTogli = { f = f.copy(dates = f.dates.togli(i)); dateTesto = dateTesto.toMutableList().also { if (i < it.size) it.removeAt(i) } },
                        segnaposto = stringResource(R.string.rb_date_hint))
                }
                Aggiungi(stringResource(if (f.dates.none { it.type == Event.TYPE_BIRTHDAY }) R.string.rb_add_birthday else R.string.rb_add_date)) {
                    f = f.copy(dates = f.dates + Labeled("", if (f.dates.none { it.type == Event.TYPE_BIRTHDAY }) Event.TYPE_BIRTHDAY else Event.TYPE_ANNIVERSARY))
                    dateTesto = dateTesto + ""
                }
            }
        }
        // Sito e profili
        item(key = "siti") {
            Titolo(stringResource(R.string.rb_sites))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                f.websites.forEachIndexed { i, w ->
                    RigaEtichetta(TIPI_SITO, w, KeyboardType.Uri,
                        onTipo = { t -> f = f.copy(websites = f.websites.cambia(i) { it.copy(type = t.type, label = t.label) }) },
                        onValore = { v -> f = f.copy(websites = f.websites.cambia(i) { it.copy(value = v) }) },
                        onTogli = { f = f.copy(websites = f.websites.togli(i)) })
                }
                Aggiungi(stringResource(R.string.rb_add_site)) { f = f.copy(websites = f.websites + Labeled("", if (f.websites.isEmpty()) Website.TYPE_HOMEPAGE else Website.TYPE_PROFILE)) }
            }
        }
        // Persone legate
        item(key = "persone") {
            Titolo(stringResource(R.string.rb_relations))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                f.relations.forEachIndexed { i, r ->
                    RigaEtichetta(TIPI_PERSONA, r, KeyboardType.Text, nome = true,
                        onTipo = { t -> f = f.copy(relations = f.relations.cambia(i) { it.copy(type = t.type, label = t.label) }) },
                        onValore = { v -> f = f.copy(relations = f.relations.cambia(i) { it.copy(value = v) }) },
                        onTogli = { f = f.copy(relations = f.relations.togli(i)) })
                }
                Aggiungi(stringResource(R.string.rb_add_relation)) { f = f.copy(relations = f.relations + Labeled("", Relation.TYPE_SPOUSE)) }
            }
        }
        // Etichette
        item(key = "etichette") {
            Titolo(stringResource(R.string.rb_labels))
            var nuova by remember { mutableStateOf("") }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (etichette + f.labels).distinct().forEach { e ->
                        val on = f.labels.any { it.equals(e, true) }
                        Pillola(e, on) { f = f.copy(labels = if (on) f.labels.filterNot { it.equals(e, true) } else f.labels + e) }
                    }
                }
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(nuova, { nuova = it.take(40) }, Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(16.dp),
                        placeholder = { Text(stringResource(R.string.rb_new_label)) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                    TextButton(onClick = { if (nuova.isNotBlank()) { f = f.copy(labels = (f.labels + nuova.trim()).distinct()); nuova = "" } }) { Text(stringResource(R.string.rb_add)) }
                }
            }
        }
        // Nota e suoneria
        item(key = "nota") {
            Titolo(stringResource(R.string.ph_note))
            OutlinedTextField(f.note, { f = f.copy(note = it.take(4000)) }, Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 90.dp),
                shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
        }
        item(key = "suoneria") {
            Titolo(stringResource(R.string.rb_ringtone))
            val nome = remember(f.ringtone) { nomeSuoneria(context, f.ringtone) }
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().satin(RoundedCornerShape(16.dp))
                .clickable {
                    val i = android.content.Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true).putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, f.ringtone?.let(Uri::parse))
                    runCatching { suoneria.launch(i) }
                }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(EuriseIcons.bell(), null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text(nome ?: stringResource(R.string.rb_ringtone_default), fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
            }
        }
        // Dove lo salvo?
        item(key = "dove") {
            Titolo(stringResource(R.string.rb_where))
            if (nuovo) Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val pref = preferito(context)
                var stella by remember { mutableStateOf(pref) }
                accounts.forEach { a ->
                    RigaAccount(a, a == scelto, a.key == stella,
                        onScegli = { scelto = a },
                        onPreferito = {
                            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_ACCOUNT, a.key).apply()
                            stella = a.key; scelto = a
                        })
                }
                Nota(stringResource(R.string.rb_where_note), Modifier)
            } else f.account?.let { a -> Column(Modifier.padding(horizontal = 16.dp)) { RigaAccount(a, true, false, {}, {}) } }
        }
        if (errore) item(key = "err") { Text(stringResource(R.string.ph_save_failed), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp)) }
    }
    avvisoChiuso?.let { a ->
        AlertDialog(
            onDismissRequest = { avvisoChiuso = null },
            title = { Text(stringResource(R.string.rb_closed_title, nomeAccount(a))) },
            text = { Text(stringResource(R.string.rb_closed_text)) },
            confirmButton = { TextButton(onClick = { avvisoChiuso = null; salva() }) { Text(stringResource(R.string.rb_closed_ok)) } },
            dismissButton = {
                TextButton(onClick = { avvisoChiuso = null; scelto = accounts.firstOrNull { !ContactForms.closed(it) } }) { Text(stringResource(R.string.rb_closed_other)) }
            },
        )
    }
}

private fun <T> List<T>.cambia(i: Int, f: (T) -> T): List<T> = mapIndexed { j, v -> if (j == i) f(v) else v }
private fun <T> List<T>.togli(i: Int): List<T> = filterIndexed { j, _ -> j != i }

/** Foto scelta → JPEG di al più 720 pixel di lato, senza i dati dello scatto (si ricodifica). */
private suspend fun riduci(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val src = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
        val bmp = android.graphics.ImageDecoder.decodeBitmap(src) { d, info, _ ->
            val lato = maxOf(info.size.width, info.size.height)
            if (lato > 720) d.setTargetSize(info.size.width * 720 / lato, info.size.height * 720 / lato)
            d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
        }
        java.io.ByteArrayOutputStream().use { out -> bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out); out.toByteArray() }
    }.getOrNull()
}

private fun nomeSuoneria(context: Context, uri: String?): String? = uri?.let { u ->
    runCatching { RingtoneManager.getRingtone(context, Uri.parse(u))?.getTitle(context) }.getOrNull()
}

/** «Murena · marco@murena.io», «Solo sul telefono», «Google · marco@gmail.com». */
@Composable
internal fun nomeAccount(a: ContactAccount): String {
    if (a.local) return stringResource(R.string.rb_acc_phone)
    val t = a.type.orEmpty().lowercase()
    val servizio = when {
        "google" in t -> "Google"
        "murena" in t || "e.foundation" in t || "eelo" in t -> "Murena"
        "bitfire" in t || "davx" in t -> "DAVx⁵"
        "nextcloud" in t -> "Nextcloud"
        "microsoft" in t || "exchange" in t || "outlook" in t -> "Microsoft"
        "samsung" in t || "osp" in t -> "Samsung"
        else -> a.type.orEmpty().substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
    return servizio + (a.name?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
}

@Composable
private fun spiegaAccount(a: ContactAccount): String = when {
    a.local -> stringResource(R.string.rb_acc_phone_d)
    ContactForms.closed(a) -> stringResource(R.string.rb_acc_closed_d)
    ContactForms.privacy(a) >= 9 -> stringResource(R.string.rb_acc_own_d)
    ContactForms.privacy(a) >= 7 -> stringResource(R.string.rb_acc_eu_d)
    else -> stringResource(R.string.rb_acc_other_d)
}

/** Una riga di «Dove lo salvo?»: tocco = questo, pressione lunga = quello di base (stellina); le tacchette a destra. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RigaAccount(a: ContactAccount, scelto: Boolean, stella: Boolean, onScegli: () -> Unit, onPreferito: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (scelto) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)
            .combinedClickable(onClick = onScegli, onLongClick = onPreferito).padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (stella) Icon(EuriseIcons.star(), null, tint = Color(0xFFB8913F), modifier = Modifier.size(14.dp).padding(end = 2.dp))
            Text(nomeAccount(a), fontSize = 14.5.sp, fontWeight = if (scelto) FontWeight.Bold else FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.rb_ticks, ContactForms.privacy(a)), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        PrivacyMeter(ContactForms.privacy(a), modifier = Modifier.padding(vertical = 4.dp))
        Text(spiegaAccount(a), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)
    }
}

@Composable
private fun Titolo(testo: String) = SectionLabel(testo, Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp))

@Composable
private fun Nota(testo: String, modifier: Modifier = Modifier.padding(horizontal = 20.dp)) =
    Text(testo, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)

@Composable
private fun Pillola(testo: String, accesa: Boolean, onClick: () -> Unit) {
    Text(
        testo, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
        color = if (accesa) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (accesa) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun Aggiungi(testo: String, onClick: () -> Unit) {
    Row(Modifier.padding(horizontal = 12.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(EuriseIcons.plus(), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(testo, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun Campo(
    etichetta: String, valore: String, nome: Boolean = false, maiuscolo: Boolean = false, esito: Fiscale.Esito? = null,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), tastiera: KeyboardType = KeyboardType.Text, onCambia: (String) -> Unit,
) {
    OutlinedTextField(
        valore, onCambia, modifier, label = { Text(etichetta) }, singleLine = true, shape = RoundedCornerShape(16.dp),
        isError = esito == Fiscale.Esito.NonValido,
        supportingText = when (esito) {
            Fiscale.Esito.Valido -> ({ Text(stringResource(R.string.rb_valid), color = Color(0xFF2E7D4F)) })
            Fiscale.Esito.NonValido -> ({ Text(stringResource(R.string.rb_invalid)) })
            else -> null
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = tastiera,
            capitalization = if (maiuscolo) KeyboardCapitalization.Characters else if (nome) KeyboardCapitalization.Words else KeyboardCapitalization.None,
        ),
    )
}

/** Un numero, un'email, una data, un sito o una persona: l'etichetta a sinistra (tocco = scegli), il campo, la ×. */
@Composable
private fun RigaEtichetta(
    tipi: List<Tipo>, v: Labeled, tastiera: KeyboardType, nome: Boolean = false, esito: Boolean? = null, segnaposto: String? = null,
    onTipo: (Tipo) -> Unit, onValore: (String) -> Unit, onTogli: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            Row(
                Modifier.width(108.dp).satin(RoundedCornerShape(14.dp)).clickable { menu = true }
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (v.label.equals(ContactForm.PEC, true)) Icon(EuriseIcons.shield(), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp).padding(end = 2.dp))
                Text(nomeDi(tipi, v), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                Icon(EuriseIcons.chevronDown(), null, modifier = Modifier.size(14.dp))
            }
            EuriseMenu(menu, { menu = false }) {
                tipi.forEach { t -> DropdownMenuItem(text = { Text(stringResource(t.nome)) }, onClick = { menu = false; onTipo(t) }) }
            }
        }
        OutlinedTextField(
            v.value, onValore, Modifier.weight(1f).padding(start = 8.dp), singleLine = true, shape = RoundedCornerShape(16.dp),
            placeholder = if (segnaposto != null) ({ Text(segnaposto) }) else null, isError = esito == false,
            keyboardOptions = KeyboardOptions(keyboardType = tastiera, capitalization = if (nome) KeyboardCapitalization.Words else KeyboardCapitalization.None),
        )
        Box(Modifier.size(40.dp).satin(CircleShape, 3.dp).clickable(onClickLabel = stringResource(R.string.rb_remove), onClick = onTogli), contentAlignment = Alignment.Center) {
            Icon(EuriseIcons.close(), stringResource(R.string.rb_remove), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

/** Un indirizzo: etichetta, via e numero, CAP, città, provincia, paese. */
@Composable
private fun Indirizzo(a: Postal, onCambia: (Postal) -> Unit, onTogli: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                val v = Labeled("", a.type, a.label)
                Row(Modifier.clip(RoundedCornerShape(14.dp)).clickable { menu = true }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(EuriseIcons.marker(), null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Text(nomeDi(TIPI_INDIRIZZO, v), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 6.dp))
                    Icon(EuriseIcons.chevronDown(), null, modifier = Modifier.size(14.dp))
                }
                EuriseMenu(menu, { menu = false }) {
                    TIPI_INDIRIZZO.forEach { t -> DropdownMenuItem(text = { Text(stringResource(t.nome)) }, onClick = { menu = false; onCambia(a.copy(type = t.type, label = t.label)) }) }
                }
            }
            Box(Modifier.weight(1f))
            Box(Modifier.size(40.dp).satin(CircleShape, 3.dp).clickable(onClickLabel = stringResource(R.string.rb_remove), onClick = onTogli), contentAlignment = Alignment.Center) {
                Icon(EuriseIcons.close(), stringResource(R.string.rb_remove), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
        val pieno = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        Campo(stringResource(R.string.rb_street), a.street, nome = true, modifier = pieno) { onCambia(a.copy(street = it, formatted = "")) }
        Row(pieno, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Campo(stringResource(R.string.rb_postcode), a.postcode, modifier = Modifier.weight(0.9f), tastiera = KeyboardType.Number) { onCambia(a.copy(postcode = it.take(10), formatted = "")) }
            Campo(stringResource(R.string.rb_city), a.city, nome = true, modifier = Modifier.weight(1.6f)) { onCambia(a.copy(city = it, formatted = "")) }
        }
        Row(pieno, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Campo(stringResource(R.string.rb_region), a.region, maiuscolo = true, modifier = Modifier.weight(0.8f)) { onCambia(a.copy(region = it.take(30), formatted = "")) }
            Campo(stringResource(R.string.rb_country), a.country, nome = true, modifier = Modifier.weight(1.6f)) { onCambia(a.copy(country = it, formatted = "")) }
        }
    }
}

/**
 * I campi della scheda che vengono dal contatto completo (tavola RubScheda): lavoro, indirizzi in campi, dati fiscali,
 * date con i giorni che mancano, sito e profili, persone legate (quelle in rubrica si aprono), etichette, suoneria e dove
 * sta il contatto. Numeri ed email restano quelli di tutta la persona (anche di WhatsApp e degli altri account).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SchedaCompleta(f: ContactForm, persone: List<eu.eurise.core.contacts.Contact>, onApri: (Long) -> Unit, onMappa: (String) -> Unit, onSito: (String) -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (f.addresses.isNotEmpty()) {
            Titolo(stringResource(R.string.rb_addresses))
            Card {
                f.addresses.forEachIndexed { i, a ->
                    if (i > 0) eu.eurise.core.designsystem.component.CardDivider()
                    RigaScheda(EuriseIcons.marker(), a.oneLine(), nomeDi(TIPI_INDIRIZZO, Labeled("", a.type, a.label))) { onMappa(a.oneLine()) }
                }
            }
        }
        if (listOf(f.company, f.department, f.jobTitle).any { it.isNotBlank() }) {
            Titolo(stringResource(R.string.rb_work))
            Card { RigaScheda(EuriseIcons.work(), f.company.ifBlank { f.jobTitle }, listOf(f.department, if (f.company.isNotBlank()) f.jobTitle else "").filter { it.isNotBlank() }.joinToString(" · "), null) }
        }
        if (f.taxCode.isNotBlank() || f.vat.isNotBlank()) {
            Titolo(stringResource(R.string.rb_fiscal))
            Card {
                fun copia(s: String) = context.getSystemService(android.content.ClipboardManager::class.java)
                    .setPrimaryClip(android.content.ClipData.newPlainText(f.fullName, s))
                if (f.taxCode.isNotBlank()) RigaScheda(EuriseIcons.document(), f.taxCode, stringResource(R.string.rb_tax_code) + esitoBreve(Fiscale.codiceFiscale(f.taxCode))) { copia(f.taxCode) }
                if (f.taxCode.isNotBlank() && f.vat.isNotBlank()) eu.eurise.core.designsystem.component.CardDivider()
                if (f.vat.isNotBlank()) RigaScheda(EuriseIcons.document(), f.vat, stringResource(R.string.rb_vat) + esitoBreve(Fiscale.partitaIva(f.vat))) { copia(f.vat) }
            }
        }
        if (f.dates.isNotEmpty()) {
            Titolo(stringResource(R.string.rb_dates))
            Card {
                f.dates.forEachIndexed { i, d ->
                    if (i > 0) eu.eurise.core.designsystem.component.CardDivider()
                    val mancano = DateField.daysUntil(d.value)
                    val sotto = nomeDi(TIPI_DATA, d) + when (mancano) {
                        null -> ""; 0 -> " · " + stringResource(R.string.rb_today); 1 -> " · " + stringResource(R.string.rb_tomorrow)
                        else -> if (mancano <= 30) " · " + stringResource(R.string.rb_in_days, mancano) else ""
                    }
                    RigaScheda(EuriseIcons.gift(), DateField.toField(d.value), sotto, null)
                }
            }
        }
        if (f.websites.isNotEmpty()) {
            Titolo(stringResource(R.string.rb_sites))
            Card {
                f.websites.forEachIndexed { i, w ->
                    if (i > 0) eu.eurise.core.designsystem.component.CardDivider()
                    RigaScheda(EuriseIcons.globe(), w.value, nomeDi(TIPI_SITO, w)) { onSito(w.value) }
                }
            }
        }
        if (f.relations.isNotEmpty()) {
            Titolo(stringResource(R.string.rb_relations))
            Card {
                f.relations.forEachIndexed { i, r ->
                    if (i > 0) eu.eurise.core.designsystem.component.CardDivider()
                    val chi = persone.firstOrNull { it.name.equals(r.value, true) }
                    RigaScheda(EuriseIcons.person(), r.value, nomeDi(TIPI_PERSONA, r) + if (chi != null) " · " + stringResource(R.string.rb_in_contacts) else "",
                        chi?.let { c -> { onApri(c.id) } })
                }
            }
        }
        if (f.labels.isNotEmpty()) {
            Titolo(stringResource(R.string.rb_labels))
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                f.labels.forEach { Pillola(it, false) {} }
            }
        }
        val suoneria = remember(f.ringtone) { nomeSuoneria(context, f.ringtone) }
        if (suoneria != null) {
            Titolo(stringResource(R.string.rb_ringtone))
            Card { RigaScheda(EuriseIcons.bell(), suoneria, "", null) }
        }
        f.account?.let { a ->
            Titolo(stringResource(R.string.rb_saved_in))
            Column(Modifier.padding(horizontal = 16.dp)) { RigaAccount(a, false, false, {}, {}) }
        }
    }
}

@Composable
private fun esitoBreve(e: Fiscale.Esito): String = when (e) {
    Fiscale.Esito.Valido -> " · " + stringResource(R.string.rb_valid)
    Fiscale.Esito.NonValido -> " · " + stringResource(R.string.rb_invalid)
    else -> ""
}

@Composable
private fun RigaScheda(icona: androidx.compose.ui.graphics.vector.ImageVector, testo: String, sotto: String, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icona, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(testo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (sotto.isNotBlank()) Text(sotto, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
