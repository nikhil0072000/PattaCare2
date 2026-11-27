# 02 — Design: PattaCare

*Wasp · Phase 2 · 2026-11-27*

Material Design 3, light + dark, edge-to-edge, phone and tablet. Calm healthcare look. Every screen has loading, empty, error and success states. No sign-up anywhere.

## Screens

| ID | Screen | Purpose | Stories |
| --- | --- | --- | --- |
| S1 | Login | Email + password; no sign-up | US-1 |
| S2 | No access | Shown when a hidden or forbidden page is opened | US-1, US-4, US-13 |
| S3 | Hospitals (Tenant Admin) | List hospitals + their Hospital Admin, deactivate admin | US-2 |
| S4 | Onboard Hospital + Admin | Form: hospital name, admin name, email, password | US-2 |
| S5 | Staff (Hospital Admin) | List nurses and surgeons, deactivate | US-3 |
| S6 | Add Staff | Form: role (Nurse/Surgeon), name, email, password | US-3 |
| S7 | Patients | List of "my patients" (admin: all in hospital); search | US-3, US-10 |
| S8 | Add Patient / Edit care team | Patient form + choose nurse(s) and surgeon(s) | US-3 |
| S9 | Patient detail | Tabs: Readings, Check-in, Medicines, Messages | US-6, US-7, US-10 |
| S10 | Add reading (staff) | Bottom sheet: metric, value, unit; performer = me | US-6 |
| S11 | Prescribe medicine | Medicine name, dose, times; Hospital Admin / Surgeon | US-9 |
| S12 | Dashboard | Counters + latest alerts for my patients | US-10 |
| S13 | Messages list | Patient threads, newest first | US-11 |
| S14 | Message thread | Chat-style thread about one patient | US-11 |
| S15 | Page Access | Toggles per role and per user | US-4 |
| S16 | Rule Engine | List, add, enable/disable threshold rules | US-12 |
| S17 | Reviews | Review tasks owned by my role; mark Reviewed | US-13 |
| S18 | Analytics | Totals, readings per day, adherence % | US-14 |
| S19 | Reports | Build CSV and open share sheet | US-14 |
| S20 | All Resources | FHIR types with counts | US-15 |
| S21 | Resource list | Items of one type | US-15 |
| S22 | Resource JSON | Read-only FHIR JSON | US-15 |
| S23 | Settings | Hospital, my name/role, version, theme, Log out | US-16 |
| S24 | Today (Patient home) | Today summary: readings, check-in, next doses | US-5, US-7, US-8 |
| S25 | My Readings / Connect device | Simulated device buttons, manual entry, history | US-5 |
| S26 | Daily Check-in | The 6-question form | US-7 |
| S27 | My Medicines | Today's doses with Taken / Skip / Missed, schedule | US-8 |
| S28 | Medicine reminder notification | System notification with Taken and Skip actions | US-8 |
| S29 | Notification permission explanation | Rationale dialog / in-app banner when denied | US-8 |

## Story coverage

| Story | Screens |
| --- | --- |
| US-1 | S1, S2, S23 (Log out) |
| US-2 | S3, S4 |
| US-3 | S5, S6, S7, S8 |
| US-4 | S15, S2 |
| US-5 | S25, S24 |
| US-6 | S9, S10 |
| US-7 | S26, S24, S9 (Check-in tab) |
| US-8 | S27, S28, S29, S24 |
| US-9 | S11, S9 (Medicines tab) |
| US-10 | S7, S9, S12 |
| US-11 | S13, S14, S9 (Messages tab) |
| US-12 | S16 |
| US-13 | S17, S2 |
| US-14 | S18, S19 |
| US-15 | S20, S21, S22 |
| US-16 | S23 |

## Navigation map

Start: S1 Login (single entry; after logout the back stack is cleared). After login the app opens the user's first **allowed** page (home below). The menu is built from the page-access config (`Basic`): pages switched off for a role or user simply do not appear. If a hidden page is still opened (deep link) S2 "No access" is shown. Settings and Log out cannot be switched off; Page Access cannot be turned off for Hospital Admin (no lock-out).

