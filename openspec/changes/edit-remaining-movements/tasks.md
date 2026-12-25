## 1. Dominio

- [x] 1.1 Funzione pura `recalculateRemaining` in `domain` (calcolo all'indietro di prima/dopo, nuovo delta, controllo 0..valore su tutta la catena successiva, esiti `Ok`/`BelowZero`/`AboveValue`) con test: modifica intermedia, ultima, eliminazione, delta zero, sotto zero, oltre il valore, movimenti con stessa data

## 2. Dati

- [x] 2.1 `VoucherMovementDao`: lettura sincrona dei movimenti di un buono nell'ordine dello storico, `updateAmount(id, cents)`, `deleteById(id)` (schema invariato: verificare che `app/schemas/.../2.json` non cambi)
- [x] 2.2 `VoucherRepository`: `editRemainingMovement(movementId, remainingAfterCents)` e `deleteRemainingMovement(movementId)` in `withTransaction`, modifica solo per RECEIPT/MANUAL, eliminazione anche per EXHAUSTED, eliminazione se il delta diventa zero; esiti `Saved`/`NotFound`/`OutOfRange`; aggiornare `FakeVoucherRepository`
- [x] 2.3 Test Robolectric del repository: ricalcolo, rifiuto senza modifiche, tipi non modificabili, consumo (`observeDecreases`) aggiornato

## 3. Conferma dell'aumento

- [x] 3.1 `VoucherDetailViewModel`: stato `pendingIncrease`, conferma/annulla; test
- [x] 3.2 `IncreaseConfirmDialog` in `ui/common`, mostrato da `ChooseScreens`: AlertDialog "Il residuo aumenta di X €: confermi?"
- [x] 3.3 `ReceiptViewModel`/`ReceiptScreen`: stessa conferma; test con riconoscitore finto
- [x] 3.4 `VoucherFormViewModel`/`VoucherFormScreen`: stessa conferma quando la modifica del buono aumenta il residuo; test

## 4. Correzione dallo storico

- [x] 4.1 `VoucherDetailViewModel`: azioni modifica/elimina movimento con anteprima del residuo ed errori; test
- [x] 4.2 `VoucherDetailScreen`: righe modificabili cliccabili (anche in "Mostra tutti"), scelta Modifica/Elimina, dialog di modifica con anteprima, conferma di eliminazione; nessun PIN
- [x] 4.3 Stringhe in `res/values/strings.xml`

## 5. Verifica

- [x] 5.1 `./gradlew lintDebug testDebugUnitTest assembleDebug`
- [ ] 5.2 Emulatore con buoni inventati: aumento confermato/annullato, modifica intermedia, eliminazione, consumo aggiornato
