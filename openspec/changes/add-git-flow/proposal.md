# Proposal

## Why

Il repository `mickful/Q8-tiketfuel` ha oggi un solo commit su `main` (il README), mentre lo scheletro Android e OpenSpec sono file non tracciati. Non esistono regole su come rami, commit, controlli e rilasci devono funzionare. Conviene fissarle adesso, prima che inizi lo sviluppo delle funzionalità (OCR, buoni, promemoria), così ogni modifica successiva segue lo stesso percorso dal primo giorno.

## What Changes

- Adozione del modello Git Flow classico: `main` contiene solo rilasci, `develop` è il ramo di integrazione, il lavoro avviene su rami `feature/*`, `release/*` e `hotfix/*` con regole di origine e destinazione definite.
- Convenzioni di nome per i rami, formato Conventional Commits per i messaggi e per i titoli delle pull request, template per le pull request.
- Protezione dei rami `main` e `develop` su GitHub: nessun push diretto, nessun force push, merge solo tramite pull request con i controlli CI superati.
- Pipeline GitHub Actions che, su ogni pull request verso `develop` o `main`, verifica nome del ramo e titolo della PR, poi esegue lint, unit test e build debug dell'app.
- Versionamento semantico: la versione dell'app (`versionName`, `versionCode`) è definita in un solo punto, aggiornata nei rami `release/*` e `hotfix/*`, e ogni merge su `main` produce un tag `vX.Y.Z`.
- Avvio del flusso: primo commit dello scheletro su `main`, creazione di `develop`, generazione e commit del Gradle wrapper (prerequisito della CI).
- Documentazione del flusso in `CONTRIBUTING.md`, correzione del `README.md` (oggi contiene le virgolette letterali) e regole per Claude in `CLAUDE.md`.

## Capabilities

### New Capabilities
- `git-branching-workflow`: modello dei rami, regole di origine e merge, protezione di `main` e `develop`, convenzioni di nome dei rami, dei commit e delle pull request.
- `ci-pipeline`: controlli automatici eseguiti su pull request e push verso i rami protetti, e il loro ruolo come condizione di merge.
- `release-versioning`: fonte unica della versione dell'app, regole di incremento semantico, calcolo del `versionCode` e creazione dei tag di rilascio.

### Modified Capabilities

Nessuna: non esistono spec nel progetto.

## Impact

- **Repository GitHub:** nuovo ramo `develop`, regole di protezione su `main` e `develop` (modifica delle impostazioni del repository), tag di rilascio.
- **Nuovi file:** `.github/workflows/` (CI e tag di rilascio), `.github/pull_request_template.md`, `CONTRIBUTING.md`, Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`).
- **File modificati:** `app/build.gradle.kts` e `gradle.properties` (versione), `README.md`, `CLAUDE.md`.
- **Dipendenze esterne:** GitHub Actions (runner Ubuntu con Android SDK). Il repository è pubblico su piano Free, quindi la protezione dei rami è disponibile senza costi.
- **Prerequisito:** la CI compila l'app per la prima volta: le versioni nel catalogo non sono mai state verificate con una build e potrebbero richiedere correzioni.
