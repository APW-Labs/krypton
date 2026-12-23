#!/usr/bin/env python3
"""Counts how often each marker appears in the app's Java heap. Prints counts only.

The dump holds every secret the app had in memory, so it is deleted from the phone and from this
computer when the check ends, unless you pass --keep.
"""
import os
import subprocess
import sys
import tempfile

PKG = "org.apwlabs.krypton"
REMOTE = "/data/local/tmp/krypton-check.hprof"


def adb(*args, check=True):
    return subprocess.run(["adb", *args], check=check, capture_output=True, text=True)


def main():
    args = sys.argv[1:]
    keep = "--keep" in args
    markers = [a for a in args if a != "--keep"]
    if not markers:
        sys.exit("usage: heapcheck.py [--keep] MARKER [MARKER ...]")

    pid = adb("shell", "pidof", PKG, check=False).stdout.strip()
    if not pid:
        sys.exit("The app isn't running. Open it first.")

    adb("shell", "run-as", PKG, "kill", "-10", pid, check=False)   # asks the runtime for a garbage collection
    dump = adb("shell", "am", "dumpheap", "-g", PKG, REMOTE, check=False)
    if dump.returncode != 0 or "rror" in dump.stderr:
        print("Couldn't force a garbage collection. Counts may include garbage not yet collected.")
        adb("shell", "am", "dumpheap", PKG, REMOTE)

    local = os.path.join(tempfile.mkdtemp(), "krypton.hprof")
    try:
        adb("pull", REMOTE, local)
        with open(local, "rb") as f:
            data = f.read()
        print(f"Heap dump: {len(data) // 1024 // 1024} MB")
        found = False
        for m in markers:
            text = data.count(m.encode("utf-8"))
            wide = data.count(m.encode("utf-16-le"))
            found = found or bool(text or wide)
            print(f"{m}: {text} as text, {wide} as wide text")
        print("RESULT: " + ("found, something still holds a copy" if found else "none found"))
    finally:
        adb("shell", "rm", "-f", REMOTE, check=False)
        if keep:
            print(f"Kept {local}. It contains your secrets. Delete it when you're done.")
        else:
            os.remove(local)
            os.rmdir(os.path.dirname(local))


main()