# Murugan Floating Buddy (Android)

A native Kotlin floating companion for Android 8.0+ with a Tamil/English setup screen, animated draggable mascot, spoken reminders and a persistent foreground notification.

## Features
- Overlay permission onboarding and a simple start/stop dashboard
- Tamil and English language selection (Android Text-to-Speech voice availability depends on the device)
- Foreground service with an ongoing notification and a Stop action
- Draggable floating Murugan-inspired original vector mascot with a gentle bobbing animation
- Tap-to-open reminder popup with Yes / Not now actions
- Spoken reminder and response using Android Text-to-Speech
- GitHub Actions workflow to build and upload a debug APK

## Build
Open this folder in Android Studio (Hedgehog or newer), allow Gradle sync, then Build > Build APK(s).
Or run `gradle assembleDebug` with JDK 17, Android SDK platform 35 and build-tools 35.0.0.

GitHub Actions builds on pushes to `main` and `feature/**`, and can also be started manually. Download the artifact named `MuruganFloatingBuddy-APK` from the completed workflow run.

## Install and use
1. Install the debug APK.
2. Open Murugan Buddy.
3. Tap **Enable floating permission** and enable “Display over other apps”.
4. Choose Tamil or English.
5. Tap **Start floating Murugan**.
6. Drag the mascot; tap it to open and hear the reminder.
7. Stop it from the app or from the persistent notification.

## Limitations and privacy
- The mascot is an original Canvas-drawn stylised placeholder, not a photorealistic 3D Murugan model or the exact artwork from the reference video. Use owned or licensed artwork for a closer visual match.
- Tamil speech requires a Tamil voice installed and supported by the device's Text-to-Speech engine; otherwise Android may fall back to its default voice.
- The app does not read other apps' notifications, access contacts, record audio, or send personal data to a server.
- Android, OEM battery management, secure screens, permission screens and some full-screen apps can suppress overlays. Users may need to exempt the app from battery optimisation.
- Foreground service and Google Play policy requirements should be rechecked before public release.
- A successful CI build verifies compilation and APK packaging, not visual behaviour on every device. Test on the target Redmi device before relying on it.
