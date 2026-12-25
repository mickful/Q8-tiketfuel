# Come contribuire

Il progetto segue il modello **Git Flow**. Le regole sono verificate dalla CI e imposte dalle impostazioni di GitHub. Le specifiche complete sono in `openspec/specs/` (`git-branching-workflow`, `ci-pipeline`, `release-versioning`).

## Rami

| Ramo | Nasce da | Confluisce in | Metodo di merge |
|---|---|---|---|
| `main` | permanente | (contiene solo rilasci) | — |
| `develop` | permanente | (lavoro integrato) | — |
| `feature/<slug>` | `develop` | `develop` | Squash and merge |
| `release/X.Y.Z` | `develop` | `main`, poi rientro in `develop` | Create a merge commit |
| `hotfix/X.Y.Z` | `main` | `main`, poi rientro in `develop` | Create a merge commit |
| `main` (rientro) | — | `develop` | Create a merge commit |

- `main` e `develop` non si eliminano e non accettano push diretti né force push: si modificano solo con pull request che superano i controlli `conventions` e `build`.
- **Pull request ammesse:**
  - verso `develop`: da `feature/*`, `release/*`, `hotfix/*` e `main`;
  - verso `main`: solo da `release/*` e `hotfix/*`.
  
  Ogni altra combinazione fa fallire `conventions`.
- **Mai squash** su `release/*` → `main`, `hotfix/*` → `main` e `main` → `develop`. Lo squash separa la storia dei due rami e i rilasci successivi andrebbero in conflitto. Se succede, una PR `main` → `develop` con merge commit riallinea la storia.

### Nomi dei rami

- `feature/<slug>`: lo slug contiene solo lettere minuscole, cifre e trattini, senza trattino iniziale o finale. Esempi: `feature/ocr-buoni`, `feature/barcode-buono`.
- `release/X.Y.Z` e `hotfix/X.Y.Z`: versione semantica senza zeri iniziali, con `Y` e `Z` tra 0 e 99. Esempi: `release/1.3.0`, `hotfix/1.3.1`.

### Titoli delle pull request

