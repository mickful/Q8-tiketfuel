# Tasks

## 1. Strumenti

- [x] 1.1 Wrapper a Gradle 9.9.4 con il task `wrapper` e `distributionSha256Sum`; jar verificato con il checksum ufficiale; `gradlew` resta eseguibile
- [x] 1.2 AGP 9.5.3 con Kotlin integrato, Kotlin 2.5.0, KSP 2.3.16, Room 2.8.5 (richiesta da KSP2)

## 2. Librerie

- [x] 2.1 AndroidX, `compileSdk` 37, Compose BOM 2026.09.00
- [x] 2.2 Coroutines, ZXing, librerie di test; Bouncy Castle 1.87 con `constraints`
- [x] 2.3 Adattare `MigrationTest` e `SettingsRepositoryTest`
- [x] 2.4 Regola R8 per i costruttori dei registrar di ML Kit
- [x] 2.5 Aggiornare `CLAUDE.md`
- [x] 2.6 Cache di Robolectric e di Gradle in `ci.yml`

## 3. Verifica

- [x] 3.1 `./gradlew lintDebug testDebugUnitTest assembleDebug`: 256 test, nessun fallito, nessun errore lint
- [x] 3.2 `./gradlew assembleRelease`: nessun permesso nuovo nell'APK, niente `INTERNET` né `ACCESS_NETWORK_STATE`
- [x] 3.3 `app/schemas` senza differenze (versione 2, stesso `identityHash`)
- [x] 3.4 Versioni risolte controllate con `:app:dependencies`
- [x] 3.5 Prova sull'emulatore con l'APK release: aggiornamento sopra la 0.3.0 con dati, OCR da foto e PDF, codice e codice a barre, form del PIN, tema e impostazioni
