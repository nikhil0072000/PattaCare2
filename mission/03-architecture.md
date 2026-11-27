# 03 — Architecture: PattaCare

*Doctor Strange · Phase 3 · 2026-11-27*

Inputs: `mission/01-requirements.md` (US-1…US-16, F1–F13), `mission/02-design.md` (S1–S29),
`proposals/OneAI-FHIR-Mock-App-Document.md` (approved), Wasp hand-off.

## Stack

**Native Android: Kotlin + Jetpack Compose + Material 3, one `:app` module.**
The user wants an Android APK only (no iOS), the design is pure Material 3 with adaptive
layouts, and the app is an offline mock, so the simplest fit is the Google-recommended
native stack: Compose screens → small ViewModels (StateFlow) → repositories → one local
FHIR resource store (Room, one table of FHIR JSON). There is **no backend, no network, no
Hilt, no FHIR engine**: dependencies are wired by hand in one `AppContainer`, FHIR resources
are hand-written `kotlinx.serialization` data classes, charts are drawn with Compose `Canvas`,
and medicine reminders use `AlarmManager` (inexact, Doze-safe, no exact-alarm permission).
This keeps the build fast, the APK small (no native code → no 16 KB page risk) and every
rule testable on the JVM.

## SDK levels

minSdk: 26
targetSdk: 36
compileSdk: 37

- compileSdk 37 (user decision 2026-11-27): `platforms;android-37.0` is already installed on the
  build machine. AGP 9.5.x supports up to API level 37 (AGP release notes), so AGP 9.5.3 is fine.
  In AGP 9 DSL write `compileSdk { version = release(37) }` (or `compileSdk = 37`). targetSdk stays 36,
  so runtime behaviour is that of API 36; compiling against 37 only gives newer APIs/lint checks.
- The user installs JDK 17+ (Android Studio JBR or Temurin) and sets `JAVA_HOME` before Phase 4.
- JDK 17 toolchain (`kotlin { jvmToolchain(17) }`); Java/Kotlin bytecode target 17.
- No NDK / native libraries → 16 KB page-size compliant by construction (AGP 9.5.3 also
  zip-aligns uncompressed `.so` at 16 KB if any ever appear).
- PBKDF2WithHmacSHA256 is available from API 26, which is why minSdk 26 is enough.

## Package name

`com.pattacare.app` — `applicationId` and `namespace` are both `com.pattacare.app`.
versionName `1.0`, versionCode `1`. Debug APK name: `PattaCare-v1.0-debug.apk`.

## Libraries

Versions checked on 2026-11-27 against developer.android.com (AGP release notes, AndroidX
versions table, Compose BOM mapping), Maven Central and dl.google.com metadata. All stable.

