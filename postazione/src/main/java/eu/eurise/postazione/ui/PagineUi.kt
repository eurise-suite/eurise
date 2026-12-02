package eu.eurise.postazione.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.postazione.PostazioneModel
import eu.eurise.postazione.R
import eu.eurise.postazione.data.Gruppi
import eu.eurise.postazione.data.Pagina
import eu.eurise.postazione.data.Siti
import eu.eurise.postazione.data.Webapp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.Dp
import eu.eurise.postazione.data.Casella
import eu.eurise.postazione.data.Disposizione
import eu.eurise.postazione.data.Griglia
import kotlin.math.roundToInt

/**
 * Un'app (o un sito) in una griglia: icona e nome; tocco apre, pressione lunga per le scelte. [dimensione] e [nomi]
 * vengono dalla griglia della pagina; il nome cresce e cala con l'icona.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TesseraApp(
    model: PostazioneModel, chiave: String, col: Colori, testo: Color, scelta: Boolean = false,
    dimensione: Dp = 52.dp, nomi: Boolean = true,
    onTocco: () -> Unit, onLungo: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        Modifier.combinedClickable(onClick = onTocco, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLungo() })
            .padding(vertical = 2.dp)
            .semantics { if (!nomi) contentDescription = model.nomeDi(chiave) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            if (Siti.eSito(chiave)) IconaSito(model.nomeDi(chiave), col.accento, dimensione, col.notte)
            else IconaApp(model.telefono, chiave, dimensione, col.notte)
            if (scelta) Box(
                Modifier.size(20.dp).background(col.accento, CircleShape).border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(EuriseIcons.check(), null, Modifier.size(12.dp), tint = Color.White) }
        }
        if (nomi) NomeSotto(model.nomeDi(chiave), testo, dimensione)
    }
}

@Composable
private fun NomeSotto(nome: String, testo: Color, dimensione: Dp) {
    Text(
        nome, color = testo, fontSize = (11.5f * dimensione.value / 52f).coerceIn(9.5f, 14f).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 5.dp, start = 2.dp, end = 2.dp),
    )
}

/** Una cartella nella griglia: un riquadro della misura delle icone con dentro le prime quattro app, e il suo nome. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TesseraCartella(model: PostazioneModel, c: Casella.Cartella, col: Colori, d: Disposizione, onTocco: () -> Unit, onLungo: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val lato = d.icona.dp
    val nome = c.nome.ifBlank { stringResource(R.string.pg_cartella) }
    Column(
        Modifier.combinedClickable(onClick = onTocco, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLungo() })
            .padding(vertical = 2.dp).semantics { contentDescription = nome },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.size(lato).background(col.riquadro, RoundedCornerShape(lato * 0.3f)).padding(lato * 0.1f),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            c.chiavi.take(4).chunked(2).forEach { riga ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    riga.forEach { k ->
                        if (Siti.eSito(k)) IconaSito(model.nomeDi(k), col.accento, lato * 0.36f, col.notte)
                        else IconaApp(model.telefono, k, lato * 0.36f, col.notte)
                    }
                    if (riga.size == 1) Box(Modifier.size(lato * 0.36f))
                }
            }
        }
        if (d.nomi) NomeSotto(nome, col.inchiostro, lato)
    }
}

/**
 * Una pagina a sinistra della Home: una griglia di app scelte dall'utente (richiesta del proprietario, 30 novembre 2026):
 * colonne, righe per schermo, misura delle icone e nomi a scelta (icona della griglia in alto); cartelle create dalla
 * pressione lunga su un'app. Il + aggiunge partendo dalle più usate. In alto il nome e la matita per le pagine.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PaginaUtente(
    model: PostazioneModel, pagina: Pagina, col: Colori, suCielo: Color, largo: Boolean,
    onAggiungi: (cartella: String?) -> Unit, onModifica: () -> Unit,
) {
    val lista = model.appPagine[pagina.id].orEmpty()
    val d = model.disposizioni[pagina.id] ?: Disposizione()
    val cartelle = lista.filterIsInstance<Casella.Cartella>()
    var menu by remember { mutableStateOf<String?>(null) }
    var aperta by remember { mutableStateOf<String?>(null) }
    var misure by remember { mutableStateOf(false) }
    var cartellaPer by remember { mutableStateOf<String?>(null) }
    var rinomina by remember { mutableStateOf<String?>(null) }
    val colonne = if (largo) d.colonne + 2 else d.colonne
    val cartellaNome = stringResource(R.string.pg_cartella)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = if (largo) 14.dp else 124.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 10.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(pagina.nome, color = suCielo, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(EuriseIcons.sliders(), stringResource(R.string.pg_griglia), Modifier.size(44.dp).clickable { misure = true }.padding(12.dp), tint = suCielo.copy(alpha = 0.8f))
            Icon(EuriseIcons.pencil(), stringResource(R.string.pg_titolo), Modifier.size(44.dp).clickable { onModifica() }.padding(12.dp), tint = suCielo.copy(alpha = 0.8f))
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp).background(col.foglio, RoundedCornerShape(28.dp))) {
            // Le righe scelte riempiono lo schermo; oltre, la griglia scorre.
            val alta = ((maxHeight - 24.dp) / d.righe).coerceAtLeast(d.icona.dp + 8.dp)
            LazyVerticalGrid(
                GridCells.Fixed(colonne), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
            ) {
                if (lista.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.pg_vuota), color = col.sotto, fontSize = 13.5.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
                }
                items(lista, key = { it.id }) { c ->
                    Box(Modifier.height(alta), contentAlignment = Alignment.Center) {
                        when (c) {
                            is Casella.App -> TesseraApp(
                                model, c.chiave, col, col.inchiostro, dimensione = d.icona.dp, nomi = d.nomi,
                                onTocco = { model.apri(c.chiave) }, onLungo = { menu = c.id },
                            )
                            is Casella.Cartella -> TesseraCartella(model, c, col, d, onTocco = { aperta = c.id }, onLungo = { menu = c.id })
                        }
                        DropdownMenu(menu == c.id, onDismissRequest = { menu = null }) {
                            val voce: @Composable (String, () -> Unit) -> Unit = { t, fai -> DropdownMenuItem(text = { Text(t) }, onClick = { menu = null; fai() }) }
                            voce(stringResource(R.string.b_prima)) { model.spostaInPagina(pagina.id, c.id, -1) }
                            voce(stringResource(R.string.b_dopo)) { model.spostaInPagina(pagina.id, c.id, 1) }
                            when (c) {
                                is Casella.App -> {
                                    voce(stringResource(R.string.pg_cartella_nuova)) { cartellaPer = c.chiave }
                                    cartelle.forEach { f -> voce(stringResource(R.string.pg_in_cartella, f.nome.ifBlank { cartellaNome })) { model.inCartella(pagina.id, c.chiave, f.id) } }
                                    voce(stringResource(R.string.pg_togli_app)) { model.togliDaPagina(pagina.id, c.chiave) }
                                }
                                is Casella.Cartella -> {
                                    voce(stringResource(R.string.lg_rinomina)) { rinomina = c.id }
                                    voce(stringResource(R.string.pg_sciogli)) { model.sciogliCartella(pagina.id, c.id) }
                                }
                            }
                        }
                    }
                }
                item(key = "+") {
                    Box(Modifier.height(alta), contentAlignment = Alignment.Center) {
                        Column(Modifier.clickable { onAggiungi(null) }.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(d.icona.dp).border(1.5.dp, col.accento.copy(alpha = 0.5f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(EuriseIcons.plus(), stringResource(R.string.aggiungi_app), Modifier.size(d.icona.dp * 0.42f), tint = col.accento)
                            }
                            if (d.nomi) Text(stringResource(R.string.aggiungi_app), color = col.accento, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                        }
                    }
                }
            }
        }
    }
    cartelle.firstOrNull { it.id == aperta }?.let { c ->
        CartellaAperta(model, pagina.id, c, col, d, onAggiungi = { aperta = null; onAggiungi(c.id) }, onRinomina = { rinomina = c.id }, onChiudi = { aperta = null })
    }
    if (misure) MisureGriglia(model, pagina.id, onChiudi = { misure = false })
    cartellaPer?.let { k ->
        TestoDialog(stringResource(R.string.pg_cartella_nuova), "", onOk = { model.nuovaCartella(pagina.id, k, it) }, onChiudi = { cartellaPer = null })
    }
    cartelle.firstOrNull { it.id == rinomina }?.let { c ->
        TestoDialog(stringResource(R.string.lg_rinomina), c.nome, onOk = { model.rinominaCartella(pagina.id, c.id, it) }, onChiudi = { rinomina = null })
    }
}

/**
 * Una cartella aperta: le sue app in una griglia (tocco apre, pressione lunga per spostarle, farle uscire o toglierle),
 * il + per aggiungerne e il nome da cambiare.
 */
