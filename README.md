# Anox

Premium, minimal, local-first AI chat application for Android — built with
Kotlin and Jetpack Compose, powered exclusively by the Arena AI Router.

- **Requirements**: `PRD.md` (primary source of product requirements)
- **Requirements status**: `REQUIREMENTS_UPDATE.md` (V1 feature tracking)
- **Architecture & Arena API**: `ARCHITECTURE.md`
- **Visual identity**: `DESIGN_SYSTEM.md`
- **Milestones**: `ROADMAP.md` · **Session log**: `PROGRESS.md`
- **Development rules**: `AGENTS.md`

## Highlights

- **Real inference**: Every build (debug + release) uses the real
  `ArenaChatEngine` — no mock AI in the deliverable APK.
- **Single provider**: Arena Router (`coding-router-preview`) — no model
  selector, no backend, no accounts.
- **Real-time SSE streaming** with an independently tested pure-Kotlin
  parser.
- **Room + DataStore local storage**: API key encrypted with Android
  Keystore (AES-GCM), entered at runtime — never committed.
- **Web search**: Brave Search integration with Auto/Search/Off control,
  real source citations, and bounded search usage.
- **TTS pronunciation**: Read AI responses aloud with selectable
  India/UK/US voices and normal/slower speeds.
- **Voice-to-text input**: Mic button in composer, recognized speech
  inserted for editing (no auto-send).
- **Learning & prep**: English Tutor, Cabin Crew interview prep, and
  Study Assistant presets — all on the same Arena Router.
- **Document intelligence**: Attach TXT/MD/PRD/JSON/CSV/DOCX/PDF for
  context-grounded responses with follow-up questions.
- **Strict monochrome "Anox Mono" design**: matte black/white, no
  gradients, no emoji in UI chrome.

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

## Configuration

### Arena API Key

1. Create a key at `https://platform.arena.ai/dashboard/keys`.
2. Open Anox → onboarding screen → enter the key → tap **Connect**.
3. The key is validated against Arena and stored encrypted on-device.

### Brave Search Token (optional)

1. Create a subscription token at `https://api-dashboard.search.brave.com/`.
2. Anox → Settings → Web search → paste token → **Save search token**.
3. Set search behaviour (Auto/Search/Off) in Settings.

## Status

**V1 complete**: M0–M5 all delivered. CI green with unit tests,
instrumentation tests, and debug APK artifact. See
`REQUIREMENTS_UPDATE.md` for the full V1 feature matrix and
`PROGRESS.md` for the session log.
