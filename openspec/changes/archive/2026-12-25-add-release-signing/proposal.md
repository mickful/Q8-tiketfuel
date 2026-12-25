# Proposal

## Why

Oggi il flusso di rilascio si ferma al tag `vX.Y.Z`: non esiste un APK firmato e installabile da distribuire. La chiave di firma è stata creata, quindi la pubblicazione può essere automatica.

## What Changes

- La build di release viene firmata con una chiave passata da variabili d'ambiente e ridotta con R8 (codice e risorse).
- Dopo il tag `vX.Y.Z`, GitHub Actions compila l'APK firmato e lo allega a una GitHub Release di nome `vX.Y.Z`. Si pubblica solo l'APK (nessun AAB, nessun Google Play).
- La chiave e le password stanno nei segreti di GitHub, mai nel repository.
- Documentazione in `CONTRIBUTING.md` e `CLAUDE.md`.

## Capabilities

### New Capabilities

- `release-signing`: produzione, firma e pubblicazione dell'APK di rilascio, e protezione della chiave.

### Modified Capabilities

Nessuna: tag, versione e controlli delle pull request restano invariati.

## Impact

- `app/build.gradle.kts`, `.github/workflows/release-tag.yml`, `CONTRIBUTING.md`, `CLAUDE.md`.
- Quattro segreti da creare nel repository: `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`.
- Dipende dalla change `rename-package`: il primo APK distribuito deve avere già l'`applicationId` definitivo.
