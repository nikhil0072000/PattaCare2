"""Shared helpers for the Avengers AI Workflow scripts (standard library only)."""
from __future__ import annotations

import json
import os
import platform
import re
import shutil
import sys
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MISSION = ROOT / "mission"
TEMPLATES = ROOT / "templates"
STATUS_DIR = MISSION / "status"
INBOX_DIR = MISSION / "inbox"
OUTBOX_DIR = MISSION / "outbox"
OUTPUT_DIR = MISSION / "output"
APP_DIR = ROOT / "app"

AGENTS = [
    "nick-fury", "professor-x", "wasp", "doctor-strange", "shuri", "iron-man",
    "iron-legion", "ultron", "thor", "jarvis", "the-watcher", "wong",
]

DISPLAY = {
    "nick-fury": "Nick Fury", "professor-x": "Professor X", "wasp": "Wasp",
    "doctor-strange": "Doctor Strange", "shuri": "Shuri", "iron-man": "Iron Man",
    "iron-legion": "Iron Legion", "ultron": "Ultron", "thor": "Thor",
    "jarvis": "JARVIS", "the-watcher": "The Watcher", "wong": "Wong",
}

# phase number -> (agent, main output file relative to mission/)
PHASES = {
    1: ("professor-x", "01-requirements.md"),
    2: ("wasp", "02-design.md"),
    3: ("doctor-strange", "03-architecture.md"),
    4: ("shuri", "04-setup-report.md"),
    5: ("iron-man", "05-dev-log.md"),
    6: ("ultron", "06-test-report.md"),
    7: ("thor", "07-build-report.md"),
}
PHASE_NAMES = {
    1: "Requirements", 2: "Design", 3: "Architecture", 4: "Setup",
    5: "Development", 6: "Testing", 7: "Build",
}
AGENT_PHASE = {agent: n for n, (agent, _) in PHASES.items()}

STATES = ["waiting", "working", "blocked", "needs-input", "done", "failed"]
MSG_TYPES = ["handoff", "question", "bug", "fix", "escalation", "status"]
PRIORITIES = ["low", "normal", "high", "critical"]


def now() -> datetime:
    return datetime.now().astimezone()


def iso(dt: datetime | None = None) -> str:
    return (dt or now()).isoformat(timespec="seconds")


def parse_iso(value: str | None) -> datetime | None:
    if not value:
        return None
    try:
        dt = datetime.fromisoformat(value)
    except ValueError:
        return None
    if dt.tzinfo is None:
        dt = dt.replace(tzinfo=timezone.utc)
    return dt


def read_text(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8")
    except FileNotFoundError:
        return ""


def write_text(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def load_json(path: Path, default=None):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (FileNotFoundError, json.JSONDecodeError):
        return default


def save_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    os.replace(tmp, path)


FRONTMATTER = re.compile(r"\A---\s*\n(.*?)\n---\s*\n?(.*)\Z", re.S)


def parse_frontmatter(text: str) -> tuple[dict, str]:
    """Very small YAML-subset parser: `key: value` lines, `[a, b]` lists, # comments."""
    m = FRONTMATTER.match(text.lstrip("﻿"))
    if not m:
        return {}, text
    meta: dict = {}
    for line in m.group(1).splitlines():
        line = re.sub(r"\s+#.*$", "", line).strip()
        if not line or line.startswith("#") or ":" not in line:
            continue
        key, value = line.split(":", 1)
        value = value.strip()
        if value.startswith("[") and value.endswith("]"):
            meta[key.strip()] = [v.strip().strip("'\"") for v in value[1:-1].split(",") if v.strip()]
        else:
            meta[key.strip()] = value.strip("'\"")
    return meta, m.group(2)


def sdk_dir() -> Path | None:
    for var in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        v = os.environ.get(var)
        if v and Path(v).is_dir():
            return Path(v)
    home = Path.home()
    candidates = []
    system = platform.system()
    if system == "Windows":
        local = os.environ.get("LOCALAPPDATA")
        if local:
            candidates.append(Path(local) / "Android" / "Sdk")
    elif system == "Darwin":
        candidates.append(home / "Library" / "Android" / "sdk")
    candidates.append(home / "Android" / "Sdk")
    for c in candidates:
        if c.is_dir():
            return c
    return None


def find_tool(name: str) -> str | None:
    """Find a tool on PATH, or inside the Android SDK for adb/emulator/apksigner/aapt."""
    found = shutil.which(name)
    if found:
        return found
    sdk = sdk_dir()
    if not sdk:
        return None
    exe = [name + ".exe", name + ".bat", name] if platform.system() == "Windows" else [name]
    dirs = [sdk / "platform-tools", sdk / "emulator", sdk / "cmdline-tools" / "latest" / "bin"]
    bt = sdk / "build-tools"
    if bt.is_dir():
        dirs += sorted((p for p in bt.iterdir() if p.is_dir()), reverse=True)
    for d in dirs:
        for e in exe:
            if (d / e).is_file():
                return str(d / e)
    return None


BUG_HEAD = re.compile(r"^###\s+(BUG-\d+)\b[:\s-]*(.*)$", re.M)


def parse_bugs(text: str) -> list[dict]:
    """Parse ### BUG-<n> blocks from 06-bugs.md into dicts with id, title, severity, status, reopened."""
    bugs = []
    heads = list(BUG_HEAD.finditer(text))
    for i, h in enumerate(heads):
        block = text[h.end(): heads[i + 1].start() if i + 1 < len(heads) else len(text)]
        sev = re.search(r"Severity:\**\s*(\w+)", block, re.I)
        st = re.search(r"Status:\**\s*([A-Za-z]+)(?:\s*\((\d+)\))?", block, re.I)
        bugs.append({
            "id": h.group(1),
            "title": h.group(2).strip(),
            "severity": sev.group(1).lower() if sev else "unknown",
            "status": st.group(1).upper() if st else "OPEN",
            "reopened": int(st.group(2)) if st and st.group(2) else 0,
        })
    return bugs


def say(msg: str = "") -> None:
    """Print safely on Windows consoles that are not UTF-8."""
    try:
        print(msg)
    except UnicodeEncodeError:
        enc = sys.stdout.encoding or "ascii"
        print(msg.encode(enc, "replace").decode(enc))
