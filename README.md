# Personal Tracker

A native Android personal tracker focused on habits, commitments, tasks, and daily progress.

## Product principles
- Tracker first: no RPG, fantasy, character progression, quests, or game mechanics.
- Calm, modern, friendly visual design.
- Local-first storage: personal records stay in the app database on the device.

## Included in the first implementation
- Kotlin + Jetpack Compose Android application.
- Room database for habits, daily habit logs, commitments, and tasks.
- Today dashboard with habit progress, open tasks, and active commitments.
- Habits with daily, weekly, or monthly target settings and daily completion counts.
- Commitments with start timestamp, elapsed-time display, pause/resume.
- Tasks with inbox, completion filters, and priority.
- Basic progress overview.
- GitHub Actions workflow that builds and uploads a debug APK artifact.

## Build
Requires JDK 17, Android SDK, and Gradle 8.9.

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Next iteration
- Date picker and due-date editing for tasks.
- Weekly/monthly target-period accounting and full analytics charts.
- Export/import and backup.
- Reminders and widgets.
- UI tests and accessibility review.
