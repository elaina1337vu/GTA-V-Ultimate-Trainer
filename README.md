# GTA V Ultimate Trainer — Starter Project

Starter Android Studio project for a floating overlay and Shizuku permission foundation.
Target game: `com.thegwchr.fuzzy` (Fuzzy Android 1.16.1).

## Included
- Kotlin + Jetpack Compose dashboard
- ARM64 ABI filter
- Shizuku API/provider declarations and basic availability check
- Android floating overlay service
- Module placeholders for Player, Vehicles, Skins, Weather, Teleport and OpenIV

## Build
1. Open this folder in Android Studio.
2. Use JDK 17 and allow Gradle sync.
3. Build > Build APK(s).
4. Install Shizuku separately, start its service, then grant this app permission.
5. Grant "Display over other apps" to enable the overlay.

## Important limitations
This is a starter scaffold, not a finished game trainer or OpenIV replacement.
Shizuku runs with shell/ADB or root identity depending on how it was started. ADB identity
does not have unrestricted access to private app data. The game adapter, validated game
hooks/mod-loader interface, RPF parser/editor, and actual gameplay actions are not implemented.
Do not write to game archives until a backup exists and the exact Fuzzy 1.16.1 file layout
has been inspected. The overlay buttons are UI placeholders.

The Shizuku API dependency version is pinned to 13.1.5; verify compatibility when upgrading.


## Vehicle Add-On Manager (new)
- Select the `dlcpacks` directory through Android's Storage Access Framework.
- Import ZIP packages containing `dlc.rpf`; path traversal entries are rejected and duplicate destination folders are not overwritten.
- Read an extracted `dlclist.xml`, detect DLC entries, add/remove entries for detected folders, and export a patched XML copy.
- The XML editor preserves the original document structure outside the `<Paths>` entries.

Important: the manager does not yet parse/write `update.rpf` itself. Extract `common/data/dlclist.xml` from the RPF with a compatible RPF tool, edit/export the XML copy, back up `update.rpf`, then replace the XML inside the archive. Android's SAF access to `Android/data` varies by device/OS; if the picker blocks that folder, the next integration step is a Shizuku-backed file provider.
