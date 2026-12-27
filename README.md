# Liora

Liora is a native Android personal tracker and daily journal. It is a practical everyday app, not an RPG or game.

## Product design
- Warm Botanical palette: warm cream, sand, muted olive, terracotta, and earth brown.
- Manually switchable Warm Botanical light and Forest Night dark themes.
- Bad Script typography with Latin and Cyrillic support.
- Local-first Room database. Database migrations are explicit; destructive migration is disabled.

## Main modules
1. Today dashboard and quick actions.
2. Habits with configurable targets and completion history.
3. Commitments with elapsed-time counters and pause/resume.
4. Tasks with due dates, priorities, completion, editing, and reminders.
5. Nutrition with meals, gram-based portions, calories, protein, fat, and carbohydrates; custom foods, barcode lookup, USDA FoodData Central and Open Food Facts search.
6. Workouts with quick and detailed logging, exercise sets/reps/weights, cardio data, editing, and photo attachments.
7. Diary with dated entries, mood, editing, and photo attachments.
8. Calendar with day navigation and combined activity history.
9. Statistics with selectable weekly and 30-day summaries, including nutrition, workouts, steps, tasks, and habits.
10. Manual step tracking with a configurable daily goal.
11. Notes and checklists.
12. Local database backup and restore.

## Data and privacy
- Kotlin, Jetpack Compose, Room, WorkManager.
- USDA API key is stored using AndroidX EncryptedSharedPreferences; do not commit API keys.
- Photo selection uses Android's document picker and takes persistable read permission where supported. Photo attachment records store content URIs in the local database.
- A database backup preserves database rows and attachment URI strings, but does **not** package the original photo files or guarantee those URIs will work on another device. Keep original photos separately.
- Nutrition and tracker records are stored locally. Food search requires internet access.

## Build variants
- Debug APK: `gradle --no-daemon assembleDebug`.
- Signed release APK: `gradle --no-daemon assembleRelease` after supplying the signing environment variables below.
- Release version: 1.0.1 (versionCode 2).

### Signing a release
Never commit the keystore or passwords to the repository. The Gradle release build reads:
- `LIORA_KEYSTORE_FILE`
- `LIORA_KEYSTORE_PASSWORD`
- `LIORA_KEY_ALIAS`
- `LIORA_KEY_PASSWORD`

The GitHub Actions workflow `.github/workflows/release.yml` is manually triggered. Configure these repository Actions secrets:
- `LIORA_KEYSTORE_BASE64` — base64-encoded upload keystore file.
- `LIORA_KEYSTORE_PASSWORD`
- `LIORA_KEY_ALIAS`
- `LIORA_KEY_PASSWORD`

The workflow fails rather than silently producing an unsigned artifact if any signing secret is missing. Keep a secure offline copy of the keystore and its passwords: losing the signing key can prevent seamless app updates.

## Release verification status
A successful CI debug build confirms compilation and packaging only; it is not proof of correct runtime behavior. Before publishing a production release:
- Run the signed release workflow and verify the APK signature.
- Install on a physical Android device and exercise first launch, database persistence, app restart, and upgrade from the previous installed build.
- Test Room migrations with representative databases from earlier schema versions.
- Test photo selection, app restart, deletion, and behavior after backup restore or moving to another device.
- Test USDA key storage, offline behavior, barcode scanning, nutrition calculations, task reminders, and all create/edit/delete flows.
- Check accessibility and legibility of Bad Script at small sizes on different Android screen sizes.

## CI
The regular Android CI workflow builds and uploads a **debug** APK. It must not be presented as a signed production release.
