package eu.eurise.postazione.ui

import eu.eurise.core.designsystem.component.EuriseMenu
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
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
import androidx.compose.ui.graphics.luminance
import kotlin.math.roundToInt

/**
 * Un'app (o un sito) in una griglia: icona e nome; tocco apre, pressione lunga per le scelte. [dimensione] e [nomi]
 * vengono dalla griglia della pagina; il nome cresce e cala con l'icona.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TesseraApp(
    model: PostazioneModel, chiave: String, col: Colori, testo: Color, scelta: Boolean = false,
    dimensione: Dp = 52.dp, nomi: Boolean = true, gesti: Boolean = true,
    onTocco: () -> Unit = {}, onLungo: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    Column(
        (if (gesti) Modifier.combinedClickable(onClick = onTocco, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLungo() }) else Modifier)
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
            else Pallino(model.numeroDi(chiave), dimensione, col.accento)
        }
        if (nomi) NomeSotto(model.nomeDi(chiave), testo, dimensione)
    }
}

/**
 * Il pallino delle notifiche sull'angolo di un'icona (richiesta del proprietario, 8 dicembre 2026): il numero, «99+»
 * oltre. Solo con l'ascolto delle notifiche acceso; TalkBack lo legge insieme al nome.
 * Colore d'accento della suite (prova sul telefono, 8 dicembre: era rosso e il numero si tagliava). Il numero ha una
 * misura fissata sul pallino (non cresce con il carattere grande di Android) e niente margine del carattere, così sta
 * sempre dentro; il testo è chiaro o scuro secondo l'accento.
 */
@Composable
internal fun Pallino(numero: Int, dimensione: Dp, accento: Color) {
    if (numero <= 0) return
    val lato = (dimensione * 0.40f).coerceIn(18.dp, 24.dp)
    val testo = if (numero > 99) "99+" else numero.toString()
    val descrizione = androidx.compose.ui.res.pluralStringResource(R.plurals.pg_notifiche, numero, numero)
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val misura = with(dens) { (lato * 0.58f).toSp() } / dens.fontScale
    val inchiostro = if (accento.luminance() > 0.55f) Color(0xFF14181F) else Color.White
    Box(
        Modifier.offset(x = lato * 0.25f, y = -lato * 0.2f).height(lato).widthIn(min = lato)
            .background(accento, CircleShape).border(1.5.dp, Color.White, CircleShape).padding(horizontal = 4.dp)
            .semantics { contentDescription = descrizione },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            testo, color = inchiostro, maxLines = 1, softWrap = false,
            style = androidx.compose.ui.text.TextStyle(
                fontSize = misura, lineHeight = misura, fontWeight = FontWeight.Bold,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                    androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
                ),
                fontFeatureSettings = "tnum",
            ),
        )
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
private fun TesseraCartella(
    model: PostazioneModel, c: Casella.Cartella, col: Colori, d: Disposizione, testo: Color = col.inchiostro, lato: Dp = d.icona.dp,
    gesti: Boolean = true, evidenziata: Boolean = false, onTocco: () -> Unit = {}, onLungo: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val nome = c.nome.ifBlank { stringResource(R.string.pg_cartella) }
    Column(
        (if (gesti) Modifier.combinedClickable(onClick = onTocco, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLungo() }) else Modifier)
            .padding(vertical = 2.dp).semantics { contentDescription = nome },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
        Column(
            Modifier.size(lato).background(col.riquadro, RoundedCornerShape(lato * 0.3f))
                .then(if (evidenziata) Modifier.border(2.5.dp, col.accento, RoundedCornerShape(lato * 0.3f)) else Modifier).padding(lato * 0.1f),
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
        Pallino(c.chiavi.sumOf { model.numeroDi(it) }, lato, col.accento)
        }
        if (d.nomi) NomeSotto(nome, testo, lato)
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
    val d = model.disposizioni[pagina.id] ?: Disposizione()
    var misure by remember { mutableStateOf(false) }
    val colonne = if (largo) d.colonne + 2 else d.colonne

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = if (largo) 14.dp else 124.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 10.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(pagina.nome, color = suCielo, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(EuriseIcons.sliders(), stringResource(R.string.pg_griglia), Modifier.size(44.dp).clickable { misure = true }.padding(12.dp), tint = suCielo.copy(alpha = 0.8f))
            Icon(EuriseIcons.pencil(), stringResource(R.string.pg_titolo), Modifier.size(44.dp).clickable { onModifica() }.padding(12.dp), tint = suCielo.copy(alpha = 0.8f))
        }
        GrigliaCaselle(
            model, pagina.id, col, col.inchiostro, colonne, sempreIlPiu = true,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp).background(col.foglio, RoundedCornerShape(28.dp)),
            onAggiungi = onAggiungi, onGriglia = { misure = true },
        )
    }
    if (misure) MisureGriglia(model, pagina.id, onChiudi = { misure = false })
}

