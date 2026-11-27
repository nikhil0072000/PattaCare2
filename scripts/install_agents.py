"""Copy the team's Claude Code files from claude-config/ into .claude/.

Usage:
  python scripts/install_agents.py

Run this once after downloading the project, and again whenever you edit the files in
claude-config/. Existing files in .claude/ with the same name are overwritten; anything
else in .claude/ (for example settings.local.json) is left alone.
"""
from __future__ import annotations

import shutil
import sys

from awf_common import ROOT, say

SRC = ROOT / "claude-config"
DEST = ROOT / ".claude"


def main() -> int:
    if not SRC.is_dir():
        say("claude-config/ folder not found — nothing to install.")
        return 1
    count = 0
    for f in sorted(SRC.rglob("*")):
        if f.is_file():
            target = DEST / f.relative_to(SRC)
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(f, target)
            say(f"installed .claude/{target.relative_to(DEST).as_posix()}")
            count += 1
    agents = len(list((DEST / "agents").glob("*.md")))
    say(f"\nDone: {count} files copied. {agents} agents ready in .claude/agents/.")
    say('Start a mission with:  claude --agent nick-fury')
    return 0


if __name__ == "__main__":
    sys.exit(main())
