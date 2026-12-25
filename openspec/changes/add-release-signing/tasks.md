# Tasks

## 1. Build di release

- [x] 1.1 `signingConfig` `release` da variabili `SIGNING_*` in `app/build.gradle.kts`; configurazione parziale in errore
- [x] 1.2 Attivare R8 e la riduzione delle risorse; regole aggiuntive solo se servono
- [x] 1.3 Controllare che `.gitignore` escluda `*.jks` e `*.keystore`

## 2. Pipeline

- [x] 2.1 Job `release-apk` e `github-release` in `.github/workflows/release-tag.yml`, con permessi minimi e segreti solo via `env:`

## 3. Documentazione

- [x] 3.1 `CONTRIBUTING.md` (segreti, APK, errori, build locale) e `CLAUDE.md`

## 4. Verifica

- [x] 4.1 Con un keystore usa e getta fuori dal repository, `./gradlew assembleRelease` produce un APK che `apksigner verify` accetta; senza variabili l'APK è non firmato, con una sola la build fallisce
- [x] 4.2 `./gradlew lintDebug testDebugUnitTest assembleDebug` termina con `BUILD SUCCESSFUL`
- [x] 4.3 `openspec validate add-release-signing` riesce

## Workflow follow-up

- Creare i quattro segreti su GitHub prima del primo rilascio.
- Provare su un dispositivo l'APK della prima release e controllare la GitHub Release.
- Archiviare la change dopo il primo rilascio riuscito.