| Library | Version | Purpose |
| --- | --- | --- |
| Android Gradle Plugin (`com.android.application`) | 9.5.3 | Build; built-in Kotlin support (do **not** apply `org.jetbrains.kotlin.android`) |
| Gradle wrapper | 9.6.0 | AGP 9.5 minimum/default Gradle |
| Kotlin (KGP, via `org.jetbrains.kotlin.plugin.compose` and `.serialization`) | 2.4.21 | Language; Compose compiler plugin; serialization plugin |
| KSP (`com.google.devtools.ksp`) | 2.3.14 | Annotation processing for Room (KSP2, Kotlin-version independent) |
| Compose BOM `androidx.compose:compose-bom` | 2026.11.01 | Pins ui / foundation 1.13.0, material3 1.5.0, ui-test |
| `androidx.compose.material3:material3` | from BOM (1.5.0) | Material 3 components, theme, dark mode |
| `androidx.compose.material3:material3-adaptive-navigation-suite` | from BOM | `NavigationSuiteScaffold`: bottom bar / rail / drawer by window size |
| `androidx.compose.material3.adaptive:adaptive` | 1.3.0 | `currentWindowAdaptiveInfo()` window size classes for list-detail |
| `androidx.compose.material:material-icons-core` | from BOM | Standard icons (no `-extended`, keeps APK small; copy any extra vector icons into `res/drawable`) |
| `androidx.activity:activity-compose` | 1.13.0 | `ComponentActivity`, `enableEdgeToEdge()`, permission launcher |
| `androidx.core:core-ktx` | 1.19.1 | `NotificationCompat`, `ContextCompat`, `AlarmManagerCompat` |
| `androidx.lifecycle:lifecycle-viewmodel-compose` / `lifecycle-runtime-compose` | 2.11.1 | ViewModels, `collectAsStateWithLifecycle()` |
| `androidx.navigation:navigation-compose` | 2.10.2 | Type-safe (`@Serializable`) routes, deep link to S27 |
| `androidx.room:room-runtime` / `room-ktx` / `room-compiler` (KSP) | 2.8.5 | The single FHIR resource table, Flow queries |
| `androidx.datastore:datastore-preferences` | 1.3.0 | Current session (logged-in user ref) and theme choice only |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.13.0 | FHIR R4 JSON encode/decode; navigation route args |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.11.0 | Coroutines / Flow |
| **Test (JVM)** `junit:junit` | 4.13.2 | Unit tests |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 | `runTest`, test dispatchers |
| `org.robolectric:robolectric` | 4.18.1 | Room in-memory store tests, AlarmManager scheduling tests on JVM |
| `androidx.test:core` | 1.7.0 | `ApplicationProvider` for Robolectric tests |
| `ca.uhn.hapi.fhir:hapi-fhir-structures-r4` | 9.0.0 | **`testImplementation` only**: strict-parses our JSON to prove it is valid FHIR R4; never in the APK |
| **Test (device)** `androidx.compose.ui:ui-test-junit4` | from BOM | Compose UI tests |
| `androidx.compose.ui:ui-test-manifest` | from BOM (`debugImplementation`) | Test activity host |
| `androidx.test.ext:junit` | 1.3.0 | AndroidJUnit4 runner |
| `androidx.test:runner` / `androidx.test:rules` | 1.7.0 | Instrumentation runner, `GrantPermissionRule` |
| `androidx.test.espresso:espresso-core` | 3.7.0 | Required by Compose test / `pressBack` |
| CI: `actions/checkout` v4, `actions/setup-java` v4 (temurin 17), `gradle/actions/setup-gradle` v4, `reactivecircus/android-emulator-runner` v2 | — | GitHub Actions build + emulator UI tests |

Put all versions in `gradle/libs.versions.toml`. No other libraries without a new ADR
(explicitly **not** used: Hilt, Retrofit/Ktor, HAPI on device, Android FHIR Engine,
WorkManager, chart libraries, SQLCipher, Accompanist).

## Layers and folders

Single module `:app`. Unidirectional data flow: UI events → ViewModel → repository/domain →
store → `Flow` back up to the UI.

