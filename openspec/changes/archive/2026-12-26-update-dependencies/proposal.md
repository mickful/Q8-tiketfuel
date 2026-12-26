# Proposal

## Why

Strumenti e librerie sono fermi alla fine del 2024 (AGP 8.7.3, Kotlin 2.0.21, Compose 1.7) e pdfbox-android porta con sé Bouncy Castle 1.72, che ha CVE note. Aggiornare ora evita che il distacco cresca e chiude quelle segnalazioni.

## What Changes

- Gradle 9.9.4 con `distributionSha256Sum`, AGP 9.5.3 con Kotlin integrato, Kotlin 2.5.0, KSP 2.3.16.
- Librerie AndroidX, coroutines, ZXing e librerie di test alle ultime versioni stabili utilizzabili (tabella in `design.md`).
- Bouncy Castle forzato a 1.87 con `constraints`.
- `compileSdk` da 35 a 37; `targetSdk` resta 35 e `minSdk` 26.
- Nuova regola R8 per i registrar di ML Kit, necessaria con AGP 9.
- CI: le immagini di Robolectric restano in cache e la cache di Gradle viene scritta anche dai push su `develop`, così le PR scaricano meno da Maven Central (due build fallite per errori di download).
- Due test adattati alle nuove librerie, senza cambiare ciò che verificano.

## Capabilities

### New Capabilities

Nessuna.

### Modified Capabilities

Nessuna: comportamento, aspetto, schema del database e permessi non cambiano (`skip_specs`).

## Impact

- `gradle/`, `gradlew`, `gradlew.bat`, `build.gradle.kts`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `CLAUDE.md`.
- Test `MigrationTest` e `SettingsRepositoryTest`.
- Chi compila deve avere la piattaforma Android 37.0 e i build-tools 36.0.0. Il JDK resta 17; in `.github/workflows/ci.yml` cambia solo la cache.
