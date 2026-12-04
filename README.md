# Fortín — the expense tracker that never hands over your data

[![CI](https://github.com/danielyatacoblas/fortin/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/danielyatacoblas/fortin/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/danielyatacoblas/fortin)](https://github.com/danielyatacoblas/fortin/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-black)](LICENSE)
![minSdk 30](https://img.shields.io/badge/minSdk-30-7C5CFF)
![No INTERNET permission](https://img.shields.io/badge/INTERNET%20permission-none-success)

[![Download APK](https://img.shields.io/badge/Download-APK-0E0F1A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk)

![Fortín: spending overview, hardware certificate and on-device insights](docs/showcase.png)

**Your money, your key, your phone.** Fortín is a native Android expense tracker for people and freelancers who want to control their spending without giving their financial life to a cloud service. Every expense is encrypted with a key that is born inside the phone's secure chip (StrongBox or the TEE) and can never leave it — not even Fortín can copy it.

> Resumen en español: [más abajo](#resumen-en-español) · [README.es.md](README.es.md)

## The problem

Budgeting apps usually want an account, a bank connection or at least a cloud sync. For a freelancer that means client payments, rent and personal spending sitting on somebody else's server — often monetized with analytics or ads. Many people simply don't track anything because of that.

## Who it is for

- **Freelancers and independent workers** who mix personal and work expenses and don't want them on a third-party server.
- **Privacy-conscious people** who want proof, not promises, of where their data lives.
- **Anyone on a modest phone**: AI features use Gemini Nano when the phone has it, and a fast rules engine when it doesn't.

## Value proposition: "your data and your key never leave the chip"

| Promise | How Fortín keeps it |
|---|---|
| Your data stays on the phone | The app has **no `INTERNET` permission** (checked in the merged manifest). No accounts, servers, analytics or ads. Android backup and device transfer are disabled. |
| Nobody can read the database file | Room + SQLCipher. The database key is wrapped by an AES-256 key generated inside **StrongBox/TEE** that is non-exportable and needs your fingerprint or PIN on every use. |
| You can verify it | The **Security** screen shows a hardware "certificate": key attestation parsed on the device (security level, OS patch, boot state, challenge match), plus a signed audit log. |
| AI without the cloud | **Gemini Nano** categorizes and summarizes on the device; every insight is tagged *on-device*. |
| You stay in control | Encrypted export protected by your passphrase, a recovery code for when biometrics change, shake the phone to hide amounts. |

## Features

- **Home**: month spend on an animated mesh-gradient card, change vs last month, budgets with progress, latest movements.
- **Fast entry**: custom numeric keypad and a **live category suggestion** (Gemini Nano or rules) that learns from your corrections.
- **Movements**: filters by category and by who categorized it (Nano, rules, you).
- **Insights**: chat-style cards written on the device ("Gemini Nano" or "Template", always *on-device*), category and cumulative charts, monthly budgets.
- **Security**: animated shield, hardware certificate from key attestation, your keys (K_vault, K_action) and a signed, verified audit trail.
- **Vault**: biometric/PIN unlock, auto-lock (instant, 30 s, 1 min, 5 min), recovery code, encrypted backup/restore, wipe — every sensitive action signed with a hardware key.
- **Home-screen widget** (Glance): month total only while the vault is open, quick add.
- **Demo mode**: try the whole app with three months of realistic sample data, kept only in memory, before creating a vault. The Security screen then attests a throwaway key so you still see what your phone's chip can do.
- **Design system** (`core:designsystem`): brand tokens, Plus Jakarta Sans via downloadable fonts (fetched by Google Play services — the app stays offline), Compose animations (`AnimatedContent`, `animate*AsState`, infinite transitions).
- **Light, dark or system theme** (Settings › Apariencia), optional Material You colors on Android 12+, animated switch, WCAG AA contrast checked by a unit test.

![Light and dark themes side by side](docs/themes.png)

## Install the APK

1. Download [`fortin.apk`](https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk) from the latest release (check it against `SHA256SUMS.txt`).
2. Open it on an Android 11+ phone (allow "install unknown apps" for your browser or file manager), or run `adb install fortin.apk`.
3. Set a screen lock (PIN, pattern or fingerprint): the vault requires it. Or tap **"Probar con datos de ejemplo"** to explore the demo first.

Build from source: Android Studio with JDK 17+ (built with JDK 25) and Android SDK platform 37, then `./gradlew :app:assembleRelease`. Without an upload key the release is signed with the debug key. See [CONTRIBUTING.md](CONTRIBUTING.md).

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
  DATA --> DEMO[(in-memory demo DB)]
  SEC --> KS[Android Keystore]
  KS --> SB[StrongBox]
  KS --> TEE[TEE]
  SEC --> BIO[BiometricPrompt + CryptoObject]
  AI --> NANO[Gemini Nano · AICore]
  AI --> RULES[Rules + templates]
  DS & DATA & SEC & AI --> MODEL[core:model · pure Kotlin]
```

Multi-module Gradle build with convention plugins (`build-logic`), Hilt, Kotlin 2.4, Room 2.8.5 + SQLCipher 4.21.0, Navigation 3, Glance, Vico charts, ML Kit GenAI Prompt API. Hardware and AI sit behind interfaces (`KeyStoreGateway`, `Authenticator`, `OnDeviceModel`, `VaultStorage`) so the logic runs on the JVM with fakes from `core:testing`.

### Key hierarchy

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
- **DEK**: 256 random bits, the SQLCipher key.
- **K_action**: EC P-256 signing key with attestation; signs every sensitive action.
- **K_recovery**: PBKDF2-HMAC-SHA256 (600k) of a 120-bit recovery code; wraps a second copy of the DEK.

Full write-up: [docs/architecture.md](docs/architecture.md) (modules, layers, MVI, DI, error handling, testing pyramid).

Decisions are recorded as ADRs: [Room 2 + SQLCipher](docs/adr/0001-room2-sqlcipher.md) · [no INTERNET](docs/adr/0002-no-internet-permission.md) · [passkeys and attestation server in v2](docs/adr/0003-passkeys-and-attestation-server-v2.md) · [no SMS](docs/adr/0004-no-sms.md) · [AI engine selection](docs/adr/0005-ai-engine-selection.md) · [StrongBox/TEE key hierarchy](docs/adr/0006-strongbox-tee-key-hierarchy.md) · [on-device attestation](docs/adr/0007-on-device-key-attestation.md).

## Threat model

| Threat | Defense |
|---|---|
| Lost or stolen phone | Vault opens only with biometrics/credential; auto-lock when leaving the app |
| File extraction (root, ADB backup) | Whole DB encrypted; DEK wrapped by a non-exportable key; backups and device transfer excluded |
| A third party adds their fingerprint | Vault key is invalidated (when biometrics existed at creation); only the recovery code restores access. The device PIN also opens the vault, so whoever knows it is trusted, as the OS already does |
| Malware driving the UI | Sensitive actions need a fresh `CryptoObject` signature, not just "the app is open" |
| Screenshots / recents | `FLAG_SECURE`, recents screenshot disabled. Only debug builds can lift it, with an explicit `--es fortin.showcase true`, to capture marketing screenshots |
| Prompt injection via merchant names | User text is sanitized and truncated; the model's answer must match a closed list of category ids |
| Out of scope | Rooted device with code execution during an open session; physical attacks on the chip |

Attestation is parsed on the device and labelled **"information, not proof"**: real verification needs a server (roadmap).

## Tests

| Suite | Count | Where |
|---|---:|---|
| JVM unit tests (`./gradlew test`) | **109**, all green | model, data (Robolectric + Room), security (vault, recovery, signed audit, crypto files, DER/attestation parser), AI (rules, Nano validation, fallback, 200-case evaluation), ViewModels, demo data, lock policy |
| Instrumented + Compose UI (`connectedDebugAndroidTest`) | **10** | Android 17 emulator, 2026-12-04: 7 pass (SQLCipher file encryption and wrong-key rejection, Compose UI for lock/onboarding/insights), 3 skipped by design (Keystore tests need a screen lock, which isn't set on the shared emulator — they passed on 2026-12-03 with a PIN; Nano needs a supported phone) |
| Macrobenchmark | 3 | Cold start with/without Baseline Profile; profile generator |

Static analysis: detekt (with ktlint rules) and Android Lint with zero findings. GitHub Actions runs detekt, lint, unit tests and `assembleDebug` on every PR and on `develop`, `staging` and `main`.

### Metrics

| Metric | Value | Where / when |
|---|---|---|
| Rules engine accuracy on 200 hand-labelled Peruvian expenses | 90.5 % (hard tier 11/30 — the honest baseline Nano has to beat) | JVM, 2026-12-03 |
| Rules engine latency p50 / p95 | 49 µs / 159 µs | JVM, 2026-12-03 |
| Cold start median, without / with Baseline Profile | 949 ms / 889 ms | Android 17 emulator, indicative |
| Gemini Nano accuracy and latency | pending | needs a Pixel 9+ / Galaxy S25+ |

## Roadmap

- **Now (MVP)**: everything above.
- **Next**: run the Nano evaluation and StrongBox checks on physical phones; demo GIF; Play internal testing with a real upload key.
- **v2**: a minimal backend for server-side attestation verification and passkeys (optional encrypted remote backup), Wear OS tile, receipt scanning with ML Kit, voice entry. SMS reading stays out (Play policy, ADR 0004).

## Credits and license

Studied for structure only, no code copied: ivy-wallet (GPL-3.0), Minus (Apache-2.0), PennyWise (AGPL-3.0), RecurringExpenseTracker (GPL-3.0). Font: Plus Jakarta Sans (OFL) via Google Fonts. Illustrations drawn in code for this project. The showcase image is generated by `tools/make_showcase.py` from real screenshots.

[MIT](LICENSE) © 2026 danielyatacoblas.

---

## Resumen en español

**Fortín** es un gestor de gastos Android para personas y freelancers que quieren controlar su dinero **sin entregar sus datos a la nube**. Tus gastos se cifran con una llave que nace dentro del chip seguro del teléfono (StrongBox o TEE) y nunca puede salir de ahí: **tus datos y tu llave nunca salen del chip**. La app no tiene permiso de internet. Gemini Nano categoriza y resume en el teléfono; si el equipo no lo tiene, un motor de reglas hace el trabajo.

Incluye bóveda con huella o PIN, certificado de hardware (key attestation), registro de auditoría firmado, respaldo cifrado, widget, modo demo con datos de ejemplo y un sistema de diseño propio (Compose, Plus Jakarta Sans, claro/oscuro). Calidad: 109 pruebas JVM y 10 instrumentadas, detekt y Lint sin hallazgos, APK release con R8 firmado con la llave del autor. Descarga directa: [fortin.apk](https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk).
