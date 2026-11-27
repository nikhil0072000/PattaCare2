---
from: wasp
to: doctor-strange
type: handoff
priority: normal
phase: 2
refs: [02-design.md, 01-requirements.md]
---
## Summary
PattaCare design is complete: 29 screens (S1-S29) covering US-1 to US-16, with navigation per role, states, theme, adaptive layouts and accessibility. Iron Man will use this design too.

## Done
- `mission/02-design.md` with all required sections and every story mapped.
- Navigation: bottom bar for Tenant Admin (2), Nurse/Surgeon (5), Patient (5); navigation drawer for Hospital Admin (rail on medium, permanent drawer on expanded).
- Theme seed #0F766E, light + dark roles, shapes, type scale. List-detail layouts at 600 dp and up.

## Not done / risks
- Screen count is large for a mock; S10, S21, S22, S28, S29 are small (sheet / dialog / notification) and cheap to build.
- Menu must be built from the `Basic` page-access config; Settings and Hospital Admin's Page Access are locked on to avoid lock-out (design decision, please keep in architecture).
- Charts (S18) need a chart approach chosen by you (library or custom drawing); not decided here.
- No sign-up screen anywhere (as required).

## Next agent should
1. Read `mission/02-design.md` (Screens, Navigation map, Screen specs) and choose stack, state/navigation structure and the FHIR store layer, then write `mission/03-architecture.md` (minSdk 26, targetSdk 36, compileSdk 36).

## Evidence
Command: `python scripts/check_gate.py 2`
Output: `GATE 2: PASS`

## For beginners
The design describes every page of the app and how each type of user moves between them. Each page also plans what to show while loading, when empty, on error and on success. The colours, text sizes and tablet layouts are chosen so the app is calm, readable and works on phones and tablets. Next, Doctor Strange decides how to build it technically.
