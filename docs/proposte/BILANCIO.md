# Bilancio mio e di famiglia (proposta, 29 novembre 2026)

Richiesta del proprietario: seguire il bilancio personale e quello di famiglia nelle Note e nella Chat, con i due che si
parlano; capire da solo quando arriva la notifica di una spesa (o di un'entrata) e chiedere se inserirla; grafici
dell'andamento nel tempo di uscite, entrate, bollette, tasse, assicurazioni, mutuo, auto.

**Scelte del proprietario (29 novembre)**: le notifiche le legge l'**app Eurise** (ha già l'accesso alle notifiche per la
Scrivania, spento di base: nessun permesso nuovo); fonti: **notifiche, SMS della banca, email e bollette, scontrini
fotografati**; **prima le tavole**, poi il codice.

Tavole sulla tela «Icone della suite», pagina **Bilancio** (da approvare):
https://claude.ai/artifact/AauRJ8e5WdH7nXTqAEXkoo#page-bilancio

1. **BilancioNote**: il Bilancio è una nota fissata nelle Note (Mio | Famiglia): quanto resta nel mese, entrate e uscite,
   12 mesi in linea, dove vanno i soldi rispetto al tetto di ogni categoria; «+ Spesa» sotto il pollice. Accanto: la
   domanda «Aggiungo al bilancio?» quando arriva la notifica della banca, con categoria proposta dal negozio, Mio o
   Famiglia, dividi, «sempre in questa categoria».
2. **BilancioAndamento**: uscite per categoria mese per mese (3 mesi, 6 mesi, 1 anno, tutto), cosa cambia (bollette +18%,
   costo dell'auto nell'anno, IMU in arrivo); i ricorrenti riconosciuti da soli (mutuo, bollette, abbonamenti) e quelli
   dell'anno (assicurazione, bollo, IMU), gli stessi di «Scadenze di casa» nella Chat.
3. **BilancioFamiglia**: nella Chat di famiglia il bilancio comune, cifrato nella stanza: tetto del mese, chi ha speso,
   movimenti arrivati dalle Note di ciascuno, tetti per categoria. Accanto: le cinque fonti, tutte spente di base, con le
   tacchette e i mittenti riconosciuti.

## Come si parlano Note e Chat
- Ognuno tiene il suo bilancio nelle **Note** (database dell'app Eurise, sul telefono, nel backup cifrato).
- Un movimento segnato «Famiglia» va alla **Chat** con una porta solo suite (`SuiteAccess`), che lo scrive nello stato
  cifrato della stanza di famiglia (come Spese di gruppo e Scadenze di casa, già fatte); dagli altri arriva allo stesso modo.
- Le Note leggono il totale di famiglia dalla Chat (stessa porta) per la vista «Famiglia». Senza la Chat installata la
  vista Famiglia non c'è e il bilancio personale funziona da solo.

## Dove superiamo gli altri
Le app di bilancio più usate (YNAB, Wallet, Spendee, Money Manager, i riepiloghi delle banche) si collegano alla banca
con un servizio esterno (dati sui loro server) o vogliono tutto a mano. Qui la spesa si cattura dalla notifica **sul
telefono**, senza dare le credenziali della banca a nessuno; bollette e scadenze arrivano già da Email e Scanner; il
bilancio di famiglia è cifrato tra i membri, senza un server terzo che vede i conti.

## Sicurezza e privacy
- Si guardano solo le notifiche dei mittenti nell'elenco (banche, PayPal, Satispay, aggiunte dall'utente): le altre non si
  leggono. Si tengono importo, negozio, data e le ultime quattro cifre della carta, mai il testo intero.
- Ogni fonte è un interruttore nel centro privacy (spenta di base, avviso prima di accenderla, 10 tacchette).
- Nessun servizio esterno. Lo scontrino si legge con Tesseract e la foto non si conserva, salvo scelta dell'utente.

## Fatto (giro 1208, 29 novembre 2026, notte)
- Famiglia: **non** nello stato della stanza (che il server Matrix legge in chiaro) ma in **messaggi cifrati** della chat
  di famiglia, uno per movimento; i tetti comuni come messaggio (vale l'ultimo). Nella Chat la scheda «Bilancio» dei gruppi
  sceglie la chat (solo cifrata) e mostra il mese, chi ha speso, le categorie con i tetti e gli ultimi movimenti; nelle
  Note la vista Famiglia legge il conto dalla Chat. Senza la Chat la vista Famiglia non c'è.
- Fonti: Email (Eurise Email, bollette e ricevute, senza segnarle come lette) e Scontrini (foto letta da Eurise Leggi,
  cancellata subito). Tutte spente di base.

