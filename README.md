# Mochi AI

A local-first Android app for chatting with multiple Muse AI accounts, with a
photo/audio collaboration studio, a swappable coding workspace, and multi-agent
group chatrooms. Built with Kotlin + Jetpack Compose (Material 3).

> **Not an official Meta/Muse app.** This project is not affiliated with
> Meta or Muse.

## Features

- **Chat** — connect up to 5 Muse AI accounts (manual WebView login, cookies
  stored locally per account), 1-on-1 chatrooms with streaming replies.
- **Studio** — single or multi-agent collaboration for photo/audio work, with
  style presets and a prompt composer.
- **Code** — a planning box that swaps into a coding + consulting two-box
  workspace, with sessions saved locally.
- **Rooms** — group chatrooms where invited agents discuss a topic in turn,
  with a stop control.
- **Local-first** — chats, rooms, plans, and media history live in a local
  Room database. Theme (Warm Cream / Deep Espresso) is saved on-device.

## How the AI replies work

There is no official Muse AI API for third-party apps. Chat replies go
through the Meta Model API (`https://api.meta.ai/v1/chat/completions`,
model `muse-spark-1.3`) with an API key you enter in the app's Settings
screen. The key is stored encrypted on-device (EncryptedSharedPreferences)
and is never committed. The agent backend is one swappable interface, so a
future official Muse API can replace it.

## Build & Publish (GitHub Releases)

Requires JDK 17 + Android SDK 34 + Gradle 8.2:

```bash
sh tools/decode-fonts.sh   # once, after cloning (fonts are stored base64-encoded)
gradle assembleDebug       # debug APK
gradle assembleRelease     # R8-minified release APK
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
Release APK: `app/build/outputs/apk/release/app-release.apk` (or `app-release-unsigned.apk` when signing env vars are not set).

### Signed Release APKs

Set these environment variables locally (or as GitHub Actions repository secrets) to produce signed release APKs without committing any keystore:

- `MOCHI_KEYSTORE_PATH` (or `MOCHI_KEYSTORE_BASE64` in GitHub Actions)
- `MOCHI_KEYSTORE_PASSWORD`
- `MOCHI_KEY_ALIAS`
- `MOCHI_KEY_PASSWORD`

The GitHub Actions workflow (`.github/workflows/build-apk.yml`) runs Android Lint and builds both debug and release APKs on every push/PR to `main`. Pushing a version tag (e.g. `v1.0.0`) automatically publishes a GitHub Release with the release APK attached.

## Limitations (honest, no bypass)

- **Google sign-in does not work in WebView.** Google blocks sign-in from
  WebView (`disallowed_useragent`). Log in with email/password or another
  method Muse offers.
- **Studio does not render media.** Generate produces an art-direction /
  production brief via the AI backend. Actual picture/audio generation needs
  a media backend that does not exist in this build.
- **Cookie isolation is save/restore, not true isolation.** Android WebView
  has one global CookieManager, so the app saves the active account's
  cookies, clears the WebView, and restores the target account's cookies.
  If the app is killed mid-switch, sessions can mix — always check which
  account is shown after switching.

## License

Personal project. The source code is free to use for your own purposes.
