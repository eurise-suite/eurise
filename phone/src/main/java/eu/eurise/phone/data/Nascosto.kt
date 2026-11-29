package eu.eurise.phone.data

import android.content.Context
import android.net.Uri

/**
 * Chiamare con il numero nascosto (richiesta del proprietario, 29 novembre 2026: chiamare i pazienti dal numero privato
 * senza che lo possano salvare e richiamare). Si usa il codice delle reti GSM «#31#» davanti al numero, che nasconde il
 * numero per quella chiamata sola (TIM, Vodafone, WindTre, Iliad e quasi tutti gli operatori; anche in VoLTE). Nessun
 * permesso nuovo, niente cambia nelle impostazioni del telefono.
 *
 * Una persona può essere segnata «sempre nascosto»: allora ogni chiamata a lei (dalla rubrica, dai recenti, da
 * «Richiama») parte nascosta. L'elenco sta nelle preferenze private del Telefono (solo sul telefono).
 */
object Nascosto {
    const val PREFISSO = "#31#"
    private const val PREFS = "nascosto"
    private const val K_SEMPRE = "hidden_always"

    /** Il numero da chiamare con il numero nascosto (una volta sola il prefisso). */
    fun nascondi(number: String): String = if (number.startsWith(PREFISSO)) number else PREFISSO + number

    fun nascosto(number: String): Boolean = number.startsWith(PREFISSO)

    /** Il numero senza il prefisso, per confronti e per il registro. */
    fun senza(number: String): String = number.removePrefix(PREFISSO)

    /** L'indirizzo per il sistema delle chiamate: prefisso «#31#» (codificato da Uri.fromParts) più le cifre. */
    fun uri(number: String, digits: (String) -> String): Uri {
        val nascosta = nascosto(number)
        val cifre = digits(senza(number))
        return Uri.fromParts("tel", if (nascosta) PREFISSO + cifre else cifre, null)
    }

    private fun elenco(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(K_SEMPRE, emptySet()).orEmpty()

    /** Vero se questo numero va chiamato sempre nascosto. */
    fun sempre(context: Context, number: String): Boolean {
        val n = senza(number)
        return n.isNotBlank() && elenco(context).any { PhoneData.same(it, n) }
    }

    /** Segna (o toglie) i numeri di una persona da chiamare sempre nascosti. */
    fun impostaSempre(context: Context, numeri: List<String>, on: Boolean) {
        val puliti = numeri.map { senza(it) }.filter { it.isNotBlank() }
        val prima = elenco(context)
        val dopo = if (on) prima + puliti else prima.filterNot { v -> puliti.any { PhoneData.same(it, v) } }.toSet()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(K_SEMPRE, dopo.toSet()).apply()
    }

    /** Il numero come va chiamato: nascosto se chiesto ora o se la persona è segnata «sempre». */
    fun comeChiamare(context: Context, number: String): String = if (nascosto(number) || sempre(context, number)) nascondi(number) else number
}
