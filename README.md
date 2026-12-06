# Youssef Daily Tasks — native Android

A real Android app for daily tasks, with a real ringing alarm. Kotlin, Jetpack Compose,
Room, AlarmManager. This is the native replacement for the earlier browser app: it does
not wrap the web app, it is a separate Android application with its own database.

## What it does

**Four statuses, exactly:** Completed, In progress, Not completed, Fixed. Chosen in the
create and edit screen, saved with the task, and the dashboard shows one section per status.
Saving a new status moves the task to that section and updates the counts at the top.

**Permanent history.** Every task stays in the Room database whatever its status. Each
status change appends a row to `status_changes`; rows are never updated or removed.
`createdAt` is written once at creation and is never touched by an edit. `updatedAt` and
`statusChangedAt` record the last edit and the last status change. The only delete in the
app is an explicit, confirmed "Delete this task permanently".

**A real alarm, not a notification.** `AlarmManager.setAlarmClock()` with a full-screen
intent activity. When an alarm fires: the phone wakes, a full-screen alarm takes over the
lock screen, the alarm tone plays through the speaker at alarm volume, the phone vibrates,
and Stop and Snooze are the only two things on screen. It works with the app backgrounded
or closed. Alarms are rebuilt from the database after a reboot.

**Repetition.** Per task: 2, 3, 5 or 8 alarms, exactly two hours apart, the count including
the first. The plan is written to `scheduled_alarms` before it is handed to AlarmManager, so
a reboot, an edit, or a second save cannot duplicate or lose an alarm. Completed and Fixed
cancel the remaining alarms for that task.

## Build

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk     # platform 34, build-tools 34.0.0
./gradlew :app:assembleDebug                 # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease               # app/build/outputs/apk/release/app-release.apk
./gradlew :app:testDebugUnitTest             # 30 tests, includes rendered screenshots
```

`local.properties` holds `sdk.dir`; it is not committed.

The release build is signed with the local debug key so the APK installs straight onto a
phone. Replace `signingConfig` in `app/build.gradle.kts` with a private keystore before
publishing anywhere.

## Database

Room, database `youssef-tasks.db`, **schema version 1**. There was no earlier Android app
and therefore no earlier Room database: the previous product was a web app with browser
storage, so there is nothing to migrate from and version 1 is the initial schema.
Destructive fallback is deliberately not configured, so any future schema change without a
Migration fails loudly instead of wiping tasks. Add migrations to `AppDatabase.MIGRATIONS`.
Exported schemas are in `app/schemas/`.

Tables:
- `tasks` — title, notes, status, reminder settings, createdAt, updatedAt, statusChangedAt
- `status_changes` — append-only history, foreign key to tasks (no cascade delete)
- `scheduled_alarms` — one row per alarm handed to AlarmManager; unique index on
  (taskId, kind, sequence)

## Android settings the user must enable

The app shows these in Settings, with a button per item, and a banner on the dashboard when
anything is missing. Without them the alarm still fires, but Android may delay it or keep
its screen hidden.

1. **Notifications** (Android 13+). Asked on first use. Without it the alarm rings but its
   screen will not appear.
2. **Alarms and reminders / exact alarms.** Settings > Apps > Youssef Daily Tasks > Alarms
   and reminders. This is the exact-alarm permission. Without it Android may delay an alarm.
3. **Full-screen notifications** (Android 14+). Settings > Apps > Youssef Daily Tasks >
   Full-screen notifications, so the alarm can take over a locked screen.
4. **Battery.** Settings > Battery > Battery optimisation > Youssef Daily Tasks > Don't
   optimise. Xiaomi, Samsung, Oppo and Vivo also have an "Autostart" switch that must be on.
5. **Do Not Disturb.** Allow alarms through DND, or the sound is muted.

## Tests

`./gradlew :app:testDebugUnitTest` runs:

- `AlarmTimesTest` — the 2/3/5/8 sequences and the exact two-hour spacing.
- `TaskRepositoryTest` — creation stamps, creation date preserved across edits, history
  appended on status change and not on other edits, per-status counts, reminder settings.
- `ReminderCoordinatorTest` — alarm counts and spacing, no duplicates on re-save, cancel on
  Completed and Fixed, keep on Not completed, snooze replaces itself, reboot restore and
  stale-alarm handling.
- `ScreenshotTest` — renders the real screens off-device and writes PNGs to
  `app/build/screenshots/`.

Not tested: the alarm has **not** been verified ringing on a physical phone. No device was
available in the build environment. Sound, vibration, the lock-screen takeover and
post-reboot firing need one manual check on the phone (see below).

## Manual check on the phone (5 minutes)

1. Install the APK, open the app, allow notifications when asked.
2. Settings > enable exact alarms, full-screen notifications, and battery "Don't optimise".
3. Create a task with a reminder two minutes ahead, 2 times. Lock the phone.
4. At the minute: the phone rings, the alarm screen appears over the lock screen, Stop and
   Snooze work, Snooze re-rings ten minutes later.
5. Reboot the phone, wait for the second alarm: it still rings.
6. Mark the task Completed: the remaining alarm is cancelled.
