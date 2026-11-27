"""Check a phase's quality gate before Nick Fury starts the next phase.

Usage:
  python scripts/check_gate.py <phase 1-8>

Prints PASS / FAIL with the reasons. Exit code 0 = pass, 1 = fail.
A pass means the required files and markers exist — Fury still reads the content.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

from awf_common import APP_DIR, MISSION, OUTPUT_DIR, ROOT, parse_bugs, read_text, say

US_RE = re.compile(r"\bUS-(\d+)\b")


def requirements() -> tuple[str, dict, dict]:
    """Return (text, stories {US-id: {feature, acs}}, features {F-id: priority})."""
    text = read_text(MISSION / "01-requirements.md")
    features = {}
    for m in re.finditer(r"^\|\s*\**(F\d+)\**\s*\|[^|\n]*\|\s*\**(Must|Should|Could|Later)\**\s*\|", text, re.M | re.I):
        features[m.group(1).upper()] = m.group(2).capitalize()
    stories: dict = {}
    current = None
    for line in text.splitlines():
        m = re.match(r"^\s*[-*#\s]*\**\s*(US-\d+)\**\s*(?:\((F\d+)\))?", line)
        if m:
            current = m.group(1)
            stories.setdefault(current, {"feature": (m.group(2) or "").upper(), "acs": 0})
            continue
        if current and re.match(r"^\s*[-*]?\s*\**AC\**\s*[:\d]", line):
            stories[current]["acs"] += 1
    return text, stories, features


def must_stories(stories: dict, features: dict) -> list[str]:
    return [s for s, v in stories.items() if features.get(v["feature"]) == "Must"]


def need(path: Path, problems: list[str]) -> str:
    text = read_text(path)
    if not text.strip():
        problems.append(f"{path.relative_to(ROOT)} is missing or empty")
    return text


def gate1(p: list[str], w: list[str]) -> None:
    text, stories, features = requirements()
    if not text:
        p.append("mission/01-requirements.md is missing")
        return
    if not re.search(r"APPROVED-BY-USER:\s*yes", text, re.I):
        p.append("user approval line 'APPROVED-BY-USER: yes' not found (Fury adds it after the user agrees)")
    musts = [f for f, pr in features.items() if pr == "Must"]
    if not 3 <= len(musts) <= 8:
        p.append(f"MVP must have 3–8 Must features in the features table; found {len(musts)}")
    if not stories:
        p.append("no user stories (US-<n>) found")
    for s, v in stories.items():
        if v["acs"] == 0:
            p.append(f"{s} has no acceptance criteria (AC: lines)")
        if not v["feature"]:
            w.append(f"{s} is not linked to a feature, e.g. 'US-1 (F1): ...'")
    for f in musts:
        if not any(v["feature"] == f for v in stories.values()):
            p.append(f"Must feature {f} has no user story")
    if "## for beginners" not in text.lower():
        p.append("missing '## For beginners' section")


def gate2(p: list[str], w: list[str]) -> None:
    _, stories, _ = requirements()
    design = need(MISSION / "02-design.md", p)
    if not design:
        return
    found = set(f"US-{n}" for n in US_RE.findall(design))
    missing = [s for s in stories if s not in found]
    if missing:
        p.append("user stories not mapped to any screen: " + ", ".join(missing))
    for sec in ("## Screens", "## Navigation map", "## Theme", "## For beginners"):
        if sec.lower() not in design.lower():
            p.append(f"missing section '{sec}'")


def gate3(p: list[str], w: list[str]) -> None:
    arch = need(MISSION / "03-architecture.md", p)
    if not arch:
        return
    def num(key):
        m = re.search(rf"{key}\**\s*[:=]\s*\**\s*(\d+)", arch, re.I)
        return int(m.group(1)) if m else None
    t, c, mn = num("targetSdk"), num("compileSdk"), num("minSdk")
    if t is None:
        p.append("targetSdk not stated (write 'targetSdk: 36')")
    elif t < 36:
        p.append(f"targetSdk {t} is below the Google Play requirement of 36")
    if c is None:
        p.append("compileSdk not stated")
    elif t and c < t:
        p.append("compileSdk must be >= targetSdk")
    if mn is None:
        p.append("minSdk not stated")
    for sec in ("## Stack", "## Libraries", "## ADRs", "## For beginners"):
        if sec.lower() not in arch.lower():
            p.append(f"missing section '{sec}'")


def gate4(p: list[str], w: list[str]) -> None:
    rep = need(MISSION / "04-setup-report.md", p)
    if rep and "BUILD SUCCESSFUL" not in rep and "expo" not in rep.lower():
        p.append("04-setup-report.md has no 'BUILD SUCCESSFUL' line from a real build")
    if not any((APP_DIR / f).exists() for f in ("gradlew", "gradlew.bat", "package.json")):
        p.append("app/ has no gradlew (or package.json for Expo) — project not created")


def gate5(p: list[str], w: list[str]) -> None:
    _, stories, features = requirements()
    log = need(MISSION / "05-dev-log.md", p)
    if not log:
        return
    rows = {}
    for line in log.splitlines():
        for s in US_RE.findall(line):
            st = re.search(r"\b(DONE|PARTIAL|SKIPPED)\b", line)
            if st:
                rows[f"US-{s}"] = st.group(1)
    for s in stories:
        if s not in rows:
            p.append(f"{s} has no row in 05-dev-log.md")
    for s in must_stories(stories, features):
        if rows.get(s) and rows[s] != "DONE":
            p.append(f"{s} belongs to a Must feature but is {rows[s]}")
    for s, st in rows.items():
        if st != "DONE" and s not in must_stories(stories, features):
            w.append(f"{s} is {st}")
    if "BUILD SUCCESSFUL" not in log:
        p.append("no passing test result ('BUILD SUCCESSFUL') pasted in 05-dev-log.md")


def gate6(p: list[str], w: list[str]) -> None:
    rep = need(MISSION / "06-test-report.md", p)
    if rep and not re.search(r"VERDICT:\s*READY\b", rep):
        p.append("test report verdict is not 'VERDICT: READY'")
    for b in parse_bugs(read_text(MISSION / "06-bugs.md")):
        if b["status"] in ("OPEN", "REOPENED"):
            if b["severity"] in ("critical", "high"):
                p.append(f"{b['id']} ({b['severity']}) is still {b['status']}")
            else:
                w.append(f"{b['id']} ({b['severity']}) is still open — Wong will list it as a known issue")
    if "UI tests not run" in rep:
        w.append("UI tests were not run (no device/emulator)")


def gate7(p: list[str], w: list[str]) -> None:
    rep = need(MISSION / "07-build-report.md", p)
    if not rep:
        return
    m = re.search(r"^APK:\s*(\S+\.apk)", rep, re.M)
    if not m:
        p.append("no 'APK: mission/output/<file>.apk' line in 07-build-report.md")
        return
    apk = ROOT / m.group(1)
    if not apk.is_file() or apk.stat().st_size == 0:
        p.append(f"APK file not found or empty: {m.group(1)}")
    if re.search(r"Install:\s*FAIL|Launch:\s*FAIL", rep):
        p.append("APK failed to install or launch — see 07-build-report.md")
    if "Install not verified" in rep:
        w.append("install/launch not verified on a device — test manually before sharing")


def gate8(p: list[str], w: list[str]) -> None:
    for name in ("APK-GUIDE.md", "PROJECT-REPORT.md"):
        text = need(OUTPUT_DIR / name, p)
        if "{{" in text:
            p.append(f"{name} still has unfilled template placeholders ({{{{...}}}})")


GATES = {1: gate1, 2: gate2, 3: gate3, 4: gate4, 5: gate5, 6: gate6, 7: gate7, 8: gate8}


def main() -> int:
    if len(sys.argv) != 2 or not sys.argv[1].isdigit() or int(sys.argv[1]) not in GATES:
        say(__doc__)
        return 2
    n = int(sys.argv[1])
    problems: list[str] = []
    warnings: list[str] = []
    GATES[n](problems, warnings)
    for x in warnings:
        say(f"  warning: {x}")
    if problems:
        say(f"GATE {n}: FAIL")
        for x in problems:
            say(f"  - {x}")
        return 1
    say(f"GATE {n}: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
