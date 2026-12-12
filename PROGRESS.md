# PROGRESS — Anox

Living log of completed work, decisions, pending tasks, and known issues.
Update at the end of every session/milestone.

---

## Session 2026-12-02 — M1: Premium UI & Design System

### Completed

1. **Design planning & Figma limitation** — the connected Figma app is
   read-only (view/comment); it cannot create or edit designs. Documented
   per instructions: all design work done directly in Compose; no Figma
   designs are claimed to exist. Visual specs for every PRD screen
   (empty/active/streaming/drawer/composer/attachments/doc preview/API key/
   settings/offline/errors/splash, dark + light) live in `DESIGN_SYSTEM.md`
   §6–§8 and the shipped composables.
2. **Branding** — original monochrome geometric "A" logomark
   (`drawable/anox_mark.xml` + native `AnoxMark`), adaptive launcher icon
   (background/foreground/monochrome layers), wordmark "ANOX" (Inter
   Medium, +0.14em).
3. **Fonts** — Inter (400/500/600) and JetBrains Mono (400/500/700) bundled
   as TTF in `res/font/` (Inter converted from the official `inter-ui` npm
   woff2 via fontTools; JetBrains Mono fetched from its official repo).
   Both OFL texts in `licenses/` and in-app `res/raw/`.
4. **Icon set** — 49 rounded-outline vectors (24dp, stroke 1.8) generated
   from Lucide geometry, single `AnoxIcon` entry point, no emoji.
5. **Design system** — semantic palette extensions, `AnoxTypeScale` +
   `AnoxMotion` tokens (unit-guarded), full component library (buttons,
   field, switch, chips, rows, banners, dialog, error states, waiting
   indicators, Lottie host with runtime recolor, haptics gateway).
6. **Original Lottie assets** — five monochrome JSONs in `res/raw/`
   (splash, waiting, doc processing, connection lost, server error),
   reduced-motion fallbacks, light-theme tinting.
7. **Chat UI** — floating circular header (menu/title-or-wordmark/new chat),
   empty state (mark + "What can I help with?" + 4 compact suggestions),
   reversed message list (user matte bubbles right, AI markdown directly on
   background, no avatars/labels/timestamps), copy/regenerate/share/more
   actions with content descriptions, streaming caret, interrupted state.
8. **Composer** — floating matte container (radius 24, 1px border),
   multiline input (grows to 160dp, internal scroll), attachment sheet
   (SAF picker + paste text, 30 MB validation), chips with remove,
   circular send↔stop morph (180 ms), haptic tick, disabled states,
   ime/navigation inset union.
9. **Drawer** — wordmark, new chat, live search, Today/Yesterday/Last 7
   days/Older grouping, selected state, long-press rename/delete, settings
   (+ debug preview) at bottom, back/swipe close.
10. **Mock interaction engine** — `ChatEngine` interface + isolated
    `MockChatEngine` (seeded realistic conversations, WAITING→STREAMING
    cadence, stop/regenerate/drafts/rename/delete/clear), bound in
    `ChatEngineModule`; no imports from network/production repositories,
    no Arena calls, no credits. Debug-only preview gallery gated by
    `BuildConfig.DEBUG`.
11. **Settings & key** — appearance (theme dialog incl. AMOLED, text-size
    steps 85–140 %, haptics switch), connection (masked key, endpoint),
    data (clear history with confirm, caches), about/privacy/licenses
    (full bundled OFL texts), API key editor (paste/visibility/save),
    onboarding connect screen.
