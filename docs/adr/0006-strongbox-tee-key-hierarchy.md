# ADR 0006 · Key hierarchy born in StrongBox/TEE, with a memory-only DEK

Date: 2026-12-04 · Status: accepted (StrongBox verification on physical phones pending)

## Context
The promise is "your data and your key never leave the chip". The SQLCipher database needs a key
that nobody can copy off the phone, that requires the user on every use, and that stops working if
someone else adds a fingerprint. Not every phone has StrongBox, a lost fingerprint must not mean
lost data, and sensitive actions (export, wipe, new recovery code, lock settings) need more than
"the app is open".

## Decision
Four keys, each with one job (`KeyAlias` in `core/security/.../keystore/KeyStoreGateway.kt`,
created by `AndroidKeyStoreGateway`):

- **K_vault** (`fortin.k_vault`): AES-256-GCM in the Android Keystore. Requested with
  `setIsStrongBoxBacked(true)`; on `StrongBoxUnavailableException` it is regenerated in the TEE and
  `strongBoxFallback` is recorded. `setUserAuthenticationParameters(0, BIOMETRIC_STRONG or
  DEVICE_CREDENTIAL)` means authentication on every use, through `BiometricPrompt` +
  `CryptoObject`. `setInvalidatedByBiometricEnrollment(true)`. It only wraps the DEK.
- **DEK**: 256 random bits from `SecureRandom`, the SQLCipher raw key (ADR 0001). Stored only
  wrapped (by K_vault and by K_recovery). In clear it lives in memory while unlocked;
  `VaultManager.lock()` and `wipe()` zero it.
- **K_action** (`fortin.k_action`): EC P-256 (`secp256r1`, SHA256withECDSA) with a 32-byte random
  attestation challenge, same StrongBox→TEE fallback, auth on every use, invalidated by new
  biometrics. `ActionAuthorizer` signs `fortin-action|v1|TYPE|millis|nonce` for each sensitive
  action and stores the signature in the audit log. If K_action is invalidated or missing, it is
  regenerated with a new challenge.
- **K_recovery**: not a Keystore key. PBKDF2-HMAC-SHA256 with 600,000 iterations over a 24-symbol
  Crockford base32 recovery code (120 bits), shown once at creation. It wraps a second copy of the
  DEK so the vault survives a new fingerprint (`VaultManager.recover`) and can be rotated from
  Settings.

Wrapped DEKs, IV, key level and action challenge live in `vault.json` under `noBackupFilesDir`.
Hardware access sits behind the `KeyStoreGateway` interface.

## Consequences
- The database cannot be decrypted without the secure hardware plus the user's biometric or device
  credential, or the recovery code.
- A new fingerprint invalidates K_vault: `VaultState.KEY_INVALIDATED` sends the user to recovery,
  which mints a new K_vault and re-wraps the DEK. Losing both biometrics and the recovery code means
  losing the data, by design.
- The device PIN also opens the vault: whoever knows it is trusted, as the OS already does.
- Phones without StrongBox get TEE keys; the Security screen shows the actual level and whether a
  fallback happened.
- PBKDF2 at 600k is slow on purpose; it runs on a background dispatcher and only on recovery or
  rotation.
- `KeyStoreGateway` lets `VaultManager` and `ActionAuthorizer` run on the JVM with software keys
  (`FakeKeyStoreGateway`); `AndroidKeyStoreGatewayTest` checks the real Keystore on a device with a
  screen lock.
