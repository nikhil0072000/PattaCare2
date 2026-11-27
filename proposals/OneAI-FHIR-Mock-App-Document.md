STATUS: APPROVED by user on 2026-11-27 (answers in section 10). App name: **PattaCare**.
Final feature numbering and user stories live in `mission/01-requirements.md`.

# PattaCare (One AI) — Mock Application Document (v1.0)

*Prepared by Nick Fury / Professor X · Phase 1 (requirements) · 2026-11-27*
*Source: meeting notes from Saro ("One AI" — deployment + agent requirement preparation)*

---

## 1. What I understood (in one paragraph)

Build a **simple Android mock app** for a hospital remote-care service. A **Tenant Admin** sets up hospitals and their **Hospital Admins**. Hospital Admins add **Nurses** and **Surgeons** and decide which pages each role (or person) can see. Nurses and Surgeons only see **their own patients**. The main job of the app is: **(1) collect device readings from patients (heart rate, SpO₂, BP, etc.), (2) let patients fill a check-in form, and (3) remind patients to take medicines.** All data is stored as **FHIR R4 resources only** — no custom tables. If something truly cannot fit in FHIR, we stop and confirm on a call. There is **no sign-up screen**. The goal is to **submit a working, auto-tested APK** quickly, not to copy every feature of the reference site.

### For beginners
- **FHIR** is a worldwide standard for health data. Instead of inventing our own tables, every record is a standard "resource" such as `Patient`, `Observation` (a reading) or `MedicationRequest` (a prescription).
- **Mock app** means it works end-to-end with demo data on the phone, but is not connected to a real hospital system yet.
- **APK** is the single file you install to put the app on an Android phone.
- **Auto testing** means the computer runs scripted checks on the app every build, so we can prove it works.

---

## 2. About the references

| Reference | What I found | What we take from it |
| --- | --- | --- |
| didgtalmarket.vercel.app | It is "WorkPilot / Marketing Hub", a **digital-marketing** dashboard (posts, Meta ads, leads CRM, approvals, team & access, audit log). It has **no healthcare or FHIR features**. | Only the **layout ideas**: side menu with modules, "Team & Access Control" (→ our page-permission screen), "Approvals" (→ our **Reviews**), "Activity log" (→ FHIR `AuditEvent`), clean dashboard cards. |
| github.com/Saythu000/didgtal_market | **404 – not reachable** (private, renamed, or typo). | Nothing. Please share access or the correct link if it matters. |
| ChatGPT share link | Page loads but the conversation text is not readable without a browser login. | Nothing. Please paste the key points if they add requirements. |

**Not taken from reference:** social publishing, ad manager, Meta CAPI, content studio, community inbox, connected channels — none of these relate to the One AI hospital scope.

---

## 3. Roles and what each one can do

| Role | How they get an account | Can do | Pages |
| --- | --- | --- | --- |
| **Tenant Admin** | Pre-created demo account (seed file). **No sign-up.** | Onboard a hospital + its Hospital Admin (email + password); deactivate a hospital admin | Hospitals, Hospital Admins, Settings |
| **Hospital Admin** | Created by Tenant Admin | Add / deactivate Nurses and Surgeons; add patients and assign them to a care team; **configure pages per role and per user**; manage rules; review | **All Resources**, **Analytics**, **Settings**, **Rule Engine**, **Reports**, **Reviews**, Staff, Page Access |
| **Nurse** | Created by Hospital Admin | Sees only patients where she/he is on the care team; records readings, fills check-in on behalf of patient, messages | **Patients**, **Dashboard**, **Messages** (filtered to "my patients") |
| **Surgeon** | Created by Hospital Admin | Sees only patients he/she is serving; views readings, check-ins, meds; messages; marks reviews done | **Patients**, **Dashboard**, **Messages** (filtered to "my patients") |
| **Patient** *(proposed — see Q1)* | Created by Hospital Admin | Connect device / enter readings, daily check-in form, medication reminders ("Taken / Skip") | My Readings, Check-in, My Medicines |

"**Reviews — check role**" is understood as: the Reviews page only shows and lets you act on items your role is allowed to review (e.g. Surgeon reviews abnormal readings of own patients; Hospital Admin sees all). Every page checks the logged-in role before opening.

