# Murugan Floating Buddy — Android v3.0 prototype

A native Kotlin Android floating companion for Android 8+ (tested build target: Android 13 / SDK 35). The app draws its mascot locally and uses Android Text-to-Speech and SpeechRecognizer services.

## V3 features
- Floating draggable Murugan mascot, tap to open the companion prompt
- Tamil, Tanglish and English UI prompts; Android TTS language support depends on installed voice data
- Speech-to-text input from the popup using Android SpeechRecognizer; microphone permission is requested by the app
- Offline acknowledgement responses to recognized speech (this is not a generative AI chatbot)
- Automatic rotating check-in prompts, configurable to 5, 15, 30, 60 or 120 minutes
- Automatic questions can be switched ON/OFF
- Yes / No touch responses
- Small, medium and large mascot size presets
- Idle, walk-style, bounce and follow-style 2D motion presets
- Persistent foreground notification with Stop action
- Overlay permission onboarding

## Build
Requires JDK 17, Android SDK platform 35, build-tools 35.0.0 and Gradle 8.9.
Run `gradle --no-daemon assembleDebug`. GitHub Actions builds and uploads the debug APK artifact.

## Install and use
1. Download the APK artifact from the successful GitHub Actions run.
2. Install it on the Android phone. If Android asks, allow installation from the chosen browser/file manager.
3. Open Murugan Buddy and grant microphone and notification permissions.
4. Tap the display-over-other-apps permission button and allow it in Android Settings.
5. Choose language, motion, reminder interval and size.
6. Start the buddy. Tap the floating character to open its prompt; use the microphone button for speech recognition.
7. Stop the companion from the app or its ongoing notification.

## Honest limitations
- The mascot is a custom 2D Canvas drawing, not a photorealistic/3D Murugan model. The motion presets are simple 2D bob/scale effects, not full skeletal walking, flying or path-following.
- Speech recognition is provided by Android and may require a network connection or supported language packs depending on the device. Tamil recognition availability depends on the installed recognizer.
- Spoken replies are fixed local acknowledgements. There is no connected LLM, open-ended reasoning, long-term memory, or cloud conversation service.
- Automatic reminders are scheduled while the foreground service is active. Android battery optimisation can delay or stop background work; users may need to allow unrestricted battery use.
- No audio is stored or uploaded by this app. Speech recognition is initiated only when the user taps the microphone button.
- CI build success confirms compilation and APK packaging, not a complete physical-device QA test. Please test overlay, speech, TTS and background behaviour on the target phone.

## Privacy
The app uses overlay, notification and microphone permissions for the functions described above. It does not access contacts or read notifications from other apps.
