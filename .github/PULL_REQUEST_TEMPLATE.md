## Summary

<!-- What does this change do and why? Link the issue: "Closes #123". -->

## Type of change

- [ ] `feat` — new functionality
- [ ] `fix` — bug fix
- [ ] `docs` — documentation only
- [ ] `refactor` / `perf` — no behavior change / performance
- [ ] `test` — tests only
- [ ] `chore` / `build` / `ci` — tooling, dependencies, CI
- [ ] Breaking change

## Target branch

- [ ] `develop` (feature/*, fix/*, docs/*, chore/*)
- [ ] `staging` (promotion from develop)
- [ ] `main` (promotion from staging, or hotfix/*)

## How it was tested

<!-- Commands run, device or emulator, Android version, screenshots for UI changes. -->

## Checklist

- [ ] `./gradlew detekt lint test assembleDebug` passes locally
- [ ] Instrumented tests run if Keystore, SQLCipher, Gemini Nano or Compose UI code changed
- [ ] New logic has JVM tests (with fakes from `:core:testing`)
- [ ] Screens follow MVI (`UiState` + `sealed` intents + `Channel` effects)
- [ ] No `INTERNET` permission and no network-dependent library added
- [ ] Sensitive actions go through `ActionAuthorizer`
- [ ] No keys, keystores, `local.properties` or real user data committed
- [ ] `CHANGELOG.md` updated under `[Unreleased]` (if user-visible)
- [ ] ADR added in `docs/adr/` (if an architectural decision changed)
