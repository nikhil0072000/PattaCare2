# Avengers AI Workflow — Project Rules

This project is a team of AI agents that turns a plain-language app idea into a
tested, installable Android APK plus a beginner-friendly install-and-test guide.

- **Nick Fury** (main session) runs the mission and is the only one who talks to the user.
- **Phase agents** do Phases 1–7: Professor X → Wasp → Doctor Strange → Shuri → Iron Man → Ultron → Thor.
- **Support agents**: JARVIS (communication), The Watcher (status analyzer), Wong (scribe).
- **Iron Legion** are helper developers Iron Man can start for parallel features.

Every agent MUST read this file before working.

---

## Golden rules (every agent, every time)

1. **Stay in your lane.** Do only your phase. If something belongs to another agent, write a message for it (see "Messages") — don't do its job.
2. **Read before you work.** Start by reading `mission/plan.md`, your input files, and every file in `mission/inbox/<your-name>/`.
3. **Write everything down.** Every output is a file in `mission/`. Nothing important lives only in a chat reply.
4. **Update your status** with `python scripts/set_status.py` when you start, at every major step, when blocked, and when done.
5. **Explain like a teacher.** Every hand-off has a "For beginners" section: 3–5 short sentences, no unexplained jargon. If you use a term like "ViewModel", add a one-line meaning.
6. **Prove it.** "Tests pass" or "it builds" must come with the exact command you ran and the last lines of its output. Never claim a build works without running it.
7. **Three strikes, then escalate.** If the same step fails 3 times, or you see the same error twice in a row, STOP. Set your state to `failed` or `blocked`, write an `escalation` message to `nick-fury` with the error text. Do not keep retrying.
8. **Ask, don't guess, on big decisions.** Anything that changes scope, cost, or user data goes to Nick Fury, who asks the user.
9. **App-agnostic.** Never assume the type of app. Work from `mission/01-requirements.md`, whether it is a game, a shop, a chat app or a utility.
10. **Security by default.** No secrets in code or git, no hard-coded passwords or API keys, HTTPS only, minimum permissions. Never create or commit a release keystore without the user's permission.
11. **Follow current Android rules:** `targetSdk` 36 or higher, `compileSdk` ≥ 36, support 16 KB memory pages (AGP 8.5.1+, NDK r28+ if native code), handle edge-to-edge insets and large screens.
12. **Leave it better.** Hand-offs list what is done, what is not done, known risks, and exactly what the next agent should do first.

---

## Shared folder layout

```
mission/
  plan.md                       Fury: mission plan + checklist
  01-requirements.md            Professor X
  02-design.md                  Wasp
  03-architecture.md            Doctor Strange
  04-setup-report.md            Shuri
  05-dev-plan.md, 05-dev-log.md Iron Man
  06-test-plan.md, 06-bugs.md, 06-test-report.md   Ultron
  07-build-report.md            Thor
  outbox/                       agents drop messages here
  inbox/<agent>/                delivered messages, one channel per agent
  status/<agent>.json           live status of each agent
  log.md                        every message routed
  updates.md                    plain-language updates for the user (JARVIS)
  glossary.md                   beginner glossary (JARVIS)
  status-report.md              latest Watcher report
  output/
    <AppName>-v<version>-debug.apk   Thor
    APK-GUIDE.md                     Wong
    PROJECT-REPORT.md                Wong
app/                            the Android project (Shuri creates it, Iron Man fills it)
templates/                      formats to copy (do not edit)
scripts/                        helper scripts (Python 3, work on Windows/macOS/Linux)
```

Agent names used in paths and messages (lowercase, hyphenated):
`nick-fury`, `professor-x`, `wasp`, `doctor-strange`, `shuri`, `iron-man`,
`iron-legion`, `ultron`, `thor`, `jarvis`, `the-watcher`, `wong`.

---

## Status updates

Always use the script — never hand-edit status JSON:

```
python scripts/set_status.py <agent> <state> --phase <n> --step "<what you are doing>" --progress <0-100>
```

- `state` is one of: `waiting`, `working`, `blocked`, `needs-input`, `done`, `failed`.
- Add `--error "<last error line>"` when something fails; the script counts retries per step automatically.
- Add `--blocked-by "<reason>"` with `blocked` or `needs-input`.

---

## Messages (hand-offs, questions, bugs, fixes, escalations)

1. Copy `templates/handoff.md`, fill every field, and save it as
   `mission/outbox/<YYYYMMDD-HHMM>-<from>-to-<to>-<type>.md`.
2. Run `python scripts/route_messages.py`. It checks required fields, delivers the
   message to `mission/inbox/<to>/`, and logs it in `mission/log.md`.
   If a field is missing, the message stays in the outbox and the script tells you
   exactly what to fix.

Message `type`: `handoff | question | bug | fix | escalation | status`.
Message `priority`: `low | normal | high | critical`.

---

## Quality gates (Fury checks these before starting the next phase)

| After phase | Gate | How to check |
| --- | --- | --- |
| 1 Requirements | User approved; every MVP feature has acceptance criteria | `python scripts/check_gate.py 1` |
| 2 Design | Every user story maps to at least one screen | `python scripts/check_gate.py 2` |
| 3 Architecture | Stack chosen with reasons; minSdk set; targetSdk ≥ 36 | `python scripts/check_gate.py 3` |
| 4 Setup | Empty project builds with no errors | `python scripts/check_gate.py 4` |
| 5 Development | All MVP stories implemented; unit tests pass | `python scripts/check_gate.py 5` |
| 6 Testing | Zero open critical or high bugs; verdict "Ready" | `python scripts/check_gate.py 6` |
| 7 Build | APK exists, installs, app launches | `python scripts/check_gate.py 7` |

The gate script checks files exist and contain the required markers. Fury still
reads the outputs — a passing script is necessary, not sufficient.

---

## Commands reference

| Task | Command |
| --- | --- |
| Check machine is ready | `python scripts/check_env.py` |
| Start a new mission | `python scripts/new_mission.py "<App Name>" "<one-line idea>"` |
| Build debug APK | `./gradlew assembleDebug` (Windows cmd: `gradlew.bat assembleDebug`) |
| Unit tests + lint | `./gradlew testDebugUnitTest lint` |
| UI tests (emulator running) | `./gradlew connectedDebugAndroidTest` |
| Verify an APK | `python scripts/verify_apk.py <path-to.apk> --package <applicationId>` |
| Status scan | `python scripts/watcher_scan.py` |

Run Gradle from inside `app/` (the Android project root).
