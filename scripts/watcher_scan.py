"""The Watcher's scanner: status table, progress, and the six stuck/loop checks.

Usage:
  python scripts/watcher_scan.py [--write] [--stall-minutes 15]

--write also saves the report to mission/status-report.md.
Exit code: 0 = no issues, 1 = warnings only, 2 = at least one critical issue.
"""
from __future__ import annotations

import argparse
import re
import sys

from awf_common import (AGENTS, DISPLAY, MISSION, PHASE_NAMES, PHASES, STATUS_DIR, load_json,
                        now, parse_bugs, parse_iso, read_text, say, write_text)


def norm(err: str) -> str:
    """Normalise an error line so line numbers/times/paths don't hide a repeat."""
    err = re.sub(r"\d+", "#", err.lower())
    return re.sub(r"\s+", " ", err).strip()


def ago(dt) -> str:
    if not dt:
        return "-"
    mins = int((now() - dt).total_seconds() // 60)
    if mins < 1:
        return "just now"
    if mins < 60:
        return f"{mins} min ago"
    return f"{mins // 60} h {mins % 60} min ago"


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--stall-minutes", type=int, default=15)
    a = ap.parse_args()

    if not STATUS_DIR.is_dir():
        say("No mission is running (mission/status/ not found).")
        return 0

    plan = read_text(MISSION / "plan.md")
    m = re.search(r"^# Mission plan — (.+)$", plan, re.M)
    app = m.group(1).strip() if m else "Unnamed app"
    statuses = {ag: load_json(STATUS_DIR / f"{ag}.json", {}) or {} for ag in AGENTS}

    issues: list[tuple[str, str, str, str]] = []  # (level, check, what+evidence, action)

    for ag, s in statuses.items():
        name = DISPLAY[ag]
        state = s.get("state", "waiting")
        last = parse_iso(s.get("lastUpdate"))
        if state == "working" and last and (now() - last).total_seconds() > a.stall_minutes * 60:
            issues.append(("warning", "STALLED", f"{name} is 'working' but last update was {ago(last)} (step: {s.get('step')})",
                           "Fury pings the agent; restart from its last hand-off if no reply."))
        for step, n in (s.get("retries") or {}).items():
            if n >= 3:
                issues.append(("critical", "RETRY-LIMIT", f"{name} retried '{step}' {n} times. Last error: {s.get('lastError')}",
                               "Stop the agent and escalate the error to the user via Fury."))
        errs = s.get("errors") or []
        if len(errs) >= 2 and errs[-1]["step"] == errs[-2]["step"] and norm(errs[-1]["error"]) == norm(errs[-2]["error"]):
            issues.append(("critical", "REPEATING-ERROR", f"{name} hit the same error twice in a row on '{errs[-1]['step']}': {errs[-1]['error']}",
                           "Treat as a loop: send to Doctor Strange for a design-level fix."))
        if state in ("blocked", "needs-input"):
            issues.append(("warning", "BLOCKED", f"{name} is {state}: {s.get('blockedBy') or 'no reason given'}",
                           "Show the user exactly what is needed."))
        if state == "failed":
            issues.append(("critical", "FAILED", f"{name} reported failure: {s.get('lastError')}",
                           "Fury reads the last message and decides: retry once, redesign, or ask the user."))
        if s.get("gateOk") is False:
            issues.append(("warning", "GATE-SKIPPED", f"{name} started before the previous phase's output existed",
                           "Pause and complete the missing gate."))
        if state == "done":
            n = next((k for k, (agent, _) in PHASES.items() if agent == ag), None)
            if n:
                out = MISSION / PHASES[n][1]
                if not out.is_file() or out.stat().st_size == 0:
                    issues.append(("warning", "MISSING-OUTPUT", f"{name} says done but mission/{PHASES[n][1]} is missing or empty",
                                   "Send the agent back to write its output."))

    for b in parse_bugs(read_text(MISSION / "06-bugs.md")):
        if b["reopened"] >= 3:
            issues.append(("critical", "LOOP", f"{b['id']} ({b['severity']}) has been reopened {b['reopened']} times between Iron Man and Ultron",
                           "Fury reviews: simplify the feature, defer it, or ask Doctor Strange to redesign."))

    done = sum(1 for n, (ag, _) in PHASES.items() if statuses[ag].get("state") == "done")
    active = [ag for ag in AGENTS if statuses[ag].get("state") == "working"]
    bugs = parse_bugs(read_text(MISSION / "06-bugs.md"))
    open_bugs = [b for b in bugs if b["status"] in ("OPEN", "REOPENED")]

    lines = [f"MISSION STATUS — {app} — {now().strftime('%d %b %Y, %H:%M')}",
             f"Overall: {done} of 7 phases done ({round(done / 7 * 100)}%)", ""]
    for n, (ag, _) in PHASES.items():
        s = statuses[ag]
        state = (s.get("state") or "waiting").upper()
        detail = s.get("step") or ""
        if s.get("state") == "working":
            detail += f", {s.get('progress', 0)}%"
        lines.append(f"  Phase {n}  {DISPLAY[ag]:<15} {state:<12} {detail}  ({ago(parse_iso(s.get('lastUpdate')))})".rstrip())
    lines.append("")
    for ag in ("iron-legion", "jarvis", "the-watcher", "wong", "nick-fury"):
        s = statuses[ag]
        if s.get("state") and s.get("state") != "waiting":
            lines.append(f"  Support  {DISPLAY[ag]:<15} {s['state'].upper():<12} {s.get('step', '')}")
    lines.append(f"\nBugs: {len(bugs)} logged, {len(open_bugs)} open"
                 + (" (" + ", ".join(f"{b['id']} {b['severity']}" for b in open_bugs[:6]) + ")" if open_bugs else ""))

    crit = sum(1 for i in issues if i[0] == "critical")
    lines.append(f"\nIssues: {len(issues)}" + (f" ({crit} critical)" if crit else ""))
    for level, check, what, action in issues:
        lines.append(f"  - [{level.upper()}] {check}: {what}\n    Recommendation: {action}")

    # Plain-language summary
    if done == 7 and statuses["wong"].get("state") == "done":
        plain = "Everything is finished. Your APK and guide are in mission/output/."
    else:
        now_doing = ", ".join(f"{DISPLAY[x]} ({statuses[x].get('step') or 'working'})" for x in active) or "nobody is working right now"
        next_phase = next((n for n, (ag, _) in PHASES.items() if statuses[ag].get("state") != "done"), None)
        plain = f"{done} of 7 phases are finished. Currently: {now_doing}."
        if next_phase:
            plain += f" Next up: Phase {next_phase} ({PHASE_NAMES[next_phase]})."
    needs_user = [i for i in issues if i[1] == "BLOCKED" and "needs-input" in i[2]] or [i for i in issues if i[0] == "critical"]
    plain += (" Something needs your decision — see the issues above." if needs_user
              else " Nothing needs your input right now.")
    lines.append(f"\nIn plain words: {plain}")

    report = "\n".join(lines)
    say(report)
    if a.write:
        write_text(MISSION / "status-report.md", "# Status report\n\n```\n" + report + "\n```\n")
    return 2 if crit else (1 if issues else 0)


if __name__ == "__main__":
    sys.exit(main())
