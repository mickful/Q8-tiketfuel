# Tasks

Regola per tutti i gruppi: solo PIN e buoni inventati in test, anteprime e prove manuali. Nessun dato reale nel repository.

## 1. Dipendenze e verifica di Robolectric

- [ ] 1.1 Aggiungere al catalogo e ad `app/build.gradle.kts` Navigation Compose, e per i test Robolectric, `androidx.test:core` e `kotlinx-coroutines-test`, con versioni compatibili con AGP 8.7.3, Kotlin 2.0.21 e la BOM Compose attuale; abilitare `testOptions.unitTests.isIncludeAndroidResources`. Verificare che `./gradlew lintDebug testDebugUnitTest assembleDebug` termini con `BUILD SUCCESSFUL`
- [ ] 1.2 Scrivere un test Robolectric che apre `TiketfuelDatabase` in memoria, inserisce e rilegge un buono inventato; verificare che passi con `./gradlew :app:testDebugUnitTest`. Se Robolectric non funziona con Room, fermarsi e applicare il piano alternativo del design (rischio 1) dopo averlo segnalato all'utente

## 2. Dominio

- [ ] 2.1 Creare `domain/VoucherPin`: normalizzazione (spazi e trattini ignorati), validazione di esattamente 12 cifre con errori distinti per lunghezza e caratteri non numerici, formato `1234 5678 9012`, maschera `•••• •••• 9012`, `toString()` mascherato; verificare con unit test che coprono gli scenari del requisito "Formato del PIN" e "PIN mascherato"
- [ ] 2.2 Creare `domain/Money`: centesimi `Long`, parsing di `32,40`, `32,4`, `32` e formattazione con due decimali e virgola; rifiuto di valori negativi e non numerici; verificare con unit test
- [ ] 2.3 Creare `domain/VoucherStatus` con `statusOf(voucher, today)`, l'ordinamento dell'elenco e il totale del credito utilizzabile; verificare con unit test tutti gli scenari dei requisiti "Stato del buono", "Elenco dei buoni" (ordinamento) e "Totale del credito utilizzabile", compreso l'ultimo giorno di validità

## 3. Database e repository

- [ ] 3.1 Riscrivere `Voucher` restando alla versione 1 dello schema: `expiresOn: LocalDate`, `serialNumber: String?`, `purchasedOn: LocalDate?`, `TypeConverter` per `LocalDate` come giorno epoch, `toString()` con PIN mascherato; verificare con un test che `voucher.toString()` non contenga il PIN
- [ ] 3.2 Estendere `VoucherDao` con `observeById`, `findByCode`, aggiornamento del residuo ed eliminazione per id; `TiketfuelDatabase` resta alla versione 1 senza migrazioni (decisione 2 del design); verificare che la build rigeneri `app/schemas/.../1.json` con le colonne `expiresOn`, `serialNumber` e `purchasedOn` e che non esista un `2.json`
- [ ] 3.3 Scrivere i test Robolectric del database: vincolo univoco su `code`, conversione delle date avanti e indietro, campi facoltativi vuoti; verificare che passino con `./gradlew :app:testDebugUnitTest`
- [ ] 3.4 Creare `VoucherRepository` con risultati espliciti (`Saved`, `Duplicate`) per inserimento e modifica, e `AppContainer` in `TiketfuelApplication`; verificare con test Robolectric che un PIN duplicato dia `Duplicate`, sia inserendo sia modificando

## 4. Navigazione

- [ ] 4.1 Trasformare `MainActivity` nell'host di Navigation Compose con le rotte `list`, `add`, `edit/{id}`, `detail/{id}`, `code/{id}`; eliminare `ui/HomeScreen.kt`; spostare i testi in `strings.xml`; verificare che l'app si avvii sull'elenco con `./gradlew installDebug` e un avvio sul dispositivo

## 5. Elenco dei buoni

