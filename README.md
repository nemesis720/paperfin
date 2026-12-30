# Paperfin 1.0

Paperfin is a small, ad-free Android notebook for Android 8.0 and newer. It uses the platform's native text editor, SQLite and the Android document picker. There are no runtime dependencies, network permissions, analytics, accounts, embedded browsers or remote fonts.

## Using Paperfin

- Tap **New note** to write. You can leave the title empty. Paperfin then uses your first line as the heading.
- Use the list button to start a checklist. Press Enter for the next item and tap a box to toggle it. The toolbar switches between text and checklist mode without inserting characters into your note.
- The editor saves changes after a brief typing pause and when you leave. The check mark saves and closes the note. Wait for **Saved** before forcibly stopping the app.
- The toolbar has undo, redo, a checklist switch and six color options. Use the pin button to put a note at the top.
- Search checks titles and bodies in the selected tab. Select **All notes** to search every active note.
- Long-press a card for options, or open it and tap the three dots. Deleted notes remain in **Bin** until you restore or permanently delete them.
- **Settings** contains dark, light and system themes, editor text size, sort order, and backup controls.

## Where your data goes

The database lives in Paperfin's private app storage. Android cloud backup and automatic transfer are disabled in the app configuration. Uninstalling or clearing app storage deletes the database. Paperfin has no online recovery service and no separate app password or custom database encryption. Your keyboard and clipboard are controlled by Android and your selected input method.

Use **Settings → Export backup** before resetting the phone, uninstalling, or changing builds. The Android document picker lets you choose a local folder. Keep a copy on a separate device if needed. The JSON file is readable text and includes notes in the bin. Keep it private. A backup contains the notes, check marks, pin states, colors, timestamps and deletion states. It excludes preferences and undo history.

Use **Settings → Import backup** to merge a saved file. Unchanged notes with the same ID are skipped. Conflicting versions are kept as separate notes. A malformed file cancels the import. Manual backups represent the state at export time. A note permanently deleted later may reappear if you import an older backup.

The text limits per note are 1,024 UTF-16 code units in the title and 250,000 in the body. Over-limit edits are rejected with a message.

## Build from source

Open this directory in Android Studio with JDK 17 or 21 and Android SDK platform 35. Android Gradle Plugin 8.7.3 and the Gradle 8.9 wrapper are configured. Android Studio may need a connection to download build tools the first time. The app works offline after installation.

Build a debug APK for a separate installation with the following command. On Windows use the supplied gradlew.bat.

```sh
./gradlew :app:assembleDebug
```

The output is app/build/outputs/apk/debug/app-debug.apk. Its application ID ends in .debug so it has its own database.

### SDK-only build

On Linux or macOS with JDK 17 or 21, the Android SDK, build-tools 35.0.0, SDK platform 35 and zip already installed, the following command builds locally without Gradle downloads.

```sh
export ANDROID_HOME="$HOME/Android/Sdk"
./build-with-sdk.sh
```

The script creates a private signing key outside the project on the first run. Keep that key and its password for subsequent builds. The output is build/sdk/Paperfin.apk. The supplied source archive excludes the signing key for the prebuilt APK. Android requires the same signing identity for in-place updates. Export your notes before switching between builds with different signing keys.

## Checks

Run the plain Java model checks from the project root.

```sh
mkdir -p build/model
javac -encoding UTF-8 -d build/model app/src/main/java/app/paperfin/notes/Note.java tests/NoteTests.java
java -cp build/model app.paperfin.notes.NoteTests
```

Run the instrumentation checks on a disposable Android emulator using a separate debug installation.

```sh
./gradlew :app:installDebug :app:installDebugAndroidTest
adb shell am instrument -w app.paperfin.notes.debug.test/app.paperfin.notes.Integration
```

The tests exercise SQLite, Unicode, search, pinned and deleted notes, round-trip backup, malformed-file rollback, editor actions, autosave, reopening and immediate back navigation. The database checks use a rolled-back transaction and the editor creates a temporary note.

For the packaged build, use Android SDK build tools to verify the signature and inspect permissions.

```sh
apksigner verify --verbose Paperfin-1.0.apk
aapt dump permissions Paperfin-1.0.apk
```

Expected results are verified APK signatures and zero requested permissions.

## Credits

DM Sans is bundled under the SIL Open Font License. The license is in app/src/main/assets/DM-Sans-LICENSE.txt. All shapes and icons are local Android vector or Canvas drawings.
