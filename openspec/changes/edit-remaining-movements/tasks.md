## 1. Dominio

- [ ] 1.1 Funzione pura `recalculateRemaining` in `domain` (calcolo all'indietro di prima/dopo, nuovo delta, controllo 0..valore su tutta la catena successiva, esiti `Ok`/`BelowZero`/`AboveValue`) con test: modifica intermedia, ultima, eliminazione, delta zero, sotto zero, oltre il valore, movimenti con stessa data

## 2. Dati

- [ ] 2.1 `VoucherMovementDao`: lettura sincrona dei movimenti di un buono nell'ordine dello storico, `updateAmount(id, cents)`, `deleteById(id)` (schema invariato: verificare che `app/schemas/.../2.json` non cambi)
- [ ] 2.2 `VoucherRepository`: `editRemainingMovement(movementId, remainingAfterCents)` e `deleteRemainingMovement(movementId)` in `withTransaction`, solo per RECEIPT/MANUAL/EXHAUSTED, eliminazione se il delta diventa zero; esiti `Saved`/`NotFound`/`OutOfRange`; aggiornare `FakeVoucherRepository`
- [ ] 2.3 Test Robolectric del repository: ricalcolo, rifiuto senza modifiche, tipi non modificabili, consumo (`observeDecreases`) aggiornato

## 3. Conferma dell'aumento

- [ ] 3.1 `VoucherDetailViewModel`: stato `pendingIncrease`, conferma/annulla; test
- [ ] 3.2 `RemainingEditDialog`/schermata: AlertDialog "Il residuo aumenta di X €: confermi?"
- [ ] 3.3 `ReceiptViewModel`/`ReceiptScreen`: stessa conferma; test con riconoscitore finto

## 4. Correzione dallo storico

- [ ] 4.1 `VoucherDetailViewModel`: azioni modifica/elimina movimento con anteprima del residuo ed errori; test
- [ ] 4.2 `VoucherDetailScreen`: righe modificabili cliccabili (anche in "Mostra tutti"), scelta Modifica/Elimina, dialog di modifica con anteprima, conferma di eliminazione; nessun PIN
- [ ] 4.3 Stringhe in `res/values/strings.xml`

## 5. Verifica

- [ ] 5.1 `./gradlew lintDebug testDebugUnitTest assembleDebug`
- [ ] 5.2 Emulatore con buoni inventati: aumento confermato/annullato, modifica intermedia, eliminazione, consumo aggiornato
