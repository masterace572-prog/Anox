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

- Small logomark + "What can I help with?" + up to four compact suggestion
  buttons with outline icons. Whitespace-heavy; no card grids.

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

## 10. M0 status

Implemented: token palettes (dark/light/AMOLED), typography scale skeleton,
Material 3 mapping with dynamic color disabled, foundation shell screen.
**Not yet** (by design — dedicated design milestone M1): bundled fonts, Lucide
icon set, splash animation, composer, header, message components, drawer,
loading/error states, Lottie assets.
