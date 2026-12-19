package eu.eurise.core.suite

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Message
import android.os.Messenger
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * «Togli dati personali» nelle foto (tavole del 19 dicembre 2026). Eurise Leggi legge il testo sul telefono
 * ([ReadContract], servizio aperto solo alle app con la stessa firma), [Sensibili] trova i dati, e la copia da
 * condividere si ridisegna con un riquadro nero pieno sopra ogni dato scelto: i pixel sotto non ci sono più.
 * L'originale non si tocca mai; la copia coperta non porta con sé i dati della foto (EXIF). Senza Leggi la scelta non
 * compare ([leggiInstallata]).
 */
object CopriDati {
    /** Una parola letta, con il suo riquadro nei pixel dell'immagine letta e la riga a cui appartiene. */
    class Parola(val testo: String, val l: Int, val t: Int, val r: Int, val b: Int, val riga: Int)

    /** Una foto letta: [larghezza]×[altezza] sono i pixel dell'immagine che Leggi ha letto (può averla ridotta). */
    class Pagina(val parole: List<Parola>, val larghezza: Int, val altezza: Int)

    /** Un dato trovato sulla foto, con i riquadri (uno per riga) in pixel della [Pagina]. */
    class Dato(val trovato: Sensibili.Trovato, val riquadri: List<IntArray>)

    sealed interface Lettura {
        class Fatta(val pagine: List<Pagina>) : Lettura
        data object SenzaLeggi : Lettura
        /** Leggi c'è, ma manca la lingua: si scarica aprendo Leggi. */
        data object SenzaLingua : Lettura
        data object NonRiuscita : Lettura
    }

    fun leggiPackage(context: Context) = CardContract.readPackage(context.packageName.endsWith(".debug"))

    fun leggiInstallata(context: Context): Boolean = SuiteAccess.isSuitePackage(context, leggiPackage(context))

    private const val TEMPO_MS = 120_000L

