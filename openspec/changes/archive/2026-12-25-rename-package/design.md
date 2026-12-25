# Design

## Context

Modulo unico `:app`. Il package compare nelle dichiarazioni, negli import, in `build.gradle.kts` e nella cartella degli schemi Room. Il manifest usa nomi relativi e `${applicationId}.fileprovider`, quindi non va modificato; l'authority del `FileProvider` è ricavata da `context.packageName`.

## Goals / Non-Goals

**Goals:** un solo nome (`com.tollot.tiketfuel`) per namespace, `applicationId` e package.

**Non-Goals:** migrazione dei dati dalle build di sviluppo; modifiche agli schemi o al database.

## Decisions

- **Spostamento con `git mv`**, così la storia dei file resta seguibile.
- **Schemi Room:** la cartella `app/schemas/<nome completo del database>/` è rinominata; `MigrationTest` trova così gli schemi 1 e 2. Il contenuto dei JSON non dipende dal package.

## Risks / Trade-offs

- [I dati di una build di sviluppo installata restano nell'app vecchia] → Reinserire i buoni nella nuova app, poi disinstallare la vecchia.
- [Conflitti con rami aperti che toccano `app/src/main/java`] → Unire la change quando non ci sono altri rami sul codice.
