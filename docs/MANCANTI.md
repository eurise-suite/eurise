# Funzioni promesse e non ancora fatte (29 novembre 2026)

Elenco raccolto dai file di stato delle aree (`docs/stato/*.md`) su richiesta del proprietario («molte app sono rimaste
appese»). Tre gruppi: **pronte da scrivere** (tavola approvata o decisione già presa: manca solo il codice), **aspettano una
decisione del proprietario**, **aspettano una prova sul telefono** (il codice c'è, nessuno l'ha provato). Si tiene
aggiornato a ogni consegna: quando una voce è fatta si barra con il giro.

## 1. Pronte da scrivere (solo codice)

| App | Cosa manca | Da dove |
|---|---|---|
| Fotocamera | ~~Foglio riconosciuto da solo e «Scansiona»~~ (giro 1188) | richiesta del 29 novembre |
| Fotocamera | ~~Foto «Private» direttamente nella cartella cifrata della Galleria (serve la chiave pubblica della Galleria)~~ (giro 1327, solo foto e Notte) | FOTOCAMERA.md |
| Fotocamera | Destinazioni verso Attività (pratica, cliente) e Drive; proposta dal Calendario («sei al cantiere Verdi») | FOTOCAMERA.md |
| Fotocamera | Annotazioni sulla foto, misure con oggetto di riferimento; Ritratto e Pro | FOTOCAMERA.md |
| Galleria | ~~Usare `CleanMedia` della Fotocamera al posto della sua pulizia (un posto solo)~~ (giro 1314, anche nella Chat) | FOTOCAMERA.md |
| Chat | ~~Anteprime delle foto nella conversazione~~ (29 novembre) | COMUNICAZIONE.md, punto 5 |
| Chat | Chiamate (ChatChiamata, poi ChatVideo con MatrixRTC e LiveKit); UnifiedPush al posto del controllo ogni 15 minuti | COMUNICAZIONE.md, punto 5 |
| Chat | Gruppi di lavoro: ChatLavoro, ChatCondividi, commenti della squadra alle email | COMUNICAZIONE.md, punto 5 |
| Chat / Email | Tavole da lavoro rimaste: LavNoteSpese, LavRiassunto, LavRapporto | COMUNICAZIONE.md, punto 1 |
| Email | ~~Rimandate~~ (29 novembre); tono e modelli sul telefono; il punto del mattino come notifica | COMUNICAZIONE.md, punto 2 |
| Email | «Da fare» e scadenze trovate (bolletta), In breve, ~~ricerca sul server, inoltro con gli allegati~~ (29 novembre), riassunto delle email importanti per «Oggi» | COMUNICAZIONE.md, punto 3 |
| Messaggi | ~~Ricerca in tutto il testo, doppia SIM~~ (29 novembre), MMS di gruppo, Disponibilità e posizione nella barra | COMUNICAZIONE.md, punto 4 |
| Messaggi / Alfred | Contratto «leggi e rispondi» per Alfred; messaggi letti da Alfred segnati come letti | COMUNICAZIONE.md 4, ALFRED.md 4 |
| Studio medico | NRE nel canale del paziente per email e SMS; appuntamenti; regole | COMUNICAZIONE.md, punto 0 |
| Rubrica | ~~Campi completi in `core/contacts` (titoli, etichette, PEC, indirizzi strutturati, azienda e ruolo, CF e P.IVA, date, relazioni), editor nell'APK Telefono, «Dove lo salvo?»~~ (giro 1208); CAP che riempie città e provincia, biglietto da visita fotografato | ORGANIZZAZIONE.md, punto 4 |
| Note | ~~Foto e scansioni dentro le note~~ (29 novembre) | ORGANIZZAZIONE.md, punto 6 |
| Collaborazione | Nota della riunione scritta a più mani; «Affida a…» con il trasporto della Chat al posto dell'email a mano | ORGANIZZAZIONE.md, punto 3 |
| Alfred | Azione utile proposta dalla risposta libera («Timer 9 min»); ~~Alfred nel centro privacy~~ (giro 1334, ciò che ricorda) | ALFRED.md, punti 3 e 5 |
| Mappe | Tempo di strada e «parti alle…» dagli impegni; «Avvisa» per l'impegno vicino | MAPPE.md |
| Office | «I miei dati» anche nei moduli aperti nel motore (oggi solo nel PDF nativo) | OFFICE.md, punto 5 |
| Computer | Note su WebDAV, Email IMAP/SMTP, una sola ripetizione e promemoria in Calendario, icona nella barra e avvio con la sessione | COMPUTER.md |
| Postazione | ~~Tutte le bolle della Scrivania~~ (29 novembre); ~~icone sulla Home, app e cartelle spostate trascinandole~~ (giro 1334); spostare le bolle trascinandole; pagine anche con le bolle; tablet | ORGANIZZAZIONE.md |

## 2. Aspettano una decisione del proprietario

- ~~**Bilancio**~~: tavole approvate e codice il 29 novembre; Chat di famiglia, Email e Scontrini nel giro 1208.
- ~~**Chat, stato della stanza in chiaro**~~: sigillato nel giro 1216; da provare con due account sul telefono.
- **«Di' Alfred»**: quale modello di parole chiave (prove in `docs/stato/ALFRED.md`).
- **Password Famiglia**: le tavole.
- **Impostazioni Eurise** (ImpEurise): le tre scelte in fondo a `docs/IMPOSTAZIONI.md`.
- **kDrive**: piano con WebDAV o richiesta dello scope «drive» a Infomaniak.
- **Strumenti del gruppo e posta**: cloud del gruppo o server Eurise; fornitore di posta o server nostro; il dominio (serve
  anche a LavOspiti).
- **Browser**: tavola PcImporta (password e cronologia dal computer).
- **Galleria**: tavole «dal backup» (pagina Backup, terza fila).
- **Mappe sul computer**: mappa dentro Eurise o solo CoMaps.
- **Nomi** delle app (verifica TMview/EUIPO).

## 3. Scritte ma mai provate sul telefono

Telefono e Messaggi come app predefinite, chiamata a schermo spento, OTP, MMS con foto; Email con una casella Murena o
Libero; Chat con Element sull'altro telefono; Turni; agenda con l'assistente; pagine della Scrivania; Calendario e Attività
del computer su CalDAV; backup con la Tastiera; Office («I miei dati», «Chiedi all'AI», vista rapida). Dettagli e passi in
ogni file di stato: quando provi una di queste, basta dire cosa non va.
