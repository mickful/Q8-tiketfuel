# Design

## Context

`VoucherMovement` memorizza per RECEIPT, MANUAL ed EXHAUSTED solo il **delta** (`amountCents` = nuovo residuo − precedente), non i valori assoluti. ADDED memorizza il valore nominale (non il residuo iniziale: un buono aggiunto già parzialmente usato non ha un movimento per la differenza), EDITED vecchio/nuovo valore nominale o scadenza. Il residuo attuale vive in `Voucher.remainingCents`. Il consumo (`observeDecreasesBetween`) somma i delta negativi di RECEIPT/MANUAL/EXHAUSTED: gli aumenti già non contano. `VoucherRepository` è l'unico scrittore, sempre in `withTransaction`.

## Goals / Non-Goals

**Goals:** conferma dell'aumento del residuo; modifica ed eliminazione di qualsiasi operazione sul residuo con ricalcolo coerente; nessun cambio di schema.

**Non-Goals:** modificare data o tipo di un movimento; modificare ADDED/EDITED dallo storico; annullare l'eliminazione (undo); ricostruire lo storico dei buoni esistenti.

## Decisions

### D1. Modello del ricalcolo: si mantengono i delta delle operazioni successive
Il residuo del buono resta la fonte di verità; lo storico non viene ricostruito da ADDED (che non è affidabile come punto di partenza, vedi Context). Il residuo "dopo" il movimento *m* si ottiene all'indietro:
`dopo(m) = residuo attuale − Σ delta dei movimenti successivi a m` (ordine dello storico: `occurredOn`, `createdAtMillis`, `id`), e `prima(m) = dopo(m) − delta(m)`.

- **Modifica**: l'utente indica il nuovo residuo dopo *m* (campo precompilato con `dopo(m)`). Nuovo delta = nuovo dopo − `prima(m)`; differenza `d = nuovo delta − delta(m)`; il residuo del buono diventa `residuo + d`. I movimenti successivi conservano il loro delta (un rifornimento da 20 € resta da 20 €).
- **Eliminazione**: come una modifica con nuovo delta 0, poi il movimento viene cancellato.
- **Delta 0 dopo una modifica**: il movimento viene eliminato (nessun movimento a importo zero, coerente con "nessun movimento se il residuo non cambia").
- **Limiti**: ogni punto della catena da *m* in poi (`dopo` di *m* e di ogni successivo, ricalcolati) MUST stare tra 0 e il valore nominale attuale; altrimenti l'operazione è rifiutata con il messaggio "Con questa correzione il residuo andrebbe sotto zero/oltre il valore del buono" e nulla cambia. Niente "clamp" silenzioso: alterarebbe altri movimenti.
- Alternativa scartata: mantenere i valori assoluti dei successivi (il residuo finale non cambia, cambia solo il delta del movimento seguente). È più "stabile" ma riscrive un movimento che l'utente non ha toccato e sposta consumo fra mesi in modo poco intuibile.

La funzione è pura in `domain` (`recalculateRemaining(currentCents, valueCents, deltas, newDelta)`, `deltas` = delta del movimento corretto e dei successivi, dal più vecchio; `correctionDeltas`/`correctMovement` in `data/MovementCorrection.kt` li estraggono dai movimenti → `Ok(newRemaining)` / `BelowZero` / `AboveValue`), testata a parte; il repository la usa dentro la transazione rileggendo buono e movimenti.

### D2. Quali movimenti
Modificabili ed eliminabili: RECEIPT e MANUAL; EXHAUSTED solo eliminabile (un "Esaurito" con residuo > 0 non avrebbe senso; per correggerlo lo si elimina e si inserisce il residuo giusto). Il tipo resta quello originale. ADDED ed EDITED: righe non toccabili; si correggono con "Modifica" del buono, che già registra EDITED/MANUAL.

### D3. Nessun cambio di schema, nessuna traccia della correzione
Il movimento viene riscritto (`UPDATE amountCents`) o cancellato; data e `createdAtMillis` restano quelli originali. Non si aggiunge un movimento "Correzione": servirebbe un nuovo `MovementKind` (valore stringa nuovo in una release pubblicata, gestibile ma da testare con i dati esistenti) e lo storico mostrerebbe l'errore invece del dato giusto. Il consumo mensile, calcolato al volo dai movimenti, si corregge da solo nel mese originale dell'operazione.

### D4. Conferma dell'aumento
`checkRemaining` resta invariato (0..valore nominale). Il ViewModel, se il valore valido è maggiore del residuo attuale, non salva ma espone `pendingIncrease(cents)`; la UI mostra un AlertDialog "Il residuo aumenta di X €: confermi?" con "Conferma"/"Annulla"; solo "Conferma" chiama `updateRemaining`. Vale in `VoucherDetailViewModel` (inserimento a mano), `VoucherFormViewModel` (residuo cambiato da "Modifica" del buono, confrontato con il residuo caricato) e `ReceiptViewModel` (ricevuta: una lettura OCR sbagliata o la ricevuta di un altro buono è il caso più probabile di aumento). La stessa conferma vale per la modifica di un movimento che aumenta il residuo finale del buono? No: lì l'utente sta già correggendo esplicitamente, il dialog di modifica mostra l'effetto ("Residuo del buono: da X a Y").

### D5. UI
- Riga dello storico (ultimi 5 e "Mostra tutti") di tipo modificabile: cliccabile (ruolo button, descrizione "Modifica operazione del gg/mm/aaaa"). Tap → bottom sheet/dialog con "Modifica" ed "Elimina".
- Modifica: dialog con campo "Residuo dopo questa operazione" precompilato, anteprima "Residuo del buono: X → Y", errori dei limiti D1.
- Elimina: conferma "Eliminare l'operazione del gg/mm/aaaa di X €? Il residuo del buono diventa Y €."
- Testi in `strings.xml`; il PIN non compare mai (solo date e importi).

## Risks / Trade-offs

- [Riscrittura senza traccia] → l'utente perde la cronologia dell'errore; accettabile per un portafoglio personale, ed è quanto richiesto.
- [Storico incompleto dei buoni già esistenti, es. residuo iniziale ≠ valore] → il calcolo all'indietro dal residuo attuale non dipende da ADDED, quindi resta corretto.
- [Ordine di movimenti con stessa data] → si usa lo stesso ordinamento del DAO (`occurredOn`, `createdAtMillis`, `id`).

## Migration Plan

Nessuna: schema 2 invariato. Nuove query DAO (`getForVoucher` sincrona, `updateAmount`, `deleteById`) non cambiano lo schema esportato.
