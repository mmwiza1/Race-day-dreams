# Get started

[Showcase](../../SHOWCASE.md) · [Release and downloads](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development) · [Feedback](FEEDBACK.md)

## Android installation

**1 · Download** → **2 · Verify** → **3 · Install** → **4 · Restore permissions**

1. On Android 9 or later, use the [signed test APK](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-latest-test.apk). Avoid third-party mirrors. For an update, first save a complete backup somewhere private.
2. The signing key identifies compatible updates. A checksum lets you compare your file with the published bytes. Download the [matching checksum](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-latest-test.apk.sha256). On a computer run `sha256sum Race-Day-Dreams-latest-test.apk` or `Get-FileHash .\Race-Day-Dreams-latest-test.apk -Algorithm SHA256` in PowerShell. Compare the entire hash. A mismatch means stop, fetch both files from the same release and check again.
3. Open the APK. If prompted, allow **Install unknown apps** only for the browser or file manager opening it. Respect device management restrictions. Leave Play Protect enabled.
4. After installation, find **Install unknown apps** in Settings and turn off **Allow from this source** for that app. Open Race Day Dreams and choose your training preferences. Health permissions can wait.

## Common questions

**What does it cost?** Training works offline without adverts, subscriptions or an account. Downloads, optional Android updates and external services may need a connection.

**How do I update?** Use [Android updates](../ANDROID_UPDATES.md) or install the signed APK over the existing app. Check your history before discarding your backup.

**App not installed?** Check storage, Android version and whether the download finished. If Android reports a signature conflict, keep the existing app and data. Builds before 0.15 used a different key. Only after confirming a usable complete backup should you remove that old build, install the signed one and restore. For unexpected conflicts [ask for help](FEEDBACK.md).

**Can I install on iPhone?** These are [unsigned engineering files](../../SHOWCASE.md#iphone). Use the simulator on a Mac or provide your own signing. If widget signing fails, try the standard file. [Device testing notes](../../TEST_BUILD.md).

## Privacy and backups

**Where is my data?** Local records use device protection. The Android app excludes cloud backup and device transfer. Make a complete backup before changing phones. Exports are unencrypted. Choose a protected destination and check whether it syncs to a cloud service.

**Can I change health access?** Use Health Connect app permissions on Android or the Health app’s connected apps controls on iPhone. Allow only the data you want for history, trends or writing workouts. Revoke access there to stop future sharing. Check existing copies separately. [Privacy policy](../../PRIVACY.md).

**Missing health data?** Check the data exists in the source, the dates match and the right read permissions are enabled. A Samsung import issue is under investigation in the reviewed release. Send device and version details without health records.

**Can coaching diagnose a problem?** No. Check how you feel before accepting a suggestion. Stop if you experience pain and seek appropriate clinical advice.
