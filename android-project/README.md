# Ketabkhaneh — Personal Library & Reading Companion (Android)

Native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **WorkManager**, and **Navigation Compose**.

## Key Architecture & Principles
- **Zero-Data First Launch**: Production Room database (`KetabkhanehDatabase`) initializes with zero sample books, zero fake profiles, zero fabricated sessions, and zero fake analytics.
- **Offline-First & Privacy-First**: All primary data lives locally on-device with strict per-profile isolation (`profileId` foreign keys). Optional AES-GCM encrypted JSON backup/restore.
- **Persian-First & Full RTL**: Native RTL layout (`LayoutDirection.Rtl`), pure-Kotlin Jalali calendar (`JalaliCalendar`), configurable Persian/English digits, and Vazirmatn typography.
- **Two Curated Themes**: Dark Academia (`#17151B` / `#C6A15B`) and Light Parchment (`#F3EBDD` / `#9A7540`), switchable immediately without restart.

## Project Structure (`/android-project`)
- `app/src/main/java/com/ketabkhaneh/app/core` — `JalaliCalendar`, `PersianDigits`, `StatisticsCalculator`, `KetabkhanehRepository`
- `app/src/main/java/com/ketabkhaneh/app/database` — Room entities, DAOs, converters, and `KetabkhanehDatabase`
- `app/src/main/java/com/ketabkhaneh/app/designsystem` — `Color`, `Theme`, `Components`
- `app/src/main/java/com/ketabkhaneh/app/settings` — `AppPreferencesDataStore`
- `app/src/main/java/com/ketabkhaneh/app/library` — `CoverImageStorage` (Android Photo Picker internal storage)
- `app/src/main/java/com/ketabkhaneh/app/search` — `OfflineSearchEngine` (Persian natural language queries & fuzzy normalization)
- `app/src/main/java/com/ketabkhaneh/app/aurelius` — `AureliusOfflineEngine`
- `app/src/main/java/com/ketabkhaneh/app/security` — `PinSecurity` & `BiometricHelper`
- `app/src/main/java/com/ketabkhaneh/app/backup` — `BackupManager` (JSON & AES-GCM encrypted bundles)
- `app/src/main/java/com/ketabkhaneh/app/worker` — `ReadingReminderWorker` (WorkManager, disabled by default)
- `app/src/main/java/com/ketabkhaneh/app/ui` — `MainViewModel`, `KetabkhanehNavHost`, Compose screens
- `app/src/test/java/com/ketabkhaneh/app` — JUnit unit tests

## Build & Run Instructions (Android Studio / Gradle)
1. Open the `/android-project` folder in **Android Studio Ladybug (or newer)** with JDK 17 and Android SDK 35 installed.
2. Allow Gradle Sync to resolve `libs.versions.toml` dependencies.
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. Build Debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`
5. Build Release AAB (for Myket / Play distribution, configure signingConfig in `app/build.gradle.kts`):
   ```bash
   ./gradlew bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`
