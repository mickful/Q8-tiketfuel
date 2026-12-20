# git-branching-workflow Specification

## Purpose

Definisce come il codice del progetto si muove tra i rami del repository: quali rami esistono, da dove nascono, dove confluiscono, come sono protetti e come si chiamano rami, commit e pull request.

## Requirements

### Requirement: Rami permanenti
Il repository MUST avere due rami permanenti: `main`, che contiene solo codice rilasciato, e `develop`, che contiene il lavoro integrato in attesa del prossimo rilascio. Nessuno dei due MUST essere eliminato.

#### Scenario: Stato iniziale del repository
- **WHEN** il flusso è attivo
- **THEN** sul remoto esistono i rami `main` e `develop`, e `develop` contiene tutta la storia di `main`

### Requirement: Rami feature
Ogni nuova funzionalità o correzione non urgente MUST essere sviluppata su un ramo `feature/<descrizione>` creato da `develop` e MUST rientrare in `develop` tramite pull request.

#### Scenario: Nuova funzionalità
- **WHEN** uno sviluppatore inizia a lavorare sull'OCR dei buoni
- **THEN** crea `feature/ocr-buoni` da `develop` e apre la pull request verso `develop`

#### Scenario: Pull request feature verso main
- **WHEN** una pull request da un ramo `feature/*` ha come destinazione `main`
- **THEN** i controlli della pull request falliscono e il merge non è possibile

### Requirement: Rami release
La preparazione di un rilascio MUST avvenire su un ramo `release/X.Y.Z` creato da `develop`. Il ramo SHALL accettare solo correzioni e l'aggiornamento della versione, MUST rientrare in `main` tramite pull request e, dopo il rilascio, le sue modifiche MUST rientrare in `develop`.

#### Scenario: Chiusura di un rilascio
- **WHEN** la pull request da `release/1.2.0` verso `main` viene unita
- **THEN** `main` contiene la versione 1.2.0 e le stesse modifiche vengono riportate in `develop` tramite pull request

### Requirement: Rami hotfix
Una correzione urgente di una versione rilasciata MUST avvenire su un ramo `hotfix/X.Y.Z` creato da `main`, MUST rientrare in `main` tramite pull request e le sue modifiche MUST rientrare anche in `develop`.

#### Scenario: Correzione urgente
- **WHEN** in produzione c'è la versione 1.2.0 e serve una correzione urgente
- **THEN** si crea `hotfix/1.2.1` da `main`, lo si unisce a `main`, e la correzione arriva anche su `develop`

### Requirement: Rami protetti
I rami `main` e `develop` MUST rifiutare push diretti, force push ed eliminazione. Una modifica SHALL entrarvi solo tramite pull request i cui controlli CI obbligatori sono superati.

#### Scenario: Push diretto rifiutato
- **WHEN** uno sviluppatore esegue `git push` direttamente su `develop`
- **THEN** GitHub rifiuta il push

#### Scenario: Controlli falliti
- **WHEN** una pull request verso `develop` ha un controllo CI obbligatorio fallito
- **THEN** il pulsante di merge non è disponibile

#### Scenario: Sviluppatore singolo
- **WHEN** l'autore della pull request è l'unico sviluppatore e i controlli sono superati
- **THEN** può unire la propria pull request senza l'approvazione di un'altra persona

### Requirement: Nomi dei rami
I rami di lavoro MUST seguire i formati `feature/<slug>`, `release/X.Y.Z` o `hotfix/X.Y.Z`, dove `<slug>` usa solo lettere minuscole, cifre e trattini e `X.Y.Z` è una versione semantica. Una pull request verso un ramo protetto da un ramo con nome non conforme MUST far fallire i controlli.

#### Scenario: Nome valido
- **WHEN** si apre una pull request da `feature/barcode-buono` verso `develop`
- **THEN** il controllo sul nome del ramo è superato

#### Scenario: Nome non valido
- **WHEN** si apre una pull request da `Feature/Barcode_Buono` verso `develop`
- **THEN** il controllo sul nome del ramo fallisce e indica il formato atteso

### Requirement: Combinazioni ammesse di rami
Una pull request MUST far fallire i controlli se la coppia origine/destinazione non è tra queste: `feature/*` → `develop`, `release/*` → `main`, `hotfix/*` → `main`, e verso `develop` il rientro da `release/*`, `hotfix/*` o `main`.

#### Scenario: Release verso develop
- **WHEN** si apre una pull request da `release/1.2.0` verso `develop` per riportare le correzioni
- **THEN** il controllo sulla combinazione di rami è superato

#### Scenario: Hotfix verso develop dopo il rilascio
- **WHEN** si apre una pull request da `hotfix/1.2.1` verso `develop`
- **THEN** il controllo sulla combinazione di rami è superato

### Requirement: Titoli delle pull request
Il titolo di ogni pull request verso un ramo protetto MUST seguire il formato Conventional Commits `<tipo>(<ambito opzionale>): <descrizione>`, con tipo tra `feat`, `fix`, `docs`, `refactor`, `test`, `build`, `ci`, `chore`, `perf`, `revert`. Un titolo non conforme MUST far fallire i controlli.

#### Scenario: Titolo valido
- **WHEN** il titolo della pull request è `feat(ocr): lettura del codice dal buono`
- **THEN** il controllo sul titolo è superato

#### Scenario: Titolo non valido
- **WHEN** il titolo della pull request è `aggiunto OCR`
- **THEN** il controllo sul titolo fallisce e indica il formato atteso

#### Scenario: Titolo corretto dopo l'errore
- **WHEN** l'autore modifica il titolo rendendolo conforme
- **THEN** il controllo viene rieseguito e risulta superato

### Requirement: Template delle pull request
Ogni nuova pull request MUST essere precompilata con un template che chiede cosa cambia, come è stato verificato e quale change OpenSpec realizza, se ne esiste una.

#### Scenario: Apertura di una pull request
- **WHEN** uno sviluppatore apre una pull request su GitHub
- **THEN** la descrizione contiene già le sezioni del template
