package eu.eurise.core.suite

/**
 * «La tua giornata» per Eurise Postazione (la nuova schermata iniziale, tela «Eurise · nuova interfaccia»): i prossimi
 * impegni e le cose da fare di oggi, letti dall'app Eurise e passati solo alle app della suite (permesso della suite,
 * controllato dal fornitore). Niente rete: i dati restano sul telefono.
 */
object PostazioneContract {
    fun authority(hubPackage: String) = "$hubPackage.postazione"

    /** Impegni da poco prima di adesso fino a [HOURS] ore dopo (o, se non ce ne sono, quelli del primo giorno che ne ha), e attività aperte con scadenza fino a oggi. */
    const val METHOD_TODAY = "today"

    /** Array di String: titolo dell'impegno. */
    const val KEY_EV_TITLE = "evTitle"
    /** Array di String: luogo (vuoto se non c'è). */
    const val KEY_EV_PLACE = "evPlace"
    /** LongArray: inizio, millisecondi. */
    const val KEY_EV_BEGIN = "evBegin"
    /** LongArray: fine, millisecondi. */
    const val KEY_EV_END = "evEnd"
    /** BooleanArray: tutto il giorno. */
    const val KEY_EV_ALLDAY = "evAllDay"
    /** LongArray: id dell'evento (per aprirlo nel Calendario o eliminarlo). */
    const val KEY_EV_ID = "evId"
    /** Boolean: l'app Eurise ha il permesso del calendario (senza, gli impegni non arrivano: la Postazione lo dice). */
    const val KEY_EV_PERM = "evPerm"
    /** BooleanArray: si può eliminare dalla Postazione (calendario scrivibile, evento non ricorrente). */
    const val KEY_EV_EDIT = "evEdit"

    /** LongArray: id dell'attività. */
    const val KEY_TASK_ID = "taskId"
    /** Array di String: titolo dell'attività. */
    const val KEY_TASK_TITLE = "taskTitle"
    /** LongArray: scadenza (con l'ora se c'è), millisecondi; 0 se non c'è. */
    const val KEY_TASK_DUE = "taskDue"
    /** BooleanArray: scaduta (prima di oggi). */
    const val KEY_TASK_LATE = "taskLate"
    /** BooleanArray: è la dose di un farmaco (elenco «Farmaci» dei promemoria). */
    const val KEY_TASK_MED = "taskMed"
    /** Int: attività aperte fino a oggi (anche oltre quelle mandate). */
    const val KEY_TASK_OPEN = "taskOpen"
    /** Int: attività chiuse oggi. */
    const val KEY_TASK_DONE = "taskDone"
    /**
     * Le cose chiuse oggi (al più [MAX_TASKS]), barrate come nell'Agenda: id, titolo e scadenza come quelle aperte.
     * Chiavi a parte, così una Postazione più vecchia non le scambia per aperte.
     */
    const val KEY_DONE_ID = "doneId"
    const val KEY_DONE_TITLE = "doneTitle"
    const val KEY_DONE_DUE = "doneDue"

    /** Boolean: c'è un meteo recente già sul telefono (nessuna richiesta in rete per questa chiamata). */
    const val KEY_W_OK = "wOk"
    /** Int: gradi adesso. */
    const val KEY_W_TEMP = "wTemp"
    /** String: il cielo adesso (nome di `Sky`: Clear, PartlyCloudy, Cloudy, Fog, Drizzle, Rain, Showers, Snow, Storm). */
    const val KEY_W_SKY = "wSky"
    /** Long: la prima ora delle prossime 24 con pioggia probabile, millisecondi; 0 se non piove. */
    const val KEY_W_RAIN = "wRain"
    /** Int: minima e massima di oggi (solo con [KEY_W_OK]). */
    const val KEY_W_MIN = "wMin"
    const val KEY_W_MAX = "wMax"
    /**
     * Il meteo completo nella testata della Postazione (29 novembre 2026), sempre dalla copia sul telefono: Int
     * percepita, vento e raffiche in km/h, direzione da cui viene (gradi), probabilità di pioggia di oggi (%).
     * [KEY_W_POLLEN] Int 0 assenti, 1 bassi, 2 moderati, 3 alti, e [KEY_W_POLLEN_TOP] le specie principali (al più tre):
     * solo con il servizio Pollini acceso; spento, [KEY_W_POLLEN_OFF] vero e nessun dato.
     */
    const val KEY_W_FEELS = "wFeels"
    const val KEY_W_WIND = "wWind"
    const val KEY_W_GUST = "wGust"
    const val KEY_W_WIND_FROM = "wWindFrom"
    const val KEY_W_RAIN_CHANCE = "wRainChance"
    const val KEY_W_POLLEN = "wPollen"
    const val KEY_W_POLLEN_TOP = "wPollenTop"
    const val KEY_W_POLLEN_OFF = "wPollenOff"

