# ADR 0002 · No INTERNET permission in the MVP

Date: 2026-12-03 · Status: accepted

## Decision
The merged manifest declares no `INTERNET` or `ACCESS_NETWORK_STATE`. ML Kit GenAI pulls in a
telemetry transport that declares them; the app manifest removes them with `tools:node="remove"`.
Gemini Nano runs inside AICore (a system service), which downloads and runs the model itself.

## Consequences
- A strong, verifiable privacy claim: nothing in the app can open a socket.
- ML Kit's own telemetry cannot leave the app (intended).
- Unverified: that AICore model download works with the app lacking `INTERNET`
  (listed under "Verify on a real device"). If it does not, the rules engine still covers the app.
- Passkeys and server-side attestation verification need a backend: moved to v2 (ADR 0003).
