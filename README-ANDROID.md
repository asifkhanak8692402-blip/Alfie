# ALFIE Android

Native Android companion for the existing ALFIE Node/Express backend.

## Current first milestone
- Native Android launcher app with a JARVIS-inspired interface.
- Speech-to-text through Android SpeechRecognizer while the app is open.
- Spoken replies through Android TextToSpeech.
- Local commands: time, date, launch YouTube/WhatsApp, camera and Android settings.
- Cloud chat through the existing Render endpoint.

## Build without a laptop
1. Open the GitHub repository on your phone.
2. Open Actions and choose **Build ALFIE Android APK**.
3. Tap **Run workflow**.
4. Wait for the workflow to finish successfully.
5. Open the completed run and download the **ALFIE-Android-debug** artifact ZIP.
6. Extract it on Android and install app-debug.apk. Allow installation from that browser/files app when Android asks.

## Important
- AI chat requires a valid server-side OPENAI_API_KEY on Render and an active API billing setup. Never put provider keys inside the Android app or GitHub.
- The current Android build is a first native milestone, not unrestricted Iron Man JARVIS.
- Microphone recognition is foreground-only in this milestone. Always-on wake word, background service, secure user memory, calendar/email integrations, and richer phone actions are later milestones.
