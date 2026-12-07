# Audiotransman

Android app for the **Everyday English Talk** audio series. Listen with the screen off; open the app to read the synced transcript.

## Features
- Plays in the background (foreground media service, notification and lock-screen controls).
- Screen on: transcript scrolls and highlights the current line; tap any line to jump there.
- Offline: download episodes once, listen in the subway without a signal.
- Practice tools: playback speed, loop the current line, hide text, resume where you stopped.
- Catalog updates: the app reads `catalog/catalog.json` from this repo. Add an episode there and tap **Perbarui** in the app. No new APK needed.

## Install
1. Open **Releases → latest** on a phone and download `Audiotransman.apk` (or download the `Audiotransman-debug` artifact from the Actions tab).
2. Allow "install unknown apps" for your browser when Android asks, then install.
3. Open the app, tap **Perbarui**, download an episode, then play.

## Add a new episode
1. Put `epN.mp3` in `catalog/audio/`, `epN.json` in `catalog/transcripts/` (and optionally `epN.lrc` in `catalog/lrc/`).
2. Add an entry to `catalog/catalog.json`:
   ```json
   {"id":"ep8","title":"Episode 8","subtitle":"Topic","duration":1200,"audio":"audio/ep8.mp3","transcript":"transcripts/ep8.json","sizeMb":9.5}
   ```
3. Commit and push. The app shows the new episode after **Perbarui**.

Transcript format (`items`): `l` line, `sh` shadowing line, `sec` section, `role` note, `p` pause; `t` is the start time in seconds.

## Build
GitHub Actions builds the APK on every push to `main` (code changes) and publishes it as the `latest` release. Local build: `gradle assembleDebug` (JDK 17, Android SDK 34).
