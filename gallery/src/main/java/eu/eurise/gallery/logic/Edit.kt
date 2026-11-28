package eu.eurise.gallery.logic

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Le regolazioni, da -1 a 1 (0 lascia com'è). Luce, contrasto, saturazione, calore e tinta sono una matrice di colore
 * ([adjustMatrix]); ombre, alte luci, atmosfera, vividezza, curve, struttura e nitidezza si fanno sui pixel ([develop]);
 * la vignetta è un velo ai bordi.
 */
data class Adjust(
    val light: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val shadows: Float = 0f,
    val highlights: Float = 0f,
    val vignette: Float = 0f,
    /** Atmosfera: ombre più aperte, alte luci trattenute e colori un po' più pieni, tutto insieme. */
    val ambiance: Float = 0f,
    /** Vividezza: come la saturazione, ma soprattutto sui colori spenti. */
    val vibrance: Float = 0f,
    /** Tinta: verde (negativa) o magenta (positiva), insieme al calore per il bianco giusto. */
    val tint: Float = 0f,
    /** Struttura: contrasto dei dettagli medi (trama, nuvole, tessuti). */
    val structure: Float = 0f,
    /** Nitidezza: bordi fini più netti. */
    val sharpen: Float = 0f,
    val curves: Curves = Curves(),
) {
    val isNeutral: Boolean get() = matrixNeutral && !needsPixels && vignette == 0f
    val matrixNeutral: Boolean get() = light == 0f && contrast == 0f && saturation == 0f && warmth == 0f && tint == 0f
    val hasCurve: Boolean get() = shadows != 0f || highlights != 0f
    /** Serve il lavoro sui pixel (non basta la matrice). */
    val needsPixels: Boolean get() = hasCurve || ambiance != 0f || vibrance != 0f || structure != 0f || sharpen != 0f || !curves.isNeutral

    operator fun plus(o: Adjust) = Adjust(
        (light + o.light).coerceIn(-1f, 1f), (contrast + o.contrast).coerceIn(-1f, 1f), (saturation + o.saturation).coerceIn(-1f, 1f),
        (warmth + o.warmth).coerceIn(-1f, 1f), (shadows + o.shadows).coerceIn(-1f, 1f), (highlights + o.highlights).coerceIn(-1f, 1f),
        (vignette + o.vignette).coerceIn(-1f, 1f), (ambiance + o.ambiance).coerceIn(-1f, 1f), (vibrance + o.vibrance).coerceIn(-1f, 1f),
        (tint + o.tint).coerceIn(-1f, 1f), (structure + o.structure).coerceIn(-1f, 1f), (sharpen + o.sharpen).coerceIn(-1f, 1f),
        // Le curve non si sommano: valgono quelle fatte a mano, altrimenti quelle del filtro.
        if (curves.isNeutral) o.curves else curves,
    )

    operator fun times(k: Float) = Adjust(
        light * k, contrast * k, saturation * k, warmth * k, shadows * k, highlights * k, vignette * k,
        ambiance * k, vibrance * k, tint * k, structure * k, sharpen * k,
        Curves(curves.luma.scaled(k), curves.red.scaled(k), curves.green.scaled(k), curves.blue.scaled(k)),
    )
}

/** Una curva dosata: i punti si avvicinano alla diagonale. */
private fun List<CurvePoint>.scaled(k: Float) = map { CurvePoint(it.x, it.x + (it.y - it.x) * k) }

/** Punti di una curva scritti in breve: x1, y1, x2, y2… */
private fun pts(vararg v: Float) = List(v.size / 2) { CurvePoint(v[it * 2], v[it * 2 + 1]) }

/**
 * I filtri (29 novembre 2026, rifatti dopo la prova del proprietario: «piuttosto brutti»). Prima erano spostamenti
 * piatti di colore (il calore sommava rosso e toglieva blu anche ai neri e ai bianchi, che diventavano sporchi) e
 * contrasto lineare che bruciava. Ora ognuno è fatto come i filtri delle app migliori: curve di tono morbide, una per la
 * luminosità e una per colore (ombre e luci virano in modo diverso, nero e bianco restano puliti), vividezza al posto
 * della saturazione dove serve, così la pelle non diventa arancione. Si dosano con l'intensità ([Adjust.times]).
 */
enum class Look(val adjust: Adjust) {
    None(Adjust()),
    /** Pulito e luminoso: toni medi un po' più chiari, appena più colore sui toni spenti. */
    Luce(Adjust(vibrance = 0.22f, curves = Curves(luma = pts(0.25f, 0.27f, 0.5f, 0.56f, 0.8f, 0.85f)))),
    /** Caldo dorato di fine giornata: luci verso l'oro, ombre neutre, contrasto morbido. */
    Lisbona(Adjust(vibrance = 0.25f, curves = Curves(
        luma = pts(0.25f, 0.23f, 0.75f, 0.78f),
        red = pts(0.5f, 0.53f, 0.8f, 0.85f),
        blue = pts(0.25f, 0.25f, 0.5f, 0.46f, 0.8f, 0.74f),
    ))),
    /** Estate al mare: chiara, cieli e acqua più azzurri, pelle calda. */
    Riviera(Adjust(vibrance = 0.35f, curves = Curves(
        luma = pts(0.5f, 0.55f),
        red = pts(0.7f, 0.74f),
        blue = pts(0.3f, 0.33f, 0.6f, 0.62f),
    ))),
    /** Pastello e arioso: neri sollevati, luci trattenute, colori più tenui. */
    Perla(Adjust(saturation = -0.15f, curves = Curves(
        luma = pts(0f, 0.07f, 0.5f, 0.57f, 1f, 0.97f),
        blue = pts(0.5f, 0.52f),
    ))),
    /** Pellicola da ritratto: nero opaco, ombre appena fredde e luci calde, colore sobrio. */
    Pellicola(Adjust(saturation = -0.1f, vibrance = 0.1f, curves = Curves(
        luma = pts(0f, 0.05f, 0.25f, 0.26f, 0.75f, 0.78f, 1f, 0.96f),
        red = pts(0.25f, 0.24f, 0.75f, 0.79f),
        blue = pts(0f, 0.07f, 0.5f, 0.48f, 1f, 0.92f),
    ))),
    /** Da cinema: ombre verso il petrolio, luci verso l'arancio, contrasto deciso. */
    Notte(Adjust(saturation = -0.05f, curves = Curves(
        luma = pts(0.25f, 0.2f, 0.75f, 0.8f),
        red = pts(0.25f, 0.21f, 0.75f, 0.8f),
        green = pts(0.25f, 0.26f),
        blue = pts(0.25f, 0.31f, 0.75f, 0.7f),
    ))),
    /** Nordico: freddo, chiaro e quieto, colori smorzati. */
    Nord(Adjust(saturation = -0.3f, curves = Curves(
        luma = pts(0f, 0.04f, 0.5f, 0.54f),
        red = pts(0.5f, 0.48f),
        blue = pts(0.5f, 0.54f),
    ))),
    /** Colori pieni senza bruciare la pelle: vividezza alta e un poco di contrasto. */
    Vivace(Adjust(vibrance = 0.5f, saturation = 0.1f, curves = Curves(luma = pts(0.25f, 0.22f, 0.75f, 0.79f)))),
    /** Bianco e nero deciso, con neri profondi. */
    BiancoNero(Adjust(saturation = -1f, curves = Curves(luma = pts(0.25f, 0.19f, 0.75f, 0.83f)))),
    /** Bianco e nero morbido e argentato, nero opaco. */
    Argento(Adjust(saturation = -1f, curves = Curves(luma = pts(0f, 0.08f, 0.5f, 0.53f, 1f, 0.95f)))),
}

/**
 * La curva di ombre e alte luci: per ogni valore 0..255 il nuovo valore. Le ombre agiscono sui toni scuri, le alte
 * luci su quelli chiari; il peso resta basso agli estremi, così il nero e il bianco non si spostano e la curva sale sempre.
 */
fun toneLut(shadows: Float, highlights: Float): IntArray = IntArray(256) { v ->
    val x = v / 255f
    val ws = 4f * x * (1 - x) * (1 - x)
    val wh = 4f * x * x * (1 - x)
    ((x + 0.22f * shadows * ws + 0.22f * highlights * wh).coerceIn(0f, 1f) * 255f + 0.5f).toInt()
}

/**
 * "Automatico": luce e contrasto proposti dall'istogramma della luminosità (256 valori). Una foto scura si schiarisce,
 * una slavata prende contrasto; una foto già equilibrata resta quasi com'è.
 */
fun autoAdjust(histogram: IntArray): Adjust {
    val total = histogram.sum().takeIf { it > 0 } ?: return Adjust()
    var mean = 0.0
    histogram.forEachIndexed { i, n -> mean += i.toDouble() * n }
    mean /= total * 255.0
    fun percentile(p: Double): Int {
        var acc = 0L
        histogram.forEachIndexed { i, n -> acc += n; if (acc >= total * p) return i }
        return 255
    }
    val spread = (percentile(0.98) - percentile(0.02)) / 255f
    val light = ((0.48 - mean) * 1.3).toFloat().coerceIn(-0.45f, 0.45f)
    val contrast = ((0.82f - spread) * 1.1f).coerceIn(-0.2f, 0.5f)
    val shadows = if (mean < 0.35) 0.3f else 0f
    return Adjust(light = light.round2(), contrast = contrast.round2(), shadows = shadows)
}

private fun Float.round2() = (this * 100).roundToInt() / 100f

/** Matrice di colore 4×5 di Android e Compose, con gli scostamenti in 0..255. */
fun adjustMatrix(a: Adjust): FloatArray {
    val s = 1f + a.saturation
    val c = 1f + a.contrast * 0.6f
    val shift = 127.5f * (1 - c) + a.light * 70f
    val r = 0.2126f * (1 - s)
    val g = 0.7152f * (1 - s)
    val b = 0.0722f * (1 - s)
    return floatArrayOf(
        (r + s) * c, g * c, b * c, 0f, shift + a.warmth * 28f,
        r * c, (g + s) * c, b * c, 0f, shift - a.tint * 28f,
        r * c, g * c, (b + s) * c, 0f, shift - a.warmth * 28f,
        0f, 0f, 0f, 1f, 0f,
    )
}

/** Ritaglio in frazioni dell'immagine (0..1). */
data class Crop(val left: Float = 0f, val top: Float = 0f, val right: Float = 1f, val bottom: Float = 1f) {
    val isFull: Boolean get() = left == 0f && top == 0f && right == 1f && bottom == 1f
}

/** Il ritaglio in pixel: x, y, larghezza e altezza, sempre dentro l'immagine e mai vuoto. */
fun cropPixels(crop: Crop, width: Int, height: Int): IntArray {
    val x = (crop.left * width).roundToInt().coerceIn(0, width - 1)
    val y = (crop.top * height).roundToInt().coerceIn(0, height - 1)
    val w = ((crop.right - crop.left) * width).roundToInt().coerceIn(1, width - x)
    val h = ((crop.bottom - crop.top) * height).roundToInt().coerceIn(1, height - y)
    return intArrayOf(x, y, w, h)
}

/**
 * Le maniglie del riquadro: 0..3 angoli (alto-sinistra, alto-destra, basso-sinistra, basso-destra), 4 tutto il
 * riquadro, 5..8 i lati (sinistra, alto, destra, basso).
 */
object CropHandle {
    const val MOVE = 4
    const val LEFT = 5
    const val TOP = 6
    const val RIGHT = 7
    const val BOTTOM = 8
}

/**
 * Quale maniglia c'è sotto il dito in ([x], [y]) (frazioni dell'immagine), con tolleranza [tolX] e [tolY]: prima gli
 * angoli, poi i lati, altrimenti si sposta tutto il riquadro. Prima si potevano prendere solo gli angoli: un lato
 * toccato spostava tutto (29 novembre 2026, dopo la prova del proprietario).
 */
fun cropHandleAt(crop: Crop, x: Float, y: Float, tolX: Float, tolY: Float): Int {
    val corners = listOf(crop.left to crop.top, crop.right to crop.top, crop.left to crop.bottom, crop.right to crop.bottom)
    corners.withIndex()
        .filter { (_, c) -> abs(c.first - x) < tolX && abs(c.second - y) < tolY }
        .minByOrNull { (_, c) -> abs(c.first - x) / tolX + abs(c.second - y) / tolY }
        ?.let { return it.index }
    val inY = y > crop.top - tolY && y < crop.bottom + tolY
    val inX = x > crop.left - tolX && x < crop.right + tolX
    val sides = listOfNotNull(
        (abs(x - crop.left) / tolX).takeIf { it < 1f && inY }?.let { CropHandle.LEFT to it },
        (abs(x - crop.right) / tolX).takeIf { it < 1f && inY }?.let { CropHandle.RIGHT to it },
        (abs(y - crop.top) / tolY).takeIf { it < 1f && inX }?.let { CropHandle.TOP to it },
        (abs(y - crop.bottom) / tolY).takeIf { it < 1f && inX }?.let { CropHandle.BOTTOM to it },
    )
    return sides.minByOrNull { it.second }?.first ?: CropHandle.MOVE
}

/** Sposta un angolo, un lato o tutto il riquadro senza uscire dall'immagine e senza farlo più piccolo di [min]. */
fun dragCrop(crop: Crop, corner: Int, dx: Float, dy: Float, min: Float = 0.08f): Crop {
    fun l() = (crop.left + dx).coerceIn(0f, crop.right - min)
    fun r() = (crop.right + dx).coerceIn(crop.left + min, 1f)
    fun t() = (crop.top + dy).coerceIn(0f, crop.bottom - min)
    fun b() = (crop.bottom + dy).coerceIn(crop.top + min, 1f)
    return when (corner) {
        0 -> crop.copy(left = l(), top = t())
        1 -> crop.copy(right = r(), top = t())
        2 -> crop.copy(left = l(), bottom = b())
        3 -> crop.copy(right = r(), bottom = b())
        CropHandle.LEFT -> crop.copy(left = l())
        CropHandle.TOP -> crop.copy(top = t())
        CropHandle.RIGHT -> crop.copy(right = r())
        CropHandle.BOTTOM -> crop.copy(bottom = b())
        else -> {
            val w = crop.right - crop.left
            val h = crop.bottom - crop.top
            val nl = (crop.left + dx).coerceIn(0f, 1f - w)
            val nt = (crop.top + dy).coerceIn(0f, 1f - h)
            Crop(nl, nt, nl + w, nt + h)
        }
    }
}

/** Come appare una scritta: normale, marcata, su un fondo arrotondato o con il contorno. */
enum class MarkStyle { Plain, Bold, Box, Outline }

/** Una scritta: centro in frazioni dell'immagine, grandezza in frazioni del lato corto, così regge le rotazioni. */
data class TextMark(val id: Long, val text: String, val x: Float, val y: Float, val size: Float, val color: Int, val style: MarkStyle = MarkStyle.Bold)

/** La punta del tratto: penna, pennarello (più morbido e largo), evidenziatore (trasparente, a punta piatta). */
enum class Nib { Pen, Marker, Highlighter }

/** Un tratto a mano libera, con le stesse misure di [TextMark]. */
data class InkStroke(val points: List<Pair<Float, Float>>, val width: Float, val color: Int, val nib: Nib = Nib.Pen)

/** La gomma: toglie i tratti che passano entro [radius] (frazioni dell'immagine) dal punto toccato. */
fun erase(strokes: List<InkStroke>, x: Float, y: Float, radius: Float): List<InkStroke> =
    strokes.filterNot { s -> s.points.any { (px, py) -> (px - x) * (px - x) + (py - y) * (py - y) < radius * radius } }

/** Tutto ciò che si è fatto a una foto; l'originale non si tocca mai. */
data class EditState(
    val turns: Int = 0,
    val flip: Boolean = false,
    val straighten: Float = 0f,
    val crop: Crop = Crop(),
    val adjust: Adjust = Adjust(),
    val texts: List<TextMark> = emptyList(),
    val strokes: List<InkStroke> = emptyList(),
    val look: Look = Look.None,
    val lookStrength: Float = 1f,
    /** Una modalità tua scelta tra i filtri (prende il posto di [look]). */
    val mine: SavedLook? = null,
    /** Prospettiva raddrizzata (tavola GalProspettiva): si applica subito dopo rotazione e specchio. */
    val perspective: Perspective = Perspective(),
    /** Bordi aggiunti attorno alla foto ritagliata, alla fine. */
    val expand: Expand = Expand(),
    /** Selettivo, Pennello e Correttivo (tavola GalRitocca): sulla foto, prima delle regolazioni. */
    val retouch: Retouch = Retouch(),
    /** Pennello per passo: dove valgono Regola, Curve e Filtro (tavola GalModifiche). Vuoto = ovunque. */
    val toneMask: StepMask = StepMask(),
    /** Effetti, nell'ordine in cui si applicano (tavola GalEffetti). */
    val effects: List<Effect> = emptyList(),
) {
    /** Le regolazioni a mano più il filtro dosato: quello che si applica davvero. */
    val effective: Adjust get() = when {
        mine != null -> adjust + mine.adjust * lookStrength
        look == Look.None -> adjust
        else -> adjust + look.adjust * lookStrength
    }
}

private fun EditState.mapPoints(map: (Float, Float) -> Pair<Float, Float>) = copy(
    crop = Crop(),
    texts = texts.map { t -> map(t.x, t.y).let { (x, y) -> t.copy(x = x, y = y) } },
    strokes = strokes.map { s -> s.copy(points = s.points.map { (x, y) -> map(x, y) }) },
)

/** Un quarto di giro in senso orario: scritte e tratti girano con la foto, il ritaglio riparte. */
fun EditState.rotated(): EditState = mapPoints { x, y -> (1 - y) to x }.copy(turns = (turns + 1) % 4)

/** Specchio orizzontale di ciò che si vede ora; si applica prima della rotazione, quindi i giri si invertono. */
fun EditState.flipped(): EditState = mapPoints { x, y -> (1 - x) to y }.copy(flip = !flip, turns = (4 - turns) % 4, straighten = -straighten)

/** Ingrandimento che evita angoli vuoti raddrizzando di [degrees] un'immagine di [w] per [h]. */
fun straightenScale(degrees: Float, w: Float, h: Float): Float {
    val a = kotlin.math.abs(Math.toRadians(degrees.toDouble()))
    val c = kotlin.math.cos(a).toFloat()
    val s = kotlin.math.sin(a).toFloat()
    return maxOf((w * c + h * s) / w, (w * s + h * c) / h)
}

/** Il ritaglio più grande del formato chiesto, al centro. [ratio] è il rapporto larghezza/altezza in frazioni dell'immagine. */
fun ratioCrop(ratio: Float): Crop {
    var w = 1f
    var h = 1f / ratio
    if (h > 1f) { h = 1f; w = ratio }
    return Crop((1 - w) / 2, (1 - h) / 2, (1 + w) / 2, (1 + h) / 2)
}

/**
 * Come [dragCrop], tenendo il formato [ratio] (larghezza/altezza in frazioni dell'immagine). Con un angolo resta fermo
 * quello opposto; con un lato resta fermo il lato opposto e l'altra misura cresce dal centro. Arrivato al bordo
 * dell'immagine il riquadro si ferma lì (prima il gesto intero veniva ignorato e il ritaglio sembrava bloccato).
 */
fun dragCropRatio(crop: Crop, corner: Int, dx: Float, dy: Float, ratio: Float, min: Float = 0.08f): Crop {
    val w0 = crop.right - crop.left
    val h0 = crop.bottom - crop.top
    val minW = maxOf(min, min * ratio)
    return when (corner) {
        in 0..3 -> {
            val right = corner == 1 || corner == 3
            val bottom = corner >= 2
            val ax = if (right) crop.left else crop.right
            val ay = if (bottom) crop.top else crop.bottom
            // La misura che il dito chiede: quella delle due (larghezza o altezza) che cambia di più.
            val wx = w0 + if (right) dx else -dx
            val wy = (h0 + if (bottom) dy else -dy) * ratio
            val wanted = if (abs(wx - w0) >= abs(wy - w0)) wx else wy
            val roomW = if (right) 1f - ax else ax
            val roomH = (if (bottom) 1f - ay else ay) * ratio
            val w = wanted.coerceIn(minW, minOf(roomW, roomH))
            val h = w / ratio
            Crop(
                if (right) ax else ax - w, if (bottom) ay else ay - h,
                if (right) ax + w else ax, if (bottom) ay + h else ay,
            )
        }
        CropHandle.LEFT, CropHandle.RIGHT -> {
            val right = corner == CropHandle.RIGHT
            val ax = if (right) crop.left else crop.right
            val cy = (crop.top + crop.bottom) / 2
            val roomW = if (right) 1f - ax else ax
            val roomH = 2f * minOf(cy, 1f - cy) * ratio
            val w = (w0 + if (right) dx else -dx).coerceIn(minW, minOf(roomW, roomH))
            val h = w / ratio
            Crop(if (right) ax else ax - w, cy - h / 2, if (right) ax + w else ax, cy + h / 2)
        }
        CropHandle.TOP, CropHandle.BOTTOM -> {
            val bottom = corner == CropHandle.BOTTOM
            val ay = if (bottom) crop.top else crop.bottom
            val cx = (crop.left + crop.right) / 2
            val roomH = if (bottom) 1f - ay else ay
            val roomW = 2f * minOf(cx, 1f - cx)
            val h = (h0 + if (bottom) dy else -dy).coerceIn(minW / ratio, minOf(roomH, roomW / ratio))
            val w = h * ratio
            Crop(cx - w / 2, if (bottom) ay else ay - h, cx + w / 2, if (bottom) ay + h else ay)
        }
        else -> dragCrop(crop, corner, dx, dy)
    }
}
