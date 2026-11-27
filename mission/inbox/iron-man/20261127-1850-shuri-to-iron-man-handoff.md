---
from: shuri
to: iron-man
type: handoff
priority: normal
phase: 4
refs: [04-setup-report.md, 03-architecture.md, 02-design.md]
---
## Summary
The empty PattaCare Android project is in `app/` and builds. Package skeleton, theme, manifest and test wiring are ready for you to fill.

## Done
- Single module `:app`, namespace/applicationId `com.pattacare.app`, versionName 1.0 / versionCode 1, minSdk 26, targetSdk 36, compileSdk 37.
- AGP 9.5.3 (built-in Kotlin, do not add `org.jetbrains.kotlin.android`), Gradle 9.6.0, Kotlin 2.4.21, KSP 2.3.14. All versions in `app/gradle/libs.versions.toml`; test libs (Robolectric, HAPI test-only, Compose UI test, espresso) wired.
- Manifest: only POST_NOTIFICATIONS and RECEIVE_BOOT_COMPLETED, allowBackup=false, extraction rules. `PattaCareApp` (empty) and `MainActivity` (enableEdgeToEdge + placeholder) exist. Theme in `ui/theme` uses Wasp's colours.
- Folder skeleton from the architecture (`.gitkeep` files in empty packages), sample unit and instrumented tests, `.github/workflows/android.yml`.
- Wrapper gradlew present. `app/local.properties` points to the SDK (gitignored).

## Not done / risks
- **Compose BOM is 2026.09.00, not 2026.11.01**: the newer one needs compileSdk 37.1 (not installed). Do not bump the BOM without installing platform 37.1.
- Run Gradle with JAVA_HOME set to `C:\Program Files\Java\jdk-27.0.1.1` (works with Gradle 9.6 / AGP 9.5.3). Bytecode target is 17.
- No git repo exists yet; nothing committed. No device connected, so UI tests were not run.
- `PattaCareApp` must be extended (container, seeding, channel); the manifest already references it.

## Next agent should
1. Read `mission/03-architecture.md` and `02-design.md`, then run `cd app && ./gradlew assembleDebug` to confirm the baseline, then start with the `fhir/` model, `FhirStore` and `PasswordHasher`.

## Evidence
Command: `./gradlew assembleDebug` then `./gradlew testDebugUnitTest lint` (from `app/`)
Output: `BUILD SUCCESSFUL in 1m 52s` and `BUILD SUCCESSFUL in 1m 54s`; `python scripts/check_gate.py 4` printed `GATE 4: PASS`.

## For beginners
The workshop is ready: a tiny app that opens to a placeholder screen and compiles without errors. All the empty folders match the building plan, so each piece of code has a home. Iron Man now fills in the real features, one by one, and keeps checking that the build stays green.
