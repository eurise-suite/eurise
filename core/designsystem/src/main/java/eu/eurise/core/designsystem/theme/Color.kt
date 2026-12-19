package eu.eurise.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * Palette della suite. Tema chiaro "Perla": grigio caldo appena accennato con schede bianche.
 * Tema scuro "Notte": blu-grafite, superfici più chiare man mano che salgono, accento azzurro.
 * Accenti di brand: blu notte, salvia, ottone, borgogna.
 */
internal object EurisePalette {
    // Perla
    val Perla = Color(0xFFF4F4F1)
    val Bianco = Color(0xFFFFFFFF)
    val PerlaScura = Color(0xFFE9E9E4)
    val PerlaBordo = Color(0xFFDADAD3)
    val Carbone = Color(0xFF1E1D1B)
    val TestoTenue = Color(0xFF56564F)

    val BluNotte = Color(0xFF1F2A44)
    // Accento blu della suite (design unico, 12 dicembre 2026): sfumatura da AccentoAlto ad Accento, testo bianco sopra.
    val Accento = Color(0xFF2E5AA6)
    val AccentoAlto = Color(0xFF4074C9)
    val AccentoVelo = Color(0xFFE6ECF7)
    val AccentoInchiostro = Color(0xFF2A559F)
    val BluNotteChiaro = Color(0xFFDDE3F0)
    val Salvia = Color(0xFF4F6B5A)
    val SalviaChiara = Color(0xFFDCE7DF)
    val Ottone = Color(0xFF85672B)
    val OttoneChiaro = Color(0xFFF2E6CC)
    val Borgogna = Color(0xFF8C2F39)
    val BorgognaChiara = Color(0xFFF6DADC)

    // Notte
    val NotteFondo = Color(0xFF14171C)
    val NotteSuperficie = Color(0xFF1C2027)
    val NotteRilievo = Color(0xFF262B33)
    val NotteBordo = Color(0xFF323843)
    val NotteTesto = Color(0xFFECE9E3)
    val NotteTestoTenue = Color(0xFFA4A9B2)
    val Azzurro = Color(0xFFA6C3F7)
    val AzzurroBasso = Color(0xFF7FA5E8)
    val AzzurroScuro = Color(0xFF14203A)
    val AzzurroVelo = Color(0xFF2C3A57)
    val SalviaNotte = Color(0xFF93BBA0)
    val OttoneNotte = Color(0xFFD2B06A)
    val BorgognaNotte = Color(0xFFE8939B)
}

/** Colori della suite che Material 3 non prevede: vetro, linea dell'ora attuale, veli del calendario. */
@Immutable
data class EuriseExtraColors(
    /** Tinta del vetro satinato (barra delle sezioni, testate fisse). */
    val glass: Color,
    /** Contorno del vetro: appena percettibile. */
    val glassOutline: Color,
    /** Capsula della voce attiva dentro una pillola di vetro. */
    val glassSelected: Color,
    /** Linea e punto dell'ora attuale. */
    val now: Color,
    /** Velo sulla colonna di oggi nelle griglie orarie. */
    val todayVeil: Color,
    /** Velo appena percettibile su sabato e domenica. */
    val weekendVeil: Color,
    /** Linee della griglia oraria. */
    val grid: Color,
    val isDark: Boolean,
    /** Fondo delle schermate: una sfumatura solo di chiaro-scuro attorno a Perla (o a Notte), dall'alto al basso. */
    val groundTop: Color = Color(0xFFF7F7F4),
    val groundBottom: Color = Color(0xFFEAEAE5),
    /**
     * Superficie satinata (schede, tasti, barre): sfumatura verticale leggera e ombra morbida intorno, nessun bordo.
     * Quasi piena (proprietario, 13 dicembre 2026): con meno opacità il disegno del fondo e il testo che scorre sotto
     * trasparivano e facevano un brutto effetto; resta solo un accenno di vetro.
     */
    val satinTop: Color = Color(0xF5FFFFFF),
    val satinBottom: Color = Color(0xEDFCFCFA),
    val satinShadow: Color = Color(0x2E1E1D1B),
    /**
     * Superficie d'accento: sfumatura in diagonale dal più chiaro al più scuro con l'accento nel mezzo, e ombra del suo
     * colore (proprietario, 19 dicembre 2026: di giorno la «Decisa», di notte la «Media», tela «Accento, date e Chat»).
     */
    val accentTop: Color = Color(0xFF4A7DD1),
    val accentMid: Color = Color(0xFF2E5AA6),
    val accentBottom: Color = Color(0xFF1A3A70),
    val accentShadow: Color = Color(0x662E5AA6),
    /** Contorno dei cerchi da spuntare non ancora spuntati. */
    val checkRing: Color = Color(0xFFA3A39B),
    /** Voce scelta dentro la capsula dei filtri: piena, sopra il vetro. */
    val chipSelected: Color = Color(0xFFFFFFFF),
)

internal val PerlaExtra = EuriseExtraColors(
    glass = Color(0xD9FFFFFF), // più pieno: senza sfocatura il testo sotto traspariva (13 dicembre 2026)
    glassOutline = Color(0x0A1E1D1B),
    glassSelected = Color(0xE6FFFFFF),
    now = EurisePalette.Borgogna,
    todayVeil = Color(0x0F1F2A44),
    weekendVeil = Color(0x0656564F),
    grid = Color(0xFFE4E4DE),
    isDark = false,
)

internal val NotteExtra = EuriseExtraColors(
    glass = Color(0xD9262C36),
    glassOutline = Color(0x0AFFFFFF),
    glassSelected = Color(0xF2262B33),
    now = EurisePalette.BorgognaNotte,
    todayVeil = Color(0x12A9C1F2),
    weekendVeil = Color(0x06A4A9B2),
    grid = Color(0xFF20252D),
    isDark = true,
    groundTop = Color(0xFF171A20),
    groundBottom = Color(0xFF101317),
    satinTop = Color(0xF2262B33),
    satinBottom = Color(0xEB20252C),
    satinShadow = Color(0x80000000),
    accentTop = Color(0xFFC3D7FA),
    accentMid = Color(0xFFA6C3F7),
    accentBottom = Color(0xFF7FA5E8),
    accentShadow = Color(0x66000000),
    checkRing = Color(0x6BECE9E3),
    chipSelected = Color(0xFF353B46),
)

val LocalEuriseColors = staticCompositionLocalOf { PerlaExtra }