---

## 4. Main focus features (MVP)

| ID | Feature | Priority |
| --- | --- | --- |
| F1 | Login (email + password), role-based menu, no sign-up, logout | Must |
| F2 | Tenant Admin: onboard hospital + Hospital Admin | Must |
| F3 | Hospital Admin: add Nurse / Surgeon / Patient, assign care team | Must |
| F4 | Page access configuration per role and per user | Must |
| F5 | **Device data collection** (readings → FHIR `Observation`) | Must |
| F6 | **Check-in form** (FHIR `Questionnaire` → `QuestionnaireResponse`) | Must |
| F7 | **Medication reminders** (FHIR `MedicationRequest` → phone notification → `MedicationAdministration`) | Must |
| F8 | Patients list + patient detail, filtered for Nurse / Surgeon | Must |
| F9 | Dashboard (my patients, latest vitals, missed doses, alerts) | Must |
| F10 | Messages between staff about a patient (FHIR `Communication`) | Must |
| F11 | Rule Engine — simple threshold rules (e.g. SpO₂ < 92 → alert) | Should |
| F12 | Reviews — alerts and check-ins waiting for review (FHIR `Task`) | Should |
| F13 | Analytics (counts + simple charts) and Reports (summary, share as CSV) | Should |
| F14 | All Resources — read-only FHIR browser (list by type, view JSON) | Should |
| F15 | Settings (hospital profile, theme, logout) | Should |

### Acceptance criteria (how we know each feature is done)

- **F1** Given a valid seeded user, when they log in, then they see only the pages their role/user is allowed. Wrong password shows an error. No "Sign up" link exists anywhere.
- **F2** Tenant Admin enters hospital name, admin name, email, password → a new `Organization`, `Practitioner` and `PractitionerRole(hospital-admin)` exist, and that admin can log in.
- **F3** Hospital Admin adds a Nurse/Surgeon → they can log in. Adding a patient with a care team creates `Patient` + `CareTeam`.
- **F4** Hospital Admin turns a page off for "Nurse" → every nurse no longer sees it in the menu and cannot open it. A per-user override beats the role setting.
- **F5** Patient (or nurse) taps "Connect device" (simulated) or enters values manually → readings for heart rate, SpO₂, blood pressure, temperature, glucose, weight are saved as `Observation` with LOINC codes and a `Device` reference, and appear in the patient's chart within 1 second.
- **F6** Patient opens today's check-in (pain 0–10, mood, sleep, wound OK?, fever?, notes) → required questions enforced → `QuestionnaireResponse` saved; one check-in per day shown as "Done".
- **F7** A medicine scheduled at 09:00 shows a notification at ~09:00 (even if app closed); "Taken" saves `MedicationAdministration(status=completed)`, "Skip" saves `not-done`; missed doses show on dashboards.
- **F8** A nurse sees only patients whose `CareTeam` includes her; a surgeon only his serving patients; admin sees all of the hospital.
- **F9** Dashboard cards show: number of my patients, latest abnormal readings, today's check-ins done/pending, missed doses.
- **F10** Staff can send and read messages on a patient thread; only care-team members see it.
- **F11** Admin creates rule "Metric, operator, value" → a new reading that breaks it creates an alert (`Flag`) + a review `Task`.
- **F12** Surgeon/admin marks a review "Done" → `Task.status=completed` with who/when; nurse cannot complete surgeon-only reviews.
- **F13** Analytics shows patients, readings per day, check-in rate, adherence %. Report can be shared as a CSV file.
- **F14** All Resources lists every FHIR type and count; tap → list → tap → JSON view (read-only).
- **F15** Settings shows hospital name, version, logout.

---

## 5. FHIR resource mapping (no custom tables)

