# Planning Pocket submission guide

## Demo sequence

1. Register with an inbox you can access; confirm password validation. Open the Firebase verification email link, then return to the app and confirm verification. Google sign-in is also available.
2. On Home, set a monthly budget and add one income and one expense in the same currency. Check balance, spending breakdown and budget progress.
3. Open transaction history; search, filter, edit and delete the demo transaction. Check Calendar for dated transactions.
4. Create a goal and record a contribution. Check that the available balance decreases by the contribution and monthly spending stays unchanged.
5. Create and edit a note. In More, demonstrate theme, currency, category budgets, categories and reminders.
6. Export a JSON backup for full local records or CSV for transactions. Keep backups private.

## Build and install

For the classroom demo, install the included PlanningPocket-demo.apk on an Android 7.0 or newer device. To build from source, open the PlanningPocket project root in Android Studio with the configured Android SDK and JDK. Firebase configuration is in `app/google-services.json`.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain
```

Install `app/build/outputs/apk/debug/app-debug.apk` for the classroom demo. This is a debug-signed APK, not a Play Store release. Google sign-in on a separately signed APK requires that signing certificate to be registered in Firebase.

## Data and scope

- Records are stored locally with Room and separated by Firebase UID. They are not synced to the cloud. Older pre-Firebase records remain separate.
- Authentication needs internet access. Existing verified sessions can reopen the local app.
- Reminder delivery depends on Android notification permission and system scheduling; timing is inexact.
- Payment integration is excluded at the project owner's request. Transaction payment-method labels are bookkeeping fields only.
- Verification uses a Firebase email link. Numeric email/phone OTP is excluded at the project owner's request; do not present the link flow as numeric OTP.

## Validation status

- Live Google sign-in and live email registration/verification have been checked.
- The main device flow test passed on the verified email account, including expense/income entry, editing and deletion.
- Separate account-storage and local Firebase Authentication emulator tests passed previously.
- Latest build and 44 unit tests pass. Android lint reports zero errors and 46 non-blocking warnings. Focused account-storage and Google sign-in cancellation device tests pass.
- Signup recovery tests pass: a created account can continue to verification after a later failure, and a failed resend stays retryable.
- Inactive-account reminder isolation passes with an isolated in-memory database: no notification is posted and the due reminder stays unconsumed. A live switch from the verified email account to Google opened the correct account with its own appearance preference. Returning to the email account restored its Dark preference. The original device appearance setting was then restored and Home reopened.
- Numeric OTP and payments are excluded from the agreed submission scope.

Never include passwords, account tokens or signing-key secrets in submission files.
