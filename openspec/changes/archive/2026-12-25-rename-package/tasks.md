# Tasks

## 1. Rinomina

- [x] 1.1 Cambiare `namespace` e `applicationId` in `app/build.gradle.kts`; dichiarazioni e import in `app/src`; verificare che manifest e authority del `FileProvider` non richiedano modifiche
- [x] 1.2 Spostare con `git mv` sorgenti e test in `com/tollot/tiketfuel` e la cartella degli schemi Room, senza modificare i JSON
- [x] 1.3 Aggiornare `CLAUDE.md`

## 2. Verifica

- [x] 2.1 `./gradlew lintDebug testDebugUnitTest assembleDebug` termina con `BUILD SUCCESSFUL`
- [x] 2.2 `git grep com.example.tiketfuel` trova solo l'archivio OpenSpec e gli artefatti di questa change
