# Fortín architecture

This document describes how the Fortín codebase is organized and why. Decisions with lasting
consequences are recorded as ADRs in [`docs/adr/`](adr/).

| ADR | Topic |
|---|---|
| [0001](adr/0001-room2-sqlcipher.md) | Room 2.8.5 + SQLCipher 4.21.0, not Room 3 |
| [0002](adr/0002-no-internet-permission.md) | No `INTERNET` permission in the MVP |
| [0003](adr/0003-passkeys-and-attestation-server-v2.md) | Passkeys and server-side attestation verification go to v2 |
| [0004](adr/0004-no-sms.md) | No SMS reading |
| [0005](adr/0005-ai-engine-selection.md) | On-device AI with graceful degradation |
| [0006](adr/0006-strongbox-tee-key-hierarchy.md) | StrongBox/TEE key hierarchy |
| [0007](adr/0007-on-device-key-attestation.md) | On-device key attestation parsing |

## 1. Gradle modules

The build is split into 14 Gradle modules (`settings.gradle.kts`). Shared configuration lives in
convention plugins under `build-logic/convention/src/main/kotlin`, so each module's
`build.gradle.kts` only declares what is specific to it.

| Convention plugin | Id | What it applies |
|---|---|---|
| `JvmLibraryConventionPlugin` | `fortin.jvm.library` | Kotlin/JVM library, JVM 17 target, detekt |
| `AndroidLibraryConventionPlugin` | `fortin.android.library` | Android library, compileSdk 37, minSdk 30, targetSdk 36, detekt |
| `AndroidApplicationConventionPlugin` | `fortin.android.application` | Android application with the same SDK levels |
| `AndroidComposeConventionPlugin` | `fortin.android.compose` | Compose compiler plugin, Compose BOM, Material 3 |
| `HiltConventionPlugin` | `fortin.hilt` | KSP + Hilt |
| `FeatureConventionPlugin` | `fortin.feature` | library + compose + hilt, plus `core:model`, `core:designsystem`, lifecycle/ViewModel Compose and coroutines |

`ProjectExtensions.kt` holds the shared SDK constants (`FortinSdk`), the JVM 17 toolchain setup and
the detekt configuration (`config/detekt/detekt.yml` with the ktlint wrapper).

