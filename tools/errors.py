#!/usr/bin/env python3
"""The latest build's errors from build.log, shortened: python3 tools/errors.py [N]"""
import re, sys, collections, pathlib
log = (pathlib.Path(__file__).resolve().parent.parent / "build.log").read_text(errors="replace")
runs = [r for r in log.split("Waiting for changes to input files") if "BUILD " in r]
last = runs[-1] if runs else log
if "BUILD SUCCESSFUL" in last: print("BUILD SUCCESSFUL"); sys.exit()
status = re.findall(r"BUILD \w+ in \S+", last)
errs = [l for l in last.splitlines() if l.startswith("e: ")]
def short(l):
    l = re.sub(r"file:///C:/Users/[^ ]*?/Square-Desktop/desktop/src/(synced/kotlin|main/kotlin)/", "", l)
    return l.replace("dev/lelonio/square/", "")
print(status, len(errs), "errors")
n = int(sys.argv[1]) if len(sys.argv) > 1 else 60
for l in errs[:n]: print(short(l)[:230])
kinds = collections.Counter(re.sub(r"'[^']*'", "'X'", short(l).split(" ", 2)[-1])[:70] for l in errs)
print("--- kinds"); [print(c, k) for k, c in kinds.most_common(15)]
if not errs:
    i = last.find("What went wrong"); print(last[i:i+1500])
