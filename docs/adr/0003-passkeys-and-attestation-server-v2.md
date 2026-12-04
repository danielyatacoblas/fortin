# ADR 0003 · Passkeys and server-side attestation verification go to v2

Date: 2026-12-03 · Status: accepted

## Context
A passkey needs a relying party: a server that issues challenges and verifies signatures, plus an
associated domain. Key attestation only has evidential value when verified off-device (Google's
roots, the revocation list at `android.googleapis.com/attestation/status`).

## Decision
The MVP generates K_action with a random local challenge and parses the chain on the device,
labelled "information, not proof". v2 adds one minimal service with `/attest/verify` and
`/passkey/*` (cost and deployment need the maintainer's OK).
