# Proposal

## Why

Il package `com.example.tiketfuel` è un segnaposto: Google Play rifiuta `com.example.*` e l'`applicationId` non si può più cambiare senza che l'app risulti un'altra. Va fissato prima del primo rilascio firmato.

## What Changes

- **BREAKING** `namespace`, `applicationId` e package Kotlin passano da `com.example.tiketfuel` a `com.tollot.tiketfuel`.
- Sorgenti e test spostati nelle cartelle del nuovo package; schemi Room spostati nella cartella con il nuovo nome del database, senza modificarne il contenuto.
- `CLAUDE.md` aggiornato.

## Capabilities

### New Capabilities

Nessuna.

### Modified Capabilities

Nessuna: nessuna spec cita il package e il comportamento non cambia (`skip_specs`).

## Impact

- Tutti i file sotto `app/src`, `app/build.gradle.kts`, `app/schemas/`, `CLAUDE.md`.
- Chi ha installata una build precedente la vede come un'app diversa: la nuova si installa accanto e non ne legge i dati. Non ci sono rilasci distribuiti, quindi non serve una migrazione.