- [ ] 5.1 Creare `VoucherListViewModel` che combina i buoni del repository con la data di oggi (ricalcolata alla ripresa dell'app) e produce elementi già ordinati con stato, PIN mascherato e totale; verificare con test JVM e repository finto: ordinamento, totale ed elenco vuoto
- [ ] 5.2 Creare la schermata dell'elenco: per ogni buono PIN mascherato, residuo/valore, scadenza e stato (in evidenza "in scadenza"), totale in alto, invito ad aggiungere con archivio vuoto, pulsante "+"; verificare con un'anteprima Compose a dati inventati e sul dispositivo

## 6. Inserimento e modifica

- [ ] 6.1 Creare `VoucherFormViewModel` per inserimento e modifica: validazione per campo con le funzioni di dominio, residuo iniziale uguale al valore, errore "buono già presente" sul `Duplicate`, ricalcolo dello stato dopo la modifica; verificare con test JVM gli scenari dei requisiti "Dati di un buono", "Formato del PIN", "PIN univoco", "Valore e credito residuo" e "Modifica di un buono"
- [ ] 6.2 Creare la schermata del form: PIN con tastiera numerica e raggruppamento 4-4-4, valore in euro, scadenza e data d'acquisto con DatePicker di Material 3, S/N facoltativo, errori sotto i campi, salvataggio solo con dati validi; verificare sul dispositivo inserendo un buono valido, uno con 11 cifre e un duplicato

## 7. Dettaglio, residuo ed eliminazione

- [ ] 7.1 Creare `VoucherDetailViewModel` con aggiornamento del residuo (0 – valore) ed eliminazione; verificare con test JVM gli scenari dei requisiti "Aggiornamento del residuo" ed "Eliminazione con conferma"
- [ ] 7.2 Creare la schermata di dettaglio: PIN mascherato, residuo, valore, scadenza, stato, S/N e data d'acquisto se presenti; azioni "Mostra il codice", "Aggiorna residuo", "Modifica", "Elimina" con finestra di conferma che mostra PIN mascherato e residuo; verificare sul dispositivo che annullando l'eliminazione il buono resti

## 8. Schermata del codice e barcode

- [ ] 8.1 Creare il generatore di barcode Code 128 da `zxing-core` (`BitMatrix` → `ImageBitmap` con zona di rispetto); verificare con un test JVM di andata e ritorno che `Code128Reader` decodifichi esattamente il PIN inventato
- [ ] 8.2 Creare la schermata `code/{id}`: PIN in chiaro grande `1234 5678 9012`, barcode sotto con l'indicazione "sperimentale, il PIN si può sempre digitare"; `DisposableEffect` che imposta e toglie `FLAG_SECURE` e `keepScreenOn`; verificare sul dispositivo che lo screenshot venga bloccato, che l'anteprima nelle recenti non mostri il PIN, che lo schermo non si spenga, che tornando indietro e riaprendo il PIN sia di nuovo mascherato, e che un'app scanner sul telefono legga il barcode

## 9. Protezione dei dati

- [ ] 9.1 Aggiungere `dataExtractionRules` (cloud-backup escluso, device-transfer consentito) mantenendo `allowBackup="false"`; verificare che lint non segnali più l'assenza delle regole e che `./gradlew lintDebug` abbia 0 errori
- [ ] 9.2 Verificare con una ricerca nel codice che nessuna chiamata a `Log`, `println` o simili riceva un PIN o un `Voucher`; poi, sul dispositivo, inserire, modificare e visualizzare un buono inventato e controllare con `adb logcat` che il PIN non compaia

## 10. Documentazione e integrazione

- [ ] 10.1 Aggiornare `CLAUDE.md` (sezione Layout e stato) con i nuovi package `domain`, repository, navigazione e la regola dei soli dati inventati nei test; verificare che i nomi citati esistano nel codice
- [ ] 10.2 Eseguire `./gradlew lintDebug testDebugUnitTest assembleDebug` e lo script `scripts/ci/test-check-conventions.sh`; verificare che entrambi terminino senza errori e che `git status` non contenga file con dati reali
- [ ] 10.3 Inviare il ramo `feature/voucher-wallet` e far aprire all'utente la PR verso `develop` con titolo `feat(wallet): archivio dei buoni e visualizzazione del codice`; verificare che `conventions` e `build` siano verdi prima del merge con squash

## Workflow follow-up

- Archiviare la change con `openspec archive add-voucher-wallet` dopo il merge, su un ramo `feature/*` con PR verso `develop`.
- Provare il barcode alla colonnina Q8 alla prima occasione e registrare l'esito, per decidere se togliere l'indicazione "sperimentale" o rimuovere il barcode.
