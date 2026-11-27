# Avengers AI Workflow — Android App Builder

A team of 11 AI agents (plus Iron Legion helpers) that takes your app idea in plain
words and gives you back a tested, installable **APK** and a beginner guide to install
and test it. It runs inside **Claude Code**.

```
YOU ──► NICK FURY (orchestrator)
          │
          ├─ 1 PROFESSOR X   requirements      → mission/01-requirements.md
          ├─ 2 WASP          screen design     → mission/02-design.md
          ├─ 3 DOCTOR STRANGE architecture     → mission/03-architecture.md
          ├─ 4 SHURI         empty project     → app/  (builds cleanly)
          ├─ 5 IRON MAN      features + tests  → app/  (+ Iron Legion helpers)
          ├─ 6 ULTRON        tries to break it ─┐ bugs go back to Iron Man,
          │                                     └ max 3 rounds per bug
          ├─ 7 THOR          builds the APK    → mission/output/<App>-v1.0-debug.apk
          └─ WONG            your guide        → mission/output/APK-GUIDE.md
                                                  mission/output/PROJECT-REPORT.md
   Always running alongside:
     JARVIS       carries messages, writes plain-language updates (mission/updates.md)
     THE WATCHER  status report on request; flags stuck or looping agents
```

---

## 1. One-time setup (Windows)

1. **Install Android Studio** from https://developer.android.com/studio and open it once.
   In *Settings → Languages & Frameworks → Android SDK*:
   - *SDK Platforms*: tick **Android 16 (API 36)**.
   - *SDK Tools*: tick **Build-Tools**, **Platform-Tools**, **Emulator**, **Command-line Tools**.
2. **Set environment variables** (Start → "Edit the system environment variables" → Environment Variables):
   - `ANDROID_HOME` = `C:\Users\<you>\AppData\Local\Android\Sdk`
   - `JAVA_HOME` = `C:\Program Files\Android\Android Studio\jbr`
   - Add to `Path`: `%ANDROID_HOME%\platform-tools` and `%JAVA_HOME%\bin`
3. **Install Git** from https://git-scm.com (Claude Code on Windows uses Git Bash).
4. **Install Python 3** from https://www.python.org (tick "Add python.exe to PATH").
5. **Install Claude Code** — see https://code.claude.com/docs.
6. **Create an emulator** (recommended): Android Studio → Device Manager → Create device → Pixel → Android 16 image. Start it before a mission so Thor and Ultron can install and test the APK.
7. Open a terminal in this folder, install the agents, and check everything:
   ```
   python scripts\install_agents.py
   python scripts\check_env.py
   ```
   `install_agents.py` copies the team from `claude-config\` into `.claude\` (where Claude Code looks for agents).
   Fix any `[MISS]` lines from `check_env.py` until it says **READY**.

## 2. Build an app

```
cd "E:\Android Work Flow"
claude --agent nick-fury
```

Then just describe your app, for example:

> Build me an expense tracker. I add what I spent, see a monthly chart, and get a reminder at 9 pm.

Nick Fury will:
1. Ask you a few one-line questions (with suggested defaults).
2. Show you the feature list and ask you to approve it — **the only time the team must wait for you**.
3. Run all 7 phases, telling you in plain words what each agent finished.
4. Hand you the APK and the guide.

**Anytime, ask:** *"What's the status?"* or *"Is anyone stuck?"* — The Watcher answers.

> Tip: start with a tiny app (a to-do list) the first time, so you can see how the team works.

## 3. Where your results are

| File | What it is |
| --- | --- |
| `mission/output/<App>-v1.0-debug.apk` | The app — install it on a phone |
| `mission/output/APK-GUIDE.md` | How to install, what's in it, checklist to test each feature |
| `mission/output/PROJECT-REPORT.md` | Full record: decisions, bugs found and fixed, timeline |
| `mission/updates.md` | Plain-language progress notes |
| `mission/status-report.md` | Latest Watcher report |
| `app/` | The Android source code (open it in Android Studio if you like) |

To build a second app: `python scripts\new_mission.py "New App" "idea" --archive` moves the old mission and code into `missions-archive\`.

## 4. What's in this folder

```
CLAUDE.md                 rules every agent follows (golden rules, folder layout, gates)
claude-config/agents/     the 12 agent definitions (master copy — edit these)
claude-config/settings.json  safe default permissions (no git push, keystores unreadable)
.claude/                  created by install_agents.py — what Claude Code actually reads
templates/                hand-off, bug, APK guide and project report formats
scripts/
  install_agents.py       copy claude-config/ into .claude/
  check_env.py            is this PC ready?
  new_mission.py          create a fresh mission/ folder
  set_status.py           agents update their live status
  route_messages.py       JARVIS's message router (validates + delivers + logs)
  check_gate.py           Fury's quality gate per phase
  watcher_scan.py         The Watcher's status + stuck/loop checks
  verify_apk.py           Thor's APK check (checksum, signature, install, launch)
mission/                  created per app: plans, hand-offs, status, outputs
app/                      created per app: the Android project
```

## 5. Safety rules built in

- **Three strikes:** if a step fails 3 times or the same error appears twice in a row, the agent stops and reports instead of looping. The Watcher also flags a bug that bounces between Iron Man and Ultron 3 times. Each agent has a `maxTurns` limit as a final safety net.
- **No secrets:** keystores and `.env` files are unreadable to agents; `git push` is blocked; release signing only uses a keystore *you* provide through environment variables.
- **Proof, not promises:** every "it builds" or "tests pass" comes with the real command output, and the gate scripts check it.
- **Debug APK by default:** installable right away for testing. Publishing on Google Play needs an AAB and the Play Console steps — outside this workflow.

## 6. Cost and models

Fury, Doctor Strange and Iron Man use `opus` (hardest thinking); Professor X, Wasp, Shuri, Ultron, Thor, Wong and Iron Legion use `sonnet`; JARVIS and The Watcher use `haiku`. Change the `model:` line in any `claude-config/agents/*.md` file, then re-run `python scripts\install_agents.py`. Every agent run counts toward your Claude usage.

## 7. Customising

- Edit an agent: open its file in `claude-config/agents/` (the text under the `---` header is its instructions), then re-run `python scripts\install_agents.py`.
- Want one messenger per agent instead of a single JARVIS? Copy `claude-config/agents/jarvis.md` to `jarvis-<agent>.md`, change `name:`, and have it only handle that agent's inbox. (More runs, more cost.)
- Want Expo / React Native instead of Kotlin? Tell Fury at the start; Doctor Strange will choose the Expo path and Thor builds with `eas build -p android --profile preview`.
