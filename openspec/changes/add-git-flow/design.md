# Design

## Context

- Il repository locale ha un solo commit su `main` (`README.md`). Scheletro Android, `CLAUDE.md` e `openspec/` non sono tracciati. Il remoto è `github.com/mickful/Q8-tiketfuel`.
- Lo sviluppo avviene su Windows con Android Studio, che ha già creato `local.properties` (ignorato da git) e impostato Gradle 8.14.5 in `gradle-wrapper.properties`. Gli script e il jar del wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) non esistono ancora.
- Il repository è pubblico, su piano GitHub Free: i ruleset vengono applicati.
- L'app non è mai stata compilata: la prima build completa sarà probabilmente quella della CI o di Android Studio.
- La `gh` CLI non è installata: le impostazioni del repository si configurano dall'interfaccia web di GitHub, oppure installando `gh`.
- Lo sviluppatore è uno solo: un'approvazione obbligatoria di un'altra persona bloccherebbe ogni merge.

## Goals / Non-Goals

**Goals:**
- Rendere le regole delle spec verificabili da macchina: ciò che la CI può controllare (nomi, combinazioni di rami, titoli, versione, build) è controllato, e il resto è documentato.
- Rendere obbligatorio il flusso con le impostazioni di GitHub, senza dipendere da strumenti installati in locale.
- Usare solo azioni GitHub ufficiali (`actions/*`, `gradle/*`) e script nel repository, senza azioni di terze parti.

**Non-Goals:**
- Firma dell'APK di release, pubblicazione su Google Play, creazione di GitHub Releases con allegati.
- Hook git locali (commitlint, pre-commit) e controllo del formato di ogni singolo commit: si controlla solo il titolo della PR, che diventa il messaggio del commit con lo squash.
- Dependabot o aggiornamento automatico delle dipendenze.
- Uso obbligatorio della CLI `git flow`: il flusso si segue con comandi git normali, e la CLI resta facoltativa.

## Decisions

### 1. Avvio in due fasi: prima i rami, poi la change su un ramo feature
Le regole non possono valere prima che esistano la CI e i rami. Sequenza:
1. Commit diretto su `main` dello stato attuale (scheletro, `CLAUDE.md`, `openspec/`, `.gitattributes`), push, e creazione di `develop` da `main`. È l'unico commit fuori flusso.
2. Il resto della change (wrapper, versione, workflow, template, documentazione) si sviluppa su `feature/git-flow` e arriva su `develop` con una PR: così il flusso viene usato già dalla sua prima modifica e la CI gira per la prima volta su quella PR.
3. Solo dopo che i controlli hanno girato almeno una volta si attiva la protezione dei rami: GitHub permette di rendere obbligatorio un controllo solo dopo averlo visto girare.
4. Il primo rilascio `release/0.1.0` → `main` collauda tag e rientro su `develop`.

Alternativa scartata: fare tutto con commit diretti su `main` e attivare il flusso alla fine. Così la CI non verrebbe provata prima di diventare obbligatoria.

### 2. Metodo di merge per tipo di ramo
- `feature/*` → `develop`: **squash**. Ogni funzionalità diventa un solo commit, e il titolo della PR (già verificato come Conventional Commit) diventa il messaggio.
- `release/*` e `hotfix/*` → `main`, e `main` → `develop`: **merge commit**, mai squash o rebase. Lo squash romperebbe la storia comune tra `main` e `develop`, e i rilasci successivi produrrebbero conflitti sugli stessi file.
- Rebase merge disabilitato nelle impostazioni del repository.

Il metodo di merge per singolo ramo non è garantito su tutti i piani GitHub. Se i ruleset non permettono di limitare i metodi ammessi per ramo, la regola resta nel template della PR e in `CONTRIBUTING.md`.

### 3. Rientro su develop da `main`, non dal ramo release
Dopo il merge su `main`, il rientro avviene con una PR `main` → `develop` (merge commit). Così `develop` contiene sempre tutta la storia di `main`, tag compresi, e si può attivare la cancellazione automatica dei rami dopo il merge: il ramo `release/*` non serve più dopo il primo merge. La spec ammette anche `release/*` → `develop` e `hotfix/*` → `develop` per riportare correzioni prima della chiusura del rilascio.

### 4. Protezione con un ruleset GitHub
Un ruleset sui rami `main` e `develop` con queste regole:
- cancellazione e force push bloccati;
- pull request obbligatoria con 0 approvazioni, per via dello sviluppatore singolo;
- controlli obbligatori `conventions` e `build`, senza obbligo di ramo aggiornato (più semplice con un solo sviluppatore);
- nessuna eccezione per gli amministratori: per un'emergenza si disattiva temporaneamente il ruleset.

Ruleset preferito alla vecchia "branch protection" perché copre entrambi i rami con una sola regola ed è il meccanismo che GitHub sta sviluppando. Si configura dall'interfaccia web, perché `gh` non è installato. Le impostazioni scelte vanno documentate in `CONTRIBUTING.md` per poterle ricreare.