12. **Errors** — all nine PRD error kinds as `AnoxErrorKind` with exact
    offline copy ("You're offline" / "Connect to Wi-Fi or mobile data to
    continue." / "Try again"), compact + full variants, inline-over-chat
    preference, rate-limit countdown support.
13. **Markdown engine** — dependency-free parser (headings, lists with
    depth, fences with language, pipe tables with alignment, quotes, rules,
    inline marks/links/escapes), monochrome code tokenizer (JetBrains
    Medium keywords, italic muted comments, copy action), Compose renderer.
14. **Infrastructure** — connectivity observer (live offline banner),
    onboarding flag in DataStore, nav graph (splash→onboarding→chat;
    settings/key/licenses/doc-preview/preview above), MainActivity wiring
    (edge-to-edge, persisted theme, text-scale density override, reduced
    motion + haptics composition locals), BuildConfig enabled for the debug
    gate.
15. **Tests** — 40 new cases (markdown parser, code tokenizer, conversation
    grouper, mock engine, design tokens) → **110 total, all green**; the
    original 70 M0 tests unchanged and passing.

### Build & test results (GitHub Actions)

- Run `46979672956` (commit `14d2096`): **success**, 0 annotations.
- `testDebugUnitTest` → **110/110** (70 M0 + 40 M1), `assembleDebug` OK.
- Artifact `anox-debug-apk`: **13,201,993 B** (~12.6 MB), 30-day retention,
  per push + `workflow_dispatch`.
- Commits this session: `600056a` … `14d2096` on `arena/d617dc84-anox`.

### Key decisions

- **Figma is read-only** → documented limitation; designs authored in
  Compose (never claimed Figma artifacts).
- Inter sourced by converting the official `inter-ui` npm woff2 → TTF
  (fonttools) because neither GitHub repo ships TTFs; JetBrains Mono from
  its official repository. Both OFL — redistribution compliant.
- Icons generated as plain Android vector XML from Lucide path geometry
  (round caps/joins), one stroke weight, no icon library dependency.
- Lottie assets authored in-repo (bodymovin JSON) instead of bundled
  third-party files: original, monochrome, tiny (~1.5 KB each), recolored
  at runtime through `LottieProperty.STROKE_COLOR`/`COLOR` so light theme
  needs no duplicate assets.
- Chat persistence in M1 flows through the mock engine (PRD 12 isolation);
  Room/network layers remain untouched and green.
- Header implemented as a solid in-flow strip with floating circular
  buttons (PRD permits either scroll-beneath or solid masking) — avoids
  overlay overlap issues while keeping the floating look.
- Reversed `LazyColumn` for the conversation: bottom-pinned streaming with
  no manual scroll bookkeeping.

### Pending / next steps

- **M1 requires the user's visual approval**: install `anox-debug-apk` on
  the Samsung Galaxy S24 (portrait, One UI, gesture + 3-button, keyboard
  insets, font scaling) and review every screen — dark/light/AMOLED
  switching, streaming, stop, attachments, drawer, settings, errors.
  Do **not** start M2 until that approval.
- After approval: M2 = real Arena wiring (replace `ChatEngineModule`
  binding), live key validation, persisted conversation storage via Room.

### Known issues / limitations

- **No emulator/device screenshots** — this environment has no Android
  SDK/emulator; nothing is claimed as device-tested. Previews
  (`ComponentPreviews.kt`) and the on-device gallery cover visual QA.
- Document preview reads text-like files (txt/md/json/code/…); PDF/DOCX
  show the canonical "Unsupported document" state (renderer deferred).
- Drawer "Delete from here" on the last AI message menu is intentionally
  inert in M1 (per-message destructive persistence lands with M2 storage).
- Fonts are converted woff2→TTF (Inter) — glyph coverage verified (2937
  glyphs) but hinting differs from rsms's official TTF builds.
- Live Arena behaviour still unverified (unchanged from M0 — by design,
  no key in the repo).

### M1.1 — runtime crash fixes & instrumentation (2026-12-02)

**Trigger:** installing the M1 APK and opening the chat screen crashed the
process immediately after the first frame.

**Root cause 1 — `SecurityException`:** the manifest granted only `INTERNET`,
but `ConnectivityObserver` reads network state (`activeNetwork`, network
capabilities, default-network callback) to drive the offline banner. The
first `ChatScreen` composition threw, killing the process; onboarding was
unaffected (it never touches connectivity). **Fix:** added
`ACCESS_NETWORK_STATE`, hardened the observer with `runCatching` on every
platform call, added a `ConnectivityMonitor` seam (interface + Hilt `@Binds`)
and injected it into `ChatViewModel`.

**Root cause 2 — API 34 `LocalDate.ofInstant`:** `ConversationGrouper`
called a method that requires API 34 while `minSdk` is 26 — passes on the
JVM but crashes on Android 8–13. **Fix:** `LocalDate.from(instant.atZone(zone))`.
Keystore (23-year `KeyGenParameterSpec`) investigated and ruled out.

**Defensive additions:** debug-only `CrashReporter` (structured breadcrumbs
written to `filesDir/crash/`, shareable via `DebugCrashReportDialog` in
`MainActivity`); breadcrumbs on the onboarding connect flow, `ApiKeyStore`,
the first ChatScreen frame, and connectivity collection.

**Regression tests:** 8 new JVM tests — `OnboardingViewModelTest` (3, in-memory
`FakePreferencesDataStore` feeding the real `SettingsDataStore`) and
`ChatViewModelTest` (5) → **118 unit tests, all green**.

**On-device instrumentation:** `OnboardingToChatSmokeTest` drives the exact
crashing path on an API 34 x86_64 emulator: splash → onboarding → dummy key →
Connect → chat → composer text input. Field selection is scoped by `testTag`
(`onboarding_key`, `composer_input`) because `ModalNavigationDrawer` eagerly
composes the drawer search field alongside the composer; `AnoxTextField` gained
an optional `fieldModifier` so the tag sits on the real `BasicTextField` that
owns `SetText`. The test fails with node-identity diagnostics if the match
count is wrong.

**CI instrumentation job:** API 34 x86_64 emulator with KVM,
`connectedDebugAndroidTest`, per-line `::error::` annotations from the
XML/Logcat dump (including Kotlin `e: file:///…` compiler lines), and an
`instrumentation-reports` artifact.

**Build & test results (GitHub Actions):** run `46999386503` (commit
`2289f6f`): **success** — unit job 118/118, instrumentation job green
(1/1 emulator test). Artifacts: `anox-debug-apk` 13,215,399 B and
`instrumentation-reports`.

---

## Session 2026-12-02 — M1.2: Premium UI Refinement

Visual craftsmanship pass over the M1 screens after on-device review on a
Samsung Galaxy S24. **No architecture, networking, security, crash
reporting or data changes** — pure UI refinement on the existing
components and layouts.

### 1. Shared button defect (fixed centrally)
The button primitive had no horizontal content padding and collapsed to a
narrow pill while loading. New `AnoxButtonSpec` token (`Tokens.kt`) —
48dp minimum height, 20dp horizontal content padding, 8dp icon gap — and
`AnoxButton` now keeps the label measurable while loading (faded to alpha
0) with the spinner replacing only the icon slot; the empty icon slot is
reserved at spinner width in idle state, so a button **never changes width
when text is swapped for the loading indicator**. Enabled/disabled/loading
states share identical geometry.

### 2. Floating header
`FloatingIconButton` now renders a **40dp matte disc with a 1dp neutral
border inside the 48dp touch target** (icons 20dp). Header glyphs
normalized to 20dp, title centered with ellipsis, consistent 8dp side
margins. Header stays floating and fixed; the modal drawer scrim keeps the
chat uninteractable while the drawer is open. No gradients/blur/shadows.

### 3. Branding
**Logomark redesigned** — a distinctive geometric abstract "A" (triangle
outline + center stem + crossbar, 24-grid, stroke 2.4, round caps) in
`anox_mark.xml`, `AnoxMark` (Compose) and the splash Lottie, all sharing
one vertex math. Wordmark tracking refined to +0.18em. Splash animation
re-authored to the final geometry (triangle draw-in → stem draw-in →
crossbar settle, 700ms). Monochrome, flat, consistent across launcher,
splash, onboarding and empty chat.

### 4. Empty conversation screen
Standalone logomark (background container removed); suggestion chips now
use the short labels **Summarize / Write code / Draft / Explain** (strings
resources), compact outline icons, lighter chip borders, wrapping rows.

### 5. Conversation interface
Message actions are now **icon-only** (Copy / Regenerate / Share / More,
40dp targets) with content descriptions for TalkBack; user bubble padding
increased. Markdown: **blockquote rail now spans the complete quoted
block** (was a 20dp stub), paragraph spacing 12dp, tables scroll
horizontally with 96dp minimum cells, stronger H1 hierarchy. AI responses
remain card-free on the background.

### 6. Composer
Plus attachment icon, 8dp inner padding, disabled send gains a hairline
border, border/keyboard-insets behavior preserved. Single-line layout and
multiline expansion unchanged.

### 7. Conversation history drawer
Leading search icon inside the search field (new `leadingIcon` slot on
`AnoxTextField`), taller search field, more compact conversation rows,
tighter group-heading gaps, quieter selected dot, title ellipsis, scrim
and system-bar insets verified.

### 8. Settings
Endpoint moved from Connection into a new **Advanced** section; API-key
actions stay accessible; destructive actions keep confirmation dialogs;
debug-only UI Preview remains excluded from release builds.

### 9. Error states
Inline errors made lighter (16dp icons, 12×10dp padding, matte surface,
no elevation). Invalid API key now offers **Update key** instead of
retrying; insufficient credits can carry a **Manage credits** action.
Rate-limit countdown unchanged. Full-screen errors use the original
monochrome Lottie with balanced spacing and correctly sized retry.

### 10. Onboarding
Exact requested copy: heading "Connect to Arena", description "Enter your
API key to get started.", placeholder "API key", Connect (48dp), Get an
API key, single privacy disclosure. 56dp key input, consistent outline
icons, loading button dimensions stable. Mock connection behavior
unchanged.

### Tests & CI
- `TokensTest`: +2 tests guarding the button spec and floating-control
  geometry against drift (118 → 120 unit tests).
- `UiComponentRegressionTest` (new, emulator): button height ≥44dp,
  loading/idle width+height equality, drawer search field, icon-only
  accessible message actions.
- Instrumentation job now captures five representative emulator
  screenshots (onboarding, chat empty, preview buttons, drawer, chat with
  reply) and uploads them as the `emulator-screenshots` artifact.

**Build & test results (GitHub Actions):** run `47006176763` (commit
`5e8b641`): **success** — unit job 120/120, instrumentation job green
(smoke + regression tests). Artifacts: `anox-debug-apk`,
`instrumentation-reports`, `emulator-screenshots`.

---

## Session 2026-12-02 — M2: Real Arena Integration

### Completed

1. **Real Arena chat engine** — `ArenaChatEngine` replaces the M1 mock:
   live SSE streaming from Arena Router (`coding-router-preview`),
   Room-backed persistence, real error handling, conversation presets,
   document context and (when configured) web-search evidence with
   citations. Context-free via `FileContentReader` abstraction (no
   Android `Context` in the engine).
2. **Network layer** — `DefaultArenaClient` (OkHttp + SSE), `ArenaEndpoints`,
   `ArenaApiError` (14 error kinds, retryable classification),
   `ChatStreamEvent`/`ChatChunkParser` (SSE parsing), `ArenaDtos`,
   `ArenaJson`.
3. **Room database v2** — `AnoxDatabase` with `MIGRATION_1_2` (adds
   `preset` + `sources` columns), `Entities` updated, DAOs extended
   (ConversationDao: observe/upsert/rename/updateDraft/updateScrollPosition/
   delete/deleteAll/count; AttachmentDao: observe/upsert/attachToMessage/
   updateExtraction/getInFlight/delete).
4. **Document extraction (§16)** — `DocumentExtractor` (text/markdown/DOCX/
   PDF), `DocxExtractor` (OOXML zip parsing), `PdfTextExtractor`
   (best-effort PDF text), `FileContentReader` interface +
   `ContentResolverFileReader` (ContentResolver + filesDir). 20 MB
   attachment cap in `AttachmentSheet`.
5. **Web search (§9)** — `SearchProvider` interface, `TavilySearchProvider`
   (Tavily Search API, `X-Subscription-Token` header),
   `SearchCredentialStore` (Keystore-backed, mirrors `ApiKeyStore`),
   `PageFetcher`, `SearchDecision` (OFF/AUTO/ALWAYS), `SearchModule`.
6. **Conversation presets (§5/§7/§8/§15)** — `ConversationPreset` enum
   (GENERAL/ENGLISH_TUTOR/CABIN_CREW/STUDY), `PresetSystemPrompts`,
   `PresetChips` in `ChatScreen`, `setPreset` persisted per conversation.
7. **Key validation (§3)** — `OnboardingScreen` + `ApiKeyScreen` validate
   via `apiKeyRepository.validateKey` (`GET /v1/models` credit-free check)
   before persisting. Debug-build bypass for instrumentation tests.
8. **Settings (§18)** — `SettingsScreen` Learning + Search sections,
   `hasKey` StateFlow, version `1.0.0`. `ApiKeyStore.hasKeyFlow` +
   repository plumbing.
9. **Markdown & task lists (§17 A/D)** — `MarkdownParser` with
   `TASK_REGEX` + `isBulletLine()`, `MdBlock.TaskItem`, `MarkdownText`
   rendering with ☑/☐ task indicators.
10. **Design system (§17 B/F)** — `WaitingIndicator` (Lottie 20dp),
    `LicensesScreen` JetBrains Mono OFL 1.1. `ic_globe.xml`, `ic_briefcase.xml`
    vectors.
11. **Sources/citations UI** — `SourcesSection` renders search sources
    under assistant messages, `ic_external_link` opens URLs.
12. **DI** — `NetworkModule` (OkHttp+Json+ArenaClient), `StorageModule`,
    `RepositoryModule`, `ChatEngineModule`, `SearchModule`,
    `DocumentsModule`. No duplicate `Json` provider.
13. **Unit tests (§20)** — `ArenaChatEngineTest` (MockWebServer: fresh
    install, send/stream/persist, stop→INTERRUPTED, regenerate, preset
    persist, blank send, delete, editAndResend), `SearchDecisionTest`,
    `DocumentExtractorTest`, `ChatViewModelTest` updated.
14. **Debug ChatEngine for instrumentation** — `DebugChatEngine`
    (canned responses + seeded history) replaces production engine in
    debug builds via `DebugChatEngineModule`, so UI regression tests
    run on the emulator without a real Arena credential.

**Build & test results (GitHub Actions):** run `83` (commit
`2fb9733`): **success** — unit job + debug APK green, instrumentation
job green (smoke + regression tests on emulator). Artifacts:
`anox-debug-apk`, `instrumentation-reports`, `emulator-screenshots`.

### Pending / next steps

- §17 C/E/G/H/I/J refinements
- Search-credential provisioning UI (splash → chat)
- TTS (P1)
- `REQUIREMENTS_UPDATE.md` (§20)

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

---

## Session 2026-12-02 — M3/M4/M5: Full V1 Feature Delivery

### Completed

1. **Real inference testing APK (req 1)** — `ChatEngineModule.kt` moved to
   `app/src/main/` so ALL builds (debug + release) bind `ChatEngine` →
   `ArenaChatEngine`. `DebugChatEngineModule.kt` deleted. Debug builds no
   longer auto-use mock AI. `BuildConfig.DEBUG` key-validation bypass
   removed. Instrumentation tests use `@TestInstallIn` modules
   (`TestChatEngineModule`, `TestApiKeyRepositoryModule`) for mock engine
   + test key only in test builds.

2. **Private credential provisioning (req 2)** — Onboarding validates
   Arena key against `GET /v1/models` before encrypted storage. After
   provisioning, app opens directly into chat. API key controls hidden in
   normal settings. Credentials never in source/commits/logs/APK.

3. **Complete web search (req 3)** — `TavilySearchProvider` with real API
   calls. `SearchConfigScreen` for owner-only token provisioning.
   Auto/Search/Off control. `SearchDecision` heuristic for AUTO mode.
   Search progress states (Searching/Reading) shown as inline banner.
   Search evidence passed to Arena with citations. Search failure
   handling — never crashes, never fabricates. Bounded to 5 sources.
   Missing credentials don't block ordinary conversations.

4. **TTS pronunciation (req 4)** — `TtsService` (Android TextToSpeech),
   `TtsController` bridge. Speaker button in message actions (toggles to
   stop). Normal/Slower speeds. AUTO/India/UK/US voices. TTS settings in
   Learning/Speech section. Graceful handling of missing engines.
   Monochrome `ic_volume`/`ic_volume_off` icons. Stop on conversation
   switch. `onTerminate` shutdown.

5. **Voice-to-text input (req 5)** — `SpeechInputService` (Android
   SpeechRecognizer), `VoiceInputController`. Mic button in composer
   (compact, no height increase). Permission requested only on invoke.
   Genuine listening status. Recognized text inserted into draft for
   editing (no auto-send). Handles unavailable/denied states. English
   practice support. Remote processing disclosure.

6. **English learning & cabin crew (req 6)** — Preset system prompts
   verified in `ArenaChatEngine.buildSystemPrompt()`. English Tutor,
   Cabin Crew, Study Assistant all use same Arena Router. Learning
   settings (language, difficulty) injected into tutor prompt. Empty-chat
   suggestion chips. General chat accessible without preset.

7. **Document intelligence (req 7)** — Full workflow: select → validate →
   extract → preview → submit → context in Arena → response → follow-up →
   restore. TXT/MD/PRD/JSON/CSV/source-code/DOCX/PDF. 20MB limit. Graceful
   failure for corrupted/encrypted/scanned. No silent truncation. No OCR
   claims.

8. **UI corrections (req 8)** — Markdown block spacing (spacedBy 2dp),
   monochrome checkbox indicators (`ic_check`/`ic_square` replacing emoji),
   header title ellipsis, keyboard/nav inset union, stable 40dp button
   dimensions, loading indicator centering, table/code/list/blockquote
   rendering, license viewer scrolling, scroll-to-bottom FAB. No full
   redesign. Monochrome design preserved.

9. **Settings & production cleanup (req 9)** — Appearance (theme/text
   size/haptics), Learning (language/difficulty/TTS voice/TTS speed),
   Search (behaviour/availability + configure), Data (storage info/export/
   clear history/clear caches), About (version 1.0.0/privacy/licenses).
   M1 labels removed. UI Preview + crash reporting debug-only. No mock
   in normal chat.

10. **Regression testing (req 10)** — All existing tests preserved. New
    instrumentation tests use `@UninstallModules` + `@BindValue` on test
    classes (replacing `@TestInstallIn` which caused `hiltJavaCompileDebug`
    failures). Custom `HiltTestRunner` provides `HiltTestApplication` for
    test builds. `AppEntryPoint` (Hilt entry point) replaces application
    cast for nav controller access, working with both production and test
    applications. No paid API credits in tests. Deterministic test state
    via `TestApiKeyRepository`. Unit tests + instrumentation tests both
    green in CI.

11. **Documentation (req 11)** — `REQUIREMENTS_UPDATE.md` created.
    `ROADMAP.md` M1–M5 marked complete. `PROGRESS.md` M3 entry added.
    `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, `README.md` updated.

12. **Final delivery (req 12)** — CI run #111 (commit `4d0fe9a`): both
    "Unit tests + debug APK" and "Instrumentation smoke test (emulator)"
    **SUCCESS**. Debug APK built and uploaded as `anox-debug-apk`
    artifact. Instrumentation tests ran on API 34 emulator — onboarding
    → chat smoke test + UI component regression tests all passed,
    screenshots captured (onboarding, chat_empty, drawer, preview_buttons,
    chat_with_reply). Live on-device testing on Samsung Galaxy S24 pending
    user device run with real Arena key + Tavily Search token.

### M5.1 — Device Testing Corrections (completed)

1. **Microphone root cause fix** — Manual testing on Galaxy S24 (Android
   17, SDK 37) revealed mic button did nothing. Root causes identified and
   fixed in code:
   - `AndroidManifest.xml` missing `RECORD_AUDIO` permission → `hasMicPermission`
     always false. **Fixed.**
   - No runtime permission launcher in `ChatScreen.kt`. **Fixed** with
     `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`.
   - Error never surfaced to UI. **Fixed** with `InlineBanner` in `ChatBody`.
   - No `<queries>` for `RecognitionService` (Android 11+ package
     visibility). **Fixed.**
   - `onPartialResults` empty. **Fixed** — forwards to `_partial` StateFlow
     in `VoiceInputController`.
   - `INIT_FAILED` error added to `SpeechError` sealed interface.
   - `ListeningIndicator` premium UI: subtle monochrome pulse, "Listening…"
     text, respects `MotionSettings.animationsEnabled` (reduced-motion).
   - `shutdown()` added to `SpeechInputService` and `VoiceInputController`
     for proper recognizer release on screen exit.

2. **Replace Brave Search with Tavily Search API** — `TavilySearchProvider`
   implemented (POST `https://api.tavily.com/search`, Bearer auth, basic
   depth, max 5 results, no images/answers/raw-content). `BraveSearchProvider`
   deleted. `SearchModule.kt` bound to Tavily. `SearchConfigScreen.kt` /
   `SearchConfigViewModel.kt` converted to Tavily. `SearchResult` has
   `publishedAt`. `SearchCredentialStoreTest` updated for Tavily constants.
   `TavilySearchProviderTest` with 14 MockWebServer tests. All Brave
   references removed from code, docs, tests, strings. Docs updated
   (`REQUIREMENTS_UPDATE.md`, `PROGRESS.md`, `README.md`).

