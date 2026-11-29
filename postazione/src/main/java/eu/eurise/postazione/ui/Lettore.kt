package eu.eurise.postazione.ui

import android.os.SystemClock
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.postazione.PostazioneModel
import eu.eurise.postazione.R
import eu.eurise.postazione.data.Brano
import eu.eurise.postazione.data.Musica
import eu.eurise.postazione.data.Tempi
import kotlinx.coroutines.delay

/**
 * Il lettore della bolla «In ascolto» (richiesta del proprietario, 29 novembre 2026): copertina, titolo che scorre se è
 * lungo, autore e app, il tempo che passa e quello totale sulla barra (toccala o trascinala per andare lì, se l'app lo
 * permette), indietro, −10 s, suona o pausa, +10 s, avanti; sotto, il testo della canzone riga per riga come in Eurise
 * Mappe (dall'app Eurise, servizio «Testi delle canzoni», spento di base) e, se l'app la mostra alle altre (NewPipe e
 * molti lettori; Spotify e YouTube no), la fila dei prossimi brani o video. [compatta]: la bolla da mezza riga.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SchedaMusica(model: PostazioneModel, col: Colori, compatta: Boolean = false) {
    val b = model.brano ?: return
    val app = model.nomeDelPacchetto(b.pacchetto)
    // L'orologio della bolla: la posizione si calcola ogni secondo; ogni 4 secondi si rilegge l'app (canzone nuova, pausa).
    var ora by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(b.chiave) {
        var giri = 0
        while (true) {
            delay(1_000)
            ora = SystemClock.elapsedRealtime()
            if (++giri % 4 == 0) model.ticMusica()
        }
    }
    val pos = Tempi.posizioneA(b.posizione, b.aggiornata, b.velocita, b.suona, b.durata, ora)
    var fila by remember(b.chiave) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).animateContentSize()
            .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (compatta) 4.dp else 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Copertina(b, if (compatta) 40.dp else 58.dp)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    b.titolo, color = col.inchiostro, fontSize = if (compatta) 13.5.sp else 15.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1_500),
                )
                Text(
                    listOf(b.artista, if (compatta) "" else app).filter { it.isNotBlank() }.joinToString(" · "),
                    color = col.sotto, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (!compatta && b.album.isNotBlank() && b.album != b.titolo) Text(b.album, color = col.sotto, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (b.durata > 0) BarraTempo(pos, b.durata, true, col) { model.vaiA(it) }
        // Sempre tutti i comandi, ognuno nel suo posto della stessa larghezza: il tasto grande resta al centro (prima i tasti
        // che l'app non dichiarava sparivano e il resto si spostava di lato; Spotify ne dichiara pochi ma li accetta).
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val posto = Modifier.weight(1f)
            Box(posto, contentAlignment = Alignment.Center) { TastoLettore(EuriseIcons.previous(), stringResource(R.string.indietro), col) { model.musica(Musica.Comando.Indietro) } }
            if (!compatta) Box(posto, contentAlignment = Alignment.Center) { TastoLettore(EuriseIcons.undo(), stringResource(R.string.mu_indietro10), col) { model.musica(Musica.Comando.Indietro10) } }
            Box(posto, contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(if (compatta) 42.dp else 52.dp).background(col.lente, CircleShape).clickable(onClickLabel = stringResource(R.string.suona)) { model.musica(Musica.Comando.SuonaPausa) },
                    contentAlignment = Alignment.Center,
                ) { Icon(if (b.suona) EuriseIcons.pause() else EuriseIcons.play(), stringResource(R.string.suona), Modifier.size(if (compatta) 18.dp else 22.dp), tint = Color.White) }
            }
            if (!compatta) Box(posto, contentAlignment = Alignment.Center) { TastoLettore(EuriseIcons.redo(), stringResource(R.string.mu_avanti10), col) { model.musica(Musica.Comando.Avanti10) } }
            Box(posto, contentAlignment = Alignment.Center) { TastoLettore(EuriseIcons.next(), stringResource(R.string.avanti), col) { model.musica(Musica.Comando.Avanti) } }
        }
        if (!compatta) TestoCanzone(model, b, pos, col)
        // La fila: il prossimo in una riga, tutta la fila con la freccia.
        if (b.coda.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { fila = !fila }.padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.mu_dopo), color = col.sotto, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text(
                    "  " + b.coda.first().titolo, color = col.inchiostro, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (b.coda.size > 1) Icon(if (fila) EuriseIcons.chevronUp() else EuriseIcons.chevronDown(), stringResource(R.string.mu_fila), Modifier.size(16.dp), tint = col.sotto)
            }
            if (fila) b.coda.forEach { q ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { model.suonaInCoda(q.id); fila = false }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(EuriseIcons.play(), null, Modifier.size(12.dp), tint = col.sotto)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(q.titolo, color = col.inchiostro, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (q.sotto.isNotBlank()) Text(q.sotto, color = col.sotto, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** La copertina dell'app (ridotta) o, se non c'è, il disegno della musica su una sfumatura calda. */
