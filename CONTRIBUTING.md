# Contributing to Glassline

Thank you for helping make Glassline better!

## Getting Started

1. Fork the repository and clone your fork.
2. Open the project in Android Studio (JDK 17, Android SDK 35).
3. Create a descriptive branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   ```

## Development & Code Quality

- Keep `:core:model` free of Android framework dependencies so models stay fast and portable.
- Keep Liquid Glass primitives inside `:core:glass` with safe API-level fallbacks down to API 26 (`minSdk = 26`).
- Do not introduce telemetry, analytics SDKs, or cloud dependencies.
- Run checks before opening a pull request:
  ```bash
  ./gradlew lintDebug testDebugUnitTest assembleDebug
  ```

## Pull Requests

- Fill out `.github/PULL_REQUEST_TEMPLATE.md`.
- Include before/after screenshots or screen recordings for UI changes.
- Add unit tests for new parsing, search, categorization, or cryptographic logic.
