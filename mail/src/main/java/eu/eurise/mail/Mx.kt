package eu.eurise.mail

import android.annotation.SuppressLint
import android.net.DnsResolver
import android.os.Build
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * I server di posta di un dominio personale (2 dicembre 2026: il proprietario ha un dominio suo su Infomaniak). Il record
 * MX dice chi riceve la posta del dominio: se è un fornitore della nostra tabella ([Providers.byMx]) si usano i suoi
 * server, senza chiedere nulla alla persona.
 *
 * Privacy e sicurezza: la domanda va al DNS del telefono (o al DNS privato scelto nelle impostazioni di Android), con il
 * solo dominio, come quando l'app si collega al server; nessun servizio esterno. Viene prima delle impostazioni pubbliche
 * di Thunderbird, così per i domini dei fornitori conosciuti il dominio non esce nemmeno verso Thunderbird. La risposta
 * si legge con [Dns.mx], che rifiuta i messaggi storti. Prima di Android 10 (API 29) non c'è e si passa oltre.
 */
object Mx {
    private const val TYPE_MX = 15

    @SuppressLint("WrongConstant") // rawQuery accetta ogni tipo di record; l'annotazione elenca solo A e AAAA.
    fun hosts(domain: String, attesaMs: Long = 5000): List<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || domain.isBlank()) return emptyList()
        val fatto = CountDownLatch(1)
        var risposta: List<String> = emptyList()
        runCatching {
            DnsResolver.getInstance().rawQuery(
                null, domain, DnsResolver.CLASS_IN, TYPE_MX, DnsResolver.FLAG_EMPTY, { it.run() }, null,
                object : DnsResolver.Callback<ByteArray> {
                    override fun onAnswer(answer: ByteArray, rcode: Int) {
                        if (rcode == 0) risposta = Dns.mx(answer)
                        fatto.countDown()
                    }
                    override fun onError(error: DnsResolver.DnsException) { fatto.countDown() }
                },
            )
        }.onFailure { return emptyList() }
        fatto.await(attesaMs, TimeUnit.MILLISECONDS)
        return risposta
    }
}

/** Lettura di una risposta DNS (RFC 1035), solo quanto serve per i record MX. Senza Android: si prova con i test. */
object Dns {
    /** I server MX della risposta, dal più preferito; vuoto se la risposta è storta o non ne ha. */
    fun mx(m: ByteArray): List<String> = runCatching {
        if (m.size < 12) return emptyList()
        val domande = u16(m, 4)
        val risposte = u16(m, 6)
        var p = 12
        repeat(domande) { p = salta(m, p) + 4 }
        val out = mutableListOf<Pair<Int, String>>()
        repeat(risposte) {
            p = salta(m, p)
            val tipo = u16(m, p)
            val lunghezza = u16(m, p + 8)
            val dati = p + 10
            require(dati + lunghezza <= m.size)
            if (tipo == 15 && lunghezza >= 3) out += u16(m, dati) to nome(m, dati + 2)
            p = dati + lunghezza
        }
        out.sortedBy { it.first }.map { it.second }.filter { it.isNotEmpty() }.distinct()
    }.getOrDefault(emptyList())

    private fun u16(m: ByteArray, i: Int): Int {
        require(i + 1 < m.size)
        return ((m[i].toInt() and 0xFF) shl 8) or (m[i + 1].toInt() and 0xFF)
    }

    /** Dove finisce un nome che comincia in [i] (un puntatore occupa due byte). */
    private fun salta(m: ByteArray, i: Int): Int {
        var p = i
        while (true) {
            require(p < m.size)
            val l = m[p].toInt() and 0xFF
            when {
                l == 0 -> return p + 1
                l and 0xC0 == 0xC0 -> return p + 2
                else -> p += l + 1
            }
        }
    }

    /** Il nome che comincia in [i], seguendo i puntatori (al massimo 16, contro i giri chiusi). */
    private fun nome(m: ByteArray, i: Int): String {
        val parti = mutableListOf<String>()
        var p = i
        var salti = 0
        while (true) {
            require(p < m.size)
            val l = m[p].toInt() and 0xFF
            when {
                l == 0 -> break
                l and 0xC0 == 0xC0 -> {
                    require(++salti <= 16)
                    p = ((l and 0x3F) shl 8) or (m[p + 1].toInt() and 0xFF)
                }
                else -> {
                    require(l <= 63 && p + 1 + l <= m.size)
                    parti += String(m, p + 1, l, Charsets.US_ASCII)
                    p += l + 1
                }
            }
        }
        require(parti.sumOf { it.length + 1 } <= 255)
        return parti.joinToString(".").lowercase()
    }
}
