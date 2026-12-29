# Clicker for Android

A native, offline Android counter app written in Java. Based on Soham Das's Clicker web app.

## Download

Open [the latest release](https://github.com/Sohamdas-stat/clicker-android/releases/latest) and download **Clicker-1.1.0.apk** to your Android phone. The repository is private, so sign into the GitHub account that has access.

Open the APK and allow your browser or file manager to install this app when Android asks. No Google Play account is required to install the downloaded APK. Requires **Android 8.0 or later**. This is an Android APK, not an iPhone app.

## Screenshots

<p>
  <img src="docs/screenshots/home.png" width="240" alt="Clicker counter card">
  <img src="docs/screenshots/advanced.png" width="240" alt="Advanced custom adjustments">
  <img src="docs/screenshots/history.png" width="240" alt="Counter adjustment history">
</p>

## Features

- Independent counters with positive or negative values
- Add, rename, delete, and choose deep card colors
- Advanced mode with a custom increment/decrement amount
- Individual adjustments grouped by day, with timestamps
- Calendar with each current counter's daily net change
- Offline storage; no server, account, tracking, ads, or network permission
- Export backups and merge imports through the Android file picker
- Import `counters-current.properties` from the original Java web app

New installations start empty. The APK does **not** contain the owner's personal counters. Imported counters are added alongside existing counters; importing a file twice creates two copies. Old web history that contains only daily totals stays labeled as earlier daily totals.

Data stays on the device. Deleting the app removes its local counters; use **App options → Export backup** before uninstalling or changing phones. Installing an update with the same app ID and signing key keeps data.

## Build without installing Android tools

Open **Actions → Build and test Clicker APK → Run workflow**. The workflow compiles, runs unit tests and Android emulator tests, and creates APK artifacts. GitHub retains workflow artifacts for a limited time; use Releases for the stable download link.

A release build requires repository secrets `CLICKER_KEYSTORE_BASE64`, `CLICKER_STORE_PASSWORD`, and `CLICKER_KEY_PASSWORD`. The key alias is `clicker`. Never commit a signing key or password. Without secrets, the workflow still produces a debug APK for development. Debug and release APKs use different signatures and cannot update each other.

## Build locally

Install Android Studio, open this directory, install SDK Platform 35 and Build Tools 35.0.0, and use JDK 17. Then:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

`app/build/outputs/apk/debug/app-debug.apk` is the development APK. To run device tests with an emulator or connected Android device:

```sh
./gradlew connectedDebugAndroidTest
```

For a signed release, set `CLICKER_KEYSTORE` to the keystore path, `CLICKER_STORE_PASSWORD` and `CLICKER_KEY_PASSWORD` in your environment, then run `./gradlew assembleRelease`.

## Code

- `MainActivity.java`: native Android screens, dialogs, calendar, file picker
- `CounterStore.java`: counter rules, dated changes, atomic local storage, imports and backups
- `CounterStoreTest.java`: data integrity, overflow, history, migration and persistence tests
- `ClickerUiTest.java`: emulator tests for controls, rename, colors, history and calendar

Prepared by [@SohamDas](https://github.com/Sohamdas-stat).
