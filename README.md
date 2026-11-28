# Glassline

[![CI](https://github.com/Kairo-xy/Glassline/actions/workflows/ci.yml/badge.svg)](https://github.com/Kairo-xy/Glassline/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Kairo-xy/Glassline?include_prereleases)](https://github.com/Kairo-xy/Glassline/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Android API](https://img.shields.io/badge/API-26%2B%20(Target%2035)-3DDC84.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF.svg)](https://kotlinlang.org)

**Glassline** is a native Android launcher built from scratch with **Kotlin** and **Jetpack Compose**, centered around a tactile **Liquid Glass** design system (`GlassCard` + `LiquidGlassSurface`).

---

## Core Features (v1.1.0)

- **Reusable `GlassCard` & Liquid Glass UI**:
  - `GlassCard` in `:core:glass` dynamically blurs and tints surfaces using the underlying wallpaper color palette (`WallpaperColors` + `Palette`), `RenderEffect` (Android 12+), and procedural layered scrims on Android 8.0–11 (API 26–30).
  - Hardware-accelerated **AGSL `RuntimeShader`** edge refraction + touch ripple distortion on Android 13+ (API 33+) with a caustic Canvas fallback on older Android versions.
  - Diagonal specular gradient borders, inner highlights, film-grain overlay, automatic light/dark switching based on wallpaper brightness or time of day, and a real-time **Intensity** slider in Settings.
- **Smart Auto-Categorized App Drawer**:
  - Automatic sorting into **Games, Social, Communication, Media, Internet, Tools, Work, Settings** (plus custom user-created categories), category filter bar, move-between-categories controls, and right-edge A–Z alphabet scroller rail.
- **Swipeable Quick Access Dock & Category Shortcut Row**:
  - Multi-page bottom dock designed for one-handed reach, with an optional row of instant category jump pills right above the search bar.
- **Unified Bottom Smart Search**:
  - Ergonomic bottom search bar with fuzzy matching across installed apps, contacts, upcoming calendar events, quick web actions, recursive-descent calculator, unit converter, and pinned quick actions.
- **Ambient Smart Home Page**:
  - Dedicated swipeable ambient page featuring a live clock (long-press for Mood Theme Picker), weather outlook, upcoming calendar events, recent & suggested apps strip, battery & storage rings, and quick toggles (Wi-Fi, Bluetooth, Flashlight).
- **Badges, Overrides, Hidden Apps & Icon Packs**:
  - Live notification badges via optional `NotificationListenerService`, recent-apps strip, hidden apps vault with optional SHA-256 PIN lock, ADW/Nova/Lawnchair `appfilter.xml` icon packs, adaptive icon masking, and per-app icon/label overrides.
- **Customizable Gestures**:
  - Swipe up for drawer, swipe down for notifications or search, double-tap to lock (Accessibility Service or Device Admin), two-finger tap, and per-gesture app/action assignment.
- **Backup, Restore & Zero-Cloud QR Pairing**:
  - Full JSON backup/restore of layout, categories, overrides, and settings, plus offline encrypted device-to-device QR pairing (**GZIP + PBKDF2-HMAC-SHA256 + AES-256-GCM** with explicit 6-digit PIN confirmation).

## Fun & Delight

- **Tactile Physics Feel**:
  - Gyroscope parallax icon drift, drag neighbor push-away repulsion, and spring squish-on-press bounce with calibrated haptics.
- **Glass Touch Ripples & Liquid Transitions**:
  - Touching `GlassCard` surfaces triggers an expanding liquid refraction ripple (AGSL on API 33+, radial caustic fallback on API 26–32), paired with full-screen liquid drawer sweeps and jelly-morph folder expansion.
- **One-Tap Theme Pack Carousel**:
  - Preview and apply curated palettes in Settings: **Frosted Ice**, **Aurora**, **Midnight Ink**, **Sunset Gel**, **Neon Crystal**, and **Soft Pearl**.
- **Focus Mode**:
  - One tap dims distracting apps on the home grid and presents a calm workspace.
- **Secret Extras**:
  - **Shake to shuffle** home layout (with instant Undo banner), **long-press the ambient clock** for a Mood Theme Picker, and tap the search bar **5 times** to launch the hidden **Glass Marble** mini-game.
- **Resizable Glass Widgets**:
  - Resize built-in glass widgets (Clock, Weather Horizon, Calendar Agenda, Media Pulse, Battery/Storage Rings) and embed real Android `AppWidgetHost` widgets.

## Accessibility & Performance

- Hoisted immutable state, `remember`/`derivedStateOf` optimizations, and a shipped **Baseline Profile** (`profileinstaller`) for smooth 60/120 Hz scrolling.
- Dedicated **Reduced Motion** toggle, high-contrast glass readability safeguards, and TalkBack semantic descriptions across icons, docks, cards, and sliders.

---

## Screenshots

| Home & Quick Access Dock | Ambient Smart Page | Liquid Category Drawer | Live Glass Studio |
| :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/home_placeholder.png) | ![Ambient](docs/screenshots/ambient_placeholder.png) | ![Drawer](docs/screenshots/drawer_placeholder.png) | ![Settings](docs/screenshots/settings_placeholder.png) |

| Unified Search & Quick Actions | Theme Pack Carousel | QR Encrypted Pairing | Glass Marble Mini-Game |
| :---: | :---: | :---: | :---: |
| ![Search](docs/screenshots/search_placeholder.png) | ![Themes](docs/screenshots/themes_placeholder.png) | ![Pairing](docs/screenshots/pairing_placeholder.png) | ![Marble](docs/screenshots/marble_placeholder.png) |

*(Add screenshots to `docs/screenshots/` before publishing your release.)*

---

## Build Instructions

### Prerequisites
- Android Studio Ladybug / Meerkat or newer
- JDK 17+
- Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 26`)

### Local Build

```bash
# Generate the Gradle wrapper JAR once if building from CLI without Android Studio:
gradle wrapper --gradle-version 8.10.2

# Run lint, unit tests, and build debug APK
./gradlew lintDebug testDebugUnitTest assembleDebug
```

The debug APK will be written to:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Release Signing Keystore & GitHub Actions Secrets

The `.github/workflows/release.yml` workflow builds a signed `.apk` and `.aab` whenever you push a tag matching `v*.*.*` (for example `v1.1.0`).

### 1. Create a Release Keystore

```bash
keytool -genkeypair -v \
  -keystore glassline-release.jks \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias glassline
```

Keep `glassline-release.jks` safe and **never commit it to git**.

### 2. Encode the Keystore as Base64

- **macOS**: `base64 -i glassline-release.jks | pbcopy`
- **Linux**: `base64 -w 0 glassline-release.jks`
- **Windows (PowerShell)**: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("glassline-release.jks"))`

### 3. Configure Repository Secrets

In GitHub: **Settings → Secrets and variables → Actions → New repository secret**, add:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded contents of `glassline-release.jks` |
| `KEYSTORE_PASSWORD` | Keystore password chosen during `keytool` |
| `KEY_ALIAS` | `glassline` (or the alias you specified) |
| `KEY_PASSWORD` | Key password for the alias |

### 4. Publish a Release

```bash
git tag v1.1.0
git push origin v1.1.0
```

---

## Inspirations & Credits

Glassline is an original, clean-room implementation inspired by ideas pioneered by these remarkable Android launchers:

- **[Smart Launcher](https://www.smartlauncher.net/)** — Auto-categorized app drawer, ergonomic bottom search placement, ambient smart page, and wallpaper-adaptive theming.
- **[Phi Launcher](https://github.com/philauncher)** — Minimal gesture-driven navigation and fluid spring transitions.
- **[Kvaesitso](https://github.com/MM2-0/Kvaesitso)** — Search-first unified search (apps, contacts, calendar, calculator, unit conversions) and customizable widget pages.
- **[Lawnchair](https://github.com/LawnchairLauncher/lawnchair)** — Icon pack `appfilter.xml` support, adaptive icon masking, hidden apps, and local backups.

---

## License

Released under the [MIT License](LICENSE).
