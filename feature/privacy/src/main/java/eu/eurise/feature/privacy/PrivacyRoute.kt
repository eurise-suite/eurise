package eu.eurise.feature.privacy

import eu.eurise.core.designsystem.component.RoundButton
import eu.eurise.core.designsystem.component.ScreenTitle

import eu.eurise.core.designsystem.component.ground
import eu.eurise.core.designsystem.component.satin
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import eu.eurise.core.designsystem.component.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.eurise.core.cloud.CloudAccounts
import eu.eurise.core.cloud.CloudKind
import eu.eurise.core.cloud.CloudSync
import eu.eurise.core.data.alfred.AlfredMemory
import eu.eurise.core.data.docs.DocReading
import eu.eurise.core.designsystem.component.DataOut
import eu.eurise.core.designsystem.component.Jurisdiction
import eu.eurise.core.designsystem.component.PrivacyMeter
import eu.eurise.core.designsystem.component.SectionLabel
import eu.eurise.core.designsystem.component.privacyScore
import eu.eurise.core.designsystem.component.where
import eu.eurise.core.designsystem.component.titleRes
import eu.eurise.core.designsystem.component.score
import eu.eurise.core.designsystem.component.detailRes
import eu.eurise.core.designsystem.component.ServiceStates
import eu.eurise.core.designsystem.component.ServiceConsentSheet
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.suite.NetworkExit
import eu.eurise.core.suite.NetworkShield
import eu.eurise.core.suite.VpnProvider
import eu.eurise.core.suite.PrivacyCenter
import eu.eurise.core.suite.PrivacyEvent
import eu.eurise.core.suite.PrivacyService
import eu.eurise.core.suite.AppHubContract
import eu.eurise.core.suite.ServiceEvent
import eu.eurise.core.suite.ServiceLog
import eu.eurise.core.suite.SuiteAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/**
 * Traduzione di Leggi: un file uguale per tutti (8), da un archivio negli Stati Uniti (−1) gestito da Google per conto di
 * Mozilla: Google può collegare l'indirizzo di rete al resto del traffico che riceve (−1). Esce solo la coppia di lingue,
 * una volta per lingua. Criteri del 14 novembre; con la rete nascosta sale (Tor +2).
 */
private fun translateScore(hiddenIp: Int = 0) = privacyScore(DataOut.Anonymous, Jurisdiction.US, hiddenIp = hiddenIp, linkable = true)

/**
 * Voce: file uguali per tutti da Hugging Face (USA) e dalle Releases di GitHub (USA, Microsoft, che può collegare
 * l'indirizzo ad altri dati): vale il caso peggiore dei due, come la Traduzione.
 */
private fun voiceScore(hiddenIp: Int = 0) = privacyScore(DataOut.Anonymous, Jurisdiction.US, hiddenIp = hiddenIp, linkable = true)

/** L'etichetta delle tacchette guadagnate: «+2 Proton VPN», «+2 Tor». */
@Composable
private fun NetworkExit.label(): String? = when {
    bonus == 0 -> null
    kind == NetworkShield.Tor -> stringResource(R.string.pv_boost_tor)
    else -> stringResource(R.string.pv_boost_vpn, bonus, vpn?.name ?: "VPN")
}

/** La sigla della sede di una VPN, come per gli altri servizi. */
private fun VpnProvider.jurisdiction() = when {
    operations == "CH" -> Jurisdiction.CH
    european -> Jurisdiction.EU
    country == "GB" -> Jurisdiction.UK
    country == "US" -> Jurisdiction.US
    else -> Jurisdiction.Other
}

