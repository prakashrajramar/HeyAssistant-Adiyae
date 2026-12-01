# Custom "Hey Assistant" Wake-Word Integration Guide

Hey Assistant integrates **Picovoice Porcupine (`ai.picovoice:porcupine-android:4.0.2`)** inside `PorcupineWakeWordEngine` and `WakeWordForegroundService`.

Because Picovoice requires a personal AccessKey and a platform-specific trained `.ppn` keyword model, this repository **does not** ship a fake detector or hardcoded AccessKey.

## Step 1: Create the Custom `"Hey Assistant"` `.ppn` Model

1. Create or sign in to a free account at [https://console.picovoice.ai/](https://console.picovoice.ai/).
2. Copy your **AccessKey** from the Picovoice Console dashboard.
3. Open **Porcupine → Wake Word**.
4. Enter the phrase: **`Hey Assistant`**.
5. Choose Target Platform: **Android**.
6. Click **Train** and download the generated `.zip` archive.
7. Extract the `.ppn` file and rename it to:
   ```text
   hey_assistant_android.ppn
   ```
8. Copy it into:
   ```text
   app/src/main/assets/hey_assistant_android.ppn
   ```

## Step 2: Configure in the App

1. Build and install the app.
2. Open **Settings → Wake-Word Activation**.
3. Tap **Set AccessKey** and paste your Picovoice AccessKey (stored locally in DataStore and never displayed back in the UI).
4. Grant **Microphone** and **Notifications** permissions when prompted.
5. Toggle **Hands-free Wake Word** ON.

When active, `WakeWordForegroundService` displays a persistent foreground notification with **Talk Now** and **Stop** actions.

## Alternative Activation Modes

If you choose not to configure a `.ppn` model or prefer not to keep a microphone foreground service running:
- **In-App Tap-to-Talk**: Tap the animated orb or microphone button on the Home screen.
- **Quick Settings Tile**: Pull down Android Quick Settings, add **Ask Assistant**, and tap it from anywhere on the phone to launch directly into listening mode.
