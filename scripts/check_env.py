"""Check this computer has everything the Avengers team needs to build an APK.

Usage:
  python scripts/check_env.py

REQUIRED items missing -> exit code 1. Optional items only print a tip.
"""
from __future__ import annotations

import os
import platform
import re
import shutil
import subprocess
import sys

from awf_common import ROOT, find_tool, sdk_dir, say

WIN = platform.system() == "Windows"
results: list[tuple[str, str, str, str]] = []  # (status, item, detail, how to fix)


def add(status, item, detail="", fix=""):
    results.append((status, item, detail, fix))


def run(cmd):
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=30)
        return (r.stdout + r.stderr).strip()
    except (OSError, subprocess.TimeoutExpired):
        return ""


def main() -> int:
    v = sys.version_info
    add("OK" if v >= (3, 8) else "MISSING", "Python 3.8+", f"{v.major}.{v.minor}.{v.micro}",
        "Install Python from https://www.python.org/downloads/")

    java = shutil.which("java")
    jh = os.environ.get("JAVA_HOME")
    if not java and jh:
        cand = os.path.join(jh, "bin", "java.exe" if WIN else "java")
        java = cand if os.path.isfile(cand) else None
    if java:
        out = run([java, "-version"])
        m = re.search(r'version "(\d+)(?:\.(\d+))?', out)
        major = int(m.group(1)) if m else 0
        if major == 1 and m and m.group(2):
            major = int(m.group(2))
        add("OK" if major >= 17 else "MISSING", "JDK 17+", f"Java {major}" if major else out[:60],
            "Install JDK 17 or 21 (Android Studio bundles one: set JAVA_HOME to <Android Studio>/jbr)")
    else:
        add("MISSING", "JDK 17+", "java not found",
            "Install Android Studio and set JAVA_HOME to its bundled JDK (<Android Studio>\\jbr on Windows)")

    sdk = sdk_dir()
    if sdk:
        add("OK", "Android SDK", str(sdk))
        plats = sorted((int(m.group(1)) for p in (sdk / "platforms").glob("android-*")
                        if (m := re.match(r"android-(\d+)", p.name))), reverse=True) if (sdk / "platforms").is_dir() else []
        add("OK" if plats and plats[0] >= 36 else "MISSING", "SDK Platform 36+",
            f"installed: {', '.join(map(str, plats[:4])) or 'none'}",
            "Android Studio > Settings > Android SDK > SDK Platforms: tick Android 16 (API 36)")
        bts = sorted((p.name for p in (sdk / "build-tools").iterdir()), reverse=True) if (sdk / "build-tools").is_dir() else []
        add("OK" if bts else "MISSING", "SDK Build-Tools", bts[0] if bts else "none",
            "Android Studio > Settings > Android SDK > SDK Tools: tick Build-Tools")
        if not os.environ.get("ANDROID_HOME"):
            add("TIP", "ANDROID_HOME variable", "not set (SDK found anyway)",
                f"Set ANDROID_HOME={sdk} so Gradle always finds the SDK")
    else:
        add("MISSING", "Android SDK", "not found",
            "Install Android Studio (https://developer.android.com/studio), open it once, then set ANDROID_HOME")

    adb = find_tool("adb")
    add("OK" if adb else "MISSING", "adb (platform-tools)", adb or "not found",
        "Android Studio > Settings > Android SDK > SDK Tools: tick Android SDK Platform-Tools")
    if adb:
        out = run([adb, "devices"])
        devs = [l.split()[0] for l in out.splitlines()[1:] if l.strip().endswith("device")]
        add("OK" if devs else "TIP", "Phone or emulator connected", ", ".join(devs) or "none",
            "Optional but recommended: start an emulator (Android Studio > Device Manager) so Thor can test-install the APK")

    emu = find_tool("emulator")
    add("OK" if emu else "TIP", "Android Emulator", emu or "not found",
        "Optional: Android Studio > Settings > Android SDK > SDK Tools: tick Android Emulator")

    git = shutil.which("git")
    add("OK" if git else "MISSING", "Git", run(["git", "--version"]) if git else "not found",
        "Install Git from https://git-scm.com/downloads (on Windows this also gives Claude Code its Bash shell)")

    claude = shutil.which("claude")
    add("OK" if claude else "TIP", "Claude Code CLI", claude or "not found on PATH",
        "Install: see https://code.claude.com/docs (needed to run the agents)")

    n_agents = len(list((ROOT / ".claude" / "agents").glob("*.md")))
    add("OK" if n_agents >= 12 else "MISSING", "Agents installed in .claude/", f"{n_agents} of 12",
        "Run: python scripts/install_agents.py")

    node = shutil.which("node")
    add("OK" if node else "TIP", "Node.js (Expo path only)", run(["node", "--version"]) if node else "not found",
        "Only needed if Doctor Strange picks Expo React Native")

    width = max(len(r[1]) for r in results)
    say("Avengers AI Workflow — environment check\n")
    for status, item, detail, fix in results:
        mark = {"OK": "[ OK ]", "MISSING": "[MISS]", "TIP": "[TIP ]"}[status]
        say(f"{mark} {item:<{width}}  {detail}")
        if status != "OK" and fix:
            say(f"       {'':<{width}}  -> {fix}")
    missing = [r for r in results if r[0] == "MISSING"]
    say("")
    if missing:
        say(f"NOT READY: {len(missing)} required item(s) missing. Fix the [MISS] lines above, then run this again.")
        return 1
    say("READY: all required tools found.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
