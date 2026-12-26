#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build-native/deps
cd build-native
fetch() {
  local file="deps/$1"
  if [[ ! -f "$file" ]]; then
    curl -fLsS --retry 2 "$3" -o "$file.part"
    echo "$2  $file.part" | sha256sum -c -
    mv "$file.part" "$file"
  fi
  echo "$2  $file" | sha256sum -c -
}
fetch library.aar 579b5fb480892b1abc2b218c2089699d52759cc8d7ba256bf876453f0365faef \
  https://repo.maven.apache.org/maven2/io/github/junkfood02/youtubedl-android/library/0.18.1/library-0.18.1.aar
fetch yt-dlp 64dc23fcd1838b1c085d20b4e60c63add7d8847f93348f58f28dc91ddf9a07cf \
  https://github.com/yt-dlp/yt-dlp/releases/download/2026.12.12/yt-dlp
mkdir -p runtime/assets runtime/lib
cp deps/yt-dlp runtime/assets/yt-dlp
for abi in arm64-v8a armeabi-v7a x86 x86_64; do
  mkdir -p "runtime/lib/$abi"
  unzip -oqj deps/library.aar "jni/$abi/*.so" -d "runtime/lib/$abi"
done
python3 ../python-links.py