    /**
     * Fa leggere a Leggi le foto [foto] (indirizzi `content://` del FileProvider di questa app, al massimo
     * [ReadContract.MAX_PAGES] per volta). Il permesso di lettura va solo a Leggi e si toglie subito dopo.
     * Bloccante: da chiamare fuori dal thread principale.
     */
    fun leggi(context: Context, foto: List<Uri>): Lettura {
        if (foto.isEmpty()) return Lettura.Fatta(emptyList())
        val pkg = leggiPackage(context)
        if (!leggiInstallata(context)) return Lettura.SenzaLeggi
        val out = ArrayList<Pagina>()
        for (gruppo in foto.chunked(ReadContract.MAX_PAGES)) {
            gruppo.forEach { context.grantUriPermission(pkg, it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val r = try { chiedi(context.applicationContext, pkg, gruppo) } finally {
                gruppo.forEach { runCatching { context.revokeUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
            }
            when (r) {
                is Lettura.Fatta -> out += r.pagine
                else -> return r
            }
        }
        return Lettura.Fatta(out)
    }

    private fun chiedi(context: Context, pkg: String, foto: List<Uri>): Lettura {
        val fine = CountDownLatch(1)
        var risposta: Lettura = Lettura.NonRiuscita
        val thread = HandlerThread("eurise-copri").apply { start() }
        val risposte = Messenger(Handler(thread.looper) { msg ->
            if (msg.what == ReadContract.MSG_RESULT) { risposta = leggiRisposta(msg.data); fine.countDown() }
            true
        })
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                val m = Message.obtain(null, ReadContract.MSG_READ).apply {
                    data = Bundle().apply { putParcelableArrayList(ReadContract.KEY_PAGES, ArrayList(foto)) }
                    replyTo = risposte
                }
                runCatching { Messenger(service).send(m) }.onFailure { fine.countDown() }
            }
            override fun onServiceDisconnected(name: ComponentName) { fine.countDown() }
            override fun onBindingDied(name: ComponentName) { fine.countDown() }
            override fun onNullBinding(name: ComponentName) { fine.countDown() }
        }
        val legato = runCatching { context.bindService(Intent(ReadContract.ACTION_READ).setPackage(pkg), conn, Context.BIND_AUTO_CREATE) }.getOrDefault(false)
        try {
            if (!legato) return Lettura.NonRiuscita
            fine.await(TEMPO_MS, TimeUnit.MILLISECONDS)
            return risposta
        } finally {
            if (legato) runCatching { context.unbindService(conn) }
            thread.quitSafely()
        }
    }

    private fun leggiRisposta(data: Bundle): Lettura {
        when (data.getString(ReadContract.KEY_ERROR)) {
            null -> Unit
            ReadContract.ERROR_NO_MODEL -> return Lettura.SenzaLingua
            else -> return Lettura.NonRiuscita
        }
        val parole = data.getStringArrayList(ReadContract.KEY_WORDS) ?: return Lettura.NonRiuscita
        val misure = data.getIntArray(ReadContract.KEY_SIZES) ?: return Lettura.NonRiuscita
        if (misure.size != parole.size * 2) return Lettura.NonRiuscita
        return Lettura.Fatta(parole.indices.map { i -> Pagina(daTsv(parole[i]), misure[2 * i], misure[2 * i + 1]) })
    }

    /** Le parole dal TSV di Tesseract (livello 5 = parola: blocco, paragrafo, riga, riquadro, fiducia, testo). */
    fun daTsv(tsv: String): List<Parola> = tsv.lineSequence().mapNotNull { row ->
        val p = row.split('\t')
        if (p.size < 12 || p[0].toIntOrNull() != 5) return@mapNotNull null
        val testo = p.subList(11, p.size).joinToString("\t").trim()
        if (testo.isEmpty()) return@mapNotNull null
        val n = p.subList(2, 10).map { it.toIntOrNull() ?: return@mapNotNull null }
        if (n[6] <= 0 || n[7] <= 0) return@mapNotNull null
        Parola(testo, n[4], n[5], n[4] + n[6], n[5] + n[7], (n[0] * 1000 + n[1]) * 1000 + n[2])
    }.toList()

    /**
     * I dati sulla pagina: il testo si ricompone parola per parola (spazio tra le parole, a capo tra le righe), così
     * ogni dato trovato sa quali parole copre; i riquadri delle parole della stessa riga si uniscono in uno.
     */
    fun trova(p: Pagina, regole: Sensibili.Regole): List<Dato> {
        val testo = StringBuilder()
        val inizi = IntArray(p.parole.size)
        var riga = Int.MIN_VALUE
        p.parole.forEachIndexed { i, w ->
            if (i > 0) testo.append(if (w.riga != riga) '\n' else ' ')
            riga = w.riga
            inizi[i] = testo.length
            testo.append(w.testo)
        }
        return Sensibili.cerca(testo.toString(), regole).mapNotNull { f ->
            val coperte = p.parole.indices.filter { i -> inizi[i] < f.end && f.start < inizi[i] + p.parole[i].testo.length }
            if (coperte.isEmpty()) return@mapNotNull null
            val riquadri = coperte.groupBy { p.parole[it].riga }.values.map { ws ->
                intArrayOf(ws.minOf { p.parole[it].l }, ws.minOf { p.parole[it].t }, ws.maxOf { p.parole[it].r }, ws.maxOf { p.parole[it].b })
            }
            Dato(f, riquadri)
        }
    }

    /** Lato lungo della copia dritta: basta per leggere il testo e per condividere un documento fotografato. */
    const val LATO_MAX = 4000

    /**
     * Una copia dritta di [foto] in JPEG (girata come la mostra la Galleria, lato lungo al massimo [LATO_MAX]): Leggi
     * legge i pixel senza guardare l'orientamento, e una foto fatta in verticale è spesso salvata di lato. Su questa
     * copia si legge e si copre, così i riquadri cadono al posto giusto. Il file di partenza si cancella.
     */
    fun dritta(foto: File): File {
        val bmp: Bitmap = if (android.os.Build.VERSION.SDK_INT >= 28) {
            android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(foto)) { d, info, _ ->
                val lato = maxOf(info.size.width, info.size.height)
                if (lato > LATO_MAX) {
                    val k = LATO_MAX.toFloat() / lato
                    d.setTargetSize((info.size.width * k).toInt().coerceAtLeast(1), (info.size.height * k).toInt().coerceAtLeast(1))
                }
                d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                d.isMutableRequired = true
            }
        } else {
            val limiti = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(foto.path, limiti)
            var campione = 1
            while (maxOf(limiti.outWidth, limiti.outHeight) / (campione * 2) >= LATO_MAX) campione *= 2
            val grezza = BitmapFactory.decodeFile(foto.path, BitmapFactory.Options().apply { inSampleSize = campione })
                ?: throw java.io.IOException("Foto illeggibile")
            val gradi = when (runCatching { ExifInterface(foto.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f; ExifInterface.ORIENTATION_ROTATE_180 -> 180f; ExifInterface.ORIENTATION_ROTATE_270 -> 270f; else -> 0f
            }
            if (gradi == 0f) grezza else Bitmap.createBitmap(grezza, 0, 0, grezza.width, grezza.height, android.graphics.Matrix().apply { postRotate(gradi) }, true)
                .also { if (it !== grezza) grezza.recycle() }
        }
        val out = File(foto.path.substringBeforeLast('.') + "-dritta.jpg")
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        bmp.recycle()
        if (out != foto) foto.delete()
        return out
    }

    /**
     * Copre sulla copia dritta [foto] (da [dritta]) ogni riquadro di [riquadri], dati in pixel dell'immagine letta
     * ([larghezza]×[altezza], si scalano sulla foto): un rettangolo nero pieno, con un piccolo margine perché i bordi
     * delle lettere non restino a vista. Riscrive il file e lo restituisce.
     */
    fun copri(foto: File, larghezza: Int, altezza: Int, riquadri: List<IntArray>): File {
        if (riquadri.isEmpty()) return foto
        val opzioni = BitmapFactory.Options().apply { inMutable = true; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bmp = BitmapFactory.decodeFile(foto.path, opzioni) ?: throw java.io.IOException("Foto illeggibile")
        val sx = bmp.width / larghezza.coerceAtLeast(1).toFloat()
        val sy = bmp.height / altezza.coerceAtLeast(1).toFloat()
        val nero = Paint().apply { color = android.graphics.Color.BLACK; style = Paint.Style.FILL }
        val c = Canvas(bmp)
        for (q in riquadri) {
            val m = 0.18f * (q[3] - q[1]) * sy + 2f
            c.drawRect(q[0] * sx - m, q[1] * sy - m, q[2] * sx + m, q[3] * sy + m, nero)
        }
        foto.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        bmp.recycle()
        return foto
    }

    /** Una foto pronta da rivedere: la copia dritta [file], come l'ha letta Leggi e i dati trovati. */
    class DaCoprire(val file: File, val pagina: Pagina, val dati: List<Dato>)

    sealed interface Preparate {
        class Pronte(val foto: List<DaCoprire>) : Preparate
        class Problema(val lettura: Lettura) : Preparate
    }

    /**
     * Tutto il giro prima della schermata «Dati personali trovati»: per ogni foto (copie in cache di questa app) una
     * copia dritta, la lettura con Leggi ([uri] la rende raggiungibile dal FileProvider di questa app) e la ricerca con
     * [regole]. I video e i file che non sono foto vanno lasciati fuori da chi chiama. Bloccante: fuori dal thread principale.
     */
    fun prepara(context: Context, foto: List<File>, uri: (File) -> Uri, regole: Sensibili.Regole): Preparate {
        val dritte = foto.map { dritta(it) }
        return when (val l = leggi(context, dritte.map(uri))) {
            is Lettura.Fatta -> Preparate.Pronte(dritte.indices.map { i -> l.pagine[i].let { p -> DaCoprire(dritte[i], p, trova(p, regole)) } })
            else -> Preparate.Problema(l)
        }
    }

    /** Copre su ogni foto i dati scelti ([scelti]: per foto, gli indici in [DaCoprire.dati]) e restituisce i file. */
    fun applica(foto: List<DaCoprire>, scelti: List<Set<Int>>): List<File> = foto.mapIndexed { i, f ->
        val riquadri = f.dati.filterIndexed { j, _ -> j in scelti.getOrElse(i) { emptySet() } }.flatMap { it.riquadri }
        copri(f.file, f.pagina.larghezza, f.pagina.altezza, riquadri)
    }
}
