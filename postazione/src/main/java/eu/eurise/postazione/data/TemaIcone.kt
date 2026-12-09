package eu.eurise.postazione.data

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Il tema delle icone della Postazione (richiesta del proprietario, 9 dicembre 2026; nella Scrivania c'era già).
 * - [BOLLE]: le icone a bolle della tavola «Le icone a bolle», chiare di giorno e scure di notte (di base);
 * - [CHIARE] e [SCURE]: le stesse bolle, sempre chiare o sempre scure;
 * - [ORIGINALI]: le icone come le disegna ogni app (anche le nostre), senza la bolla;
 * - `pack:<pacchetto>`: un pacchetto di icone installato (formato dei launcher, `IconPacks`); le app che il pacchetto
 *   non copre tengono la loro icona originale, come nella Scrivania.
 * I siti messi nei gruppi non hanno un'icona loro: restano l'iniziale nella bolla (chiara o scura come il tema).
 */
object TemaIcone {
    const val BOLLE = "bolle"
    const val CHIARE = "chiare"
    const val SCURE = "scure"
    const val ORIGINALI = "originali"
    private const val PACK = "pack:"

    fun pacchetto(nome: String) = PACK + nome

    /** Il pacchetto di icone del tema, se è un pacchetto. */
    fun pacchettoDi(tema: String): String? = tema.removePrefix(PACK).takeIf { tema.startsWith(PACK) && it.isNotBlank() }

    /** Vero se le icone stanno nella bolla della suite (i tre temi a bolle). */
    fun aBolle(tema: String) = tema == BOLLE || tema == CHIARE || tema == SCURE

    /** La bolla scura? Di base segue la notte; [CHIARE] e [SCURE] la fissano. Vale anche per i siti negli altri temi. */
    fun scura(tema: String, notte: Boolean) = when (tema) {
        CHIARE -> false
        SCURE -> true
        else -> notte
    }

    /** Un valore salvato che non si riconosce (o un pacchetto vuoto) torna alle bolle. */
    fun valido(tema: String?): String = when {
        tema == null -> BOLLE
        tema == BOLLE || tema == CHIARE || tema == SCURE || tema == ORIGINALI -> tema
        pacchettoDi(tema) != null -> tema
        else -> BOLLE
    }
}

/** Il tema delle icone scelto, per tutte le icone della Postazione (dato da `PostazioneScreen`). */
val LocalTemaIcone = staticCompositionLocalOf { TemaIcone.BOLLE }