    /**
     * «Chiudi la giornata»: le attività aperte con scadenza fino a oggi passano a domani. Risposta [KEY_MOVED].
     * Scrive nei dati dell'app Eurise: solo app della suite, come tutto il resto.
     */
    const val METHOD_POSTPONE = "postpone"
    /** Int: quante attività sono passate a domani. */
    const val KEY_MOVED = "moved"

    /**
     * «Mettile lì»: le attività [EXTRA_IDS] (al più [MAX_TASKS]) prendono un orario, una ogni 25 minuti da [EXTRA_START]
     * (entro un giorno e mezzo da adesso). Risposta [KEY_MOVED].
     */
    const val METHOD_SCHEDULE = "schedule"
    /** LongArray: id delle attività, nell'ordine. */
    const val EXTRA_IDS = "ids"
    /** Long: inizio dello spazio libero, millisecondi. */
    const val EXTRA_START = "start"

    /**
     * Le ultime notizie dalle fonti scelte nell'app Eurise. Le legge l'app Eurise con le sue regole (servizio «Notizie»
     * del centro privacy: spento, non torna nulla); la Postazione non va in rete. Array paralleli, al più [MAX_NEWS].
     */
    const val METHOD_NEWS = "news"
    const val KEY_N_TITLE = "nTitle"
    const val KEY_N_SOURCE = "nSource"
    const val KEY_N_LINK = "nLink"
    /** LongArray: ora di pubblicazione, millisecondi. */
    const val KEY_N_WHEN = "nWhen"
    const val MAX_NEWS = 4

    /**
     * Un'azione su una cosa da fare ([EXTRA_ID]): arg [ACT_DONE] (fatta, o dose presa), [ACT_TOMORROW] (a domani, con
     * l'orario che aveva), [ACT_DELETE] o [ACT_UNDONE] (riaperta: solo una cosa chiusa oggi). Risposta [KEY_OK]. Scrive nei dati dell'app Eurise: solo app della suite.
     */
    const val METHOD_TASK = "task"
    /**
     * Una cosa da fare nuova per oggi, dal titolo in arg (da 1 a [MAX_TITLE] caratteri): «Richiamare Giulia», «Rispondere
     * a Studio Rossi» dallo swipe di «Ti hanno cercato» e «Da rispondere». Risposta [KEY_OK]. Solo app della suite.
     */
    const val METHOD_ADD_TASK = "addTask"
    const val MAX_TITLE = 120
    /** Un'azione su un impegno ([EXTRA_ID]): arg [ACT_DELETE], solo se [KEY_EV_EDIT] era vero. Risposta [KEY_OK]. */
    const val METHOD_EVENT = "event"
    const val ACT_DONE = "done"
    const val ACT_TOMORROW = "tomorrow"
    const val ACT_DELETE = "delete"
    const val ACT_UNDONE = "undone"
    /** Long: id della cosa da fare o dell'impegno. */
    const val EXTRA_ID = "id"
    /** Boolean: l'azione è riuscita. */
    const val KEY_OK = "ok"