| Module | Kind | Responsibility |
|---|---|---|
| `:core:model` | pure Kotlin | Domain types (`Money`, `Transaction`, `Budget`, `AuditEvent`, `KeySecurityLevel`, `TimeSource`...). No Android dependency. |
| `:core:data` | Android library | Room 2.8.5 + SQLCipher database, repositories, in-memory demo database, `VaultStorage` / `VaultDatabaseHolder`, settings. |
| `:core:security` | Android library | Keystore boundary (`KeyStoreGateway`), `VaultManager`, `ActionAuthorizer`, biometric `Authenticator`, recovery code, backup crypto, attestation parser. |
| `:core:ai` | Android library | `AiService`: learned rules, Gemini Nano through ML Kit GenAI (`OnDeviceModel`), keyword rules and summary templates. |
| `:core:designsystem` | Android library + Compose | Brand tokens, typography, light/dark themes, shared components. |
| `:core:testing` | Android library | Fakes and fixtures for every boundary (see [Testing](#7-testing)). |
| `:feature:onboarding` | feature | Vault creation, lock screen, recovery, demo entry. |
| `:feature:transactions` | feature | Home, movement list, fast entry with live category suggestion. |
| `:feature:insights` | feature | On-device summaries, charts, budgets. |
| `:feature:hardware` | feature | Security screen: key levels, attestation certificate, signed audit trail. |
| `:feature:settings` | feature | Auto-lock, shake to hide, encrypted export/import, recovery code rotation, wipe. |
| `:widget` | Android library + Compose | Glance home-screen widget. |
| `:app` | application | Navigation 3, app lock controller, `FLAG_SECURE`, Hilt entry point. Removes the `INTERNET` permission from the merged manifest. |
| `:benchmark` | `com.android.test` | Macrobenchmark and Baseline Profile generator targeting `:app`. |

### Dependency graph

Edges come from the `project(...)` lines of each `build.gradle.kts` (and the ones added by
`fortin.feature`). Test-only edges to `:core:testing` are omitted for readability.

```mermaid
flowchart TD
  APP[":app"]
  BENCH[":benchmark"] -. targets .-> APP

  subgraph Features
    ONB[":feature:onboarding"]
    TX[":feature:transactions"]
    INS[":feature:insights"]
    HW[":feature:hardware"]
    SET[":feature:settings"]
  end
  WID[":widget"]

  APP --> ONB & TX & INS & HW & SET & WID
  APP --> SEC & AI & DATA & DS & MODEL

  ONB --> SEC
  TX --> DATA & AI & SEC
  INS --> DATA & AI
  HW --> SEC
  SET --> SEC & AI
  Features --> DS
  Features --> MODEL
  WID --> MODEL

  SEC[":core:security"] -->|api| DATA[":core:data"]
  AI[":core:ai"] -->|api| DATA
  DS[":core:designsystem"] -->|api| MODEL
  DATA -->|api| MODEL[":core:model"]

  TEST[":core:testing"] -->|api| MODEL & DATA & SEC & AI
```

Rules the graph enforces:

- Feature modules never depend on each other. Navigation between them is owned by `:app`.
- `:core:model` is a plain Kotlin/JVM module, so domain logic compiles and tests without Android.
- `:core:security` and `:core:ai` expose `:core:data` as `api`, because their public types
  (repositories, `VaultStorage`) appear in their signatures.
- `:core:testing` is only ever a `testImplementation` / `androidTestImplementation` dependency.

## 2. Layers

```
core:model (pure Kotlin)
  -> core:data (Room 2.8.5 + SQLCipher 4.21.0, repositories)
    -> core:security (Keystore, vault session, signed actions, attestation)
    -> core:ai (Gemini Nano + rules)
      -> feature:* (Compose screens + ViewModels)
        -> app (navigation, lock policy, DI root)
```

- **Model.** Immutable data classes and value types. `TimeSource` abstracts the clock so time-based
  logic is deterministic in tests.
- **Data.** Repositories expose `Flow`s from Room. The database is opened by `VaultDatabaseHolder`
  only when `VaultManager` hands it the DEK; in demo mode it opens an in-memory database seeded
  with sample data instead. See [ADR 0001](adr/0001-room2-sqlcipher.md).
- **Security.** Hardware sits behind `KeyStoreGateway` and `Authenticator`; persistence behind
  `VaultMetadataStore` and `VaultStorage`. This is what lets `VaultManager` run on the JVM.
  See [ADR 0006](adr/0006-strongbox-tee-key-hierarchy.md).
- **AI.** `AiService` picks an engine per call behind `OnDeviceModel`. See
  [ADR 0005](adr/0005-ai-engine-selection.md).
- **Features.** Compose UI plus one ViewModel per screen, following the MVI pattern below.
- **App.** Single activity, Navigation 3, `AppLockController` / `LockPolicy` for auto-lock, and the
  gate that routes to onboarding, lock screen or home depending on `VaultState`.

## 3. Unidirectional data flow (MVI)

Every screen follows the same loop:

- **State**: one immutable `XxxUiState` data class, exposed as `StateFlow<XxxUiState>`. Screens
  that derive everything from repositories build it with `combine(...).stateIn(viewModelScope,
  SharingStarted.WhileSubscribed(5_000), initial)` (for example `HomeViewModel`, which combines the
  current and previous month, budgets, key level and `VaultManager.state`).
- **Intents**: a `sealed interface XxxIntent` and a single `fun onIntent(intent: XxxIntent)` entry
  point. `SettingsViewModel` has `SetLockTimeout`, `SetShake`, `Export`, `Import`,
  `RotateRecoveryCode`, `Wipe`, `ExitDemo` and dismiss intents; `EditTransactionViewModel` has
  `Key`, `Backspace`, `MerchantChanged`, `PickCategory`, `Save`...
- **Effects**: one-shot events (navigation, "saved", "wiped") go through a
  `Channel(Channel.BUFFERED)` exposed with `receiveAsFlow()`, so they are delivered exactly once
  and never replayed on rotation. Examples: `EditTransactionViewModel.effect` (`EditEffect.Saved`)
  and `SettingsViewModel.wipedEvents`.

Sensitive intents in `SettingsViewModel` go through a private `sensitive(...)` helper: it refuses
in demo mode, sets `busy`, asks `ActionAuthorizer` for a fresh K_action signature and only then
runs the action. The outcome is folded back into state as a user-facing message.

```mermaid
flowchart LR
  UI["Compose screen"] -- "onIntent(Intent)" --> VM["ViewModel"]
  VM -- "suspend calls" --> DOMAIN["Repositories / VaultManager / AiService / ActionAuthorizer"]
  DOMAIN -- "Flow / Result" --> VM
  VM -- "StateFlow of UiState" --> UI
  VM -- "Channel of Effect (receiveAsFlow)" --> UI
```

## 4. Dependency injection (Hilt)

All bindings are `@Singleton` providers installed in `SingletonComponent`:

| Module | File | Provides |
|---|---|---|
| `DataModule` | `core/data/src/main/kotlin/io/github/danielyatacoblas/fortin/core/data/di/DataModule.kt` | `@IoDispatcher`, application `CoroutineScope`, `TimeSource`, `SqlCipherDatabaseFactory`, `VaultDatabaseHolder`, every Room repository, `SettingsRepository` |
| `SecurityModule` | `core/security/src/main/kotlin/io/github/danielyatacoblas/fortin/core/security/di/SecurityModule.kt` | `SecureRandom`, `ForegroundActivityHolder`, `BiometricAuthenticator`, `AndroidKeyStoreGateway`, `FileVaultMetadataStore` (in `noBackupFilesDir`), `RecoveryWrapper`, `PassphraseBox`, `VaultManager`, `ActionAuthorizer` |
| `AiModule` | `core/ai/src/main/kotlin/io/github/danielyatacoblas/fortin/core/ai/di/AiModule.kt` | `MlKitPromptModel` as `OnDeviceModel`, `AiService` |

The core classes (`VaultManager`, `ActionAuthorizer`, `AiService`) have plain constructors with no
Hilt annotations. Modules wire them, tests construct them directly with fakes. ViewModels use
`@HiltViewModel`; `EditTransactionViewModel` uses assisted injection for the transaction id and the
"opened from widget" flag.

## 5. Error handling

Failures that the UI must react to are modelled as sealed types, not exceptions:

- **`VaultResult`** (`core/security/.../vault/VaultManager.kt`): `Success`, `Created(recoveryCode,
  keyLevel, strongBoxFallback)`, `Cancelled`, `KeyInvalidated`, `WrongRecoveryCode`,
  `NoSecureLockScreen`, `Failed(reason)`. A private `guarded { }` block maps
  `KeyInvalidatedException` / `KeyMissingException` to `KeyInvalidated`,
  `NoSecureLockScreenException` to `NoSecureLockScreen`, and any other security or runtime
  exception to `Failed`.
- **`VaultState`**: `UNKNOWN`, `NOT_CREATED`, `LOCKED`, `UNLOCKED`, `KEY_INVALIDATED`, `DEMO`.
  It is a `StateFlow` that drives the app gate. `KEY_INVALIDATED` sends the lock screen straight to
  recovery-code mode.
- **`Authorization`** (`ActionAuthorizer`): `Granted(event)`, `Denied`, `Failed(reason)`. If
  K_action was invalidated or is missing, it is regenerated once before signing.
- **`AuthResult`** (`Authenticator`): `Success(method)`, `Cancelled`, `Error(message)`.
- **AI fallback** (`core/ai/.../AiService.kt`): learned rules first, then Gemini Nano only when
  AICore reports `AVAILABLE`, then keyword rules or templates. `generateOrNull` turns
  `ModelUnavailableException` and any `RuntimeException` (quota, background use, AICore restarts)
  into `null`, and every Nano answer must parse into a closed list of category ids. The model can
  never break the user flow; it only degrades to the rules path. `CancellationException` is always
  rethrown.
- **Backup import** maps `WrongSecretException`, `CorruptBackupFileException` and
  `InvalidBackupException` to distinct messages, and nothing is imported on failure.

Secrets are zeroed after use (`dek.fill(0)` on lock and wipe, recovered DEK on failed auth,
passphrase `CharArray`s after export/import).

## 6. Unlock sequence

```mermaid
sequenceDiagram
  autonumber
  participant UI as LockScreen
  participant VM as LockViewModel
  participant V as VaultManager
  participant M as VaultMetadataStore
  participant KS as KeyStoreGateway (StrongBox/TEE)
  participant A as Authenticator (BiometricPrompt)
  participant S as VaultStorage (SQLCipher)
  participant L as AuditRepository

  UI->>VM: onIntent(LockIntent.Unlock)
  VM->>V: unlock(prompt)
  V->>M: read()
  M-->>V: hardwareIv, hardwareWrappedDek
  V->>KS: vaultDecryptCipher(iv)
  alt K_vault invalidated or missing
    KS-->>V: KeyInvalidatedException
    V-->>VM: VaultResult.KeyInvalidated (state = KEY_INVALIDATED)
  else key available
    V->>A: authenticate(prompt, CryptoObject(cipher))
    A-->>V: AuthResult.Success(method)
    V->>V: DEK = cipher.doFinal(wrappedDek)
    V->>S: open(DEK)
    V->>L: record(VAULT_UNLOCKED, method, keyLevel)
    V-->>VM: VaultResult.Success (state = UNLOCKED)
  end
  VM-->>UI: new LockUiState
  Note over V,S: The DEK lives in memory only while unlocked. lock() closes the DB and zeroes it.
```

## 7. Testing

```
          3  Macrobenchmark (benchmark/)
         10  Instrumented + Compose UI (androidTest)
        109  JVM unit tests (./gradlew test)
```

- **JVM unit tests (109).** Model, data (Robolectric + Room, same schema as production but
  without SQLCipher's native code), security (vault lifecycle, recovery, signed audit, backup
  crypto, DER and attestation parser), AI (rules, Nano response validation, fallback, a 200-case
  evaluation set), ViewModels, demo data and lock policy. They run against fakes from
  `:core:testing`:
  - `Fakes.kt`: `FakeKeyStoreGateway` (software keys with a configurable security level and
    invalidation), `FakeAuthenticator` (scriptable `AuthResult`), `InMemoryVaultMetadataStore`,
    `FakeVaultStorage`, `FixedTimeSource`.
  - `FakeRepositories.kt`: in-memory transaction, rule, budget, summary, audit, AI-run and settings
    repositories.
  - `FakeOnDeviceModel.kt`, `VaultFixture.kt` (a ready-to-use `VaultManager`) and
    `MainDispatcherRule`.
- **Instrumented tests (10).** `SqlCipherDatabaseTest` (the file is not plaintext, a wrong key is
  rejected), `AndroidKeyStoreGatewayTest` (needs a secure lock screen), `NanoEvaluationTest` (needs
  a phone with Gemini Nano) and Compose UI tests for the lock screen, onboarding and insights.
- **Macrobenchmark (3).** `StartupBenchmark` measures cold start with and without the Baseline
  Profile; `BaselineProfileGenerator` produces the profile.

Static analysis runs detekt (with ktlint rules) and Android Lint. CI
(`.github/workflows/ci.yml`) runs `detekt`, `lint`, `test` and `assembleDebug` on pushes and pull
requests to `develop`, `staging` and `main`.
