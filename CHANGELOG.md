# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.3.1] - 2026-12-04

### Changed
- Application id, namespace and Kotlin packages are now `io.github.danielyatacoblas.fortin` in every module; Baseline Profile paths updated. Uninstall builds of 0.3.0 or earlier before installing this one.
- License and author: `danielyatacoblas`.
- README follows the portfolio standard: demo GIF and full captioned video, module table, repository tree, quick start, AI engines, costs, known limitations.

### Added
- `SECURITY.md` and `tools/record_demo.sh` to regenerate the demo video.

## [0.3.0] - 2026-12-04

### Added
- Loading skeletons on Home (balance card and latest movements) and Movements, instead of showing `S/ 0.00` while the vault opens.
- Error state on Home when the encrypted database can't be read.
- Export movements to CSV for spreadsheets (UTF-8 with BOM, RFC 4180), authorized with the hardware key, recorded in the audit log and guarded against CSV/formula injection. The dialog warns that the CSV is not encrypted.
- Accessibility: filter pills are a selectable group (TalkBack announces the selected one), movement rows are a single TalkBack stop with an action label, 48 dp minimum touch targets on pills.
- Compose UI tests for skeletons, merged rows and selected filters; unit tests for CSV escaping and formula neutralization.
- README: QR to the latest APK, demo GIF, business model proposal, branching strategy with the real history, road to Google Play with official sources. `docs/social-preview.png` for the repository card.

## [0.2.0] - 2026-12-04

### Added
- Appearance settings: **System**, **Light** or **Dark** theme, saved in DataStore and applied instantly.
- Optional **Material You** colors from the wallpaper on Android 12+ (the mesh card and tiles follow them too).
- Animated theme transition: every color cross-fades instead of flashing.
- System bars follow the app theme, not only the phone setting.
- `ContrastTest`: WCAG AA checks for every text/background token pair in both themes.
- `docs/themes.png`: light and dark screens side by side.

### Changed
- AA contrast tokens: violet `#7050F5`, success `#16804A`, warning `#9A5800`; a dark veil over the mesh keeps white text readable.

### Fixed
- Dark theme: titles outside a card ("Hola", "Ajustes", "Presupuestos") rendered black on the dark canvas.

## [0.1.0] - 2026-12-04

### Added

- Home screen with the month's spend on an animated mesh-gradient card, change vs last month,
  budgets with progress and latest movements.
- Fast entry with a custom numeric keypad and a live category suggestion (Gemini Nano on the
  device or a rules engine) that learns from user corrections.
- Movements list with filters by category and by who categorized each entry (Nano, rules, user).
- Insights: chat-style cards written on the device (Gemini Nano or templates, always tagged
  on-device), category and cumulative charts, monthly budgets.
- Security screen: animated shield, hardware certificate from key attestation parsed on the device,
  the user's keys (K_vault, K_action) and a signed, verified audit trail.
- Encrypted vault: Room + SQLCipher database whose key is wrapped by an AES-256 key generated in
  StrongBox or the TEE, biometric/PIN unlock, auto-lock (instant, 30 s, 1 min, 5 min), recovery
  code, encrypted backup and restore, and wipe. Every sensitive action is signed with a hardware
  key.
- Glance home-screen widget showing the month total only while the vault is open, with quick add.
- Demo mode with three months of realistic sample data kept only in memory, including attestation
  of a throwaway key on the Security screen.
- Design system module (`core:designsystem`) with brand tokens, Plus Jakarta Sans via downloadable
  fonts, light and dark themes and Compose animations.
- No `INTERNET` permission in the merged manifest; Android backup and device transfer disabled;
  `FLAG_SECURE` and recents screenshots disabled.
- Multi-module Gradle build with convention plugins, Hilt, MVI ViewModels, 109 JVM unit tests,
  10 instrumented tests, 3 Macrobenchmark tests, detekt (with ktlint rules), Android Lint and a CI
  workflow.
- Architecture decision records 0001 to 0007.

[Unreleased]: https://github.com/danielyatacoblas/fortin/compare/v0.3.1...HEAD
[0.3.1]: https://github.com/danielyatacoblas/fortin/compare/v0.3.0...v0.3.1
[0.3.0]: https://github.com/danielyatacoblas/fortin/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/danielyatacoblas/fortin/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/danielyatacoblas/fortin/releases/tag/v0.1.0
