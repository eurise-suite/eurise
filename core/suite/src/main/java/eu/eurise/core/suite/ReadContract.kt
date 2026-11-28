package eu.eurise.core.suite

/**
 * Accordo tra l'app Eurise (Scanner, File, Viaggi) ed Eurise Leggi per leggere il testo delle pagine. L'app si collega al
 * servizio di Leggi (solo app con la stessa firma: permesso della suite) e manda [MSG_READ] con gli indirizzi delle
 * immagini ([KEY_PAGES], letti con un permesso temporaneo); Leggi le legge sul telefono e risponde con [MSG_RESULT]:
 * testo, parole con i riquadri (TSV di Tesseract) e misure dell'immagine letta, pagina per pagina. Leggi non salva nulla.
 */
object ReadContract {
    const val ACTION_READ = "eu.eurise.action.READ_TEXT"
    const val MSG_READ = 1
    const val MSG_RESULT = 2

    /** ArrayList<Uri> delle pagine (JPEG o PNG). */
    const val KEY_PAGES = "pages"
    /** ArrayList<String>: testo di ogni pagina. */
    const val KEY_TEXTS = "texts"
    /** ArrayList<String>: parole di ogni pagina, TSV di Tesseract. */
    const val KEY_WORDS = "words"
    /** IntArray: larghezza e altezza dell'immagine letta, due numeri per pagina (i riquadri sono in questi pixel). */
    const val KEY_SIZES = "sizes"
    /** In caso di problema: [ERROR_NO_MODEL] o [ERROR_FAILED]. */
    const val KEY_ERROR = "error"
    const val ERROR_NO_MODEL = "no_model"
    const val ERROR_FAILED = "failed"

    /** Pagine per richiesta: le risposte passano dal Binder, che ha un limite di dimensione. */
    const val MAX_PAGES = 8

    /**
     * Traduzione di un'inquadratura (Fotocamera, Traduttore): [KEY_IMAGE] è un JPEG in memoria (mai un file), con le
     * lingue [KEY_FROM] e [KEY_TO]. Leggi legge il testo nella lingua di partenza, lo divide in paragrafi, li traduce e
     * risponde [MSG_RESULT] con [KEY_BOXES] (quattro numeri per paragrafo: sinistra, alto, destra, basso, nei pixel
     * dell'immagine), [KEY_TEXTS] (il testo letto), [KEY_TRANSLATIONS] e [KEY_SIZES] (larghezza e altezza). Nulla si salva.
     */
    const val MSG_TRANSLATE_FRAME = 3
    /** ByteArray: l'inquadratura in JPEG, al massimo [MAX_IMAGE_BYTES]. */
    const val KEY_IMAGE = "image"
    const val KEY_FROM = "from"
    const val KEY_TO = "to"
    /** IntArray: i riquadri dei paragrafi, quattro numeri ciascuno. */
    const val KEY_BOXES = "boxes"
    /** ArrayList<String>: le traduzioni, una per paragrafo. */
    const val KEY_TRANSLATIONS = "translations"
    /** Manca la lingua della traduzione: si scarica in Leggi ([TranslateContract.ACTION_LANGUAGES]). */
    const val ERROR_NO_TRANSLATION = "no_translation"
    /** Un'inquadratura per richiesta, abbastanza piccola da passare dal Binder. */
    const val MAX_IMAGE_BYTES = 600_000

    /** Il Traduttore (dentro Leggi): testo, voce e foto. */
    const val ACTION_TRANSLATOR = "eu.eurise.action.TRANSLATOR"
}
