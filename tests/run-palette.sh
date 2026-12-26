#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf -- "$out"' EXIT
javac -d "$out" app/src/main/java/tessych/veyr/mobile/ArtworkPalette.java app/src/main/java/tessych/veyr/mobile/CookieProfile.java tests/PaletteTest.java
java -cp "$out" tessych.veyr.mobile.PaletteTest
