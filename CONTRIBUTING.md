# Contributing to Fortín

Thanks for your interest in Fortín. This guide covers how to set up the project, how branches and
commits are organized, and what to check before opening a pull request.

## Setup

1. Install **Android Studio** (current stable) with **JDK 17 or newer**. The bundled JDK works.
2. Install the **Android SDK platform 37** from the SDK Manager.
3. Clone the repository and open the root folder in Android Studio:

   ```sh
   git clone https://github.com/danielyatacoblas/fortin.git
   ```

4. Optional: move Gradle build outputs outside the project folder (useful when the project lives
   in a synced folder such as Google Drive or OneDrive). Add an absolute path to
   `local.properties`, which is not committed:

   ```properties
   fortin.buildRoot=/absolute/path/to/fortin-build
   ```

5. Build and run the debug app:

   ```sh
   ./gradlew assembleDebug
   ```

The vault needs a secure lock screen (PIN, pattern or biometrics) on the device or emulator. To
explore without one, use the demo mode from the first screen.

## Branching model (gitflow)

| Branch | Purpose | Created from | Merges into |
|---|---|---|---|
| `main` | Released code. Every release is tagged `vX.Y.Z`. | — | — |
| `staging` | Release candidate under verification. | — | `main` (PR) |
| `develop` | Integration branch for the next release. | — | `staging` (PR) |
| `feature/*` | New functionality. | `develop` | `develop` (PR) |
| `fix/*` | Bug fixes for the next release. | `develop` | `develop` (PR) |
| `docs/*` | Documentation only. | `develop` | `develop` (PR) |
| `chore/*` | Build, CI, dependencies, tooling. | `develop` | `develop` (PR) |
| `hotfix/*` | Urgent fix for a released version. | `main` | `main`, `staging` and `develop` (PRs) |

Rules:

- Never push directly to `main`, `staging` or `develop`. Every change goes through a pull request.
- Promotion is always `develop` → `staging` → `main`, each step through a PR.
- Releases are tagged on `main` as `vX.Y.Z` following [Semantic Versioning](https://semver.org/),
  and recorded in [CHANGELOG.md](CHANGELOG.md).
- A `hotfix/*` branch is merged back into `main`, `staging` and `develop` so no branch loses the
  fix.

## Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/):

```
<type>(<optional scope>): <summary in imperative mood>
```

Common types: `feat`, `fix`, `docs`, `refactor`, `test`, `perf`, `build`, `ci`, `chore`.
Use the module as the scope when it helps, for example:

```
feat(transactions): suggest category while typing the merchant
fix(security): regenerate K_action after biometric enrollment
docs(adr): record the key attestation decision
```

Mark breaking changes with `!` after the type or a `BREAKING CHANGE:` footer.

## Before opening a pull request

Run the same checks as CI and make sure they pass:

```sh
./gradlew detekt lint test assembleDebug
```

If you changed code that touches the Keystore, SQLCipher, Gemini Nano or Compose UI, also run the
instrumented tests on a device or emulator with a screen lock:

```sh
./gradlew connectedDebugAndroidTest
```

Fill in the pull request template, link the related issue and update `CHANGELOG.md` under
`[Unreleased]` when the change is user-visible.

## Code style and architecture rules

- **Static analysis.** detekt runs with the ktlint rules (`config/detekt/detekt.yml`) and Android
  Lint must report zero findings. Do not add suppressions without a short comment explaining why.
- **Formatting** follows `.editorconfig`.
- **MVI.** Each screen has one immutable `UiState` exposed as `StateFlow`, a `sealed interface`
  of intents handled by a single `onIntent(...)`, and one-shot effects through a `Channel`. See
  [docs/architecture.md](docs/architecture.md).
- **Module boundaries.** Feature modules do not depend on each other. Hardware and AI stay behind
  interfaces (`KeyStoreGateway`, `Authenticator`, `OnDeviceModel`, `VaultStorage`) so logic can be
  tested on the JVM with the fakes in `:core:testing`.
- **No `INTERNET` permission.** Fortín must work fully offline. Do not add the `INTERNET`
  permission or any dependency that requires it (analytics, crash reporting, ads, remote config).
  Any change to this rule needs a new ADR (see [ADR 0002](docs/adr/0002-no-internet-permission.md)).
- **Sensitive actions** must go through `ActionAuthorizer` so they are signed with K_action and
  recorded in the audit log.
- **Secrets.** Never commit signing keys, keystores (`*.jks`, `*.keystore`), `local.properties`,
  API keys or real user data. Zero sensitive byte arrays after use.
- **Decisions.** Record architectural decisions as a new ADR in `docs/adr/`, following the format
  of the existing ones.

## Reporting issues

Use the issue templates for bugs and feature requests. For security vulnerabilities, do not open a
public issue; contact the maintainer privately through GitHub.
