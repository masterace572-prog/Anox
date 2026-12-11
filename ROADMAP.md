# ROADMAP — Anox Milestones

Acceptance criteria per milestone (PRD §24). A milestone is done only when
every acceptance item is met and recorded in `PROGRESS.md`. **Do not start the
next milestone before the current one is reviewed.**

Status key: ✅ done · 🟡 in progress · ⬜ not started

---

## M0 — Project foundation & Arena integration validation ✅ (see PROGRESS.md)

- [x] Full PRD analysis and official Arena API documentation review
- [x] Native Android project initialized (Kotlin, Compose, M3, Room,
      DataStore, Hilt, OkHttp, Coroutines, Lottie, Gradle Kotlin DSL,
      package `com.anox.ai`)
- [x] Documentation set: AGENTS, ARCHITECTURE, DESIGN_SYSTEM, ROADMAP, PROGRESS
- [x] GitHub Actions workflow: push + manual trigger, JDK 17, Android SDK,
      Gradle caching, unit tests, debug APK artifact, readable failure logs
- [x] Networking architecture (request/response DTOs, typed errors)
- [x] Independently testable SSE streaming parser (UTF-8, buffering,
      multi-event reads, interruption)
- [x] Structured API error handling per PRD §16.2/§16.5
- [x] Mock API responses + MockWebServer test suite
- [x] Secure API key storage (Keystore AES-GCM + DataStore ciphertext)
- [ ] **Authenticated runtime validation** (requires the user's key in the
      installed app — by design not part of M0; PRD's live M0 smoke tests
      deferred to M2 integration): authorized key · router inference ·
      streaming · multi-turn · cancellation · max_tokens · reasoning check ·
      document summarization smoke test → short integration report

## M1 — Design foundation ✅ (see PROGRESS.md)

- [ ] Anox branding (logomark, wordmark) and bundled fonts (Inter,
      JetBrains Mono)
- [ ] Color tokens → full theme wiring (dark/light/system; AMOLED optional)
- [ ] Rounded-outline icon system (Lucide set, 48dp targets)
- [ ] Splash screen: native SplashScreen API + custom monochrome Lottie
      (500–800ms, no artificial delay)
- [ ] Chat composer (floating, inset-aware, drafts)
- [ ] Floating header (menu / title / new chat)
- [ ] Message components (user bubble spec, AI markdown surface, action row)
- [ ] Drawer components (groups, row actions)
- [ ] Reusable loading and error states (+ Lottie: waiting, connection lost,
      doc processing, server error)
- [ ] Local mock conversation data only — **no Arena credits consumed**

Acceptance: every component matches `DESIGN_SYSTEM.md`; dark + light themes
complete; previews render; no placeholder copy in components.

## M2 — Functional chat ✅ (see PROGRESS.md)

- [ ] First-launch API key onboarding (validate via `GET /v1/models`,
      secure store, disclosure copy)
- [ ] Arena network layer live: streaming, stop/cancel, regenerate
- [ ] Chat history persistence, drafts, multiple conversations, search,
      rename/delete/export
- [ ] Message edit + resend, copy, share
- [ ] Markdown + syntax-highlighted code rendering (streaming-stable)
- [ ] 30–60ms batched stream rendering; scroll-to-bottom logic
- [ ] Conversation context assembly (PRD §19) with budget handling
- [ ] Runtime verification of streaming contract, max_tokens, reasoning
      behavior → write the Arena integration report
- [ ] Error UX: offline banner, rate-limit countdown, interrupted retry

Acceptance: PRD Definition-of-Done items for chat are user-testable; all unit
tests green in CI; multi-turn conversation verified with a real key.

## M3 — Document intelligence ✅ (see REQUIREMENTS_UPDATE.md)

- [ ] SAF file picker + attachment sheet (choose document / paste text)
- [ ] Attachment chips + local preview
- [ ] Local extraction: TXT/MD/PRD/JSON/CSV/XML/YAML/code/LOG, text PDF, DOCX
- [ ] Limits: 5 attachments, 20MB/file, 200k chars/doc, context budget UX
      (partial-analysis disclosure, multi-part confirmation)
- [ ] Document context in requests (untrusted-reference framing), follow-ups
- [ ] Quick actions (summarize/explain/extract/issues/analyze)
- [ ] Attachment cleanup on conversation delete

Acceptance: document summarization + follow-up Q&A verified end-to-end;
scanned/encrypted files fail gracefully.

## M4 — Premium UI refinement ✅ (see REQUIREMENTS_UPDATE.md)

- [ ] Typography/line-height audit, floating-header polish, keyboard
      transitions, message layout refinement
- [ ] Custom Lottie error animations, dark/light consistency pass
- [ ] Subtle haptics, attachment interaction polish
- [ ] Remove excess text/elements; screen-by-screen visual audit
- [ ] 60 FPS spot-checks; no per-token recomposition

Acceptance: visual audit checklist complete; working business logic unchanged
except where a defect is found.

## M5 — Stability and release ✅ (see REQUIREMENTS_UPDATE.md)

- [ ] Error matrix tests (invalid/missing key, 402, 403, 429, 5xx via mocks)
- [ ] Flaky-network, process-death, long-conversation, malformed-document tests
- [ ] Storage cleanup + key encryption verification
- [ ] Accessibility pass (TalkBack, font scale, contrast, reduced motion)
- [ ] Signed release build config, APK, final documentation

Acceptance: PRD §26 Definition of Done fully demonstrated.

---

### Out of scope until after core is stable (PRD 4.2)

Voice input, TTS, pinned/temporary chats, share sheet, biometric lock,
backup/restore, image analysis (subject to verified Arena compatibility), OCR.
