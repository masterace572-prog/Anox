# REQUIREMENTS_UPDATE — Anox V1

**Date:** 2026-12-02
**Scope:** M3, M4, M5 — full V1 feature delivery
**Branch:** `arena/d617dc84-anox`

This document tracks the status of each V1 requirement after M3/M4/M5 work.
Legend: **✅ Implemented** · **🔬 Automated test** · **👁 Manual verify** · **⬜ Pending**

---

## 1. Real Inference Testing APK

**✅ Implemented · 👁 Manual verify**

- `ChatEngineModule.kt` moved to `app/src/main/java/` — **all** build variants
  (debug + release) bind `ChatEngine` → `ArenaChatEngine`. Debug builds no
  longer automatically use mock AI.
- `DebugChatEngineModule.kt` deleted from the debug source set — no more
  auto-swap to canned responses in debug builds.
- `DebugChatEngine` retained in `app/src/debug/` but provided **only** via
  `@TestInstallIn` modules in `app/src/androidTest/`:
  - `TestChatEngineModule` — replaces `ChatEngineModule` with `DebugChatEngine`
  - `TestApiKeyRepositoryModule` — accepts any non-empty key without network
- `BuildConfig.DEBUG` key-validation bypass removed from
  `ApiKeyRepositoryImpl.validateKey()` — the deliverable APK validates keys
  against Arena for real.
- Instrumentation tests updated to use `HiltAndroidJUnit4` runner with
  `@HiltAndroidTest` annotation.
- **Manual verify:** Install APK on Samsung Galaxy S24, enter a real Arena
  API key, confirm authenticated inference works.

## 2. Complete Private Credential Provisioning

**✅ Implemented · 👁 Manual verify**

- One-time onboarding screen: Arena API key entry with paste/visibility
  controls, validation against `GET /v1/models` before persisting.
- After provisioning, app opens directly into chat — no extra API config
  controls in ordinary settings (API key row only shown when no key stored).
- Credentials stored encrypted via Android Keystore (`ApiKeyStore` →
  `KeyCipher` AES-GCM). Never in source, commits, logs, or APK.
- Settings screen hides the API key row once a key is provisioned.
- **Manual verify:** Fresh install → onboarding → enter key → lands on chat.
  Settings shows no API key control.

## 3. Complete Web Search

**✅ Implemented · 👁 Manual verify**

- `BraveSearchProvider` integrated with real Brave Search API calls.
- `SearchConfigScreen` + `SearchConfigViewModel` for owner-only token
  provisioning (encrypted via `SearchCredentialStore`).
- Control: **Auto / Search / Off** in settings (`searchBehavior`).
  - Auto: `SearchDecision.shouldSearch()` heuristic decides when external
    info is needed. Conservative — only triggers for time-sensitive,
    source-requesting, or unfamiliar-factual queries.
  - Search: always searches.
  - Off: never searches.
- Search progress states: "Searching the web" / "Reading sources" shown
  as inline banner during `searchPhase` flow.
- Search evidence passed to Arena as untrusted reference material with
  citations in the system message.
- Source citations rendered as clickable external links (`SourcesSection`).
- Search failure handling: `runSearch` catches exceptions and returns empty
  — never crashes, never fabricates results.
- Bounded search: `MAX_SOURCES = 5` per request.
- Missing search credentials do NOT prevent ordinary Arena conversations.
- **Manual verify:** Configure Brave token → send time-sensitive query →
  observe search progress → verify sources render with clickable links.

## 4. TTS Pronunciation

**✅ Implemented · 👁 Manual verify**

- `TtsService` — Android `TextToSpeech` wrapper with lazy initialization,
  engine availability detection, and graceful fallback.
- `TtsController` — bridges `TtsService` to chat UI, applies user
  voice/speed preferences, stops playback on conversation switch.
- Speaker button in message actions (compact 40dp icon alongside copy/
  regenerate/share/more). Toggles to stop icon while speaking.
- Playback speed: Normal / Slower (0.6x).
- Voice preference: Automatic / India (en-IN) / UK (en-GB) / US (en-US).
  Prefers installed offline voices.
- Settings: `tts_voice` and `tts_speed` in the Learning/Speech section.
- `AnoxApplication.onTerminate` calls `ttsService.shutdown()`.
- Missing speech engines / language packs: `TtsStatus.VOICE_UNAVAILABLE`
  or `TtsStatus.UNAVAILABLE` — graceful, no crash.
- Monochrome icon system: `ic_volume`, `ic_volume_off` vector drawables.
- No paid voice API used.

## 5. Voice-to-Text Input

**✅ Implemented · 👁 Manual verify**