@Composable
private fun CartellaAperta(
    model: PostazioneModel, pagina: String, c: Casella.Cartella, col: Colori, d: Disposizione,
    onAggiungi: () -> Unit, onRinomina: () -> Unit, onChiudi: () -> Unit,
) {
    var menu by remember { mutableStateOf<String?>(null) }
    val perRiga = 4
    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text(c.nome.ifBlank { stringResource(R.string.pg_cartella) }, modifier = Modifier.clickable { onRinomina() }) },
        text = {
            // Niente griglie pigre dentro un dialogo (misure intrinseche): righe semplici.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                (c.chiavi + listOf<String?>(null)).chunked(perRiga).forEach { riga ->
                    Row(Modifier.fillMaxWidth()) {
                        riga.forEach { k ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                if (k == null) {
                                    Box(Modifier.size(d.icona.dp.coerceAtMost(52.dp)).border(1.5.dp, col.accento.copy(alpha = 0.5f), CircleShape).clickable { onAggiungi() },
                                        contentAlignment = Alignment.Center) {
                                        Icon(EuriseIcons.plus(), stringResource(R.string.aggiungi_app), Modifier.size(22.dp), tint = col.accento)
                                    }
                                } else {
                                    TesseraApp(
                                        model, k, col, col.inchiostro, dimensione = d.icona.dp.coerceAtMost(52.dp), nomi = d.nomi,
                                        onTocco = { if (model.apri(k)) onChiudi() }, onLungo = { menu = k },
                                    )
                                    DropdownMenu(menu == k, onDismissRequest = { menu = null }) {
                                        val voce: @Composable (String, () -> Unit) -> Unit = { t, fai -> DropdownMenuItem(text = { Text(t) }, onClick = { menu = null; fai() }) }
                                        voce(stringResource(R.string.b_prima)) { model.spostaInCartella(pagina, c.id, k, -1) }
                                        voce(stringResource(R.string.b_dopo)) { model.spostaInCartella(pagina, c.id, k, 1) }
                                        voce(stringResource(R.string.pg_fuori)) { model.fuoriDaCartella(pagina, c.id, k) }
                                        voce(stringResource(R.string.pg_togli_app)) { model.togliDaPagina(pagina, k) }
                                    }
                                }
                            }
                        }
                        repeat(perRiga - riga.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onChiudi) { Text(stringResource(R.string.imp_fatto)) } },
        dismissButton = { TextButton(onRinomina) { Text(stringResource(R.string.lg_rinomina)) } },
    )
}

