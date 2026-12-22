# MyBudget

Offline-first personal finance and project tracking for Android. The app stores data locally in SQLite through Room; it has no server, account system, cloud sync, AI, analytics SDK, or bank/SMS access.

> **Status:** early MVP (0.1.0), not a complete finance product. The core money, project-tree, filtering, and backup-format services are implemented with tests. Several requested product features are not yet exposed or implemented; see [Current scope](#current-scope).

## Features

- Kotlin, Jetpack Compose, Material 3, Android 8.0+ (API 26+), English and Arabic resource sets with Android RTL support.
- Local Room database with accounts/currencies, hierarchical projects and categories, transactions, tags (many-to-many), and dated exchange rates.
- Integer minor-unit amounts and `BigDecimal` operations. Mixed-currency totals are rejected; a missing historical conversion rate is an explicit error.
- Project tree validation for three levels, missing parents, inconsistent levels, and cycles.
- Search/filter domain service with text scopes, amount/date/type/account/project/category/tag filters, AND/OR tags, attachment and recurrence flags.
- Versioned JSON backup model and transaction CSV parser/exporter, including quoted CSV values and import duplicate preview.
- Local daily reminder scheduling API and a home-screen expense summary widget.
- Unit tests for money precision, missing exchange rates, filtering, and CSV/JSON round trips.

## Build

Requirements: JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0.

```sh
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. A GitHub Actions workflow runs tests, builds the APK, and publishes it as a workflow artifact.

## Architecture

```text
app/src/main/java/org/openbudget/
  data/       Room entities, DAO, database, migrations, backup codecs
  domain/     exact money, project-tree validation, transaction filtering, reminders
  widget/     Android AppWidget provider
  MainActivity.kt  Compose UI
```

The UI talks to the Room DAO using Kotlin Flows and coroutines. Domain services are independent of Android UI and are unit-testable. The database is local-only; no `INTERNET` permission is declared.

## Current scope

This initial release is not a claim that every requested product feature is complete. The UI currently supports quick income/expense entry and a basic overview/search. The domain supports transfers, but transfer entry and account/project/category/tag management screens are not yet present. The backup codec currently supports a full JSON data model, while CSV is transaction-focused; import preview is not yet a full transactional database-import wizard. Saved searches, richer charts and project roll-ups, recurring transaction automation, budget alerts, configurable reminder UI, biometric/app lock, and encrypted AES-GCM/Argon2id backup are not implemented yet. Do not rely on this MVP as the only copy of business-critical financial records.

Currency rates must be explicitly provided by the user; no rate is fetched or assumed. The first launch creates a local USD cash account as a starter account.

## Privacy and permissions

All records remain on-device. There is no network permission. Notifications are local and require notification permission on Android 13+. The widget reads the local database and opens the app when tapped.

## License

Released under the MIT License; see [LICENSE](LICENSE).
