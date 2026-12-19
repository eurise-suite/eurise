# Stato dell'area Organizzazione (APK principale)

File di stato dell'area, tenuto dalle chat del progetto «Eurise · Organizzazione (APK principale)» (dal 16 novembre 2026). `docs/STATO.md` resta il
diario generale: lì si scrive solo una riga per consegna che rimanda qui. Regole in `CLAUDE.md`, sistemi in
`docs/PIATTAFORME.md`. Ramo `brand`; giri propri su `prova-organizzazione`.

## Cosa comprende
Scrivania, Agenda (prima Oggi), Calendario, Attività, Note, Contatti, Cloud, Orologio, File, Scanner, lettore PDF, bolle, suonerie e sfondi.
Fuori dall'area, anche se stanno nell'APK principale: Alfred (`docs/stato/ALFRED.md`), Meteo (`MAPPE.md`), Rubrica
dell'APK Telefono (`COMUNICAZIONE.md`), schermate per il computer (`COMPUTER.md`).

## Fatto (in breve, al 16 novembre)
- **Scrivania** (`feature/launcher`): tre pagine, home con schede e bolle (Da fare oggi, Prossimo impegno, Codici e
  consegne, Farmaci, Timer e sveglie, Appunto al volo), «I tuoi impegni» con farmaci e ricorrenze di oggi in fondo e la
  frase su tempo e strada (BolImpegni, `MeteoLineBox`). **Dock** sul telefono al posto della barra delle categorie
  (`home/Dock.kt`: Tutte le app con le categorie in colonna dal lato della mano, app che compaiono scorrendo il dito,
  apertura sulla categoria più usata; Stella con le tue app; tablet con `TabletDock`). Preferiti trascinabili, «Seleziona»
  e «Sposta in…», fino a 9 categorie. Ricerca universale con una mano. Widget delle app nelle bolle (`home/AppWidgets.kt`).
  Pannello Eurise e sfondi illustrati (stagione, meteo, feste, momento, date personali).
- **«Ti hanno cercato»**: reazioni, «Rispondi a questa frase», Allega (BolRispondi, BolAllega, `notifications/ReplyExtras.kt`),
  tondo del menu con le app per comunicare (BolComunica, BolComunicaApp), icone dirette solo nella tendina.
- **Icone nella Scrivania**: temi Eurise, Eurise a colori, Sistema, pacchetti di icone (`apps/IconThemes.kt`), stili iOS,
  Android, /e/OS e forma a scelta (`IconStyles.kt`), loghi senza simbolo staccati dal fondo (`LogoMask`). **Dal 16
  novembre, in prova**: temi «Bolle chiare (nuove)», «Bolle scure (nuove)», «Colorate (nuove)» (`SuiteDrawings.kt` generato
  da `scripts/icone_kotlin.py`, `SuiteIcons.kt`), accanto ai temi vecchi.
- **Privacy nella Scrivania**: servizi spenti di base con `ServiceGate`/`ServiceOffNotice` nelle schede (meteo, notizie,
  ricette, borsa, oroscopo, video), correzione per chi aggiorna (`PrivacyCenter.keepOldChoices`), foglio del primo avvio
  (PrivPrimoAvvio, `ServicesWelcome`).
- **Suonerie e sfondo di blocco** (14 novembre, `feature/launcher/.../sounds/`, `home/LockWallpaper.kt`): suoni per persona,
  per app e generali (persona > app > generale), taglio di una canzone con «Trova il ritornello», 8 suoni nell'APK e 13 nel
  pacchetto `suoni.zip` (`scripts/suoni.py`, lavoro `suoni.yml`); WhatsApp e Telegram suonano con Eurise quando il loro
  canale è senza suono; sfondo della Scrivania anche sul blocco (`FLAG_LOCK`, `LockWallpaperWorker` ogni ora).
- **Calendario**: Date importanti, farmaci, «Aggiungi al calendario» e apertura di un evento dalle altre app
  (`EventIntentActivity`), import .ics (`IcsImportActivity`); contratti verso le altre app: `YourDaysProvider` (compleanno o
  anniversario di oggi per Mappe), `DestinationsProvider` (impegni con un luogo), `TodayLinksProvider` (per il Browser).
- **Note, Attività, Cloud**: editor a blocchi e disegno, voci di elenco legate alle Attività, ricorrenze; sincronizzazione
  WebDAV con Murena e Nextcloud a tre vie (`Eurise/Note/<id>.html`); «Condividi › Note» (`ShareToNotesActivity`);
  «Il tuo colore» per testo, taccuini ed elenchi.
- **Orologio**: prossima sveglia sulla home; «Ti sveglia Alfred» nella sveglia (saluto, musica, rete di sicurezza verso la
  suoneria; codice in `core/data/alfred`).
- **File (Drive)**: navigatore unico telefono e cloud, icona propria nel cassetto (anche Scanner, `SectionShortcutActivity`),
  «Salva in…» / «Apri da…» comuni (`core/files`, `FilesActivity`, `FilesContract`; usati da Galleria, Browser, Office,
  Email) con il semaforo per destinazione, «Riordina» (download, file vecchi, copie doppie nel Cestino per 30 giorni, nomi
  veri per le scansioni), ricerca nel testo dei PDF, «Per i tuoi impegni», `PickFileActivity` per le altre app, «Aggiungi il
  testo (PDF cercabile)».
- **Scanner**: scatto automatico (`AutoShot`), lati rifiniti (`SideRefiner`), carta senza dominante (`DocumentFilter`), editor
  delle pagine (ScanPagine, ScanPagina, ScanRitaglio, aspetto «Perfetta»), lettura con Eurise Leggi (DocLeggi, spenta di
  base: nome, cartella, scadenze, importi, IBAN → Da fare, PDF cercabile); lettore QR con mirino animato.
- **Lettore PDF**: «Apri con» sui PDF (`PdfOpenActivity`, su una copia); dalla bolla Documenti, con Eurise Office installata,
  il PDF passa a Office (Annota, Pagine, Firma).
- **Comuni a tutta la suite** (core/designsystem): registro errori dopo una chiusura improvvisa (`CrashInstaller`,
  `CrashActivity`, processo `:errore`), `ImportScreen`, `PrivacyMeter`, `ServiceConsentSheet`.

## 22 novembre, sera: Impostazioni Eurise, proposta alle altre aree (niente codice)
- **Proposta in `docs/IMPOSTAZIONI.md`** (sulla tavola ImpEurise approvata): tre gruppi (Per tutta la suite: Aspetto, Mano e
  gesti, Privacy; I tuoi dati: Backup cifrato, Cloud e account; Le app: solo quelle installate), con per ogni voce cosa
  c'è dentro, dove sta oggi e l'area che la tiene. **Nessuna impostazione cambia padrone**: Impostazioni Eurise mostra,
  cerca e apre; tema, accento e mano restano nelle chiavi della Scrivania (nessuna migrazione).
- **Navigazione proposta**: rotta `settings` nell'app Eurise (modulo nuovo `feature/settings`), indirizzi
  `settings:<voce>/<punto>` per ricerca e altre app; ingranaggio del Pannello con tocco breve = Impostazioni Eurise e
  pressione lunga = Android; icona nel cassetto (alias `.SettingsApp`); voci nella ricerca universale;
  `LauncherActivity` con `eu.eurise.extra.SETTINGS` per aprire i fogli della Scrivania.
