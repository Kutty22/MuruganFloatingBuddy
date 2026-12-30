# Murugan Floating Buddy (Android)

A native Kotlin Android app that places an animated Murugan-and-peacock companion above other apps after the user grants Android's **Display over other apps** permission.

## Features in this build

- Floating Murugan + peacock artwork based on the supplied visual reference direction.
- Gentle idle bobbing/pulse animation.
- Drag the character to reposition it; the last position is saved.
- Tap the character to open a Yes / Not now popup.
- Foreground service with a persistent notification and a Stop action.
- Explicit start/stop controls and overlay/notification permission guidance.
- GitHub Actions workflow to build a debug APK and publish it as a downloadable workflow artifact.

## Requirements

- Android 8.0 (API 26) or later; designed for Android 13 / Redmi Note 11.
- Android Studio with JDK 17 and Android SDK Platform 35, or GitHub Actions.

## Build locally

1. Open this folder in Android Studio.
2. Allow Gradle sync and install Android SDK Platform 35 / Build Tools 35.0.0 if prompted.
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Command-line build (with Gradle 8.9 and Android SDK configured):

```bash
gradle assembleDebug
```

## Build on GitHub without a local Android SDK

1. Create a new empty GitHub repository.
2. Upload/push the contents of this project to the repository's `main` branch.
3. Open **Actions** and select **Build Android APK**.
4. Run **Build workflow** (or let the push trigger it).
5. Download the `MuruganFloatingBuddy-debug-apk` artifact from the completed workflow run.

The workflow builds a debug APK; it is not a Play Store release-signed APK.

## Install and first run

1. Install `app-debug.apk` on the phone (allow install from the source used to download it).
2. Open **Murugan Buddy**.
3. Tap **Enable display over apps** and enable the Android permission.
4. Optionally allow notifications so the foreground-service notification is visible.
5. Tap **Start floating Murugan**.
6. Drag the character to move it; tap it for the Yes / Not now popup.
7. Use the notification's **Stop** action or the app's Stop button to close it.

## Android limitations

- Android does not guarantee overlays over every screen. Secure/DRM screens, some banking apps, permission screens, and some full-screen experiences can hide or block overlays.
- The user must explicitly grant overlay permission. This app does not bypass Android permission or battery controls.
- Android/OEM battery management may stop background services. If it stops, reopen the app and start the buddy again; allow unrestricted battery use only if the user chooses to.
- This build uses a single illustrated character image with gentle motion, not a frame-by-frame 3D animation or live voice assistant.
- No notification-reading permission is requested; the app does not read other apps' notification content.

## Testing checklist

Run on a physical Android 13 device:

- Install and launch app.
- Deny overlay permission; confirm Start routes to permission settings and does not start overlay.
- Grant overlay permission; start service and verify floating character appears.
- Drag character around all four screen corners and verify it stays movable.
- Tap character; verify popup buttons respond.
- Tap **Not now** and **Yes**; verify popup closes.
- Use notification Stop action; verify character disappears.
- Start then stop from the app; verify no overlay remains.
- Open Home, Settings, Chrome, YouTube, and other apps; note that protected screens may suppress overlays.
- Reboot and verify expected OEM background-service behaviour; manually restart if Android has stopped it.

## Project details

- Application ID: `com.murugan.floatingbuddy`
- Version: `1.0.0` (versionCode 1)
- minSdk: 26; targetSdk: 35; compileSdk: 35
- Language: Kotlin