### 5. Due workflow di CI separati
- `.github/workflows/pr-conventions.yml` (job `conventions`): su `pull_request` verso `develop`/`main` con `opened`, `synchronize`, `reopened`, `edited`, così modificare il titolo riesegue il controllo. Esegue `scripts/ci/check-conventions.sh`, che verifica nome del ramo, combinazione origine/destinazione, titolo, e per le PR `release/*`/`hotfix/*` → `main` la coerenza tra ramo e versione e l'incremento semantico rispetto all'ultimo tag `v*`. Richiede `fetch-depth: 0` per leggere i tag.
- `.github/workflows/ci.yml` (job `build`): su `pull_request` verso `develop`/`main` (senza `edited`, così cambiare il titolo non ricompila) e su `push` verso `develop`/`main`. Su `ubuntu-latest`, che ha l'Android SDK preinstallato: `actions/checkout`, `actions/setup-java` (Temurin 17), `gradle/actions/setup-gradle` (cache e validazione del wrapper), poi `./gradlew lintDebug testDebugUnitTest assembleDebug`. Carica i report di lint e test come artifact se qualcosa fallisce, e l'APK debug se tutto riesce.

Separarli evita di ricompilare l'app quando si corregge solo il titolo, e rende i due controlli obbligatori indipendenti.

**Sicurezza:** titolo e nome del ramo arrivano allo script solo tramite variabili d'ambiente (`env:`), mai interpolati con `${{ }}` dentro `run:`, per evitare l'iniezione di comandi tramite un titolo costruito ad arte. Entrambi i workflow hanno `permissions: contents: read`. Le azioni sono fissate alla versione major (`@v4`): sono solo azioni ufficiali, e il pin per SHA è stato scartato per leggibilità.

### 6. Versione in `gradle.properties`
`VERSION_NAME=0.1.0` in `gradle.properties`, letto da `app/build.gradle.kts` con `providers.gradleProperty`. La build valida il formato e i limiti di `Y` e `Z` (0–99), poi calcola `versionCode = X*10000 + Y*100 + Z`. Lo script della CI legge lo stesso valore con un'espressione regolare, senza avviare Gradle, quindi il controllo resta veloce.

Alternativa scartata: ricavare la versione dal tag git al momento della build. Funziona male per le build locali senza tag e per i rami `release/*` prima del rilascio.

### 7. Tag automatico al merge su `main`
`.github/workflows/release-tag.yml`: su `push` verso `main`, legge `VERSION_NAME` e fallisce se il tag `vX.Y.Z` esiste già. Altrimenti crea un tag annotato sul commit e lo invia, con `permissions: contents: write` e il `GITHUB_TOKEN`. La protezione garantisce che su `main` arrivino solo merge da `release/*` o `hotfix/*`, quindi non serve controllare il ramo d'origine. Il primo commit di avvio (decisione 1) avviene prima che il workflow esista, quindi non produce tag.

### 8. Fine riga e permessi del wrapper su Windows
Con `.gitattributes`: `gradlew` e `*.sh` con fine riga `eol=lf`, `*.bat` con `eol=crlf`, `*.jar` come binario. Prima del commit, `git update-index --chmod=+x gradlew scripts/ci/*.sh`: su Windows git non registra il permesso di esecuzione, e senza questo passo la CI fallisce con "Permission denied".

### 9. Regole per Claude in `CLAUDE.md`
`CLAUDE.md` riceve una sezione breve con le regole operative: non fare commit su `main`/`develop`, creare `feature/<slug>` da `develop`, titoli PR in Conventional Commits, modificare `VERSION_NAME` solo in `release/*`/`hotfix/*`, non rinominare i job `conventions` e `build` perché sono controlli obbligatori. Il resto rimanda a `CONTRIBUTING.md`.

## Risks / Trade-offs

- [Se in futuro il repository diventasse privato restando su piano Free, i ruleset smetterebbero di essere applicati] → Oggi è pubblico. `CONTRIBUTING.md` segnala questa dipendenza dalla visibilità.
- [Prima build mai eseguita: le versioni del catalogo (AGP 8.7.3, Kotlin 2.0.21) potrebbero non compilare, o Android Studio potrebbe proporre l'aggiornamento ad AGP 9 e Gradle 9.x] → Generare il wrapper con la versione di Gradle richiesta dall'AGP effettivamente nel catalogo. Correggere gli errori di build nella stessa PR `feature/git-flow`, perché senza una build verde il controllo `build` non può diventare obbligatorio.
- [Squash per errore su un merge `main` → `develop` o `release/*` → `main`] → Promemoria nel template della PR e in `CONTRIBUTING.md`. Se succede, una PR `main` → `develop` con merge commit riallinea la storia.
- [Rinominare un job cambia il nome del controllo obbligatorio e blocca ogni merge] → Nomi dei job fissati e citati in `CLAUDE.md` e `CONTRIBUTING.md`.
- [Con 0 approvazioni e un solo sviluppatore, la protezione ferma gli errori ma non è un vero controllo a quattro occhi] → Accettato: lo scopo è impedire push accidentali e merge con build rotta.
- [Workflow di tag fallito (rete, tag già esistente) lascia `main` senza tag] → Il workflow si può rieseguire dall'interfaccia Actions; un tag esistente non viene mai sovrascritto.

## Migration Plan

1. Avvio: commit dello stato attuale su `main`, push, creazione e push di `develop`.
2. `feature/git-flow` da `develop` con tutte le modifiche, PR verso `develop` e controlli verdi, poi merge con squash.
3. Impostazioni del repository: metodi di merge, cancellazione automatica dei rami, ruleset con i controlli obbligatori.
4. Collaudo: `release/0.1.0` → `main`, verifica del tag `v0.1.0`, PR `main` → `develop`.

**Rollback:** disattivare il ruleset dalle impostazioni di GitHub e, se serve, rimuovere i workflow con una PR. I rami e i tag creati restano e non vanno cancellati.