/**
 * La griglia di app e cartelle di una pagina a sinistra o della Home (richiesta del proprietario, 8 dicembre 2026: «le
 * icone possono essere spostate facilmente»). Tocco apre; pressione lunga e trascinamento sposta l'icona al posto di
 * un'altra, e lasciata **sopra** un'app fa una cartella con le due (sopra una cartella ci entra); pressione lunga senza
 * muoversi apre le scelte (prima, dopo, cartella, togli, griglia). Le righe scelte si dividono l'altezza; oltre, la
 * griglia scorre. Ogni icona ha il pallino delle notifiche.
 */
@Composable
internal fun GrigliaCaselle(
    model: PostazioneModel, id: String, col: Colori, testo: Color, colonne: Int, sempreIlPiu: Boolean,
    modifier: Modifier, onAggiungi: (cartella: String?) -> Unit, onGriglia: () -> Unit, onImpostazioni: (() -> Unit)? = null,
) {
    val lista = model.appPagine[id].orEmpty()
    val d = model.disposizioneDi(id)
    val cartelle = lista.filterIsInstance<Casella.Cartella>()
    var menu by remember { mutableStateOf<String?>(null) }
    var aperta by remember { mutableStateOf<String?>(null) }
    var cartellaPer by remember { mutableStateOf<String?>(null) }
    var rinomina by remember { mutableStateOf<String?>(null) }
    val cartellaNome = stringResource(R.string.pg_cartella)
    val haptic = LocalHapticFeedback.current
    // Il trascinamento: la casella presa, dove sta il dito (coordinate dello schermo), i riquadri delle caselle.
    var presa by remember { mutableStateOf<String?>(null) }
    var dito by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var origine by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val riquadri = remember(id) { HashMap<Int, androidx.compose.ui.geometry.Rect>() }
    val posti = colonne * d.righe
    // Il + resta nell'ultima casella: sulle pagine sempre, sulla Home solo se c'è posto nelle righe scelte (o è vuota).
    // Niente casella col + tra le icone (proprietario, 12 dicembre 2026): si aggiunge dal menu di un'icona (pressione
    // lunga) o, a griglia vuota, dalla scritta discreta.
    val voci: List<Casella?> = if (lista.isEmpty()) lista + null else lista
    // Letto al momento (non dalla composizione in cui è partito il gesto): dove sta il dito adesso.
    val trova: () -> Pair<Int, Boolean>? = {
        riquadri.entries.firstOrNull { (_, r) -> r.contains(dito) }?.let { (i, r) ->
            // Sopra l'icona = la fascia centrale della casella, per tutta l'altezza: il riquadro può essere tagliato
            // dallo scorrimento (centro spostato), la larghezza no. Verso i bordi la casella si sposta e basta.
            i to (kotlin.math.abs(dito.x - r.center.x) < r.width * 0.3f)
        }
    }
    // «Togli» in cima mentre si trascina (richiesta del proprietario, 8 dicembre 2026: un modo facile per togliere).
    var barraTogli by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val lascia: () -> Unit = {
        val p = presa
        val togli = p != null && barraTogli?.contains(dito) == true
        val dove = if (togli) null else trova()
        presa = null
        if (togli && p != null) model.togliCasellaDaPagina(id, p)
        else if (p != null && dove != null) {
            val bersaglio = voci.getOrNull(dove.first)
            when {
                bersaglio == null -> model.mettiInPagina(id, p, lista.size)
                bersaglio.id == p -> Unit
                dove.second && !Griglia.eCartella(p) -> model.unisciInPagina(id, p, bersaglio.id)
                else -> model.mettiInPagina(id, p, dove.first)
            }
        }
    }

    val sullaBarra = presa != null && barraTogli?.contains(dito) == true
    val sotto: Pair<Int, Boolean>? = if (presa != null && !sullaBarra) trova() else null
    val lasciaOra by androidx.compose.runtime.rememberUpdatedState(lascia)
    val aggiungiOra by androidx.compose.runtime.rememberUpdatedState(onAggiungi)

    BoxWithConstraints(modifier.onGloballyPositioned { origine = it.positionInRoot() }) {
        val nomeAlto = if (d.nomi) 22.dp else 0.dp
        val alta = ((maxHeight - 16.dp) / d.righe).coerceAtLeast(d.icona.dp + nomeAlto + 6.dp)
        val lato = d.icona.dp.coerceAtMost(maxWidth / colonne - 8.dp).coerceAtLeast(24.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState(), enabled = presa == null).padding(vertical = 8.dp)) {
            if (lista.isEmpty() && sempreIlPiu) Text(
                stringResource(R.string.pg_vuota), color = col.sotto, fontSize = 13.5.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
            voci.chunked(colonne).forEachIndexed { r, riga ->
                Row(Modifier.fillMaxWidth().height(alta)) {
                    riga.forEachIndexed { cIndice, c ->
                        val indice = r * colonne + cIndice
                        val sopra = sotto?.first == indice && presa != null && c?.id != presa
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .onGloballyPositioned { riquadri[indice] = it.boundsInRoot() }
                                .then(if (sopra && sotto?.second != true) Modifier.background(col.accento.copy(alpha = 0.10f), RoundedCornerShape(16.dp)) else Modifier)
                                .graphicsLayer { alpha = if (c != null && c.id == presa) 0.25f else 1f }
                                .pointerInput(c?.id ?: "+", indice) {
                                    gestiCasella(
                                        onTocco = {
                                            when (c) {
                                                null -> aggiungiOra(null)
                                                is Casella.App -> model.apri(c.chiave)
                                                is Casella.Cartella -> aperta = c.id
                                            }
                                        },
                                        onPresa = { punto ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (c != null) { presa = c.id; dito = (riquadri[indice]?.topLeft ?: androidx.compose.ui.geometry.Offset.Zero) + punto }
                                        },
                                        onMuovi = { delta -> if (presa != null) dito += delta },
                                        onLascia = { mosso -> if (mosso || c == null) { if (c == null) menu = "+" else lasciaOra() } else { presa = null; menu = c.id } },
                                    )
                                }
                                .semantics(mergeDescendants = true) {
                                    onClick { when (c) { null -> aggiungiOra(null); is Casella.App -> model.apri(c.chiave); is Casella.Cartella -> aperta = c.id }; true }
                                    onLongClick { menu = c?.id ?: "+"; true }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (c) {
                                null -> Text(stringResource(R.string.aggiungi_app), color = testo.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                is Casella.App -> TesseraApp(model, c.chiave, col, testo, dimensione = lato, nomi = d.nomi, gesti = false)
                                is Casella.Cartella -> TesseraCartella(model, c, col, d, testo, lato, gesti = false, evidenziata = sopra && sotto?.second == true)
                            }
                            if (sopra && sotto?.second == true && c is Casella.App) Box(
                                Modifier.size(lato + 10.dp).border(2.5.dp, col.accento, RoundedCornerShape((lato + 10.dp) * 0.3f)).align(Alignment.TopCenter),
                            )
                            EuriseMenu(menu == (c?.id ?: "+"), onDismissRequest = { menu = null }) {
                                val voce: @Composable (String, () -> Unit) -> Unit = { t, fai -> DropdownMenuItem(text = { Text(t) }, onClick = { menu = null; fai() }) }
                                when (c) {
                                    null -> voce(stringResource(R.string.aggiungi_app)) { onAggiungi(null) }
                                    is Casella.App -> {
                                        voce(stringResource(R.string.aggiungi_app) + "…") { onAggiungi(null) }
                                        voce(stringResource(R.string.b_prima)) { model.spostaInPagina(id, c.id, -1) }
                                        voce(stringResource(R.string.b_dopo)) { model.spostaInPagina(id, c.id, 1) }
                                        voce(stringResource(R.string.pg_cartella_nuova)) { cartellaPer = c.chiave }
                                        cartelle.forEach { f -> voce(stringResource(R.string.pg_in_cartella, f.nome.ifBlank { cartellaNome })) { model.inCartella(id, c.chiave, f.id) } }
                                        voce(stringResource(if (Griglia.eHome(id)) R.string.pg_togli_home else R.string.pg_togli_app)) { model.togliDaPagina(id, c.chiave) }
                                    }
                                    is Casella.Cartella -> {
                                        voce(stringResource(R.string.aggiungi_app) + "…") { onAggiungi(null) }
                                        voce(stringResource(R.string.b_prima)) { model.spostaInPagina(id, c.id, -1) }
                                        voce(stringResource(R.string.b_dopo)) { model.spostaInPagina(id, c.id, 1) }
                                        voce(stringResource(R.string.lg_rinomina)) { rinomina = c.id }
                                        voce(stringResource(R.string.pg_sciogli)) { model.sciogliCartella(id, c.id) }
                                    }
                                }
                                voce(stringResource(R.string.pg_griglia) + "…") { onGriglia() }
                                onImpostazioni?.let { voce(stringResource(R.string.impostazioni) + "…") { it() } }
                            }
                        }
                    }
                    repeat(colonne - riga.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (presa != null) {
            val testoTogli = stringResource(if (Griglia.eHome(id)) R.string.pg_togli_home else R.string.pg_togli_app)
            Row(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 12.dp).height(44.dp)
                    .onGloballyPositioned { barraTogli = it.boundsInRoot() }
                    .background(if (sullaBarra) Color(0xFFC62828) else col.pieno.copy(alpha = 0.92f), RoundedCornerShape(22.dp))
                    .semantics { contentDescription = testoTogli },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(EuriseIcons.close(), null, Modifier.size(18.dp), tint = if (sullaBarra) Color.White else col.inchiostro)
                Text(" " + testoTogli, color = if (sullaBarra) Color.White else col.inchiostro, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        // L'icona presa segue il dito, un po' più grande.
        val k = presa
        if (k != null) {
            val c = lista.firstOrNull { it.id == k }
            val dens = androidx.compose.ui.platform.LocalDensity.current
            val meta = with(dens) { (lato / 2).toPx() }
            Box(Modifier.offset { androidx.compose.ui.unit.IntOffset((dito.x - origine.x - meta).roundToInt(), (dito.y - origine.y - meta).roundToInt()) }
                .graphicsLayer { scaleX = 1.12f; scaleY = 1.12f; shadowElevation = 12f; shape = CircleShape; clip = false }) {
                when (c) {
                    is Casella.App -> if (Siti.eSito(c.chiave)) IconaSito(model.nomeDi(c.chiave), col.accento, lato, col.notte) else IconaApp(model.telefono, c.chiave, lato, col.notte)
                    is Casella.Cartella -> TesseraCartella(model, c, col, d.copy(nomi = false), testo, lato, gesti = false)
                    null -> Unit
                }
            }
        }
    }
    cartelle.firstOrNull { it.id == aperta }?.let { c ->
        CartellaAperta(model, id, c, col, d, onAggiungi = { aperta = null; onAggiungi(c.id) }, onRinomina = { rinomina = c.id }, onChiudi = { aperta = null })
    }
    cartellaPer?.let { k ->
        TestoDialog(stringResource(R.string.pg_cartella_nuova), "", onOk = { model.nuovaCartella(id, k, it) }, onChiudi = { cartellaPer = null })
    }
    cartelle.firstOrNull { it.id == rinomina }?.let { c ->
        TestoDialog(stringResource(R.string.lg_rinomina), c.nome, onOk = { model.rinominaCartella(id, c.id, it) }, onChiudi = { rinomina = null })
    }
}

/**
 * I gesti di una casella: tocco breve; pressione lunga che prende l'icona ([onPresa], punto nella casella), poi i
 * movimenti del dito ([onMuovi]) e il rilascio ([onLascia], vero se il dito si è mosso). Un dito che si muove prima della
 * pressione lunga non è preso: lo usa lo scorrimento della griglia (o delle pagine).
 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.gestiCasella(
    onTocco: () -> Unit, onPresa: (androidx.compose.ui.geometry.Offset) -> Unit,
    onMuovi: (androidx.compose.ui.geometry.Offset) -> Unit, onLascia: (Boolean) -> Unit,
) {
    awaitEachGesture {
        val giu = awaitFirstDown(requireUnconsumed = false)
        // Preso: la pressione lunga sullo spazio vuoto della Home (impostazioni) non parte sopra un'icona.
        giu.consume()
        var alzato: androidx.compose.ui.input.pointer.PointerInputChange? = null
        var lontano = false
        val fine = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val e = awaitPointerEvent()
                val c = e.changes.firstOrNull { it.id == giu.id } ?: break
                if (!c.pressed) { alzato = c; break }
                if (c.isConsumed || (c.position - giu.position).getDistance() > viewConfiguration.touchSlop) { lontano = true; break }
            }
        }
        val su = alzato
        when {
            su != null -> { su.consume(); onTocco() }
            lontano || fine != null -> Unit
            else -> {
                onPresa(giu.position)
                var mosso = 0f
                while (true) {
                    val e = awaitPointerEvent()
                    val c = e.changes.firstOrNull { it.id == giu.id } ?: break
                    if (!c.pressed) { c.consume(); break }
                    val delta = c.position - c.previousPosition
                    mosso += delta.getDistance()
                    c.consume()
                    onMuovi(delta)
                }
                onLascia(mosso > viewConfiguration.touchSlop)
            }
        }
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
                c.chiavi.map<String, String?> { it }.chunked(perRiga).forEach { riga ->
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
                                    EuriseMenu(menu == k, onDismissRequest = { menu = null }) {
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
        dismissButton = {
            Row {
                TextButton(onAggiungi) { Text(stringResource(R.string.aggiungi_app)) }
                TextButton(onRinomina) { Text(stringResource(R.string.lg_rinomina)) }
            }
        },
    )
}

/**
 * Colonne, righe, misura delle icone e nomi: la griglia dietro cambia mentre si sceglie. Vale per una pagina a sinistra
 * (righe per schermo) e per la bolla «Le mie app» (righe della bolla, da una a sei).
 */
@Composable
internal fun MisureGriglia(model: PostazioneModel, pagina: String, onChiudi: () -> Unit) {
    val d = model.disposizioneDi(pagina)
    val bolla = Griglia.piccola(pagina)
    val home = Griglia.eHome(pagina)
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
                Text(stringResource(when { home -> R.string.pg_home_aiuto; bolla -> R.string.b_mie_app_aiuto; else -> R.string.pg_griglia_aiuto }), fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onChiudi) { Text(stringResource(R.string.imp_fatto)) } },
        dismissButton = { TextButton({ model.disponi(pagina, when { home -> Disposizione.HOME; bolla -> Disposizione.BOLLA; else -> Disposizione() }) }) { Text(stringResource(R.string.pg_come_prima)) } },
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
        // Niente casella col + (12 dicembre 2026): «Aggiungi un'app» sta nel menu di ogni icona (pressione lunga).
        v
    }
    if (chiavi.isEmpty()) Text(stringResource(R.string.b_mie_app_vuota), color = col.sotto, fontSize = 13.sp, modifier = Modifier.clickable { onAggiungi() }.padding(vertical = 6.dp))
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
                                EuriseMenu(menu == k, onDismissRequest = { menu = null }) {
                                    val voce: @Composable (String, () -> Unit) -> Unit = { t, fai -> DropdownMenuItem(text = { Text(t) }, onClick = { menu = null; fai() }) }
                                    voce(stringResource(R.string.aggiungi_app) + "…") { onAggiungi() }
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
                    EuriseMenu(destinazione == false, onDismissRequest = { destinazione = null }) {
                        model.dock.filter { it.id != attiva }.forEach { c ->
                            DropdownMenuItem(text = { Text(aspetto(c).nome) }, leadingIcon = { Icon(iconaDock(c.icona), null, tint = tintaDock(c.icona)) }, onClick = {
                                model.spostaApp(scelte, categoria?.id, c.id, copia = false); scelte = emptyList(); destinazione = null
                            })
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    Box { azione(R.string.cat_copia) { destinazione = true } }
                    EuriseMenu(destinazione == true, onDismissRequest = { destinazione = null }) {
                        model.dock.filter { it.id != attiva }.forEach { c ->
                            DropdownMenuItem(text = { Text(aspetto(c).nome) }, leadingIcon = { Icon(iconaDock(c.icona), null, tint = tintaDock(c.icona)) }, onClick = {
                                model.spostaApp(scelte, categoria?.id, c.id, copia = true); scelte = emptyList(); destinazione = null
                            })
                        }
                        // Anche sulla Home, sotto le schede, e nelle pagine a sinistra.
                        DropdownMenuItem(text = { Text(stringResource(R.string.pg_home)) }, leadingIcon = { Icon(EuriseIcons.grid(), null) }, onClick = {
                            scelte.forEach { model.aggiungiAPagina(Griglia.HOME, it) }; scelte = emptyList(); destinazione = null
                        })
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