/**
 * Colonne, righe, misura delle icone e nomi: la griglia dietro cambia mentre si sceglie. Vale per una pagina a sinistra
 * (righe per schermo) e per la bolla «Le mie app» (righe della bolla, da una a sei).
 */
@Composable
internal fun MisureGriglia(model: PostazioneModel, pagina: String, onChiudi: () -> Unit) {
    val d = model.disposizioneDi(pagina)
    val bolla = Griglia.eBolla(pagina)
    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text(stringResource(R.string.pg_griglia)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val cursore: @Composable (String, Int, IntRange, Int, (Int) -> Unit) -> Unit = { t, v, r, passo, cambia ->
                    Text(t, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                    Slider(
                        v.toFloat(), { cambia(((it - r.first) / passo).roundToInt() * passo + r.first) },
                        valueRange = r.first.toFloat()..r.last.toFloat(), steps = (r.last - r.first) / passo - 1,
                    )
                }
                cursore(stringResource(R.string.pg_colonne, d.colonne), d.colonne, Disposizione.COLONNE, 1) { model.disponi(pagina, d.copy(colonne = it)) }
                cursore(stringResource(if (bolla) R.string.pg_righe_bolla else R.string.pg_righe, d.righe), d.righe,
                    if (bolla) Disposizione.RIGHE_BOLLA else Disposizione.RIGHE, 1) { model.disponi(pagina, d.copy(righe = it)) }
                cursore(stringResource(R.string.pg_icone, d.icona), d.icona, Disposizione.ICONA, 4) { model.disponi(pagina, d.copy(icona = it)) }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.pg_nomi), fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(d.nomi, onCheckedChange = { model.disponi(pagina, d.copy(nomi = it)) })
                }
                TextButton({ model.riempiConPiuUsate(pagina) }, Modifier.padding(top = 4.dp)) { Text("+ " + stringResource(R.string.pg_riempi)) }
                Text(stringResource(if (bolla) R.string.b_mie_app_aiuto else R.string.pg_griglia_aiuto), fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onChiudi) { Text(stringResource(R.string.imp_fatto)) } },
        dismissButton = { TextButton({ model.disponi(pagina, if (bolla) Disposizione.BOLLA else Disposizione()) }) { Text(stringResource(R.string.pg_come_prima)) } },
    )
}

