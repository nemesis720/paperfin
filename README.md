# PaperFin : Notes 1.2.2

A local Android notebook with no requested permissions. Android 8.0 or newer.

[Install the signed test APK](releases/PaperFin-Notes-1.2.2.apk) · [SHA-256 checksum](SHA256SUMS)

**Before writing anything important** — Install this test build over v1.1, v1.1.2, v1.2 or v1.2.1 without uninstalling. Version 1.0 remains a separate installation with its own database. This edition has no import, export, sync or recovery service. Clearing its data or uninstalling it deletes the notes. The test signing key is excluded from the repository. Build with your own persistent key before using this edition for long-term storage or distributing updates.

## What changed in 1.2.2

- Changing an accent or theme refreshes the Notes screen in place. The app waits until you leave the notes list to switch the launcher icon. It cancels the switch if you immediately return. If you leave while editing a note, the icon change waits until you next leave the list.
- The empty notebook now draws its fish at the display's pixel resolution. The header and launcher still use the selected accent.
- On Android 11 and later, **Settings → Last app exit** shows the reason and time of the most recent PaperFin process exit recorded by Android. Check that the time matches what you saw. Closing a screen may leave no process exit record. PaperFin requests this information only when you open the panel. It stores no diagnostic history and sends nothing.

The intermittent close reported on a phone could not be reproduced in simulation. This test build addresses interruptions during appearance changes. Please test it on your device with sample notes first.

## Accent colors

Open **Settings → Accent color** and tap a swatch. Choose Orange (default), Coral, Rose, Lavender, Blue, Teal, Mint or Silver. The setting is saved locally. Tabs, action buttons, pinned indicators and checklist controls use the new accent. Individual note colors stay as you set them. The fish in the Notes header, empty notebook and Android launcher follows the accent. Silver restores the pearly white fish. The launcher label remains **PaperFin : Notes**. Some launchers refresh slowly or require adding the home screen shortcut again. Android system settings may show the default orange icon.

To check an icon change, choose Teal, return to the notes list, then go to the home screen. Give the launcher a moment to refresh. Switch back to Orange to restore the original accent.

## App previews

| Welcome | Notes | Editor |
| --- | --- | --- |
| ![Welcome](screenshots/welcome.png) | ![Notes](screenshots/notes.png) | ![Editor](screenshots/editor.png) |

The welcome view was rendered from the app during an Android 15 simulation. The notes and editor previews are illustrations with sample notes. PaperFin requests secure windows to prevent ordinary screenshots and screen recording.

| Empty notebook in 1.2.1 | Empty notebook in 1.2.2 |
| --- | --- |
| ![Original fish](screenshots/fish-v1.2.1.png) | ![Sharper fish](screenshots/fish-v1.2.2.png) |

Both fish were rendered from the app's Android drawing code at the same density using the Coral accent.

## Using the notebook

Tap **New note** or the checklist icon. Pin notes, search by title or body, and choose a color. Notes save while you write. Wait for **Saved** before closing. Deleted notes remain in the bin until restored or permanently deleted. Settings includes theme, accent color, text size and sorting.

## Isolation and limits

- The installed package is `app.paperfin.offline`. Its manifest requests no permissions. There is no network client, WebView, external link handler, analytics library or remote font.
- SQLite and preferences use app-private storage. Android backups and device transfer are excluded in the manifest and extraction rules. No file picker, shared storage, share button or clipboard command is included. The editor limits selection actions and rejects drag and drop.
- Only the launcher aliases are exported. The enabled alias opens the private Notes screen. It opens the private editor using an explicit internal intent. There are no services, receivers or content providers.
- The app requests secure windows, disables autofill and content capture for its view hierarchy where supported, and asks keyboards to avoid personalized learning. The system keyboard, accessibility services and OS remain outside this app’s control. A keyboard can see what you type. Use a trusted offline keyboard for sensitive notes.
- There is no separate database encryption or app password. Anyone who can open the app can read the notes.

## Build and verify

Open the source in Android Studio with Android SDK 35 and JDK 17 or 21. The Gradle wrapper may download build tooling on the development computer. Run `gradlew.bat :app:assembleDebug` on Windows or `./gradlew :app:assembleDebug` on Linux/macOS for a separate debug install.

For a personal signed build on Linux or macOS, install Android build tools 35.0.0, set ANDROID_HOME and run `./build-with-sdk.sh`. Keep the generated key under ~/.paperfin-offline and its password privately for updates. The included test APK uses a different signing key. Android requires the matching key to update an installed app.

With Android build tools on PATH, check the supplied APK from the project root.

```sh
sha256sum -c SHA256SUMS
apksigner verify --verbose releases/PaperFin-Notes-1.2.2.apk
aapt2 dump permissions releases/PaperFin-Notes-1.2.2.apk
```

The permissions output should contain only the package name. The packaged test build passed signature verification (v2 and v3), the manifest check and 20,009 local note model assertions. Five Robolectric tests also ran against the Android 15 framework, covering appearance updates, launcher switching, navigation, draft recovery, and rapid checklist edits. Run them with `./gradlew :app:testDebugUnitTest` or `gradlew.bat :app:testDebugUnitTest`. The test dependencies are excluded from the release APK. The developer also tested v1.2.2 manually for stability. Before relying on this build, test launch, editing, rotation, reopening, selection controls, screenshot blocking and bin recovery on a spare profile with sample data.

## Acknowledgement

I used ChatGPT 6.3 Astra Max and Codex for coding and debugging this application. I performed the manual testing, and ChatGPT ran additional automated checks.

## Credits

DM Sans is bundled under the SIL Open Font License in app/src/main/assets/DM-Sans-LICENSE.txt.