    /**
     * La ricerca della lente: arg il testo (da 2 a [MAX_QUERY] caratteri). Impegni, cose da fare, note e documenti
     * dell'app Eurise, al più [MAX_FOUND] per tipo, in array paralleli. I documenti ci sono solo se l'app Eurise ha già
     * l'accesso ai file; dei documenti passa il nome, mai il contenuto né l'indirizzo.
     */
    const val METHOD_SEARCH = "search"
    /** Array di String: [KIND_EVENT], [KIND_TASK], [KIND_NOTE] o [KIND_FILE]. */
    const val KEY_S_KIND = "sKind"
    const val KEY_S_ID = "sId"
    const val KEY_S_TITLE = "sTitle"
    /** Array di String: una riga sotto il titolo (cartella del documento, nome del calendario…). */
    const val KEY_S_DETAIL = "sDetail"
    /** LongArray: inizio dell'impegno o scadenza, millisecondi; 0 se non c'è. */
    const val KEY_S_WHEN = "sWhen"
    const val MAX_QUERY = 80
    const val MAX_FOUND = 4

    /**
     * L'oroscopo di oggi, letto dall'app Eurise con il servizio «Oroscopo» del centro privacy (spento: [KEY_H_ON] falso e
     * nient'altro). [EXTRA_SIGN] (facoltativo) cambia il segno, lo stesso della Scrivania.
     */
    const val METHOD_HOROSCOPE = "horoscope"
    const val EXTRA_SIGN = "sign"
    const val KEY_H_ON = "hOn"
    const val KEY_H_SIGN = "hSign"
    /** Array di String: i nomi dei segni, nell'ordine dei numeri di [EXTRA_SIGN]. */
    const val KEY_H_SIGNS = "hSigns"
    const val KEY_H_TEXT = "hText"
    const val KEY_H_SOURCE = "hSource"
    const val KEY_H_LINK = "hLink"

    /**
     * Aprire nell'app Eurise una cosa trovata o mostrata dalla Postazione: attività `OpenFoundActivity`, protetta dal
     * permesso della suite. [EXTRA_KIND] dice cosa, [EXTRA_ID] quale ([EXTRA_BEGIN] per l'occorrenza di un impegno).
     * Un documento si riapre dall'id che l'app Eurise ha dato nella ricerca, ricontrollato con le stesse regole.
     */
    const val ACTION_OPEN = "eu.eurise.action.OPEN_FOUND"
    const val OPEN_ACTIVITY = "eu.eurise.hub.OpenFoundActivity"
    const val EXTRA_KIND = "kind"
    const val EXTRA_BEGIN = "begin"
    const val KIND_EVENT = "event"
    const val KIND_TASK = "task"
    const val KIND_NOTE = "note"
    const val KIND_FILE = "file"
    const val KIND_MEDICINES = "medicines"

    /**
     * Le bolle della Scrivania anche nella Postazione (29 novembre 2026): arg uno dei `BUBBLE_*`. Risposta [KEY_B_STATE]
     * ([B_OK], [B_OFF] se il servizio è spento nel centro privacy, [B_PERM] se manca un permesso nell'app Eurise) e righe
     * parallele [KEY_B_TITLE], [KEY_B_SUB], [KEY_B_KIND] (un `KIND_*` da riaprire con [OPEN_ACTIVITY], [B_LINK] per un
     * indirizzo web in [KEY_B_LINK], [B_NONE] per una riga da leggere), [KEY_B_ID], [KEY_B_BEGIN]. Le note bloccate non
     * ci sono mai. Solo app della suite.
     */
    const val METHOD_BUBBLE = "bubble"
    const val BUBBLE_FILES = "files"
    const val BUBBLE_NOTES = "notes"
    const val BUBBLE_CALENDAR = "calendar"
    const val BUBBLE_RECIPE = "recipe"
    const val BUBBLE_VIDEOS = "videos"
    const val BUBBLE_STOCKS = "stocks"
    const val BUBBLE_HEALTH = "health"
    const val KEY_B_STATE = "bState"
    const val KEY_B_TITLE = "bTitle"
    const val KEY_B_SUB = "bSub"
    const val KEY_B_KIND = "bKind"
    const val KEY_B_ID = "bId"
    const val KEY_B_BEGIN = "bBegin"
    const val KEY_B_LINK = "bLink"
    /** Solo per [BUBBLE_CALENDAR]: i giorni del mese corrente con almeno un impegno (`LocalDate.toEpochDay`). */
    const val KEY_B_DAYS = "bDays"
    /**
     * Solo per [BUBBLE_CALENDAR] (29 novembre 2026): per ogni riga la fine (ms), se dura tutto il giorno e il luogo, per
     * disegnarla come negli Appuntamenti. Gli stessi impegni di [KEY_B_SUB], solo separati; una Postazione più vecchia
     * li ignora. Il Calendario arriva fino a [MAX_BUBBLE_CALENDAR] righe (la bolla scorre).
     */
    const val KEY_B_END = "bEnd"
    const val KEY_B_ALLDAY = "bAllDay"
    const val KEY_B_PLACE = "bPlace"
    const val MAX_BUBBLE_CALENDAR = 20