Il titolo segue [Conventional Commits](https://www.conventionalcommits.org/): `<tipo>(<ambito opzionale>): <descrizione>`. Un `!` prima dei due punti segnala una modifica incompatibile.

- Tipi ammessi: `feat`, `fix`, `docs`, `refactor`, `test`, `build`, `ci`, `chore`, `perf`, `revert`.
- L'ambito, se presente, è in minuscolo. Esempi: `feat(ocr): lettura del codice dal buono`, `fix: arrotondamento del residuo`, `chore(release): 1.3.0`.
- Con lo squash il titolo della PR diventa il messaggio del commit su `develop`. I singoli commit del ramo feature non sono controllati.

Ogni PR parte dal template `.github/pull_request_template.md`, che chiede cosa cambia, come è stato verificato e quale change OpenSpec realizza.

## Flussi con i comandi git

### Nuova funzionalità o correzione non urgente

```bash
git switch develop && git pull
git switch -c feature/ocr-buoni
# ... lavoro e commit ...
git push -u origin feature/ocr-buoni
```

Aprire la PR verso `develop`. Quando i controlli sono verdi, unirla con **Squash and merge**. GitHub cancella il ramo dopo il merge.

### Rilascio

```bash
git switch develop && git pull
git switch -c release/1.3.0
# in gradle.properties: VERSION_NAME=1.3.0
git commit -am "chore(release): 1.3.0"
git push -u origin release/1.3.0
```

1. Aprire la PR `release/1.3.0` → `main` con titolo `chore(release): 1.3.0`. Sul ramo release vanno solo correzioni e l'aggiornamento della versione.
2. Unire la PR con **Create a merge commit**. Il workflow `release-tag` crea il tag `v1.3.0` e pubblica la [GitHub Release](#firma-dellapk-e-github-release) con l'APK firmato.
3. Aprire la PR `main` → `develop` (titolo, ad esempio, `chore: rientro della release 1.3.0`) e unirla con **Create a merge commit**.

Si può anche riportare una correzione su `develop` prima della chiusura del rilascio, con una PR `release/X.Y.Z` → `develop`. Attenzione: con la cancellazione automatica dei rami, GitHub potrebbe cancellare il ramo release dopo quel merge. In quel caso va ripristinato con "Restore branch" nella PR.

### Correzione urgente di una versione rilasciata

```bash
git switch main && git pull
git switch -c hotfix/1.3.1
# correzione + in gradle.properties: VERSION_NAME=1.3.1
git commit -am "fix: descrizione della correzione"
git push -u origin hotfix/1.3.1
```

PR verso `main` con merge commit (vengono creati il tag `v1.3.1` e la GitHub Release con l'APK firmato), poi PR `main` → `develop` con merge commit.

## Versione dell'app

- **Fonte unica:** `VERSION_NAME` in `gradle.properties`, nel formato `X.Y.Z`. Il `versionName` dell'APK coincide con questo valore.
- **`versionCode`:** è calcolato come `X * 10000 + Y * 100 + Z` (ad esempio `1.2.3` → `10203`). Una versione non valida, come `1.100.0` o `1.2`, fa fallire la build.
- **Quando cambiarla:** solo nei rami `release/*` e `hotfix/*`. Nella PR verso `main`, `VERSION_NAME` deve essere uguale alla versione nel nome del ramo, altrimenti `conventions` fallisce.
- **Incremento rispetto all'ultimo tag `v*`:**
  - una release aumenta major o minor (da `1.2.1` a `1.3.0`);
  - un hotfix aumenta solo la patch (da `1.3.0` a `1.3.1`);
  - senza tag precedenti va bene qualsiasi versione.
- **Tag:** ogni merge su `main` crea automaticamente il tag annotato `vX.Y.Z` sul commit di merge. Se il tag esiste già, il workflow fallisce e non lo sovrascrive. Si corregge con un nuovo hotfix o una nuova release; il workflow si può rieseguire dalla scheda Actions se è fallito per altri motivi.

## Firma dell'APK e GitHub Release

Dopo il tag, il workflow `release-tag` compila l'APK di release (con R8), lo firma e lo allega alla GitHub Release `vX.Y.Z`. L'APK si scarica dalla pagina **Releases** del repository, con il nome `tiketfuel-vX.Y.Z.apk`.

### Segreti da creare (una volta sola)

In **Settings → Secrets and variables → Actions → New repository secret**:

| Segreto | Valore |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | il file del keystore codificato in base64 |
| `SIGNING_STORE_PASSWORD` | la password del keystore |
| `SIGNING_KEY_ALIAS` | l'alias della chiave scelto in Android Studio |
| `SIGNING_KEY_PASSWORD` | la password della chiave |

Il valore di `SIGNING_KEYSTORE_BASE64` si ottiene in Git Bash, scrivendo il file temporaneo **fuori dal repository**:

```bash
base64 -w0 /c/percorso/chiave.jks > /c/percorso/chiave.b64
# copiare il contenuto nel segreto, poi:
rm /c/percorso/chiave.b64
```

In alternativa, con la CLI `gh`: `base64 -w0 /c/percorso/chiave.jks | gh secret set SIGNING_KEYSTORE_BASE64`.

**Conservare il keystore e le password in un posto sicuro, fuori dal repository.** Android aggiorna un'app installata solo con un APK firmato con la stessa chiave: se la chiave va persa, gli utenti devono disinstallare l'app, e con lei i buoni salvati. `*.jks` e `*.keystore` sono in `.gitignore`.

### Se la pubblicazione fallisce

Il tag è già stato creato, quindi **non** usare "Re-run all jobs": il job del tag fallirebbe perché il tag esiste. Correggere la causa (per esempio un segreto mancante) e usare **Re-run failed jobs**. Se serve una modifica al codice o al workflow, va fatta con un hotfix.

### Build di release in locale

```bash
export SIGNING_STORE_FILE=C:/percorso/chiave.jks SIGNING_KEY_ALIAS=alias
read -rs SIGNING_STORE_PASSWORD; read -rs SIGNING_KEY_PASSWORD; export SIGNING_STORE_PASSWORD SIGNING_KEY_PASSWORD
./gradlew assembleRelease
```

L'APK è in `app/build/outputs/apk/release/`. Senza variabili si ottiene `app-release-unsigned.apk`; con solo alcune la build fallisce indicando quelle mancanti.

## Controlli automatici

| Controllo | Workflow | Quando | Cosa verifica |
|---|---|---|---|
| `conventions` | `.github/workflows/pr-conventions.yml` | PR verso `develop`/`main`: apertura, nuovi push, modifica del titolo | Test dello script, nome del ramo, combinazione di rami, titolo, versione per release/hotfix → `main` |
| `build` | `.github/workflows/ci.yml` | PR verso `develop`/`main`, e ogni push su `develop`/`main` | `./gradlew lintDebug testDebugUnitTest assembleDebug` |
| `release-tag` | `.github/workflows/release-tag.yml` | Push su `main` | Crea il tag `vX.Y.Z`, compila e firma l'APK, crea la GitHub Release |

- `conventions` e `build` sono **controlli obbligatori** nel ruleset. **Non rinominare quei job:** il controllo obbligatorio è legato al nome, e con un nome diverso ogni PR resterebbe bloccata in attesa.
- Se `build` fallisce, report di lint e test sono scaricabili come artifact `reports` dalla pagina dell'esecuzione. Se riesce, l'APK debug è nell'artifact `app-debug`.
- I controlli delle pull request non usano segreti: niente keystore né chiavi di servizi Google. I segreti di firma sono letti solo dal workflow `release-tag`.

Per eseguire gli stessi controlli in locale (Git Bash):

```bash
scripts/ci/test-check-conventions.sh
HEAD_REF=$(git branch --show-current) BASE_REF=develop PR_TITLE="feat(ocr): lettura del codice" scripts/ci/check-conventions.sh
./gradlew lintDebug testDebugUnitTest assembleDebug
```

## Impostazioni di GitHub

Per ricreare la configurazione del repository.

**Settings → General → Pull Requests:**
- "Allow merge commits": attivo.
- "Allow squash merging": attivo, con "Default commit message" impostato su "Pull request title".
- "Allow rebase merging": disattivo.
- "Automatically delete head branches": attivo. `main` non viene cancellato perché è il ramo predefinito ed è protetto.

**Settings → Rules → Rulesets → New branch ruleset:**
- Nome `git-flow`, Enforcement status **Active**, Bypass list vuota.
- Target branches: `main` e `develop`.
- Regole attive:
  - "Restrict deletions";
  - "Block force pushes";
  - "Require a pull request before merging" con 0 approvazioni richieste, perché c'è un solo sviluppatore;
  - "Require status checks to pass" con i controlli `conventions` e `build` (sorgente GitHub Actions) e senza "Require branches to be up to date".
- Se il ruleset offre "Allowed merge methods", un secondo ruleset solo su `main` con il solo metodo "Merge" impedisce gli squash per errore.

I ruleset sono applicati gratuitamente solo perché il repository è **pubblico**. Se diventasse privato su piano Free, le regole resterebbero solo documentate e verificate dalla CI, senza bloccare il merge.

In caso di emergenza si disattiva temporaneamente il ruleset (Enforcement status: Disabled) e lo si riattiva subito dopo.
