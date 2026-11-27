APPROVED-BY-USER: yes — user approved the mock app document and answered Q1–Q6 (2026-11-27). Source: `proposals/OneAI-FHIR-Mock-App-Document.md`

# 01 — Requirements: PattaCare

*Professor X · Phase 1 · 2026-11-27*

## Goal
A simple, offline Android **mock** app for hospital remote care. A Tenant Admin onboards
hospital admins; hospital admins add nurses, surgeons and patients and decide which pages
each role or user can see. Nurses and surgeons only see their own patients. The main focus is
**collecting device readings from patients, a daily check-in form and medication reminders**.
All data is stored as **FHIR R4 resources only**, on the phone. Delivery: a tested debug APK.

## Constraints (from the user)
- FHIR resources only; no custom data model. Three agreed exceptions for the mock:
  password **salted hash** in an extension on `Practitioner`/`Patient`; page access stored as
  `Basic` (code `page-access`); all resources saved as FHIR JSON in one local store keyed by type + id.
- **No sign-up screen.** Accounts are seeded (Tenant Admin, demo staff, dummy patient) or created by an admin.
- Data stays on the phone (no server, no internet permission needed).
- Device = **simulated** device + manual entry (no real Bluetooth).
- Reviews: **each role reviews only its own items.**
- App name **PattaCare**, package `com.pattacare.app`, versionName 1.0, versionCode 1.
- Demo passwords live only in the seed file in the project (never in chat or committed docs beyond the guide).

## Users
- **Tenant Admin** — onboards hospitals and their Hospital Admins.
- **Hospital Admin** — manages staff, patients, care teams, page access, rules, reviews, analytics, reports.
- **Nurse** — Patients, Dashboard, Messages for patients on her/his care teams.
- **Surgeon** — Patients, Dashboard, Messages for patients he/she serves; completes surgeon reviews.
- **Patient (dummy login)** — records device readings, fills daily check-in, gets medicine reminders.

## FHIR resource mapping
| App concept | FHIR R4 resource |
| --- | --- |
| Tenant / Hospital | `Organization` (hospital `partOf` tenant) |
| Staff user + role | `Practitioner` + `PractitionerRole.code` (tenant-admin, hospital-admin, nurse, surgeon) |
| Patient | `Patient` (`managingOrganization` = hospital) |
| "My patients" | `CareTeam` (subject = patient, participants = nurse/surgeon) |
| Device | `Device` |
| Device reading | `Observation` (vital-signs, LOINC code, `device` reference) |
| Check-in form | `Questionnaire` + `QuestionnaireResponse` |
| Medicine schedule | `Medication` + `MedicationRequest` (`dosageInstruction.timing`) |
| Dose taken / skipped | `MedicationAdministration` |
| Messages | `Communication` (about = patient) |
| Rule | `PlanDefinition` (metric, operator, threshold) |
| Alert | `Flag` |
| Review item | `Task` (focus = Observation / QuestionnaireResponse, owner role) |
| Activity log | `AuditEvent` |
| Page access per role / user | `Basic` (code `page-access`) |

LOINC codes: heart rate 8867-4, SpO₂ 59408-5, systolic BP 8480-6, diastolic BP 8462-4 (panel 85354-9),
body temperature 8310-5, glucose 2339-0, body weight 29463-7.

## MVP features
| ID | Feature | Priority |
| --- | --- | --- |
| F1 | Login, role-based navigation, no sign-up, logout | Must |
| F2 | Onboarding: tenant → hospital admin; admin → nurse, surgeon, patient + care team | Must |
| F3 | Page access configuration per role and per user | Must |
| F4 | Device data collection (simulated device + manual entry → Observation) | Must |
| F5 | Daily check-in form (Questionnaire → QuestionnaireResponse) | Must |
| F6 | Medication reminders (MedicationRequest → notification → MedicationAdministration) | Must |
| F7 | Patients list, patient detail and dashboard, filtered to "my patients" | Must |
| F8 | Messages about a patient between care-team staff (Communication) | Must |
| F9 | Rule engine — threshold rules create alerts and review tasks | Should |
| F10 | Reviews — each role reviews only its own items | Should |
| F11 | Analytics and Reports (CSV share) | Should |
| F12 | All Resources — read-only FHIR browser | Should |
| F13 | Settings (hospital profile, theme, about, logout) | Should |

## User stories

**US-1 (F1): As any user, I log in with email and password and see only my allowed pages.**
- AC: Given a seeded user with the correct password, when they tap Log in, then the home screen for their role opens.
- AC: Given a wrong password or unknown email, when they tap Log in, then "Email or password is incorrect" is shown and no screen opens.
- AC: The login screen has no "Sign up" or "Create account" option anywhere in the app.
- AC: Logout returns to the login screen and the back button cannot reopen the previous screen.
- AC: A deactivated user cannot log in.

**US-2 (F2): As a Tenant Admin, I onboard a hospital and its Hospital Admin.**
- AC: Given hospital name, admin name, email and password (min 8 chars), when I save, then an `Organization`, `Practitioner` and `PractitionerRole(hospital-admin)` are created and the new admin can log in.
- AC: A duplicate email is rejected with a clear message.
- AC: I can deactivate a Hospital Admin; they can no longer log in.

**US-3 (F2): As a Hospital Admin, I add Nurses, Surgeons and Patients and assign care teams.**
- AC: Adding a Nurse or Surgeon (name, email, password) creates `Practitioner` + `PractitionerRole` in my hospital and they can log in.
- AC: Adding a Patient (name, birth date, gender, email, password) creates a `Patient` and a `CareTeam` with the chosen nurse(s) and surgeon(s).
- AC: I can change a patient's care team; the change shows immediately in the nurse's and surgeon's patient lists.