- **Contratto per le altre app** (parte comune, `core/suite`, da scrivere dopo il sì): `AppHubContract.METHOD_SETTINGS`
  (id, titolo, stato, parole per la ricerca) e `EXTRA_SETTING` con `ACTION_OPEN`; finché un'app non risponde, riga di
  riserva (nome e icona, apre l'app). Domande aperte per Comunicazione, Alfred, Sicurezza e per il tema della suite
  (`METHOD_THEME`).
- **Avvisate le aree** con una sezione in fondo a `ALFRED.md`, `BROWSER.md`, `COMUNICAZIONE.md`, `MAPPE.md`, `OFFICE.md`,
  `PICCOLE.md` e `docs/SICUREZZA.md`; le risposte vanno in fondo a `docs/IMPOSTAZIONI.md`.
- **Da decidere dal proprietario**: ingranaggio del Pannello (tocco breve = Eurise), icona nel cassetto, Aspetto fuori
  dalla Scrivania (con rimando). Il primo passo del codice (pagina, ricerca, nostre voci, Note › Dove salvo le
  registrazioni) non dipende dalle altre aree e può partire subito.

## 22 novembre: tutte le tavole approvate; note vocali nel backup, microfono in Scrivania e Agenda, invitati dal +
- **Il proprietario ha approvato tutte le tavole** ancora segnate «da approvare» in questo file (Note bloccate, Agenda,
  Drive, Collaborazione, pagine e bolle della Scrivania, pagina d'agenda, ImpEurise). Controllo nel codice: hanno già il
  codice tutte tranne **ImpEurise**, la **Rubrica** (RubElenco, RubNuovo, RubScheda: con Comunicazione) e le parti di
  Collaborazione elencate nei prossimi passi.
- **Audio delle note vocali nel backup cifrato** (`core/cloud/backup/BackupArchive.kt`, **area Sicurezza**): entra
  `files/note-vocali/` (le registrazioni tenute nelle Note e quelle del cloud non ancora caricate), le più recenti fino a
  60 MB perché il backup si prepara in memoria prima di cifrarlo; voce `note-vocali/<nome>.m4a`, nomi controllati; al
  ripristino tornano accanto a quelle che ci sono già. Quelle in Registrazioni o nel cloud restano fuori (stanno già fuori
  dal telefono o in una cartella pubblica).
- **Microfono della nota vocale** anche nella **Scrivania** (bolla Promemoria: note, microfono, +; apre `new_voice_note`) e
  nell'**Agenda** (barra AgeScrivi: con la barra vuota il tasto della nota diventa microfono).
- **Nome nel saluto dell'Agenda**: c'era già (`user_name` dell'Accoglienza della Scrivania).
- **Invitati dal + unico** (`core/links/QuickCaptureSheet.kt`): in un appuntamento le persone citate con «@» che hanno
  un'email in rubrica compaiono come «Invita Marco»; si scelgono a una a una, già scelte se il + è stato aperto da
  «Invita» (scheda persona, Agenda). L'invito lo manda il calendario sincronizzato (`CalendarRepository.invite`), come
  nell'editor; un avviso breve lo dice.
- **Giro**: `brand` era troppo affollato (giri annullati di continuo) e la stessa testa `0cdbb1c` è uscita come giro 1013
  dal ramo nuovo `prova-organizzazione-22nov-c` e come giro 1011 dal ramo `prova-piccole` di un'altra chat; in `apk-prova`
  c'è il 1011, identico. Rami di prova di oggi da togliere: `prova-organizzazione-22nov`, `-22nov-giro`, `-22nov-b`,
  `-22nov-c`.
- **Da provare**: backup a richiesta e ripristino su un telefono pulito con una nota vocale «Solo nelle Note»; microfono
  nella bolla Promemoria e nella barra dell'Agenda; dal + «Pranzo con @Marco domani alle 13» e «Invita Marco» con un
  calendario di Murena.

## 21 novembre, sera tardi: chiusura col microfono corretta, Ciarly cangiante (giri 945 e 949)
- **Errore del giro 934** (segnalato dal proprietario: toccando il microfono si chiudeva tutta Eurise): mentre si passava
  alla nota la barra in basso spariva (`LocalDockClearance` a 0) e il margine sotto il microfono diventava negativo
  («Padding must be non-negative»). Ora il microfono si mostra solo con la barra e il margine non scende sotto zero.
  Trovato con una prova sul telefono simulato: ramo `prova-nota-vocale`, flusso `prova-nota-vocale.yml`, script
  `scripts/prove/nota-vocale.sh` (installa, tocca il microfono, legge il registro degli errori). Resta su quel ramo.
- «Dove salvo le registrazioni?» si apre per intero e scorre (nel telefono simulato «Va bene» restava sotto il bordo).
- **Icona della Chat (Ciarly)**, chiesto dal proprietario: fondo cangiante dal blu del Browser al caffè, che sale dritto
  dal basso (versione B scelta dal proprietario, giro 963: #1E9BE0, #5A6E9A, #A8642E alle tappe 0 / 0,38 / 0,78).
  `scripts/icone.py` e `icone_kotlin.py` hanno ora «verticale» e «tappe» facoltativi per icona (le altre non cambiano);
  `SuiteDrawings.Drawing` e `SuiteBubble` (`SuiteIcons.kt`, `AppIcon.kt`) li usano nei temi della Scrivania. **Parte comune toccata**: `scripts/icone_disegni.json` (voce «Chat»); rigenerati
  `chat/.../ic_chat_background.xml` e `SuiteDrawings.kt` (temi delle icone della Scrivania). È un'app dell'area
  Comunicazione: da scrivere anche in `COMUNICAZIONE.md` se la ritoccano. La tela non è aggiornata.
- Giro 945 (solo la correzione) e giro 949 (tutto, con un commit di Comunicazione) pubblicati in `apk-prova`.

## 21 novembre, sera: nota vocale completa in codice (giro 934)
- **Approvate dal proprietario** NoteVocaleEntra, NoteVocaleRegistra, NoteVocaleOrdinata, NoteVocaleDove e ImpEurise. In
  codice le quattro della nota vocale; **ImpEurise ancora no** (tocca navigazione e voci di tutte le aree: da concordare).
- **Entrata** (NoteVocaleEntra): nell'elenco delle Note un tondo satinato col microfono sopra il + della barra
  (`VoiceNoteButton` in `NotesListScreen`). Tocco breve: nota nuova già in registrazione, nel taccuino aperto, audio nel
  posto preferito; tenuto premuto: «Dove salvo le registrazioni?», poi registra. Rotta `note?…&voice=true`
  (`NoteEditorRoute(startVoice)`), anche dalla sezione `new_voice_note` (per la Scrivania e le altre app). Annulla su
  una nota vocale nuova e vuota chiude la nota.
- **Registrazione** (NoteVocaleRegistra): «Nota vocale · taccuino», durata, onde, testo grezzo «Mentre parli» un
  paragrafo per pausa (Voce scrive un pezzo per pausa; nella trascrizione salvata un pezzo per riga), «L'audio va in: …»
  con **Cambia** sempre in vista. Il file nasce sempre nella cartella privata; a Fine va nel posto scelto.
- **Dove** (NoteVocaleDove, `voice/VoicePlaces.kt`): **Sul telefono** = MediaStore `Recordings/Eurise` da Android 12,
  `Music/Eurise` su Android 10–11 (la cartella Registrazioni per l'audio c'è solo da Android 12), su Android 8–9 file in
  Musica › Eurise con il permesso di scrittura (chiesto alla scelta; negato → cartella privata); tacchette 8. **Solo nelle
  Note** = `files/note-vocali/` (di base, tacchette 10). **Nel cloud collegato** = cartella «Note vocali» dell'account
  delle note (o del primo collegato), caricata da `VoiceUploadWorker` (WorkManager; Wi-Fi se in Cloud è scelto «solo
  Wi-Fi»), poi la copia sul telefono si toglie; per ascoltarla si scarica in cache. Tacchette del servizio. La scelta
  resta per le prossime (`eurise_notes_voice`, quindi anche nel backup delle impostazioni). Se un posto non si può usare
  l'audio resta nella cartella privata.
- **Testo in ordine** (NoteVocaleOrdinata): sotto la registrazione entrano subito i **paragrafi alle pause** (pezzi corti
  uniti al seguente, maiuscola e punto); poi, se c'è il cervello di Alfred (`voice/NotesBrain.kt`: Eurise AI con
  `BrainContract.MSG_ASK`, nessuna modifica all'APK AI), punteggiatura e maiuscole a gruppi di circa 120 parole, poi
  **titolo** della nota (se vuoto) e **titoletti** (blocchi Titolo). Ogni risposta si controlla (`VoiceOrder.acceptClean`:
  niente riassunti né aggiunte, stessi paragrafi), altrimenti resta il testo alle pause. Senza titolo: «Nota vocale del
  21 novembre». Il testo sta nella nota come blocchi normali, modificabili e cercabili.
- **Nel blocco**: posto e peso dell'audio, «riordinata da Alfred sul telefono» (o «paragrafi alle pause»), **Testo
  com'era** (la trascrizione grezza), **Riordina di nuovo** (sostituisce il testo messo l'altra volta solo se è ancora
  intatto; se è stato cambiato a mano, il nuovo va sotto la registrazione e il vecchio resta), **Riassunto** solo con il
  modello (tre righe, le note lunghe a pezzi di 600 parole; riquadro con ✕), la cosa da fare trovata. Le note vocali di
  prima hanno «Metti in ordine».
- **Formato**: `AudioBlock` con `place`, `uri`, `size`, `ordered`, `summary` → attributi `data-place`, `data-uri`,
  `data-size`, `data-ordered`, `data-summary` della `<figure data-eurise="voice">`; nella didascalia i pezzi separati da
  `<br>`. Test `VoiceOrderTest` (paragrafi, controllo delle risposte, titoletti, riassunto, andata e ritorno dell'HTML).
- **Parti comuni**: nessuna. Toccato `app` (rotta della nota e sezione `new_voice_note`).
- **Manca**: l'audio delle note vocali nel **backup cifrato** (la tavola lo dice; serve una voce in `BackupArchive`, area
  Sicurezza); ImpEurise («Impostazioni Eurise › Note» per cambiare il posto: ora si cambia tenendo premuto il microfono o
  con «Cambia»); il microfono anche nella Scrivania e in Agenda.
- **Da provare**: tocco breve sul microfono (nota nuova, testo che compare, Fine, paragrafi e poi titolo da Alfred);
  tenuto premuto, scegliere «Sul telefono» e ritrovare il file in File › Registrazioni › Eurise; «Nel cloud» con Murena e
  vedere sparire «da caricare»; Testo com'era, Riordina di nuovo dopo aver cambiato una riga, Riassunto con e senza
  modello di Eurise AI.
- Giro 934 (Compila 44919882465) da `brand`: lo spostamento forzato di `prova-organizzazione` sulla stessa testa non è
  stato permesso in questa chat.

## 21 novembre: note vocali complete e Impostazioni Eurise (tavole da approvare, niente codice)
- Richiesta del proprietario: «Nota vocale» accanto ad «Aggiungi nota»; l'audio in una cartella del telefono o nel cloud,
  a scelta; nella nota il testo trascritto e riordinato (punteggiatura, titoli, paragrafi) con Alfred; riassunto su
  richiesta; pensare a un posto unico per le impostazioni.
- **C'è già** (16 novembre, NoteVocale): registrazione 16 kHz in .m4a (`voice/VoiceRecorder.kt`) nella cartella privata
  `files/note-vocali/`, testo da Eurise Voce (Whisper sul telefono) mentre si parla, «Metti il testo nella nota», «Da fare»
  trovato. Si entra solo da dentro una nota (NoteInserisci).
- **Tavole nuove** (pagina Note, quarta fila): NoteVocaleEntra (microfono sopra il +: tocco breve registra, tenuto premuto
  sceglie dove salvare), NoteVocaleRegistra (testo grezzo mentre parli, dove va l'audio sempre in vista), NoteVocaleOrdinata
  (titolo, titoletti e paragrafi da Alfred, audio con la cartella, «Riassunto», «Testo com'era», «Riordina di nuovo»),
  NoteVocaleDove (telefono › Registrazioni › Eurise, visibile alle altre app; solo nelle Note, privata; cloud collegato,
  cartella «Note vocali»), ImpEurise (un posto unico con la ricerca: suite, dati, app; ogni app apre la sua sezione).
- **Come si farà, dopo l'approvazione**: cartella pubblica con MediaStore (`Recordings/Eurise`, senza permessi in più da
  Android 10; su Android 8–9 `Music/Eurise`); cloud con il caricamento già usato da Cloud (WorkManager, Wi-Fi); riordino e
  riassunto con il cervello di Alfred (Eurise AI, modello GGUF sul telefono) quando c'è; senza modello restano la
  punteggiatura di Whisper e i paragrafi alle pause, e «Riassunto» non compare. Il testo grezzo resta sempre («Testo com'era»).
- Impostazioni Eurise tocca parti comuni (navigazione nell'app, voci di ogni area): va concordata con le altre aree.

## 20 novembre: Telefono e Rubrica (giro 896, area Comunicazione)
- Su richiesta del proprietario questa chat ha corretto Telefono e Rubrica (APK `phone/`, area Comunicazione) e toccato
  `core/contacts` (comune con Messaggi). Dettagli in `docs/stato/COMUNICAZIONE.md`, voce «correzioni del 20 novembre».
- 21 novembre, giro 910: elenco Eurise dei numeri molesti. Parti comuni toccate: `core/suite` (`PrivacyService.SpamList`,
  `SpamList`, `SpamListContract`) e `core/designsystem` (testi del servizio, gruppo «Telefono» nel primo avvio); nell'app
  Eurise `SpamListProvider` e `SpamListWorker`. Dettagli in `COMUNICAZIONE.md`.
- 21 novembre, giro 918: l'elenco si scarica dalla pre-release `elenco-molesti` (flusso con controllo), controllo
  settimanale programmato; «Segnala a Eurise» aspetta il server Eurise (**da ricordare al proprietario**).

## 16 novembre, sera: icone nel cassetto, pulizia, tavole delle Note
- **Calendario, Attività e Note con un'icona propria** tra le app di Android (activity-alias `.CalendarApp`, `.TasksApp`,
  `.NotesApp` → `SectionShortcutActivity`, come File e Scanner), disegni della serie colorata (`scripts/icone.py`:
  `ic_calendar_app`, `ic_tasks_app`, `ic_notes_app`); la Scrivania le riconosce (`SuiteIcons`).
- **Parte comune toccata**: `core/designsystem/component/SwitchRow.kt` al posto di sette copie (Orologio, Cloud,
  Attività, Scrivania: fonti, modalità, sfondo di blocco, suoni). Tutta la riga si tocca; titolo in grassetto con la
  spiegazione sotto (`hint`/`strong`), `enabled`, `trailing`. Le altre aree possono usarlo al posto delle loro copie.
- **File divisi** (solo spostamenti, `private` → `internal` dove serve): `LauncherScreen.kt` (1783 righe) in
  `LauncherScreen`, `LauncherPhone`, `LauncherTablet`; `DriveRoute.kt` (1305) in `DriveRoute`, `DriveTabs`, `DrivePdf`
  (il lettore PDF della suite ora sta in un file suo).
- **Tavole nuove, da approvare** (pagina Note, seconda fila): NoteBlocca (cifrata sul telefono, impronta o PIN, nel cloud
  solo cifrata, fuori dalla nota solo il titolo, chiave nel backup cifrato della suite), NoteBloccata (sblocco, si
  richiude dopo 5 minuti, nell'elenco testo nascosto), NoteVocale (testo che compare mentre parli con Eurise Voce, audio e
  trascrizione nella nota, cose da fare trovate). Le entrate (lucchetto in NoteTesto, «Nota vocale» in NoteInserisci)
  erano già approvate.
- **Giro 661** (Compila 43928299330 su `prova-organizzazione`) riuscito e pubblicato in `apk-prova`: https://github.com/eurise-suite/eurise/releases/download/apk-prova/app-debug.apk

## 16 novembre, notte: Note bloccate e vocali, correzioni chieste dal proprietario
- **Note bloccate** (NoteBlocca, NoteBloccata, approvate): `LockedBlock` nel formato della nota (`<section data-eurise-lock>`),
  contenuto e titolo cifrati AES-GCM (`feature/notes/lock/NoteLock.kt`); chiave in `core/cloud/lock/LockKeys.kt`, sigillata
  dal portachiavi di Android, portata dal backup cifrato della suite (voce `lock/notes.key` in `BackupArchive`); sblocco
  con `BiometricPrompt` di sistema (Android 8: schermata del sistema), si richiude dopo 5 minuti o uscendo dall'app;
  ricerca, Alfred, Scrivania e cloud vedono solo il titolo (o niente, se nascosto). Senza blocco schermo non si blocca.
- **Note vocali** (NoteVocale, approvata): `AudioBlock` (`<figure data-eurise="voice">`), registrazione `AudioRecord` 16 kHz
  in AAC .m4a con MediaCodec (`voice/VoiceRecorder.kt`, file in `files/note-vocali/`), testo da Eurise Voce a pezzi
  mentre si parla (`voice/VoiceTranscriber.kt`, `VoiceContract`), «Metti il testo nella nota», «Da fare» trovato.
  **Manca**: i file audio non vanno ancora nel cloud (sul telefono nuovo resta il testo).
- **Blocchi delle Note**: menu sempre visibile (Sposta su/giù, Duplica, Elimina) per tabella, disegno, linea, nota vocale;
  tabella con linee tra le colonne e + / − di righe e colonne.
- **Cursore sempre in vista**: `core/designsystem/component/CaretInView.kt` (parte comune), usato in Note, Attività,
  Calendario; le altre aree possono usarlo per i loro editor.
- **Calendario**: testata compatta, via l'Agenda dalle viste, icona col numero di oggi; ogni appuntamento la sua casella.
- **Icone di altre app**: simbolo nel colore del disegno originale (`LogoMask.glyphColor`), se leggibile sulla bolla.
- **Drive**: selezione multipla (pressione lunga; Tutti, Sposta, Elimina); `glass(solid = true)` in core/designsystem ha un
  fondo quasi opaco (testata e dock di Drive non più trasparenti; vale per tutte le parti «solid»).
- **Tavole nuove da approvare**: pagina Agenda (AgeGiorno, AgeScrivi: Oggi diventa Agenda, contatti suggeriti mentre si
  scrive), pagina Rubrica (RubElenco, RubNuovo con «Dove lo salvo?», RubScheda), IcoColoreBolle (pagina Icone), Drive come
  Murena (DriveCartelle, DriveCassetto, pagina Drive e Scanner, dalle foto del proprietario).
- Giri: 671 (Note) pubblicato; il secondo (Calendario, icone, Drive) è il giro 673, pubblicato in `apk-prova`.

## 16 novembre, notte tarda: decisioni del proprietario (da fare nella prossima chat)
- **Approvate**: pagina Agenda (AgeGiorno, AgeScrivi) e pagina Rubrica (RubElenco, RubNuovo, RubScheda), **con le
  aggiunte qui sotto**. Approvate anche **tutte** le otto idee di collaborazione rapida (sotto): prima le tavole.
- **Rubrica, campi che mancano** (le tavole vanno completate e arricchite, poi il codice): titolo (Dott., Ing., Avv.,
  Prof.… prima del nome), soprannome, più numeri con l'etichetta (cellulare, casa, lavoro, fax, altro), email **e PEC**
  (separata, con il suo segno), indirizzi (casa, lavoro, altro) con via, CAP, città, provincia, paese; poi tutto ciò che
  hanno le rubriche migliori: azienda, reparto e ruolo, codice fiscale e partita IVA, compleanno e anniversario, sito e
  profili, relazioni (coniuge, figli, assistente…), nota, etichette, suoneria della persona, foto. Va fatta con l'area
  Comunicazione (la Rubrica sta nell'APK Telefono; `core/contacts` è comune).
- **Drive** (DriveCartelle, DriveCassetto da ridisegnare con queste aggiunte, poi il codice): un'icona per lo Scanner in
  alto; per il telefono e per ogni cloud lo **spazio usato su spazio totale** (barra e «86 GB su 256»), nel cassetto e in
  testa a ogni posto; la parte di oggi della nostra Drive (foto del proprietario in `docs/stato/foto/drive-oggi-16nov.jpg`: pulsanti Scansiona, Carica, Cartella;
  «Per i tuoi impegni»; «Riordina»; «Recenti» a schede) va **sotto le cartelle**, nella stessa pagina.
- **Idee di collaborazione rapida, tutte approvate** (tavole prima del codice, sui cloud scelti: Murena, Nextcloud; tacchette
  della privacy): 1) «Condividi con…» su appuntamenti, note, cose da fare, cartelle, con vede/modifica; 2) «Affida a…» una
  cosa da fare con scadenza e avviso quando è fatta; 3) agenda condivisa con l'assistente che propone appuntamenti da
  confermare; 4) elenchi condivisi (spesa, casa, ufficio) con chi l'ha preso e chi l'ha fatto; 5) nota della riunione
  condivisa, le cose da fare diventano attività assegnate; 6) disponibilità in un link, l'appuntamento nasce in tutti e due
  i calendari; 7) «Passa la palla»: inoltro di email, messaggio o documento con una riga sul da farsi e lo stato; 8) cartella
  di squadra in Drive con chi c'è e cosa è cambiato da ieri. Toccano anche Chat, Email (area Comunicazione) e Drive.

