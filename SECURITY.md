# Security policy

## Supported versions

Only the latest release on [GitHub Releases](https://github.com/danielyatacoblas/fortin/releases/latest) receives fixes.

## Reporting a vulnerability

Please report it privately through GitHub: **Security › Report a vulnerability** on this repository (private vulnerability reporting). Do not open a public issue for security problems.

Include the Fortín version, the device and Android version, steps to reproduce and the impact you expect. You will get an answer as soon as possible; fixes ship as a `hotfix/*` release.

## Scope

In scope: the vault and key handling (`core/security`), database encryption (`core/data`), backup and CSV export, the app's exported components and anything that could make data leave the device.

Out of scope: rooted devices with code execution while the vault is open, physical attacks on the secure chip, and the shared Android emulator used for screenshots.

## Design notes

The app has no `INTERNET` permission. Keys live in StrongBox or the TEE and are never exported; see [docs/adr/0006-strongbox-tee-key-hierarchy.md](docs/adr/0006-strongbox-tee-key-hierarchy.md) and the threat model in the [README](README.md#security-and-privacy).
