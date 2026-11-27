"""Thor's APK check: file, integrity, checksum, signature, and (if a device is connected) install + launch.

Usage:
  python scripts/verify_apk.py <path/to/app.apk> [--package com.example.app] [--no-install]

Prints lines Thor pastes into 07-build-report.md, including exactly one of:
  Install: OK | Install: FAIL ... | Install not verified: no device
Exit code 0 = all checks that could run passed, 1 = a check failed.
"""
from __future__ import annotations

import argparse
import hashlib
import re
import subprocess
import sys
import time
import zipfile
from pathlib import Path

from awf_common import find_tool, say


def run(cmd: list[str], timeout: int = 120) -> tuple[int, str]:
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
        return r.returncode, (r.stdout + r.stderr).strip()
    except (OSError, subprocess.TimeoutExpired) as e:
        return 1, str(e)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("apk")
    ap.add_argument("--package")
    ap.add_argument("--no-install", action="store_true")
    a = ap.parse_args()
    apk = Path(a.apk)
    ok = True

    if not apk.is_file():
        say(f"File: NOT FOUND ({apk})")
        return 1
    size = apk.stat().st_size
    say(f"File: {apk.name}")
    say(f"Size: {size:,} bytes ({size / 1048576:.2f} MB)")
    if size == 0:
        say("Size check: FAIL (empty file)")
        return 1

    sha = hashlib.sha256(apk.read_bytes()).hexdigest()
    say(f"SHA-256: {sha}")

    try:
        with zipfile.ZipFile(apk) as z:
            bad = z.testzip()
            names = set(z.namelist())
        if bad:
            say(f"Integrity: FAIL (corrupt entry {bad})")
            ok = False
        else:
            say("Integrity: OK (valid ZIP archive)")
        missing = [n for n in ("AndroidManifest.xml", "classes.dex") if n not in names]
        if missing:
            say(f"Contents: FAIL (missing {', '.join(missing)})")
            ok = False
        else:
            say("Contents: OK (manifest and code present)")
    except zipfile.BadZipFile:
        say("Integrity: FAIL (not a valid APK/ZIP)")
        return 1

    apksigner = find_tool("apksigner")
    if apksigner:
        code, out = run([apksigner, "verify", "--print-certs", str(apk)])
        if code == 0:
            subj = re.search(r"certificate DN:\s*(.+)", out)
            say("Signature: OK" + (f" ({subj.group(1).strip()})" if subj else ""))
        else:
            say(f"Signature: FAIL ({out.splitlines()[-1] if out else 'apksigner error'})")
            ok = False
    else:
        say("Signature: not checked (apksigner not found in Android SDK build-tools)")

    package = a.package
    aapt = find_tool("aapt") or find_tool("aapt2")
    if aapt:
        code, out = run([aapt, "dump", "badging", str(apk)])
        if code == 0:
            m = re.search(r"package: name='([^']+)' versionCode='([^']*)' versionName='([^']*)'", out)
            if m:
                package = package or m.group(1)
                say(f"Package: {m.group(1)} | versionCode {m.group(2)} | versionName {m.group(3)}")
            sdk = re.search(r"sdkVersion:'(\d+)'", out)
            tgt = re.search(r"targetSdkVersion:'(\d+)'", out)
            if sdk or tgt:
                say(f"minSdk: {sdk.group(1) if sdk else '?'} | targetSdk: {tgt.group(1) if tgt else '?'}")
                if tgt and int(tgt.group(1)) < 36:
                    say("targetSdk check: WARNING (below 36, the current Google Play requirement)")

    if a.no_install:
        say("Install not verified: skipped (--no-install)")
        return 0 if ok else 1

    adb = find_tool("adb")
    if not adb:
        say("Install not verified: no device (adb not found)")
        return 0 if ok else 1
    code, out = run([adb, "devices"])
    devices = [l.split()[0] for l in out.splitlines()[1:] if l.strip().endswith("device")]
    if not devices:
        say("Install not verified: no device (start an emulator or connect a phone with USB debugging)")
        return 0 if ok else 1
    say(f"Device: {devices[0]}")
    code, out = run([adb, "-s", devices[0], "install", "-r", str(apk)], timeout=300)
    if code == 0 and "Success" in out:
        say("Install: OK")
    else:
        say(f"Install: FAIL ({out.splitlines()[-1] if out else 'unknown error'})")
        return 1

    if not package:
        say("Launch: not checked (pass --package <applicationId>)")
        return 0 if ok else 1
    run([adb, "-s", devices[0], "logcat", "-c"])
    code, out = run([adb, "-s", devices[0], "shell", "monkey", "-p", package,
                     "-c", "android.intent.category.LAUNCHER", "1"])
    time.sleep(6)
    _, pid = run([adb, "-s", devices[0], "shell", "pidof", package])
    _, crash = run([adb, "-s", devices[0], "logcat", "-d", "-b", "crash"])
    if pid.strip() and package not in crash:
        say(f"Launch: OK (app running, pid {pid.strip()})")
    else:
        tail = "\n".join(crash.splitlines()[-15:])
        say("Launch: FAIL (app not running after 6 s)")
        if tail:
            say("Crash log (last lines):\n" + tail)
        ok = False
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
