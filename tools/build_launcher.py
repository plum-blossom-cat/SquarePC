#!/usr/bin/env python3
"""Builds dist/Square/Square.exe (launcher/launcher.c). Run from Square-Desktop:
python tools/build_launcher.py. Needs Visual Studio's Build Tools."""
import pathlib
import subprocess
from build_stretch import environment

ROOT = pathlib.Path(__file__).resolve().parent.parent
WORK = ROOT / "build/launcher"
OUT = ROOT / "dist/Square/Square.exe"
env = environment()
WORK.mkdir(parents=True, exist_ok=True)
OUT.parent.mkdir(parents=True, exist_ok=True)
subprocess.run(["rc", "/nologo", f"/fo{WORK / 'res.res'}", "res.rc"], check=True, env=env, cwd=ROOT / "tools/launcher")
subprocess.run(["cl", "/nologo", "/O2", "/MT", "/W3", "/DUNICODE", "/D_UNICODE", "/D_CRT_SECURE_NO_WARNINGS", str(ROOT / "tools/launcher/launcher.c"),
                str(WORK / "res.res"), f"/Fe{OUT}", f"/Fo{WORK}\\", "/link", "/SUBSYSTEM:WINDOWS",
                "user32.lib", "shell32.lib"], check=True, env=env, cwd=WORK)
print(f"{OUT}: {OUT.stat().st_size:,} bytes")
