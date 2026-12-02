# 05 — Development plan: PattaCare

*Iron Man · Phase 5 · 2026-11-27*

Work is sequential (no Iron Legion helpers this time). After each block: `./gradlew testDebugUnitTest lint`
from `app/`, then a local commit `feat(F<id>): ...`.

## T0 — Foundation (used by every feature)
1. `fhir/` — FHIR R4 datatypes + 18 resource data classes (sealed `Resource`), `FhirJson`, `Codes`.
2. `data/local` Room `resource` table + DAO; `data/store/FhirStore` (put/get/list/observe, derived index columns, `meta`).
3. `domain/` — `PasswordHasher`, `Session`/`CurrentUser`, `Page` + `PageAccessPolicy`, `PatientAccessPolicy`,
   `ReadingValidator`, `DeviceSimulator`, `RuleEngine`, `DoseSchedule`, `Analytics`, `CsvReport`.
4. `data/seed/SeedData` — first-run demo data (only place with demo passwords).
5. `di/AppContainer`, `PattaCareApp` (container, seeding, notification channel, reschedule).
6. Tests: `FhirJsonRoundTripTest` (+ HAPI strict parse of all seed resources), `FhirStoreTest`, domain tests.

## F1 — Login, role navigation, logout (US-1)
Login screen S1, NoAccess S2, `AppScaffold` (bottom bar / rail / drawer by role and width), `AccessGuard`, logout clears back stack.
Tests: `AuthRepositoryTest` (ok, wrong, unknown, deactivated), `LoginViewModelTest`.

## F2 — Onboarding (US-2, US-3)
S3 Hospitals, S4 Onboard, S5 Staff, S6 Add staff, S8 Add patient / care team. Tests: `OrgStaffRepositoryTest`, `PatientRepositoryTest`.

## F3 — Page access (US-4)
S15 Page Access (by role / by user), `Basic` resources. Tests: `PageAccessPolicyTest`, `PageAccessRepositoryTest`.

## F4 — Device readings (US-5, US-6)
S25 My readings (simulated device + manual), S10 add reading sheet in S9. Tests: `ReadingValidatorTest`, `DeviceSimulatorTest`, `ObservationRepositoryTest`.

## F5 — Daily check-in (US-7)
S26 form, S24 Today card, S9 Check-in tab. Tests: `CheckInRepositoryTest`, `CheckInViewModelTest`.

## F6 — Medication reminders (US-8, US-9)
S27 My medicines, S11 Prescribe, S28 notification (`ReminderScheduler`, `ReminderAlarmReceiver`,
`ReminderActionReceiver`, `BootReceiver`), S29 permission rationale/banner. Tests: `DoseScheduleTest`,
`MedicationRepositoryTest`, `ReminderSchedulerTest` (Robolectric).

## F7 — Patients and dashboard (US-10)
S7 Patients, S9 Patient detail tabs, S12 Dashboard. Tests: `PatientAccessPolicyTest`, `DashboardTest`.

## F8 — Messages (US-11)
S13 Messages list, S14 Thread. Tests: `MessageRepositoryTest`.

## F9 — Rule engine (US-12)
S16 Rules; rules evaluated on each new reading. Tests: `RuleEngineTest`, `RuleRepositoryTest`.

## F10 — Reviews (US-13)
S17 Reviews. Tests: `ReviewRepositoryTest`.

## F11 — Analytics and CSV report (US-14)
S18 Analytics (Canvas charts), S19 Reports (FileProvider + share sheet). Tests: `AnalyticsTest`, `CsvReportTest`.

## F12 — All resources (US-15)
S20–S22, password hash masked. Tests: `ResourceBrowserRepositoryTest`.

## F13 — Settings (US-16)
S23 profile, theme, version, logout. Tests: `SettingsViewModelTest` / theme prefs.

## Last
Instrumented UI tests compiled (`assembleDebugAndroidTest`), `05-dev-log.md`, gate 5, hand-off to Ultron.
