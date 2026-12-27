# Liora

A native Android personal life journal and tracker. Liora is the product name used in the Android launcher, app interface, and release APK artifact.

## Product principles
- Practical everyday tool; no RPG, fantasy, character progression, quests, or game mechanics.
- Warm Botanical visual identity: warm cream, sand, muted olive, terracotta, and earth brown.
- Manual light/dark theme selection.
- Bad Script typography throughout the interface, with Cyrillic and Latin support.
- Local-first storage. Existing user data must be preserved through Room migrations.

## Main product modules
1. Today — daily overview and quick actions.
2. Habits — configurable daily, weekly, and monthly targets with completion history.
3. Commitments — start/pause/resume counters for long-term personal commitments.
4. Tasks — dated and undated tasks, priorities, and completion state.
5. Nutrition — built-in food and meal logging with calories, protein, fat, and carbohydrates; meal types and gram amounts.
6. Workouts — quick logging and detailed mode with exercises, sets, reps, weights, cardio distance/time, duration, calories, and notes.
7. Diary — dated daily entries and mood.
8. Photos — multiple photo attachments for workout and diary entries.
9. Calendar — unified date-based view across tasks, habits, meals, workouts, and diary.
10. Statistics — weekly/monthly trends for habits, nutrition, and workouts.

## Data layer status
- Kotlin + Jetpack Compose Android application.
- Room database currently uses schema version 6. Migrations 1→2→3→4→5→6 are registered; migration 5→6 adds commitment pause bookkeeping without deleting existing records.
- Version 1 to 2 migration preserves existing habits, logs, commitments, and tasks while adding checklists.
- Version 2 to 3 migration adds nutrition entries, workout sessions and exercises, daily diary entries, and polymorphic media attachments.
- Nutrition is tracked natively in this app. EatFit integration is not assumed; any future import must be verified and optional.

## Current implementation notes
- Nutrition values are stored per entry, with a gram amount and macros.
- Workout sessions support both `quick` and `detailed` modes.
- Photos are represented as URI attachments associated with a diary or workout record. The UI must use Android's photo picker and persist URI permissions or copy selected media into app-managed storage.
- Calendar supports day-by-day navigation and reads persisted habit logs, tasks, meals, workouts, steps, and diary entries.
- Statistics include persisted weekly nutrition totals, workout duration/count, step history, task completion, and habit logs.
- Any schema change must include a tested Room migration; never use destructive migration.

## Build
Requires JDK 17, Android SDK, and Gradle 8.9.

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/Liora.apk`.

## Remaining work before a final release
- Photo picker, attachment previews, and durable media access for workouts and diary.
- Full edit flows for existing habits, tasks, meals, workouts, and diary entries.
- Monthly trend views, richer charts, recurring tasks, and reminders.
- Backup/export and restore, plus an Android home-screen widget.
- Automated Room migration and UI scenario tests, followed by installation and manual testing on a physical Android device.
