# ADR 0001 · Room 2.8.5 + SQLCipher 4.21.0 (plan A), not Room 3

Date: 2026-12-03 · Status: accepted (device verification pending)

## Context
The vault needs a fully encrypted database whose key (the DEK) only exists in memory while the
user is authenticated. Room 3 (3.0.3) is stable but its SQLCipher integration was not verified.
The app is Android-only, so Room 3's Kotlin Multiplatform focus brings nothing here.

## Decision
Room 2.8.5 with `net.zetetic:sqlcipher-android` 4.21.0 through `SupportOpenHelperFactory`.
The DEK is 256 random bits, so it is passed as a raw key (`x'<hex>'`) and SQLCipher skips its own
PBKDF2 pass (faster unlock; the key is already uniformly random).

## Consequences
- Whole-database encryption, including indexes and WAL pages.
- SQLCipher's native code does not run on the JVM: JVM tests use the same Room schema in memory;
  `SqlCipherDatabaseTest` (androidTest) checks on a device that the file is not plaintext and a
  wrong key is rejected.
- Plan B (field-level AES-GCM with the DEK on plain Room) stays documented in case the device
  test fails on some OEM.
