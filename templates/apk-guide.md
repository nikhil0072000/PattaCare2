# {{App Name}} — Install and Test Guide

*Written by Wong for version {{versionName}} ({{date}}). No technical knowledge needed.*

## 1. What this app does
{{Two plain sentences.}}

## 2. Features in this build

| # | Feature | Where to find it | Status |
| --- | --- | --- | --- |
| {{F1}} | {{feature}} | {{screen}} | {{Working / Partial / Known issue}} |

## 3. Before you install
- **File:** `{{file name}}` — {{size}} MB
- **Checksum (SHA-256):** `{{sha256}}` — optional: proves the file wasn't damaged while copying.
- **Needs:** Android {{version}} or newer (minSdk {{minSdk}}).
- **Build type:** {{debug / release}}. A debug build is for testing only — uninstall it before installing a Play Store version of the same app.

## 4. Install on a phone (no computer needed)
1. Copy the APK to your phone — Google Drive, a USB cable, WhatsApp to yourself, or email.
2. On the phone, open the **Files** app (or tap the download notification) and tap the APK.
3. If Android says installing is blocked, tap **Settings** and turn on **Allow from this source**, then press Back.
   (On most phones: Settings → Apps → Special app access → Install unknown apps.)
4. Tap **Install**. If **Play Protect** warns the app is unknown, tap **More details → Install anyway**. This is expected for a test build made by your own team.
5. Tap **Open**.
6. For safety, turn **Allow from this source** off again afterwards.

## 5. Install with a computer (adb)
1. On the phone: Settings → About phone → tap **Build number** 7 times to unlock Developer options.
2. Settings → System → Developer options → turn on **USB debugging**.
3. Connect the phone by USB and tap **Allow** on the phone.
4. On the computer, in the folder with the APK, run:
   `adb install -r {{file name}}`
5. You should see `Success`. The app now appears in the app drawer.

**On an emulator:** start it from Android Studio → Device Manager, then drag the APK file onto the emulator window.

## 6. Manual test checklist
Tick Pass or Fail for each row. Write anything odd in Notes.

| ID | Steps | Expected result | Pass / Fail | Notes |
| --- | --- | --- | --- | --- |
| {{T1}} | {{tap-by-tap steps}} | {{what you should see}} | | |

**Standard checks (always do these):**

| ID | Steps | Expected result | Pass / Fail | Notes |
| --- | --- | --- | --- | --- |
| S1 | Open the app for the first time | Opens within a few seconds, no crash | | |
| S2 | When a permission is asked, tap **Allow** | Feature works | | |
| S3 | Reinstall, and this time tap **Don't allow** | App explains why it needs it and does not crash | | |
| S4 | Press the Back button on every screen | Goes to the previous screen; leaves the app from the first screen | | |
| S5 | Turn on Dark theme (Settings → Display) | All text is readable | | |
| S6 | Set Font size to the largest (Settings → Display) | Text is not cut off; buttons still work | | |
| S7 | Rotate the phone on each screen | Layout adjusts; nothing you typed is lost | | |
| S8 | Close the app fully (swipe it away) and reopen | Your saved data is still there | | |
| S9 | Turn on Airplane mode and use the app | Works offline, or shows a clear "no internet" message | | |

## 7. Known issues
{{Open medium/low bugs in plain words, or "None known."}}

## 8. Troubleshooting

| Problem | What to do |
| --- | --- |
| "App not installed" | Uninstall any older version of this app, then try again |
| "There was a problem parsing the package" | The file is incomplete — copy it again. Also check your Android version is {{version}} or newer |
| Install button is greyed out or blocked | Allow "Install unknown apps" for the app you opened the APK from (step 4.3) |
| Phone says the developer isn't verified | Use the computer method (section 5, `adb install`), which still works for test builds |
| App closes as soon as it opens | Note the time and what you did, and report it (section 10) |

## 9. Technical details
- Package name: `{{package}}`
- Version: {{versionName}} (code {{versionCode}})
- minSdk {{minSdk}} · targetSdk {{targetSdk}}
- Built: {{date}} with `{{build command}}`
- Signed with: {{debug key / release keystore}}

## 10. How to report a bug
Send: what happened, the steps you took, what you expected, your phone model and Android version, and a screenshot if you can.

---
**Note on installing outside the Play Store:** Google is rolling out developer verification for apps installed on certified Android phones. It started on 30 September 2026 in Brazil, Indonesia, Singapore and Thailand and is planned worldwide in 2027. If your phone blocks the install because the developer isn't verified, use the computer method in section 5.
