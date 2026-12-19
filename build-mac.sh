#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
if [[ ! -f "$ANDROID_HOME/platforms/android-35/android.jar" ]]; then
  echo "Install Android SDK Platform 35 and SDK Build Tools via Android Studio > Settings > Android SDK first." >&2; exit 1
fi
VERSION=8.9
CACHE="${GRADLE_USER_HOME:-$HOME/.gradle}/revaaa-distributions"
mkdir -p "$CACHE"
if [[ ! -x "$CACHE/gradle-$VERSION/bin/gradle" ]]; then
  TMP="$(mktemp -d)"
  trap 'rm -rf "$TMP"' EXIT
  URL="https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  curl --fail --location --proto '=https' "$URL" -o "$TMP/gradle.zip"
  curl --fail --location --proto '=https' "$URL.sha256" -o "$TMP/checksum"
  EXPECTED="$(tr -d '[:space:]' < "$TMP/checksum")"
  [[ "$EXPECTED" =~ ^[0-9a-fA-F]{64}$ ]] || { echo 'Invalid checksum'; exit 1; }
  printf '%s  %s\n' "$EXPECTED" "$TMP/gradle.zip" | shasum -a 256 -c -
  unzip -q "$TMP/gradle.zip" -d "$CACHE"
fi
"$CACHE/gradle-$VERSION/bin/gradle" :app:assembleDebug
echo "APK: $PWD/app/build/outputs/apk/debug/app-debug.apk"