@Composable
private fun Copertina(b: Brano, misura: Dp) {
    val img = remember(b.copertina) { b.copertina?.asImageBitmap() }
    if (img != null) Image(img, null, Modifier.size(misura).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
    else Box(
        Modifier.size(misura).background(Brush.linearGradient(listOf(Color(0xFFE07A5F), Color(0xFF8E3B46))), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) { Icon(EuriseIcons.music(), null, Modifier.size(misura * 0.42f), tint = Color.White) }
}

/** Il tempo che passa: «1:42» a sinistra, «3:55» a destra; la barra si tocca o si trascina se l'app lo permette. */
@Composable
private fun BarraTempo(pos: Long, durata: Long, cerca: Boolean, col: Colori, onVai: (Long) -> Unit) {
    var trascina by remember { mutableStateOf<Float?>(null) }
    var largo by remember { mutableFloatStateOf(1f) }
    val quota = trascina ?: (pos.toFloat() / durata).coerceIn(0f, 1f)
    Column {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(18.dp)
                .then(if (cerca) Modifier.pointerInput(durata) {
                    largo = size.width.toFloat().coerceAtLeast(1f)
                    detectTapGestures { o -> onVai((o.x / largo).coerceIn(0f, 1f).times(durata).toLong()) }
                }.pointerInput(durata) {
                    largo = size.width.toFloat().coerceAtLeast(1f)
                    detectHorizontalDragGestures(
                        onDragStart = { o -> trascina = (o.x / largo).coerceIn(0f, 1f) },
                        onDragEnd = { trascina?.let { onVai((it * durata).toLong()) }; trascina = null },
                        onDragCancel = { trascina = null },
                    ) { change, d -> change.consume(); trascina = ((trascina ?: 0f) + d / largo).coerceIn(0f, 1f) }
                } else Modifier),
            contentAlignment = Alignment.CenterStart,
        ) {
            val w = maxWidth
            Box(Modifier.fillMaxWidth().height(4.dp).background(col.riga, RoundedCornerShape(2.dp)))
            Box(Modifier.fillMaxWidth(quota).height(4.dp).background(col.accento, RoundedCornerShape(2.dp)))
            if (cerca) Box(Modifier.offset(x = (w - 12.dp) * quota).size(12.dp).background(col.accento, CircleShape))
        }
        Row(Modifier.fillMaxWidth()) {
            Text(Tempi.orologio(trascina?.let { (it * durata).toLong() } ?: pos), color = col.sotto, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(Tempi.orologio(durata), color = col.sotto, fontSize = 11.sp)
        }
    }
}

/**
 * Il testo della canzone: la riga di adesso in grassetto, quella di prima e quella dopo più tenui (come in Mappe). Se il
 * servizio è spento, una riga sola per accenderlo dal centro privacy dell'app Eurise; se il testo non c'è, niente.
 */
@Composable
private fun TestoCanzone(model: PostazioneModel, b: Brano, pos: Long, col: Colori) {
    val t = model.testo
    if (t == null) {
        // Sempre una riga: spento (si accende dal centro privacy), in cerca, o non trovato. Prima, senza testo, niente.
        when {
            !model.giornata.collegata -> Unit
            model.testoSpento -> Text(
                stringResource(R.string.mu_testo_spento), color = col.accento, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { model.apriSezione("privacy") }.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            else -> Text(
                stringResource(if (model.testoAssente) R.string.mu_testo_assente else R.string.mu_testo_cerco), color = col.sotto, fontSize = 12.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
        }
        return
    }
    val i = t.indice(pos)
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        listOf(i - 1, i, i + 1).forEach { k ->
            val riga = t.riga(k)?.ifBlank { "♪" } ?: ""
            Text(
                riga, color = if (k == i) col.inchiostro else col.sotto.copy(alpha = 0.7f),
                fontSize = if (k == i) 14.5.sp else 12.5.sp, fontWeight = if (k == i) FontWeight.Bold else FontWeight.Normal,
                maxLines = if (k == i) 2 else 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TastoLettore(icona: ImageVector, nome: String, col: Colori, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).clickable(onClickLabel = nome) { onClick() },
        contentAlignment = Alignment.Center,
    ) { Icon(icona, nome, Modifier.size(20.dp), tint = col.inchiostro) }
}