| App concept | FHIR R4 resource |
| --- | --- |
| Tenant / Hospital | `Organization` (tenant = parent org, hospital = `partOf` tenant) |
| Staff user (admin, nurse, surgeon) | `Practitioner` + `PractitionerRole.code` = tenant-admin / hospital-admin / nurse / surgeon |
| Patient | `Patient` (`managingOrganization` = hospital) |
| Nurse/Surgeon "my patients" | `CareTeam` (subject = patient, participants = nurse, surgeon) |
| Device | `Device` (type: pulse oximeter, BP cuff, thermometer, glucometer, scale) |
| Device reading | `Observation` (vital-signs category, LOINC code, `device` reference) |
| Check-in form | `Questionnaire` (template) + `QuestionnaireResponse` (answers) |
| Medicine schedule | `Medication` + `MedicationRequest` (`dosageInstruction.timing`) |
| Dose taken / skipped | `MedicationAdministration` |
| Messages | `Communication` (about = patient) |
| Rule | `PlanDefinition` (simple: metric, operator, threshold) |
| Alert | `Flag` |
| Review item | `Task` (focus = Observation / QuestionnaireResponse) |
| Activity log | `AuditEvent` |
| Page access per role / user | `Basic` resource (code = `page-access`) — FHIR's official "catch-all" resource |

### ⚠ Items to confirm on the call (FHIR has no perfect fit)

1. **Passwords.** FHIR has no resource for login passwords. Proposal for the mock: store only a **salted hash** in an extension on `Practitioner` / `Patient`. In a real deployment, login should move to a proper identity server (e.g. Keycloak / SMART on FHIR). *This may count as "another table" — please confirm.*
2. **Page access.** Proposed as `Basic` resource. Alternative: extension on `PractitionerRole`. Please confirm.
3. **Storage on the phone.** FHIR resources will be saved as standard FHIR JSON inside one local store (a single "resource" store keyed by type + id — not a new data model). Please confirm this is acceptable.

---

## 6. Screens (mock wireframes)

```
┌───────────────────────┐   ┌───────────────────────┐   ┌───────────────────────┐
│   PattaCare           │   │ ☰ Dashboard   (Nurse) │   │ ← Ravi K. · 64 · M    │
│                       │   │ My patients      12   │   │ Readings | Check-in | │
│ Email [            ]  │   │ Abnormal today    3 ⚠ │   │ Meds | Messages       │
│ Password [         ]  │   │ Check-ins  8/12 done  │   │ SpO₂  91%  ⚠ 10:02    │
│ [      Log in      ]  │   │ Missed doses      2   │   │ HR    88   10:02      │
│                       │   │ ── Latest alerts ──   │   │ BP 132/85  09:40      │
│ (no sign-up)          │   │ Ravi K. SpO₂ 91%      │   │ [+ Add reading]       │
└───────────────────────┘   └───────────────────────┘   └───────────────────────┘
┌───────────────────────┐   ┌───────────────────────┐   ┌───────────────────────┐
│ Daily check-in        │   │ 💊 Time for medicine  │   │ Page access           │
│ Pain (0-10) ●───── 3  │   │ Metformin 500 mg      │   │ Role: [Nurse ▾]       │
│ Fever?  ( ) Yes (•) No│   │ 09:00                 │   │ Patients     [on ]    │
│ Wound OK? (•)Yes ( )No│   │ [ Taken ]  [ Skip ]   │   │ Dashboard    [on ]    │
│ Slept well? ...       │   │                       │   │ Messages     [on ]    │
│ [ Submit ]            │   │                       │   │ Analytics    [off]    │
└───────────────────────┘   └───────────────────────┘   └───────────────────────┘
```

**Screen list (≈ 18):** Login · Tenant: Hospitals, Onboard Hospital Admin · Admin: Staff, Add Staff, Patients (all), Add Patient/Care team, Page Access, All Resources, Resource JSON, Analytics, Rule Engine, Reports, Reviews, Settings · Nurse/Surgeon: Dashboard, Patients, Patient detail (tabs: Readings, Check-in, Meds, Messages), Messages · Patient: My Readings / Connect Device, Check-in, My Medicines.

Design: Material 3, light + dark mode, bottom navigation for Nurse/Surgeon/Patient, side menu for admins, works on phones and tablets, edge-to-edge.

---

## 7. How we keep it simple and fast

