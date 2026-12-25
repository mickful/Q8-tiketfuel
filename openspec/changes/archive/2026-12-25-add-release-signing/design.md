# Design

## Context

`release-tag.yml` crea il tag su ogni push di `main` usando `GITHUB_TOKEN`. Il repository è pubblico. La build di release non ha `signingConfig` e ha R8 spento.

## Goals / Non-Goals

**Goals:** APK firmato allegato alla GitHub Release di ogni rilascio; segreti esposti al minimo.

**Non-Goals:** Google Play, AAB, APK divisi per architettura, rilasci di prova o pre-release.

## Decisions

### 1. Job aggiuntivi nello stesso workflow del tag
Un tag inviato con `GITHUB_TOKEN` non avvia workflow `on: push: tags`, quindi build e pubblicazione sono job di `release-tag.yml` legati con `needs`. Si eseguono solo se il tag è stato creato e, in caso di errore, si possono rieseguire da soli ("Re-run failed jobs").

Alternative scartate: `workflow_run` (gira sul codice del ramo predefinito, va ricostruito il tag e il collegamento tra le due esecuzioni è meno evidente); un token personale per inviare il tag (un segreto in più, con permessi ampi).

### 2. Tre job con permessi separati
- `release-tag`: `contents: write`, crea il tag e ne espone il nome.
- `release-apk`: `contents: read`, unico job che legge i segreti; decodifica il keystore in `$RUNNER_TEMP`, compila, verifica la firma con `apksigner`, cancella il keystore anche in caso di errore.
- `github-release`: `contents: write`, senza segreti di firma e senza eseguire codice del repository; crea la release con `gh`.

I segreti arrivano agli script solo tramite `env:`. Azioni solo ufficiali (`actions/*`, `gradle/*`).

### 3. Firma da variabili d'ambiente
`signingConfig` `release` esiste solo se ci sono tutte e quattro le variabili `SIGNING_*`. Nessuna variabile: APK non firmato, così build locali e CI non cambiano. Solo alcune: la build fallisce e le elenca. Il workflow controlla inoltre che i segreti non siano vuoti, perché un APK non firmato non deve mai arrivare in una release.

### 4. R8 con riduzione delle risorse
`isMinifyEnabled` e `isShrinkResources` attivi. Room, ML Kit, DataStore e Play Services portano regole proprie; in `proguard-rules.pro` restano quelle per PdfBox. Non servono regole nuove.

## Risks / Trade-offs

- [R8 rompe qualcosa che i test non vedono, perché girano senza R8] → Provare l'APK di release su un dispositivo (OCR da foto e PDF, barcode, impostazioni, database) prima di distribuirlo.
- [Chiave persa: l'app installata non si può più aggiornare] → Copia sicura del keystore e delle password fuori dal repository.
- [APK grande, circa 50 MB, per le librerie native di ML Kit di quattro architetture] → Accettato: un solo file da distribuire.
- [Tag creato ma APK fallito] → "Re-run failed jobs"; se serve cambiare il codice, hotfix.

## Migration Plan

1. Creare i quattro segreti.
2. Unire `rename-package` e poi questa change in `develop`.
3. Il primo APK firmato esce con la release successiva (`v0.1.0` esiste già).

**Rollback:** ripristinare il workflow precedente; le release pubblicate restano.