```
S1 Login
 |- Tenant Admin  (bottom bar, 2 items)   : Hospitals(S3 -> S4) | Settings(S23)
 |- Hospital Admin (navigation drawer)    : Dashboard(S12) | Patients(S7 -> S8, S9 -> S10,S11) | Staff(S5 -> S6)
 |                                          Messages(S13 -> S14) | Reviews(S17) | Page Access(S15) | Rules(S16)
 |                                          Analytics(S18) | Reports(S19) | All Resources(S20 -> S21 -> S22) | Settings(S23)
 |- Nurse / Surgeon (bottom bar, 5 items) : Dashboard(S12) | Patients(S7 -> S9 -> S10; Surgeon also S11)
 |                                          Messages(S13 -> S14) | Reviews(S17) | Settings(S23)
 '- Patient (bottom bar, 5 items)         : Today(S24) | Readings(S25) | Check-in(S26) | Medicines(S27) | Settings(S23)
```

Why these patterns:
- **Bottom navigation** for Tenant Admin, Nurse, Surgeon, Patient: 2 to 5 top-level pages, thumb-friendly, never more than 5.
- **Navigation drawer** for Hospital Admin: 10+ pages; a drawer holds them all. On medium width it becomes a navigation rail, on expanded a permanent drawer.
- If a bottom-bar role has pages hidden by page access, the bar shows fewer items (always at least Settings).
- Tapping the medicine notification (S28) deep-links to S27 Medicines.

## Screen specs

Common to all screens: `TopAppBar` (small, collapses on scroll), content respects status/navigation bar insets, minimum touch target 48 dp. Loading = skeleton or `CircularProgressIndicator` (demo data loads under 1 s, so loading is brief). Error = icon + message + "Try again" button. Success = `Snackbar`.

### S1 Login
- Layout: centred column, app logo (heart + pulse), title "PattaCare", `OutlinedTextField` Email, `OutlinedTextField` Password (show/hide icon), filled `Button` "Log in". Footer text: "Accounts are created by your hospital admin." No sign-up or forgot-password link.
- Actions: Log in; keyboard Done submits.
- States: loading = button shows progress, fields disabled. Empty = field errors "Enter your email" / "Enter your password". Error = `Card` (error container) "Email or password is incorrect" (same text for unknown or deactivated user). Success = role home opens, back stack cleared.

### S2 No access
- Layout: centred lock icon, "You don't have access to this page", body "Ask your hospital admin to turn it on.", `Button` "Go to home".
- States: static page. It is itself the error state of other pages. Loading none, empty n/a. Success = Go to home.

### S3 Hospitals (Tenant Admin)
- Layout: `LazyColumn` of cards: hospital name, admin name + email, status `AssistChip` (Active / Deactivated), overflow menu "Deactivate / Activate admin". `ExtendedFloatingActionButton` "Onboard hospital".
- States: loading skeleton rows; empty "No hospitals yet. Tap Onboard hospital."; error "Couldn't load hospitals" + Try again; success Snackbar "Admin deactivated" (with Undo).

### S4 Onboard Hospital + Admin
- Layout: `TopAppBar` with close; fields Hospital name, Admin full name, Admin email, Password (min 8, helper text), `Button` "Save".
- States: loading = Save shows progress; empty = required-field errors; error = "That email is already in use", "Password needs at least 8 characters"; success Snackbar "Hospital created", back to S3.

### S5 Staff
- Layout: `SearchBar`, `FilterChip`s All / Nurses / Surgeons, staff cards (name, role chip, email, active `Switch`). FAB "Add staff".
- States: loading skeleton; empty "No staff yet"; error + Try again; success Snackbar "Staff member saved / deactivated".

### S6 Add Staff
- Layout: `SingleChoiceSegmentedButtonRow` Nurse | Surgeon, Name, Email, Password, "Save".
- States: as S4 (duplicate email error, min 8 chars, success "Nurse added").

