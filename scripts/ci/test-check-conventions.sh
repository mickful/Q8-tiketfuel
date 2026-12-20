#!/usr/bin/env bash
# Tests for check-conventions.sh. Each case runs the script inside a temporary git
# repository with its own gradle.properties and release tags, then checks the exit
# code and, for failures, that the output names the expected rule.
# Usage: scripts/ci/test-check-conventions.sh   (exit 0 = all cases pass)

set -u

script="$(cd "$(dirname "$0")" && pwd)/check-conventions.sh"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

passed=0
failed=0

# make_repo <dir> <VERSION_NAME> [tags...]
make_repo() {
  local dir=$1 version=$2
  shift 2
  mkdir -p "$dir"
  git -C "$dir" init -q
  git -C "$dir" config user.email "test@example.invalid"
  git -C "$dir" config user.name "test"
  git -C "$dir" config commit.gpgsign false
  git -C "$dir" config tag.gpgsign false
  git -C "$dir" config core.autocrlf false
  printf 'org.gradle.parallel=true\nVERSION_NAME=%s\n' "$version" >"$dir/gradle.properties"
  git -C "$dir" add gradle.properties
  git -C "$dir" commit -q -m "init"
  local tag
  for tag in "$@"; do
    git -C "$dir" tag -a "$tag" -m "$tag"
  done
}

# check <name> <repo> <head> <base> <title> <expected exit> [expected rule in output]
check() {
  local name=$1 repo=$2 head=$3 base=$4 title=$5 want=$6 rule=${7:-}
  local out code
  out=$(cd "$repo" && HEAD_REF="$head" BASE_REF="$base" PR_TITLE="$title" GITHUB_ACTIONS="" bash "$script" 2>&1)
  code=$?
  if [ "$code" -ne "$want" ]; then
    failed=$((failed + 1))
    printf 'FAIL  %s: exit %s, atteso %s\n%s\n' "$name" "$code" "$want" "$out"
    return
  fi
  if [ -n "$rule" ] && ! grep -q "\[$rule\]" <<<"$out"; then
    failed=$((failed + 1))
    printf 'FAIL  %s: manca la regola [%s] nell output\n%s\n' "$name" "$rule" "$out"
    return
  fi
  passed=$((passed + 1))
  printf 'ok    %s\n' "$name"
}

ok_title="feat(ocr): lettura del codice dal buono"

# Repository with no release yet, and one whose last release is 1.2.1 / 1.3.0.
make_repo "$work/none" "0.1.0"
make_repo "$work/r121" "1.2.1" v1.0.0 v1.2.1 v1.2.0
make_repo "$work/r130" "1.3.0" v1.2.1
make_repo "$work/again" "1.3.0" v1.2.1 v1.3.0
make_repo "$work/r131" "1.3.1" v1.3.0
make_repo "$work/r140" "1.4.0" v1.3.0
make_repo "$work/r122" "1.2.2" v1.2.1

echo "== nomi dei rami"
check "feature valido"                  "$work/none" "feature/barcode-buono" develop "$ok_title" 0
check "feature con maiuscole e _"       "$work/none" "Feature/Barcode_Buono" develop "$ok_title" 1 nome-ramo
check "feature con trattino finale"     "$work/none" "feature/ocr-"          develop "$ok_title" 1 nome-ramo
check "prefisso sconosciuto"            "$work/none" "bugfix/ocr"            develop "$ok_title" 1 nome-ramo
check "release con minor oltre 99"      "$work/none" "release/1.100.0"       main    "chore(release): 1.100.0" 1 nome-ramo
check "release con zero iniziale"       "$work/none" "release/01.2.0"        main    "chore(release): 1.2.0" 1 nome-ramo

echo "== combinazioni di rami"
check "feature verso main"              "$work/none" "feature/ocr-buoni"     main    "$ok_title" 1 combinazione-rami
check "develop verso main"              "$work/none" "develop"               main    "chore: rilascio" 1 combinazione-rami
check "release verso develop"           "$work/none" "release/1.2.0"         develop "fix: correzione in release" 0
check "hotfix verso develop"            "$work/none" "hotfix/1.2.1"          develop "fix: correzione urgente" 0
check "main verso develop (rientro)"    "$work/none" "main"                  develop "chore: rientro della release 0.1.0" 0
check "destinazione non protetta"       "$work/none" "feature/a"             feature/b "qualsiasi titolo" 0

echo "== titoli delle pull request"
check "titolo valido con ambito"        "$work/none" "feature/ocr-buoni"     develop "$ok_title" 0
check "titolo valido senza ambito"      "$work/none" "feature/ocr-buoni"     develop "docs: aggiornato il README" 0
check "titolo breaking change"          "$work/none" "feature/ocr-buoni"     develop "feat(db)!: nuovo schema dei buoni" 0
check "titolo non conforme"             "$work/none" "feature/ocr-buoni"     develop "aggiunto OCR" 1 titolo-pr
check "tipo non ammesso"                "$work/none" "feature/ocr-buoni"     develop "feature: OCR" 1 titolo-pr
check "descrizione vuota"               "$work/none" "feature/ocr-buoni"     develop "feat: " 1 titolo-pr
check "titolo vuoto"                    "$work/none" "feature/ocr-buoni"     develop "" 1 titolo-pr

echo "== versioni"
check "primo rilascio senza tag"        "$work/none" "release/0.1.0"         main    "chore(release): 0.1.0" 0
check "versione non aggiornata"         "$work/r121" "release/1.3.0"         main    "chore(release): 1.3.0" 1 versione
check "release minor"                   "$work/r130" "release/1.3.0"         main    "chore(release): 1.3.0" 0
check "release di una versione già rilasciata" "$work/again" "release/1.3.0" main "chore(release): 1.3.0" 1 incremento-versione
check "release che aumenta solo patch" "$work/r122" "release/1.2.2"         main    "chore(release): 1.2.2" 1 incremento-versione
check "hotfix patch"                    "$work/r131" "hotfix/1.3.1"          main    "fix: correzione urgente" 0
check "hotfix che aumenta minor"        "$work/r140" "hotfix/1.4.0"          main    "fix: correzione urgente" 1 incremento-versione
check "versione non controllata verso develop" "$work/r121" "release/1.3.0"  develop "fix: correzione in release" 0

echo "== ingressi"
marker="$work/none/pwned"
check "titolo con sostituzione di comando" "$work/none" "feature/ocr-buoni" develop 'feat: $(touch pwned) `touch pwned`' 0
if [ -e "$marker" ]; then
  failed=$((failed + 1)); echo "FAIL  il titolo ha eseguito un comando"
else
  passed=$((passed + 1)); echo "ok    il titolo non esegue comandi"
fi
out=$(cd "$work/none" && env -u PR_TITLE HEAD_REF=feature/a BASE_REF=develop bash "$script" 2>&1)
if [ $? -eq 2 ]; then passed=$((passed + 1)); echo "ok    variabile mancante"; else failed=$((failed + 1)); echo "FAIL  variabile mancante: $out"; fi

echo
echo "Superati: $passed, falliti: $failed"
[ "$failed" -eq 0 ]
