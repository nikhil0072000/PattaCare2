"""Update an agent's live status file: mission/status/<agent>.json.

Usage:
  python scripts/set_status.py <agent> <state> [--phase N] [--step TEXT] [--progress 0-100]
                               [--error TEXT] [--blocked-by TEXT]

States: waiting, working, blocked, needs-input, done, failed
Retries are counted automatically: each --error (or state `failed`) on the same step adds one.
"""
from __future__ import annotations

import argparse
import sys

from awf_common import (AGENT_PHASE, AGENTS, MISSION, PHASES, STATES, STATUS_DIR, iso,
                        load_json, save_json, say)


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("agent", choices=AGENTS)
    p.add_argument("state", choices=STATES)
    p.add_argument("--phase", type=int)
    p.add_argument("--step")
    p.add_argument("--progress", type=int)
    p.add_argument("--error")
    p.add_argument("--blocked-by")
    a = p.parse_args()

    if not MISSION.is_dir():
        say("No mission folder yet. Run: python scripts/new_mission.py \"<App Name>\" \"<idea>\"")
        return 1

    path = STATUS_DIR / f"{a.agent}.json"
    s = load_json(path, {}) or {}
    stamp = iso()

    s["agent"] = a.agent
    s["phase"] = a.phase if a.phase is not None else s.get("phase", AGENT_PHASE.get(a.agent, 0))
    s["state"] = a.state
    if a.step:
        s["step"] = a.step
    s.setdefault("step", "")
    if a.progress is not None:
        s["progress"] = max(0, min(100, a.progress))
    if a.state == "done":
        s["progress"] = 100
    s.setdefault("progress", 0)
    s.setdefault("retries", {})
    s.setdefault("errors", [])

    # First time this agent starts work: record start time and whether the previous gate's file existed.
    if a.state == "working" and not s.get("started"):
        s["started"] = stamp
        n = AGENT_PHASE.get(a.agent)
        if n and n > 1:
            prev_file = MISSION / PHASES[n - 1][1]
            s["gateOk"] = prev_file.is_file() and prev_file.stat().st_size > 0
            if not s["gateOk"]:
                say(f"WARNING: {PHASES[n - 1][1]} is missing — the previous phase gate has not passed.")

    if a.error or a.state == "failed":
        step = s.get("step") or "unknown"
        s["retries"][step] = s["retries"].get(step, 0) + 1
        err = (a.error or "failed").strip()
        s["lastError"] = err
        s["errors"] = (s["errors"] + [{"time": stamp, "step": step, "error": err}])[-10:]
        if s["retries"][step] >= 3:
            say(f"RETRY LIMIT: '{step}' has failed {s['retries'][step]} times. Stop and escalate to nick-fury (golden rule 7).")
    elif a.state in ("working", "done"):
        s["lastError"] = s.get("lastError") if a.state == "working" else None

    s["blockedBy"] = a.blocked_by if a.state in ("blocked", "needs-input") else None
    s["lastUpdate"] = stamp
    save_json(path, s)
    say(f"{a.agent}: {a.state} | phase {s['phase']} | {s['step']} | {s['progress']}%")
    return 0


if __name__ == "__main__":
    sys.exit(main())
