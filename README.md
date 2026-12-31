# PaperFin 1.2.5

PaperFin saves notes and checklists on your device, works offline, and requests zero Android permissions. Requires Android 8.0 or later.

[Download the signed 1.2.3 APK](https://github.com/nemesis720/paperfin/releases/download/1.2.3/PaperFin-1.2.3.apk) · [GitHub release](https://github.com/nemesis720/paperfin/releases/tag/1.2.3) · [SHA-256 checksum](SHA256SUMS)

## 1.2.5 · Clipboard editing (source available, signed update pending)

Select a saved link or any other text and tap **Copy**. Use **Cut** to move a selection or **Paste** to insert plain text. The same actions work through keyboard commands, including PaperMoth’s editing controls. **Select all**, **Undo** and **Redo** remain available where applicable. Read-only notes allow copying but block cutting and pasting.

The earlier 1.2.4 patch enabled paste only. Version 1.2.5 includes that fix, so you can go straight from 1.2.3 to 1.2.5 once the signed update is available.

## 1.2.3 · Separate installation

**PaperFin 1.2.3 installs separately from 1.2.2.** It uses a new Android package (`app.paperfin.android`) and signing certificate. The installer and launcher now show **PaperFin**, with refreshed fish icons in all eight colors.

Your new notebook starts empty. Your older notes stay in the [previous app](https://github.com/nemesis720/paperfin/releases/tag/1.2.2). **Keep that app installed and do not clear its data.** Copy any notes you want to keep into the new app manually. There is no automatic migration or recovery service.

## Release notes for 1.2.2

- Changing an accent or theme refreshes the Notes screen in place. The app waits until you leave the notes list to switch the launcher icon. It cancels the switch if you immediately return. If you leave while editing a note, the icon change waits until you next leave the list.
- The empty notebook now draws its fish at the display's pixel resolution. The header and launcher still use the selected accent.
- On Android 11 and later, **Settings → Last app exit** shows the reason and time of the most recent PaperFin process exit recorded by Android. Check that the time matches what you saw. Closing a screen may leave no process exit record. PaperFin requests this information only when you open the panel. It stores no diagnostic history and sends nothing.

The developer tested v1.2.2 manually for stability. If you experience an unexpected close, check **Settings → Last app exit** on Android 11 or later and compare the recorded time with the time the app closed.

## Accent colors

Open **Settings → Accent color** and tap a swatch. Choose Orange (default), Coral, Rose, Lavender, Blue, Teal, Mint or Silver. The setting is saved locally. Tabs, action buttons, pinned indicators and checklist controls use the new accent. Individual note colors stay as you set them. The fish in the Notes header, empty notebook and Android launcher follows the accent. Silver restores the pearly white fish. The launcher label is **PaperFin**. Some launchers refresh slowly or require adding the home screen shortcut again. Android system settings may show the default orange icon.

To check an icon change, choose Teal, return to the notes list, then go to the home screen. Give the launcher a moment to refresh. Switch back to Orange to restore the original accent.

## App previews

<table>
  <tr>
    <th>Welcome</th>
    <th>Notes</th>
    <th>Editor</th>
  </tr>
  <tr>
    <td><img src="screenshots/welcome-dark.webp" alt="PaperFin welcome screen in dark mode with a teal fish" width="205" height="418"></td>
    <td><img src="screenshots/notes-dark.webp" alt="PaperFin notes list with colored notes and a checklist" width="205" height="418"></td>
    <td><img src="screenshots/editor-dark.webp" alt="PaperFin editor showing a saved sample note" width="205" height="418"></td>
  </tr>
</table>

Dark-mode app previews with the Teal accent and sample notes. PaperFin requests secure windows to prevent ordinary screenshots and screen recording.

| Empty notebook in 1.2.1 | Empty notebook in 1.2.2 |
| --- | --- |
| ![Original fish](screenshots/fish-v1.2.1.png) | ![Sharper fish](screenshots/fish-v1.2.2.png) |

Both fish were rendered from the app's Android drawing code at the same density using the Coral accent.

## Using the notebook

Tap **New note** or the checklist icon. Pin notes, search by title or body, and choose a color. Notes save while you write. Wait for **Saved** before closing. Deleted notes remain in the bin until restored or permanently deleted. Settings includes theme, accent color, text size and sorting.

## Isolation and limits

- The installed package is `app.paperfin.offline`. Its manifest requests no permissions. There is no network client, WebView, external link handler, analytics library or remote font.
- SQLite and preferences use app-private storage. Android backups and device transfer are excluded in the manifest and extraction rules. There is no file picker, shared storage or share button. The editor rejects drag and drop.
- Copy and Cut put selected text on the Android clipboard, where other apps or your keyboard may be able to read it. PaperFin keeps no separate clipboard history. Paste inserts plain text.
- Only the launcher aliases are exported. The enabled alias opens the private Notes screen. It opens the private editor using an explicit internal intent. There are no services, receivers or content providers.
- The app requests secure windows, disables autofill and content capture for its view hierarchy where supported, and asks keyboards to avoid personalized learning. The system keyboard, accessibility services and OS remain outside this app’s control. A keyboard can see what you type. Use a trusted offline keyboard for sensitive notes.
- There is no separate database encryption or app password. Anyone who can open the app can read the notes.

## Build and verify

Open the source in Android Studio with Android SDK 35 and JDK 17 or 21. The Gradle wrapper may download build tooling on the development computer. Run `gradlew.bat :app:assembleDebug` on Windows or `./gradlew :app:assembleDebug` on Linux/macOS for a separate debug install.

For a personal signed build on Linux or macOS, install Android build tools 35.0.0, set ANDROID_HOME and run `./build-with-sdk.sh`. Keep the generated key under ~/.paperfin-android and its password privately for updates. The published APK uses a separate signing key that is excluded from this repository. Android requires the matching key to update an installed app.

With Android build tools on PATH, check the supplied APK from the project root.

```sh
sha256sum -c SHA256SUMS
apksigner verify --verbose releases/PaperFin-1.2.3.apk
aapt2 dump permissions releases/PaperFin-1.2.3.apk
```

The permissions output should contain only the package name. The published APK passed signature verification (v2 and v3), the manifest check and 20,009 local note model assertions. For 1.2.2, five Robolectric tests also ran against the Android 15 framework, covering appearance updates, launcher switching, navigation, draft recovery, and rapid checklist edits. Run them with `./gradlew :app:testDebugUnitTest` or `gradlew.bat :app:testDebugUnitTest`. The test dependencies are excluded from the release APK.

## Acknowledgement

I used ChatGPT 6.3 Astra Max and Codex for coding and debugging this application. I performed the manual testing, and ChatGPT ran additional automated checks.

## Credits

DM Sans is bundled under the SIL Open Font License in app/src/main/assets/DM-Sans-LICENSE.txt.
