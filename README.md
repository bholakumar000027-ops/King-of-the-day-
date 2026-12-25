# MAYA AI Assistant (Native Android)

MAYA AI is a native Android personal assistant built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **Room**, **DataStore**, **Navigation Compose**, **SpeechRecognizer**, **TextToSpeech**, **AlarmManager**, and genuine Android Intent/API integrations.

## Features Implemented
- **Voice & Language**: Hindi (`hi-IN`), English (`en-IN`), and Hinglish voice input & Text-to-Speech output with adjustable speed, pitch, female voice discovery, live RMS waveform, stop/interrupt, and repeat.
- **Phone Control & Launcher**: Real `AudioManager` media volume, `CameraManager` flashlight torch, `Settings.System` brightness (with permission check), live battery/network/device status, 11 genuine Android Settings shortcuts, and searchable installed App Launcher with favorites & recents.
- **Offline Productivity**: Room-backed Smart Notes (with voice-to-note), Reminders (`AlarmManager` with Snooze & Done actions and boot rescheduling), Smart Routines (`Good Morning MAYA`, `Study Focus Setup`, `Favorite Apps Hub`), Conversation History (search/pin/rename/favorites), and user-approved Personal AI Memory.
- **Privacy & Security**: Optional foreground-service wake-word engine (disabled by default, visible notification + Stop button), no secret recording, sensitive action confirmation dialogs (Dialer/SMS), Photo Picker image attachments (no broad storage permissions), JSON data export, and full local data wipe.
- **21+ Complete Screens**: Splash, Onboarding, Guest Login, Home Dashboard, Voice Assistant, Chat, Phone Control, Installed App Launcher, Explore, Smart Routines, History, Notes, Reminders, Settings Hub, Voice Settings, Language Settings, Wake-Word Settings, Notification Settings, Personal Memory, Privacy Dashboard, Profile & Theme, Help & Support, About MAYA.

## Important Status & Known Limitations
- **Firebase Setup Declined**: Because Firebase setup was declined during generation, cloud **Gemini AI (`Firebase.ai`)**, **Google Sign-In**, **Cloud Firestore sync**, and **App Check** are **not** connected in this build.
- **AI Responses**: Every AI call is routed through the single `AiRepository` interface and backed by `LocalPreviewAiRepository`, which returns clearly labeled local sample preview responses and never embeds an API key or makes direct REST calls.
- **Enabling Live Gemini & Cloud Sync**: Re-run Firebase setup in AI Studio to provision **Firebase AI Logic**, **Auth (Google Sign-In)**, and **Cloud Firestore**, then replace `LocalPreviewAiRepository` with a `Firebase.ai` implementation inside `AppContainer`.
- **Android Platform Limits**: Modern Android restricts apps from silently toggling Wi-Fi, Bluetooth, Airplane Mode, Hotspot, or DND—tapping these opens the real system Settings screen honestly.

## Build & Test
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
