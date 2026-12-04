# Fortín — the expense tracker that never hands over your data

**Your money, your key, your phone.** A native Android expense tracker whose encryption key is born inside the phone's secure chip and never leaves it. No account, no cloud, no `INTERNET` permission.

[![CI](https://github.com/danielyatacoblas/fortin/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/danielyatacoblas/fortin/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/danielyatacoblas/fortin)](https://github.com/danielyatacoblas/fortin/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-black)](LICENSE)
![minSdk 30](https://img.shields.io/badge/minSdk-30-7050F5)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![No INTERNET permission](https://img.shields.io/badge/INTERNET%20permission-none-success)

<p align="center"><img src="docs/media/demo.gif" alt="30-second demo: onboarding, demo mode, home, movements and insights" width="300"></p>

▶ Full video with captions (2 min): [docs/media/demo.mp4](docs/media/demo.mp4) — tour, light/dark themes and CSV export, recorded on an Android 17 emulator in demo mode.

[![Download APK](https://img.shields.io/badge/Download-APK-0E0F1A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk)

<img src="docs/qr.png" alt="QR code for the latest fortin.apk" width="160">

Scan or tap: `https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk` always serves the newest release. Verify it with `SHA256SUMS.txt` from the same release.

![Fortín: spending overview, hardware certificate and on-device insights](docs/showcase.png)

> Resumen en español: [más abajo](#resumen-en-español) · [README.es.md](README.es.md)

## Purpose

Let anyone control their spending with the protection a banking app gives a card PIN — without trusting a server. As a portfolio piece, it shows senior Android engineering end to end: architecture, hardware security, on-device AI, testing, CI and releases.

## The problem

Budgeting apps usually want an account, a bank connection or at least a cloud sync. For a freelancer that means client payments, rent and personal spending sitting on somebody else's server — often monetized with analytics or ads. Many people simply don't track anything because of that.

## Who it's for

- **Freelancers and independent workers** who mix personal and work expenses and don't want them on a third-party server.
- **Privacy-conscious people** who want proof, not promises, of where their data lives.
- **Anyone on a modest phone**: AI features use Gemini Nano when available and a fast rules engine when not.

## The solution

| Promise | How Fortín keeps it |
|---|---|
| Your data stays on the phone | **No `INTERNET` permission** (checked in the merged manifest). No accounts, servers, analytics or ads. Android backup and device transfer are disabled. |
| Nobody can read the database file | Room + SQLCipher. The database key is wrapped by an AES-256 key generated inside **StrongBox/TEE**, non-exportable, that needs your fingerprint or PIN on every use. |
| You can verify it | The **Security** screen shows a hardware "certificate": key attestation parsed on the device (security level, OS patch, boot state, challenge), plus a signed audit log. |
| AI without the cloud | **Gemini Nano** categorizes and summarizes on the device; a rules engine takes over on phones without it. Every insight is tagged *on-device*. |
| You stay in control | Encrypted backup with your passphrase, CSV export for spreadsheets, recovery code, shake the phone to hide amounts. |

## Value proposition & business model *(proposal)*

**"Your data and your key never leave the chip."** Fortín competes on trust, not on features that need your data.

| Track | Idea (not validated yet) |
|---|---|
| Free core | Everything in this repo stays free and offline. |
| One-time "Pro" unlock | Multi-currency, PDF reports, receipt OCR with ML Kit, Wear OS tile. No subscription, no ads, no data sale. |
| B2B / white label | Credit unions, cooperatives or fintechs that need an offline, auditable spending tool for their members. |

Pricing, demand and Play billing rules still need validation.

## Features

Each one is in the repo and covered by tests or the demo video:

- **Encrypted vault** — Room + SQLCipher, key wrapped by K_vault in StrongBox/TEE (`core/security`, `core/data`).
- **Biometric unlock** — `BiometricPrompt` + `CryptoObject`, auto-lock (instant, 30 s, 1 min, 5 min), recovery code.
- **Security screen** — animated shield, attestation certificate, key chips, signed audit trail (`feature/hardware`).
- **Fast entry** — custom keypad, live category suggestion that learns from corrections (`feature/transactions`).
- **On-device insights** — Gemini Nano or templates, chat-style cards, Vico charts, budgets (`feature/insights`).
- **Backup and export** — encrypted backup/restore, CSV export guarded against formula injection (`feature/settings`).
- **Demo mode** — three months of sample data kept only in memory.
- **Themes** — light, dark, system, optional Material You, animated switch, WCAG AA contrast test.
- **Accessibility** — TalkBack-friendly rows and filters, loading skeletons instead of zero totals.
- **Glance widget** — month total only while the vault is open, quick add.

![Light and dark themes side by side](docs/themes.png)

## Architecture

```mermaid
flowchart LR
  subgraph UI["Feature modules (Compose, MVI ViewModels)"]
    F1[onboarding] & F2[transactions] & F3[insights] & F4[hardware] & F5[settings]
  end
  W[widget · Glance]
  APP[app · Navigation 3, auto-lock, FLAG_SECURE] --> UI
  UI --> DS[core:designsystem · tokens + components]
  UI --> SEC[core:security]
  UI --> AI[core:ai]
  UI --> DATA[core:data]
  SEC --> DATA
  AI --> DATA
  DATA --> DB[(Room 2.8 + SQLCipher)]
  SEC --> KS[Android Keystore]
  KS --> SB[StrongBox]
  KS --> TEE[TEE]
  SEC --> BIO[BiometricPrompt + CryptoObject]
  AI --> NANO[Gemini Nano · AICore]
  AI --> RULES[Rules + templates]
  DS & DATA & SEC & AI --> MODEL[core:model · pure Kotlin]
```

| Module | Folder | Responsibility |
|---|---|---|
| `:app` | `app/` | Entry point, Navigation 3, app gate (onboarding / locked / main), auto-lock, `FLAG_SECURE`, release signing |
| `:core:model` | `core/model/` | Pure Kotlin domain: `Money` in minor units, categories, transactions, CSV writer |
| `:core:data` | `core/data/` | Room + SQLCipher, repositories, encrypted backup, demo seed, DataStore settings |
| `:core:security` | `core/security/` | Keystore keys (StrongBox → TEE), vault state machine, `BiometricPrompt`, attestation parser, signed audit |
| `:core:ai` | `core/ai/` | `AiService`: learned rule → Gemini Nano → rules engine; prompt sanitizing, 200-case evaluation set |
| `:core:designsystem` | `core/designsystem/` | Tokens, themes, Plus Jakarta Sans, components (mesh card, tiles, shield, certificate, skeletons) |
| `:core:testing` | `core/testing/` | Fakes for keystore, authenticator, on-device model, storage and repositories |
| `:feature:*` | `feature/` | Screens + MVI ViewModels: onboarding, transactions, insights, hardware, settings |
| `:widget` | `widget/` | Glance home-screen widget |
| `:benchmark` | `benchmark/` | Macrobenchmark and Baseline Profile generator |

**Key decisions and why**

- **No `INTERNET` permission** — the strongest privacy promise is the one the OS enforces ([ADR 0002](docs/adr/0002-no-internet-permission.md)).
- **Room 2 + SQLCipher** — whole-database encryption with a raw key that never touches disk ([ADR 0001](docs/adr/0001-room2-sqlcipher.md)).
- **StrongBox → TEE key hierarchy** — keys can't be exported; StrongBox when present, TEE otherwise ([ADR 0006](docs/adr/0006-strongbox-tee-key-hierarchy.md)).
- **Attestation parsed on the device** — useful information for the user, honestly labelled "not proof" until a server verifies it ([ADR 0007](docs/adr/0007-on-device-key-attestation.md), [ADR 0003](docs/adr/0003-passkeys-and-attestation-server-v2.md)).
- **Gemini Nano with a rules fallback** — AI must work on every phone, not only flagships ([ADR 0005](docs/adr/0005-ai-engine-selection.md)).
- **No SMS reading** — Play policy and user trust ([ADR 0004](docs/adr/0004-no-sms.md)).

Practices: multi-module build with convention plugins (`build-logic`), version catalog, Hilt, UDF/MVI (`StateFlow` state, sealed intents, `Channel` effects), hardware and AI behind interfaces so logic runs on the JVM, detekt + ktlint + Android Lint with zero findings. Full write-up: [docs/architecture.md](docs/architecture.md).

## Repository structure

```text
app/            Android app: navigation, app gate, MainActivity, release signing, Baseline Profile
benchmark/      Macrobenchmark: cold start with/without profile, profile generator
build-logic/    Gradle convention plugins (application, library, compose, hilt, feature, jvm)
config/detekt/  detekt + ktlint rules
core/           model · data · security · ai · designsystem · testing
feature/        onboarding · transactions · insights · hardware · settings
widget/         Glance widget
docs/           architecture, ADRs, screenshots, themes, demo media, QR, social preview
tools/          scripts that build the showcase, theme and social images and record the demo
.github/        CI workflow, PR template, issue forms
```

## Quick start

Requirements: Android Studio with JDK 17+ (built with JDK 25), Android SDK platform 37, an Android 11+ device or emulator.

```bash
git clone https://github.com/danielyatacoblas/fortin.git
cd fortin
./gradlew :app:installDebug          # debug build on the connected device
./gradlew :app:assembleRelease       # R8 release; debug-signed unless you provide an upload key
```

No secrets or `.env` are needed, and running it costs $0. Release signing is optional: point `fortin.signingProperties` in `local.properties` (never committed) to a properties file with `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Without it the release uses the debug key.

## Usage

1. Install [`fortin.apk`](https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk) (or `adb install fortin.apk`).
2. Tap **"Probar con datos de ejemplo"** to explore three months of sample data kept only in memory — nothing is written to disk.
3. Or set a screen lock and tap **"Crear mi bóveda"**: write down the recovery code, then add expenses with **+ Gasto**.
4. Open **Seguridad** to see where your key lives and the signed audit trail; **Ajustes** for theme, auto-lock, backup and CSV export.

Marketing screenshots (debug builds only lift `FLAG_SECURE` with an explicit extra):

```bash
adb shell am start -n io.github.danielyatacoblas.fortin/.MainActivity --es fortin.showcase true
./tools/record_demo.sh            # records docs/media raw video with adb screenrecord
```

## On-device AI engines

| Engine | Where it runs | Status |
|---|---|---|
| Learned merchant rules | Encrypted DB | Live (emulator) and JVM tests |
| Gemini Nano (ML Kit GenAI Prompt API, AICore) | On the phone, no network | Implemented; JVM tests with fakes; live evaluation pending on a Pixel 9+ / Galaxy S25+ |
| Keyword rules + templates | On the phone | Live (emulator) and JVM tests — the fallback every phone gets |

There is no cloud LLM: the app has no network permission.

## Evaluation and results

| Metric | Value | Source |
|---|---|---|
| Rules engine accuracy, 200 hand-labelled Peruvian expenses | 90.5 % (hard tier 11/30 — the honest baseline Nano has to beat) | synthetic set, JVM, 2026-12-03 |
| Rules engine latency p50 / p95 | 49 µs / 159 µs | JVM, 2026-12-03 |
| Cold start, without / with Baseline Profile | 949 ms / 889 ms | Android 17 emulator, indicative |
| Release APK | ~13 MB, R8, native libs 16 KB-aligned | `zipalign -c -P 16`, 2026-12-04 |
| Gemini Nano accuracy and latency | pending | needs a supported phone |

Reproduce: `./gradlew :core:ai:testDebugUnitTest --tests "*EvaluationSetTest*"`; Nano: `./gradlew :core:ai:connectedDebugAndroidTest` on a supported phone.

## Tests and CI

| Suite | Count | Result |
|---|---:|---|
| JVM unit tests (`./gradlew test`) | **118** | all green — model, data (Robolectric + Room), security (vault, recovery, signed audit, DER/attestation parser), AI, ViewModels, CSV, WCAG contrast |
| Instrumented + Compose UI (`./gradlew connectedDebugAndroidTest`) | **13** | Android 17 emulator, 2026-12-04: 10 pass; 3 skipped by design (2 Keystore tests need a screen lock — they passed on 2026-12-03 with a PIN; Gemini Nano needs a supported phone) |
| Macrobenchmark (`:benchmark`) | 3 | cold start with/without Baseline Profile, profile generator |
| Static analysis (`./gradlew detekt lint`) | — | zero findings |

GitHub Actions ([ci.yml](.github/workflows/ci.yml)) runs detekt, Android Lint, unit tests and `assembleDebug` on every pull request and on `develop`, `staging` and `main`.

## Costs

Running Fortín costs **$0**: no servers, no API keys, no paid services. Publishing on Google Play has a one-time cost — see below.

## Road to Google Play

Checked against official Google pages on **2026-12-04**. Anything not confirmed by an official page is marked **[unverified]**.

| Requirement | What it means for Fortín | Cost | Source |
|---|---|---|---|
| Developer account | Personal account, identity verification, verify an Android device in the Play Console app | **US$25, one-time** | [answer/6112435](https://support.google.com/googleplay/android-developer/answer/6112435) |
| Closed test before production | Personal accounts created after 13 Nov 2023: **12+ testers opted in for 14+ continuous days** | Free | [answer/14151465](https://support.google.com/googleplay/android-developer/answer/14151465) |
| Target API | New apps and updates must target **API 36** since 31 Aug 2026 — Fortín targets 36 ✅ | Free | [target-sdk](https://developer.android.com/google/play/requirements/target-sdk) |
| Android App Bundle | Upload an **AAB** (`bundleRelease`), not the APK | Free | [app-bundle](https://developer.android.com/guide/app-bundle) |
| Play App Signing | Google keeps the app signing key; Fortín's upload key already lives outside the repo ✅ | Free | [app-signing](https://developer.android.com/studio/publish/app-signing) |
| 16 KB page size | Required for updates from 1 Feb 2027; SQLCipher's native libs pass `zipalign -c -P 16` ✅ | Free | [page-sizes](https://developer.android.com/guide/practices/page-sizes) |
| Privacy policy | Public HTML URL (not a PDF), linked in Play Console **and** inside the app — still missing | Hosting | [answer/10144311](https://support.google.com/googleplay/android-developer/answer/10144311) |
| Data safety form | Mandatory even when nothing is collected. Data processed only on the device is not "collected", so Fortín can declare **no data collected or shared** | Free | [answer/10787469](https://support.google.com/googleplay/android-developer/answer/10787469) |
| Financial features declaration | Mandatory for every app. No loans, banking, payments or trading; the likely answer is "My app doesn't provide any financial features" **[unverified: no official page names expense trackers]** | Free | [answer/13849271](https://support.google.com/googleplay/android-developer/answer/13849271) |
| Content rating, target audience, ads, app access | IARC questionnaire; adults only; "no ads"; "no login" | Free **[unverified: IARC cost not stated]** | [answer/9898843](https://support.google.com/googleplay/android-developer/answer/9898843) · [answer/9859455](https://support.google.com/googleplay/android-developer/answer/9859455) |
| Android developer verification | Applies to the sideloaded APK on certified devices (from 30 Sep 2026 in Brazil, Indonesia, Singapore and Thailand; global in 2027) | No fee stated for Play developers | [developer-verification](https://developer.android.com/developer-verification) |

**Still to do:** Play account, privacy policy page + in-app link, AAB build, closed test with 12 testers for 14 days, store listing.

## Security and privacy

No data leaves the phone: there is no network permission, no analytics and no crash reporting. Report vulnerabilities as described in [SECURITY.md](SECURITY.md).

```mermaid
sequenceDiagram
  participant U as User
  participant BP as BiometricPrompt
  participant KS as Keystore (StrongBox/TEE)
  participant V as VaultManager
  participant DB as SQLCipher DB
  V->>KS: Cipher(K_vault, DECRYPT, iv)
  V->>BP: authenticate(CryptoObject(cipher))
  U->>BP: fingerprint / PIN
  BP-->>V: authorized cipher
  V->>V: DEK = cipher.doFinal(wrapped DEK)
  V->>DB: open with x'DEK'
  Note over V,DB: the DEK lives in memory only while unlocked; lock() zeroes it
```

- **K_vault**: AES-256-GCM, StrongBox → TEE fallback, auth on every use, invalidated by new biometrics. Wraps the DEK.
- **DEK**: 256 random bits, the SQLCipher key, memory only.
- **K_action**: EC P-256 with attestation; signs every sensitive action into the audit log.
- **K_recovery**: PBKDF2-HMAC-SHA256 (600k) of a 120-bit recovery code; wraps a second copy of the DEK.

| Threat | Defense |
|---|---|
| Lost or stolen phone | Vault opens only with biometrics/credential; auto-lock when leaving the app |
| File extraction (root, ADB backup) | Whole DB encrypted; DEK wrapped by a non-exportable key; backups and device transfer excluded |
| A third party adds their fingerprint | Vault key invalidated (when biometrics existed at creation); only the recovery code restores access |
| Malware driving the UI | Sensitive actions need a fresh `CryptoObject` signature, not just "the app is open" |
| Screenshots / recents | `FLAG_SECURE`, recents screenshot disabled (only debug builds can lift it, explicitly) |
| Prompt injection via merchant names | Text sanitized and truncated; the model's answer must match a closed list of category ids |
| CSV injection in spreadsheets | Cells starting with `=`, `+`, `-`, `@` are neutralized; the export warns that the CSV is not encrypted |
| Out of scope | Rooted device with code execution during an open session; physical attacks on the chip |

## Branching strategy

Git flow with a pull request for every change. `main` and `staging` are protected: a PR is required and CI must pass.

| Branch | Purpose | Merges into |
|---|---|---|
| `main` | What users download. Every merge is tagged `vX.Y.Z` and published as a GitHub Release. | — |
| `staging` | Release candidate: the build that gets tested before `main`. | `main` |
| `develop` | Integration of finished work. | `staging` |
| `feature/*`, `perf/*`, `chore/*`, `docs/*` | One change each, kept on the remote as a record. | `develop` |
| `hotfix/*` | Urgent fix cut from `main`. | `main`, then `staging` and `develop` |

Real history of this repository:

```mermaid
%%{init: {"gitGraph": {"mainBranchName": "main", "rotateCommitLabel": true}} }%%
gitGraph
   commit id: "Bootstrap Gradle build"
   branch develop
   checkout main
   branch staging
   checkout develop
   branch feature/domain-model
   commit id: "Money, categories, entities"
   checkout develop
   merge feature/domain-model
   branch feature/encrypted-storage
   commit id: "Room + SQLCipher"
   checkout develop
   merge feature/encrypted-storage
   branch feature/designsystem
   commit id: "Tokens, theme, components"
   checkout develop
   merge feature/designsystem
   branch feature/strongbox-keys
   commit id: "K_vault in StrongBox/TEE"
   checkout develop
   merge feature/strongbox-keys
   branch feature/key-attestation
   commit id: "DER attestation parser"
   checkout develop
   merge feature/key-attestation
   branch feature/biometric-crypto
   commit id: "BiometricPrompt + CryptoObject"
   checkout develop
   merge feature/biometric-crypto
   branch feature/rules-fallback
   commit id: "Rules engine + AiService"
   checkout develop
   merge feature/rules-fallback
   branch feature/gemini-nano-insights
   commit id: "Gemini Nano + Insights"
   checkout develop
   merge feature/gemini-nano-insights
   branch chore/test-fixtures
   commit id: "Fakes in core:testing"
   checkout develop
   merge chore/test-fixtures
   branch feature/vault-onboarding
   commit id: "Onboarding + lock screen"
   checkout develop
   merge feature/vault-onboarding
   branch feature/transactions
   commit id: "Home, movements, keypad"
   checkout develop
   merge feature/transactions
   branch feature/hardware-proof
   commit id: "Security screen"
   checkout develop
   merge feature/hardware-proof
   branch feature/settings-backup
   commit id: "Settings, backup, wipe"
   checkout develop
   merge feature/settings-backup
   branch feature/glance-widget
   commit id: "Glance widget"
   checkout develop
   merge feature/glance-widget
   branch feature/app-shell
   commit id: "Navigation, auto-lock"
   checkout develop
   merge feature/app-shell
   branch perf/baseline-profile
   commit id: "Baseline Profile"
   checkout develop
   merge perf/baseline-profile
   branch chore/ci
   commit id: "GitHub Actions"
   checkout develop
   merge chore/ci
   branch docs/readme
   commit id: "README, ADRs, changelog"
   checkout develop
   merge docs/readme
   checkout staging
   merge develop
   checkout main
   merge staging tag: "v0.1.0"
   checkout develop
   branch feature/themes
   commit id: "System/light/dark + Material You"
   checkout develop
   merge feature/themes
   checkout staging
   merge develop
   checkout main
   merge staging tag: "v0.2.0"
   checkout develop
   branch feature/loading-states
   commit id: "Skeletons + error state"
   checkout develop
   merge feature/loading-states
   branch feature/accessibility
   commit id: "TalkBack semantics"
   checkout develop
   merge feature/accessibility
   branch feature/csv-export
   commit id: "CSV export, injection-safe"
   checkout develop
   merge feature/csv-export
   branch docs/readme-v0.3
   commit id: "README, QR, Play roadmap"
   checkout develop
   merge docs/readme-v0.3
   checkout staging
   merge develop
   checkout main
   merge staging tag: "v0.3.0"
   checkout main
   branch hotfix/remove-org-branding
   commit id: "Package io.github.danielyatacoblas"
   commit id: "Author danielyatacoblas"
   commit id: "README to portfolio standard"
   checkout main
   merge hotfix/remove-org-branding tag: "v0.3.1"
   checkout staging
   merge hotfix/remove-org-branding
   checkout develop
   merge hotfix/remove-org-branding
```

## Roadmap

- **Done:** v0.1.0 MVP · v0.2.0 themes · v0.3.0 loading states, accessibility, CSV export · v0.3.1 hotfix (package id and repository branding).
- **Next:** privacy policy page and in-app link; AAB and Play closed testing; Nano evaluation and StrongBox checks on physical phones; i18n (es/en) with `strings.xml`.
- **v2:** a minimal backend for server-side attestation verification and passkeys (optional encrypted remote backup), Wear OS tile, receipt OCR with ML Kit, voice entry. SMS reading stays out (ADR 0004).

**Known limitations**

- On emulators the Keystore is software-backed; the Security screen says so instead of faking "secure chip".
- Attestation is verified on the device only: informative, not proof.
- Gemini Nano numbers are pending a supported phone; the rules engine misses many "hard" merchants (11/30).
- UI text is Spanish and lives in Compose code; no `strings.xml` yet.
- The CSV export is plain text by design (spreadsheets can't open encrypted files).
- v0.3.0 and earlier used a different application id; from v0.3.1 it is `io.github.danielyatacoblas.fortin`, so uninstall an older build before installing the new one.

## Author

**danielyatacoblas** — [github.com/danielyatacoblas](https://github.com/danielyatacoblas) · [portfolio](https://github.com/danielyatacoblas?tab=repositories)

## License

[MIT](LICENSE) © 2026 danielyatacoblas.

Studied for structure only, no code copied: ivy-wallet (GPL-3.0), Minus (Apache-2.0), PennyWise (AGPL-3.0), RecurringExpenseTracker (GPL-3.0). Font: Plus Jakarta Sans (OFL) via Google Fonts. Illustrations drawn in code. Showcase, theme, social and QR images are generated by scripts in `tools/` from real screenshots.

---

## Resumen en español

**Fortín** es un gestor de gastos Android para personas y freelancers que quieren controlar su dinero **sin entregar sus datos a la nube**. Tus gastos se cifran con una llave que nace dentro del chip seguro del teléfono (StrongBox o TEE) y nunca puede salir de ahí: **tus datos y tu llave nunca salen del chip**. La app no tiene permiso de internet. Gemini Nano categoriza y resume en el teléfono; si el equipo no lo tiene, un motor de reglas hace el trabajo.

Incluye bóveda con huella o PIN, certificado de hardware (key attestation), auditoría firmada, respaldo cifrado, exportación a CSV, widget, modo demo, temas claro/oscuro/sistema con Material You y accesibilidad para TalkBack. Calidad: 118 pruebas JVM y 13 instrumentadas, detekt y Lint sin hallazgos, CI en cada PR y ramas `feature/* → develop → staging → main` (con `hotfix/*`) y releases etiquetadas.

**Descarga directa:** [fortin.apk](https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk) (verifica con `SHA256SUMS.txt`).
