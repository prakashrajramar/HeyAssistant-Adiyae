# HeyAssistant 2.0 — development build

This is the original full source tree with an experimental background command service and native assistant session. It is not a verified APK.

## Setup on Windows
1. Extract to a new directory. Open the HeyAssistant folder in Android Studio, install Android SDK 36 and use a compatible JDK (17 or newer as required by Gradle). Sync Gradle.
2. Run `gradlew.bat assembleDebug` and `gradlew.bat testDebugUnitTest` from PowerShell (prefix with `.\`). Install the debug APK or use Android Studio Run.
3. Add your Android Porcupine custom keyword model `hey_assistant_android.ppn` to `app/src/main/assets/`. The original upload did not contain this model. Enter your own Picovoice access key in app settings. Enable microphone and notifications and enable wake-word listening while the app is visible.
4. Select HeyAssistant under Android Settings > Apps > Default apps > Digital assistant app, if your device offers it. Native assistant integration is experimental and may not be offered by all devices.
5. For cloud AI, configure the existing backend using `backend/.env.example` and the original README. Do not put secrets in source control.

## Test with the phone locked
Say the configured wake phrase, wait briefly, then say one of: `turn on the flashlight`, `turn off the flashlight`, `check battery`, `what time is it`, `increase volume`. Tamil flashlight aliases are `டார்ச் ஆன்` and `டார்ச் ஆஃப்`; select the matching speech recognition language. Speech recognition may use the device's network-backed speech provider. Background service pauses Porcupine during command recognition and speech output, then attempts to resume it. Keep the persistent notification enabled. Stop wake-word listening before manually using the app microphone if the device reports a microphone conflict.

## Boundaries and outstanding work
- Background commands are deliberately limited to flashlight, battery, date/time and volume; other commands require opening the existing unlocked UI. They are not authenticated by speaker identity. Anyone who says the wake phrase may invoke these limited commands. Disable the service if this is undesirable.
- No voice enrollment or speaker verification model is included. No voice-only secure unlock is implemented. Native assistant session does not bypass the lock screen. The user must unlock using Android authentication.
- Existing foreground AI, app launching, alarms, timers, calls and SMS flows are retained. Background AI conversation, WhatsApp sending, music controls and complete Tamil command support are not newly implemented.
- Screen-off speech recognition, flashlight availability, default assistant selection, background service survival and microphone handoff depend on the phone and need real-device testing. No guarantee of operation after force-stop or reboot.
- Build validation was blocked by DNS/network access to services.gradle.org and lack of an Android SDK in the build environment. No APK or passing tests are claimed. Existing test failures may remain.
- Original release signing key and keystore passwords, local machine configuration, generated caches and any .env file are excluded. Restore your own signing configuration privately if updating an existing signed release.
