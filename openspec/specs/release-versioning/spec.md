# release-versioning Specification

## Purpose

Definisce come si assegna e si traccia la versione dell'app, così che ogni rilascio su `main` abbia un numero semantico univoco, un `versionCode` crescente accettato da Google Play e un tag git che lo identifica.

## Requirements

### Requirement: Fonte unica della versione
La versione dell'app MUST essere definita in un solo punto del repository, nel formato semantico `X.Y.Z`. Il `versionName` dell'app MUST coincidere con quel valore.

#### Scenario: Lettura della versione
- **WHEN** la versione nel repository è `1.2.0`
- **THEN** l'APK prodotto ha `versionName` uguale a `1.2.0`

### Requirement: versionCode derivato
Il `versionCode` MUST essere calcolato dalla versione come `X * 10000 + Y * 100 + Z`, con `Y` e `Z` compresi tra 0 e 99. Una versione fuori da questi limiti MUST far fallire la build.

#### Scenario: Calcolo del versionCode
- **WHEN** la versione è `1.2.3`
- **THEN** il `versionCode` è `10203`

#### Scenario: Versione non valida
- **WHEN** la versione è `1.100.0` oppure non è nel formato `X.Y.Z`
- **THEN** la build fallisce con un messaggio che indica il formato atteso

### Requirement: Incremento semantico
Un ramo `release/X.Y.Z` MUST aumentare la parte major o minor rispetto all'ultima versione rilasciata. Un ramo `hotfix/X.Y.Z` MUST aumentare solo la parte patch.

#### Scenario: Release minor
- **WHEN** l'ultima versione rilasciata è `1.2.1` e si prepara un rilascio con nuove funzionalità
- **THEN** il ramo si chiama `release/1.3.0`

#### Scenario: Hotfix
- **WHEN** l'ultima versione rilasciata è `1.3.0` e serve una correzione urgente
- **THEN** il ramo si chiama `hotfix/1.3.1`

### Requirement: Coerenza tra ramo e versione
In una pull request da `release/X.Y.Z` o `hotfix/X.Y.Z` verso `main`, la versione nel repository MUST essere uguale a `X.Y.Z`, altrimenti i controlli MUST fallire.

#### Scenario: Versione non aggiornata
- **WHEN** si apre una pull request da `release/1.3.0` verso `main` e la versione nel repository è ancora `1.2.1`
- **THEN** i controlli falliscono e indicano la versione attesa

### Requirement: Tag di rilascio
Ogni merge su `main` di un ramo `release/*` o `hotfix/*` MUST creare automaticamente il tag annotato `vX.Y.Z` sul commit risultante. Se il tag esiste già MUST non essere sovrascritto e l'operazione MUST segnalare l'errore.

#### Scenario: Rilascio completato
- **WHEN** la pull request da `release/1.3.0` verso `main` viene unita
- **THEN** sul remoto esiste il tag `v1.3.0` che punta al commit di merge su `main`

#### Scenario: Tag già esistente
- **WHEN** viene unita su `main` una versione il cui tag esiste già
- **THEN** il tag esistente resta invariato e l'esecuzione automatica risulta fallita