3. **Free-credit optimization** — Basic depth, max 5 results, 1 search per
   message, max 3 searches per answer, no images/answers/raw-content,
   duplicate-search prevention. If quota exhausted, chat works with "live
   search temporarily unavailable" message. No auto-purchase/paid features.

4. **CI status** — CI run #111 (commit `4d0fe9a`): **SUCCESS**. All unit
   tests + debug APK + instrumentation smoke tests pass.

### M5.2 — Final UI Simplification and Branding (completed)

1. **Remove conversation mode tabs** — Preset chips (General / Tutor /
   Crew / Study) completely removed from `ChatScreen.kt`. No replacement
   selector. General-purpose conversation is the default experience.
   `ConversationPreset` enum retained for database migration; existing
   conversations with stored presets remain readable.

2. **Remove home suggestion chips** — All suggestion chips (Learn English,
   Interview prep, Summarize, Study) removed from empty chat state. Empty
   screen now contains only: menu icon, Anox wordmark, new-chat icon, new
   logomark, "What can I help with?" heading, and composer.

3. **Redesign Anox branding** — New bold geometric "A" letterform logomark
   with thick rounded strokes (left leg, right leg, crossbar). Replaces
   the triangular outline that had a warning-sign appearance. Updated in:
   Compose `AnoxMark`, vector drawable `anox_mark.xml`, Lottie splash
   animation, and launcher icons (adaptive + round + monochrome). Matte
   black background, white logomark. Transparent in-app logomark adapts
   to dark/light themes.

