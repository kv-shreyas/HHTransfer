#!/usr/bin/env bash
# Rebuilds OSUpdateEngine.jar: compile-time stand-ins for android.os.UpdateEngine and
# UpdateEngineCallback, which the public SDK leaves out (@SystemApi). The app compiles against the
# jar (compileOnly); on the phone the framework's own classes are used, so nothing here ships.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$(grep '^sdk.dir' ../../local.properties | cut -d= -f2)}"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
[ -f "$ANDROID_JAR" ] || ANDROID_JAR="$(ls -d "$SDK"/platforms/android-*/android.jar | tail -1)"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
javac --release 8 -nowarn -cp "$ANDROID_JAR" -d "$OUT" osupdateengine-src/android/os/*.java
jar --create --file OSUpdateEngine.jar --date=2026-01-01T00:00:00Z -C "$OUT" android
echo "Built $(pwd)/OSUpdateEngine.jar against $ANDROID_JAR"
