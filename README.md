# Murugan Floating Buddy (Android)

A native Kotlin starter implementation for an always-on-top floating companion on Android 8.0+.

## Included
- Overlay permission onboarding (`SYSTEM_ALERT_WINDOW`)
- Foreground service with persistent notification
- Draggable floating Murugan-inspired vector mascot (original placeholder drawing)
- Tap-to-open Yes / Not now reminder popup
- Stop service from the app
- GitHub Actions workflow to build a debug APK

## Build
Open this folder in Android Studio (Hedgehog or newer), allow Gradle sync, then Build > Build APK(s).
Or run `gradle assembleDebug` with JDK 17, Android SDK platform 35 and build-tools 35.0.0.

GitHub Actions: push this folder to a GitHub repository and run **Build Android APK** under Actions. Download the artifact `MuruganFloatingBuddy-debug-apk`.

## Install and use
1. Install the debug APK.
2. Open Murugan Buddy.
3. Tap **Enable floating permission** and enable “Display over other apps”.
4. Return and tap **Start floating Murugan**.
5. Drag the mascot; tap it to open the reminder.

## Important limitations
- The mascot currently uses an original Canvas-drawn placeholder, not the exact 3D Murugan artwork from the reference video. Replace it with licensed/owned transparent PNG or frame animation assets for a closer match.
- Android, OEM battery management, secure screens, permission screens and some full-screen apps can suppress overlays. Users may need to exempt the app from battery optimization in system settings.
- This starter does not read other apps' notifications or speak aloud. Those need separate opt-in notification-listener and text-to-speech features.
- Foreground service behavior and Play Store policy requirements should be rechecked against the target Android version before public release.
- No build or device test was possible in this environment because Android SDK/Gradle are not installed. Do not treat this source ZIP as a tested APK.
