# Stato dell'area Alfred e AI

File di stato dell'area, tenuto dalle chat del progetto «Eurise · Alfred e AI» (dal 16 novembre 2026). `docs/STATO.md` resta il
diario generale: lì si scrive solo una riga per consegna che rimanda qui. Regole in `CLAUDE.md`, sistemi in
`docs/PIATTAFORME.md`. Ramo `brand`; giri propri su `prova-alfred`.

## Cosa comprende
Alfred, Eurise AI (cervello sul telefono e sul computer), Voce (Kokoro, dettatura), Leggi (testo dalle immagini).

## Fatto (in breve, al 16 novembre; ultimo giro in `apk-prova`: Compila 1021, Mappe 142)
- **Alfred unico** (`feature/assistant`, app `alfred/AlfredActivity`, ASSIST e VOICE_COMMAND): maggiordomo che dà del Lei,
  ironia britannica (una battuta su tre dopo un'azione riuscita, mai alla guida), appellativo scelto dall'utente. Tre tasti
  nel campo (PC · online col preferito e la stellina · Invio sotto il pollice, anche per mancini). Parla solo se gli si è
  parlato. Prima scelta di Ricerca AI nella dock della Scrivania. `AlfredPrefs` nel backup cifrato.
- **Come capisce**: regole esatte (`Grammar`, anche `Grammar.guess` come seconda lettura con scheda di conferma) → cervello
  sul telefono → online. Più azioni in una frase: «Ho capito N cose» con «Fai tutto». Dopo un comando a voce «Procedo?» con
  sì/no a voce.
- **Passo 1, domande sui dati** (giro 615): «cosa ho domani», «quando ho il dentista», «chi mi ha chiamato», «cosa avevo
  scritto sul cancello»; cerca solo sul telefono (`Records`: Calendario, Attività, Note, chiamate), risposta scritta e a voce
  con proposte. Mancano i messaggi (l'APK principale non ha READ_SMS: arrivano col passo 3).
- **Passo 2, seguiti** (giro 628): «spostalo alle 10», «no, alle 11», «cancellalo», «annulla», «mandalo anche a Luca»
  (`FollowUp`, due minuti, solo in memoria); «Quale Marco chiamo?» a voce (`Butler.doubt`); correzioni a mano delle parole
  ricordate (`AlfredMemory.Kind.Word`).
- **Alfred ricorda** (giro 600, `core/data/alfred/AlfredMemory`, nel backup cifrato): persona scelta per un nome, app abituale
  per persona, «ricorda che…»; usata nella ricerca delle persone e come `hints` del cervello; voci con × in «Chi risponde».
- **Eurise AI** (`ai/`, APK `eu.eurise.ai` **senza permesso di rete**, llama.cpp dai sorgenti in `third_party/`):
  `BrainService` con permesso di firma (`core/suite/BrainContract`): installa il GGUF passato da Eurise, comandi con
  grammatica GBNF (fino a tre righe `tipo|chi|testo|data|ora|canale`, tipo `dati`), risposta libera in streaming
  (`askStream`). Cervelli scaricati solo con Wi-Fi da huggingface.co (`BrainDownload`): **Rapido** Granite 4.0 1B (circa
  0,8 GB), **Completo** Ministral 3 3B (circa 2,5 GB), entrambi Apache 2.0. Controlli fissi dopo il cervello
  (`BrainCommands`: date e ore da QuickAdd, niente nomi, canali, testi o azioni inventati). Misure in CI
  (`.github/scripts/ai_commands.py`): Ministral 12/15 in circa 5 s, Granite 12/15 in circa 2,9 s. Prima misura sul
  Fairphone 6 (prototipo): 41,9 token/s in lettura, 7,4 in scrittura.
- **Chi risponde** (`AlfredPrefs.answers`): prima il telefono / subito online / solo telefono; risposta dal telefono che si
  scrive mentre pensa, «Chiedi a <preferito>».
- **AI online** (deciso il 14 novembre: niente conto Eurise né inoltro): il globo apre la **finestra AI**
  (`online/AiWindowActivity`) sul servizio preferito col suo account, domanda ripulita dai dati personali (`Redactor`, con
  segnaposto) e scritta nel campo, Invio all'utente, «Porta ad Alfred» riprende la risposta. Lumo (8 tacchette), Euria (7),
  Le Chat (6, avviso sull'addestramento), «Aggiungi»; servizi chiusi in fondo. Servizio `PrivacyService.AiOnline` spento
  di base.
- **Alfred ovunque**: «Il punto» della giornata (`Briefing.kt`, tavole AlfGiornata e AlfSera), sveglia di Alfred
  (AlfSveglia: saluto, frase, brano dal catalogo in `core/data/alfred`), voce di Alfred nella guida di Mappe (AlfMappe),
  «Alfred, autovelox / c'è una coda» che segna in Mappe, microfono di Alfred in Android Auto (anche in guida e nella ricerca,
  con «Ti ascolto» che mostra ogni passo: lavoro dell'area Mappe, 16 novembre).
- **Voce** (`voice/`, APK separato, per l'utente «Alfred · voce e modelli»): riconoscimento con Whisper
  (`TranscribeService`, `core/suite/VoiceContract`; Alfred registra da sé con `AlfredEar` e `Endpoint`, fine frase dopo
  700 ms; modello tenuto in memoria mentre il pannello è aperto, contesto 768; volume normalizzato contro i «Mi scusi?»);
  dettatura a pezzi nelle pause per la Tastiera; motore di sintesi di sistema (`AlfredVoiceService`, sherpa-onnx). Voci:
  **Nicola (Kokoro) è la voce di Alfred** (116 MB, si scarica se manca), Sara, Riccardo e Paola (Piper), Riccardo ritoccato
  (velocità e tono), «Carica una voce dal telefono». Senza Voce, Alfred usa il riconoscimento e la voce del telefono.
- **Leggi** (`read/`, APK separato scaricato a richiesta): Tesseract compilato dai sorgenti (`eurise_ocr`, 99,5–99,9 % in
  CI), `ReadService` con permesso della suite (`core/suite/ReadContract`), lingue scaricabili (italiano, inglese);
  traduzione dentro Leggi (`TranslateService`, 14 lingue via inglese, chrF it→en 82,8). Usata da Scanner (testo, nome
  proposto, Da fare con scadenze e importi, PDF cercabile), carte di Password (`ScanCardActivity`), Viaggi, Telefono e
  Messaggi (Traduci). Leggi non è un lettore di libri: niente epub.
- **Centro privacy**: voci Voce, Traduzione, Lettura dei documenti, AI online, permesso Chiamate per Alfred.

## 17 novembre: Alfred più svelto (giro 739)
- Prova del proprietario: Nicola più naturale ma «estremamente lento nel parlare»; Alfred deve far prima, non far
  aspettare che parli. Fatto:
  - **Dice solo l'essenziale**: conferme in una domanda sola (`Butler.spokenConfirm`: «Chiamo Marco?», «Lo annoto?»,
    «Sveglia alle 7:00?», stringhe `alfred_say_*`) al posto di frase della scheda + «Procedo?»; dopo un'azione solo l'esito
    (`Outcome.spoken`), la battuta resta scritta; risposte del cervello e domande sui dati a voce solo nelle prime due frasi
    (`SpokenText.brief`, test `SpokenTextTest`), «Rileggi» legge tutto. Il pannello si chiude prima (al massimo 2,5 s).
  - **Mai in attesa della voce**: toccare la scheda la zittisce; la voce si apre appena si comincia a parlare, così in
    Eurise Voce il modello è già caricato e scaldato (frase di prova all'avvio del motore) quando serve.
  - **Nicola più svelto**: Kokoro al passo 1,15 (prima 0,95, `KOKORO_PACE`, vale anche per la guida di Mappe); il primo
    pezzo si taglia alla prima virgola (`SpeechChunks`, test `SpeechChunksTest`), così la prima parola arriva prima e il
    resto si genera mentre parla.
- **Da provare**: tempo dalla fine della frase detta alla prima parola di Alfred; il passo di Nicola (se ancora lento o
  troppo svelto si ritocca `KOKORO_PACE`, o si dà il cursore Velocità anche a Nicola in Voce, oggi solo per Riccardo).
- Se Kokoro resta lento a generare sul telefono: proposta di usare Riccardo (Piper, molto più leggero) per le conferme
  brevi e Nicola per le risposte lunghe, oppure ridurre i thread o provare il modello Kokoro solo italiano/inglese.

## 17 novembre: l'ironia anche a voce (giro 754)
- Il proprietario: «Mi raccomando, l'ironia!», «mettine parecchie, di battute, massime, proverbi, citazioni», «deve essere
  uno spasso da ascoltare pur rimanendo molto professionale». Fatto:
  - **89 battute** dopo le azioni (`alfred_maxims_*`: appuntamento, nota, attività, messaggio, strada, sveglia, timer,
    «ricorda», seguiti): proverbi, motti latini, citazioni (Shakespeare, Franklin, Luigi XVIII), ironia da maggiordomo.
    Brevi, **dette anche a voce** dopo l'esito, **una volta su due**, mai una delle ultime sei (`recentQuips`).
  - **Conferme ironiche** una volta su tre da elenchi di varianti (`alfred_say_wit_*`: «Disturbo Marco?», «Alle 6:00. Ne
    è proprio sicuro?»).
  - Il pannello si chiude dopo la battuta (al massimo 2,5 s in più), così non la tronca.
- Regola per chi aggiunge battute: Lei sempre, niente volgarità, al massimo una decina di parole, citazioni solo se
  l'attribuzione è sicura (altrimenti come proverbio). Niente testi di canzoni (anche un verso): solo allusioni originali.

## 17 novembre, sera: Alfred spiritoso anche alla guida (Mappe 102, pubblicato con Compila 760)
- Il proprietario: «anche alla guida può essere simpatico… l'importante è che non confonda le istruzioni». Cambia la
  regola «mai alla guida» di Alfred unico: **in guida sì, ma solo nei momenti tranquilli**.
- `GuideWit` (logica, prova `GuideWitTest` nel lavoro di Mappe) e `EuriseWit` (aggancio) in
  `maps/android/…/eurise/`: partenza dopo 30 s se la prossima manovra è lontana; rettilineo con manovra oltre 4 km
  (400 m a piedi), una ogni 15 minuti al massimo; arrivo una volta, 4 s dopo l'annuncio della guida. Mai vicino a una
  manovra; solo con la voce della guida accesa e se Alfred non sta già leggendo (`EuriseSpeak.busy`).
- Partenza e rettilineo **senza parole di direzione** (filtro `GuideWit.safe` e prova sulle stringhe
  `eurise_wit_*`); all'arrivo sì: «Arrivati. Destra o sinistra, ormai, poco importa.» (cenno a Gaber senza citarlo).
- **File di Mappe toccati** (area Mappe avvisata in `docs/stato/MAPPE.md`): `maps/eurise_patch.py` (una riga in
  NavigationController), `EuriseCarGuide.java` (una riga), `EuriseSpeak.java` (`busy()`), stringhe di Mappe,
  `.github/workflows/maps-engine.yml` (prova in più).
- Da provare: che non parli mai sopra le istruzioni; se 15 minuti tra una battuta e l'altra sono troppi o pochi.
- Da provare: se una su due è troppo (o troppo poco); `withMaxim` in `Plan.kt`.

## 18 novembre: Vittorio, la nuova voce di Alfred (giro 793)
- Il proprietario ha ascoltato i campioni (pre-release `voci-ascolto`: Pocket TTS, Supertonic 3, Serena) e ha scelto
  **Supertonic 3, voci 2 e 5** (M2 e M5): Nicola (Kokoro) «sembra che non sia italiano».
- In Voce: **Vittorio** (M2, la voce di Alfred) ed **Ettore** (M5), un solo archivio `alfred-supertonic.zip` (124 MB,
  int8 di sherpa-onnx, pre-release `voci`, lavoro `voci.yml`), scaricato a richiesta. Motore già in sherpa-onnx 1.13.7
  (`OfflineTtsSupertonicModelConfig`, lingua `extra = {"lang": "it"}` a ogni frase): nessuna libreria nuova.
  Numeri delle voci verificati in `voci.yml` cercando gli stili ufficiali dentro `voice.bin` (0–4 = F1–F5, 5–9 =
  M1–M5: M2 = 6, M5 = 9). Passo `SUPERTONIC_PACE` 1,05. Voce di base: Vittorio se scaricato, poi Nicola. Nicola,
  Riccardo, Paola e Sara restano tra le scelte.
- Supertonic 3 ha pesi **OpenRAIL-M** (limiti d'uso; `LICENSE` nell'archivio) e il progetto è stato chiuso da
  Supertone: il modello funziona ma non avrà aggiornamenti. Alternativa libera pronta se servisse: Pocket TTS (CC BY 4.0).
- Sul server Supertonic genera circa 5 volte più svelto del parlato; **da misurare sul telefono** (tempo alla prima
  parola, scorrevolezza) e da sentire se M2 resta la preferita.

## 22 novembre: passi 3, 4 e 5 (tavole AlfAzioni e AlfAvvio) · Compila 1021, Mappe 142
- Il proprietario: «Ci son parecchie cose da fare, procedi». Fatto, con test in `ActionsTest` (frasi della tavola e quelle
  vicine che devono restare com'erano):
  - **Impegni per nome** (`Command.Change`): «sposta la riunione a giovedì», «cancella il dentista (di domani)»: cerca
    l'impegno (il più vicino tra i prossimi) e passa alle schede dei seguiti, con conferma. Ricorrenti e calendari in sola
    lettura: lo dice e rimanda al Calendario.
  - **Cose fatte** (`Command.Complete`): «ho comprato il latte», «spunta il latte»: scheda «Segna come fatta»
    (`tasks.setDone`). «Cosa devo fare oggi?» resta la domanda sui dati.
  - **Messaggi** (`AskKind.Messages`, `Command.Reply`): «leggimi i messaggi», «chi mi ha scritto?», «cosa mi ha scritto
    Anna?»: SMS non letti (o gli ultimi) da Eurise Messaggi con `PeopleContract` (solo app della suite), letti a voce per
    intero; «rispondi che arrivo» a chi si è appena letto (10 minuti, `LastMessages`, solo in memoria) o a chi ha scritto
    per ultimo; «rispondi a Marco che…». Scheda SMS di sempre.
  - **Sveglie e timer** (`Command.Clock`): «ferma il timer», «quanto manca al timer?» subito; «spegni la sveglia di domani»
    con conferma (salta la prossima, solo se è dell'Orologio di Eurise). Orologio: `ClockContract.ACTION_STOP_TIMERS` nel
    `SuiteReceiver`, `ClockContract.nextAlarm`.
  - **Telefono e musica** (`Command.Device`, `Gadgets.kt`), subito e senza scheda: torcia; Non disturbare (anche «fino
    alle 8», «per un'ora», fine con `QuietEndReceiver`); volume; silenzioso, vibrazione, suoneria; modalità Lavoro, Casa,
    Viaggio, Notte (`Modes`); play, pausa, avanti, indietro (tasti multimediali; senza musica in sospeso apre l'app della
    musica). L'accesso «Non disturbare» si chiede la prima volta (pagina di Android).
  - **In guida** (`Command.Guide`): «quanto manca?», «a che ora arrivo» (minuti, km, meta, ora d'arrivo); «avvisa Anna che
    arrivo» prepara l'SMS con l'ora d'arrivo; «dov'è il benzinaio più vicino?» apre la ricerca in Mappe. **File di Mappe
    toccati**: `EuriseGuideStatus.java` (stato e provider `eu.eurise.maps.guida`, permesso della suite controllato in
    `call()`), una riga in `EuriseWit.update`, il provider nel manifesto da `eurise_patch.py`.
  - **«Cosa sai fare?»** e il punto interrogativo nel pannello: l'elenco della tavola, solo con ciò che Alfred sa già fare.
  - **Chiamare Alfred** (tavola AlfAvvio, nelle disposizioni): tasto dell'assistente (stato del ruolo e pagina di
    Android); **riquadro nella tendina** (`AlfredTileService` nell'app, acceso di base, da Android 13 «aggiungi» con un
    tocco); **dalla schermata di blocco** (acceso di base: torcia, volume, musica, timer, segnalazioni subito; dati,
    messaggi e schede chiedono lo sblocco e poi riprendono da soli).
  - **Registro delle richieste** (`AlfredLog`, file `alfred_log` fuori dal backup, spento di base, spegnerlo cancella):
    fatta, corretta, annullata, non riuscita; «Mandalo a chi sviluppa…», «Cancella».
  - **L'azione utile nella risposta libera** (tavola AlfTelefono, `Suggest.kt`): «Timer 9 min», «Chiama…» sotto la
    risposta del cervello, al massimo due, solo senza dubbi.
- Nota: nel giro del passo 3 un `sed` ha tolto per sbaglio un `val now` nel `ClockReceiver` (timer in pausa); l'ha
  rimesso un'altra chat (commit `0cdbb1c`). Mai più `sed` a righe intere su file condivisi: modifiche puntuali.
- `apk-prova` prende Mappe solo da `prova-mappe` o `brand`: quando l'area Alfred tocca Mappe, si pubblica con
  `-f mappe_run=<giro di Mappe con le modifiche>` (qui il 142, su `prova-backup`, che le conteneva).
- **Non ancora**: «Di' Alfred» (mostrato spento con l'avviso sulla batteria: serve il motore di parole chiave di
  sherpa-onnx in Voce e misurare il consumo); segnare come letti i messaggi letti da Alfred (il contratto di Messaggi non
  lo prevede ancora).
- Da provare: tutte le frasi della tavola, a voce e scritte; il riquadro nella tendina; Alfred dalla schermata di blocco;
  «quanto manca?» in guida (serve la Mappe nuova).

## Tavole (tela, pagina «AI»; per il computer pagina «Eurise sul computer»)
- **Approvate e in codice**: AiCattura, AiModelli, AiAttiva; AstAscolto, AstConferma, AstMessaggio, AstLibera,
  AstImpostazioni (nella voce di Alfred); AlfGiornata, AlfSera, AlfSveglia, AlfMappe; AlfUnico, AlfUnicoMancino, AlfScegli,
  AlfFinestra, AlfRisposta, AlfDove; AlfTelefono, AlfCapisce, AlfCervello; AlfDati, AlfSeguito, AlfQuale; AlfAzioni
  (passo 3, 22 novembre); AlfAvvio (passi 4 e 5, 22 novembre, tranne «Di' Alfred»).
- **Approvate, codice da fare**: «Di' Alfred» di AlfAvvio; **PcAlfred** (Alfred sul computer, approvata il 16 novembre
  con le tavole del computer).
- **Da confermare**: AlfComputer (il PC come cervello via Ponte, 14 novembre): l'idea è approvata («Alfred unico»), ma il
  diario non registra l'approvazione della tavola; oggi il tasto PC dice che arriva col Ponte.

## Prossimi passi, in ordine
1. **Prove del proprietario sull'ultimo giro** (Eurise, Voce, Mappe): le frasi di AlfAzioni e AlfAvvio (vedi sopra), Vittorio
   come voce di Alfred, il cervello sul telefono (scaricato e misurato), passi 1 e 2. Con il registro acceso, «Mandalo a
   chi sviluppa…» dice dove sbaglia.
2. **«Di' Alfred»**: parole chiave di sherpa-onnx in Eurise Voce (servizio in primo piano con il microfono, spento di
   base, avviso sulla batteria, «solo in carica»), misura del consumo sul telefono.
3. Dalla tavola AlfTelefono: azione utile proposta dalla risposta libera (es. «Timer 9 min»).
4. Messaggi letti da Alfred segnati come letti (serve un metodo nel contratto di Messaggi, area Comunicazione).
5. ~~Alfred ricorda nel centro privacy~~ (giro 1334: in «Dove stanno i tuoi dati», voce per voce con la ×, «Dimentica tutto»,
   interruttore che la spegne; si riaccende da Alfred › Cervello).
6. **Il PC come cervello** (AlfComputer, PcAlfred): col Ponte, modello scelto sulla scheda video, risveglio dalla rete;
   insieme all'area Computer (`docs/stato/COMPUTER.md`).
7. In attesa: Lumo con l'API ufficiale quando esce (oggi la finestra AI col suo account); musica classica scaricata per la
   sveglia (servono fonti verificate); icona di Eurise AI (provvisoria).

## Come si lavora
- Codice: Alfred in `feature/assistant` (e `app/…/alfred/`), Eurise AI in `ai/` (llama.cpp in `third_party/`), Voce in
  `voice/`, Leggi in `read/` (Tesseract e traduzione in `read/src/main/cpp`), contratti in `core/suite` (`BrainContract`,
  `VoiceContract`, `ReadContract`, `TranslateContract`), memoria e catalogo in `core/data/alfred`.
- Prove senza telefono: `GrammarTest`, `ActionsTest`, `BrainCommandsTest`, `FollowTest`, `DataQuestionsTest`, `Endpoint`; misura del
  cervello in CI con `.github/scripts/ai_commands.py` (frasi → comandi, ogni frase nuova va aggiunta lì); qualità di Leggi
  con `.github/scripts/ocr_quality.py`.
- Compilazione: «Compila APK» (`build.yml`) parte a ogni push. Prima di spingere `git fetch` e rebase su `origin/brand`
  (altre chat lavorano sullo stesso ramo); poi si spinge la stessa testa anche su `prova-alfred`, così i giri delle altre
  chat non lo annullano, e si pubblica quel giro: `gh workflow run apk-prova.yml --ref brand -f run_id=<id del giro su
  prova-alfred>`.
- In chat sempre i link diretti degli APK cambiati, con nome e giro:
  - Eurise (Alfred): https://github.com/eurise-suite/eurise/releases/download/apk-prova/app-debug.apk
  - Eurise AI: https://github.com/eurise-suite/eurise/releases/download/apk-prova/ai-debug.apk
  - Voce: https://github.com/eurise-suite/eurise/releases/download/apk-prova/voice-debug.apk
  - Leggi: https://github.com/eurise-suite/eurise/releases/download/apk-prova/read-debug.apk
- `apk-prova` pubblica solo gli APK riusciti nel giro scelto: se un lavoro fallisce (es. «Eurise Leggi» al giro 659 per il
  plugin KSP non scaricato, errore di rete), il suo APK sparisce dai link (404). Si rilancia solo quel lavoro
  (`gh api -X POST repos/eurise-suite/eurise/actions/runs/<id>/rerun-failed-jobs`) e si ripubblica lo stesso giro.
- Voci e modelli si scaricano a richiesta (pre-release `voci`, lavoro `voci.yml`; cervelli da huggingface.co), mai dentro
  l'APK. Ogni servizio che fa uscire dati è spento di base e compare nel centro privacy.
- Parti comuni (`core/designsystem`, `core/ponte`, `CLAUDE.md`, `canvas.json` della tela): si toccano solo se serve e si
  scrive qui.
- A ogni consegna: aggiornare questo file e una sola riga in `docs/STATO.md`.
- Storia completa: sezioni datate di `docs/STATO.md` dall'11 al 16 novembre (Eurise AI, Assistente/Alfred, Voce, Leggi).

## Sicurezza (18 novembre 2026, notte, progetto Eurise Sicurezza)
- Alfred, Note e Chat si legano a Voce, AI e Leggi solo se sono app della suite (permesso di firma); Leggi ora chiede per
  sé il permesso della suite (serve al controllo). Dettagli in `docs/SICUREZZA.md`.

## Sicurezza, 20 novembre 2026, sera (progetto Eurise Sicurezza)
Assistente: dettatura solo verso Eurise Voce della suite (`SuiteAccess.isSuitePackage`); Ponte: sblocco di Password solo verso Password della suite. Dettagli in `docs/SICUREZZA.md`, «Intent verso le altre app della suite».

## 22 novembre 2026: Impostazioni Eurise, proposta dell'area Organizzazione (serve la vostra risposta)
Un posto unico per le impostazioni della suite (tavola ImpEurise, approvata): ogni app tiene le sue impostazioni, Impostazioni Eurise le mostra, le cerca e le apre. Proposta di voci, navigazione e contratto (`AppHubContract.METHOD_SETTINGS`, `EXTRA_SETTING`) in `docs/IMPOSTAZIONI.md`, con le domande per ogni area: scrivete la risposta in fondo a quel file, una riga. Finché non rispondete la vostra app compare con una riga di riserva che non tocca nulla da voi.

## Sicurezza, 22 novembre 2026, mezzogiorno (progetto Eurise Sicurezza)
R8 anche negli APK di prova (giro 1048): regole comuni prudenti in `proguard-suite.pro` (codice `eu.eurise` tenuto, nomi leggibili), più il `proguard-rules.pro` dell'app. Una libreria nuova che si carica per nome (riflessione, JNI) va tenuta lì; se un'app si guasta: `-Peurise.r8.senza=:modulo`. Dettagli in `docs/SICUREZZA.md`.
Alfred e Voce: «Scarica» di un cervello (`BrainModels`) o di un modello o una voce di Voce (`VoiceModels`) accende il servizio e lo annota nel centro privacy (`PrivacyContract.downloadStarted`); Voce dichiara l'app Eurise nelle `<queries>`.

## «Di' Alfred»: prove dei modelli (23 novembre 2026, sera, progetto Eurise Sicurezza)
Scelta del proprietario: ascolto acceso da lui, in pausa da solo quando si stacca il caricatore e di nuovo attivo quando si
riattacca (Android 14 non lascia accendere il microfono dallo sfondo). Prima del codice si è misurato se i modelli pronti
di sherpa-onnx (già in Voce, 1.13.7) capiscono «Alfred» detto in italiano. Frasi sintetiche con le voci italiane (Piper
Riccardo e Paola, Kokoro Nicola e Sara), 5 frasi con «Alfred» e 12 senza («Alfredo», «al fresco», «alfa», «Alfedena»…),
3 velocità; Python sherpa-onnx 1.13.7 sul computer della chat.
- **Parole chiave inglesi** (gigaspeech 3,3M, ~5 MB int8): detto in inglese lo prende 10 volte su 12; detto all'italiana
  da Piper 0 su 12. Con Kokoro e più grafie (ALFRED, ALFRID, ALFRE) 21–27 su 30, ma si sveglia anche su «al fresco»,
  «Alfedena», «Alfredo», «alfa» (4–5 frasi su 12). Con rumore di fondo e ascolto continuo il riconoscimento cala.
- **Parole chiave cinese-inglese per fonemi** (dicembre 2025): «Alfred» scritto all'italiana (AA1 L F R EH D) 0–7 su 30.
- **Whisper base da solo** sulla frase: 21 su 30 con Kokoro, nessun falso allarme; con Piper 9 su 30.
- **Due stadi** (parole chiave, poi Whisper base sui 2,5 s intorno): nessun falso allarme ma 11 su 30.
- **Conclusione**: nessun modello pronto riconosce bene «Alfred» in italiano. Strade possibili (decide il proprietario):
  (a) i due stadi con i modelli che ci sono (nessuna libreria nuova, pochi falsi allarmi, ma risponde circa una volta su
  due-tre); (b) un modello nostro della parola «Alfred», allenato con molte voci italiane sintetiche e rumori (metodo di
  openWakeWord), ~1 MB, che girerebbe con onnxruntime (libreria nuova in Voce) o con un modello compatibile con sherpa-onnx;
  (c) rimandare. Le prove vere con la voce del proprietario contano più di quelle sintetiche.

## Alfred aperto da un'altra app: 6 dicembre 2026 (giro 1327, dalla chat di Sicurezza)
- Decisione del proprietario: se Alfred non l'hai aperto tu, ogni azione si conferma con un **tocco**.
- «L'hai aperto tu»: tasto home tenuto premuto o gesto dell'assistente (Android, SystemUI, schermata Home), riquadro,
  parti dell'app Eurise (`AlfredTrust`), dock della Postazione e app della suite. Il pacchetto di chi apre lo dà Android
  (`AlfredOrigin`, `Activity.getReferrer` senza gli extra che chi lancia può scrivere); prima di Android 11 vale solo il
  segno dell'app Eurise.
- Aperto da un'altra app (ACTION_ASSIST): in cima «Mi ha aperto ‹app›, non lei…»; il «sì» detto a voce non agisce;
  le segnalazioni in guida passano dalla scheda; le risposte sui dati si leggono sullo schermo, non ad alta voce.
  Torcia, volume, musica e timer restano immediati (si annullano da sé).
- Prova sull'emulatore nella prova delle porte (la curiosa apre Alfred; la shell lo apre come il sistema). Da provare sul
  telefono: tasto home tenuto premuto (non deve comparire l'avviso) e il «sì» a voce.

### Design unico, terzo giro (13 dicembre 2026, giro 1384, `prova-design`, fatto dal progetto Sicurezza)
- Pannello di vetro chiaro (prima blu notte), microfono e invio nel tondo blu dell'accento, scritte in inchiostro, campo e tasti di vetro. Nessun cambio a ciò che Alfred legge o ricorda. Dettagli in `docs/SICUREZZA.md`.

- 13 dicembre 2026 (area Sicurezza, ramo `prova-design`): revisione di tutte le pagine nel design unico: interruttore e campo di testo della suite al posto di quelli di Material, fondo comune, schede e pannelli di vetro, etichette come frasi, titoli SemiBold. Dettagli in `docs/SICUREZZA.md` («revisione di tutte le pagine»).
