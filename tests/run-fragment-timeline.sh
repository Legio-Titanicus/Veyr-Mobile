#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
testdir="$(mktemp -d)"
trap 'rm -r -- "$testdir"' EXIT
javac -d "$testdir" app/src/main/java/tessych/veyr/mobile/FragmentTimeline.java tests/FragmentTimelineTest.java
cd "$testdir"
ffmpeg -loglevel error -f lavfi -i 'sine=frequency=440:sample_rate=44100' -t 16 -c:a aac -hls_time 5 -hls_segment_type fmp4 sample.m3u8
java tessych.veyr.mobile.FragmentTimelineTest
ffmpeg -v error -xerror -i seek.mp4 -f null -
python - <<'PY'
import json,subprocess
def packets(file):
    raw=subprocess.check_output(['ffprobe','-v','error','-show_packets','-show_data_hash','sha256',
        '-show_entries','packet=pts_time,data_hash','-of','json',file])
    return json.loads(raw)['packets']
source=packets('sample.m3u8')
part=packets('seek.mp4')
offset=len(source)-len(part)
assert abs(float(source[offset]['pts_time'])-7.31551)<.025
assert abs(float(part[0]['pts_time']))<.025
assert [p['data_hash'] for p in source[offset:]]==[p['data_hash'] for p in part]
assert all(0<float(b['pts_time'])-float(a['pts_time'])<.025 for a,b in zip(part,part[1:]))
print('PASS: seek within one AAC frame, continuous timestamps, all remaining packets preserved')
PY
