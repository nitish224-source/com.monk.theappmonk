# Habit Tracker Play Store Pre-Launch Test Matrix

## Scope
- Validate crash safety and behavior around reminder notification action **Mark as Complete**.
- Validate release-readiness checks required before Play Console upload.

## Quick Start (Device Crash Test Harness)
Run from repo root:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\device-notification-crash-test.ps1 -BuildApkIfMissing
```

Optional flags:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\device-notification-crash-test.ps1 `
  -DeviceSerial <serial> `
  -PackageName com.habittracker.daily.debug `
  -RunConnectedTests
```

Outputs are written to:

`test-artifacts/notification-crash/<timestamp>/`

Files:
- `summary.json`
- `analysis.txt`
- `device-logcat.txt`
- `logcat-stderr.txt`
- `connectedDebugAndroidTest.txt` (if `-RunConnectedTests`)

## Targeted Instrumentation Receiver Test
Run only the new receiver regression class:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.habittracker.reminder.MarkCompleteReceiverInstrumentationTest
```

This validates the same broadcast path used by the notification action.

Run only the UI Automator end-to-end notification-action test:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.habittracker.reminder.NotificationActionEndToEndTest
```

## Core Notification Regression Cases

| ID | Scenario | Steps | Expected |
|---|---|---|---|
| N1 | Background mark complete | Create habit due in 1-2 min, background app, tap notification action | No app crash; habit marked complete for today; notification cleared |
| N2 | App cold start from launcher after N1 | After tapping action, open app from launcher | App opens normally; no startup crash; completion visible |
| N3 | Rapid multi-tap on action | Tap action button 2-3 times quickly | No crash; only one completion record for that date |
| N4 | Two reminders at same minute | Create two habits with same reminder time; tap action on each | No crash; both habits completed once; correct notifications dismissed |
| N5 | Device reboot before reminder | Reboot, wait for reminder, tap action | No crash; reminder works after reboot and action completes habit |
| N6 | Exact alarm permission denied | Deny Alarms & reminders special access, schedule reminder, tap action | Reminder still arrives (inexact window allowed), no crash on action |
| N7 | Notification permission denied (Android 13+) | Deny notifications and schedule reminder | App does not crash; no notification shown; app remains functional |
| N8 | Doze/idle condition | Lock device and wait in idle, then interact with reminder | No crash; action works when notification delivered |
| N9 | Upgrade install path | Install old build, then install new debug build, trigger reminder and action | No startup crash; no action crash; data remains readable |
| N10 | Date/timezone boundary | Change timezone/date boundary around reminder and tap action | No crash; completion writes to correct logical day |

## Play Store Deployment Readiness Cases

| ID | Check | Command/Action | Pass Criteria |
|---|---|---|---|
| P1 | Unit tests | `./gradlew :app:testDebugUnitTest` | 0 failures |
| P2 | Lint | `./gradlew :app:lintDebug` | 0 errors (warnings triaged) |
| P3 | Debug APK | `./gradlew :app:assembleDebug` | APK generated |
| P4 | AndroidTest APK compile | `./gradlew :app:assembleDebugAndroidTest` | androidTest APK generated |
| P5 | Connected tests | `./gradlew :app:connectedDebugAndroidTest` | Pass on at least 1 physical/emulator device |
| P6 | Release bundle (signed) | `./gradlew :app:bundleRelease` | Signed `.aab` generated |
| P7 | Target API policy | Verify `targetSdk` and `compileSdk` in build config | Meets current Play target API requirement |
| P8 | App signing | Verify upload key / Play App Signing setup | No signing failures in CI/release |
| P9 | Data safety form | Declare data collection/sharing based on actual permissions/APIs | Play Console declaration matches app behavior |
| P10 | Sensitive permissions justification | Review exact alarm, activity, calendar permission usage | Permissions are justified and policy-compliant |

## Pre-Submission Evidence Checklist
- Attach `summary.json` from at least 3 devices/API levels (for example Android 13, 14, 15).
- Keep one `device-logcat.txt` per run with no app fatal exception around notification action.
- Keep screenshot/video proof for N1, N3, N5.
- Archive test command outputs for P1-P6.
- Include Data safety questionnaire draft and permission rationale text reviewed by product/legal.
