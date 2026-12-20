# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Current state

Skeleton only, not yet built. Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`), single `:app` module, Kotlin + Jetpack Compose, Room, minSdk 26 / compileSdk 35, package `com.example.tiketfuel` (placeholder; rename before release). Android Studio and the Android SDK are installed (SDK path in the untracked `local.properties`). Android Studio set the wrapper to Gradle 8.14.5 in `gradle-wrapper.properties`, but `gradlew`, `gradlew.bat` and `gradle-wrapper.jar` are not generated yet (task 2.1 of the `add-git-flow` OpenSpec change).

Commands (once the wrapper exists): `./gradlew :app:assembleDebug` to build, `./gradlew :app:testDebugUnitTest` for unit tests, `./gradlew :app:lintDebug` for lint, `./gradlew :app:installDebug` to install on a device. Single test: `./gradlew :app:testDebugUnitTest --tests "com.example.tiketfuel.SomeTest"`. Room schema JSON is written to `app/schemas/` on each build.

Layout: `data/db` (Room entity `Voucher`, `VoucherDao`, `TiketfuelDatabase`; amounts in euro cents, expiry in epoch millis), `ui` (Compose screens), `TiketfuelApplication` (holds the lazily built database), `MainActivity`. Planned but not yet created: OCR (ML Kit Text Recognition, on-device), Google sign-in (`play-services-auth` is in the dependencies), barcode (`zxing-core`), reminders (notification + Gmail API).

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
