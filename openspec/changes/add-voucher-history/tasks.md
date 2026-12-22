# Tasks

Regola per tutti i gruppi: solo PIN, buoni e ricevute inventati in test, anteprime e prove manuali. Nessun log. Verifiche manuali solo sull'emulatore `emulator-5554`, mai sul telefono.

## 1. Database e migrazione

- [x] 1.1 Creare in `data/db` `VoucherMovement` (enum `MovementKind`, `MovementField`, FK `ON DELETE CASCADE`, indice su `voucherId`, nessuna colonna testo libero) con i converter e `VoucherMovementDao` (`insert`, `observeForVoucher` ordinato più recente in alto); verificare con `assembleDebug`
- [x] 1.2 Portare `TiketfuelDatabase` alla versione 2 con `MIGRATION_1_2` (solo `CREATE TABLE` e `CREATE INDEX`, SQL uguale a `2.json`) registrata in `AppContainer`, senza migrazione distruttiva; verificare che la build esporti `app/schemas/.../2.json` e committarlo
- [x] 1.3 Aggiungere `room-testing` (versione di Room) al catalogo e ai test, gli schemi agli asset dei test, e il test Robolectric `MigrationTest` con `MigrationTestHelper` (DB v1 con due buoni inventati, migrazione validata, buoni identici, storico vuoto, cascata dopo la migrazione); verificare con `./gradlew :app:testDebugUnitTest --tests "com.example.tiketfuel.data.db.MigrationTest"`

## 2. Repository transazionale

- [x] 2.1 Rendere transazionali in `RoomVoucherRepository` (`withTransaction`) `insert` (movimento "Aggiunto", data = acquisto o oggi), `updateRemaining` con origine `RECEIPT`/`MANUAL` (differenza, nessun movimento se zero) e `update` (movimenti "Modificato" per valore/scadenza con vecchio e nuovo, "A mano" se il residuo cambia, nulla per PIN/S/N/acquisto); aggiungere `observeMovements`; aggiornare `FakeVoucherRepository`; verificare con test Robolectric del repository per ogni scenario di `voucher-history` (incluso PIN duplicato e `NotFound` senza movimenti, cascata all'eliminazione)
- [x] 2.2 Passare l'origine corretta da `VoucherDetailViewModel` (`MANUAL`) e `ReceiptViewModel` (`RECEIPT`) e verificare che `VoucherFormViewModel` e `ScanViewModel` passino dal repository; verificare con i test JVM dei ViewModel esistenti aggiornati e `testDebugUnitTest`
- [x] 2.3 Verificare con un test che nessun movimento contenga il PIN (nessun campo testo; `toString()` del movimento senza cifre del PIN) e con una ricerca nel codice che non ci siano log

## 3. Sezione Utilizzi

- [x] 3.1 Esporre i movimenti nello stato di `VoucherDetailViewModel`; verificare con test JVM (ordine, aggiornamento dopo un nuovo residuo, lista vuota)
- [x] 3.2 Aggiungere in `VoucherDetailScreen` la sezione "Utilizzi" sotto la card (data breve, etichette "Aggiunto"/"Da ricevuta"/"A mano"/"Modificato", importo con segno via `Money`, messaggio "Nessun movimento registrato", ultimi 5 movimenti con "Mostra tutti", righe "Modificato" con vecchio → nuovo), stringhe in `strings.xml`, colori e testi solo dal tema; `@Preview` chiara e scura con movimenti inventati e vuota; verificare con `assembleDebug` e ricerca di colori/dimensioni fissi
- [x] 3.3 Verificare sull'emulatore `emulator-5554`: installazione sopra la versione con schema 1 e buoni inventati (buoni conservati, "Nessun movimento registrato"), aggiunta, residuo a mano e da ricevuta, modifica di scadenza e valore, eliminazione, modalità chiara e scura

## 4. Chiusura

- [x] 4.1 Aggiornare `CLAUDE.md` (schema 2 con `voucher_movements` e `MIGRATION_1_2`, movimenti scritti solo dal repository in transazione, sezione "Utilizzi")
- [x] 4.2 Eseguire `./gradlew lintDebug testDebugUnitTest assembleDebug` e verificare `BUILD SUCCESSFUL`

## Workflow follow-up

- Push del branch, PR con titolo `feat(history): storico degli utilizzi dei buoni`, merge in `develop`, poi archiviazione della change.
