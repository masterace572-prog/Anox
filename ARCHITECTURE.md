# ARCHITECTURE — Anox

Technical architecture and Arena API integration reference.
Maintained alongside the code; drift is a defect.

## 1. Stack

| Layer | Choice |
| --- | --- |
| Language | Kotlin 2.0.21 (JVM target 17) |
| UI | Jetpack Compose (BOM 2024.09.03) + customized Material 3 |
| Architecture | MVVM + Repository, unidirectional data flow |
| Async | Kotlin Coroutines 1.9.0 + StateFlow |
| HTTP | OkHttp 4.12.0 |
| Serialization | Kotlinx Serialization 1.7.3 |
| Streaming | Server-Sent Events (custom pure-Kotlin parser) |
| Database | Room 2.6.1 (schema export enabled) |
| Preferences | Jetpack DataStore (Preferences) 1.1.1 |
| DI | Hilt 2.52 |
| Navigation | Navigation Compose 2.8.5 (activated in M1/M2) |
| Animations | Compose Animation + Lottie Compose 6.6.2 |
| Build | Gradle 8.9 (wrapper, SHA-256 pinned) + AGP 8.7.3, Kotlin DSL |
| Min/Target SDK | 26 (Android 8.0) / 35 |

All versions are pinned in `gradle/libs.versions.toml` and were verified to
exist on Google Maven / Maven Central before use.

## 2. Module and package layout

Single Gradle module (`:app`) with PRD §21 package structure under
`com.anox.ai`:

```
com.anox.ai
├── AnoxApplication.kt          # @HiltAndroidApp
├── MainActivity.kt             # single-activity Compose host
├── core/
│   ├── network/                # Arena client, DTOs, error model
│   │   └── sse/                # pure-Kotlin SSE + UTF-8 decoders
│   ├── database/               # Room entities, DAOs, database
│   ├── security/               # Keystore AES-GCM cipher, key store, masking
│   └── designsystem/           # Anox Mono theme + foundation shell
├── data/
│   ├── local/                  # SettingsDataStore
│   ├── mapper/                 # entity <-> domain mappers
│   └── repository/             # repository implementations
├── domain/
│   ├── model/                  # immutable models (Conversation, Message, ...)
│   └── repository/             # repository interfaces
├── di/                         # Hilt modules (Storage, Network, Repository)
├── feature/                    # screens — added in M1+
└── navigation/                 # NavHost — added in M1+
```

Rules: `core/network/sse` has zero Android/OkHttp imports; domain has zero
framework imports; composables never call the network directly.

## 3. Arena API integration (verified)

Verified 2026-12-02 against the official documentation:
`https://platform.arena.ai/docs/api`, `/docs/errors`, `/docs` (quickstart).

### 3.1 Confirmed facts

- **Base URL**: `https://api.arena.ai/v1` (OpenAI-compatible).
- **Endpoint**: `POST /v1/chat/completions` (OpenAI Chat Completions format).
  Also available: `/v1/responses`, `/v1/messages` (Anthropic), `GET /v1/models`.
- **Router model**: `coding-router-preview` — correct and current.
  Responses report `"model": "arena-router"` and header
  `X-Arena-Routing-Mode: router`; **the served model is never exposed**.
- **Auth**: `Authorization: Bearer <key>`.
- **Streaming**: `"stream": true` → SSE. Arena does not document its SSE frame
  layout beyond OpenAI compatibility; Anox assumes the standard
  `data: {chat.completion.chunk}` + `data: [DONE]` contract and verifies it at
  runtime in the app (M2). Parser is tolerant of both shapes' common variants.
- **`max_tokens` is mandatory in practice**: missing cost bound →
  HTTP 422 `billing_unbounded_request`. Anox always sends
  `max_tokens = 4096` (PRD-proposed default; re-verify in M2).
- **Error envelope** (all endpoints):
  `{ "error": { "code", "message", "type", "trace_id", "billing_url"? } }`.
  Every response also carries `X-Arena-Trace-ID`.
- **429**: includes `Retry-After` (seconds), `X-Arena-Rate-Limit-Dimension`,
  `X-RateLimit-Limit`, `X-RateLimit-Remaining`. Rate-limited requests are
  **not charged**. All keys of a workspace share one limit.
- **402 codes**: `paid_credits_required`, `out_of_credits`,
  `insufficient_credits_for_request`, `insufficient_credits`.
