<img src="app/src/main/ic_launcher-playstore.png" width="80" alt="Planning Pocket app icon">

# Planning Pocket

Planning Pocket helps you answer three everyday questions on Android: how much you have, where your money went, and how close you are to your budget. The Home screen brings balances, category spending, and recent transactions together for the selected currency.

## Install on Android

[Download Planning Pocket 1.0 for Android](https://github.com/devbybappi/Planning-Pocket/releases/download/v1.0/PlanningPocket-1.0.apk)

Open the APK on a phone running Android 7.0 or newer. If prompted, allow installation from the browser or file manager you used to open it.

## Features

| Area | What you can do |
| --- | --- |
| Transactions | Record income and expenses, browse by calendar date, and search, filter, edit, or delete entries. |
| Budgets | Set monthly and category budgets. Track spending separately for each currency. |
| Planning | Track savings goals, write notes, and schedule one-time or recurring reminders. Goal contributions track progress independently of the available balance. |
| Backups | Export transactions to CSV, or use JSON to back up and restore local records. |

The interface supports English and Bangla, with light, dark, and system appearance settings. Firebase handles sign-in. Room stores financial records locally on the device, separately for each verified account.

## Run locally

1. Open the project in Android Studio with Android SDK 37 installed.
2. In your Firebase project, register the Android package `com.bappi.planningpocket`. Enable the Email/Password and Google sign-in providers. For Google sign-in, register the SHA-1 fingerprint of the certificate used to sign your build.
3. Download the resulting Android client configuration to `app/google-services.json`.
4. Sync Gradle and run the app on Android 7.0 (API 24) or newer. Use a device with Google Play services for Google sign-in.

## Build and test

From the project root on Windows:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. On macOS or Linux, use `./gradlew`.

The app uses Kotlin, Jetpack Compose, Room, and Firebase Authentication. The [classroom demo guide](SUBMISSION.md) includes a walkthrough and the results of the device checks.