### S7 Patients
- Layout: `SearchBar`; patient cards: name, age/gender, latest reading summary, alert badge. Hospital Admin sees FAB "Add patient" (S8). Nurse/Surgeon see only patients on their care team. Tap opens S9.
- States: loading skeleton; empty (staff) "No patients assigned to you yet", (admin) "No patients yet. Add one."; error + Try again; success = list.

### S8 Add Patient / Edit care team
- Layout: Name, Birth date (`DatePicker`), Gender (`ExposedDropdownMenu`), Email, Password (create only); section "Care team": multi-select `FilterChip`s of nurses and of surgeons; "Save".
- States: loading progress; empty = required errors; error = duplicate email, "Choose at least one nurse or surgeon"; success Snackbar "Patient saved", care team change shows immediately in staff lists.

### S9 Patient detail
- Layout: `TopAppBar` with back, patient name + age; header row (alert badge, care-team avatars); scrollable `PrimaryTabRow` **Readings | Check-in | Medicines | Messages**.
  - Readings: latest-value `Card` per metric (SpO₂, HR, BP, Temp, Glucose, Weight) with warning icon if abnormal, and time; below, history list. FAB "Add reading" (S10).
  - Check-in: most recent response as a read-only answer list with date; chip "Today: Done / Pending".
  - Medicines: active prescriptions with times and today's dose status chips; button "Prescribe" (S11; Hospital Admin and Surgeon only).
  - Messages: thread preview and "Open thread" (S14).
- States: loading skeleton per tab; empty per tab ("No readings yet", "No check-ins yet", "No medicines prescribed", "No messages"); error + Try again; success Snackbar after add. Staff not on this care team get S2.

### S10 Add reading (modal bottom sheet)
- Layout: metric `ExposedDropdownMenu`, value field(s) (BP has systolic + diastolic), unit label, "Save".
- States: loading; empty = required; error = out-of-range ("SpO₂ must be 50–100"); success Snackbar "Reading saved", sheet closes; if a rule fires, second Snackbar "Alert created".

### S11 Prescribe medicine
- Layout: Medicine name, Dose (e.g. 500 mg), Times: `TimePicker` chips with "+ Add time", optional start/end date, "Save".
- States: loading; empty = required errors, at least one time; error generic + retry; success "Medicine prescribed, reminders set".

### S12 Dashboard
- Layout: 2x2 grid of stat `Card`s: My patients, Abnormal readings today, Check-ins done/pending, Missed doses today; below "Latest alerts" list (patient, metric, value, time); tap opens S9.
- States: loading skeleton cards; empty = counters show 0 and "No alerts today"; error + Try again; success = data.

### S13 Messages list
- Layout: thread rows (patient name, last message preview, time, unread dot), newest first.
- States: loading; empty "No messages yet. Open a patient to start a thread."; error + Try again; success.

### S14 Message thread
- Layout: `TopAppBar` with patient name; chat bubbles (sender name + role, time); bottom text field + Send `IconButton`.
- States: loading; empty "Start the conversation about this patient"; error = failed send with "Retry" on the bubble; success = message appears at once.

