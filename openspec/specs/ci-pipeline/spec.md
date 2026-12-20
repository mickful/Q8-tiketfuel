# ci-pipeline Specification

## Purpose

Definisce i controlli automatici che verificano ogni modifica diretta ai rami protetti, in modo che su `develop` e `main` arrivi solo codice che compila, supera lint e test e rispetta le convenzioni del flusso.

## Requirements

### Requirement: Controlli su ogni pull request
Ogni pull request con destinazione `develop` o `main` MUST avviare automaticamente i controlli, sia all'apertura sia a ogni nuovo push sul ramo di origine.

#### Scenario: Apertura della pull request
- **WHEN** si apre una pull request da `feature/barcode-buono` verso `develop`
- **THEN** i controlli partono senza azioni manuali e il loro esito compare nella pull request

#### Scenario: Nuovo push sul ramo
- **WHEN** si aggiunge un commit a un ramo con una pull request aperta
- **THEN** i controlli vengono rieseguiti sull'ultimo commit

### Requirement: Verifica delle convenzioni
I controlli MUST includere la verifica del nome del ramo di origine, della combinazione origine/destinazione e del titolo della pull request, secondo le regole della capacità `git-branching-workflow`.

#### Scenario: Convenzione violata
- **WHEN** il titolo della pull request non rispetta Conventional Commits
- **THEN** il controllo sulle convenzioni fallisce con un messaggio che indica la regola violata

### Requirement: Verifica dell'app
I controlli MUST eseguire lint, unit test e build debug dell'app. Il fallimento di uno di questi MUST far fallire il controllo.

#### Scenario: Test fallito
- **WHEN** una pull request introduce un unit test che fallisce
- **THEN** il controllo di build fallisce e il report del test è consultabile dalla pull request

#### Scenario: Tutto superato
- **WHEN** lint, unit test e build debug riescono
- **THEN** il controllo di build è superato

### Requirement: Controlli obbligatori per il merge
I controlli sulle convenzioni e sulla build MUST essere obbligatori per unire una pull request verso `develop` o `main`.

#### Scenario: Build fallita
- **WHEN** il controllo di build di una pull request verso `main` è fallito
- **THEN** la pull request non può essere unita

### Requirement: Verifica dei rami protetti dopo il merge
Ogni push su `develop` o `main` MUST rieseguire la verifica dell'app, in modo che lo stato dei rami protetti sia sempre visibile.

#### Scenario: Merge su develop
- **WHEN** una pull request viene unita in `develop`
- **THEN** la verifica dell'app viene eseguita sul nuovo commit di `develop`

### Requirement: Nessun segreto nei controlli delle pull request
I controlli eseguiti sulle pull request MUST funzionare senza chiavi di firma o credenziali di servizi Google.

#### Scenario: Build senza segreti
- **WHEN** i controlli girano su una pull request
- **THEN** producono un APK debug senza accedere a keystore o chiavi API