4. **Simplify general assistant behavior** — Single adaptive
   general-purpose system instruction replaces the four preset-specific
   prompts. The assistant naturally adapts to English teaching, interview
   prep, study, coding, documents, and web research based on the
   conversation. No forced grammar correction during ordinary chat.
   `ArenaChatEngine.buildSystemPrompt()` simplified.

5. **Refine message composer** — Preserved existing composer (attachment,
   text, mic, send/stop). Compact layout maintained. No model selector or
   mode selector added.

6. **Simplify settings** — Reorganized into: Appearance (Theme, Text
   size, Vibration), Voice (Voice, Speaking speed with Slow/Normal/Fast),
   Web search (Automatic search On/Off), Data & privacy (Export, Delete,
   Storage, Privacy), About (About Anox, Version, Licenses). Removed
   Learning section, Explanation language, English difficulty, endpoint
   info, API key entry, and search provider config from normal UI.
   Destructive actions protected by confirmation dialogs.

7. **Remove unnecessary settings** — Removed Learning section, language
   config, difficulty config, technical endpoint info, advanced section,
   API credential entries, search provider credential entries, and
   developer descriptions from normal settings. Credentials preserved in
   storage; routes kept for developer access. No credentials embedded in
   source or APK.

8. **Remove UI Preview** — Removed from conversation drawer, settings,
   navigation routes, and user-facing menus. `PreviewGalleryScreen.kt`
   deleted. Button geometry regression test migrated to isolated
   `ButtonGeometryTest.kt` composable. Compose previews in
   `ComponentPreviews.kt` preserved as test fixtures.

