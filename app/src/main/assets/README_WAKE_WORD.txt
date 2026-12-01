Place your custom Picovoice Porcupine wake-word model file here:
  hey_assistant_android.ppn

How to generate hey_assistant_android.ppn:
1. Sign in to https://console.picovoice.ai/
2. Go to Porcupine -> Wake Word -> Train "Hey Assistant" for platform "Android".
3. Download the .ppn file and rename it to hey_assistant_android.ppn.
4. Copy hey_assistant_android.ppn into app/src/main/assets/.
5. Copy your Picovoice AccessKey into Settings -> Wake-Word Activation -> Picovoice Access Key
   (stored securely in local app preferences, never committed to source control).

Without hey_assistant_android.ppn and a valid AccessKey, the app honestly reports that custom
wake-word detection requires setup and provides Push-to-Talk + Quick Settings Tile activation.
