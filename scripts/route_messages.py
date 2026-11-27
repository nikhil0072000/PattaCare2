"""JARVIS's router: validate messages in mission/outbox/ and deliver them to mission/inbox/<to>/.

Usage:
  python scripts/route_messages.py

Each message is a .md file with frontmatter (from, to, type, priority, phase) and the
sections "## Summary" and "## For beginners". Valid messages are moved to the receiver's
inbox and logged in mission/log.md. Invalid ones stay in the outbox with the reasons printed.
Exit code 1 if any message was rejected.
"""
from __future__ import annotations

import shutil
import sys

from awf_common import (AGENTS, INBOX_DIR, MISSION, MSG_TYPES, OUTBOX_DIR, PRIORITIES, iso,
                        parse_frontmatter, read_text, say)

REQUIRED_FIELDS = ["from", "to", "type", "priority", "phase"]
REQUIRED_SECTIONS = ["## Summary", "## For beginners"]


def validate(meta: dict, body: str) -> list[str]:
    problems = [f"missing field '{f}'" for f in REQUIRED_FIELDS if not meta.get(f)]
    if meta.get("from") and meta["from"] not in AGENTS:
        problems.append(f"unknown sender '{meta['from']}'")
    if meta.get("to") and meta["to"] not in AGENTS:
        problems.append(f"unknown receiver '{meta['to']}' (use one of: {', '.join(AGENTS)})")
    if meta.get("type") and meta["type"] not in MSG_TYPES:
        problems.append(f"type must be one of {MSG_TYPES}")
    if meta.get("priority") and meta["priority"] not in PRIORITIES:
        problems.append(f"priority must be one of {PRIORITIES}")
    for sec in REQUIRED_SECTIONS:
        if sec.lower() not in body.lower():
            problems.append(f"missing section '{sec}'")
    summary = section(body, "## Summary")
    if "## Summary".lower() in body.lower() and not summary:
        problems.append("'## Summary' is empty")
    return problems


def section(body: str, heading: str) -> str:
    lines, grab, out = body.splitlines(), False, []
    for line in lines:
        if line.strip().lower() == heading.lower():
            grab = True
            continue
        if grab and line.startswith("## "):
            break
        if grab and line.strip():
            out.append(line.strip())
    return " ".join(out)


def main() -> int:
    if not OUTBOX_DIR.is_dir():
        say("No mission/outbox/ — start a mission first.")
        return 1
    files = sorted(p for p in OUTBOX_DIR.iterdir() if p.is_file() and p.suffix == ".md")
    if not files:
        say("Outbox empty — nothing to route.")
        return 0
    log = MISSION / "log.md"
    delivered = rejected = 0
    for f in files:
        meta, body = parse_frontmatter(read_text(f))
        problems = validate(meta, body)
        if problems:
            rejected += 1
            say(f"REJECTED {f.name}: " + "; ".join(problems))
            continue
        dest_dir = INBOX_DIR / meta["to"]
        dest_dir.mkdir(parents=True, exist_ok=True)
        dest = dest_dir / f.name
        n = 1
        while dest.exists():
            dest = dest_dir / f"{f.stem}-{n}{f.suffix}"
            n += 1
        shutil.move(str(f), str(dest))
        summary = section(body, "## Summary").replace("|", "/")[:120]
        with log.open("a", encoding="utf-8") as fh:
            fh.write(f"| {iso()} | {meta['from']} | {meta['to']} | {meta['type']} | {meta['priority']} | "
                     f"inbox/{meta['to']}/{dest.name} | {summary} |\n")
        delivered += 1
        say(f"DELIVERED {f.name} -> inbox/{meta['to']}/ ({meta['type']}, {meta['priority']})")
    say(f"Done: {delivered} delivered, {rejected} rejected.")
    return 1 if rejected else 0


if __name__ == "__main__":
    sys.exit(main())