| Decision | Choice (recommended) | Why |
| --- | --- | --- |
| FHIR server | **On-device mock FHIR store** pre-loaded with demo hospital, staff, patients, readings | No server cost, no internet needed, fast to build, easy to auto-test. Code is written behind a "FHIR repository" so a real server (e.g. HAPI FHIR) can be plugged in later. |
| Device data | **Simulated device** ("Connect pulse oximeter" generates realistic readings) + **manual entry** | Real Bluetooth devices take long to build and need hardware. |
| Reminders | Android alarm + notification, works when app is closed | Standard, reliable, no server needed. |
| Sign-up | **Removed.** Only seeded Tenant Admin; everyone else is created by an admin. | As requested. |
| Tech | Kotlin, Jetpack Compose, Material 3, minSdk 26, targetSdk/compileSdk 36 | Current Android rules (16 KB pages, edge-to-edge). |
| Build | Same as last mission: GitHub Actions in a private repo builds, runs tests on an emulator, APK copied here | Proven last time. |

**Trade-off to know:** with the on-device store, data lives **on that one phone**. A nurse and a surgeon on two different phones will not see each other's messages. For the demo, you switch users on the same phone (logout → login as another role). If you need two phones talking to each other, choose option B in Q2.

---

## 8. Auto testing plan (proof the APK works)

| Level | What is tested | Tool |
| --- | --- | --- |
| Unit tests (computer) | FHIR JSON mapping, login + password hash, role/page-access rules, nurse/surgeon patient filter, rule engine thresholds, reminder schedule times, analytics maths | JUnit (`testDebugUnitTest`) |
| UI tests (emulator) | Log in as each role → correct menu; tenant onboards admin → admin logs in; add reading → alert appears; submit check-in; reminder "Taken" saved; nurse cannot open admin pages | Compose UI tests (`connectedDebugAndroidTest`) on GitHub Actions emulator |
| Static checks | Lint, no secrets, minimum permissions | Android Lint |
| APK check | Installs, launches, correct package and SDK versions | `scripts/verify_apk.py` |

Permissions used: **Notifications** (reminders) only. No location, no camera, no contacts. No internet needed for the mock.

---

## 9. Out of scope for this APK

Real FHIR server sync · real Bluetooth/Health Connect devices · SMART on FHIR / OAuth / 2FA · password reset by email · push notifications between phones · video calls · AI chat agent · PDF reports · multi-language · all marketing-hub modules from the reference (publishing, ads, CAPI, content studio).

---

## 10. Questions for you (please answer before we start)

- **Q1 — Patient login?** Your main focus (device data, check-in, medicine reminder) is done by the **patient**, but the role list has no patient. **Recommended:** add a simple Patient role (3 screens). Alternative: nurse enters everything on the patient's behalf.
- **Q2 — Where does the data live?** **A (recommended):** on-device mock FHIR store, offline, fastest. **B:** public HAPI FHIR test server (shared between phones, needs internet, **public — fake data only**, slower to build).
- **Q3 — The three "confirm on call" items** in section 5 (password hash in extension, page access as `Basic`, single local resource store) — OK for the mock?
- **Q4 — Reviews:** is my meaning right (review abnormal readings + check-ins, role-checked)? Or does "Reviews" mean something else (e.g. patient feedback)?
- **Q5 — App name:** "One AI Care" OK? Package `com.oneai.care`.
- **Q6 — Previous mission:** the current `mission/` and `app/` folders hold the earlier *OneAIAssist Mobile* project. On approval I will **archive** them to `missions-archive/<date>/` (moved, not deleted) and start this new mission.

---

### User answers (2026-11-27)
| Q | Answer |
| --- | --- |
| Q1 | **Yes — dummy Patient login** (seeded demo patient account) |
| Q2 | **A — data stays on the phone** (on-device mock FHIR store) |
| Q3 | **Yes** — password hash in extension, page access as `Basic`, single local resource store are OK for the mock |
| Q4 | **Reviews: each role reviews only its own items** |
| Q5 | App name **PattaCare** (package `com.pattacare.app`) |
| Q6 | **Archive** the previous mission |

## 11. What happens after you approve

1. Professor X turns this into `mission/01-requirements.md` (user stories US-1…), gate 1.
2. Wasp designs screens → Doctor Strange architecture → Shuri empty project builds.
3. Iron Man builds F1–F10 first (Must), then F11–F15 (Should) if time allows.
4. Ultron runs auto tests and tries to break it; bugs go back to Iron Man.
5. Thor builds `OneAICare-v1.0-debug.apk`; Wong writes the install-and-test guide with demo logins for each role.
