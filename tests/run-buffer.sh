#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf -- "$out"' EXIT
javac -d "$out" app/src/main/java/tessych/veyr/mobile/RangeBuffer.java tests/RangeBufferTest.java
timeout 20 java -cp "$out" tessych.veyr.mobile.RangeBufferTest
