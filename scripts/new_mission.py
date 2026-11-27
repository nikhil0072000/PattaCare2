"""Create a fresh mission/ folder for a new app.

Usage:
  python scripts/new_mission.py "<App Name>" "<one-line idea>" [--archive]

If a mission already exists, use --archive to move it to missions-archive/<timestamp>/ first.
"""
from __future__ import annotations

import argparse
import shutil
import sys

from awf_common import (AGENTS, INBOX_DIR, MISSION, OUTBOX_DIR, OUTPUT_DIR, PHASE_NAMES, PHASES,
                        ROOT, STATUS_DIR, AGENT_PHASE, iso, now, save_json, say, write_text)

GLOSSARY_SEED = """# Glossary (plain-language meanings)

**APK** — the single file you install to put an Android app on a phone.
**Emulator** — a pretend Android phone that runs on your computer.
**Gradle** — the tool that turns source code into an APK.
**SDK** — the toolkit Google provides for building Android apps.
**minSdk** — the oldest Android version the app supports.
**targetSdk** — the Android version the app is designed and tested for.
**adb** — a command-line tool to talk to a phone from your computer (install apps, read logs).
"""


def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("name")
    p.add_argument("idea")
    p.add_argument("--archive", action="store_true")
    a = p.parse_args()

    if (MISSION / "plan.md").exists():
        if not a.archive:
            say("A mission already exists (mission/plan.md). Re-run with --archive to move it aside first.")
            return 1
        dest = ROOT / "missions-archive" / now().strftime("%Y%m%d-%H%M%S")
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.move(str(MISSION), str(dest))
        if (ROOT / "app").exists():
            shutil.move(str(ROOT / "app"), str(dest / "app"))
        say(f"Archived previous mission to {dest.relative_to(ROOT)}")

    for d in (MISSION, STATUS_DIR, OUTBOX_DIR, OUTPUT_DIR):
        d.mkdir(parents=True, exist_ok=True)
    for agent in AGENTS:
        (INBOX_DIR / agent).mkdir(parents=True, exist_ok=True)
        save_json(STATUS_DIR / f"{agent}.json", {
            "agent": agent, "phase": AGENT_PHASE.get(agent, 0), "state": "waiting",
            "step": "", "progress": 0, "started": None, "lastUpdate": iso(),
            "retries": {}, "errors": [], "blockedBy": None, "lastError": None,
        })

    checklist = "\n".join(
        f"- [ ] Phase {n} — {PHASE_NAMES[n]} ({agent}) → `mission/{f}`" for n, (agent, f) in PHASES.items()
    )
    write_text(MISSION / "plan.md", f"""# Mission plan — {a.name}

- **App name:** {a.name}
- **Idea (user's words):** {a.idea}
- **Started:** {iso()}
- **APK type:** debug (change to release only if the user provides a keystore)
- **Version:** versionName 1.0, versionCode 1

## Checklist
{checklist}
- [ ] Phase 8 — Guide and report (wong) → `mission/output/APK-GUIDE.md`

## User answers
<!-- Fury writes the user's answers to Professor X's questions here -->

## Decisions and scope changes
<!-- Fury logs every user decision here with the date -->
""")
    write_text(MISSION / "log.md", "# Message log\n\n| Time | From | To | Type | Priority | File | Summary |\n| --- | --- | --- | --- | --- | --- | --- |\n")
    write_text(MISSION / "updates.md", f"# Updates for you — {a.name}\n\nPlain-language progress notes written by JARVIS.\n")
    write_text(MISSION / "glossary.md", GLOSSARY_SEED)
    write_text(MISSION / "06-bugs.md", "# Bug list\n\n<!-- Ultron adds one ### BUG-<n> block per bug, using templates/bug.md -->\n")

    say(f"Mission '{a.name}' created in mission/. Next: start professor-x.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