## 16 novembre, notte fonda: tavole arricchite, Agenda in codice, collaborazione
- **Rubrica, tavole arricchite** (pagina Rubrica, da riguardare col proprietario): RubNuovo (390×2760) con titolo a pillole
  (Dott., Dott.ssa, Avv., Ing., Prof., Arch.…), secondo nome, soprannome, numeri con etichetta (cellulare, lavoro, fax, +
  casa/altro), email ed **email PEC a parte col sigillo**, indirizzo con via, CAP, città, provincia, paese, azienda/reparto/
  ruolo, codice fiscale e P.IVA, compleanno e anniversario (Date importanti), sito e profili, persone legate, etichette,
  nota, suoneria, «Dove lo salvo?»; RubScheda (390×2100) con gli stessi campi in lettura, ultima ricevuta PEC, «Portami».
  Il codice della Rubrica va fatto con l'area Comunicazione (vCard 4 per titolo, PEC, relazioni).
- **Drive, tavole rifatte** (pagina Drive e Scanner, da approvare): DriveCartelle (Scanner in alto, «86 GB su 256» con la
  barra, cartelle, sotto la parte di oggi come nella foto: Scansiona/Carica/Cartella, Per i tuoi impegni, Riordina,
  Recenti a schede), DriveCassetto (telefono e ogni cloud con «x GB su y» e tacchette), DriveCloud nuova (Murena aperto).
- **Agenda in codice** (AgeGiorno e AgeScrivi approvate): `feature/today` riscritto (`AgendaScreen`, `AgendaViewModel`,
  `AgendaText` con i test, `DayPeople`, `Maxims`, raccolta di 34 massime nell'APK). Oggi si chiama «Agenda» (sezione
  della barra con il simbolo `EuriseIcons.agenda`, alias `.AgendaApp` con l'icona `ic_agenda_app` della serie colorata,
  «Agenda» nella Scrivania e nei temi nuovi). Giorno con saluto, settimana e meteo (Open-Meteo, solo se acceso), si scorre
  ai giorni prima e dopo (frecce, tocco sul titolo torna a oggi); appuntamenti con «Parti alle… · N min in auto» (Strada,
  solo se accesa); cose da fare con le persone come pillole; persone del giorno (collegate agli impegni e alle cose da fare,
  invitati in rubrica) con Chiama e Scrivi; massima del giorno; campo in basso: + crea una cosa da fare per il giorno
  mostrato, il foglio una nota, una frase da appuntamento («domani alle 10 dentista») apre il + unico già scritto.
  Le note recenti non sono più in Agenda (stanno in Note).
- **Contatti suggeriti mentre si scrive** (`core/links`: `ContactSuggestions`, `MentionQuery` con i test, `PickedPeople`):
  con «@» ovunque, e nel nuovo appuntamento anche scrivendo il nome dopo «con»; la persona scelta si collega a ciò che
  nasce (la si ritrova nella sua scheda). In Agenda, nuovo appuntamento (`EventEditorScreen`) e aggiunta rapida delle
  Attività (`QuickAddSheet`, resta «@Nome» nel titolo). Senza permesso della rubrica compare una riga per darlo.
- **Parti comuni toccate**: `core/designsystem` (solo il simbolo `EuriseIcons.agenda`), `core/data` (`RouteRepository`
  spostato da `feature/launcher/route` a `core/data/route`, stesso codice), `canvas.json` della tela (pagina nuova
  «Collaborazione», titoli di Rubrica, Drive e Agenda), `scripts/icone_disegni.json` (disegno «Agenda», Corallo vivo).
- **Collaborazione rapida, tavole** (pagina nuova «Collaborazione», da approvare): CollCondividi, CollAffida,
  CollAssistente, CollElenchi, CollRiunione, CollDisponibilita, CollPassaPalla, CollSquadra. **Attenzione**: nello stesso
  momento l'area Comunicazione ha disegnato le stesse idee (Ins* nella pagina «Chat ed Email», più InsRuoli e le Spe* delle
  spese di gruppo). Le Coll* sono la seconda proposta, vista da Agenda, Attività, Note e Drive: il proprietario sceglie o
  unisce; poi il codice si fa insieme a Comunicazione, una sola versione.
- Giro 688 (Compila 43973959364 su `prova-organizzazione`) pubblicato in `apk-prova`: https://github.com/eurise-suite/eurise/releases/download/apk-prova/app-debug.apk

## 17 novembre, primissime ore: tutte le tavole approvate, Drive in codice, prime funzioni di collaborazione
- **Approvate dal proprietario** (17 novembre): tutte le tavole del 16 notte, cioè Rubrica arricchita, Drive (DriveCartelle,
  DriveCassetto, DriveCloud), le Coll* (pagina Collaborazione) e, dalla stessa frase, le Ins* di Comunicazione. Il codice
  della collaborazione si divide (vedi `COMUNICAZIONE.md`, decisione del 17 novembre): a Comunicazione il trasporto in
  Chat ed Email (stessa scheda nei due), a noi Calendario, Attività, Note e Drive.
- **Drive in codice**: testata con cassetto dei posti (`DrivePlaces.kt`: `PlacesDrawer`, `SpaceCard`, `SpaceBar`,
  `ScannerButton`, `placePrivacy` con `privacyScore`), nome del telefono (`Settings.Global.DEVICE_NAME`), pulsante
  Scanner; panoramica: spazio usato su totale, tipi di file, cartelle del telefono in griglia (8, poi «Tutte le N»), sotto
  «Oggi» (Scansiona/Carica/Cartella, Per i tuoi impegni, Riordina, Recenti a schede: Tutti, Documenti, Scansioni, Foto,
  Dal cloud). In cima a un cloud: tacchette e spazio (`DriveData.cloudSpace`, quota WebDAV). Tolta la fila delle pillole.
- **«Condividi con…» per file e cartelle del cloud** (`ShareWith.kt`, voce «Con…» nel foglio del file, solo Nextcloud e
  Murena): email (il server manda il link personale) o nome utente dello stesso server, Vede/Modifica, chi c'è già con
  cambio e rimozione, tacchette. `core/cloud` `WebDav.shareWith/sharesOf/setShareEdit/removeShare` (API di condivisione
  OCS, la stessa dei link). È la base della «cartella di squadra»; manca «cosa è cambiato da ieri».
- **Invitati negli appuntamenti** («Condividi con…» di un appuntamento): `CalendarRepository.invite/uninvite` (Attendees
  del Calendar Provider; DAVx⁵ e il server mandano inviti e disdette), sezione Invitati nell'editor con i contatti che
  hanno un'email (`core/links` `searchEmails`, `MailContact`); avviso per il calendario solo sul telefono.
- Giro 701 (Compila 43978824089 su `prova-organizzazione`) pubblicato in `apk-prova`: https://github.com/eurise-suite/eurise/releases/download/apk-prova/app-debug.apk

## 17 novembre, mattina: icone «Come le bolle», elenchi condivisi, «Affida a…»
- **IcoColoreBolle approvata e in codice** (tema delle icone «Come le bolle», `IconThemes.BUBBLES`, **ora di base** per chi
  non ha mai scelto un tema): la bolla dell'icona prende il colore d'accento della Scrivania (il «colore delle bolle»: non
  c'era un colore delle bolle a parte, si cambia con il colore d'accento), di sera verso il blu notte; simbolo crema, o scuro
  se il colore è chiaro; le app non nostre tengono il colore del loro disegno se si legge. Con questo tema le bolle della
  Scrivania prendono un velo della stessa tinta (`launcherGlass(…, bubbleTint)`). Codice in `AppIcon.kt`.
- **Elenchi condivisi** (CollElenchi): un elenco delle Attività è un calendario di attività CalDAV; «Condividi l'elenco»
  (icona di condivisione in Elenchi, o la fascia in cima all'elenco) lo condivide sul server con email o nome utente dello
  stesso Murena/Nextcloud, Vede/Modifica, chi c'è con cambio e rimozione (`WebDav.shareCalendar/unshareCalendar`, API
  `oc:share` di Nextcloud; persone e proprietario letti con `oc:invite`, `oc:owner-principal`, `nc:owner-displayname`).
  Gli elenchi che altri condividono con te arrivano da soli (`TaskList.KIND_SHARED`). Negli elenchi condivisi un tocco
  **prende** la cosa da fare, il secondo la segna **fatta**; sotto il titolo «preso da Marta · 10:12» / «fatto da Luca ·
  ieri» con il tondo della persona. Nel VTODO: `STATUS:IN-PROCESS`, `X-EURISE-TAKEN-BY/-TAKEN-AT/-DONE-BY`.
- **«Affida a…»** (CollAffida), nella scheda dell'attività: persona tra i contatti con un'email, entro (oggi, domani, tra 7
  giorni), «Avvisami quando è fatta» (e se il giorno della scadenza alle 9 non è partita), una riga per lei. La cosa passa
  nell'elenco **«Con <persona>»**, condiviso solo con lei (vede solo ciò che le affidi). Nel VTODO: `ATTENDEE` con
  `PARTSTAT` (affidata NEEDS-ACTION, vista ACCEPTED, iniziata IN-PROCESS, fatta COMPLETED), `ORGANIZER`,
  `X-EURISE-HANDOFF` (ore dei passi), `-MESSAGE`, `-NOTIFY`: le altre app capiscono lo stato. «Come va» con i quattro passi;
  chi la riceve la segna vista aprendola e ha «Ho iniziato»; chi la affida ha «Scrivile un'email» (app di posta, finché il
  trasporto di Chat ed Email non c'è) e «Riprendi». Avvisi (canale «Attività condivise e affidate») quando arriva una cosa
  affidata, quando è fatta, e alle 9 del giorno di scadenza se non è partita. Gli invitati messi da altre app restano loro.
- Dati: `core/data` `TaskCollab` (test in `TaskCollabTest`), colonne `tasks.collab`, `task_lists.owner/members`
  (**migrazione 7→8**), `TaskRepository.takeOrDone/setCollab/addSharedList/setListPeople`; `WebDav.me()` per nome ed
  email dell'account (tenuti in `tasks_sync`). Parti comuni: nessuna di quelle elencate (solo `core/data` e `core/cloud`).
- **Da provare** con due account Murena: condividere un elenco, prendere e spuntare dai due telefoni, affidare una cosa e
  vedere arrivare l'avviso; verificare che Murena accetti la condivisione per email (`mailto:`) e non solo per nome utente.
- Giro 717 (Compila 43991645566 su `prova-organizzazione`).

