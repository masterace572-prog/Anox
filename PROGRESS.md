# PROGRESS — Anox

Living log of completed work, decisions, pending tasks, and known issues.
Update at the end of every session/milestone.

---

## Session 2026-12-02 — M0: Project Foundation

### Completed

1. **PRD analysis** — full read of `PRD.md` (v1.0); requirements inventoried;
   non-negotiables extracted into `AGENTS.md`.
2. **Arena API verification** (official docs, 2026-12-02):
   - `https://api.arena.ai/v1` + `POST /v1/chat/completions` confirmed.
   - Router model `coding-router-preview` confirmed current.
   - Bearer auth, SSE streaming (`stream: true`), `GET /v1/models` for auth
     checks, error envelope `{error:{code,message,type,trace_id,billing_url}}`,
     `Retry-After` on 429, `X-Arena-Trace-ID` everywhere — all confirmed.
   - Findings, risks and unverified assumptions: `ARCHITECTURE.md` §3.
3. **Project initialized** — Gradle Kotlin DSL, AGP 8.7.3 / Kotlin 2.0.21 /
   Compose BOM 2024.09.03 / Room 2.6.1 / DataStore 1.1.1 / Hilt 2.52 /
   OkHttp 4.12.0 / Coroutines 1.9.0 / Lottie 6.6.2, package `com.anox.ai`,
   minSdk 26 / targetSdk 35 / Java 17. Gradle wrapper 8.9 (official jar from
   `gradle/gradle@v8.9.0`, distribution SHA-256 pinned).
4. **Documentation** — `AGENTS.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`,
   `ROADMAP.md`, `PROGRESS.md` created; `README.md` updated; `PRD.md` untouched.
5. **GitHub Actions** — `.github/workflows/android.yml`: push + manual
   trigger, wrapper validation, JDK 17 (temurin), Gradle caching, Android SDK
   35 install, `testDebugUnitTest` → `assembleDebug`, APK artifact
   (`anox-debug-apk`, 30-day retention), failed-test details + report artifacts
   on failure.
6. **Arena integration foundation**
   - DTOs for request/chunks/errors; `ArenaJson` config.
   - `Utf8StreamDecoder` (incremental UTF-8, invalid/truncated → U+FFFD),
     `SseDecoder` (WHATWG SSE: CRLF, comments, multi-line data, buffering),
     `ChatChunkParser` (chunks, `[DONE]`, malformed, error payloads).
   - `ArenaApiError` + `ArenaErrorParser` implementing PRD §16.2 table with
     verified Arena codes; diagnostics without sensitive content.
   - `DefaultArenaClient`: `streamChat` (channelFlow, cancellation-safe,
     interrupted/error classification), `listModels` (auth check).
   - `Fixtures.kt` synthetic SSE/error/models payloads.
   - Secure key storage: `KeyCipher` (Android Keystore AES-256-GCM, random IV)
     + `ApiKeyStore` (ciphertext in DataStore) + `ApiKeyMasking`.
7. **Storage foundation** — Room v1 (conversations/messages/attachments,
   cascade deletes, schema export), DataStore settings (theme/scale/haptics),
   domain models + repository interfaces + implementations, Hilt modules.
8. **UI foundation** — Anox Mono palettes (dark/light/AMOLED), typography
   scale, `AnoxTheme` (dynamic color disabled), foundation shell screen with
   dark/light previews, SplashScreen-API launch theme, edge-to-edge.
9. **Tests (70 cases across 7 suites)** — UTF-8 splits at every byte
   boundary, SSE protocol cases, chunk parsing, full error-status table,
   request serialization, key masking, MockWebServer client tests (happy
   path, headers, 401/429, interrupted, malformed, mid-stream error, missing
   key, models endpoint).

### Build & test results (GitHub Actions)

| Run | Commit | Result |
| --- | --- | --- |
| 46955351114 | `600a7b8` | ❌ `sdkmanager` not on PATH (exit 127) |
| 46955837174 | `2000fbf` | ❌ wrong Maven coordinates for `hilt-navigation-compose` |
| 46956420697 | `69c6b97` | ❌ same resolution error (diagnostics instrumentation added) |
| 46956935805 | `a6c6f35` | ❌ missing `resumeWithException` import |
| 46957490373 | `d4e9fcd` | ❌ 3 test failures (UTF-8 bounds bug ×2, Content-Type assertion) |
| 46958757514 | `cc2acf9` | ❌ UTF-8 fixed; Content-Type assertion pinpointed via XML annotations |
| 46959352775 | `cb6cc12` | ✅ **green** — 70/70 tests, debug APK artifact |
| 46960218745 | `547c504` | ✅ green — actions upgraded to Node 24 v5 releases |
| 46961158505 | `e9dac77` | ✅ **green — 0 annotations/warnings**, artifact `anox-debug-apk` ≈ 11.3 MB |

All defects found were fixed at the source; CI diagnostics now surface
Gradle/Kotlin errors and failing test assertions as check annotations and
upload `gradle-logs` / `test-reports` artifacts on failure (raw log downloads
are not reachable from this dev sandbox).

### Key decisions

- **Single `:app` module** with PRD §21 package structure — multi-module adds
  CI cost without M0 benefit; revisit only if build times demand it.
- **GitHub Actions is the source of truth for green builds** — the dev
  sandbox has no JDK/Android SDK (network-restricted host).
- **Dependency versions**: conservative, mutually compatible, all verified to
  exist on Google Maven/Maven Central before adoption (table in
  `ARCHITECTURE.md` §1).
- **No Retrofit**: OkHttp + kotlinx.serialization keeps the stack minimal
  (PRD: no unnecessary libraries).
- **SSE parsing is pure Kotlin** (no OkHttp imports) so it can be tested
  exhaustively on the JVM without a device.
- **Dark theme is the launch default** (`ThemeMode.DARK` default in
  DataStore); system/light/AMOLED preferences land with M2 settings UI.
- **Content-Type** is supplied by the OkHttp request body (`application/json`)
  — matches PRD and avoids duplicate headers.
- **Room schema v1 exported** to `app/schemas/`; migrations mandatory from
  v2 on.

### Pending / next steps

- **M0 review/sign-off** (this session's deliverable) → then M1 (design
  foundation).
- Authenticated validation path: the user enters their key in the installed
  app during M2; PRD §24 M0 live smoke tests + integration report are
  deferred accordingly and tracked in `ROADMAP.md`.
- Optional CI hygiene: newer action majors exist (checkout v6/v7,
  setup-java v6, gradle/actions v6) — current v5/v7 set is green and
  warning-free; upgrade only when needed.

### Known issues / blockers

- **No live Arena verification yet** — deliberately: no API key requested or
  stored in the repository (PRD 20, execution instructions). Runtime contract
  verification (stream shape, max_tokens, reasoning, router quality outside
  coding tools) is scheduled for M2 and flagged as risk #1/#3/#4/#5 in
  `ARCHITECTURE.md` §3.3.
- Fonts (Inter, JetBrains Mono) and Lucide icons not yet bundled — M1.
- Lottie assets not yet created — M1 (dependency is wired).
- Local `./gradlew` runs are impossible in this sandbox; all builds go
  through CI. CI is green as of run 46961158505 (`e9dac77`); check-run
  annotations: 0.
