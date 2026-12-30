# PaperFin : Notes 1.1.2

A local Android notebook with no requested permissions. Android 8.0 or newer.

[Install the signed test APK](releases/PaperFin-Notes-1.1.2.apk) · [SHA-256 checksum](SHA256SUMS)

**Before writing anything important** — Install this update over v1.1 without uninstalling. Version 1.0 remains a separate installation with its own database. This edition has no import, export, sync or recovery service. Clearing its data or uninstalling it deletes the notes. The test signing key is excluded from the repository. Build with your own persistent key before using this edition for long-term storage or distributing updates.

## App previews

| Welcome | Notes | Editor |
| --- | --- | --- |
| ![Welcome](screenshots/welcome.png) | ![Notes](screenshots/notes.png) | ![Editor](screenshots/editor.png) |

Illustrative previews rendered from the original design with sample notes. The Offline edition requests secure windows to prevent ordinary screenshots and screen recording.

## Using the notebook

Tap **New note** or the checklist icon. Pin notes, search by title or body, and choose a color. Notes save while you write. Wait for **Saved** before closing. Deleted notes remain in the bin until restored or permanently deleted. Settings includes theme, text size and sorting.

## Isolation and limits

- The installed package is `app.paperfin.offline`. Its manifest requests no permissions. There is no network client, WebView, external link handler, analytics library or remote font.
- SQLite and preferences use app-private storage. Android backups and device transfer are excluded in the manifest and extraction rules. No file picker, shared storage, share button or clipboard command is included. The editor limits selection actions and rejects drag and drop.
- Only the launcher activity is exported. It opens the private editor using an explicit internal intent. There are no services, receivers or content providers.
- The app requests secure windows, disables autofill and content capture for its view hierarchy where supported, and asks keyboards to avoid personalized learning. The system keyboard, accessibility services and OS remain outside this app’s control. A keyboard can see what you type. Use a trusted offline keyboard for sensitive notes.
- There is no separate database encryption or app password. Anyone who can open the app can read the notes.

## Build and verify

Open the source in Android Studio with Android SDK 35 and JDK 17 or 21. The Gradle wrapper may download build tooling on the development computer. Run `gradlew.bat :app:assembleDebug` on Windows or `./gradlew :app:assembleDebug` on Linux/macOS for a separate debug install.

For a personal signed build on Linux or macOS, install Android build tools 35.0.0, set ANDROID_HOME and run `./build-with-sdk.sh`. Keep the generated key under ~/.paperfin-offline and its password privately for updates. The included test APK uses a different signing key. Android requires the matching key to update an installed app.

With Android build tools on PATH, check the supplied APK from the project root.

```sh
sha256sum -c SHA256SUMS
apksigner verify --verbose releases/PaperFin-Notes-1.1.2.apk
aapt2 dump permissions releases/PaperFin-Notes-1.1.2.apk
```

The permissions output should contain only the package name. The packaged test build passed signature verification (v2 and v3), the manifest check and 20,009 local note model assertions. The automated checks did not include on-device testing. Before relying on this build, test launch, editing, rotation, reopening, selection controls, screenshot blocking and bin recovery on a spare profile with sample data.

## Acknowledgement

I used ChatGPT 6.3 Astra Max and Codex for coding and debugging this application. I performed the manual testing, and ChatGPT ran additional automated checks.

## Credits

DM Sans is bundled under the SIL Open Font License in app/src/main/assets/DM-Sans-LICENSE.txt.
