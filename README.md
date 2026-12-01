# Adiyae – Intelligent Android AI Voice Assistant


Adiyae (அடியே) is a personalized AI-powered Android voice assistant combining offline custom wake word detection, smartphone automation and Gemini-powered conversations.

## Features

- Custom Tamil wake word detection using OpenWakeWord
- Offline wake word inference using ONNX Runtime
- Customized Tamil greeting and continuous voice conversation
- Android speech recognition and text-to-speech
- Voice-controlled app launching, alarms, timers, volume and flashlight
- Gemini AI integration through a Node.js backend
- Supabase authentication and cloud conversation storage
- Local conversation storage using Room
- Locked-screen wake word detection, subject to Android permissions and security restrictions

## System Architecture

```mermaid
flowchart TD
    A[Microphone] --> B[Mel Spectrogram]
    B --> C[Audio Embedding Model]
    C --> D[Adiyae DNN Classifier]
    D --> E[Android Speech Recognition]
    E --> F[Command Parser]
    F --> G[Android Phone Actions]
    F --> H[Node.js REST API]
    H --> I[Gemini LLM]
    H <--> J[Supabase]
    I --> H
    H --> K[Text to Speech]
    G --> K
```

## Technology Stack

| Layer | Technologies |
|---|---|
| Android | Kotlin, Jetpack Compose, Android SDK |
| Machine Learning | Python, OpenWakeWord, PyTorch, NumPy |
| Inference | ONNX Runtime |
| Speech | Android SpeechRecognizer, TextToSpeech |
| Generative AI | Gemini |
| Backend | Node.js, REST API |
| Database | Supabase, PostgreSQL, Room |
| Deployment | Render |
| Build and testing | Gradle, JUnit, Robolectric |

## Machine Learning Approach

The wake word detector uses mel-spectrogram features, audio embeddings and a deep neural network classifier trained with augmented positive and negative audio samples. The trained classifier is exported to ONNX for on-device inference.

## Installation and Setup

### 1. Prerequisites

- Git
- Android Studio or VS Code with Android SDK tools
- A compatible JDK (check the project's Gradle configuration)
- Android SDK and platform-tools
- A compatible Android smartphone with a microphone
- Internet connection for dependency downloads and cloud AI features

### 2. Clone the repository

```powershell
git clone https://github.com/prakashrajramar/HeyAssistant-Adiyae.git
cd HeyAssistant-Adiyae
```

### 3. Configure the Android SDK

Open the project in Android Studio and allow Gradle to synchronize. Android Studio normally creates `local.properties` automatically. For manual setup, create `local.properties` in the project root with your own SDK path, for example:

```properties
sdk.dir=C:/Users/YOUR_USERNAME/AppData/Local/Android/Sdk
```

Keep this file outside version control. Install the SDK version required by the project's build configuration.

### 4. Configure cloud services (optional for local development)

For authenticated AI conversations, configure your own compatible backend, Gemini integration and Supabase project. Follow the configuration names expected by the application's Gradle and settings code. Store private provider credentials on the backend, never in the Android APK or public repository. No private backend credentials are distributed with this project.

Cloud chat and authentication will not work without a compatible service configuration. Depending on the app's authentication flow, access to local features may also require a configured account.

### 5. Build the debug APK

Windows (PowerShell):

```powershell
.\gradlew.bat assembleDebug
```

Linux or macOS:

```bash
chmod +x gradlew
./gradlew assembleDebug
```

After a successful build, the APK is normally available at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### 6. Install on an Android phone

Enable Developer options and USB debugging on your own Android device. Connect the phone by USB and approve its debugging authorization prompt.

With Android platform-tools on your PATH, run:

```powershell
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Alternatively, transfer the APK to your phone and install it manually, allowing installation from the trusted source when prompted.

### 7. Activate the assistant

1. Open the HeyAssistant application.
2. Sign in if required using your configured authentication service.
3. Grant microphone and notification permissions when requested.
4. Enable wake word detection in the application settings.
5. Say **Adiyae (அடியே)** and wait for the greeting.
6. Try a supported command such as "Turn on the flashlight" or "What time is it?".
7. With cloud services configured, ask an AI question.
8. Say "Stop listening" to end the active conversation.

Background and locked-screen operation depend on Android permissions, device settings and operating-system restrictions. Voice activation cannot bypass secure device authentication.

### 8. Run unit tests

```powershell
.\gradlew.bat testDebugUnitTest
```

The project is under active development; some tests may require fixes or environment-specific configuration. The installation instructions describe the intended setup and have not been independently verified against a fresh clone.

## Security and Privacy

- Keep private credentials and environment files outside version control.
- Use your own backend and authentication configuration.
- Do not publish personal audio recordings, conversation data or access tokens.
- Wake word detection runs locally; AI chat uses a remote service.
- Voice activation does not bypass Android lock-screen authentication.

## Development Status

This project is under active development. Future work includes improved wake word reliability, battery optimization, speaker verification, multilingual conversation and additional testing. AI chat requires internet access, and speech recognition may also require connectivity.

## License

No project license has been specified. Third-party components and models remain subject to their respective license and redistribution terms.
