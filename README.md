# Hey Assistant — Android AI Voice Assistant

**Hey Assistant** is a production-quality Android AI voice assistant built with Kotlin, Jetpack Compose (Material 3), MVVM, Room, DataStore, WorkManager, Android `SpeechRecognizer`, Android `TextToSpeech`, Picovoice Porcupine wake-word detection, and a secure HTTPS backend proxy.

---

## Immediate vs. Configured Features

### Works Immediately Out of the Box (No External Keys Required)
- **Futuristic Voice UI**: Animated multi-ring `VoiceOrb` (`Idle`, `Listening`, `Processing`, `Speaking`, `Error`), smooth microphone animations, dark navy/cyan/purple Material 3 theme, responsive phone & tablet layouts.
- **Voice Recognition & Speech Output**: `AndroidSpeechRecognizerEngine` (single-instance reuse, partial transcripts, RMS audio level reactivity, multi-language support) and `AndroidTtsEngine` (custom voice, speed, pitch, instant stop on new request).
- **Safe Android Phone Control**:
  - Open installed apps (`"Open YouTube"`)
  - Open system/Wi-Fi/Bluetooth/Sound/Display/Battery settings (`"Open Wi-Fi settings"`)
  - Set alarms & timers (`"Set an alarm for 7:30 AM"`, `"Set a timer for 5 minutes"`)
  - Read current date and time (`"What time is it?"`)
  - Web search & open HTTPS websites (`"Search Google for Kotlin coroutines"`)
  - Maps navigation (`"Navigate to Central Park"`)
  - Draft calendar reminders (`"Remind me to buy milk"`)
  - Adjust media/ring/alarm volume (`"Turn up the volume"`)
  - Phone calls & SMS drafts with **mandatory user confirmation dialogs** (`"Call +15551234567"`, `"Send text to Alex saying I am on my way"`)
- **Conversational Experience & Local Storage**: Multi-turn chat bubbles, timestamps, copy response, retry prompt, stop speaking, text input, Room local history (`HistoryScreen`), DataStore preferences (`SettingsScreen`), WorkManager periodic cleanup (`HistoryCleanupWorker`), Quick Settings tile (`Ask Assistant`), and **On-Device Local Mode**.

### Requires External Setup / Credentials
1. **Live Cloud AI Conversations**: Requires deploying the Node.js proxy in `backend/` behind HTTPS (or running locally with `AI_PROVIDER=mock` / `GEMINI_API_KEY` / `OPENAI_API_KEY`) and setting the backend URL in **Settings → AI Provider Configuration**.
2. **Hands-Free `"Hey Assistant"` Wake-Word Detection**: Requires a Picovoice AccessKey (from [Picovoice Console](https://console.picovoice.ai/)) and a custom trained `hey_assistant_android.ppn` model placed in `app/src/main/assets/`. Without them, the app never fakes wake-word activation and provides Push-to-Talk + Quick Settings Tile activation.

---

## Project Architecture

```text
app/src/main/java/com/heyassistant/ai/
├── HeyAssistantApp.kt
├── di/               # AppContainer & ViewModelFactories
├── domain/
│   ├── model/        # AssistantState, ConversationMessage, AssistantSettings, PhoneAction, WakeWordStatus
│   ├── repository/   # ConversationRepository, SettingsRepository
│   └── usecase/      # ProcessUserInputUseCase
├── data/
│   ├── local/db/     # Room Database, DAO, Entities
│   ├── local/prefs/  # Preferences DataStore
│   ├── remote/       # BackendAiClient (OkHttp HTTPS) & DTOs
│   └── repository/   # Repository implementations
├── ai/
│   ├── provider/     # AiProvider, BackendProxyAiProvider, OnDeviceFallbackAiProvider
│   └── conversation/ # ConversationManager (personality & multi-turn context)
├── voice/
│   ├── recognition/  # VoiceRecognizer & AndroidSpeechRecognizerEngine
│   ├── speech/       # SpeechSynthesizer & AndroidTtsEngine
│   └── wakeword/     # WakeWordEngine & PorcupineWakeWordEngine
├── actions/
│   ├── CommandParser.kt
│   ├── PhoneActionExecutor.kt
│   ├── app/          # AppLaunchHandler
│   ├── alarm/        # AlarmHandler
│   ├── navigation/   # NavigationHandler
│   └── phone/        # PhoneAndSettingsHandler
├── service/          # WakeWordForegroundService, WakeWordTileService, HistoryCleanupWorker
├── utils/            # PermissionHelper, XiaomiCompatibilityHelper, DateTimeFormatterUtil
└── presentation/
    ├── theme/        # Dark navy/cyan/purple Material 3 palette & typography
    ├── components/   # VoiceOrb, MicButton, ChatMessageBubble, ConfirmationDialog
    ├── home/         # HomeScreen & HomeViewModel
    ├── chat/         # ChatThreadPanel
    ├── history/      # HistoryScreen & HistoryViewModel
    ├── settings/     # SettingsScreen & SettingsViewModel
    ├── navigation/   # HeyAssistantNavHost
    └── MainActivity.kt
```

---

## Android Permissions Explained

| Permission | Purpose | Opt-in / Runtime |
|---|---|---|
| `RECORD_AUDIO` | Voice recognition (`SpeechRecognizer`) & opt-in wake-word (`Porcupine`) | Runtime prompt with privacy rationale |
| `INTERNET` & `ACCESS_NETWORK_STATE` | HTTPS requests to your AI backend proxy | Normal permission |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MICROPHONE` | Compliant persistent notification while wake-word listening is active | Only started when user enables wake word |
| `POST_NOTIFICATIONS` | Foreground service & wake-word activation notifications (Android 13+) | Runtime prompt |
| `CALL_PHONE` | Optional direct call after user confirms in dialog (falls back to `ACTION_DIAL`) | Optional runtime |
| `com.android.alarm.permission.SET_ALARM` | Launch Clock alarm/timer intents | Normal permission |

Raw microphone recordings are never stored. Conversation history is local-only and can be disabled or cleared anytime in **Settings**.

---

## Building, Testing, and Installing

### 1. Run Android Unit & Integration Tests
```bash
./gradlew testDebugUnitTest
```

### 2. Run Backend Tests & Start Proxy
```bash
cd backend
npm test
cp .env.example .env
# Edit .env to set AI_PROVIDER and GEMINI_API_KEY or OPENAI_API_KEY
npm start
```
See [docs/BACKEND_SETUP.md](docs/BACKEND_SETUP.md) for deployment & Android emulator configuration.

### 3. Build Debug & Signed Release APK
```bash
# Debug APK
./gradlew assembleDebug

# Signed Release APK (requires keystore.properties — never commit keystore files!)
./gradlew assembleRelease
```
Output APK path: `app/build/outputs/apk/release/app-release.apk`.
Install on a connected device via ADB:
```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

### 4. Additional Guides
- [Backend Proxy & AI Provider Setup](docs/BACKEND_SETUP.md)
- [Custom "Hey Assistant" Wake-Word Setup](docs/WAKE_WORD_SETUP.md)
- [Xiaomi / Redmi / HyperOS Optimization Guide](docs/XIAOMI_REDMI_GUIDE.md)