## 17 novembre, tarda mattina: riunione «Assegna a tutti», cartella di squadra, Infomaniak verificato
- **Nota della riunione** (CollRiunione, la nostra parte): nella chiusura della riunione ogni azione con «@nome» che
  corrisponde a un invitato con email (nome, cognome o inizio dell'indirizzo) mostra «a Laura», e il pulsante diventa
  **«Assegna a tutti»**: l'azione nasce affidata a lei (stesso modello di «Affida a…»: elenco «Con …» condiviso solo con
  lei, avviso a chi l'ha affidata quando è fatta). Nella riunione, sotto «Azioni», «a Laura · vista» per ciascuna.
  **Manca**: la nota stessa scritta a più mani dagli invitati (serve che le Note degli altri ricevano le note condivise).
- **Cartella di squadra in Drive** (CollSquadra): in una cartella di Nextcloud/Murena condivisa con qualcuno, in cima
  le persone, «Marco e Laura modificano · Luca vede», «Gestisci» (il «Condividi con…» della cartella) e **«Cambiato da
  ieri · N»** con le frasi del server dall'app Attività di Nextcloud (`WebDav.activity`, `DriveData.team`, `DriveTeam.kt`);
  un tocco su un cambio apre il file. Se l'app Attività non c'è sul server, la sezione non compare.
- **Parte comune nuova in `core/cloud`**: `TaskSharing` (condivisione degli elenchi delle Attività, nome ed email
  dell'account, condivisioni in attesa), usata da Attività e Note. `Collab` delle Attività la richiama.
- **Infomaniak, verificato il 17 novembre** sulle guide ufficiali: **WebDAV di kDrive non è disponibile con my kSuite
  e my kSuite+** (né con kSuite Free/Standard); c'è con kDrive Solo, Team, Pro e kSuite Business/Enterprise. La via API
  vuole un token con lo scope «drive», che si crea a mano nel pannello (contro la regola dei due tocchi) e che le
  applicazioni OAuth registrate non ricevono (prova del 9 novembre). Quindi con il piano del proprietario kDrive non si
  può collegare in modo pulito: o un piano kDrive con WebDAV (poi la password per le app, già gestita), o chiedere a
  Infomaniak lo scope «drive» per l'app OAuth di Eurise. La **posta** Infomaniak funziona in IMAP/SMTP con una password
  per le app (`Providers.kt`), è dell'area Comunicazione. Decisione del proprietario.
- **Accento «Ceruleo»** (chiesto dal proprietario): il colore del gufo del Browser con la stessa sfumatura del suo tondo
  (`ExtraTint.Ceruleo`, `Accent.gradient`); la sfumatura si vede nel campione e nelle bolle delle icone «Come le bolle»
  (`LocalAccentGradient`); altrove l'accento resta un colore pieno (#1298DF di giorno, #5EB9E9 di sera). Fuori dai colori
  «Vario» (`inPalette = false`) perché aggiungerlo non cambi i colori delle categorie. Le altre app lo ricevono già con la
  tavolozza di `AppearanceContract` (colore pieno).
- **Sfondo del blocco che non funziona** (segnalato dal proprietario): dal codice non si vede un errore certo. Ora, se
  `setBitmap` risponde 0, si riprova con `setStream`; si controlla che il blocco abbia davvero uno sfondo suo
  (`getWallpaperId(FLAG_LOCK)`), e l'avviso «non ha accettato» mostra il **motivo** dato dal sistema. Da riprovare sul
  telefono del proprietario e leggere il motivo.
- Giro 723 (Compila 43997542215 su `prova-organizzazione`; il 720 è stato sostituito).

## 17 novembre, mattina (dopo le prove): icone «Sfondo delle bolle», Ceruleo cangiante, sfondo dietro le recenti
- **Sfondo del blocco**: sul telefono del proprietario è arrivato dopo un riavvio. Aprendo le **app recenti** compariva
  per un attimo il vecchio sfondo: è lo sfondo di sistema della home, che la Scrivania non usava (disegna da sé la sua
  scena). Ora `LockWallpaper.refreshHome` mette come sfondo di sistema della home la scena della Scrivania, ridisegnata solo
  quando cambia (momento del giorno, meteo, feste); interruttore «Dietro le app recenti › Stesso sfondo della Scrivania»
  (acceso di base) in Sfondo anche sul blocco. Il blocco non cambia (Android gli tiene il suo).
- **Ceruleo cangiante**: oltre al campione e alle bolle delle icone, tutti i fondi pieni nel colore d'accento della
  Scrivania (pulsanti, giorno di oggi, numeri, risposte rapide, suonerie…) usano la sfumatura del gufo
  (`Modifier.accentBackground`, `apps/AccentFill.kt`). Interruttori, caselle e testi restano a colore pieno (Material non
  accetta sfumature).
- **Icone «Sfondo delle bolle»** (`IconThemes.BUBBLE_GLASS`, **ora di base**): la bolla è il vetro delle bolle della
  Scrivania; «Segui il colore delle bolle» (acceso: di sera vetro scuro; spento: sempre chiaro). Le nostre app con il loro
  disegno nei colori cangianti (serie chiara o scura secondo il vetro); le altre con il simbolo nel **colore dominante
  dell'icona originale** (`AppColors.originalTint`, senza portarlo alle tinte della suite: WhatsApp verde, Telegram
  azzurro) con una sfumatura dal più chiaro al più intenso (`shimmer`). Il tema di prima resta come «Colore d'accento».
- Giro 731 (Compila 44052844574 su `prova-organizzazione`).

## 17 novembre, fine mattina: tavole IcoCeruleo e IcoCeruleoNotte (scelto E di giorno, F di sera)
- Il proprietario: la sfumatura del Ceruleo va bene e resta; **dove l'accento è pieno deve tendere al blu intenso**, non
  al chiaro. Tavola **IcoCeruleo** (pagina Bolle della home, in alto): sette blu pieni da A #1298DF (oggi) a G #003AC7,
  ciascuno su pulsante, giorno di oggi, interruttore, numero, testo, con il contrasto del testo bianco (A 3,2:1 non
  basta; da C #0B74D8 in su va bene). Toccato `canvas.json` della tela (una voce in `boards` e in `order`). Dopo la scelta:
  `ExtraTint.Ceruleo.light` (e un `dark` coerente), la sfumatura non cambia.
- Tavola **IcoCeruleoNotte** accanto: gli stessi sette blu sul tema Notte. Presi come sono si leggono male (da 3,6:1 di A
  a 1,7:1 di G); schiariti per la sera arrivano a 4,5:1 (testo bianco sopra circa 4:1) e da C a G si somigliano molto.
  Per ognuno la versione di sera calcolata (`dark`), da usare con la scelta del proprietario.
- **Scelto: E di giorno (#0552DC), F di sera (#85A4F1)**, in `ExtraTint.Ceruleo`; sfumature invariate. **Giro 735** (Compila 44079077368).
- Parte non nostra toccata: `chat/src/main/res/values/bussola_strings.xml`, apostrofo non protetto in `bu_rep_type`
  («un'immagine») che fermava la compilazione di tutti (giro 734); corretto con `\'`.

## 17 novembre, pomeriggio: agenda con l'assistente (CollAssistente, InsAssistente)
- **Prove del proprietario sul 735**: l'esito non è ancora arrivato (la chat del 17 pomeriggio non l'ha ricevuto).
- **Come funziona**: sul cloud dell'utente (Murena o Nextcloud; l'account delle note se sa condividere, altrimenti il primo
  dei due) nasce il calendario di appuntamenti **«Proposte»** (`eurise-proposte`), condiviso **in modifica** con chi aiuta
  (email o nome utente dello stesso server). Lei ci scrive le proposte con qualunque app di calendario (anche Eurise: con
  DAVx⁵ le compare «Proposte (Mario)» tra i calendari dell'editor); la prima riga della descrizione è il perché. I
  calendari scelti in «Cosa vede» le si condividono in sola lettura («Titoli»); gli appuntamenti privati (CLASS
  confidenziale) Nextcloud li mostra come «Occupato». «Libero/occupato» per un calendario intero non c'è: Nextcloud non
  ha questa condivisione (la tavola InsAssistente lo prevedeva per Personale; ora è «Non vede»).
- **Schermo** «Agenda con Laura» (`feature/calendar/assistant/AssistantScreen.kt`, rotta `calendar/assistant`): settimana
  con i punti (grigi le proposte), «Da confermare · N», schede con «Laura propone · perché», Conferma / Altra ora (giorno e
  ora, stessa durata) / ✕, «Conferma tutte e N» in basso a destra, «Le confermate vanno in» (calendario del telefono, di
  base quello con lo stesso nome del primo calendario che lei vede), «Cosa vede Laura», tacchette, «Smetti di condividere».
  Senza assistente lo stesso schermo serve a condividere (persona tra i contatti con email, calendari di lavoro già scelti).
- **Confermata**: nasce nel calendario scelto (Calendar Provider, poi DAVx⁵ la porta sul server, dove lei la vede se ha
  quel calendario) e la proposta si cancella dal server. **Rifiutata**: resta su «Proposte» con `STATUS:CANCELLED` (lei la
  vede barrata); le annullate passate e le proposte passate da più di un giorno si tolgono da sole.
- **Nel Calendario**: proposte in grigio nelle viste (se il calendario «Proposte» non è già sul telefono; se c'è, i suoi
  appuntamenti diventano grigi), un tocco apre l'agenda condivisa; striscia «Agenda con Laura · N da confermare» sotto le
  viste. **Avviso** delle proposte nuove (canale «Agenda con l'assistente») dal lavoro `AssistantSyncJob` nella
  sincronizzazione del cloud (ogni 30 minuti); tocco → sezione `proposals`. Voce «Agenda con l'assistente» in Cloud.
- Codice: `core/cloud` `Proposals` (nuovo; `CloudSync` sincronizza anche con la sola agenda attiva), `WebDav.calendarObjects`
  (REPORT con `calendar-data`), `mkCalendar(…, events = true)`, `DavCalendar.events`; `core/data` `Ics.Event` con `uid`,
  `status`, `organizer` e `Ics.withStatus` (test in `IcsTest`); `feature/calendar` dipende ora da `core/cloud`. Parti comuni
  dell'elenco: nessuna.
- **Manca**: le proposte nell'Agenda (sezione Oggi); «Altra ora» che torna all'assistente come controproposta (ora decide
  l'utente e l'appuntamento nasce a quell'ora); proporre da Eurise con un pulsante «Proponi a Mario» invece di scegliere il
  calendario «Proposte (Mario)».
- **Da provare** con due account Murena: condividere l'agenda, scrivere una proposta dal secondo account (anche dal web di
  Murena), vederla arrivare con l'avviso, confermarla, rifiutarne una e controllare che dall'altra parte risulti annullata.
- Giro 748 (Compila 44118965229 su `prova-organizzazione`; il 745 si era fermato su `chat/.../ChatModel.kt`: setter di
  `workQuiet` con lo stesso nome JVM di `setWorkQuiet`, corretto con `@set:JvmName("assignWorkQuiet")`, parte non nostra).

## 17 novembre, sera: pagine della Scrivania a piacere (tavole da approvare)
- **Chiesto dal proprietario**: mettere le app delle categorie in qualunque pagina della Scrivania, **aggiungere tutte le
  pagine che vuole e farci quello che vuole**. Oggi nel codice le pagine sono tre fisse (bacheca a sinistra, home, riepilogo
  a destra) e un'app va solo nei Preferiti della home («Aggiungi alla home», `LauncherViewModel.toggleFavorite`, un elenco
  solo, al massimo colonne × righe).
- **Tavole nuove** (pagina Scrivania, fila «Pagine della Scrivania a piacere», y 12400): **ScrPagAggiungi** (pressione lunga
  su un'app: «Aggiungi alla Scrivania» con le miniature delle pagine, tocco breve = la pagina con la stella, «Nuova» crea una
  pagina con l'app; anche in «Seleziona più app › Sposta in… › Scrivania»), **ScrPagTrascina** (trascinare app, bolle,
  cartelle e widget: al bordo si passa alla pagina accanto, sulla fila delle pagine si salta, sul «+» nasce una pagina),
  **ScrPagGestisci** («Le tue pagine»: miniature da riordinare, ⋯ con Rinomina e simbolo, Sfondo, Apri da qui, Duplica,
  Quando si vede, Elimina con 30 giorni nel Cestino; ci si arriva pizzicando o da un punto vuoto › Pagine),
  **ScrPagNuova** (nome, simbolo, parti da Vuota / App e bolle / Solo bolle / Copia, solo in una modalità, sfondo, apri da
  qui), **ScrPagLibera** (una pagina tua in modifica: griglia 4 × 7 con app, cartella, bolla, widget di un'altra app e
  appunto, ognuno spostabile e con la misura che vuoi; barra App, Bolla, Widget, Cartella, Testo, Fatto).
- Bacheca e riepilogo diventano pagine come le altre (si possono riordinare, nascondere, riempire di app).
- **Parte comune toccata**: `canvas.json` della tela (cinque voci in `boards` e `order`, nota `t-pagine`).
- **Approvate dal proprietario («procedi») e in codice** nello stesso giorno, tranne ScrPagTrascina:
  - **Modello**: `home/DeskPages.kt` (`DeskPage` con id, nome, simbolo, modalità; `PageSymbol`; `PageStart`; codifica).
    `LauncherSettings.pages`, `startPage`, `addPage` (la stella), `pageSlots` (bolle delle pagine nuove), `slotsOf`/`withSlots`
    per tutte le pagine. Le app sono bolle `HomeKind.App` (`HomeSlot.app`, chiave `app#…` codificata; larghezza minima 0,2,
    di base 0,25: quattro per riga), disegnate da `PageApp` in `LauncherPhone.kt`.
  - **Carosello**: le pagine visibili (con la modalità accesa) nell'ordine scelto; parte da `startPage`, il tasto Home porta
    lì. Bacheca, riepilogo e pagine nuove usano `SidePage` con le stesse bolle; catalogo e widget per pagina (`sideCatalog`
    e `widgetPage` ora sono id di pagina).
  - **Fogli** (`home/PagesSheet.kt`): `PagesSheet` («Le tue pagine», dai puntini in basso, ora toccabili), `PageDialog`
    (pagina nuova o modifica), `PagePickerSheet` («Dove metto…?»). Voci «Aggiungi alla Scrivania…» nel menu delle app delle
    categorie (`AppTile.onAddToPage`) e pressione lunga in «Tutte le app» della dock (`AllAppsPanel.onHold`).
    `LauncherViewModel.addToPage` (sulla home nei preferiti finché c'è posto, poi tra le bolle), `createPage`, `deletePage`.
  - **Non ancora**: miniature vere delle pagine; il Cestino per le pagine eliminate (ora c'è la conferma); cartelle e testo
    libero dentro le pagine nuove. (Trascinamento e preferiti verso altre pagine: fatti nel giro 772, sezione sotto.)
  - Giro 760 (Compila 44166106646 su `prova-organizzazione`).

## 17 novembre, notte: trascinamento tra le pagine (ScrPagTrascina, approvata)
- **Prove del proprietario sui giri 735, 748 e 760**: l'esito non è arrivato in questa chat (annunciato, non incollato).
- **Come funziona**: un'app o una bolla tenuta premuta e trascinata va su qualunque pagina della Scrivania. Ai bordi, tenendola
  un attimo (550 ms), si passa alla pagina accanto (frecce ai lati); sulla **fila delle pagine** in alto (etichette con
  simbolo e nome) si salta diretti; sul **«+»** nasce una pagina nuova dopo quella vista, con l'oggetto dentro (nome
  «Pagina», si rinomina in «Le tue pagine»). Sulla pagina un **buco tratteggiato «qui»** mostra dove cadrà e le altre bolle
  fanno spazio (prima o dopo la bolla sotto il dito, secondo la metà; sotto tutte, in fondo). Sulla home, sopra i
  preferiti, l'app entra tra i preferiti (la griglia si accende) se c'è posto, altrimenti tra le bolle della home.
- **Da dove si parte**: dalle categorie (si tiene premuta e si riordina come prima; appena si muove compare la fila delle
  pagine in alto e, salendoci sopra, l'app passa alla Scrivania); da «Tutte le app» della dock (tenuta ferma: «Dove
  metto…?» come prima; trascinata: si porta); dai preferiti della home (sulla fila o ai bordi escono dalla griglia: è la
  voce «app dei preferiti spostabili» che mancava); da **ogni app e bolla** delle pagine, home compresa, widget compresi
  (tenuta ferma: entra in modifica come prima, al rilascio; trascinata: si porta). Le cartelle nelle pagine non ci sono ancora.
- **Codice**: `home/DeskCarry.kt` (`DeskCarry` con `CarryItem`/`CarryTarget`, `deskCarryTracker` sulla radice della Scrivania
  che segue il dito nel passaggio Initial, così il trascinamento sopravvive alle pagine e alle categorie che escono di
  scena; `carryIndex`, `CarryHole`, `DeskCarryLayer` con fila delle pagine, frecce e oggetto sotto il dito);
  `List<HomeSlot>.placing` in `DeskPages.kt`; `LauncherViewModel.carryTo`; `HomeBubble` registra dove sta ogni bolla
  (`carryBounds`, `LocalDeskPage`); passaggi in `CategoryPages`, `FavoritesGrid`, `HomeBoard`, `AllAppsPanel`. Test in
  `DeskCarryTest`. Solo telefono (sul tablet la Scrivania è una pagina). Parti comuni: nessuna.
- **Da provare**: portare un'app da una categoria su «Lavoro» passando dalla fila; da «Tutte le app» sulla bacheca; un
  preferito della home su un'altra pagina; una bolla (anche un widget) dalla home a una pagina nuova col «+»; il bordo per
  girare pagina; tenere ferme app e bolle (menu, modifica) per vedere che non è cambiato niente.
- Giro 772 (Compila 44188594640 su `prova-organizzazione`; il 766 si era fermato su una chiamata con nome completo di una
  funzione con ricevitore `BoxScope`).

## 18 novembre: spostare app tra categorie e fare cartelle (dalla dock e dalle pagine)
- **Prove del proprietario sul giro 772**: il trascinamento tra le pagine funziona (dalle categorie, preferiti, bolle e widget
  col «+», bordi, menu e modifica da fermi). **Non funzionavano** spostare un'app da una categoria all'altra e creare
  cartelle: le voci c'erano solo nelle pagine intere delle categorie, non in «Tutte le app» della dock (tenuta ferma apriva
  solo «Dove metto…?») né nelle app delle pagine (tenuta ferma entrava in modifica).
- **«Tutte le app» della dock**: tenuta ferma, un'app apre il suo menu, lo stesso delle categorie (crea cartella, sposta
  in…, preferita, aggiungi alla Scrivania…, informazioni). Trascinata: sopra un'altra categoria della colonna (si accende)
  **si sposta lì**; sopra un'altra app **nasce una cartella** con le due (nome di base, nella categoria aperta o, da «Tutte»,
  in quella dell'app sotto; l'app portata passa in quella categoria); sopra una cartella **ci entra**; uscendo dal pannello
  va sulla Scrivania come prima. Il pannello mostra in testa le cartelle della categoria (un tocco le apre) e non ripete
  le app che stanno in una cartella.
- **App delle pagine**: tenute ferme aprono lo stesso menu, più «Modifica la pagina» (la modifica di prima) e «Togli dalla
  pagina». Le bolle tenute ferme entrano in modifica come prima. Una cartella creata da qui nasce nella categoria
  dell'app (le cartelle dentro le pagine non ci sono ancora).
- **Codice**: menu comune `AppMenu` / `AppMenuFor` con `AppMenuActions` (`LocalAppMenu`) in `home/HomeParts.kt`, usato da
  `AppTile`, `AllAppsPanel`, `PageApp`; `SlotMenu` (`LocalSlotMenu`) in `HomeBoard`; `DeskCarry` sa del pannello (`panel`,
  `panelCats`, `panelApps`, `inPanel`, `dropCategory`, `dropOnApp`; `CarryItem.category`). Parti comuni: nessuna.
- **Da provare**: in «Tutte le app» tenere ferma un'app (menu), trascinarla su un'altra categoria, trascinarla su un'altra
  app (cartella) e poi una terza sulla cartella; nelle pagine intere delle categorie «Sposta in…» e «Crea cartella» dal
  menu; un'app su una pagina tenuta ferma (menu con «Modifica la pagina»).
- Giro 782 (Compila 44198366637 su `prova-organizzazione`).

## 18 novembre, mattina: pagina d'agenda (giro 827) e pulizia della tela
- **Agenda come una vecchia agenda** (tavola `AgePagina`, approvata con le correzioni del proprietario): in alto «Buongiorno
  Marco» (nome da Aspetto della Scrivania, `user_name` in `eurise_launcher`) e a destra «2026 · settimana 47 · 321° giorno»;
  a sinistra, in una colonna di 88 dp, nome del giorno e mese con le lettere distribuite e il numero misurato perché due
  cifre la riempiano (`DayNumber`, `SpreadText`); a destra meteo e massima (tolta la scheda della massima in fondo). Colori
  del numero: blu notte i feriali, salvia i prefestivi (sabati e vigilie), amaranto i festivi (domeniche e feste,
  `ItalianHolidays`); nome del giorno colorato solo nei prefestivi e festivi; versioni chiare per il tema Notte. Fondo
  unico, filo quasi invisibile, niente frecce (si scorre). `AgendaText.dayKind`, `dayOfYear` con test.
- **Numero arrotondato**: Nunito Bold con le sole cifre (`feature/today/res/font/nunito_digits_bold.ttf`, 2,6 KB, SIL OFL
  1.1, licenza in `assets/licenze/nunito-OFL.txt`). In Aspetto della Scrivania «Numero del giorno nell'Agenda»:
  Arrotondato (di base) o Il nostro (Plus Jakarta Sans leggero), chiave `agenda_number_ours`.
- **Tela ripulita** su richiesta del proprietario (512 → 471 file): tolte le tavole segnate «superata» o rese inutili da
  una scelta: tutta la pagina «App e launcher» (prima versione: LauncherPhone, LauncherSearch, LauncherDrawer,
  LauncherSettings, LauncherTablet, LauncherTabletApps, Drive, Scanner, Galleria, Mail, Note, Calendario, Orologio,
  Telefono, Messaggi, Contatti, PDF, Traduttore, Mappe, Assistente, Riconosci, ModalitaAuto, con la pagina e i suoi
  titoli); il primo set di icone (Main, Home, Tendina, Icon); le prove del simbolo prima della stella polare
  (BrandSimbolo, BrandStelle, BrandStelleVive, BrandStelleMare, BrandRiflesso, BrandProve5, BrandProve6, BrandCielo,
  BrandSfera, BrandGlobo, con i titoli delle file); CalTreGiorniGrafite e CalFondoBianco (non scelti); ScrHomeAttuale,
  ScrAccoglienzaA e B (scelta la C). Restano BrandLogo e BrandMark (componente usato da altre tavole). Le versioni
  precedenti della tela le conservano. **Parte comune toccata**: `canvas.json` della tela.

## 18 novembre, sera: bolle che si adattano accese di base (giro 838)
- Il proprietario vedeva le bolle vuote restare alte: l'opzione era spenta di base e non l'aveva accesa (poi l'ha accesa
  e funziona). Dal giro 838 l'opzione è **accesa di base**, anche dove l'app c'era già (chiave nuova
  `adaptive_bubbles_on`, perché la vecchia era salvata spenta); si spegne da Aspetto. Questo cambia la scelta
  «spenta di base» del giro 800: da confermare con il proprietario.