    /**
     * Gli appuntamenti di un giorno per la bolla Calendario (8 dicembre 2026: si tocca un giorno del mese): arg
     * `calendar:<LocalDate.toEpochDay>`, risposta come [BUBBLE_CALENDAR] con le righe di quel giorno (anche già passate,
     * e quelle di più giorni che lo toccano). Un'app Eurise più vecchia risponde vuoto: la Postazione usa le righe che ha.
     */
    const val BUBBLE_CALENDAR_DAY = "calendar:"
    /**
     * Solo per [BUBBLE_HEALTH] (29 novembre 2026, notte): i valori per disegnare la bolla, oltre alle righe di testo per
     * le Postazioni più vecchie. Ognuno c'è solo se Health Connect lo ha: Long passi e Int kcal di oggi; Int battito più
     * recente con l'ora (Long ms), minimo e massimo di oggi; ultima notte: Int minuti, Long inizio e fine, IntArray minuti
     * per fase (profondo, leggero, REM, sveglio); LongArray passi degli ultimi sette giorni fino a oggi. Si legge e basta.
     */
    const val KEY_H_STEPS = "hSteps"
    const val KEY_H_KCAL = "hKcal"
    const val KEY_H_BPM = "hBpm"
    const val KEY_H_BPM_AT = "hBpmAt"
    const val KEY_H_BPM_MIN = "hBpmMin"
    const val KEY_H_BPM_MAX = "hBpmMax"
    const val KEY_H_SLEEP = "hSleep"
    const val KEY_H_SLEEP_START = "hSleepStart"
    const val KEY_H_SLEEP_END = "hSleepEnd"
    const val KEY_H_PHASES = "hPhases"
    const val KEY_H_WEEK = "hWeek"
    const val B_OK = "ok"
    const val B_OFF = "off"
    const val B_PERM = "perm"
    const val B_LINK = "link"
    const val B_NONE = "none"
    const val MAX_BUBBLE = 8
    /** Una nota nuova dal testo in arg (bolla «Promemoria»): la prima riga fa da titolo. Risposta [KEY_OK]. Solo suite. */
    /**
     * Il testo della canzone che suona nella bolla della musica (29 novembre 2026). Lo cerca l'app Eurise su LRCLIB, solo
     * con il servizio «Testi delle canzoni» acceso nel centro privacy (lo stesso di Eurise Mappe); la Postazione resta
     * senza rete. Escono solo titolo, autore, album e durata (ognuno al più [MAX_LYRICS_FIELD] caratteri). Risposta:
     * [KEY_B_STATE] ([B_OK] o [B_OFF]) e, se trovato, [KEY_L_LRC] (testo sincronizzato «[01:42.30] parole», al più
     * [MAX_LRC] caratteri). Solo app della suite.
     */
    const val METHOD_LYRICS = "lyrics"
    const val EXTRA_L_TITLE = "lTitle"
    const val EXTRA_L_ARTIST = "lArtist"
    const val EXTRA_L_ALBUM = "lAlbum"
    /** Long: durata della canzone, millisecondi (0 se non si sa). */
    const val EXTRA_L_DURATION = "lDuration"
    const val KEY_L_LRC = "lLrc"
    const val MAX_LYRICS_FIELD = 200
    const val MAX_LRC = 64_000

    const val METHOD_ADD_NOTE = "addNote"
    const val MAX_NOTE = 4000

    const val MAX_EVENTS = 5
    const val MAX_TASKS = 8
    const val HOURS = 36
    /** Se nelle prossime [HOURS] ore non c'è niente, si cerca il primo giorno con impegni fino a tanti giorni avanti. */
    const val AVANTI_GIORNI = 30
}
