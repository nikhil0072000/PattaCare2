# Mission plan — PattaCare

- **App name:** PattaCare
- **Idea (user's words):** FHIR-only hospital remote-care mock app: tenant admin onboards hospital admins; admins add nurses/surgeons/patients and configure pages per role/user; nurses and surgeons see only their patients; main focus is patient device data collection, daily check-in form and medication reminders; data on the phone; auto-tested APK
- **Started:** 2026-11-27T17:50:35+05:30
- **APK type:** debug (change to release only if the user provides a keystore)
- **Version:** versionName 1.0, versionCode 1

## Checklist
- [x] Phase 1 — Requirements (professor-x) → `mission/01-requirements.md`
- [x] Phase 2 — Design (wasp) → `mission/02-design.md`
- [x] Phase 3 — Architecture (doctor-strange) → `mission/03-architecture.md`
- [x] Phase 4 — Setup (shuri) → `mission/04-setup-report.md`
- [ ] Phase 5 — Development (iron-man) → `mission/05-dev-log.md`
- [ ] Phase 6 — Testing (ultron) → `mission/06-test-report.md`
- [ ] Phase 7 — Build (thor) → `mission/07-build-report.md`
- [ ] Phase 8 — Guide and report (wong) → `mission/output/APK-GUIDE.md`

## User answers
- Q1 Patient login: yes, dummy patient login (seeded).
- Q2 Data: stays on the phone (on-device mock FHIR store).
- Q3 Call items OK for mock: password hash in extension, page access as `Basic`, single local FHIR JSON store.
- Q4 Reviews: each role reviews only its own items.
- Q5 App name: PattaCare (`com.pattacare.app`).
- Q6 Fresh project folder `E:\PattaCare` (copied from the Android Work Flow template); `E:\one Ai assist` left untouched.
- Approved source document: `proposals/OneAI-FHIR-Mock-App-Document.md`.

## Decisions and scope changes
- 2026-11-27: User approved mock app document and answers above. Scope = Must F1–F8, Should F9–F13. FHIR-only, offline, simulated devices.
- 2026-11-27 (after Phase 3): Reminders fire only for the patient currently logged in on the phone (other patients' names never shown in notifications).
- 2026-11-27: No encryption at rest — mock app with fake data; passwords still PBKDF2-hashed.
- 2026-11-27: compileSdk 37 (already installed), targetSdk stays 36, minSdk 26. User will install a JDK 17+ (Android Studio's bundled JDK or Temurin) before Phase 4.
- 2026-11-27: JDK installed by user: C:\Program Files\Java\jdk-27.0.1.1 (JAVA_HOME not set system-wide; agents set it per command).
- 2026-11-27 (Phase 4): Compose BOM 2026.09.00 instead of 2026.11.01 (newer BOM needs SDK platform 37.1, not installed). 16 KB alignment of native libs verified by Fury with `zipalign -c -P 16 -v 4` → Verification successful.
