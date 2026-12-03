# Muse Multi

An **unofficial** Android app for opening [muse.ai](https://muse.ai) with
5 separate profiles. Each profile is logged in manually and its cookies are
stored locally on the phone — switch profiles without logging out and back in.

> **Not an official Meta/Muse app.** This project is not affiliated with
> Meta or Muse.

## How to use

1. Install the APK (allow "Install unknown apps" for the install source).
2. Open the app and pick one of the 5 profiles ("Muse Account 1" – "Muse Account 5").
3. Tap **Open**, then log in manually on muse.ai as usual in a browser.
4. To switch profiles, tap the small blue round button on the WebView screen (it can be dragged), then pick the target profile. Each profile's last page is reopened.
5. **Phone/Desktop mode:** the PC/Phone button in the WebView toolbar switches the user agent per profile.
6. **Reset cookies:** the Reset button in the profile list (or in the WebView toolbar) deletes that profile's saved cookies — the profile will be logged out and must log in again.

## How cookies work

Android WebView has only one global CookieManager, so isolation between
profiles is done with **save/restore**: when switching profiles, the active
profile's cookies are saved to that profile's private file (`getFilesDir()`),
the WebView cookies are cleared, then the target profile's cookies are
restored. No server, no proxy, no passwords stored.

## Limitations (honest, no bypass)

- **Google sign-in does not work in WebView.** Google blocks sign-in from
  WebView (`disallowed_useragent`). If Muse login goes through Google, login
  will fail in this app. There is no fix without a bypass, and bypassing is
  forbidden — so this is an accepted limitation.
- **Cookie isolation is save/restore, not true isolation.** If the app is
  killed unexpectedly while switching profiles, sessions can get mixed up.
  Always check which account is shown after switching profiles.
- **targetSdk 28** will show an "old app" warning on newer Android versions,
  but it still installs via sideload.
- All cookies/sessions are stored only on the phone, in the app's private storage.

## Build from source

Requires Android SDK (compileSdk 34, build-tools 34.0.0) and JDK 17:

```bash
./gradlew assembleRelease
```

The built APK is at `app/build/outputs/apk/release/app-release-unsigned.apk`
— sign it yourself before installing.

Notes:

- `gradle/wrapper/gradle-wrapper.jar` is not committed; run
  `gradle wrapper --gradle-version 8.2` once with a local Gradle install, or
  use an already installed Gradle 8.2.
- Legacy launcher icons (`mipmap-*/ic_launcher.png`, for API < 26) are also
  not committed; run `python3 tools/generate_launcher_pngs.py` to create them
  (requires Pillow). The adaptive icon (`mipmap-anydpi-v26`) is enough for
  API 26+.
- `build-manual.sh` is a Gradle-free build alternative (aapt2 + kotlinc
  + d8 + apksigner), used when the Gradle daemon cannot run.

## Release keystore

The release keystore is **not in this repo** and is deliberately not pushed.
The keystore is kept locally by the project owner and used to sign updates
with the same key. If the keystore is lost, the next update must use a new
package name.

## License

Personal project. The source code is free to use for your own purposes.