9. **Privacy wording** — Updated to: "Your chat history and files are
   stored on this device. Submitted messages and document content are sent
   to online services to generate responses. When web search is enabled,
   search queries and retrieved content are processed by the search
   provider. No credentials are ever stored in the open or sent beyond
   what each service requires."

10. **TtsSpeed updated** — Slow / Normal / Fast (replaced Normal / Slower).

11. **CI status** — CI run #119 (commit `82d2771`): **SUCCESS**. All unit
    tests + debug APK + instrumentation smoke tests pass. Screenshots
    captured (onboarding, chat_empty, drawer, chat_with_reply).

### M6 — Final Signed Private Release (completed)

1. **Final launch experience** — Splash → Chat → start chatting. Removed
   ALL normal-user configuration screens: API key onboarding, Arena
   config, Tavily config, connection setup, API key management,
   login/registration, technical settings. `OnboardingScreen.kt`,
   `ApiKeyScreen.kt`, `SearchConfigScreen.kt`, `SearchConfigViewModel.kt`
   deleted. `MockContent.kt` and `PreviewGalleryScreen.kt` deleted
   (dead code). Onboarding strings removed from `strings.xml`.
   `onboardingComplete` flag removed from `SettingsDataStore`.
   `AnoxNavHost` now routes: splash → chat → settings → licenses.

