# ADR 0007 · Key attestation parsed on the device, shown as information, not proof

Date: 2026-12-04 · Status: accepted

## Context
Users are asked to trust that their keys live in secure hardware. Android key attestation gives a
certificate chain whose leaf carries a KeyDescription extension (OID `1.3.6.1.4.1.11129.2.1.17`):
security level, KeyMint version, challenge, OS version and patch level, verified boot state.
Real evidential value needs off-device verification against Google's roots and the revocation
list, which needs a server. The app has no `INTERNET` permission (ADR 0002), and the server is v2
(ADR 0003).

## Decision
Parse and display the attestation on the device:

- `KeyDescriptionParser` (`core/security/.../attestation/`) is a small DER reader (`Der.kt`) that
  extracts the KeyDescription fields the Security screen shows, including the root of trust from
  the hardware-enforced list first. Unknown tags are skipped so newer KeyMint versions still parse.
- `AttestationInspector.inspect(chain, expectedChallenge)` returns an `AttestationReport`: summary
  of each certificate (subject, issuer, validity, SHA-256), parsed key description, whether the
  challenge matches the one stored in the vault metadata (constant-time comparison), whether each
  certificate is signed by the next one, and whether the root is self-signed. Parse errors become a
  report with an error message, not a crash.
- K_action is attested with a 32-byte random challenge kept in the vault metadata.
- In demo mode, before any vault exists, a throwaway **K_probe** (`fortin.k_probe`: EC P-256,
  attested, no auth requirement, never used for data) is generated so users still see what their
  phone's chip can do.
- The screen presents the result as a hardware "certificate" and labels it **"information, not
  proof"**.

## Consequences
- Users see their real key level, OS patch and boot state without any network access.
- An on-device check cannot rule out a compromised device forging its own chain: the root is not
  pinned to Google's attestation roots and revocation is not checked. The label says so.
- Server-side verification (`/attest/verify`) stays in v2 (ADR 0003); the parsed fields and the
  stored challenge are what that service will check.
- The DER reader and KeyDescription parser are covered by JVM tests (`KeyDescriptionParserTest`)
  built from hand-encoded DER, so they run without a device.
