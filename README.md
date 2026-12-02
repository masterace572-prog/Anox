# Anox

Premium, minimal, local-first AI chat application for Android — built with
Kotlin and Jetpack Compose, powered exclusively by the Arena AI Router.

- **Requirements**: `PRD.md` (primary source of product requirements)
- **Architecture & Arena API**: `ARCHITECTURE.md`
- **Visual identity**: `DESIGN_SYSTEM.md`
- **Milestones**: `ROADMAP.md` · **Session log**: `PROGRESS.md`
- **Development rules**: `AGENTS.md`

## Highlights

- Single provider: Arena Router (`coding-router-preview`) — no model selector,
  no backend, no accounts.
- Real-time SSE streaming with an independently tested pure-Kotlin parser.
- Room + DataStore local storage; API key encrypted with Android Keystore
  (AES-GCM) and entered at runtime — never committed.
- Strict monochrome "Anox Mono" design: matte black/white, no gradients.

## Building

GitHub Actions is the primary build environment:

1. Push to any branch (or run the **Android CI** workflow manually:
   Actions → Android CI → Run workflow).
2. Download the **`anox-debug-apk`** artifact from the workflow run.

Locally (JDK 17 + Android SDK 35 required):

```bash
./gradlew testDebugUnitTest   # JVM unit tests
./gradlew assembleDebug       # debug APK → app/build/outputs/apk/debug/
```

## Status

M0 (project foundation) complete: CI green — 70/70 unit tests, debug APK
artifact published on every push. Details in `PROGRESS.md`.