```
com.pattacare.app
  PattaCareApp.kt              Application: builds AppContainer, seeds on first run, creates notification channel, reschedules reminders
  MainActivity.kt              enableEdgeToEdge(), theme, NavHost
  di/AppContainer.kt           manual DI: db, json, store, repositories, scheduler, clock
  fhir/                        FHIR R4 model (no Android imports)
    FhirJson.kt                Json { classDiscriminator="resourceType"; explicitNulls=false; ignoreUnknownKeys=true; encodeDefaults=false }
    datatypes/                 Reference, CodeableConcept, Coding, Identifier, HumanName, ContactPoint, Quantity, Period, Timing, Dosage, Extension, Annotation, Meta, Range, Narrative-free
    resources/                 Resource (sealed) + 18 resource data classes (see Data model)
    Codes.kt                   code systems, LOINC, UCUM units, extension URLs, role codes
  data/
    local/                     ResourceEntity, ResourceDao, PattaDatabase (Room)
    store/FhirStore.kt         generic CRUD: put / get / delete / observe(type) / search(type, index fields); fills index columns from the resource
    prefs/SessionPrefs.kt      DataStore: current user ref, theme
    repository/                AuthRepository, OrgStaffRepository, PatientRepository, ObservationRepository,
                               CheckInRepository, MedicationRepository, MessageRepository, RuleRepository,
                               ReviewRepository, PageAccessRepository, AnalyticsRepository, ResourceBrowserRepository, AuditRepository
    seed/SeedData.kt           first-run demo data (demo passwords live ONLY here)
  domain/                      pure Kotlin, JVM-tested, no Android imports
    PasswordHasher.kt          PBKDF2 hash/verify
    Session.kt                 CurrentUser(ref, role, hospitalRef, name)
    Page.kt + PageAccessPolicy.kt  page enum, defaults per role, locked pages, override resolution
    PatientAccessPolicy.kt     "my patients" (CareTeam) filter, admin = whole hospital
    ReadingValidator.kt        safe input ranges per metric
    DeviceSimulator.kt         realistic random readings (seeded Random for tests)
    RuleEngine.kt              PlanDefinition + Observation → breaches (Flag + Task drafts)
    DoseSchedule.kt            MedicationRequest + date → dose slots; status Due/Taken/Skipped/Missed (60 min)
    Analytics.kt, CsvReport.kt readings per day, adherence %, CSV text
    Clock.kt                   injectable time source (java.time, minSdk 26 OK)
  reminders/
    ReminderScheduler.kt       AlarmManager scheduling of the next 24 h of dose slots
    ReminderAlarmReceiver.kt   fires → posts notification (S28) → schedules next slot
    ReminderActionReceiver.kt  Taken / Skip actions → MedicationAdministration (goAsync)
    BootReceiver.kt            BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED → reschedule all
    Notifications.kt           channel "Medicine reminders" (IMPORTANCE_HIGH), builders
  ui/
    theme/                     Color.kt (design table), Theme.kt (light/dark, System/Light/Dark override), Type.kt, Shape.kt
    navigation/                Routes.kt, PattaNavHost.kt, AppScaffold.kt (NavigationSuiteScaffold built from allowed pages), AccessGuard
    components/                StateViews (Loading/Empty/Error), StatCard, ReadingCard, StatusChip, BarChart, LineChart, ListDetail
    login/ noaccess/ hospitals/ staff/ patients/ patientdetail/ dashboard/ messages/
    pageaccess/ rules/ reviews/ analytics/ reports/ resources/ settings/
    patienthome/ readings/ checkin/ medicines/
```

Each `ui/<feature>` holds `XxxScreen.kt` (stateless composable taking `UiState` + lambdas)
and `XxxViewModel.kt` (exposes `StateFlow<UiState>`). ViewModels are created with a small
`viewModelFactory { initializer { … } }` reading from `AppContainer`. Write path for a
reading: `ObservationRepository.add()` → validate → store Observation → `RuleEngine` → store
Flag/Task → AuditEvent → return result (so the UI can show "Alert created").

## Data model

### Storage table (Room, the only table)

`resource` — primary key (`type`, `id`)

| Column | Type | Meaning |
| --- | --- | --- |
| type | TEXT | FHIR `resourceType` (e.g. `Observation`) |
| id | TEXT | FHIR `id` (UUID string; seed uses readable ids like `pat-ravi`) |
| json | TEXT | full FHIR R4 JSON of the resource (source of truth) |
| patientId | TEXT? | patient id the resource is about (subject/for/patient), for fast per-patient queries |
| code | TEXT? | main code (LOINC for Observation, role code for PractitionerRole, `page-access` for Basic) |
| status | TEXT? | status/active flag |
| dateMillis | INTEGER? | main date (effective, sent, authored, recorded) for day/7-day queries |
| searchKey | TEXT? | lowercase email for Practitioner/Patient; target key for Basic (`role:nurse` / `user:Practitioner/x`) |
| lastUpdated | INTEGER | `meta.lastUpdated` |

Indexes: (`type`, `patientId`), (`type`, `code`), (`type`, `searchKey`), (`type`, `dateMillis`).
Index columns are **derived** from the JSON by `FhirStore` (one `IndexExtractor` per type), never
edited by hand. `meta.lastUpdated` and `meta.versionId` are set on every write.

### FHIR resources (18 types) and key fields

