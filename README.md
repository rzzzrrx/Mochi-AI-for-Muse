# Mochi AI

[![Build & Release APK](https://github.com/rzzzrrx/Mochi-AI-for-Muse/actions/workflows/build-apk.yml/badge.svg)](https://github.com/rzzzrrx/Mochi-AI-for-Muse/actions/workflows/build-apk.yml)
[![Latest Release](https://img.shields.io/github/v/release/rzzzrrx/Mochi-AI-for-Muse?label=release)](https://github.com/rzzzrrx/Mochi-AI-for-Muse/releases/latest)
![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024–34)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A local-first Android workspace for managing multiple **Muse AI** accounts, featuring 1-on-1 streaming chatrooms, a photo/audio brief studio, a swappable planning-and-coding workspace, and multi-agent group discussion rooms. Built with Kotlin and Jetpack Compose (Material 3).

> [!NOTE]
> **Unofficial client.** This is an independent project and is not affiliated with, endorsed by, or associated with Meta or Muse.

---

## Features

| Workspace | Capabilities |
| :--- | :--- |
| **Chat** | Connect up to 5 Muse AI accounts via manual WebView sign-in (with per-account local cookie storage) and run 1-on-1 chatrooms with real-time SSE streaming replies. |
| **Studio** | Single- or multi-agent collaboration for photo and audio creative briefs, complete with style presets and a structured prompt composer. |
| **Code** | A dedicated planning canvas that swaps cleanly into a dual-pane coding + consulting workspace, with sessions saved locally. |
| **Rooms** | Multi-agent group chatrooms where invited personas discuss a topic in turn, with an instant stop control. |

### Local-First & Visual Polish
- **On-device persistence**: Chats, rooms, coding plans, and studio history are stored locally in a **Room** database.
- **Encrypted credentials**: Your API key is stored exclusively on-device using `EncryptedSharedPreferences` and is never logged or committed.
- **Custom themes & typography**: Switch between **Warm Cream** (light) and **Deep Espresso** (dark) themes persisted in DataStore, styled with Mulish, Instrument Sans, and Spline Sans Mono.

---

## Architecture & AI Backend

Because there is no official third-party Muse AI API, streaming replies are powered by the **Meta Model API** (`https://api.meta.ai/v1/chat/completions`, model `muse-spark-1.3`) using an API key configured in **Settings** (with a built-in connection test).

All AI calls sit behind a single swappable `AgentBackend` interface (`com.reza.mochiai.data.api.AgentBackend`), making it straightforward to plug in an official Muse API or another OpenAI-compatible provider later.

### Tech Stack
- **UI**: Kotlin, Jetpack Compose (Material 3), Coil, Media3 ExoPlayer
- **Persistence**: Room 2.6 (KSP), DataStore Preferences, AndroidX Security Crypto (`EncryptedSharedPreferences`)
- **Networking**: OkHttp 4.12 (Server-Sent Events streaming)

---

## Download

Pre-built APKs are published on the [GitHub Releases](https://github.com/rzzzrrx/Mochi-AI-for-Muse/releases/latest) page:

1. Download the latest `MochiAI-v*.apk` on an Android 7.0+ (API 24+) device.
2. Open **Settings** inside the app and enter your Meta Model API key to enable live streaming replies.

---

## Building from Source

**Requirements:** JDK 17, Android SDK 34, Gradle 8.2

```bash
git clone https://github.com/rzzzrrx/Mochi-AI-for-Muse.git
cd Mochi-AI-for-Muse

# Decode bundled fonts once after cloning (stored base64-encoded in tools/fonts/)
sh tools/decode-fonts.sh

# Build debug or R8-minified release APK
./gradlew assembleDebug
./gradlew assembleRelease
```

Outputs are written to `app/build/outputs/apk/debug/app-debug.apk` and `app/build/outputs/apk/release/app-release.apk`.

### Signed Release APKs & CI

To produce a signed release build without committing any keystore, set these environment variables locally or as GitHub Actions secrets:

- `MOCHI_KEYSTORE_PATH` *(or `MOCHI_KEYSTORE_BASE64` in GitHub Actions)*
- `MOCHI_KEYSTORE_PASSWORD`
- `MOCHI_KEY_ALIAS`
- `MOCHI_KEY_PASSWORD`

[`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) runs Android Lint and builds Debug & Release APKs on every push/PR to `main`. Pushing a `v*` tag (e.g., `v1.0.0`) automatically publishes a GitHub Release with the release APK attached.

---

## Known Limitations

- **Google sign-in in WebView**: Google blocks sign-in inside embedded WebViews (`disallowed_useragent`). Sign in using email/password or another supported Muse method.
- **Studio outputs briefs, not rendered media**: Generating in Studio produces a structured art-direction / production brief via the text model; image and audio rendering is not included in this build.
- **WebView cookie switching**: Android WebView shares a single global `CookieManager`. Switching accounts saves the active cookies, clears WebView state, and restores the target account's cookies. If the process is killed mid-switch, sessions can overlap — verify the active account after switching.

---

## License

Licensed under the [MIT License](LICENSE).