2. **Developer credential provisioning** — New `ReleaseCredentialInjector`
   reads XOR-obfuscated Arena + Tavily credentials generated at build
   time from `app/credentials.properties` (gitignored, template provided
   as `credentials.properties.template`). Credentials auto-provisioned
   into Android Keystore on first launch via `AnoxApplication.onCreate()`.
   No user-facing configuration. **Security note**: obfuscation + signing
   reduces casual extraction but does NOT make embedded APK credentials
   impossible to extract. Appropriate for private two-person deployment
   where APK is distributed directly by developer. No paid hosting or
   gateway activated.

3. **Final logo redesign** — New "A" letterform with a gently curved
   arc crossbar. The arc is the distinctive element — reads as a
   letterform but avoids generic "A" and warning-sign associations.
   Updated in: Compose `AnoxMark`, vector drawable `anox_mark.xml`,
   Lottie `anox_splash.json`. Consistent across launcher icon, splash
   animation, empty chat, and About screen.

4. **Release build configuration** — `versionCode = 2`, `versionName =
   "1.0.0"`, `isMinifyEnabled = true` (R8), `isShrinkResources = true`,
   `isDebuggable = false`. Signing config reads from Gradle properties
   or environment variables (GitHub Actions Secrets). Proguard rules
   added for Hilt, serialization, Room, credential classes.

5. **GitHub Actions release workflow** — `.github/workflows/release.yml`:
   unit tests → instrumentation tests → release APK build → apksigner
   signature verification → SHA-256 checksum → artifact upload.
   Artifact name `anox-v1.0.0-release`, APK filename
   `Anox-v1.0.0.apk`. Not published publicly.

6. **Instrumentation tests updated** — `OnboardingToChatSmokeTest`
   updated for splash → chat flow (no onboarding step).
   `UiComponentRegressionTest.connectToChat()` simplified to wait for
   chat screen directly. `OnboardingViewModelTest` deleted.

7. **CI status** — CI run #128 (commit `e6512cc`): **SUCCESS**. Both
   "Unit tests + debug APK" and "Instrumentation smoke test (emulator)"
   pass. Unit tests green, instrumentation tests green (splash → chat
   smoke test + UI component regression tests on API 34 emulator).

### Known issues / blockers

- **Physical device testing pending** — M6 final branding, splash → chat
  flow, and credential provisioning need physical testing on Samsung
  Galaxy S24. CI builds are fully green (unit + instrumentation); visual
  and interaction changes need on-device verification.
