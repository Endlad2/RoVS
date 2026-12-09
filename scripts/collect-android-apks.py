#!/usr/bin/env python3
"""Check ABI coverage and byte-for-byte identity of CI-built native cores."""
import hashlib
import pathlib
import shutil
import sys
import zipfile

ABIS = {"arm64-v8a": 183, "armeabi-v7a": 40, "x86_64": 62}
variant = sys.argv[1]
assert variant in {"debug", "release"}
root = pathlib.Path("app/src/main/jniLibs")
out = pathlib.Path("android-apks")
out.mkdir(exist_ok=True)
expected = {}
for abi, machine in ABIS.items():
    data = (root / abi / "libclient.so").read_bytes()
    if data[:4] != b"\x7fELF" or data[5] != 1 or int.from_bytes(data[18:20], "little") != machine:
        raise SystemExit(f"Wrong ELF architecture: {abi}")
    expected[abi] = hashlib.sha256(data).digest()

seen = set()
for apk in sorted(pathlib.Path(f"app/build/outputs/apk/{variant}").rglob("*.apk")):
    with zipfile.ZipFile(apk) as z:
        cores = {
            name.split("/")[1]: name
            for name in z.namelist()
            if name.startswith("lib/") and name.endswith("/libclient.so")
        }
        if set(cores) == set(ABIS):
            label = "universal"
        elif len(cores) == 1 and next(iter(cores)) in ABIS:
            label = next(iter(cores))
        else:
            raise SystemExit(f"{apk}: unexpected core ABIs {list(cores)}")
        for abi, name in cores.items():
            if hashlib.sha256(z.read(name)).digest() != expected[abi]:
                raise SystemExit(f"{apk}: {abi} core differs from downloaded artifact")
    if label in seen:
        raise SystemExit(f"Duplicate APK for {label}")
    seen.add(label)
    suffix = "" if variant == "release" else "-debug"
    dest = out / f"RoVS-{label}{suffix}.apk"
    shutil.copyfile(apk, dest)
    print(f"{dest}: verified {', '.join(cores)}")
if seen != set(ABIS) | {"universal"}:
    raise SystemExit(f"Incomplete APK set: {seen}")
