# AGENTS.md — Permanent Development Instructions

This file binds every future work session on Anox. Read it before changing code.
The PRD (`PRD.md`) is the primary source of product requirements; this file holds
the operating rules for implementing them.

## What Anox is

Premium, minimal, **local-first** AI chat app for Android. Single AI provider:
**Arena Router only** (`https://api.arena.ai/v1`, model `coding-router-preview`).
UI quality is a primary product requirement, equal to functional correctness.

## Hard product constraints (never violate)

1. **No custom backend, no Firebase, no Supabase, no Vercel, no cloud sync.**
2. **No login/registration, no account screens.**
3. **No model selector, no provider selector, no reasoning-effort selector.**
   Model id stays fixed at `coding-router-preview`.
4. **No gradients, neon, emoji-as-icons, glassmorphism bloat, excessive cards.**
   Strict monochrome "Anox Mono" design language (see `DESIGN_SYSTEM.md`).
5. **No analytics, ads, crash-reporting SDKs, or unnecessary permissions.**
6. **No fake features, no placeholder screens in release builds, no TODO-based
   implementations shipping to users.**
7. **Never commit, hardcode, or log API keys.** Never put keys in BuildConfig.
   Keys are entered at runtime in the installed app and stored encrypted
   (Android Keystore AES-GCM).
8. **Do not rewrite or restructure `PRD.md`** unless requirements change.

## Architecture rules

- Unidirectional data flow; immutable UI state; ViewModel screen logic;
  repository abstraction; no direct API calls from composables.
- Room is the single source of truth for chat data. Schema changes require a
  numbered `Migration` — never destructive recreation.
- DataStore holds only non-sensitive settings (+ the encrypted key blob).
- Structured coroutine cancellation: cancelling collection must cancel the
  OkHttp call.
- The SSE parser (`core/network/sse/`) stays pure Kotlin and independently
  unit-testable — no OkHttp/Android imports in it.
- No business logic inside animation components.
- Package layout follows `ARCHITECTURE.md`; features live under `feature/`,
  shared code under `core/`.

## Arena integration rules

- Constants live in `core/network/ArenaEndpoints.kt` only.
- Send only documented fields: `model`, `messages`, `stream`, `max_tokens`.
  `max_tokens` is always set (Arena returns 422 `billing_unbounded_request`
  without an upper bound).
- Parse `error.code`, `trace_id`, `billing_url`, and `Retry-After` — never map
  errors from HTTP status alone.
- Streaming must tolerate: partial UTF-8, multi-event reads, CRLF, comments,
  missing `[DONE]` (→ interrupted, preserving partial text).
- Never invent reasoning content. Render reasoning only if the server streams
  it; otherwise show only the processing indicator.
- Do not log Authorization headers or request bodies.

## Build, test, CI

- **GitHub Actions is the primary build environment** (development happens
  from an Android phone). Workflow: `.github/workflows/android.yml`.
  - Builds the debug APK on every push and on manual `workflow_dispatch`.
  - Runs JVM unit tests before assembling; uploads the APK artifact
    `anox-debug-apk`.
- Local equivalent (requires JDK 17 + Android SDK 35):
  - `./gradlew testDebugUnitTest` — unit tests
  - `./gradlew assembleDebug` — debug APK
- Dependency versions are pinned in `gradle/libs.versions.toml`. Change them
  only after verifying compatibility on CI. Keep versions mutually compatible
  and stable; do not add unnecessary libraries.
- Wrapper checksum is pinned in `gradle/wrapper/gradle-wrapper.properties`.

## Testing expectations

- New networking/parsing/storage logic ships with JVM unit tests in the same
  change. Use `Fixtures.kt` + MockWebServer — never live Arena calls in tests.
- Resolve all CI failures before starting the next milestone.
- Do not proceed to the next milestone until the current one is complete and
  reviewed (see `ROADMAP.md` acceptance criteria and `PROGRESS.md`).

## Working agreement

- Update `PROGRESS.md` at the end of every milestone/session: completed work,
  decisions, pending tasks, known issues.
- Keep `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, `ROADMAP.md` accurate as the
  code evolves — docs drift is a defect.
- When choosing between a new feature and improving an existing interaction,
  **prioritize quality**.
