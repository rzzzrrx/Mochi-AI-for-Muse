#!/usr/bin/env bash
# Manual build of Muse Multi without Gradle.
# Used when the Gradle daemon cannot run (for example in a sandbox that
# blocks Java loopback TCP connections). The result is the same as
# `./gradlew assembleRelease` + apksigner: unsigned APK -> zipalign -> sign.
#
# Requirements (change the paths below for your machine):
#   JDK 17, Android SDK (platform android-34, build-tools 34.0.0),
#   standalone Kotlin compiler 1.9.22.
#
#   ANDROID_HOME=/path/to/android-sdk
#   KOTLINC_HOME=/path/to/kotlinc
#   JAVA_HOME=/path/to/jdk-17
#   KEYSTORE=/path/to/musemulti-release.keystore  (never commit the keystore!)
#
# Output: MuseMulti.apk in this folder.
set -e
cd "$(dirname "$0")"

: "${ANDROID_HOME:?set ANDROID_HOME}"
: "${KOTLINC_HOME:?set KOTLINC_HOME}"
: "${JAVA_HOME:?set JAVA_HOME}"
: "${KEYSTORE:?set KEYSTORE (release keystore file)}"
: "${KS_PASS:?set KS_PASS (keystore password)}"

export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
B="$(pwd)/.manual-build"
rm -rf "$B" && mkdir -p "$B/gen" "$B/classes" "$B/dex"

"$BT/aapt2" compile --dir app/src/main/res -o "$B/compiled-res.zip"
"$BT/aapt2" link -o "$B/app-unsigned.apk" -I "$AJ" \
  --manifest app/src/main/AndroidManifest.xml --java "$B/gen" \
  --min-sdk-version 21 --target-sdk-version 28 \
  --version-code 2 --version-name 1.1 "$B/compiled-res.zip"

"$KOTLINC_HOME/bin/kotlinc" -J-Xmx1024m -jvm-target 1.8 -cp "$AJ" -d "$B/classes" \
  app/src/main/java/com/reza/musemulti/*.kt "$B/gen/com/reza/musemulti/R.java"
rm -rf "$B/classes/META-INF"
(cd "$B/classes" && jar cf ../classes.jar .)
"$BT/d8" --lib "$AJ" --release --min-api 21 --output "$B/dex" \
  "$B/classes.jar" "$KOTLINC_HOME/lib/kotlin-stdlib.jar"

cp "$B/app-unsigned.apk" "$B/app-with-dex.apk"
(cd "$B/dex" && zip -0 -q "$B/app-with-dex.apk" classes.dex)
"$BT/zipalign" -f 4 "$B/app-with-dex.apk" "$B/app-aligned.apk"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" \
  --key-pass "pass:$KS_PASS" --out "$(pwd)/MuseMulti.apk" "$B/app-aligned.apk"
"$BT/apksigner" verify --verbose "$(pwd)/MuseMulti.apk"
echo "OK: $(pwd)/MuseMulti.apk"
