# Tasks

Le task segnate con **[GitHub]** modificano il repository remoto o le sue impostazioni: chiedere conferma all'utente prima di eseguirle.

## 1. Avvio del repository

- [x] 1.1 Creare `.gitattributes` con `gradlew` e `*.sh` → `eol=lf`, `*.bat` → `eol=crlf`, `*.jar` → `binary`; verificare con `git check-attr eol -- gradlew gradlew.bat` che riporti `lf` e `crlf`
- [x] 1.2 Correggere `README.md` (oggi contiene `"# Q8-tiketfuel"` con le virgolette) con il titolo `# Q8-tiketfuel` e una riga di descrizione dell'app; verificare che la prima riga del file sia esattamente `# Q8-tiketfuel`
- [x] 1.3 Fare un commit su `main` dello stato attuale (scheletro, `CLAUDE.md`, `openspec/`, `.gitattributes`, `README.md`) con messaggio `chore: scheletro iniziale del progetto`; verificare che `git status --short` sia vuoto e che `git ls-files local.properties .gradle` non restituisca nulla
- [x] 1.4 **[GitHub]** Fare push di `main`, poi creare `develop` da `main` e fare push; verificare con `git ls-remote --heads origin` che esistano `main` e `develop` sullo stesso commit
- [x] 1.5 Creare `feature/git-flow` da `develop`; verificare con `git branch --show-current`

## 2. Gradle wrapper e prima build

- [x] 2.1 Generare gli script e il jar del Gradle wrapper per la versione già impostata da Android Studio in `gradle-wrapper.properties` (8.14.5), verificando che sia compatibile con l'AGP del catalogo; verificare che esistano `gradlew`, `gradlew.bat` e `gradle/wrapper/gradle-wrapper.jar` e che `./gradlew --version` stampi la versione attesa
- [x] 2.2 Rendere eseguibile `gradlew` nell'indice con `git update-index --add --chmod=+x gradlew`; verificare che `git ls-files -s gradlew` mostri il modo `100755`
- [x] 2.3 Eseguire `./gradlew lintDebug testDebugUnitTest assembleDebug` e correggere eventuali errori di build o di versioni del catalogo; verificare che il comando termini con `BUILD SUCCESSFUL` e che l'APK esista in `app/build/outputs/apk/debug/`
- [x] 2.4 Aggiornare la sezione "Current state" di `CLAUDE.md` (wrapper presente, comandi verificati, versioni effettive); verificare che i comandi citati siano quelli eseguiti in 2.3

## 3. Versione dell'app

- [x] 3.1 Aggiungere `VERSION_NAME=0.1.0` a `gradle.properties` e in `app/build.gradle.kts` leggerlo, validare il formato `X.Y.Z` con `Y` e `Z` tra 0 e 99, e calcolare `versionCode = X*10000 + Y*100 + Z`; verificare con `./gradlew assembleDebug -PVERSION_NAME=1.2.3` e `apkanalyzer manifest version-code` sull'APK che il valore sia `10203` e il `versionName` sia `1.2.3`
- [x] 3.2 Verificare che `./gradlew assembleDebug -PVERSION_NAME=1.100.0` e `-PVERSION_NAME=1.2` falliscano con un messaggio che indica il formato atteso

## 4. Script di controllo delle convenzioni

- [x] 4.1 Scrivere `scripts/ci/check-conventions.sh`, che legge `HEAD_REF`, `BASE_REF` e `PR_TITLE` solo da variabili d'ambiente e verifica nome del ramo, combinazione origine/destinazione e titolo Conventional Commits, con un messaggio per ogni regola violata; verificare con i casi della 4.3
- [x] 4.2 Aggiungere allo script, per `release/*` e `hotfix/*` verso `main`, il confronto tra la versione del ramo e `VERSION_NAME` e il controllo dell'incremento semantico rispetto all'ultimo tag `v*` (nessun tag: qualsiasi versione è ammessa); verificare con i casi della 4.3
- [x] 4.3 Scrivere `scripts/ci/test-check-conventions.sh`, che esegue lo script su un repository git temporaneo con tag di prova e copre ogni scenario delle spec `git-branching-workflow` e `release-versioning` (nomi validi e non validi, combinazioni ammesse e no, titoli, versione non aggiornata, release minor, hotfix); verificare che termini con codice 0 in Git Bash
- [x] 4.4 Rendere eseguibili i due script con `git update-index --add --chmod=+x scripts/ci/*.sh`; verificare con `git ls-files -s scripts/ci` il modo `100755`

## 5. Workflow GitHub Actions

