## Cosa cambia

<!-- Cosa fa questa PR e perché. -->

## Come è stato verificato

<!-- Test eseguiti, prove sul dispositivo, screenshot. -->

## Change OpenSpec

<!-- Nome della change in openspec/changes/ che questa PR realizza, oppure "nessuna". -->

---

Prima del merge:

- Il titolo segue Conventional Commits, ad esempio `feat(ocr): lettura del codice dal buono`.
- Metodo di merge:
  - `feature/*` → `develop`: **Squash and merge**.
  - `release/*` o `hotfix/*` → `main`, e `main` → `develop`: **Create a merge commit**, mai squash.
- Dopo un merge su `main`: aprire la PR `main` → `develop`.
