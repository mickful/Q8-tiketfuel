# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Current state

Voucher wallet implemented (manual entry, history of movements, list, detail, remaining credit, PIN and experimental Code 128 barcode on request) and OCR (vouchers from photo, image or PDF; remaining credit from the pump receipt photo or a gallery image, on-device ML Kit); reminders and sign-in not yet. Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`), single `:app` module, Kotlin + Jetpack Compose, Room, minSdk 26 / compileSdk 35, package `com.tollot.tiketfuel`. Gradle 8.14.5 (wrapper), AGP 8.7.3, Kotlin 2.0.21. The catalog versions date from late 2024: lint reports newer ones (AGP 9.x and others) as warnings; upgrading AGP to 9 changes the Kotlin plugin setup, so do it as its own change.

Commands, as run by CI: `./gradlew lintDebug testDebugUnitTest assembleDebug` (lint errors fail the build; warnings do not). Single module tasks: `./gradlew :app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:installDebug` (device). Single test: `./gradlew :app:testDebugUnitTest --tests "com.tollot.tiketfuel.SomeTest"`. Room exports its schema JSON to `app/schemas/` on each build: commit it, it is the migration baseline. Schema 2 (vouchers + `voucher_movements`) is current; schema 1 stays as the migration baseline. From the first release that stores real vouchers every schema change needs a real, non-destructive `Migration` (`MIGRATION_1_2` in `data/db/Migrations.kt`, tested by `MigrationTest` with `MigrationTestHelper` on Robolectric; the exported schemas are added to the debug assets in `app/build.gradle.kts` so the unit tests can read them). Room DAO and repository tests run on the JVM through Robolectric.

Release: `assembleRelease` uses R8 and resource shrinking (rules in `app/proguard-rules.pro`; code reached by reflection needs a keep rule, and unit tests do not run minified, so check the release APK on a device). Signing comes only from the env vars `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` (none set: unsigned APK; some set: the build fails). After the tag, `.github/workflows/release-tag.yml` builds the signed APK and attaches it to the GitHub Release `vX.Y.Z` (GitHub secrets, see `CONTRIBUTING.md`). Never commit a keystore.

Layout (under `com.tollot.tiketfuel`):
- `domain`: pure Kotlin, no Android. `VoucherPin` (12 digits; `toString()` and `masked` never show the PIN, `formatted` does), `Money` (cents, Italian `32,40` format), `VoucherStatus` with `statusOf(voucher, today)`, `sortedForList`, `usableTotalCents`, and `VoucherRules` (`checkValue`, `checkRemaining`). Rules take `today` as a parameter.
- `data/db`: Room entity `Voucher` (amounts in euro cents, `expiresOn`/`purchasedOn` as `LocalDate` stored as epoch days via `LocalDateConverters`; `toString()` masks the PIN), `VoucherDao`, `TiketfuelDatabase`. `VoucherMovement` (table `voucher_movements`, FK to the voucher `ON DELETE CASCADE`, no free-text column, never the PIN) with `VoucherMovementDao`: kinds `ADDED`, `RECEIPT`, `MANUAL`, `EXHAUSTED` ("L'ho esaurito", remaining to 0 through `RemainingSource.EXHAUSTED`), `EDITED` (value/expiry with old and new value). `data/VoucherRepository` is the only writer of movements, always inside `database.withTransaction` together with the voucher change (insert, `updateRemaining(id, cents, RemainingSource)`, `update`; no movement on `Duplicate`/`NotFound`/unchanged remaining; PIN, S/N and purchase date edits record nothing); it returns `SaveResult` (`Saved`, `Duplicate`, `NotFound`) instead of throwing on duplicate PINs.
- `AppContainer` (manual DI, built in `TiketfuelApplication.onCreate`) holds the database, repository and the `today`/clock providers; `ui/AppViewModelProvider` builds every ViewModel from it.
- `domain/ocr`: pure Kotlin parsers of recognized text. `VoucherTextParser` returns `VoucherCandidate`s (nullable fields, `corrected` = fields read with an OCR correction; `toString()` masks the PIN); `ReceiptTextParser` + `proposeRemaining`.
- `data/ocr`: `TextRecognizer` (ML Kit on-device, `MlKitTextRecognizer`), `DocumentTextSource` (photo, image, PDF page by page as a `Flow` of progress), `ScanFiles` (temporary photos in `cacheDir/scan/`, shared only through the `FileProvider`; at start only files older than the process are removed).
- `ui/scan`: `ScanScreen` (system camera `TakePicture`, `PickVisualMedia`, `OpenDocument` for PDFs, progress "pagina n di N" with cancel) and `ScanReviewScreen` (confirm, correct or discard each voucher), sharing one `ScanViewModel` owned by the `scan` back-stack entry. Candidates live only in that ViewModel (no `SavedStateHandle`, no navigation argument): if the process dies the review is lost; leaving the review discards what was not confirmed.
- Theme "Rifornimento" in `ui/theme`: `TiketfuelPalette` (read with `TiketfuelTheme.palette`; page `background`/`onBackground`, white panels `surface`/`text`, `card` for the black suggested-voucher card), 5 `AccentColor`s and `DarkModePref` (Sistema/Chiaro/Scuro) chosen in the settings and stored by `data/settings/SettingsRepository` (DataStore, in `AppContainer`; `MainActivity` applies them), `StatusColors` via `TiketfuelTheme.statusColors`, `amountStyle`, `HeroStyle`, `contrastRatio` (tested on every text/background pair and accent). Font Sora in `res/font` (OFL, bundled). Icons: Lucide as `ImageVector` in `ui/icons/Lucide.kt` (ISC), no Material icons and no emoji. Screens never hard-code colors or text sizes. Home (`ui/home`): total, rotating message (`domain/HomeSuggestions.kt`: `homeMessages`, `pickMessage`, never the one just shown; picked at each `ON_START`), black card of the `suggestedVoucher`, white "Tutti i buoni" panel with the filters (Tutti / In scadenza / Esauriti). Detail: remaining credit with progress bar, buttons Codice / Residuo, "..." menu (Modifica / Elimina), white "Utilizzi" panel (history, last 5 movements plus "Mostra tutti", "Nessun movimento registrato" when empty). `ui/choose`: "Nuovo buono" (photo, image, PDF, by hand) and "Quanto è rimasto?" (receipt photo, receipt image from the gallery, by hand, or "L'ho esaurito"; backed by `VoucherDetailViewModel`). `ui/settings`: accent swatches and theme. Form, scan, review and receipt screens sit on a white page. The code screen is always light, black on white, even in dark mode (`CodeScreenBackground`/`CodeScreenText`), with an "Aggiorna il residuo" button.
- `ui/navigation/TiketfuelNavHost`: Navigation Compose with string routes `home`, `settings`, `add/choose`, `add`, `edit/{id}`, `consumption`, `detail/{id}`, `remaining/{id}`, `receipt/{id}?source={source}` (`camera` default, `image`), `code/{id}`, `scan?source={source}`, `scan/review`; `MainActivity` only hosts it. Screens and ViewModels in `ui/home`, `ui/settings`, `ui/choose`, `ui/form`, `ui/detail`, `ui/code`, `ui/scan`, `ui/consumption` (monthly consumption from the decreases of the remaining credit: `monthlyConsumption` in `domain/Consumption.kt`, `VoucherRepository.observeDecreases`). All UI text is in `res/values/strings.xml` (Italian only).
- The clear PIN appears only in `ui/code` (`VoucherCodeScreen`, `FLAG_SECURE` plus keep-screen-on) and in the OCR review `ui/scan/ScanReviewScreen` (`FLAG_SECURE`), both through `ui/common/SecureWindow` while visible; everything else shows the masked PIN.

PIN safety: a PIN is spendable money. Never log a PIN or a `Voucher`/UI state (none of the app code logs at all), keep backups excluded (`allowBackup="false"`, `res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml`), and use only invented PINs in tests, previews and manual checks (`testing/TestVouchers`, `testing/FakeVoucherRepository` in the test sources). Real vouchers and receipts never enter the repository.

Planned but not yet created: Google sign-in (`play-services-auth` is in the dependencies), reminders (notification + Gmail API), encrypted backup file (`add-voucher-backup`).

## Git flow

Full rules in `CONTRIBUTING.md`; specs in `openspec/specs/` (`git-branching-workflow`, `ci-pipeline`, `release-versioning`, `voucher-wallet`, `voucher-ocr`, `app-theme`, and `release-signing` in the change `add-release-signing` until it is archived). The essentials:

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
