## 1. Modulo del buono

- [x] 1.1 `VoucherFormViewModel`: `pinVisible`, testo del campo mascherato, modifiche al PIN ignorate da nascosto, PIN visibile in caso di errore; test
- [x] 1.2 `VoucherFormScreen`: `SecureWindow()`, campo PIN mascherato in sola lettura con "Mostra"/"Nascondi"; stringhe
- [x] 1.3 `SecureWindow`: conteggio per finestra; test

## 2. Permessi e dipendenze

- [x] 2.1 Manifest: rimuovere `INTERNET` e `ACCESS_NETWORK_STATE` (`tools:node="remove"`) e `POST_NOTIFICATIONS`; test sul manifest unito
- [x] 2.2 Togliere `play-services-auth` da build e version catalog
- [x] 2.3 `VERSION_NAME=0.3.1`, `CLAUDE.md`

## 3. Verifica

- [x] 3.1 `./gradlew lintDebug testDebugUnitTest assembleDebug`, `assembleRelease` e permessi dell'APK con `aapt`
- [ ] 3.2 Emulatore con buoni inventati: screenshot bloccato nel modulo, "Mostra"/"Nascondi" e salvataggio in modifica, OCR da foto, immagine e PDF anche con l'APK release, nessun arresto