- Giro 838 pubblicato in `apk-prova` con `run_id` alle 22:57.

## 18 novembre, pomeriggio: Calendario, Messaggi e Appunti fissati si adattano anche loro (giro 837)
- **Cosa cambia**: con «Bolle che si adattano» accesa le tre schede non hanno più l'altezza fissa (Calendario 300,
  Messaggi 240, Appunti fissati 200) ma seguono il contenuto, ognuna per conto suo, senza maniglia dell'altezza né catena,
  come le altre bolle a elenco. Calendario: mese e, accanto, **tutti** gli impegni e le cose da fare del giorno scelto
  (prima 4 e 3); Messaggi: tutte le righe; Appunti fissati: tutte le note fissate (prima 12), una riga sola se non ce ne
  sono. Con «Altezza massima» (metà o un terzo dello schermo) la scheda si ferma lì e scorre dentro di sé; senza massimo
  non scorre. Spenta l'opzione, tutto torna come prima (altezza scelta o di partenza).
- **Codice**: `HomeKind.adapts` con Calendar, Messages, Notes; `SummaryCard` senza scorrimento interno quando la bolla si
  adatta senza massimo (una colonna con peso e scorrimento, dentro una pagina che scorre, non avrebbe un'altezza);
  `LauncherPhone` non impone l'altezza di partenza alle schede che si adattano; `InteractiveMonth` e `PinnedNotesCard`
  senza tetto di righe con `LocalBubbleGrows`. Testo dell'interruttore aggiornato; `SnapHeightTest` esteso. Parti comuni:
  nessuna.
- **Da provare**: accendere l'opzione con le tre schede sulla home o su una pagina; giorno vuoto e pieno nel Calendario
  (toccare un giorno con molti impegni), molti e nessun messaggio, nessuna e molte note fissate; poi «Metà schermo».
- **Giro 837** compilato da `brand` (Compila 44295933239): lo spostamento di `prova-organizzazione` sulla stessa testa
  non è stato permesso in questa chat.
- **«Pacchetto non valido» (risolto)**: alle 12:16 `apk-prova` era stato ripubblicato senza numero di giro e aveva preso
  il **giro 821** (versione 921), più vecchio di quello sul telefono: Android lo rifiuta. Senza `run_id` il flusso prende
  l'ultimo giro di Compila *riuscito per intero* su brand, e da quando il Flatpak fallisce i giri recenti risultano falliti
  anche con gli APK buoni. Ripubblicato il 837 alle 13:52 (versione 937). Finché il Flatpak non torna verde, pubblicare
  **sempre con `run_id`**.

## 18 novembre, notte: bolle che si adattano (giro 800) e pagina d'agenda (tavola da approvare)
- **Decisioni del proprietario** sulle tavole ScrBolleAdatta: si allungano **senza limite**, con un massimo facoltativo;
  affiancate **ognuna per conto suo**, con uno scatto e un indicatore quando hanno la stessa altezza; elenco ok.
- **Codice (giro 800)**: impostazione in Aspetto «Bolle che si adattano» (spenta di base) con «Altezza massima»: Nessuna,
  Metà schermo, Un terzo (`adaptiveBubbles`, `adaptiveMax`). Accesa, le bolle a elenco (`HomeKind.adapts`: I tuoi impegni,
  Da fare oggi, Ti hanno cercato, Prossimo impegno, Farmaci, Codici e consegne) ignorano altezza scelta e catena, mostrano
  tutte le righe (`LocalBubbleGrows`, gli elenchi interni non scorrono più da soli) e non hanno maniglia dell'altezza né
  catena; «I tuoi impegni» in una giornata vuota è una riga sola con il «+». Per tutte le altre bolle la maniglia
  dell'altezza **scatta** sull'altezza della vicina non legata (entro 12 dp, `snapHeight`), con vibrazione ed etichetta
  «Stessa altezza». Calendario, Messaggi e Appunti fissati: fatti nel giro 837 (sezione sopra). Test `SnapHeightTest`.
- **Pagina d'agenda (tavola `AgePagina`, pagina «Agenda» della tela, sopra la fila, da approvare)**: intestazione come una
  vecchia agenda: il numero del giorno grande in amaranto (#8C2F39), sopra il giorno e sotto il mese (più anno e
  settimana); accanto meteo e massima del giorno; sotto appuntamenti, cose da fare, persone di oggi come prima; la massima
  non sta più in fondo.
- **Tela**: tolta la mia tavola `ScrBolleAdattaTanto` (superata dal codice) per fare posto ad `AgePagina`; aggiornata
  `ScrBolleAdattaImpostazioni`; `canvas.json` toccato. La tela resta a 512 file.

## 18 novembre: bolle che si adattano al contenuto (tavole da approvare)
- **Richiesta del proprietario**: un'opzione per le bolle della Scrivania che si adattano al contenuto: con pochi o nessun
  impegno e cosa da fare si riducono, con tanti si allungano.
- **Tavole** sulla pagina «Bolle» della tela, fila «Bolle che si adattano al contenuto · da approvare» (y 3900):
  `ScrBolleAdattaPoco` (giornata quasi vuota: una riga per bolla), `ScrBolleAdattaTanto` (giornata piena: righe fino
  all'altezza scelta, poi «Altri…»), `ScrBolleAdattaImpostazioni` (interruttore «Bolle che si adattano» in Impostazioni
  della Scrivania, spento di base; quali bolle si adattano e quali no; due bolle affiancate restano alte uguali, prendono
  la più piena). **Parte comune toccata**: `project/canvas.json` della tela (tre tavole e la nota `t-bol4`). La tela ora
  ha 512 file, il massimo: per le prossime tavole bisognerà toglierne qualcuna superata.
- **Oggi nel codice** (`HomeBoard`): l'altezza è fissa se scelta con la maniglia, se la bolla è affiancata (prende la
  scelta o la naturale più alta) o di base per alcune (Calendario 300, Messaggi 240, Appunti 200…); altrimenti è quella del
  contenuto. Con l'opzione accesa l'altezza scelta diventerà il massimo e il contenuto deciderà sotto.

## Tavole (tela «Icone della suite»)
- **Approvate e in codice**: pagine Scrivania, Calendario, Note, Attività, Cloud, Orologio, Bolle (tavole dall'8 al 10
  novembre, comprese RicBasso/RicAppuntamento/RicDocumenti e le Int* di riunioni, viaggi, modalità, cestino unico);
  Scrivania fila 12 (ScrDock, ScrDockTieni, ScrDockStella, BolComunica, BolComunicaApp: la tavola ScrDock non è stata
  ridisegnata con la correzione delle categorie in colonna, il codice segue la descrizione); Bolle (WidAggiungi, WidBolla,
  BolRispondi, BolAllega, BolImpegni); Drive e Scanner (ScanPagine, ScanPagina, ScanRitaglio, FileSalvaIn, FileApriDa,
  DocLeggi, DocMotore); «Suonerie e sfondo» (SuoSuonerie, SuoTaglia, SuoRegole, SfoBlocco); Privacy (PrivPrimoAvvio);
  Icone (IconeStili, IconeColori).
- **Approvate, codice in prova o da finire**: Icone (IcoBolleChiare, IcoBolleScure, IcoColorate): APK in codice, nella
  Scrivania come temi «(nuove)» accanto ai vecchi; Calendario, Attività e Note non hanno ancora un'icona di sistema loro.
