#!/usr/bin/env bash
# Builds an unsigned .ipa on macOS. TrollStore and SideStore sign it on install.
set -euo pipefail
cd "$(dirname "$0")"
xcodegen generate
rm -rf build/derived build/Payload build/Veyr.ipa
xcodebuild -project Veyr.xcodeproj -scheme Veyr -configuration Release \
  -sdk iphoneos -destination 'generic/platform=iOS' -derivedDataPath build/derived \
  CODE_SIGNING_ALLOWED=NO build
mkdir -p build/Payload
cp -R build/derived/Build/Products/Release-iphoneos/Veyr.app build/Payload/
(cd build && zip -qry Veyr.ipa Payload)
