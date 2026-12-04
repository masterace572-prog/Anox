# DESIGN_SYSTEM — "Anox Mono"

Visual identity and UI standards for Anox (PRD §14/§15).
The app must **not** feel like a default Material 3 template: Material is the
foundation, every important component is deliberately customized.

## 1. Principles

1. Matte, monochrome, understated, premium.
2. Every element has a purpose; whitespace is an intentional design element.
3. Animation communicates state — it never decorates.
4. Thin borders over shadows; solid surfaces over glass; no gradients ever.
5. Dark is the default visual identity on first launch.
6. Consistent 4dp-based spacing; no arbitrary values.
7. One rounded-outline icon family (Lucide) — never mixed.

## 2. Color tokens

### Dark (default)

| Token | Hex |
| --- | --- |
| Background | `#101010` |
| Primary surface | `#191919` |
| Elevated surface | `#222222` |
| User message | `#252525` |
| Primary text | `#F5F5F5` |
| Secondary text | `#B0B0B0` |
| Muted text | `#8A8A8A` |
| Border | `#303030` |
| Primary action | `#F2F2F2` |
| Action foreground | `#101010` |

### Light

| Token | Hex |
| --- | --- |
| Background | `#F8F8F6` |
| Primary surface | `#FFFFFF` |
| Elevated surface | `#EFEFEC` |
| User message | `#E9E9E6` |
| Primary text | `#151515` |
| Secondary text | `#5C5C5C` |
| Muted text | `#707070` |
| Border | `#DDDDD9` |
| Primary action | `#151515` |
| Action foreground | `#FFFFFF` |

### AMOLED (optional)

Pure black `#000000` background, near-black surfaces `#0A0A0A`/`#141414`,
user message `#1A1A1A`, white primary text, border `#2A2A2A`, primary action
`#F2F2F2`.

### Rules

- Dynamic (wallpaper) colors are **always disabled**.
- No gradients, neon, colored accents, gradient text, or emoji icons.
- Errors are never communicated through color alone.
- Code in `core/designsystem/theme/Color.kt` (`AnoxDark`, `AnoxLight`,
  `AnoxAmoled`) is the source of truth; this table must match it.

## 3. Typography

Fonts (bundled locally, licensed for redistribution — bundled in M1):
- **Inter** — UI and conversation text.
- **JetBrains Mono** — code blocks.

| Element | Size | Weight | Line height |
| --- | --- | --- | --- |
| Empty-state heading | 26sp | Medium | ~1.3 |
| Screen heading | 22sp | Medium | ~1.35 |
| Header title | 17sp | Medium | ~1.4 |
| AI response body | 15–16sp | Regular | 1.5–1.6× |
| User message | 15sp | Regular | ~1.5 |
| Composer input | 16sp | Regular | ~1.5 |
| Settings title | 15sp | Medium | ~1.35 |
| Secondary labels | 12–13sp | Regular | ~1.4 |
| Code | 13sp | Regular (mono) | ~1.5 |

- Support Android system font scaling (sp everywhere; text-size setting
  0.85×–1.4× in settings).
- Avoid excessive weights (400/500 only in practice).
- AI responses: strong heading hierarchy, paragraph spacing, comfortable
  reading width — never speech bubbles.

## 4. Spacing

4dp grid: `4, 8, 12, 16, 20, 24, 32, 48`. No arbitrary spacing.

## 5. Iconography

- Family: **Lucide** rounded outline (single family, 20–24dp).
- Interactive area ≥ 48dp regardless of visual size.
- Required set: menu, square-pen (new chat), paperclip, arrow-up (send), stop,
  search, settings, copy, share, refresh, more-horizontal, file, eye, eye-off,
  key, wifi-off, trash, chevron, arrow-down.
- Content descriptions on all meaningful icons; decorative icons hidden from
  accessibility services.

## 6. Key component specs

### Floating header (chat screen)

- Three floating controls: conversation menu (start), compact title/wordmark
  (center), new-chat (end). Circular/subtly rounded matte containers,
  48dp targets, thin monochrome borders, **no large toolbar background**.
- Content scrolls beneath; solid background masking (never gradient fades)
  keeps text unobstructed. New chat = one tap, always.

### Composer

- Rounded rectangle ≈24dp radius, solid matte surface, thin contrasting
  border, multi-line input, max visible height ≈160dp with internal scroll.
- Placeholder: "Message Anox". Attachment button + circular send button;
  send transforms to stop during generation; disabled when empty.
- Anchored above keyboard via window insets (`adjustResize` + imePadding).
- Drafts persist per conversation.

### User messages

- Right-aligned, matte contrasting surface (`userMessage` token), 16–20dp
  radius, ≤85% width, comfortable padding, no avatar, no timestamp by default.

### AI messages

