#!/usr/bin/env python3
"""Builds spotstretch.dll (speed and pitch) on this PC.

Run from Square-Desktop:  python tools/build_stretch.py

The Android app's own wrapper (../Square/app/src/main/cpp/stretch.cpp) around
Bungee (MPL-2.0), fetched unmodified at the tag the Android build pins. Needs
Visual Studio's Build Tools (headers, libraries, linker) and the Android NDK: its
Clang does the compiling, for Windows, since Bungee is not written for MSVC's own
compiler, and its jni.h is the one used.
"""
import concurrent.futures
import os
import pathlib
import re
import shutil
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
APP = ROOT.parent / "Square/app"
CPP = APP / "src/main/cpp"
WORK = ROOT / "build/stretch"
BUNGEE = WORK / "bungee"
OUT = ROOT / "desktop/resources/windows/spotstretch.dll"
VSWHERE = r"C:\Program Files (x86)\Microsoft Visual Studio\Installer\vswhere.exe"
# Every native function the app declares: one left out is only missed when it is called.
NAMES = re.findall(r"external fun (\w+)", (APP / "src/main/java/dev/lelonio/square/playback/Stretcher.kt").read_text(encoding="utf-8"))


def environment() -> dict:
    vs = subprocess.run([VSWHERE, "-latest", "-products", "*", "-property", "installationPath"],
                        capture_output=True, text=True, check=True).stdout.strip()
    bat = pathlib.Path(vs) / "VC/Auxiliary/Build/vcvars64.bat"
    said = subprocess.run(f'cmd /s /c ""{bat}" >nul && set"', capture_output=True, text=True, check=True).stdout
    env = dict(line.split("=", 1) for line in said.splitlines() if "=" in line)
    key = next(k for k in env if k.upper() == "PATH")
    os.environ["PATH"] = env[key]  # where subprocess looks for link.exe
    return env


def main():
    env = environment()
    tag = re.search(r'bungeeTag = "([^"]+)"', (APP / "build.gradle.kts").read_text(encoding="utf-8")).group(1)
    if not (BUNGEE / "bungee/Bungee.h").exists():
        WORK.mkdir(parents=True, exist_ok=True)
        subprocess.run(["git", "clone", "--depth", "1", "--branch", tag, "--recurse-submodules=submodules/eigen",
                        "--shallow-submodules", "https://github.com/bungee-audio-stretch/bungee.git", str(BUNGEE)], check=True)
    shutil.copytree(CPP / "pffft", BUNGEE / "submodules/pffft", dirs_exist_ok=True)
    ndk = sorted((pathlib.Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk/ndk").iterdir())[-1]
    llvm = ndk / "toolchains/llvm/prebuilt/windows-x86_64"
    jni = WORK / "jni"
    jni.mkdir(exist_ok=True)
    shutil.copyfile(llvm / "sysroot/usr/include/jni.h", jni / "jni.h")
    common = [str(llvm / "bin/clang.exe"), "--driver-mode=cl", "--target=x86_64-pc-windows-msvc", "/nologo", "/c", "/O2", "/MT", "/DNDEBUG", "/D_USE_MATH_DEFINES", "/D_ALLOW_COMPILER_AND_STL_VERSION_MISMATCH", "/DNOMINMAX",
              "-Wno-everything", "-msse4.1"]
    cpp = common + ["/std:c++20", "/FIvector", "/FIcmath", "/FIarray", "/FIoptional", "/FIstring", "/FIalgorithm", "/FInumbers", "/EHsc", "/DBUNGEE_SELF_TEST=0", "/Deigen_assert=BUNGEE_ASSERT1",
                    f'/DBUNGEE_VERSION="{tag}"', f"/I{jni}", f"/I{BUNGEE}", f"/I{BUNGEE}/submodules",
                    f"/I{BUNGEE}/submodules/eigen"]
    c = common + ["/clang:-ffast-math", "/clang:-fno-finite-math-only"]
    jobs = [(c, f) for f in (BUNGEE / "submodules/pffft").glob("*.c")]
    jobs += [(cpp, f) for f in [CPP / "stretch.cpp", *sorted((BUNGEE / "src").glob("*.cpp"))]]
    objs = []

    def compile_one(job):
        flags, src = job
        # With its folder's name: stretch.cpp and Bungee's Stretch.cpp are one file name to Windows.
        obj = WORK / f"{src.parent.name}-{src.stem}.obj"
        done = subprocess.run([*flags, f"/Fo{obj}", str(src)], env=env, capture_output=True, text=True)
        if done.returncode:
            raise SystemExit(f"{src.name}:\n{done.stdout}{done.stderr}"[:6000])
        return obj

    with concurrent.futures.ThreadPoolExecutor(6) as pool:
        objs = list(pool.map(compile_one, jobs))
    exports = [f"/EXPORT:Java_dev_lelonio_square_playback_Stretcher_{n}" for n in NAMES]
    dll = WORK / "spotstretch.dll"
    subprocess.run(["link.exe", "/nologo", "/DLL", f"/OUT:{dll}", *exports, *map(str, objs)], env=env, check=True)
    shutil.copyfile(dll, OUT)
    print(f"{OUT}: {OUT.stat().st_size:,} bytes")


if __name__ == "__main__":
    main()