### S15 Page Access
- Layout: `SingleChoiceSegmentedButtonRow` "By role | By user"; `ExposedDropdownMenu` (a role, or a user); list of pages with a `Switch` per row; locked pages (Settings; Page Access for Hospital Admin) show a disabled switch with helper text. Per-user rows show "Uses role setting" or "Override" with a reset button.
- States: loading; empty n/a (pages always listed); error "Couldn't save, try again" (switch reverts); success Snackbar "Saved" (the affected user's menu updates at their next screen change).

### S16 Rule Engine
- Layout: rule cards "SpO₂ < 92, Nurse review" with `Switch` active; FAB "Add rule" opens a dialog: metric, operator (< or >), value, review role (Nurse/Surgeon).
- States: loading; empty "No rules. Add your first rule."; error validation (number required); success "Rule saved".

### S17 Reviews
- Layout: `FilterChip`s Open / Done; review cards: patient, what (reading or check-in), time, severity; "Mark reviewed" button. Done items show reviewer name + time.
- States: loading; empty "Nothing to review"; error + Try again; success Snackbar "Reviewed", item moves to Done. A nurse never sees surgeon items; opening another role's item directly gives S2.

### S18 Analytics
- Layout: row of 4 total cards (patients, staff, readings, alerts); bar chart "Readings per day (7 days)"; line chart "Medication adherence % (7 days)"; a text summary under each chart.
- States: loading; empty "Not enough data yet"; error + Try again; success.

### S19 Reports
- Layout: description card, `FilterChip` date range (7 / 30 days), `Button` "Create CSV and share".
- States: loading = progress while building; empty "No patients to report"; error "Couldn't create the report"; success = Android share sheet opens and Snackbar "Report ready".

### S20 All Resources
- Layout: list of FHIR resource types with count badge (Patient 4, Observation 120, ...).
- States: loading; empty "No resources"; error + Try again; success.

### S21 Resource list
- Layout: items (id + short label) of the chosen type; search by id.
- States: loading; empty "No items of this type"; error + Try again; success.

### S22 Resource JSON
- Layout: `TopAppBar` with type/id; monospace, scrollable, selectable JSON in a `Card`; no edit controls; copy `IconButton`.
- States: loading; empty n/a; error "Resource not found"; success Snackbar "Copied".

### S23 Settings
- Layout: profile card (name, role, hospital name), Theme `SingleChoiceSegmentedButtonRow` System | Light | Dark, About (app name, version 1.0), `OutlinedButton` "Log out" (confirm dialog).
- States: loading profile skeleton; empty hospital shows "-" for Tenant Admin; error "Couldn't load profile"; success Snackbar "Theme changed". Log out goes to S1.

### S24 Today (Patient home)
- Layout: greeting; 3 cards: "Device readings" (last readings + "Connect device"), "Daily check-in" (Pending / Done chip + "Fill in"), "Next medicine" (name, time, Taken / Skip). Banner when notifications are off (S29).
- States: loading skeleton; empty "Nothing scheduled today"; error + Try again; success after actions.

### S25 My Readings / Connect device
- Layout: device cards (Pulse oximeter, BP cuff, Thermometer, Glucometer, Scale) each with a "Connect" `FilledTonalButton`; tapping shows "Connecting..." for about 2 s then a result `Card` ("SpO₂ 97 %") with "Save". Section "Enter manually" (metric, value, Save). Below, history grouped by day.
- States: loading = "Connecting to device..." progress; empty "No readings yet, connect a device"; error = out-of-range message ("SpO₂ must be 50–100"); success Snackbar "Reading saved" (if abnormal: "Your care team has been notified").

### S26 Daily Check-in
- Layout: scrolling form: Pain 0–10 `Slider` with value; Fever? Yes/No (`SegmentedButton`); Wound looks OK? Yes/No; Slept well? Yes/No; Mood Good/Okay/Bad; Notes (optional `OutlinedTextField`); "Submit".
- States: loading; empty = unanswered required questions highlighted with "Please answer: Fever, Mood"; error = save failed + retry; success = confirmation "Check-in done, thank you" and today's card shows Done. If already done today: read-only answers with Done chip.

### S27 My Medicines
- Layout: "Today" section: dose cards (medicine, dose, time) with status chip **Due / Taken / Skipped / Missed**; Due doses have "Taken" and "Skip" buttons. "My schedule" section lists all prescriptions with times. Banner when notifications are denied (S29). A dose with no answer 60 minutes after its time becomes "Missed" (error colour).
- States: loading; empty "No medicines prescribed"; error + Try again; success Snackbar "Marked as taken".

### S28 Medicine reminder notification
- System notification (channel "Medicine reminders", high importance): title "Time for medicine", text "Metformin 500 mg, 09:00", monochrome small icon, two actions **Taken** and **Skip**; tapping the body opens S27. Actions work when the app is closed. After an action the notification is dismissed. Reminders are rescheduled after reboot.
- States: shown (success); action failed = notification stays with text "Couldn't save, open the app".

### S29 Notification permission explanation
- On first patient login (Android 13+): rationale `AlertDialog` "Allow reminders? PattaCare uses notifications only to remind you to take your medicine." with "Allow" (system prompt) and "Not now". If denied: persistent `Card` banner on S24 and S27: "Reminders are off. You will still see today's doses here. [Turn on in Settings]" (opens the Android app notification settings). Today's doses stay fully usable in the app.

## Theme

Seed colour **#0F766E** (teal). Calm, clinical, readable. Dynamic colour is optional; the fixed scheme below is the default.

| Role | Light | Dark |
| --- | --- | --- |
| primary | #0F766E | #5ED4C8 |
| onPrimary | #FFFFFF | #00201D |
| secondary | #3B6A8F | #A6CBEE |
| tertiary (warm accent, "Due") | #8A5A00 | #FFB950 |
| surface | #F6FAF9 | #0F1514 |
| onSurface | #171D1C | #DEE4E2 |
| error | #BA1A1A | #FFB4AB |
| errorContainer | #FFDAD6 | #93000A |

Semantic use: abnormal reading = error colour + warning icon + word "High/Low" (never colour alone); Done/Taken = primary; Missed = error; Due = tertiary.

Type scale (Material 3 defaults, sp): displaySmall 36, headlineMedium 28, titleLarge 22, titleMedium 16, bodyLarge 16, bodyMedium 14, labelLarge 14. Reading values use headlineMedium for large, glanceable numbers. Font: system default.

Shapes: small 8 dp (chips, fields), medium 12 dp (cards), large 16 dp (sheets), extra-large 28 dp (FAB, dialogs), full (pill) for buttons.

## Adaptive layouts

- Compact (under 600 dp): single pane, bottom bar (or modal drawer for Hospital Admin).
- Medium (600–839 dp): navigation rail replaces the bottom bar; Hospital Admin drawer becomes a rail.
- Expanded (840 dp and up): permanent navigation drawer for Hospital Admin, rail for others.
- **List-detail (600 dp and up)**: Patients (S7) left, Patient detail (S9) right; Messages (S13) left, thread (S14) right; All Resources (S20/S21) left, JSON (S22) right; Staff (S5) left, edit form right; Reviews (S17) left, patient detail right. On a phone each detail is its own screen.
- Forms (S1, S4, S6, S8, S26) are centred with max width 560 dp on large screens. Dashboard grid goes from 2 to 4 columns.
- Orientation is never locked; landscape keeps single pane with scrolling content; state survives rotation.

## Accessibility

- Touch targets at least 48 x 48 dp; 8 dp spacing between actions.
- Contrast at least 4.5:1 for text and 3:1 for icons and borders in both themes.
- Every icon and image has a `contentDescription` (for example "Show password", "Connect pulse oximeter", "Alert: SpO₂ low"); decorative icons are marked as such.
- Abnormal and missed states are never colour alone: icon + text.
- Font scaling up to 200 % without clipping; no fixed-height text boxes.
- Charts have a text summary; sliders announce their value; form errors are announced and tied to their fields.
- Screen-reader order follows visual order; notification actions are labelled "Taken" and "Skip".
- Dark mode follows the system; Settings can override.

## App identity

- Name: **PattaCare** (launcher label and top bar). Package `com.pattacare.app`.
- Adaptive launcher icon: solid teal #0F766E background; foreground white rounded heart containing a small pulse (ECG) line, inside the 66 dp safe zone.
- Monochrome (themed) icon: the same heart + pulse as a single-colour silhouette on transparent background.
- Notification small icon: monochrome pill / heart-pulse glyph.
- Tone: calm, short, friendly sentences; no medical advice text.

## Text wireframes

```
S1 Login                    S12 Dashboard (Nurse)        S9 Patient detail
+-----------------------+   +-----------------------+   +-----------------------+
|        (heart)        |   | Dashboard             |   | <  Ravi K., 64, M   (!)|
|      PattaCare        |   | +--------+ +--------+ |   | Readings|Check-in|Med.. |
| Email    [          ] |   | |Patients| |Abnormal| |   | SpO2  91%  (!) 10:02  |
| Password [        (o)] |   | |   12   | | 3  (!) | |   | HR    88       10:02  |
| [      Log in       ] |   | +--------+ +--------+ |   | BP    132/85   09:40  |
| Accounts are created  |   | |Check-in| | Missed | |   | Temp  36.8     08:10  |
| by your hospital admin|   | | 8/12   | |  2     | |   |              [+ Add]  |
+-----------------------+   | +--------+ +--------+ |   +-----------------------+
                            | Latest alerts         |
                            | Ravi K.  SpO2 91%     |
                            |[Pat][Dash][Msg][Rev][Set]|
                            +-----------------------+

S24 Patient Today           S25 Connect device           S26 Daily check-in
+-----------------------+   +-----------------------+   +-----------------------+
| Good morning, Asha    |   | Readings              |   | Daily check-in        |
| [Reminders are off  >]|   | [Pulse oximeter][Conn]|   | Pain (0-10)  o----- 3 |
| Readings              |   | [BP cuff       ][Conn]|   | Fever?   [Yes][ No ]  |
|  SpO2 97%  [Connect]  |   | [Thermometer   ][Conn]|   | Wound OK? [Yes][ No ] |
| Check-in  [Pending]   |   | [Glucometer    ][Conn]|   | Slept well? [Yes][No] |
|  [ Fill in ]          |   | [Scale         ][Conn]|   | Mood [Good][Okay][Bad]|
| Next medicine 09:00   |   | Enter manually  [...] |   | Notes [            ]  |
|  [Taken]  [Skip]      |   | History ...           |   | [      Submit       ] |
|[Today][Read][Chk][Med][Set]|[Today][Read][Chk][Med][Set]|                      |
+-----------------------+   +-----------------------+   +-----------------------+

S27 My Medicines            S28 Notification             S15 Page Access
+-----------------------+   +-----------------------+   +-----------------------+
| Medicines             |   | (pill) PattaCare  now |   | Page access           |
| Today                 |   | Time for medicine     |   | [By role] [By user]   |
| Metformin 500mg 09:00 |   | Metformin 500 mg 09:00|   | Role: [Nurse      v]  |
|  [Due] [Taken][Skip]  |   | [ Taken ]  [ Skip ]   |   | Patients     [on ]    |
| Aspirin 75mg 21:00    |   +-----------------------+   | Dashboard    [on ]    |
|  [Taken]              |                               | Messages     [on ]    |
| My schedule ...       |   S2 No access                | Analytics    [off]    |
+-----------------------+   | (lock) No access      |   | Settings (locked) [on]|
                            | [ Go to home ]        |   +-----------------------+
                            +-----------------------+

Hospital Admin (expanded: permanent drawer)          Tablet list-detail (Patients)
+-------------+-----------------------+              +----------+------------------+
| PattaCare   | Patients              |              | Ravi K.  | Ravi K., 64, M   |
| Dashboard   |  ...                  |              | Asha P.  | Readings|Check-in|
| Patients *  |                       |              | Meena S. | SpO2 91% (!)     |
| Staff       |                       |              |          | HR 88            |
| Page Access |                       |              +----------+------------------+
| Rules ...   |                       |
+-------------+-----------------------+
```

## For beginners

- A **screen** is one page of the app; the **navigation map** shows how a user moves between pages, and each role only sees its own menu.
- **Material 3** is Google's design kit (colours, buttons, cards), so PattaCare looks like a normal modern Android app.
- Each screen plans four situations: **loading**, **empty** (nothing yet), **error** (something failed) and **success**, so the user is never left with a blank page.
- The patient's three main jobs (device readings, daily check-in, medicine reminders) get the simplest, biggest buttons.
- Colours are checked for contrast and never carry meaning alone, so the app stays readable in light or dark mode and on phones or tablets.