/** Una riga della VPN: cosa le dà o le toglie fiducia, in parole. */
@Composable
private fun VpnProvider.facts(): String = listOf(
    stringResource(if (verifiedNoLogs) (if (publicReport) R.string.pv_vpn_audit_public else R.string.pv_vpn_audit_private) else R.string.pv_vpn_audit_none),
    stringResource(if (openSourceApps) R.string.pv_vpn_open else R.string.pv_vpn_closed),
    stringResource(if (anonymousAccount) R.string.pv_vpn_anon else R.string.pv_vpn_email),
    when {
        operations != country && european -> stringResource(R.string.pv_vpn_split, country, operations)
        european -> stringResource(R.string.pv_vpn_europe, country)
        else -> stringResource(R.string.pv_vpn_outside, country)
    },
).joinToString(" · ")

private class Permission(val title: Int, val detail: Int)

private fun Context.activePermissions(): List<Permission> = buildList {
    fun has(name: String) = checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED
    if (has(Manifest.permission.READ_CALENDAR)) add(Permission(R.string.pv_p_calendar, R.string.pv_p_calendar_d))
    if (has(Manifest.permission.READ_CONTACTS)) add(Permission(R.string.pv_p_contacts, R.string.pv_p_contacts_d))
    if (has(Manifest.permission.ACCESS_COARSE_LOCATION)) add(Permission(R.string.pv_p_location, R.string.pv_p_location_d))
    if (has(Manifest.permission.READ_CALL_LOG)) add(Permission(R.string.pv_p_calls, R.string.pv_p_calls_d))
    if (has(Manifest.permission.CAMERA)) add(Permission(R.string.pv_p_camera, R.string.pv_p_camera_d))
    if (has(Manifest.permission.CALL_PHONE)) add(Permission(R.string.pv_p_call_phone, R.string.pv_p_call_phone_d))
    if (android.os.Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()) add(Permission(R.string.pv_p_files, R.string.pv_p_files_d))
    if (getSystemService(android.app.NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true) {
        add(Permission(R.string.pv_p_dnd, R.string.pv_p_dnd_d))
    }
}

private fun Context.openAppSettings() {
    runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).satin(RoundedCornerShape(18.dp)).padding(horizontal = 14.dp)) { content() }
}

@Composable
private fun Line() = HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))

@Composable
private fun TwoLines(
    title: String, detail: String?, modifier: Modifier = Modifier, score: Int? = null, where: Jurisdiction? = null,
    boost: Int = 0, boostLabel: String? = null,
) {
    Column(modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, fontSize = 15.sp)
        detail?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        score?.let { PrivacyMeter(it, where, Modifier.padding(top = 4.dp), boost, boostLabel) }
    }
}

/** Password o Galleria con i suoi servizi ([AppHubContract]) e il suo registro. */
private class AppServices(val pkg: String, val name: Int, val services: List<AppHubContract.Service>, val log: List<ServiceEvent>)

/** Le app separate che rispondono; quelle che mancano (o sono di una versione che non lo sa fare) restano fuori. */
private fun loadApps(context: Context): List<AppServices> {
    val debug = SuiteAccess.isDebug(context)
    return listOf(
        AppHubContract.passwordPackage(debug) to R.string.pv_password,
        AppHubContract.galleryPackage(debug) to R.string.pv_gallery,
        AppHubContract.postazionePackage(debug) to R.string.pv_postazione,
    )
        .mapNotNull { (pkg, name) -> AppHubContract.services(context, pkg)?.let { (list, log) -> AppServices(pkg, name, list, ServiceLog.parse(log)) } }
}

private fun jurisdiction(name: String) = Jurisdiction.entries.firstOrNull { it.name == name } ?: Jurisdiction.EU

/** Un numero che cresce ogni volta che la schermata torna davanti: dopo l'altra app si rileggono i servizi. */
@Composable
private fun resumeTick(): Int {
    var tick by remember { mutableStateOf(0) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event -> if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) tick++ }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return tick
}

@Composable
fun PrivacyRoute(onBack: () -> Unit) {
    var showLog by remember { mutableStateOf(false) }
    var showDati by remember { mutableStateOf(false) }
    BackHandler { if (showLog) showLog = false else if (showDati) showDati = false else onBack() }
    when {
        showLog -> LogScreen { showLog = false }
        showDati -> DatiPersonaliScreen { showDati = false }
        else -> Overview(onBack, onLog = { showLog = true }, onDati = { showDati = true })
    }
}

