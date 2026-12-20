# Eurise – stato dei lavori (8 novembre 2026, sera)

Nota di passaggio tra una chat e l'altra: chi riprende il lavoro legge prima questo file e `CLAUDE.md`.

## Riferimenti
- Documento di progetto: Claude Doc `81d73EgPHtgsSEd7YkavhU`.
- Tela di design "Icone della suite": https://claude.ai/artifact/AauRJ8e5WdH7nXTqAEXkoo
  (pagine: App e launcher, Icone, Calendario, Scrivania (launcher), Scrivania tablet, Note, Cloud, Attività,
  Drive e Scanner, Orologio, Galleria, Password, Integrazioni, Privacy).
- Repository: `eurise-suite/eurise`. Un ramo per lavoro (`launcher`, `note`, `disegno`, `cloud`…), unito in
  `main` quando il proprietario l'ha provato sul telefono.
  L'APK di prova si scarica da GitHub Actions (artefatto `eurise-debug-N` della compilazione su `main`).

## Cose da fare ancora (road map aperta) – da ricordare al proprietario
Quando il proprietario chiede «cosa c'è ancora da fare», in generale o su un'app, si risponde **da qui** (e dalle ultime
sezioni datate in fondo al file). Ogni voce resta finché non è fatta.
- **Mappe** (aggiornato il 15 novembre, sera: tutte le tavole di Mappe approvate e in codice, vedi `maps/EURISE.md`)
  - Fatti il 15 novembre: Esplora (orizzonte in alto, scorciatoie, nomi delle vie, «Dove sei»), Attività (Cerca anche),
    Livelli (orizzonte, carburanti con spiegazione, traffico spento), ricerca a pillola, scheda del luogo aperta, barra in
    orizzontale, limite che arriva e limite dedotto, «Dove devi andare» e panoramica in Android Auto, Mezzi e viaggi
    lontani (Transitous) con il servizio «Mezzi pubblici» nel centro privacy.
  - **Passo del proprietario prima di pubblicare Mappe**: Transitous chiede di concordare l'uso oltre 720 richieste al
    giorno in tutto (canale Matrix di Transitous) e un contatto nel User-Agent (oggi il sito del progetto).
  - Fatti il 15 novembre, sera: km dalle pietre miliari (vedi sotto) e orari della scheda aperta nello stile della tavola.
  - Messo da parte il 16 novembre: «Leggi i cartelli con la fotocamera» (forse tra qualche anno). Restano: prezzi di treni e aerei, pedaggi, auto + treno, Cose da fare e «Il mio viaggio» nei viaggi
    lontani (nessuna fonte libera verificata per prezzi e pedaggi).
  - Segnalazioni brevi (lavori, coda, pericolo) condivise con gli altri: serve un servizio comune, da decidere.
  - **Km vero su autostrade, superstrade e provinciali**: in codice (15 novembre, sera). File delle pietre miliari per paese
    dal lavoro «Pietre miliari» (`pietre.yml`, ogni mese), servizio «Km sulle strade» spento di base. Da provare in auto.
    Passo del proprietario, se vuole: i file stanno su GitHub (Stati Uniti, tacchette basse); su un server europeo
    (Codeberg o nostro) la valutazione sale.
  - Traffico: nessuna fonte libera nazionale; si riprende se se ne trova una.
- **Alfred**: fatti sveglia (AlfSveglia), voce in Mappe (Voce come motore di sintesi), tre voci (Riccardo, ritoccato,
  caricate), finestra AI, domande libere subito online. **Aperto, il più importante**: Eurise AI che **risponde sul
  telefono** (servizio con permesso di firma: domande libere, azioni della suite come funzioni, memoria di Alfred, vedi
  «Memoria di Alfred» e «Alfred unico»); poi il PC come cervello (col Ponte); classica scaricata per la sveglia.
- **Tastiera**: lavoro principale dopo Mappe (il proprietario la sta usando: sentire cosa non va).
- **Icone**: fatti icone degli APK, temi «Eurise» ed «Eurise a colori», stili iOS, Android, /e/OS e forma a scelta
  (`IconStyles.kt`), Office (B). Restano: simbolo di Eurise e icona di AI (provvisoria).
- **Privacy**: semaforo a 10 tacchette, servizi spenti di base, foglio del primo avvio. Restano le tavole sulla tela con le
  tacche vecchie.
- **Nomi**: verifica su TMview dei nomi scelti (la fa il proprietario); nome della Scrivania (Benvenuto, Casimiro, Larino);
  registrazione di «Eurise» (proprietario).
- **Suonerie e sfondo di blocco**: tavole approvate e in codice (14 novembre, sera). Da provare sul telefono; restano: ascoltare
  le suonerie sintetizzate e ritoccarle se serve (scripts/suoni.py), sfondo di blocco sulle ROM che lo ignorano.
- In fondo: computer (vedi sotto), Password Famiglia, kDrive (bloccato da Infomaniak).

## Metodo concordato con il proprietario
- Prima le anteprime sulla tela, se ne parla, e solo dopo l'approvazione si scrive il codice.
  Le correzioni chiare (bug, colori, spaziature) si fanno direttamente.
- Si compila solo su GitHub Actions; gli errori si leggono dalle annotazioni della compilazione.
- Le versioni di prova sono firmate con una chiave di debug fissa (`app/debug-key/`, pubblica e senza valore),
  così si aggiornano senza disinstallare; il `versionCode` cresce con il numero della compilazione.
- La chiave delle versioni ufficiali non si chiede e non si tocca: sta solo nei segreti di GitHub.
- Si parla in italiano.

## Scrivania (launcher, `feature/launcher`) – fatto
- Tre pagine: sinistra (Notizie, Borsa, Musica, Oroscopo, Ricetta), home, Riepilogo (Calendario, Comunicazioni).
- Home: saluto, orario con alba e tramonto, galleria e fotocamera, meteo, schede modificabili
  (pressione lunga: aggiungi, togli, ridimensiona in modo continuo, altezze unite con la catena),
  preferiti ancorati in basso, cartelle, barra delle categorie (fino a 8, Preferiti eliminabili, 50 simboli).
- Le categorie (Preferiti compresi, ora categoria come le altre) si aprono con le app in basso, vicino al
  pollice, e il titolo subito sopra; toccare di nuovo la categoria aperta torna alla home.
- Griglia e icone: tema (segue lo sfondo, chiaro, scuro) e sfondo (automatico o scelto: stagioni e feste).
- Schede della home: appuntamenti, Ti hanno cercato (scorrimento: Rispondi, Letto, Elimina; risposta rapida),
  Salute (Health Connect), Lavoro, Musica, Video dai canali (NewPipe), più le schede delle pagine laterali.
- Pannello Eurise (scorrendo in giù da ogni pagina): interruttori, luminosità e volume, impostazioni,
  notifiche raggruppate per app e conversazione. Ricerca (scorrendo in su): contatti, azioni, app,
  conversazioni, note e attività, documenti.
- Sfondi illustrati che cambiano con stagione, meteo, feste e date personali, momento del giorno.
- Tema scuro: testo che segue il tema, accento notturno più scuro, bolle e icone scure; il testo in alto
  resta scuro finché il cielo è chiaro (sera), chiaro di notte.
- Colore dei simboli delle icone: "Dall'app" (colore dell'icona originale portato alla tinta della suite),
  per categoria o vario.

## Calendario (`feature/calendar`) – fatto
- Date importanti (compleanni, anniversari, relazione, promemoria regalo 10 giorni prima).
- Farmaci con orari di assunzione; le voci entrano automaticamente tra le attività con un avviso.

## Note (`feature/notes`) – testo ricco e disegno provati e uniti a `main`
- Anteprime approvate: tela, pagina "Note".
- Editor a blocchi: paragrafi, titolo e sottotitolo, elenchi puntati e numerati, elenchi di controllo,
  tabelle, collegamenti ad altre note, linea; grassetto, corsivo, sottolineato, colori ed evidenziatore
  nelle otto tinte; Annulla; barra di formattazione satinata che segue la tastiera.
- Voci di un elenco di controllo aggiungibili alle Attività: spuntarle nella nota spunta l'attività,
  e all'apertura la nota riprende lo stato dall'attività.
- Taccuini con tinta, tag ricavati dalle parole con `#`, note fissate, cestino che si svuota dopo 30 giorni,
  schermate Organizza e Cestino.
- Salvataggio: database del telefono (Room v2, migrazione da v1) con il contenuto in HTML5 aperto
  (`doc/NoteHtml.kt`, con test). Lo stesso HTML diventerà la cartella della nota su Murena con la
  sincronizzazione: `NoteHtml.document()` produce già il file completo.
- Disegno (provato col dito; col pennino si prova quando arriva il tablet): blocco disegno salvato come SVG dentro l'HTML (contorni pieni + punti
  originali in `data-points`), editor a schermo intero con penna e matita sensibili alla pressione,
  pennarello, evidenziatore, gomma, righello, inchiostro e otto tinte, tre spessori, fogli bianco/righe/
  quadretti, annulla e ripeti, forme riconosciute con "Tieni a mano", dito ignorato quando si usa il pennino.
  Codice in `doc/Drawing.kt` (geometria e forme, con test) e `ui/DrawingCanvas.kt`.
- Prossimi passi delle Note: note bloccate, foto e scansioni, note vocali, tema Notte da rivedere sul telefono.

## Cloud – note sincronizzate (provato con Murena e unito a `main`)
- Anteprime approvate: tela, pagina "Cloud".
- `core/cloud`: account con password per le app cifrate dal Keystore (`CloudAccounts`), client WebDAV
  (`WebDav`, OkHttp, con test), accesso dal browser per Murena e Nextcloud (`NextcloudLogin`, Login Flow v2),
  regia e lavori in background (`CloudSync`, `SyncWorker` con WorkManager: ogni 30 minuti e 8 secondi dopo
  la chiusura di una nota). I lavori si registrano in `EuriseApplication.onCreate`.
- Note: cartella `Eurise/Note`, un file `<uid>.html` per nota (documento completo, apribile nel browser;
  taccuino, fissata, date e cestino nei `<meta name="eurise:…">`). Scelto un file per nota invece di una
  cartella per nota: un solo PROPFIND elenca tutto con gli etag; gli allegati andranno in `Eurise/Note/<uid>/`.
- Sincronizzazione a tre vie (`NotesSyncJob`, `doc/NoteMerge.kt` con test): ciò che cambia da una parte sola
  passa all'altra, i cambi in punti diversi si uniscono, la stessa parte cambiata in due modi apre
  "Cambiata in due posti" nell'editor. Ogni PUT/DELETE usa If-Match o If-None-Match.
- Database v3 (migrazione da v2): uid, etag, base dell'ultima sincronizzazione, conflitto, eliminazioni.
- Schermate (`feature/cloud`): account con spazio usato, cosa va dove, collega (Murena, Nextcloud, kDrive,
  WebDAV; Proton Drive "in attesa"), sincronizzazione con ultimi passaggi. Si apre da Note → Organizza → Cloud.
- Prossimi passi del cloud: Attività via CalDAV (elenco "Attività" su Murena), copia delle impostazioni,
  allegati delle note, note bloccate cifrate (formato Cryptomator), account di sistema Android.
- Proton Drive: SDK in anteprima, non pronto per app di terze parti, senza login (gennaio 2026).
- Murena: collegamento dal browser provato e funzionante (spazio mostrato, sincronizzazione partita).
- kDrive: rifiutato con 403. L'app usa `https://<numero>.connect.kdrive.infomaniak.com/` e, se rifiutato,
  `https://connect.drive.infomaniak.com/<numero>/`; mostra il codice del server. Cause possibili: numero del
  kDrive sbagliato (si legge in kdrive.infomaniak.com/app/drive/NUMERO/…), password non "per le app", piano
  senza WebDAV (non incluso in kSuite Free e Standard). Prova del proprietario nel browser con il numero giusto:
  `<error/>` senza richiesta di credenziali (un WebDAV attivo chiederebbe email e password), quindi molto
  probabilmente il piano non include WebDAV. Confermato: il piano è **my kSuite+**, che secondo Infomaniak
  non include WebDAV. Strada scelta da valutare: l'API di kDrive con un token personale (portata `drive` e
  `user_info`, creato in Manager → token API), come fanno FolderSync e l'integrazione kDrive di Home Assistant.
  Da verificare che l'API risponda anche con my kSuite+ prima di costruire il client.

## Attività (`feature/tasks`) – scritte nei rami `attivita` e `leggerezza`, da provare sul telefono
- Tela, pagina "Attività" (anteprime approvate). Decisioni del proprietario (8 novembre): importanza a tre livelli
  (No, Media, Alta = PRIORITY 0, 5, 1 di CalDAV); attività con un orario anche nel Calendario, interruttore acceso
  di base; Farmaci e Date importanti come elenchi automatici, di base solo sul telefono, con interruttore
  "Sincronizza" e avviso sui rischi ("Lascia sul telefono" in evidenza).
- Fatto nel ramo `attivita` (compila con i test verdi; contiene anche `sveglia-home`):
  - Database v4 (`MIGRATION_3_4`, nessun dato perso): tabella `task_lists` con tre elenchi a id fisso (1 Attività,
    2 Farmaci, 3 Date importanti) creati anche sulle installazioni nuove; nelle attività `list_id`, `due_minute`,
    `remind_before`, `rrule`, `priority`, `parent_id` (passi).
  - `Recurrence` (RRULE: FREQ, INTERVAL, BYDAY, con test): spuntata un'attività che si ripete nasce la prossima,
    con i passi da rifare; quella fatta resta come storico senza ripetizione.
  - `TaskSettings`: "Mostra le fatte in fondo" e "Attività anche nel Calendario" (il Calendario usa
    `observeForCalendar`).
  - Schermate: elenco con viste Oggi (In ritardo, Oggi, Domani, poi "Più avanti · Fatte oggi"), Programmate,
    Importanti, Tutte ed elenchi; ricerca; scheda con salvataggio automatico (elenco, scadenza, ora, avviso,
    ripetizione, importanza, passi, note, nota d'origine); aggiunta rapida "come si parla" (`QuickAdd`, con test)
    con i pezzi evidenziati e togliibili; elenchi con modifica, tinta, avviso di sincronizzazione e preferenze.
  - Promemoria: le voci automatiche di `Reminders.kt` vanno negli elenchi Farmaci e Date importanti (anche quelle
    già esistenti); gli avvisi delle attività usano la stessa sveglia dei farmaci; l'app riprogramma quando un avviso
    cambia (`TaskRepository.onRemindersChanged`, impostato in `EuriseApplication`).
- Da provare sul telefono: migrazione dei dati esistenti, aggiunta rapida, avvisi all'ora giusta, ripetizioni.
- Poi: sincronizzazione CalDAV (VTODO) con Murena per gli elenchi con "Sincronizza" acceso; collegamento a un
  contatto (previsto nell'anteprima, non ancora fatto).

## Anteprime nuove da discutere (8 novembre, nell'ordine del documento di progetto)
- Drive e Scanner (pagina "Drive e Scanner"): un solo navigatore per telefono, Murena e kDrive con pillole per
  luogo, cartelle sincronizzate e cifrate, spazio usato; file aperto con offline, link, versioni e scadenza letta;
  scanner con bordi e scatto automatico; esito con nome automatico, cartella proposta e promemoria della scadenza.
- Orologio (pagina "Orologio"): sveglie con frase "suona domani alle…", festivi e ferie dal calendario,
  sveglia smart, ora di dormire; modifica della sveglia; timer multipli, Pomodoro, avvio rapido.
- Galleria (pagina "Galleria"): foto per giorno con barra di anni e mesi, coda di caricamento solo Wi-Fi,
  Accadde oggi con "Mettile in un diario di viaggio", eliminazione a tre scelte (di base "Solo dal telefono").
- Servizi aggiuntivi (richiesta del proprietario, che non li usa ma "ad altri potrebbero interessare"): Google Drive,
  OneDrive, Dropbox e MEGA nel gruppo "Altri servizi" di Cloud → Collega (tela, pagina Cloud). Nelle pillole di
  Drive compaiono solo i servizi collegati. Note tecniche: Google Drive API v3, Microsoft Graph, Dropbox API v2 con
  accesso OAuth dal browser (niente librerie Google proprietarie, vedi CLAUDE.md); per MEGA l'SDK ufficiale
  (C++, licenza BSD) o la sua API, da valutare. Le prime tre richiedono di registrare l'app presso ciascun
  servizio (identificativo dell'app): lo fa il proprietario. Su F-Droid potrebbero far comparire l'avviso
  "servizi di rete non liberi" (NonFreeNet): da verificare prima della pubblicazione.
- Da decidere: quale delle tre si scrive per prima; se Drive, Orologio e Galleria entrano nell'app hub come
  sezioni o restano app separate (il documento prevede fork di Fossify per Orologio e Galleria).

## Decisioni dell'8 novembre (documento di progetto, sezioni in fondo)
- Struttura degli APK: via di mezzo (vedi CLAUDE.md). Integrazioni tra le app approvate tutte, in quest'ordine:
  collegamenti tra tutto, scheda Persona, un solo +, Tastiera come ponte, riunioni, viaggi, modalità, cestino e
  trasferimento unici. Funzioni in più per ogni app approvate (tabella nel documento).
- Leggerezza come regola fissa (CLAUDE.md). Ramo `leggerezza` (parte da `attivita`): via material-icons-extended e
  gli strumenti di anteprima, risorse solo in italiano e inglese, pezzi grafici comuni in `core/designsystem`
  (`FilterPill`, `SectionLabel`, `CardDivider`, `CalendarTint.named`, `tone()`). Risultato: APK di prova da circa
  21 a 13,6 MB; versione ufficiale 2,5 MB. La compilazione pesa entrambi a ogni giro (tetto 6 MB).
- Anteprime nuove sulla tela, pagina "Integrazioni": evento con la striscia "Collegati", collegare qualsiasi cosa,
  scheda Persona, un solo +. Da discutere.

## Collegamenti tra tutto (ramo `collegamenti`, parte da `leggerezza`) – scritti, da provare sul telefono
- Anteprime: tela, pagina "Integrazioni" (approvate l'8 novembre insieme alla regola della privacy chiara).
- `core/data`: `LinkRef` (Note, Task, Event, Contact + chiave), tabella `links` (coppia ordinata, una riga per
  legame), database v5 (`MIGRATION_4_5`), `LinkRepository` con i legami impliciti nota–attività.
- `core/links` (modulo nuovo): `LinkResolver` (legge e cerca note, attività, eventi, contatti sul telefono; contatti
  e calendario solo con permesso già dato, `Resolved.Unavailable` altrimenti; `Resolved.Gone` scollega da sé),
  `LinkedSection` (sezione "Collegati") e `LinkPickerSheet` (ricerca in tutta la suite, scelta multipla).
- Dove compare: scheda dell'attività, fondo delle note salvate, evento esistente. I moduli ricevono uno spazio
  `linked` dall'app; l'app apre la cosa collegata sopra a quella di partenza (`openLinked` in `EuriseHub`).
- Da provare: collegare una nota a un evento e a un'attività, aprire i collegati, togliere un collegamento,
  cancellare un evento dal calendario e vedere sparire il collegamento.
- Prossimi passi delle integrazioni: scheda Persona, un solo +, poi Tastiera, riunioni, viaggi, modalità.

## Privacy (tela, pagina "Privacy") – anteprime da discutere
- Panoramica (dove stanno i dati, servizi esterni con i dati che ricevono, interruttori), foglio "Cosa cambia
  per la tua privacy" prima di accendere una funzione, registro degli accessi (solo sul telefono, 30 giorni).
- Servizi esterni trovati nel codice: Open-Meteo (posizione a 2 decimali), OSRM e Nominatim (percorsi),
  Yahoo (borsa), siti di notizie e ricette, oroscopi.info, video dei canali.

## Punti aperti
- Tablet: da provare sul Volla quando arriva (pagina "Scrivania tablet" sulla tela).
- Oroscopo: nuova fonte per segno (oroscopi.info); da confermare sul telefono che il testo compaia.
- Fonti non ancora verificate sul telefono: Borsa (Yahoo), alcuni feed di notizie e ricette, video dei canali.
- kDrive da sistemare (vedi Cloud).
- Home: prossima sveglia sotto alba e tramonto (icona piccola e orario, terza riga della stessa colonna; con il
  giorno davanti se manca più di un giorno). Ramo `sveglia-home`, già unito in `attivita`. Legge la sveglia che
  l'app Orologio comunica al sistema (`AlarmManager.nextAlarmClock`).
- Password (tela, pagina "Password", 8 novembre notte): cassaforte con il controllo delle password, voce con
  codice 2FA e passkey, registrazione su un sito con alias e password generata. Da discutere.
- Bolle della home (ramo `bolle`, 8 novembre): "Ti hanno cercato" e la scheda Comunicazioni sono una bolla sola
  (`home/Comms.kt`): linea lievissima tra le righe, fino a 20 comunicazioni, striscia a destra con barra di scorrimento;
  verso destra (o tocco) la conversazione in grande con Rispondi, Segna come letto, Nascondi (maschera: sparisce da
  Eurise, nell'app resta da leggere, nessuna spunta) ed Elimina; verso sinistra Elimina. Regola: in ogni bolla si fa
  tutto lì, l'app si apre solo a richiesta. Proposte sulla tela (pagina "Bolle della home"): Da fare oggi, Prossimo
  impegno, Codici e consegne, Farmaci, Timer e sveglie, Appunto al volo: approvate e fatte (`home/Bubbles.kt`, si
  aggiungono dal catalogo delle schede della home). Codici e consegne è spenta di base, con spiegazione all'accensione.
  Il lettore QuickAdd è passato in `core/data`. APK di prova 109, versione ufficiale 2,6 MB.
- Eurise Orologio (ramo `orologio`, nato da `bolle`, 8 novembre): nato come APK separato e poi unito all'APK
  principale su richiesta del proprietario (modulo `feature/clock`, icona propria nel cassetto), senza database
  (preferenze JSON) e senza librerie nuove.
  Sveglie con festivi italiani, ferie e "prima se c'è un impegno presto" dal calendario (spiegazione all'accensione,
  "Usa il calendario" si spegne senza conferme), suono che cresce, rimanda, piccolo calcolo, routine del mattino a
  voce, ora di dormire con avviso, Salta. Timer multipli, Pomodoro con Non disturbare, avvio rapido, cronometro,
  fusi. Risponde a SET_ALARM/SET_TIMER. `core/suite` contiene ClockContract (messaggi interni tra Scrivania e
  Orologio) e resta per i futuri APK separati, con il permesso di firma (SUITE per le ufficiali, SUITE_DEBUG per le prove).
  Da fare: timer lanciati dalle ricette della Scrivania; meteo nella routine (oggi lo ha solo la Scrivania);
  sveglia calcolata sul tempo di viaggio; centro privacy che elenchi il calendario dell'Orologio.
- Backup cifrato (ramo `orologio`, 8 novembre, regole in CLAUDE.md "Dati e backup"): motore in
  `core/cloud/backup` (BackupCrypto AES-256-GCM con chiave dei dati chiusa da frase e codice di recupero,
  PBKDF2 310.000 giri; Retention tre recenti + mensile + trimestrale; BackupArchive con database e impostazioni,
  fuori cache, account cloud e chiavi; destinazioni WebDAV in Eurise/Backup o cartella del selettore; BackupWorker
  giornaliero con Wi-Fi e in carica che rispetta la frequenza). Schermata `feature/cloud/BackupScreen.kt`
  (Cloud → Backup cifrato; sezione "backup" dalla Scrivania; passo "Hai un backup?" nella scheda di avvio).
  Il ripristino prepara i file e li applica al riavvio (`EuriseApplication`). Gli account cloud vanno ricollegati
  dopo un ripristino. Da fare: comparire nel centro privacy; Proton e MEGA solo via selettore delle cartelle.

## Dove siamo (8 novembre, fine giornata)
- `main` contiene: Attività, sveglia nella home, leggerezza, collegamenti.
- Ramo `orologio` (da provare e poi unire a `main`): bolle (Ti hanno cercato unificata + sei bolle nuove),
  Orologio dentro l'APK principale, backup cifrato, scorrimenti secondo il tipo di comunicazione (chiamata:
  Richiama / Vista e Richiamo; mail: Leggi / Da fare, Archivia, Elimina; chat: conversazione / Da fare, Elimina),
  vocali in bolla quando l'app allega l'audio, SwipeRow comune a tutte le bolle. Ultimo APK di prova:
  eurise-debug-118 (versione ufficiale 2,7 MB).
- Sul ramo `orologio`, dopo la prova dell'APK 118 (note del proprietario "Note Eurise" e "Categorie Eurise"):
  Note con testata e pillola opache, elenchi allineati e con spazio pari all'interlinea, modalità Seleziona (⋯ →
  Seleziona testo, sola lettura, selezione su tutti i punti), selezione multipla nell'elenco (pressione lunga: fissa,
  sposta, condividi, cestino), icona Note e + nella bolla Appunto al volo. Scrivania: otto categorie predefinite
  (Tutte, Soldi, Strumenti, Media, Lavoro, Comunicazione, Browser, AI; riconoscimento in `apps/AppClassifier.kt`),
  app trascinabili con la pressione lunga dentro la categoria e, tenendole sul bordo dello schermo, verso quella
  accanto (ordine in `appOrder`); "Ripristina le categorie predefinite" nell'editor. Scritto senza anteprima sulla
  tela su decisione del proprietario. Da provare sul telefono.
- `orologio` unito a `main` (1e36de4) su indicazione del proprietario. Ramo `galleria` (parte da `main`): Orologio come
  sezione dell'app tra Calendario e Note (`ClockSection`, pillole in alto al posto della barra propria); primo pezzo
  della Galleria, modulo `:gallery`, APK separato `eu.eurise.gallery`, artefatto `eurise-galleria-debug-N`, Android 11+
  (cestino di sistema), scritta in Compose senza Fossify e senza librerie per le immagini, senza Internet: foto per
  giorno, barra anni e mesi, filtri, Album, visore con zoom, preferite, selezione, cestino, Accadde oggi.
  Mancano: coda di caricamento e scelta telefono/cloud, Luoghi, Cerca, diario di viaggio, condivisione senza
  posizione, cartella protetta, editor, pulizia, riconoscimento locale, permesso di firma con l'hub.
- Sul ramo `galleria`, dalla prova del proprietario: Orologio anche tra le app della Scrivania (`eurise:clock`) e
  apertura dall'orario dentro Eurise; `ScrubRail` comune (lettere in Tutte, mese e anno nella Galleria, si ingrandisce
  sotto il dito con la data); pulsanti galleria e fotocamera accanto all'ora con scelta dell'app a pressione lunga;
  bolle della home trascinabili; bolle nelle pagine laterali (`CardKind.bubbleId`, `HomeBubble`) e Calendario e
  Comunicazioni tra le schede della home.
- Galleria provata dal proprietario sull'APK 124: corretti i ricordi nascosti dalla testata e l'etichetta "Calendario"
  tagliata nella barra a cinque voci. `galleria` unito a `main`.
- Prossimo: Password (APK separato, ramo `password` da `main`). Riferimenti: tela PwdCassaforte, PwdVoce, PwdRegistra;
  documento, sezione Password. Da decidere con il proprietario prima del codice: la "strada A" del documento
  (cassaforte in un file KeePass .kdbx su kDrive). Nella Galleria restano pulizia e cartella protetta; il caricamento
  su kDrive aspetta Drive.
- Ramo `aod` da `main`: display a riposo (tela, pagina "Display sempre attivo"; `feature/launcher/.../aod`, Activity in
  `app`). Eccezione concordata con il proprietario alla regola sui servizi: `AodService` esiste solo se la funzione è
  accesa. Limite di Android: un'app non può spegnere lo schermo, a tempo scaduto diventa nero e lo spegne il sistema.
  Il sollevamento usa il sensore a basso consumo, se il telefono lo espone. Salute e Meteo non ancora tra le bolle.
- Lessico: gli elementi della home si chiamano **bolle** (non pillole). Ogni bolla scorre con la barra a destra se il
  contenuto non entra (`Pill`, titolo fisso); con la tastiera aperta i preferiti sotto le bolle si nascondono.
- Password (unita a `main` il 9 novembre, passkey provate sul telefono su webauthn.io): modulo `:password`, APK separato `eu.eurise.password`, artefatto
  `eurise-password-debug-N`, Android 8+. Decisione del proprietario (9 novembre): file KeePass `.kdbx` sul telefono,
  sincronizzato su Murena via WebDAV (`Eurise/Password/eurise.kdbx`), interruttore spento di base con spiegazione;
  kDrive si aggiunge con Drive, perché il piano my kSuite+ non ha WebDAV e serve l'API con token. Sulla tela la
  pillola dice ancora "kDrive". Fatto: formato KDBX 4 in `kdbx/` senza librerie (Argon2 d/id, BLAKE2b, ChaCha20;
  test con i vettori RFC, con un file creato da pykeepass, e la compilazione fa riaprire a pykeepass il file scritto da
  noi), campi sconosciuti conservati, cronologia, cestino, unione voce per voce con la versione perdente in cronologia,
  apri/importa file, prendi da Murena, codici 2FA, generatore (frase o caratteri), controllo locale deboli/riusate,
  blocco a mano e dopo 2 minuti fuori dall'app, schermo protetto da screenshot, appunti riservati e cancellati dopo
  45 s. Secondo pezzo (9 novembre, tele approvate tutte dal proprietario): impronta con API di sistema (Android 9+),
  carte (PwdCarta, campi aggiuntivi della voce), `autofill/` con antifrode sul dominio (`Matching`), foglio PwdRegistra,
  alias (PwdAlias) con SimpleLogin (la via per Proton: Proton Pass non risulta avere API pubbliche), addy.io e indirizzo
  fisso (Murena ha un solo alias, senza API). kMail non ancora: parametri API da verificare e il piano my kSuite+ ha 2 alias.
  Importazione (`logic/Importer`, senza anteprima su richiesta del proprietario): Proton Pass ZIP/JSON non cifrato, Proton
  Authenticator, Aegis, 2FAS, Bitwarden, CSV (browser e altri), KeePass, QR di Google Authenticator; apertura e condivisione
  dei file verso Password; le passkey si trasferiscono solo da KeePass.
  Controllo violazioni (Have I Been Pwned, interruttore spento di base), salvataggio dei login digitati, riquadri Blocca e
  Genera. Mancano: kMail tra gli alias, Famiglia. Passkey in `passkey/` (Android 14+, formato KPEX di KeePassXC, browser approvati dalla persona): la catena e' stata provata sul telefono con KeePassDX su webauthn.io il 9 novembre. Poi Drive e Scanner (tele approvate).
  Il centro privacy dovrà elencare Murena per questa app.
- File, Scanner e PDF (uniti a `main` il 9 novembre): File e Scanner dentro l'APK principale (decisione del 9 novembre, come Orologio: stessa
  integrazione, peso piccolo; icone `eurise:drive` e `eurise:scanner`, senza voce nella barra). Moduli `feature/drive`
  (telefono + account WebDAV, Recenti, Offline, Cestino telefono 30 giorni, lettore PDF di sistema con zoom) e
  `feature/scanner` (CameraX, bordi e scatto automatico in `EdgeDetector`, raddrizzamento, filtri, PDF su telefono o
  cloud), QR e ritaglio; link con password e scadenza, Condivisi, versioni e sposta (Nextcloud); PDF: firma e annota su copia,
  ricerca da Android 15. Office resta APK separato. Mancano: lettura del testo (OCR, serve scelta sul peso), quindi nome
  automatico, scadenze e ricerca nei PDF; cartelle cifrate; kDrive via API. Cartelle allineate in `FolderSync` (decisioni in `SyncPlanner`,
  con freno se sparisce troppo; automatico ogni 6 ore solo in Wi-Fi). Peso della versione ufficiale: da 2,7 a 3,5 MB, quasi tutto CameraX. MANAGE_EXTERNAL_STORAGE va rivisto se un giorno si pubblica su Play.
- Resto della Galleria (ramo `galleria-completa`, 9 novembre, APK 165, da provare sul telefono e poi unire a `main`): dock Foto, Album, Luoghi, Cerca
  con fotocamera a lato. `data/GalleryStore` (SQLite di sistema: caricate, posizioni, nomi, diari), `UploadWorker` (Eurise/Foto/AAAA/MM, solo Wi-Fi di base,
  cartelle scelte, spento di base con spiegazione), eliminazione a tre scelte, foto "solo cloud" con miniatura locale, Luoghi (caselle da circa 10 km, elenco senza
  mappa, nomi da Nominatim con interruttore spento), Cerca locale (date, tipo, cartella, luogo), diari, condivisione senza posizione (`data/Files.kt`), cartella
  protetta (`SecureFolder`, `logic/SecureStream`; dati persi se si disinstalla senza tenerli), editor su copia, pulizia. Solo GalFoto, GalElimina e GalAccadde avevano
  un'anteprima: Luoghi, Cerca, diario, cartella protetta, editor e pulizia sono nello stile della suite, senza tela. Account: Murena e Nextcloud, collegati dentro la
  Galleria; kDrive arriva con l'API. Mancano: impronta per la cartella protetta, luogo nella scheda Accadde oggi, esportazione del diario. Il centro privacy dovrà elencare
  il cloud scelto e Nominatim per questa app.
- Attenzione: il 9 novembre `main` (6a16e07) NON conteneva i sei commit del ramo `bolle` (lente, ricerca universale, Musica, bolle): stavano solo in `integrazione`.
  Per questo l'APK 165, nato da `main`, risultava più vecchio. `galleria-completa` ora include `integrazione`; prima di un ramo nuovo controllare che `main` abbia tutto.
- Cartelle cifrate di File (ramo `galleria-completa`, APK 169, da provare): formato Cryptomator 8 in `core/cloud/crypto/Cryptomator.kt` (senza librerie, vettori RFC nei test, la compilazione
  fa aprire una cartella a pycryptomator), `feature/drive/VaultFs.kt`, solo su account cloud; si creano col lucchetto in una cartella cloud, si richiudono uscendo da File. Controllata solo la lettura da parte di un altro
  programma: quella di una cartella creata da Cryptomator non ha ancora un test. Alias kMail in Password (`AliasStore`, token + numero del servizio + casella): endpoint presi da fonti non ufficiali, mai provati; servono diritti di amministratore.
- Regola dei due tocchi (CLAUDE.md): alias kMail tolto dalla schermata (il codice in `AliasStore` resta) finché non c'è l'accesso dal browser; SimpleLogin e addy.io, che chiedono una chiave, sono da rivedere.
  kDrive: provato il 9 novembre con un'applicazione "Cellulare" registrata dal proprietario (ID a9bba3c7-42e3-4fae-89ad-0efc0111426b, redirect eurise://kdrive): login OAuth2 con PKCE senza chiave segreta riuscito, ma Infomaniak concede solo
  "profile email phone"; lo scope "drive" dà invalid_scope e l'API risponde 403 all_scopes ("require this specific scope: drive"). kDrive tolto da Cloud → Collega (modulo e codice di prova; il ramo di codice WebDAV resta) finché Infomaniak non abilita lo scope. Da riprendere solo se il supporto risponde. Famiglia: rimandata dal proprietario (9 novembre) alla fine della road map; anteprime PwdFamiglia* già sulla tela, non approvate.
- Centro privacy (ramo `galleria-completa`, 9 novembre, anteprime approvate): modulo `feature/privacy`, icona `eurise:privacy` tra le app; `core/suite/PrivacyCenter` con interruttori e registro (30 giorni, sul telefono). Meteo, notizie e ricette, borsa, oroscopo,
  video e percorsi controllano l'interruttore prima di contattare il servizio; Percorsi è spento di base come nell'anteprima. Il registro annota questi contatti e i passaggi del cloud, non le letture locali (contatti, calendario). Galleria e Password sono descritte ma non comandabili da qui: servirà il permesso di firma.
- File e altre app cloud: pillola "+ Aggiungi" = selettore di Android (`TreeFs`, permesso persistente): cartelle di kDrive, Proton Drive, Nextcloud ecc. esposte dalle loro app, senza API né token. Sfogliare, aprire, caricare; niente link, versioni, offline né cartelle cifrate.
- Attività su Murena (ramo `galleria-completa`): `feature/tasks/TasksSyncJob` e `core/data/model/Vtodo` (con test), database v6 (`MIGRATION_5_6`: uid, etag, base, `task_tombstones`). Interruttore in Cloud, spento di base, sullo stesso account delle note; un elenco con Sincronizza = un calendario VTODO (cerca lo stesso nome, altrimenti crea `eurise-<id>`). Unione campo per campo, a parità vince il telefono; campi sconosciuti e promemoria del server conservati, gli avvisi di Eurise restano sul telefono. Da provare sul telefono.
- Cloud, regola di fondo (9 novembre): Eurise fa da hub. Murena/Nextcloud è il canale di sincronizzazione piena (note, attività, foto, backup); kDrive, Proton e simili entrano solo come cartelle dalle loro app (selettore di Android), per documenti, backup e al più copia foto in un verso, mai togliendo foto dal telefono su quella base. Prossimo: integrazioni (scheda Persona, un solo +, Tastiera, riunioni, viaggi, modalità, cestino unico), poi lettura del testo, Browser; Famiglia in fondo. `galleria-completa` va unito a `main` dopo la prova del proprietario.
- Residui ancora da fare: Password (Famiglia: "cassaforte condivisa separata" nel documento, nessuna anteprima), File (kDrive: bloccato, vedi sopra).
- Ultimo APK: vedi la sezione "10 novembre, notte" in fondo (ramo `tastiera`) (contiene `galleria-completa`; prima 181 da `galleria-completa`), che contiene anche `integrazione`; su `main` 161 (`eurise-debug-N`, `eurise-password-debug-N`, `eurise-galleria-debug-N`). Compilare da una base aggiornata di
  `main`: un ramo vecchio dà un APK a cui mancano i lavori recenti.
- Prossimi passi, in ordine: resto della Galleria (caricamento su cloud, Luoghi, Cerca, diario di viaggio, condivisione senza
  posizione, cartella protetta, editor, pulizia); kDrive (bloccato, in attesa di Infomaniak);
  lettura del testo per Scanner e PDF come APK aggiuntivo (motore nativo troppo pesante per il principale); Browser su GeckoView con
  prototipo minimo per passkey e compilazione, Matrix per ultima; poi le integrazioni
- Ramo `bolle`: tutte le pagine della Scrivania usano lo stesso modello (`HomeBoard`, `HomeSlot`; `rightSlots`, `leftSlots`,
  convertite una volta dalle vecchie schede). I prossimi impegni e I tuoi appuntamenti con azioni per evento (`EventEntry`),
  tempo per ogni luogo (`refreshTravels`, anche #luogo nelle attività). Musica unica, Lavoro diventa Documenti.
  `SummaryBoard` e `CardCatalog` non sono più usati: da togliere.
- Sempre su `bolle`: Musica con più lettori (`NotificationStore.players`), barra unica con lente e browser jolly, Pannello e
  ricerca a scorrimento spenti di base (Griglia e icone), ricerca universale con contatti, browser, AI, Note, Attività, Calendario.
  L'icona Drive nella ricerca si aggiunge quando il ramo `documenti` è in `main`.
- Prossimi passi, in ordine: resto della Galleria,
  Password (APK separato), Drive e Scanner, con le funzioni in più del documento di progetto; poi le integrazioni
  (scheda Persona, + unico, Tastiera, riunioni, viaggi, modalità, cestino unico); centro privacy; sincronizzazione
  CalDAV delle Attività con Murena; in fondo Famiglia di Password.

## Integrazioni: scheda Persona e un solo + (ramo `galleria-completa`, 9 novembre, da provare sul telefono)
- Sulla tela, pagina Integrazioni, esistono anteprime solo per Collegamenti, Persona e un solo +. Tastiera, riunioni, viaggi, modalità e cestino unico NON hanno ancora anteprime: per CLAUDE.md prima si disegnano.
- Scheda Persona: modulo `feature/people` (`PersonRoute`, `PersonSource`), rotta `person/{key}`, richiesta `person:<chiave>` dalla Scrivania. Si apre dai collegamenti e dai contatti della Scrivania. Chiama, Messaggio, Email, Invita (apre il + con la persona già citata), compleanno (Date importanti, poi Rubrica), prossimi impegni con lei (invitata per email), Collegati.
  Non ancora: foto insieme (servono riconoscimento dei volti e permesso di firma con la Galleria), ultimo messaggio, file condivisi (File non è collegabile).
- Un solo +: `core/links/QuickCaptureSheet`, lettore `core/data/model/Capture` (con test). Tondo + accanto alla barra della Scrivania (telefono) e + in Oggi; gli altri + restano contestuali. "@Anna" collega ciò che nasce al contatto.
  Differenze dall'anteprima, volute: la persona viene collegata ma non aggiunta agli invitati (su un calendario sincronizzato partirebbe un invito vero); niente microfono finché non c'è la Tastiera di Eurise (la dettatura di sistema manderebbe la voce a un servizio non elencato nel centro privacy).

## Nextcloud alla pari di Murena (9 novembre, ramo `galleria-completa`, da provare su un Nextcloud vero)
- Il proprietario usa Murena; altri utenti potranno usare Nextcloud. Password chiede dove sta la cassaforte (`CloudChoiceDialog`); testi generici; `NextcloudLogin.Result.davUser` prende l'identificativo dal server (su molti Nextcloud differisce dal nome di accesso).
- Calendario e Contatti passano dal sistema: su Nextcloud servono DAVx⁵ o simili. Certificati autofirmati non gestiti.

## Office: decisione del 9 novembre (dopo le integrazioni)
- Un solo APK Eurise Office, motore LibreOffice core partendo da Collabora Office per Android (MPL 2.0), due interfacce sullo stesso documento:
  telefono = interfaccia nostra per le modifiche al volo (barra che cambia con la selezione, barra delle formule, revisioni, commenti, PDF) più
  "Tutte le opzioni" che apre l'interfaccia completa; tablet Volla (12,6", 2560×1600, Helio G99, 12 GB, tastiera) = interfaccia completa con
  tastiera e mouse, documenti affiancati, sezioni satinate della suite. Nextcloud Office/Euro-Office (AGPL, gira dal server) solo come
  "Apri nell'editor del cloud" da File.
- Primo passo: prototipo che compila solo il motore su GitHub Actions e misura spazio, tempo e peso. Se non ci sta: computer di compilazione
  o parti già compilate, da decidere con il proprietario. Poi anteprime telefono e tablet.

## Tastiera come ponte: anteprime (9 novembre, tela, pagina Integrazioni, seconda fila) – da discutere
- TastBarra (barra di Eurise sopra i tasti: Disponibilità, File, Persona, Codici), TastDisponibilita (orari liberi scelti e scritti nel testo,
  "forse" nel Calendario), TastFile (link con scadenza o allegato; il link lo crea File, la tastiera non ha Internet), TastCodici (codice 2FA
  proposto solo se il sito coincide, cassaforte aperta con l'impronta). Base prevista: fork di HeliBoard (GPLv3), APK separato, dialogo con
  l'APK principale e con Password solo con permesso di firma.
- 10 novembre, decisioni del proprietario sulla Tastiera: Disponibilità con calendario del mese (frecce per i mesi dopo), giorno scelto → orari liberi
  scorrevoli a destra e sinistra; fila dei numeri accesa di base (si può nascondere); simboli della pressione lunga in piccolo sui tasti; emoji e
  simboli; suggerimenti e strumenti (traduci, voce, penna, appunti, cursore, una mano, impostazioni) uniti in una fila con opzione per separarli;
  obiettivo: tutte le funzioni di Gboard, tastiera Apple e Samsung, tutto sul telefono. Base consigliata: HeliBoard (GPLv3, 4.2 di ottobre 2026,
  senza Internet); FlorisBoard è ancora beta senza suggerimenti. Punto debole: scrittura scorrendo (HeliBoard la ha solo con la libreria chiusa
  di Google, esclusa da CLAUDE.md): da costruire libera. Funzioni in più proposte (frase → attività, calcoli, arrivo alle…, lingua per
  conversazione, appunti protetti, comandi /, abbreviazioni, nomi della Rubrica, tablet) in attesa di scelta.
- 10 novembre: pulsante degli strumenti a destra (opzione a sinistra per i mancini); tutte e nove le funzioni in più approvate; base HeliBoard
  approvata. FUTO Keyboard esclusa come base: licenza FUTO Source First (solo uso non commerciale, niente sublicenze) incompatibile con GPLv3;
  utile solo il suo dataset di swipe in inglese (MIT) per il riconoscitore libero dello scorrimento.

## Tastiera, Voce (ramo `tastiera`, notte tra 10 e 11 novembre, da provare sul telefono)
- Ramo `tastiera` nato da `galleria-completa`. Eurise Tastiera in `keyboard/` (HeliBoard 4.2, vedi `keyboard/EURISE.md`), APK
  `eurise-tastiera-debug-N` (lavoro a parte nella compilazione). Eurise Voce in `voice/` (whisper.cpp in `third_party/`), APK
  `eurise-voce-debug-N`.
- Fatto: punto 1 (base, temi Perla/Notte, numeri e simboli, strumenti a destra, barra di Eurise con Disponibilità/File/Persona/
  Codici), punto 2 (le nove funzioni: /comandi, calcoli, @contatti, abbreviazioni, "Crea attività" via app Eurise, cose
  copiate, "arrivo alle", lingua per app, nomi della Rubrica, tablet con sola barra), punto 3 (scrittura scorrendo libera:
  `GlideDecoder`, prova su tracce simulate con percentuale nel riepilogo), punto 4 (dettatura con Whisper in Eurise Voce).
- Non fatti: traduzione (Bergamot, compilazione nativa molto pesante: va prima un prototipo come per l'Office) e scrittura a
  mano (manca un modello libero pronto). File come link dal cloud: serve un canale con File dell'app Eurise.
- Limiti noti: "Arrivo alle" usa l'ora dell'evento, non il tempo di viaggio; la lingua si ricorda per app, non per
  conversazione (la tastiera non sa con chi si scrive); i codici 2FA compaiono solo se la voce di Password è collegata
  all'app e la cassaforte è aperta.

## Riunioni, viaggi, modalità, cestino unico: anteprime (10 novembre, tela, pagina Integrazioni, terza fila) – da discutere
- IntRiunione: nota dell'evento aperta all'inizio (dall'avviso), presenti da toccare, ordine del giorno spuntabile, appunti in cui
  le righe con @persona e data diventano attività collegate all'evento alla chiusura; "Condividi il riassunto" solo a richiesta.
- IntViaggio: da un biglietto (PDF in File o condiviso verso Eurise, letto sul telefono) si preparano, ognuna togliibile: voli nel
  Calendario, sveglia e fuso nell'Orologio, cartella in File › Viaggi, diario nella Galleria, mappa offline (spenta di base, unica cosa
  che va su Internet, arriva con Mappe), modalità Viaggio nelle date. Dalle email solo quando ci sarà Mail.
- IntModalita: Lavoro, Casa, Viaggio, Notte; ognuna cambia Scrivania, notifiche, calendari ed elenchi, suoni; accensione per orario
  (salta festivi e ferie) o durante gli eventi di un calendario. Niente accensione per luogo, per non leggere la posizione.
- IntCestino: un cestino per Note, Attività, File, Foto ed eventi, 30 giorni, i collegamenti tornano con ciò che si ripristina; in fondo
  "Passa a un telefono nuovo" (backup cifrato o QR tra i due telefoni). Foto e Password dagli APK separati: serve il permesso di firma.

## In fondo alla road map: computer (10 novembre) – si parte solo con l'ok esplicito del proprietario
Priorità invariata: /e/OS e Android prima di tutto. Quanto segue viene dopo tutto il resto, Famiglia di Password compresa.
- Piattaforme: Linux desktop (Ubuntu, Fedora…), poi forse macOS e Windows. App: Office, lettore PDF, Note, Attività, Calendario,
  Browser e altre. Struttura proposta: Kotlin Multiplatform per la logica comune, Compose Multiplatform per l'interfaccia desktop
  (JVM: lo stesso codice gira su Linux, macOS e Windows; cambiano solo pacchetto e firma). Pacchetto Flatpak su Linux.
  Decisione da scrivere in CLAUDE.md prima di toccare la struttura (è difficile da cambiare dopo).
- Già da ora, a costo zero: la logica pura (formati, unioni, cifratura, WebDAV/CalDAV) resta senza `android.*`, così passerà
  ai moduli comuni senza riscritture.
- Cloud sul computer: i file arrivano già dal client Nextcloud/Murena. Note e Attività invece parlano direttamente WebDAV/CalDAV
  con la nostra unione a tre vie (scrivere nella cartella sincronizzata creerebbe copie in conflitto). Accesso dal browser in
  due tocchi anche lì. Cartelle cifrate aperte dalla nostra app (formato Cryptomator).
- Ordine: 1 moduli comuni multipiattaforma (telefono invariato); 2 Note e Attività; 3 Calendario; 4 lettore PDF (PDFium o
  poppler); 5 Office (LibreOfficeKit con la nostra interfaccia, "Tutte le opzioni" = interfaccia di Collabora); 6 Browser.
- Browser sul computer (idea del proprietario): Firefox così com'è, aggiornato da Mozilla, con la nostra interfaccia ed
  estensioni disattivabili per l'integrazione (password e passkey dalla cassaforte, invia a Note/Attività, collegamenti),
  in dialogo con l'app Eurise via native messaging. Limite: un'estensione cambia colori, barra laterale, nuova scheda,
  pulsanti e menu, non l'intera finestra. Da valutare se la stessa estensione serve anche su Firefox per Android al posto
  del browser GeckoView.
- Office online: la collaborazione in tempo reale passa da Collabora Online (Nextcloud Office) sul server dell'utente; le
  nostre app aprono quelle sessioni. Gli strumenti collaborativi nostri (chi modifica, commenti con @persona → attività,
  revisioni, collegamenti) funzionano ovunque. Un nostro server Office è sconsigliato (costi, privacy, manutenzione).

## 10 novembre, dopo la prova: home, web app, ricerca, I miei dati (ramo `tastiera`)
- Fatto (APK 187): tolto il + accanto alla barra della home (la cattura passa dalla ricerca universale); la lente è di nuovo in fondo
  a destra nella barra e "respira": 2,4 s per verso, da 0,8 a 1,3 volte, colore d'accento pieno al massimo (`BreathingSearchIcon`).
- Web app (APK 187): i browser installano le PWA come scorciatoie fissate; Eurise non riceveva la richiesta e sparivano. Ora
  `apps/PinShortcutActivity` accetta `CONFIRM_PIN_SHORTCUT`, `apps/WebApps` le elenca (FLAG_MATCH_PINNED, solo da launcher
  predefinito), le apre, ne mostra l'icona e le toglie ("Togli la web app" nel menu). Categoria dal nome, altrimenti Browser.
  Quelle installate prima vanno reinstallate dal browser: la richiesta allora non è stata accettata da nessuno.
- Anteprime da approvare: pagina Scrivania, fila "Ricerca universale con una mano" (RicBasso, RicAppuntamento, RicDocumenti);
  pagina Password, fila "I miei dati" (PwdDati, PwdDatiCompila). Password oggi compila solo accessi e carte: i dati personali e
  professionali (P.IVA, CF, PEC, codice univoco, IBAN, sede, documenti) sono da scrivere, dentro la cassaforte .kdbx, con
  impronta o PIN per vederli, copiarli o compilarli. Più profili (Personale, Studio).
- Ricerca universale con una mano (APK 189, tavole RicBasso/RicAppuntamento/RicDocumenti approvate con due modifiche): barra in basso,
  contatti (punteggio dalle interazioni, `ContactsRepository.ranked`) e app in file laterali indipendenti, due voci intere e la terza
  accennata, primo risultato a destra ("Ricerca per mancini" in Aspetto lo porta a sinistra); sopra, Calendario, Note, Attività e
  conversazioni. Fila Nota/Da fare/Evento/Documenti/Web sopra la tastiera: fogli rapidi in `core/links/QuickSheets.kt` (evento con
  mese e orari liberi, `core/data/calendar/FreeSlots` con test), `files/DocumentsSheet.kt` (telefono + Murena/Nextcloud con
  `WebDav.search`), Web con il browser predefinito. Invio apre il primo contatto o la prima app. Tolti il + della barra e i bersagli
  browser/AI della vecchia ricerca. Le cartelle di kDrive/Proton aggiunte in File non sono cercate dal foglio Documenti.
- Password, I miei dati (APK 189, tavole PwdDati con "Altri dati" e PwdDatiCompila): profili come voci KeePass con il segno
  `Eurise-Profilo` e un campo per dato (persona, attività, indirizzo, più i campi aggiunti con titolo e valore), `logic/Profiles.kt`;
  `data/SensitiveGate.kt` chiede impronta o PIN per vedere, copiare o compilare dati riservati e carte, valido 2 minuti, chiuso dal
  blocco; compilazione dei moduli di dati in `autofill` (`Matching.byProfileWords`, test in KdbxTest). Android 8 senza richiesta PIN.
- Tastiera: tasto microfono sulla fila in basso accanto alla virgola (solo lettere), apre la dettatura di Eurise Voce.

## Calcolatrice, lettore QR, lettura dei documenti (10 novembre, sera) – anteprime da approvare
Richiesta del proprietario prima di allontanarsi. Tela, pagina nuova "Calcolatrice, QR e documenti" e pagina Integrazioni (TastCalcolatrice).
- Tastiera: quinto pulsante "Calcola" nella barra di Eurise (Disponibilità, File, Persona, Codici, Calcola), con icona sopra l'etichetta
  per farli stare tutti; il pannello sostituisce i tasti: tastierino con %, IVA, €↔, "Scrivi 1.525" (tenuto premuto scrive anche il calcolo).
- Calcolatrice (CalcPrincipale, CalcPro, CalcGrafico): nastro dei calcoli con etichette e "Salva in Note", risultato mentre si scrive,
  funzioni scientifiche; Professionale: fattura con cassa, IVA, ritenuta, forfettario con bollo, anche dal netto, più scorporo IVA,
  sconto e ricarico, rata, giorni tra date; Unità; Grafico con funzioni, zeri, minimo e intersezioni. Da decidere: sezione dell'APK
  principale (come Orologio) o app a parte; proposta: sezione dell'APK principale, `feature/calculator`.
- Motore già scritto e provato (core/data/calc): `Calc` (numeri all'italiana, percentuali da ufficio, funzioni, gradi/radianti,
  formato) e `Invoice` (prospetto e calcolo inverso dal netto), test in `CalcTest`. Il grafico richiederà la variabile x.
- Lettore QR (QrLettore, QrRisultato): oggi è una modalità dello Scanner con una finestra semplice. Proposta: lettore a sé con torcia,
  "Da una foto", "Crea un QR", "Letti prima"; risultati capiti per tipo: pagoPA (importo, codice avviso, ente; la scadenza non è nel
  codice, la sceglie la persona → Da fare), link con dominio in evidenza, Wi-Fi, contatti, eventi, IBAN, 2FA verso Password.
- Lettura dei documenti (DocLeggi, DocMotore), letta come "lettura del testo" (OCR) delle scansioni e dei PDF: nome proposto, cartella,
  scadenze e importi → Da fare, PDF cercabile, lettura ad alta voce. DECISIONE DEL PROPRIETARIO prima del codice: il motore (pesante,
  nativo) va in un'app a parte "Eurise Leggi" scaricata a richiesta, come previsto; candidati liberi da provare con un prototipo che
  misuri peso e qualità in italiano: Tesseract (Apache 2.0, tramite Tesseract4Android) o un modello leggero via ONNX Runtime (MIT).
  Interruttore con spiegazione (analisi dei contenuti), tutto sul telefono.

## 10 novembre, notte: approvazioni e lavoro fatto (ramo `tastiera`)
Il proprietario ha approvato: riunioni, viaggi, modalità, cestino unico (tavole Int*), calcolatrice nella Tastiera e calcolatrice,
lettura dei documenti; "mi fido del resto" (lettore QR compreso). Proverà direttamente l'APK e poi si lima.
- Fatto e compilato:
  - Tastiera: comando "Calcola" (quinto nella barra, `CalcPanel` in `keyboard/.../Panels.kt`), percentuali da ufficio anche nei
    calcoli scritti nel testo (`keyboard/.../Calc.kt`), tasto microfono sulla fila in basso.
  - Calcolatrice: `feature/calculator` (APK principale, icona "Calcolatrice" tra gli Strumenti, rotta `calculator`): Calcolo con
    nastro (etichette, Salva in Note, Copia), funzioni e gradi/radianti; Professionale (fattura dal compenso o dal netto,
    forfettario con bollo, scorporo, sconto e ricarico, rata, giorni lavorativi); Unità; Grafico (fino a 3 funzioni, zoom con le
    dita, zeri ed estremi). Motore `core/data/calc` (Calc, Invoice, Finance) con test.
  - Lettore QR: icona "Lettore QR" (rotta `qr`, Scanner che parte in QR); `QrContent` con test; fogli per tipo in `QrScreens.kt`;
    Da una foto, Crea un QR (testo o Wi-Fi, condivisione PNG), Letti prima (30, mai i 2FA); dal vivo anche Data Matrix, EAN, Code 128.
- Da fare, nell'ordine (tutto già approvato, si scrive direttamente):
  1. Riunioni (IntRiunione): "Apri la nota della riunione" dall'evento e dall'avviso d'inizio; presenti, ordine del giorno,
     appunti; alla chiusura le righe con @persona e data diventano attività collegate all'evento (lettore `Capture` già esistente).
  2. Modalità (IntModalita): Lavoro, Casa, Viaggio, Notte nel Pannello; ognuna cambia categoria iniziale della Scrivania, notifiche
     lasciate passare, calendari ed elenchi visibili, suoneria; accensione per orario (salta festivi e ferie) o durante gli eventi
     di un calendario. Niente luogo.
  3. Cestino unico (IntCestino): Note, Attività, File (cestino 30 giorni del telefono), Foto (cestino di sistema, Android 11+),
     eventi; ripristino con i collegamenti; "Passa a un telefono nuovo" porta al backup cifrato. Password e Galleria: permesso di firma.
  4. Viaggi (IntViaggio): da un biglietto PDF in File o condiviso verso Eurise; voli nel Calendario, sveglia e fuso nell'Orologio,
     cartella File › Viaggi, diario nella Galleria, mappa offline spenta di base, modalità Viaggio nelle date.
  5. Lettura dei documenti (DocLeggi, DocMotore): app a parte "Eurise Leggi" scaricata a richiesta. Primo passo: prototipo che
     compili il motore su GitHub Actions e ne misuri peso e qualità in italiano (Tesseract via Tesseract4Android, Apache 2.0);
     poi nome proposto, cartella, scadenze e importi → Da fare, PDF cercabile. Interruttore con spiegazione, tutto sul telefono.

## 11 novembre, notte: riunioni, modalità, cestino unico, viaggi, prototipo Leggi (ramo `tastiera`)
Il proprietario prova sul telefono quanto in attesa (ricerca universale, I miei dati, web app, calcolatrice, lettore QR, Tastiera,
Voce, Galleria, cartelle cifrate, centro privacy, Attività su Murena); le correzioni arrivano dalla sua prova. Intanto, nell'ordine:
- Riunioni (APK 194–195): `feature/notes/meeting` (MeetingScreen, MeetingViewModel, MeetingDoc con test). "Nota della riunione"
  nell'evento (non per quelli di tutto il giorno) e avviso un minuto prima dell'inizio per gli eventi con altre persone invitate
  (`Reminders`, canale "Inizio delle riunioni"). Presenti dagli invitati (`CalendarRepository.attendees`, `isMeeting`), ordine del
  giorno anche dagli elenchi della descrizione, appunti. "Chiudi la riunione": le righe con @persona e data (`core/data/meetings/
  MeetingActions`, test) diventano attività collegate a nota ed evento; si può richiamare per le azioni nuove. Riassunto solo a
  richiesta (condividi). La nota è normale (si apre anche in Note), nasce alla prima modifica; `MeetingStore` lega occorrenza e nota.
- Modalità (APK 195): `core/data/modes` (ModeRules puro con test, Modes con salvataggio e sveglia `ModeReceiver`). Nel Pannello una
  fila Lavoro/Casa/Viaggio/Notte: tocco = a mano fino al prossimo cambio (ritocco = automatico), pressione lunga o "Imposta" =
  `ModesSheet`. Ognuna: categoria di partenza della Scrivania (anche il tasto Home ci porta), notifiche (Non disturbare, con
  spiegazione prima di chiedere l'accesso; nel centro privacy compare tra i permessi), suoneria, calendari ed elenchi visibili
  (filtrati in Calendario e Attività). Accensione per orario (festivi italiani e giorni con evento "Ferie"/"Vacanze" saltabili) o
  durante gli eventi di un calendario; mai luogo. Uscendo tornano suoneria e filtro di prima. Di base tutto spento.
- Cestino unico (APK 196): database 7 (tabella `trash`, migrazione 6→7), `core/data/trash/TrashRepository`. Attività (con passi) ed
  eventi tolti vengono copiati con i collegamenti e tornano (id nuovi) ricollegati; note col loro cestino; file col cestino di File;
  foto dal cestino di Android 11+ (ripristino con conferma di sistema; servono i permessi foto, altrimenti avviso). Si apre da
  File › Cestino e dal cestino di Note (rotta `trash`). Filtri, Svuota con conferma, "Passa a un telefono nuovo" → backup cifrato.
  Mancano: Password e Galleria (serve il permesso di firma), eventi ricorrenti (non si cancellano da Eurise).
- Viaggi (APK 197): `core/data/trips` (PdfText: testo dei PDF senza librerie, con test; Bcbp: carte d'imbarco IATA; Tickets: voli e
  treni dal testo; Airports: ~150 aeroporti con fuso). `feature/calendar/trips` (TripScreen, TripViewModel: codici PDF417/Aztec letti
  dalle pagine con PdfRenderer + ZXing). Si apre condividendo un PDF verso Eurise, da File (azione "Viaggio" sui PDF) o dal Lettore QR
  (carta d'imbarco; il lettore ora legge anche PDF417 e Aztec). Ognuna togliibile: Calendario (orari del luogo convertiti nel fuso
  del telefono), sveglia in una data (Alarm.date, `ClockContract.trip`), fuso della destinazione nell'Orologio, PDF in Documenti ›
  Viaggi, modalità Viaggio nelle date (`Modes.addTrip`). Diario nella Galleria e mappa offline mostrati spenti (arrivano con i loro
  APK). Limiti: le scansioni (immagini) non si leggono finché non c'è Eurise Leggi; treni riconosciuti con regole semplici.
- Lettura dei documenti, primo passo (prototipo): modulo `read/` (Eurise Leggi, prova) con Tesseract4Android 4.7.0 (JitPack, solo per
  quel gruppo e solo con EURISE_READ=1, così non tocca le altre compilazioni). Lavoro "Prototipo Eurise Leggi": APK
  `eurise-leggi-debug-N`, peso nel riepilogo, e misura della qualità in italiano (`.github/scripts/ocr_quality.py`: documenti di
  prova rovinati come scansioni e foto, modelli fast e best, caratteri e parole giusti, importi/scadenze/codici ritrovati).
  Risultati (APK 198, Tesseract 5.5): APK ridotto 7,6 MB (motore nativo arm64), italiano fast 2,6 MB a richiesta; sulle prove
  99,5–99,9 % di caratteri giusti, importi/scadenze/codici 11 su 11 anche da foto difficile.
  DECISO (10 novembre): il motore è Tesseract; ONNX non si prova (porterebbe solo peso, non qualità). Prossimi passi: compilare
  Tesseract e Leptonica dai sorgenti dentro il progetto (third_party, come whisper.cpp) al posto dell'AAR di JitPack, per F-Droid;
  poi nome proposto, cartella, scadenze e importi → Da fare, PDF cercabile, lettura dei biglietti scansionati per i Viaggi.

## Aspetto Eurise per Linux (10 novembre, deciso dal proprietario) – ultimo passo della chat del brand
Dopo l'approvazione del brand, prima delle app desktop. Per GNOME (Ubuntu, Fedora) e KDE (Kubuntu e altri).
- GNOME: estensione "Aspetto Eurise" (extensions.gnome.org, un clic) che accesa applica e spenta ripristina: tema di icone Eurise
  (anche per Firefox, LibreOffice, Thunderbird…), sfondi che cambiano con l'ora (cieli della Scrivania, Perla e Notte), accento,
  chiaro/scuro, Plus Jakarta Sans, dock di Ubuntu flottante e satinato, tema del pannello. Da verificare che la revisione accetti
  un'estensione che porta il tema di icone; in alternativa pacchetti .deb e .rpm.
- KDE: tema globale (icone, colori, stile del pannello e delle finestre, sfondi) installabile dalle impostazioni con un clic.
- Limite: le app libadwaita di GNOME prendono accento, caratteri e chiaro/scuro ma non forme proprie; niente CSS forzato
  (si rompe a ogni aggiornamento). Schermata di accesso fuori.
- Metodo: anteprime sulla tela, pagina "Linux" (scrivania Ubuntu con pannello, dock, File e sfondo; stessa cosa per KDE).

## 11 novembre: prova del proprietario sul telefono (APK 198) e correzioni (ramo `tastiera`)
Giudizio: Voce riconosce molto bene (anche la punteggiatura) ma è lenta col pacchetto più pesante; Lettore QR non funzionava;
scanner pessimo nel trovare e ritagliare le pagine. Deciso: Tesseract per Eurise Leggi (vedi sopra).
Fatto (APK 203, compilazione verde con i test):
- Tastiera: lo spazio dichiarato alle app ora conta la barra di Eurise (prima le app restavano coperte, anche fuori dalla ricerca);
  fascia di sistema con freccia e mondo tolta dove Android lo permette (`euriseHideImeNavBar`, dal 15; da verificare sul Murena);
  barra: Calcola, Codici, File, Persona, Disponibilità, Browser con icona sopra l'etichetta; Browser cerca subito il testo scritto o
  selezionato, pressione lunga = browser installati o assistenti sul web (`WebSearch.kt`, `BrowserPanel`); nome "Eurise Tastiera"
  anche nelle versioni di prova, "based on HeliBoard" in Informazioni. Manca: icona propria della Tastiera (è ancora quella di HeliBoard).
- Tema chiaro: `glass(solid = true)` per i pulsanti (bianco quasi pieno, bordo, ombra) nella ricerca; velo di fondo grigio caldo.
- Bolle: appuntamenti con Sposta (giorno e ora) ed Elimina (cestino unico), pulsantini a 26 dp come in "Ti hanno cercato", nota della
  riunione → schermata riunioni; bolla Calendario di nuovo col mese (`PlacedCard` alta 30); riga sotto alba e tramonto con sveglia,
  conto alla rovescia o cronometro (`core/suite/ClockStatus`, scritto da `ClockStore`) o "No sveglia", menù Sveglia/Cronometro/Conto
  alla rovescia (sezioni `clock:0/1/2`); dopo la risposta da Eurise la conversazione si segna letta e l'eco non torna per 30 s.
- Scanner: foglio dai bordi (`HoughQuad`, test), analisi più fine; codici con fotogrammi 1280×960, modalità accurata, centro + intero
  + invertito. DA RIPROVARE sul telefono: se non basta ancora, prossimo passo raffinare gli angoli sul fotogramma dello scatto.
Da fare, in quest'ordine (anteprime sulla tela prima del codice dove indicato):
1. Galleria: lettore video integrato (Media3 ExoPlayer, motivo da scrivere nel commit) — editor foto più evoluto (anteprima: ritaglio
   con proporzioni, raddrizza, luce/contrasto/saturazione/calore, filtri, testo e disegno) — in ogni scelta di colore anche "il tuo"
   (selettore con ruota/HEX, componente comune in `core/designsystem`, usato in tutta la suite).
2. Coerenza delle icone: un solo stile (quello di EuriseIcons) per condividi, altro, indietro ecc. in tutte le app e negli APK separati
   (Galleria, Password, Tastiera, Voce); censire le icone fuori stile.
3. Password: leggere le carte (fotocamera con Tesseract di Eurise Leggi per numero, scadenza, intestatario; NFC per numero e scadenza
   delle carte contactless) e riempire i campi prima di salvare. Il resto di Password quando il proprietario inizia a usarla.
4. Voce più veloce: misurare (thread, modello quantizzato q5/q8 del pacchetto pesante, dettatura a pezzi mentre si parla).
5. Widget di altre app dentro le bolle (AppWidgetHost; anteprima prima: aggiunta dal menù delle bolle, aspetto integrato).

## 11 novembre, sera: Tastiera AI, Galleria, icone, carte, Voce, QR e scanner, widget (ramo `tastiera`, APK 204–210)
Tutto scritto senza aspettare conferme (richiesta del proprietario); anteprime sulla tela prima del codice dove serviva.
- Tastiera (APK 204/207): tasto **AI** nella barra, di base senza collegamento; si collega Le Chat, Claude, ChatGPT,
  Perplexity o Duck.ai (segnata «app» se installata), pressione lunga = cambia o togli. **Browser e AI si aprono in un
  riquadro** sopra l'app in cui si scrive (`app/.../web/WebPopupActivity`, permesso di firma, WebView di sistema): la
  Tastiera resta senza Internet. Nel riquadro «Apri nel browser» / «Apri nell'app» porta fuori la ricerca. Browser:
  motore del riquadro (DuckDuckGo di base, Startpage, Qwant, Ecosia, Google) e browser per uscire. Senza l'app Eurise si
  apre direttamente il browser o l'app. Manca: indirizzo libero per un assistente non in elenco.
- Galleria (anteprime sulla tela, pagina Galleria, seconda fila: GalVideo, GalRitaglio, GalRegola, GalTesto, ColoreTuo):
  - Lettore video integrato (`ui/VideoPlayer.kt`, Media3 ExoPlayer 1.5.1 solo motore): doppio tocco ±10 s, luminosità e
    volume scorrendo, due dita per riempire, barra con miniature, velocità, audio, ripeti, fotogramma come foto, Taglia
    (copia senza ricodifica, `data/VideoTools.kt`), finestra sopra le altre app (anche uscendo con Home). Anche i video
    della cartella protetta (senza fotogrammi né altre app).
  - Editor: fondo scuro, ghiera Raddrizza ±30°, griglia dei terzi, proporzioni; Ombre/Alte luci (curva `toneLut`),
    Vignetta, Automatico (istogramma); filtri con miniature e intensità (`Look`); scritte in 4 stili, modificabili;
    pennarello, evidenziatore, gomma; Ripeti; occhio tenuto premuto = originale.
  - «Il tuo colore»: `core/designsystem` `ColorRow`, `ColorPickerSheet`, `OwnColorSwatch`, `ColorMath` (test). Le tinte
    salvate per nome accettano un HEX (`tintTones`/`tintTone`): attivo in Note (testo, evidenziatore, disegno, taccuini) ed
    elenchi di Attività. Mancano: calendari (prendono il colore dal provider), colori della Scrivania.
- Coerenza delle icone (censimento): Galleria, Password, Voce e moduli dell'APK principale usavano già solo EuriseIcons.
  Fuori stile trovati e sistemati: tasti e barra della Tastiera (HeliBoard; ora `eurise_key_*` con lo stile Material di
  base, `KeyboardIconsSet.euriseIcons`), notifiche del Calendario (icone di Android → `ic_stat_bell`, `ic_stat_note`), «✕»
  testuale nella Calcolatrice. Restano fuori stile: le schermate di impostazione della Tastiera (HeliBoard) e la sua icona.
- Password: «Avvicina la carta» (NFC, `data/CardNfc.kt`, logica EMV `logic/Emv.kt` con test: numero, scadenza, a volte
  intestatario; niente pagamenti) e «Fotocamera» (apre Eurise Leggi, `read/.../ScanCardActivity.kt`: CameraX + Tesseract,
  sagoma della carta, numero valido due volte; `core/suite` `CardContract` e `CardText` con test). Per la fotocamera va
  installata Eurise Leggi (artefatto `eurise-leggi-debug-N`). CVV sempre a mano.
- Voce (APK 209): modello caricato mentre si parla; dettatura a pezzi nelle pause (`Chunker`, test) con testo che compare
  mentre si parla; contesto audio ridotto alla durata del pezzo; flash attention; pezzo precedente come contesto; thread
  4 di base sugli 8 core, «Misura la velocità» (dall'icona di Voce) prova 2/4/6 e tiene il migliore. DA PROVARE: tempi
  e qualità col pacchetto pesante; se la qualità cala, togliere il contesto ridotto (`Whisper.transcribe(fullContext)`).
  Non fatto: modello q8 (più grande, forse più veloce: da misurare se serve ancora).
- Lettore QR: zoom 1,8× e fuoco al centro ogni 3 s; codici a barre dritti (fotogramma girato). Scanner: bordi ricercati
  sulla foto scattata. DA RIPROVARE sul telefono.
- Widget delle app nelle bolle (anteprime WidAggiungi, WidBolla sulla pagina Bolle): catalogo con scheda «Widget delle
  app» (per app, anteprima e misura), permesso di Android, schermata di impostazione del widget; bolla con titolo dell'app
  e «Apri»; si toglie come le altre (libera il numero). `home/AppWidgets.kt`; `HomeSlot.widget` e `HomeSlot.key` (più
  widget nella stessa pagina). Manca: il widget non segue l'altezza scelta per la bolla (usa la sua altezza minima).
Prossimo: prova del proprietario di tutto questo; poi Eurise Leggi oltre il prototipo (Tesseract dai sorgenti in
third_party), Password quando il proprietario comincia a usarla.

## 11 novembre: tutto sul ramo `brand` (chat del brand)
Il proprietario ha chiesto di unire tutti i rami qui: `tastiera` è unito in `brand` (nessun conflitto), gli altri rami erano già
contenuti. **Si lavora su `brand`.** Brand: vedi `docs/BRAND.md`.
Fatto dopo l'unione (da provare sul telefono):
- Tastiera: la barra di Eurise sta sopra e i suggerimenti subito sopra i tasti; impostazione «Barra di Eurise sopra i suggerimenti»
  (Barra degli strumenti) per l'ordine di prima; i pannelli si aprono sempre al posto dei tasti (`EuriseBar.arrange`).
- Tastiera: altezza al 112% in verticale di base (tasti presi per sbaglio). Chi l'aveva già cambiata a mano tiene la sua.
- Tastiera: chiaro/scuro come le bolle della Scrivania (`HomeTheme`, broadcast `eu.eurise.action.HOME_THEME` con permesso di firma,
  mandato da `tellKeyboardTheme` quando cambia `scene.themeDark`); impostazione «Chiaro e scuro come la Scrivania» in Aspetto,
  vale con il giorno/notte automatico acceso. Icona propria della Tastiera: arriva con l'unione (stella polare).
- Tema Notte: `EuriseTheme` dà ai testi il colore del tema (prima titoli e righe senza colore restavano neri sul fondo scuro).
- Password, NFC: controllo di presenza diradato, risposte 61xx/6Cxx seguite, applicazioni note provate (PagoBANCOMAT per prima);
  se non legge, il foglio dice il passo («Lettura fermata a: …», es. «avvio 6985»). Se non basta, chiedere al proprietario quel testo.
- Notifiche della Galleria con la stella (`ic_stat_eurise`).

## 11 novembre, notte: Eurise Leggi completa (ramo `brand`, APK 223–224) – da provare sul telefono
Ordine deciso dal proprietario per la road map: 1 Leggi, 4 traduzione e scrittura a mano, 6 Mappe/Messaggi/Telefono, 5 Office,
3 Browser, poi il resto. Per i punti nuovi valgono anteprime o prototipo prima del codice.
- Motore (APK 223): Tesseract 5.5.1 e Leptonica 1.85.0 dai sorgenti in `third_party/` (copie ridotte, vedi i loro EURISE.md), CMake
  proprio in `read/src/main/cpp` (senza motore legacy, grafica di debug e librerie d'immagine), ponte JNI `eurise_ocr`, classe
  `eu.eurise.read.ocr.Ocr`. Tolti Tesseract4Android e JitPack. Versione ridotta 3,6 MB (prima 7,6). La compilazione misura la
  qualità con lo stesso motore compilato per il computer (`host_test.cpp`, EURISE_OCR in `ocr_quality.py`): fast 99,5–99,9 %.
- Collegamento (APK 224): `core/suite/ReadContract` (servizio `ReadService` di Leggi, permesso della suite, Messenger);
  `core/data/docs/ReadClient` + `ReadPagesProvider` (pagine passate con permesso temporaneo per file, cancellate subito; `<queries>`
  per i pacchetti di Leggi). Leggi risponde con testo, parole e riquadri (TSV) e misure dell'immagine. Inglese a scelta in Leggi.
- Logica pura con test (`core/data/docs`, DocsTest): `DocReader` (tipo e cartella, chi lo manda, mese, nome «2026-11 Bolletta
  luce Enel», scadenza vicino a «entro/scadenza», importo vicino a «totale da pagare», IBAN con controllo, codice avviso pagoPA),
  `OcrWords`, `SearchablePdf` (JPEG + testo invisibile in Helvetica WinAnsi, riletto da PdfText nei test; provato anche con
  qpdf e pdftotext).
- Scanner (tavole DocLeggi e DocMotore): scheda Testo nella revisione; spiegazione prima di accendere (`DocReading`, spenta di
  base, «Leggi ogni scansione da sola»); nome proposto se non toccato; Da fare con scadenza, importo, IBAN e codice; copia; lettura
  ad alta voce con la sintesi del telefono; PDF cercabile in Documenti/<cartella proposta> (es. Casa/Bollette) o Eurise/<cartella>
  sul cloud. Differenza dalla tavola: le lingue si scelgono in Leggi, non nel foglio.
- File: «Aggiungi il testo (PDF cercabile)» sui PDF di sole immagini (copia «… (con testo).pdf» accanto, `Searchable.kt`).
- Viaggi: biglietti PDF scansionati letti da Leggi se la lettura è accesa. Centro privacy: voce «Lettura dei documenti», si spegne lì.
- Da provare: scansione di una bolletta (proposte e PDF cercabile), «Aggiungi il testo» su un PDF scansionato, biglietto
  scansionato in Viaggi. Leggi va installata (`eurise-leggi-debug-N`) e va scaricato l'italiano dall'app Leggi.
- Restano: il pulsante «Installa» apre lo store (market://), che non ha ancora Leggi; ricerca di File nel testo dei PDF.

## 11 novembre, notte: punto 4, prototipo della traduzione (ramo `brand`, APK 226) e scrittura a mano
- Motore: slimt (MIT, copia di Offline Translator, F-Droid) con ruy e SentencePiece (Apache 2.0), dai sorgenti in `third_party/`
  (circa 4,5 MB di sorgenti, vedi i loro EURISE.md). Modulo `translate/` (EURISE_TRANSLATE=1, lavoro «Prototipo Eurise Traduci»),
  `engine.hpp` comune a JNI e prova sul computer; modelli di Firefox (MPL 2.0) dall'elenco pubblico di Mozilla su Google Cloud
  Storage (`Models.kt`, scelta: rilascio migliore, base-memory), decompressi nei file dell'app.
- Misure (CI): APK ridotto **2,2 MB**; modelli 25 MB per direzione; chrF su 12 frasi di prova it→en 82,8, en→it 78,5 (buono;
  errori tipici: «quote» → «citazione», «imprevisto» → «unforeseen one»). Velocità sul computer di compilazione non indicativa
  (ruy senza AVX): va misurata sul telefono con l'app di prova `eurise-traduci-debug-N`. ruy è senza cpuinfo (niente dotprod).
- Da decidere con il proprietario: dove sta il motore (la Tastiera non ha Internet). Proposta: dentro Eurise Leggi (ha già
  Internet solo per i modelli, servizio con permesso di firma, OCR per tradurre foto e documenti), +2 MB; in alternativa APK a
  parte «Eurise Traduci». Poi: pannello Traduci nella Tastiera, centro privacy (Google Cloud Storage tra i servizi), più lingue.
- Scrittura a mano: nessun modello libero pronto per l'alfabeto latino. OnlineHTR (MIT) è solo codice; i pesi disponibili sono
  addestrati su IAM-OnDB (solo ricerca, non commerciale) e ML Kit è escluso. Serve addestrare un modello nostro su dati liberi
  (anche sintetici): lavoro lungo, che richiede GPU fuori da GitHub Actions. Proposta: rimandare, da decidere col proprietario.

## 11 novembre, notte: punto 6, Messaggi, Telefono e Mappe – anteprime da approvare (tela, pagina «Mappe, Messaggi e Telefono»)
- Tavole: MsgElenco (Persone / Codici e consegne / Avvisi, codice in alto da copiare che si cancella), MsgConversazione (data capita
  sul telefono → Crea l'evento, risposta pronta, Da fare; barra con Disponibilità, posizione, invio programmato), TelRecenti (da
  richiamare con la modalità in cui sono arrivate, disturbatori riconosciuti sul telefono, preferiti), TelChiamata (impegni e Da
  fare con la persona, nota della chiamata in Note con @persona), MapPercorso (percorso offline legato all'impegno, «parti entro»,
  manda l'arrivo), MapCerca (dove devi andare da Calendario, Viaggi e Rubrica; mappe sul telefono proposte dai viaggi).
- Basi proposte (da approvare): Messaggi = fork di Fossify Messages (GPL-3.0, SMS/MMS, senza Internet); Telefono = fork di Fossify
  Phone (GPL-3.0); Mappe = fork di CoMaps (Apache 2.0, comunitario, F-Droid; NON Organic Maps: dall'agosto 2025 i suoi dati delle
  mappe hanno una licenza non libera). Come per HeliBoard: interfaccia rifatta nello stile della suite, dialogo con l'APK principale
  solo con permesso di firma. Eurise è GPLv3: compatibile con tutte e tre.
- Prossimo, nell'ordine del proprietario: approvazione del punto 6; punto 5 Office (prototipo che compila il motore LibreOffice/
  Collabora su GitHub Actions e misura spazio, tempo e peso: lavoro lungo, va in un lavoro a parte); punto 3 Browser.
- Decisioni aperte: motore della traduzione (in Leggi o APK a parte), scrittura a mano (rimandare?), basi del punto 6.

## 11 novembre: punto 5, prototipo del motore di Office (ramo `brand`, lavoro «Prototipo del motore di Office»)
- Lavoro a parte `.github/workflows/office-engine.yml` (non tocca gli APK): parte a mano o quando cambiano i suoi file; un giro
  alla volta, mai annullato. Sorgenti: `LibreOffice/core` su GitHub, ramo `distro/collabora/co-25.04`, commit fissato
  (`CORE_COMMIT`), scaricato senza storia. NDK 27–29 (il ramo rifiuta i più vecchi), JDK 17, dipendenze con `apt build-dep libreoffice`.
- Configurazione `office/engine/autogen.input.in`: `CPAndroidAarch64` (quella dell'app Collabora Office), solo arm64, solo
  inglese e senza dizionari (vedi `office/engine/EURISE.md`). Risultato atteso: `android/jniLibs/arm64-v8a/liblo-native-code.so`.
- Tempo: GitHub dà al massimo 6 ore per lavoro. make ha il tempo che resta meno 30 minuti; poi si salvano ccache (6 GB al massimo)
  e archivi esterni nella cache di Actions e il giro dopo riparte da lì. Se il riepilogo dice «tempo scaduto», rilanciare.
- Misure (`.github/scripts/office_size.py`, nel riepilogo del lavoro e in `misure.json`): tempo per fase, spazio su disco
  (sorgenti, workdir, instdir, archivi, ccache, libero), libreria com'è e compressa, assets scelti come in
  `android/lib/build.gradle` di Collabora (tipi UNO, testi, configurazione, filtri, interfaccia, lingue, caratteri a parte),
  stima dell'APK con e senza caratteri. Artefatto `eurise-office-motore-N`: libreria, assets, misure, registro di make.
- Fuori dal prototipo: interfaccia web di Collabora (`browser` di online, per «Tutte le opzioni»), parte `online` per Android,
  italiano. Dopo la misura: decidere con il proprietario (se non ci sta: computer di compilazione o parti già compilate), poi
  anteprime telefono e tablet.

## 11 novembre: decisioni del proprietario (traduzione, scrittura a mano, punto 6)
- Traduzione: **il motore va dentro Eurise Leggi** (+2 MB circa). Leggi scarica i modelli e risponde alla Tastiera e alle altre
  app con il suo servizio a permesso di firma. Da fare: spostare `translate/` in Leggi, pannello Traduci nella Tastiera, voce nel
  centro privacy (Google Cloud Storage di Mozilla per i modelli), più lingue.
- Scrittura a mano: **rimandata** (nessun modello libero per l'alfabeto latino; addestrarlo chiede GPU).
- Punto 6, anteprime e basi **approvate** (Messaggi = Fossify Messages, Telefono = Fossify Phone, Mappe = CoMaps), con queste aggiunte:
  - Messaggi: azioni proposte dal contenuto, anche nelle email. Appuntamento scritto e confermato dall'altro → inserimento diretto
    nel Calendario. Numero di telefono → Aggiungi in rubrica, Chiama, SMS, WhatsApp, Telegram, chat nostra (quando ci sarà), email.
    Altra lingua → Traduci. Cosa da fare → Da fare. Appunto → Note. E così via secondo il contenuto.
  - Telefono: va bene così.
  - Mappe: arricchirla il più possibile per competere con Waze e Google Maps: velocità attuale, lettura dei segnali stradali
    (limiti), mappa molto chiara, integrazione con la suite, notizie sul traffico se si trovano fonti, meteo sul percorso.
  - **App nuova Meteo** nello stile della suite: previsioni, allerte, vento, temperature, pollini, alba e tramonto, brevi articoli
    di aggiornamento. Nella bolla degli appuntamenti (che diventerà «I tuoi impegni») una frase breve: «Oggi il tempo è buono e la
    strada scorrevole, dovresti arrivare in tempo», oppure «Allerta meteo arancione: presta attenzione e anticipa la partenza».
  - Da fare prima del codice: anteprime per Mappe arricchita, Meteo e la frase nella bolla; ricerca delle fonti libere (traffico,
    allerte, pollini) da mostrare nel centro privacy.

## 11–12 novembre, notte: Mappe e Meteo approvate, traduzione in Leggi, Telefono, Rubrica e Messaggi (ramo `brand`, APK 237)
**Anteprime approvate dal proprietario** (tela, pagina «Mappe, Messaggi e Telefono», seconda fila): MapGuida (velocità attuale,
cartello letto, meteo e traffico sul percorso, frase d'arrivo), MapEsplora (nomi delle vie, «Monza (MB)» con bandiera e «IT»,
orizzonte che segue meteo e ora, si spegne in Livelli), MapAttivita (benzinai col prezzo, negozi, punti di interesse,
Professionisti «presto con QuiAccanto»), MapLivelli (cosa resta sul telefono e cosa esce, posizione arrotondata), MeteoOggi,
MeteoAllerta (impegni toccati dall'allerta), BolImpegni (la frase su tempo e strada nella bolla «I tuoi impegni»).
Fonti scelte (da mettere nel centro privacy quando si scrive il codice):
- Carburanti: open data MIMIT (Osservaprezzi), CSV quotidiani «anagrafica impianti» e «prezzi alle 8», licenza IODL 2.0;
  file uguale per tutti, nessuna posizione inviata. Dal 10 febbraio 2026 è cambiato il separatore dei campi.
- Meteo: Open-Meteo (CC BY 4.0, attribuzione con link), in Italia il modello ICON-2I di ItaliaMeteo-ARPAE (2 km, 3 giorni);
  pollini dall'Air Quality API di Open-Meteo (CAMS, solo Europa, 4–5 giorni, attribuzione a CAMS).
- Allerte: MeteoAlarm (CAP) e i bollettini della Protezione Civile / Centri funzionali regionali (fanno fede questi).
- Attività e punti di interesse: OpenStreetMap (dentro le mappe di CoMaps), poi QuiAccanto. Pagine Gialle e Registro
  Imprese no: niente API libere (InfoCamere è a pagamento, Pagine Gialle non permette il riuso).
- Traffico in tempo reale: non c'è una fonte libera nazionale (TomTom/HERE a pagamento; open data solo locali, es. Bolzano,
  Torino 5T). Per ora: limiti e autovelox da OSM (CoMaps), «traffico» resta spento «in prova».
- Lettura dei cartelli con la fotocamera: i dataset grandi (Mapillary, DFG, GTSRB) sono non commerciali; ci sono dataset
  piccoli CC BY 4.0 (Roboflow). Serve addestrare un modello nostro: come per la scrittura a mano, va fuori da GitHub Actions.

**Traduzione dentro Eurise Leggi** (decisione del proprietario): motore in `read/src/main/cpp/translate/` (libreria
`eurise_translate` separata da `eurise_ocr`), `TranslateContract` in core/suite, `TranslateService` (permesso della suite),
schermata «Lingue della traduzione» in Leggi (14 lingue, ognuna con l'inglese; tra due lingue si passa dall'inglese), voce
nel centro privacy. Tolto il modulo `translate/`. Leggi ridotta: 4,9 MB; qualità invariata (chrF it→en 82,8, en→it 78,5).
**Tastiera**: pannello Traduci (ottavo comando): selezione o paragrafo prima del cursore → Sostituisci / Aggiungi sotto.

**Eurise Telefono** (`phone/`, artefatto `eurise-telefono-debug-N`, applicationId `eu.eurise.phone`): app per le chiamate
(ruolo Telefono; la propone al primo avvio). Recenti con «Da richiamare» (perse negli ultimi 3 giorni senza chiamate dopo),
preferiti (stella della rubrica), tastierino con ricerca anche per nome (T9), numeri bloccati di sistema, togli dai recenti.
Schermata della chiamata (TelChiamata): impegni con la persona dal Calendario («Prima di rispondere»), nota della chiamata
che a fine chiamata va in Note dell'app Eurise (`HubBridge`, stesso ricevitore della Tastiera), muto, tasti, vivavoce, attesa,
scambia e unisci con due chiamate, rifiuta con un messaggio, sensore di prossimità. Notifica a schermo intero per quelle in
arrivo. **Rubrica**: seconda icona nel cassetto (stessa app, `ContactsAlias`) che apre i contatti e riceve «Aggiungi in
rubrica» dalle altre app; scheda con Chiama, SMS, WhatsApp, Telegram, Email, impegni insieme, recapiti (pressione lunga
copia), editor (nome, numeri, email, azienda, indirizzo, nota), elimina, blocca. Rubrica = quella di sistema (si sincronizza
con l'account del telefono). Base: API Android come Fossify Phone (GPL-3.0); interfaccia nostra in Compose.

**Eurise Messaggi** (`messages/`, artefatto `eurise-messaggi-debug-N`, `eu.eurise.messages`): app per gli SMS (ruolo SMS).
Elenco Persone / Codici e consegne / Avvisi (`MessageInsights.category`), codice in alto da copiare che si cancella dopo
10 minuti (impostazione), proposta «evento giovedì 15:00» nell'elenco. Conversazione: «Capito sul telefono» sotto gli ultimi
messaggi — appuntamento → Crea l'evento (in evidenza quando l'altra parte conferma: «ok», «va bene», «perfetto»…) e Rispondi
«Va bene»; numero → Chiama, SMS, WhatsApp, Telegram, Aggiungi in rubrica; email, link, indirizzo → Mappe; cosa da fare →
Attività; appunto → Note; altra lingua → «Traduci dal …» con Leggi; messaggi sospetti segnalati (conto bloccato, pacco in
giacenza con link). MMS con foto (ricevuti e mandati, foto ridotte sotto 290 KB) con il codice AOSP in
`third_party/aosp-mms` (Apache 2.0, vedi EURISE.md), invio programmato (WorkManager), notifiche con Rispondi, Letto, Copia
il codice; risposta veloce durante le chiamate (`HeadlessSmsSendService`). Logica pura con test: `core/data/messages`.
Comune ai due APK: `core/contacts` (rubrica, `Reach`, `Avatar`). Icone nuove in EuriseIcons (tastierino, chiudi chiamata…).

**Da provare sul telefono**: rendere Telefono e Messaggi le app predefinite; chiamata in uscita e in arrivo (anche a schermo
spento), nota della chiamata in Note, rifiuta con messaggio; SMS in arrivo e in uscita, codice OTP (copia, cancellazione),
MMS con foto in arrivo e in uscita, «Crea l'evento» dopo una conferma, Traduci (serve Leggi con la lingua scaricata);
Rubrica dall'icona e «Aggiungi in rubrica» da Messaggi; pannello Traduci nella Tastiera.
**Non ancora**: Disponibilità e posizione dell'incontro nella barra di Messaggi (la Disponibilità c'è già nella barra della
Tastiera), MMS di gruppo in uscita non provati, doppia SIM (si usa la SIM predefinita per gli SMS), le stesse proposte nelle
email (non c'è ancora l'app Mail), ricerca nel testo di tutti i messaggi (ora: nomi e ultimo testo). Mappe e Meteo: anteprime
approvate, codice da fare (base CoMaps).

**Office (punto 5)**: giro 2 del lavoro «Prototipo del motore di Office» partito alle 23:37 UTC dell'11 novembre (commit
del core `e588bf8`, ramo co-25.04 di LibreOffice/core). Configurazione passata in 1 minuto; disco con 111 GB liberi. Se
il riepilogo dice «tempo scaduto», rilanciare il lavoro (riparte dalla ccache). Le misure vanno nel riepilogo del giro.
**Prossimo passo**: prova sul telefono di Telefono, Rubrica, Messaggi e Traduci (APK 237: eurise-telefono, eurise-messaggi,
eurise-tastiera, eurise-leggi, eurise-debug); misure di Office e decisione; poi Mappe (base CoMaps) e Meteo dalle anteprime
approvate, punto 3 Browser.

## 11 novembre, 01:38 UTC: misure del motore di Office (giro 2, finito; artefatto `eurise-office-motore-2`)
- **Si compila su GitHub Actions in un giro solo**: 2 h 05 in tutto (make 1 h 59, 13.360 file oggetto), con 4 processori.
  Con la ccache salvata (554 MB) i giri dopo saranno molto più corti. Disco: sorgenti 2,5 GB, compilazione 4,6 GB,
  instdir 1,1 GB, archivi esterni 0,6 GB; liberi alla fine 97 GB. Lo spazio non è un problema.
- **Peso**: `liblo-native-code.so` (già ridotta con strip) 182,7 MB, compressa 66,1 MB; altre librerie (NSS, libc++,
  sqlite) 15 MB (4 MB compresse). Assets: interfaccia 35 MB (4 MB compressi), filtri/galleria/tavolozze 11 MB (7 MB),
  caratteri 9,7 MB (4,6 MB), configurazione e tipi UNO 4 MB (0,6 MB).
- **Stima dell'APK**: 214 MB con le librerie non compresse (come si fa di solito: si caricano direttamente), **87 MB** con
  le librerie compresse (installazione più lenta e spazio doppio sul telefono dopo l'installazione); senza caratteri
  (a richiesta) 4,6 MB in meno. Collabora Office su F-Droid sta in quell'ordine (compresso). Manca ancora l'interfaccia web
  di Collabora (cartella browser di online, per «Tutte le opzioni»).
- **Da decidere con il proprietario**: (a) tenere il motore intero (87 MB da scaricare, circa 270 MB installato);
  (b) motore ridotto: togliere Base, Math, Draw, filtri rari e la parte web (stima: si può arrivare intorno ai 50–60 MB
  compressi, va misurato con un secondo giro); (c) motore scaricato a richiesta da Eurise Office dopo l'installazione
  (APK piccolo, il motore come i modelli AI). Poi le anteprime di Office per telefono e tablet.

## 11 novembre, 07:22 UTC: varianti del motore di Office (giro 3, 10 minuti grazie alla ccache)
Stesso motore ricollegato con componenti diversi (`.github/scripts/office_variants.py`):

| Variante | Libreria | Compressa | APK stimato (compresso) | APK stimato (non compresso) |
|---|---|---|---|---|
| Completo | 182,7 MB | 66,1 MB | ~87 MB | ~214 MB |
| Senza Base e formati rari | 177,8 MB | 64,5 MB | ~85 MB | ~209 MB |
| Testi e fogli (senza presentazioni e disegni) | 173,2 MB | 62,8 MB | ~84 MB | ~204 MB |
| Testi e fogli, senza Base e rari | 169,4 MB | 61,5 MB | ~82 MB | ~200 MB |
| Solo testi | 168,0 MB | 61,2 MB | ~82 MB | ~200 MB |

- **Togliere componenti non conviene**: al massimo 5 MB su 87 (6%). Il peso sta nel nucleo comune (interfaccia, grafica,
  filtri Office, dati delle lingue ICU, PDF), che serve a tutte le app. Draw e Impress sono lo stesso componente (sd).
- Con la ccache un giro intero dura 10 minuti: provare altre riduzioni costa poco. Restano da misurare, se servono:
  ottimizzazione per dimensione (-Os) e LTO, dati ICU ridotti alle lingue europee.
- Nota: nel pacchetto `eurise-office-motore-3` la libreria è quella «Solo testi» (svista corretta nel lavoro).

## 11 novembre, mattina: Scrivania, Meteo, prototipo di Mappe, anteprime del Browser (ramo `brand`, APK 245–246)
**Prova del proprietario (APK 237)**: Telefono, Rubrica, Messaggi e Traduci li controlla con l'uso quotidiano e li segnala
via via. Correzioni chieste e fatte (APK 245):
- Home: i preferiti si spostano tenendoli premuti e trascinandoli (`home/FavoritesGrid.kt`); fermi aprono il menu. Tolto
  «Sposta prima/dopo» un passo alla volta.
- Categorie: «Seleziona» nel menu dell'app, poi i tocchi scelgono più app e in alto «Sposta in…» le porta tutte nella
  categoria scelta (`SelectionBar` in `home/Overlays.kt`).
- Temi delle icone (Griglia e icone): Eurise, Sistema e i pacchetti di icone installati (`apps/IconThemes.kt`, formato
  `appfilter.xml` di ADW/Nova/Lawnchair; `<queries>` nel manifest della Scrivania). Le app non coperte tengono l'originale.
- Ricerca universale: velo un pizzico più chiaro (`searchScrim`), tolta la fila Nota/Da fare/Evento/Documenti/Web (è nella
  barra della Tastiera), contatti e app nella stessa pillola di vetro del campo di ricerca.

**Office**: il proprietario non ha scelto; si procede con **(c) motore scaricato a richiesta** (regola della leggerezza; le
varianti fanno risparmiare al massimo 5 MB). Da confermare. Un'altra sessione lavora sul lavoro di Office in parallelo.

**Meteo** (tavole approvate MeteoOggi, MeteoAllerta, BolImpegni; sezione dell'APK principale, `feature/weather`, voce
«Meteo» tra gli strumenti; peso invariato, 4,1 MB):
- `core/data/weather`: `MeteoParse` (Open-Meteo forecast con current/hourly/daily, Air Quality per i pollini CAMS, feed Atom
  di MeteoAlarm letto senza badare ai prefissi), `MeteoText` (nomi, aggiornamento scritto sul telefono, frase per gli
  impegni: calma/pioggia/allerta, del traffico non dice nulla), `Places`/`Provinces` («Monza (MB)», bandiera), `MeteoRepository`
  (file in `files/meteo`, previsioni e allerte 30 minuti, pollini 3 ore; posizione arrotondata a 2 decimali; luogo dal
  Geocoder del telefono). Test in `core/data/src/test/.../weather/MeteoTest.kt` (org.json vero solo nei test).
- Centro privacy: voci nuove **Pollini** (Open-Meteo, posizione arrotondata) e **Allerte** (MeteoAlarm, nessuna posizione:
  il feed del paese è uguale per tutti e la zona si confronta sul telefono).
- Allerta aperta: impegni del Calendario e cose da fare in quelle ore (forniti da `EuriseHub`), «Avvisami alle…» (sveglia
  con `AlarmClock`), Apri, consigli secondo il fenomeno.
- Scrivania: il meteo apre Eurise Meteo; sotto il primo impegno con orario la frase (`MeteoLineBox` in `Bubbles.kt`,
  `LocalMeteo`), caricata a ogni ritorno sulla Scrivania senza pollini.
- Da provare: nome del luogo (dipende dal Geocoder del telefono: su /e/OS può mancare, allora «La tua zona»), allerte vere
  (il confronto per parole tra regione/provincia e area MeteoAlarm va verificato con un'allerta in corso), frase nella bolla.
- Non ancora: modello ICON-2I scelto esplicitamente (ora «best match» di Open-Meteo), bollettini della Protezione Civile
  regionali, spegnere la frase dal menu della bolla, meteo sul percorso in Mappe.

**Mappe**: lavoro a parte «Prototipo di Eurise Mappe» (`.github/workflows/maps-engine.yml`, `maps/EURISE.md`): CoMaps da
Codeberg al commit `df67cc01` (11 novembre), `maps/eurise_patch.py` (nome «Eurise Mappe», pacchetto `eu.eurise.maps`,
chiave di debug della suite), `configure.sh`, `assembleFdroidDebug` arm64 con ccache. Artefatto `eurise-mappe-debug-N` con APK
e misure. Primo giro partito alle 08:40 UTC. Poi: stile della suite e le tavole approvate, un passo alla volta (vedi EURISE.md).

**Browser (punto 3)**: anteprime da approvare sulla tela, pagina nuova «Browser»: BrwNuovaScheda (siti fissati, «dalla suite
per oggi», tracciatori bloccati), BrwPagina (In Note, Da fare, Ascolta, Traduci, data trovata → Calendario; barra in basso
con scudo e indirizzo), BrwAccesso (passkey, password e codice 2FA da Eurise Password), BrwProtezione (bloccati su questo
sito, interruttore, cosa esce). **Da decidere**: motore GeckoView (Gecko di Firefox, estensioni e blocco tracciatori
completi, circa +50 MB per l'APK arm64) oppure WebView di sistema (APK piccolo, ma Chromium, aggiornato dal sistema, niente
estensioni; il blocco dei tracciatori lo facciamo noi con gli elenchi).

**Prossimo passo**: approvazione delle tavole del Browser e scelta del motore; esito del prototipo di Mappe (peso e prova
sul telefono); conferma di Office a richiesta; segnalazioni del proprietario dall'uso quotidiano.

## 11 novembre, tarda mattina: richieste del proprietario dopo l'uso (ramo `brand`, APK 250–252)
- **WhatsApp e WhatsApp Business distinti** (fatto): `Reach.whatsapp(business=)` non ripiega più sull'altro;
  `Reach.whatsappBusiness`. Messaggi, Telefono, bolla degli impegni offrono entrambi; nella Scrivania le righe di chat di
  WA Business nella scheda del contatto si chiamano «WhatsApp Business» (prima si fondevano con WhatsApp).
- **Icone** (fatto): app Eurise (Telefono, Rubrica, Messaggi, Voce, Galleria, Tastiera, Password) con disegno da 1,38 a
  1,75, centrato, stellina d'oro in alto a destra, sfumato leggero (`aapt:attr` gradient); Orologio +18%. Scrivania: simboli
  0,62 → 0,74 (suite 0,5 → 0,6) con sfumato leggero (`softTint` in `AppIcon.kt`). Le copie in `docs/brand/android` sono
  rimaste come prima.
- **Barra delle categorie**: fino a 9 (`MAX_CATEGORIES`).
- **Scanner, priorità altissima** (riferimento: lo scanner di kDrive). Fatto: difetto delle foto a raffica (il contatore
  ripartiva dopo ogni scatto), `AutoShot` (scatta una volta quando angoli e telefono sono fermi, si riarma solo quando la
  scena cambia; Rifai riarma), messa a fuoco sul foglio prima dello scatto, schermata «Pagina N: va bene?» con Rifai /
  Aggiungi un foglio / Fine, `SideRefiner` (lati rifiniti lungo la perpendicolare + retta ai minimi quadrati ortogonali,
  640 colonne in anteprima e 1200 sulla foto; test in `SideRefinerTest`). Da provare sul telefono e confrontare con kDrive.
  Se i bordi non bastano ancora: il passo dopo è un rilevatore appreso (rete piccola per i bordi del documento, come fanno
  gli scanner migliori), da addestrare fuori da Actions.
- **Mappe, prototipo** (giro 3): APK release arm64 di **57 MB** in 17 minuti (libreria 6 MB; simboli di tutte le densità
  11,7 MB, mappe del mondo e file 11,5, caratteri 10,1, testi dei paesi 6,7, codice e risorse 10,1). Riduzioni possibili:
  simboli della sola densità del telefono, caratteri non latini a richiesta, testi solo nelle lingue scelte.
  Artefatto `eurise-mappe-debug-3` (firmato con la chiave di debug della suite).
- **Mappe, segnalazioni degli utenti** (proposta da decidere): incidenti, lavori, polizia, pericoli, ostacoli come in Waze.
  Non c'è un servizio libero in tempo reale: serve un nostro servizio piccolo (segnalazioni anonime senza account, posizione
  solo della segnalazione, scadenza automatica: polizia 1 ora, incidente 2, pericolo 3; conferme «c'è ancora?»; si
  scaricano a riquadri di circa 10 km, così il server non sa dove sei di preciso). Le cose che durano (lavori lunghi,
  autovelox fissi, ostacoli) vanno invece in OpenStreetMap con l'editor già dentro CoMaps (accesso a OSM in due tocchi).
  Da decidere col proprietario: il servizio (costo e chi lo gestisce) e la voce nel centro privacy.
- **Browser**: prima fila **approvata**; seconda fila da approvare (BrwSchede, BrwSblocca con avviso e semaforo, BrwCondividi
  con link pulito e WA/WA Business distinti, BrwSincro: solo telefono / Murena-Nextcloud cifrato (3 tacche) / Firefox Sync
  (2 tacche, Mozilla conosce email e dispositivi, server USA), BrwMotore). Motore di ricerca proposto: **Brave Search**
  (indice proprio, risposte AI con le fonti; azienda USA, più debole su ricerche molto locali); alternative DuckDuckGo
  (Bing, Duck.ai anonimo con più modelli), Qwant ed Ecosia (europei, indice comune EUSP in crescita, in italiano ancora
  molto Bing). AI dalla barra: prima Eurise AI sul telefono, poi Duck.ai (2 tacche, la domanda esce). Motore del browser
  (GeckoView o WebView) ancora da scegliere.
- **AI** (tavole AiCattura, AiModelli, AiAttiva) **approvata**: APK separato «Eurise AI» senza permesso di rete
  (il modello lo scarica un'altra app della suite e lo passa con permesso di firma), comprensione del testo per la cattura
  rapida (modello da circa 2 GB, verificare la licenza: la tavola dice Ministral 3B Apache 2.0), voce in testo (Whisper
  base), traduzione (c'è già in Leggi), «chi può chiedere» per app, registro d'uso. Motore proposto: llama.cpp (MIT) dai
  sorgenti in `third_party/` come Tesseract per Leggi; prima un prototipo che misura peso e velocità.

- **Lettore QR**: mirino animato (angoli, linea che scorre mentre cerca; angoli azzurri che pulsano e «Codice visto · tieni
  fermo» quando ZXing trova i tre quadrati ma non legge ancora; verdi e più stretti per un attimo quando legge).
- **Bolla Documenti**: il pulsante Scanner apre lo scanner della suite (prima cercava un'app di scansione installata).
- **Mappe, guida**: cartello dell'indicazione colorato per tipo di strada con le tinte della suite (autostrada verde,
  statale blu…) e metri alla svolta in tempo reale: requisito scritto in `maps/EURISE.md`, da fare con lo stile di Mappe.

- **Richieste nuove da valutare (11 novembre)**:
  - «Ti hanno cercato»: rispondere a un singolo fumetto e mettere una reazione. Dalle notifiche Android (risposta diretta)
    WhatsApp e Telegram accettano solo testo: risposta citata e reazioni vere non si possono mandare da fuori. Fattibile:
    pressione lunga sul fumetto → «Rispondi a questa frase» (la frase citata in testa alla risposta) e reazioni rapide
    mandate come messaggio emoji; «Apri la chat» per la reazione vera. Prima la tavola.
  - Tasto «Allega» nelle risposte (chat ed email): contatto (vCard), documento, foto dalla Galleria, fotocamera. Dalle
    notifiche non si allega; si fa condividendo all'app con la persona già scelta dove l'app lo consente (WhatsApp sì, con
    il numero; Telegram fa scegliere la chat). Nella nostra Mail (quando ci sarà) e in Messaggi (MMS) è diretto. Prima la tavola.
  - App fotocamera nostra: proposta di non partire da zero ma da Aperture di LineageOS (CameraX, Apache 2.0, già usata e
    rifinita sui telefoni Lineage/e/OS), con telefoni di riferimento scelti dal proprietario (Fairphone 6, HIROH, Gigaset
    GS6 Pro, Volla Tablet, SHIFTphone 8: sensori da verificare modello per modello). Da decidere.
  - Mappe e Trivago/Booking/Tripadvisor: i loro dati non si possono prelevare (condizioni d'uso; API solo per partner con
    chiave e regole di visualizzazione). Fattibile subito: «Vedi su Booking / Tripadvisor» che apre la scheda del posto
    nell'app o nel sito (nome e città, nessun dato nostro). In seguito, se il proprietario registra l'app come partner,
    prezzi e voti dentro Mappe, con la voce nel centro privacy (la ricerca rivela la zona a quel servizio).

**Prossimo passo**: prova sul telefono dello scanner nuovo (APK 252) e della barra a 9; approvazione della seconda fila del
Browser, scelta del motore del browser e del motore di ricerca; decisione sulle segnalazioni in Mappe; poi Eurise AI
(prototipo llama.cpp), riduzione del peso di Mappe e stile della suite su Mappe.

## 11 novembre, mezzogiorno: decisioni del proprietario e tavole nuove (fine della chat del brand)
- **Office: confermato il motore scaricato a richiesta** (circa 66 MB con il Wi-Fi, una volta). Tavole nuove da approvare,
  pagina «Office» della tela: OffMotore (primo avvio, semaforo), OffTelefono (testo, barra di formato e Testo/Inserisci/
  Revisione/Tutte le opzioni, data trovata → Calendario), OffTablet (foglio di calcolo con elenco dei documenti, spese senza
  ricevuta → Da fare/Viaggio), OffComputer (schede dei documenti, struttura, «Collegato a», commenti con @persona → Da fare,
  revisioni Accetta/Rifiuta). Dopo l'approvazione: lavoro sull'app Eurise Office (APK piccolo) e sul download del motore.
- **Regola di spesa** (proprietario): si fa ora tutto ciò che non ha costi aggiuntivi; ciò che richiede servizi a
  pagamento o server nostri va nella road map, «quando e se la suite guadagnerà».
  - Mappe, segnalazioni: ora solo OpenStreetMap (nota anonima o modifica con l'account OSM dall'editor di CoMaps): lavori,
    strada chiusa, ostacolo fisso, autovelox fisso, limite sbagliato. Tavola MapSegnala da approvare. Polizia, incidenti e
    code in tempo reale (servizio nostro): road map.
  - Booking/Tripadvisor: ora solo i collegamenti «Vedi su…»; prezzi e voti come partner: road map.
- **Mappe e Android Auto**: CoMaps lo ha già in tutte le versioni (`app.organicmaps.car.CarAppService`, libreria aperta
  `androidx.car.app` 1.7.0, categoria NAVIGATION): Eurise Mappe lo eredita. Va mantenuto nello stile nuovo (le schermate
  dell'auto usano i modelli di Android Auto: colori e testi nostri, forma decisa da Google). Nota: Android Auto mostra le app
  installate fuori dal Play Store solo con «Fonti sconosciute» acceso nelle impostazioni sviluppatore di Android Auto
  (con App Lounge di /e/OS non serve). Da provare in auto.
- **Icone sulla tela**: tavola BrandIconeApp (pagina Brand) con prima/ora e versione a tema.
- **«Ti hanno cercato»**: tavole BolRispondi (pressione lunga sul fumetto: reazioni rapide inviate come emoji, «Rispondi a
  questa frase» con la citazione, Copia/Da fare/Note, Apri la chat) e BolAllega (Contatto, Documento, Galleria, Fotocamera,
  Posizione, Disponibilità; suggeriti dalla conversazione) da approvare (pagina Bolle).
- **Eurise AI: via libera al prototipo** (llama.cpp dai sorgenti, APK senza rete, misure di peso e velocità).

**Prossimo passo (nuova chat)**: approvazione delle tavole Office, MapSegnala, BolRispondi/BolAllega e della seconda fila
del Browser; prototipo di Eurise AI; poi codice di quanto approvato (bolla, Mappe con segnalazioni OSM, Office).

## 11 novembre, pomeriggio: prototipo di Eurise AI, Office a nastro (ramo `brand`, nuova chat)
- **Icone confermate** dal proprietario (tavola BrandIconeApp).
- **Eurise AI, prototipo** (`ai/`, lavoro «Eurise AI» in `build.yml`, artefatto `eurise-ai-debug-N`, `eu.eurise.ai`):
  llama.cpp `af6b524` (MIT) in `third_party/llama.cpp` (src, include, ggml solo CPU; vedi EURISE.md), CMake nostro
  (`ai/src/main/cpp`). Sul telefono ggml con le varianti Android della CPU (armv8.0 … armv9.2, dotprod e i8mm) scelte
  all'avvio, librerie estratte (`useLegacyPackaging`), `libc++_shared`. **Nessun permesso INTERNET** (la compilazione lo
  controlla con aapt2). Modulo compilato solo con `EURISE_AI=1`: l'APK principale non cambia.
  Motore comune `engine.hpp`: cattura rapida → JSON vincolato da grammatica GBNF (tipo evento/da_fare/promemoria/nota,
  titolo, data, ora, luogo, persone, note; i prossimi 14 giorni scritti per esteso nelle istruzioni, così un modello piccolo
  non sbaglia i conti), domanda libera, misura di velocità (256 token letti, 64 scritti).
  Modello: **Ministral 3 3B Instruct 2512, Apache 2.0** (licenza verificata), GGUF ufficiale di Mistral Q4_K_M, 2,1 GB.
  Nell'app di prova il modello si sceglie da un file già sul telefono (lo si scarica col browser da Hugging Face) e si copia
  nella memoria dell'app; la schermata mostra telefono, varianti della CPU, memoria, thread (2/4/6/8), «Misura completa»
  (velocità + dieci frasi di prova, `res/raw/frasi_prova.txt`, le stesse della CI) con «Copia i risultati».
  In CI: stesso motore per il computer (`eurise_ai_test`), `ai_quality.py` scarica il GGUF (cache) e misura frasi giuste,
  campi giusti e velocità (del computer, non indicativa).
  **Da provare sul telefono**: installare `eurise-ai-debug-N`, scegliere il GGUF, «Misura completa», mandare il testo copiato.
  Prossimi passi dopo le misure: passaggio del modello da un'altra app con permesso di firma (si può caricare anche da un
  descrittore aperto, `llama_model_load_from_file_ptr`, senza copia), servizio «chi può chiedere», Whisper dentro Eurise AI
  con una ggml sola (quella di llama.cpp), interfaccia delle tavole AiCattura/AiModelli/AiAttiva.
- **Office, richieste del proprietario**: su tablet e computer niente interfaccia scarna: **barra a nastro** con schede
  (File, Testo/Celle, Inserisci, …, Suite) e comandi divisi in gruppi con il nome, i più importanti grandi e subito visibili,
  ma con carattere nostro (gruppi come isole bianche sul Perla, scheda attiva con tratto azzurro e grassetto, gruppo
  **Suite** in borgogna con la stellina: Detta, Traduci, Da fare, Evento, Note / Viaggio, Grafico), «Cerca un comando»
  (Ctrl K). **Office collegato a Eurise File**: apre e salva dai file locali e dai cloud scelti (Murena, Nextcloud…,
  chiavetta), l'origine è sempre scritta («Salvato · Murena › Lavoro»), la colonna «In Eurise File» mostra la cartella e i
  file vicini. Tavole OffTablet e OffComputer rifatte sulla tela: **da approvare**. OffTelefono resta compatta.
- **Eurise AI, misure dei giri 2–4**: con le istruzioni tenute in memoria (si rilegge solo la frase) la cattura passa da
  27 a ~7 s per frase sul computer della CI; 8/10 frasi giuste al giro 3. Controlli fissi dopo il modello (`fix_capture`):
  ora tolta se nella frase non ci sono cifre («giovedì mattina»), data senza anno scritto entro i prossimi 12 mesi.
- **Office, altre richieste**: anche sul telefono la Suite (fila Detta, Traduci, Da fare, Evento, Note; scheda Suite nella
  barra in basso); **ricerca rapida** in tutte e tre le versioni (tasto o «Cerca un comando», Ctrl K): campo, Cerca /
  Chiedi all'AI, prima i risultati nella suite (documento, Eurise File, Calendario, Persona), poi le proposte web e AI,
  ognuna con il livello di privacy a tacche (3 resta qui, 2 esce solo la domanda, 1 con il tuo account): Nella suite,
  Brave Search, Qwant, Ecosia, DuckDuckGo; Eurise AI sul dispositivo, Duck.ai, Le Chat. Tavole OffTelefono, OffCerca
  (nuova), OffTablet e OffComputer con il riquadro aperto (interruttore «ricerca» nelle proprietà per nasconderlo).
  La stessa ricerca nella **Tastiera**: tavola TastCerca (pagina Integrazioni). Tutto da approvare.
- **Corretto, riquadro di ricerca della Tastiera** (segnalato: si apriva vuoto e la ricerca andava riscritta nel browser):
  `WebPopupActivity` non ritaglia più la WebView (sfondo con forma al posto di `clip`), pagina con fondo bianco, errori della
  pagina mostrati con «Apri nel browser» (la ricerca passa già scritta) e «Riprova». Da riprovare sul telefono.
- **Icone delle app senza simbolo** (CieID, Eko, Aruba PEC, MyEdison… e le web app): `LogoMask` ricava la sagoma del logo
  staccandola dal colore del bordo e la colora come le altre (test `LogoMaskTest`); per le web app il simbolo si cerca
  solo per nome (il pacchetto è quello del browser). Se il bordo non è uniforme resta l'icona originale.
- **Tema icone «Eurise a colori»** (Griglia e icone, accanto a Eurise e Sistema): stessi simboli su un tondo chiaro nella
  tinta dell'app portata alle tinte della suite, simbolo nella stessa tinta più profonda; di sera il tondo perde luce ma
  resta colorato. Il tema scuro resta quello di base. Da vedere sul telefono (manca la tavola: farla se va ritoccato).
- **Eurise AI, giro 4 (APK 259)**: **10/10 frasi giuste, 34/34 campi** con i controlli fissi; APK ridotto 6,0 MB senza
  Internet. Velocità vera da misurare sul telefono («Misura completa» nell'app, poi incollare il testo in chat).
- **Ultimo APK: 259** (tutti gli artefatti `*-debug-259`, compreso `eurise-ai-debug-259`). Gli artefatti non si scaricano
  dall'ambiente di Claude (memoria di GitHub su Azure bloccata): il proprietario li prende dalla pagina della compilazione.
- **Aggregatore email** (richiesta del proprietario): per /e/OS, Android e Linux, pensato per allargarsi ad altre
  piattaforme. Proposta: prima le tavole (elenco unico di più account, proposte dal contenuto come in Messaggi, collegamenti
  alla suite), poi il prototipo dopo Office; base da verificare: Thunderbird per Android (ex K-9 Mail, Apache 2.0, F-Droid)
  e la parte comune scritta in modo da girare anche su Linux.
- **Ancora da approvare sulla tela**: OffMotore, OffTelefono, OffCerca, OffTablet, OffComputer, TastCerca; MapSegnala; BolRispondi, BolAllega;
  seconda fila del Browser (motore del browser e motore di ricerca da scegliere).
- **Da provare sul telefono**: scanner nuovo, lettore QR, Eurise AI.
- **Poi, nell'ordine**: codice di quanto approvato (bolla «Ti hanno cercato», segnalazioni OpenStreetMap e stile di Mappe
  con Android Auto, riduzione del peso di Mappe, Eurise Office). Road map (regola di spesa): servizio nostro per
  segnalazioni in tempo reale, prezzi e voti come partner di Booking/Tripadvisor.

## 11 novembre, primo pomeriggio: editor da altre app, icone sulla tela, peso di Mappe, sistemi (ramo `brand`)
- **Tela, pagina «Icone»**: ora contiene tutte le tavole delle icone attuali, spostate da Brand e Scrivania (BrandIconeApp,
  BrandFamiglia, BrandAndroid, ScrIcone, componente BrandIcona) più la tavola nuova **IconeColori** (tema «Eurise a colori»
  com'è nel codice: le dodici tinte, giorno, sera, confronto con il tema Eurise). Le icone vecchie restano in fondo
  («Prima del brand»).
- **Galleria, corretto**: «Modifica» da un'altra app (ACTION_EDIT) e «Condividi › Modifica con Eurise» (ACTION_SEND con
  image/*) aprono il nostro editor (`EditActivity`, solo l'editor, in un compito a sé); l'originale resta, la copia va in
  Pictures/Eurise e torna a chi l'ha chiesta. `saveEdited` restituisce la copia. Da provare sul telefono.
- **Mappe, peso** (giro 5 del lavoro «Prototipo di Eurise Mappe»): `maps/eurise_slim.py` dopo `configure.sh` toglie simboli
  mdpi/hdpi/xxxhdpi (restano xhdpi, 6plus, xxhdpi; `eurise_patch.py` aggiorna la tabella di `VisualParams`), i caratteri delle
  scritture rare (il motore usa i Noto del sistema) e i nomi dei paesi in lingue non europee (si ripiega sull'inglese).
  Giro 6: **APK da 57 a 41 MB** (simboli 11,7 → 6,4; caratteri 10,1 → 1,6; nomi dei paesi 6,7 → 4,3). I file restano su
  disco ed escono dall'APK con `ignoreAssetsPattern` (cancellarli non funziona: Gradle rigenera i simboli). Da controllare
  sul telefono: simboli e scritte della mappa.
  I sorgenti di CoMaps si leggono anche dal mirror GitHub `comaps/comaps` (Codeberg non è raggiungibile dall'ambiente di Claude).
- **Sistemi (regola fissa nuova in CLAUDE.md)**: Browser e Office per /e/OS, Android e Linux con Ubuntu e Fedora come
  riferimento, struttura nucleo/interfaccia/guscio per arrivare ad altri sistemi. Proposta in `docs/PIATTAFORME.md`
  (**da approvare**): Browser su Gecko ovunque (GeckoView su Android; Firefox com'è su Linux con l'estensione Eurise
  comune e il native messaging), Office con l'interfaccia web di Collabora personalizzata Eurise (nastro, Suite, ricerca)
  uguale su tutti i sistemi, Flatpak su Flathub e prove automatiche in contenitori Ubuntu e Fedora.
- **Mappe, ancora da fare** (dopo la prova del prototipo sul telefono): stile della suite, cartello colorato per tipo di
  strada con i metri in tempo reale, «Vedi su Booking / Tripadvisor», segnalazioni OSM (tavola MapSegnala da approvare),
  Android Auto nello stile nuovo, caratteri rari scaricabili a richiesta se servono.

- **APK da scaricare direttamente**: pre-release `apk-prova` (https://github.com/eurise-suite/eurise/releases/tag/apk-prova),
  con tutti gli APK dell'ultimo «Compila» riuscito sul ramo brand **e l'ultimo di Eurise Mappe**. Si ripubblica quando
  cambia `.github/workflows/apk-prova.yml` (basta toccarne un commento: il lancio a mano non va, il file non è su `main`).
- **Ultimo APK: 263** (in `apk-prova`; Mappe giro 6).

**Prossimo passo**: approvazioni (tavole Office, seconda fila del Browser, MapSegnala, BolRispondi/BolAllega, TastCerca;
Gecko per il Browser e interfaccia web per Office); prove sul telefono (editor da altre app, Mappe alleggerita, scanner,
QR, Eurise AI); poi Office (interfaccia web Eurise) e Browser (estensione comune, app GeckoView), con Linux nello stesso lavoro.

## 11 novembre, pomeriggio: approvazioni, simboli delle segnalazioni, telefono e computer (ramo `brand`)
- **Approvato dal proprietario**: MapSegnala, con un simbolo nei colori della suite per ogni segnalazione (fatto sulla tela:
  Lavori ottone, Strada chiusa borgogna, Ostacolo fisso terracotta, Autovelox fisso blu notte, Limite sbagliato prugna,
  Altro errore grafite; le segnalazioni inviate restano sulla mappa con lo stesso simbolo finché OSM non le accoglie).
  **Gecko per il Browser** e **interfaccia web di Collabora per Office** su tutti i sistemi (docs/PIATTAFORME.md).
- **Richieste del proprietario per il Browser**: sincronizzazione semplice, segnalibri e password importabili dagli altri
  browser, estensioni nostre anche sul computer (compilazione delle password), predisposizione per le app Eurise del
  computer (email, note, calendario, appuntamenti, cose da fare, Oggi, dettatura), comunicazione rapida e continua tra
  telefono e computer: «il flusso di lavoro non deve interrompersi». Risposta: **Ponte Eurise** (PIATTAFORME.md) e tavole
  nuove sulla tela, pagina Browser: BrwSincro rifatta semplice, terza fila BrwImporta, Ponte, PcFirefox (Ubuntu) —
  **da approvare**.
- **Ancora da approvare**: tavole Office (OffMotore, OffTelefono, OffCerca, OffTablet, OffComputer), seconda e terza fila
  del Browser, TastCerca, BolRispondi, BolAllega.

**Prossimo passo**: codice delle segnalazioni OSM in Mappe (base CoMaps, editor OSM già dentro); dopo le approvazioni,
Office (interfaccia web Eurise) e il nucleo del Ponte; prove sul telefono dell'APK 263.

## 11 novembre, sera: tutto approvato, codice (ramo `brand`)
**Approvato dal proprietario**: tavole Office (OffMotore, OffTelefono, OffCerca, OffTablet, OffComputer), seconda e terza
fila del Browser (BrwSchede, BrwSblocca, BrwCondividi, BrwSincro rifatta, BrwMotore, BrwImporta, Ponte, PcFirefox),
TastCerca, BolRispondi, BolAllega. Indicazione: «macina codice».

- **Ti hanno cercato** (BolRispondi, BolAllega; `feature/launcher/notifications/ReplyExtras.kt`, `ReplyText.kt` con i test):
  pressione lunga su un fumetto → reazioni rapide (mandate come emoji), «Rispondi a questa frase» (in WhatsApp citazione
  vera con «> », altrove tra «»), Copia, In Da fare, In Note. Graffetta «Allega»: Contatto (si sceglie un numero, entra
  come testo), Documento, Galleria, Fotocamera (si aprono nell'app della conversazione; in WhatsApp nella chat giusta se
  la rubrica conosce il numero), Posizione (permesso della posizione precisa chiesto solo qui; link OpenStreetMap),
  Disponibilità (orari liberi da un'ora nei prossimi tre giorni lavorativi, dal Calendario), contatti nominati nella
  conversazione. FileProvider proprio (`ReplyFileProvider`). Compilato (APK 266). Da provare sul telefono.
- **Tastiera, ricerca rapida** (TastCerca; `keyboard/.../WebSearch.kt`, `SearchPanel`): i tasti Browser e AI aprono il
  pannello con la domanda dalla selezione o dall'ultima riga, Cerca / Chiedi all'AI, ogni posto con chi è, dove sta e le
  tacche (3 resta qui, 2 esce solo la domanda, 1 con il tuo account). Brave Search di base. «Nella suite» apre la ricerca
  universale della Scrivania già scritta (extra `eu.eurise.extra.SEARCH` di `LauncherActivity`). Compilato.
- **Mappe, «Segnala qui»** (MapSegnala; `maps/android/.../EuriseReportActivity.java`, copiata e agganciata da
  `eurise_patch.py`): pulsante «Segnala» nella scheda del luogo (oltre il quarto va in «Altro»), sei segnalazioni con il
  simbolo nei colori della suite, dettaglio facoltativo; con l'account OSM nota dall'editor di CoMaps, senza account nota
  anonima con l'API 0.6 di OSM. In compilazione (giro 7 del lavoro Mappe).
- **Eurise Browser** (`browser/`, APK separato `eu.eurise.browser`, solo arm64, lavoro a parte «Eurise Browser» con
  `EURISE_BROWSER=1`): GeckoView dal Maven di Mozilla. La 160 chiede compileSdk 37 e un plugin Android più nuovo della
  suite (8.7.3): per il prototipo `[130.0,142.0)`; **prima della versione ufficiale va aggiornato il plugin per tutta la
  suite e si torna all'ultima GeckoView** (sicurezza). Fatto: schede e schede private, barra in basso (scudo, indirizzo o
  ricerca, schede, menu), nuova scheda con siti fissati e tracciatori bloccati, protezione rigorosa e cookie isolati con
  sblocco per sito (BrwSblocca), In Note / Da fare nell'app Eurise (HubBridge), Ascolta (sintesi vocale del telefono),
  Condividi con link pulito (`Links.clean`), motore di ricerca con le tacche, segnalibri e importazione dal file HTML di
  Chrome, Firefox, Brave, Edge (`BookmarksHtml`), download nel gestore di sistema, apre link, ricerche e testi condivisi.
  L'**estensione Eurise** comune sta in `browser/extension` (stessa per Firefox sul computer): legge titolo, frase scelta
  e testo solo quando l'app lo chiede. Password: il sistema di compilazione automatica di Android con Eurise Password.
  Non ancora: sincronizzazione (passa dal Ponte), passkey, data trovata → Calendario, Traduci.
- **Office per Android** (`.github/workflows/office-app.yml`, `office/app/`): app Collabora Office (online
  `co-25.04`, `--enable-androidapp`) sul nostro motore, POCO e zstd per Android arm64, colori Eurise sull'interfaccia web
  (`eurise.css`: Perla e Notte, accento azzurro, scheda attiva con tratto e grassetto, gruppi a isole), pacchetto
  `eu.eurise.office`, chiave di prova. Primo giro in corso (prima caduto per la rete dei server; ora su Ubuntu 24.04).
  Poi: scheda Suite del nastro, «Cerca un comando», Eurise File, motore a richiesta, italiano; Linux con `--enable-qtapp`.
- **Ponte Eurise** (tavola Ponte; docs/PIATTAFORME.md):
  - `core/ponte` (Kotlin puro JVM, test provati anche nell'ambiente di Claude): identità EC P-256, ECDH + HKDF-SHA256,
    AES-256-GCM con il mittente autenticato, codice di conferma a sei cifre, abbinamento con prova del segreto del QR
    (`Opening`), messaggi (Continua qui, appunti, dettatura, chiamate, password, file), guardia contro i ripetuti, cornici
    TCP, nomi dei file per il passaggio dal cloud (non ancora usato).
  - `desktop/ponte` → **eurise-ponte per Linux** (artefatto `eurise-ponte-linux-N`; serve Java 17): `eurise-ponte collega`
    mostra il QR nel terminale; poi riceve sulla rete di casa e usa gli strumenti di Ubuntu e Fedora (wl-copy/xclip,
    wtype/xdotool, xdg-open, notify-send). Provato qui con `prova-telefono`: abbinamento e messaggi arrivano.
  - `feature/ponte` sul telefono: «Telefono e computer» tra gli strumenti della Scrivania; il lettore QR riconosce il
    codice («Collega questo computer») e mostra il codice di conferma; «Invia al computer» nel menu Condividi (link →
    si apre sul computer, testo → appunti); «Detta al computer». Interruttore per ogni tipo.
  - Non ancora: dal computer al telefono, «Ti hanno cercato» sul computer, password dal telefono, passaggio dal cloud
    fuori casa, interfaccia Compose e Flatpak per il computer, voce nel centro privacy.

- **Ultimo APK: 273**, in `apk-prova` con Eurise Browser (`browser-debug.apk`, 94 MB: GeckoView 141, librerie compresse)
  e **`eurise-ponte-linux.tar.gz`** (estrarre, poi `bin/eurise-ponte collega`; serve Java 17: `sudo apt install
  openjdk-17-jre` su Ubuntu, `sudo dnf install java-17-openjdk` su Fedora). Mappe in `apk-prova` è ancora il giro 6.
- **In corso o da rilanciare**: Mappe giro 7 (con «Segnala qui») e Office app: i server di GitHub non risolvevano i
  mirror di Ubuntu (apt fermo); ora i lavori lunghi girano su Ubuntu 24.04 e riprovano apt-get update. Se un giro
  fallisce ancora in «Installa gli strumenti», rilanciarlo.

**Prossimo passo**: esiti di Mappe giro 7 e Office app (correggere gli errori, poi `apk-prova`); Office: scheda Suite,
«Cerca un comando», motore a richiesta, italiano; Browser: estensione su Firefox per il computer con il Ponte e
aggiornamento del plugin Android della suite (per l'ultima GeckoView); Ponte: dal computer al telefono, «Ti hanno
cercato» e password dal telefono, cloud fuori casa, voce nel centro privacy.

## 11 novembre, sera tardi: Office Suite, scanner, tastiera, bolle (ramo `brand`, nuova chat)
- **Lavori lunghi**: `.github/scripts/apt-update.sh` (mirror di Azure → archive.ubuntu.com → DNS pubblico) in Mappe e
  Office app, passo d'installazione con un limite di 30 minuti. `office-engine.yml` non toccato apposta (stessa coda di
  Office app: farebbe partire ore di compilazione davanti all'app); se lo si rilancia, metterci lo stesso script.
  Il giro di Mappe 43043196722 è rimasto fermo su apt (non si è potuto annullarlo da qui): tiene la coda fino al suo
  limite di 5 ore, poi parte il giro 7 nuovo. **Il proprietario può annullarlo dalla pagina Actions.**
- **Office** (`office/app/EURISE.md`): scheda Suite del nastro, «Cerca un comando» (Ctrl K) con le tacche, pulsante
  Suite sul telefono (`web/Control.Eurise.js`, `eurise_web.py`), guscio Android `EuriseSuite.java` (Da fare, Note,
  Evento, Detta con Voce, Traduci con Leggi, Cerca), italiano del motore (`translations/source/it`, `--with-lang=en-US it`).
  Corretto: `eurise.css` in coda a `color-palette.css` avrebbe fatto cadere stylelint (`:root` doppio). Da fare: motore a
  richiesta (va separato da `libandroidapp.so`, che legge i file dall'APK), Eurise File, Linux.
- **Scanner, documento bluastro: corretto** (`DocumentFilter.kt`, test `DocumentFilterTest`): colore della carta stimato
  zona per zona e diviso via, grigi neutri, colori veri tenuti; bianco e nero dalla pagina pulita. Da provare sul telefono.
- **Tastiera**: metà dello spazio tra i tasti di base (`PREF_KEY_GAP_SCALE` 0,5; regolabile da 0,25) e altezza in verticale
  1,10 (era 1,12): tasti circa +9 % larghi e +6 % alti. Se il proprietario aveva già toccato «Spazio tra i tasti» o
  l'altezza nelle impostazioni, valgono le sue (va rimesso il valore predefinito). **Errori di battitura**: servono
  esempi dal proprietario (tasti vicini? spazio/lettere? lettere perse scrivendo veloce?) per lavorare su correzione del
  tocco e autocorrezione.
- **Scrivania**: «I tuoi appuntamenti» → **«I tuoi impegni»**; farmaci da prendere e compleanni/ricorrenze di oggi in
  fondo, dopo una linea leggera. **Ti hanno cercato**: icone dirette per ogni contatto (chiamata, SMS, email, chat con
  l'icona vera dell'app), recenti divisi in Telefono, Chat, Email (ognuna scorre) con in testa Telefono, WhatsApp,
  Telegram, Email (la nostra quando arriva, `eu.eurise.mail`).
- **Ponte, decisione del proprietario**: dal computer al telefono con un **collegamento fisso solo sul Wi-Fi di casa**
  con un computer abbinato e acceso (eccezione limitata alla regola «niente servizi sempre attivi»), **e sempre con la
  segnalazione di quel che si sta facendo**: la notifica fissa dice a quale computer si è collegati e l'ultima cosa
  passata («12:03 · appunti dal computer», «Password per sito.it: approva»). Piano: worker di WorkManager con
  `setForeground` (tipo `connectedDevice`, vincolo Wi-Fi) che tiene il socket finché il computer risponde, poi si
  rimette in coda; sul computer coda dei messaggi per i telefoni non collegati; socket locale (`$XDG_RUNTIME_DIR`) per
  il native messaging di Firefox e per Office; tipi nuovi Note e Task. Non ancora scritto.
- **Richieste nuove del proprietario (11 sera), servono le tavole prima del codice**:
  - **Editor dello scanner** dopo le foto: pagine una a una o tutte insieme; Foto, Scala di grigi, Bianco e nero,
    versione migliorata con l'AI («documento perfetto da vedere e stampare»), filtri, ritaglio; selezione e ritaglio
    della pagina ancora da rendere precisi. Obiettivo dichiarato: un livello sopra i migliori.
  - **App PDF in Eurise Office**: aprire il PDF e lavorarci con strumenti avanzati prima di condividerlo.
  - **Salva in… / Apri da…** con Eurise File (`feature/drive`, esiste già: navigatore unico telefono, Murena,
    Nextcloud, kDrive, WebDAV): riquadro comune per Scanner, Office, Galleria, download del Browser; si sceglie la
    cartella locale o cloud e si salva. Il proprietario lo considera ormai centrale.
- **Ultimo APK: 285** (in `apk-prova`, con il Ponte dal computer al telefono; prima 281). **Mappe**: l'APK in `apk-prova` è il giro 6 (solo alleggerito): niente ancora di nostro. Stile della suite, cartello
  della strada, «Vedi su…», segnalazioni (giro 7) da completare.

**Prossimo passo**: esito della compilazione di questo giro; tavole Editor scanner, PDF di Office e «Salva in…»;
codice del Ponte dal computer al telefono come deciso; esiti di Office app e Mappe giro 7.

## 11 novembre, notte: tavole nuove, Actions (ramo `brand`, nuova chat)
- **Actions**: annullato il giro di Mappe 43043196722 fermo su apt; il giro 7 (43052890129) è partito dalla coda. Office
  app: il giro 43050501063 (commit «Lavori lunghi», senza la Suite) è lasciato finire perché salva la ccache; dopo parte
  43052890217 con scheda Suite, «Cerca un comando» e italiano, e riparte dalla ccache.
- **Tavole nuove da approvare** (tela «Icone della suite»):
  - pagina **Drive e Scanner**, seconda fila: **ScanPagine** (Una a una / Tutte insieme; aspetto Foto, **Perfetta**, Grigi,
    B/N, Colore per tutte; «Già sistemato»: raddrizzata, dito e ombra tolti, pagina mossa → Rifai), **ScanPagina** (prima e
    dopo con la maniglia, intensità «Carta più bianca», timbro blu tenuto), **ScanRitaglio** (lente ×4 sull'angolo, maniglie
    sui lati, aggancio ai bordi della carta, forme A4/Scontrino/Tessera, libro aperto diviso in due, «Uguale a tutte»),
    **FileSalvaIn** (riquadro comune: nome, formato, proposte con il perché, Telefono/Murena/kDrive/Nextcloud, percorso,
    Nuova cartella, copia sul telefono, tacche di privacy, «Salva in Casa»), **FileApriDa** (chiesto da Office: recenti
    ovunque siano con l'origine, filtri per tipo, ricerca nel testo, Sfoglia, selettore di Android come ultima strada).
  - pagina **Office**, terza fila: **OffPdf** (Annota: evidenzia, nota, penna, testo, firma, moduli; campi da I miei
    dati), **OffPdfPagine** (ruota, estrai, dividi, duplica, elimina; inserisci da Scanner, PDF, foto, vuota),
    **OffPdfCondividi** (riduci peso Schermo/Stampa/Sotto 1 MB per la PEC, togli i dati nascosti, oscura CF e IBAN trovati
    davvero, blocca campi e firme, password in Eurise Password; si condivide una copia).
  - Scelte da confermare: «Perfetta» come nome dell'aspetto migliorato (calcolato sul telefono); PDF nell'app Office
    (non nel lettore PDF dell'APK principale, che resta per leggere).
- **Ponte, dal computer al telefono: scritto** (come deciso: Wi-Fi di casa, notifica che dice sempre cosa passa).
  - `core/ponte`: tipi nuovi `Note`, `Task`, `Ping` (i telefoni vecchi li scartano); **`Outbox`**, la coda su file per i
    telefoni non collegati, con scadenza per tipo (appunti 15 min, link 1 giorno, note e attività 7 giorni), l'ora della
    consegna e l'id di sempre (un doppione si scarta). Test `outboxKeepsOrderExpiresAndRestamps`, `newKindsTravel…`.
  - `desktop/ponte`: il collegamento del telefono resta aperto (segno di vita ogni 4 min, chiuso dopo 15 min di silenzio);
    **`eurise-ponte manda appunti [testo] | link <url> [titolo] | nota <testo> | attivita <testo>`** (senza testo:
    appunti del computer con wl-paste/xclip, o lo standard input). Passa dal **socket locale**
    `$XDG_RUNTIME_DIR/eurise-ponte.sock` (permessi 600, righe JSON: lo useranno Firefox e Office); se il Ponte non è
    acceso va in coda e parte alla prossima accensione. `prova-telefono` ora mostra per 3 s ciò che arriva.
    Idea per GNOME: una scorciatoia (Impostazioni › Tastiera) con `eurise-ponte manda appunti`.
  - Telefono (`feature/ponte/PonteLink.kt`): interruttore **«Dal computer al telefono»**, spento di base, con la
    spiegazione prima di accendere; chiede le notifiche e di togliere Eurise dall'ottimizzazione della batteria (senza,
    Android 12+ non lascia partire il primo piano dal fondo: allora la stessa notifica si mette a mano, mai collegati
    senza vederlo). Worker WorkManager con vincolo Wi-Fi (rete senza consumo) e computer su indirizzo privato; prova il
    computer e solo collegato mette la notifica fissa «Collegato a … · 12:03 · appunti dal computer»; tre tentativi, poi
    di nuovo fra 15 min. Appunti (sensibili se il computer lo dice), link come notifica «Continua qui», note e attività
    al ricevitore della Tastiera (`KeyboardBridgeReceiver`). Rispetta gli interruttori Appunti e Schede.
  - Non provato: qui Maven Central non è raggiungibile, compila e prova Actions. Ancora da fare: voce nel centro privacy
    (oggi elenca solo servizi esterni), password dal telefono, «Ti hanno cercato» sul computer, cloud fuori casa.
- **Ultimo APK: 285** in `apk-prova` (APK principale con il Ponte nuovo, `eurise-ponte-linux.tar.gz` con `manda`) e
  **Mappe giro 7** (lavoro 43052890129, artefatto eurise-mappe-debug-11: stile della suite, «Segnala qui»), da provare.

**Prossimo passo**: approvazione delle tavole nuove (ScanPagine, ScanPagina, ScanRitaglio, FileSalvaIn, FileApriDa,
OffPdf, OffPdfPagine, OffPdfCondividi); prova del Ponte dal computer al telefono sul telefono vero; esempi di errori di
battitura dal proprietario per la tastiera; prova di Mappe giro 7 sul telefono; esito di Office app (giro con la Suite in coda dietro quello che salva la ccache).

## 11 novembre, sera: tavole approvate, tastiera (ramo `brand`)
- **Approvate dal proprietario** tutte le tavole dello scanner (ScanPagine, ScanPagina, ScanRitaglio), FileSalvaIn,
  FileApriDa e l'app PDF di Office (OffPdf, OffPdfPagine, OffPdfCondividi), con «Perfetta» e il PDF da modificare in Office
  (il lettore dell'APK principale resta per leggere). Codice da scrivere.
- **Tastiera, errori del proprietario**: «b e n molto spesso al posto della barra spaziatrice, e invece di una lettera esce
  quella accanto». Fatto:
  - `config_key_hysteresis_distance` 8 → **16 dp**: con la selezione trascinando il dito (attiva sui telefoni) un pollice
    che rotola alzandosi cambiava il tasto in quello accanto.
  - **`TouchFix`** (`keyboard/.../TouchFix.kt`, agganci in `KeyDetector.detectHitKey` e `LatinIME.onEvent`): la parte bassa
    (di base il 20 %) dei tasti sopra la barra spaziatrice conta come spazio; la quota si regola da sola (lettera della
    fascia → cancella → spazio: +2,5 %; spazio della zona → cancella → lettera: −2,5 %; tra 8 % e 38 %), salvata solo
    sulla tastiera.
  - La proposta degli appunti esce dalla barra di Eurise (schiacciava Calcola e gli altri): resta quella di HeliBoard
    nella fila dei suggerimenti.
- **Tavole nuove da approvare** (pagina Integrazioni): **TastRighe** (sopra la barra di Eurise con sette comandi sempre
  interi — Disponibilità diventa «Libero», Browser e AI si uniscono in «Cerca» con la scelta classica/AI nel pannello —
  e «Altro» per gli strumenti di HeliBoard: appunti, emoji, una mano, impostazioni; sotto, sopra i tasti, una proposta
  «Incolla · …» sola e le parole), **TastPassword** (nei campi password la stessa fila mostra «Compila · account» di
  Eurise Password e «Altro account»; niente parole, niente appunti, la tastiera non impara). Dopo l'approvazione: togliere
  la barra degli strumenti di HeliBoard dalla fila dei suggerimenti (sovrapposizioni segnalate dal proprietario).
- **Ultimo APK: 290** in `apk-prova` (288 + spazio tra i tasti 0,7) (tastiera con TouchFix, Ponte dal computer al telefono, Mappe giro 7). Office non
  c'è ancora: il giro con la Suite è in coda dietro quello che salva la ccache.
- **Richiesta del proprietario (11 novembre)**: a fine lavoro gli APK nuovi si allegano **nella chat**, tutti aggiornati
  (scaricati dalla pre-release con `gh api …/releases/assets/<id>`, poi inviati come file), oltre a stare in `apk-prova`.

**Prossimo passo**: approvazione di TastRighe e TastPassword, poi il loro codice; codice dell'editor dello scanner, di
Salva in… / Apri da… e dell'app PDF di Office (tavole approvate); prova sul telefono di tastiera, Ponte e Mappe giro 7.
- **Tastiera, prova del proprietario sul 281** (dopo aver rimesso i valori predefiniti): tasti grandi, «forse un po'
  troppo», e sembrano uniti. Spazio tra i tasti di base da 0,5 a **0,7** (`PREF_KEY_GAP_SCALE`); altezza invariata (1,10).
- **Office in `apk-prova`**: `apk-prova.yml` ora prende anche l'ultimo giro riuscito di `office-app.yml` e lo pubblica
  come `eurise-office-debug.apk`. Giro 5 (43052890217, con la scheda Suite, «Cerca un comando», italiano): **237 MB**,
  perché il motore è ancora dentro l'APK. Il motore scaricato a richiesta (circa 66 MB, deciso) resta da fare. Da provare
  sul telefono.
- **Approvate dal proprietario: TastRighe e TastPassword.** Fatto nella tastiera: comandi Calcola, Codici, File, Persona,
  **Libero**, Traduci, **Cerca** (Web/AI nel pannello; pressione lunga = motore e browser) e **Altro** (`ToolsPanel`: gli
  strumenti di HeliBoard in griglia, tocco e pressione lunga come prima); con la barra di Eurise accesa la fila dei
  suggerimenti non mostra più il tasto della barra degli strumenti né i tasti fissati (`SuggestionStripView`,
  `euriseOwnsTools`); la proposta degli appunti è «Incolla · …» su una riga, al massimo il 62 % della larghezza; nei
  campi password niente appunti (la fila è di Eurise Password, che arriva con la compilazione automatica in linea).
- **Eurise File comune (`core/files`)** e **editor dello scanner** scritti (vedi il commit «Eurise File comune…»): da
  provare sul telefono. `FilesActivity` (`eu.eurise.action.SAVE_IN` / `OPEN_FROM`, permesso della suite) è pronta per
  Office, Galleria e Browser: va ancora chiamata da loro.
- **Office, app PDF** (tavole approvate): schede Annota e Pagine con un PDF, «Prima di condividere» con copia fatta dal
  guscio e passata a Condividi o a «Salva in…» (dettagli in `office/app/EURISE.md`). Il giro di Office è lungo: l'APK
  arriva in `apk-prova` (`eurise-office-debug.apk`) quando finisce.
- **«Salva in…» nelle altre app** (`core/suite/FilesContract`, attività `FilesActivity` dell'app Eurise):
  **Galleria** (terza voce del foglio Condividi per una foto o un video: copia dell'originale, permesso della suite e
  `HUB_PACKAGE` nella build), **Browser** (download finito: avviso in basso «Scaricato … · Salva in…» per 12 s;
  `SaveProvider` per la copia), **Office** (copia PDF di «Prima di condividere»). Manca: «Apri da…» in Office.
- **File e Scanner con un'icona propria tra le app di Android** (segnalato: «mi manca proprio l'app File»; finora erano
  solo nel cassetto della Scrivania): activity-alias `.FileApp` e `.ScannerApp` → `SectionShortcutActivity`, che apre
  l'app Eurise sulla sezione; icone adattive `ic_file`/`ic_scanner` sul fondo della suite con la stellina d'oro.
- **Eurise AI, prima misura del proprietario** (Fairphone 6, SM7635, 4 thread, Q4_K_M): lettura 41,9 token/s, scrittura
  7,4 token/s; **10 frasi su 10 con tipo e date giusti** (sbavature: «idraulico» tra le persone, «mattina» persa); **14,2 s
  a frase**, quasi tutti di scrittura (circa 80 token di JSON). Fatto: la risposta è una **riga compatta**
  `tipo|titolo|data|ora|luogo|persone|note` (vuoti senza «null», circa un terzo dei token), ricomposta in JSON uguale a
  prima (`capture_json`, provata qui); la **grammatica controlla prima solo il token scelto** e filtra tutto il
  vocabolario solo se lo rifiuta; la parte del giorno senza ora va nelle note. Da rimisurare (CI e telefono).

## 11 novembre, notte: prova del proprietario sul giro 290
- APK verificati: erano davvero quelli del giro 290 (versione 390, testi nuovi dentro).
- **Duck.ai bianco nel riquadro** (ricerca AI dalla tastiera): la WebView si presentava con «; wv» e alcuni servizi danno
  una pagina vuota; ora `WebPopupActivity` si presenta come il Chrome del telefono. Da riprovare.
- **Tastiera**: con lo spazio al 70 % «di nuovo piccoli» → **55 %**.
- **Icone più grandi e più spesse** (richiesta): icone adattive di tutti gli APK con disegno da 1,75 a **1,95** e tratto
  da 1,8 a **2,1** (Eurise AI 1,95), stellina spostata di (1, −3) verso l'angolo, ancora nel cerchio sicuro; nella
  Scrivania simboli al 68 % (prima 60 %), 80 % per le icone monocromatiche, 64 % per le sezioni, tratto 2,3 (prima 1,9).
- **Mappe**: il proprietario la vede «ancora quella originale», ed è così: finora solo nome, firma, alleggerimento e
  «Segnala qui». **Da fare** (tavole approvate): stile della suite, cartello colorato per tipo di strada con i metri in
  tempo reale, velocità e limite, «Vedi su…», meteo sul percorso, «dove devi andare» dalla suite.
- **Da capire con il proprietario**: Eurise Voce «non parte» (APK 390 corretto: serve sapere cosa succede, se si chiude
  o non si apre); bolle «non vedo gli aggiornamenti» (le righe nuove compaiono solo con farmaci o ricorrenze di oggi; le
  icone dirette di «Ti hanno cercato» solo con l'accesso alle notifiche).
- **«Ti hanno cercato», icone dirette nelle righe** (il proprietario le cercava lì: nel giro 281 erano solo nel foglio
  delle persone): accanto a ogni riga fino a tre icone (prima la chat da cui ha scritto, poi chiamata, SMS, email), solo
  per chi è in Rubrica (`ContactsRepository.actionsForName`, `BubbleActions.contactActions/startAction`, `DirectIcon`).
- **Eurise Voce «pacchetto non valido»** all'installazione da Telegram: l'APK 390 è integro (zip, firma v2 come gli altri,
  librerie allineate a 16 KB, manifest normale). Ipotesi: un'Eurise Voce già installata in modo diverso; consigliato
  disinstallarla e riprovare, o scaricarla dalla pagina della pre-release.

## 11 novembre, notte fonda: giro 305 consegnato, tavole nuove
- **APK 305** (pre-release `apk-prova`, Compila APK run 43110243048): bolla «Ti hanno cercato» con la fila delle app
  (WhatsApp, WhatsApp Business, Telegram, Telefono, Email, SMS predefinito, Eurise Messaggi quando c'è; solo le
  installate) sopra le righe con le icone dirette. Consegnati tutti in chat. Office nel 305 è ancora la build vecchia.
- **Office «Apri da…»** (commit fa563c6, `office/app/eurise_patch.py`): il pulsante Apri della schermata iniziale apre
  Eurise File (`OPEN_FROM`), altrimenti il selettore di sistema; Uri con lettura e scrittura, `takePersistableUriPermission`
  protetto. In attesa della build Office (run 43110242966, coda lunga). FilesActivity ora concede anche la scrittura.
- **File (file manager)**: non è un APK a parte, è dentro `Eurise.apk` con la sua icona «File» nel cassetto (anche Scanner).
- **Tavole nuove da approvare** (tela "Icone della suite"):
  - pagina **Chat ed Email**: ChatElenco, ChatConversazione, ChatAllega, ChatGruppo, ChatChiamata, ChatAccesso (Matrix,
    funzioni di WhatsApp/Telegram, nessun ponte che legga i messaggi), MailPosta, MailLettura, MailScrivi, MailCaselle.
  - pagina **Browser**, fila «Browser completo»: BrwMenu, BrwImpostazioni, BrwImportaPwd, BrwStrumenti, BrwSessioni.
    Il proprietario: browser troppo scarno (manca il menu Impostazioni e l'importazione delle password), usa Vivaldi,
    vuole di meglio. Dopo l'approvazione: codice in `browser/` (oggi ~1.150 righe: Gecko, schede, segnalibri, import HTML).
- Lezione: non spingere durante una compilazione: ogni push annulla quella in corso (concurrency).
- Prossimi passi: approvazione tavole → codice Browser completo, poi Chat (Matrix SDK leggero) ed Email; Mappe stile suite
  (tavola prima); misura AI dopo il formato corto; Voce: verificare l'installazione sul telefono.

## 12 novembre, notte: giro 310, Browser completo, Email, Mappe in stile suite, Office «Apri da…»
- **APK 310** (Compila APK run 43121538975, pubblicato in `apk-prova` dal run 43123268322) con: Browser completo, **Email
  nuova** (`eurise-email-debug`), Office con «Apri da…» (run 43118307755), Mappe giro 8 (run 43118578759).
- **Office**: un giro fantasma del gruppo `office-engine` (43095129592, «in coda» senza lavori, non annullabile da qui)
  bloccava l'app: `office-app.yml` ora ha il suo gruppo `office-app`. Da annullare a mano quando capita: gli altri fantasmi
  in coda sono «Compila APK» 43097501511, 43095454189, 43095129657 (non bloccano nulla).
- **Browser completo** (tavole BrwMenu, BrwImpostazioni, BrwImportaPwd approvate il 12 novembre): menu a griglia di 15 voci
  (Preferito, In Note, Da fare, Lettura, Traduci sul telefono con Firefox Translations, Trova, Cattura, Zoom del testo,
  Sito PC, Pagina scura, Download, Segnalibri, Password, Stampa PDF, In home); tieni premuto → voce nella barra; scorri
  sull'indirizzo → scheda accanto. Impostazioni in 11 sezioni con ricerca (Ricerca e AI con «? domanda» a Duck.ai o Le Chat,
  Privacy Forte/Standard, solo HTTPS, DNS cifrato Quad9/DNS4EU/Mullvad con spiegazione, Password, Schede riaperte all'avvio
  e chiuse dopo N giorni, Aspetto, Gesti, Siti con i permessi, Download, Importa ed esporta, Telefono e computer «in
  arrivo», Cancella dati). Importa: riconosce Vivaldi e gli altri browser installati, legge CSV e HTML, conta password e
  doppioni, passa le password a Eurise Password (ACTION_SEND) e cancella i file esportati. Cronologia sul telefono
  (`History.kt`, 90 giorni, non dalle private). API di GeckoView 141 verificate sui sorgenti (specchio GitHub
  mozilla-firefox/firefox, tag FIREFOX_141_0_RELEASE). Non fatti: BrwStrumenti, BrwSessioni (tavole approvate, codice dopo).
- **Email** (`mail/`, pacchetto `eu.eurise.mail`; tavole MailPosta, MailLettura, MailScrivi, MailCaselle): caselle con
  indirizzo e password, server trovati da soli (`Providers.kt`: Murena, Posteo, mailbox.org, Disroot, Infomaniak, GMX,
  WEB.DE, Libero, Virgilio, Aruba, Tiscali; poi autoconfig di Thunderbird, poi tentativi sul dominio); password cifrata
  nel Keystore; posta unificata con Persone/Avvisi/Newsletter; lettura in WebView senza JavaScript e senza rete finché non
  tocchi «Mostra»; allegati; Archivia/Elimina/Rispondi; Scrivi con copia negli Inviati; `mailto:`; controllo ogni 15 min
  (WorkManager) con notifica solo per le persone. Libreria nuova: Jakarta Mail per Android 1.6.7.
  **Da decidere col proprietario**: Gmail/Outlook/iCloud servono la registrazione OAuth di Eurise presso Google/Microsoft
  (passo una tantum del proprietario); per ora la schermata lo dice e non li offre. Non fatti: «Da fare» e scadenze trovate
  (bolletta), In breve, cartelle oltre la posta in arrivo, allegati in Scrivi, ricerca sul server.
- **Mappe giro 8**: `maps/eurise_style.py` (chiamato da `eurise_patch.py`) mette i colori Perla e Notte in 100 colori di
  CoMaps (Material 3 e schermate a View), provato sui sorgenti del commit fissato (specchio github.com/comaps/comaps);
  icona di Eurise Mappe al posto di quella di CoMaps. Resta da fare (tavole approvate): cartello colorato per tipo di strada,
  metri in tempo reale, velocità e limite, «Vedi su…», meteo sul percorso, «dove devi andare» dalla suite.
- **Drive/File**: invariato (nell'APK principale).
- Lezioni: in Kotlin una `fun setX()` accanto a `var x … private set` si scontra nella firma JVM (usare `@JvmName`);
  da qui non si raggiungono maven.mozilla.org, Maven Central né codeberg: i sorgenti si leggono dagli specchi su GitHub.
- **Prossimi passi**: prova sul telefono di Browser (import da Vivaldi, Traduci, DNS), Email (collegare una casella
  Murena/Libero) e Mappe; poi BrwStrumenti e BrwSessioni, Chat (Matrix), OAuth per Email, guida di Mappe.

## 12 novembre, notte (seconda parte): servizi chiusi, Email integrata, Chat cifrata, Drive come sulla tela
- **Regola nuova** (CLAUDE.md, «Servizi chiusi»): Google, Apple, Microsoft si offrono, decide l'utente; per ultimi, una
  tacca, avviso con limiti e alternative. Applicata a Email (Gmail, iCloud, Yahoo con password per le app e avviso;
  Outlook aspetta l'OAuth) e Browser (Google, Bing; ChatGPT, Copilot, Gemini).
- **OAuth (passo del proprietario)**: registrare Eurise presso Google Cloud (verifica per la posta), Microsoft Azure,
  Apple Developer; poi il client ID nel codice e l'accesso diventa «due tocchi».
- **Email con la suite**: proposte da MessageInsights (Calendario via `Reach.event`, Da fare e Note via `HubBridge`,
  Rubrica, chiama, Mappe, avviso truffa); allegati Apri / Salva in Drive (`FilesContract.saveIn`); Scrivi con allegati da
  Drive («Apri da…») o dal selettore; ACTION_SEND/SEND_MULTIPLE con file da ogni app.
- **Chat** (`chat/`, `eu.eurise.chat`): Matrix su HTTP nostro (ChatClient), accesso SSO dal browser (eurisechat://login)
  o password; elenco, inviti, conversazione, gruppi, notifiche ogni 15 min. **Cifratura end-to-end** (`ChatCrypto`):
  crypto-android 26.05.12 (matrix-sdk-crypto, come Element per Android; riferimento: OlmMachine.kt e
  OutgoingRequestsProcessor.kt di element-hq/element-android) + JNA 5.14 @aar, APK solo arm64. Chat nuove cifrate;
  decifratura con riprova quando arriva la chiave; il lavoro in background passa le chiavi al modulo (se l'app è aperta,
  `ChatModel.active`, lascia fare a lei). **Da fare**: chiave di recupero e backup delle chiavi (nel backup cifrato
  della suite), verifica dei dispositivi con emoji, UnifiedPush, server Eurise, prova con Element su un'altra chat.
- **Drive** (icona «Drive», ex «File»): testata e dock trasparenti corretti (la testata era dentro il suo `hazeSource`:
  ora ogni scheda ha il suo fondo e testata/dock stanno sopra). Come sulla tela: Scansiona/Carica/Cartella, colori per
  tipo (`DriveLook.kt`, anche Notte), cartelle a due toni per posto, barre dello spazio, filtri per tipo con i conteggi.
  Intelligenti: «Riordina Download» (documenti → Documenti, file vecchi e quanto pesano). Fatto anche «Per i tuoi impegni»
  (file per gli appuntamenti delle prossime 36 ore, dal Calendario). **Ultimo APK: giro 316** in `apk-prova`. Prossime idee: doppioni, ricerca nel testo dei PDF e delle scansioni, nomi proposti alle scansioni.

## 12 novembre, mattina: Browser (BrwStrumenti, BrwSessioni), guida di Mappe, Drive «Riordina», tavole della Chat
- **Browser · Lettura con gli strumenti** (tavola BrwStrumenti, `ReaderScreen.kt`, `Reading.kt`, `ArticleImage.kt`): in alto
  minuti di lettura, Traduci (rilegge il testo dopo la traduzione), Ascolta; la prima data da oggi in poi trovata nel testo
  (stesso lettore dei messaggi, `MessageInsights`) con «Promemoria» → evento nel Calendario (`Reach.event`); la nota del sito
  in cima. Strumenti in basso (si nascondono scorrendo): Trova nel testo con evidenziazione, Cattura intera (l'articolo
  disegnato in un'immagine lunga, fino a 16.000 px), Nota del sito (sul telefono, per dominio), Testo %, Carattere con o
  senza grazie, PDF, Immagini sì/no (lo sfondo dell'estensione `background.js` ferma le richieste di immagini con
  webRequest; versione dell'estensione 0.2.0), Leggi dopo (il testo resta sul telefono; elenco «Da leggere» in Segnalibri,
  si apre anche senza rete).
- **Browser · Schede** (tavola BrwSessioni, `TabsScreen.kt`, `Sessions.kt`): schermata intera con gruppi colorati (tinte
  della suite; tieni premuta una scheda → gruppo; i link aperti da una scheda restano nel suo gruppo), griglia con miniature
  (solo in memoria), ricerca, sessioni salvate da riaprire, «Chiuse di recente» (40), schede dimenticate dopo 7 giorni che
  finiscono lì invece di sparire. Tastiera: Ctrl+Tab, Ctrl+Maiusc+Tab, Ctrl+K, Ctrl+T, Ctrl+W. Non fatti: due schede affiancate
  sul tablet, «Sul computer» (in arrivo con l'estensione su Firefox). Il modulo usa ora anche `core:data` e `core:contacts`.
- **Mappe · guida** (giro 9, `maps/android/.../eurise/EuriseGuide.java` agganciato da `eurise_patch.py`): cartello della
  svolta e striscia della via con il colore del tipo di strada (A = Salvia, SS/SR/E = Blu notte, SP = Petrolio, comunale =
  blu della suite; senza riferimento decide il colore del cartello OSM), metri alla svolta a passi fini (10 m sotto i 200,
  50 fino a 500, 100 fino al km), «Manda l'arrivo» nel menu della guida. Patch provata sui sorgenti del commit fissato
  (specchio github.com/comaps/comaps). Restano: meteo sul percorso, frase d'arrivo, «dove devi andare» dalla suite.
- **Drive · «Riordina»** (accorpato, come chiesto: solo l'utile, in una scheda): oltre a documenti da spostare e file
  vecchi, ora copie doppie (stesso peso e stesso nome a meno di «(1)», «- Copia», «-1»: resta la più recente, le altre nel
  Cestino di Eurise per 30 giorni, con conferma) e nomi veri per le scansioni con un nome da scanner (Scan_0012,
  IMG_…, CamScanner…: testo del PDF letto sul telefono, `DocReader.fileName`, es. «2026-11 Bolletta luce Enel»; conferma
  con l'elenco). **Ricerca nel testo**: cercando in una cartella del telefono compare «Nel testo dei PDF» con il pezzo di
  frase (`DriveSmart.pdfText`, fino a 12 MB, in memoria). I nomi delle scansioni fatte con Eurise c'erano già (Scanner).
- **Tavole nuove da approvare** (tela, pagina «Chat ed Email», prima fila): **ChatRecupero** (chiave di recupero a gruppi,
  Mostra/Copia; dove tenerla: backup cifrato della suite consigliato, Eurise Password, carta con QR; copia cifrata delle
  chiavi sul server) e **ChatVerifica** (sette figure SAS di Matrix da confrontare, Sono uguali / Non sono uguali,
  dispositivi collegati con «Esci», verifica di una persona dalla chat). Dopo l'approvazione: codice in `chat/` con
  crypto-android (backup delle chiavi, `bootstrapCrossSigning`, verifica SAS).
- **Ultimo APK: giro 320** (Compila APK run 43172446974, pubblicato in `apk-prova` dal run 43174430865) con Browser,
  Drive e **Mappe giro 13** (guida). Test nuovi: `SessionsTest`, `ReadingTest` (browser), `DriveSmartTest` (drive).
- Lezione: con `str.replace` su un testo che compare due volte (`/** «Sito PC»`) il codice nuovo finisce due volte; contare
  prima le occorrenze.
- **Prossimi passi**: prova sul telefono (Lettura e strumenti, Immagini no, schede a gruppi e sessioni, Riordina con copie e
  nomi, ricerca nel testo dei PDF, guida di Mappe con cartello colorato e metri fini, più le prove del giro 316 di Chat,
  Email, Browser); approvazione di ChatRecupero e ChatVerifica, poi il loro codice; Mappe: meteo sul percorso e frase
  d'arrivo; Browser: schede affiancate sul tablet.

## 12 novembre, tarda mattina: Chat (ChatRecupero, ChatVerifica) e barra delle schede del Browser · giro 324
- Tavole **ChatRecupero**, **ChatVerifica** e **BrwBarraSchede** approvate dal proprietario; codice scritto.
- **Chat · chiave di recupero** (`SecretStorage.kt`, `ChatSecurity.kt`, `SecurityUi.kt`): archivio dei segreti di Matrix
  (m.secret_storage.v1.aes-hmac-sha2, HKDF/AES-CTR/HMAC) e chiave nel formato di Element (base58, prefisso 0x8B01,
  parità), compatibili con Element. Prima volta: chiavi di firma (`bootstrapCrossSigning`; i server recenti non chiedono
  conferma, altrimenti foglio «Conferma che sei tu»: password o conferma nel browser con il fallback SSO), copia cifrata
  delle chiavi (`room_keys`, megolm backup v1, firmata) e archivio. Se l'account ha già una chiave (Element): la si
  inserisce → chiavi di firma importate, telefono firmato (`verifyDevice`), copia riattivata e scaricata
  (`importRoomKeysFromBackup`). La copia delle chiavi sale a ogni tornata (`backupRoomKeys` in `flush`). Chiave sigillata
  dal Keystore per «Mostra/Copia» (appunti segnati sensibili).
- **Dove la tengo**: backup cifrato della suite tramite `SecretsContract` (core/suite) e `SecretsProvider` nell'app
  Eurise (preferenze `eurise_secrets`, comprese nel backup; risponde solo con il permesso della suite); sul telefono nuovo
  «Usa quella del backup della suite». Eurise Password: copia la chiave e apre Password (Password non ha ancora un modo
  per ricevere voci dalle altre app). Carta: stampa di Android (anche PDF), senza QR per ora.
- **Chat · verifica** (SAS con le 64 figure di Matrix, nomi italiani): richiesta da un altro dispositivo → si apre la
  schermata; «Verifica questo telefono» → `requestSelfVerification`; la verifica avanza da sola ogni 0,7 s; Sono uguali /
  Non sono uguali (`m.mismatched_sas`). Elenco dispositivi (`/devices` + fiducia del modulo) con «Esci» (`delete_devices`
  con conferma d'identità). Non ancora: verifica di una persona dalla chat (in stanza), QR.
- **Browser · barra delle schede** (`TabStrip.kt`, tavola BrwBarraSchede): Impostazioni › Schede › Barra delle schede:
  Automatica (tablet in cima, telefono spenta), Spenta, Sopra la barra in basso, In cima alla pagina; colore del gruppo
  sotto la scheda, ✕ su quella aperta, «+»; tieni premuto: sposta a sinistra/destra, gruppo, chiudi.
- Test nuovi: `SecretStorageTest` (esempio della specifica, andata e ritorno, errori di battitura, mac).
- Lezione (di nuovo): negli `strings.xml` scritti con Python, `\'` dentro `'''…'''` diventa `'` e aapt2 si ferma
  («Invalid unicode escape»). Dopo ogni scrittura di testi: controllare gli apostrofi.
- **Ultimo APK: giro 324** in `apk-prova`. Prossimi passi: prova sul telefono (giri 316, 320, 324); verifica di una
  persona dalla chat; QR sulla carta; Password che riceve voci dalla suite; Mappe: meteo sul percorso.

## 12 novembre, pomeriggio: verifica di una persona, QR sulla carta, Password dalla suite, meteo sul percorso · giro 328
- **Chat · verifica di una persona** (tavola ChatVerifica, `ChatSecurity.requestUser`, `ChatCrypto.sendInRoom` e
  `receiveVerification`): nelle chat a due cifrate lo scudo in testata manda la richiesta come messaggio della stanza
  (`verificationRequestContent` + `requestVerification`, cifrata come gli altri messaggi; i passi della verifica pure). I
  passi in arrivo (`m.key.verification.*` e la richiesta) vanno dal /sync al modulo (`receiveVerificationEvent`; per la
  richiesta prima `/keys/query` del mittente). Le richieste in arrivo si cercano anche tra le persone che hanno mandato passi
  (`incoming(peers)`): la schermata delle figure si apre da sola con i testi per la persona («confrontatele di persona o in
  chiamata»), senza elenco dei dispositivi. Testata: «Cifrata · persona verificata» (`isIdentityVerified`). Nella chat la
  richiesta è una riga al centro («Anna ha chiesto di verificarvi»). Se la persona non ha chiavi di firma: avviso. Corretto
  anche `decrypt`: `m.relates_to` (in chiaro fuori dalla parte cifrata) torna nel contenuto decifrato.
- **Chat · QR sulla carta** (`KeyQr.kt`): SVG disegnato con ZXing (già nella suite), correzione M, accanto alla chiave;
  si legge con lo Scanner di Eurise e si incolla in «Inserisci la chiave».
- **Password riceve voci dalla suite** (`PasswordContract` in core/suite): ingresso `AddFromSuite` (activity-alias di
  PasswordActivity con il permesso della suite; l'azione `eu.eurise.action.ADD_PASSWORD` si ignora se non arriva da lì);
  la voce si apre compilata e si salva solo se confermi; il segreto si toglie dall'intent. La scheda di modifica ora prende
  dalla voce precompilata anche password, indirizzo e note. La Chat manda «Chat · chiave di recupero» così (niente appunti);
  con una Password vecchia resta «copia e apri».
- **Mappe · meteo sul percorso** (tavola MapGuida): Mappe non contatta servizi da sola. Chiede all'app Eurise
  (`RouteWeatherContract`, `RouteWeatherProvider` nel modulo app) che passa dal **centro privacy** (servizio nuovo
  «Meteo sul percorso · Open-Meteo», `PrivacyService.RouteWeather`, **spento di base**) e fa una sola richiesta a Open-Meteo
  con fino a 8 punti della strada che resta (arrotondati a ~1 km) e l'ora di passaggio (`core/data` `RouteWeather`, test
  `RouteWeatherTest`). In Mappe (`EuriseRouteWeather.java`, `RouteSampler.java`, agganci in `eurise_patch.py`): riga
  satinata sotto la via («🌧 Pioggia tra 40 km, verso le 15:20», «☀ Niente da segnalare · 14° all'arrivo»), toccandola
  l'elenco punto per punto con «Spegni»; spenta, la riga invita ad accenderlo con la spiegazione (cosa esce, dove va, chi
  lo vede, come si torna indietro). Punti dalla strada del percorso (`nativeGetRouteJunctionPoints(1000)`), uno ogni almeno
  20 km; ore in proporzione al tempo che resta; si richiede ogni 15 minuti. Solo in auto/bici, non a piedi. Mappe dichiara
  e usa `SUITE_DEBUG` (è firmata con la chiave di debug della suite); senza l'app Eurise la riga non compare. Patch provata
  sui sorgenti del commit fissato; `RouteSampler` provato con javac qui.
- Nota per dopo: `SecretsProvider` e `RouteWeatherProvider` accettano anche `SUITE_DEBUG`; con le versioni ufficiali
  converrà accettare solo `SUITE` (la chiave di debug sta nelle Actions).
- **Ultimo APK: giro 328** (Compila APK run 43224127579) e **Mappe giro 14** (run 43224127057) in `apk-prova`.
- **Prossimi passi**: prova sul telefono dei giri 316, 320, 324 (elenco nella chat del 12 novembre) e ora 328: verifica di una
  persona con Element sull'altro telefono, QR stampato e letto con lo Scanner, «In Eurise Password» dalla Chiave di recupero
  (voce compilata), meteo sul percorso in un viaggio (accendi, riga, elenco, Spegni; poi controlla il centro privacy).
  Dopo: Mappe frase d'arrivo e «dove devi andare» dalla suite; Browser schede affiancate sul tablet; Email «Salva in
  Password» con lo stesso contratto.

## 12 novembre, pomeriggio (seconda parte): «Dove devi andare», frase d'arrivo, schede affiancate · giro 331
- **Mappe · «Dove devi andare»** (tavola MapCerca): prima scheda della ricerca, «Impegni» (`search/EuriseGoFragment.java`,
  aggancio in `TabAdapter` da `eurise_patch.py`): impegni dei prossimi 7 giorni con un luogo, letti dall'app Eurise
  (`DestinationsContract` in core/suite, `DestinationsProvider` nel modulo app, solo app della suite, niente rete). Un tocco
  mette il luogo nella ricerca (mappe scaricate) e ricorda l'impegno. Messaggi se manca l'app Eurise o il permesso del
  Calendario. Non ancora: Viaggi (voli) e Rubrica come voci a sé (la Rubrica c'è già col pulsante contatti di CoMaps),
  «Mappe sul telefono» proposte dai viaggi.
- **Mappe · frase d'arrivo** (tavola MapGuida): riga sotto il meteo nella guida (`EuriseArrival.java`, `ArrivalPhrase.java`
  provata con javac): «Pioggia all'arrivo: arrivi a «Sopralluogo» delle 9:30 con qualche minuto di margine (6 min)»; anticipo,
  giusto in tempo, ritardo; il tempo all'arrivo solo se il meteo sul percorso è acceso. Toccandola, «Manda l'arrivo». Vale per
  6 ore dalla scelta e fino a mezz'ora dopo l'inizio. Non ancora: «Manda l'arrivo ad Anna» con i partecipanti dell'evento.
- **Email**: nel foglio «Collega», «Tienila anche in Eurise Password» (acceso se Password c'è): dopo il collegamento Password
  apre la voce compilata (PasswordContract).
- **Browser · schede affiancate** sul tablet (larghezza ≥ 720 dp; tavola BrwSessioni): «Affianca a quella aperta» tenendo
  premuta una scheda nella barra, Ctrl+\; un tocco sceglie il riquadro in uso (riga colorata), ✕ per tornare a una sola.
  Una sessione di Gecko sta in una vista alla volta (`Gecko.views`); la vista si libera quando sparisce.
- **Ultimo APK: giro 331** (Compila APK run 43229914728) e **Mappe giro 15** (run 43229649215) in `apk-prova`.
  Cambiati rispetto al 328: app-debug (Eurise), browser, mail, eurise-mappe. Uguali: gli altri.
- **Regola del proprietario** (12 novembre): a ogni consegna dire quali APK sono cambiati e quali no.
- **Prossimi passi**: prove sul telefono (giri 316–331); Mappe: Viaggi e Rubrica in «Dove devi andare», mappe proposte dai
  viaggi, «Manda l'arrivo» a un partecipante; «parti entro» (MapPercorso) con la sveglia.

## 12 novembre, sera: accessi ai siti, import senza file, webapp, tastiera, bolla «Ti hanno cercato» · giro 335 (vedi sotto)
Richieste del proprietario (12 novembre, dopo le prove del giro 331), con lo stato:
- **Password ↔ Browser, accessi istantanei** (fatto): `LoginsProvider` in Password (`autofill/`, solo app della suite,
  a cassaforte aperta, ogni richiesta rimanda di 2 minuti la chiusura automatica), ingresso «Sblocca»
  (`PasswordContract.ACTION_UNLOCK` sull'alias `AddFromSuite`, torna appena aperta). Browser: `Logins.kt` è lo
  `Autocomplete.StorageDelegate` di Gecko (`loginAutofillEnabled`): un accesso solo → Gecko compila da sé; più accessi →
  bolla «Accedi come…» (`LoginBubbles.kt`, `onLoginSelect`); dopo un accesso nuovo → «Salvo l'accesso?» (`onLoginSave`,
  mai nelle private); Password chiusa → «Sblocca e accedi» e la pagina si ricarica. Salvataggio a cassaforte chiusa: voce
  compilata in Password. Corrispondenza per dominio (anche sottodomini dello stesso dominio chiesto da Gecko).
- **Import senza file** (fatto): il Browser riceve la condivisione di «Esporta password» di Vivaldi/Chrome/Brave
  (`SEND`/`SEND_MULTIPLE` CSV o HTML, voce «Eurise · importa») e apre Importa con i conteggi; guida aggiornata («Apri»
  apre il browser di origine). Firefox esporta solo in un file: resta «Ho già un file esportato».
- **Webapp vere** (fatto): «In home» crea una scorciatoia verso `WebAppActivity` (finestra per sito, a schermo intero,
  `documentLaunchMode=intoExisting`, nome e iniziale nelle recenti, icona adattiva con l'iniziale). Accessi da Password
  anche lì; i link che aprono finestre nuove vanno nel Browser.
- **«Ti hanno cercato»** (fatto in parte): tolte le icone accanto a ogni messaggio/chiamata, la fila di app in testa alla
  bolla e ai recenti, le icone accanto ai contatti recenti e preferiti (resta la tendina, con le icone delle app nel tema
  scelto, anche per telefono/SMS/posta predefiniti: `contacts/DefaultApps.kt`). Da fare dopo l'approvazione: icona menu
  in testa (stessa dimensione e stile di recenti e preferiti) che apre la bolla con tutte le app per comunicare, icone del
  tema e numeri delle notifiche (tavole **BolComunica**, **BolComunicaApp**).
- **Tastiera** (fatto): tasti piccoli a ogni installazione = le migrazioni di HeliBoard ripartivano perché i numeri di
  versione di Eurise sono più bassi (una rimetteva lo spazio tra i tasti al 175 %). Saltate (`AppUpgrade.kt`), e una volta
  sola si tolgono i valori 1,75/1,1 lasciati. Precisione: `TouchOffset.kt` impara lo scarto medio dei tocchi riusciti e lo
  toglie prima di scegliere il tasto (piano, max ¼ di tasto). Da valutare dopo la prova: confronto con FUTO Keyboard
  (modello di tocco per tasto, correzione con il dizionario sulle lettere vicine).
- **Tavole nuove da approvare** (tela «Icone della suite»): pagina Browser fila 5 — **BrwNuovaSchedaPro** (ricerca con
  «Chiedi all'AI» e QR, «Riprendi da dove eri», siti fissati, «Per oggi, dalla suite», strumenti, protezione),
  **BrwIndirizzo** (tocco sull'indirizzo: Copia, Condividi, Modifica, QR, In Note, Da fare, Promemoria, Leggi dopo, Manda al
  computer, Copia pulito), **BrwSegnalibri** (icona segnalibri accanto all'indirizzo, cartelle e ricerca),
  **BrwEstensioni** (estensioni di Firefox da addons.mozilla.org: GeckoView le supporta); pagina Scrivania fila 12 —
  **ScrDock** (icona tutte le app → categorie + fino a 3 tue), **ScrDockTieni** (tieni premuto: app della categoria con
  numeri e stella per la dock), **ScrDockStella** (le tue app con +), **BolComunica**, **BolComunicaApp**; pagina
  Comunicazione — **TelPillola** (pillola satinata Tastierino, Preferiti, Recenti, Rubrica + «+» a parte per annotare un
  numero). Ordine della dock come chiesto «da destra a sinistra»: Browser, Ricerca AI, Chat, Email, SMS, Drive, Mappe,
  Stella, poi Tutte le app; lente a destra fuori dalla dock.
- **Mappe: rifare l'interfaccia e la ricerca** (da fare, priorità del proprietario): «sa di vecchio», lontana dalle tavole
  (MapCerca, MapPercorso, MapGuida, MapEsplora, MapAttivita, MapLivelli, MapSegnala); la ricerca non trova facilmente i
  luoghi (es. Apice, BN). Piano proposto: 1) ricerca: capire se la regione era scaricata e come CoMaps ordina i risultati
  (comuni prima dei POI omonimi lontani, nomi senza accenti), ricerca anche nelle regioni non scaricate con un servizio OSM
  online facoltativo (Photon/Nominatim, dal centro privacy come il meteo, spento di base) che propone di scaricare la
  regione; 2) interfaccia: schermata iniziale, ricerca, scheda del luogo e percorso rifatti sulle tavole (Compose sopra il
  motore di CoMaps, al posto delle schermate di CoMaps), poi la guida.
- **Email** (12 sera): Proton/Tuta restano fuori (IMAP solo con Bridge sul computer): messaggio spiegato. Infomaniak
  (kMail) «Password non accettata» = verifica in due passaggi → serve la password per le app: messaggio che lo spiega.
  Da fare: se il dominio è personale, guardare l'MX (mx.infomaniak.ch → server di Infomaniak); **lettura di un messaggio
  con la pillola satinata in basso** (Rispondi, Inoltra, Archivia, Sposta in…, Elimina, Spam) come nelle altre app.
- **Password**: il campo di ricerca va in basso (vicino al pollice), come nelle altre app. Da fare.
- **Ultimo APK: giro 336** in `apk-prova`. Cambiati rispetto al 331: app-debug (Scrivania), browser, password, mail,
  EuriseTastiera. Uguali: gli altri (Mappe resta la 15).
- **Prossima chat**: prova del giro 336; approvazione delle tavole nuove (Browser fila 5, Scrivania fila 12, TelPillola) e
  loro codice; pillola della lettura in Email; ricerca in basso in Password; Mappe (piano sopra) come lavoro principale.
- **Meteo** (fatto, giro 338): in cima il tempo disegnato nello stile degli sfondi (sereno, poco nuvoloso, nuvoloso,
  nebbia, pioviggine, pioggia, rovesci, neve, temporale; giorno e notte) — `feature/weather/SkyScene.kt`; toccando un giorno
  della settimana si apre il dettaglio (`DayScreen`: ora per ora, fasce di pioggia, raffiche, alba e tramonto).
- **AI e Voce: oggi non servono a niente di concreto** (proprietario, 12 sera). Proposta da discutere (prima la tavola):
  una sola **Assistente** (tavola Assistente già sulla pagina App) che si apre tenendo premuto il tasto home o dalla dock
  («Ricerca AI»), con voce o testo, e che *fa* le cose: «chiama Anna», «nota: …», «appuntamento giovedì alle 10 con Marco
  dal commercialista», «portami ad Apice», «manda a Marco su WhatsApp che arrivo», «cerca …», «apri …», «scrivi una lettera
  a …». Come: 1) parole → testo sul telefono (riconoscimento più rapido e corretto: modello per i comandi brevi in streaming,
  Whisper solo per le dettature lunghe); 2) testo → azione con una grammatica italiana dei comandi più comuni (subito, senza
  modello) e il modello AI sul telefono solo per le richieste libere, che sceglie tra le azioni della suite (funzioni); 3)
  una scheda di conferma prima di agire (chi, cosa, quando), un tocco per eseguire; 4) le azioni passano dai contratti della
  suite (Calendario, Note, Attività, Mappe, Telefono, Messaggi, Browser, Office). Voce e AI non restano app a parte: diventano
  l'Assistente (e la dettatura nella Tastiera).
- **Ultimo APK: giro 338** in `apk-prova`. Cambiato rispetto al 336: solo app-debug (Meteo).

## 12 novembre, notte: tavole approvate dal proprietario (con le sue correzioni)
- **Browser, fila 5: APPROVATE** BrwNuovaSchedaPro, BrwIndirizzo, BrwSegnalibri, BrwEstensioni. Correzione: nel popup dei
  segnalibri l'elenco **scorre** quando i segnalibri sono più di quelli che entrano.
- **Scrivania, fila 12: APPROVATE** ScrDock, ScrDockTieni, ScrDockStella, BolComunica, BolComunicaApp. Correzione per
  «Tutte le app»: le **categorie stanno in colonna sul lato destro** (sinistro per i mancini); **scorrendo il dito sulle
  categorie**, a sinistra compaiono le app della categoria su cui si trova il dito. Al tocco sul pulsante della dock si apre
  per prima **la categoria aperta più spesso**. Il resto come nelle tavole (le tre categorie in più scelte dall'utente
  restano). La tavola ScrDock va aggiornata con questa disposizione prima del codice, oppure si segue questa descrizione.
- **Telefono, TelPillola: APPROVATA** con due correzioni: resta **la carrellata dei preferiti in alto** com'era (tondi con
  le iniziali, sopra le sezioni); la **bolla «Nota della chiamata»** che compare quando arriva una chiamata deve avere **lo
  stesso stile e gli stessi colori della schermata di prima di rispondere**.
- **Assistente: APPROVATA l'idea** (AI + Voce che eseguono comandi, con scheda di conferma, vedi sopra). Prossimo passo: la
  tavola dell'Assistente, poi il codice.
- Ordine di lavoro proposto per la prossima chat: 1) codice delle tavole approvate (Browser, Scrivania, Telefono) con le
  correzioni; 2) pillola nella lettura delle Email e ricerca in basso in Password; 3) tavola dell'Assistente; 4) Mappe
  (ricerca e interfaccia, piano sopra). A ogni consegna: elenco degli APK cambiati e di quelli uguali.

## 12 novembre, notte: tavole approvate in codice, pillole, ricerca di Mappe, tavola dell'Assistente · giro 342, Mappe 16
Fatto (ramo `brand`), nell'ordine chiesto dal proprietario:
- **Browser, fila 5** (`browser/`): `NewTab.kt` (BrwNuovaSchedaPro: ricerca con «Chiedi all'AI», «Nella cronologia» e QR,
  che apre il lettore QR della suite; «Riprendi da dove eri» = ultima scheda chiusa e primo «Leggi dopo»; siti fissati con
  «Fissa» (apre i segnalibri in modo «fissa»; tieni premuto un sito per toglierlo); «Per oggi, dalla suite» dal nuovo
  `TodayLinksProvider` dell'app Eurise (`core/suite/TodayLinksContract`: impegni delle prossime 18 ore e cose da fare dei
  prossimi 3 giorni con un link, permesso della suite); scorciatoie Download, Password, Estensioni, Cronologia; tracciatori
  fermati nella settimana). Differenze dalla tavola: «Sul computer» e «Al computer» non ci sono finché manca la
  sincronizzazione; «Traduci» non è tra le scorciatoie della nuova scheda (non c'è una pagina da tradurre).
  Barra a pillola galleggiante: tocco sull'indirizzo = `AddressMenu.kt` (BrwIndirizzo; «Manda al computer» spento con la
  spiegazione), tieni premuto = scrivi; icona segnalibri = `BookmarksPopup.kt` (BrwSegnalibri, elenco che **scorre**,
  cartelle, ricerca, tieni premuto per scheda nuova/fissa/rinomina/sposta/togli). `Extensions.kt` + `ExtensionsUi.kt`
  (BrwEstensioni): Impostazioni › Estensioni, consigliate da AMO, scheda dei permessi prima di installare (GeckoView 141,
  `onInstallPromptRequest` a 4 argomenti), interruttore e rimozione; i file .xpi aperti da addons.mozilla.org si installano
  passando dalla stessa scheda. ZXing aggiunto al Browser per il QR dell'indirizzo.
- **Scrivania, fila 12** (`feature/launcher/home/Dock.kt`): sul telefono la dock sostituisce la barra delle categorie
  (sul tablet resta `TabletDock`). Tutte le app con la correzione (colonna di categorie a destra, a sinistra per i mancini,
  app che compaiono scorrendo il dito, apertura sulla categoria più aperta: conteggi in `DockPrefs`, preferenze «dock»);
  «Apri la pagina» porta alla pagina intera della categoria (riordino, cartelle). Stella = le tue app con «+». Compiti
  (Mappe, Drive, SMS, Email, Chat, Ricerca AI, Browser): app trovate per intent (geo, smsto, mailto, https) e per elenchi
  di pacchetti, la suite per prima; stella = app di riferimento. «Ti hanno cercato»: tondo del menu (`LocalCommsApps`) con
  le app per comunicare. La tavola ScrDock non è stata ridisegnata: si è seguita la descrizione della correzione.
- **Telefono** (TelPillola): `EuriseDock` con Tastierino (apre il tastierino), Preferiti (griglia: tocco chiama, tieni
  premuto apre), Recenti (con la carrellata dei preferiti in cima), Rubrica; «+» = contatto nuovo. Nota della chiamata con
  lo stile del riquadro «Prima di rispondere» (velo, titolo dorato, testo bianco).
- **Email**: lettura con la pillola satinata Rispondi, Inoltra (oggetto «I:», testo citato; gli allegati non si inoltrano
  ancora), Archivia, Sposta in… (cartelle IMAP), Elimina, Spam (cartella `\Junk` o per nome).
- **Password**: ricerca in basso (sempre visibile, si scrive subito); stato della sincronizzazione sotto il titolo.
- **Assistente**: tavola sulla tela, pagina AI, seconda fila (AstAscolto, AstConferma, AstMessaggio, AstLibera,
  AstImpostazioni) · **da approvare**; il codice parte dopo l'approvazione.
- **Mappe, punto 1 del piano (ricerca)**: `maps/android/…/eurise/EuriseOnlineSearch.java` + agganci in `eurise_patch.py`:
  la domanda va al motore senza la sigla della provincia («Apice, BN» → «Apice»); se le mappe scaricate non trovano
  nulla, scheda «non è nelle mappe del telefono» con «Cerca su OpenStreetMap» (Photon di komoot: solo le parole cercate,
  niente posizione; spiegazione la prima volta, si spegne dai risultati) e «Scarica mappe»; toccando un risultato la mappa
  va lì e, se la regione non è sul telefono, propone di scaricarla con il peso. Da fare: la voce nel centro privacy.
- **Mappe, punto 2 (interfaccia rifatta sulle tavole)**: non ancora iniziato. Serve Compose nel modulo app di CoMaps
  (oggi solo View) e schermate nuove al posto di quelle di CoMaps: home della mappa con la barra satinata, ricerca
  (MapCerca), scheda del luogo, percorso (MapPercorso), poi guida (MapGuida), livelli, segnala. Lavoro lungo: va fatto
  in una chat dedicata, una schermata per giro di Mappe.
- **Ultimo APK: giro 342** in `apk-prova`, Mappe 16. Cambiati rispetto al 338: app-debug (Scrivania, «Per oggi» per il
  Browser), browser, phone, mail, password, eurise-mappe. Uguali nel funzionamento (solo ricompilati per le icone nuove
  di `core/designsystem` e il contratto in `core/suite`): ai, chat, gallery, messages, read, voice, EuriseTastiera, Office.
- **Prossima chat**: prova del giro 342; approvazione della tavola dell'Assistente e suo codice; Mappe punto 2.

## 12 novembre, notte (fine chat): scelte del proprietario
- **Assistente: si chiama Alfred e parla come un maggiordomo inglese.** Tavole AstAscolto, AstConferma, AstMessaggio,
  AstLibera, AstImpostazioni approvate nel contenuto. Prima del codice vanno rifatti i testi della tavola nella voce di Alfred.
  Cosa vuol dire, come proposta da confermare nella prossima chat:
  - parla italiano (la lingua del telefono), con il registro di un maggiordomo inglese: dà del Lei, è cortese e
    asciutto, ha un filo di ironia britannica e non è mai servile né chiacchierone. Esempi: «Subito.», «Mi permetta di
    riepilogare prima di procedere.», «Ho preparato l'appuntamento: attende soltanto il suo assenso.», «Temo che
    WhatsApp non mi lasci inviare da qui: le apro la conversazione con il testo già scritto.», «Non ho trovato Apice
    tra le mappe del telefono. Desidera che cerchi altrove?»;
  - come si rivolge all'utente: col nome della propria scheda nella Rubrica, oppure «signore»/«signora» (scelta nelle
    impostazioni), oppure senza appellativo;
  - la voce di sintesi (quando legge le risposte) è una voce maschile pacata, scaricata a richiesta;
  - nome e icona: «Alfred» al posto di «Assistente» nella dock (Ricerca AI tenuta premuta), nel tasto home e nelle schede.
    La scheda di conferma resta sempre l'ultimo passo, prima di ogni azione.
- **Mappe, punto 2: interfaccia rifatta sulle tavole.** Il proprietario ha chiesto la spiegazione e il lavoro, nella
  prossima chat. Come si fa:
  1. Compose dentro Mappe: `eurise_patch.py` aggiunge al modulo `android/app` di CoMaps il plugin Kotlin e Compose,
     Compose BOM e Material 3; i nostri file Kotlin stanno in `maps/android/…/eurise/ui/` e si copiano sopra l'albero
     come gli altri. Il motore (disegno della mappa in C++, `Framework`, `SearchEngine`, `RoutingController`, `MapManager`)
     non si tocca: le schermate nuove lo chiamano come fanno quelle di CoMaps. Peso stimato: 2–3 MB in più nell'APK di
     Mappe, da spiegare nel commit.
  2. Le schermate nuove entrano in `ComposeView` dentro le attività e i frammenti di CoMaps (`MwmActivity`,
     `SearchFragment`, scheda del luogo), una alla volta; quelle vecchie restano finché la nuova non è provata.
  3. Ordine, un giro di Mappe per passo (circa 16 minuti ciascuno) e una prova sul telefono: a) schermata della mappa con la
     barra satinata in basso (ricerca, livelli, posizione, «+» per segnala) al posto dei pulsanti di CoMaps; b) ricerca
     (MapCerca, con «Dove devi andare» e la ricerca online già fatta); c) scheda del luogo; d) percorso (MapPercorso);
     e) guida (MapGuida); f) livelli (MapLivelli), segnala (MapSegnala), esplora (MapEsplora), attività (MapAttivita).
  4. Insieme al passo a): la voce «Ricerca su OpenStreetMap (Photon)» nel centro privacy.

## 12 novembre, sera: Alfred in codice, «Alfred ovunque» in tavola, Mappe passo a), Android Auto (ramo `brand`)
Fatto, nell'ordine chiesto dal proprietario:
- **Alfred (proposta confermata dal proprietario)**: parla italiano, dà del Lei, cortese e asciutto; ironia britannica **alla
  Groucho Marx e Woody Allen** (battute secche, paradossi, autoironia; quasi sempre sue, citazioni brevi e dichiarate),
  anche **per massime e detti**, una volta su tre dopo un'azione riuscita, mai nelle conferme pratiche né alla guida.
  Appellativo: **di base il nome che scrive l'utente** (la prima volta Alfred lo chiede, con il nome della Rubrica come
  suggerimento); opzioni signore, signora, nessuno. Icona: **papillon** morbido e arrotondato (`EuriseIcons.bowtie`),
  **animato** nell'app (si aggiusta all'arrivo, ondeggia mentre pensa, inchino quando ha fatto: `BowTie.kt`).
- Tavole AstAscolto, AstConferma, AstMessaggio, AstLibera, AstImpostazioni rifatte nella voce di Alfred (pagina AI,
  seconda fila); testi approvati con le correzioni sopra.
- **Codice** (`feature/assistant`, nuovo modulo, nessuna libreria nuova):
  - `Grammar.kt` + `GrammarTest.kt`: chiama, nota, ricordami/da fare, appuntamento (anche «dentista martedì alle 9»),
    portami, manda/scrivi a … (su WhatsApp/SMS/Telegram/Signal) che …, sveglia, timer, cerca (web o suite), apri;
    il resto è richiesta libera. Date e ore da `QuickAdd`.
  - `Plan.kt` (`Butler`): scheda di conferma con righe da correggere (tocco sulla matita: testo o scelta), persone dalla
    Rubrica (preferiti prima, alternative come pillole), calendari scrivibili, azioni **solo dopo il tocco**: evento
    (`CalendarRepository.save`), nota, attività, chiamata (permesso CALL_PHONE chiesto al momento, altrimenti
    tastierino), Mappe (`geo:` verso Eurise Mappe), sveglia e timer (Orologio della suite), WhatsApp con il testo già
    scritto, SMS precompilato, Telegram/Signal con il testo negli appunti, ricerca della Scrivania o del web, app per
    nome. Richiesta libera: passa a Eurise AI se c'è (testo negli appunti), altrimenti cerca. Il modello AI che sceglie
    le azioni da sé è il passo successivo.
  - `Voice.kt`: dettatura con Eurise Voce (risultato col permesso della suite) o il riconoscimento del telefono;
    lettura ad alta voce con la sintesi del telefono, solo voci locali (la voce di Alfred da 60 MB arriverà dopo).
  - `AlfredPrefs` nel file `eurise_alfred`, quindi dentro il **backup cifrato**.
  - App: `alfred/AlfredActivity` (ASSIST e VOICE_COMMAND: si sceglie come «app di assistenza digitale» di Android
    per il tasto home tenuto premuto). **Niente VoiceInteractionService**: cambierebbe il riconoscimento vocale delle
    altre app. Scrivania: «Alfred» tra le app AI e prima scelta di Ricerca AI nella dock (`openAlfred`).
  - Centro privacy: permesso «Chiamate» (per Alfred).
- **Tavole nuove approvate** (pagina AI, terza fila «Alfred ovunque»): **AlfGiornata** (bottone «Il punto» col papillon in
  «I tuoi appuntamenti»: impegni, meteo, Borse, notizie Italia e mondo, una perla musicale del passato col suo commento,
  un'opera, un luogo, una curiosità; letto dalla sua voce, pausa e salta), **AlfSera** (il discorso cambia con l'ora),
  **AlfSveglia** (Alfred come opzione della sveglia: saluto col meteo, una frase, un brano scelto con gusto, italiano o
  internazionale, generi diversi, classica compresa, con due righe su brano e autori), **AlfMappe** (indicazioni nella
  sua voce, «una battuta ogni tanto» mai vicino a una svolta). Da fare in codice.
- **Musica di Alfred (deciso)**: catalogo suo sul telefono (titolo, autori, anno, genere, momento, commento verificato);
  riproduzione con l'intento standard «riproduci da ricerca» nell'app scelta dall'utente (Spotify, YouTube Music,
  Deezer, VLC…), prima i brani già sul telefono; **la scelta è dell'utente, separata per il punto della giornata e per
  la sveglia**. Sveglia con rete di sicurezza: se la musica non parte in pochi secondi, classica libera scaricata la
  sera prima (Musopen, Wikimedia Commons), poi la suoneria. Centro privacy: «l'app di musica riceve il brano».
- **Memoria di Alfred (proposta, da fare)**: il modello non si riaddestra sul telefono; Alfred impara con una memoria
  personale locale (chi è «Marco», canale preferito, calendario, abitudini, generi saltati), visibile e cancellabile
  dal centro privacy, nel backup cifrato.
- **Tastiera: prossimo lavoro principale (approvato)**: modello del tocco per tasto (come FUTO), correzioni con le
  lettere vicine e il dizionario italiano, suggerimenti dalle frasi abituali, dizionario personale e apprendimento nel
  backup (oggi il backup copre solo l'app Eurise: `BackupArchive` prende `eurise.db` e le preferenze `eurise_*`;
  EuriseTastiera è un APK a parte e va aggiunta passando dal permesso della suite).
- **Mappe, passo a) del piano** (in codice): Compose nel modulo app di CoMaps (`eurise_patch.py`: plugin del compilatore
  con la Kotlin di CoMaps 2.2.20, BOM 2024.12.01, solo ui e foundation; opzione `-Xskip-metadata-version-check` perché la
  BOM di CoMaps porta la libreria standard 2.4). `eurise/ui/EuriseMapBar.kt`: barra satinata (Cerca, Livelli, Posizione,
  Salvati, Menu) e «+» per Segnala al centro della mappa, dentro `map_buttons_bottom.xml` (verticale); pulsanti di CoMaps
  nascosti ma presenti (id). **Ricerca su OpenStreetMap (Photon) nel centro privacy**: servizio `MapSearch`,
  `PrivacyContract` + `PrivacyProvider` nell'app Eurise; Mappe chiede lo stato prima di ogni richiesta e registra i
  contatti.
- **Android Auto e orizzontale (richiesta del proprietario: Mappe si userà soprattutto in auto)**: tavole nuove sulla
  pagina «Mappe, Messaggi e Telefono», ultima fila: MapOraVerticale (passo a com'è), **MapOrizzontale** (barra in colonna
  a sinistra, schede a destra), **MapAutoGuida** e **MapAutoCerca** (in Android Auto la cornice è del sistema, nostri
  mappa, colori, testi, elenchi e voce). Da approvare; poi passo b) e il lavoro sullo schermo dell'auto (CoMaps ha già
  la parte Android Auto in `app/organicmaps/car`).
- Nota: in `eurise_patch.py` e nelle stringhe di Mappe c'erano già, prima di questo lavoro, un blocco Compose e i testi
  della barra (da un lavoro precedente non annotato qui): tenuto un solo blocco.
- **Ultimo APK: giro 350** in `apk-prova`, **Mappe 21**. Cambiati rispetto al 342: app-debug (Alfred, Scrivania con
  Alfred nella dock, centro privacy con Chiamate e ricerca OpenStreetMap), eurise-mappe (barra satinata, Photon nel
  centro privacy). Uguali nel funzionamento (ricompilati per il papillon in `core/designsystem` e il servizio nuovo in
  `core/suite`): browser, phone, mail, password, ai, chat, gallery, messages, read, voice, EuriseTastiera, Office.
- **Richieste del proprietario per Mappe (12 sera, da mettere nelle tavole)**: velocità istantanea e limite sempre in
  vista; conto alla rovescia in metri (c'è, anche in Auto e nella voce); alle diramazioni zoom automatico e riquadro
  grande con lo schema, la freccia e le corsie; segnalazioni rapide in guida; lettura dei cartelli (Android Auto non
  passa i dati della telecamera dell'auto: **deciso dal proprietario, limiti dalle mappe OSM**, niente fotocamera);
  traffico (nessuna fonte libera nazionale: ricerca sulle fonti aperte italiane, CCISS, concessionarie, Comuni).
- **Prossima chat / prossimi passi**: prova del giro 350 e di Mappe 21; approvazione delle tavole di Mappe (orizzontale,
  Android Auto) e tavole nuove (incrocio ingrandito, velocità e limite, segnalazioni); codice di «Alfred ovunque»
  (punto della giornata, sveglia, voce in Mappe, musica); tastiera (lavoro principale); correzioni del proprietario
  dopo la prova del giro 342 (non ancora ricevute).

## 12 novembre, notte: tavole di Mappe in guida (ramo `brand`, nessun APK nuovo)
- Tela, pagina «Mappe, Messaggi e Telefono», fila nuova «Mappe in guida» (**da approvare**): MapIncrocio e MapVelocita
  (erano sulla tela ma fuori dall'indice, ora elencate), **MapSegnalaGuida** (sei voci a un tocco, Annulla per 5 secondi,
  niente conferma; autovelox, limite errato e strada chiusa vanno a OpenStreetMap come nota anonima **a fine viaggio**
  dopo un'occhiata; lavori, coda e pericolo restano sul telefono e scadono dopo due ore: per condividerle con altri
  servirebbe un servizio comune, **da decidere**), **MapOrizzontaleGuida** (incrocio nella colonna a destra, barra in guida:
  Segnala, Sosta, Voce, Insieme, Fine), **MapAutoSegnala** (Android Auto: schema dell'incrocio nel riquadro della manovra,
  griglia Segnala di sei voci, velocità dal tachimetro se l'auto la passa, altrimenti GPS).
- In attesa: correzioni del proprietario dopo la prova del giro 350; poi codice del passo b) di Mappe (MapCerca).
- APK: nessuno cambiato, l'ultimo resta il **giro 350** con **Mappe 21**.

## 13 novembre, notte: passo b) di Mappe, il punto di Alfred, correzioni del proprietario, filtro antispam · giro 356, Mappe 24
Fatto (ramo `brand`):
- **Mappe passo b)** (`maps/…/eurise/ui/EuriseSearchHome.kt`): nella ricerca, prima di scrivere, la pagina di MapCerca in
  Compose al posto delle schede di CoMaps: Dove devi andare (impegni + indirizzo di un contatto), Cerca vicino, Cercati di
  recente, Mappe sul telefono (Pronta/Aggiorna). Campo e barra in alto restano di CoMaps.
- **Correzioni del proprietario dopo la prova del 350**: Mappe con **Segnala nella barra**, nel cerchio la **lente**, **+ e −
  tondi** sopra la lente (zoom di CoMaps solo in guida); **Drive** con testata e dock in vetro quasi pieno (`solid` in
  `glass`/`EuriseDock`, anche Notte); **Alfred ascolta subito** dal microfono arancione e capisce da solo quando si è finito
  (Eurise Voce diventa `VoiceRecognitionService` riservato alla suite, con `Endpoint` e test; altrimenti il riconoscimento
  del telefono; dal tasto home tenuto premuto parte già in ascolto). Tavola **MapIncrocio rifatta** (vista dal volante,
  portale con i cartelli). Il proprietario ha **approvato tutte le tavole di Mappe** (in guida, orizzontale, Android Auto).
- **Alfred ovunque, il punto** (`feature/assistant/Briefing.kt`, `BriefingPanel.kt`, test): pulsante «Il punto» col
  papillon in «I tuoi impegni»; mattino e sera; impegni, tempo, Borse, notizie (Italia/mondo dalle fonti scelte), perla
  musicale con «Ascolta in…» (app scelta a parte per punto e sveglia), opera, luogo, curiosità, massima; lettura per
  argomenti con pausa e salta. Fonti raccolte da `app/…/alfred/SuiteBriefingSource.kt`.
- **Telefono**: filtro antispam sul telefono (`SpamScreening`, `SpamFilter` con test): Rubrica e chi si è chiamato passano;
  sconosciuti dall'estero in silenzio; a scelta nascosti e tutti gli sconosciuti; chi insiste dall'estero rifiutato, chi
  richiama dall'Italia per la terza volta suona. Schermata «Filtro e numeri bloccati» (scudo nei Recenti), tieni premuta
  una chiamata per bloccare, chiamate filtrate segnate.
- **Ultimo APK: giro 356**, **Mappe 24**. Cambiati rispetto al 350: app-debug, eurise-mappe, voice, phone. Uguali nel
  funzionamento (ricompilati): browser, mail, password, ai, chat, gallery, messages, read, EuriseTastiera, Office.
- **Richieste nuove del proprietario (da fare, in quest'ordine proposto)**:
  1. **Nomi caratterizzanti per le app** (tradizione, cultura, musica, arte, luoghi, modi di dire europei): proposta in chat
     del 13 novembre, da scegliere; poi verifica dei marchi (EUIPO) prima di adottarli.
  2. **Icone**: ingrandire e ispessire il disegno interno di quelle con la stellina rimaste piccole; disegno interno più
     caratterizzato (legato al nome); set in più: **stile iOS, stile Android, stile /e/OS** oltre ai due esistenti. Prima le
     tavole sulla tela (pagina Icone), poi il codice.
  3. **Office**: documenti e PDF non si aprono; Office è ancora rudimentale. Serve un lavoro dedicato (chat a parte).
  4. **Chiamate in testo o tradotte**: Android non lascia registrare l'audio delle chiamate alle app normali (serve un'app
     di sistema, cioè il fork di /e/OS); proposta da fare in tavola.
  5. Restano: sveglia di Alfred (AlfSveglia), voce di Alfred in Mappe (AlfMappe), Mappe passi c)–f) e guida (MapIncrocio,
     MapVelocita, MapSegnalaGuida, orizzontale, Android Auto), tastiera (lavoro principale).

## 13 novembre, giorno: Alfred ascolta e parla davvero, Mappe passo c), nomi delle app · giro 365, Mappe 26
Fatto (ramo `brand`):
- **Correzioni dopo la prova del 356.**
  - Il microfono di Alfred non va più in background su Eurise Voce. Alfred registra da sé (`feature/assistant/AlfredEar.kt`,
    `Endpoint` spostato in `core/suite`) e manda l'audio a `TranscribeService` di Voce (Messenger e pipe, riservato alla
    suite, `core/suite/VoiceContract.kt`). Senza Voce usa il riconoscimento del telefono. Se manca qualcosa compare
    «Scarica il modello · Riprova · Scrivo».
  - Dopo un comando a voce Alfred chiede «Procedo?» e capisce sì/no (`Grammar.answer`).
  - **Voce di Alfred naturale**: Eurise Voce è ora anche motore di sintesi di sistema (`speech/AlfredVoiceService.kt`).
    Usa sherpa-onnx 1.13.7 (AAR scaricato in compilazione con SHA-256) e voci Piper italiane: Riccardo, 19 MB, e
    Paola, 60 MB. Le voci si scaricano a richiesta dalla pre-release `voci` (lavoro `voci.yml`) nella pagina «Modelli e
    voce» di Voce.
  - La punteggiatura non si legge più (`core/suite/SpeechText.kt` con test). Alfred e Il punto usano prima la voce di
    Eurise (`AlfredVoice.kt`).
  - L'APK di Mappe si scaricava già: è stato dato il link diretto della pre-release.
- **Mappe passo c)** (`EuriseLuogo.kt`, `EuriseMapStyle.kt`): la scheda del luogo ha Indicazioni/Parti ora,
  Salva/Chiama/Impegno/Condividi e l'impegno della suite collegato. Tolti i tasti doppi di CoMaps.
  - **Voce della guida**: TtsPlayer usa il motore Eurise Voce se ha l'italiano.
- **Tavole**: MapLuogo e MapLuogoAperta approvate. MapIncrocio rifatta dal punto di vista del guidatore, con frecce animate
  sulla corsia e cartello d'uscita che lampeggia. Nuova MapRotonda con il percorso animato. Le due tavole sono da approvare.
- **Nomi (scelte del proprietario finora)**: Ciarla (Chat), Postello (Email), Fotonda (Galleria), Clavio (Password),
  Zonzo (Mappe), Drin (Telefono), Spunta (Attività). Proposti: **Desco** per la Scrivania (meglio di Plancia) e
  **Oblò** o **Varco** per il Browser (Lanterna scartato per «Lantern»). Dopo la scelta: ricerca TMview/EUIPO e tavole
  delle icone (disegno ispessito; set iOS, Android, /e/OS).
- Office e PDF continuano in una chat a parte, con il messaggio preparato.
- Prossimo: nomi, poi icone; Mappe d) percorso, e) guida, f) livelli/segnala/esplora; sveglia di Alfred; tastiera.

## 13 novembre, pomeriggio: nomi nuovi proposti dal proprietario, prova di Mappe su Android Auto
- **Nomi proposti dal proprietario**: **Ciarly** per la Chat (al posto di Ciarla: suona come un nome proprio e richiama
  il dialetto); per il Browser **Pelorus** (il suo preferito), Zefiro, Borea, Kerno (Oblò e Varco messi da parte).
  Primo controllo sul web, prima della ricerca ufficiale su TMview/EUIPO:
  - **Ciarly**: nessun software o marchio trovato con questo nome. Libero, per quanto si vede.
  - **Pelorus**: è il grafometro dei naviganti e il nome antico di Capo Peloro, a Messina. I marchi PELORUS per il
    software negli USA sono quasi tutti decaduti (ICL 1995, Pelorus Health, Computervision in Australia). Restano una
    domanda di JESSIX LLC (2019, software di simulazione militare), un'app di viaggi (PelorusX) e varie società
    finanziarie. Rischio contenuto, da confermare su EUIPO nelle classi 9 e 42.
  - **Zefiro**: c'è già un'app «Zefiro» di Funambol, un cloud personale per foto e file. Stesso campo di Eurise:
    sconsigliato.
  - **Borea**: BOREA è un'azienda francese di software dentale (Rayplicker). Campo diverso, ma è un nome già usato nel
    software.
  - **Kerno**: almeno tre società di software (Kerno.io per il cloud, Kerno in Svizzera, Kerno per la produzione).
    Sconsigliato.
- **Desco** per la Scrivania: **approvato**. **Ciarly** e **Pelorus**: il proprietario li ha accettati, in attesa della verifica su TMview/EUIPO.
- **Elenco dei nomi (13 novembre)**: Desco (Scrivania), Spunta (Attività), Ciarly (Chat), Postello (Email), Fotonda (Galleria),
  Clavio (Password), Zonzo (Mappe), Drin (Telefono), Pelorus (Browser). Tutti in attesa della ricerca ufficiale su TMview/EUIPO
  (classi 9 e 42). Prima di quella ricerca non vanno nel codice né nelle icone.
- **Tavole MapIncrocio e MapRotonda approvate** e aggiornate sulla tela. Le frecce non girano più. In MapIncrocio scorrono dritte
  dalla tua corsia a quella di uscita. In MapRotonda il percorso ha frecce dipinte ferme che si accendono nel verso di marcia,
  e all'uscita le frecce scorrono dritte verso la via. **MapAutoGuida** ha la stessa scena nella finestrella della manovra
  (in codice: `RoutingInfo.Builder.setJunctionImage` della Car App Library); la finestrella si chiude dopo la manovra.
- **Prova di Mappe su Android Auto** (prima di installare il giro 365): funziona bene. C'è ancora lavoro sull'interfaccia,
  e la voce era quella vecchia. Correzioni richieste, da aggiungere ai passi d)–f):
  1. Quando ci si collega ad Android Auto, Mappe si apre lì **senza chiedere il permesso** di passare all'auto e resta
     usabile anche dal telefono.
  2. Accanto alla lente (scrivere l'indirizzo) c'è un **microfono che chiama Alfred**, per dire e scegliere la via a voce.
  3. Senza navigazione la **freccia punta comunque in alto lungo la strada**, come in guida (mappa orientata sulla direzione).
  4. Nella bolla con km e ora d'arrivo compare **«Sei in/su [strada]»**. Su autostrade, superstrade e provinciali c'è anche
     il **km** (o il riferimento da dare a soccorsi e carro attrezzi). Vale con e senza destinazione.
  5. **Traffico** e **meteo** si vedono anche senza destinazione.
  6. Quando la mappa di Android Auto si riduce per far posto ad altre app (telefono, musica), la vista ridotta **riprende
     quella grande**, dando priorità alla navigazione. Il percorso e la freccia vanno **ricentrati nell'area ridotta**:
     ora restano dove stavano nella vista grande, cioè fuori centro (va usata la `visibleArea`/`stableArea` di Car App).
- **Android Auto in tavola** (aggiornate le tavole esistenti, nessuna nuova): **MapAutoGuida** ha il microfono di Alfred
  sotto la lente, la riga «Sei su A51 Tangenziale Est · km 12,4» con il traffico sotto l'arrivo e la scena dell'uscita nella
  finestrella. **MapAutoCerca** ha la lista «Dove devi andare», che si apre dalla lente o dal microfono. Accanto c'è la mappa
  ridotta in guida libera: freccia al centro rivolta in alto lungo la strada, «Sei su», traffico, meteo, velocità e limite,
  e si ricentra nello spazio rimasto. La tavola dice anche che al collegamento Mappe si apre da sola.
- **Marchi**: la ricerca su TMview/EUIPO non è partita, perché la richiesta di accesso al sito è rimasta senza risposta.
  Primo controllo sul web: **Zonzo è a rischio** (ZonzoFox, guida d'Italia con mappe, circa 273 mila installazioni);
  **Desco** è registrato negli USA in classe 9 (Desco Industries, elettronica); Lunario e Celeste esistono già come app.
  Liberi per quanto si vede: Ciarly, Spunta, Postello, Fotonda, Clavio, Drin (c'è un'app per droni), Pigi, Bisbi, Stipo,
  Copisto, Sbircio, Leggio, Cucù.
- **Nomi nuovi proposti** (stesso metodo di Ciarly: parola comune, dialettale o di gergo che evoca l'azione e suona come un
  nome di persona): Agenore (Calendario), Compare (Contatti), Stipo (Drive e File), Svegliarino o Cucù (Orologio),
  Copisto (Scanner), Leggio (Leggi/PDF), Scrittoio o Bottega (Office), Pigi (Tastiera), Bisbi (Messaggi), Arietta
  o Celeste (Meteo), Conti (Calcolatrice), Turcimanno (Traduttore), Scribò (Note); per sostituire Zonzo: Girolamo.
  Alternative per le app con nome: Letterio (Email), Sbircio (Browser), Pronto (Telefono). Da scegliere.
- **Nomi, scelte del proprietario (13 novembre, sera)**: approvati **Agenore** (Calendario), **Copisto** (Scanner), **Pigi**
  (Tastiera), **Bisbi** (Messaggi), **Arietta** (Meteo), **Scribò** (Note), **Girolamo** (Mappe, al posto di Zonzo),
  **Sbircio** (da chiarire se sostituisce Pelorus per il Browser), **Turciman** (Traduttore, da Turcimanno).
  Accettati con riserva, ma il proprietario vuole un nome che suoni come quello di una persona (come Ciarly): Compare (Contatti),
  Stipo (Drive e File), Cucù (Orologio), Leggio (Leggi), Scrittoio (Office), Letterio (Email), Pronto (Telefono).
  Per la Calcolatrice serve un nome che richiami chi «fa di conto».
  Proposte nuove con primo controllo sul web: **Rubens** (rubrica), **Stipe** (nome croato, da stipare), **Orazio** (l'ora),
  **Tommaso** (il tomo), **Ofelia** (officina, Office), **Corrado** (corriere), **Bonacci** (Fibonacci, «figlio di
  Bonacci», Liber Abaci): nessun conflitto trovato. Scartati: Libero (Libero Mail), Paciolo (gestionale italiano),
  Fibo (calcolatrice esistente). Telemaco è già un'app (fondo pensione delle telecomunicazioni); Chiara è da verificare.
- **Nomi confermati (13 novembre, sera tardi)**: Desco (Scrivania), Agenore (Calendario), Spunta (Attività), Scribò (Note),
  Rubens (Contatti), Orazio (Orologio), Copisto (Scanner e QR), Tommaso (Leggi e PDF), Ofelia (Office), Ciarly (Chat),
  Bisbi (Messaggi), Fotonda (Galleria), Clavio (Password), Pigi (Tastiera), Girolamo (Mappe), Pelorus (Browser, con Sbircio
  come riserva), Arietta (Meteo), Bonacci (Calcolatrice), Turciman (Traduttore), Alfred (assistente).
  Da decidere: **Drive e File** (Stipet, proposto dal proprietario, ricorda «stipetto»: nessun conflitto trovato);
  **Email** (Postello e Letterio, più le proposte nuove legate a chi portava la posta: **Tassis**, da Omodeo Tasso e dalla
  Compagnia dei Corrieri; Omodeo; Cheval, il postino Ferdinand Cheval; Fidippo, da Fidippide); **Telefono** (Drin o Chiara);
  **Voce** (proposta: Tonio, da «tono»). Corrado scartato dal proprietario. Tutti in attesa della verifica TMview/EUIPO.
- **Nomi, aggiornamento**: confermati **Stipet** (Drive e File) e **Chiara** (Telefono; nessun conflitto trovato sul web).
  Email: il proprietario sceglie tra **Omodeo** e **Fidippo** (Tassis scartato perché ricorda le tasse); consigliato Fidippo.
  Da rinominare con la nuova regola (nome di persona che evoca l'azione): Galleria (Fotonda) → proposte **Imma**
  (immagine), Nadar (il fotografo francese), Rita (ritratto); Attività (Spunta) → proposta **Brigida** (sbrigare; Santa
  Brigida è compatrona d'Europa), in alternativa Sbrigo. Nessun conflitto trovato sul web per i nuovi nomi.
- **Voce**: nessun nome a parte (Tonio scartato). Per l'utente è «la voce di Alfred». Resta un APK separato perché è il motore di
  sintesi e di riconoscimento per tutta la suite (dettatura della tastiera, guida di Mappe, lettura ad alta voce in Leggi),
  ma nel cassetto e nelle impostazioni compare come parte di Alfred («Alfred · voce e modelli»).
- **Elenco dei nomi completo (13 novembre, notte)**, da verificare su TMview/EUIPO nelle classi 9 e 42 prima di entrare nel
  codice e nelle icone: Desco (Scrivania), Agenore (Calendario), Brigida (Attività), Scribò (Note), Rubens (Contatti),
  Orazio (Orologio), Stipet (Drive e File), Copisto (Scanner e QR), Tommaso (Leggi e PDF), Ofelia (Office), Ciarly (Chat),
  Bisbi (Messaggi), Chiara (Telefono), Fidippo (Email), Imma (Galleria), Clavio (Password), Pigi (Tastiera), Girolamo
  (Mappe), Pelorus (Browser; riserva Sbircio), Arietta (Meteo), Bonacci (Calcolatrice), Turciman (Traduttore), Alfred
  (assistente, con la sua voce). Usciti: Spunta, Fotonda, Postello, Letterio, Drin, Zonzo.
- **Verifica TMview (il proprietario cerca da Firefox, nome esatto, classi 9 e 42, marchi registrati o in esame)**:
  - **Desco: occupato in Europa.** DESCO è registrato in Polonia (PPO, classi 1, 9, 11, 35, 37, 40, 42) e c'è una
    registrazione internazionale WIPO di ILSA S.p.A. (classi 9, 11, 20, 21); fuori dall'Europa anche Stati Uniti (Desco
    Industries, classe 9), Cina, Corea e Cile. Serve un altro nome per la Scrivania: proposto **Domenico** (da domus, casa).
  - **Domenico, Dome, Nico, Nik**: occupati (ricerca del proprietario). Nuove proposte per la Scrivania: **Benvenuto**,
    **Casimiro** (casa; Kazimierz in Polonia), **Larino** (i Lari, protettori della casa).
- **Tela, 13 novembre**: tavola **BrandNomiApp** (pagina Brand, accanto a «Verifica del nome») con tutti i nomi, l'origine e lo
  stato TMview; per ora in interfaccia e icone restano i nomi dei servizi. Tavola **IconeStili** (pagina Icone, a destra,
  da approvare): disegno 2,15 e tratto 2,35 (prima 1,95 e 2,1), un simbolo per servizio (Scrivania casa, Calendario,
  Attività spunta, Note matita, Contatti rubrica, Orologio sveglia, Drive cartella, Scanner cornice, Leggi libro aperto,
  Office foglio, Chat due fumetti, Messaggi fumetto con puntini, Telefono con onde, Email busta, Galleria, Password chiave,
  Tastiera, Mappe mappa piegata, Browser bussola col nord, Meteo sole e nuvola, Calcolatrice, Traduttore globo, Alfred
  papillon) in cinque stili: Eurise, Eurise a colori, stile iOS, stile Android (a tema), stile /e/OS. Dopo l'approvazione:
  icone adattive degli APK, `EuriseIcons` e temi in «Griglia e icone» (`apps/IconThemes.kt`).
- **Scrivania, nomi**: Benvenuto, Casimiro, Larino da verificare (Domenico e diminutivi occupati).
- **IconeStili, ritocchi del proprietario**: (1) lo stile vale per **tutte** le app, anche esterne e web app: sezione nuova
  con la catena di `IconLoader` (sagoma ufficiale Android 13 → nostro simbolo → sagoma del primo piano → logo staccato dal
  fondo → **nuovo: iniziale del nome** → icona originale rimpicciolita nella forma) mostrata nei cinque stili; (2) gli stili
  iOS, Android e /e/OS usano **la palette del loro sistema** (iOS: colori di sistema con sfumatura; Android: palette Material,
  tono 100 di fondo e 800 per il simbolo; /e/OS: tinte piene vivaci, da confrontare con le icone vere). Il colore di un'app
  esterna si porta al più vicino della palette dello stile. Eurise ed Eurise a colori restano con le tinte della suite.
- **IconeStili, altri ritocchi**: Eurise ed Eurise a colori approvati come disegno, con una **lieve sfumatura nel fondo**
  (blu notte da #2A3860 in alto a sinistra a #18203A; a colori dal tono chiaro schiarito). **Forma a scelta** in «Griglia e
  icone» (cerchio, quadrato arrotondato, squircle, goccia, quadrato), indipendente dallo stile e valida per tutte le app;
  ogni stile parte dalla sua (Eurise, A colori, Android: cerchio; iOS, /e/OS: quadrato arrotondato). In tavola c'è il
  pannello «Griglia e icone» con stile e forma.
- **Sfumatura, corretta dal proprietario**: più evidente e **radiale dalla stellina** («la stella di Eurise rischiara»):
  centro (77, 35) nel riquadro 18–90, raggio 78; blu notte #4A5C8E → #2C3A62 (35 %) → #121A2E nel lato opposto; a colori dal
  tono chiaro schiarito all'82 % fino alla tinta chiara piena. Vale per le icone degli APK e per i temi della Scrivania.
- **Sfumatura, seconda correzione** (la radiale sembrava un bottone in rilievo): fondo **piatto** con sfumatura lineare
  diagonale dal lato della stellina (in alto a destra, #34456F) al lato opposto (#161D33), più un **alone caldo** solo attorno
  alla stellina (radiale, centro 77,35, raggio 24, #F6E2B4 al 30 %; a colori al 55 %).
- **Icone chiare (a colori): approvate.** Icone scure ritoccate: diagonale #3A4D80 → #222D4D (55 %) → #121828; alone dorato
  #E4C27A al 42 % che sfuma (raggio 26). Da riguardare.

## 13 novembre, sera: Android Auto, le sei correzioni in codice (ramo `brand`)
- Codice in `maps/android/…/eurise/car` (`EuriseCarInfo`, `EuriseCarVoice`) e agganci in `maps/eurise_patch.py` (sezione
  «Android Auto, correzioni del proprietario»). Sorgenti di CoMaps letti dallo specchio GitHub (`github.com/comaps/comaps`,
  stesso commit fissato): Codeberg dall'ambiente di Claude risponde 403.
  1. **Apertura diretta**: collegandosi, la mappa passa all'auto da sola (`DisplayManager.changeDisplay(Car)`), senza
     «Continua in auto». Un solo motore disegna una mappa alla volta: il telefono mostra «Continua sul telefono» e la
     riprende con un tocco (poi in auto c'è «Continua in auto»). Le due mappe insieme non si possono avere.
  2. **Microfono di Alfred** sotto la lente: microfono dell'auto (`CarAudioRecord`), fine frase automatica (come
     `Endpoint`), trascrizione con Eurise Voce sul telefono (Whisper, l'audio non esce), via «portami a…», poi la ricerca
     con quelle parole. Permesso del microfono chiesto sul telefono la prima volta. Serve Eurise Voce con il modello.
  3. **Freccia in alto lungo la strada** anche senza guida: in auto «segui» diventa «segui e ruota» (salvo quando è chi
     guida a chiedere il nord in alto), anche a fine guida.
  4. **«Sei su A51 Tangenziale Est»**: strada sotto l'auto trovata come il limite di velocità (nuovo
     `RoutingManager::EuriseRoadAt`, JNI `nativeEuriseRoadAt`). In guida nella bolla dell'arrivo (`setTripText`), senza
     destinazione nel messaggio della mappa. **Km: le mappe di CoMaps non hanno le pietre miliari**; al loro posto, su
     autostrade, superstrade, statali e provinciali, «Soccorsi: 45.46420, 9.19003» (coordinate, che il 112 accetta).
     Il km vero richiede mappe generate da noi con le pietre miliari di OSM: da decidere.
  5. **Meteo senza destinazione**: «il tempo qui» (un punto, stesso interruttore del meteo sul percorso, ogni 15 min o
     10 km); in guida il meteo sul percorso va nella bolla anche in auto (prima girava solo con la guida sul telefono).
     **Traffico: non c'è** (nessuna fonte libera nazionale), la riga non lo inventa.
  6. **Mappa ridotta**: la freccia sta al centro dell'area visibile (CoMaps teneva il centro dello schermo intero) e,
     quando Android Auto riduce la mappa, la vista si ricentra subito (`MyPositionController::SetVisibleViewport`).
     Non ancora: la panoramica del percorso prima di partire (scheda del luogo) non si riadatta all'area ridotta.
- Da provare in auto: tutti e sei; il messaggio senza destinazione dipende da come l'auto mostra `MessageInfo`.
- **Icone, richiesta del proprietario (13 novembre, sera)**: si **conserva il tema «Eurise a colori»** (tavola
  **IconeColori**, pagina Icone): tondo chiaro nella tinta, di sera più scuro, le dodici tinte. Cambia solo il disegno
  interno: i simboli nuovi delle app (scala 2,15, tratto 2,35) con la sfumatura diagonale in una tinta **più viva e più
  contrastata** (di giorno luminosità 0,48→0,31, di sera 0,83→0,70, saturazione aumentata con un tetto), così si stacca dal
  tondo. Nella tavola ci sono anche «prima e ora» su quattro app. Generatore: `tela/gen/colori.py` (fuori dal repo).
  **Papillon di Alfred morbido** in tutte le icone (IconeStili e IconeColori): lo stesso di `EuriseIcons.bowtie` nel
  codice (ali tonde, nodo arrotondato), senza le due pieghe, che da piccolo non si leggono. Da approvare.
- **Ultimo APK: giro 397** (poi giro 404 col semaforo), **Mappe 28** (le sei correzioni di Android Auto). Il giro 397 non cambia l'app rispetto al 365.
  Prima prova di Mappe 28 fallita per l'API dei nomi di CoMaps (`localisation::kDefaultNameIndex`), corretta.
- **Mappe, passo d) percorso (tavola MapPercorso), in codice**: `maps/android/…/eurise/ui/EurisePercorso.kt`, agganciato
  in `RoutingBottomMenuController` e `altitude_chart_panel.xml`. Sotto il percorso calcolato: Auto, Bici, A piedi (il
  tempo sul mezzo scelto), l'impegno della suite con questa destinazione e «Parti entro le…» (10 minuti di margine; se è
  tardi «Parti subito: arrivi alle…»), «Manda l'arrivo», «Salva il luogo», «Avvia la navigazione» grande (il pulsante di
  CoMaps resta nascosto e fa il lavoro), la riga «Percorso calcolato sul telefono». Non ancora: la scheda in alto
  «Casa → Studio Tecnico» (restano punti e barra dei mezzi di CoMaps) e «la sveglia può tenerne conto» (con AlfSveglia).

## 13 novembre, pomeriggio tardi: Android Auto, percorso, mezzi e icone (ramo `brand`) — punto di ripartenza
- Fatto in questa chat: le sei correzioni di Android Auto (Mappe 28, vedi sopra); passo d) percorso (EurisePercorso,
  compilazione Mappe 29); tema «Eurise a colori» conservato con i simboli nuovi (giorno a metà strada, sera approvata);
  papillon di Alfred morbido in tutte le icone; tavole nuove MapMezzi, MapLontano, MapLontanoScelta (da approvare);
  sezione «Cose da fare ancora» in cima a questo file.
- Ultimi APK in `apk-prova`: giro 397, Mappe 29 (pubblicato anche Mappe 29 col passo d): per pubblicare un giro nuovo
  aggiornando la riga «Ultima pubblicazione» in `.github/workflows/apk-prova.yml`).
- Sorgenti di CoMaps: Codeberg dall'ambiente di Claude risponde 403; si leggono dallo specchio
  `https://github.com/comaps/comaps.git` al commit fissato (`git fetch --depth 1 --filter=blob:none` + sparse-checkout).
- Generatori delle tavole (fuori dal repo, in `/home/claude/tela/gen`: icone.py, colori.py, viaggi.py) si perdono con la
  chat: le tavole pubblicate sulla tela restano la fonte.
- Prossimo: approvazione delle tavole dei mezzi e delle icone; Mappe e) guida e f); poi sveglia di Alfred e tastiera.
- **Osservazioni del proprietario (13 novembre, sera) da portare avanti**:
  - Privacy: il «semaforo» passa da 3–4 tacche a **10 tacchette piccole** (regola scritta in CLAUDE.md); ogni fonte di
    dati esterna (orari di Transitous, ecc.) ha indicazioni e semaforo, come nelle tavole dei mezzi. Da applicare alle
    tavole e al codice dove oggi ci sono le tacche (centro privacy, destinazioni del backup, servizi collegati).
  - Soccorsi: le **coordinate ci sono sempre**, anche quando ci sarà il km dalla pietra miliare («km 12,4 · 45.46420,
    9.19003»). Oggi in Mappe 29 compaiono già (su autostrade, superstrade, statali e provinciali); quando arrivano le
    pietre miliari si aggiunge il km accanto, senza toglierle.

## 13 novembre, sera: approvazioni e semaforo della privacy in codice (ramo `brand`)
- **Approvato dal proprietario**: tavole **MapMezzi**, **MapLontano**, **MapLontanoScelta** (mezzi, orari, viaggi lontani);
  tema **«Eurise a colori»** con i simboli nuovi (anche il giorno); **papillon morbido** di Alfred; **icone scure** ritoccate;
  la scala del semaforo, con la correzione qui sotto.
- **Semaforo, correzione del proprietario**: le tacchette riportano la **privacy effettiva dei propri dati**, non il paese.
  Il paese si mostra **a parte, con una sigla** (UE, CH, UK, USA, «tuo» per un server proprio, «vari»), e pesa poco: un servizio
  europeo ha una marcia in più (GDPR), uno americano una in meno (Patriot Act, CLOUD Act, FISA 702).
- **In codice** (`core/designsystem/component/PrivacyMeter.kt`, con i test): `privacyScore(out, where, endToEnd, closed)`.
  Base da ciò che il servizio riceve: niente 10 (solo il telefono arriva a 10), uguale per tutti 8, il minimo senza
  identità 6, contenuti tuoi in chiaro 4, profilazione 1. Cifratura da capo a capo +4; UE e CH +1, USA ed extra UE −1,
  server tuo +3; massimo 9 fuori dal telefono; servizi chiusi al massimo 2. Fasce: verde 8–10, giallo 5–7, rosso 1–4
  (più chiare sul tema Notte). `PrivacyMeter(score, where)` disegna le dieci tacchette e la sigla (UE blu con lettere oro).
- Dove è già: centro privacy (ogni servizio, più Tastiera, Voce, Traduzione, Lettura dei documenti, con una nota sulla
  scala), «Salva in» di File (telefono 10, Murena 5, kDrive 5, Nextcloud e WebDAV 7), Browser (motori: Qwant, Ecosia,
  Startpage 7; Brave e DuckDuckGo 5; Google e Bing 1; AI: Le Chat e Duck.ai 5, ChatGPT, Copilot, Gemini 2; DNS 7;
  protezione Forte 9, Standard 6), ricerca rapida della Tastiera (stessa scala scritta a parte: la tastiera non vede `core`).
- Valori scelti per i servizi del centro privacy: Meteo, Pollini, Meteo sul percorso (Open-Meteo, Svizzera) 7; Allerte
  (MeteoAlarm, UE) 9; Notizie e Oroscopo (siti vari, nulla di tuo) 8; Percorsi (OSRM di FOSSGIS, Germania) 7; Ricerca su
  OpenStreetMap (Photon, Germania) 7; Borsa (Yahoo) e Video (YouTube): servizi chiusi, 2.
- Ancora da fare col semaforo: destinazioni del backup e servizi collegati quando avranno la loro schermata; Password
  (Have I Been Pwned, alias) e Galleria (OpenStreetMap per i luoghi); le tavole sulla tela con le tacche vecchie.
- **Ultimo APK: giro 404** (semaforo della privacy), Mappe 29. Da provare: centro privacy, «Salva in» di File, motori/AI/DNS del Browser, ricerca rapida della Tastiera.
- **Semaforo, aggiunte del proprietario (13 novembre, sera)**:
  - **Claude nel Browser** («tu non ti sei valutato»): tra le AI chiuse, **2 su 10**, come ChatGPT, Copilot e Gemini. Motivo
    scritto nella riga: dall'ottobre 2025 Anthropic addestra sulle chat dei piani personali se non lo si spegne, e allora le
    tiene fino a cinque anni (spento, 30 giorni). Nella Tastiera c'era già a 2.
  - **Rete nascosta**: `privacyScore(…, hiddenIp)`; **VPN +1**, **Advanced Privacy «Nascondi l'indirizzo IP» (Tor) +2**, solo per
    i servizi che ricevono il minimo o nulla di tuo (non per contenuti tuoi né per i servizi chiusi, che riconoscono
    l'account); tetto 9. Le tacchette guadagnate sono più chiare, con «+1 VPN» / «+2 Tor» accanto.
  - Come si capisce (`core/suite/NetworkShield.kt`): la rete attiva della suite ha `TRANSPORT_VPN` (vale per app: se in
    Advanced Privacy la suite ha l'indirizzo vero, non c'è VPN). Advanced Privacy compare ad Android come VPN: se è
    installata (`foundation.e.advancedprivacy`) e nessun'altra app offre una VPN, si conta Tor; altrimenti VPN, e nel centro
    privacy (riga **Rete**) si può dire «È Advanced Privacy» / «È un'altra VPN». Permesso nuovo: `ACCESS_NETWORK_STATE`
    (nessun accesso a Internet in più). «Falsifica la posizione» di Advanced Privacy non entra nel voto (si vede solo
    nel meteo sbagliato).
- **Ultimo APK: giro 407** (Claude nel Browser, VPN e Advanced Privacy nel semaforo), Mappe 29.
- **VPN, correzione del proprietario («non tutte le VPN sono uguali»)**: ogni VPN ha il suo semaforo, perché vede a quali
  siti vai. Catalogo in `core/suite/NetworkShield.kt` (`VpnProvider`, dati del 13 novembre 2026): parte da 5; +1 registri
  verificati da terzi, +1 app aperte, +1 account senza nome, +1 sede in Europa (−1 fuori). **Mullvad 9** (Svezia, app aperte,
  account con un numero), **Proton VPN 8** (Svizzera, verifiche annuali Securitum con rapporto pubblico, app aperte, account con
  email), **NordVPN 5** (Panamá, verifiche Deloitte ma rapporti solo ai clienti, app Android chiusa). Agli altri servizi una
  VPN da 7 in su dà **+2**, le altre **+1**, una sconosciuta **+0**; Tor +2. Quale VPN: Android non lo dice; se sul telefono
  c'è una sola app VPN (Advanced Privacy o del catalogo) è lei, altrimenti la persona la indica nel centro privacy (riga Rete,
  «Quale VPN stai usando?»). Da aggiungere al catalogo quando servono: IVPN, Surfshark, ExpressVPN, Windscribe.
- **Ultimo APK: giro 411** (ogni VPN col suo voto), Mappe 29.

## 13 novembre, sera: Mappe passo e), prima parte · Mappe 30
- **Velocità e limite** (MapVelocita, `EuriseSpeed`): velocità rossa oltre il limite più la tolleranza (Impostazioni ›
  Navigazione: 0, +5 km/h di base, +10%), suono breve, il cartello pulsa e suona quando il limite cambia.
- **Uscita e rotonda viste dal volante** (MapIncrocio, MapRotonda, `EuriseJunctionScene`, `EuriseJunctionView`): scena
  animata sotto le corsie in verticale; la stessa, ferma, nella finestrella della manovra di Android Auto.
- Non ancora (restano nel passo e): «tra 200 m: 70», limite dedotto, velocità e limite senza percorso, scena in
  orizzontale. **Prossimo**: MapSegnalaGuida (sei voci, Annulla 5 s, invio a OSM a fine viaggio), poi MapOrizzontaleGuida.
- **Ultimo APK: giro 411, Mappe 30.**

## Punto di ripartenza (13 novembre, sera tardi)
- **Ramo `brand`. Ultimi APK in apk-prova: giro 411 e Mappe 30.** Il proprietario li prova stasera; gli APK cambiati da ieri
  sera: Eurise (app), Mappe, Browser, Tastiera, Voce, Telefono, Email, Password.
- **Da provare**: semaforo a 10 tacchette con la sigla del paese (centro privacy, «Salva in», Browser › Ricerca e DNS,
  ricerca rapida della Tastiera); riga **Rete** del centro privacy con VPN (Proton, Mullvad, NordVPN) e Advanced Privacy;
  Claude tra le AI del Browser (2/10); Mappe 30: velocità rossa oltre la tolleranza, suono, cartello che pulsa, scena
  dell'uscita e della rotonda (anche nella finestrella di Android Auto).
- **Domande aperte al proprietario**: NordVPN con sede Panamá (5) o olandese (7)? Traduzione (modelli da Google Cloud
  Storage) a 7 o a 2? Borsa e Video (Yahoo, YouTube) accesi di base ma a 2 su 10: restano accesi?
- **Prossimo**: Mappe passo e) seconda parte, **Segnala in guida** (MapSegnalaGuida: sei voci in due gruppi, Annulla 5 s,
  autovelox/limite errato/strada chiusa → nota OSM anonima a fine viaggio dopo un'occhiata; lavori/coda/pericolo sul
  telefono per 2 ore; dal «+» della barra e da «Alfred, autovelox»), poi **MapOrizzontaleGuida** (scena a destra, barra
  Segnala/Sosta/Voce/Insieme/Fine), poi passo f) livelli, segnala, esplora, attività; poi le tavole approvate dei mezzi
  (MapMezzi, MapLontano, MapLontanoScelta: prima la verifica delle fonti) e il tema «Eurise a colori» in codice; poi sveglia
  di Alfred e tastiera.
- Sorgenti di CoMaps dallo specchio GitHub (`github.com/comaps/comaps`, commit in `maps-engine.yml`), Codeberg dà 403.
  `gh release download` non funziona qui (GraphQL): gli APK si scaricano con `gh api …/releases/assets/<id>`.

## 13 novembre, notte: Mappe passo e), seconda parte, Segnala in guida (ramo `brand`) · giro 430, Mappe 31
- **Segnala in guida** (tavole MapSegnalaGuida e MapAutoSegnala, approvate il 13 novembre): dettagli in `maps/EURISE.md`.
  - Telefono: bandierina tonda in guida sopra la lente; foglio con sei voci in due gruppi, un tocco senza conferma,
    «Annulla» per 5 secondi. Autovelox, limite errato, strada chiusa: a fine viaggio l'elenco con la spunta, poi note
    anonime su OpenStreetMap (punto, tipo, direzione, strada). Lavori, coda, pericolo: sul telefono per due ore, con
    l'avviso a chi ripassa nella stessa direzione («Tua segnalazione di 25 min fa: Coda tra 300 m»).
  - Android Auto: bandierina nella fila della guida, griglia di sei voci sopra la mappa, «Annulla» per 5 secondi. Il
    microfono di Alfred in auto (senza guida) capisce «autovelox», «c'è una coda».
  - Alfred sul telefono: «Alfred, autovelox», «c'è una coda», «strada chiusa»… segnano subito in Mappe, senza scheda né
    «Procedo?» (`Grammar` con `Command.Report`, test in `GrammarTest`).
  - Centro privacy: nuovo servizio **Note su OpenStreetMap** (`PrivacyService.MapReports`, OSMF Regno Unito, 6/10), acceso
    di base (ogni invio parte da un tocco), condiviso con Mappe; vale anche per «Segnala qui» fuori guida.
- Da provare: bandierina e foglio in guida, Annulla, elenco di fine viaggio (anche dopo un viaggio in auto, alla
  riapertura), invio delle note, avviso ripassando; in auto la griglia e il messaggio con Annulla; «Alfred, autovelox»
  con Mappe in guida; interruttore nel centro privacy.
- Non ancora: guida in orizzontale (MapOrizzontaleGuida, prossimo passo); segnalazioni brevi disegnate sulla mappa.
- **Domanda del proprietario: la voce di Alfred è da maggiordomo britannico?** Risposta: il carattere sì (testi, battute
  alla Groucho Marx e Woody Allen, una su tre dopo un'azione riuscita, mai alla guida); la voce no: Riccardo (Piper, 19 MB)
  è una voce italiana pacata ma neutra, e tra le voci italiane libere non c'è un timbro da maggiordomo. Proposte: a)
  ritoccare Riccardo (più lento, più grave, pause più lunghe; subito, effetto limitato); b) addestrare una voce Piper
  nostra su registrazioni di un attore con licenza (ore di calcolo fuori da GitHub Actions). **Da scegliere.**

## 13 novembre, notte: correzioni dopo la prova del proprietario (giro 411, Mappe 30) · ramo `brand`
Segnalazioni del proprietario: Mappe non avvia la navigazione dopo aver scelto l'indirizzo (tasti nuovi e vecchi mescolati);
tastiera che dà una lettera per l'altra e spazi dove non servono, e il riquadro delle correzioni che toglie la tastiera;
Browser che non scarica o salva file illeggibili; Office che chiude i documenti appena aperti; dall'icona di Voce non si
arriva alle voci di Alfred.
- **Mappe**: «Avvia la navigazione» (EurisePercorso) e «Parti ora» (EuriseLuogo) chiamano `MwmActivity.onRoutingStart`
  (lo stesso percorso di «Inizia» di CoMaps: punto di partenza, avviso, voce) invece del clic sul pulsante nascosto o di
  `RoutingController.start()`. **Da verificare col proprietario**: cosa succede esattamente al tocco (niente, un
  messaggio, torna alla mappa) e una foto della schermata del percorso, per i tasti «mescolati».
- **Tastiera**: la zona dello spazio sopra la barra (TouchFix) aveva un tetto del 38 % del tasto e cresceva da sola:
  ora 12 % di base, al massimo 20 %, e si riparte da capo (chiave nuova). Lo scarto imparato dei tocchi (TouchOffset)
  ora al massimo un ottavo di tasto (era un quarto), ripartendo da capo. Spento il controllo ortografico di sistema
  della tastiera e tolte le alternative attaccate alle parole scritte (`SuggestionSpan`): erano loro ad aprire il
  riquadro «Sostituisci» che nascondeva la tastiera.
- **Browser**: i download salvano in Download la risposta già ricevuta dal motore (cookie della sessione, `blob:`,
  `data:`, moduli), con nome e tipo mandati dal sito (`Downloads.kt`, test `DownloadsTest`); il gestore dei download di
  Android resta solo come ripiego (Android 9 o risposta senza corpo).
- **Voce**: sotto «Detta» il pulsante «Modelli e voci di Alfred». Strada di oggi: Alfred › impostazioni › «La mia voce» ›
  Scarica.
- **Office**: non corretto. Era già noto (documenti e PDF non si aprono, lavoro dedicato in una chat a parte). Serve il
  registro dell'errore: proposta di aggiungere a Office un «rapporto del problema» (motivo dell'ultima chiusura da
  `ApplicationExitInfo`, da condividere) per capire dove si ferma il motore.

## Punto di ripartenza (13 novembre, notte)
- **Ramo `brand`. Ultimi APK in apk-prova: giro 434 e Mappe 32.** Contengono le correzioni dopo la prova (sezione sopra),
  Segnala in guida (Mappe, Android Auto, Alfred), l'icona delle impostazioni di Alfred e «Modelli e voci di Alfred» in Voce.
- **Da provare per primo**: avvio della navigazione dopo aver scelto l'indirizzo; tastiera (lettere, spazi, niente
  riquadro delle correzioni); download del Browser; Segnala in guida.
- **Metodo nuovo, chiesto dopo la prova del 13 novembre**: prima la stabilità (niente funzioni nuove finché Mappe,
  tastiera, Browser e Office non vanno nell'uso quotidiano); un'app alla volta e giri piccoli con l'elenco di cosa
  provare; ogni strada indicata al proprietario si verifica prima nel codice; «rapporto del problema» nelle app per
  vedere gli errori (Office per primo, in attesa dell'ok del proprietario).
- **Domande aperte**: cosa succede esattamente toccando «Avvia la navigazione» e foto della schermata del percorso;
  rapporto del problema in Office (sì/no); voce di Alfred più «da maggiordomo» (a/b); NordVPN, Traduzione, Borsa e Video.
- Dopo: guida in orizzontale (MapOrizzontaleGuida), tavole dei mezzi, «Eurise a colori», sveglia di Alfred, tastiera.

## 14 novembre, notte: correzioni dopo la prova del giro 434 e di Mappe 32 · ramo `brand`
Esito della prova del proprietario: Mappe in auto va (scelta della strada e guida), ma la mappa era troppo gialla di sera
e alla rotonda (inversione sulla via d'entrata) la scena mostrava l'uscita prima; sul telefono «Avvia la navigazione» è
grigio e nessun tasto del pannello funziona (foto). Tastiera: la usa ancora qualche giorno prima di dire. Browser: il
download va; schede da stringere; password salvate mai compilate; schermo nero e chiusura riportando le password.
Alfred: voci scaricate ma mute, «Ascolta una prova» chiude Voce, non capisce i comandi.
- **Mappe**: `EurisePercorso` non si ridisegnava (Compose saltava `Panel(night)` a parametri uguali: il giro ora è un
  parametro). «Parti ora» avvia la guida con un `post` dopo l'aggiornamento del pannello. Rotonda: `RoundaboutTurn` ricava
  dalla forma del percorso di quanto gira la strada (direzione d'entrata presa alla prima comparsa, ≥ 80 m prima;
  d'uscita nei 25 m dopo); `EuriseJunctionScene.exitAngles` mette l'uscita giusta a quell'angolo, l'inversione sulla via
  d'entrata; senza dati resta il ventaglio della tavola.
- **Giallo in auto**: non è un filtro nostro, è lo stile «auto» di CoMaps di giorno (Android Auto in «Automatico» segue il
  buio dell'auto). **Domanda aperta**: era ancora giorno o già buio? Proposte: sera = Notte dal tramonto (come «Alba e
  tramonto» di CoMaps) e/o stile auto di giorno meno giallo (con tavola, dentro «Eurise a colori»).
- **Voce/Alfred**: sintesi nel processo `:voce`; `generate()` per frase al posto di `generateWithCallback`; keep di
  `kotlin.jvm.functions.Function1`; spia `voices/parla`→`voices/ferma` (`Voices.checkCrash`): voce ferma = «dati mancanti»,
  Alfred usa la voce del telefono; `Speaker` ripete con la voce del telefono una frase non letta. La voce Piper e la
  libreria (1.13.7) sono state provate qui sul computer con sherpa-onnx in Python: l'archivio è sano.
- **Ascolto**: `VoiceContract.KEY_PROMPT`; Alfred manda frasi d'esempio dei comandi e Whisper usa il contesto pieno.
  **Da chiedere**: cosa scrive Alfred sotto «Ho sentito» quando non capisce (per sapere se sbaglia l'ascolto o la grammatica).
- **Browser**: `Logins` dà agli accessi l'origine della pagina aperta e `formActionOrigin("")`; `OnceAnswer` risponde a
  Gecko una sola volta e toglie la bolla quando Gecko chiude la richiesta (sospettato dello schermo nero). Schede in alto
  che si stringono fino all'icona (`TabStrip`). Favicon (`SiteIcons`, estensione 0.3.0): icona dichiarata dalla pagina,
  scaricata dallo stesso sito senza cookie con `GeckoWebExecutor`, 64 px in `files/icone`, rinnovo a 30 giorni; non nelle
  schede private; nei segnalibri solo dei siti già aperti.
- **Richieste nuove**: barra di ricerca del Browser spostabile (in alto/di lato, trascinabile giù col pollice): prima la
  tavola. Office: «rapporto del problema» da confermare.

## 14 novembre, notte: lavoro da solo mentre il proprietario dorme (ramo `brand`) · giro 447, Mappe 35, poi pulizia
Richiesta del proprietario: correggere quanto annotato, finire Mappe, riepilogo, revisione e pulizia di tutto il codice.
Risposte del proprietario nella notte: il giallo in auto era **di notte** (→ tema scuro di notte); Alfred rispondeva
**«Mi scusi?»**; barra del Browser **in alto**, da abbassare con lo scorrimento come nelle altre schermate, **senza tavola**.
- **Mappe**: guida in orizzontale (MapOrizzontaleGuida: barra a sinistra Segnala/Sosta/Voce/Insieme/Fine con i pulsanti di
  CoMaps rimasti nel layout; colonna a destra con cartello, scena, corsie, arrivo; layout nostri in `res/layout-land`,
  `-h400dp-land`, `-w1020dp-land`; `EuriseGuidaOrizzontale.kt`). Android Auto in «Automatico»: notte anche dopo il tramonto
  (patch a `car/util/ThemeUtils`). `TurnGeometry` (ex RoundaboutTurn): angolo vero anche per le uscite (il lato della rampa
  segue la strada). Livelli e fonti (MapLivelli, parte: velocità e limiti, autovelox, meteo sul percorso;
  `EuriseLivelli.kt` sotto i livelli di CoMaps).
- **Icone nuove** (IconeStili/IconeColori): `scripts/icone.py` genera primo piano, fondo, monocromatico e icona adattiva
  di 14 icone (Orologio, File, Scanner, Voce=papillon, Browser, Email, Chat, Messaggi, Telefono, Contatti, Galleria,
  Password, Tastiera, Mappe; prima di Android 8 a tinte piene). Scrivania: `SuiteSymbols` (core/designsystem), tema
  «Eurise» con sfumatura e alone, «Eurise a colori» con il simbolo più vivo (`vividSymbol`).
- **Alfred/Voce**: «Mi scusi?» era Whisper che inventa su audio debole. Voce normalizza il volume (picco 0,9, al massimo
  ×8) e scarta le frasi fatte («Mi scusi?», «Grazie.», «Sottotitoli…» → «non ho sentito»); comandi con il contesto pieno
  e frasi d'esempio.
- **Browser**: Impostazioni › Barra dell'indirizzo: in basso / in alto; in alto si tira giù col pollice e torna su alla
  pagina dopo. `browser-debug.apk` ora è in apk-prova (prima il lavoro falliva e mancava).
- **Revisione del codice** (strumenti scritti per l'occasione, fuori dal repository; detekt non si può eseguire qui):
  116 import non usati, 97 testi mai usati (verificati su tutto il repository), codice morto (SummaryBoard ~400 righe,
  CategoryBar, openWebSearch, saveToPhone, BigButton, PillLabel), `collectAsStateWithLifecycle` al posto di
  `collectAsState` (8 file), un flusso dei Farmaci che si riapriva a ogni ridisegno, `Context.activity()` in un posto solo
  in Mappe. Nessun uso di material-icons, GlobalScope, log di debug. Debito annotato (non toccato di notte, serve la prova
  sul telefono): componenti copiati tra le app (Chip ×12, Card ×11, Pill ×10, SwitchRow ×7, Field ×6) da portare in
  `core/designsystem`; file molto lunghi (LauncherScreen 1734 righe, PasswordApp 1355, DriveRoute 1305) da dividere.

## Punto di ripartenza (14 novembre, mattina)
- **Ramo `brand`. APK in apk-prova: giro 455 e Mappe 39.** Oltre a quanto sopra: stili delle icone iOS, Android, /e/OS e
  forma a scelta (`IconStyles.kt`); Browser che riapre la scheda se il processo della pagina si chiude (`Tab.revive`,
  `coverUntilFirstPaint`: lo schermo nero raro); Mappe, benzinai col prezzo (`EuriseFuelData`, `EuriseFuelActivity`, da
  «Cerca vicino»; servizio «Prezzi dei carburanti» nel centro privacy, spento di base).
- **Da provare**: Mappe sul telefono (Avvia la navigazione, Parti ora), guida in orizzontale, auto di notte, rotonde e
  uscite, Livelli; icone nuove (APK e Scrivania); Alfred (voce, «Mi scusi?»); Browser (password, schermo nero, favicon,
  schede strette, barra in alto); tastiera (il proprietario la sta usando).
- **Domande aperte**: rapporto del problema in Office (sì/no); voce di Alfred più «da maggiordomo» (a/b); NordVPN,
  Traduzione, Borsa e Video; tavola per gli incroci normali (scena come uscite e rotonde?).
- **Prossimo**: sveglia di Alfred (AlfSveglia: voce sul canale della sveglia, catalogo musicale con commenti verificati, app
  di musica scelta e rete di sicurezza), Mappe f) Esplora e il resto di Attività (negozi, officine), mezzi (MapMezzi/MapLontano,
  prima le fonti), componenti comuni in `core/designsystem`, tastiera.

## 14 novembre, mattina: decisioni del proprietario (da fare nella chat nuova)
- **Office, «rapporto del problema»: sì, procedere** (prima la tavola: pulsante che mostra perché l'app si è chiusa
  l'ultima volta e lo fa condividere a chi lo sceglie; niente esce da solo).
- **Prezzi dei carburanti**: la codifica dei file del Ministero (accenti nei nomi) la verifica il proprietario sul telefono.
- **Voce di Alfred: tre opzioni** in Voce: Riccardo com'è, Riccardo ritoccato (più lento e grave, «da maggiordomo»), e la
  possibilità di aggiungere la voce di un attore (voce nostra, scaricabile come le altre).
- **NordVPN**: il servizio è di NordVPN S.A., Panamá (nessun obbligo di conservare dati, fuori dai Five/Nine/Fourteen Eyes);
  il gruppo è Nord Security, Amsterdam (UE, Nine Eyes); lavoro a Vilnius. Nel centro privacy mostrare entrambe le cose
  (sede del servizio Panamá, gruppo nell'UE); valutazione proposta 6 su 10, da confermare.
- **Borsa e Video** (Yahoo, YouTube): restano accesi di base, con l'avviso chiaro della fuga di dati (cosa esce, a chi).
- **Traduzione**: domanda chiarita al proprietario: i modelli si scaricano una volta da un server di Google Cloud Storage (di
  Mozilla), che vede solo l'indirizzo IP; i testi non escono mai. Proposta: 7 su 10 con questa nota. In attesa di risposta.
- **Incroci normali: sì alla tavola** della scena (come uscite e rotonde, con l'angolo vero dalla forma del percorso). Nelle
  impostazioni della guida i finestrini si possono **deselezionare uno per uno** (uscite, rotonde, incroci): l'utente
  sceglie quali vedere.

## 14 novembre, mattina: risposte del proprietario (seconda parte), per la chat nuova
- **Office, rapporto del problema**: ok. **Tre voci di Alfred**: ok; nella chat nuova spiegare al proprietario come si fa
  la voce ritoccata e quella di un attore, e se può farlo anche l'utente da solo (rispondere lì).
- **Regola nuova (in CLAUDE.md)**: tutti i servizi che possono far uscire dati sono **spenti di base**; li accende l'utente,
  in modo facile e visibile, con l'avviso su cosa succede e su come cambia la privacy. Da applicare a **Borsa e Video**
  (oggi accesi di base) e da ricontrollare su tutti i servizi del centro privacy.
- **NordVPN e Traduzione**: il proprietario chiede un **giudizio oggettivo**, non influenzato dalle valutazioni «umane».
  Darlo nella chat nuova con criteri espliciti (chi gestisce il servizio e in che giurisdizione, cosa esce e quante volte,
  chi lo vede, obblighi di conservazione, gruppo societario). Per la Traduzione il proprietario stima 4–5 (esce solo l'IP,
  una volta) e quasi il massimo con VPN o Tor di Murena accesi durante lo scarico (`privacyScore` ha già `hiddenIp`).
- **Incroci**: ok alla tavola con i finestrini deselezionabili.


## 14 novembre, mattina: lavoro della chat nuova (ramo `brand`)
- **Risposte date**: voce ritoccata = Riccardo con frequenza dichiarata più bassa e Piper più svelto (nessun download);
  voce d'attore = allenamento Piper su GPU con contratto: **il proprietario ha detto di lasciar perdere** → in Voce solo
  scaricare o **caricare** altre voci. **Criteri oggettivi di privacy approvati**: VPN da 5, +1 verifica con rapporto
  pubblico (0 se solo ai clienti), +1 app aperte, +1 account senza nome, ±1 secondo dove lavora chi accede ai server
  (non la sede legale) → NordVPN 6 (`operations = "LT"`), Proton 8, Mullvad 9. Servizi: `privacyScore(linkable = true)`
  −1 se chi riceve può collegare l'indirizzo ad altri dati (Google, Microsoft) → Traduzione 6 (Tor 8, NordVPN 7), Voce 6.
- **Servizi spenti di base** (regola del 14 novembre): `PrivacyService` tutti spenti, anche per chi non aveva scelto.
  Avviso comune `ServiceConsentSheet` (core/designsystem: cosa riceve, dove va, chi lo vede, privacy da 10 a N, come
  tornare indietro; per Yahoo e YouTube limiti e alternative), `ServiceGate`/`ServiceOffNotice` nelle schede della
  Scrivania (meteo scheda e riga, notizie, ricette, borsa, oroscopo, video), Meteo (meteo, allerte, pollini), Mappe
  («Accendi e manda» per le note OSM). Controllo dei servizi: il nome del luogo del meteo mandava la posizione **esatta**
  al Geocoder anche a meteo spento (ora arrotondata e solo acceso); User-Agent senza modello del telefono in Traduzione,
  OCR, Chat, Email, meteo della Scrivania; Voce dichiara anche GitHub.
- **Voce**: Riccardo, Riccardo ritoccato (cursori Velocità e Tono, file `voices/stile`), Altre voci (Paola; «Carica una
  voce dal telefono», .zip formato sherpa-onnx in `voices/caricate/`, dati di pronuncia presi da Riccardo se mancano).
  La voce scelta sta in `voices/scelta` (la legge il processo `:voce`).
- **Sveglia di Alfred (AlfSveglia, in codice)**: opzione «Ti sveglia Alfred» nella sveglia, musica in un'app (solo titolo
  e autore), brani del telefono o suoneria. Saluto (ora, meteo già sul telefono, massima, brano) sul canale della sveglia,
  poi la musica; rete di sicurezza 8 s voce / 10 s musica → suoneria. Catalogo, disposizioni e musica di Alfred spostati
  in `core/data/alfred` (li usano Alfred e Orologio). Manca: «classica scaricata» (servono fonti verificate e un servizio
  nel centro privacy).
- **Tavole**: MapIncroci e MapFinestrini (forma approvata, colori rifatti più vivi: da rivedere); OffRapporto e
  OffRapportoVedi **approvate** → Office passa all'altra chat.
- **APK in apk-prova: giro 474 e Mappe 40.**
- **Domanda aperta del proprietario**: unire Alfred ed Eurise AI e uso dell'online con la massima privacy (risposta in chat).

## Punto di ripartenza (14 novembre, tarda mattina) — da fare nella chat nuova
- **Ramo `brand`. APK in apk-prova: giro 474 e Mappe 40.** Attenzione: il giro 474 spegne a chi aggiorna anche i servizi
  che erano accesi (vedi punto 1): correggere per primo, prima che il proprietario lo installi.
1. **Servizi spenti di base, correzioni del proprietario**:
   - L'aggiornamento **non deve spegnere** ciò che l'utente aveva già acceso. Oggi `PrivacyCenter` salva solo le scelte
     esplicite e i vecchi «accesi di base» non sono scritti: al primo avvio dopo l'aggiornamento, se l'app era già
     installata (prima installazione ≠ ultimo aggiornamento, o il file `privacy_center` esiste), scrivere esplicitamente
     acceso per i servizi che lo erano di base (Weather, Pollen, Alerts, News, Markets, Horoscope, Videos, MapReports),
     solo dove non c'è già una scelta. Una volta sola (segno nelle preferenze).
   - **Alla prima installazione**: un popup avverte che ci sono servizi attivabili, spiega cosa comporta ciascuno
     (cosa esce, dove va, semaforo) e permette di accenderli **uno per uno**, subito. Prima la tavola, poi il codice.
2. **Tavole di Mappe**: MapIncroci approvata coi colori nuovi, ma i **palazzi sono troppo accesi**: una via di mezzo
   (pastello meno saturo). **MapFinestrini**: tornare ai **colori della suite** come tutte le altre impostazioni (Perla,
   blu notte, non l'azzurro vivo). Poi il codice di incroci e finestrini.
3. **Alfred unico (approvato tutto)**: Alfred è l'assistente, Eurise AI il motore (APK senza Internet, servizio con
   permesso di firma). Nel campo di Alfred: **Invio** = Alfred sul telefono; **icona AI online** = la domanda a un'AI sul
   web (prima i dati tolti sul telefono, servizio europeo senza registri, semaforo); **icona computer** = il computer
   dell'utente come cervello, via Ponte, cifrato. Ordine: unire, azioni e memoria sul telefono, computer, cloud. Prima le
   tavole (Alfred unico con le tre icone, «da dove risponde» col semaforo, collegamento al computer).
   - **Il PC deve essere acceso?** Sì, acceso o in sospensione con risveglio dalla rete (Wake-on-LAN, dalla stessa rete
     o dal Ponte); spento, l'icona computer è grigia con «Computer spento» e Alfred propone il telefono o l'online.
     Alternativa per chi vuole il cervello sempre pronto: un piccolo computer di casa sempre acceso. Da discutere.
4. Office: lo segue un'altra chat (le tavole OffRapporto e OffRapportoVedi sono approvate).

## 14 novembre, tarda mattina: chat nuova (ramo `brand`)
- **Servizi spenti di base, correzione**: `PrivacyCenter.keepOldChoices` — al primo uso, se l'app era già installata
  (installazione ≠ ultimo aggiornamento), scrive «acceso» per i servizi accesi di base fino al giro 474 (Weather, Pollen,
  Alerts, News, Markets, Horoscope, Videos, MapReports), solo dove non c'è una scelta; una volta sola (`old_defaults_kept`).
  Caso limite accettato: chi ha installato una versione nuova, non l'ha mai aperta e poi aggiorna, ritrova i vecchi accesi
  e non vede l'elenco del primo avvio. `welcomePending()`/`welcomeDone()`: il segno per l'elenco del primo avvio.
- **Tavola PrivPrimoAvvio** (pagina Privacy, **da approvare**): foglio «Tutto resta sul telefono» alla prima installazione;
  servizi a gruppi (Scrivania e meteo, Mappe, servizi chiusi in fondo), ognuno con cosa esce, semaforo e paese; toccando
  si apre la spiegazione con «Accendi»; «Fatto · N servizi accesi» e «Lascia tutto spento». Il codice dopo l'approvazione.
- **Mappe, tavole**: MapIncroci con palazzi a metà (#E4BBA0, #E4CC90, #ACD3BE, #C1B5DA); MapFinestrini nei colori della
  suite. **In codice** (prima dell'approvazione dei colori, forma già approvata): `EuriseJunctionScene` Kind.TURN
  (`drawTurn`, angolo da `TurnGeometry.simple`, 150 m in città / 250 fuori), impostazioni in Navigazione › Finestrini della
  guida (`eurise_window_exit|roundabout|turn|timing|arrows`, patch di `prefs_navigation.xml`, categoria annidata: da
  controllare sul telefono), tenere premuto il finestrino → «Non mostrare più…». Valgono anche in Android Auto.
- **APK in apk-prova: giro 483 e Mappe 41.**
- **Alfred unico, tavole** (pagina AI, **da approvare**): AlfUnico (campo: Invio = telefono, globo = AI online, computer
  con la luna se dorme; consiglio di Alfred quando il telefono non basta), AlfDove (da dove risponde: telefono 10, computer
  9 «tuo», AI online 7 CH; cosa esce dopo aver tolto i dati, con segnaposto [PERSONA 1]…; «Quando il telefono non basta:
  me lo chiede»; AI online proposta: Lumo di Proton, alternativa Mistral — **verificare che Lumo abbia un'API** prima del
  codice), AlfComputer (collegamento via Ponte, modello scelto sulla scheda video, risveglio in casa sì, fuori casa solo
  con un apparecchio sempre acceso, rimettilo a dormire dopo 20 min, spento = icona grigia, computer piccolo sempre pronto).

## 14 novembre, pomeriggio (stessa chat)
- **PrivPrimoAvvio approvata e in codice**: `core/designsystem/.../ServicesWelcome.kt`, messo in MainActivity e in
  LauncherActivity; compare se `PrivacyCenter.welcomePending()`; «Fatto», «Lascia tutto spento» e lo scorrimento giù
  chiudono e segnano `welcomeDone`. Le righe mostrano nome e semaforo; tocco o interruttore aprono la spiegazione con «Accendi».
- **MapFinestrini approvata** (colori della suite). **MapIncroci rifatta, da approvare**: prospettiva (mezzeria e fascia
  blu che si stringono, frecce schiacciate, vie laterali verso punti di fuga laterali), prato verde tenue, palazzi tenui
  con il lato in ombra, alberelli, cielo dal meteo della guida (Tweak «meteo»: Sereno, Nuvoloso, Pioggia, Sera, Notte,
  colori dagli sfondi della Scrivania), cartello di Via Roma più grande che pulsa (scala 1→1,16) e lampeggia in verde.
  Asfalto invariato (approvato). Dopo l'approvazione: portare in `EuriseJunctionScene.drawTurn` (oggi è la versione piatta).
- **Alfred**: AI online proposta ora **Euria di Infomaniak** (API compatibile OpenAI, CH, non conserva le richieste);
  Lumo non ha ancora un'API ufficiale; Mistral alternativa. Nodo da decidere col proprietario: l'API di Infomaniak va con
  una chiave, quindi «due tocchi» solo con un conto di Eurise e un piccolo inoltro (o la chiave dell'utente, che la
  regola esclude). AlfComputer: opzione «Sveglialo fuori casa, col router» con guida in 4 passi (pagina del router,
  «Wake on LAN», consenti da fuori senza aprire porte, prova coi dati mobili).
- **APK in apk-prova: giro 489 e Mappe 41** (foglio del primo avvio).
- **Paesaggio della guida, tavole da approvare** (pagina Mappe): MapCieli (7 tempi × giorno/sera/notte, 4 stagioni, feste:
  Natale, Capodanno, festa nazionale, Halloween; i tuoi giorni: compleanno, anniversario; impostazioni «Cielo e stagioni»
  con 4 interruttori). Un solo motore di disegno (`scene()` nello script delle tavole MapCieli, MapIncroci, MapGuida: da
  portare in Java come `EuriseLandscape` usato da `EuriseJunctionScene` e dal cielo della guida). MapIncroci e MapGuida
  hanno le Tweaks tempo, momento, stagione, festa.
- **MapCieli approvata** (14 novembre, pomeriggio) con: precipitazioni su cielo e prato, **mai sulla strada** (clip
  della strada nel finestrino; nella guida solo nel cielo e sulle colline); pioggia, neve e grandine cadono; nuvole che
  scorrono piano (più veloci se il meteo segnala vento, Tweak «vento»); lampo ogni tanto nel temporale; «I tuoi giorni»
  acceso di base. Da portare in codice: `EuriseLandscape` (Java, in Mappe) per finestrino e cielo della guida.
- **AI online, confronto in corso**: Lumo (API in uscita, accesso anticipato; cifratura zero-access, nessun registro),
  Euria/Infomaniak (API con chiave e Product ID, richieste non registrate, CH; polemica 2025 sulla legge svizzera di
  sorveglianza), Mistral (API UE, 30 giorni di conservazione contro gli abusi salvo ZDR su richiesta, Large 4 a 38
  sull'indice di Artificial Analysis). Proposta: scelta fra tutte e tre col conto Eurise e l'inoltro; Lumo quando l'API
  è pubblica. Decisione del proprietario in sospeso.
- **Alfred, AI online decisa (14 novembre)**: niente conto Eurise né inoltro. Il globo apre la **finestra AI** di Eurise
  (WebView dell'app principale, base `WebPopupActivity`) sul servizio preferito col **suo account**: domanda già ripulita e
  inserita nel campo da uno script, Invio all'utente, «Porta ad Alfred» per riprendere la risposta (poi in automatico, servizio
  per servizio); ripiego: testo copiato e avviso. Servizi: Lumo (8), Euria (7), Le Chat (6, avviso sull'addestramento acceso di
  base), «Aggiungi» da app (condivisione testo) o da indirizzo web; servizi chiusi in fondo. Google non permette l'accesso dentro
  le WebView: chi usa Google per Le Chat entra con l'email o apre nel browser.
- **Tavole nuove da approvare (pagina AI)**: AlfUnico (destrimano) e AlfUnicoMancino: tre tasti larghi 68 px, PC · online
  (col preferito e la stellina) · Invio sotto il pollice; AlfScegli (pressione lunga sul globo), AlfFinestra, AlfRisposta.
  AlfDove aggiornata (Lumo preferito). **Regola d'ergonomia** aggiunta in CLAUDE.md.

## Punto di ripartenza (14 novembre, sera)
- **APK in apk-prova: giro 516 e Mappe 42.** Ramo `brand`. Tela «Icone della suite»: pagine AI, Privacy, Mappe.
- **In codice oggi**: servizi spenti di base con la correzione per chi aggiorna (`PrivacyCenter.keepOldChoices`); foglio del
  primo avvio (`ServicesWelcome`); Alfred con i tre tasti (`online/OnlineViews.AskBox`), «Chiedi a…» (`ChooseView`), finestra
  AI (`online/AiWindowActivity`), ripulitura dei dati (`online/Redactor`, con test), risposta che torna (`AnswerView`),
  servizio `PrivacyService.AiOnline` spento di base; Mappe: incroci (`EuriseJunctionScene` Kind.TURN, prospettiva),
  finestrini e «Cielo e stagioni» nelle impostazioni, paesaggio (`EuriseLandscape`).
- **Da provare sul telefono** (dire al proprietario cosa guardare): lo script che scrive la domanda in Lumo, Euria, Le Chat
  e «Porta ad Alfred» (selettori generici: se non trova, appunti e avviso); la categoria annidata nelle impostazioni di
  Navigazione; i colori del paesaggio la sera e con la pioggia.
- **Non ancora fatto**:
  1. «I tuoi giorni» (compleanni e anniversari dal Calendario) nel paesaggio: serve un contratto con l'app principale
     (come il meteo del percorso); palloncini e cuoricini sono nella tavola MapCieli.
  2. Il cielo nella **schermata di guida** (tavola MapGuida): la mappa in 3D la disegna il motore di CoMaps (C++); serve
     decidere col proprietario se sovrapporre una fascia di cielo in alto (semplice, copre un po' di mappa lontana) o
     cambiare il colore di sfondo del motore (più pulito, lavoro in `drape_frontend`).
  3. Il PC come cervello (tavola AlfComputer): per ora il tasto dice che arriva col Ponte.
  4. Lumo con l'API ufficiale quando esce; «usa il tuo account» resta la via della finestra AI.
- **Prossimo passo proposto**: prova sul telefono del giro 516, poi la decisione sul cielo della schermata di guida.

## 14 novembre, sera: suonerie per persona e per app, sfondo sul blocco – tavole da approvare (ramo `brand`)
- Richiesta del proprietario: suonerie belle e libere, anche musiche famose se possibile; personalizzare chiamate, chat ed
  email per app e per persona; lo sfondo della Scrivania anche sulla schermata di blocco.
- **Tavole** (pagina «Suonerie e sfondo»): SuoSuonerie (Chiamate, Messaggi, Email, Altro; suonerie Eurise originali nell'APK,
  le altre 24 a richiesta; grandi classici con registrazioni libere a richiesta; una canzone dal telefono), SuoTaglia (pezzo
  della canzone: «Trova il ritornello», durata 10/16/30 s o libera, entra piano, ricomincia senza stacco; il pezzo va nella
  cartella Suonerie, l'originale non si tocca), SuoRegole (persona > app > generale; WhatsApp e Telegram «suona Eurise»),
  SfoBlocco (solo Scrivania / anche il blocco / uno diverso; un po' più scuro; segue momento, meteo e feste).
- **Musica famosa**: le canzoni sotto diritti non si possono mettere nella suite né scaricare da noi; si usano i brani che
  l'utente ha sul telefono (SuoTaglia). I classici sì, ma servono **registrazioni** libere (pubblico dominio o CC0, es.
  Musopen), non solo composizioni libere: verificare la licenza di ogni file prima di pubblicarlo.
- **Come si fa in codice** (dopo l'approvazione):
  - Chiamate per persona: `ContactsContract.Contacts.CUSTOM_RINGTONE` sul contatto (vale con ogni app Telefono); Eurise
    Telefono la legge già dal sistema. Messaggi, Email, Chat di Eurise: canale di notifica per persona (o suono scelto al
    momento) nelle nostre app.
  - App esterne (WhatsApp, Telegram…): Android non permette di cambiare il suono di un'altra app. Eurise ha già l'ascolto
    delle notifiche: toglie il suono del canale dell'app (l'utente lo fa una volta da «Togli il suono di…», che apre le
    impostazioni del canale) e suona al posto suo, riconoscendo la persona dal mittente della notifica. Rispettare sempre
    modalità silenziosa, vibrazione e Non disturbare (`NotificationListenerService.getCurrentInterruptionFilter`), con
    eccezione per le persone scelte («suona anche col Non disturbare», solo se l'utente lo accende).
  - Leggerezza: nell'APK solo poche suonerie piccole (Opus/OGG); il resto a richiesta, come gli altri contenuti pesanti.
  - Sfondo sul blocco: `WallpaperManager.setBitmap(…, FLAG_LOCK)` (permesso `SET_WALLPAPER`, normale) con la scena di
    `home/Wallpaper.kt` disegnata su bitmap alla misura dello schermo; si ridisegna solo quando cambia la scena (momento,
    meteo, festa), con WorkManager, niente servizi. Alcune ROM ignorano lo sfondo di blocco di terze parti: da provare sul
    telefono del proprietario.

## 14 novembre, sera: «I tuoi giorni» nel paesaggio (ramo `brand`, forma già approvata in MapCieli)
- Contratto `core/suite/YourDaysContract` e fornitore `app/.../hub/YourDaysProvider` (`${applicationId}.yourdays`, permesso
  della suite): risponde solo col tipo di giorno di oggi (0 niente, 1 compleanno, 2 anniversario), dalle Date importanti
  segnate come «mie»; il compleanno ha la precedenza. Nessun nome, nessuna data, niente rete.
- Mappe: `EuriseYourDays` (una domanda al giorno, fuori dal thread principale; senza l'app Eurise è un giorno qualsiasi);
  `EuriseLandscape.Festa` ha COMPLEANNO (tre palloncini legati al primo albero) e ANNIVERSARIO (sei cuoricini nel cielo),
  che passano davanti alle feste. Interruttore «I tuoi giorni» in Navigazione › Cielo e stagioni (acceso di base: nulla esce).
- Da provare: segnare il proprio compleanno di oggi in Calendario › Date importanti e aprire un incrocio in guida.

## 14 novembre, sera: suonerie e sfondo di blocco in codice (ramo `brand`)
- **Approvate dal proprietario** le tavole SuoSuonerie, SuoTaglia, SuoRegole, SfoBlocco («Ok, procedi»).
- **Dove**: Scrivania › Griglia e icone › «Suoni» e «Sfondo · Anche sulla schermata di blocco».
- **Suoni** (`feature/launcher/.../sounds/`): `SoundLibrary` (suoni nell'APK in `assets/sounds`, pacchetto da
  `releases/download/suoni/suoni.zip`, copia in Ringtones/Eurise via MediaStore, suoneria di sistema con WRITE_SETTINGS,
  `CUSTOM_RINGTONE` del contatto con WRITE_CONTACTS), `SoundRules` (`SoundDecider` puro con test, `SoundStore`),
  `SoundPlayer`/`SoundRouter` (dall'ascolto delle notifiche; suona solo se il canale dell'app è senza suono, letto da
  `Ranking.channel`; segna in `app_sounds` chi suona ancora da sola per il tasto «Togli il suono di…»), `AudioCut` (MediaCodec,
  AAC in `files/sounds/mine`), `Chorus` (ritornello stimato da volume e passaggi per lo zero, con test), schermate
  `SoundsScreen`, `CutScreen`, `RulesScreen`.
- **Suoni sintetizzati**: `scripts/suoni.py` (numpy + ffmpeg/libvorbis, CC0): 8 nell'APK (alba, vetro, campanelle, gocce,
  bolla, campanella, avviso, lieve; 260 KB) e 13 nel pacchetto (altri 7 originali e 6 classici: Per Elisa, La primavera,
  Il mattino, Piccola serenata notturna, Inno alla gioia, Gymnopédie n. 1). Il workflow `suoni.yml` rigenera e pubblica il
  pacchetto quando cambia lo script; i file dell'APK vanno ricopiati a mano (`python3 scripts/suoni.py out` → `out/apk`).
  `assets/sounds/pack.txt` è l'indice del pacchetto (per mostrare i classici prima di scaricarli).
- **Sfondo sul blocco** (`home/LockWallpaper.kt`, `LockWallpaperScreen.kt`): `drawScene` estratta da `SceneBackground`;
  disegno su bitmap con `CanvasDrawScope`, `WallpaperManager.setBitmap(FLAG_LOCK)` solo quando cambia la scena (hash), dalla
  Scrivania e da `LockWallpaperWorker` ogni ora (solo se «Segue momento, meteo e feste»); «Uno diverso»: scena scelta o foto;
  «Solo la Scrivania» rimette lo sfondo di sistema (`clear(FLAG_LOCK)`).
- **Da guardare sul telefono**: qualità delle suonerie; che WhatsApp con il suono del canale tolto suoni con Eurise; suoneria
  per persona con Eurise Telefono; sfondo del blocco (alcune ROM ignorano il FLAG_LOCK di terze parti).

## 14 novembre, sera: prova di Mappe 42 (ramo `brand`)
- **Navigazione dal telefono**: col giro nuovo reinstallato parte (prima era installato un APK vecchio). Corretto anche
  «Indicazioni» con un percorso già aperto: ora chiude la scheda del luogo come CoMaps (restava sopra il pannello).
- **Finestrino, dalle foto del proprietario**: in orizzontale la striscia vuota a sinistra dell'intestazione era lo spazio
  di CoMaps per fotocamera e barre (pensato per i riquadri a sinistra): nella colonna a destra niente spazio a sinistra,
  margine destro della colonna con le barre. Cartello della via: senza la sigla tra parentesi (`signName`) e sempre dentro
  il finestrino (`sVisLeft/sVisRight` da `draw`). In verticale 8 dp sotto la riga del meteo.
- **Da fare**: colori e interfaccia della guida nello stile della suite (detto dal proprietario: tavola prima); posizione
  del finestrino da rivedere con lui dopo questa prova; prova in auto.

## 14 novembre, sera: correzioni dopo la prova di Alfred, bolla Documenti, icona di Office (ramo `brand`) · giro 529
- **Alfred**: non parla più all'apertura né quando gli si scrive (parla solo se gli si è parlato, `voiceTurn`). Le richieste
  libere non vanno più al prototipo di Eurise AI (l'APK non legge `EXTRA_TEXT`: «non succedeva niente»): il pulsante
  principale della scheda è «Chiedi a <preferito>» (finestra AI, ripulita; prima volta: spiegazione del centro privacy),
  accanto «Cerca sul web». Quando Eurise AI avrà il servizio con la risposta, la scheda tornerà a chiederla prima al telefono.
- **Finestra AI e riquadro web**: la WebView ora è a tutta altezza (`MATCH_PARENT`); con la misura di AndroidView («quanto il
  contenuto») Lumo restava tagliato in alto e bianco, Euria solo lo sfondo celeste. Da riprovare sul telefono.
- **Bolla Documenti**: Office apre Eurise Office (`eu.eurise.office`, anche `.debug`) prima delle altre suite; Lettore PDF,
  con Eurise Office installato, apre «Apri da…» di Eurise File (solo PDF) e passa il file a Eurise Office (Annota, Pagine,
  Firma); senza Eurise Office restano le app di prima.
- **Icona di Office, tavola OfficeIcona** (pagina Icone, **da approvare**): A Documento e tabella, B Documento con grafico,
  C Pila a quadretti; tinta rosa borgogna. Dopo la scelta: `EuriseIcons.office`, `SuiteSymbols.office`, voce in
  `scripts/icone.py` e icona dell'APK di Office (`eurise_patch.py`).
- **Suonerie e sfondo di blocco**: compilati (correzioni: apostrofi nelle stringhe, ordine dei parametri del selettore).
- **APK in apk-prova: giro 529** (Mappe 45 dall'altra chat).
- **Tavole nuove, da approvare** (pagina Mappe, fila «Mappe in guida nello stile della suite»): MapGuidaVertA (finestrino a
  tutta larghezza sotto intestazione e meteo), MapGuidaVertB (finestrino dentro la scheda della manovra), MapGuidaOrizA
  (colonna a destra con finestrino alto), MapGuidaOrizB (finestrino grande in alto al centro, colonna stretta),
  MapCieloMotore. In tutte: barra di avanzamento del finestrino orizzontale in basso (non più verticale, sembrava una
  barra di scorrimento), arrivo e comandi (Segnala, Sosta, Voce, Insieme, Fine) in una scheda satinata, percorso blu notte.
- **Cielo nella schermata di guida: deciso dal proprietario «quello con la resa migliore» → dentro il motore** (colore
  di sfondo e foschia all'orizzonte in `drape_frontend` di CoMaps, palazzi 3D davanti al cielo), non la fascia sopra.
- **Decisioni del proprietario (14 novembre, sera)**: verticale **B approvata** (finestrino dentro la scheda della
  manovra); orizzontale **A approvata** con l'opzione specchiata (tavola MapGuidaOrizA2: colonna a sinistra, barra dei
  comandi a destra; di base segue l'impostazione «mano», si cambia nelle impostazioni). La foschia del cielo nel motore
  non convince: tre alternative da approvare (MapCieloColline, MapCieloSagome, MapCieloCurvo).

## 14 novembre, sera tardi: guida nello stile della suite in codice (ramo `brand`) · Mappe 46
- **Cielo approvato: colline lontane** (tavola MapCieloColline): la mappa in prospettiva finisce su un profilo di colline col
  colore della stagione, taglio netto, niente foschia. Specchiata dell'orizzontale approvata.
- **In codice (Mappe 46)**: layout nostri `maps/android/…/res/layout/layout_nav_top.xml` (scheda unica `eurise_guide_card`
  nella tinta della strada, `EuriseGuide.tint` la colora; finestrino dentro, 196 dp) e `layout/layout_nav.xml` (menu di
  CoMaps nascosto, `eurise_guida_card` in Compose: arrivo, strada fatta, Segnala · Sosta · Voce · Insieme · Fine, da
  `EuriseGuidaOrizzontale.attachCard`); pulsanti della mappa in guida 156 dp più su. Tolte da `eurise_patch.py` le aggiunte
  al layout verticale di CoMaps (ora è nostro) e la bandierina in guida. Orizzontale: finestrino 170 dp, meteo nella
  colonna; `applySide` con l'impostazione «Comandi della guida a destra» (`eurise_guide_right`, accesa di base: barra a
  destra, colonna a sinistra); margini della colonna con fotocamera e barre su tutti e due i lati. Barretta del finestrino
  orizzontale in basso, si riempie avvicinandosi.
- **Da provare sul telefono**: scheda della manovra che si allunga col finestrino e torna corta; tinta per tipo di strada;
  scheda in basso (Voce, Sosta, Insieme, Fine fanno la cosa giusta); pulsanti della mappa non coperti; in orizzontale la
  barra a destra e la colonna a sinistra, e spegnendo l'impostazione il contrario (dopo aver rifatto partire la guida).
- **Cielo nel motore, analisi** (`libs/geometry/screenbase.cpp` di CoMaps): FOV 60°, angolo in auto 53° (`kCarPerspectiveAngle`,
  massimo 55°): il bordo alto dello schermo guarda a 83°, l'orizzonte (90°) non si vede mai. Per il cielo con le colline:
  (1) alzare l'angolo in guida a circa 66° (più tessere lontane da chiedere: provare il peso su CPU e batteria), (2) in
  `FrontendRenderer::RenderScene` prima di `Render2dLayer` disegnare un quad a schermo sopra la linea d'orizzonte (calcolata
  dalla matrice di prospettiva) con il gradiente del cielo dal meteo e le colline della stagione (stessi colori di
  `EuriseLandscape`), passati da Java al motore con un messaggio nuovo (come il colore di sfondo, `SetClearColor`/
  `RefreshBgColor`). Alternativa più leggera da discutere: non cambiare l'angolo e disegnare cielo e colline in una fascia
  sopra la mappa solo in guida (è la «fascia» scartata per la resa).
- **Prossimo passo**: prova di Mappe 46; poi il cielo nel motore (lavoro lungo, meglio in una chat nuova).

## Punto di ripartenza (14 novembre, sera tardi)
- Ramo `brand`. APK in apk-prova: Mappe 46 con la guida nuova (il giro dell'app principale lo pubblica l'altra chat).
- Tela «Icone della suite», pagina Mappe: fila «Mappe in guida nello stile della suite» (VertB, OrizA approvate; OrizA2
  approvata come opzione; MapCieloColline approvata; le altre restano come confronto).
- Lavori aperti: cielo nel motore (sopra), «I tuoi giorni» da provare, PC come cervello di Alfred (col Ponte), suonerie
  (l'altra chat), Office (l'altra chat).
- **Giro 539** (mandato in chat come `Eurise-giro539.apk`): «Domande libere subito online» nelle disposizioni di Alfred
  (`AlfredPrefs.freeOnline`, acceso di base): la domanda libera apre subito il servizio preferito, senza scheda; la prima
  volta resta la spiegazione del centro privacy. Icona di Office B in codice (bolla, icone a tema, APK di Office via
  `eurise_patch.py`); l'APK di Office con l'icona nuova è in compilazione (lavoro lungo del motore).
- **Regola fissa nuova** (CLAUDE.md, «APK in chat»): ogni aggiornamento si consegna con gli APK mandati in chat.
- **Eurise Office 44** (con l'icona B) mandato in chat come `Eurise-Office-44.apk`: da guardare l'icona nel cassetto (se resta
  quella di Collabora, il manifest non è stato cambiato da `eurise_patch.py`: controllare l'avviso nel registro di office-app).
- **Prossima tappa proposta per questa linea di lavoro** (Mappe la segue l'altra chat): la **Tastiera**, lavoro principale dopo
  Mappe; prima le prove del proprietario su giro 539 e Office 44. Restano di Alfred: sveglia (AlfSveglia), voce in Mappe
  (AlfMappe), voce più «da maggiordomo», il PC come cervello.

## 14 novembre, notte: cielo e colline nel motore della mappa (ramo `brand`) · Mappe 47
- **APK**: Mappe 47 in apk-prova (con il giro 543) e mandato in chat come `Eurise-Mappe-47.apk`. Esito della prova di Mappe 46
  ancora da ricevere dal proprietario.
- **Fatto in codice** (tavola MapCieloColline approvata): dettagli in `maps/EURISE.md`, «Cielo e colline in guida».
- **Correzione dell'analisi di ieri**: alzare l'angolo a 66° non basta e anzi rompe la vista, perché CoMaps calcola la
  grandezza del piano della mappa in modo che il bordo lontano tocchi sempre il bordo alto dello schermo (oltre 60° la
  formula diverge). La via giusta: angolo più alto (70°/71°) **e** piano fermo alla grandezza di oggi. Così niente tessere
  in più (né CPU né batteria), la strada vicino all'auto resta uguale, e il bordo scende al 27% dello schermo.
- **Da provare sul telefono**: in guida, sotto la scheda della manovra, cielo e colline al posto della mappa lontana; che
  non ci siano strisce vuote ai lati in alto; che il colore cambi la sera e col meteo; in orizzontale; con l'interruttore
  «Cielo e colline sopra la mappa» spento torna la vista di prima. In Android Auto il cielo c'è anche lì (l'immagine è
  fatta sulla misura del telefono: sole e nuvole possono sembrare un po' schiacciati).
- **Da guardare**: le scritte lontane possono comparire sopra le colline; il cielo è fermo (le nuvole non scorrono).

## 14 novembre, notte: Alfred più rapido e tavole di «Alfred risponde dal telefono» (ramo `brand`) · giro 543
- **Domande libere**: con «Domande libere subito online» acceso vanno dritte al servizio preferito, senza messaggio intermedio
  (la prima volta resta la spiegazione del centro privacy, che è il permesso dell'utente).
- **Trascrizione più rapida** (lentezza segnalata dal proprietario): Voce ricaricava il modello a ogni frase (Alfred si
  scollegava) e usava Small se scaricato, con la finestra intera di 30 s. Ora: Alfred si collega a Voce appena ascolta e resta
  collegato finché il pannello è aperto (`Ear.connect`/`close`), Voce carica il modello in `onCreate` mentre si parla,
  per i comandi usa il modello più veloce installato (`Model.forCommands`, Base) e il contesto di metà finestra
  (`Chunker.commandCtx`, 768); fine frase dopo 700 ms di pausa (`Endpoint`, test aggiornato). APK: Eurise e Voce 543.
- **Tavole nuove (pagina AI, da approvare)**: AlfTelefono (risposta di Eurise AI dal telefono che si scrive mentre pensa,
  azione utile dalla risposta, «Chiedi a Lumo» a un tocco), AlfCapisce (frase libera con più azioni, «Fai tutto», memoria
  per «Marco» e «dopo pranzo»), AlfCervello (chi risponde: prima il telefono / subito online / solo telefono; cervello
  Rapido circa 0,8 GB o Completo circa 2,5 GB, tempi misurati sul telefono; «Alfred ricorda» con le voci cancellabili).
  Dopo l'approvazione: servizio di Eurise AI con permesso di firma (risposta in streaming, scelta tra le azioni come
  funzioni), scarico del modello (scegliere i modelli liberi e misurarli: l'ultima misura era 7,4 token/s in scrittura su
  Fairphone 6), memoria locale nel backup cifrato e nel centro privacy.

## 14 novembre, notte: Mail e Chat da lavoro (richiesta del proprietario, solo tavole e documento)
- **Richiesta**: Chat e Mail come strumenti di lavoro e collaborazione. Chat con chiamate e videochiamate, a due e di gruppo,
  e gruppi di lavoro con strumenti condivisi (note, calendario, cose da fare, documenti, immagini, mail) a un tocco. Email
  professionale ma svecchiata, più smart e collaborativa. Inoltre una guida per KMail e le alternative per un servizio di posta nostro.
- **Tavole nuove, da approvare** (tela, pagina «Chat ed Email»): fila «Chat al lavoro» con ChatLavoro (gruppo di lavoro con
  le sei schede e la riunione dal calendario), ChatVideo (schermo condiviso; «Mentre parlate» propone attività, eventi e note
  dalla trascrizione sul telefono) e ChatCondividi (il + della suite; un documento «Insieme» o in copia). Fila «Email da
  lavoro» con MailSmart (Per te, Aspetti, Squadra; il punto del mattino; risposte in un tocco), MailInsieme (commenti della
  squadra che il cliente non vede, Assegna, Rispondo io, Bozza insieme) e MailScriviLavoro (orari liberi, link che scade,
  promemoria se non risponde, invio all'ora giusta, tono e modelli).
- **Documento** «Mail e Chat da lavoro · proposta, guida KMail, posta nostra»: https://claude.ai/artifact/F7uLSEo2KPWyaYBFtNCWJe
  Contiene il funzionamento tecnico (MatrixRTC con LiveKit per le chiamate di gruppo; i commenti della squadra in una stanza Chat
  legata alla mail dal Message-ID), la guida KMail (pacchetto del sistema, non il Flatpak di Kontact; IMAP; Inviati e Bozze
  sul server; DAV; OpenPGP e Autocrypt), le strade per la posta (Migadu Micro 19 $/anno, Purelymail 10 $/anno, mailbox.org,
  server Eurise con Stalwart + Continuwuity + LiveKit su un VPS, gratis con Cloudflare + Brevo) e l'ordine dei lavori in 7 passi.
- **Decisioni del proprietario**: approvare le tavole; dove stanno gli strumenti del gruppo (cloud del gruppo o server
  Eurise); fornitore della posta o server nostro; il dominio.
- Nessun codice in questo giro (prima le anteprime). Il primo passo dopo l'approvazione: le viste e i promemoria di Email,
  che stanno tutti sul telefono.

## 15 novembre: «Alfred non capisce» (prova del proprietario) · giro 548
- Segnalato: apriva Lumo anche per «scrivi una nota», «chiama x», «aggiungi al calendario»; il 90 % delle volte capiva una
  cosa per un'altra; «un assistente a cui serve un assistente».
- Cause: grammatica con regole ancorate e poche forme (niente «aggiungi al calendario», «scrivi una nota» senza testo non
  passava); con «Domande libere subito online» tutto ciò che non passava finiva su Lumo; Voce spostata su Base (giro 543)
  sbagliava di più.
- Fatto: regole più larghe (CALENDAR, NOTE anche vuota, punteggiatura di Whisper), seconda lettura `Grammar.guess` (parole
  dei comandi ovunque → scheda di conferma; domande e frasi senza parole di comando restano libere), Voce di nuovo sul
  modello più preciso (resta il modello in memoria e il contesto di 768). Test nuovi in `GrammarTest`.
- Strategia proposta: 1) misurare con un registro locale (frase sentita → capita) cosa sbaglia, trascrizione o comprensione;
  2) Eurise AI come seconda lettura quando le regole non bastano (tavola AlfCapisce, da approvare); 3) voci: Kokoro
  (sherpa-onnx, già nel progetto) ha due voci italiane, Nicola e Sara, circa 115 MB int8 + 28 MB di voci; prosodia più
  scorrevole di Piper ma voci italiane meno curate di quelle inglesi: da provare come voce scaricabile.

## 15 novembre: avvio di Mappe, «Avvia la navigazione» grigio, passo f) «Dove sei» (ramo `brand`) · Mappe 48 e 51
- **Avvio di Mappe** (Mappe 48): al posto del logo di CoMaps l'icona di Eurise Mappe sul blu notte della suite, anche
  nell'avvio di sistema di Android 12+ (dettagli in `maps/EURISE.md`).
- **«Avvia la navigazione» grigio per minuti** (segnalato dal proprietario, Mappe 47): il pannello si aggiornava solo con
  gli avvisi di CoMaps; se uno si perdeva (per esempio app in secondo piano durante il calcolo: CoMaps salta
  l'aggiornamento finché non riprende) il tasto restava spento. Ora (Mappe 48) lo stato si rilegge ogni 0,4 s mentre si
  pianifica, il tasto si tocca sempre («Calcolo il percorso…» se sta calcolando; se il calcolo si è fermato lo rifà).
- **Passo f) Esplora, prima parte** (Mappe 51; 49 e 50 fermati da due errori di compilazione, corretti): «Dove sei» sopra la barra (comune con sigla, via, regione, bandiera, meteo
  se acceso, tramonto; Salva il luogo, Manda la posizione; interruttore in Livelli). Restano del passo f): nomi delle vie
  più leggibili e l'orizzonte col cielo anche esplorando (dopo l'esito del cielo in guida).
- **Da provare**: Mappe 48 (avvio; «Avvia la navigazione» anche dopo essere usciti dall'app durante il calcolo), Mappe 51
  («Dove sei» spostando la mappa, in Italia e fuori). Mappe 46 e 47 non provate: la navigazione non partiva. Si provano con Mappe 48 e 51.
## 15 novembre: Browser telefono (download e schede) ed Eurise per Firefox su Linux
Richieste del proprietario: download incerti (nome diverso durante lo scaricamento, nessun avviso da toccare alla fine),
schede più basse, favicon di tutte le schede, griglia delle schede più leggibile con anteprime, scheda scelta più evidente;
iniziare Firefox per il computer come «nostro browser» con le funzioni della suite (password, appuntamenti, note, cose
da fare, documenti), partendo da Linux.
- **Telefono, Browser**: `Downloads.info` (nome, tipo, peso dalle intestazioni, una volta sola) e `DownloadCard` (riquadro in
  basso con avanzamento; alla fine Apri, Salva in…, Download; resta finché lo si chiude). Barra delle schede 32 dp, scheda
  scelta con fondo, bordo e titolo nell'accento. `SiteIcons.ensure`: `/favicon.ico` e poi `/apple-touch-icon.png` per le
  schede non ancora caricate (senza cookie, mai private). Griglia: `TabCard` con titolo su due righe, sito, icona, «In uso»,
  bordo; anteprime anche dopo un riavvio (`Thumbs`, `cache/anteprime`, solo schede normali e ancora aperte).
- **Computer, `desktop/firefox`** (tavola PcFirefox): estensione per Firefox com'è. Aspetto Perla/Notte (automatico con il
  tema di Ubuntu/Fedora, o fisso, o «Firefox com'è»); pulsante Eurise (Ctrl+Maiusc+E): apri sul telefono, In Note, Da fare,
  appuntamento (data italiana trovata nel testo scelto), documento al telefono (fino a 50 MB); pannello laterale
  (Alt+Maiusc+E): scrivi e manda, questa scheda, «Dal telefono»; tasto destro su pagina, link, immagini, testo; password dal
  telefono, **spenta di base** con la spiegazione prima di accendere. Pacchetto `eurise-firefox.xpi` (lavoro «Eurise per
  Firefox» di Compila, copiato in `apk-prova`), **non firmato**: si prova da `about:debugging`; per installarlo stabilmente
  serve la firma di Mozilla con l'account AMO del proprietario. Dalla tavola manca «Detta dal telefono» (serve un tipo nuovo
  sul telefono) e la scheda Oggi (arriva con le app Eurise per il computer).
- **Ponte**: tipo `Event`; `FileParts` (pezzi da 512 KB, SHA-256, `Inbox`, test `FilePartsTest`); `eurise-ponte firefox`
  (native messaging) e `eurise-ponte installa-firefox` (manifest in `~/.mozilla/native-messaging-hosts`, anche per il
  Flatpak di Firefox); domande `status`, `recent`, `pwd-wait` sul socket locale; `manda evento|file`; più collegamenti per
  telefono insieme (prima uno breve chiudeva quello fisso). Telefono: appuntamenti nel primo calendario modificabile
  (`KeyboardBridgeReceiver`, `PONTE_EVENT`), documenti in Download/Eurise con notifica Apri, «Password per sito: approva»
  (`PonteApprove`, accessi di Eurise Password sbloccata; parte solo quello toccato, sul computer resta in memoria 2 minuti).
- **Da provare**: tutto, sul telefono e su Ubuntu/Fedora (Firefox .deb/rpm, snap di Ubuntu, Flatpak).
- **Prossimi passi**: firma dell'estensione (account AMO del proprietario); nuova scheda Eurise in Firefox; Detta dal
  telefono; Oggi nel pannello; profilo di impostazioni Eurise per Firefox (motore, protezione); Flatpak del Ponte.
- **Voci Kokoro** (giro 564, mandato in chat): Nicola (voce 36) e Sara (35) tra le «Altre voci» di Eurise Voce, un archivio
  solo `alfred-kokoro.zip` (116 MB, `voci.yml`, modello int8 a più lingue di sherpa-onnx, espeak-ng solo it/en), configurazione
  Kokoro di sherpa-onnx con `lang = "it"`, 4 thread. Da sentire sul telefono: scorrevolezza, pronuncia italiana, attesa
  della prima frase. Se convince, Nicola può diventare la voce di Alfred.
- **Compilazioni annullate**: con due chat sullo stesso ramo i giri si annullano a vicenda (`concurrency` per ramo); per
  avere un APK si può spingere la stessa testa su `prova-alfred` (gruppo suo) e pubblicare quel giro in `apk-prova`.

## 15 novembre: Firefox, «Detta dal telefono» e Oggi nel pannello (completano la tavola PcFirefox)
- Ponte: tipi `DictationAsk` (`dict-ask`), `TodayAsk` (`today-ask`) e `Today` (`today`), validi solo con il telefono
  collegato (`Control.liveOnly`, mai in coda). Sul computer `Answers` (password e dettature chieste, in memoria 2 minuti)
  e `TodayCache` (ultimo Oggi, in memoria); domande `dict-wait` e `today` sul socket. Una dettatura con `ask` non viene
  digitata nella finestra in primo piano: la scrive Firefox.
- Telefono: «Detta per il computer» (notifica in evidenza → `PonteDictate`, ascolta subito, rimanda il testo con lo stesso
  `ask`; segue l'interruttore Dettatura). «Oggi sul computer» (`PonteToday`, interruttore **spento di base** con la
  spiegazione): appuntamenti di oggi ancora da finire (ora, titolo, luogo) e fino a cinque attività aperte, prima le
  scadute; li dà `EuriseApplication` (`PonteToday.Source`), la risposta torna sul collegamento fisso.
- Firefox: pannello come nella tavola (Oggi, Dal telefono, Detta dal telefono, In Note, poi Scrivi e manda e la scheda);
  Oggi si chiede ogni due minuti solo con il pannello in vista; «Detta dal telefono» anche nel pulsante e con Alt+Maiusc+D,
  e scrive nell'ultimo campo della pagina (senza campo, nel riquadro del pannello).
- Manca ancora: le email importanti in Oggi (l'APK Email non espone ancora un riassunto alla suite).

## 15 novembre: il cervello di Alfred sul telefono (tavole AlfTelefono, AlfCapisce, AlfCervello approvate) · giro 586
- **Eurise AI** (APK senza Internet): `BrainService` (`eu.eurise.action.BRAIN`, permesso di firma, contratto
  `core/suite/BrainContract`): stato, installazione del GGUF passato da Eurise (copiato in `models/<nome>.gguf`), scelta,
  rimozione, comandi (`command`: fino a tre righe `tipo|chi|testo|data|ora|canale`, grammatica GBNF, giorni scritti per
  esteso, «cose che sai dell'utente» per la memoria), risposta libera a pezzi (`askStream`, JNI con callback). Il modello
  si carica appena Alfred si collega.
- **Alfred** (`feature/assistant`): `AlfredBrain` (client), `BrainCommands` (righe → comandi, con controlli fissi: date e
  ore da QuickAdd quando la frase le ha, altrimenti tolte se la frase non ne parla; nomi, canali, testi e seconde azioni
  inventati tolti; test in `BrainCommandsTest`), flusso: regole esatte → cervello → seconda lettura → online. Più azioni:
  scheda «Ho capito N cose» con «Fai tutto». Domande: «Chi risponde» (prima il telefono / subito online / solo telefono,
  `AlfredPrefs.answers`); risposta dal telefono che si scrive mentre pensa, «Chiedi a <preferito>».
- **Cervelli** (`BrainDownload`, DownloadManager, solo Wi-Fi, da huggingface.co, nome del file Q4_K_M chiesto all'API come fa
  la CI): Rapido = Granite 4.0 1B (IBM, Apache 2.0, `granite-4.0-1b-Q4_K_M.gguf`), Completo = Ministral 3 3B (Mistral AI,
  Apache 2.0). Lo scarico finito si passa a Eurise AI all'apertura di Alfred o della schermata del cervello.
- **Misure in CI** (`.github/scripts/ai_commands.py`, 15 frasi, sul computer di compilazione): Ministral 12/15, circa 5 s;
  Granite 12/15, circa 2,9 s. Errori tipici: Ministral inventa testi e ore, Granite sbaglia date e aggiunge azioni: coperti dai
  controlli fissi. Da misurare sul telefono.
- **Prossimo**: prove del proprietario; memoria di Alfred («Alfred ricorda», tavola AlfCervello: voci cancellabili, nel
  backup e nel centro privacy) passata come `hints`; azione utile proposta dalla risposta (es. «Timer 9 min»).

## 15 novembre: Browser che si chiudeva, «Apri con» e «Apri da» (giro 592)
- Browser giro 586 si chiudeva all'apertura con la barra delle schede accesa: il secondo tentativo dell'icona
  (`/apple-touch-icon.png`) partiva da un thread senza Looper e GeckoResult lanciava un'eccezione. Ora `SiteIcons.offer`
  passa sempre dal thread principale; icone e anteprime entrano nello stato di Compose da lì. Causa trovata leggendo il
  codice, non con il registro del telefono: da confermare con la prova.
- `CrashGuard` (core/designsystem/crash): scrive l'errore che chiude un'app nella sua cartella e alla riapertura lo mostra
  con Copia, Condividi, Riapri. Per ora nel Browser; da aggiungere alle altre app.
- Galleria: `OpenActivity` (VIEW foto/video da altre app) e `PickActivity` (GET_CONTENT e PICK, una o più, sola lettura).
- Eurise File: `PickFileActivity` (GET_CONTENT di qualsiasi file, telefono e cloud, sola lettura).
- «Apri con» completati lo stesso giorno: PDF nel lettore della suite (`PdfOpenActivity`, feature/drive, su una copia),
  .ics nel Calendario (`Ics` in core/data con `IcsTest`, `IcsImportActivity`: scelta del calendario, spunte), .vcf nella
  Rubrica dell'APK Telefono (`VCard` in core/contacts con `VCardTest`, `VcfImportActivity`), «Condividi › Note»
  (`ShareToNotesActivity`, nota senza aprire Note). Schermata comune `ImportScreen` in core/designsystem.
- Office: il manifest di Collabora apre già 41 tipi (doc, docx, odt, xls, xlsx, ods, ppt, pptx, odp, csv, rtf, pdf…).
- Leggi non è un lettore di libri (è la lettura del testo dalle immagini): niente epub; un lettore epub sarebbe un lavoro
  a parte, con la sua tavola.
- **Alfred ricorda** (giro 600, mandato in chat): `core/data/alfred/AlfredMemory` (impostazioni `eurise_alfred_memory`, nel
  backup cifrato): persona scelta per un nome (imparata quando chiamata o messaggio partono, anche da «oppure X»: campo
  `said` in `Command.Call`/`Message`), app abituale per persona (3 messaggi con la stessa app), «ricorda che / tieni a mente
  che» (`Command.Remember`, scheda «Da ricordare»). Usata in `findPeople` (la persona già scelta per prima), in `message`
  (canale abituale se non detto) e come `hints` per il cervello. In «Chi risponde»: interruttore e voci con ×.
  Manca: la voce nel centro privacy (oggi non c'è un elenco dei dati locali dove agganciarla).

## 15 novembre, pomeriggio: Nicola voce di Alfred; tavole dei cinque passi di Alfred (da approvare)
- **Nicola** (Kokoro) è la voce di Alfred: prima scelta in «Come parla Alfred» di Eurise Voce (si scarica se manca, 116 MB) e
  voce usata quando non c'è una scelta esplicita (`Voices.current`). Sara resta tra le altre voci.
- **Tavole nuove, pagina AI, fila «Alfred, cinque passi» (da approvare)**: AlfDati (1, «cosa ho domani?» da Calendario,
  Attività, Note, Telefono, Messaggi, solo sul telefono, con proposte), AlfSeguito (2, «spostalo alle 10», «annulla»,
  contesto di due minuti, impara dalle correzioni a mano), AlfQuale (2, «Quale Marco?» con risposta a voce), AlfAzioni
  (3, cosa sa fare: sposta/cancella impegni, spunta attività, leggi e rispondi ai messaggi, ferma timer e sveglie, torcia,
  non disturbare, volume, modalità, musica, in guida «quanto manca»), AlfAvvio (4 e 5: tasto dell'assistente con Eurise come
  app assistente di Android (ROLE_ASSISTANT), riquadro nella tendina, dalla schermata di blocco; «Di' Alfred» spento di base
  con avviso sulla batteria; registro delle ultime 100 richieste spento di base, «Mandalo a chi sviluppa…», «Cancella»).
- **Dopo l'approvazione, ordine proposto**: 1 domande sui dati (regole «cosa ho / quando ho / chi mi ha…» + tipo `domanda_dati`
  nel cervello, ricerca nella suite con `EuriseData`, risposta a voce); 2 seguiti (ultimo comando in memoria per 2 minuti,
  `Command.Follow`), dubbi con risposta a voce, correzioni nella memoria; 3 azioni nuove (una per volta, con test); 4 ruolo
  assistente, riquadro, blocco; «Alfred» con il riconoscimento di parole chiave di sherpa-onnx (da misurare la batteria);
  5 registro locale (impostazioni `eurise_alfred_log`, fuori dal backup).

## 15 novembre: Calendario per le altre app, registro errori ovunque, percentuale dei download
- `EventIntentActivity` (feature/calendar): «Aggiungi al calendario» (INSERT/EDIT con gli extra di CalendarContract) apre
  l'editor già compilato; VIEW di `content://com.android.calendar/events/N` apre l'appuntamento.
- `CrashInstaller` + `CrashActivity` (core/designsystem, processo `:errore`): in tutte le app che usano il designsystem,
  dopo una chiusura improvvisa la riapertura mostra l'errore con Copia, Condividi, Riapri.
- Browser: percentuale in grande nel riquadro del download; anche il ripiego sul gestore di Android mostra l'avanzamento.

## 15 novembre, sera: richiesta del proprietario per Linux (da fare, in una chat nuova)
«Procedi con il browser per Linux come lo abbiamo definito e l'app per le email; porta su Linux anche Oggi, Note, Cose da
fare, Calendario e Alfred.» Riferimento: `docs/PIATTAFORME.md` (un'app «Eurise» sola per il computer, Compose Desktop,
Flatpak, che tiene il Ponte e accoglie le app; Firefox com'è con l'estensione e un profilo di impostazioni Eurise).
- **Fatto per il browser su Linux**: estensione Eurise per Firefox (tavola PcFirefox completa: aspetto, pulsante,
  pannello con Oggi e Dal telefono, Detta dal telefono, tasto destro, password dal telefono), Ponte con native messaging.
- **Manca del browser come definito**: nuova scheda Eurise (dalla tavola BrwNuovaSchedaPro, versione computer da
  disegnare), profilo di impostazioni (motore di ricerca, protezione), importazione dai profili di Chrome/Brave/Edge/
  Vivaldi/Firefox (tavola BrwImporta), firma Mozilla (account AMO del proprietario), Flatpak del Ponte.
- **App per il computer da disegnare prima** (regola Metodo: nessuna tavola approvata per il computer): finestra «Eurise»
  con barra laterale (Oggi, Calendario, Note, Attività, Email, Alfred), una tavola per sezione, Perla e Notte, 1440×900.
  Riprendere da telefono: CalAgenda/DopoSettimana, NoteElenco/NoteTesto, AttElenco, MailPosta/MailLettura, AlfUnico,
  e AlfComputer per Alfred con il computer come cervello.
- **Nucleo da preparare** (non serve la tavola): sincronizzazione su JVM/Kotlin Multiplatform (CalDAV per Calendario e
  Attività, WebDAV per le Note con l'unione a tre vie, IMAP/SMTP per l'Email), modulo `desktop/app` in Compose Desktop
  che assorbe `desktop/ponte`, Flatpak e prova d'avvio su Ubuntu e Fedora in Actions.

## 15 novembre, sera: Alfred, passi 1 e 2 (tavole AlfDati, AlfSeguito, AlfQuale approvate) · giri 615 e 628
- Tavole dei cinque passi **approvate** dal proprietario. Le compilazioni di Alfred vanno anche sul ramo `prova-alfred`
  (stesso codice di `brand`), così l'altra chat non le annulla; i link si pubblicano con `apk-prova.yml` (dispatch su
  `ref=brand` con `run_id`).
- **Passo 1, domande sui dati** (giro 615): `Grammar.ask` prima di tutte le regole (`Command.Ask`, `AskKind` Agenda / When /
  Calls / Notes: «cosa ho domani», «che impegni ho la settimana prossima», «quando ho il dentista», «chi mi ha chiamato
  oggi», «cosa avevo scritto sul cancello», «qual è il codice del cancello»); tipo `dati` nella grammatica del cervello
  (`engine.hpp`, `BrainCommands.data`) e due frasi in più in `ai_commands.py`. `Records` cerca solo sul telefono (Calendario,
  Attività, Note, registro chiamate); `DataWriter` scrive le frasi (test `DataQuestionsTest`). Scheda come la tavola: righe
  con tinta, «dal telefono» e dieci tacchette, proposte («Sposta il dentista», «Avvisa Anna», «Strada per…», «Richiama…»),
  «Apri…» e «Rileggi»; senza permesso, la pillola per darlo. **Messaggi**: l'APK principale non ha READ_SMS, quindi «chi mi
  ha scritto?» arriva con il passo 3 (leggi e rispondi, dall'APK Messaggi).
- **Passo 2** (giro 628): `FollowUp` (solo in memoria, due minuti) con l'ultima cosa fatta (`Done`: impegno, attività, nota,
  messaggio, chiamata, sveglia); `Grammar.follow` → `Command.Follow` (Move, Undo, AlsoTo): «spostalo alle 10», «no, alle 11»,
  «rimandalo a domani», «cancellalo», «annulla», «mandalo anche a Luca». Scheda «Sposto» con il valore di prima barrato
  (`Field.previous`). «Quale Marco chiamo?» (`Butler.doubt`, `Phase.Which`): si chiede solo se nessuno è preferito o sentito
  negli ultimi 30 giorni più degli altri; risposta a voce con `Grammar.pick`; spunta «La prossima volta…». Correzioni a mano
  di una parola → `AlfredMemory.Kind.Word`, applicate con `Corrections.apply` prima di capire la frase. Test `FollowTest`.
- **Prossimo**: prove del proprietario sui passi 1 e 2; poi passo 3 (azioni nuove una per volta, con test: prima leggi e
  rispondi ai messaggi, che completa anche «chi mi ha scritto?»), 4 (ruolo assistente, riquadro, blocco, «Di' Alfred»),
  5 (registro locale).

## 15 novembre, sera: Eurise sul computer (Linux) – tavole, nucleo, app, Firefox, Flatpak (ramo `brand`)
Seguito della «richiesta del proprietario per Linux». Compilazioni anche su `prova-computer` (stessa testa di `brand`),
così l'altra chat non le annulla.
- **Tavole nuove, da approvare** (tela, pagina nuova «Eurise sul computer», la tela ora si apre lì): PcOggi e PcOggiNotte,
  PcCalendario, PcNote, PcAttivita, PcEmail, PcAlfred, PcFirefoxScheda (nuova scheda Eurise in Firefox), e **PcMappe**
  (richiesta del proprietario: «integrarci anche le mappe, correlano strettamente»; sezione Mappe tra Email e Alfred in
  tutte le tavole): strada per gli impegni dal Calendario, luoghi con note ed email collegate, «Al telefono, per guidare».
  Motore da scegliere: le mappe di CoMaps (stessi file del telefono, offline; CoMaps ha già una versione desktop in Qt)
  oppure MapLibre con tasselli vettoriali scaricati a richiesta. 1440×900 su
  Ubuntu: barra laterale con le sei sezioni, ricerca su tutta la suite (Ctrl K), Nuovo, Alfred (Ctrl Spazio), stato del
  Ponte e centro privacy in fondo. Generatore `/home/claude/tela/gen/pc.py` (fuori dal repo: la tela resta la fonte).
- **`core/sync`** (Kotlin JVM, senza Android; libreria nuova javax.mail 1.6.2, la stessa API di android-mail):
  `DavHttp` (PROPFIND/REPORT/GET, PUT e DELETE condizionati), `CalDav` (home, calendari con tinta e ctag, etag, multiget,
  create/update/delete) e `CalSync.plan` (upload, download, conflitto → LAST-MODIFIED più recente, eliminazioni mai a
  perdere: `Restore`), `ICal` (tiene le proprietà sconosciute, UTC, righe a 75 byte), `Merge3` e `NoteDoc`/`NotesSync`
  (stesso formato del telefono, `Eurise/Note/<id>.html`, un blocco per riga, unione a tre vie), `MailClient` IMAP/SMTP e
  `MailText` (persona/avviso/newsletter dalle intestazioni, testo da HTML, server dei provider), `BrowserImport` (profili
  di Chrome, Chromium, Brave, Edge, Vivaldi, Opera, Firefox anche snap/Flatpak; segnalibri JSON e jsonlz4; HTML di
  Netscape; password Chromium v10/v11 dato il segreto del portachiavi). Test per tutto (`:core:sync:test`).
  Da fare: la logica pura del telefono (NoteMerge, categorie di Email) potrà spostarsi qui; lettura SQLite (password e
  cronologia dei browser, `logins.json`+`key4.db` di Firefox) quando c'è la schermata d'importazione.
- **`desktop/app`** (Compose Desktop 1.7.3, solo con `EURISE_DESKTOP=1`): finestra con la barra laterale, Perla/Notte dal
  tema di GNOME o KDE, Ponte dentro (QR nella finestra se non c'è un telefono abbinato), stesso programma per i comandi
  del Ponte (`eurise firefox`, `eurise manda …`, `eurise installa-firefox`). Le sezioni dicono cosa arriverà: le
  schermate si scrivono dopo l'approvazione delle tavole. Colori copiati da core/designsystem (Android) finché non è
  multipiattaforma. Chiudendo la finestra il Ponte si ferma (icona nella barra: da fare).
- **`desktop/flatpak`**: manifest `eu.eurise.Eurise` (Freedesktop 24.08) con il programma compilato da Gradle
  (`createDistributable`, Java dentro), permessi per rete, notifiche, Download, native messaging di Firefox e profili dei
  browser in sola lettura. Per Flathub servirà la compilazione dai sorgenti (dipendenze Maven scaricate prima).
- **Compila**: lavori «Eurise per il computer» (prove, programma, **prova d'avvio riuscita su Ubuntu 24.04, Ubuntu 22.04 e
  Fedora** con Xvfb, giro 1 su `prova-computer`) e «Flatpak di Eurise»; `apk-prova` pubblica anche `eurise-linux.tar.gz` e
  `eurise-linux.flatpak`.
- **Firefox**: «Protezione Eurise» (browser.privacy: tracciatori sempre, cookie, solo HTTPS, niente ping e prefetch),
  accesa di base perché trattiene i dati, spenta torna a Firefox; Brave Search come motore (Firefox chiede, decide
  l'utente); istruzioni del Ponte per l'app. La nuova scheda aspetta la tavola PcFirefoxScheda.
- **Prossimo**: approvazione delle tavole del computer → schermate (Oggi per primo, poi Calendario e Attività su CalDAV,
  Note, Email, Alfred); importazione dai browser con la sua schermata (le password vanno in Eurise Password: serve un tipo
  del Ponte apposta, mai un CSV in Download); icona nella barra e avvio con la sessione; firma Mozilla (account AMO del
  proprietario); Flathub.

## 15 novembre, sera: Mappe, km dalle pietre miliari e orari della scheda (ramo `brand`) · giro 639, Mappe 60
- **Km sulle strade** (richiesta del 13 novembre, strada già decisa): lavoro **«Pietre miliari»** (`.github/workflows/pietre.yml`,
  ogni mese il 2, a mano o quando cambia `maps/pietre/`): per 17 paesi europei scarica l'estratto di Geofabrik, tiene con
  osmium solo `highway=milestone` e le strade con sigla (autostrade … terziarie), e `maps/pietre/pietre.py` dà a ogni pietra
  le sigle della strada più vicina entro 40 m («A1;E35»). File `<Paese>.ekm.gz` (formato nel file Python; Italia attesa
  82 KB) nella pre-release **`pietre`**, licenza ODbL (attribuzione a OpenStreetMap nelle note della release).
- **Primo giro** (Pietre miliari 1): Italia 8.672 pietre (82 KB; 1.000 scartate perché senza strada con sigla entro 40 m),
  Francia e Spagna circa 185 KB, Svizzera 26 KB; in tutto 12 paesi pubblicati. Germania, Austria, Croazia, Polonia e
  Portogallo falliti per Geofabrik che rifiutava le connessioni: il lavoro ora riprova e scarica due paesi alla volta (il
  giro 3, partito dal ramo `prova-computer`, li rifà). **In Italia le pietre in OpenStreetMap sono poche**: il km comparirà
  solo dove sono mappate (soprattutto autostrade); dove mancano restano le coordinate.
- In Mappe: `EuriseMilestones.java` scarica il file del paese (per i paesi delle mappe scaricate quando si accende, poi
  ogni 60 giorni o entrando in un paese nuovo; un paese senza file si riprova dopo 30) solo col servizio **Milestones**
  («Km sulle strade») acceso: nuovo `PrivacyService.Milestones` (core/suite, condiviso con Mappe, in `ServicesWelcome`;
  GitHub = Stati Uniti, dati anonimi). Interruttore in **Livelli → Dalla rete** con la spiegazione prima di accendere.
- Calcolo (`MilestoneKm.java`, prove `maps/test/…/MilestoneKmTest.java` lanciate dal lavoro di Mappe prima di
  compilare): pietre della stessa sigla entro 3 km, la più vicina entro 1,5 km; si interpola tra due pietre solo se la
  differenza di km somiglia alla distanza tra loro (0,85–1,6), la posizione è a meno di 120 m dalla linea e al massimo
  300 m oltre le pietre. Altrimenti nessun km (meglio nessuno che sbagliato).
- **Dove si vede**: Android Auto. In guida «Sei su A51 Tangenziale Est · km 12,4» nella bolla dell'arrivo; senza
  destinazione «Soccorsi: km 12,4 · 45.46420, 9.19003» (le coordinate restano sempre, come chiesto). Sul telefono il km
  non compare ancora: nessuna tavola lo prevede (si può aggiungere a «Dove sei» o alla guida, se il proprietario vuole).
- **Orari della scheda aperta** (tavola MapLuogoAperta): `eurise/ui/EuriseOrari.kt` in cima alla scheda aperta, al posto
  del riquadro di CoMaps (che non si aggiunge più: patch in `PlacePageView.updateOpeningHoursView`). «Oggi, venerdì» in
  grassetto con gli orari in verde se è aperto adesso, poi i due giorni dopo («chiuso» dove serve); «Tutta la settimana» al
  tocco; pressione lunga copia la settimana; orari uguali tutti i giorni in due righe («Tutti i giorni»); testo di OSM non
  leggibile mostrato com'è. Calcolo in `OpeningRows.java` (prove `OpeningRowsTest`). Non ancora: «di turno il …» delle
  farmacie (OpenStreetMap non lo dà).
- **Da provare**: scheda di un negozio o di una farmacia (orari, tocco, pressione lunga); Livelli → «Km sulle strade»
  (spiegazione, avviso dei paesi scaricati); in auto su autostrada il km. Il primo giro del lavoro «Pietre miliari» dice
  nel riepilogo quante pietre ha trovato per paese. In Mappe 60 la spiegazione dice ancora «qualche MB»: corretto in
  «di solito meno di 1 MB» (arriva con il prossimo giro di Mappe sul ramo `brand`).
- **Prossimo**: discutere «Leggi i cartelli con la fotocamera» con il proprietario (vedi sotto, risposta in chat).

## 16 novembre: icone nuove degli APK (serie colorata approvata)
- Tela «Icone della suite», pagina **Icone**: approvate le tre serie (IcoBolleChiare, IcoBolleScure, IcoColorate) con 23
  icone, un colore vivo e cangiante per app, disegni pieni e morbidi con la stellina dentro il disegno. Animali adottati:
  Browser gufo (ceruleo), Traduttore pappagallo con ideogramma, Password riccio-chiave, Mappe piccione viaggiatore
  (cobalto → smeraldo), Alfred pinguino col papillon (magenta → viola). Office viola intenso → magenta, Messaggi oltremare,
  Calendario acquamarina → azzurro, Chat smeraldo, Drive rame acceso, Scanner fiordaliso, Note zafferano → arancio.
  Esperimenti a parte sulla stessa pagina: IcoAnimali, IcoMappeColori, IcoMappeColori2.
- Codice: `scripts/icone.py` riscritto, legge `scripts/icone_disegni.json` (esportato dalla tela) e scrive le icone
  adattive di Orologio, Drive, Scanner, Alfred (Voce), Browser, Email, Chat, Messaggi, Telefono, Contatti, Galleria,
  Password, Tastiera, Mappe, Office: fondo sfumato nel colore dell'app con la luce in alto a sinistra, disegno crema,
  livello monocromatico con la sola sagoma (gli incavi non si possono scavare). Eurise: fondo cangiante blu → viola
  (`ic_launcher_background`) e stelle in oro vivo (`eurise_icon_star` #FFC21A).
- Non ancora: le icone dentro la Scrivania (temi «Eurise» ed «Eurise a colori», `SuiteSymbols`, bolle chiare e scure)
  usano ancora i simboli a tratto; Calendario, Attività, Note, Leggi, Meteo, Calcolatrice, Traduttore non hanno un APK
  o un'icona di sistema loro, quindi per ora il disegno nuovo vive solo sulla tela.
- **Temi di icone nuovi nella Scrivania (16 novembre, in prova)**: in Griglia e icone › Tema delle icone ci sono
  «Bolle chiare (nuove)», «Bolle scure (nuove)», «Colorate (nuove)» accanto ai temi di prima (che restano finché il
  proprietario non decide di toglierli). `SuiteDrawings.kt` è generato da `scripts/icone_kotlin.py` (stessi disegni e
  colori della tela); `SuiteIcons.kt` sceglie il disegno (sezioni di Eurise per nome, app separate per pacchetto) e
  disegna bolla e disegno; le app non della suite tengono il loro simbolo nella stessa bolla. Vetro senza sfocatura reale
  (bianco o grafite opaco con luce e bordo), come le bolle senza Haze.


## Office (ramo `office`, chat dedicata dal 13 novembre)
Ramo `office` creato da `brand` (b858da8). Si toccano solo `office/`, il lettore PDF e lo Scanner dell'app principale e i
contratti di `core/` che servono; alla fine merge in `brand`. Ultimo APK di Office provato: `eurise-office-debug.apk` di
`apk-prova` (giro 43118307755 di office-app, 249 MB).

**Perché documenti e PDF non si aprono (13 novembre, trovato)**
- Prova automatica nuova: `.github/workflows/office-prova.yml` + `office/prova/` (emulatore x86_64 Android 14 con
  traduzione ARM, sei campioni docx/xlsx/pptx/odt/ods/pdf aperti con VIEW e Uri `content://` come «Apri con»; registro e
  schermate). Si lancia da sola quando cambia `office/prova/**`; `SOLO` nel file sceglie i campioni.
- Esito: per **tutti i formati** il file viene copiato bene (`Success copying … bytes`), l'interfaccia web parte, il
  motore crea la sessione e poi **si chiude con SIGABRT nel thread `kitbroker_001`** circa 0,2 s dopo («New session [001]
  created», prima di «Loading url»). L'app sparisce: è il «non si apre» del telefono. Non è un problema di permessi né di
  Uri, né dell'interfaccia Eurise (in Chrome parte senza errori), né di librerie mancanti (simboli tutti risolti).
- Sotto traduzione ARM la pila non ha nomi; nessun «Abort message», nessun messaggio di libc++abi. Indiziati, in ordine:
  POCO 1.14.2 compilato da noi (Collabora usa il ramo master con la sua configurazione), differenze della configurazione
  del core (`--disable-sal-log`, `--with-lang=en-US it`, NDK 28), un'eccezione C++ non presa nel kit.
- Altri difetti trovati: con `file://` Collabora non apre nemmeno la pagina (serve la copia temporanea); Eurise File
  passa i documenti a Office **solo in lettura** (`viewExternally` con il solo FLAG_GRANT_READ); il documento si chiama
  `LibreOffice….tmp` (nome perso: titolo sbagliato e `isPdf()` che sbaglia); l'app principale non si offre per «Apri con»
  sui PDF (solo ACTION_SEND per i biglietti); `apk-prova.yml` prende Office solo dal ramo `brand`.
- Peso: `liblo-native-code.so` 191 MB già senza simboli (52 MB compresso xz), memorizzato non compresso nell'APK.

**Decisioni del proprietario (13 novembre)**: sì a tutto: ordine 1) apertura 2) PDF 3) Office sulle tavole 4) motore
a richiesta; editor PDF **nativo con PdfBox-Android** al posto di Draw; prova di controllo con l'app di Collabora;
correzione in Eurise File; tavola OffHome. Approvate: **OffHome** (con PDF e Nota tra i «Nuovo» e il Calendario in alto)
e le tavole **RicTira / RicTiraDestra / RicTiraSinistra** (ricerca che si tira giù, mano dominante, Aggiorna come
pulsante): regola «Ergonomia» in CLAUDE.md. Tela riordinata: stati «approvata» allineati allo STATO, ScrDock e TelPillola
ridisegnate come il codice, prima pagina «App e launcher» segnata superata (Mappe e nomi lasciati alla chat di brand).

**Fatto (13 novembre, pomeriggio)**
- Controllo: sull'emulatore l'app ufficiale di Collabora 26.04.4.2 (repository F-Droid di Collabora) apre lettera.docx.
  **La chiusura del motore è della nostra compilazione.** Diagnosi in corso: `office/app/diag/eurise_diag.cpp` (con
  `DIAGNOSI=1` in office-app.yml) scrive nel logcat pila al segnale, eccezioni non prese e stderr; le librerie non
  ripulite vanno nell'artefatto office-simboli e office-prova traduce la pila.
- LOActivity: copia di lavoro con il **nome vero** (`EuriseSuite.workingCopy`), `file://` apribile; Eurise File passa i
  file del telefono **anche in scrittura** (copie di cloud e cartella cifrata restano in sola lettura).
- **Office nativo, modulo `office/apk`** (Kotlin/Compose, `eu.eurise.office`): schermata iniziale OffHome, DocumentActivity
  per «Apri con», editor PDF completo (Annota, Modifica, Pagine, Suite, Altro, Prima di condividere) con PdfBox-Android;
  test `PdfLogicTest`. Compila in «Compila APK». office-app.yml ora costruisce l'APK di Office da questo modulo con dentro
  l'AAR della libreria di Collabora (l'app di Collabora non c'è più). L'APK di prova va nella pre-release
  **apk-prova-office** (apk-prova resta del ramo brand).
- Limiti noti: «I miei dati» nei moduli manca (serve un contratto con Eurise Password); «Link dal cloud» non c'è ancora;
  la mano dominante è un'impostazione di Office finché l'app Eurise non la offre a tutta la suite; ricerca che si tira
  giù da fare come componente comune in core/designsystem.

**Fatto (13 novembre, sera)**
- Il motore non partiva sull'emulatore per l'impacchettamento: `libandroidx.graphics.path.so` portava le cartelle x86/x86_64
  e il sistema sceglieva x86_64, dove `libandroidapp.so` non c'è (UnsatisfiedLinkError in `Engine.available`). Ora
  `office/apk` con il motore dentro tiene solo arm64-v8a. ccache: basedir, compilercheck content, sloppiness e
  `--disable-pch` per riusarla tra i giri. La prova sull'emulatore prova tutti e sei i campioni.
- **Decisione (proprietario, 13 novembre): via di mezzo, in due tempi.** Non si riscrive un Office da zero. Prima il motore
  LibreOffice deve aprire e modificare tutti i formati; poi davanti al motore una **vista rapida nativa** (Word, Excel,
  PowerPoint): apre subito senza motore, permette correzioni piccole (un paragrafo, una cella con somme e formule semplici,
  un commento) cambiando **solo quel pezzo del file**, il resto resta identico; «Modifica completa» apre lo stesso
  documento nel motore alla stessa pagina (il motore si scarica lì la prima volta). Tavole OffLettura, OffLetturaCorreggi,
  OffLetturaFoglio, OffLetturaCompleta sulla pagina Office (da approvare).

- **Lettore PDF dell'APK principale**: si apre con «Apri con» da qualsiasi app (`PdfOpenActivity`, copia in cache);
  «Modifica in Office» (anche da Eurise File) passa l'originale a Office, con la scrittura se c'era (`OfficeContract`).
  Senza Office resta l'annotazione su copia.
- **Scansiona e restituisci**: `ScannerContract` + `ScanForResultActivity` (permesso della suite); in Office «Inserisci da
  Scanner» riceve le pagine e le inserisce dopo la selezione. Lo Scanner, chiamato così, mostra «Aggiungi al documento».

**Fatto (13 novembre, notte)**
- **Vista rapida (tavole OffLettura… approvate)**, `office/apk/.../rapida/`: .docx, .odt, .xlsx, .ods si aprono subito
  senza motore. Correzione di un paragrafo con diff sui soli pezzi di testo toccati (formattazione intorno intatta, il
  paragrafo torna nel file al suo posto), Invio = paragrafo nuovo, G C S su Word, commenti (Word e ODT), celle con
  ricalcolo di SUM/AVERAGE/MIN/MAX/COUNT/PRODUCT/ROUND/ABS e + − × ÷ nello stesso foglio; il resto chiede il ricalcolo
  all'apertura (fullCalcOnLoad, via calcChain). Paragrafi con immagini, campi, note o revisioni: solo modifica completa.
  Salva sul file dopo ogni correzione, Annulla fino a 20 passi, «Salva in…» in sola lettura. Nessuna libreria nuova.
  Test JVM (17) e prova sull'emulatore: tocca, scrive, Fatto, rilegge il file del telefono (docx e odt verificati).
- `Engine.open` manda testi e fogli alla vista rapida (salvo «Apri sempre nella modifica completa»); testi e fogli nuovi
  si creano anche senza motore. Presentazioni: motore.
- office-prova: `fonte` = motore | nativo (Office compilato senza motore, gira sull'x86 senza traduzione e si pubblica
  come `eurise-office-leggero-debug.apk` in apk-prova-office) | collabora (+ `versione`).
- **Motore**: si carica (solo arm64), ma si chiude con SIGABRT nel thread kitbroker ~100 ms dopo «New session created»,
  per tutti i formati. Collabora 25.04 ufficiale apre tutti i campioni sullo stesso emulatore: il ramo va bene, è la
  nostra compilazione. La pila di sistema sotto traduzione ARM non dice nulla; il gestore di EuriseDiag veniva sostituito.
  Nuova diagnosi in compilazione (giro 43484238959): svuota stderr al segnale, rimette i gestori; fonts.conf con le
  cartelle di Office.

**Per ripartire (13 novembre, sera)**
- **Consegna degli APK (richiesta del proprietario, 14 novembre)**: a ogni consegna l'APK da provare si allega
  direttamente nella chat (scaricato dalla pre-release e mandato come file), senza aspettare che lo chieda.
- Ramo `office` (da `brand`; merge in `brand` alla fine). Tocca solo `office/`, lettore PDF e Scanner dell'app
  principale, contratti in `core/suite` (OfficeContract, ScannerContract).
- APK di prova: pre-release `apk-prova-office`: `eurise-office-debug.apk` (Office, leggero) e
  `eurise-office-motore-debug.apk` (il motore, si installa anche da Office con «Scarica»). Il proprietario prova gli APK da
  un'altra chat. Le modifiche all'app principale sono solo sul ramo `office`.
- Motore corretto e diviso in APK compagno (strada A), verificato sull'emulatore (vedi sotto). Per riprovare:
  `gh workflow run office-prova.yml --ref office -f fonte=motore`, poi `riassunto.md` e le schermate della pre-release
  `office-prova-schermate` (scaricarle con `gh api .../releases/assets/ID`, `gh release download` passa da GraphQL).
- Strumenti: test JVM della vista rapida in locale con kotlinc scaricato da GitHub (Maven non raggiungibile; junit in
  /opt/gradle-*/lib); prova sull'emulatore: `office-prova.yml` con `fonte` motore | nativo | collabora (+ `versione`).

- **Motore a richiesta, cosa si è capito** (core co-25.04, `sal/android/libreofficekit-jni.c`, `sal/osl/unx/file.cxx`):
  il motore legge `/assets/…` con l'AssetManager di Android e mappa in memoria il file passato come `apkFile`
  (`lo_apkentry`, voci non compresse); l'interfaccia web viene da `file:///android_asset/dist`. Un AssetManager su un
  file qualsiasi chiede API nascoste, quindi due strade: **A** APK compagno «Eurise Office Motore» firmato con la stessa
  chiave (Office prende AssetManager, percorso e librerie da `createPackageContext`, controlla la firma; su F-Droid due
  pacchetti, nessuna patch al core); **B** zip scaricato dentro Office (patch a `file.cxx` per leggere gli asset con
  `lo_apkentry`, interfaccia web da file, librerie con `System.load` dalla cartella dell'app; un solo pacchetto, serve
  un posto da cui scaricarlo e una voce nel centro privacy). Da decidere con il proprietario.

**Fatto (13 novembre, sera tardi): causa della chiusura del motore trovata**
- La diagnosi (giro 43484238959, prova 43495166402) mostra che non è un SIGABRT ma un **SIGSEGV in `UnitKit::get()`**,
  chiamata da `Document::drainQueue()` subito dopo «New session created». Su mobile `UnitWSD::init` non viene mai
  chiamata (in `COOLWSD::innerInitialize` sta dentro `#if !MOBILEAPP`), la tabella dei test resta vuota e `get()` legge
  `GlobalArray[-1]`. Le altre chiamate del kit sono già protette con `if (!Util::isMobileApp())`, quella di `drainQueue`
  no (anche in cima al ramo co-25.04: l'app ufficiale viene da una versione precedente).
- Correzione: `office/app/eurise_online.py` (dopo il checkout di online): `drainQueue` salta il filtro su mobile, e
  `UnitKit::get()` su mobile restituisce un UnitKit vuoto se la tabella è vuota. La diagnosi non riempie più il registro
  con «gestore rimesso» (libsigchain lo fa sembrare sempre cambiato).
- **Decisione (proprietario, 13 novembre): motore a richiesta con la strada A**, app compagna «Eurise Office Motore»
  firmata con la stessa chiave; nessuna patch al core per gli asset.

**Fatto (13 novembre, notte): motore a richiesta, strada A (da provare)**
- Modulo nuovo `office/motore` → APK **«Eurise Office Motore»** (`eu.eurise.office.motore`, `.debug` in prova): contiene
  l'AAR di Collabora e dichiara LOActivity (esportata ma protetta dal permesso di firma della suite), SlideShowActivity e
  il FileProvider `.fileprovider` del guscio della Suite. Nessuna icona nel cassetto, **nessun permesso INTERNET**.
  Librerie native compresse nell'APK (`useLegacyPackaging = true`) per scaricare meno: misure nel riepilogo di office-app.
  Esiste solo dentro office-app.yml (settings lo include con `EURISE_OFFICE_AAR`).
- Il motore gira **nel suo processo e legge i suoi asset dal suo APK**, come l'app di Collabora: Office lo apre con un
  intent esplicito (`setClassName(motore, LOActivity)`) passando l'Uri con i permessi di lettura/scrittura. Nessun
  `createPackageContext`, nessuna patch al core.
- `office/apk` ora è **sempre leggero** (niente AAR, niente appcompat). `Engine.available(context)` = motore installato e
  `checkSignatures` uguale a Office. `EngineInstaller`: scarica da `BuildConfig.ENGINE_URL` (debug: pre-release
  `apk-prova-office/eurise-office-motore-debug.apk`; ufficiale: `releases/latest/download/eurise-office-motore.apk`),
  segue i rimandi solo in https, **controlla pacchetto e firme dell'APK prima di installarlo** (altrimenti lo cancella),
  installa con PackageInstaller (Android chiede conferma; serve REQUEST_INSTALL_PACKAGES, INTERNET solo per questo).
- Tavola **OffMotore** in Compose (`home/EngineSheet.kt`), con gli stati non disegnati nello stesso foglio: rete a
  consumo («Scarica con la rete mobile»), avanzamento con Annulla, conferma di Android, errore (rete, firma, installazione,
  annullata), pronto con «Apri il documento»: il documento arrivato con «Apri con» aspetta con i suoi permessi e si apre
  nella modifica completa appena il motore c'è. Pesi nei testi (70 MB / 270 MB) da correggere con le misure vere.
- office-app.yml pubblica `eurise-office-debug.apk` (Office) e `eurise-office-motore-debug.apk` in apk-prova-office e
  toglie `eurise-office-leggero-debug.apk`. office-prova installa entrambi; con `fonte=motore` imposta «Apri sempre nella
  modifica completa» (`COMPLETA=1`), così tutti i formati passano dal motore.
- **Da fare al merge in `brand`**: `apk-prova.yml` prende da office-app il primo `*.apk` dell'artefatto: va presa
  `eurise-office-debug.apk` e aggiunta `eurise-office-motore-debug.apk`. **Centro privacy**: il download del motore va
  aggiunto come servizio (PrivacyService + PrivacyRoute in feature/privacy, file della chat del brand: si fa al merge).
  F-Droid: il motore va pubblicato come secondo pacchetto (se F-Droid firma con la sua chiave, Office lo deve sapere).

**Verificato sull'emulatore (13 novembre, notte)**
- Prova 43501850496 (APK unico del giro 43497554743, tutti i formati nella modifica completa): docx, xlsx, pptx, odt, ods
  si aprono e si disegnano nel motore, nessuna chiusura. **Il motore funziona.**
- Prova 43506139456 (due APK del giro 43499114301): Office passa il documento al processo di
  `eu.eurise.office.motore.debug`, che apre e disegna tutti e cinque i formati; il PDF resta nell'editor nativo.
- Misure: Office 17 MB (debug); **Motore 113 MB da scaricare, circa 315 MB sul telefono** (191 MB di
  `liblo-native-code.so` estratta). I 66 MB della tavola venivano da xz: testi del foglio corretti (115/320 MB).
  Per scendere: librerie non compresse nell'APK (niente estrazione, ma download ~200 MB), oppure togliere dal core
  quello che non serve (lingue, filtri rari): da valutare.
- Non ancora provato: il percorso «Scarica» dentro Office (download, controllo firme, conferma di Android). La prova
  installa il motore con adb. DIAGNOSI spenta in office-app.yml: giro 43507364768 (APK in apk-prova-office), prova
  43510672834 di nuovo tutta buona.

**Prova sul telefono del proprietario (14 novembre, notte)**
- «Scarica» funziona: download di 113 MB, permesso «app sconosciute», installazione, documenti e PDF si aprono; la
  presentazione si apre veloce ma con l'interfaccia di Collabora non si riesce a selezionare né usare i comandi. Sulla
  prova (usa_motore in prova.sh: matita, doppio tocco, tocco lungo) il motore risponde: il problema è l'interfaccia.
- Richieste: nel PDF **solo la dock**, il pannello di una scheda compare quando la si tocca; **l'evidenziatore
  spariva**; Scanner da «Pagine» diceva «Serve l'app Eurise»; **anche nella modifica completa la nostra interfaccia**.
- Fatto: `PdfDisplay` (copia per lo schermo con le annotazioni stampate: il PdfRenderer di Android non le disegna;
  il file vero le tiene come annotazioni), dock del PDF con pannello a comparsa (`PdfModel.panel`). Scanner: la porta
  `ScanForResultActivity` c'è solo sul ramo `office`; l'app Eurise del ramo `brand` non l'ha → ora Office chiede di
  aggiornarla (arriva con il merge).
- Fatto: **interfaccia Eurise nel motore sul telefono** (`office/app/web/Control.Eurise.js`, sezione «Telefono», e
  `eurise.css`): intestazione nella riga `#toolbar-row` (indietro = BYE, nome, «Salvato», ricerca, annulla, condividi),
  dock con schede per tipo (testo, foglio, presentazione/disegno) e pannello a comparsa con lo stato dei comandi
  (`commandstatechanged`), apertura direttamente in modifica (`setPermission` avvolto → `_switchToEditMode`),
  salvataggio da sé 4 s dopo l'ultima modifica (`.uno:Save`). I PDF nel motore tengono l'interfaccia di Collabora.
  Stylelint 13.7 e ESLint 7 di Collabora si possono provare in locale (npm) prima di spingere.
- La prova rapida `fonte=nativo` ora compila e **pubblica Office** in apk-prova-office (Office non esce da «Compila
  APK» e office-app impiega 25 minuti).

- Verificato sull'emulatore (prova 43539935216, motore del giro 43537001256): dock e pannelli per tipo, doppio tocco
  entra nel testo della diapositiva con tastiera, tocco lungo apre Taglia/Copia/Incolla, schede dei fogli e miniature
  sopra la dock, nessuna chiusura. Consegnati al proprietario: Office (lampo dell'evidenziatore tolto: chiave delle
  pagine = indice, segno tenuto finché arriva il ridisegno) e il motore con l'interfaccia Eurise.
- In corso: giro office-app per il commit cb2179c (nome del documento da `file_path`, pulsanti senza cornici di
  Collabora). office-app ora pubblica **solo il motore**; Office lo pubblica `office-prova` con `fonte=nativo`.
  Attenzione: un push su `office/prova/**` fa partire una prova che annulla quella in corso (stesso gruppo): annullarla.

**14 novembre, mattina**
- **Chiusura del motore durante le modifiche**: era il salvataggio automatico con `uno('.uno:Save')`. Collabora lo
  rifiuta con un'asserzione (`DocumentBroker::forwardToChild`) e il processo muore. Ora `saveNow()` manda
  `save dontTerminateEdit=1 dontSaveIfUnmodified=1` (come LOActivity.onPause), 8 s dopo l'ultima modifica.
  **Mai `.uno:Save` dal nostro codice.** La prova scrive nel motore e aspetta 12 s: verificata, motore vivo.
- Vista rapida: senza `enableEdgeToEdge` (adjustResize), sul telefono del proprietario la barra di modifica finiva
  sotto la tastiera.
- **Tablet**: barra a nastro Eurise (Control.Eurise.js, sezione «Tablet»; RIBBONS per testo, foglio, presentazione;
  icone dei comandi da `app.LOUtil`), provata con `schermo=tablet` (emulatore a 1280x800). Nascosta anche `.main-nav`
  (schede di Collabora). Mancano i menu a tendina di carattere e dimensione.
- Ricerca (OffCerca): «Nel documento» in cima, foglio dal basso sul telefono. Chiedi all'AI resta «in arrivo».
- **Approvate dal proprietario (14 novembre)**: **OffTelefonoGruppi** («un grandissimo sì»: dalla dock del telefono
  compaiono i gruppi del nastro come card, nello stile del gruppo Carattere di OffComputer: tendine di carattere e
  dimensione, togli formattazione, B I U S, apice, pedice, colore, evidenzia, etichetta e «altre opzioni» in basso;
  pastiglie dei gruppi della scheda sopra la card, scorrimento laterale tra le card, pulsanti da 44, card sopra la
  dock) e **OffLetturaPresentazione** (vista rapida delle presentazioni: diapositive 16:9 una sotto l'altra, note del
  relatore, Presenta, Completa, Condividi, ricerca).
- Correzioni del proprietario dopo la prova sul telefono (tutte fatte, da riprovare): nel PDF solo la dock e i pannelli
  a comparsa; evidenziatore che spariva e poi lampeggiava; barra di modifica della vista rapida sotto la tastiera;
  motore che si chiudeva dopo qualche secondo di modifica; la nostra interfaccia anche nella modifica completa.
  Scanner da «Pagine» di Office: si prova dopo il merge in `brand` (l'app Eurise del ramo brand non ha ancora
  ScanForResultActivity).
- Sulla pagina Office della tela sono comparse, da un'altra chat, **OffRapporto** e **OffRapportoVedi** (rapporto
  quando Office si è chiuso, da approvare): chiedere al proprietario chi le porta avanti prima di toccarle.
- Ritocchi del tablet (`.main-nav` nascosta, Condividi leggibile, annulla e ripeti senza cornici): provati con
  `schermo=tablet` (prova 43580487360, motore del giro 43577666467) e consegnati.

**14 novembre, tarda mattina (nuova chat)**
- **OffTelefonoGruppi in codice** (Control.Eurise.js, eurise.css): le schede della dock del telefono prendono i gruppi dai
  RIBBONS del tablet (`phoneTabs`): testo = Testo (Carattere, Paragrafo, Stili, Appunti), Inserisci, Revisione, Suite,
  Altro (Layout, Vista, Documento); foglio = Celle, Inserisci, Dati (Formule + Dati), Suite, Altro (Revisione, Vista,
  Documento); presentazione = Diapositiva (Diapositive, Presentazione), Testo, Inserisci, Suite, Altro. Toccando una
  scheda: pastiglie dei gruppi sopra, card larghe min(330 px, schermo − 52) che scorrono di lato (scroll-snap, la
  pastiglia segue lo scorrimento), pulsanti da 44, B I U S x² x₂ come segni, etichetta e «altre opzioni» in basso.
  Gruppo Carattere con **tendine di carattere** (elenco dei caratteri del motore, `getToolbarCommandValues`, con ricerca;
  si applica con `map.applyFont`) **e dimensione** (`applyFontSize`), anche sul nastro del tablet; togli formattazione
  (`.uno:ResetAttributes`, `.uno:SetDefault` nelle presentazioni); colore ed evidenzia con le tinte della suite
  (`.uno:FontColor`/`.uno:Color` e `.uno:CharBackColor`/`.uno:BackgroundColor` con il parametro `X.Color`, come
  Widget.ColorPickerButton di Collabora). Provato in locale con eslint 7 e stylelint 13.7 (regole di Collabora).
  La prova sul telefono fotografa anche `-uso-1-tendina` e `-uso-1-gruppi`.
- **OffLetturaPresentazione in codice** (`rapida/Slides.kt`, `rapida/SlidesView.kt`): pptx e odp si aprono nella vista
  rapida in sola lettura: diapositive nelle loro proporzioni (sldSz / page-layout), titolo, sottotitolo, testi con
  elenchi e livelli, tabelle, immagini (decodificate ridotte, segnaposto per EMF/WMF/SVG), sfondo pieno se dichiarato
  dalla diapositiva, note del relatore, diapositive nascoste segnate; «diapositiva N di M», ricerca con evidenziazione;
  **Presenta** a schermo intero in orizzontale (tocco a destra/sinistra, scorrimento, salta le nascoste). Completa e
  Aspetto esatto aprono il motore. Le presentazioni **nuove** vanno sempre nel motore. Test JVM `SlidesTest` (4).
  Limite: l'impaginazione è semplificata (forme in colonna dall'alto in basso, sfondi e segnaposto ereditati dal layout
  e dal master non letti): per l'aspetto vero c'è il motore.

- Verificato sull'emulatore: prova 43586138828 (motore del giro 43583760554, telefono): card, tendina dei caratteri,
  scorrimento e Carattere per primo nel foglio; motore vivo dopo 12 s di modifica in tutti e tre i formati. Prova
  43583694984 (`fonte=nativo`): slide.pptx si apre in QuickActivity senza motore.
- **Consegnati al proprietario (14 novembre, mattina)**: `eurise-office-debug.apk` (Office con la vista rapida delle
  presentazioni, pubblicato alle 10:10 UTC dalla prova 43583694984) e `eurise-office-motore-debug.apk` (giro 43583760554,
  card e tendine). Prima, il motore dei ritocchi del tablet (giro 43577666467).

**14 novembre, primo pomeriggio: Office sul computer, prototipo (OffComputer, approvato «vai»)**
- Strada: **Collabora Office per Linux da Flathub** (`com.collaboraoffice.Office`, coda-26.04.5.3, guscio Qt `coda-qt`
  con QtWebEngine) **con la nostra interfaccia web sopra**: stesso motore e stessa interfaccia di Collabora, come su
  Android. Il guscio carica `/app/share/coolwsd/browser/dist/cool-qt.html` (non `cool.html`, che è quella del server);
  lì si aggiungono `Control.Eurise.js` (subito dopo `bundle.js`, `defer`) ed `eurise.css`.
- Prova automatica `office-computer.yml` + `office/computer/prova.sh` (si avvia a mano o con un push su
  `office/computer/**` o `office/app/web/**`): installa il pacchetto da Flathub, inietta la nostra interfaccia, apre
  lettera.docx, conti.xlsx e slide.pptx su Xvfb 1440×900 (`--filesystem=$HOME/Documents`, Esc sul benvenuto),
  fotografa aperto e con Ctrl K, e pubblica schermate, log e riassunto in **`office-computer-schermate`**. Lo script
  `eurise-diag.js` (solo nella prova) scrive in console `EURISE-DIAG` con lo stato della nostra interfaccia e
  `euriseOffice.trace`. Prima prova buona: giro 43597390022 del 14 novembre (nastro Eurise in tutti e tre i formati).
- Nel codice condiviso (Control.Eurise.js): nel guscio Qt (`ThisIsTheQtApp`) si accende il nastro del tablet con la
  classe `eurise-desk`, mai la dock del telefono; i messaggi `EURISE` non partono (nel guscio Qt andrebbero al motore);
  l'avvio aspetta `window.mode` pronto e usa `isSmallScreenDevice` dove `isMobile` non c'è più (Collabora 26.04).
  Su Android il comportamento non cambia, ma **il motore Android con queste modifiche non è stato ancora compilato
  né provato** (giri office-app annullati): al prossimo giro del motore, prova `fonte=motore` sul telefono e sul tablet.
- Differenze ancora da chiudere rispetto alla tavola OffComputer: una sola riga per schede, annulla/ripeti, Cerca un
  comando, stato di salvataggio e Condividi (ora sono intestazione + schede come sul tablet); colonna a sinistra
  Struttura / Collegato a / In Eurise File al posto del pannello Proprietà di Collabora (ora a destra) e del
  Navigatore; il giro guidato di Collabora («Welcome to Collabora Online») da spegnere; le icone della Suite non si
  vedono (cartella delle immagini diversa nella 26.04); interfaccia in italiano nella prova (LANG); le schede dei
  documenti in alto e «Apri da Eurise File» sono del guscio (passo successivo: guscio nostro, Flatpak Eurise).

**Indicazioni del proprietario sul prototipo del computer (14 novembre, pomeriggio)**
- **Colonna Properties di Collabora: si tiene**, con tutte le sue funzioni, ma **ridisegnata con il nostro stile** (isole
  bianche sul Perla, etichette e controlli come il nastro, tendine come le nostre). **La nostra colonna di sinistra della
  tavola** (Struttura, Collegato a, In Eurise File) **va dentro questa colonna a destra**, come sezioni sue: niente
  colonna a sinistra.
- **Nastro più compatto**: oggi ci sono «praterie» di spazio bianco inutile, brutte da vedere (gruppi larghi e alti
  più del contenuto, intestazione e schede su due righe con molto vuoto, gruppo Suite enorme con poche voci). Stringere
  per spazio ed estetica: una riga sola per schede e azioni (come la tavola), gruppi alti quanto serve, meno margini.
- Il resto come proposto: giro guidato di Collabora spento, icone della Suite (cartella immagini della 26.04),
  interfaccia in italiano nella prova; poi il guscio nostro e il Flatpak Eurise.

**14 novembre, pomeriggio: indicazioni applicate al prototipo del computer (nuova chat)**
- Tutto nel codice condiviso dietro la classe `eurise-desk` (solo guscio Qt): telefono e tablet non cambiano.
- **Una riga sola** (`#eurise-header.desk`): File, schede, poi annulla/ripeti, Cerca un comando (Ctrl K), stato con la
  cartella («Salvato · Documents») e Condividi. Il nome del documento sta nel titolo della finestra (poi nella scheda
  del guscio).
- **Nastro compatto** (alto ~90 px invece di ~120, con l'intestazione ~140 px invece di ~230): voci piccole da 32×30,
  grandi da 62; voci piccole **con il nome** dove la tavola lo mostra (`lab()`: Taglia, Copia, Formato, Trova,
  Sostituisci, Collegamento, Da fare, Evento, Note, Viaggio, Grafico); **stili come tessere «Aa»** (Testo, Titolo 1,
  Titolo 2 + «tutti gli stili» = pannello Stili); **gruppo Suite stretto** con icone nostre (`SUITE_ICONS`, SVG nel
  codice: niente cartella delle immagini) e presente anche in Home (`SUITE_HOME`, solo computer). Voci e nomi diversi
  sul computer: `deskItems`, `deskLabel`, `deskOnly`, `deskMore`.
- **Colonna Properties di Collabora tenuta e ridisegnata** (`#sidebar-dock-wrapper` 344 px, Perla; ogni pannello
  `.ui-expander-container` un'isola bianca; titolo «Proprietà» piccolo in maiuscoletto; tendine, campi e pulsanti come
  il nastro). In cima, come sezioni sue (`#eurise-sidebox`, richiudibili): **Struttura** = il Navigatore del motore
  (`#navigator-panel` spostato lì, aperto con `.uno:Navigator`; categorie vuote nascoste: titoli nel testo, fogli nel
  foglio di calcolo), **Collegato a** (per ora «Nessun collegamento»: i dati arrivano con il guscio) e **In Eurise
  File** (cartella del file). **Niente colonna a sinistra**, tranne le diapositive nelle presentazioni (da confermare).
- **Giro guidato** spento con la preferenza di Collabora `onboardingTourSeen` (Control.UIManager) più il salto
  automatico come riserva. **Italiano** nella prova (`flatpak config languages it;en`, LANG); la pagina del guscio non
  ha un carattere senza grazie di base: lo diamo noi ai riquadri.
- Prova: 6 schermate buone (prova 43602581077). Nella 26.04 `console.log` non arriva al registro: la diagnosi passa
  da `app.console.log` (righe `EURISE-DIAG` ed `EURISE-DOM` con la struttura delle colonne e le altezze).
- Riferimenti nel sorgente di Collabora: il ramo 26.04 non è pubblico; per il DOM della barra laterale e del Navigatore
  basta il tag `coda-25.04.9.2-2` di CollaboraOnline/online (Control.SidebarBase.ts, Control.NavigatorPanel.ts,
  jssidebar.css); il resto si legge da `bundle.js` del pacchetto Flathub (lo fa prova.sh in `giro-guidato.txt`).

**14 novembre, pomeriggio: righello verticale e icone Eurise (richieste del proprietario)**
- **Righelli** sempre accesi nei testi sul computer: preferenza `ShowRuler` impostata prima dell'apertura (Collabora crea i
  righelli solo se è accesa) più `uiManager.showRuler()`; la 26.04 li disegna al primo evento della pagina, quindi un
  `resize` dopo l'apertura (schermata `-1-mouse` della prova: righello verticale e orizzontale visibili).
- **Icone Eurise al posto di quelle di Collabora, su computer, tablet e telefono** (codice condiviso): `ICONS` in
  Control.Eurise.js, 110 icone disegnate (24×24, tratto 1,7 Notte, dettagli azzurro, campiture leggere, tinte della suite
  per colore del testo ed evidenzia, variante per il tema scuro), servite avvolgendo `app.LOUtil.getImageURL` (un punto
  solo: nastro, colonna Properties, menu, dialoghi). Le icone chieste che non abbiamo restano di Collabora e la prova le
  elenca (`missingIcons` nella diagnosi: soprattutto quelle del nastro di Collabora, nascosto). Anteprima del set:
  rendering locale con rsvg-convert. `icon-maskable` della 26.04 colora le icone solo nel contrasto elevato.
- Righelli sullo schermo virtuale della prova: compaiono al primo movimento del mouse (schermata `-1-mouse`), non nella
  schermata senza mouse nemmeno con il `resize`; su un computer vero il puntatore c'è sempre.
- **Verificato e consegnato (14 novembre, 15:30 UTC)**: motore del giro 43607181634 (icone nuove e codice del computer)
  provato con `fonte=motore` su telefono (prova 43609208559) e tablet (prova 43610165572): interfaccia come prima, icone
  nostre nei pannelli e nel nastro, motore vivo dopo 12 s di modifica in testo, foglio e presentazione. Consegnati:
  `eurise-office-motore-debug.apk` (cambiato) ed `eurise-office-debug.apk` (Office, invariato dalle 10:10).

**14 novembre, sera: accento delle icone come i colori della suite (richiesta del proprietario)**
- Confermato dal proprietario: niente colonna a sinistra, tranne le miniature delle diapositive nelle presentazioni.
- Icone: il tratto resta blu Notte, i **dettagli prendono il colore d'accento** (le otto tinte della suite senza
  Grafite più Arancio, Viola, Cuoio, Verde inglese, Azzurro costiera della Scrivania). In Control.Eurise.js `ACCENT`,
  `ACCENTS`, `setAccent()` (ridisegna anche le icone già sullo schermo, `ICON_OF`).
  - **Telefono e tablet**: di base **come la Scrivania**, oppure una tinta scelta nelle impostazioni di Office
    (`AccentChooser`, `OfficePrefs.accent`). Office la manda al motore con il documento (`Engine.open`, extra
    `eu.eurise.extra.ACCENT_LIGHT/DARK`); l'interfaccia la chiede al guscio (`EuriseSuite.java`, azione «aspetto»).
  - **Computer**: menu File › «Colore delle icone»; resta nella memoria del guscio (`localStorage`, `eurise-accento`).
    Di base Blu notte.
  - **Contratto nuovo `core/suite/AppearanceContract`** (accento della Scrivania e tinte). Il fornitore va nell'app
    Eurise (cartella `app`, della chat del brand: qui non si tocca) — **da fare al merge**: `AppearanceProvider` sul
    modello di `PrivacyProvider` (controllo del permesso della suite in `call`), autorità `${applicationId}.appearance`,
    `exported`, `android:permission="${suitePermission}"`; `accent` legge `eurise_launcher`/`accent` con
    `Accent.decode` e risponde `light`/`dark` (`color(false/true).toArgb()`) e `name` (`encode()`); `palette` risponde
    nomi (`Accent.Suite/Extra(...).encode()`), etichette, chiari e scuri di CalendarTint (senza Grafite) ed ExtraTint.
    Finché non c'è, Office usa Ottone (l'accento di base della Scrivania) e offre le sette tinte della suite.
  - Alias: Collabora chiede alcune icone con altri nomi (`iconURLAliases` di LOUtil: incrementindent → leftindent,
    backgroundcolor → fillcolor, hyperlinkdialog → inserthyperlink…): sono in `ICONS` come rimandi.
  - Verificato: computer (prova 43613483354; nel foglio la prova passa a Cuoio: barretta della U marrone, nel testo
    azzurra); telefono con il motore del giro 43613483349 (prova 43616215650): dettagli in Ottone (l'emulatore non ha
    l'app Eurise), motore vivo dopo 12 s nei tre formati. Consegnati (14 novembre, 16:45 UTC): Office (prova
    43612114571, con «Colore d'accento delle icone» nelle impostazioni) e motore, **cambiati tutti e due**. Il tablet il
    proprietario lo prova quando arriva il Volla.

**14 novembre, sera: richieste del proprietario dopo la prova sul telefono (foto del documento nel motore)**
- **Dock della schermata iniziale** (Recenti, File dal telefono, File dal cloud: tocco = cartella del cloud di riferimento,
  tocco lungo = scelta con la stellina del preferito; Eurise File con le cartelle sincronizzate se c'è, altrimenti l'app
  del cloud): **la fa un'altra chat**, conferma del proprietario. I suoi file non salvati (`Clouds.kt`, `CloudSheet.kt`,
  `HomeScreen.kt`, `Suite.kt`, `OfficePrefs.kt`, `FilesContract.kt`) sono nella stessa copia del repository: in questa
  chat si salvano solo i propri file, uno per uno, mai `git add -A`.
- **Caricamento del motore nei nostri colori** (`office/motore/src/main/res`): il verde era l'accento di base di AppCompat
  (`accent_material_light`, il tema non ne dichiarava uno). Tema Perla/Notte con accento azzurro, barre di sistema dello
  stesso colore, dialoghi come isole arrotondate, e `lolib_dialog_loading` sostituito (le risorse dell'app vincono su
  quelle della libreria): icona di Office, «Apro il documento…», barra sottile nell'accento; testi anche in `values-it`
  (altrimenti vince il `values-it` di Collabora).
- **Intestazione del telefono come OffTelefono**: Collabora dava ai pulsanti della sua riga un fondo grigio con selettori
  più forti; ora `!important` su fondo, misura e raggio, Perla/Notte, nome e stato nel nostro carattere. Il segnaposto del
  cursore (`.leaflet-cursor-handler`, la goccia scura) è una goccia sottile nell'accento, stessa misura e punta.
- **Chiusura durante la modifica**: la prova nuova di lavoro lungo (`lavoro_lungo` in office/prova/prova.sh: dieci giri di
  scrittura in testo.odt, ognuno con il salvataggio automatico) sull'emulatore **non** la riproduce (prova 43621698180:
  motore vivo, dieci salvataggi riusciti). Il salvataggio verso l'originale (`copyTempBackToIntent`) prende tutte le
  eccezioni. Punto scoperto trovato: nessuno gestiva `onRenderProcessGone` (né Collabora né noi), e WebView in quel caso
  fa cadere tutta l'app; sui telefoni veri Android chiude il processo che disegna la pagina quando manca memoria. Ora
  `COWebViewClient` lo gestisce (`eurise_patch.py` → `EuriseSuite.renderGone`): avviso e chiusura in ordine, il documento
  è già salvato. **Ipotesi da confermare**: se si chiude ancora, serve il registro del telefono (rapporto OffRapporto,
  approvato, o adb logcat).
- **Tavole aggiornate** sulla pagina Office, fila «Eurise Office com'è oggi» (y 7900): OffOggiTelefono, OffOggiHome (con la
  dock nuova e la scelta del cloud), OffOggiCaricamento, OffOggiTablet, OffOggiComputer. Generate da
  `/home/claude/tela/gen/gen.py` con le icone di `ICONS` (non nel repository).

- **Tablet e computer, una riga sola** (proposta del proprietario, sera): via la riga del titolo con lo spazio vuoto.
  `#eurise-header.riga` (`.desk` sul computer): File e schede a sinistra; a destra la pillola chiara (`.eurise-pill`) con
  nome, «Salvato» (sul computer con la cartella) e annulla/ripeti; «Cerca un comando» più corto (Ctrl K solo nel
  suggerimento); Condividi con la sola icona (`.eurise-share.icon`). Verificato sul computer (prova 43626971065: ci sta
  tutto anche nel foglio). Tavole OffOggiTablet e OffOggiComputer aggiornate.

- **Consegnato (14 novembre, 21:30 UTC)**: motore del giro 43627518156 (era in coda dietro il giro del ramo brand, stessa
  coda `group: office-app`), provato su telefono (prova 43640664152) e tablet (prova 43641842529): intestazione Perla
  senza cornici, riga unica sul tablet, motore vivo nei tre formati e nei dieci giri di lavoro lungo. Office invariato
  (15:51). **Da rifare**: il segnaposto del cursore resta la goccia grigia di Collabora (la regola su
  `.leaflet-cursor-handler` non lo prende: nella 25.04 Android ha un altro elemento, da trovare nel DOM); il dialogo di
  caricamento nuovo non compare nelle schermate (la prova non fotografa durante l'apertura).

**15 novembre, notte: Flatpak Eurise Office (strada 1) e cursore**
- Decisione del proprietario: **prima il prototipo veloce (strada 1), poi la compilazione dai sorgenti (strada 2)**.
  - Strada 1: `office/computer/flatpak/costruisci.sh` copia Collabora Office per Linux già compilato da Flathub (motore,
    guscio Qt `coda-qt`, QtWebEngine della BaseApp) in un'app nuova **`eu.eurise.Office`**: interfaccia Eurise dentro
    (`office/computer/inietta.py`, usato anche dalla prova), nome «Eurise Office», icona (`eu.eurise.Office.svg`, la
    stessa dell'APK su quadrato Notte), voce nel menu con i tipi di file di Collabora, metainfo, permessi e variabili dal
    metadata di Collabora più `--own-name=com.collaboraoffice.Office` (il guscio Qt tiene un'istanza sola con quel nome,
    DBusService.cpp). Low-level: `build-init` (runtime anche come «sdk»: niente SDK da scaricare), `build-finish`,
    `build-export`, `build-bundle`. Esce `eurise-office.flatpak` (~300 MB) nella pre-release **`flatpak-prova-office`**;
    si installa con `flatpak install --user eurise-office.flatpak` (il runtime org.kde.Platform 6.11 arriva da Flathub).
  - `office-computer.yml` ora costruisce il Flatpak, lo installa e lo prova (`prova.sh`, di base `APP=eu.eurise.Office`).
    Primo giro buono (43654401355): testo, foglio e presentazione con la nostra interfaccia, righelli visibili.
  - Menu File sul computer: Apri da Eurise File (finestra di scelta del sistema, `uno .uno:Open` del guscio Qt),
    Nuovo documento/foglio/presentazione, Salva con nome.
  - Limiti della strada 1: guscio di Collabora (una finestra per documento, niente schede), «Collabora Office» ancora in
    qualche testo del guscio (titolo, Informazioni), non pubblicabile su Flathub.
  - Strada 2 (dopo): ricetta Flathub nostra dai sorgenti (`gerrit.collaboraoffice.com/online`, tag `coda-26.04.5.3-1`,
    commit 9a9894e: non è sul mirror GitHub; il guscio Qt è in `qt/`, ramo `distro/collabora/coda-25.04` per leggerlo),
    guscio con le schede dei documenti; giri di ore come il motore Android.
- **Cursore sul telefono e sul tablet**: la 25.04 che compiliamo chiama il segnaposto `.cursor-handler`; regola rifatta con
  la punta in alto come quella di Collabora (prima la mia aveva la punta 18 px più in basso); maniglie della selezione
  (`.text-selection-handle-start/end`) nell'accento. Motore del giro 43653277442, prova sul telefono 43655375061: fondo
  del caricamento Perla (niente verde; il dialogo non si vede perché il documento di prova si apre subito), dieci giri di
  lavoro lungo con il motore vivo.

**15 novembre, notte: strada 2 avviata, schede dei documenti**
- **Schede**: il guscio Qt della 26.04 le ha già (`TabManager`, `TabbedWindow`, striscia HTML `qtapp-tabstrip.html` +
  `browser/css/qtapp-tabstrip.css` + `browser/src/qtapp/tabstrip.js`, collegata al C++ con QWebChannel); compare con più
  di un documento (il secondo arriva per D-Bus al guscio aperto). Stile Eurise in `office/computer/eurise-tabstrip.css`
  (fascia Notte, linguetta attiva Perla, tavola OffComputer), aggiunto da `inietta.py` in tutte e due le strade.
  Verificato nella strada 1 (prova 43661426093, `schede.png`: lettera e foglio nella stessa finestra).
- **Sorgenti del guscio 26.04**: solo su gerrit.collaboraoffice.com (non raggiungibile da qui, sì dalle Actions):
  `office-guscio.yml` li mette nella pre-release `guscio-qt-sorgenti` (cartella qt/, browser/src/app, browser/html e i
  file della striscia).
- **Strada 2**: `office/computer/sorgenti/ricetta.py` (ricetta eu.eurise.Office dalla ricetta Flathub di Collabora,
  fissata al commit 1718414 del 6 novembre: nome «Eurise Office», venditore «Eurise», nome D-Bus del guscio
  eu.eurise.Office, patch del guscio da `sorgenti/patch/`, modulo Eurise in fondo), `compila.sh` e `office-sorgenti.yml`
  (flatpak-builder a tappe di 350 minuti, ccache a pezzi nella pre-release `flatpak-sorgenti-cache`, pacchetto finito in
  `flatpak-sorgenti-office`). Patch `01-schede-sempre`: la striscia si vede anche con un documento solo. Primo giro
  43657518871 partito alle 00:13 UTC; il secondo (con la patch) è in coda.
- **15 novembre, mattina – guasto e correzione**: i giri 43657518871 e 43661425886 hanno compilato tutto il motore (ccache
  salvata, ≈3,7 GB in due pezzi) e si sono fermati nella parte web del guscio, a `dist/global.js`: esbuild-wasm 0.28.2
  (il guscio chiede ^0.28.1) sotto Node 20 scrive il file e poi si schianta in uscita («Fatal JavaScript invalid size
  error», crbug.com/1201626). Riprodotto qui: 0.28.1 con Node 20 e 0.28.2 con Node 22 finiscono puliti. `ricetta.py`
  ora usa l'estensione node22 dell'SDK al posto di node20. `office-guscio.yml` mette nella pre-release anche
  browser/Makefile.am, package.json e browser/js.
- **15 novembre, 07:28 UTC – strada 2 compilata**: giro 43686734687 riuscito, pacchetto `eurise-office-sorgenti.flatpak`
  (296 MB) nella pre-release `flatpak-sorgenti-office`. Prova (`office-computer.yml` a mano con `pacchetto=sorgenti`,
  giro 43690650632, schermate in `office-sorgenti-schermate`): documento, foglio e presentazione si aprono con
  l'interfaccia Eurise e la striscia delle schede c'è anche con un documento solo (patch 01). Difetto: il secondo
  documento si apriva in una finestra nuova perché `ricetta.py` cambiava il nome D-Bus solo in DBusService.cpp e non
  l'interfaccia in DBusService.hpp («No such interface 'eu.eurise.Office'»). Corretto (anche nome della voce e icona
  della finestra in coda-qt.cpp); nuovo giro lanciato.
- **15 novembre, 08:41 UTC – strada 2 pronta**: giro 43691173909 riuscito; prova 43695180634 (`pacchetto=sorgenti`):
  lettera e foglio nella stessa finestra, in due schede Eurise (`schede.png` in `office-sorgenti-schermate`). Pacchetto
  consegnato al proprietario: `flatpak install --user eurise-office-sorgenti.flatpak` (runtime KDE 6.11 e BaseApp da
  Flathub). Si rifà a mano con `office-sorgenti.yml` (≈45 minuti con la ccache), la prova con `office-computer.yml`
  e `pacchetto=sorgenti`.
- **15 novembre, mattina – prima prova del proprietario sul computer (Ubuntu)**: funziona, ma: funzioni troppo ridotte
  rispetto a Word; restano pezzi di Collabora (pagina iniziale viola «Collabora Office», «New», modelli inglesi,
  benvenuto col logo, Trova e sostituisci e Stili coi testi inglesi «Find», «Highlight styles», «Filter»); titolo da
  cambiare direttamente nella pillola; angoli tondi e stile nostro nelle finestre; le tendine a foglio centrale vanno
  bene sul tablet ma non sul computer; si crea solo il documento di testo, mancano foglio e presentazione. Notati anche:
  etichette sovrapposte nel nastro (Collegamento/Commento, Colonne/Interruzione). Tavole sulla tela, pagina Office,
  fila a y 9260: OffPCInizio, OffPCNastro, OffPCTendine, OffPCFile, OffPCFinestre (da approvare). Generatore in
  /home/claude/tela/gen/gen_pc.py (non nel repo).
- **15 novembre, tarda mattinata – tavole OffPC approvate («via direttamente»), in codice** (solo sul computer, il
  telefono e il tablet non cambiano):
  - Inizio Eurise (`startPage` in Control.Eurise.js, con `starterMode`): Documento, Foglio, Presentazione
    (`newdoc type=writer|calc|impress`), modelli del pacchetto (`window.CODA_TEMPLATES`), recenti
    (`postMobileCall('GETRECENTDOCS')`, `opendoc file=`), Apri (`uno .uno:Open`); copre il backstage di Collabora.
  - Nastri completi `DESK_RIBBONS` (documento: Home, Inserisci, Progetta, Layout, Riferimenti, Revisione, Vista, Suite;
    foglio: Home, Inserisci, Layout di pagina, Formule, Dati, Revisione, Vista; presentazione: Home, Inserisci,
    Progetta, Transizioni, Animazioni, Presenta, Revisione, Vista). Voci a tre righe; tendine per Margini,
    Orientamento, Dimensioni, Forme, A capo, Interlinea, Maiuscole, Campo (comandi da Definitions.Menu.ts della 26.04).
    Circa 80 icone nostre nuove in `ICONS`; `commandIcon` usa direttamente le nostre.
  - Tendine attaccate al comando (`popover`): carattere (nel documento, recenti, tutti nel loro stile), dimensione
    (anche scritta), colori, menu File (Nuovo, Apri, Recenti, Salva, Salva con nome, Rinomina F2, Esporta, Stampa,
    Proprietà, Colore delle icone, Chiudi), con frecce, Invio ed Esc.
  - Rinomina dalla pillola: `saveas` nella stessa cartella (il guscio riapre lì il documento) più il messaggio
    `EURISERINOMINA`; la patch `02-rinomina.patch` (solo strada 2) toglie il file vecchio e la sua riga tra i recenti.
  - Trova e sostituisci come barra in alto (Ctrl F, Ctrl H; `app.searchService.search`), «Altre opzioni» apre la
    finestra di Collabora.
  - Finestre di Collabora nello stile della suite (variabili --color-*, angoli 18 px, schede a pillola, pulsanti),
    testi inglesi rimasti tradotti (`IT_FIX`), via il benvenuto (inietta.py toglie `welcome/*.odp`).
  - prova.sh: schermata `inizio.png`, `*-nastro-1..8`, `*-file`, `*-carattere`, `*-trova`, `*-finestra` (tasti F6–F9
    della diagnosi).
  - Prima prova (prototipo) 43701302013: tutto compare; corretti pulsanti grandi, icone delle tendine, Home troppo
    lunga, Inizio schiacciato, tendine strette. Seconda prova 43702994717: Inizio e tendine a posto; corrette ancora le
    icone di Maiuscole e Interlinea (argomenti scambiati), la Home (via la tessera Citazione, che resta in ↗) e i nomi
    inglesi dei modelli. Terza prova 43704607042 e strada 2 43704685827 (con la patch 02) in corso.
  - **Ergonomia (15 novembre, le dieci proposte tutte approvate: «Sono tutte valide. Implementiamo»)**: non una copia di
    Word/Excel/PowerPoint ma tutte le funzioni con le schede, messe dove si lavora. In codice: barra rapida sulla
    selezione (`showMini`, `textselectionchange` + mouseup), schede che compaiono da sole (`CONTEXT_TABS`, evento
    `contextchange`: Tabella, Immagine, Grafico, Forma), tasto destro breve (`wrapContextMenu` avvolge
    `app.map._contextMenu._onContextMenu`; da tastiera e sui suggerimenti di ortografia resta quello di Collabora),
    lettere del tasto Alt (`watchAlt`), Ctrl K con tutte le voci dei nastri e i più usati (`DESK_ITEMS`, `useCounts`),
    Progetta+Layout → «Pagina», colonna senza doppioni (CSS sui pannelli StylesPropertyPanel, TextPropertyPanel,
    ParaPropertyPanel, AlignmentPropertyPanel, NumberFormatPropertyPanel), «I tuoi comandi» (`yours`, un cambio al
    giorno), nastro a scomparsa (doppio clic su una scheda) e Concentrazione (Vista, Esc). Proposta 10 (anteprima
    al passaggio sul documento) solo in parte: le tendine mostrano caratteri, stili e colori come sono; applicarli al
    testo al passaggio vorrebbe dire applicare e annullare nel motore, che sporca la cronologia di Annulla: da
    rivedere con il proprietario. Prova 43706608743: tasto destro e barra rapida erano ancora quelli di Collabora
    (l'evento locontextmenu era già agganciato alla funzione originale; la barra flottante #context-toolbar della 26.04
    copriva la nostra): corretti, prova 43708273663 a posto. Strada 2 43708317741 riuscita, prova 43712555289
    (`pacchetto=sorgenti`, schermate in office-sorgenti-schermate) a posto; pacchetto consegnato al proprietario
    il 15 novembre alle 12:30 UTC.
  - **15 novembre, sera – rifinitura dopo la prova del proprietario su Ubuntu** («ancora elementi del vecchio
    Collabora», «tutto in grassetto», «poco contrasto tra fondo e bolle»): Plus Jakarta Sans vera nel guscio
    (`office/computer/fonts/*.woff2` + `eurise-fonts.css`, inietta.py), pesi 400–600, fondo #ECEBE5 con isole e
    pulsanti bianchi e un filo #DCDAD2; PDF con la nostra testata (scheda PDF) al posto della barra dei menu in sola
    lettura; tasto destro nostro anche nelle tabelle; Stili con anteprime alte una riga; altre icone nostre. Prova
    43733843891 (con un PDF) e strada 2 43733808423 + prova 43738308659 a posto; pacchetto consegnato alle 17:20 UTC.
  - **Prossimo, deciso dal proprietario (15 novembre)**: quando Office sul computer sarà completo, si pensa alla
    webapp (Office nel browser).

**Prossimo passo**: il proprietario guarda le schermate del computer; poi il guscio nostro per Linux e il Flatpak
Eurise (schede dei documenti, «Apri da Eurise File»). Il proprietario prova sul telefono le card dei gruppi e la vista rapida delle presentazioni;
OffComputer: applicare le indicazioni qui sopra al prototipo (prova `office-computer.yml`, schermate in
`office-computer-schermate`), poi il guscio nostro e il Flatpak; al prossimo giro del motore Android provarlo su
telefono e tablet (codice condiviso cambiato, non ancora compilato); poi motore a richiesta (OffMotore: capire se i file del
motore possono stare fuori dall'APK, cartella scaricata o APK compagno firmato con la stessa chiave), barra a nastro e
Suite nel motore (OffTelefono, OffTablet, OffCerca), presentazioni nella vista rapida (sola lettura).

## 16 novembre: decisioni del proprietario sul computer; aree con stato proprio
- **Tavole «Eurise sul computer» tutte approvate** (Oggi, Oggi Notte, Calendario, Note, Attività, Email, Mappe, Alfred,
  nuova scheda di Firefox). Mappe sul computer con **CoMaps** (gli stessi file del telefono, offline).
- **Protezione Eurise in Firefox: accesa di base con un interruttore rapido e in vista** per spegnerla (fatto: nella
  finestrella del pulsante Eurise, oltre che nelle Impostazioni).
- Da qui le chat lavorano per area, ognuna con il suo file di stato in `docs/stato/` (qui solo una riga per consegna che
  rimanda lì). Prima area: **Browser** (telefono e computer) → `docs/stato/BROWSER.md`.
- 16 novembre: area Mappe con stato proprio in `docs/stato/MAPPE.md` (completato); cartelli con la fotocamera messi da parte.
- 16 novembre, Browser: nuova scheda Eurise in Firefox dalla tavola PcFirefoxScheda (estensione 0.2.0, con Leggi dopo sul computer) → `docs/stato/BROWSER.md`.
- 16 novembre, Alfred e AI: stato dell'area completato → `docs/stato/ALFRED.md`.
- 16 novembre, Computer: COMPUTER.md completato; Oggi sul computer dalle tavole PcOggi e PcOggiNotte → `docs/stato/COMPUTER.md`.
- 16 novembre, Organizzazione: file di stato dell'area completato (fatto, tavole, prossimi passi, come si lavora) → `docs/stato/ORGANIZZAZIONE.md`.
- 16 novembre, Comunicazione: stato dell'area completato → `docs/stato/COMUNICAZIONE.md`.
- 16 novembre, Office: OFFICE.md completato; il lavoro del 13–15 novembre è ancora sul ramo `office`, da unire a `brand` (primo passo) → `docs/stato/OFFICE.md`.
- 16 novembre, Password, Tastiera, Galleria: stato dell'area completato (fatto, tavole, prossimi passi, come si lavora) → `docs/stato/PICCOLE.md`.
- 16 novembre, Mappe: tavole MapViaggio 1-6 e dettatura in Android Auto in Mappe 69 (in `apk-prova`) → `docs/stato/MAPPE.md`.
- 16 novembre, sera, Tastiera: modello del tocco per tasto, correzioni col dizionario che ne tengono conto, parole imparate nel backup della suite · giro 663 → `docs/stato/PICCOLE.md`.
- 16 novembre, sera, Organizzazione: icone di Calendario, Attività e Note nel cassetto, `SwitchRow` comune in core/designsystem, Scrivania e Drive divisi in più file, tavole NoteBlocca/NoteBloccata/NoteVocale da approvare · giro 661 → `docs/stato/ORGANIZZAZIONE.md`.
- 16 novembre, Browser: download multipli, niente doppioni con «Salva in…», ✕ in fondo alla scheda aperta → `docs/stato/BROWSER.md`.
- 16 novembre, notte, Galleria e Tastiera: zoom con due dita nell'editor (giro 665); tavola da approvare della barra di Eurise a comparsa → `docs/stato/PICCOLE.md`.
- 16 novembre, Office: ramo `office` unito in `brand` (Office leggero da Compila, motore da office-app su `prova-office`, AppearanceProvider, motore nel centro privacy) → `docs/stato/OFFICE.md`.
- 16 novembre, Browser: upload dei file, menu a tendina, avvisi e date delle pagine (il motore li chiudeva senza risposta) → `docs/stato/BROWSER.md`.
- 16 novembre, notte, Organizzazione: Note bloccate e vocali, blocchi con menu, cursore in vista, Calendario compatto, icone col colore originale, Drive con selezione multipla; tavole Agenda, Rubrica, icone, Drive da approvare · giro 673 → `docs/stato/ORGANIZZAZIONE.md`.
- 16 novembre, notte, Organizzazione: Note bloccate e vocali, blocchi con menu, cursore in vista, Calendario compatto, icone col colore originale, Drive con selezione multipla; tavole Agenda, Rubrica, icone, Drive da approvare · giro 671 → `docs/stato/ORGANIZZAZIONE.md`.
- 16 novembre, notte, Tastiera: barra di Eurise a comparsa dalla fila delle parole (tavole TastComparsa approvate) · giro 675 → `docs/stato/PICCOLE.md`.
- 16 novembre, notte tarda, Organizzazione: approvate Agenda, Rubrica (da arricchire) e le otto idee di collaborazione; Drive da ridisegnare (Scanner, spazio usato, la parte di oggi sotto le cartelle; foto in `docs/stato/foto/`) → `docs/stato/ORGANIZZAZIONE.md`.
- 16 novembre, notte, Mappe: Mappe 75 in `apk-prova` (chiusura in Android Auto corretta); `apk-prova.yml` prende Mappe anche da `prova-mappe` → `docs/stato/MAPPE.md`.
- 16 novembre, Comunicazione: tavole «Lavorare insieme» (9) e «Spese di gruppo» (3) sulla tela, da approvare → `docs/stato/COMUNICAZIONE.md`.
- 16 novembre, sera, Mappe: bolla della musica e delle chiamate in guida (telefono e Android Auto), servizio «Testi delle canzoni» (core/suite, core/designsystem) → `docs/stato/MAPPE.md`.
- 16 novembre, notte, Mappe: Mappe 76 (bolla della musica e delle chiamate) ed Eurise 681 in `apk-prova`; prossimo: le otto aggiunte alla bolla, in una chat nuova → `docs/stato/MAPPE.md`.
- 16 novembre, notte fonda, Organizzazione: Agenda al posto di Oggi (icona propria) e contatti suggeriti con @ in Agenda, appuntamenti e Attività; tavole Rubrica arricchite, Drive rifatte, collaborazione (Coll*, da confrontare con le Ins* di Comunicazione) · giro 688 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, Browser: schede e indirizzo compatti come Vivaldi (tavola BrwCompatta); toccati core/suite AppearanceContract e AppearanceProvider per la mano → `docs/stato/BROWSER.md`.
- 16 novembre, notte, Tastiera: strumenti del riquadro nell'ordine scelto dal proprietario · giro 690 → `docs/stato/PICCOLE.md`.
- 17 novembre, Mappe: tavole delle otto aggiunte alla bolla (MapBollaPodcast…Arrivo, MapBollaAutoStati) sulla tela, da approvare → `docs/stato/MAPPE.md`.
- 17 novembre, Comunicazione: idee per famiglia, amici e lavoro approvate; 25 tavole nuove (Email ↔ Chat, Famiglia, Amici, Lavoro, Spazi) da approvare → `docs/stato/COMUNICAZIONE.md`.
- 16 novembre, notte, Office: Office e motore nel giro 692 di `apk-prova`; testata nostra verificata sull'emulatore a schermo grande → `docs/stato/OFFICE.md`.
- 17 novembre, primissime ore, Organizzazione: tavole tutte approvate; Drive come nelle tavole (cassetto, spazio, Scanner, Oggi sotto le cartelle), «Condividi con…» per file e cartelle del cloud, invitati negli appuntamenti · giro 701 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, Tastiera: parole sbagliate solo sottolineate, niente tendina delle app · giro 704 → `docs/stato/PICCOLE.md`.
- 17 novembre, Comunicazione: tavole di Chat ed Email approvate; fila «Studio medico» (8 tavole, pazienti) da approvare → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, Mappe: le otto aggiunte alla bolla in guida (Mappe 81, Eurise e Messaggi 707); toccati messages (SuiteSmsReceiver), app (DestinationsProvider «soon»), core/suite → `docs/stato/MAPPE.md`.
- 17 novembre, Tastiera: controllo ortografico di Eurise riacceso, solo sottolineatura (da scegliere in Android al posto di AOSP) · giro 711 → `docs/stato/PICCOLE.md`.
- 17 novembre, Comunicazione: Spese di gruppo in Chat (giro 713, chat-debug.apk); piano dello Studio e opzioni di server → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, mattina, Organizzazione: icone «Come le bolle» (IcoColoreBolle, di base), elenchi condivisi con «preso da» e «fatto da», «Affida a…» nelle Attività; da risolvere l'accesso a kDrive e alla posta Infomaniak · giro 717 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, Comunicazione: Studio medico passo 1 (pazienti, consensi, verifica, coda da Chat, Email e SMS; nuovo core/studio) · giro 718 (chat, mail, messages) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, Galleria: tavole da approvare dell'editor completo (sei tavole, funzioni da editor professionale) → `docs/stato/PICCOLE.md`.
- 17 novembre, notte, Comunicazione: La mia Bussola in Chat (lato paziente di BUSSOLA MMG), specifiche in docs/stato/BUSSOLA-CHAT.md e 9 tavole Bus* da approvare → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, Galleria: editor completo, primo giro (Regola con Luce, Colore, Dettagli, Curve; le tue modalità) · giro 722 → `docs/stato/PICCOLE.md`.
- 17 novembre, tarda mattina, Organizzazione: riunione con «Assegna a tutti», cartella di squadra in Drive con «Cambiato da ieri», accento Ceruleo del gufo, motivo del rifiuto dello sfondo del blocco; Infomaniak verificato (WebDAV non c'è con my kSuite+) · giro 723 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, notte, Mappe: tasto 3D esplorando (MapEsploraInclinata) e Calendario in fondo a «Dove devi andare» · Mappe 88 → `docs/stato/MAPPE.md`.
- 17 novembre, notte, Comunicazione: La mia Bussola in Chat, prima parte (rinnovi, NRE, inviti, orari, 118, notifiche neutre) · giro 724 (chat, mail, messages) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, Office: dock Recenti/Telefono/Cloud e rapporto del problema (OffOggiHome, OffRapporto) · giro 718, motore nel giro 724 → `docs/stato/OFFICE.md`.
- 17 novembre, Galleria: editor, secondo giro (Prospettiva, Espandi) · giro 726; tavole da approvare GalEsporta e GalLookQR → `docs/stato/PICCOLE.md`.
- 17 novembre, Galleria: editor, terzo giro (pila delle Modifiche, foglio Salva, Torna all'originale) · giro 730 → `docs/stato/PICCOLE.md`.
- 17 novembre, Organizzazione: icone «Sfondo delle bolle» (vetro delle bolle, colori originali delle app con sfumatura), Ceruleo cangiante sui fondi d'accento, sfondo di sistema uguale alla Scrivania (niente vecchio sfondo nelle recenti) · giro 731 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, Organizzazione: tavola IcoCeruleo con sette blu pieni per l'accento Ceruleo (da scegliere; toccato canvas.json della tela) → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, Mappe 90: riga «Dai l'accesso alle notifiche» in Livelli, manovra verde in Android Auto, «Sei su SS7» senza la rete → `docs/stato/MAPPE.md`.
- 17 novembre, giorno, Comunicazione: Chat con allegati cifrati, referti di La mia Bussola (10 MB, 45 giorni), NRE dai promemoria PDF di Millewin (modulo nuovo `core/pdf`); Telefono con bolla della chiamata, chiamata in primo piano e icone proprie nella tendina · giro 737 (chat, mail, messages, phone) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, Organizzazione: Ceruleo pieno più intenso (E #0552DC di giorno, F #85A4F1 di sera); corretto un apostrofo in Chat che fermava la compilazione · giro 735 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, Alfred e AI: Alfred più svelto (dice l'essenziale, Nicola più rapido), giro 739 → `docs/stato/ALFRED.md`.
- 17 novembre, Mappe 93: bolla in Android Auto in basso a sinistra (la coprivano i tasti dell'auto); tavole MapAutoSuite da approvare → `docs/stato/MAPPE.md`.
- 17 novembre, Mappe 96: in Android Auto riquadri della suite disegnati da Mappe (MapAutoSuite) e bolla più grande in alto a destra nell'area stabile → `docs/stato/MAPPE.md`.
- 17 novembre, pomeriggio, Comunicazione: tavole da approvare ChatDueAccount e ChatAccountAggiungi (due account Matrix, personale e lavoro, nella stessa Chat; toccato canvas.json della tela) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, pomeriggio, Comunicazione: due account in Chat (personale e lavoro, codice); tavole da approvare «Una persona, tutti i canali» (UniPersone, UniConversazione, UniCanale), invito a Ciarly dalla rubrica e 13 funzioni nuove della Chat (toccato canvas.json) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, Mappe 97: campo di ricerca in basso visibile (pillola della suite); prossimi passi riscritti → `docs/stato/MAPPE.md`.
- 17 novembre, pomeriggio, Organizzazione: agenda con l'assistente (calendario condiviso «Proposte»: lei propone, tu confermi, Altra ora, rifiuti; proposte in grigio nel Calendario, avviso delle nuove); corretto un nome doppio in Chat che fermava la compilazione · giro 748 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, sera, Comunicazione: due account in Chat · giro 750 (chat); tavole da approvare ChatTurni e ChatTurniCrea (turni in vista nel gruppo) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, Alfred e AI: l'ironia anche a voce (89 battute, conferme ironiche), giro 754 → `docs/stato/ALFRED.md`.
- 17 novembre, sera, Comunicazione: tutte le tavole in attesa approvate; turni nei gruppi della Chat con le funzioni di Bussola CA · giro 755 (chat) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, sera, Tastiera: scelta del tasto con le lettere precedenti dal primo uso, lettera premuta sopra il dito · giro 758 → `docs/stato/PICCOLE.md`.
- 17 novembre, sera, Organizzazione: pagine della Scrivania a piacere (tutte quelle che vuoi, app dalle categorie su qualunque pagina come bolle, «Le tue pagine» dai puntini, pagina nuova, solo in una modalità) · giro 760 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, notte, Comunicazione: turni generici (modelli, regole, persone senza Chat), importa da PDF/CSV/XLSX/ODS/testo, esporta PDF/CSV/.ics · giro 759 (chat) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, notte, Comunicazione: «Una persona, tutti i canali» (vista Persone, filo con SMS, chiamate con nota ed email, scelta del canale; contratto nuovo `PeopleContract` in core/suite) · giro 764 (chat, mail, messages, phone) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, notte, Comunicazione: invito sulla Chat dalla Rubrica, dal filo e per più persone (link matrix.to) · giro 777 (chat, phone) → `docs/stato/COMUNICAZIONE.md`.
- 18 novembre, Comunicazione: Chat, le basi (risposte, reazioni, modifica, cancella, fissati, inoltra, sondaggi) · giro 795 (chat) → `docs/stato/COMUNICAZIONE.md`.
- 17 novembre, Alfred e AI: Alfred spiritoso anche alla guida, solo nei momenti tranquilli (Mappe 102) → `docs/stato/ALFRED.md`.
- 17 novembre, Alfred e AI: campioni di voci italiane da ascoltare (pre-release voci-ascolto) → `docs/stato/ALFRED.md`.
- 17 novembre, notte, Organizzazione: trascinamento di app e bolle tra le pagine della Scrivania (bordi, fila delle pagine, «+» per una pagina nuova, anche dai preferiti e da «Tutte le app») · giro 772 → `docs/stato/ORGANIZZAZIONE.md`.
- 17 novembre, notte, Galleria: editor, quarto giro (copia e incolla modifiche, modalità col codice QR, dati della foto) · giro 773 → `docs/stato/PICCOLE.md`.
- 17 novembre, notte, Galleria: editor, quinto giro (Ritocca: Selettivo, Pennello, Correttivo) · giro 779 → `docs/stato/PICCOLE.md`.
- 18 novembre, Organizzazione: spostare un'app tra categorie e fare cartelle da «Tutte le app» della dock (menu, trascinandola su una categoria o su un'altra app) e dalle app delle pagine · giro 782 → `docs/stato/ORGANIZZAZIONE.md`.
- 18 novembre, Galleria: editor, sesto giro (Ritratto, pennello per passo) · giro 787 → `docs/stato/PICCOLE.md`.
- 18 novembre, Browser: più svelto (APK di prova ottimizzato con R8, schede in secondo piano a riposo, sessioni riaperte solo in vista), giro 789 → `docs/stato/BROWSER.md`.
- 18 novembre, Organizzazione: tavole «Bolle che si adattano» (ScrBolleAdatta*, pagina Bolle della tela), da approvare; toccato canvas.json della tela → `docs/stato/ORGANIZZAZIONE.md`.
- 18 novembre, Alfred e AI: Vittorio ed Ettore (Supertonic 3) in Voce, Vittorio voce di Alfred, giro 793 → `docs/stato/ALFRED.md`.
- 18 novembre, Galleria: editor, settimo giro (Effetti con pennello, barra Ritaglia · Regola · Ritocca · Effetti · Testo · Disegna) · giro 797 → `docs/stato/PICCOLE.md`.
- 18 novembre, Comunicazione: Chat, vocali trascritti sul telefono con Eurise Voce e messaggi letti ad alta voce (anche da soli, per chi vede poco) · giro 809 (chat) → `docs/stato/COMUNICAZIONE.md`.
- 18 novembre, notte, Organizzazione: bolle che si adattano al contenuto (opzione, massimo facoltativo, scatto «Stessa altezza») · giro 800; tavola AgePagina (agenda come una vecchia agenda) da approvare → `docs/stato/ORGANIZZAZIONE.md`.
- 18 novembre, Sicurezza (chat Browser): la chiave di prova pubblica non vale più; APK di prova rifirmati con chiave nuova e rotazione, fase 1 → `docs/SICUREZZA.md`; nuova regola in CLAUDE.md.
- 18 novembre, Browser: corretto il crash all'avvio del giro 808 (R8 toglieva classi del motore), prova di avvio sull'emulatore; Sicurezza: fase 2 della chiave di prova → `docs/SICUREZZA.md`.
- 18 novembre, Mappe: bolla in auto più leggibile; scheda unica a sinistra in Android Auto (approvata e in codice) → `docs/stato/MAPPE.md`.
- 18 novembre, area Password · Tastiera · Galleria: account in linea nella Tastiera, impronta per la cartella protetta, diario in PDF, Apri da File, Password divisa; tavole TastImpostazioniFrase, PwdPrivacyTacche, GalPrivacyTacche da approvare · giro 822 → `docs/stato/PICCOLE.md`.
- 18 novembre, mattina, Organizzazione: Agenda come una vecchia agenda (numero arrotondato, colori feriale/prefestivo/festivo, saluto, meteo e massima in alto) · giro 827; tela ripulita (41 tavole superate tolte, 471 file) → `docs/stato/ORGANIZZAZIONE.md`.
- 18 novembre, area Password · Tastiera · Galleria: impostazioni della Tastiera in stile Eurise, Come tocchi con Ricomincia, frase intera; privacy a 10 tacchette in Password e Galleria (PrivacyConsentSheet in core/designsystem); tela ripulita · giro 830 → `docs/stato/PICCOLE.md`.
- 18 novembre, Strumenti (chat Browser): AGP 9.5, Gradle 9.6, Kotlin 2.3, compileSdk 37, Compose 1.12, GeckoView 160 su tutta la suite; regole nuove in CLAUDE.md («Strumenti») → `docs/SICUREZZA.md`.
- 18 novembre, pomeriggio, Organizzazione: Calendario, Messaggi e Appunti fissati seguono il contenuto con «Bolle che si adattano» · giro 837 → `docs/stato/ORGANIZZAZIONE.md`.
- 18 novembre, Sicurezza: il lavoro passa al progetto «Eurise Sicurezza»; stato e piano in `docs/SICUREZZA.md`.
- 18 novembre, sera, Organizzazione: «Bolle che si adattano» accesa di base · giro 838 → `docs/stato/ORGANIZZAZIONE.md`.
- 18 novembre, notte, Sicurezza: porte d'ingresso (90 componenti; permesso della suite giusto nei fornitori, destinatari verificati, Ponte senza abbinamento silenzioso), crittografia (chiave del Ponte nel Keystore, backup a 600 000 iterazioni), Tastiera senza backup Google · giro 842, prova delle porte verde; azioni allo SHA, Dependabot, OSV-Scanner (Tesseract 5.5.4), SECURITY.md, modello delle minacce → `docs/SICUREZZA.md`.
- 19 novembre, Sicurezza: CodeQL (64 segnalazioni esaminate, 2 corrette), permessi minimi nei flussi, impronte delle librerie, BouncyCastle 1.85 e Guava 33.7.2 nelle app, giro 858 → `docs/SICUREZZA.md`.
- 19 novembre, Sicurezza: modelli di Whisper, cervelli di Alfred e lingue dell'OCR fissati a versioni precise con impronta SHA-256 (`Contents.kt`) → `docs/SICUREZZA.md`.
- 19 novembre, Sicurezza: Ponte con chiavi di sessione (segretezza in avanti) sulla rete di casa, compatibile con i lati vecchi → `docs/SICUREZZA.md`.
- 20 novembre, Sicurezza: impronte delle librerie complete (GeckoView, Leggi, AI) e provate a cache vuota; bloccanti su prova-sicurezza, segnalate su brand; chiavi dell'impronta in StrongBox (giro 871) → `docs/SICUREZZA.md`.
- 20 novembre, Sicurezza: librerie verificate anche con le firme PGP degli autori (GeckoView con la chiave di Mozilla); rami brand e main protetti da cancellazione e push forzato → `docs/SICUREZZA.md`.
- 20 novembre, Sicurezza: punto 8, computer: Ponte solo dalla rete di casa e con limiti, estensione Firefox 0.2.1 con meno porte, Password senza domini interi, Flatpak su 25.08 → `docs/SICUREZZA.md`.
- 20 novembre, Sicurezza: stato per ripartire da una chat nuova in testa a `docs/SICUREZZA.md` (giro 883, rami allineati, prossimi passi).
- 20 novembre, Sicurezza: chiave del Ponte del computer nel portachiavi del sistema (GNOME Keyring, KWallet), migrata dal file senza rifare l'abbinamento → `docs/SICUREZZA.md`.
- 20 novembre, Sicurezza: cassetta del Ponte nel cloud non ancora costruita; pronto in `core/ponte` il suo formato con segretezza in avanti (`Mailbox`) → `docs/SICUREZZA.md`.
- 20 novembre, Sicurezza: intent verso le altre app della suite controllati (CSV delle password del Browser, «Salva in»/«Apri da», sblocco di Password, dettatura); Mappe con la versione ufficiale → `docs/SICUREZZA.md`.
- 20 novembre, Organizzazione per Comunicazione: Telefono e Rubrica (chiamate perse, tastierino, ricerca, contatti senza numero, schermata della chiamata) · giro 896 → `docs/stato/COMUNICAZIONE.md`.
- 20 novembre, Organizzazione per Comunicazione: Telefono, «Sospetto spam» per 0843/0844 e prefissi segnati · giro 902 → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, Sicurezza: segreti affidati all'app Eurise (chiave di recupero della Chat) sigillati nel Keystore, migrati da soli, voce a parte nel backup → `docs/SICUREZZA.md`.
- 21 novembre, Organizzazione per Comunicazione: elenco Eurise dei numeri molesti (data/spam, scaricato dall'app Eurise, Telefono senza Internet) · giro 910 → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, Sicurezza: verifica delle librerie bloccante anche su `brand` (lenient solo nel giro che cambia le librerie; GeckoView fidata con la chiave di Mozilla) → `docs/SICUREZZA.md`.
- 21 novembre, Sicurezza: note bloccate legate all'impronta o al PIN, copia della chiave nel backup chiusa con la frase (`NoteSeal`), «Riapri» e avviso senza backup (tavole approvate) → `docs/SICUREZZA.md`.
- 21 novembre, Comunicazione: Chat, invia più tardi, quando lavora, a scomparsa (cancellato dal server un giorno dopo la lettura) e Ricordamelo in Attività; toccati `core/suite` HubBridge e il ricevitore dell'app Eurise · giro 919 (chat, eurise) → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, Organizzazione per Comunicazione: elenco dei numeri molesti dalla pre-release `elenco-molesti` e controllo settimanale programmato; «Segnala a Eurise» quando ci sarà il server Eurise (ricordarlo al proprietario) · giro 918 → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, Organizzazione: tavole NoteVocaleEntra, NoteVocaleRegistra, NoteVocaleOrdinata, NoteVocaleDove e ImpEurise (da approvare) → `docs/stato/ORGANIZZAZIONE.md`.
- 21 novembre, Comunicazione: Chat, cartelle scelte dall'utente, «Messaggi a me» verso Note e Attività, vocali scritti con l'icona senza ascoltarli · giro 930 (chat) → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, sera, Organizzazione: nota vocale completa (microfono sopra il + delle Note, dove salvare l'audio, testo riordinato da Alfred, «Testo com'era», «Riordina di nuovo», «Riassunto») · giro 934 → `docs/stato/ORGANIZZAZIONE.md`.
- 21 novembre, Sicurezza: Mappe con una sola variante per compilazione (prova/ufficiale nel patch), destinatari della suite controllati (`EuriseSuite`), controllo a ogni giro; Mappe 122 in `apk-prova` → `docs/SICUREZZA.md`.
- 21 novembre, Comunicazione: Chat, cartelle scelte dall'utente, «Messaggi a me» verso Note e Attività, vocali scritti con l'icona senza ascoltarli · giro GIRO (chat) → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, Comunicazione: Chat, invia più tardi, quando lavora, a scomparsa (cancellato dal server un giorno dopo la lettura) e Ricordamelo in Attività; toccati `core/suite` HubBridge e il ricevitore dell'app Eurise · giro GIRO (chat, eurise) → `docs/stato/COMUNICAZIONE.md`.
- 20 novembre, Backup: elenco di cosa entra deciso app per app, anteprime sulla tela (pagina Backup); icona «Backup» nel cassetto, scorciatoia sull'icona di Eurise e avviso sulla Scrivania se il backup è fermo (giro 893, ramo prova-backup) → `docs/stato/BACKUP.md`.
- 20 novembre, Organizzazione per Comunicazione: Telefono e Rubrica (chiamate perse, tastierino, ricerca, contatti senza numero, schermata della chiamata) · giro 896 → `docs/stato/COMUNICAZIONE.md`.
- 20 novembre, Backup: conferma prima di sostituire al ripristino, Tastiera senza zip in chiaro (tubo e attesa sigillata nel Keystore), avviso anche sul tablet, icona Backup nel cassetto della Scrivania (giro 905) → `docs/stato/BACKUP.md`.
- 21 novembre, Backup: schermate vere secondo le tavole (backup ora, dove, frase con tacchette, codice con controllo, frase nuova con lo sblocco, promemoria annuale, ripristino dalla Scrivania di un telefono nuovo, Bentornato) (giro 909) → `docs/stato/BACKUP.md`.
- 21 novembre, Backup: prova vera sull'emulatore (`prova-backup.yml`): backup, telefono nuovo, ripristino con il codice, Tastiera reinstallata dopo; 17 controlli su 17 (giro 921) → `docs/stato/BACKUP.md`.
- 21 novembre, Backup: tutta la suite nel backup (tranne Mappe) con un fornitore protetto per app, formato a pezzi, prova sull'emulatore 30 su 30 (giro 938) → `docs/stato/BACKUP.md`.
- 21 novembre, sera, Backup: Mappe nel backup (fornitore nelle patch di CoMaps, backup di Android spento in Mappe); cartella protetta «dal backup» in Galleria (tavole approvate e in codice) → `docs/stato/BACKUP.md`.
- 21 novembre, notte, Backup: prove sull'emulatore del backup come lo fa l'app (riavvio, Keystore, automatico con Wi-Fi e carica, cartella, WebDAV, regola dei cinque, backup non verificato), 48 su 48; un file non verificato non resta più sul cloud; copia del database rinforzata · giro 958 → `docs/stato/BACKUP.md`.
- 22 novembre, notte, Backup: unito tutto brand; nel backup anche audio delle note vocali, suonerie tue, dock, servizi AI, cartelle/palle/approvazioni/Fuori orario di Chat e Posta; «Prima di accendere» elenca tutte le app; Mappe: stato della guida col solo permesso della propria variante; emulatore 48 su 48 · giro 1021, Mappe 142 → `docs/stato/BACKUP.md`.
- 21 novembre, Comunicazione: Chat, discussioni a filo (thread di Matrix, come Element) con «6 risposte» sotto il messaggio e nell'elenco · giro GIRO (chat) → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, sera tardi, Organizzazione: corretta la chiusura di Eurise toccando il microfono delle Note; icona di Ciarly cangiante dal Ceruleo al caffè · giro 949 → `docs/stato/ORGANIZZAZIONE.md`.
- 21 novembre, Comunicazione: Chat, discussioni a filo (thread di Matrix, come Element) con «6 risposte» sotto il messaggio e nell'elenco · giro 950 (chat) → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, notte, Comunicazione: Chat, posizione dal vivo a tempo (come Element, punti cifrati, avviso fisso con Smetti, nessuna mappa scaricata) · giro 957 (chat) → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, notte, Comunicazione: difesa dalle truffe in Messaggi e Chat (ScamCheck nuovo in `core/suite`), presa visione nei gruppi, modalità semplice della Chat · giro 964 (chat, messages) → `docs/stato/COMUNICAZIONE.md`.
- 21 novembre, notte, Organizzazione: Ciarly con il caffè che sale dal basso verso il blu (versione B) · giro 963 → `docs/stato/ORGANIZZAZIONE.md`.
- 21 novembre, sera, Password, Tastiera, Galleria: editor della Galleria in tempo reale (copia piccola durante i gesti) e ritaglio riparato; Password e Galleria nel centro privacy e nel cestino unico (`AppHubContract` in core/suite) · giro 965 (password, galleria, eurise) → `docs/stato/PICCOLE.md`.
- 21 novembre, notte, Comunicazione: Chat, proposte dai messaggi, riassunto con Eurise AI, «arriva quando lavora», gruppi a tempo con archivio; la Chat ora dipende da core/data (proposte dei messaggi; il modulo `core/text` provato al giro 969 è stato tolto subito perché non compilava) · giro 972 (chat) → `docs/stato/COMUNICAZIONE.md`.
- 22 novembre, Mappe: schermo diviso in auto, Mappe sul computer (con CoMaps), «Dove devi andare» in auto nell'ordine del telefono, gesto a due dita per il 3D → `docs/stato/MAPPE.md`.
- 21 novembre, notte, Comunicazione: «Passa la palla», Approvazioni, Faccende a turno, Organizza un'uscita, Fuori orario in Chat (Passa la palla, Approvazioni e Fuori orario anche in Email) · giro 994 (chat, mail) → `docs/stato/COMUNICAZIONE.md`.
- 22 novembre, Organizzazione: tutte le tavole approvate; note vocali nel backup cifrato, microfono in Scrivania e Agenda, «Invita» dal + unico · giro 1011 → `docs/stato/ORGANIZZAZIONE.md`.
- 22 novembre, Password, Tastiera, Galleria: frasi abituali della Tastiera nel backup cifrato (unite al ripristino); Orologio di nuovo compilabile (una riga in `ClockReceiver`, area Alfred) · giro 1011 → `docs/stato/PICCOLE.md`.
- 22 novembre, Browser: Telefono e computer (segnalibri, siti fissati, Leggi dopo e schede con Firefox via Ponte; estensione 0.3.0), profilo di avvio, tavola PcImporta da approvare → `docs/stato/BROWSER.md`.
- 22 novembre, Alfred e AI: passi 3, 4 e 5 (azioni, messaggi, in guida, «Cosa sai fare?», tendina, blocco, registro), Compila 1021, Mappe 142 → `docs/stato/ALFRED.md`.
- 22 novembre, notte, Sicurezza: librerie aggiornate, primo passo (OkHttp 5, Media3 1.11, CameraX 1.7, android-mail 1.6.8, AndroidX, AGP 9.5.2), flusso «Versioni delle librerie»; Play Services nel Browser da decidere; giro 1023 in `apk-prova` → `docs/SICUREZZA.md`.
- 22 novembre, Office: I miei dati nei moduli PDF, Link dal cloud, Chiedi all'AI con Alfred, mano dalla Scrivania; motore nuovo · giro 1023 → `docs/stato/OFFICE.md`.
- 22 novembre, sera, Organizzazione: proposta di Impostazioni Eurise (voci, navigazione, contratto) in `docs/IMPOSTAZIONI.md`, aree avvisate → `docs/stato/ORGANIZZAZIONE.md`.
- 22 novembre, Sicurezza: principi di base di tutta la suite in testa a CLAUDE.md (sicurezza, privacy, funzionalità oltre i migliori, game changer, lavoro, ergonomia, design, integrazione con libertà, leggerezza).
- 22 novembre, Comunicazione: le tavole del 17 novembre in Chat e in Email (la stessa scheda con il modulo nuovo `core/insieme`, ruoli in Rubrica, Affida, Condividi, Disponibilità, agenda con l'assistente, Elenchi, Riunione, cartella di squadra, spese dall'email, casa e famiglia, Sono arrivato, viaggio, regalo, decisioni, Ricordamelo, stato e assenza, spazi, traduzione); restano LavNoteSpese, LavRiassunto in Email, LavOspiti, LavRapporto · giro 1033 (chat, mail, phone) → `docs/stato/COMUNICAZIONE.md`.
- 22 novembre, chat unica (area Office): controllo di sicurezza di tutte le app (Alfred, note bloccate, flussi), pulizia (risorse, avvio, avvisi), lint della versione ufficiale di Office · giro 1038 → `docs/stato/OFFICE.md`, `docs/SICUREZZA.md`.
- 22 novembre, mattina, Sicurezza (chat unica): Backup unito, controllo di tutta la suite (backup solo verso l'app Eurise, file in arrivo, microG nel Browser), app di prova non più debuggable (avvii 2-3 volte più rapidi), prova d'avvio di tutte le app, docs/MARCIA.md; giro 1044 in `apk-prova` → `docs/SICUREZZA.md`.
- 22 novembre, mezzogiorno, Sicurezza (chat unica): R8 negli APK di prova di tutte le app (avvii più rapidi, APK molto più leggeri), Mappe già non debuggable, scaricamenti dei modelli di Leggi, Voce e Alfred nel centro privacy · giro 1048 → `docs/SICUREZZA.md`.
- 22 novembre, Fotocamera: app nuova separata e senza rete (mirino CameraX, video, destinazioni di cantiere, blocco schermo, «Scatta foto» per le altre app, condividi pulito con `CleanMedia`), prova sull'emulatore · giri 1053, 1056, 1063, 1068, 1072, 1080, 1088, 1099, 1106, 1112, 1125 e 1134 (camera: meno rumore, poca luce, luce calda, rielaborazione dopo lo scatto, Notte, tocca per mettere a fuoco, Notte del telefono, filtro della grana, Notte più nitida, ombre pulite, verso delle foto, grana misurata e 10-12 fotogrammi al buio, QR, scorciatoie, prima/dopo, rapporto PDF), in `brand` dal 23 novembre → `docs/stato/FOTOCAMERA.md`, `docs/stato/COMUNICAZIONE.md`.
- 22 novembre, pomeriggio, Sicurezza (chat unica): Browser, caricare più file insieme e da ogni app (copie private in cache, solo file di altre app); tavola BrwSchedario approvata e in codice (schede a schedario) · giro 1060 → `docs/stato/BROWSER.md`.
- 22 novembre, sera, Sicurezza (chat unica): Office, fogli a schedario (vista rapida giro 1064, modifica completa con il motore 67, computer nel Flatpak di prova); pezzo comune `Folder.kt`; tavola SchedarioProve da decidere → `docs/stato/OFFICE.md`.
- 22 novembre, notte, Sicurezza (chat unica): schedario anche in Messaggi, Backup («Apri») e nel nastro di Office su tablet e computer; no per Scanner e Scrivania; Chat (Persone · Solo Chat · Non lette) in tavola ChatSchedario da approvare → `docs/stato/OFFICE.md`, `COMUNICAZIONE.md`, `BACKUP.md`.
- 23 novembre, notte, Sicurezza (chat unica): Chat a schedario e Personale · Lavoro insieme (versione leggera, un account aperto alla volta) · giro 1082; motore di Office 69 (nastro a schedario) in corso → `docs/stato/COMUNICAZIONE.md`, `OFFICE.md`.
- 23 novembre, sera, Sicurezza (chat unica): giro 1103 pubblicato; chiuso il giro delle librerie (Compose 2026.11, compileSdk 37.1, R8 pieno in Password, Browser che riapre solo la scheda in vista; zxing resta 3.5.3); Computer con Calendario e Attività su CalDAV; Email da lavoro, prima parte (Per te, Aspetti, Squadra, punto del mattino, invio all'ora giusta) → `docs/SICUREZZA.md`, `docs/stato/COMPUTER.md`, `COMUNICAZIONE.md`.
- 23 novembre, sera, Sicurezza (chat unica): giro 1107 pubblicato; Office, pressione lunga sui fogli della vista rapida (Rinomina, Sposta, Duplica, Elimina su xlsx e ods, con i test) → `docs/SICUREZZA.md`, `docs/stato/OFFICE.md`.
- 23 novembre, notte, Sicurezza (chat unica): giro 1109 pubblicato; Galleria con gli originali tenuti 30 giorni nel cestino unico; pietre miliari più pazienti (Croazia già nuova); «Di' Alfred» misurato, aspetta la scelta del modello → `docs/SICUREZZA.md`, `docs/stato/PICCOLE.md`, `ALFRED.md`, `MAPPE.md`.
- 24 novembre, Sicurezza (chat unica): giro 1116 pubblicato; il backup non si ferma più uscendo dalla schermata (né il ripristino a metà); prova del backup sull'emulatore di nuovo verde (R8) → `docs/SICUREZZA.md`, `docs/stato/BACKUP.md`.
- 24 novembre, sera, Sicurezza (chat unica): giro 1120 pubblicato; Password non cade più nella compilazione automatica, occhio in tutti i campi password della suite (regola in CLAUDE.md), immagini cifrate nelle note sicure di Password → `docs/SICUREZZA.md`, `docs/stato/PICCOLE.md`.
- 25 novembre, Sicurezza (chat unica): giro 1122 pubblicato; Flatpak di nuovo verde (SDK nello strato scrivibile del contenitore); tutto schermo nella vista rapida e nel PDF di Office e nel lettore PDF di File, con la barra che si richiama → `docs/SICUREZZA.md`, `docs/stato/OFFICE.md`.
- 26 novembre, Sicurezza (chat unica): valutazione dell'interfaccia sulle schermate nuove (script delle schermate allargato: pagine e cassetto della Scrivania, File, Cloud, Backup, Meteo, Scanner, ramo `schermate`); anteprime della nuova interfaccia «Postazione» (Adesso, Comunica, Cerca o fai, tablet) e del bestiario delle icone sulla tela nuova «Eurise · nuova interfaccia» (https://claude.ai/artifact/VJSCntY7NW2ZC2ZGxMnkSA; la tela «Icone della suite» è piena, 510 tavole). Da approvare: niente codice prima.
- 26 novembre, sera, Sicurezza (chat unica): giro 1128 pubblicato; primo APK di prova di **Eurise Postazione** (nuova schermata iniziale a parte, senza rete: tre schede, barra a gruppi, lente con la stellina, tutte le app A–Z, impegni e cose da fare dall'app Eurise con il permesso di firma, provato sull'emulatore) → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 26 novembre, notte, Sicurezza (chat unica): giro 1130 pubblicato; Postazione con le schede complete (mezzo tiro, «Da rispondere» e musica con l'accesso alle notifiche spento di base, preferiti da comporre, «Chiudi la giornata», spazi liberi, «Ritardo», meteo vero, siti come app); porta `postpone` provata sull'emulatore → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 26 novembre, notte fonda, Sicurezza (chat unica): giro 1138 pubblicato; Postazione completa (notizie, lavoro in pausa, «Mettile lì», auto, accenti, schermi larghi), icone nuove del bestiario su tutti gli APK e icone a bolle nella Postazione anche per le app non nostre (disegni e bolla ora in `core/designsystem`), unito il giro 1134 della Fotocamera; nessun permesso nuovo, avvio di tutte le app provato sull'emulatore → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 27 novembre, Sicurezza (chat unica): giro 1140 pubblicato con Mappe 147 (icona del bestiario); Postazione dopo la prova sul telefono: lente che cerca ovunque (app, persone, impegni, cose, note, documenti, web, AI), dock fissa di sei categorie a scelta, app di ogni scheda, azioni su impegni, cose da fare e farmaci, meteo, oroscopo, interruttori nel centro privacy; porte nuove provate sull'emulatore → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 27 novembre, pomeriggio, Sicurezza (chat unica): giro 1147 pubblicato; prime schermate della Postazione dall'emulatore (ramo `schermate`, file `p*.png`) e correzioni viste lì; icone delle app non nostre originali nella bolla (scelta del proprietario); Leptonica al ramo principale per CVE-2026-137063, «Vulnerabilità note» verde; motore di Office 70 in compilazione con l'icona nuova → `docs/SICUREZZA.md`.
- 27 novembre, sera, Sicurezza (chat unica): giro 1151 pubblicato; Postazione dalle tavole del giro 8 (cielo che cambia con l'ora e il tempo, linguette e bolle personali, «Ti hanno cercato» a scorrimento con «Da fare» tramite la porta nuova `addTask` provata sull'emulatore, dock di 8, cassetto per categorie, pagine, AI dal basso, gesti a più dita) → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 27 novembre, notte, Sicurezza: giro 1157; Postazione corretta dopo la prova (ricerca leggibile dal basso, bolle vuote in una riga, «Ti hanno cercato» da Eurise Telefono con la porta `callBack` provata sull'emulatore, email da Eurise Email, foglio per rispondere, dock: tocco = app, pressione lunga = preferita) → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 27 novembre, notte (2), Sicurezza: giro 1165; Postazione a tendina con bolla (foto, vocali), chiamate ed email che si tolgono anche da Telefono ed Email, Chat che segna come letto; tre porte nuove solo suite provate sull'emulatore → `docs/SICUREZZA.md`.
- 28 novembre, notte, Sicurezza: giro 1169; Postazione, «Da rispondere» con il simbolo monocromatico dell'app e il pop-up al tocco con comandi a icone, impegni che non trascinano più le pagine (provato sull'emulatore) → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 28 novembre, mattina, Sicurezza: giro 1175; Postazione (Elimina, + bolle, dock senza scritte, app dal basso, A–Z, ventaglio, impegni dei prossimi giorni), porta `trash` di Email provata sull'emulatore, «Elimina» negli SMS di Messaggi → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 28 novembre, pomeriggio, Sicurezza: giro 1182; Traduttore dentro Leggi (testo, voce e audio con Eurise Voce, foto dal vivo), modo Traduci della Fotocamera, Euria e Ricerca AI di Google nella Postazione; porta di Leggi provata sull'emulatore → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/FOTOCAMERA.md`, `docs/stato/COMUNICAZIONE.md`.
- 29 novembre, Sicurezza: giro 1190; Traduttore (foglietti, più foto, orizzontale), Galleria (ritaglio, filtri), Fotocamera (foglio riconosciuto e «Scansiona», `core:pagina`), elenco `docs/MANCANTI.md`, tavole del Bilancio → `docs/SICUREZZA.md`, `docs/stato/*.md`.
- 29 novembre, pomeriggio, Sicurezza: giro 1198; accento unico per la suite (anche dalla Postazione), tutte le bolle della Scrivania nella Postazione, foto in Chat, Email (inoltro con allegati, ricerca sul server, Rimandate), Messaggi (ricerca nel testo, doppia SIM), foto nelle Note, **Bilancio** nelle Note (tavole approvate); porte nuove provate sull'emulatore → `docs/SICUREZZA.md`, `docs/MANCANTI.md`, `docs/proposte/BILANCIO.md`.
- 29 novembre, sera, Sicurezza: giro 1203; Postazione (notifiche come quelle di Android nella bolla Comunica, lettore completo con tempi, fila e testo della canzone dall'app Eurise con la porta `lyrics` provata sull'emulatore), Galleria che dà più foto a Vivaldi e al Browser → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/PICCOLE.md`.
- 29 novembre, notte, Sicurezza: giro 1208; Rubrica completa nel Telefono, bilancio di famiglia nella Chat (messaggi cifrati), fonti Email e Scontrini del Bilancio; porte nuove provate sull'emulatore; trovato lo stato della stanza della Chat in chiaro (proposta: sigillarlo) → `docs/SICUREZZA.md`, `docs/MANCANTI.md`, `docs/proposte/BILANCIO.md`, `docs/stato/COMUNICAZIONE.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 29 novembre, notte, Sicurezza: giro 1216; stato della stanza della Chat sigillato nelle stanze cifrate (approvato; da provare con due account sul telefono, aggiornare la Chat su tutti i telefoni della famiglia), bolla Calendario della Postazione con il mese → `docs/SICUREZZA.md`, `docs/stato/COMUNICAZIONE.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 29 novembre, notte, Sicurezza: giro 1221; Postazione come la pagina dell'Agenda (testata, Appuntamenti e Cose da fare, bolle unibili, un solo livello di colore, lettore completo), notifiche «viste» che nascondevano per sempre una chat, Fotocamera con poca luce (risoluzione piena, fotogrammi corti, allineamento a riquadri), numero nascosto nel Telefono → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/FOTOCAMERA.md`, `docs/stato/COMUNICAZIONE.md`.
- 29 novembre, notte fonda, Sicurezza: giro 1228; Postazione dopo la prova (testata senza ora, bolla «Sveglia e timer» con sveglia, cronometro e conto alla rovescia, data con il carattere del telefono, meteo del colore del testo, foto giusta e chiamate perse in «Da rispondere», Calendario come gli Appuntamenti e che scorre), prova d'avvio di Leggi corretta (era la finestra di scelta, non l'app) → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 29 novembre, notte fonda, Sicurezza: giro 1233; Postazione con il meteo per intero nella testata (cielo, gradi, percepita, min/max e pioggia, vento, pollini) e la bolla Salute disegnata (anello dei passi, notte con fasi, battito, settimana), Calendario con Salva ed Elimina in fondo sotto il pollice → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 30 novembre, Sicurezza: giro 1238; Telefono, arresto aprendo un contatto in modifica su Fairphone 6 / Android 16 (colonna `raw_contact_is_read_only` rifiutata) corretto in `ContactForms.load` → `docs/SICUREZZA.md`, `docs/stato/COMUNICAZIONE.md`.
- 30 novembre, Sicurezza: giro 1243; Postazione, doppio tocco su una comunicazione per aprirla nella sua app (tolto «Apri») e fila delle app musicali nella bolla Ascolto → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 30 novembre, sera, Sicurezza: giro 1247; Postazione, dock delle categorie a nove posti con A–Z a sinistra e pagina a sinistra con griglia personalizzabile e cartelle → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 30 novembre, notte, Sicurezza: giro 1251; Postazione, le webapp installate dai browser arrivano tra tutte le app (A–Z, con conferma per le app fuori dalla suite); posto «tutte le app» della dock con un'icona → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 1 dicembre, Sicurezza: giro 1267; Messaggi non si chiude più aprendo un link sms: con il testo (`SmsLink`, test e prova delle porte) → `docs/SICUREZZA.md`, `docs/stato/COMUNICAZIONE.md`.
- 2 dicembre, Sicurezza: giro 1274; l'icona Scanner (e le altre icone delle sezioni dell'app Eurise) riapre sempre la sua sezione, non l'Agenda → `docs/SICUREZZA.md`.
- 2 dicembre, Sicurezza: prova delle porte anche su Android 16 (API 36), verde; la webapp di Vivaldi che non chiede conferma dipende da Vivaldi (risposta di Chromium tenuta dall'avvio, ripiego su `INSTALL_SHORTCUT` scartato da Android 16): arresto forzato di Vivaldi e riprovare → `docs/SICUREZZA.md`.
- 2 dicembre, sera, Sicurezza: giro 1281; Postazione con la bolla «Le mie app» (app scelte, colonne, righe e icone a scelta), Eurise Posta che trova i server dei domini personali dal record MX (Infomaniak), prova delle porte anche su Android 16 → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/COMUNICAZIONE.md`.
- 3 dicembre, Sicurezza: giro 1286; Eurise Posta con «Rispondi come» (casella giusta, «Invia come…», avviso «ha già risposto» dalla segreteria condivisa) e firme per casella (completa, breve, chi risponde) → `docs/SICUREZZA.md`, `docs/stato/COMUNICAZIONE.md`.
- 5 dicembre, Sicurezza: giro 1289; Telefono rivisto da cima a fondo (scelta della SIM, Bluetooth, sensore, conferenza, seconda chiamata, nota che non si perde, numeri privati, Dimentica, segreteria, ultimo numero) → `docs/SICUREZZA.md`, `docs/stato/COMUNICAZIONE.md`.
- 5 dicembre, Sicurezza: giro 1293; Telefono (risposta a telefono bloccato, schermo spento all'orecchio, fine chiamata), app Eurise (icone che aprivano Backup, Drive o l'Agenda: corrette e provate), icone di Meteo e Calcolatrice → `docs/SICUREZZA.md`. Prossimo: revisione app per app.
- 5 dicembre, sera, Sicurezza: giro 1301; revisione app per app, primo giro: Messaggi (risposta dirottata da un'app qualunque, invio programmato visibile e annullabile, funziona da sola), Email (mailto e Condividi con l'app aperta, allegati dell'inoltro, link solo toccati), Password (AutoSpill: dominio solo dai browser conosciuti), Galleria (file privati non aperti da fuori); tutto provato prima/dopo sull'emulatore → `docs/SICUREZZA.md`, `docs/stato/COMUNICAZIONE.md`, `docs/stato/PICCOLE.md`. Prossimo: Browser, poi le altre app nell'ordine.
- 6 dicembre, Sicurezza: giri 1304 e 1308; revisione app per app, secondo giro: Browser (da altre app solo siti web; link tel:, mailto:, intent: e ritorno SSO verso le altre app, con la domanda se la pagina li apre da sola), Chat (link toccabili), Leggi, Voce, AI, Office, Mappe, Tastiera, Postazione controllate; prova d'avvio del Browser senza il falso allarme di root → `docs/SICUREZZA.md`, `docs/stato/BROWSER.md`, `docs/stato/COMUNICAZIONE.md`. Prossimo: sezioni dell'app Eurise.
- 6 dicembre, Sicurezza: giro 1314; sezioni dell'app Eurise controllate (porte, icone, backup cifrato), Galleria «Senza la posizione» e Chat con `CleanMedia` (via identificativo unico, seriale, proprietario; prova prima/dopo con la curiosa), voce di MANCANTI barrata → `docs/SICUREZZA.md`, `docs/stato/PICCOLE.md`, `docs/stato/COMUNICAZIONE.md`, `docs/stato/FOTOCAMERA.md`.
- 6 dicembre, pomeriggio, Sicurezza: giro 1327; le tre decisioni (Email con «Togli posizione e dati dalle foto», Alfred col tocco se aperto da un'altra app, Browser con fotocamera, microfono e posizione sito per sito), foto «Private» dalla Fotocamera alla cartella protetta della Galleria, scatto col volume nella destinazione sbagliata corretto; prove sull'emulatore prima/dopo → `docs/SICUREZZA.md`, `docs/stato/BROWSER.md`, `docs/stato/ALFRED.md`, `docs/stato/COMUNICAZIONE.md`, `docs/stato/FOTOCAMERA.md`, `docs/stato/PICCOLE.md`, `docs/MANCANTI.md`.
- 8 dicembre, Sicurezza: giro 1334; Alfred nel centro privacy (ciò che ricorda, voce per voce), Postazione con l'altezza delle schede, le icone della Home sopra lo sfondo (pallini delle notifiche, webapp, cartelle, trascinamento) e l'angolo squadrato corretto; prove sull'emulatore prima/dopo → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/ALFRED.md`, `docs/MANCANTI.md`.
- 8 dicembre, sera, Sicurezza: giro 1339; Postazione, un'icona lasciata sopra un'altra fa la cartella (prova delle porte verde su Android 14 e 16) → `docs/SICUREZZA.md`.
- 8 dicembre, notte, Sicurezza: giro 1355; Postazione con il pallino nell'accento e il numero intero, senza nomi sotto le icone della Home di base, icone tolte trascinandole su «Togli», webapp di Vivaldi e Brave accettate subito e messe sulla Home (la conferma si chiudeva da sola), «Come webapp» con il Browser Eurise, bolla Calendario con i giorni da toccare, impostazioni con la pressione lunga sul vuoto della Home; Office non si chiude con i documenti in sola lettura; macro di Office trovate al livello medio (spegnimento non ancora riuscito, interruttore rimandato) → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/OFFICE.md`.
- 9 dicembre, Sicurezza: giro 1357; Postazione con il tema delle icone (bolle, chiare, scure, originali, pacchetti di icone; lettura dei pacchetti comune in `core/designsystem`), provata sull'emulatore con un pacchetto di icone di prova; macro di Office sospese con la strada trovata → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/OFFICE.md`.
- 12 dicembre, Sicurezza: Mappe 148; in Android Auto tolta la bolla del meteo (messaggio della mappa) e la colonna con musica e chiamate torna in alto a sinistra → `docs/stato/MAPPE.md`, `docs/SICUREZZA.md`.
- 12 dicembre, Sicurezza: tavole del design unico della suite (sei stili, una schermata per app, accento blu, satinato senza bordi) sulla tela «Eurise · un solo design», in attesa della scelta del proprietario; nessun codice toccato → `docs/SICUREZZA.md`.
- 12 dicembre, sera, Sicurezza: pagina «F2 · Seta compatta» sulla tela del design unico (Seta con le schede compatte di Ardesia, testata senza colore, tasti e pastiglie senza contorno, solo ombra intorno), in attesa del giudizio del proprietario; nessun codice toccato → `docs/SICUREZZA.md`.
- 12 dicembre, notte, Sicurezza: design unico (proposta F2) nel codice per Agenda e Postazione più base comune, giro 1377 del ramo `prova-design` pubblicato in `apk-prova-design` (non in `apk-prova`, non unito a `brand`) → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 13 dicembre, Sicurezza: design unico, secondo giro (giro 1381 di `prova-design` in `apk-prova-design`): dialoghi e fogli di vetro, testata, tasti tondi, filtri in capsula e ricerca di vetro comuni; app Eurise, Telefono, Messaggi, Email, Chat, Password, Galleria, Leggi, Detta, Office; prova d'avvio verde → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/COMUNICAZIONE.md`, `docs/stato/PICCOLE.md`, `docs/stato/OFFICE.md`.
- 13 dicembre, Sicurezza: design unico, terzo giro (giro 1384 di `prova-design` in `apk-prova-design`): eventi del Calendario, Browser, pannello di Alfred chiaro, bolle di Chat e Messaggi, etichette come frasi; la prova d'avvio fotografa ogni app nel ramo `schermate-avvio` → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`, `docs/stato/COMUNICAZIONE.md`, `docs/stato/BROWSER.md`, `docs/stato/ALFRED.md`.
- 13 dicembre, Sicurezza: design unico anche in Mappe (giro 149) e Tastiera (giro 1386 di `prova-design` in `apk-prova-design`): accento blu della suite, schede di vetro, Invio blu → `docs/SICUREZZA.md`, `maps/EURISE.md`, `docs/stato/PICCOLE.md`.
- 13 dicembre, Sicurezza: design unico completato (giro 1388 di `prova-design` in `apk-prova-design`): data della Postazione in amaranto, linguette a capsula e bolle sul cielo, pagine interne, pulsanti della suite, vetro quasi pieno, titoli degli impegni interi → `docs/SICUREZZA.md`, `docs/stato/ORGANIZZAZIONE.md`.
- 13 dicembre, Sicurezza: design unico, ultime parti (Alfred di notte, visori di Office, pagine interne) e Mappe che ricollega l'ascolto delle notifiche per musica e testi in Android Auto → `docs/SICUREZZA.md`, `maps/EURISE.md`.
- 13 dicembre, Sicurezza: Mappe 152, testata della ricerca perla con il campo bianco a pillola (design unico) → `docs/SICUREZZA.md`, `maps/EURISE.md`.
- 13 dicembre, Sicurezza: Browser giro 1396, niente DNS anticipato e preconnect verso le agenzie pubblicitarie (segnalate da Advanced Privacy) e barra come la tavola F2 → `docs/SICUREZZA.md`, `docs/stato/BROWSER.md`.
- 13 dicembre, Sicurezza: revisione di tutte le pagine nel design unico (giro 1401 con Mappe 154; Tastiera nel giro seguente): visori PDF, interruttori e campi della suite, vetro, barre chiare in Mappe → `docs/SICUREZZA.md`.
- 16 dicembre, Sicurezza: contatti nuovi su Murena di base (anche dai vCard); Galleria, Fotocamera e PDF di Office condividono di base il file così com'è, «Togli posizione e dati» e «Riduci il peso» si accendono (`LightMedia` nuovo in `core/suite`) → `docs/SICUREZZA.md`, `docs/stato/PICCOLE.md`, `docs/stato/FOTOCAMERA.md`, `docs/stato/OFFICE.md`, `docs/stato/COMUNICAZIONE.md`.
- 16 dicembre, Sicurezza: anche la Chat manda le foto così come sono di base, con «Togli posizione e dati» e «Riduci il peso» nel foglio prima dell'invio → `docs/SICUREZZA.md`, `docs/stato/COMUNICAZIONE.md`.
- 17 dicembre, Sicurezza: tavole «Togli dati personali» (Galleria, foto di documenti, PDF, Chat, impostazioni) e File con kDrive e Proton Drive sulla tela https://claude.ai/artifact/8i3Nb6LULwgM4CKaAYAUjx, da approvare; nessun codice → `docs/SICUREZZA.md`.
- 19 dicembre, Sicurezza: Togli dati personali (riconoscitore `Sensibili`, regole nel centro privacy, foto lette da Leggi in Galleria e Chat, PDF in Office) e File con kDrive e Proton Drive; tavole di accento, date e Chat in attesa → `docs/SICUREZZA.md`.
- 19 dicembre, sera, Sicurezza: accento con sfumatura in tre colori (giorno Decisa, notte Media), date della Postazione che si regolano sul cielo, Chat con trama del fondo, graffetta unica e cartelle Persone e Gruppi → `docs/SICUREZZA.md`.
- 20 dicembre, Sicurezza: foto del chiamante che saliva in alto a sinistra a fine chiamata e ritaglio della Galleria che non prendeva i bordi, giro 1416 → `docs/SICUREZZA.md`.
