#!/usr/bin/env python3
"""Builds the Spotify engine (squarecore.dll) on this PC, from ../Square/native.

Run from Square-Desktop:  python tools/build_native.py

Needs Rust (rustup, the x86_64-pc-windows-msvc toolchain) and Visual Studio's
Build Tools. The Android source is copied to build/native first and the desktop
changes are made on the copy: ../Square is never touched.
* native/desktop-logging.patch: the engine's log goes to stderr.
* engine_startup.py: it connects sooner.
* DEVICE below: the PC shows as a computer in Spotify Connect, not a phone.
"""
import os
import pathlib
import shutil
import subprocess
import sys

from engine_startup import CHANGES

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT.parent / "Square/native"
WORK = ROOT / "build/native"
OUT = ROOT / "desktop/resources/windows/squarecore.dll"
TARGET = "x86_64-pc-windows-msvc"
DEVICE = ("device_type: DeviceType::Smartphone,", "device_type: DeviceType::Computer,")


def main():
    # target/ is kept between runs, so a rebuild only compiles what changed.
    shutil.copytree(SRC, WORK / "native", dirs_exist_ok=True, ignore=shutil.ignore_patterns("target"))
    subprocess.run(["git", "apply", "-p0", "--unsafe-paths", "--directory", "native",
                    "-p1", str(ROOT / "native/desktop-logging.patch")],
                   cwd=WORK, check=True, env={**os.environ, "GIT_CEILING_DIRECTORIES": str(WORK.parent)})
    engine = WORK / "native/src/engine.rs"
    text = engine.read_text(encoding="utf-8")
    if DEVICE[0] not in text:
        sys.exit("engine.rs: the device type line has changed; update DEVICE")
    engine.write_text(text.replace(*DEVICE), encoding="utf-8", newline="\n")
    for name, before, after in CHANGES:
        file = WORK / "native" / name
        text = file.read_text(encoding="utf-8")
        if text.count(before) != 1:
            sys.exit(f"{name}: changed upstream; update tools/engine_startup.py at\n{before}")
        file.write_text(text.replace(before, after), encoding="utf-8", newline="\n")
    # The C runtime linked in: no Visual C++ redistributable to ask for.
    env = {**os.environ, "RUSTFLAGS": "-C target-feature=+crt-static"}
    subprocess.run(["cargo", "build", "--release", "--locked", "--target", TARGET,
                    "--target-dir", str(WORK / "target")], cwd=WORK / "native", check=True, env=env)
    dll = WORK / "target" / TARGET / "release/squarecore.dll"
    shutil.copyfile(dll, OUT)
    print(f"{OUT}: {OUT.stat().st_size:,} bytes")


if __name__ == "__main__":
    main()
