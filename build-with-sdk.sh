#!/usr/bin/env bash
# Optional command-line build for a Linux or macOS workstation with the Android SDK.
# Requires no downloads. This generates a personal key in ~/.paperfin-android if needed.
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to an Android SDK with platform 35 and build-tools 35.0.0.}"
SDK="$ANDROID_HOME/build-tools/35.0.0"
A="$ANDROID_HOME/platforms/android-35/android.jar"
B="$(pwd)/build/sdk"
M="$(pwd)/app/src/main"
mkdir -p "$B"
TMP="$(mktemp -d "$B/work.XXXXXXXX")"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/classes" "$TMP/generated" "$TMP/dex"
sed 's|<manifest xmlns:android=|<manifest package="app.paperfin.offline" xmlns:android=|' "$M/AndroidManifest.xml" > "$TMP/AndroidManifest.xml"
"$SDK/aapt2" compile --dir "$M/res" -o "$TMP/compiled.zip"
"$SDK/aapt2" link -o "$TMP/raw.apk" -I "$A" -A "$M/assets" --manifest "$TMP/AndroidManifest.xml" --java "$TMP/generated" --rename-manifest-package app.paperfin.android --min-sdk-version 26 --target-sdk-version 35 --version-code 10 --version-name 1.2.5 "$TMP/compiled.zip"
sources=()
while IFS= read -r -d '' f; do sources+=("$f"); done < <(find "$M/java" "$TMP/generated" -name '*.java' -print0)
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options -encoding UTF-8 -bootclasspath "$A" -classpath "$SDK/core-lambda-stubs.jar" -d "$TMP/classes" "${sources[@]}"
classes=()
while IFS= read -r -d '' f; do classes+=("$f"); done < <(find "$TMP/classes" -name '*.class' -print0)
"$SDK/d8" --min-api 26 --lib "$A" --release --output "$TMP/dex" "${classes[@]}"
(cd "$TMP/dex"; zip -q "$TMP/raw.apk" classes*.dex)
"$SDK/zipalign" -f 4 "$TMP/raw.apk" "$TMP/aligned.apk"
if "$SDK/aapt2" dump permissions "$TMP/aligned.apk" | grep -q "uses-permission"; then echo "Unexpected permission in APK" >&2; exit 1; fi
KEY="${PAPERFIN_KEY:-$HOME/.paperfin-android/signing.p12}"
if [ ! -f "$KEY" ]; then
    mkdir -p "$(dirname "$KEY")"
    echo "Create a private key for your own builds. Retain the password and key for updates."
    (umask 077; keytool -genkeypair -keystore "$KEY" -alias paperfin -keyalg RSA -keysize 3072 -sigalg SHA256withRSA -validity 13000 -storetype PKCS12 -dname "CN=Paperfin, OU=Android")
fi
"$SDK/apksigner" sign --ks "$KEY" --ks-key-alias paperfin --out "$B/PaperFin-1.2.5.apk" "$TMP/aligned.apk"
"$SDK/apksigner" verify --verbose "$B/PaperFin-1.2.5.apk"
echo "Built $B/PaperFin-1.2.5.apk"
