# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Current state

Skeleton that builds; no features yet. Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`), single `:app` module, Kotlin + Jetpack Compose, Room, minSdk 26 / compileSdk 35, package `com.example.tiketfuel` (placeholder; rename before release). Gradle 8.14.5 (wrapper), AGP 8.7.3, Kotlin 2.0.21. The catalog versions date from late 2024: lint reports newer ones (AGP 9.x and others) as warnings; upgrading AGP to 9 changes the Kotlin plugin setup, so do it as its own change.

Commands, as run by CI: `./gradlew lintDebug testDebugUnitTest assembleDebug` (lint errors fail the build; warnings do not). Single module tasks: `./gradlew :app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:installDebug` (device). Single test: `./gradlew :app:testDebugUnitTest --tests "com.example.tiketfuel.SomeTest"`. Room exports its schema JSON to `app/schemas/` on each build: commit it, it is the migration baseline.

Layout: `data/db` (Room entity `Voucher`, `VoucherDao`, `TiketfuelDatabase`; amounts in euro cents, expiry in epoch millis), `ui` (Compose screens), `TiketfuelApplication` (holds the lazily built database), `MainActivity`. Planned but not yet created: OCR (ML Kit Text Recognition, on-device), Google sign-in (`play-services-auth` is in the dependencies), barcode (`zxing-core`), reminders (notification + Gmail API).

## Git flow

Full rules in `CONTRIBUTING.md`; specs in `openspec/specs/` (`git-branching-workflow`, `ci-pipeline`, `release-versioning`). The essentials:

- Never commit or push to `main` or `develop`: they are protected and only change through pull requests. Start work on `feature/<slug>` (lowercase, digits, hyphens) created from an up-to-date `develop`.
- PR titles must follow Conventional Commits (`feat`, `fix`, `docs`, `refactor`, `test`, `build`, `ci`, `chore`, `perf`, `revert`); with squash merge the title becomes the commit on `develop`. Branch commits are not checked.
- `VERSION_NAME` in `gradle.properties` is the only version source; change it only on `release/X.Y.Z` / `hotfix/X.Y.Z` branches, and it must equal the branch version.
- The CI job names `conventions` (`.github/workflows/pr-conventions.yml`) and `build` (`.github/workflows/ci.yml`) are required status checks in the GitHub ruleset: renaming them blocks every merge.
- Check conventions locally with `scripts/ci/test-check-conventions.sh` and `HEAD_REF=... BASE_REF=... PR_TITLE=... scripts/ci/check-conventions.sh`. In workflows, pass PR data to scripts through `env:`, never with `${{ }}` inside `run:`.
- Scripts and `gradlew` must stay executable in the index (`git update-index --chmod=+x`), because Windows does not record the bit.

## Product (from the project brief)

Free Android app for managing Q8 **tiketfuel** fuel vouchers (buoni carburante). Requirements as stated:

- Add vouchers by OCR of the voucher.
- Enter the remaining balance by OCR of the fuel-pump receipt.
- OCR uses a free Google service. The original brief required Google sign-in for OCR; with on-device ML Kit (see Decisions) OCR itself no longer needs an account.
- Google sign-in is required only to enable email reminders (Gmail API). The rest of the app, OCR included, works without signing in.
- Vouchers and remaining credit are stored locally, in a minimal database.
- On user request, display the tiketfuel numeric code and/or a barcode generated from it, for use at the pump. No per-station gating list.
- Track voucher expiry dates and send reminders by notification or email.

## Decisions

- **Google sign-in:** mandatory only for email reminders, not for using the app.
- **OCR backend:** ML Kit Text Recognition, running on-device: free, no quota, no network, no Google Cloud project. Still to be validated on real vouchers and pump receipts; if accuracy is not enough, a cloud backend can be reconsidered. Chosen over Cloud Vision and Gemini free tiers because their quota belongs to the app's Cloud project and would be shared by all users (and Cloud Vision needs billing enabled).
- **Repository:** public GitHub repo `mickful/Q8-tiketfuel` on a Free plan, so rulesets/branch protection are enforced.
- **Email reminders:** sent through the Gmail API using the signed-in Google account. Notification reminders stay local.
- **Local database:** Room/SQLite, kept minimal (vouchers and remaining credit).
- **Barcode/code display:** user-triggered, from the stored tiketfuel code; not restricted by station.
