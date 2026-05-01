# Habit Tracker Play Store Release Guide

## Current local release status

Checked on 2026-05-01:

- `:app:testDebugUnitTest` passed
- `:app:assembleDebug` passed
- `:app:assembleDebugAndroidTest` passed
- `:app:lintDebug` passed with warnings only, no errors
- `:app:bundleRelease` compiled through R8/desugaring and failed only at signing because `keystore.properties` is missing

Local artifacts already available:

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Android test APK: `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`
- Lint report: `app/build/reports/lint-results-debug.html`
- Unit test report: `app/build/reports/tests/testDebugUnitTest/index.html`
- Release mapping files: `app/build/outputs/mapping/release/`

## What is still required before Play upload

1. Create your upload keystore and add `keystore.properties`.
2. Build a signed release App Bundle (`.aab`).
3. Prepare the Play Console store listing assets.
4. Publish a privacy policy URL.
5. Complete the Play Console Data safety and app access declarations.
6. Run connected/instrumented tests on at least one current Android device or emulator.

## Step 1: create the Play upload key

From the project root:

```powershell
keytool -genkeypair -v `
  -keystore habit-tracker-release.jks `
  -keyalg RSA `
  -keysize 2048 `
  -validity 10000 `
  -alias habit-tracker
```

Then create `keystore.properties` in the repo root using `keystore.properties.template` as the base:

```properties
storeFile=D:\\Habit Tracker Android App\\habit-tracker-release.jks
storePassword=your-store-password
keyAlias=habit-tracker
keyPassword=your-key-password
```

Keep this file private. It is ignored by `.gitignore`.

## Step 2: run the release checks

One-command verifier:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\playstore-release-check.ps1
```

This writes a timestamped summary into:

`test-artifacts/playstore-release/<timestamp>/`

If you only want the final bundle after all checks are green:

```powershell
$env:JAVA_HOME="D:\Habit Tracker Android App\jdk-17.0.10+7"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat :app:bundleRelease --console=plain
```

Expected output bundle:

`app/build/outputs/bundle/release/app-release.aab`

## Step 3: Play Console configuration

In Play Console:

1. Create the app.
2. Default language: English (or your preferred store language).
3. App name: `Habit Tracker - Daily Goals`
4. Category: `Health & Fitness`
5. App type: `App`
6. Free or paid: choose once carefully because it cannot be changed later.

Recommended first rollout:

1. Enable Play App Signing.
2. Upload the signed `app-release.aab`.
3. Start with `Internal testing`.
4. Verify install, upgrade, onboarding, reminders, calendar sync, and notification action behavior.
5. Promote to `Closed testing`, then `Production`.

## Step 4: store listing assets you still need

Minimum assets to prepare:

- App icon: 512 x 512 PNG
- Feature graphic: 1024 x 500 PNG
- At least 2 phone screenshots
- Optional 7-inch and 10-inch tablet screenshots if you want tablet distribution polish
- Short description: up to 80 characters
- Full description: up to 4000 characters
- Privacy policy URL

Suggested short description:

`Build daily routines with reminders, streaks, stats, and calendar sync.`

Suggested full description:

`Habit Tracker helps you build better daily routines with flexible reminders, simple progress tracking, completion streaks, and visual stats. You can create habits, mark them complete from notifications, review progress on the calendar and statistics screens, and optionally sync reminders to your device calendar. The app also offers optional onboarding details to personalize habit suggestions, while your data stays on your device unless you choose to sync with system features such as calendar or activity recognition.`

## Step 5: privacy policy and Data safety

Use `docs/privacy-policy.md` as the source for your hosted privacy policy.

Based on the current codebase, the app appears to:

- Store user-entered profile data locally on device
- Store habit data locally on device
- Request notifications for reminders
- Optionally access calendar to create reminder events
- Optionally use activity recognition for habit suggestions
- Not contain Firebase Analytics, Crashlytics, ads, login, backend sync, or custom network APIs

Important Play Console declaration note:

The onboarding flow stores personal and potentially health-related information such as age, gender, weight, height, smoking/alcohol preferences, chronic disease notes, medication time, and location text. Even if that data stays on-device, you still need to disclose collection in the Data safety form because the app collects it from the user.

## Step 6: permission justifications to keep handy

- `POST_NOTIFICATIONS`: used for habit reminder notifications.
- `SCHEDULE_EXACT_ALARM`: used to schedule reminders at the exact time chosen by the user, with inexact fallback when not granted.
- `READ_CALENDAR` and `WRITE_CALENDAR`: optional calendar sync for user-created habit reminders.
- `ACTIVITY_RECOGNITION`: optional activity-based habit suggestions.
- `RECEIVE_BOOT_COMPLETED`: re-register reminders after device reboot.

## Step 7: manual checks before production

Run these on a real device if possible:

1. Fresh install and onboarding
2. Create, edit, and delete habits
3. Reminder notification appears on time
4. "Mark as Complete" action works from the notification
5. Reboot device and confirm reminders still work
6. Deny notifications and confirm no crash
7. Deny exact alarms and confirm fallback scheduling still works
8. Grant calendar access and verify calendar event creation
9. Grant activity recognition and verify suggestions still behave correctly
10. Upgrade install over an older build and confirm existing data survives

There is already a test matrix for this in `docs/playstore-prelaunch-test-matrix.md`.

## Warnings worth reviewing

These do not currently block release, but they should be reviewed:

- Lint reports 44 warnings, mostly dependency updates and unused resources
- Release build shows a deprecation warning for `fallbackToDestructiveMigration()`
- Release minification logs one Google Play services R8 warning, but compilation still completes
- Connected device tests were not rerun as part of this release prep

## Final upload command after signing is ready

```powershell
$env:JAVA_HOME="D:\Habit Tracker Android App\jdk-17.0.10+7"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat clean :app:bundleRelease --console=plain
```
