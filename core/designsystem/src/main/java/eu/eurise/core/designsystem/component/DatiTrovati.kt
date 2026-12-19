package eu.eurise.core.designsystem.component

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.core.designsystem.R
import eu.eurise.core.designsystem.icon.EuriseIcons
import eu.eurise.core.suite.CopriDati
import eu.eurise.core.suite.Sensibili
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * «Dati personali trovati» (tavola 2 del 19 dicembre 2026): per ogni foto l'anteprima con i dati coperti e l'elenco di
 * quello che è stato trovato, tutto spuntato; si toglie la spunta a ciò che si vuole lasciare. [onConferma] riceve, foto
 * per foto, gli indici dei dati da coprire. Va mostrata a schermo intero sopra l'app.
 */
@Composable
fun DatiTrovati(foto: List<CopriDati.DaCoprire>, onIndietro: () -> Unit, onConferma: (List<Set<Int>>) -> Unit) {
    BackHandler(onBack = onIndietro)
    val scelte = remember(foto) { mutableStateListOf<Set<Int>>().apply { foto.forEach { add(it.dati.indices.toSet()) } } }
    var qui by remember(foto) { mutableIntStateOf(foto.indexOfFirst { it.dati.isNotEmpty() }.coerceAtLeast(0)) }
    val f = foto.getOrNull(qui) ?: return
    val scheme = MaterialTheme.colorScheme
    val totale = scelte.sumOf { it.size }
    Column(Modifier.fillMaxSize().ground().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).satin(CircleShape, 3.dp).clickable(onClick = onIndietro), contentAlignment = Alignment.Center) {
                Icon(EuriseIcons.chevronLeft(2.6f), stringResource(R.string.ds_dt_back), Modifier.size(21.dp), tint = scheme.onSurface)
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(stringResource(R.string.ds_dt_title), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                Text(
                    if (foto.size > 1) stringResource(R.string.ds_dt_photo_of, qui + 1, foto.size) else stringResource(R.string.ds_dt_photo_one),
                    fontSize = 13.sp, color = scheme.onSurfaceVariant,
                )
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { Anteprima(f, scelte[qui]) }
            if (f.dati.isEmpty()) item {
                Text(stringResource(R.string.ds_dt_none), fontSize = 14.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
            } else item {
                Column(Modifier.fillMaxWidth().satin(RoundedCornerShape(20.dp), 3.dp).padding(vertical = 4.dp)) {
                    f.dati.forEachIndexed { j, d ->
                        val on = j in scelte[qui]
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { scelte[qui] = if (on) scelte[qui] - j else scelte[qui] + j }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            EuriseCheck(on, null)
                            Column(Modifier.weight(1f)) {
                                Text(d.trovato.testo.replace('\n', ' '), fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    etichetta(d.trovato.tipo) + if (d.trovato.tuo) " · " + stringResource(R.string.ds_dt_yours) else "",
                                    fontSize = 12.sp, color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (foto.size > 1) OutlinedButton(onClick = { qui = (qui + 1) % foto.size }, modifier = Modifier.fillMaxWidth().height(44.dp)) {
                Text(stringResource(R.string.ds_dt_next), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(onClick = { onConferma(scelte.toList()) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(
                    if (totale > 0) pluralStringResource(R.plurals.ds_dt_cover, totale, totale) else stringResource(R.string.ds_dt_share_plain),
                    fontSize = 15.5.sp, fontWeight = FontWeight.Bold,
                )
            }
            Text(stringResource(R.string.ds_dt_local), fontSize = 12.sp, color = scheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

/** La foto con un riquadro nero sopra ogni dato spuntato e un contorno chiaro sopra quelli lasciati visibili. */
@Composable
private fun Anteprima(f: CopriDati.DaCoprire, scelti: Set<Int>) {
    val immagine by produceState<ImageBitmap?>(null, f.file) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val limiti = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.file.path, limiti)
                var campione = 1
                while (maxOf(limiti.outWidth, limiti.outHeight) / (campione * 2) >= 1400) campione *= 2
                BitmapFactory.decodeFile(f.file.path, BitmapFactory.Options().apply { inSampleSize = campione })?.asImageBitmap()
            }.getOrNull()
        }
    }
    val img = immagine
    val ratio = if (f.pagina.altezza > 0) f.pagina.larghezza / f.pagina.altezza.toFloat() else 0.75f
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF2B2A27)).padding(12.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(ratio.coerceIn(0.4f, 2.5f)).clip(RoundedCornerShape(10.dp))) {
            if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            val sx = maxWidth / f.pagina.larghezza.coerceAtLeast(1).toFloat()
            val sy = maxHeight / f.pagina.altezza.coerceAtLeast(1).toFloat()
            f.dati.forEachIndexed { j, d ->
                d.riquadri.forEach { q ->
                    val on = j in scelti
                    Box(
                        Modifier.offset(sx * q[0] - 2.dp, sy * q[1] - 2.dp).size(sx * (q[2] - q[0]) + 4.dp, sy * (q[3] - q[1]) + 4.dp)
                            .then(if (on) Modifier.background(Color.Black) else Modifier.background(Color(0x332E5AA6))),
                    )
                }
            }
        }
    }
}

@Composable
private fun etichetta(t: Sensibili.Tipo): String = stringResource(
    when (t) {
        Sensibili.Tipo.Nome -> R.string.ds_dt_name
        Sensibili.Tipo.Nascita -> R.string.ds_dt_birth
        Sensibili.Tipo.CodiceFiscale -> R.string.ds_dt_fiscal
        Sensibili.Tipo.PartitaIva -> R.string.ds_dt_vat
        Sensibili.Tipo.Iban -> R.string.ds_dt_iban
        Sensibili.Tipo.Carta -> R.string.ds_dt_card
        Sensibili.Tipo.Telefono -> R.string.ds_dt_phone
        Sensibili.Tipo.Email -> R.string.ds_dt_email
        Sensibili.Tipo.Indirizzo -> R.string.ds_dt_address
        Sensibili.Tipo.Parola -> R.string.ds_dt_word
    },
)