- [x] 5.1 Creare `.github/workflows/pr-conventions.yml` con il job `conventions`: trigger `pull_request` verso `develop`/`main` con `opened`, `synchronize`, `reopened` ed `edited`, `fetch-depth: 0`, `permissions: contents: read`; esegue prima `test-check-conventions.sh` e poi `check-conventions.sh`, passando titolo e rami solo tramite `env:`. Verificare con una ricerca che nessuna riga `run:` contenga `${{`
- [x] 5.2 Creare `.github/workflows/ci.yml` con il job `build`: trigger `pull_request` (senza `edited`) e `push` verso `develop`/`main`, `permissions: contents: read`, Temurin 17, `gradle/actions/setup-gradle`, comando `./gradlew lintDebug testDebugUnitTest assembleDebug`; carica i report se fallisce e l'APK debug se riesce. Verificare che il comando coincida con quello della 2.3
- [x] 5.3 Creare `.github/workflows/release-tag.yml`: su `push` verso `main`, legge `VERSION_NAME`, fallisce se il tag `vX.Y.Z` esiste già, altrimenti crea un tag annotato sul commit e lo invia, con `permissions: contents: write`. Verificare che non usi `--force` né cancellazioni di tag

## 6. Documentazione e template

- [x] 6.1 Creare `.github/pull_request_template.md` con le sezioni "Cosa cambia", "Come è stato verificato", "Change OpenSpec" e il promemoria sul metodo di merge (squash per `feature/*`, merge commit per `release/*`, `hotfix/*` e `main` → `develop`); verificare che il file esista in quel percorso
- [x] 6.2 Scrivere `CONTRIBUTING.md` con: modello dei rami e combinazioni ammesse, comandi git per ogni tipo di ramo, convenzioni di nomi e titoli, metodi di merge, gestione di `VERSION_NAME`, nomi dei controlli obbligatori da non rinominare, impostazioni del ruleset per ricrearlo; verificare che ogni requisito delle tre spec sia citato
- [x] 6.3 Aggiungere in `README.md` il link a `CONTRIBUTING.md`; verificare che il link sia relativo e il file esista
- [x] 6.4 Aggiungere a `CLAUDE.md` la sezione sul flusso git (decisione 9 del design) con rimando a `CONTRIBUTING.md`; verificare che citi i job `conventions` e `build` e il divieto di commit su `main`/`develop`

## 7. Pull request della change e impostazioni GitHub

- [x] 7.1 **[GitHub]** Fare push di `feature/git-flow` e aprire la PR verso `develop` con titolo `ci: introduzione del git flow`; verificare che i controlli `conventions` e `build` partano da soli e siano verdi
- [x] 7.2 **[GitHub]** Cambiare temporaneamente il titolo della PR in `aggiunto git flow`; verificare che `conventions` fallisca con il messaggio sul formato, poi ripristinare il titolo e verificare che torni verde senza ricompilare (`build` non rieseguito)
- [x] 7.3 **[GitHub]** Unire la PR con squash; verificare che su `develop` ci sia un solo nuovo commit con il titolo della PR e che il job `build` sul push verso `develop` sia verde
- [x] 7.4 Verificare che il repository sia ancora pubblico (nella pagina delle impostazioni, sezione "Danger Zone"). Se nel frattempo è diventato privato, fermarsi e chiedere all'utente prima della 7.6, perché su piano Free il ruleset non verrebbe applicato
- [x] 7.5 **[GitHub]** Nelle impostazioni del repository: abilitare squash e merge commit, disabilitare rebase merge, abilitare la cancellazione automatica dei rami dopo il merge; verificare dalla pagina delle impostazioni
- [x] 7.6 **[GitHub]** Creare il ruleset su `main` e `develop` (cancellazione e force push bloccati, PR obbligatoria con 0 approvazioni, controlli obbligatori `conventions` e `build`, nessuna eccezione); verificare che un commit vuoto inviato direttamente con `git push origin develop` venga rifiutato, e poi riportare `develop` locale allo stato del remoto

## 8. Collaudo del primo rilascio

- [x] 8.1 **[GitHub]** Creare `release/0.1.0` da `develop` e aprire la PR verso `main` con titolo `chore(release): 0.1.0`; verificare che `conventions` (versione coerente con `VERSION_NAME=0.1.0`) e `build` siano verdi
- [x] 8.2 **[GitHub]** Unire con merge commit; verificare con `git ls-remote --tags origin` che esista `v0.1.0` sul commit di merge e che il workflow `release-tag` sia verde
- [x] 8.3 **[GitHub]** Aprire una PR da `main` verso `develop` con titolo `chore: rientro della release 0.1.0` e unirla con merge commit; verificare dopo `git fetch` che `git merge-base --is-ancestor origin/main origin/develop` termini con codice 0

## Workflow follow-up

- Archiviare la change con `openspec archive add-git-flow` dopo che il collaudo del gruppo 8 è riuscito, così le tre spec entrano in `openspec/specs/`.
- L'archiviazione modifica file del repository: va fatta su un ramo `feature/*` con PR verso `develop`, seguendo il flusso appena introdotto.
