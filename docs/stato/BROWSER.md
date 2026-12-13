# Stato del Browser Eurise (telefono e computer)

File di stato dell'area Browser, tenuto dalle chat dedicate al Browser (dal 16 novembre 2026). `docs/STATO.md` resta il
diario generale: lì le chat del Browser scrivono solo una riga per consegna che rimanda qui. Le regole sono quelle di
`CLAUDE.md`; l'architettura per i sistemi in `docs/PIATTAFORME.md`.

## Cosa comprende
- **Telefono**: APK separato `browser` (`browser/src/main/java/eu/eurise/browser`, GeckoView), file
  `browser-debug.apk` in `apk-prova`. Tavole: pagina «Browser» della tela (tutte approvate; le ultime: nuova scheda rifatta,
  menu dell'indirizzo, segnalibri dalla barra, estensioni, barra delle schede).
- **Computer**: Firefox com'è con l'estensione Eurise (`desktop/firefox`, `eurise-firefox.xpi`, non firmata: si prova da
  `about:debugging`; per installarla stabilmente serve la firma con l'account AMO del proprietario). Tavole: PcFirefox
  (pagina Browser) e **PcFirefoxScheda** (pagina «Eurise sul computer», approvata il 16 novembre, scritta il 16 novembre).
- **In comune**: il Ponte telefono–computer (`core/ponte`, `desktop/ponte`, ora anche dentro l'app `desktop/app`), la
  sincronizzazione del Browser (tavola BrwSincro), l'importazione dai browser (`core/sync` `BrowserImport`).

## Fatto (in breve, dettagli nei giorni di STATO.md)
- Telefono: motore GeckoView; nuova scheda, menu, impostazioni, importa password/segnalibri/cronologia (da file), strumenti
  (lettura con voce, trova, traduci, cattura), sessioni e gruppi, barra delle schede, download con `DownloadCard`, favicon
  e anteprime delle schede, «Apri con», `CrashGuard` (giro 592: il Browser non si chiude più all'apertura). Motore di ricerca
  di base Brave Search (`Links.kt`), gli altri nella scelta con la stellina.
- Firefox (15–16 novembre): aspetto Perla/Notte; pulsante Eurise (apri sul telefono, In Note, Da fare, appuntamento,
  documento al telefono, Detta dal telefono); pannello laterale con Oggi e «Dal telefono»; tasto destro; password dal
  telefono (spenta di base); **Protezione Eurise** (browser.privacy: tracciatori sempre, cookie dei tracciatori rifiutati,
  solo HTTPS, niente ping e prefetch) **accesa di base, con l'interruttore in vista nella finestrella del pulsante Eurise**
  per spegnerla con un tocco (decisione del proprietario, 16 novembre), anche nelle Impostazioni con lo stato voce per
  voce; Brave Search come motore (`chrome_settings_overrides`, Firefox chiede all'utente).
- Firefox, **nuova scheda Eurise** (16 novembre, estensione 0.2.0; `ui/newtab.*`, `ui/ai.js`): dalla tavola PcFirefoxScheda.
  Cerca (motore di Firefox, `browser.search`), Chiedi all'AI (elenco del telefono, nessuna di base, spiegazione prima di
  accenderla, servizi chiusi con conferma), Nella cronologia (`history`); Riprendi (ultimo handoff dal Ponte nelle 24 ore,
  **Leggi dopo** nuovo sul computer in `storage.local` con voce nel pulsante e nel tasto destro, ultimo download); siti
  fissati (fino a 8, lettera nella tinta); Per oggi (`todayNewTab`: TodayCache del Ponte, poi al telefono al massimo ogni
  2 minuti, l'ultimo resta nella sessione); Traduci (`about:translations`, **da verificare** che Firefox lo lasci aprire:
  altrimenti un avviso); Password (`pwdFor`, solo dalle pagine dell'estensione e solo se «Password dal telefono» è
  accesa; copia e svuota gli appunti dopo 30 s); Detta (nel campo di ricerca); In Note (il testo del campo); tracciatori
  fermati contati da `webRequest.onErrorOccurred` (NS_ERROR_TRACKING_URI e simili), per settimana. Permessi nuovi:
  history, downloads, downloads.open, search, webRequest, clipboardWrite (Firefox li chiede aggiornando). Il saluto non ha
  il nome (il Ponte non lo dà).
- Telefono, correzioni dalla prova del 16 novembre: **download multipli** (un riquadro per download, fino a quattro uno
  sopra l'altro; prima il riquadro unico mostrava solo l'ultimo e quello finito prima lo sostituiva); **niente doppioni**
  (con «Chiedi dove salvare» il file andava in Download e in più nella cartella scelta: ora, quando Eurise File risponde
  che l'ha salvato, la copia in Download si toglie; se si annulla resta in Download con l'avviso; i «Salva in…» vanno in
  fila uno alla volta); nella barra delle schede la **✕ della scheda aperta sta in fondo alla scheda**, non dopo il titolo.
- Telefono, **richieste delle pagine** (16 novembre, `PagePrompts.kt`): il motore passava al browser «scegli un file»,
  `<select>`, avvisi e conferme, testo, data e ora, colore, accesso HTTP, «lasciare la pagina?», «rimandare il modulo?»
  e senza risposta le chiudeva: **gli upload non funzionavano** (prova del proprietario: una foto). Ora il selettore di
  Android (uno o più file, tipi della pagina) e finestre Material per il resto; anche nelle web app.
- Telefono, **schede e indirizzo compatti come Vivaldi** (17 novembre, tavola BrwCompatta approvata, la proposta centrale;
  il proprietario ha scartato colori del sito e barre che si nascondono): `TopBar.kt` (fila di 46 dp: scudo, sito con il
  percorso in grigio sfumato, Ricarica/Ferma dentro il campo; menu Eurise a destra, a sinistra per i mancini; numero
  delle schede solo senza la fila delle schede) e `TabStrip.kt` (40 dp, schede squadrate uguali, la aperta bianca con la
  ✕ in fondo; con molte schede la aperta resta di 136 dp e le altre scendono fino all'icona). Da 112 a 86 dp prima della
  pagina. La mano arriva dall'app Eurise: **parte comune toccata**, `AppearanceContract.METHOD_HAND` in `core/suite` e
  la risposta in `app/.../AppearanceProvider.kt`.
- Telefono, **più svelto** (18 novembre, giro 789, richiesta del proprietario): l'APK di prova (`browser-debug.apk`) è
  ora compilato come quello ufficiale (R8 con `-dontobfuscate`, non «debuggable», profili di avvio di Compose), stesso id e
  chiave di prova: si aggiorna sopra; da 95,3 a 80,1 MB. I pacchetti `.debug` delle altre app li sceglie
  `BuildConfig.SUITE_DEBUG` (non più `BuildConfig.DEBUG`, che segue «debuggable»); lint vital spento per il Browser.
  Le schede che non si vedono vanno **a riposo** nel motore (`Tab.setVisible`: `setActive`, `setPriorityHint`; 800 ms dopo
  il cambio, per lasciar finire la miniatura); quella in vista ha priorità alta. Le schede riaperte all'avvio e quelle delle
  sessioni salvate **aprono la sessione Gecko solo quando vanno in vista** (`ensureOpen`). Chiusa la scheda in uso, la
  successiva passa da `show()`. Fuori dal thread principale: «Nella cronologia» della nuova scheda e le miniature.
  In `build.yml` il riassunto degli errori del Browser mostra anche quelli di R8.
- **Sicurezza della suite** (18 novembre, avviata da questa chat; da ora nel progetto «Eurise Sicurezza»): chiave di prova nuova con rotazione, piano completo in
  `docs/SICUREZZA.md`. Parti comuni toccate: CLAUDE.md (regola «Chiave di prova»), `.github/workflows/apk-prova.yml`,
  `office-app.yml`, `office-prova.yml`, `.github/scripts/firma-prova.sh`.
- **Correzione del giro 789** (18 novembre): con R8 il Browser si chiudeva un secondo dopo l'apertura (giro 808, segnalato
  dal proprietario). Riprodotto sull'emulatore: SIGSEGV di libxul nel thread «launcher», perché R8 toglieva classi di
  org.mozilla che il motore cerca dal codice nativo. Ora `-keep class org.mozilla.** { *; }` (più `-dontwarn
  kotlin.annotations.jvm.**`). Prova automatica: `prova-avvio-browser.yml` (ramo `prova-avvio` o a mano) compila il
  Browser come l'APK di prova con il motore x86_64 (`-Peurise.geckoAbi=x86_64`) e lo avvia sull'emulatore: primo avvio,
  due pagine, riapertura con le schede salvate. Da far girare prima di ogni consegna che tocca R8 o GeckoView.
- **GeckoView 160** (18 novembre, con gli strumenti nuovi della suite): motore dalla 141 alla 160, sempre l'ultima a ogni
  giro (`[160.0,300.0)`); compileSdk 37.2 per il Browser. Prova di avvio sull'emulatore verde (quattro passi).
- Importazione dal computer, nucleo (`core/sync/BrowserImport.kt`, test): profili di Chrome, Chromium, Brave, Edge,
  Vivaldi, Opera, Firefox (anche snap e Flatpak), segnalibri (JSON di Chromium, `jsonlz4` di Firefox), HTML di Netscape,
  password di Chromium v10/v11 dato il segreto del portachiavi.

- **Telefono e computer** (21–22 novembre, tavola BrwSincro): segnalibri e siti fissati, Leggi dopo (indirizzo e
  titolo; il testo resta sul telefono) e schede aperte tra il Browser e Firefox con Eurise, attraverso il Ponte (rete di
  casa, cifrato). Giro: Firefox manda `sync-ask` (stato suo) → Ponte del computer → app Eurise sul telefono
  (`feature/ponte/PonteBrowser`, `SuiteAccess.call`) → Browser `SyncProvider` (`call("sync")`, `enforceCaller`, provato
  sull'emulatore: la shell è respinta) → `BrowserSync` unisce a tre vie (`SyncMerge`, test; base per computer in
  `files/sync/base-*.json`) → risposta `sync` → Firefox applica (`desktop/firefox/sync.js`). In Firefox i segnalibri sono
  la cartella «Eurise» in Altri segnalibri (permesso `bookmarks` facoltativo, chiesto accendendo; le altre cartelle non si
  toccano), i fissati la nuova scheda, le schede del telefono il pannello «Dal telefono». Sul telefono: Impostazioni ›
  Telefono e computer (interruttori **spenti di base**, spiegazione prima di accendere; si discosta dalla tavola, che li
  mostrava accesi, per la regola «Spenti di base»), Schede › Sul computer. Password e passkey restano quelle del Ponte
  (riga che apre Eurise › Telefono e computer); la cronologia è «più avanti». Fuori casa (cloud) non ancora: il Ponte oggi
  passa solo sulla rete di casa. Estensione 0.3.0. Tetto 2000 voci (native messaging: 1 MB).
  Parti comuni toccate: `core/ponte` (Kind.SyncAsk, Kind.Sync, Outbox), `feature/ponte` (PonteLink, PonteBrowser,
  manifest), `desktop/ponte` (Control, Firefox, Main).
- **Profilo di avvio del Browser** (22 novembre): `browser/src/main/baseline-prof.txt`, raccolto da ART sull'emulatore
  (`pm dump-profiles` in `prova-avvio-browser.sh`, righe «PROF:» nel registro), solo il nostro codice, GeckoView, Kotlin
  e coroutine. La stessa prova misura l'avvio a freddo tre volte: senza profilo 718–1098 ms, con il profilo 908–1363 ms
  subito dopo l'installazione. Non dice nulla: Android applica il profilo quando ricompila l'app a telefono fermo, e
  sull'emulatore le misure ballano di ±300 ms. Per un confronto vero servirebbe `cmd package compile -m speed-profile`
  prima di misurare, da tutte e due le parti.
- **Tavola PcImporta** (22 novembre, pagina «Eurise sul computer», da approvare): importa dagli altri browser nell'app del
  computer (browser trovati, cosa importare e dove finisce, password a Eurise Password via Ponte con l'impronta).
  Toccato `canvas.json` della tela solo per aggiungere la tavola (riga nuova sotto Email, x 0, y 3060).

## Prossimi passi (in ordine)
1. Il proprietario prova: Telefono e computer (telefono ed estensione 0.3.0), il giro del Browser, la nuova scheda di
   Firefox, Traduci (ancora da verificare).
2. Approvazione della tavola **PcImporta**; poi il codice: schermata nell'app del computer, lettura SQLite (`Login Data`,
   cronologia; Firefox `logins.json` + `key4.db`), tipo del Ponte per le password verso Eurise Password (mai un CSV).
3. Telefono e computer fuori casa (cloud dell'utente, quando il Ponte lo avrà); cronologia (spenta di base).
4. Firma dell'estensione su AMO (passo del proprietario), poi pubblicazione.

## Come si lavora in quest'area
- Ramo `brand` come le altre chat; per avere un giro tutto proprio spingere la stessa testa su `prova-browser` (la
  `concurrency` è per ramo: due chat sullo stesso ramo si annullano i giri) e pubblicare quel giro con `apk-prova`
  (`gh workflow run apk-prova.yml --ref brand -f run_id=<giro>`).
- Link da dare a ogni consegna: `browser-debug.apk` (Browser, giro N) e, se cambiato, `eurise-firefox.xpi`.
- Firefox: `node --check` sui file JS prima del commit; il lavoro «Eurise per Firefox» di Compila fa il pacchetto.

## Sicurezza (18 novembre 2026, notte, progetto Eurise Sicurezza)
- Gli accessi salvati e chiesti a Password, l'aspetto e i link di Oggi passano solo da fornitori della suite verificati
  (`SuiteAccess.call`): se Password manca, un'app con lo stesso nome non riceve le password. Dettagli in `docs/SICUREZZA.md`.

## Sicurezza, 20 novembre 2026 (progetto Eurise Sicurezza)
Estensione Firefox 0.2.1: dalle pagine web solo `password` e `settings`; password solo su HTTPS, dalla cornice
principale e con la funzione accesa; tolto `contextMenus`. Password (`Matching.fetchMatches`): un nome senza punto non
riceve voci; il Browser continua a ricevere i sottodomini. Dettagli in `docs/SICUREZZA.md`, sezione «Computer».

## Sicurezza, 20 novembre 2026, sera (progetto Eurise Sicurezza)
Browser: il CSV delle password importate, «Salva in» e lo sblocco di Password vanno solo alle app della suite (`SuiteAccess.trusted`). Dettagli in `docs/SICUREZZA.md`, «Intent verso le altre app della suite».

## Sicurezza, 21 novembre 2026: verifica delle librerie bloccante su brand
Da ora Compila e CodeQL su `brand` fermano il giro se una libreria non ha la sua impronta. Chi aggiunge o aggiorna una libreria non deve fare nulla: quel giro resta solo segnalazione, il flusso «Impronte delle librerie» scrive le impronte e rilancia Compila. Se un giro si ferma per un'impronta, non togliere la verifica: dirlo al progetto Sicurezza (docs/SICUREZZA.md, «Dove blocca»).

## 22 novembre 2026: Impostazioni Eurise, proposta dell'area Organizzazione (serve la vostra risposta)
Un posto unico per le impostazioni della suite (tavola ImpEurise, approvata): ogni app tiene le sue impostazioni, Impostazioni Eurise le mostra, le cerca e le apre. Proposta di voci, navigazione e contratto (`AppHubContract.METHOD_SETTINGS`, `EXTRA_SETTING`) in `docs/IMPOSTAZIONI.md`, con le domande per ogni area: scrivete la risposta in fondo a quel file, una riga. Finché non rispondete la vostra app compare con una riga di riserva che non tocca nulla da voi.

## Sicurezza, 22 novembre 2026, mezzogiorno (progetto Eurise Sicurezza)
R8 anche negli APK di prova (giro 1048): regole comuni prudenti in `proguard-suite.pro` (codice `eu.eurise` tenuto, nomi leggibili), più il `proguard-rules.pro` dell'app. Una libreria nuova che si carica per nome (riflessione, JNI) va tenuta lì; se un'app si guasta: `-Peurise.r8.senza=:modulo`. Dettagli in `docs/SICUREZZA.md`.

## 22 novembre 2026, pomeriggio (progetto Eurise Sicurezza, su richiesta del proprietario)
- **Caricare file** (giro 1060): più file insieme e da ogni app (foto, Download, cloud). GeckoView carica solo `file://`:
  i `content://` del selettore si perdevano. Ora `FilePicker` (PagePrompts.kt) copia i file scelti in `cache/uploads` su
  un thread a parte, con i nomi ripuliti, e passa le copie; avviso se un file non si legge. Solo file di altre app
  (`isForeignUri`); copie cancellate dopo sei ore e all'avvio. Test `UploadNameTest`.
- **Schede a schedario** (giro 1060): tavola **BrwSchedario** approvata il 22 novembre e in codice. `TabStrip.kt`: la
  linguetta aperta ha il colore della barra dell'indirizzo (`surface`) e si salda con due piedini concavi
  (`folderPath`); le altre senza fondo, con un filo tra loro; il gruppo è la tacca sul bordo lontano dalla pagina; con la
  barra in basso la linguetta pende dalla pagina. `BrowserUi.kt` `SheetArrival`: cambiando scheda il foglio nuovo arriva
  davanti con la sua miniatura (180 ms) e lascia vedere la pagina vera; niente movimento con le animazioni spente.
  Prossimo: portarla nelle altre app con le schede (Office, poi le altre), dopo la prova sul telefono.

## 23 novembre 2026 (progetto Eurise Sicurezza)
- **Provato dal proprietario**: caricare più file insieme funziona (giro 1060). Passkey: non le usa, nessuna prova.
- **Schede che si ricaricavano tutte, lente** (segnalato il 23 novembre): quando Android chiudeva il processo delle
  pagine in secondo piano, `revive` riapriva e ricaricava da zero **tutte** le schede insieme; all'avvio le schede si
  ricaricavano dall'indirizzo, perdendo cronologia e punto di lettura. Ora ogni scheda tiene il suo `SessionState`
  (`onSessionStateChange`, come Firefox): si riprende solo la scheda in vista, con `restoreState` (cronologia, punto
  di lettura, moduli, cache); le altre aspettano di tornare in vista (`Tab.resume`). Lo stato si salva con l'elenco
  delle schede (solo normali, le 15 più recenti, fino a 48 KB l'una).


## Revisione di sicurezza: 6 dicembre 2026 (giri 1304 e 1308, dalla chat di Sicurezza)
- Da altre app («Condividi», link aperti da fuori) solo siti web: `file:`, `data:`, `about:`, `javascript:` diventano
  una ricerca; un testo condiviso con dentro un link apre il link (`Links.fromOtherApp`, giro 1304).
- I link delle pagine verso altre app ora funzionano: `tel:`, `mailto:`, `sms:`, `geo:`, `intent:` e il ritorno degli
  accessi delle app (SSO della Chat). Toccati si aprono; se la pagina li apre da sola compare «<sito> vuole aprire
  un'altra app» con Apri e No (`External`, `Tab.externalAsk`, finestra in `PagePrompts`).
- ~~Da decidere: fotocamera, microfono, posizione e notifiche per i siti~~: deciso e fatto il 6 dicembre (sotto).
- Dettagli e prove in `docs/SICUREZZA.md`.

## Permessi dei siti: 6 dicembre 2026 (giro 1327, dalla chat di Sicurezza)
- Decisione del proprietario: fotocamera, microfono e posizione chiesti **sito per sito**; notifiche dei siti negate.
- Il sito chiede con il suo nome («meet.jit.si vuole usare: fotocamera e microfono»): **Solo questa volta**, **Sempre su
  questo sito** (non nelle schede private), **No**. Android chiede il suo permesso solo dopo il sì al sito; per la
  posizione basta quella approssimativa. Solo la pagina principale: un riquadro di un altro sito non riceve fotocamera né
  microfono. Schermo e audio del sistema mai.
- La posizione la ricorda il motore («Sempre» e «No»); «Solo questa volta» vale fino alla pagina dopo (anche dopo una
  chiusura dell'app). Fotocamera e microfono li ricorda il Browser (`SitePermissions`). Tutto si vede e si dimentica in
  Impostazioni › Siti. Vale anche nelle webapp (`WebAppActivity`).
- Permessi nuovi nel manifesto (runtime, spenti finché un sito non li chiede): CAMERA, RECORD_AUDIO,
  MODIFY_AUDIO_SETTINGS, ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION. Si installa sopra.
- Codice: `SitePermissions.kt` (scelte, `SiteAsk`, `AndroidAsk`), `Tab.permissions()` in `Gecko.kt`, finestra in
  `PagePrompts.kt`, elenco in `SettingsScreen.kt`. Test `SitePermissionsTest`; prova d'avvio sull'emulatore.

## 8 dicembre 2026 (dalla chat di Sicurezza, giro 1355)
- `WebAppActivity` esportata con il permesso di firma della suite: la Postazione apre i siti aggiunti «come webapp».
  Solo indirizzi http/https con un host. Prova d'avvio: dalla shell (uid 2000) respinta.

### Design unico, terzo giro (13 dicembre 2026, giro 1384, `prova-design`, fatto dal progetto Sicurezza)
- Barra in basso di vetro (più piena, sotto scorre la pagina), tondi e capsule di vetro, foglio dei comandi sul fondo comune, etichette come frasi. Nessun cambio al motore o ai permessi. Dettagli in `docs/SICUREZZA.md`.

### 13 dicembre 2026 (giro 1396, ramo `prova-design`, area Sicurezza)
- Barra come la tavola F2: pannello di vetro con l'indirizzo in capsula (scudo, bloccati, Ricarica) e cinque comandi con
  l'etichetta (Indietro, Condividi, Schede, Traduci o la voce fissata, Menu; ordine rovesciato per i mancini). I
  Segnalibri si aprono dal menu.
- `Hardening.kt`: niente DNS anticipato, preconnect e previsione dei link (dettagli in `docs/SICUREZZA.md`).

- 13 dicembre 2026 (area Sicurezza, ramo `prova-design`): revisione di tutte le pagine nel design unico: interruttore e campo di testo della suite al posto di quelli di Material, fondo comune, schede e pannelli di vetro, etichette come frasi, titoli SemiBold. Dettagli in `docs/SICUREZZA.md` («revisione di tutte le pagine»).