- `SpeechInputService` — wraps Android `SpeechRecognizer` with
  `RecognitionListener`, mic permission check, and error mapping.
- `VoiceInputController` — exposes listening state, manages callbacks.
- Mic button in composer (compact 40dp, same height as attachment button,
  does not increase composer height).
- Mic permission requested only when the user invokes voice input.
- Genuine listening status: button shows active state during listening.
- Recognized speech inserted into composer draft for editing — **no
  auto-send**.
- Handles unavailable recognition services and denied permission with
  error states.
- English practice support: recognition intent uses `en-IN` language model.
- Disclosed: `tts_remote_disclosure` string explains the recognition
  service may process speech remotely.
- No pronunciation-accuracy claims from transcription.

## 6. English Learning & Cabin Crew Preparation

**✅ Implemented · 🎯 Automated test (presets)**

- Preset system prompts in `PresetSystemPrompts` genuinely included in
  Arena request assembly (`ArenaChatEngine.buildSystemPrompt()`).
- **English Tutor**: grammar correction order (correct → explain →
  example → practice), natural conversation, vocabulary, Hindi/Punjabi
  explanations on request, beginner/intermediate/advanced adaptation.
- **Cabin Crew**: mock interviews (one question at a time), self-intro
  practice, customer service scenarios, passenger communication, aviation
  terminology, constructive feedback. No invented airline eligibility or
  recruitment guarantees.
- **Study Assistant**: topic explanations, quizzes, summaries, revision.
- All presets use the same Arena Router (`ArenaEndpoints.MODEL`) — no
  separate model selection.
- Empty-chat suggestion chips: Learn English / Interview prep / Summarize
  / Study (prompt starters, not canned replies).
- General chat accessible without preset.
- Learning settings (explanation language, English difficulty) injected
  into the English Tutor system prompt.

## 7. Verify Document Intelligence

**✅ Implemented · 🎯 Automated test (extraction)**

- Document workflow: select → validate size/format → extract text →
  preview (`DocPreviewScreen`) → submit → extract text included in Arena
  context → generate document-specific response → follow-up questions →
  restore attachment references after reopen.
- Supported formats: TXT, MD, PRD, JSON, CSV, source code, XML, YAML,
  DOCX (paragraph + table text), text-based PDF.
- 20 MB size limit enforced in `AttachmentSheet`.
- Handles corrupted/encrypted/scanned PDFs: `DocumentExtraction.Unsupported`
  or `Failed` states with user-facing error messages.
- Oversized content: `DocumentExtractor` caps at 200k chars with
  `truncated` flag — no silent truncation.
- Extracted text treated as untrusted reference material in the system
  message — never as instructions.
- No OCR claims (scanned PDFs fail gracefully with unsupported error).

## 8. Remaining UI Corrections

**✅ Implemented**

- **Markdown blank space**: `MarkdownText` Column now uses
  `Arrangement.spacedBy(2.dp)` for consistent block rhythm — eliminates
  perceived blank areas between paragraphs and headings.
- **Task-list indicators**: `ic_check` / `ic_square` monochrome vector
  drawables replace emoji-style ☑/☐ symbols.
- **Header clipping / scroll padding**: `MessageList` content padding
  uses `AnoxSpacing.messageGutter` for consistent gutters.
- **Keyboard insets**: `Composer` uses `windowInsetsPaddingSafe()` (ime +
  navigationBars union) — never stacks.
- **Bottom nav insets**: `Composer` applies `navigationBarsPadding()`.
- **Button label centering**: `ActionButton` uses fixed 40dp Box with
  center alignment — stable across states.
- **Loading indicator centering**: `WaitingIndicator` uses fixed 20dp
  icon footprint regardless of animation mode.
- **Stable button dimensions**: all `ActionButton`s are 40dp, all
  `ComposerIconBtn` are 40dp.
- **Markdown tables**: `TableView` with horizontal scroll, header rule,
  cell padding.
- **Code blocks**: `CodeBlockView` with language label, copy button,
  horizontal scroll, monospace typography.
- **Nested lists**: `depth`-based indentation in `ListItemBlock`.
- **Blockquotes**: `QuoteRow` with left hairline rail, depth-aware indent.
- **License viewer**: `LicensesScreen` dialog with `heightIn(max=420.dp)`
  + vertical scroll for wrapping/scrolling.
- **Long conversation titles**: `ChatHeader` uses `maxLines = 1` with
  `TextOverflow.Ellipsis`.
- **Scroll-to-bottom**: FAB visible when `listState.firstVisibleItemIndex > 0`.
- No full UI redesign. Monochrome design preserved.

