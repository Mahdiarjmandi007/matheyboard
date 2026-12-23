# MatheyBoard

A light, Gboard-style Android keyboard with a full math symbol panel — built for quick equations, notes and everyday typing.

**English (US) and فارسی only, on purpose.** No account, no ads, no tracking and no internet permission.

## Features

- **Gboard-style layout** — rounded keys, key previews, long-press alternate characters, shift and caps lock, a number row option, and a bottom row with comma, globe, space and enter.
- **Math panel** — the accent **Σ** button in the keyboard toolbar opens a categorised catalogue of several hundred symbols:
  - operators and comparisons
  - powers, roots and sub/superscripts
  - fractions
  - Greek letters
  - calculus and big operators
  - set theory and logic
  - arrows
  - geometry and angles
  - currencies
  - miscellaneous symbols
  - copy-ready LaTeX snippets
  - recently used symbols

  Tap a symbol to insert it. Long-press to copy it.
- **Switch real keyboards** — the globe key switches to the next active keyboard; long-press it to open the system keyboard picker (the same flow Gboard uses).
- **English + فارسی** — switch with the `EN / فا` toolbar chip or by long-pressing the spacebar. Persian digits, punctuation and ZWNJ (نیم‌فاصله) are supported.
- **Everyday typing extras** — swipe across the spacebar to move the cursor, double-space for a period, auto-capitalize sentences, and repeat-delete by holding backspace (long-press deletes a word).
- **Emoji panel** — recent emoji plus smileys, gestures, hearts, animals, food, travel, objects and symbols.
- **Clipboard history** — on-device clipboard history while the keyboard is visible. It is disabled in password fields. Long-press an item to remove it.
- **Themes** — light by default, optional dark or system theme, six accent colours and three keyboard heights.
- **Key feedback** — optional key sounds and haptics.
- **Lightweight** — View-based UI, no Compose, no background services, no network code.

## Install

1. Download the signed release APK from **GitHub Releases** (not the test APK from the Actions tab).
2. Install the APK on your phone (allow installation from your browser/file manager if prompted).
3. Open **MatheyBoard**.
4. Tap **Enable** → turn on **MatheyBoard** in the keyboard settings.
5. Go back and tap **Choose** → select **MatheyBoard**.
6. Tap the test field, then tap **Σ** in the keyboard toolbar.

To use it anywhere: open any text field, tap the keyboard switcher in the navigation bar (or the globe on another keyboard), and choose MatheyBoard.

> The GitHub Actions workflow uploads a **debug test build** (`com.matheyboard.keyboard.debug`) for CI only. It uses a dedicated debug-only signing key so test builds update cleanly over each other and can be installed side-by-side with the signed release APK from **Releases**.

## Build

Requirements:

- JDK 17
- Android SDK Platform 35
- Build-tools 35.0.1

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

For a signed release build, create a gitignored `keystore.properties` in the repository root:

```properties
storeFile=C:/path/to/matheyboard-release.jks
storePassword=…
keyAlias=matheyboard
keyPassword=…
```

Then run `./gradlew assembleRelease`. Without that file the release variant remains unsigned, which is suitable for CI checks but not for installing. Local release builds are signed with APK Signature Scheme v2 and v3 and are minified with R8.

A GitHub Actions workflow is included and uploads the debug **test** APK as a build artifact. It runs on pushes to `main` and can be started manually from the **Actions** tab. The workflow intentionally does not publish a release; signed releases are provided through GitHub Releases.

`settings.gradle.kts` prefers the Huawei and Aliyun mirrors before standard Google/Maven Central so the project also builds on networks where `dl.google.com` is unavailable. On an unrestricted network the standard repositories are used automatically if an artifact is missing from a mirror.

## How to use the math panel

Tap **Σ** in the toolbar. Pick a category with the glyph tabs at the top. Tap a symbol to insert it at the cursor; the math panel stays open so you can build a formula. Use **ABC** to return to letters. Recently used symbols appear under the clock tab. For LaTeX, switch to the **TeX** tab — commands are inserted as plain text.

## Security and Play Protect

MatheyBoard is distributed outside an app store. Google Play Protect and some OEM security scanners warn about **any** third-party keyboard installed this way, because a keyboard can see what you type. That warning cannot be fully removed by a signing option; only distribution through Google Play guarantees a clean install path.

The release APK is built as a non-debuggable release, is signed with the project's release key using APK Signature Scheme v2/v3, has no `INTERNET` permission, requests no dangerous permissions, and disables Android auto-backup. The release notes include a SHA-256 checksum.

If Play Protect shows a warning, check that the file came from this repository's **Releases** page, then choose **More details → Install anyway**. If you previously installed an older debug test APK built before the `.debug` package suffix was added, uninstall that old test build first so it does not conflict with the signed release certificate.

## Notes and deliberate limits

MatheyBoard focuses on being a fast, private, offline keyboard. It does not include cloud-dependent Gboard features such as glide typing, voice typing, GIF search, web search suggestions or Google account sync. It also does not ship a prediction engine; there is no network permission and no telemetry.

The keyboard is built from scratch with Android views and a custom `InputMethodService`. Gboard is a design reference only; no Google code or assets are used.

## Project layout

```
app/src/main/java/com/matheyboard/keyboard/
  MathKeyboardService.kt     InputMethodService lifecycle, text editing, clipboard
  KeyboardRootView.kt        toolbar, panels and theme wiring
  KeyboardView.kt            custom-drawn keys, hit testing and gestures
  KeyboardLayouts.kt         English, Persian, symbol and numeric layouts
  MathCatalog.kt             math symbol catalogue
  MathPanelView.kt           math panel UI
  EmojiCatalog.kt            emoji catalogue
  EmojiPanelView.kt          emoji panel UI
  ClipboardPanelView.kt      clipboard panel UI
  Prefs.kt                   small SharedPreferences store
  KeyboardTheme.kt           keyboard colour themes
  MainActivity.kt            onboarding and setup
  SettingsActivity.kt        keyboard settings
```

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.

Author: **Mahdi Arjmandi**