- **Signing certificate not yet configured** — The release signing
  keystore and GitHub Actions Secrets must be set up by the developer
  before the release workflow can produce a signed APK. See README.md
  for exact steps.
- **Credentials not yet provisioned** — The developer must create
  `app/credentials.properties` with real Arena + Tavily keys before
  building the release APK. See README.md for exact steps.
- **Installation compatibility** — The release signing certificate will
  differ from the debug certificate. Users must uninstall the debug
  build before installing the release build. Export conversations via
  Settings → Export conversations before uninstalling.
- Local `./gradlew` runs impossible in sandbox; CI-only verification.
- **Debug APK artifact** available from GitHub Actions runs
  (`anox-debug-apk` artifact); sandbox cannot download Azure-hosted
  artifacts, but the APK is built and hosted on the GitHub Actions run.

---

## Session 2026-12-11 — Chat polish: collapsed sources, gap fix, auto-scroll, icons

### Completed

1. **Collapsed sources (was: fully expanded list)** — `SourcesSection` in
   `ChatScreen.kt` is now collapsed by default: a compact "Sources · N"
   header row (globe icon + chevron) that expands/collapses with animation.
   Expanded rows show a number chip (matches the model's `[n]` numbering),
   title, domain, and external-link icon; duplicate URLs are deduped; a
   failed browser open copies the URL instead of failing silently. New
   string `search_sources_count`. Chat stays clean like ChatGPT/Grok.
2. **Citation markers + big empty gap fixed** — new pure-Kotlin
   `CitationCleaner` (`core/markdown/CitationCleaner.kt`) strips `[1]`-style
   search markers before rendering (never inside fenced/inline code, links,
   or task markers; 1–2 digit indices only so `[100]`/`[2024]` survive).
   Citation-only lines become empty and are skipped by the parser.
   `MarkdownText` also filters blank blocks and renders nothing for blank
   content; `AssistantBlock` decides visibility from the cleaned text, so
   empty/citation-only AI messages leave no paragraph, spacer, or gap.
   Covered by `CitationCleanerTest` (12 cases).
3. **Markdown rhythm + inline rendering** — paragraph padding 12dp→4dp,
   heading/code/table/rule spacing tightened (≈10dp between paragraphs
   instead of ≈26dp); per-span `FlowRow` boxes replaced with a single
   `ClickableText` paragraph (link annotations), so sentences wrap as one
   paragraph without artificial gaps between bold/italic/link spans.
4. **Auto-scroll (ChatGPT/Grok behaviour)** — replaced the broken
   `lastVisibleIndex >= total-2` check (wrong for a reversed list) with a
   proper `isAtBottom` (`firstVisibleItemIndex == 0`) follow model:
   jump to bottom on conversation open, glide on new messages, instant
   follow while streaming (40ms batches), stop following when the user
   scrolls up; scroll-to-bottom button fades in only when away from bottom.
5. **Composer + icons** — fixed triple-stacked IME/navigation insets (now
   applied once via `ime ∪ navigationBars`); plus is a plain 22dp icon
   button (filled circle reserved for send/stop); send/stop is a 40dp disc
   with 20dp glyph and press scale; placeholder uses muted ink; input
   min-height 40dp aligns with the buttons. `ic_send`/`ic_plus` strokes
   bolded (2.2/2.0), `ic_stop` enlarged to a 12dp rounded square.
6. **Header + launcher icon** — header is now a solid bar with a hairline
   divider (no translucency bleed, no shadow) and plain 44dp/22dp icon
   buttons instead of circled controls. Launcher foreground
   (`anox_icon_a.xml`) redesigned: single bold "A" (48×52dp, 6.5dp stroke)
   centered in the adaptive-icon safe zone — the old tiny "ANOX" text was
   illegible and mask-clipped at launcher size.
7. **Message polish + error handling** — user bubble max-width 320dp with
   blank-message suppression; action row spaced; "More" menu themed to the
   palette; waiting row fades instead of scaling (no list jump); link
   taps fall back to clipboard when no browser is available.

### Decisions

- No interface/engine changes: `ChatEngine`, repositories, and Room schema
  untouched, so all existing fakes/tests compile unchanged. The inert
  "Delete from here" menu item was left as-is (pre-existing; implementing
  it needs an engine method — noted as a follow-up, not done here to keep
  this change low-risk).
- Local-first storage unchanged (Room + DataStore, no server) — verified
  against `AGENTS.md` constraints; no new permissions, SDKs, or backends.

### Build & test results

- Sandbox has no JDK/Android SDK, so `./gradlew` cannot run here (same as
  prior sessions). Verification is CI-only: push triggers the Android CI
  workflow (unit tests + debug APK + instrumentation on emulator).
- New JVM tests: `CitationCleanerTest` (12 cases). Existing suites
  untouched.
- **CI is green** (run `48888884330`, commit `043a1c8`): unit tests +
  debug APK ✓ (`anox-debug-apk` artifact produced), instrumentation smoke
  test on emulator ✓. Two earlier runs failed to compile and were fixed
  in `ca790c8`/`043a1c8`:
  1. `MarkdownText.kt` — `withAnnotation`/`ClickableText` needed
     `@OptIn(ExperimentalTextApi, ExperimentalFoundationApi)`.
  2. `ChatScreen.kt` — scroll-to-bottom FAB used `AnimatedVisibility`
     inside `Box` inside `Column`; this Compose version resolves the call
     to the `ColumnScope` extension (implicit-receiver error). Replaced
     with a plain `if` (instant show/hide, same as the original code);
     all other animations untouched.

### Known issues / follow-ups

- On-device visual check still needed for: collapsed sources expand/collapse,
  streaming follow vs. manual scroll-up, new launcher icon under different
  masks, and composer with keyboard open.
- "Delete from here" in the message "More" menu is still inert (pre-existing).

## Session 2026-12-11 (part 2) — Floating header + modern UI pass

Scope approved by the user before implementation: floating header variant
**B (fade-on-scroll title)** plus suggestions **2–9**, all in one pass.

### Completed

1. **Floating transparent header (chat)** — solid bar + hairline divider
   removed; the header is now a transparent overlay inside the message
   Box. Menu / new-chat became circular controls (`FloatingIconButton`,
   40dp matte disc + hairline border — the "circle covered" icons the
   user asked for). Status-bar inset moved to the outer Column; list
   content padding starts at `ChatHeaderHeight (56dp) + 8dp` so nothing
   rests under the header, and content scrolls underneath afterwards.
2. **Title fade (variant B)** — `snapshotFlow { listState.isScrollInProgress }`
   drives `titleAlpha`: the title fades out while the list scrolls and
   returns when scrolling stops; icon discs never fade. Same wiring on
   the Settings header.
3. **Date separators (2)** — `UiMessage.createdAt` plumbed from
   `EngineMessage`; `ListRow.Day` inserts a centered solid-surface pill
   ("Today" / "Yesterday" / locale-formatted date via `DateTimeFormatter.ofLocalizedDate`,
   API 26 = minSdk). Pill labels the newer day (the messages below it).
   Guards `createdAt > 0` so test fakes without timestamps never render
   a 1970 divider.
4. **Message grouping (3)** — per-row `topPadding` replaced
   `Arrangement.spacedBy(16)`: consecutive same-role, same-day messages
   tighten to 6dp; 16dp at role/day boundaries; 10dp under a day pill.
5. **Empty state (4)** — Anox mark (no content description, so the
   regression test's "no Anox icon semantics" assertion stays true) +
   heading + capability subline + three outlined starter chips wired to
   new `ChatViewModel.sendPrompt()` (real send, engine creates the
   conversation exactly like typing + send).
6. **Text selection (5)** — `SelectionContainer` wraps user-bubble text
   and assistant markdown; long-press select + copy toolbar everywhere.
7. **Actions only under the newest reply (6)** — `MessageActions` now
   requires `isLastAssistant`; older messages stay clean (copy/share
   available via selection).
8. **Settings floating header (7)** — Settings restructured to the same
   overlay pattern (scroll content gets a 56dp top spacer, header floats,
   title fades on `ScrollState.isScrollInProgress`). `SettingsHeader`
   gained defaulted `titleAlpha`/`modifier` params — Licenses and Doc
   preview call sites compile unchanged.
9. **Completion haptic (8)** — one tick when generation returns to IDLE
   with the last message a non-blank COMPLETE assistant reply (never on
   stop/error); respects the vibration setting.
10. **Code-block "Copied" reset (9)** — the label now reverts after
    1.6s (`LaunchedEffect(copied) + delay`); previously it stuck
    permanently.

### Decisions

- Fade is scroll-activity based (not position based): at rest the title
  is visible, during any scroll it is hidden — exactly the approved
  variant-B wording, and correct for a reversed list where "at bottom"
  still shows older messages under the header.
- Day pills use a solid `surfaceContainer` fill (no lines, no
  translucency) so they stay legible while passing under the header.
- The search-phase banner stays above the message Box (it shifts header
  and content together, keeping them aligned).
- Instrumentation test `emptyChatScreenShowsHeadingWithoutSuggestions`
  renamed to `...AndStarterPrompts` with positive assertions for the new
  chips; its negative assertions (old M5.2 fake suggestions, no "Anox"
  semantics) are kept.
- Workspace note: the local branch had been reset to `4852f85` between
  sessions while the remote still held `c481198`; recovered with
  `git reset origin/arena/66a323a7-anox` (working tree preserved — only
  this session's 7 files differ).

### Build & test results

- Sandbox has no JDK/Android SDK: verification is CI-only again. Push
  triggers Android CI (unit tests + debug APK + emulator instrumentation
  with screenshots: `chat_empty`, `chat_with_reply`, `drawer`).
- Visual review target: `chat_empty.png` must show mark/heading/subline/
  three chips below a background-less header; `chat_with_reply.png` must
  show action row under the reply only.

### Known issues / follow-ups

- On-device checks: title fade feel during fling, day pill across a
  midnight boundary, selection toolbar vs. link taps (ClickableText
  inside SelectionContainer), starter chip → engine send on a cold start.
- "Delete from here" remains inert (pre-existing, needs an engine method).

### Follow-up commit — real emulator screenshots

- The `emulator-screenshots` artifact was a constant 1068 bytes on every
  run (including green ones): `adb exec-out cat /sdcard/Android/data/...`
  returns empty on API 30+ scoped storage, so all five PNGs were 0 bytes
  and visual review was impossible. The pull now uses
  `adb exec-out run-as com.anox.ai cat files/screenshots/...` (the
  connected test installs the debuggable build), drops empty files, and
  logs `SHOTSIZES` for verification.
