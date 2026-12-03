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

## Build

Requires JDK 17 + Android SDK 34 + Gradle 8.2:

```bash
sh tools/decode-fonts.sh   # once, after cloning (fonts are stored base64-encoded)
gradle assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Actions workflow (`.github/workflows/build-apk.yml`) builds the
debug APK on every push to `main` and uploads it as an artifact — download it
from the Actions tab of the run.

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