/**
 * La bolla «Le mie app» (richiesta del proprietario, 2 dicembre 2026): le app scelte tra quelle installate, in una
 * griglia con colonne, righe e misura delle icone a scelta ([MisureGriglia]). Tocco apre; pressione lunga sposta o toglie;
 * il + apre il cassetto partendo dalle più usate. Le app in più delle righe scelte si vedono con «Tutte».
 * Nessun permesso nuovo: le app sono quelle che la Postazione elenca già.
 */
@Composable
internal fun BollaMieApp(model: PostazioneModel, id: String, col: Colori, onAggiungi: () -> Unit) {
    val d = model.disposizioneDi(id)
    val chiavi = Griglia.tutte(model.appPagine[id].orEmpty())
    var tutte by remember(id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf<String?>(null) }
    val posti = d.colonne * d.righe
    val mostrate: List<String?> = (if (tutte) chiavi else chiavi.take(posti)).let { v ->
        // Il + sta nell'ultima casella libera; con la bolla piena lo si trova aprendo «Tutte».
        if (tutte || v.size < posti) v + null else v
    }
    if (chiavi.isEmpty()) Text(stringResource(R.string.b_mie_app_vuota), color = col.sotto, fontSize = 13.sp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cella = maxWidth / d.colonne
        val lato = d.icona.dp.coerceAtMost(cella - 10.dp).coerceAtLeast(24.dp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            mostrate.chunked(d.colonne).forEach { riga ->
                Row(Modifier.fillMaxWidth()) {
                    riga.forEach { k ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            if (k == null) {
                                Column(Modifier.clickable { onAggiungi() }.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(lato).border(1.5.dp, col.accento.copy(alpha = 0.5f), CircleShape), contentAlignment = Alignment.Center) {
                                        Icon(EuriseIcons.plus(), stringResource(R.string.aggiungi_app), Modifier.size(lato * 0.42f), tint = col.accento)
                                    }
                                }
                            } else {
                                TesseraApp(
                                    model, k, col, col.inchiostro, dimensione = lato, nomi = d.nomi,
                                    onTocco = { model.apri(k) }, onLungo = { menu = k },
                                )
                                DropdownMenu(menu == k, onDismissRequest = { menu = null }) {
                                    val voce: @Composable (String, () -> Unit) -> Unit = { t, fai -> DropdownMenuItem(text = { Text(t) }, onClick = { menu = null; fai() }) }
                                    voce(stringResource(R.string.b_prima)) { model.spostaInPagina(id, k, -1) }
                                    voce(stringResource(R.string.b_dopo)) { model.spostaInPagina(id, k, 1) }
                                    voce(stringResource(R.string.b_mie_app_togli)) { model.togliDaPagina(id, k) }
                                }
                            }
                        }
                    }
                    repeat(d.colonne - riga.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
    if (chiavi.size > posti || tutte) {
        Text(
            if (tutte) stringResource(R.string.b_mie_app_meno) else stringResource(R.string.b_mie_app_tutte, chiavi.size),
            color = col.accento, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { tutte = !tutte }.padding(vertical = 4.dp),
        )
    }
}

private const val TUTTE = "*"

/**
 * La pagina a destra della Home: il cassetto per categorie. In basso la dock: A–Z a sinistra e le categorie (fino a dieci;
 * + in alto ne aggiunge una);
 * tenere premuta un'app la sceglie e se ne scelgono altre con un tocco, poi «Sposta in…», «Copia in…» o «Togli».
 * Tenere premuta una categoria la modifica (nome, icona, posto).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CassettoCategorie(model: PostazioneModel, col: Colori, giri: Int, onModifica: (String) -> Unit) {
    var attiva by rememberSaveable { mutableStateOf(model.dock.firstOrNull()?.id ?: TUTTE) }
    var scelte by remember { mutableStateOf<List<String>>(emptyList()) }
    var destinazione by remember { mutableStateOf<Boolean?>(null) } // true = copia, false = sposta
    var nuova by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(giri) { scelte = emptyList() }
    if (attiva != TUTTE && model.categoria(attiva) == null) attiva = model.dock.firstOrNull()?.id ?: TUTTE
    val categoria = model.categoria(attiva)
    val lista = if (categoria == null) model.app.map { it.chiave } else model.gruppi[attiva].orEmpty()
    val titolo = categoria?.let { aspetto(it).nome } ?: stringResource(R.string.cat_tutte)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 10.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (scelte.isEmpty()) titolo else stringResource(R.string.cat_scelte, scelte.size),
                    color = testoSu(model), fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(if (scelte.isEmpty()) R.string.cat_aiuto else R.string.cat_aiuto_scelte),
                    color = testoSu(model).copy(alpha = 0.75f), fontSize = 12.sp,
                )
            }
            if (categoria != null && scelte.isEmpty()) Icon(
                EuriseIcons.pencil(), stringResource(R.string.modifica_categoria),
                Modifier.size(44.dp).clickable { onModifica(attiva) }.padding(12.dp), tint = testoSu(model).copy(alpha = 0.8f),
            )
            if (scelte.isEmpty() && model.dock.size < Gruppi.MAX) Icon(
                EuriseIcons.plus(), stringResource(R.string.cat_nuova),
                Modifier.size(44.dp).clickable { nuova = true }.padding(12.dp), tint = testoSu(model).copy(alpha = 0.8f),
            )
            if (scelte.isNotEmpty()) Icon(
                EuriseIcons.close(), stringResource(R.string.annulla),
                Modifier.size(44.dp).clickable { scelte = emptyList() }.padding(12.dp), tint = testoSu(model),
            )
        }
        // Le app partono dal basso, vicino al pollice e alla dock (regola «Ergonomia»): la prima è in basso, le altre salgono.
        // In «Tutte», l'indice delle lettere sta dal lato della mano, con la A in basso come le app.
        val griglia = rememberLazyGridState()
        val scope = rememberCoroutineScope()
        LaunchedEffect(attiva, giri) { runCatching { griglia.scrollToItem(0) } }
        Row(Modifier.weight(1f).padding(horizontal = 10.dp).background(col.foglio, RoundedCornerShape(28.dp))) {
        val indice: @Composable () -> Unit = {
            if (categoria == null && scelte.isEmpty()) {
                val app = model.app
                IndiceLettere(app.map { it.iniziale }.distinct(), col, dalBasso = true, Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) { l ->
                    val i = app.indexOfFirst { it.iniziale == l }
                    if (i >= 0) scope.launch { griglia.scrollToItem(i) }
                }
            }
        }
        if (model.mancino) indice()
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.weight(1f).fillMaxHeight(), state = griglia,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Bottom),
            reverseLayout = true,
        ) {
            if (lista.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.gruppo_vuoto), color = col.sotto, fontSize = 13.5.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            }
            items(lista, key = { it }) { chiave ->
                val scelta = chiave in scelte
                TesseraApp(
                    model, chiave, col, col.inchiostro, scelta,
                    onTocco = {
                        if (scelte.isNotEmpty()) scelte = if (scelta) scelte - chiave else scelte + chiave else model.apri(chiave)
                    },
                    onLungo = { scelte = if (scelta) scelte - chiave else scelte + chiave },
                )
            }
        }
        if (!model.mancino) indice()
        }
        if (scelte.isNotEmpty()) {
            // Le azioni sulle app scelte, sotto il pollice.
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 8.dp).fillMaxWidth().height(52.dp).background(col.barra, RoundedCornerShape(20.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val azione: @Composable (Int, () -> Unit) -> Unit = { testo, fai ->
                    Box(Modifier.fillMaxWidth().height(52.dp).clickable { fai() }, contentAlignment = Alignment.Center) {
                        Text(stringResource(testo), color = col.accento, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(Modifier.weight(1f)) {
                    Box { azione(R.string.cat_sposta) { destinazione = false } }
                    DropdownMenu(destinazione == false, onDismissRequest = { destinazione = null }) {
                        model.dock.filter { it.id != attiva }.forEach { c ->
                            DropdownMenuItem(text = { Text(aspetto(c).nome) }, leadingIcon = { Icon(iconaDock(c.icona), null, tint = tintaDock(c.icona)) }, onClick = {
                                model.spostaApp(scelte, categoria?.id, c.id, copia = false); scelte = emptyList(); destinazione = null
                            })
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    Box { azione(R.string.cat_copia) { destinazione = true } }
                    DropdownMenu(destinazione == true, onDismissRequest = { destinazione = null }) {
                        model.dock.filter { it.id != attiva }.forEach { c ->
                            DropdownMenuItem(text = { Text(aspetto(c).nome) }, leadingIcon = { Icon(iconaDock(c.icona), null, tint = tintaDock(c.icona)) }, onClick = {
                                model.spostaApp(scelte, categoria?.id, c.id, copia = true); scelte = emptyList(); destinazione = null
                            })
                        }
                        // Anche nelle pagine a sinistra della Home.
                        model.pagine.forEach { p ->
                            DropdownMenuItem(text = { Text(p.nome) }, leadingIcon = { Icon(EuriseIcons.chevronLeft(), null) }, onClick = {
                                scelte.forEach { model.aggiungiAPagina(p.id, it) }; scelte = emptyList(); destinazione = null
                            })
                        }
                    }
                }
                if (categoria != null) Box(Modifier.weight(1f)) {
                    Box { azione(R.string.togli) { model.togliApp(scelte, attiva); scelte = emptyList() } }
                } else if (scelte.all { Webapp.eWebapp(it) }) Box(Modifier.weight(1f)) {
                    // In A–Z si tolgono solo le webapp: restano nel browser che le ha create.
                    Box { azione(R.string.webapp_togli) { model.togliWebapp(scelte); scelte = emptyList() } }
                }
            }
        }
        // La dock delle categorie (richiesta del proprietario, 30 novembre 2026): nove posti di base, tutti visibili senza
        // scorrere; il primo a sinistra (icona a griglia) apre tutte le app dalla A alla Z. I posti si dividono la larghezza, anche con dieci categorie.
        val voci = listOf(TUTTE) + model.dock.map { it.id }
        val tutteNome = stringResource(R.string.cat_tutte)
        val direzione = if (model.mancino) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides direzione) {
        Row(
            Modifier.restaNellaFila().padding(start = 8.dp, end = 8.dp, bottom = 12.dp, top = 4.dp).fillMaxWidth().height(AltezzaDock)
                .background(col.barra, RoundedCornerShape(26.dp)).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            voci.forEach { id ->
                val c = model.categoria(id)
                val sel = id == attiva
                Column(
                    Modifier.weight(1f).fillMaxHeight().combinedClickable(
                        onClick = { attiva = id; scelte = emptyList() },
                        onLongClick = { if (c != null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onModifica(id) } },
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    // Solo icone, senza scritte (28 novembre): il nome lo legge TalkBack.
                    Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
                        if (c != null) {
                            val a = aspetto(c)
                            Icon(a.icona, a.nome, Modifier.size(if (sel) 26.dp else 24.dp), tint = if (col.notte) Color(0xFFE9EBEE) else a.tinta)
                        } else {
                            // Tutte le app: un'icona, non più la scritta «A–Z» (richiesta del proprietario, 30 novembre 2026).
                            Icon(EuriseIcons.grid(), tutteNome, Modifier.size(if (sel) 26.dp else 24.dp), tint = if (sel) col.inchiostro else col.sotto)
                        }
                    }
                    Box(Modifier.padding(top = 3.dp).width(16.dp).height(2.5.dp).background(if (sel) col.accento else Color.Transparent, RoundedCornerShape(2.dp)))
                }
            }
        }
        }
    }
    if (nuova) TestoDialog(stringResource(R.string.cat_nuova), "", onOk = { n ->
        if (n.isNotBlank()) model.nuovaCategoria(n, "star")?.let { id -> attiva = id; onModifica(id) }
    }, onChiudi = { nuova = false })
}

/** Il testo sopra il cielo, dove non c'è il foglio. */
@Composable
private fun testoSu(model: PostazioneModel): Color = testoSulCielo(model.cielo)

/**
 * L'indice delle lettere accanto a un elenco alfabetico, dal lato della mano: si tocca una lettera o si scorre con il
 * dito lungo la fila, e l'elenco salta alla prima app con quell'iniziale. Con [dalBasso] la A sta in basso, come le app
 * che partono dal basso.
 */
@Composable
internal fun IndiceLettere(lettere: List<Char>, col: Colori, dalBasso: Boolean, modifier: Modifier = Modifier, onLettera: (Char) -> Unit) {
    if (lettere.size < 2) return
    val ordine = if (dalBasso) lettere.reversed() else lettere
    var altezza by remember { mutableIntStateOf(1) }
    var attuale by remember { mutableStateOf<Char?>(null) }
    val haptic = LocalHapticFeedback.current
    val salta by androidx.compose.runtime.rememberUpdatedState(onLettera)
    val scegli: (Float) -> Unit = { y ->
        val l = ordine[(y / altezza * ordine.size).toInt().coerceIn(0, ordine.lastIndex)]
        if (l != attuale) { attuale = l; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); salta(l) }
    }
    Column(
        modifier.fillMaxHeight().width(30.dp).background(col.riquadro, RoundedCornerShape(15.dp))
            .onSizeChanged { altezza = it.height.coerceAtLeast(1) }
            .pointerInput(ordine) {
                awaitEachGesture {
                    val giu = awaitFirstDown()
                    giu.consume(); scegli(giu.position.y)
                    while (true) {
                        val e = awaitPointerEvent()
                        val c = e.changes.firstOrNull { it.id == giu.id } ?: break
                        if (!c.pressed) break
                        c.consume(); scegli(c.position.y)
                    }
                    attuale = null
                }
            }
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ordine.forEach { l ->
            Text(
                l.toString(), color = if (l == attuale) col.inchiostro else col.accento,
                fontSize = if (l == attuale) 14.sp else 11.5.sp, fontWeight = if (l == attuale) FontWeight.Bold else FontWeight.SemiBold,
            )
        }
    }
}

