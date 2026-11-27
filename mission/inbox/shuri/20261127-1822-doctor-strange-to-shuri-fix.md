---
from: doctor-strange
to: shuri
type: fix
priority: high
phase: 3
refs: [03-architecture.md, plan.md]
---
## Summary
The architecture changed after the user answered three questions. Read these changes before you create the project.

## Done
- SDK levels: compileSdk 37 (`platforms;android-37.0` is already installed), targetSdk 36, minSdk 26. AGP 9.5.x supports API 37. See "## SDK levels" and ADR-10.
- Reminders: only the patient currently logged in gets alarms. Alarms are cancelled on patient logout, and boot or time-change rescheduling only happens when a patient session is active. Notifications never show a patient name. See the reminders section and ADR-4.
- No encryption at rest, which the user accepted for the mock app. Passwords stay PBKDF2-hashed. See Security and ADR-6.

## Not done / risks
- JDK 17+ is not installed on this PC yet. The user is installing it before Phase 4. If `java` or `JAVA_HOME` is still missing, set your status to blocked and escalate to nick-fury. Don't try to install it yourself.
- Doctor Strange hit a usage limit while writing this update. Nick Fury finished it: ran the gate and wrote this message from the saved architecture file.

## Next agent should
1. Run `python scripts/check_env.py`, then create the empty project using compileSdk 37 / targetSdk 36 / minSdk 26, exactly as described in `mission/03-architecture.md`.

## Evidence
`python scripts/check_gate.py 3` → `GATE 3: PASS` (after the update, 2026-11-27 18:22).

## For beginners
The user made three choices, and the plan was updated to match them. The app is now built with the newer Android 17 toolkit, but it still behaves like an Android 16 app. Medicine reminders only go to the patient who is signed in on the phone. Because all the data is pretend, it isn't encrypted on the phone, but passwords are still stored scrambled.
