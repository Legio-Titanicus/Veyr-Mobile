"""Export verified ELF aliases for Android, where ZipInputStream drops Unix modes."""
from pathlib import Path
import re
import stat
from zipfile import ZipFile


def aliases(path):
    with ZipFile(path) as archive:
        links = {}
        for entry in archive.infolist():
            if not stat.S_ISLNK(entry.external_attr >> 16):
                continue
            name = entry.filename.removeprefix("usr/lib/")
            target = archive.read(entry).decode("ascii")
            for value in (name, target):
                if not re.fullmatch(r"lib[\w.+-]+\.so(?:\.\d+)*", value):
                    raise ValueError(f"Invalid library alias in {path}: {value}")
            links[name] = target
        for name in links:
            target = links[name]
            seen = {name}
            while target in links:
                if target in seen:
                    raise ValueError(f"Circular link: {name}")
                seen.add(target)
                target = links[target]
            with archive.open("usr/lib/" + target) as binary:
                if binary.read(4) != b"\x7fELF":
                    raise ValueError(f"Invalid ELF target: {target}")
            links[name] = target
        if "libz.so.1" not in links:
            raise ValueError("Missing zlib alias")
        return links


runtime = Path("runtime")
links = aliases(runtime / "lib/arm64-v8a/libpython.zip.so")
for abi in ("armeabi-v7a", "x86", "x86_64"):
    if aliases(runtime / "lib" / abi / "libpython.zip.so") != links:
        raise ValueError(f"Different aliases for {abi}")
(runtime / "assets/python-links.properties").write_text(
    "".join(f"{name}={target}\n" for name, target in sorted(links.items())), encoding="ascii"
)
print(f"Verified {len(links)} Python library aliases for 4 ABIs")