- Directly on the background, left-aligned, Markdown + syntax-highlighted code
  (monochrome differentiation, copy button, horizontal scroll).
- Action row below completed responses: copy, regenerate, share, more.

### Drawer (history)

- Custom drawer: wordmark, new chat, search, grouped conversation list
  (Today / Yesterday / Previous 7 days / Older), settings at the bottom.

### Empty state

- New Anox logomark (M5.2 bold geometric "A" letterform) + "What can I
  help with?" heading. Whitespace-heavy; no suggestion chips or cards.

## 7. Motion

| Interaction | Duration |
| --- | --- |
| Button press | 100ms |
| Icon transition | 180ms |
| New conversation | 220ms |
| Drawer | 260ms |
| Bottom sheet | 240ms |
| Attachment appear | 180ms |
| Reasoning panel | 220ms |
| Theme change | 200ms |
| Error appearance | 250ms |

- Easing: standard Material emphasized-decelerate for entrances, fast-out-
  linear-in for exits; no bouncy overshoot anywhere.
- Lottie (bundled, monochrome, simple vector shapes): splash logo (500–800ms),
  AI waiting indicator, connection lost, document processing, server error.
- Respect reduced-motion preferences; no ambient/continuous animation; no
  animated backgrounds; never delay startup for animation.

## 8. Error & state visuals (PRD 16)

- Offline: monochrome connection-lost Lottie, "You're offline", description,
  "Try again" — history stays accessible; in-conversation = compact banner.
- API errors: actionable copy from `ArenaApiError.userFacingMessage()`, inline
  retry where retryable, rate-limit countdown from `Retry-After`.
- Interrupted: preserve partial text, mark interrupted, offer retry/continue.

## 9. Accessibility

- 48dp targets, TalkBack labels, font scaling, ≥4.5:1 contrast on text,
  reduced-motion support, edge-to-edge with proper insets, gesture and
  3-button navigation compatible.

## 10. M1 status (shipped)

Everything above is now implemented in Compose. This section records what
actually landed and where, so the spec and the code stay comparable.

