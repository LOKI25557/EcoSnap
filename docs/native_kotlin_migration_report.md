# EcoSnap & Segregate — Native Android Kotlin Migration Report

**Project:** EcoSnap & Segregate (`Snap. Sort. Sustain.`)
**Application Module:** `android-native/` (`com.ecosnap.app`, `versionCode=2`, `versionName=2.0.0-native`)
**Legacy Reference:** `mobile-app/` (preserved intact)

---

## 1. Native Architecture Summary

The React Native / Expo client has been migrated to a 100% native Android Kotlin application with zero JavaScript, TypeScript, React Native, or Expo runtime dependencies:

- **UI Layer:** Jetpack Compose + Material 3 (`EcoSnapTheme`, Navigation Compose with 5 bottom tabs + Auth, Pickups, Reports, and Notifications routes)
- **State & DI:** MVVM + Clean Architecture with Hilt (`@HiltAndroidApp`, `@HiltViewModel`, `@Module`) and Kotlin Coroutines / `StateFlow`
- **Local Persistence & Sync:** Room (`ecosnap_native.db`), Preferences DataStore (`ecosnap_prefs`), WorkManager (`OfflineSyncWorker`, `ReminderNotificationWorker`), and Storage Access Framework (`OpenDocument`) JSON backup/restore + JSON/CSV export
- **AI & Vision Engine:** CameraX + Android Photo Picker (`PickVisualMedia`) + ML Kit Barcode Scanning + Google LiteRT `Interpreter` executing `assets/models/waste_classifier.tflite` (`[1,224,224,3]` Float32 RGB normalized `pixel / 255.0f` -> `[1,8]` Float32 Softmax)
- **Cloud Services:** Firebase Authentication, Cloud Firestore (`firestore.rules`-compliant writes), Firebase Storage (`users/{uid}/profile/...`, `waste/...`, `reports/...`), and Google Maps SDK / Maps Compose

---

## 2. Profile Avatar & Interactive Goal Editing

### Profile Avatar (`ProfileScreen.kt`, `GoalEditDialog.kt`, `ProfileRepository.kt`)
- Renders user avatar via Coil `SubcomposeAsyncImage` with loading indicator and default letter-initial circle fallback when absent or failing to load.
- Selecting **Add / Change Avatar** or tapping the avatar opens Android Photo Picker (`PickVisualMedia.ImageOnly`) and presents `AvatarPreviewDialog` to preview, replace, confirm save, or remove the avatar.
- Persists picked images into app-internal `filesDir/avatars/` storage and `PreferencesDataStore` (`profile_avatar_uri`) so offline/guest sessions survive restarts cleanly.
- For authenticated users, uploads via `FirebaseStorageDataSource.uploadProfileImage`, updates FirebaseAuth photo URI (`FirebaseAuthManager.updatePhotoUrl`), and updates Firestore `photoURL`/`avatar` via `FirestoreRemoteDataSource.updateUserProfileFields` while degrading gracefully offline.

### Sustainability Goal Editing (`SustainabilityGoalPreferences`, `EcoScoreAndAnalyticsCalculator.kt`)
- Editable goal targets (`dailyScanTarget`, `weeklyScanTarget`, `monthlyScanTarget`, `plasticGoalTarget`, `paperGoalTarget`, `weeklyDivertTarget`), validated to whole numbers in `1..1000`.
- Shared `GoalEditDialog` accessible from both **Profile** (`Sustainability Goals` card) and **Impact** (`Goals` header) with inline error messages, loading state, and reset-to-defaults action.
- Syncs allowed fields (`dailyGoal`, `weeklyGoal`, `monthlyGoal`, `plasticGoalTarget`, `paperGoalTarget`, `weeklyDivertTarget`) to Firestore without touching privileged `score`, `createdAt`, or `joinedDate` keys protected by `backend/firestore-rules/firestore.rules`.
- Reactively updates `AnalyticsViewModel`, `ProfileViewModel`, and `AppSessionViewModel` via DataStore/Repository flows.

---

## 3. Build, Automated Test & Verification Results

All Gradle commands ran sequentially inside `android-native/` after final code edits:

| Check | Outcome | Exact Output |
|---|---|---|
| `.\gradlew.bat :app:compileDebugKotlin --no-daemon` | Passed | Exit code `0` |
| `.\gradlew.bat :app:testDebugUnitTest --no-daemon` | Passed | Exit code `0` — **19/19 tests passed, 0 failures, 0 errors, 0 skipped** |
| `.\gradlew.bat :app:compileDebugAndroidTestKotlin --no-daemon` | Passed | Exit code `0` |
| `.\gradlew.bat :app:assembleDebug --no-daemon` | Passed | Exit code `0` |

### JVM Unit Test Suites (`testDebugUnitTest`)
- `BackupAndPullSyncTest`: `2/2` passed
- `EcoScoreAndDistanceTest`: `4/4` passed
- `FacilityAndMapsLogicTest`: `1/1` passed
- `OperationsAndSyncTest`: `2/2` passed
- `ProfileAndGoalsTest`: `6/6` passed
- `WasteCategoryAndAiPipelineTest`: `4/4` passed

### APK Badging (`aapt2 dump badging`)
- Package: `com.ecosnap.app` (`versionCode='2'`, `versionName='2.0.0-native'`)
- SDKs: `compileSdkVersion='35'`, `minSdkVersion:'24'`, `targetSdkVersion:'35'`
- Output APK size: `71,987,231` bytes

---

## 4. Physical Device & Live Execution Status

- `adb devices -l` returned no connected Android device and no local emulator is configured in the Android SDK directory.
- Consequently, live installation (`adb install`), Logcat inspection, `:app:connectedDebugAndroidTest`, CameraX live preview, Google Maps live tile rendering, and live Firebase network requests were **not executed on hardware** in this session and remain pending connection of a physical Android phone or emulator.
