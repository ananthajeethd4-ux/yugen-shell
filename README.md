# YŪGEN Shell — Graphite (v0.5)
A minimal Android launcher with a graphite-and-sage interface and REVAAA voice commands. This is an updated source build, not a tested or signed release APK.

## Build on Mac (Apple Silicon)
1. Install Android Studio (https://developer.android.com/studio).
2. In Android Studio SDK Manager install Android SDK Platform 35, Build-Tools 34.0.0, and Platform-Tools. Accept SDK licenses.
3. Install Java 17 with Homebrew if needed:
   ```bash
   brew install --cask temurin@17
   /usr/libexec/java_home -V
   ```
4. Clone this repository (or extract the source ZIP). In Terminal:
   ```bash
   git clone https://github.com/ananthajeethd4-ux/yugen-shell.git
   cd yugen-shell
   chmod +x build-mac.sh
   ./build-mac.sh
   ```
   Uses Android Gradle Plugin 8.7.3, Gradle 8.9 and compile SDK 35; target SDK 34 intentionally keeps conventional system bar behavior for this local prototype. Minimum Android 12 (API 31).
   The script downloads Gradle from the official distribution service and checks its SHA-256 checksum before extracting. Android Studio can also open the folder and build it.
5. Enable Developer options and USB debugging on the phone, connect USB, accept the USB authorization prompt, and run:
   ```bash
   ~/Library/Android/sdk/platform-tools/adb devices
   ~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
6. Open YŪGEN Shell. Choose Quick settings > Choose default home app, select YŪGEN Shell. To revert, use the same system default-home settings and select Nothing Launcher. No root is required.
7. The debug signing key is intended for development. Do not distribute the debug APK as a secure release. Reinstalling with a different signing key can require uninstalling the old app and loses local vault data.

## Features implemented in source
- Original minimal abstract graphite wallpaper and custom hand-drawn minimal home icons.
- Clock, date, real battery percentage, app drawer with search, installed-app launching.
- Swipe down on the home screen for the custom Control Deck, up for applications, right for the command console, left for the Control Deck. The status bar still belongs to Android.
- Native Android settings shortcuts (not unauthorized direct network toggles); media-volume and launcher-only brightness sliders.
- Command interpreter and local focus countdown, mode label. Focus has no alarm or app blocking yet; modes do not rearrange apps yet.
- Recall password-gated private notes workspace, local encrypted persistence, explicit Save and automatic lock when leaving.

## Commands
| Command | Action |
|---|---|
| help | List commands |
| status | Battery, mode and focus |
| apps | App drawer |
| open GitHub | Launch by exact app label; ambiguous queries open search |
| find calendar | Search installed apps |
| mode study / build / founder | Change mode label |
| focus 25 | Start countdown (1–180 min) |
| focus stop | Cancel countdown |
| quick | Control Deck |
| voice / assistant | Voice command assistant |
| recall | Open separately password-gated memories |
| home | Return home |
| clear | Clear terminal |

## Recall workflow / security
Run `recall`. First use creates an empty encrypted vault with a password you choose (minimum 12 characters, confirmation required). Subsequent use requires the password; a wrong one does not decrypt the notes. Enter memories directly after unlocking. Tap Save encrypted memories, then return to the launcher. Unsaved edits are discarded when backgrounding or leaving the workspace. The app has no Internet permission and does not import ChatGPT memories or chats.

Stored content uses AES-256-GCM authenticated encryption, a random 16-byte salt, PBKDF2-HMAC-SHA256 with 600,000 iterations and a fresh random 12-byte nonce on each save. An authenticated versioned header includes the salt and nonce. Password is not saved or accepted as a terminal command. A separate non-exported Activity disables screenshots/recents via FLAG_SECURE, and clears its visible editor and key byte array when paused. The Android keyboard and OS can still see input while unlocked; use a trusted keyboard, a strong unique passphrase and an updated, non-rooted phone. Java/UI memory cannot be guaranteed erased. No backups or network sync; no recovery if forgotten, deleted, uninstalled or cleared. This is a prototype, not independently security-audited; do not rely on it for irreplaceable or high-risk secrets yet.

## Testing status
Host verification: Java syntax parser, manifest/resource XML parsing; pure Java cryptographic round trip, unique nonce, correct salt, wrong password rejection and tamper rejection passed. No Android SDK on the development host: Android compilation, installation, visual rendering, lifecycle behavior and permission behavior remain to be tested on your device. Run Android Studio lint and device checks before relying on Recall.

Manual acceptance checks:
1. Install, activate HOME role, press Home and confirm the app appears.
2. Open apps, search and launch; reopen Home. Check empty search.
3. Use quick settings links and volume/brightness sliders.
4. Type recall, create a long unique password, enter a non-sensitive test note and save.
5. Lock, type recall, enter wrong password: no notes visible. Enter correct password: saved test note returns.
6. While unlocked press Home, return to recall: password required again. Repeat with screen lock.
7. Try a screenshot while unlocked; Android should block it. Verify regular launcher still functions.
8. Force-stop and reopen; recall should restore only after correct password.
9. Switch back to Nothing Launcher without uninstalling YŪGEN.

To run the crypto test on a full JDK:
```bash
mkdir -p /tmp/revaaa-tests
javac -d /tmp/revaaa-tests app/src/main/java/dev/revaaa/shell/VaultCrypto.java tests/VaultCryptoTest.java
java -cp /tmp/revaaa-tests dev.revaaa.shell.VaultCryptoTest
```

## Not yet implemented
Live animated wallpaper, general-purpose generative AI, system-wide quick-setting replacement, custom icons for every installed app, a secure Android work profile or hiding other apps. The private workspace is for locally stored notes, not a claim to retrieve external AI memories.

## V0.2 upgrade (keep your existing Recall data)
Do not uninstall the original V0.1 APK or clear its storage. Copy this project to a new folder, build it with the same Mac user/debug signing key, and install using adb install -r. Package ID is unchanged and versionCode increased to 2. Recall source and encryption format have not changed. If adb reports a signing mismatch, stop rather than uninstalling; data would be lost.

### Control Deck
Swipe downward starting inside the YŪGEN home screen, not from the system status bar. Swipe up to open apps. The Control Deck is an animated, minimal graphite control panel with live battery percentage and available RAM, custom line glyphs, media volume, launcher brightness, focus timer, network/display/power/DND links and permissions. Because ordinary launchers cannot replace privileged Android SystemUI, swiping from the actual status bar or in other apps continues to use Nothing OS. Brightness affects only the launcher; network and other restricted controls open the corresponding Android settings.

### Voice assistant
Select REVAAA on the main screen or in the Control Deck, or type voice. Tap to speak; Android asks for microphone permission on first use. After permission is granted, tap again. Recognition uses the Android on-device recognizer only; if missing or unavailable, type instead. The assistant stops on backgrounding or after a 15-second timeout. Transcript is displayed for review; tap Run confirmed command. Optional speech replies use an installed offline TTS voice, if available. Local intent parsing supports time/date, battery, focus timer, mode labels, launching/searching installed apps, Control Deck and Recall navigation. It is NOT a general-purpose language model; unrestricted shell commands, automatic camera access, password reading and online responses are not implemented. No Internet or CAMERA permission has been added. Direct camera shortcut/command and recognized camera applications ask for confirmation before launching the external camera; other apps manage their own permissions. The assistant never reads Recall contents.

### New acceptance checks
- Swipe down starting inside home and observe custom deck; open Android shade from the actual status bar.
- Check battery, RAM, brightness and volume against Android settings.
- Deny microphone permission and verify typed commands still work.
- Grant microphone permission, tap again, speak and review result; confirm status and focus commands.
- Leave while listening and verify the microphone indicator goes away; verify no camera permission is present.
- Open camera from a shortcut, the terminal and voice: reject confirmation, then try again and accept.
- Open Recall after updating: confirm a saved non-sensitive test note decrypts with the original password.
- Source syntax, XML, voice intent unit checks and existing cryptography unit checks passed on host. Android build/runtime and voice engine availability remain unverified here.

## V0.3 — Expanded Control Deck
This release adds a distinct glass-style control centre with 2 wide connectivity cards, 20 compact tiles, 2 sliders, active-player media keys, battery, RAM, terminal and power-menu guidance. Swipe down starting within the launcher home (not the system status bar); scroll the deck to see the entire panel. Choose Edit for 4 accent palettes, blur and glass opacity.

Direct controls (where Android/device allows): media volume and previous/play-pause/next media key events, launcher brightness, local focus timer, ringer mode (sound/vibrate), and flashlight (after explicit confirmation, only CameraManager.setTorchMode, no camera permission or camera opening). Android system brightness and auto rotation request optional WRITE_SETTINGS special access; system brightness sets manual brightness only if user adjusts the slider after granting access. DND requests optional notification-policy access, not notification-reading permissions. Verify statuses after returning to the panel.

Android settings shortcuts: Wi-Fi, Bluetooth, mobile data, airplane mode, hotspot, location, battery saver, eye comfort, dark mode, NFC, casting. Availability depends on Nothing OS; tiles without a reliably available status use neutral styling. Wi-Fi/mobile data highlights indicate the active network transport, not their switch positions. Restricted system actions (Quick Share, screen recording, screenshots and power menu) display how to use the native Android controls, not fake toggles. YŪGEN cannot replace SystemUI across apps or intercept the status-bar shade without privileged system integration. It never captures your screen or requests camera, storage, contacts or notification-reading permissions. Microphone permissions remain as before.

Upgrade with adb install -r using the same signing key, never uninstall if you wish to retain Recall. Package and encrypted format unchanged; versionCode 3. Test network/settings shortcuts, optional permission denial/grant, rotation, DND, flashlight, player controls, gestures, text/voice and existing Recall with a non-sensitive test note. Source syntax, XML, voice intent and crypto tests passed; APK build/runtime visual inspection not available on this host.

## V0.4 — System-shell experience
- First launch offers Android's default Home role dialog. Select YŪGEN explicitly. If you declined, tap Activate as default home, or type os. Other Home-capable apps remain installed and enabled; only one app is default Home. Their icons are optionally filtered from YŪGEN's app drawer when YŪGEN is default.
- YŪGEN's HOME activity is marked excludeFromRecents, same as Recall. Android's own recent-task overview and controls for other apps are protected SystemUI and remain unaffected; an old task thumbnail may need to be dismissed once after updating. The launcher does not force-stop other apps or disable Nothing Launcher.
- Immersive Home/Control Deck hides only the status bar on YŪGEN's own windows, preserving navigation. Swipe down inside Home opens the deck; an actual screen-edge swipe can still reveal Android's native controls. Turn immersive mode off in os if preferred.
- Type os for system preferences; type lockscreen for a preview and lock-screen artwork options. Apply only after explicit confirmation. Android's WallpaperManager changes FLAG_LOCK or FLAG_SYSTEM|FLAG_LOCK; this replaces the selected wallpaper. No credentials are collected, no overlay lock screen is installed, no keyguard is dismissed or bypassed. The preview clock is illustrative; actual lock clock, emergency call, camera shortcut, biometrics and PIN are owned by Nothing OS. If you want to change the actual system lock-screen style, use Nothing OS display/lock-screen customization.
- Package ID and vault files/crypto unchanged, versionCode 4. Use the same debug signing key and adb install -r; never uninstall to update. The Home role may require explicit re-selection after updating.
- Tests: syntax, XML and crypto/voice unit tests; device behavior still needs verification. Verify Home gesture returns to YŪGEN, Recents omits YŪGEN itself, real shade can still be opened, edge swipes are safe, wallpaper applies only after consent, Android lock authentication still works, and saved Recall test note decrypts.

## V0.5 — YŪGEN rebrand
- Graphite surfaces, restrained sage accent, abstract wallpaper, refreshed Y mark, thin-line shortcuts, clean typography, and neutral shell prompt. The voice command assistant remains REVAAA.
- Application ID, namespace, vault files and crypto are retained for upgrade compatibility; versionCode 5. Use the same signing key and install with adb install -r. Never uninstall if you want to retain existing Recall data. Existing system wallpaper changes only if you explicitly apply the new artwork.
- This is a launcher, not a custom ROM. Native notification shade, recents and secure keyguard remain Android-controlled. Voice commands are not a general-purpose generative AI.
- V0.5: XML and shell-script syntax checks passed. A JDK and Android SDK are unavailable on this host, so Java tests, compilation, emulator rendering, and device verification have not been rerun for this revision. The V0.4 tests described above are historical.