| Resource | Key fields used | Relationships |
| --- | --- | --- |
| Organization | name, active, type (`tenant`/`hospital`) | hospital `partOf` → tenant |
| Practitioner | name, telecom(email), active, ext `password-hash` | — |
| PractitionerRole | code (`tenant-admin`/`hospital-admin`/`nurse`/`surgeon`), active | practitioner → Practitioner, organization → Organization |
| Patient | name, birthDate, gender, telecom(email), active, ext `password-hash` | managingOrganization → hospital |
| CareTeam | status `active`, participant[].role (nurse/surgeon) | subject → Patient, participant.member → Practitioner, managingOrganization |
| Device | type (oximeter/BP cuff/thermometer/glucometer/scale), deviceName, status | patient → Patient |
| Observation | status `final`, category vital-signs (glucose: laboratory), code LOINC, valueQuantity (UCUM), BP = panel 85354-9 with components 8480-6 / 8462-4, effectiveDateTime, interpretation H/L when abnormal | subject → Patient, device → Device, performer → Practitioner or Patient |
| Questionnaire | url `https://pattacare.app/fhir/Questionnaire/daily-checkin`, items: `pain` integer 0–10, `fever` boolean, `wound-ok` boolean, `slept-well` boolean, `mood` choice (good/okay/bad), `notes` string (optional) | — |
| QuestionnaireResponse | status `completed`, authored, item[].answer | questionnaire (canonical), subject → Patient, author |
| Medication | code.text (name), form optional | — |
| MedicationRequest | status `active`, intent `order`, dosageInstruction[0].text, doseAndRate.doseQuantity, timing.repeat.timeOfDay (`09:00:00`), boundsPeriod (optional start/end) | medicationReference → Medication, subject → Patient, requester → Practitioner |
| MedicationAdministration | status `completed` / `not-done`, effectiveDateTime (when answered), identifier `urn:pattacare:dose` = `<requestId>|<yyyy-MM-ddTHH:mm>` (the dose slot) | request → MedicationRequest, subject → Patient, medicationReference |
| Communication | status `completed`, sent, payload.contentString | subject → Patient (thread key), about → Patient, sender → Practitioner |
| PlanDefinition | status `active`/`retired`, type eca-rule, goal[0].target[0].measure (LOINC), detailRange (`<` 92 → low 92; `>` 120 → high 120), action[0].participant.role (nurse/surgeon), action.condition.expression (FHIRPath text, informational) | useContext / publisher = hospital |
| Flag | status `active`/`inactive`, code.text ("SpO₂ 91 % below 92"), period.start, ext `flag-observation` | subject → Patient, author → Organization |
| Task | status `requested`/`completed`, intent `order`, performerType (nurse/surgeon = owner role), authoredOn, lastModified, description | for → Patient, focus → Observation or QuestionnaireResponse, owner → Practitioner who reviewed |
| AuditEvent | type/subtype (login, create, review…), recorded, outcome | agent.who → Practitioner/Patient, entity.what → resource |
| Basic | code `page-access`, author → Organization (hospital), ext `applies-to-role` (code) **or** subject → Practitioner (per-user), ext `page` repeated with nested `page` (code) + `enabled` (boolean) | per hospital |

Extension URLs live under `https://pattacare.app/fhir/StructureDefinition/…`
(`password-hash`, `page-access-entry`, `applies-to-role`, `flag-observation`).

Rules:
- **Password hash** string: `pbkdf2-sha256$<iterations>$<saltB64>$<hashB64>`; 16-byte random salt
  (`SecureRandom`), 256-bit key, **120 000 iterations** (stored in the string so tests can use fewer). Constant-time compare.
- **Missed dose** is computed, not stored: slot time + 60 min passed and no MedicationAdministration with that slot identifier.
- **Page access resolution:** per-user Basic → role Basic → built-in role default. **Locked on:** `settings` for everyone; `page-access` for Hospital Admin (UI disables the switch *and* `PageAccessPolicy` ignores any stored "off" for them).
- **Patient visibility:** Hospital Admin → patients whose `managingOrganization` = own hospital; Nurse/Surgeon → patients of an active CareTeam with them as participant; Patient → self only.
- **Reviews:** Task where `performerType` = my role and patient visible to me; admin sees all of the hospital. Completing sets Task `completed`, `owner`, `lastModified` and sets linked Flag(s) `inactive`.