**US-4 (F3): As a Hospital Admin, I configure which pages each role and each user can open.**
- AC: Turning a page off for a role removes it from the menu of every user with that role.
- AC: A per-user setting overrides the role setting.
- AC: Opening a hidden page directly (e.g. deep link / navigation) shows "No access" instead of the page.
- AC: Settings are saved as a `Basic` resource and survive app restart.

**US-5 (F4): As a Patient, I collect readings from my (simulated) device.**
- AC: Tapping "Connect device" for pulse oximeter, BP cuff, thermometer, glucometer or scale produces a realistic reading saved as an `Observation` with the right LOINC code, unit and `Device` reference.
- AC: I can also enter a reading manually; values outside safe input ranges (e.g. SpO₂ > 100) are rejected.
- AC: New readings appear in my readings list and in my nurse's and surgeon's patient chart.

**US-6 (F4): As a Nurse, I record a reading on behalf of my patient.**
- AC: From a patient's chart I can add a reading; the `Observation.performer` is me.
- AC: I cannot add readings for a patient who is not on my care team.

**US-7 (F5): As a Patient, I fill my daily check-in form.**
- AC: The form shows: pain (0–10), fever (yes/no), wound looks OK (yes/no), slept well (yes/no), mood (good/okay/bad), notes (optional).
- AC: Submitting without required answers shows which ones are missing.
- AC: A submitted check-in is saved as a `QuestionnaireResponse` and today's card shows "Done".
- AC: Staff can view the check-in answers on the patient chart.

**US-8 (F6): As a Patient, I get reminders to take my medicine.**
- AC: Each `MedicationRequest` time (e.g. 09:00, 21:00) schedules a reminder notification, also when the app is closed and after the phone restarts.
- AC: Tapping "Taken" saves `MedicationAdministration(status=completed)`; "Skip" saves `status=not-done`.
- AC: A dose with no answer 60 minutes after its time is shown as "Missed".
- AC: If notification permission is denied, the app explains why it is needed and still shows today's doses in-app.

**US-9 (F6): As a Hospital Admin or Surgeon, I prescribe a medicine schedule for a patient.**
- AC: Choosing medicine name, dose and times creates `Medication` + `MedicationRequest` for that patient.
- AC: The patient's "My Medicines" list updates and reminders are scheduled.

**US-10 (F7): As a Nurse or Surgeon, I see only my patients and a dashboard about them.**
- AC: The Patients list shows only patients whose `CareTeam` includes me; admins see all patients of the hospital.
- AC: Patient detail has tabs Readings, Check-in, Medicines, Messages.
- AC: The Dashboard shows: my patient count, abnormal readings today, check-ins done/pending today, missed doses today.

**US-11 (F8): As a Nurse or Surgeon, I message other care-team members about a patient.**
- AC: Sending a message saves a `Communication` with sender, patient and time; it appears at once in the thread.
- AC: Only care-team members of that patient (and admins) can see the thread.
- AC: The Messages page lists my patient threads, newest first.

**US-12 (F9): As a Hospital Admin, I create threshold rules.**
- AC: A rule = metric + operator (<, >) + value + review role (nurse/surgeon) and is saved as `PlanDefinition`.
- AC: When a new reading breaks an active rule, a `Flag` (alert) and a `Task` (review) for that role are created.
- AC: Default demo rules: SpO₂ < 92, heart rate > 120, temperature > 38.0 °C, systolic BP > 160.

**US-13 (F10): As a Nurse, Surgeon or Admin, I review only my own items.**
- AC: The Reviews page lists only `Task`s whose owner role is mine and whose patient is mine (admin sees all in the hospital).
- AC: Marking "Reviewed" sets `Task.status=completed` with my name and time; the alert closes.
- AC: A nurse cannot open or complete a surgeon review.

**US-14 (F11): As a Hospital Admin, I see analytics and share a report.**
- AC: Analytics shows totals (patients, staff, readings, alerts) and charts for readings per day and medication adherence % (last 7 days).
- AC: Reports creates a CSV of patient summaries and opens the Android share sheet.

**US-15 (F12): As a Hospital Admin, I browse all FHIR resources.**
- AC: The All Resources page lists each resource type with its count.
- AC: Tapping a type lists its items; tapping an item shows its FHIR JSON read-only.

**US-16 (F13): As any staff user, I use Settings.**
- AC: Settings shows hospital name, my name and role, app version, light/dark theme choice and Log out.

## Non-functional requirements
- Android: minSdk 26, targetSdk 36, compileSdk 36, 16 KB page support, edge-to-edge, phone and tablet layouts, light + dark theme.
- Permissions: `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` only (reminders). No internet, location, camera or contacts.
- Passwords stored only as salted hash (PBKDF2). No secrets in code.
- Seed data on first launch: 1 tenant, 1 hospital, 1 hospital admin, 2 nurses, 2 surgeons, 4 patients with care teams, devices, 7 days of readings, check-in questionnaire, medicines, 4 rules.
- Screens respond in under 1 second with demo data.

## Out of scope
Real FHIR server sync, real Bluetooth / Health Connect devices, SMART on FHIR / OAuth / 2FA,
password reset by email, push between phones, video, AI chat, PDF reports, multi-language,
and all marketing-hub modules from the reference site.

## For beginners
- **FHIR** is the worldwide standard format for health data; every record (a patient, a reading, a prescription) is a standard "resource".
- **User story** = one thing a user wants to do; **AC (acceptance criterion)** = a checkable rule that proves the story works.
- **Must** features have to be in the APK; **Should** features are added if time allows.
- **Seed data** is demo data the app creates the first time it opens, so you can try it immediately.
- All data stays on the phone, so to test different roles you log out and log in as another demo user.
