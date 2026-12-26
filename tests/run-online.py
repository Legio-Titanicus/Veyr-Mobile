"""Network smoke test of the packaged extractor. Reads metadata only."""
import io
import stat
import json
from pathlib import Path
import subprocess
import sys
from zipfile import ZipFile

root = Path(__file__).resolve().parents[1] / "build-native"
script = root / "deps/yt-dlp"
with ZipFile(root / "Veyr-Android-debug.apk") as apk:
    assert apk.read("assets/yt-dlp") == script.read_bytes()
    aliases = dict(line.split("=") for line in
                   apk.read("assets/python-links.properties").decode("ascii").splitlines())
    assert "libz.so.1" in aliases
    for abi in ("arm64-v8a", "armeabi-v7a", "x86", "x86_64"):
        for lib in ("libpython.so", "libpython.zip.so", "libqjs.so"):
            assert apk.getinfo(f"lib/{abi}/{lib}").file_size > 0

        with ZipFile(io.BytesIO(apk.read(f"lib/{abi}/libpython.zip.so"))) as archive:
            expected = {entry.filename for entry in archive.infolist()
                        if stat.S_ISLNK(entry.external_attr >> 16)}
            assert expected == {"usr/lib/" + name for name in aliases}
            for name, target in aliases.items():
                with archive.open("usr/lib/" + target) as lib:
                    assert lib.read(4) == b"\x7fELF", (abi, name, target)
            print("PASS", abi, len(aliases), "ELF links")


def extract(*args):
    raw = subprocess.check_output([sys.executable, str(script), "--ignore-config",
        "--no-cache-dir", "--no-warnings", "--socket-timeout", "10", "--retries", "1",
        "--extractor-retries", "1", "--dump-json", *args], timeout=75)
    return json.loads(raw)

for source in ("ytsearch1", "scsearch1"):
    hit = extract("--flat-playlist", "--", source + ":public domain classical")
    url = hit["webpage_url"]
    assert url.startswith("https://")
    stream = extract("--no-playlist", "-f",
        "ba[ext=m4a][protocol=https]/ba[protocol=https]/b[protocol=https]/ba[protocol^=m3u8]",
        "--", url)
    assert stream["url"].startswith("https://")
    print("PASS", source, stream["protocol"], stream["ext"])
