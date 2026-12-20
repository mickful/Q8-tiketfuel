#!/usr/bin/env bash
# Checks a pull request against the git flow conventions (see CONTRIBUTING.md and
# openspec specs git-branching-workflow / release-versioning).
#
# Inputs come ONLY from environment variables, never from command-line interpolation,
# so a crafted PR title or branch name cannot inject shell commands:
#   HEAD_REF  source branch of the PR (e.g. feature/ocr-buoni)
#   BASE_REF  target branch of the PR (develop or main)
#   PR_TITLE  title of the PR
# Run from the repository root: it reads gradle.properties and the git tags there.
#
# Exit codes: 0 = all rules pass, 1 = at least one rule violated, 2 = missing input.

set -u

if [ -z "${HEAD_REF:-}" ] || [ -z "${BASE_REF:-}" ] || [ -z "${PR_TITLE+x}" ]; then
  echo "ERRORE: servono le variabili d'ambiente HEAD_REF, BASE_REF e PR_TITLE" >&2
  exit 2
fi

# Line breaks in the inputs could start a new GitHub workflow command in the log: flatten them.
PR_TITLE=$(printf '%s' "$PR_TITLE" | tr '\r\n' '  ')
HEAD_REF=$(printf '%s' "$HEAD_REF" | tr '\r\n' '  ')

errors=0
fail() {
  errors=$((errors + 1))
  if [ "${GITHUB_ACTIONS:-}" = "true" ]; then
    # Workflow commands require '%' to be escaped.
    printf '::error title=%s::%s\n' "$1" "${2//%/%25}"
  fi
  printf 'ERRORE [%s]: %s\n' "$1" "$2"
}

if [ "$BASE_REF" != "develop" ] && [ "$BASE_REF" != "main" ]; then
  echo "Destinazione '$BASE_REF' non protetta: nessun controllo da eseguire."
  exit 0
fi

# Version numbers: no leading zeros; minor and patch limited to 0..99 like versionCode.
semver_re='(0|[1-9][0-9]*)\.(0|[1-9][0-9]?)\.(0|[1-9][0-9]?)'

# --- Rule: branch name -------------------------------------------------------
kind=""
branch_version=""
if [ "$HEAD_REF" = "main" ]; then
  kind="main"
elif [[ "$HEAD_REF" =~ ^feature/[a-z0-9]+(-[a-z0-9]+)*$ ]]; then
  kind="feature"
elif [[ "$HEAD_REF" =~ ^(release|hotfix)/${semver_re}$ ]]; then
  kind="${BASH_REMATCH[1]}"
  branch_version="${HEAD_REF#*/}"
else
  fail "nome-ramo" "il ramo '$HEAD_REF' non rispetta i formati ammessi: feature/<slug> (minuscole, cifre e trattini), release/X.Y.Z, hotfix/X.Y.Z (Y e Z tra 0 e 99)"
  # Classify by prefix anyway, so the combination rule can still be reported.
  case "$HEAD_REF" in
    feature/*) kind="feature" ;;
    release/*) kind="release" ;;
    hotfix/*) kind="hotfix" ;;
    *) kind="other" ;;
  esac
fi

# --- Rule: source/target combination -----------------------------------------
allowed=false
case "$BASE_REF:$kind" in
  develop:feature | develop:release | develop:hotfix | develop:main) allowed=true ;;
  main:release | main:hotfix) allowed=true ;;
esac
if [ "$allowed" != true ]; then
  if [ "$BASE_REF" = "main" ]; then
    fail "combinazione-rami" "verso 'main' sono ammessi solo rami release/X.Y.Z e hotfix/X.Y.Z, non '$HEAD_REF'"
  else
    fail "combinazione-rami" "verso 'develop' sono ammessi solo rami feature/*, release/*, hotfix/* e 'main', non '$HEAD_REF'"
  fi
fi

# --- Rule: PR title (Conventional Commits) -----------------------------------
title_re='^(feat|fix|docs|refactor|test|build|ci|chore|perf|revert)(\([a-z0-9][a-z0-9._/-]*\))?!?: [^[:space:]].*$'
if ! [[ "$PR_TITLE" =~ $title_re ]]; then
  fail "titolo-pr" "il titolo '$PR_TITLE' non segue Conventional Commits: atteso '<tipo>(<ambito opzionale>): <descrizione>' con tipo tra feat, fix, docs, refactor, test, build, ci, chore, perf, revert"
fi

# --- Rules: version, only for release/hotfix -> main with a valid name -------
if [ "$BASE_REF" = "main" ] && [ -n "$branch_version" ]; then
  repo_version=""
  if [ -f gradle.properties ]; then
    repo_version=$(sed -n 's/^VERSION_NAME=\([^[:space:]]*\).*$/\1/p' gradle.properties | tr -d '\r' | head -n 1)
  fi
  if [ "$repo_version" != "$branch_version" ]; then
    fail "versione" "VERSION_NAME in gradle.properties è '${repo_version:-assente}', ma il ramo $HEAD_REF richiede la versione attesa $branch_version"
  fi

  last_tag=$(git tag -l 'v*' 2>/dev/null | tr -d '\r' | grep -E "^v${semver_re}$" | sed 's/^v//' \
    | sort -t. -k1,1n -k2,2n -k3,3n | tail -n 1)
  if [ -n "$last_tag" ]; then
    IFS=. read -r lx ly lz <<<"$last_tag"
    IFS=. read -r bx by bz <<<"$branch_version"
    if [ "$kind" = "release" ]; then
      if ! { [ "$bx" -gt "$lx" ] || { [ "$bx" -eq "$lx" ] && [ "$by" -gt "$ly" ]; }; }; then
        fail "incremento-versione" "una release deve aumentare major o minor rispetto all'ultima versione rilasciata ($last_tag), non $branch_version"
      fi
    else
      if ! { [ "$bx" -eq "$lx" ] && [ "$by" -eq "$ly" ] && [ "$bz" -gt "$lz" ]; }; then
        fail "incremento-versione" "un hotfix deve aumentare solo la patch rispetto all'ultima versione rilasciata ($last_tag), non $branch_version"
      fi
    fi
  fi
fi

if [ "$errors" -gt 0 ]; then
  echo "Controllo convenzioni fallito: $errors errori. Regole complete in CONTRIBUTING.md."
  exit 1
fi
echo "Controllo convenzioni superato ($HEAD_REF -> $BASE_REF)."