- **403 codes**: `organization_denied`, `organization_model_restricted`,
  `organization_client_restricted` (workspace limited to approved clients —
  relevant risk, see §3.3).
- **5xx**: `upstream_error` (provider failed); Arena does **not** fall back to
  another model — retries are the client's job.
- **Auth check**: `GET /v1/models` validates a key without generating a
  response (no credits). It does not guarantee router inference succeeds.
- **Router capacity** (from Arena's OpenCode portal docs, secondary source):
  context ≈ 1,000,000 tokens, output ≈ 128,000 tokens.
- **Reasoning**: `coding-router-preview` is listed with `reasoning: false` and
  "offers no reasoning levels" (secondary sources). No user-visible reasoning
  summary is documented → Anox shows only the processing indicator unless the
  stream actually carries `delta.reasoning_content`/`delta.reasoning`
  (parsed-if-present, never fabricated). Re-verify at runtime in M2.

### 3.2 Request/response contract implemented

```jsonc
POST /v1/chat/completions
Authorization: Bearer <key>
Content-Type: application/json
Accept: text/event-stream            // streaming only

{
  "model": "coding-router-preview",
  "messages": [
    {"role": "system", "content": "<Anox system prompt>"},
    {"role": "user",   "content": "<message>"}
  ],
  "stream": true,
  "max_tokens": 4096
}
```

### 3.3 Technical risks & unsupported requirements

| # | Risk | Mitigation |
| --- | --- | --- |
| 1 | Router is "tuned for coding tools… outside a coding tool it may give unexpected results" (official docs). Anox is a general chat app. | M2 smoke tests must evaluate general-chat quality; report to user; no alternative provider allowed by PRD. |
| 2 | Keys restricted to approved clients return 403 `organization_client_restricted` when called from Anox. | Error mapping surfaces "Arena access restricted" with diagnostics; connection test reports the exact code. |
| 3 | SSE frame layout undocumented (assumed OpenAI standard). | Parser tolerant + runtime verification in M2; MockWebServer fixtures pin assumed behavior. |
| 4 | Reasoning summaries not documented for the router. | Parse-if-present only; never fabricate; processing indicator otherwise (PRD 5.4). |
| 5 | `max_tokens=4096` is PRD-proposed, not verified against current router limits. | Single constant in `ArenaEndpoints`; verify in M2 smoke tests. |
| 6 | Arena does not fail over on provider errors (502/503/504). | Typed retryable classification + bounded backoff (M2); never continuous retry. |
| 7 | Terms: preview service; input/output may be used by Arena and upstream providers. | Disclosure on first-launch screen (PRD §8); privacy copy in settings (M2). |
| 8 | No local build toolchain in the dev sandbox (no JDK/Android SDK). | GitHub Actions is the build/test environment; CI is source of truth for green builds. |

Unsupported/unverified capabilities are **not** assumed: no image input, no OCR,
no tool calls, no token-usage UI, no server-side conversation memory.

## 4. Streaming pipeline

```
OkHttp response.body.source()
   └─ 8 KB reads → Utf8StreamDecoder (incremental UTF-8, U+FFFD on invalid)
        └─ SseDecoder (WHATWG SSE: lines, CRLF, comments, multi-line data)
             └─ ChatChunkParser (JSON chunk | [DONE] | malformed)
                  └─ ChatStreamEvent (ContentDelta / ReasoningDelta /
                       Completed / Done / Interrupted / Failure)
                       └─ channelFlow → ViewModel (30-60 ms batched UI flush)
```

- Cancellation: collector cancellation → `awaitClose { call.cancel() }` — the
  HTTP call dies immediately (PRD 5.3).
- EOF before `[DONE]` → `Interrupted(hadPartialContent)` — partial text is
  preserved and marked (PRD 16.4).
- HTTP error before stream → single `Failure(ArenaApiError)`.
- Mid-stream `{"error":...}` payload → `Failure`.
- The UI layer batches deltas every ~30-60 ms (M2) so the screen never
  recomposes per token.

## 5. Error handling (PRD 16)

`ArenaApiError` = kind + status + `error.code` + message + trace id +
`Retry-After` + billing URL + timestamp. `userFacingMessage()` implements the
PRD §16.2 table; `diagnostics()` implements "Copy error details" and contains
only non-sensitive fields (never prompts/keys/documents). Classification uses
status first, `error.code` second (verified code table in `ArenaErrorParser`).

Rate limits: `retryAfterSeconds` drives the countdown and disables resubmit;
retries (M2) use bounded exponential backoff, never continuous.

## 6. Storage (PRD 18)

- **Room** (`anox.db`, v1): `conversations`, `messages`, `attachments` with
  cascade deletes, indices on `(conversationId, createdAt)`. Schema exported to
  `app/schemas/`. Future changes = numbered migrations.
- **DataStore** (`anox_prefs`): theme mode (default DARK), text scale, haptics,
  and the **encrypted** API key blob (ciphertext only).
- Attachments (M3) live in private app storage; only paths in Room.

## 7. Security (PRD 20)

- API key: entered at runtime → `KeyCipher` (Android Keystore, AES-256-GCM,
  random IV per encryption, payload = Base64(IV‖ciphertext)) → DataStore.
  Never logged, never in Room/BuildConfig, removable/rotatable.
- HTTPS only; `network_security_config` disables cleartext and uses system
  trust anchors; default OkHttp certificate validation (never bypassed).
- `android:allowBackup="false"` — no cloud backup of any stored data.
- Only permission: `INTERNET`.

## 8. DI (Hilt)

- `StorageModule` — DataStore, Room database, DAOs.
- `NetworkModule` — OkHttpClient (15 s connect / 120 s read / 30 s write,
  no call timeout), Json, `ArenaClient` binding, `ApiKeyProvider` → `ApiKeyStore`.
- `RepositoryModule` — Chat/Settings/ApiKey repository bindings.

## 9. Concurrency & lifecycle

- One active inference request at a time (V1, PRD §11) — enforced at the
  ViewModel layer in M2.
- Structured cancellation everywhere; no background services; no work at app
  start beyond Hilt init (cold-start target < ~1.5 s).
- Partial text and drafts survive process death via Room; interrupted states
  are recoverable (M2).

## 4. TTS & Speech Services (M3)

### 4.1 TTS Service

`core/tts/TtsService.kt` wraps Android's `TextToSpeech` engine:

- **Lazy initialization**: `ensureInitialized()` creates the engine once per
  process; safe to call repeatedly.
- **Status flow**: `UNINITIALIZED` → `READY` / `VOICE_UNAVAILABLE` /
  `UNAVAILABLE`. UI reacts to availability.
- **Voice selection**: `TtsVoice` (AUTO/INDIA/UK/US) maps to `Locale`
  variants. Prefers installed offline voices.
- **Speed**: `TtsSpeed.NORMAL` (1.0x) / `SLOWER` (0.6x).
- **Lifecycle**: `shutdown()` called from `AnoxApplication.onTerminate()`.
- **Playback**: `speak(text, messageId, speed, voice)` stops current
  playback and starts new. `stopSpeak()` halts playback immediately.
- **No paid API**: uses platform TTS only.

### 4.2 Voice Input Service

`core/speech/SpeechInputService.kt` wraps Android's `SpeechRecognizer`:

- **Availability check**: `isRecognitionAvailable` before starting.
- **Permission**: `hasMicPermission` checked on invoke (not before).
- **Recognition lifecycle**: `onReady` → `onListeningStarted` →
  `onListeningEnded` → `onResult` or `onError`.
- **Error mapping**: maps `SpeechRecognizer` error codes to `SpeechError`
  sealed interface.
- **No auto-send**: recognized text is returned to the UI for editing.
- **Disclosure**: UI informs the user that the recognition service may
  process speech remotely.

### 4.3 DI Wiring

`di/SpeechModule.kt` provides both services as `@Singleton`:

- `TtsService` — injected into `TtsController` and `AnoxApplication`
- `SpeechInputService` — injected into `VoiceInputController`

`TtsController` and `VoiceInputController` are `@Singleton` beans that
bridge the core services to the Compose UI, exposed via
`AnoxApplication.ttsController` and `AnoxApplication.voiceInputController`.

### 4.4 ChatEngine Source Set Strategy (M3)

`ChatEngineModule.kt` lives in `app/src/main/java/` so ALL build variants
bind `ChatEngine` → `ArenaChatEngine`. Debug builds no longer automatically
use mock AI.

Instrumentation tests use `@TestInstallIn` modules in
`app/src/androidTest/`:

- `TestChatEngineModule` — replaces `ChatEngineModule` with
  `DebugChatEngine` (canned responses, seeded history)
- `TestApiKeyRepositoryModule` — replaces `ApiKeyRepositoryImpl` with a
  test implementation that accepts any non-empty key

These modules are compiled ONLY into instrumentation test APKs and never
reach a normal debug or release APK.
