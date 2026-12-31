# Murugan Floating Buddy — Android v2 prototype

A native Kotlin Android overlay companion with a configurable dashboard, Tamil/Tanglish/English text and speech prompts, automatic wellness check-ins, and animated mascot states.

## Included in v2
- Tamil, Tanglish and English prompt / TTS language selection (device voice support varies)
- Automatic rotating questions while the foreground service is running; interval choices 5, 15, 30, 60 or 120 minutes
- Yes / No response buttons with spoken acknowledgement
- Character size presets (small, medium, large)
- Idle, walk-style bob, bounce and follow-style movement presets
- Draggable overlay, tap-to-prompt and persistent notification Stop action
- Android 13+ notification permission request and overlay-permission onboarding

## Build
Requires JDK 17, Android SDK platform 35, build-tools 35.0.0 and Gradle 8.9.
Run `gradle --no-daemon assembleDebug`. GitHub Actions also builds on pushes to main and feature branches; download the `MuruganFloatingBuddy-APK` artifact from a successful run.

## Setup
1. Install the debug APK.
2. Open Murugan Buddy and grant display-over-other-apps permission.
3. Choose language, movement style, reminder interval and size.
4. Start the buddy. The service must remain active for automatic questions.
5. Drag the character to reposition it or tap to ask a question.
6. Stop from the app or persistent notification.

## Important scope notes
- This is still a 2D Canvas-drawn mascot, not a full 3D rigged Murugan character. Walking/follow/bounce are lightweight 2D motion presets, not skeletal animation or pathfinding.
- There is no connected generative AI, long-term conversational memory, or speech-to-text conversation in this build. The prompts are an offline rotating set; Text-to-Speech uses Android's installed voices.
- Automatic prompts run only while the foreground service is active. Android battery management may stop or delay background work.
- The app does not read other apps' notifications, record audio, access contacts, or send user data to a server.
- Build success confirms compilation and artifact packaging; it does not replace real-device functional testing.
