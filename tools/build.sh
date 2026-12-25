#!/bin/bash
# Asks the Windows build loop (loop.cmd) for a build and waits for it: tools/build.sh [tasks...]
cd "$(dirname "$0")/.."
TASKS="${*:-:desktop:compileKotlin}"
python3 tools/sync.py >/dev/null || exit 1
start=$(date +%s)
printf '%s\r\n' "$TASKS" > request.txt
while [ -e request.txt ]; do sleep 1; [ $(( $(date +%s) - start )) -gt 60 ] && { echo "build loop not answering (is loop.cmd running?)"; exit 2; }; done
sleep 2
while ! tail -1 build.log | grep -q '^EXIT'; do sleep 2; [ $(( $(date +%s) - start )) -gt 170 ] && { echo "still building"; exit 3; }; done
tail -1 build.log