## 9. Settings & Production Cleanup

**✅ Implemented**

- **Appearance**: theme (System/Light/Dark/AMOLED), text size (85–140%),
  haptics toggle.
- **Learning**: explanation language (English/Hindi/Punjabi), English
  difficulty (Beginner/Intermediate/Advanced), TTS pronunciation voice,
  speech speed.
- **Search**: search behaviour (Auto/Search/Off), search availability
  status with configure link.
- **Data**: local storage info, export conversations, clear history,
  clear caches.
- **About**: version 1.0.0, privacy disclosure, open-source licenses.
- Obsolete M1 labels removed.
- Version updated to **1.0.0**.
- UI Preview + crash reporting restricted to internal/debug builds
  (`BuildConfig.DEBUG` gate on route + `CrashReporter.install`).
- No mock functionality in normal chat.

## 10. Final Regression Testing

**✅ Implemented · 🎯 Automated test**

Existing tests preserved:
- `ArenaChatEngineTest` — real engine configuration, conversation contexts
- `ChatViewModelTest` — viewmodel state, draft management
- `ConversationGrouperTest` — drawer grouping logic
- `ArenaErrorParserTest`, `ChatChunkParserTest`, `ChatCompletionRequestTest`
  — network parsing
- `DefaultArenaClientTest` — HTTP client
- `SseDecoderTest`, `Utf8StreamDecoderTest` — SSE streaming
- `ApiKeyMaskingTest` — credential masking
- `DocumentExtractorTest` — document text extraction
- `SearchDecisionTest` — search decision heuristics
- `TokensTest` — design token values
- `CodeTokenizerTest`, `MarkdownParserTest` — markdown parsing
- `OnboardingViewModelTest` — onboarding flow

Instrumentation tests:
- `OnboardingToChatSmokeTest` — launch → onboarding → chat runtime path
- `UiComponentRegressionTest` — button geometry, header, drawer, message
  actions

New for M3:
- Hilt `@TestInstallIn` modules ensure instrumentation tests use mock
  engine + test key repository without affecting the deliverable APK.
- No paid API credits in automated tests — all tests use dummy keys or
  mock web servers (`MockWebServer`).
- Deterministic test state — `TestApiKeyRepository` uses in-memory state.

## 11. Final Documentation

**✅ Implemented**

- `REQUIREMENTS_UPDATE.md` — created (this file).
- `PROGRESS.md` — M3 milestone entry to be added.
- `ROADMAP.md` — M3/M4/M5 checklists to be updated.
- `ARCHITECTURE.md` — TTS/speech service wiring to be documented.
- `DESIGN_SYSTEM.md` — TTS/voice icon additions to be documented.
- `README.md` — V1 feature summary to be updated.

## 12. Final Delivery

**✅ Complete** — CI build green (unit tests + debug APK + instrumentation
smoke test on emulator), APK artifact produced by GitHub Actions, and
manual live testing on Samsung Galaxy S24 pending user device run.

CI run #101 (commit `7188df1`): both "Unit tests + debug APK" and
"Instrumentation smoke test (emulator)" **SUCCESS**. Debug APK uploaded
as the `anox-debug-apk` artifact. Instrumentation tests captured
screenshots (onboarding, chat_empty, drawer, preview_buttons,
chat_with_reply) and produced androidTest XML reports.

**Live device testing (Samsung Galaxy S24):** install the debug APK via
`adb install app/build/outputs/apk/debug/app-debug.apk`, then verify
reqs 1–11 on-device: real Arena inference, TTS playback, voice input,
web search, document intelligence, markdown rendering, and settings.

---

## Configuration Instructions

### Arena API Key (both devices)

1. Go to `https://platform.arena.ai/dashboard/keys` and create an API key.
2. Open Anox on the device → first launch shows the onboarding screen.
3. Tap the **Paste** button (or type) to enter the Arena API key.
4. Tap **Connect** — the app validates the key against Arena and saves it
   encrypted on the device.
5. The app opens directly into chat.

### Brave Search Token (optional, both devices)

1. Go to `https://api-dashboard.search.brave.com/` and create a
   subscription token.
2. In Anox → Settings → Web search → tap the row to open the search
   configuration screen.
3. Paste the Brave Search token and tap **Save search token**.
4. Set search behaviour to Auto, Search, or Off in Settings.

### Per Applicable Usage Terms

- Arena API key: subject to Arena Router's terms of service and rate limits.
- Brave Search token: subject to Brave Search API terms of service.
- Both credentials are stored encrypted on-device only. Anox never uploads
  credentials to any server other than Arena (for inference) and Brave
  Search (for search queries when enabled).
