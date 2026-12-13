package eu.eurise.postazione.ui

import androidx.compose.ui.draw.shadow
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import eu.eurise.core.designsystem.component.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.postazione.PostazioneModel
import eu.eurise.postazione.R
import eu.eurise.postazione.data.Avviso
import eu.eurise.postazione.data.Bolla
import eu.eurise.postazione.data.Liberi
import eu.eurise.postazione.data.Griglia
import eu.eurise.postazione.data.Linguetta
import eu.eurise.postazione.data.Misura
import eu.eurise.postazione.data.Pagine
import eu.eurise.postazione.data.Scheda
import eu.eurise.postazione.data.Tipo
import eu.eurise.postazione.data.TipoBolla
import kotlinx.coroutines.launch
import java.time.ZoneId
import kotlin.math.roundToInt

/** Quante righe mostra una bolla: le misure alte e larghe di più. */
private fun quante(m: Misura) = when (m) { Misura.Piccola -> 1; Misura.Media -> 3; Misura.Larga -> 3; Misura.Grande -> 6 }

@androidx.annotation.StringRes
internal fun nomeBolla(t: TipoBolla): Int = when (t) {
    TipoBolla.Prossimo -> R.string.b_prossimo; TipoBolla.Cercato -> R.string.b_cercato; TipoBolla.Rispondere -> R.string.b_rispondere
    TipoBolla.DaFare -> R.string.b_dafare; TipoBolla.Farmaci -> R.string.b_farmaci; TipoBolla.Meteo -> R.string.b_meteo
    TipoBolla.Ascolto -> R.string.b_ascolto; TipoBolla.Notizie -> R.string.b_notizie; TipoBolla.Oroscopo -> R.string.b_oroscopo
    TipoBolla.Preferiti -> R.string.b_preferiti; TipoBolla.MieApp -> R.string.b_mie_app; TipoBolla.Auto -> R.string.b_auto
    TipoBolla.Documenti -> R.string.b_documenti; TipoBolla.NoteFissate -> R.string.b_note; TipoBolla.Calendario -> R.string.b_calendario
    TipoBolla.Ricetta -> R.string.b_ricetta; TipoBolla.Video -> R.string.b_video; TipoBolla.Borsa -> R.string.b_borsa
    TipoBolla.Salute -> R.string.b_salute; TipoBolla.Orologio -> R.string.b_orologio; TipoBolla.Promemoria -> R.string.b_promemoria
    TipoBolla.Codici -> R.string.b_codici; TipoBolla.Messaggi -> R.string.b_messaggi; TipoBolla.Widget -> R.string.b_widget
}

@androidx.annotation.StringRes
private fun nomeMisura(m: Misura): Int = when (m) {
    Misura.Piccola -> R.string.m_piccola; Misura.Media -> R.string.m_media; Misura.Larga -> R.string.m_larga; Misura.Grande -> R.string.m_grande
}

/**
 * Il foglio satinato della linguetta: le sue bolle, due per riga quelle da mezza riga. Tenendo premuto il titolo di una
 * bolla si entra in modifica: × la toglie, la misura gira tra Piccola, Media, Larga e Grande, le frecce la spostano, in
 * fondo «Aggiungi una bolla».
 */