@Composable
private fun Overview(onBack: () -> Unit, onLog: () -> Unit, onDati: () -> Unit) {
    val context = LocalContext.current
    val cloud = remember { CloudSync.get(context.applicationContext) }
    val settings by cloud.settings.collectAsStateWithLifecycle()
    val accounts by CloudAccounts.get(context).accounts.collectAsStateWithLifecycle()
    val states = remember { mutableStateMapOf<PrivacyService, Boolean>() }
    val loaded by produceState(false, ServiceStates.version) {
        withContext(Dispatchers.IO) { PrivacyService.entries.forEach { states[it] = PrivacyCenter.allowed(it) } }
        value = true
    }
    var asking by remember { mutableStateOf<PrivacyService?>(null) }
    var shieldTick by remember { mutableStateOf(0) }
    val shield by produceState(NetworkExit.DIRECT, shieldTick) { value = withContext(Dispatchers.IO) { NetworkExit.current(context) } }
    var picking by remember { mutableStateOf(false) }
    val choices by produceState(emptyList<NetworkExit>(), shieldTick) { value = withContext(Dispatchers.IO) { NetworkExit.choices(context) } }
    val notesAccount = accounts.firstOrNull { it.id == settings.notesAccount }?.takeIf { settings.notesEnabled }
    val notesPlace = notesAccount?.let { if (it.kind == CloudKind.Murena) "Murena" else it.name }
    var appsTick by remember { mutableStateOf(0) }
    val resumed = resumeTick()
    val apps by produceState(emptyList<AppServices>(), appsTick, resumed) { value = withContext(Dispatchers.IO) { loadApps(context) } }
    // Le letture della Postazione restano sul telefono (non ha la rete): non sono servizi esterni accesi.
    val on = states.count { it.value } + apps.filter { it.name != R.string.pv_postazione }.sumOf { a -> a.services.count { it.on } }

    LazyColumn(Modifier.fillMaxSize().ground(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "head") {
            eu.eurise.core.designsystem.component.ScreenTitle(
                stringResource(R.string.pv_title), null, Modifier.statusBarsPadding().padding(top = 8.dp, bottom = 4.dp), large = true,
                leading = { eu.eurise.core.designsystem.component.RoundButton(EuriseIcons.chevronLeft(), stringResource(R.string.pv_back), onClick = onBack) },
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.size(48.dp).satin(CircleShape, 3.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(EuriseIcons.shield(), null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(24.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(if (on == 0 && notesPlace == null) R.string.pv_head_none else R.string.pv_head), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    val sync = notesPlace?.let { stringResource(R.string.pv_head_sync, it) }.orEmpty()
                    if (loaded) Text(sync + pluralStringResource(R.plurals.pv_head_services, on, on), fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
        item(key = "dati") {
            // «Togli dati personali» (19 dicembre 2026): cosa cercano Galleria, Chat e Office prima di condividere.
            Card {
                TwoLines(stringResource(R.string.dp_title), stringResource(R.string.dp_entry), Modifier.fillMaxWidth().clickable(onClick = onDati))
            }
        }
        item(key = "network") {
            SectionLabel(stringResource(R.string.pv_network))
            Card {
                val vpn = shield.vpn
                when {
                    shield.kind == NetworkShield.None -> TwoLines(stringResource(R.string.pv_net_direct), stringResource(R.string.pv_net_direct_d))
                    shield.kind == NetworkShield.Tor -> TwoLines(stringResource(R.string.pv_net_tor), stringResource(R.string.pv_net_tor_d))
                    vpn != null -> TwoLines(
                        stringResource(R.string.pv_net_vpn_named, vpn.name, shield.bonus), stringResource(R.string.pv_net_vpn_named_d, vpn.facts()),
                        score = vpn.score, where = vpn.jurisdiction(),
                    )
                    else -> TwoLines(stringResource(R.string.pv_net_vpn_unknown), stringResource(R.string.pv_net_vpn_unknown_d))
                }
                // Android non dice di chi è la VPN: se ce n'è più d'una, o la suite sbaglia, la persona la indica.
                if (shield.kind != NetworkShield.None) {
                    Line()
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { picking = !picking }, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.pv_net_which), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                    if (picking) (choices + listOf<NetworkExit?>(null)).forEach { option ->
                        Line()
                        val title = when {
                            option == null -> stringResource(R.string.pv_net_auto)
                            option.kind == NetworkShield.Tor -> stringResource(R.string.pv_net_tor)
                            option.vpn != null -> option.vpn!!.name
                            else -> stringResource(R.string.pv_net_vpn_unknown)
                        }
                        Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).clickable {
                            NetworkExit.choose(context, option); picking = false; shieldTick++
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Text(title, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            option?.vpn?.let { PrivacyMeter(it.score, it.jurisdiction()) }
                        }
                    }
                }
            }
            Text(
                stringResource(R.string.pv_vpn_note), fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
        }
        item(key = "where") {
            SectionLabel(stringResource(R.string.pv_where))
            Card {
                val phone = stringResource(R.string.pv_phone)
                listOf(
                    R.string.pv_data_notes to (notesPlace?.let { stringResource(R.string.pv_phone_and, it) } ?: phone),
                    R.string.pv_data_tasks to (notesPlace?.takeIf { settings.tasksEnabled }?.let { stringResource(R.string.pv_phone_and, it) } ?: phone),
                    R.string.pv_data_calendar to stringResource(R.string.pv_system),
                    R.string.pv_data_medicines to phone,
                    R.string.pv_data_links to phone,
                ).forEachIndexed { i, (name, place) ->
                    if (i > 0) Line()
                    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(name), fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(place, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Line()
                AlfredMemoryRows(resumed)
            }
        }
        item(key = "services") {
            SectionLabel(stringResource(R.string.pv_services))
            Card {
                PrivacyService.entries.forEachIndexed { i, service ->
                    if (i > 0) Line()
                    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
                        val score = service.score(shield.bonus)
                        TwoLines(
                            stringResource(service.titleRes()), stringResource(service.detailRes()), Modifier.weight(1f).padding(end = 8.dp),
                            score, service.where(), score - service.score(), shield.label(),
                        )
                        Switch(states[service] == true, enabled = loaded, onCheckedChange = { value ->
                            if (value) asking = service else { states[service] = false; ServiceStates.set(service, false) }
                        })
                    }
                }
            }
            Text(
                stringResource(R.string.pv_meter_note), fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
        }
        item(key = "others") {
            SectionLabel(stringResource(R.string.pv_other_apps))
            Card {
                // Password, Galleria e Postazione: i loro servizi uno per uno, spenti anche da qui senza conferme; accenderli porta
                // nell'app, dove ci sono la spiegazione e il collegamento. Se l'app non risponde resta la riga di prima.
                listOf(
                    R.string.pv_gallery to R.string.pv_gallery_d, R.string.pv_password to R.string.pv_password_d,
                    R.string.pv_postazione to R.string.pv_postazione_d,
                ).forEach { (name, detail) ->
                    val app = apps.firstOrNull { it.name == name }
                    if (app == null) TwoLines(stringResource(name), stringResource(detail))
                    else {
                        Text(stringResource(name), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
                        app.services.forEachIndexed { i, s ->
                            if (i > 0) Line()
                            Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
                                TwoLines(s.title, s.detail, Modifier.weight(1f).padding(end = 8.dp), s.score, jurisdiction(s.where))
                                Switch(s.on, onCheckedChange = { value ->
                                    if (value) AppHubContract.openIntent(context, app.pkg, AppHubContract.PAGE_PRIVACY)?.let { runCatching { context.startActivity(it) } }
                                    else { AppHubContract.disable(context, app.pkg, s.id); appsTick++ }
                                })
                            }
                        }
                    }
                    Line()
                }
                TwoLines(stringResource(R.string.pv_keyboard), stringResource(R.string.pv_keyboard_d), score = 10, where = Jurisdiction.Phone)
                Line()
                TwoLines(
                    stringResource(R.string.pv_voice), stringResource(R.string.pv_voice_d), score = voiceScore(shield.bonus),
                    where = Jurisdiction.US, boost = voiceScore(shield.bonus) - voiceScore(),
                    boostLabel = shield.label(),
                )
                Line()
                TwoLines(
                    stringResource(R.string.pv_translate), stringResource(R.string.pv_translate_d), score = translateScore(shield.bonus),
                    where = Jurisdiction.US, boost = translateScore(shield.bonus) - translateScore(),
                    boostLabel = shield.label(),
                )
                Line()
                // Lettura dei documenti: analisi dei contenuti, tutta sul telefono. Si accende dallo Scanner (con la
                // spiegazione), si spegne anche da qui senza conferme.
                var reading by remember { mutableStateOf(DocReading.enabled(context)) }
                Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
                    TwoLines(stringResource(R.string.pv_read), stringResource(if (reading) R.string.pv_read_on else R.string.pv_read_off), Modifier.weight(1f).padding(end = 8.dp), 10, Jurisdiction.Phone)
                    Switch(reading, enabled = reading, onCheckedChange = { if (!it) { reading = false; DocReading.set(context, enabled = false) } })
                }
            }
        }
        item(key = "log") {
            Spacer8()
            Card {
                Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClick = onLog), verticalAlignment = Alignment.CenterVertically) {
                    TwoLines(stringResource(R.string.pv_log), stringResource(R.string.pv_log_d), Modifier.weight(1f))
                    Icon(EuriseIcons.chevronRight(), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    asking?.let { service ->
        ServiceConsentSheet(service, shield.bonus, onDismiss = { asking = null }, onAccept = { states[service] = true; asking = null })
    }
}

@Composable
private fun Spacer8() = Column(Modifier.height(2.dp)) {}

/**
 * «Ciò che Alfred ricorda» tra i dati del telefono (ALFRED.md, punto 5): quante voci, e toccando ognuna per intero, con
 * la × per dimenticarla e «Dimentica tutto» (secondo tocco di conferma). Qui si vedono anche le abitudini non ancora
 * certe (canale usato meno di 3 volte), che Alfred tiene ma non usa ancora. L'interruttore spegne senza conferme; si
 * riaccende da Alfred › Cervello, dove c'è la spiegazione.
 */
@Composable
private fun AlfredMemoryRows(resumed: Int) {
    val context = LocalContext.current
    val memory = remember { AlfredMemory(context) }
    var tick by remember { mutableStateOf(0) }
    val state by produceState<Pair<Boolean, List<AlfredMemory.Fact>>?>(null, tick, resumed) {
        value = withContext(Dispatchers.IO) { memory.enabled to memory.all().sortedByDescending { it.since } }
    }
    val (enabled, facts) = state ?: return
    var open by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    val day = remember { java.time.format.DateTimeFormatter.ofPattern("d MMMM", java.util.Locale.ITALIAN) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).clickable(enabled = facts.isNotEmpty()) { open = !open; sure = false },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TwoLines(
            stringResource(R.string.pv_alfred),
            if (enabled) pluralStringResource(R.plurals.pv_alfred_on, facts.size, facts.size)
            else if (facts.isEmpty()) stringResource(R.string.pv_alfred_off) else pluralStringResource(R.plurals.pv_alfred_off_kept, facts.size, facts.size),
            Modifier.weight(1f).padding(end = 8.dp), 10, Jurisdiction.Phone,
        )
        Switch(enabled, enabled = enabled, onCheckedChange = { if (!it) { memory.enabled = false; tick++ } })
    }
    if (!open || facts.isEmpty()) return
    facts.forEach { f ->
        Line()
        Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val text = when (f.kind) {
                AlfredMemory.Kind.Person -> stringResource(R.string.pv_alfred_person, f.key.replaceFirstChar { it.uppercase() }, f.value)
                AlfredMemory.Kind.Channel -> stringResource(
                    if (f.count >= 3) R.string.pv_alfred_channel else R.string.pv_alfred_channel_unsure,
                    f.key.split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } },
                    if (f.value == "Sms") "SMS" else f.value,
                )
                AlfredMemory.Kind.Said -> f.value
                AlfredMemory.Kind.Word -> stringResource(R.string.pv_alfred_word, f.key, f.value)
            }
            TwoLines(text, stringResource(R.string.pv_alfred_since, f.since.format(day)), Modifier.weight(1f))
            IconButton(onClick = { memory.forget(f.id); tick++ }) {
                Icon(EuriseIcons.close(), stringResource(R.string.pv_alfred_forget_one), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
    Line()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { if (sure) { memory.forgetAll(); sure = false; open = false; tick++ } else sure = true },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(if (sure) R.string.pv_alfred_forget_sure else R.string.pv_alfred_forget),
            fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun LogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cloud = remember { CloudSync.get(context.applicationContext) }
    val syncEvents by cloud.events.collectAsStateWithLifecycle()
    val events by produceState(emptyList<PrivacyEvent>()) { value = withContext(Dispatchers.IO) { PrivacyCenter.events() } }
    val apps by produceState(emptyList<AppServices>()) { value = withContext(Dispatchers.IO) { loadApps(context) } }
    val permissions = remember { context.activePermissions() }
    val format = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    LazyColumn(Modifier.fillMaxSize().ground(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "head") {
            eu.eurise.core.designsystem.component.ScreenTitle(
                stringResource(R.string.pv_log), null, Modifier.statusBarsPadding().padding(top = 8.dp, bottom = 4.dp),
                leading = { eu.eurise.core.designsystem.component.RoundButton(EuriseIcons.chevronLeft(), stringResource(R.string.pv_back), onClick = onBack) },
            )
            Text(stringResource(R.string.pv_log_intro), fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp))
        }
        item(key = "permissions") {
            SectionLabel(stringResource(R.string.pv_permissions))
            Card {
                permissions.forEachIndexed { i, p ->
                    if (i > 0) Line()
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { context.openAppSettings() }, verticalAlignment = Alignment.CenterVertically) {
                        TwoLines(stringResource(p.title), stringResource(p.detail), Modifier.weight(1f))
                        Text(stringResource(R.string.pv_manage), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item(key = "log") {
            SectionLabel(stringResource(R.string.pv_log))
            Card {
                val appEvents = apps.flatMap { a -> a.log.map { a to it } }
                if (events.isEmpty() && syncEvents.isEmpty() && appEvents.isEmpty()) TwoLines(stringResource(R.string.pv_log_empty), null)
                val rows: List<Pair<Long, String>> = events.map { e ->
                    e.time to (if (e.count > 1) stringResource(R.string.pv_log_count, stringResource(e.service.titleRes()), e.count) else stringResource(e.service.titleRes()))
                } + syncEvents.map { it.time to it.text } + appEvents.map { (a, e) ->
                    // Password e Galleria tengono il loro registro: qui si legge con il nome dell'app davanti.
                    val title = stringResource(a.name) + " · " + (a.services.firstOrNull { it.id == e.id }?.title ?: e.id)
                    e.time to (if (e.count > 1) stringResource(R.string.pv_log_count, title, e.count) else title)
                }
                rows.sortedByDescending { it.first }.take(100).forEachIndexed { i, (time, text) ->
                    if (i > 0) Line()
                    TwoLines(text, format.format(Date(time)))
                }
            }
        }
    }
}