### Seed data (first launch, `SeedData.kt`)
1 tenant org + Tenant Admin; 1 hospital + Hospital Admin; 2 nurses; 2 surgeons; 4 patients
(one is the dummy patient login) with CareTeams, Devices, 7 days of readings, the check-in
Questionnaire plus a few responses, 2–3 MedicationRequests per patient, 4 PlanDefinition rules
(SpO₂ < 92 nurse, HR > 120 nurse, Temp > 38.0 surgeon, systolic > 160 surgeon), default role
page-access Basics. Seeding runs once (guard: tenant Organization exists) on `Dispatchers.IO`.

## Storage, networking, background work

- **Storage:** Room database `pattacare.db` with the single `resource` table above. Data in the
  app's private storage; `android:allowBackup="false"` and `dataExtractionRules` exclude the DB
  (mock health data never leaves the phone). DataStore holds only session + theme (not health data).
- **Networking:** **not needed.** No `INTERNET` permission. The manifest declares exactly
  `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`. CSV sharing uses `FileProvider` +
  `ACTION_SEND` (no permission).
- **Background work — medicine reminders (AlarmManager, inexact while-idle):**
  0. **Only the patient currently logged in on this phone gets reminders** (user decision 2026-11-27).
     The scheduler reads the patient session from `SessionPrefs`; if the current session is not a
     Patient, nothing is scheduled. Scheduled slot keys are remembered in DataStore so they can be cancelled.
  1. `ReminderScheduler.rescheduleForCurrentPatient()` reads that patient's active MedicationRequests, expands
     dose slots for the next 24 h (`DoseSchedule`), and for each future slot calls
     `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP, slotMillis, pendingIntent)` with a
     `FLAG_IMMUTABLE` PendingIntent whose request code is a stable hash of the slot key (re-scheduling
     replaces, never duplicates).
  2. Scheduled on: **patient login**, app start, prescription create/change for the logged-in patient, each
     alarm fire, and in `BootReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`,
     `TIMEZONE_CHANGED`; exported only for system actions) — the receiver reschedules **only if a
     patient session is active**, otherwise it does nothing.
  2b. `ReminderScheduler.cancelAll()` runs on **patient logout** (and on any logout/login switch to
     another user): cancels every stored PendingIntent and clears posted reminder notifications.
     A prescription made by staff for a patient who is not logged in schedules nothing; it is picked up
     when that patient next logs in.
  3. `ReminderAlarmReceiver` first checks the slot's patient id equals the current patient session
     (stale alarms are dropped), then posts the S28 notification (title "Time for medicine", text
     "Metformin 500 mg, 09:00" — **no patient name**, so no other patient's name can ever appear),
     body tap deep-links to S27, actions **Taken** / **Skip** go to
     `ReminderActionReceiver`, which uses `goAsync()` + a coroutine to write the MedicationAdministration
     and cancel the notification (on failure, updates the text to "Couldn't save, open the app").
  4. No notification if permission is denied: S27/S24 still show today's doses (S29 banner).
  - Scope: reminders belong to the logged-in patient only; staff sessions never have alarms.

## Navigation

Navigation Compose 2.10.2 with type-safe `@Serializable` routes. One `NavHost`; after login the
back stack is cleared (`popUpTo(Login) { inclusive = true }`) and logout clears it again. Every
route except Login and NoAccess is wrapped in `AccessGuard(page)`, which shows S2 if the page is
not allowed for the current user (covers deep links). The menu (`NavigationSuiteScaffold`:
bottom bar on compact, rail on medium, permanent drawer on expanded for Hospital Admin; modal
drawer on compact for Hospital Admin) is built only from allowed pages.

| Screen | Route | Page key (access) |
| --- | --- | --- |
| S1 Login | `Login` | public |
| S2 No access | `NoAccess` | public |
| S3 Hospitals | `Hospitals` | hospitals |
| S4 Onboard hospital | `OnboardHospital` | hospitals |
| S5 Staff | `Staff` | staff |
| S6 Add staff | `AddStaff(practitionerId: String? = null)` | staff |
| S7 Patients | `Patients` | patients |
| S8 Add patient / care team | `EditPatient(patientId: String? = null)` | patients (admin only) |
| S9 Patient detail | `PatientDetail(patientId: String, tab: Int = 0)` | patients + patient visible |
| S10 Add reading | bottom sheet inside S9 (no route) | patients |
| S11 Prescribe | `Prescribe(patientId: String)` | patients (Hospital Admin, Surgeon) |
| S12 Dashboard | `Dashboard` | dashboard |
| S13 Messages | `Messages` | messages |
| S14 Thread | `Thread(patientId: String)` | messages + patient visible |
| S15 Page access | `PageAccess` | page-access |
| S16 Rules | `Rules` | rules |
| S17 Reviews | `Reviews` | reviews |
| S18 Analytics | `Analytics` | analytics |
| S19 Reports | `Reports` | reports |
| S20 All resources | `ResourceTypes` | all-resources |
| S21 Resource list | `ResourceList(type: String)` | all-resources |
| S22 Resource JSON | `ResourceJson(type: String, id: String)` | all-resources |
| S23 Settings | `Settings` | settings (locked on) |
| S24 Today | `Today` | today |
| S25 Readings | `MyReadings` | readings |
| S26 Check-in | `CheckIn` | checkin |
| S27 Medicines | `MyMedicines` (deep link `pattacare://medicines`) | medicines |
| S28 Notification | system notification → `MyMedicines` | — |
| S29 Permission rationale | dialog + banner inside S24/S27 | — |

Start page per role: Tenant Admin → Hospitals; Hospital Admin → Dashboard; Nurse/Surgeon →
Dashboard; Patient → Today (or the first allowed page). List-detail at ≥ 600 dp: a
`ListDetail` component shows list + detail side by side using the window size class (S7/S9,
S13/S14, S20–S22, S5/S6, S17/S9); on compact, detail is navigated to as its own route.

## Security

- **Secrets:** none in code or git. No API keys. Demo passwords exist only in `SeedData.kt`
  (and later the APK guide), never in logs or docs. No release keystore created (debug APK only).
- **Passwords:** PBKDF2WithHmacSHA256, random 16-byte salt, 120 000 iterations, stored only as hash
  in the FHIR extension; constant-time verify; same error text for unknown / wrong / deactivated.
  The All Resources JSON viewer (S22) **masks** the `password-hash` extension value (`"***"`).
- **Data at rest:** app-private Room DB, backups disabled, no external storage. **No encryption at
  rest — accepted by the user on 2026-11-27** for this mock app because all data is fake; passwords
  remain PBKDF2-hashed. Must be revisited before any real patient data (see ADR-6).
- **Reminder privacy:** notifications only for the logged-in patient and never show a patient name.
- **Network:** none — no INTERNET permission, so no data can leave except via the user-initiated
  CSV share sheet. If a network is ever added: HTTPS only, `usesCleartextTraffic=false`.
- **Authorisation:** every repository read/write checks the `CurrentUser` (role + hospital +
  CareTeam) — the UI hiding pages is not the only guard. Nurses cannot add readings for, open,
  or message about non-care-team patients; nurses cannot complete surgeon Tasks.
- **Components:** only `MainActivity` (launcher) and `BootReceiver` (system broadcasts) exported;
  reminder receivers `exported=false`; all PendingIntents `FLAG_IMMUTABLE`; FileProvider not exported.
- **Audit:** logins, creates, reviews and page-access changes write an `AuditEvent`.
- **Lint:** `abortOnError true`, `warningsAsErrors false`; no `targetSdk`/permission lint suppressions.

## ADRs

**ADR-1 — Native Kotlin + Compose, single module, manual DI**
- Decision: one `:app` module, Kotlin, Compose + Material 3, ViewModel + StateFlow, hand-wired `AppContainer`.
- Options considered: Expo React Native; multi-module; Hilt.
- Why: Android-only; design is Material 3 adaptive. ~29 screens is fine in one module. Manual DI removes Hilt's annotation processing and setup risk; the container is ~60 lines.

**ADR-2 — FHIR model: hand-written kotlinx.serialization data classes**
- Decision: ~18 resource data classes + ~15 datatypes in `fhir/`, sealed `Resource` with `resourceType` as the JSON class discriminator; `explicitNulls=false`, `encodeDefaults=false`, `ignoreUnknownKeys=true`. Validity is proven in JVM tests by strict-parsing every seeded resource with **HAPI FHIR structures-r4 9.0.0 as `testImplementation` only**.
- Options considered: (a) HAPI FHIR structures-r4 on device — complete and valid by construction, but adds many MB and tens of thousands of methods, reflection-heavy parser, slow first parse, needs desugaring/packaging excludes on Android, slower builds. (b) Google Android FHIR Engine 1.2.0 — full on-device FHIR DB with search, but pulls HAPI + its own Room DB + SQLCipher (native `.so`, 16 KB page risk) + WorkManager sync; heavy and hard to debug for a mock. (c) Hand-written classes.
- Why: (c) gives the smallest APK, fastest builds and full control, and we only use a known subset of fields. The main risk (invalid JSON) is covered by HAPI strict-parse and golden JSON round-trip tests on the JVM, at zero APK cost.

**ADR-3 — One Room table of FHIR JSON with derived index columns**
- Decision: table `resource(type,id,json,patientId,code,status,dateMillis,searchKey,lastUpdated)`.
- Options considered: one Room table per resource; plain JSON files; Android FHIR Engine.
- Why: matches the user-approved "single store keyed by type + id"; JSON stays the source of truth; a few index columns keep lists and dashboards under 1 s; Room gives Flow updates (care-team changes show immediately) and easy in-memory tests.

**ADR-4 — Reminders with AlarmManager `setAndAllowWhileIdle` (no exact-alarm permission), current patient only**
- Decision: inexact while-idle alarms for each dose slot in the next 24 h **of the patient currently logged in only**; scheduled on patient login, rescheduled on fire, app start, that patient's prescription change, and on boot / package replace / time or zone change **only if a patient session is active**; all alarms cancelled and reminder notifications cleared on patient logout. Notification text never includes a patient name. (Updated 2026-11-27 per user decision.)
- Options considered: `setExactAndAllowWhileIdle` with `SCHEDULE_EXACT_ALARM` (since API 33/34 denied by default for new installs and needs a user trip to settings; `USE_EXACT_ALARM` is restricted by Play policy to alarm/calendar apps); WorkManager `OneTimeWorkRequest` with delay (can be deferred by many minutes to hours in Doze/App Standby buckets, 10-minute min backoff semantics, extra library).
- Why: `setAndAllowWhileIdle` needs no permission, fires in Doze and with the app closed, and is typically within minutes of the time — enough for "~09:00" with a 60-minute missed window. Alarms do not survive reboot, so `RECEIVE_BOOT_COMPLETED` (already approved) restores them. Known limit: after a user **force-stops** the app, Android cancels its alarms until the app is opened again (documented in the guide).

**ADR-5 — Charts drawn with Compose Canvas**
- Decision: two small composables (`BarChart` 7 bars, `LineChart` 7 points, 0–100 %) in `ui/components`, each with a text summary and `semantics { contentDescription }`.
- Options considered: Vico 3.3.1 (Compose charts), MPAndroidChart (View-based, unmaintained).
- Why: two simple charts are ~150 lines; no dependency, theme colours come straight from `MaterialTheme`, accessibility text is easy.

**ADR-6 — No encryption at rest, no network, debug APK (user-accepted)**
- Decision: rely on app-private storage + disabled backups; no SQLCipher; no INTERNET. Passwords stay PBKDF2-hashed. **Accepted by the user on 2026-11-27** for the mock app with fake data.
- Options considered: SQLCipher / Jetpack Security.
- Why: mock data only; encryption adds native code (16 KB page risk) and key management. Must be revisited before any real patient data is stored.

**ADR-10 — compileSdk 37, targetSdk 36**
- Decision: compileSdk 37, targetSdk 36, minSdk 26 (user decision 2026-11-27).
- Options considered: compileSdk 36 (needs extra SDK platform download).
- Why: android-37 is already installed; AGP 9.5.x officially supports API level up to 37, so no plugin change is needed; targetSdk 36 keeps behaviour as planned and meets the ≥ 36 rule.

**ADR-7 — Page access model and lock-out protection**
- Decision: `Basic` (code `page-access`) per role and per user per hospital; resolution user → role → default; Settings always on for all; Page Access always on for Hospital Admin (enforced in `PageAccessPolicy`, not only in the UI); Tenant Admin pages (Hospitals, Settings) are not configurable.
- Why: user-approved resource choice; keeps the design's no-lock-out rule.

**ADR-8 — Session and theme in DataStore**
- Decision: DataStore Preferences stores the logged-in user reference and theme choice.
- Options considered: store in a FHIR `Basic`.
- Why: they are device UI state, not health records, so the "FHIR only" rule for data is kept; logout clears the session key.

**ADR-9 — Testing approach**
- Decision: JVM unit tests (`testDebugUnitTest`) for all `domain/` logic + `FhirStore`/repositories with Robolectric in-memory Room + `ReminderScheduler` with Robolectric `ShadowAlarmManager`; Compose UI tests (`connectedDebugAndroidTest`) on a GitHub Actions emulator (`reactivecircus/android-emulator-runner@v2`, api-level 35, `google_apis`, x86_64, `disable-animations: true`); Android Lint on every build.
- Why: most risk is in logic (access filters, rules, schedules, hashing, JSON) which is fast and deterministic on the JVM; a handful of UI flows prove the screens wire up. Tests inject a fixed `Clock` and a low PBKDF2 iteration count for speed.

### Test plan outline (for Iron Man / Ultron)
- `PasswordHasherTest` — verify ok/wrong/tampered, format, salt uniqueness.
- `PageAccessPolicyTest` — role default, role off, user override on/off, locked Settings, locked Page Access for Hospital Admin.
- `PatientAccessPolicyTest` — nurse sees only CareTeam patients; admin sees hospital; care-team change.
- `RuleEngineTest` — `<`/`>` boundaries, inactive rule ignored, BP systolic component, Flag + Task with right role.
- `DoseScheduleTest` — slots for a day, Due/Taken/Skipped/Missed at 59/60/61 min, bounds period.
- `ReminderSchedulerTest` (Robolectric) — next-24 h alarms set for the logged-in patient only, no duplicates on reschedule, past slots skipped; no alarms when session is staff or empty; patient logout cancels all alarms; switching patient A → B leaves only B's alarms; boot/time-change receiver does nothing without a patient session; prescription for a non-logged-in patient schedules nothing; alarm for a stale patient id posts no notification; notification text contains no patient name.
- `ReadingValidatorTest`, `DeviceSimulatorTest` — ranges, LOINC/UCUM.
- `FhirJsonRoundTripTest` — every resource type encode→decode equal; golden JSON files; **HAPI strict parse** of all seed resources.
- `FhirStoreTest` (Robolectric) — put/get/search by index, Flow emits on change.
- `AnalyticsTest`, `CsvReportTest`.
- UI (emulator): login per role → right menu, no "Sign up"; tenant onboards admin → admin logs in; nurse adds reading → "Alert created"; patient submits check-in → Done; patient taps Taken → status Taken; nurse opening Analytics route → No access.

## For beginners

Think of the app as a house. The **foundation** is the data layer: one local database table
where every health record is stored as a standard FHIR document (JSON text), like labelled
folders in one filing cabinet. The **rooms** are the screens (Login, Patients, Medicines…),
each with a small "manager" (a *ViewModel* — code that holds what the screen shows and reacts
to taps) so the screen itself only draws. The **wiring** is navigation: it decides which
doors (menu items) each person sees, and a guard on every door shows "No access" if someone
tries a door they are not allowed through. The **alarm clock** in the house is Android's
AlarmManager: it wakes the phone at medicine time even when the app is closed, and is set
again after the phone restarts. We picked the fewest, most common building materials (libraries)
so the house is quick to build, small to download and easy to test.