@Composable
fun FoglioBolle(
    model: PostazioneModel, l: Linguetta, col: Colori, giri: Int, modifica: Boolean, onModifica: (Boolean) -> Unit, modifier: Modifier,
    chiediAggiungi: Int = 0,
) {
    val stato = remember(l.id) { LazyListState() }
    LaunchedEffect(giri, l.id) { stato.scrollToItem(0) }
    // Design unico (tavola F2 · Postazione): niente foglio dietro le bolle, stanno sul cielo; il ritaglio resta perché una
    // bolla tagliata in fondo non esca dagli angoli.
    val forma = RoundedCornerShape(22.dp)
    val bolle = model.bolleDi(l)
    var aggiungi by remember { mutableStateOf(false) }
    // Il «+» accanto alle linguette chiede «Aggiungi una bolla»: si apre la scelta, già in modifica.
    LaunchedEffect(chiediAggiungi) { if (chiediAggiungi > 0) aggiungi = true }
    // Con la tastiera aperta (risposta scritta in una notifica aperta) il foglio si accorcia e il campo resta in vista.
    LazyColumn(
        // Ritagliato con la sua forma: una bolla tagliata dal bordo in basso non esce più dagli angoli tondi (prova del
        // proprietario, 8 dicembre 2026: angolo bianco squadrato sotto «Da rispondere»).
        modifier.fillMaxWidth().imePadding().padding(horizontal = 12.dp).clip(forma), state = stato,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!model.giornata.collegata) item { Box(Modifier.background(col.bolla, RoundedCornerShape(18.dp)).padding(12.dp)) { Nota(stringResource(R.string.senza_eurise), col) } }
        if (model.pausaFino > 0L) item(key = "pausa") { Box(Modifier.background(col.bolla, RoundedCornerShape(18.dp)).padding(6.dp)) { RigaPausa(model, col) } }
        if (l.tipo == Tipo.Lavoro && model.giornata.collegata && model.fineGiornata && !modifica) {
            item(key = "fine") { Box(Modifier.background(col.bolla, RoundedCornerShape(18.dp)).padding(6.dp)) { FineGiornata(model, col) } }
        }
        // Le bolle che non hanno niente da dire diventano una riga sola di icone (tavola del 27 novembre, sera).
        val vuote = if (modifica) emptyList() else bolle.filter { b -> b.parti.all { vuota(model, l, Bolla(it, b.misura)) } }
        val piene = bolle - vuote.toSet()
        Pagine.righe(piene).forEach { riga ->
            item(key = riga.joinToString { b -> b.parti.joinToString("+") { it.name } }) {
                if (riga.size == 2) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        riga.forEach { b -> BollaVista(model, l, b, col, modifica, onModifica, Modifier.weight(1f).fillMaxHeight()) }
                    }
                } else if (riga.first().misura.colonne == 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BollaVista(model, l, riga.first(), col, modifica, onModifica, Modifier.weight(1f))
                        Spacer(Modifier.weight(1f))
                    }
                } else BollaVista(model, l, riga.first(), col, modifica, onModifica, Modifier.fillMaxWidth())
            }
        }
        if (vuote.isNotEmpty()) item(key = "vuote") { StrisciaVuote(model, vuote, col) }
        if (bolle.isEmpty() && !modifica) item { Riga(stringResource(R.string.b_vuoto), stringResource(R.string.b_aggiungi), col) { onModifica(true); aggiungi = true } }
        // Sempre in fondo alla scheda, piccolo e dal lato della mano: «+ Bolla» porta subito alla scelta.
        if (!modifica && bolle.isNotEmpty()) item(key = "piu") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (model.mancino) Arrangement.Start else Arrangement.End) {
                Row(
                    Modifier.background(col.bolla, RoundedCornerShape(16.dp)).clickable { onModifica(true); aggiungi = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(EuriseIcons.plus(), null, Modifier.size(15.dp), tint = col.accento)
                    Text(" " + stringResource(R.string.b_aggiungi), color = col.accento, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (modifica) item(key = "aggiungi") {
            Box(
                Modifier.fillMaxWidth().height(48.dp).background(col.bolla, RoundedCornerShape(16.dp)).clickable { aggiungi = true },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(EuriseIcons.plus(), null, Modifier.size(18.dp), tint = col.accento)
                    Text(" " + stringResource(R.string.b_aggiungi), color = col.accento, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (aggiungi) AggiungiBolla(model, l, col, onChiudi = { aggiungi = false })
}

/** In alto, al posto della testata, mentre modifichi le bolle. */
@Composable
fun BarraModifica(model: PostazioneModel, col: Colori, onFatto: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 12.dp).background(col.barra, RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.b_modifica_di, nomeLinguetta(model.attiva)), color = col.inchiostro, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Box(
            Modifier.height(36.dp).background(col.inchiostro, RoundedCornerShape(12.dp)).clickable { onFatto() }.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.imp_fatto), color = col.fondo, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BollaVista(
    model: PostazioneModel, l: Linguetta, b: Bolla, col: Colori, modifica: Boolean, onModifica: (Boolean) -> Unit, modifier: Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().then(if (modifica) Modifier.fillMaxHeight() else Modifier)
                .shadow(4.dp, RoundedCornerShape(22.dp), clip = false, ambientColor = Color(0x2E1E1D1B), spotColor = Color(0x2E1E1D1B))
                .background(col.bolla, RoundedCornerShape(22.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val titolo = Modifier.combinedClickable(onClick = {}, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onModifica(true) })
            // Una bolla unita: le sue parti una sotto l'altra con un filo in mezzo, come le sezioni della pagina dell'Agenda.
            // Fuori dalla modifica le parti che non hanno niente da dire non si mostrano.
            val parti = b.parti.filter { modifica || !b.unita || !vuota(model, l, Bolla(it, b.misura)) }
            parti.forEachIndexed { i, t ->
                if (i > 0) Box(Modifier.padding(vertical = 2.dp).fillMaxWidth().height(1.dp).background(col.riga))
                androidx.compose.runtime.CompositionLocalProvider(LocalTipoBolla provides t) {
                    ContenutoBolla(model, l, Bolla(t, b.misura), col, titolo)
                }
            }
            if (modifica) Spacer(Modifier.height(30.dp))
        }
        if (modifica) {
            Box(Modifier.matchParentSize().background(col.accento.copy(alpha = 0.06f), RoundedCornerShape(22.dp)))
            Box(
                Modifier.align(Alignment.TopStart).offset((-6).dp, (-6).dp).size(26.dp).background(Color(0xFF1C1D20), CircleShape).clickable { model.togliBolla(l, b.tipo) },
                contentAlignment = Alignment.Center,
            ) { Icon(EuriseIcons.close(), stringResource(R.string.b_togli, stringResource(nomeBolla(b.tipo))), Modifier.size(14.dp), tint = Color.White) }
            // «Unisci» con la bolla seguente, «Dividi» una bolla unita: a sinistra, lontano dalle frecce.
            Row(Modifier.align(Alignment.BottomStart).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val ultima = model.bolleDi(l).lastOrNull()?.tipo == b.tipo
                if (!ultima) PillolaModifica(EuriseIcons.link(), stringResource(R.string.b_unisci), col) { model.unisciBolla(l, b.tipo) }
                if (b.unita) {
                    if (!ultima) Spacer(Modifier.width(6.dp))
                    PillolaModifica(EuriseIcons.scissors(), stringResource(R.string.b_dividi), col) { model.dividiBolla(l, b.tipo) }
                }
            }
            Row(Modifier.align(Alignment.BottomEnd).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(EuriseIcons.chevronUp(), stringResource(R.string.b_prima), Modifier.size(30.dp).background(Color.White, CircleShape).clickable { model.spostaBolla(l, b.tipo, -1) }.padding(6.dp), tint = col.accento)
                Spacer(Modifier.width(6.dp))
                Icon(EuriseIcons.chevronDown(), stringResource(R.string.b_dopo), Modifier.size(30.dp).background(Color.White, CircleShape).clickable { model.spostaBolla(l, b.tipo, 1) }.padding(6.dp), tint = col.accento)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(nomeMisura(b.misura)), color = col.accento, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.background(Color.White, RoundedCornerShape(14.dp)).clickable { model.misuraBolla(l, b.tipo) }.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** La parte di bolla che si sta disegnando: il titolo ne prende l'icona tonda e il colore, come le sezioni dell'Agenda. */
private val LocalTipoBolla = androidx.compose.runtime.compositionLocalOf<TipoBolla?> { null }

@Composable
private fun PillolaModifica(icona: ImageVector, testo: String, col: Colori, onClick: () -> Unit) {
    Row(
        Modifier.background(Color.White, RoundedCornerShape(14.dp)).clickable { onClick() }.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icona, null, Modifier.size(14.dp), tint = col.accento)
        Text(" $testo", color = col.accento, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Il colore del cerchietto del titolo: Appuntamenti nell'accento, Cose da fare salvia (come nell'Agenda), gli altri per famiglia. */
private fun tintaBolla(t: TipoBolla, col: Colori): Color = when (t) {
    TipoBolla.Prossimo, TipoBolla.Calendario -> col.accento
    TipoBolla.DaFare, TipoBolla.Promemoria -> Color(0xFF4F6B5A)
    TipoBolla.Farmaci, TipoBolla.Salute -> Color(0xFF8C2F39)
    TipoBolla.Cercato, TipoBolla.Rispondere, TipoBolla.Messaggi, TipoBolla.Codici -> Color(0xFF5B6FA8)
    TipoBolla.Ascolto, TipoBolla.Video, TipoBolla.Meteo, TipoBolla.Ricetta -> Color(0xFFA8742A)
    TipoBolla.Notizie, TipoBolla.Oroscopo, TipoBolla.Borsa, TipoBolla.Preferiti -> Color(0xFF85672B)
    else -> Color(0xFF5C6B7A)
}

@Composable
private fun TitoloBolla(testo: String, col: Colori, tocco: Modifier, link: String? = null, conta: String = "", onLink: (() -> Unit)? = null) {
    val t = LocalTipoBolla.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (t != null) Box(Modifier.padding(end = 8.dp).size(24.dp).background(tintaBolla(t, col), CircleShape), contentAlignment = Alignment.Center) {
            Icon(iconaBolla(t), null, Modifier.size(13.dp), tint = Color.White)
        }
        Text(testo, color = col.inchiostro, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = tocco.weight(1f))
        if (conta.isNotEmpty()) Text(conta, color = col.sotto, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
        if (link != null && onLink != null) {
            Text(link, color = col.accento, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onLink() }.padding(start = 8.dp, top = 2.dp, bottom = 2.dp))
        }
    }
}

@Composable
private fun ContenutoBolla(model: PostazioneModel, l: Linguetta, b: Bolla, col: Colori, tocco: Modifier) {
    val g = model.giornata
    val n = quante(b.misura)
    val largo = b.misura.colonne == 2
    val tel = model.telefono
    when (b.tipo) {
        TipoBolla.Prossimo -> {
            // Come gli Appuntamenti dell'Agenda: orari a sinistra, barretta, titolo e luogo; tocco = apri, pressione lunga =
            // Naviga, Ritardo, Elimina. Sotto il primo, se serve, Naviga e Ritardo a portata di pollice.
            TitoloBolla(stringResource(R.string.b_prossimo), col, tocco, stringResource(R.string.calendario), if (g.impegni.isEmpty()) "" else g.impegni.size.toString()) { model.apriSezione("calendar") }
            when {
                !g.collegata -> Text(stringResource(R.string.senza_eurise), color = col.sotto, fontSize = 13.sp)
                !g.calendario -> Riga(stringResource(R.string.calendario_senza_permesso), stringResource(R.string.apri), col) { model.apriSezione("calendar") }
                g.impegni.isEmpty() -> Text(stringResource(R.string.nessun_impegno), color = col.sotto, fontSize = 13.5.sp)
                else -> Column {
                    g.impegni.take(if (largo) maxOf(n, 3) else n).forEachIndexed { i, e ->
                        if (i > 0) Box(Modifier.padding(start = 58.dp).fillMaxWidth().height(1.dp).background(col.riga))
                        RigaImpegno(e, i == 0, l.tipo == Tipo.Viaggio, model.adesso, col,
                            onNaviga = { tel.avvia(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(e.luogo)))) },
                            onRitardo = { testo, titolo -> tel.avvia(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, testo), titolo)) },
                            onApri = { model.apriImpegno(e) },
                            onElimina = if (e.eliminabile) ({ model.eliminaImpegno(e) }) else null)
                    }
                }
            }
        }
        TipoBolla.Cercato, TipoBolla.Rispondere -> {
            val chiamate = b.tipo == TipoBolla.Cercato
            val lista = if (chiamate) model.avvisi.filter { it.chiamata } else model.daRispondere(l)
            TitoloBolla(
                stringResource(if (chiamate) R.string.b_cercato_n else R.string.b_rispondere_n, lista.size), col, tocco,
                stringResource(if (chiamate) R.string.b_telefono else R.string.b_comunica),
            ) { if (chiamate) model.funzione(eu.eurise.postazione.data.Azioni.TELEFONO) else model.apriComunica() }
            when {
                !model.ascolto -> AccendiAscolto(col) { model.aggiorna() }
                lista.isEmpty() -> Text(stringResource(if (chiamate) R.string.b_nessuna_chiamata else R.string.niente_da_rispondere), color = col.sotto, fontSize = 13.sp)
                // L'app si riconosce dal suo simbolo, senza scriverne il nome; il tocco apre la bolla (come nella Scrivania).
                else -> lista.take(maxOf(n, 3)).forEach { a -> androidx.compose.runtime.key(a.chiave) { RigaContatto(model, a, col) } }
            }
        }
        TipoBolla.DaFare, TipoBolla.Farmaci -> {
            val farmaci = b.tipo == TipoBolla.Farmaci
            val visibili = g.cose.filter { it.id !in model.toccate && it.farmaco == farmaci }
            val totale = g.aperte + g.fatte
            TitoloBolla(
                if (farmaci) stringResource(R.string.b_farmaci_n, visibili.size) else stringResource(R.string.b_cose),
                col, tocco, stringResource(if (farmaci) R.string.b_farmaci else R.string.attivita),
                if (farmaci || totale == 0) "" else stringResource(R.string.b_fatte_di, g.fatte, totale),
            ) { model.apriSezione(if (farmaci) "medicines" else "tasks") }
            if (!g.collegata) { Text(stringResource(R.string.senza_eurise), color = col.sotto, fontSize = 13.sp); return }
            if (!farmaci && l.tipo == Tipo.Lavoro && largo) {
                val ora = model.adesso.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val sera = model.adesso.toLocalDate().atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val spazio = if (g.aperte > 0) Liberi.primo(ora, sera, g.impegni.filter { !it.tuttoIlGiorno }.map { it.inizio to it.fine }) else null
                if (spazio != null) {
                    val q = Liberi.quante(spazio, g.cose.count { !it.farmaco })
                    SpazioLibero(spazio, spazio.inizio == ora, q, col, onMetti = if (q > 0) ({ model.mettiNelloSpazio(spazio) }) else null)
                }
            }
            // Come nell'Agenda: prima le aperte, poi quelle chiuse oggi, barrate (il quadratino le riapre).
            val chiuse = if (farmaci) emptyList() else g.chiuse.filter { it.id !in model.toccate }
            if (visibili.isEmpty() && chiuse.isEmpty()) Text(stringResource(if (farmaci) R.string.b_nessun_farmaco else R.string.niente_da_fare), color = col.sotto, fontSize = 13.sp)
            val quanteRighe = if (b.misura.alta) maxOf(n, 6) else maxOf(n, 3)
            visibili.take(quanteRighe).forEach { c -> RigaCosa(model, c, col) }
            chiuse.take((quanteRighe - visibili.size).coerceAtLeast(0)).forEach { c -> RigaChiusa(model, c, col) }
        }
        TipoBolla.Meteo -> {
            val m = g.meteo
            TitoloBolla(stringResource(R.string.b_meteo), col, tocco)
            Column(Modifier.fillMaxWidth().clickable { model.apriSezione("weather") }) {
                if (m == null) Text(stringResource(R.string.apri_meteo), color = col.sotto, fontSize = 13.sp)
                else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(iconaCielo(m.cielo), null, Modifier.size(22.dp), tint = col.inchiostro)
                        Text(" ${m.gradi}°", color = col.inchiostro, fontSize = 22.sp, fontWeight = FontWeight.Light)
                    }
                    Text(rigaMeteo(m, model.adesso), color = col.sotto, fontSize = 12.5.sp, maxLines = if (b.misura.alta) 3 else 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        TipoBolla.Ascolto -> {
            TitoloBolla(stringResource(R.string.b_ascolto), col, tocco)
            when {
                !model.ascolto -> AccendiAscolto(col) { model.aggiorna() }
                model.brano == null -> Text(stringResource(R.string.b_niente_musica), color = col.sotto, fontSize = 13.sp)
                else -> SchedaMusica(model, col, compatta = !largo)
            }
            FilaAppMusica(model, col, largo)
        }
        TipoBolla.Notizie -> {
            TitoloBolla(stringResource(R.string.notizie), col, tocco)
            val notizie = model.notizie
            when {
                !g.collegata -> Text(stringResource(R.string.senza_eurise), color = col.sotto, fontSize = 13.sp)
                notizie == null -> Text(stringResource(R.string.b_in_arrivo), color = col.sotto, fontSize = 13.sp)
                notizie.isEmpty() -> Riga(stringResource(R.string.notizie_vuote), stringResource(R.string.centro_privacy), col) { model.apriSezione("privacy") }
                else -> notizie.take(n).forEach { RigaNotizia(model, it, col) }
            }
        }
        TipoBolla.Oroscopo -> {
            TitoloBolla(stringResource(R.string.b_oroscopo), col, tocco)
            if (model.oroscopo == null) Text(stringResource(if (g.collegata) R.string.b_in_arrivo else R.string.senza_eurise), color = col.sotto, fontSize = 13.sp)
            else BollaOroscopo(model, col)
        }
        TipoBolla.Preferiti -> { TitoloBolla(stringResource(R.string.b_preferiti), col, tocco); BollaPreferiti(model, col) }
        TipoBolla.Auto -> { TitoloBolla(stringResource(R.string.b_auto), col, tocco); BollaAuto(model, col) }
        TipoBolla.MieApp -> {
            var misure by remember { mutableStateOf(false) }
            val id = Griglia.bolla(l.id)
            TitoloBolla(stringResource(R.string.b_mie_app), col, tocco, stringResource(R.string.pg_griglia)) { misure = true }
            BollaMieApp(model, id, col, onAggiungi = { model.scegliAppPer("pagina:$id") })
            if (misure) MisureGriglia(model, id, onChiudi = { misure = false })
        }
        // Le bolle della Scrivania che arrivano dall'app Eurise (29 novembre 2026): stessi dati, stessi interruttori.
        TipoBolla.Documenti, TipoBolla.NoteFissate, TipoBolla.Calendario, TipoBolla.Ricetta, TipoBolla.Video, TipoBolla.Borsa, TipoBolla.Salute -> {
            TitoloBolla(stringResource(nomeBolla(b.tipo)), col, tocco, stringResource(R.string.b_apri)) { apriCasa(model, b.tipo) }
            val c = model.dallaScrivania[b.tipo]
            when {
                !g.collegata -> Text(stringResource(R.string.senza_eurise), color = col.sotto, fontSize = 13.sp)
                c == null -> Text(stringResource(R.string.b_in_arrivo), color = col.sotto, fontSize = 13.sp)
                c.stato == eu.eurise.core.suite.PostazioneContract.B_OFF -> Riga(stringResource(R.string.b_spento), stringResource(R.string.centro_privacy), col) { model.apriSezione("privacy") }
                c.stato == eu.eurise.core.suite.PostazioneContract.B_PERM -> Riga(stringResource(R.string.b_permesso), stringResource(R.string.b_apri), col) { apriCasa(model, b.tipo) }
                // Calendario: il mese con i puntini sui giorni impegnati e, accanto, gli appuntamenti (come la vecchia bolla).
                b.tipo == TipoBolla.Calendario -> BollaCalendario(model, c, col, largo, n)
                // Salute disegnata (anello, sonno, battito, settimana); dall'app Eurise di prima, le righe di testo.
                b.tipo == TipoBolla.Salute && c.salute != null && !c.salute.vuota -> BollaSalute(c.salute, col, largo)
                c.righe.isEmpty() -> Text(stringResource(R.string.b_niente), color = col.sotto, fontSize = 13.sp)
                else -> c.righe.take(if (b.tipo == TipoBolla.Salute) 4 else maxOf(n, 1)).forEach { r -> RigaSuiteVista(r, col) { model.apriRigaSuite(r) } }
            }
        }
        TipoBolla.Orologio -> {
            TitoloBolla(stringResource(R.string.b_orologio), col, tocco, stringResource(R.string.b_sveglie)) { apriCasa(model, b.tipo) }
            BollaOrologio(model, col, largo)
        }
        TipoBolla.Promemoria -> { TitoloBolla(stringResource(R.string.b_promemoria), col, tocco); BollaPromemoria(model, col) }
        TipoBolla.Codici -> { TitoloBolla(stringResource(R.string.b_codici), col, tocco); BollaCodici(model, col, n) }
        TipoBolla.Messaggi -> {
            val lista = model.avvisi.sortedByDescending { it.quando }
            TitoloBolla(stringResource(R.string.b_messaggi), col, tocco, stringResource(R.string.b_comunica)) { model.apriComunica() }
            when {
                !model.ascolto -> AccendiAscolto(col) { model.aggiorna() }
                lista.isEmpty() -> Text(stringResource(R.string.niente_da_rispondere), color = col.sotto, fontSize = 13.sp)
                else -> lista.take(maxOf(n, 3)).forEach { a -> androidx.compose.runtime.key(a.chiave) { RigaContatto(model, a, col) } }
            }
        }
        TipoBolla.Widget -> { TitoloBolla(stringResource(R.string.b_widget), col, tocco); BollaWidget(l.id, b.misura, col) }
    }
}

/** Vero se la bolla non ha niente da dire adesso: allora è solo un'icona nella riga in fondo. */
private fun vuota(model: PostazioneModel, l: Linguetta, b: Bolla): Boolean {
    val g = model.giornata
    return when (b.tipo) {
        TipoBolla.Prossimo -> g.collegata && g.calendario && g.impegni.isEmpty()
        TipoBolla.Cercato -> model.avvisi.none { it.chiamata } && (model.ascolto || model.chiamateDallaSuite)
        TipoBolla.Rispondere -> model.daRispondere(l).isEmpty() && model.ascolto
        TipoBolla.DaFare -> g.collegata && g.aperte == 0 && g.cose.none { !it.farmaco && it.id !in model.toccate } && g.chiuse.isEmpty()
        TipoBolla.Farmaci -> g.collegata && g.cose.none { it.farmaco && it.id !in model.toccate }
        TipoBolla.Meteo -> g.meteo == null
        TipoBolla.Ascolto -> model.ascolto && model.brano == null
        TipoBolla.Notizie -> g.collegata && model.notizie.isNullOrEmpty()
        TipoBolla.Oroscopo -> model.oroscopo == null
        TipoBolla.Preferiti, TipoBolla.MieApp, TipoBolla.Auto, TipoBolla.Orologio, TipoBolla.Promemoria, TipoBolla.Widget -> false
        TipoBolla.Codici -> model.ascolto && codici(model.avvisi).isEmpty()
        TipoBolla.Messaggi -> model.ascolto && model.avvisi.isEmpty()
        TipoBolla.Calendario -> false
        TipoBolla.Documenti, TipoBolla.NoteFissate, TipoBolla.Ricetta, TipoBolla.Video, TipoBolla.Borsa, TipoBolla.Salute ->
            model.dallaScrivania[b.tipo]?.let { it.stato == eu.eurise.core.suite.PostazioneContract.B_OK && it.righe.isEmpty() } ?: false
    }
}

private fun iconaBolla(t: TipoBolla): ImageVector = when (t) {
    TipoBolla.Prossimo -> EuriseIcons.calendar(); TipoBolla.Cercato -> EuriseIcons.phone(); TipoBolla.Rispondere -> EuriseIcons.chat()
    TipoBolla.DaFare -> EuriseIcons.task(); TipoBolla.Farmaci -> EuriseIcons.clock(); TipoBolla.Meteo -> EuriseIcons.sun()
    TipoBolla.Ascolto -> EuriseIcons.music(); TipoBolla.Notizie -> EuriseIcons.news(); TipoBolla.Oroscopo -> EuriseIcons.star()
    TipoBolla.Preferiti -> EuriseIcons.star(); TipoBolla.MieApp -> EuriseIcons.grid(); TipoBolla.Auto -> EuriseIcons.car()
    TipoBolla.Documenti -> EuriseIcons.folder(); TipoBolla.NoteFissate -> EuriseIcons.note(); TipoBolla.Calendario -> EuriseIcons.calendar()
    TipoBolla.Ricetta -> EuriseIcons.spoon(); TipoBolla.Video -> EuriseIcons.play2(); TipoBolla.Borsa -> EuriseIcons.chart()
    TipoBolla.Salute -> EuriseIcons.heart(); TipoBolla.Orologio -> EuriseIcons.alarm(); TipoBolla.Promemoria -> EuriseIcons.pen()
    TipoBolla.Codici -> EuriseIcons.key(); TipoBolla.Messaggi -> EuriseIcons.chat(); TipoBolla.Widget -> EuriseIcons.grid()
}

/** Dove porta l'icona di una bolla vuota: l'app o la sezione che le fa da casa. */
private fun apriCasa(model: PostazioneModel, t: TipoBolla) {
    when (t) {
        TipoBolla.Prossimo -> model.apriSezione("calendar")
        TipoBolla.Cercato -> model.funzione(eu.eurise.postazione.data.Azioni.TELEFONO)
        TipoBolla.Rispondere -> model.apriComunica()
        TipoBolla.DaFare -> model.apriSezione("tasks")
        TipoBolla.Farmaci -> model.apriSezione("medicines")
        TipoBolla.Meteo -> model.apriSezione("weather")
        TipoBolla.Ascolto -> model.apriGruppo(eu.eurise.postazione.data.Gruppo.Musica.name)
        TipoBolla.Notizie -> model.apriSezione("today")
        TipoBolla.Oroscopo -> model.apriSezione("today")
        TipoBolla.Documenti -> model.apriSezione("files")
        TipoBolla.NoteFissate, TipoBolla.Promemoria -> model.apriSezione("notes")
        TipoBolla.Calendario -> model.apriSezione("calendar")
        TipoBolla.Ricetta, TipoBolla.Video, TipoBolla.Borsa, TipoBolla.Salute -> model.apriSezione("today")
        TipoBolla.Orologio -> model.telefono.avvia(Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS))
        TipoBolla.Messaggi -> model.apriComunica()
        else -> Unit
    }
}

/** Le bolle vuote in una riga: icona monocromatica e nome corto; il tocco apre la loro app. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun StrisciaVuote(model: PostazioneModel, vuote: List<Bolla>, col: Colori) {
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().background(col.bolla, RoundedCornerShape(18.dp)).padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        vuote.flatMap { it.parti }.forEach { t ->
            Column(
                Modifier.widthIn(min = 64.dp).clickable { apriCasa(model, t) }.padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(iconaBolla(t), null, Modifier.size(20.dp), tint = col.sotto)
                Text(
                    stringResource(nomeCorto(t)), color = col.sotto, fontSize = 10.5.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@androidx.annotation.StringRes
private fun nomeCorto(t: TipoBolla): Int = when (t) {
    TipoBolla.Prossimo -> R.string.bc_impegni; TipoBolla.Cercato -> R.string.bc_chiamate; TipoBolla.Rispondere -> R.string.bc_messaggi
    else -> nomeBolla(t)
}

/** L'icona piccola e monocromatica di una riga: chiamata, email o messaggio (niente icone d'app colorate). */
private fun iconaAvviso(a: Avviso): ImageVector = when {
    a.chiamata -> EuriseIcons.phone()
    a.rifMail.isNotEmpty() || a.pacchetto.contains("mail") || a.pacchetto.contains(".gm") || a.pacchetto.contains("email") -> EuriseIcons.mail()
    else -> EuriseIcons.chat()
}

/**
 * Il simbolo dell'app che ha scritto: quello piccolo della sua notifica, già monocromatico, nel colore dato. Per le righe
 * che vengono dalla suite (Telefono, Email) e se il simbolo non si legge, il disegno della suite (telefono, posta, chat).
 */
@Composable
private fun SimboloAvviso(a: Avviso, misura: androidx.compose.ui.unit.Dp, tinta: Color) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val px = with(LocalDensity.current) { misura.roundToPx() }.coerceAtLeast(1)
    val img = immagineAvviso(a.chiave, a.simbolo, px)
    val i = img
    if (i != null) androidx.compose.foundation.Image(i, null, Modifier.size(misura), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tinta))
    else Icon(iconaAvviso(a), null, Modifier.size(misura), tint = tinta)
}

/**
 * Una chiamata da richiamare o un messaggio, come le notifiche di Android (richiesta del proprietario, 29 novembre 2026):
 * a sinistra la foto di chi scrive (o del gruppo) con il simbolo dell'app, poi chi, l'app e quando, e sotto «chi: testo»
 * in una riga; la freccia a destra (o il tocco sulla riga) la apre sul posto con tutti i messaggi, il campo per rispondere
 * e i comandi di sempre; il doppio tocco apre la conversazione nella sua app. Per le chiamate il telefono per richiamare subito.
 */
@Composable
private fun RigaContatto(model: PostazioneModel, a: Avviso, col: Colori) {
    var aperta by remember(a.chiave) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .animateContentSize(),
    ) {
        Row(
            // Tocco: la apre sul posto; doppio tocco: la conversazione nella sua app (richiesta del proprietario, 30 novembre
            // 2026, al posto del tasto «Apri» tra i comandi).
            Modifier.fillMaxWidth().combinedClickable(
                onClickLabel = stringResource(if (aperta) R.string.av_chiudi else R.string.av_espandi),
                onDoubleClick = { model.apriAvviso(a); aperta = false },
            ) { aperta = !aperta }
                .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Ritratto(a, col, 42.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        a.titolo + if (a.quante > 1) " · ${a.quante}" else "", color = col.inchiostro, fontSize = 14.5.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        listOfNotNull(a.app.takeIf { it.isNotBlank() && aperta }, quandoRelativo(a.quando, model)).joinToString(" · ", prefix = " · "),
                        color = col.sotto, fontSize = 11.5.sp, maxLines = 1,
                    )
                }
                if (!aperta) {
                    val (chi, testo) = anteprima(a)
                    val riga = androidx.compose.ui.text.buildAnnotatedString {
                        if (chi != null) {
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold, color = col.inchiostro)); append("$chi: "); pop()
                        }
                        append(testo.ifBlank { if (a.chiamata) stringResource(R.string.av_persa) else "" })
                    }
                    if (riga.isNotEmpty()) Text(riga, color = col.sotto, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (a.chiamata && !aperta) Icon(
                EuriseIcons.phone(), stringResource(R.string.sw_richiama),
                Modifier.size(40.dp).clickable { model.richiama(a) }.padding(11.dp), tint = col.accento,
            )
            Box(
                Modifier.padding(start = 2.dp).size(30.dp).background(col.bolla, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(if (aperta) EuriseIcons.chevronUp() else EuriseIcons.chevronDown(), null, Modifier.size(16.dp), tint = col.inchiostro) }
        }
        if (aperta) CorpoAvviso(model, a, col) { aperta = false }
    }
}

/** Chi ha scritto l'ultimo messaggio (se non è già il titolo) e il suo testo: la riga della notifica chiusa. */
@Composable
private fun anteprima(a: Avviso): Pair<String?, String> {
    val ultimo = a.storia.lastOrNull()
    if (ultimo == null) return null to a.testo
    val chi = ultimo.chi?.takeIf { it.isNotBlank() && it != a.titolo }
    val testo = ultimo.testo.ifBlank { if (ultimo.foto) stringResource(R.string.av_una_foto) else if (ultimo.audio) stringResource(R.string.av_un_vocale) else a.testo }
    return chi to testo
}

/**
 * La foto grande della notifica in un tondo, con il simbolo dell'app in basso a destra (come Android). Senza foto: il
 * tondo con una persona (o due, per i gruppi) nell'accento, il telefono per le chiamate.
 */
@Composable
private fun Ritratto(a: Avviso, col: Colori, misura: androidx.compose.ui.unit.Dp) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val px = with(LocalDensity.current) { misura.roundToPx() }.coerceAtLeast(1)
    val img = immagineAvviso(a.chiave, a.ritratto, px)
    Box(Modifier.size(misura + 4.dp)) {
        val i = img
        if (i != null) androidx.compose.foundation.Image(
            i, null, Modifier.size(misura).clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        ) else Box(Modifier.size(misura).background(col.accento.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
            when {
                a.chiamata -> Icon(EuriseIcons.phone(), null, Modifier.size(misura * 0.45f), tint = col.accento)
                a.gruppo -> Box(Modifier.size(misura * 0.6f)) {
                    Icon(EuriseIcons.person(), null, Modifier.size(misura * 0.4f).align(Alignment.TopStart), tint = col.accento.copy(alpha = 0.6f))
                    Icon(EuriseIcons.person(), null, Modifier.size(misura * 0.44f).align(Alignment.BottomEnd), tint = col.accento)
                }
                else -> Icon(EuriseIcons.person(), null, Modifier.size(misura * 0.5f), tint = col.accento)
            }
        }
        Box(
            Modifier.align(Alignment.BottomEnd).size(misura * 0.46f).background(col.pieno, CircleShape).padding(3.dp),
            contentAlignment = Alignment.Center,
        ) { SimboloAvviso(a, misura * 0.3f, col.inchiostro) }
    }
}

/**
 * L'immagine di un'icona della notifica [chiave] alla misura [px]. Legata alla notifica: quando la riga passa a un'altra
 * notifica riparte vuota, e se la notifica non ha più l'icona torna vuota (prima restava la foto della notifica di prima:
 * la foto di una persona accanto al messaggio di un'altra, segnalato dal proprietario il 29 novembre 2026).
 */
@Composable
private fun immagineAvviso(chiave: String, icona: android.graphics.drawable.Icon?, px: Int): androidx.compose.ui.graphics.ImageBitmap? {
    val context = androidx.compose.ui.platform.LocalContext.current
    val stato = remember(chiave, px) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    androidx.compose.runtime.LaunchedEffect(chiave, icona, px) {
        stato.value = if (icona == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val d = icona.loadDrawable(context) ?: return@runCatching null
                val bmp = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
                d.setBounds(0, 0, px, px); d.draw(android.graphics.Canvas(bmp))
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }
    return stato.value
}

/** «ora», «5 min», «2 h» come le notifiche; da ieri in poi il giorno. */
@Composable
private fun quandoRelativo(ms: Long, model: PostazioneModel): String {
    val min = ((System.currentTimeMillis() - ms) / 60_000L).coerceAtLeast(0)
    return when {
        min < 1 -> stringResource(R.string.av_ora)
        min < 60 -> stringResource(R.string.av_minuti, min.toInt())
        min < 6 * 60 -> stringResource(R.string.av_ore, (min / 60).toInt())
        else -> quandoBreve(ms, model)
    }
}

private fun quandoBreve(ms: Long, model: PostazioneModel): String {
    val d = java.time.Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime()
    return if (d.toLocalDate() == model.adesso.toLocalDate()) orario(ms)
    else d.format(java.time.format.DateTimeFormatter.ofPattern("EEE d", java.util.Locale.ITALIAN))
}

/**
 * La notifica aperta sul posto: tutti i messaggi arrivati (chi in grassetto, poi il testo intero; tenendone premuto uno:
 * reazione, cita, copia, da fare), la risposta scritta qui (con «Rispondi» della notifica, un SMS da Messaggi o l'email da
 * finire in Email) e i comandi: Apri, Richiama, SMS, Da fare, Più tardi, Archivia, Elimina, Segna come letto, Togli.
 * Nulla parte da solo.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CorpoAvviso(model: PostazioneModel, a: Avviso, col: Colori, onChiudi: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var testo by remember { mutableStateOf("") }
    var cita by remember { mutableStateOf<String?>(null) }
    var scelto by remember { mutableStateOf<Int?>(null) }
    var esito by remember { mutableStateOf<Boolean?>(null) }
    val fuoco = remember { androidx.compose.ui.focus.FocusRequester() }
    val manda: (String) -> Unit = { corpo ->
        val pieno = cita?.let { "«" + it.take(80) + "»\n" + corpo } ?: corpo
        model.rispondi(a, pieno.trim()) { ok -> esito = ok; if (ok) { model.vista(a); onChiudi() } }
    }
    val storia = a.storia.ifEmpty { listOfNotNull(a.testo.takeIf { it.isNotBlank() }?.let { eu.eurise.postazione.data.Messaggio(null, it) }) }
    val scorri = androidx.compose.foundation.rememberScrollState()
    LaunchedEffect(scorri.maxValue) { scorri.scrollTo(scorri.maxValue) }
    Column(
        Modifier.fillMaxWidth().padding(start = 64.dp, end = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (a.chiamata) Text(
            listOfNotNull(stringResource(R.string.av_persa), if (a.quante > 1) stringResource(R.string.av_quante, a.quante) else null).joinToString(" · "),
            color = col.sotto, fontSize = 13.sp,
        )
        // I messaggi come nella notifica aperta: chi scrive in grassetto (una volta per gruppo di messaggi), il testo intero.
        if (storia.isNotEmpty()) Column(
            Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(scorri),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            a.foto?.let { b -> FotoBolla(b.asImageBitmap()) }
            storia.forEachIndexed { i, m ->
                val chi = m.chi?.takeIf { it.isNotBlank() && it != storia.getOrNull(i - 1)?.chi }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (scelto == i) col.prossimo else Color.Transparent)
                        .combinedClickable(onClick = { scelto = null }, onLongClick = { scelto = i })
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                ) {
                    if (chi != null) Text(chi, color = col.inchiostro, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = if (i > 0) 6.dp else 0.dp))
                    if (m.foto) FotoDaUri(m.uri!!, col) { model.apriAvviso(a); onChiudi() }
                    if (m.audio) Audio(m.uri!!, col) { model.apriAvviso(a); onChiudi() }
                    if (m.testo.isNotBlank()) Text(m.testo, color = col.inchiostro.copy(alpha = 0.86f), fontSize = 14.sp, lineHeight = 20.sp)
                }
                if (scelto == i) androidx.compose.foundation.layout.FlowRow(
                    Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (a.rispondi != null) listOf("👍", "❤️", "😂", "🙏").forEach { e ->
                        Text(e, fontSize = 18.sp, modifier = Modifier.background(col.bolla, CircleShape).clickable { manda(e) }.padding(horizontal = 9.dp, vertical = 5.dp))
                    }
                    if (model.puoRispondere(a)) Tasto(EuriseIcons.reply(), stringResource(R.string.av_cita), col) {
                        cita = m.testo; scelto = null; runCatching { fuoco.requestFocus() }
                    }
                    Tasto(EuriseIcons.copy(), stringResource(R.string.av_copia), col) {
                        val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("", m.testo)); scelto = null
                    }
                    Tasto(EuriseIcons.task(), stringResource(R.string.sw_da_fare), col) { model.daFare(a, m.testo); scelto = null }
                }
            }
        }
        if (model.puoRispondere(a)) {
            cita?.let { q ->
                Row(Modifier.fillMaxWidth().background(col.bolla, RoundedCornerShape(12.dp)).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("«$q»", color = col.sotto, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(EuriseIcons.close(), null, Modifier.size(34.dp).clickable { cita = null }.padding(10.dp), tint = col.sotto)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.text.BasicTextField(
                    testo, { testo = it.take(1000) },
                    Modifier.weight(1f).focusRequester(fuoco).background(col.bolla, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 11.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = col.inchiostro, fontSize = 15.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(col.accento), maxLines = 5,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Send,
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { if (testo.isNotBlank()) manda(testo) }),
                    decorationBox = { campo ->
                        Box {
                            if (testo.isEmpty()) Text(
                                stringResource(if (a.chiamata) R.string.av_sms else if (a.rifMail.isNotEmpty()) R.string.av_mail else R.string.av_rispondi),
                                color = col.sotto, fontSize = 15.sp,
                            )
                            campo()
                        }
                    },
                )
                Box(
                    Modifier.padding(start = 8.dp).size(44.dp).background(col.lente, CircleShape)
                        .clickable(enabled = testo.isNotBlank()) { manda(testo) },
                    contentAlignment = Alignment.Center,
                ) { Icon(EuriseIcons.send(), stringResource(R.string.ai_invia), Modifier.size(18.dp), tint = Color.White) }
            }
            if (testo.isEmpty() && !a.chiamata) {
                val presto = stringResource(R.string.domattina_testo)
                Gettone(EuriseIcons.clock(), presto, col) { testo = presto }
            }
            if (esito == false) Text(stringResource(R.string.av_non_partita), color = Color(0xFFB3261E), fontSize = 12.5.sp)
        }
        // I comandi: icone monocromatiche in una fila, dal lato della mano; tenendone premuto uno se ne legge il nome.
        androidx.compose.foundation.layout.FlowRow(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, if (model.mancino) Alignment.Start else Alignment.End),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val comandi = buildList<@Composable () -> Unit> {
                if (!a.chiamata && (a.letto != null || a.rifMail.isNotEmpty())) {
                    add { Tasto(EuriseIcons.check(), stringResource(R.string.av_letto), col) { model.vista(a); onChiudi() } }
                } else {
                    add { Tasto(EuriseIcons.close(), stringResource(if (a.chiamata) R.string.av_non_richiamare else R.string.av_togli), col) { model.vista(a); onChiudi() } }
                }
                if (model.eliminabile(a)) add { TastoElimina(stringResource(R.string.av_elimina), col) { model.elimina(a); onChiudi() } }
                if (a.archivia != null) add { Tasto(EuriseIcons.folder(), stringResource(R.string.av_archivia), col) { model.archivia(a); onChiudi() } }
                add { Tasto(EuriseIcons.clock(), stringResource(R.string.sw_dopo), col) { model.piuTardi(a); onChiudi() } }
                add { Tasto(EuriseIcons.task(), stringResource(R.string.sw_da_fare), col) { model.daFare(a); onChiudi() } }
                if (a.chiamata) {
                    if (a.numero.isNotEmpty()) add { Tasto(EuriseIcons.message(), stringResource(R.string.av_sms_breve), col) { runCatching { fuoco.requestFocus() } } }
                    add { Tasto(EuriseIcons.phone(), stringResource(R.string.sw_richiama), col, forte = true) { model.richiama(a); onChiudi() } }
                } else if (a.rifMail.isNotEmpty()) {
                    add { Tasto(EuriseIcons.mail(), stringResource(R.string.av_leggi), col, forte = true) { model.apriAvviso(a); onChiudi() } }
                }
            }
            // Il più usato (Richiama, Leggi) sta sotto il pollice: per ultimo a destra, per primo a sinistra.
            (if (model.mancino) comandi.reversed() else comandi).forEach { it() }
        }
    }
}

@Composable
private fun FotoBolla(img: androidx.compose.ui.graphics.ImageBitmap) {
    androidx.compose.foundation.Image(
        img, null, Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(14.dp)),
        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
    )
}

/**
 * La foto allegata a un messaggio: si legge (ridotta) solo se Android ce la lascia leggere; se no, «Apri nella chat».
 */
@Composable
private fun FotoDaUri(uri: android.net.Uri, col: Colori, onApri: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var img by remember(uri) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var fallita by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        img = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val src = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                android.graphics.ImageDecoder.decodeBitmap(src) { d, info, _ ->
                    val lato = maxOf(info.size.width, info.size.height)
                    if (lato > 1080) d.setTargetSampleSize((lato + 1079) / 1080)
                }.asImageBitmap()
            }.getOrNull()
        }
        fallita = img == null
    }
    img?.let { FotoBolla(it) }
    if (fallita) Text(
        stringResource(R.string.av_foto_in_app), color = col.accento, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clickable { onApri() }.padding(vertical = 6.dp),
    )
}

/** Un audio (vocale) allegato: si ascolta qui se Android lo lascia leggere, se no si apre la chat. */
@Composable
private fun Audio(uri: android.net.Uri, col: Colori, onApri: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var suona by remember(uri) { mutableStateOf(false) }
    val lettore = remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    androidx.compose.runtime.DisposableEffect(uri) { onDispose { lettore.value?.release(); lettore.value = null } }
    Row(
        Modifier.background(col.prossimo, RoundedCornerShape(16.dp)).clickable {
            if (suona) { lettore.value?.release(); lettore.value = null; suona = false; return@clickable }
            val p = runCatching {
                android.media.MediaPlayer().apply {
                    setDataSource(context, uri); prepare(); start()
                    setOnCompletionListener { suona = false }
                }
            }.getOrNull()
            if (p == null) onApri() else { lettore.value = p; suona = true }
        }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (suona) EuriseIcons.pause() else EuriseIcons.play(), null, Modifier.size(16.dp), tint = col.accento)
        Text(" " + stringResource(if (suona) R.string.av_ferma else R.string.av_ascolta), color = col.accento, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Un'azione della bolla: icona piccola monocromatica e nome. */
@Composable
private fun Gettone(icona: ImageVector, testo: String, col: Colori, forte: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.background(if (forte) col.prossimo else col.riquadro, RoundedCornerShape(16.dp)).clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icona, null, Modifier.size(15.dp), tint = if (forte) col.accento else col.sotto)
        Text(" " + testo, color = if (forte) col.accento else col.inchiostro, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Un comando della bolla: solo l'icona, in un tondo; il nome lo leggono TalkBack e, tenendolo premuto, un avviso breve.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tasto(icona: ImageVector, nome: String, col: Colori, forte: Boolean = false, onClick: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Box(
        Modifier.size(44.dp).background(if (forte) col.prossimo else col.riquadro, CircleShape)
            .combinedClickable(
                onClickLabel = nome, role = androidx.compose.ui.semantics.Role.Button,
                onLongClick = { android.widget.Toast.makeText(context, nome, android.widget.Toast.LENGTH_SHORT).show() },
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) { Icon(icona, nome, Modifier.size(19.dp), tint = if (forte) col.accento else col.sotto) }
}

/**
 * «Elimina»: il cestino. Il primo tocco lo fa diventare rosso e dice «Tocca di nuovo per eliminare»; il secondo elimina.
 * Così un tocco per sbaglio non cancella niente (un SMS eliminato non torna).
 */
@Composable
private fun TastoElimina(nome: String, col: Colori, onElimina: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var pronto by remember { mutableStateOf(false) }
    val rosso = Color(0xFFB3261E)
    val ancora = stringResource(R.string.av_elimina_ancora)
    LaunchedEffect(pronto) { if (pronto) { kotlinx.coroutines.delay(3_000); pronto = false } }
    Box(
        Modifier.size(44.dp).background(if (pronto) rosso else col.riquadro, CircleShape)
            .clickable(onClickLabel = nome, role = androidx.compose.ui.semantics.Role.Button) {
                if (pronto) onElimina() else { pronto = true; android.widget.Toast.makeText(context, ancora, android.widget.Toast.LENGTH_SHORT).show() }
            },
        contentAlignment = Alignment.Center,
    ) { Icon(EuriseIcons.trash(), nome, Modifier.size(19.dp), tint = if (pronto) Color.White else col.sotto) }
}

/** Le bolle che si possono aggiungere alla linguetta (quelle che non ha). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AggiungiBolla(model: PostazioneModel, l: Linguetta, col: Colori, onChiudi: () -> Unit) {
    val presenti = model.bolleDi(l).flatMap { it.parti }.toSet()
    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text(stringResource(R.string.b_aggiungi)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.b_aggiungi_aiuto), fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TipoBolla.entries.forEach { t ->
                        val c = t in presenti
                        Text(
                            (if (c) "✓ " else "+ ") + stringResource(nomeBolla(t)), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                            // L'accento della suite, come nel resto della Postazione (prima era il ceruleo fisso).
                            color = if (c) col.accento else Color(0xFF1C1D20),
                            modifier = Modifier.background(if (c) col.accento.copy(alpha = 0.12f) else Color(0xFFEFEDE8), RoundedCornerShape(17.dp))
                                .clickable(enabled = !c) { model.aggiungiBolla(l, t) }.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onChiudi) { Text(stringResource(R.string.imp_fatto)) } },
    )
}

/**
 * La fila delle app musicali sotto il lettore (Spotify, LibreTube, NewPipe…): un tocco la apre. Dal lato della mano,
 * scorre se sono tante. Niente se non ce n'è nessuna.
 */
@Composable
private fun FilaAppMusica(model: PostazioneModel, col: Colori, largo: Boolean) {
    val lista = model.appMusica
    if (lista.isEmpty()) return
    val misura = if (largo) 34.dp else 30.dp
    // La preferita (la prima) sta sotto il pollice: a destra per i destrimani, e la fila parte già da lì se scorre.
    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = if (model.mancino) Alignment.CenterStart else Alignment.CenterEnd) {
        Row(
            Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState(), reverseScrolling = !model.mancino),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            (if (model.mancino) lista else lista.reversed()).forEach { chiave ->
                Box(Modifier.clip(CircleShape).clickable(onClickLabel = model.nomeDi(chiave)) { model.apri(chiave) }.padding(2.dp)) {
                    IconaApp(model.telefono, chiave, misura, col.notte)
                }
            }
        }
    }
}