- **Approvate, sul computer (le segue l'area Computer, `COMPUTER.md`)**: PcOggi e PcOggiNotte in codice dal 16 novembre
  (`desktop/app`, dati dal telefono col Ponte); PcCalendario, PcNote, PcAttivita da scrivere.
- **Approvate e in codice dal 16 novembre (notte fonda)**: AgeGiorno, AgeScrivi (Agenda). NoteBlocca, NoteBloccata,
  NoteVocale in codice (giri 671 e 673).
- **Approvate e in codice dal 17 novembre (pomeriggio)**: CollAssistente, InsAssistente (agenda con l'assistente).
- **Approvate e in codice dal 17 novembre (sera e notte)**: ScrPagAggiungi, ScrPagGestisci, ScrPagNuova, ScrPagLibera (giro 760),
  ScrPagTrascina (giro 772).
- **22 novembre: approvate tutte le tavole** di questo file. Codice ancora da scrivere: ImpEurise (con le altre aree),
  la Rubrica (con Comunicazione), le parti di Collaborazione dei prossimi passi.
- **Approvate e in codice dal 21 novembre (sera)**: NoteVocaleEntra, NoteVocaleRegistra, NoteVocaleOrdinata,
  NoteVocaleDove (giro 934).
- **Approvate, codice da scrivere**: RubElenco, RubNuovo, RubScheda (Rubrica arricchita, approvata il 17 novembre: il
  codice con l'area Comunicazione); CollDisponibilita, CollPassaPalla (con Comunicazione) e le Ins* di
  Comunicazione.
- **Approvate e in codice dal 17 novembre**: DriveCartelle, DriveCassetto, DriveCloud; «Condividi con…» per Drive e per
  gli appuntamenti (invitati).
- **Approvate e in codice dal 17 novembre (mattina)**: IcoColoreBolle (tema «Come le bolle», di base), CollElenchi,
  CollAffida; CollRiunione (affidamento delle azioni; manca la nota a più mani), CollSquadra.

## Prossimi passi, in ordine
1. **Prove del proprietario** sul giro 748 (contiene il 735; esito del 735 ancora da ricevere), più l'agenda con
   l'assistente (vedi la sezione del 17 pomeriggio): Ceruleo pieno (E di giorno, F di sera) e cangiante; app recenti senza il
   vecchio sfondo; icone «Sfondo delle bolle» (WhatsApp, Spotify, Telegram nei loro colori); Agenda (giorni, «@», «Parti
   alle…»); Drive (cassetto, spazio, Oggi sotto le cartelle, «Cambiato da ieri» in una cartella condivisa); «Condividi
   con…» su una cartella di Murena; invitati in un appuntamento di Murena; elenchi condivisi e «Affida a…» con un secondo
   account Murena; una riunione con invitati e «Assegna a tutti».
2. **kDrive e posta di Infomaniak**: verificato (sezione del 17 novembre, tarda mattina). Serve una **decisione del
   proprietario**: piano kDrive con WebDAV, oppure richiesta a Infomaniak dello scope «drive» per l'app OAuth; la posta si
   prova in Email (Comunicazione) con una password per le app.
3. **Collaborazione, la nostra parte, in ordine**: (agenda con l'assistente fatta nel giro 748: da provare, poi le
   proposte anche nell'Agenda) disponibilità in un link (verificare gli Appuntamenti di Nextcloud Calendar su Murena); nota della riunione scritta a più
   mani (Note che ricevono le note condivise); «Affida a…» con il trasporto di Comunicazione al posto dell'email a mano.
4. **Codice della Rubrica** con l'area Comunicazione: campi in `core/contacts` (titolo, soprannome, numeri ed email con
   etichetta, PEC come email con etichetta «PEC», indirizzi strutturati, azienda/reparto/ruolo, CF e P.IVA come campi
   personalizzati, date, siti, relazioni, nota), editor e scheda nell'APK Telefono; «Dove lo salvo?» con gli account.
5. **Impostazioni Eurise** (ImpEurise, approvata): proposta scritta il 22 novembre in `docs/IMPOSTAZIONI.md`, aree avvisate;
   aspettare le risposte (in fondo a quel file) e le tre scelte del proprietario, poi il codice nell'ordine del punto 6 della
   proposta (anche «Note › Dove salvo le registrazioni»).
6. Poi: simboli nuovi nei temi «Eurise» ed «Eurise a
   colori»; pulizia di Chip, Card, Pill e Field; foto e scansioni nelle Note; schermate del computer con l'area Computer.
- **Pagine della Scrivania a piacere**: in codice nel giro 760, da provare (creare pagine, «Aggiungi alla Scrivania…»,
  ordine, Apri da qui, solo in una modalità, elimina) e il trascinamento tra pagine (ScrPagTrascina, giro 772).
- **Passi del proprietario**: nome della Scrivania (Benvenuto, Casimiro, Larino) e verifica TMview dei nomi dell'area.

## Come si lavora
- Ramo `brand`, con altre chat in parallelo: prima di ogni push `git fetch origin brand` e `git rebase origin/brand`. Per un
  giro tutto proprio spingere la stessa testa anche su `prova-organizzazione` (la `concurrency` di «Compila APK» è per
  ramo: due chat su `brand` si annullano i giri), poi pubblicarlo con
  `gh workflow run apk-prova.yml --ref brand -f run_id=<id del giro di Compila>`.
- Link da dare a ogni consegna (diretto, non la pagina della release):
  https://github.com/eurise-suite/eurise/releases/download/apk-prova/app-debug.apk («Eurise, giro N»); se cambia un contratto
  in `core/suite` usato da altri APK, dire quali vanno reinstallati.
- Si compila solo su GitHub Actions (qui Maven non si raggiunge); i test unitari (`core/data`, `feature/*`, `core/files`)
  girano nella compilazione. Negli `strings.xml` controllare gli apostrofi dopo ogni scrittura.
- Parti comuni (`core/designsystem`, `core/ponte`, `CLAUDE.md`, `canvas.json` della tela) solo se serve, scrivendolo qui.
- Tela: https://claude.ai/artifact/AauRJ8e5WdH7nXTqAEXkoo (pagine Agenda, Rubrica, Collaborazione, Scrivania, Calendario,
  Note, Attività, Cloud, Drive e Scanner, Orologio, Bolle, Icone, «Suonerie e sfondo»).
- Storia completa: le sezioni datate di `docs/STATO.md` dall'8 al 16 novembre (in cima anche la descrizione di Scrivania,
  Calendario, Note, Cloud e Attività come erano l'8 novembre).

## Sicurezza (18 novembre 2026, notte, progetto Eurise Sicurezza)
- I fornitori dell'APK principale (segreti, aspetto, luoghi, privacy, destinazioni, Oggi, I tuoi giorni, meteo sul percorso)
  accettano solo il permesso della propria variante; backup della suite a 600 000 iterazioni per i nuovi; regole di
  estrazione complete. Dettagli in `docs/SICUREZZA.md`.

## Sicurezza, 21 novembre 2026 (progetto Eurise Sicurezza)
App Eurise: i segreti affidati dalle altre app (chiave di recupero della Chat) ora sono sigillati nel Keystore (`SuiteSecrets` in `core/cloud`), con una voce a parte nel backup (`lock/secrets.json`); migrazione da sola dal vecchio `eurise_secrets`. Dettagli in `docs/SICUREZZA.md`, «Crittografia».

## Sicurezza, 21 novembre 2026: verifica delle librerie bloccante su brand
Da ora Compila e CodeQL su `brand` fermano il giro se una libreria non ha la sua impronta. Chi aggiunge o aggiorna una libreria non deve fare nulla: quel giro resta solo segnalazione, il flusso «Impronte delle librerie» scrive le impronte e rilancia Compila. Se un giro si ferma per un'impronta, non togliere la verifica: dirlo al progetto Sicurezza (docs/SICUREZZA.md, «Dove blocca»).

## Sicurezza, 21 novembre 2026: note bloccate legate all'impronta
Note: la chiave delle note bloccate si apre solo dopo l'impronta o il PIN; bloccare chiede il dito; senza backup il foglio «Blocca» avvisa (tavola NoteBloccaSenzaBackup); se si toglie il blocco schermo, «Riapri le note bloccate» con la frase del backup (tavola NoteRiapri). Backup: la chiave viaggia chiusa verso la coppia del backup (`NoteSeal`, voce `lock/notes.sealed`). Dettagli in `docs/SICUREZZA.md`, «Crittografia».

## Sicurezza, 22 novembre 2026, mezzogiorno (progetto Eurise Sicurezza)
R8 anche negli APK di prova (giro 1048): regole comuni prudenti in `proguard-suite.pro` (codice `eu.eurise` tenuto, nomi leggibili), più il `proguard-rules.pro` dell'app. Una libreria nuova che si carica per nome (riflessione, JNI) va tenuta lì; se un'app si guasta: `-Peurise.r8.senza=:modulo`. Dettagli in `docs/SICUREZZA.md`.
Centro privacy: tre servizi nuovi in `PrivacyService` (ReadModels, VoiceModels, BrainModels), spenti di base; ReadModels e VoiceModels in `PrivacyContract.SHARED`.

## 26 novembre 2026: Eurise Postazione, primo APK di prova (dalla chat di Sicurezza)
- Nuova schermata iniziale in un APK a parte (`postazione/`, `eu.eurise.postazione`), accanto alla Scrivania che resta
  dov'è. Tela «Eurise · nuova interfaccia» (approvazione del proprietario in chat, 26 novembre).
- C'è: tre schede a schedario (Lavoro, Personale, Viaggio) che cambiano con l'orario (feriali 8–18 lavoro) e a mano fino
  al cambio successivo; saluto → Agenda, data → Calendario, ora → sveglie, riga meteo → app Eurise; «Prossimo» che scorre
  di lato con «Naviga»; cose da fare di oggi; barra a cinque gruppi con icona propria (tocco = preferita, pressione lunga =
  ventaglio con stellina, togli, «Aggiungi un'app»), Comunica e lente fisse dal lato della mano; lente con la stellina
  (tocco = cerca, pressione lunga = Alfred o l'assistente del telefono); tutte le app A–Z con indice e campo in basso;
  nome e mano nelle impostazioni (ingranaggio nel cassetto).
- Manca (prossimi giri): bolle di Personale (musica, notizie, oroscopo) e di Viaggio (preferiti, «dove hai lasciato
  l'auto»), «Chiudi la giornata», spazi liberi, «Ritardo», mezzo tiro con le 15 app, ricerca su contatti e file, sito come
  app, tablet, meteo vero nella testata (serve il fornitore del meteo), accento a scelta.
- Dati dalla suite: `PostazioneContract` / `PostazioneProvider` nell'app Eurise (dettagli in `docs/SICUREZZA.md`).

## 26 novembre 2026, notte: Postazione, secondo giro (dalla chat di Sicurezza)
- Aggiunti: mezzo tiro (Adesso, Più usate, Recenti, poi A–Z); «Da rispondere» e musica (accesso alle notifiche, spento
  di base); preferiti da comporre nella scheda Viaggio (contatti, spento di base); «Chiudi la giornata» dalle 17:15 nei
  feriali (le cose aperte passano a domani, poi scheda Personale); spazio libero tra gli impegni; «Ritardo» (testo
  pronto da mandare con l'app che scegli); meteo vero nella testata; un sito in un gruppo come app.
- Ancora fuori: notizie e oroscopo in Personale, silenzio di posta e chat di lavoro la sera, risposta automatica «Ti
  rispondo domattina», «Mettile lì» (le cose nello spazio libero), «dove hai lasciato l'auto», foto nella cartella del
  cliente, tablet, accento a scelta, icone degli animali (tela, bestiario al giro 8, non ancora approvate).

## 26 novembre 2026, tarda notte: Postazione, terzo giro (dalla chat di Sicurezza)
- Aggiunti: «Mettile lì», notizie in Personale (dall'app Eurise), lavoro in pausa la sera con «Riprendi», «Domattina»
  al tocco, «Dove hai lasciato l'auto» a mano, «Avvisa» in Viaggio, accento a scelta (Ceruleo, Petrolio, Ottone),
  schermi larghi (binario dal lato della mano, foglio a due colonne).
- Fuori: oroscopo, risposta automatica (scelta di sicurezza), auto segnata da sola con il Bluetooth, foto nella cartella
  del cliente (è della Fotocamera), icone degli animali nel codice (bestiario al giro 10, da approvare tutte).
- Le schermate nuove non sono state viste girare: solo compilate e provate nelle porte. Prima prova vera: il proprietario.

## 26 novembre 2026, notte fonda: icone del bestiario e icone a bolle (dalla chat di Sicurezza, giro 1138)
- **Bestiario approvato** dal proprietario (tela «Eurise · nuova interfaccia», pagina «Icone con gli animali», giro 10):
  icone di avvio nuove in tutti gli APK e disegni nuovi nei temi della Scrivania. Colori: Note prugna (il vecchio di
  Password), Password verde acqua, Messaggi ottanio, Calendario aurora boreale, Backup blu. Parti nuove dei disegni:
  «q», «v», «k», «H», «o» (`scripts/icone.py`, `SuiteBubbles.kt`). Mappe e motore di Office al loro prossimo giro.
- **Icone a bolle confermate** (tavola «Le icone a bolle»): nella Postazione sono le icone di tutte le app, chiare di
  giorno e scure di notte; le app non nostre hanno il loro simbolo nel colore dominante della loro icona, i siti
  l'iniziale nel colore del gruppo (`IconaApp`, `IconaSito` in `postazione/.../ui/Barra.kt`, `Telefono.icona`).
  Nella Scrivania restano i temi a scelta «Bolle chiare» e «Bolle scure», invariati.
- **Parte comune toccata**: `SuiteDrawings.kt` (generato), `LogoMask.kt` e il suo test, la bolla e la tela dei disegni
  (`SuiteBubbles.kt`), la lettura dei simboli e del colore (`AppSymbols.kt`) sono passati da
  `feature/launcher/.../apps` a `core/designsystem/.../icon`. In `feature/launcher` restano `SuiteIcons.kt` (scelta per
  tema e per voce) e `AppIcon.kt`; `SuiteIcons.Series` è diventata `SuiteSeries`. Chi tocca le icone: i disegni si
  cambiano in `scripts/icone_disegni.json`, poi `python3 scripts/icone.py` e `python3 scripts/icone_kotlin.py`.
- Da fare: tavola del tablet da aggiornare alle icone a bolle; «Fotocamera» ora ha il disegno anche nella Scrivania.

## 27 novembre 2026: Postazione, correzioni dopo la prova sul telefono (dalla chat di Sicurezza, giro 1140)
- **Lente che cerca ovunque**: app (le prime otto), persone (con i contatti accesi: chiama e scrivi), impegni, cose da
  fare, note, documenti, poi «Cerca sul web» e «Chiedi a…» (Alfred di base; tenere premuto o la freccia: Lumo, Le Chat,
  Claude, Perplexity, ChatGPT, con le tacchette e la stellina per la preferita). Il campo resta in basso.
- **Dock fissa di sei categorie** (Lavoro, Foto, Mappe, Web e AI, Musica, Comunica accanto alla lente), uguale in tutte
  le schede. Dal ventaglio: app con stellina e togli, «Aggiungi un'app», **«Modifica la categoria»** (una delle 16
  pronte, oppure nome e icona a piacere tra 36, e il posto con le frecce).
- **Le app di ogni scheda**: «Le tue app per il lavoro / per te / in viaggio», 8 al massimo: prima quelle fissate (di
  partenza o aggiunte con +), poi le più aperte mentre quella scheda era davanti; tenere premuto per fissarla o toglierla.
- **Impegni**: le schede che scorrono hanno tutte la stessa misura (282 × 170); tocco = l'impegno nel Calendario
  dell'app Eurise; ⋯ = Apri, Naviga, Elimina (solo se non si ripete, con conferma).
- **Cose da fare e farmaci**: il quadratino = fatta (o dose presa), tocco = apri nelle Attività (o nei Farmaci), ⋯ = a
  domani, elimina (la dose si salta). Compaiono anche in Personale e Viaggio quando ce ne sono.
- **Meteo**: apre la sezione Meteo dell'app Eurise.
- **Oroscopo** in Personale (dall'app Eurise, servizio del centro privacy; il segno si cambia toccandolo, lo stesso della
  Scrivania). Le notizie spente portano al centro privacy.
- **Interruttori** Notifiche, Contatti, Posizione nelle impostazioni della Postazione e nel centro privacy dell'app Eurise.
- Parti dell'app Eurise toccate: `PostazioneProvider` (task, event, search, horoscope), `OpenFoundActivity`, sezioni
  `event:` e `task:` in `EuriseHub`, `RecentFilesRepository.byId`, riga «Postazione» in `PrivacyRoute`.
- Da fare: schermate dall'emulatore; tavole sulla tela con le icone a bolle; tablet con le app delle schede.

## 27 novembre 2026, sera: Postazione, giro 8 delle tavole (dalla chat di Sicurezza, giro 1151)
- Cielo che cambia con l'ora (alba e tramonto calcolati sul telefono) e con il tempo (sereno, nuvoloso, coperto, pioggia,
  neve, temporale); foglio satinato quasi trasparente; saluto anche «Buonanotte».
- Linguette personali (nome, aggiungi, togli, quando si aprono da sole) con le loro bolle (aggiungi, togli, Piccola,
  Media, Larga, Grande, sposta); niente più app nelle schede; impegni tutti della stessa misura su due righe.
- «Ti hanno cercato» con lo scorrimento come nella Scrivania; «Da fare» crea la cosa nell'app Eurise (`addTask`).
- Dock di 8 categorie senza aloni; cassetto per categorie a destra (fino a 10, app spostate o copiate a gruppi); pagine
  a sinistra con app e AI proprie; swipe dal basso = AI; gesti a due e tre dita a scelta (Impostazioni → Gesti).
- Codice: `data/Pagine.kt`, `data/Sole.kt`, `ui/Cielo.kt`, `ui/BolleScheda.kt`, `ui/Gestione.kt`, `ui/PagineUi.kt`.
- Da fare dopo la prova sul telefono: correzioni; spostare le bolle trascinandole; pagine anche con le bolle.

## 27 novembre 2026, notte: Postazione, correzioni dopo la prova del giro 1151
- Ricerca con fondo pieno e risultati dal basso; bolle vuote in una riga di icone; «Fine giornata» in una riga.
- «Ti hanno cercato» dal Telefono della suite (`callBack`), «Da rispondere» anche dalle email di Eurise Email.
- Righe senza scorrimento: il tocco apre il foglio con risposta (notifica, SMS, email) e Richiama/Apri, Vista, Più tardi,
  Da fare. Meteo della Postazione anche con l'app Eurise in secondo piano.

## 27 novembre 2026, notte (2): comunicazioni pulite
- Postazione: righe piccole e monocromatiche, per app come la tendina, si aprono lì con le azioni; bolla con risposta,
  reazioni, cita, copia, foto e vocali. Togliere una chiamata la toglie dal Telefono; togliere un'email la segna letta.
- Telefono: × e «Togli tutte» in «Da richiamare». Chat: aprire una persona segna tutto come letto; «Segna tutte come lette».

## 28 novembre 2026, notte: Postazione, correzioni dopo la prova del giro 1165 (giro 1169)
- «Da rispondere» e «Ti hanno cercato»: ogni riga ha il simbolo monocromatico dell'app (quello della notifica), senza il
  nome scritto; il tocco apre la bolla; nella bolla i comandi sono icone tonde (Togli/Letto, Archivia, Più tardi, Da fare,
  SMS, Richiama o Leggi dal lato della mano).
- Le file che scorrono di lato (impegni, linguette, dock del cassetto) non trascinano più le pagine.

## 28 novembre 2026, mattina: Postazione, giro 1175
- Bolla di risposta: cestino «Elimina» (due tocchi): email di Eurise Email nel Cestino, SMS di Eurise Messaggi (solo
  quello), altre app con la loro azione «Elimina» se c'è.
- Bolle: «+» accanto alle linguette (aggiungi una bolla, modifica, nuova linguetta) e «+ Aggiungi una bolla» in fondo a
  ogni scheda.
- Dock senza scritte (Home, cassetto, schermi larghi); app delle categorie dal basso; indice A–Z dal lato della mano in
  «Tutte».
- Ventaglio rifatto: pannello pieno sopra la dock, app dal basso con la preferita in fondo, pressione lunga per
  «Rendi preferita»/«Togli», + e matita in cima.
- «Prossimi impegni»: se oggi e domani non c'è niente, il primo giorno con impegni (fino a 30 giorni), con il giorno
  davanti all'orario e «TRA N GIORNI».

## 28 novembre 2026, pomeriggio: Traduttore dentro Leggi (giro 1182)
- **Traduttore**, icona sua (pappagallo «Traduttore» del bestiario; Leggi ha ora la sua, «Leggi»), nello stesso APK di
  Leggi (`read/…/traduttore`). Testo (si traduce mentre si scrive; Ascolta, Copia, Condividi; arriva da «Traduci» sul
  testo selezionato e da Condividi), Voce (due microfoni con la dettatura di Eurise Voce, la traduzione si legge e si
  sente; la graffetta traduce un vocale o una registrazione con la trascrizione di Voce), Foto (mirino dal vivo con i
  foglietti tradotti sopra il testo, foto scelta o condivisa). Lingue e schede in basso.
- Ogni lingua della traduzione porta con sé il modello per leggerla (Tesseract, con impronta). `LettoreVivo` e
  `Paragrafi` (con test) leggono, raggruppano in paragrafi e traducono; servono anche alla Fotocamera.
- Postazione: Euria e Ricerca AI di Google tra le AI dello scorrimento verso l'alto.
- Da fare: tavole del Traduttore sulla tela (questa volta il proprietario ha chiesto il codice subito); Chat potrebbe
  usare la stessa decodifica e trascrizione dei vocali (oggi ha la sua copia in `VoiceAudio.kt`).

## 29 novembre 2026: Traduttore dopo la prova sul telefono (dalla chat di Sicurezza, giro 1190)
- Foglietti che non si sovrappongono (blocchi uniti, frase intera tradotta), testo sempre dentro il foglietto.
- Più foto insieme (dalla Galleria o da Condividi), sfogliate con «‹ 2 di 5 ›»; in orizzontale la Foto è a tutto schermo
  con lingue e schede di lato, dal lato della mano.
- **Bilancio** (richiesta del proprietario): tavole sulla tela, pagina «Bilancio»; proposta in `docs/proposte/BILANCIO.md`.
- 29 novembre, sera (giro 1203), correzioni del proprietario sulla Postazione:
  - **Comunica / Da rispondere / Messaggi**: ogni riga è come la notifica di Android (foto di chi scrive o del gruppo con il
    simbolo dell'app, chi · ora o «5 min», «chi: testo»); la freccia (o il tocco) la apre sul posto con tutti i messaggi,
    il campo per rispondere e i comandi di prima (Apri, Letto/Togli, Elimina, Archivia, Più tardi, Da fare, Richiama).
    Il foglio con la tastiera si accorcia, così il campo resta in vista.
  - **In ascolto**: copertina, titolo che scorre, tempo trascorso e totale sulla barra (tocco o trascinamento), indietro,
    −10 s, suona/pausa, +10 s, avanti; testo della canzone riga per riga come in Mappe (servizio «Testi delle canzoni»
    dell'app Eurise); «Dopo» con la fila dei prossimi quando l'app la dà (NewPipe e molti lettori; **Spotify e YouTube non
    la danno alle altre app, e i video correlati non escono dalla loro app**).
- 29 novembre, notte (giro 1208): **Rubrica completa** (tavole RubNuovo e RubScheda) nell'APK Telefono: foto, titolo a
  pillole, nome, secondo nome, cognome, soprannome, numeri ed email con l'etichetta e la PEC a parte (riconosciuta
  dall'indirizzo), indirizzi in campi, azienda/reparto/ruolo, codice fiscale e P.IVA controllati mentre si scrivono, date
  con «tra 5 giorni», sito e profili, persone legate (quelle in rubrica si aprono), etichette, nota, suoneria, «Dove lo
  salvo?» con le tacchette e la stellina; vCard 4 completa all'importazione. Restano: il CAP che riempie città e
  provincia (serve l'elenco dei CAP sul telefono) e il biglietto da visita fotografato.
- 29 novembre, notte (giro 1216): Postazione, **bolla Calendario** con il mese (oggi nell'accento, puntini sui giorni con impegni) e gli appuntamenti accanto quando è larga, sotto quando è stretta; come la vecchia bolla della Scrivania.
- 29 novembre, notte (giro 1221), richieste del proprietario sulla Postazione:
  - **Testata come la pagina dell'Agenda**: saluto, «2026 · settimana 48 · 333° giorno», a sinistra giorno, numero grande
    (cifre tonde, amaranto nei festivi, salvia nei prefestivi) e mese, a destra l'ora, il meteo con minima e massima e
    la massima del giorno (la stessa dell'Agenda). Sotto le schede.
  - **Bolle come le sezioni dell'Agenda**: titolo con il cerchietto colorato e il conteggio a destra. **Appuntamenti**
    (prima «Prossimi impegni») in elenco con inizio e fine, barretta, titolo e luogo; sotto il primo Naviga e Ritardo;
    pressione lunga o ⋯ per Apri, Naviga, Elimina. **Cose da fare** con le aperte e poi quelle chiuse oggi barrate (il
    quadratino le riapre), «2 di 5» a destra.
  - **Bolle unite**: in modifica «Unisci» unisce una bolla alla seguente (una bolla sola con le parti divise da un filo,
    come la pagina dell'Agenda), «Dividi» la separa; le parti vuote non si mostrano. Restano aggiungi, togli, sposta,
    misura.
  - **Un solo livello di colore**: niente più riquadri grigi dentro le bolle (righe di Da rispondere, lettore, oroscopo,
    righe da accendere).
  - **Lettore**: sempre indietro, −10 s, suona, +10 s, avanti, ognuno al suo posto (prima sparivano i tasti che l'app non
    dichiarava e il resto si spostava); la barra si tocca sempre; sotto, sempre una riga del testo (in cerca, non
    trovato, o il servizio spento).
  - **Da rispondere**: le chat «viste» una volta non sparivano più per sempre (dettagli in `docs/SICUREZZA.md`).

- 29 novembre, notte fonda (giro 1228), correzioni del proprietario sulla Postazione:
  - **Testata senza ora**: resta il meteo con minima e massima e la massima del giorno; il numero del giorno torna al
    carattere del telefono (non più le cifre tonde dell'Agenda, che restano nell'Agenda).
  - **Bolla «Sveglia e timer»** (era «Orologio»): tre righe separate da una linea. Sveglia (la prossima del telefono,
    «+» per una nuova), Cronometro (gira nella Postazione, Avvia, Pausa, Giro, Azzera; resta anche chiudendo la
    Postazione), Timer (5, 10, 25 minuti e «…» per un tempo a scelta, suonano nell'app dell'orologio; mentre va, il tempo
    che resta). Una volta sola entra larga in cima a ogni linguetta; poi si sposta o si toglie come le altre.
  - **Da rispondere**: la foto di una persona accanto al messaggio di un'altra (la riga ereditava l'immagine della
    notifica che c'era prima al suo posto). Corretto anche il simbolo dell'app. In più ora comprende anche le **chiamate
    perse**, dalla più recente; se nella stessa linguetta c'è già «Ti hanno cercato», le chiamate restano solo lì.
  - **Simbolo del meteo** nella testata dello stesso colore del testo (prima ocra).
  - **Bolla Calendario**: accanto al mese gli appuntamenti come nella bolla Appuntamenti (inizio e fine, barretta,
    titolo, giorno e luogo, una linea tra l'uno e l'altro); la bolla è alta quanto il mese e gli appuntamenti in più
    scorrono (fino a 20, nei prossimi 14 giorni).
- 29 novembre, notte fonda (giro 1233), richieste del proprietario:
  - **Meteo per intero nella testata della Postazione**: simbolo e gradi grandi, cielo, percepita; minima e massima con
    la probabilità di pioggia (e da che ora); vento con direzione e raffiche (se più forti di 10 km/h); pollini con le
    specie principali (o «pollini spenti nel centro privacy»). Tutto dalla copia già sul telefono, niente rete.
  - **Calendario, modifica dell'appuntamento**: Salva ed Elimina in una barra ferma in fondo, stessa larghezza, Salva dal
    lato della mano (prima Salva in alto e Elimina in fondo al modulo a sinistra, raggiungibile solo scorrendo tutto).
  - **Bolla Salute rifatta** (erano diventate quattro righe di testo): larga, l'anello dei passi verso l'obiettivo (8.000,
    oltre si ricomincia più chiaro) con le kcal; accanto l'ultima notte (durata, dalle… alle…, fasi in una barra:
    profondo, leggero, REM, sveglio; senza fasi, quanto manca alle 8 ore) e il battito (ultimo con l'ora, minimo e
    massimo di oggi); sotto i passi dei sette giorni con la linea dell'obiettivo e la media. Stretta: anello e in breve
    sonno e battito. Obiettivi fissi per ora (8.000 passi, 8 ore): da rendere regolabili.

- 30 novembre (giro in `docs/SICUREZZA.md`): nelle bolle «Da rispondere» e «Ti hanno cercato» il **doppio tocco** su una
  comunicazione apre la conversazione nella sua app (WhatsApp, Signal, Posta, Telefono…); tolto il tasto «Apri» tra i
  comandi della riga aperta. Il tocco singolo continua ad aprirla sul posto.
- 30 novembre: nella bolla **Ascolto (musica)** una fila di iconcine per aprire subito le app musicali installate:
  prima quelle del gruppo Musica della dock, poi le note (Spotify, LibreTube, NewPipe, YouTube Music, Deezer, Tidal,
  Qobuz, VLC, Auxio, SoundCloud, AntennaPod, Pocket Casts, RadioDroid…), poi ogni app che si dichiara lettore ad Android.
  La preferita sta sotto il pollice; la fila scorre se sono tante.
- 30 novembre, correzioni del proprietario sulla Postazione (giro 1247):
  - **Dock delle categorie** (pagina a destra della Home): nove posti di base, tutti visibili senza scorrere; il primo a
    sinistra è «A–Z» (tutte le app), poi le otto categorie. I posti si dividono la larghezza (anche con dieci categorie).
    Il «+» per una categoria nuova sale nella testata, accanto alla matita. Per i mancini la fila si specchia.
  - **Pagina a sinistra**: griglia di app scelte dall'utente. Se non c'erano pagine ne nasce una, «App», riempita una
    volta con le più usate (quante stanno in uno schermo). Icona «griglia» in alto: colonne 3–7, righe per schermo 3–9,
    icone 36–72 dp, nomi sì o no, «Aggiungi le più usate», «Misure di partenza»; la griglia cambia mentre si sceglie.
    Pressione lunga su un'app: sposta prima/dopo, nuova cartella, metti in una cartella, togli. Cartelle: riquadro con le
    prime quattro app; il tocco la apre (app, +, rinomina; pressione lunga per spostarle, farle uscire o toglierle), la
    pressione lunga la rinomina o la scioglie. Il + della pagina e delle cartelle apre il cassetto sulle più usate.
  - ~~Prossimo: spostare app e cartelle trascinandole, trascinare un'app su un'altra per fare la cartella~~ (giro 1334).
- 30 novembre, notte, correzioni del proprietario sulla Postazione (giro 1251):
  - **Webapp**: con la Postazione come schermata Home le webapp installate dai browser non arrivavano da nessuna parte
    (la Postazione non riceveva le richieste e non leggeva le scorciatoie fissate). Ora arrivano tra **tutte le app, dalla
    A alla Z** (`WebappActivity`, `Telefono.app()`), con la loro icona; si aprono nella loro finestra, si spostano o copiano
    in una categoria **o in una pagina** (selezione in A–Z, «Copia») e si tolgono con «Togli la webapp» (restano nel
    browser che le ha create). Chiavi `pin:pacchetto/id` (`data/Webapp.kt`, test in `WebappTest`).
  - **Dock**: il posto delle app dalla A alla Z ora è un'icona (griglia), non più la scritta «A–Z». L'icona delle misure
    della pagina a sinistra diventa quella dei cursori, per non confonderle.

## 2 dicembre 2026, sera: Postazione, bolla «Le mie app» (dalla chat di Sicurezza, giro 1281)
- Richiesta del proprietario: una bolla con le icone scelte tra le app installate, righe, colonne e misura delle icone
  personalizzabili. `TipoBolla.MieApp` (si aggiunge da «Aggiungi una bolla»); dentro, la stessa griglia delle pagine a
  sinistra (`TesseraApp`, `MisureGriglia` comune): «Griglia» nel titolo apre colonne (3–7), righe (1–6), icone (36–72 dp),
  nomi e «Aggiungi le più usate»; il + apre il cassetto partendo dalle più usate; pressione lunga su un'app: Prima, Dopo,
  Togli dalla bolla. Le app oltre le righe scelte si vedono con «Tutte (n)». Nelle bolle da mezza riga le icone si
  rimpiccioliscono per stare nelle colonne.
- Dati: id `bolla.<linguetta>` con le chiavi delle pagine (`Griglia.bolla`, `Disposizione.BOLLA`, test in `GrigliaTest`).
- Da vedere sul telefono: misure di partenza (quattro colonne, due righe, icone 48 dp) e se serve la bolla più di una per
  linguetta (oggi una, come gli altri tipi).

## 8 dicembre 2026: Postazione, altezza delle schede e icone sulla Home (dalla chat di Sicurezza, giri 1334 e 1339)
- Richiesta del proprietario, con una schermata: aree delle schede regolabili in altezza; l'angolo bianco squadrato sotto
  «Da rispondere»; nello spazio libero sopra lo sfondo icone a scelta con colonne, righe e misura, pallini delle
  notifiche, webapp, icone da spostare facilmente, cartelle.
- **Angolo squadrato**: il foglio delle bolle disegnava il fondo tondo ma tagliava il contenuto con un rettangolo; una
  bolla tagliata in basso usciva dagli angoli. Ora il foglio è ritagliato con la sua forma (`FoglioBolle`).
- **Maniglia** sotto il foglio (per linguetta, `PostazioneModel.altezzaFoglio`, chiave `foglio.alto.<linguetta>`):
  trascinata sceglie l'altezza, da un quarto a tutto lo spazio; toccata passa da tutto a due terzi e indietro. In
  modifica delle bolle il foglio torna intero. Sta 38 dp sopra la dock, fuori dal tocco della riga «^ Alfred».
- **Icone della Home** nello spazio che resta, sopra lo sfondo (`Griglia.HOME`, salvata come una pagina con id `home`):
  di partenza 5 colonne, 2 righe, icone 48 dp; «Griglia…» (pressione lunga su un'icona o sul +) per colonne 3–7, righe
  1–6 (si dividono lo spazio), icone 36–72 dp, nomi. Il + apre il cassetto («Aggiungi a Home»): app, siti, webapp; da A–Z
  «Copia» porta anche sulla Home. Nomi del colore del testo sul cielo.
- **Trascinamento** (Home e pagine a sinistra, `GrigliaCaselle`): pressione lunga e via, l'icona segue il dito; lasciata
  al posto di un'altra la sposta lì, lasciata **sopra** un'app fa una cartella con le due (cornice nell'accento mentre ci
  si passa sopra), sopra una cartella ci entra (`Griglia.metti`, `Griglia.unisci`, test in `GrigliaTest`). Pressione
  lunga senza muoversi: le scelte di prima (Prima, Dopo, Nuova cartella, In cartella, Togli, Griglia).
- **Pallini delle notifiche** su icone e cartelle (somma), anche nelle pagine, nella bolla «Le mie app» e nel cassetto:
  il numero delle notifiche dell'app, solo con l'accesso alle notifiche acceso, solo il conteggio e solo in memoria
  (`AscoltoService.contate`). Niente pallino su siti, webapp (le loro notifiche sono del browser) e sezioni dell'app
  Eurise (un pacchetto con più icone).
- Da vedere sul telefono: la maniglia (tocco e trascinamento), le icone con i pallini, una cartella fatta trascinando.
  Se per «schede» intendevi le singole bolle, l'altezza di ognuna oggi si sceglie con la misura (Piccola, Media, Larga,
  Grande) in modifica: si può aggiungere una maniglia anche lì.


## 8 dicembre 2026, sera: Postazione dopo la prova sul telefono del giro 1339 (dalla chat di Sicurezza, giro 1355)
- Esito della prova del proprietario: la maniglia si trascina; il **pallino** delle notifiche deve avere il colore
  d'accento e il numero era **tagliato**; le **impostazioni** (icone, accento) non si trovavano.
- **Pallino** (`Pallino` in `PagineUi.kt`): colore d'accento (`col.accento`, testo chiaro o scuro secondo la luminanza),
  bordo bianco come prima. Il numero si tagliava perché era in `sp` dentro un pallino in `dp`: con il carattere grande di
  Android il testo superava l'altezza. Ora la misura del testo è fissata sul pallino (non cresce con il carattere), senza
  il margine del carattere, centrata.
- **Impostazioni**: c'erano solo dietro lente → ingranaggio del cassetto. Ora anche con la **pressione lunga su uno
  spazio vuoto della Home** (come la Scrivania di prima e le schermate Home di Android; `pressioneLungaSulVuoto` in
  `Gestione.kt`, guarda gli eventi per ultimo e non parte se un'icona, una bolla o un testo hanno preso il dito, o se il
  dito si muove) e con la voce «Impostazioni…» nel menu di un'icona della Home. Nelle impostazioni, sotto «Schermata», la
  voce nuova **«Icone della Home»** (colonne, righe, misura, nomi). L'aiuto della griglia della Home lo dice.
- Prova delle porte (Android 14 e 16, prima = giro 1339): la curiosa nella griglia della Home manda 12 notifiche,
  carattere di Android a 1,3. Prima: pallino rosso con il «12» tagliato; dopo: pallino nell'accento con il «12» intero
  (ritaglio stampato nel registro della prova). Pressione lunga sullo spazio vuoto: prima nulla, dopo le impostazioni con
  «Icone della Home».
- (Risposta il 9 dicembre: sì, tema delle icone nella Postazione, vedi in fondo.) Domanda aperta al proprietario: «icone» comprende anche lo **stile** (icone a bolle o originali delle app)? Nella
  Postazione oggi non si sceglie (nella Scrivania sì, `AppearanceSheet`).
- **Nomi sotto le icone della Home** (richiesta del proprietario, stessa sera): di base spenti (`Disposizione.HOME`,
  `nomi = false`); si accendono da «Griglia…» o da Impostazioni › Icone della Home. Una griglia già salvata tiene la sua
  scelta. Senza nome, TalkBack legge il nome dell'app sull'icona.
- **Bolla Calendario, giorni da toccare** (richiesta del proprietario, stessa sera; `BollaCalendario`, `MiniMese` in
  `Nuove.kt`): tocco su un giorno → cerchiato, e gli appuntamenti di quel giorno al posto dei prossimi (titolo con il
  giorno e la × per tornare); di nuovo sullo stesso giorno si torna ai prossimi. Pressione lunga su un giorno o tocco sul
  nome del mese → Calendario (quello del telefono si apre sul giorno; quello dell'app Eurise non sa ancora aprirsi su
  una data). Gli appuntamenti del giorno: `PostazioneModel.appuntamentiDel` → app Eurise, `bubble` con
  `calendar:<giorno>` (`PostazioneProvider`: ciò che tocca il giorno, anche cominciato fino a un mese prima). TalkBack
  legge giorno, «con impegni» e quale è scelto.
- **Togliere un'icona trascinandola** (richiesta del proprietario, stessa sera): mentre si trascina, in cima alla griglia
  (Home e pagine) compare «Togli dalla Home»/«Togli dalla pagina», rosso con il dito sopra; lì l'app sparisce dalla
  griglia (resta installata) e una cartella sparisce intera (`Griglia.togliCasella`). Resta la voce nel menu.
- **Webapp** (richiesta del proprietario, stessa sera): accettata da un browser va anche sulla Home
  (`Webapp.daMettereInHome`, presa da `aggiorna`; schede accorciate se coprivano le icone). «Aggiungi un sito» ha
  «Come webapp» (con il Browser Eurise: `Telefono.apriWebapp` → `WebAppActivity`, chiave `sito.webapp.<sito>`) e
  l'aiuto per Vivaldi e Brave (arresto forzato del browser se la webapp non arriva).
- **Webapp accettate subito** (dopo la seconda segnalazione: con la Scrivania funzionavano): la conferma per le app fuori
  dalla suite si chiudeva da sola dietro il browser (`noHistory`); ora `WebappActivity` accetta come la Scrivania, con
  l'avviso «… (da Vivaldi)».

## 9 dicembre 2026: Postazione, tema delle icone (dalla chat di Sicurezza, giro 1357)
- Risposta alla domanda aperta del giro 1355: sì, nella Postazione si sceglie lo stile delle icone. Impostazioni › «Tema
  delle icone» (sotto l'accento): Bolle (di base, chiare di giorno e scure di notte), Bolle chiare, Bolle scure, Originali
  delle app, pacchetti di icone installati; tre icone di prova accanto a ogni scelta (`TemaDelleIcone` in `Cassetto.kt`).
- Codice: `data/TemaIcone.kt` (valori, `LocalTemaIcone` dato da `PostazioneActivity`), `Telefono.icona(chiave, px, tema)`
  con `Icona.Libera` per i temi senza bolla, `IconaApp`/`IconaSito` in `Barra.kt`, `PostazioneModel.temaIcone`
  (preferenza `tema.icone`; pacchetto tolto → bolle). Test `TemaIconeTest`.
- Parte comune toccata: `core/designsystem/.../icon/IconPacks.kt` (lettura dei pacchetti, prima in
  `feature/launcher/.../apps/IconThemes.kt`, che ora la usa). La Scrivania non cambia comportamento.

### Design unico, in prova su `prova-design` (12 dicembre 2026, giro 1377, fatto dal progetto Sicurezza)
- Agenda e Postazione: testata nuova (`DayHead` in `core/designsystem`), meteo in una capsula; dalla testata della
  Postazione escono vento, percepita e pollini (restano nella bolla «Meteo»). Dock della Postazione più bassa (52 dp),
  icone in un solo inchiostro, lente nel colore d'accento. Attività, Note, Orologio e Agenda con fondo sfumato e trama
  (`GroundPattern`); Calendario con il pop-up del mese. Capsule dei filtri chiare, scritta della barra solo sulla sezione
  attiva. Non unito a `brand`: si decide dopo la prova del proprietario. Dettagli in `docs/SICUREZZA.md`.

### Design unico, secondo giro (13 dicembre 2026, `prova-design`, fatto dal progetto Sicurezza)
- Attività, Note, Orologio, File, Cloud e Backup con la testata comune (`ScreenTitle`: titolo, riga di stato, tasti tondi),
  filtri in una capsula (`FilterGroup`), Indietro come tasto tondo; Note e sveglie in un solo foglio; in File le azioni
  sono capsule chiare (Scansiona) e di vetro (Carica, Cartella), «Scanner» non è più blu pieno. Dialoghi e fogli dal
  basso di vetro in tutta la suite. Dettagli in `docs/SICUREZZA.md`.

### Design unico, terzo giro (13 dicembre 2026, giro 1384, `prova-design`)
- Calendario: eventi come schede di vetro con la barretta del colore a sinistra; assistente con Indietro tondo. Dettagli in `docs/SICUREZZA.md`.

### Design unico, completamento (13 dicembre 2026, giro 1388, `prova-design`)
- Editor delle note, dettaglio dell'attività, editor degli impegni con tasti tondi; Attività e Note con testata piena e misurata; titoli degli impegni sempre interi nel Calendario; domeniche e feste dell'Agenda in amaranto. Dettagli in `docs/SICUREZZA.md`.

- 13 dicembre 2026 (area Sicurezza, ramo `prova-design`): revisione di tutte le pagine nel design unico: interruttore e campo di testo della suite al posto di quelli di Material, fondo comune, schede e pannelli di vetro, etichette come frasi, titoli SemiBold. Dettagli in `docs/SICUREZZA.md` («revisione di tutte le pagine»).
- 19 dicembre (Sicurezza): File, «+ Aggiungi un posto» (Murena, kDrive come cartella, Proton Drive file per file, server, altra app) e «Aperti da …» nel cassetto; centro privacy › Dati personali → `docs/SICUREZZA.md`.
- 19 dicembre, sera (Sicurezza): Postazione, verde e amaranto delle date che si regolano sul cielo (capsula ad alba e tramonto); accento della suite in tre colori → `docs/SICUREZZA.md`.
