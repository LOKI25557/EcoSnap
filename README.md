# EcoSnap & Segregate

**Tagline:** Snap. Sort. Sustain.

## Project Overview
EcoSnap is an AI-powered smart waste management and recycling assistant that helps users classify waste items, follow category-specific disposal instructions, track environmental impact and EcoPoints, locate nearby recycling and e-waste facilities, request pickups, and submit community reports.

## Repository Structure
- `android-native/` — Primary native Android application (**Kotlin**, **Jetpack Compose**, **Hilt**, **Room**, **DataStore**, **WorkManager**, **CameraX**, **ML Kit**, **LiteRT**, **Maps Compose**, **Firebase SDK**).
- `ai-engine/` — TensorFlow/Keras waste classification training, preprocessing, evaluation, and TFLite conversion scripts & validation reports.
- `backend/` — Firebase Firestore & Storage security rules and Cloud Functions.
- `mobile-app/` — Legacy React Native / Expo TypeScript implementation, preserved intact as a functional reference (`linguist-detectable=false` in `.gitattributes`).
- `docs/` — Architecture, validation, audit, and native Kotlin migration reports (including [native_kotlin_migration_report.md](docs/native_kotlin_migration_report.md)).

## Key Features (Native Android `com.ecosnap.app`)
- **On-Device AI Waste Classifier:** CameraX preview, Photo Picker (`PickVisualMedia`), and ML Kit barcode scanning integrated with Google LiteRT (`assets/models/waste_classifier.tflite`, `[1,224,224,3]` Float32 RGB `pixel / 255.0f` -> `[1,8]` Softmax across Plastic, Paper, Glass, Metal, Cardboard, Organic, Battery, and E-waste, plus `UNKNOWN` confidence threshold `0.30`).
- **Offline-First Persistence & Cloud Sync:** Room (`ecosnap_native.db`), Preferences DataStore (`ecosnap_prefs`), WorkManager background push/pull sync (`OfflineSyncWorker`), reminder scheduling (`ReminderNotificationWorker`), and Storage Access Framework JSON/CSV export & backup/restore.
- **Google Maps & Facilities:** Google Maps Compose with user location, facility category filters, search, facility details & community reviews, distance calculation, and navigation intents.
- **User Profile, Gamification & Analytics:** EcoPoints, streaks, badges, challenges, achievements, customizable sustainability goals (Profile & Impact screens), profile avatar upload/offline persistence, Firebase Authentication, and Guest mode.

## Privacy & Permissions
- **Camera:** Used by CameraX for live waste and barcode scanning.
- **Location:** Used to compute distances to nearby recycling facilities and show current location on the map; degrades gracefully offline with cached facilities.
- **Notifications:** Used for optional daily, streak, and challenge reminders via WorkManager.

## Native Android Setup & Build Commands
1. Open or navigate to `android-native/`.
2. Configure SDK path and API keys in `android-native/local.properties` (see [local.properties.example](android-native/local.properties.example)) or `mobile-app/.env` (both remain gitignored).
3. Run verification & build tasks from `android-native/`:
   ```powershell
   .\gradlew.bat :app:compileDebugKotlin --no-daemon
   .\gradlew.bat :app:testDebugUnitTest --no-daemon
   .\gradlew.bat :app:compileDebugAndroidTestKotlin --no-daemon
   .\gradlew.bat :app:assembleDebug --no-daemon
   ```

## Branch Strategy
- `main` — Stable baseline releases
- `dev` — Active integration branch (native Kotlin migration + preserved modules)
- `loki` / feature branches — Development & migration workstreams
