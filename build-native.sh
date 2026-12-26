#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
tools="$sdk/build-tools/36.1.0"
jar="$sdk/platforms/android-36/android.jar"
src="$root/app/src/main"
out="$root/build-native"
for tool in aapt2 d8 zipalign apksigner; do test -x "$tools/$tool" || { echo "Missing $tools/$tool" >&2; exit 2; }; done
test -f "$jar"
for cmd in javac jar keytool zip; do command -v "$cmd" >/dev/null; done
bash "$root/prepare-online.sh"
mkdir -p "$out"
work="$(mktemp -d "$out/work.XXXXXXXX")"
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$work"/{generated,classes,dex}
"$tools/aapt2" compile --dir "$src/res" -o "$work/resources.zip"
"$tools/aapt2" link -I "$jar" --manifest "$src/AndroidManifest.xml" -A "$src/assets" -A "$out/runtime/assets" --min-sdk-version 24 --target-sdk-version 36 --java "$work/generated" -o "$work/base.apk" "$work/resources.zip"
mapfile -d '' sources < <(find "$src/java" "$work/generated" -type f -name '*.java' -print0)
javac --release 8 -cp "$jar" -d "$work/classes" "${sources[@]}"
jar cf "$work/classes.jar" -C "$work/classes" .
"$tools/d8" --min-api 24 --lib "$jar" --output "$work/dex" "$work/classes.jar"
cp "$work/base.apk" "$work/unsigned.apk"
(cd "$work/dex" && zip -q -0 "$work/unsigned.apk" classes*.dex)
(cd "$out/runtime" && zip -qr "$work/unsigned.apk" lib)
"$tools/zipalign" -f 4 "$work/unsigned.apk" "$work/aligned.apk"
if [[ ! -f "$out/debug.keystore" ]]; then
  keytool -genkeypair -keystore "$out/debug.keystore" -storepass android -keypass android -alias androiddebugkey -dname 'CN=Android Debug,O=Android,C=US' -keyalg RSA -keysize 2048 -validity 10000 -noprompt
fi
"$tools/apksigner" sign --ks "$out/debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "$out/Veyr-Android-debug.apk" "$work/aligned.apk"
"$tools/apksigner" verify --verbose "$out/Veyr-Android-debug.apk"
"$tools/aapt2" dump badging "$out/Veyr-Android-debug.apk" | sed -n '/^package:/p; /^minSdkVersion:/p; /^targetSdkVersion:/p; /^application-label:/p; /^launchable-activity:/p'

permissions="$("$tools/aapt2" dump permissions "$out/Veyr-Android-debug.apk")"
expected=$(printf 'android.permission.%s\n' INTERNET ACCESS_NETWORK_STATE FOREGROUND_SERVICE FOREGROUND_SERVICE_MEDIA_PLAYBACK WAKE_LOCK | sort)
actual=$(sed -n "s/^uses-permission: name='\\([^']*\\)'.*/\\1/p" <<< "$permissions" | sort)
[[ "$actual" == "$expected" ]] || { echo "$permissions" >&2; exit 3; }
unzip -tq "$out/Veyr-Android-debug.apk" assets/yt-dlp 'lib/*/libpython.so' 'lib/*/libpython.zip.so' 'lib/*/libqjs.so' assets/python-links.properties
"$tools/zipalign" -c 4 "$out/Veyr-Android-debug.apk"
sha256sum "$out/Veyr-Android-debug.apk"
echo "APK: $out/Veyr-Android-debug.apk"
