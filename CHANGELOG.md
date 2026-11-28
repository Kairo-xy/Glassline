# Changelog

All notable changes to **Glassline** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.0] - 2026-11-28

### Added
- **Reusable `GlassCard` composable** in `:core:glass` with wallpaper-palette-driven dynamic blurring (`RenderEffect` on Android 12+, layered wallpaper-tinted scrims on Android 8–11), interactive AGSL refraction touch ripples (with Canvas caustic fallback), specular rims, film grain, and TalkBack semantics.
- **Smart Launcher-style Core Upgrade**:
  - Auto-categorized drawer across Games, Social, Communication, Media, Internet, Tools, Work, Settings, and user-created custom categories with move-app reassignment.
  - Swipeable multi-page Quick Access Dock + optional category shortcut row above the bottom search pill.
  - Unified Smart Search expanded with upcoming calendar events, quick web actions, and pinned quick actions alongside apps, contacts, calculator, and unit converter.
  - Wallpaper-brightness and time-of-day automatic Light/Dark switching (`AUTO_WALLPAPER`, `AUTO_TIME`).
  - Ambient Smart Home Page featuring clock, weather horizon, calendar agenda, recent/suggested apps strip, battery & storage rings, and Wi-Fi / Bluetooth / Flashlight quick toggles.
  - Notification badges (`GlasslineNotificationListenerService`), hidden apps vault with optional salted SHA-256 PIN lock (`PinHasher`), per-app label & icon overrides, and customizable per-gesture actions.
- **Fun & Delight**:
  - Gyroscope parallax icon drift (`MotionSensorController`), drag neighbor push-away physics, squish-on-press bounce with haptics, liquid full-screen drawer sweeps, and jelly-morph folder expansion.
  - One-tap Theme Pack preview carousel: Frosted Ice, Aurora, Midnight Ink, Sunset Gel, Neon Crystal, and Soft Pearl.
  - Focus Mode toggle to dim distracting apps on the home grid.
  - Secret extras: shake-to-shuffle home layout (with Undo), long-press the ambient clock for a Mood Theme Picker, and a hidden **Glass Marble** mini-game unlocked by 5 taps on the search bar.
  - Resizable glass widgets (`Clock`, `Weather`, `Calendar`, `Media`, `Battery Rings`).
- **Quality & Performance**:
  - Android Baseline Profile (`app/src/main/baseline-prof.txt`) + `androidx.profileinstaller` for 60/120 Hz smoothness.
  - Reduced Motion accessibility toggle, contrast-safe glass surfaces, and grouped Live Glass Studio settings with real-time Intensity slider.

### Changed
- Bumped `versionCode` to `11000` and `versionName` to `"1.1.0"`.

## [1.0.0] - 2026-11-28

### Added
- Multi-module Kotlin + Jetpack Compose launcher architecture (`:app`, `:core:model`, `:core:glass`, `:core:data`).
- Liquid Glass design system with Android 12+ `RenderEffect` blur, Android 13+ AGSL refraction shader, specular borders, inner highlights, grain overlay, and API 26+ fallbacks.
- Wallpaper-sampled adaptive tinting, Frosted Light / Obsidian Glass / Follow System themes, and adjustable glass intensity.
- Paged home grid with long-press drag-and-drop cell move, automatic folder creation, morphing folders, and persistent Glass Dock.
- Smart auto-categorized app drawer with category filter chips, A–Z alphabet scroller rail, and bottom search bar.
- Unified search overlay for apps, contacts, recursive-descent calculator, and unit conversions.
- Dedicated glass widget page with Clock & Weather, System Pulse, editable Quick Notes, Next Alarm, and Android `AppWidgetHost` support.
- Icon pack (`appfilter.xml`) support, adaptive icon shape masking, hidden apps, gesture actions (double-tap lock, swipe down notifications), and JSON backup/restore.
- Offline encrypted QR layout/theme pairing (`PBKDF2-HMAC-SHA256` + `AES-256-GCM` + 6-digit user-confirmed PIN).
