#!/usr/bin/env bash
# Run on an explicitly selected test emulator after installing Veyr with the same debug key.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_SERIAL:?Set ANDROID_SERIAL to the test emulator serial}"
[[ "$ANDROID_SERIAL" == emulator-* ]] || exit 2
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
tools="$sdk/build-tools/36.1.0"
jar="$sdk/platforms/android-36/android.jar"
out=$(mktemp -d)
trap 'rm -rf -- "$out"' EXIT
mkdir -p "$out/classes" "$out/dex"
javac --release 8 -cp "$jar" -d "$out/classes" tests/android/OnlineCheck.java
"$tools/d8" --lib "$jar" --min-api 24 --output "$out/dex" "$out/classes/tessych/veyr/mobile/check/OnlineCheck.class"
"$tools/aapt2" link -I "$jar" --manifest tests/android/AndroidManifest.xml --min-sdk-version 24 --target-sdk-version 36 -o "$out/test.apk"
(cd "$out/dex" && zip -q "$out/test.apk" classes.dex)
"$tools/apksigner" sign --ks build-native/debug.keystore --ks-pass pass:android "$out/test.apk"
adb install --no-incremental -r "$out/test.apk"
adb shell am instrument -w tessych.veyr.mobile.check/.OnlineCheck | tee "$out/report"
grep -q '^INSTRUMENTATION_CODE: -1' "$out/report"
grep -q 'PASS SoundCloud stream metadata' "$out/report"
