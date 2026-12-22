# ROCKET AI — Android assistant starter

Native Android Kotlin assistant project for Android phones, including Vivo/OriginOS devices.

## Current starter features
- Professional dark interface with blue/cyan accents.
- Tap-to-speak voice input and typed chat.
- Punjabi, Hindi and English language selection.
- Spoken responses using Android TextToSpeech.
- Opens supported apps (Instagram, WhatsApp, YouTube, Chrome, Maps, Camera, Settings) and launches web searches.
- AI replies through the configured Cloudflare Worker endpoint.
- Recognizes a leading “Hey Rocket” / “Rocket” phrase when included in a tapped voice session.

## Important limitations
- Wake phrase is currently recognized after the user taps Speak. It is not an always-on background hotword listener. Reliable background hotword detection needs an on-device wake-word engine and user-enabled Android foreground service with persistent notification; Android/OEM battery restrictions can still stop it.
- Gemini is not configured yet. The current Worker uses its existing Cloudflare Workers AI binding. Configure a Gemini API key securely on the backend before switching providers; never put a private API key in the Android app or commit it to GitHub.
- Third-party apps do not expose every action. Instagram comments, DMs, calls and other externally visible actions require supported interfaces, explicit permissions and user confirmation; this starter does not silently post or send.
- Caller identity announcements require a separately implemented Android call-screening/caller-ID component and user-granted permissions. Not included in this starter.
- Build produces an unsigned debug APK for testing, not a Play Store release.

## Build APK using GitHub Actions
1. Open the repository Actions tab and enable workflows if prompted.
2. The workflow runs on pushes to main/master, or choose Build Android APK then Run workflow.
3. Open the completed run and download the apna-ai-assistant-debug-apk artifact.
4. Extract the ZIP and install app-debug.apk on your Android phone.

Local build requires Java 17 and Gradle: gradle assembleDebug.
