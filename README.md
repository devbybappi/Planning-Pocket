<img src="app/src/main/ic_launcher-playstore.png" width="80" alt="Planning Pocket app icon">

# Planning Pocket

Planning Pocket helps you answer three everyday questions on Android: how much you have, where your money went, and how close you are to your budget. The Home screen brings balances, category spending, and recent transactions together for the selected currency.

## Install on Android

[Download Planning Pocket 1.0 for Android](https://github.com/devbybappi/Planning-Pocket/releases/download/v1.0-local/PlanningPocket-1.0-local.apk)

This is the first login-free edition (Android build 3). If you use the earlier 1.0 or 1.1, export a JSON backup for each account you want to keep before updating. Leave your preferred verified account signed in and choose **Update** when installing.

Open the APK on a phone running Android 7.0 or newer. If prompted, allow installation from the browser or file manager you used to open it.

## Features

| Area | What you can do |
| --- | --- |
| Transactions | Record income and expenses, browse by calendar date, and search, filter, edit, or delete entries. |
| Budgets | Set monthly and category budgets. Track spending separately for each currency. |
| Planning | Track savings goals, write notes, and schedule one-time or recurring reminders. Goal contributions set aside available money in the selected currency. |
| Backups | Export transactions to CSV, or use JSON to back up and restore local records. |

The interface supports English and Bangla, with light, dark, and system appearance settings. You can skip the introduction and use every feature without an account. Tap the profile icon on Home or open More to add or clear an optional name and email. Room stores records on this device. Anyone who can open the app on your unlocked phone can see them. Export a JSON backup before uninstalling.

On upgrade, the app keeps the previously active verified profile if its session was approved. Otherwise it starts with a separate local store. Other accounts remain on disk and are not combined or selectable.

## Run locally

1. Open the project in Android Studio with Android SDK 37 installed.
2. Place the original Android client configuration in `app/google-services.json` for the legacy session migration. The app does not require login providers to be enabled for local use.
3. Sync Gradle and run on Android 7.0 (API 24) or newer.

## Build and test

From the project root on Windows:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. On macOS or Linux, use `./gradlew`.

The app uses Kotlin, Jetpack Compose and Room. Firebase Authentication is retained for one-time migration of an existing session.
