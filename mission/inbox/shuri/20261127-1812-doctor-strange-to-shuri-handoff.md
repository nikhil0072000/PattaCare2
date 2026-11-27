---
from: doctor-strange
to: shuri
type: handoff
priority: normal
phase: 3
refs: [03-architecture.md, 02-design.md, 01-requirements.md]
---
## Summary
Architecture for PattaCare is done: native Kotlin + Jetpack Compose + Material 3, one `:app` module, offline FHIR R4 store in one Room table, AlarmManager reminders. Please create the empty project in `app/` exactly to these versions and prove it builds.

## Done
- `mission/03-architecture.md` with Stack, SDK levels, Package name, Libraries (exact versions), Layers and folders, Data model, Storage/background work, Navigation (S1–S29 routes), Security, 9 ADRs, For beginners.
- Key choices: AGP 9.5.3 (built-in Kotlin), Gradle 9.6.0, Kotlin 2.4.21, KSP 2.3.14, Compose BOM 2026.11.01, Room 2.8.5, Navigation Compose 2.10.2, kotlinx-serialization-json 1.13.0, DataStore 1.3.0, Robolectric 4.18.1, HAPI structures-r4 9.0.0 (test only).
- FHIR model = hand-written kotlinx.serialization classes (ADR-2); no Hilt, no FHIR engine, no chart library.

## Not done / risks
- `check_env.py` reports **JDK not found on PATH** — set `JAVA_HOME` to Android Studio's bundled JBR (JDK 17+) before building.
- Only SDK platform 37 was reported as installed; compileSdk is **36** — install `platforms;android-36` (sdkmanager) or let Gradle download it.
- AGP 9 has built-in Kotlin: do NOT apply `org.jetbrains.kotlin.android`; apply `org.jetbrains.kotlin.plugin.compose` and `org.jetbrains.kotlin.plugin.serialization` at 2.4.21 and `com.google.devtools.ksp` 2.3.14. If KSP + built-in Kotlin fails, escalate to me (fallback = swap AGP to the latest 8.x line with the classic Kotlin plugin) rather than improvising.
- Versions are newer than many online samples; follow the versions table, not tutorials.

## Next agent should
1. Create `app/` as an Android project: namespace/applicationId `com.pattacare.app`, versionName 1.0, versionCode 1, minSdk 26, targetSdk 36, compileSdk 36, JDK 17 toolchain, all versions in `gradle/libs.versions.toml` from the Libraries table.
2. Manifest: only `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`; no INTERNET; `allowBackup=false` + data extraction rules; `MainActivity` with `enableEdgeToEdge()` and an empty Material 3 theme (seed #0F766E light/dark from 02-design).
3. Create the package skeleton from "Layers and folders" (empty files/placeholders are fine), one passing sample unit test, one sample instrumented test, and `.github/workflows/android.yml` (assembleDebug + testDebugUnitTest + lint; emulator job with `reactivecircus/android-emulator-runner@v2`, api-level 35, google_apis, x86_64).
4. Run `./gradlew assembleDebug testDebugUnitTest lint` from `app/` and paste the BUILD SUCCESSFUL lines into `mission/04-setup-report.md`.

## Evidence
Command: `python scripts/check_gate.py 3`
Output: `GATE 3: PASS`
Versions checked 2026-11-27 on developer.android.com (AGP release notes, AndroidX versions table, Compose BOM mapping), Maven Central and dl.google.com maven-metadata.

## For beginners
The architecture is the building plan: which tools and libraries we use, and where each piece of code lives. All health records are saved on the phone as standard FHIR text in one small database table. Medicine reminders use Android's built-in alarm service, so they ring even when the app is closed and are set again after a restart. Next, Shuri creates an empty project from this plan and proves it compiles.
