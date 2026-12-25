# MyBudget

Offline-first personal finance and project tracking for Android. Records stay in local SQLite through Room; the app has no user accounts, cloud sync, AI, analytics SDK, bank/SMS access, or network permission.

> **Status:** 0.2.0, an actively developed open-source release. Includes multi-account local tracking, three-level projects, income/expense/transfers, categories and tags, filtering, summaries, backup/restore, and local reminders. It is not yet a regulated accounting product; see [Known limitations](#known-limitations).

## Features

- Kotlin, Jetpack Compose and Material 3, Android 8.0+ (API 26+), English and Arabic resource sets with native RTL layout. Android 12+ uses Material You dynamic colors.
- Room persistence for multi-currency accounts, three-level projects and categories, transactions, many-to-many tags, and dated exchange rates.
- Integer minor-unit amounts and `BigDecimal` operations. Currency-specific balances stay separate, cross-currency transfers require an explicit matching currency, and missing historical rates are never assumed to be 1:1.
- Transfer pairs are recorded atomically and excluded from income/expense analytics while still adjusting each account balance.
- Search by note, amount, project, category, tag, or account; filters for month/all time, type, account, project descendants, amount range, tag AND/OR, attachments, and recurring flags.
- Dashboard with account selection, recent activity and seven-day chart; monthly comparisons, category/project/tag breakdowns; hierarchical project rollups.
- Local JSON snapshot backup and restore, CSV transaction import/export, duplicate preview/skipping, and SAF file pickers.
- User-controlled local daily reminder and an Android home-screen expense widget.
- Unit tests for exact money, missing exchange rates, project-tree validation, filtering, and backup codecs.

## Build

Requirements: JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0.

```sh
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. A GitHub Actions workflow runs tests, builds the APK, and publishes it as a workflow artifact.

The latest public release APK is also checked in at [`dist/app-debug.apk`](dist/app-debug.apk); GitHub Releases provide the same build as a downloadable asset.

## Architecture

```text
app/src/main/java/org/openbudget/
  data/       Room entities, DAO, database, migrations, backup codecs
  domain/     exact money, project-tree validation, transaction filtering, reminders
  ui/         Compose dashboard, activity, projects, accounts, insights, settings
  widget/     Android AppWidget provider
  MainActivity.kt  activity entry point
```

The UI talks to the Room DAO using Kotlin Flows and coroutines. Domain services are independent of Android UI and are unit-testable. The database is local-only; no `INTERNET` permission is declared.

### Adding a translation

English in `app/src/main/res/values/strings.xml` is the fallback and source of truth for UI text. To add a language, create a matching `app/src/main/res/values-<language>/strings.xml` (for example `values-fr/strings.xml`) and translate each resource name from the English file without changing its name or format placeholders such as `%1$d`. Keep UI copy in string resources rather than hard-coding it in Kotlin; Android then selects the matching language and handles RTL for right-to-left locales.

## Known limitations

- Transfers currently require both accounts to use the same currency and decimal precision. The exchange-rate table and explicit conversion core are present, but there is no exchange-rate editor or converted cross-currency transfer UI.
- Recurring is a searchable transaction flag, not an automatic schedule generator. Budgets, threshold alerts, and saved filter presets are not yet implemented.
- JSON restore replaces the entire local database after preview. CSV is transaction-only, preserves the local account IDs, and does not import projects/categories/tags; use JSON for complete backup/restore.
- Attachments are represented in the model and searchable, but there is no attachment picker. Biometric/app lock and encrypted password-protected backup (AES-GCM/Argon2id) are not yet implemented.
- The insights screen currently provides monthly bars and ranked breakdowns; line, donut, and heatmap charts are future work.

Currency rates must be explicitly entered in a future rate-management screen; no rate is fetched or assumed. A local USD cash account is created on first launch as a starter account and can be supplemented by additional accounts.

## Privacy and permissions

All records remain on-device. There is no network permission. Notifications are local and require notification permission on Android 13+. The widget reads the local database and opens the app when tapped.

## License

Released under the MIT License; see [LICENSE](LICENSE).