### Branding
- **Logomark** `drawable/anox_mark.xml`: original chevron + crossbar "A"
  (stroke 2.4/24, round caps, white) — same vertex math rendered natively in
  `components/Logo.kt` (`AnoxMark`) for pixel parity. Adaptive launcher icon
  `mipmap-anydpi-v26/ic_launcher(_round).xml`: `@color/ic_launcher_background`
  (#101010) + mark foreground + `monochrome` layer for themed icons.
- **Wordmark** `AnoxWordmark`: "ANOX", Inter Medium, +0.14em tracking.

### Fonts (bundled, OFL)
- `res/font/inter_{regular,medium,semibold}.ttf` (family "Inter") and
  `res/font/jetbrainsmono_{regular,medium,bold}.ttf` — wired in
  `theme/Type.kt` (`AnoxFonts`), no network font loading, no synthetic
  weights. License texts: `licenses/` + in-app `res/raw/license_*.txt`.

### Palette additions (M1 semantic tokens)
`AnoxPalette` now also exposes `inkPrimary/inkSecondary/inkTertiary/inkMuted/
inkOnPrimary`, `surfaceContainer/Highest/Sunken`, `borderStrong` with explicit
dark/light/AMOLED values in `theme/Color.kt`.

### Icons
53 rounded-outline vectors in `res/drawable/ic_*.xml` (24dp viewport,
stroke 1.8, round caps) rendered only through `components/AnoxIcon.kt` —
single family, token sizes, monochrome tint. No emoji anywhere.

M3 additions: `ic_volume` / `ic_volume_off` (TTS playback controls),
`ic_mic` (voice-to-text input), `ic_square` (unchecked checkbox indicator
for task-list items — replaces emoji-style ☑/☐ with monochrome vector).

### Components (`core/designsystem/components/`)
`FloatingIconButton`, `AnoxButton`/`AnoxBlockButton`/`AnoxTextButton`,
`AnoxTextField`, `AnoxSwitch`, `SuggestionChip`, `AttachmentChip`,
`SettingsRow`/`SectionHeader`/`AnoxDivider`, `InlineBanner`,
`ErrorStateFull`/`ErrorStateCompact` (+ `AnoxErrorKind` taxonomy),
`WaitingIndicator`/`DocumentProcessingIndicator`, `AnoxDialog`,
`AnoxLottie` (runtime stroke/fill recolor via `LottieProperty`), haptics
gateway `rememberAnoxHaptics`.

### Motion
Token table §7 implemented in `tokens/Tokens.kt` (`AnoxMotion`); reduced
motion resolved once from `Settings.Global.ANIMATOR_DURATION_SCALE` and
exposed via `LocalMotionSettings` (Lottie falls back to static glyphs,
caret stops blinking, splash skips its delay).

### Bundled Lottie assets (`res/raw/`, original, monochrome)
| File | Use | Spec |
|---|---|---|
| `anox_splash.json` | first-launch intro | chevron trim-draw + crossbar settle, 700 ms |
| `anox_waiting.json` | waiting-for-response | 3-dot orbit with fading trail, seamless loop |
| `anox_doc_processing.json` | attachment/document working | breathing document, seamless loop |
| `anox_connection_lost.json` | interrupted / connection lost | ring retract + slash draw-in |
| `anox_server_error.json` | server error | triangle draw-in + exclamation fade |

All authored for this project (no third-party animation files); white strokes
recolored at runtime for light theme.

### Screens
Splash (native + Lottie), onboarding/connect, chat (floating header, empty
state, reversed message list, markdown AI rendering, message actions,
interrupted banner), composer, attachment sheet + paste dialog, local text
document preview, drawer (search, grouped history, contextual actions),
settings (appearance/connection/data/about), API key editor, licenses,
debug-only preview gallery.

## 11. M1.2 status (shipped)

Visual craftsmanship pass over the M1 screens. No architecture, networking,
security or data changes — pure UI refinement on the existing components.

### Shared components
- **Buttons** (`AnoxButton`): new `AnoxButtonSpec` token — 48dp minimum
  height, 20dp horizontal content padding, 8dp icon gap. Loading keeps the
  button's exact width: the label stays measurable (faded to alpha 0) while
  the spinner replaces only the icon slot, and the empty icon slot is
  reserved at spinner width in idle state — a button never collapses into a
  narrow pill when text is swapped for the loading indicator. Enabled /
  disabled / loading states share identical geometry.
- **Floating controls** (`FloatingIconButton`): 40dp matte disc with a
  1dp neutral border, centered inside the 48dp touch target (icons 20dp) —
  header controls are no longer oversized.
- **Text field** (`AnoxTextField`): new optional `leadingIcon` slot; taller
  10dp vertical padding (≈48dp field height, 56dp on the onboarding key
  input).

### Branding
- **Logomark redesigned** (M5.2, `anox_mark.xml` + `AnoxMark` + splash Lottie):
  a bold geometric "A" letterform built from thick rounded strokes —
  left leg, right leg and crossbar on the 24-grid, stroke 2.8. Clean,
  distinctive silhouette that reads as a letterform rather than a
  geometric triangle, eliminating any warning-sign association.
  Monochrome, flat, recognizable at small sizes; the same vertex math is
  drawn by the launcher icon, splash, onboarding and empty chat. Splash
  animation re-authored to match (left leg draw-in → right leg draw-in →
  crossbar draw-in, 700ms).
- **Wordmark** letter tracking refined to +0.18em.

### Screens
- **Floating header**: 40dp discs, 20dp glyphs, centered title with
  ellipsis, consistent 8dp side margins; header stays floating and fixed.
  The modal drawer scrim keeps the chat uninteractable while open.
- **Empty chat**: standalone new logomark (M5.2 bold "A" letterform),
  "What can I help with?" heading only. Suggestion chips removed in
  M5.2 — general-purpose conversation is the default experience.
- **Conversation**: icon-only message actions (Copy / Regenerate / Share /
  More) with content descriptions, 40dp targets; more comfortable user
  bubble padding (16×11dp). Markdown: blockquote rail now spans the full
  quoted block (was a 20dp stub), paragraph spacing 12dp, tables scroll
  horizontally with 96dp min cells, stronger H1 hierarchy. No cards, no
  bubbles for AI responses.
- **Composer**: plus attachment icon, 8dp inner padding, disabled send
  gains a hairline border, keyboard insets unchanged.
- **Drawer**: leading search icon inside the search field, compact rows,
  tighter group-heading gaps, quieter selected dot, ellipsis on titles.
- **Settings**: endpoint moved from Connection into a new **Advanced**
  section; API-key actions stay on the main screen; destructive actions
  keep confirmation dialogs; UI Preview remains debug-gated.
- **Errors**: compact inline errors are lighter (16dp icons, 12×10dp
  padding); invalid API key now offers **Update key** instead of retry;
  insufficient credits can carry a **Manage credits** action; full-screen
  errors use the original Lottie, balanced spacing, correctly sized retry.
- **Onboarding**: exact requested copy (heading / description / placeholder
  "API key" / Connect / Get an API key), 56dp input, single privacy
  disclosure, loading button dimensions stable.

### Tests & CI
- `TokensTest`: button-spec and floating-control token assertions.
- `UiComponentRegressionTest` (emulator): button height ≥44dp, loading/idle
  width equality, drawer search field, icon-only accessible message actions.
- CI instrumentation job now captures five representative emulator
  screenshots (onboarding, chat empty, preview buttons, drawer, chat with
  reply) and uploads them as the `emulator-screenshots` artifact.
