#!/usr/bin/env python3
"""Builds d3dcompiler_47.dll (shadercache/shadercache.c) on this PC.

Run from Square-Desktop:  python tools/build_shadercache.py
Needs Visual Studio's Build Tools. The names passed on are read from this PC's own
d3dcompiler_47.dll, so none is missing."""
import os, pathlib, re, subprocess
from build_stretch import environment

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "tools/shadercache/shadercache.c"
WORK = ROOT / "build/shadercache"
OUT = ROOT / "desktop/resources/windows/d3dcompiler_47.dll"

env = environment()
WORK.mkdir(parents=True, exist_ok=True)
dll = pathlib.Path(os.environ["SystemRoot"]) / "System32/d3dcompiler_47.dll"
said = subprocess.run(["dumpbin", "/nologo", "/exports", str(dll)], capture_output=True, text=True, check=True, env=env).stdout
names = [n for n in re.findall(r"^\s+\d+\s+[0-9A-F]+\s+[0-9A-F]{8}\s+(\w+)", said, re.M) if n != "D3DCompile"]
assert "D3DReflect" in names, said
(WORK / "exports.h").write_text("".join(f"PASS({n})\n" for n in names))
subprocess.run(["cl", "/nologo", "/O2", "/MT", "/W3", "/LD", "/D_CRT_SECURE_NO_WARNINGS", f"/I{WORK}", str(SRC), f"/Fe{OUT}",
                f"/Fo{WORK}\\", "/link", "/NOIMPLIB", "/NOEXP", "bcrypt.lib", "dxguid.lib"], check=True, env=env, cwd=WORK)
print(f"{OUT}: {OUT.stat().st_size:,} bytes, {len(names) + 1} functions")
