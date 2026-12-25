#!/usr/bin/env python3
"""Makes dist/Square/square.aot, with which the app starts in half the time.

Run from Square-Desktop after every `gradlew :desktop:windowsApp`:
    python tools/build_startcache.py
Java's own ahead-of-time cache (JEP 483): the classes of a start, already read and
linked. The app is started once on an empty profile, nobody signed in, watched by
Java (slow: a minute or so, with its window open), and ends by itself.
startup-classes.txt names the classes of the pages a signed-in start opens; a name
that has gone is skipped. Tied to the exact jars: another build needs another cache.
"""
import os
import pathlib
import subprocess
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parent.parent
DIST = ROOT / "dist/Square"
WORK = ROOT / "build/startcache"
# As in launcher.c.
JVM = ["-Xss8m", "-XX:+UseSerialGC", "-Xmx512m", "--add-opens=java.desktop/java.awt=ALL-UNNAMED"]

FILES_DATE = 1767225600  # 2026-01-01 00:00 UTC


def main():
    WORK.mkdir(parents=True, exist_ok=True)
    # Java holds the cache to the dates of these files: one for all of them, which
    # Square.exe puts back after the app is copied or unzipped (launcher.c, FILES_DATE).
    for file in [*(DIST / "lib").glob("*.jar"), DIST / "runtime/lib/modules"]:
        os.utime(file, (FILES_DATE, FILES_DATE))
    out, conf, fresh = DIST / "square.aot", WORK / "square.aotconf", WORK / "square.aot"
    for old in (conf, fresh):
        old.unlink(missing_ok=True)
    classpath = next(l for l in (DIST / "square.args").read_text().splitlines() if l.startswith("-cp ")).split()
    env = {**os.environ, "APPDATA": str(WORK), "LOCALAPPDATA": str(WORK)}
    java = [str(DIST / "runtime/bin/java.exe"), *JVM]
    began = time.time()
    with open(WORK / "train.log", "w") as log:
        subprocess.run([*java, "-XX:AOTMode=record", f"-XX:AOTConfiguration={conf}",
                        f"-Dcompose.application.resources.dir={DIST / 'app-resources'}",
                        f"-Dsquare.train={ROOT / 'tools/startup-classes.txt'}",
                        *classpath, "dev.lelonio.square.desktop.MainKt"],
                       cwd=DIST, env=env, stdout=log, stderr=log, timeout=400)
        if not conf.exists() or not conf.stat().st_size:
            sys.exit(f"nothing recorded; see {WORK / 'train.log'}")
        subprocess.run([*java, "-XX:AOTMode=create", f"-XX:AOTConfiguration={conf}", f"-XX:AOTCache={fresh}", *classpath],
                       cwd=DIST, env=env, stdout=log, stderr=log, timeout=200, check=True)
    os.replace(fresh, out)
    conf.unlink()
    print(f"{out}: {out.stat().st_size >> 20} MB in {time.time() - began:.0f} s")


if __name__ == "__main__":
    main()
