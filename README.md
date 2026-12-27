# Personal Tracker — working title

A native Android personal life journal and tracker. The final product name is intentionally pending the user's choice.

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
- Room database currently uses schema version 3.
- Version 1 to 2 migration preserves existing habits, logs, commitments, and tasks while adding checklists.
- Version 2 to 3 migration adds nutrition entries, workout sessions and exercises, daily diary entries, and polymorphic media attachments.
- Nutrition is tracked natively in this app. EatFit integration is not assumed; any future import must be verified and optional.

## Implementation notes
- Nutrition values are stored per entry, with a gram amount and macros.
- Workout sessions support both `quick` and `detailed` modes.
- Photos are represented as URI attachments associated with a diary or workout record. The UI must use Android's photo picker and persist URI permissions or copy selected media into app-managed storage.
- Calendar and analytics must query the persisted records rather than showing mock data.
- Any schema change must include a tested Room migration; never use destructive migration.

## Build
Requires JDK 17, Android SDK, and Gradle 8.9.

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Remaining implementation phases
- Compose screens and navigation for nutrition, workouts, diary, and calendar.
- Photo picker and attachment management.
- Warm Botanical light/dark themes and manual theme settings.
- Apply Bad Script consistently to all Material typography and custom text.
- Charts, date navigation, recurring task support, reminders, export/backup, widget.
- UI and database migration tests.
