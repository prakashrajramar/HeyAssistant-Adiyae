# Xiaomi / Redmi / POCO (MIUI & HyperOS) Compatibility Guide

Xiaomi, Redmi, and POCO devices apply aggressive background process termination and battery restrictions that can kill microphone foreground services unless configured.

Hey Assistant detects Xiaomi/Redmi/POCO devices via `XiaomiCompatibilityHelper` and exposes direct shortcuts inside **Settings → Xiaomi / Redmi Background Optimization**.

## Recommended Device Settings for Continuous Wake-Word Listening

1. **Autostart**:
   - Open **Hey Assistant → Settings → MIUI Autostart** (or Android **Settings → Apps → Manage apps → Hey Assistant → Autostart**) and enable **Autostart**.
2. **Battery Saver**:
   - Open **Hey Assistant → Settings → Battery Settings** (or **App Info → Battery saver**) and select **No restrictions**.
3. **Lock App in Recents** (Optional for MIUI/HyperOS):
   - Open the recent apps switcher, long-press **Hey Assistant**, and tap the **Lock** icon.
4. **Microphone Access**:
   - Ensure Microphone permission is set to **Allow only while using the app** (required by Android 14+ foreground service rules when started from foreground).

## Fallback

If MIUI/HyperOS still suspends background listening under extreme battery saver, use the **Ask Assistant** Quick Settings tile or in-app microphone button.
