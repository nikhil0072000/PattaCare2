# 04 — Setup report: PattaCare

*Shuri · Phase 4 · 2026-11-27*

## Tool versions
| Tool | Version |
| --- | --- |
| JDK (running Gradle and the build) | Oracle JDK 27.0.1.1 (`C:\Program Files\Java\jdk-27.0.1.1`, JAVA_HOME set per command) |
| Gradle wrapper | 9.6.0 |
| Android Gradle Plugin | 9.5.3 (built-in Kotlin) |
| Kotlin plugins (compose, serialization) | 2.4.21 |
| KSP | 2.3.14 |
| Compose BOM | **2026.09.00** (architecture said 2026.11.01, see Deviations) |
| Android SDK | platform android-37.0, build-tools 36.0.0 |
| minSdk / targetSdk / compileSdk | 26 / 36 / 37 |

Java/Kotlin bytecode target is 17 (`compileOptions` + `kotlin.compilerOptions.jvmTarget`); no `jvmToolchain`, so no JDK download is needed. Gradle 9.6.0, AGP 9.5.3 and KSP 2.3.14 all ran fine on JDK 27.

## Deviations from the architecture
1. **Compose BOM 2026.09.00 instead of 2026.11.01.** BOM 2026.11.01 (Compose 1.13.0) fails `checkDebugAarMetadata`: it requires compileSdk 37.1 or later, and only `android-37.0` is installed. 2026.09.00 is the nearest older stable BOM that builds against 37.0. Material3 therefore comes from this BOM, not 1.5.0. To get 2026.11.01 later, install `platforms;android-37.1` and set compileSdk to 37.1.
2. The Gradle wrapper was generated with the official Gradle 9.6.0 distribution downloaded from services.gradle.org (no system Gradle was installed); the temporary copy was deleted.
3. `git init` / first commit in `app/` skipped: Nick Fury said not to commit, and `E:\PattaCare` is not a git repo yet.
4. Folder skeleton uses `.gitkeep` placeholders; `PattaCareApp` is an empty `Application` (the manifest references it).

## Files created (under `app/`)
`settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` (configuration cache on, AndroidX on), `gradle/libs.versions.toml` (all versions pinned), `gradlew`, `gradlew.bat`, `gradle/wrapper/*`, `.gitignore`, `local.properties` (gitignored, `sdk.dir`), and module `app/app/`: `build.gradle.kts`, `AndroidManifest.xml` (only `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`, no INTERNET, `allowBackup=false` plus data-extraction and backup rules), `PattaCareApp.kt`, `MainActivity.kt` (`enableEdgeToEdge()`, placeholder screen), `ui/theme/{Color,Theme,Type}.kt` (Wasp's light/dark colours, dynamic colour optional and off), adaptive launcher icon, the package skeleton from the architecture, `SampleUnitTest`, `SampleInstrumentedTest`. Also `.github/workflows/android.yml` (build + unit tests + lint; emulator job api 35 google_apis x86_64). Test libraries wired: JUnit, coroutines-test, Robolectric, androidx test core, HAPI FHIR (test only), Compose UI test, runner, rules, espresso. No keystore created.

## Commands run (from `app/`, with JAVA_HOME set to the JDK above)
`./gradlew assembleDebug`
```
> Task :app:packageDebug
> Task :app:assembleDebug
> Task :app:createDebugApkListingFileRedirect

BUILD SUCCESSFUL in 1m 52s
37 actionable tasks: 26 executed, 11 up-to-date
```
`./gradlew testDebugUnitTest lint`
```
> Task :app:lintDebug
> Task :app:lint
> Task :app:testDebugUnitTest

BUILD SUCCESSFUL in 1m 54s
41 actionable tasks: 21 executed, 20 up-to-date
```
(The first attempt with BOM 2026.11.01 failed with `checkDebugAarMetadata ... requires compileSdk 37.1`; fixed by the BOM change above.)

`python scripts/verify_apk.py app/app/build/outputs/apk/debug/app-debug.apk --package com.pattacare.app`
```
Package: com.pattacare.app | versionCode 1 | versionName 1.0
minSdk: 26 | targetSdk: 36
Install not verified: no device
```
APK: `app/app/build/outputs/apk/debug/app-debug.apk` (12.9 MB). Merged manifest permissions: only the two agreed ones plus the AndroidX-generated `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. A few AndroidX native libs are packaged; AGP 9.5 aligns them for 16 KB pages.

## Not done / risks
- Not installed on a device (none connected); `connectedDebugAndroidTest` not run.
- JDK 27 is newer than the CI JDK 17; keep bytecode at 17.
- Each build takes about 2 minutes on first runs; later ones are faster.

## For beginners
Shuri built the empty workshop: a small Android app that opens to a placeholder screen with the PattaCare colours. The build tool (Gradle) downloaded the libraries and produced an installable test file (a debug APK). One library bundle was too new for the Android kit on this PC, so a slightly older bundle was used; nothing visible changes. Next, Iron Man fills in the real screens and logic.
