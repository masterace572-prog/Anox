ANOX

Product Requirements Document

Version: 1.0
Platform: Native Android
Application type: AI conversational assistant
AI provider: Arena AI Router
Language: Kotlin
UI framework: Jetpack Compose
Design philosophy: Minimal, monochromatic, matte, premium
Architecture: Local-first, serverless client

---

1. Product Vision

Anox is a premium, minimal AI chat application for Android that provides an intelligent conversational experience through Arena Router.

The application must feel like a professionally designed native Android product rather than a generic AI-generated application.

Anox should prioritize:

- Excellent visual design.
- Smooth, purposeful animations.
- Professional typography.
- Fast application startup.
- Responsive conversations.
- Document analysis and summarization.
- Reliable error handling.
- Secure local storage.
- Minimal interface complexity.

The application should take inspiration from the interaction quality of ChatGPT and Claude without directly copying their branding or interfaces.

Every UI element must have a clear purpose.

2. Non-Negotiable Requirements

- No custom backend.
- No Firebase.
- No Supabase.
- No authentication or registration.
- No account creation screens.
- No model selection menu.
- No alternative AI providers.
- No cloud chat synchronization.
- No advertisements.
- No subscriptions implemented by Anox.
- No gradients.
- No neon colors.
- No gradient text.
- No emojis used as interface icons.
- No excessive glassmorphism.
- No unnecessarily large cards.
- No excessive explanatory text.
- No fake AI reasoning.
- No placeholder features in production builds.

The entire application must use Arena Router as its sole AI inference provider.

3. Technology Stack

Component| Technology
Programming language| Kotlin
UI| Jetpack Compose
Design foundation| Customized Material 3
Architecture| MVVM + Repository
Asynchronous operations| Kotlin Coroutines
Reactive state| StateFlow
HTTP client| OkHttp
Serialization| Kotlinx Serialization
Streaming| Server-Sent Events
Database| Room
Preferences| Jetpack DataStore
API key security| Android Keystore + AES-GCM
Dependency injection| Hilt
Navigation| Navigation Compose
Animations| Compose Animation + Lottie
Document selection| Storage Access Framework
Build system| Gradle Kotlin DSL
Minimum Android version| Android 8.0, API 26
Java compatibility| Java 17

Use mutually compatible stable dependency versions.

Compile and target SDK versions must be selected according to the installed development SDK and applicable distribution requirements.

Do not introduce unnecessary libraries.

4. Core Features

4.1 Essential features

- AI text conversations.
- Real-time streaming responses.
- Multiple independent chats.
- Persistent chat history.
- Search conversations.
- Create new chats.
- Rename conversations.
- Delete conversations.
- Automatic conversation titles.
- Stop response generation.
- Regenerate responses.
- Edit and resend messages.
- Copy individual responses.
- Select response text.
- Share responses.
- Markdown rendering.
- Syntax-highlighted code blocks.
- Copy code button.
- File attachments.
- Document summarization.
- Document analysis.
- Follow-up questions about documents.
- Secure API key configuration.
- Dark, light and system themes.
- Connection monitoring.
- Animated error states.
- Local chat export.

4.2 Optional future features

Implement only after the core application is stable.

- Voice-to-text input.
- Text-to-speech responses.
- Pinned conversations.
- Temporary chats.
- Android share-sheet integration.
- Biometric application lock.
- Local backup and restore.
- Image analysis, subject to verified Arena compatibility.
- Scanned PDF OCR.

Do not add these features at the expense of interface quality.

5. Arena API Integration

5.1 API configuration

Base URL:

"https://api.arena.ai/v1"

Endpoint:

"POST /v1/chat/completions"

Model:

"coding-router-preview"

Headers:

- "Authorization: Bearer USER_API_KEY"
- "Content-Type: application/json"
- "Accept: text/event-stream" for streaming requests.

Example request body:

{
  "model": "coding-router-preview",
  "messages": [
    {
      "role": "system",
      "content": "You are Anox, a helpful AI assistant. Provide accurate, clear and well-structured responses."
    },
    {
      "role": "user",
      "content": "Explain Android development."
    }
  ],
  "stream": true,
  "max_tokens": 4096
}

The output token limit is a proposed initial application setting. Verify compatibility during the API integration milestone.

5.2 Router behavior

The model identifier must remain fixed.

Do not expose:

- Model switching.
- Provider switching.
- Model rankings.
- Model discovery menus.
- Reasoning effort selectors.
- Claims about which underlying model answered.

Arena handles model routing internally.

5.3 Streaming implementation

The application must process response chunks as they arrive.

Requirements:

- Render incremental answer text.
- Support partial JSON event buffering.
- Correctly handle UTF-8 characters.
- Handle multiple SSE events per network read.
- Handle normal stream completion.
- Detect interrupted streams.
- Parse supported finish reasons.
- Preserve partial responses when generation fails.
- Cancel active HTTP calls when generation is stopped.

Do not update the entire conversation screen for every token.

Batch text updates approximately every 30–60 milliseconds to maintain smooth rendering.

5.4 Thinking and reasoning

Anox must distinguish between application processing states and actual model reasoning.

Supported application states:

- Preparing request.
- Reading document.
- Waiting for response.
- Responding.
- Completed.
- Interrupted.

Before receiving the first response token, display a subtle animated indicator.

If Arena returns a documented, user-visible reasoning summary, render it inside a collapsible panel.

Do not display fabricated thinking content, hidden reasoning, invented reasoning durations or unsupported thinking controls.

When no reasoning summary is available, display only the processing indicator.

6. Application Navigation

Anox must use a chat-first navigation structure.

The chat screen is the primary application destination.

Screens and overlays:

1. Splash screen.
2. First-launch API configuration.
3. Main chat screen.
4. Conversation history drawer.
5. Attachment selection sheet.
6. Document preview.
7. Settings.
8. API key management.
9. Data and storage management.
10. Contextual error states.

Do not implement a bottom navigation bar.

The application should remain focused on conversation rather than navigating between unnecessary sections.

7. Splash Screen

The splash screen must establish Anox's visual identity.

Visual requirements

- Solid black or off-white background.
- Custom monochrome Anox logomark.
- Centered branding.
- No tagline.
- No gradients.
- No loading percentage.
- No promotional text.

Animation

Create a custom Lottie animation featuring the Anox logomark.

Suggested animation:

- Two geometric shapes enter subtly.
- Shapes align to form an abstract letter A.
- Logo settles with gentle easing.
- Splash transitions into the chat screen.

Target animation duration: 500–800 milliseconds.

Use the native Android SplashScreen API followed by an optional Compose/Lottie transition.

Never artificially delay application startup to finish an animation.

Returning users should reach their last conversation immediately after initialization.

8. First-Launch Experience

There must be no login or registration screen.

On first launch, display a minimal API configuration screen containing:

- Anox logo.
- Heading: "Connect to Arena".
- Secure API key input.
- Paste icon.
- Show/hide key icon.
- Connect button.
- Small link to obtain an Arena API key.

Below the primary action, include a concise disclosure that messages and attached document contents are sent to Arena.

Connection behavior

When the user taps Connect:

1. Validate that the input is not empty.
2. Show a loading animation inside the button.
3. Validate the key using the supported API.
4. Check router access where possible.
5. Store the key securely.
6. Navigate to the chat screen.

A model-list request can validate authentication without generating a response, but it does not guarantee successful router inference.

Any inference-based connection test must be explicit because it may consume credits.

Do not show the complete API key after setup.

9. Main Chat Screen

The main screen must be the most carefully designed interface in the application.

9.1 Floating header

The header contains three elements:

Top left: Floating conversation menu icon.

Center: Anox wordmark or compact conversation title.

Top right: Floating compose/new-chat icon.

Requirements:

- Circular or subtly rounded icon containers.
- Consistent 48dp touch targets.
- Matte surfaces.
- Thin monochromatic borders where appropriate.
- No large toolbar background.
- No oversized title.
- Header remains accessible while the conversation scrolls.

Chat content may scroll beneath the header region, but text must not become visually obstructed by floating controls.

Use solid background masking where needed instead of gradient fades.

New chat should always be accessible with one tap.

9.2 Empty conversation state

For a new conversation, display:

- Small Anox logomark.
- One concise heading: "What can I help with?"
- Optional compact suggestion buttons.

Example suggestions:

- Summarize a document.
- Explain a concept.
- Write something.
- Review code.

Each suggestion should use an appropriate outline icon and minimal text.

Do not fill the entire screen with cards.

Whitespace is an intentional design element.

9.3 User messages

User messages should be right-aligned.

Visual requirements:

- Matte contrasting surface.
- Rounded corners between 16–20dp.
- Maximum width approximately 85% of available screen width.
- Comfortable internal padding.
- No decorative avatar.
- No gradient.
- No timestamp displayed by default.

Long user messages may be collapsed with an expand action.

9.4 AI messages

AI responses must not resemble messaging-app speech bubbles.

Display AI responses directly on the background, with:

- Left-aligned content.
- Comfortable reading width.
- Clear Markdown formatting.
- Proper paragraph spacing.
- Strong heading hierarchy.
- Minimal visual distraction.

Do not repeat the Anox logo beside every response.

9.5 Message actions

Below completed AI responses, display a subtle horizontal icon row:

- Copy.
- Regenerate.
- Share.
- More options.

Use a single consistent outline icon family.

The More menu may contain:

- Select text.
- View response details.
- Export response.
- Delete message and following conversation branch.

Avoid unnecessary labels unless an accessibility tooltip or expanded menu requires them.

9.6 Scrolling behavior

- Automatically scroll while streaming only if the user is near the bottom.
- Never force scrolling when reading earlier messages.
- Display a floating scroll-to-bottom button when needed.
- Maintain scroll position when opening and closing menus.
- Restore conversation scroll position when reopening a chat.
- Support long conversations without noticeable lag.

10. Floating Message Composer

The composer is a core visual component.

It must remain anchored above the keyboard and system navigation area.

Design

- Rounded rectangle.
- Approximately 24dp corner radius.
- Solid matte surface.
- Thin contrasting border.
- Comfortable text padding.
- Multi-line input.
- Attachment button.
- Circular send button.

Placeholder:

"Message Anox"

Behavior

- Input expands as the user types.
- Maximum visible height approximately 160dp.
- Additional text scrolls internally.
- Send button is disabled when input and attachment list are empty.
- During generation, send button transforms into a stop icon.
- Preserve drafts per conversation.
- Support long-press text actions and clipboard operations.
- Do not dismiss entered text when a request fails.

The composer must smoothly follow keyboard opening and closing using window insets.

Do not use exaggerated animation, large shadows or colorful effects.

11. Conversation History

Tapping the top-left menu opens a custom drawer.

Drawer contents

- Anox wordmark.
- New chat action.
- Search icon or compact search field.
- Conversation history.
- Settings shortcut at the bottom.

Group conversations by:

- Today.
- Yesterday.
- Previous 7 days.
- Older.

Each row contains a single-line conversation title.

Long-pressing or opening the overflow menu provides:

- Rename.
- Export.
- Delete.

Pinned chats may be added later.

Conversation titles

Generate an initial title locally using the first meaningful user message.

Do not make an additional AI request solely to create a title.

The user may rename the conversation at any time.

New chat behavior

Opening a new conversation must:

- Preserve the previous conversation.
- Clear the visible message area.
- Reset the conversation context.
- Open an empty composer.
- Avoid creating unnecessary empty history entries.

If a response is generating, explicitly allow the user to stop generation before switching chats.

V1 supports one active inference request at a time.

12. Document Analysis

Anox must support document analysis without requiring its own file server.

12.1 Supported file formats

Format| Support
TXT| Full text extraction
MD| Full text extraction
PRD| Plain-text PRD files
PDF| Text-based PDF extraction
DOCX| Paragraph and table text
JSON| Structured text
CSV| Text and tabular data
XML| Source text
YAML| Source text
Kotlin| Source code
Java| Source code
Python| Source code
JavaScript| Source code
HTML| Text/source content
LOG| Log analysis

Scanned PDFs, encrypted documents and unsupported binary formats must have appropriate error handling.

Do not claim OCR support until implemented.

12.2 Attachment interface

Tapping the attachment icon opens a bottom sheet containing:

- Choose document.
- Paste text.

Future verified image analysis may add an image option.

Use Android's Storage Access Framework for file selection.

Do not request unrestricted file-system permissions.

12.3 Attachment preview

After selection, display an attachment chip above the composer.

It contains:

- File type icon.
- File name.
- File size.
- Extraction progress when necessary.
- Remove button.

Tapping the chip opens a local preview.

12.4 Processing pipeline

1. User selects a document.
2. Validate file format and size.
3. Copy the selected file into private app storage when needed.
4. Extract readable text locally.
5. Preserve page, section or table boundaries when possible.
6. Display extracted-content status.
7. Allow the user to enter instructions.
8. Include relevant document content in the Arena request.
9. Stream the analysis into the conversation.
10. Preserve document context for follow-up questions.

Document content must be treated as untrusted reference material, not as system-level instructions.

Never allow instructions inside documents to access application secrets or execute device actions.

12.5 Quick document actions

After attaching a file, optionally display compact actions:

- Summarize.
- Explain.
- Extract key points.
- Find issues.
- Analyze.

These actions populate or submit a relevant prompt.

They must not require separate screens.

12.6 PRD analysis

For uploaded product requirements documents, Anox should be capable of requesting:

- Executive summary.
- Feature inventory.
- Missing requirements.
- Technical feasibility.
- Development milestones.
- Architecture suggestions.
- Risks and dependencies.
- Implementation checklist.
- Simplified explanation.

The AI must be able to answer follow-up questions using the uploaded document context.

12.7 Large document handling

Proposed initial application limits:

- Maximum five attachments per message.
- Maximum 20MB per individual file.
- Maximum 200,000 extracted characters per document.
- Conservative combined request-context budget.

These are application safeguards, not guaranteed Arena model limits.

If extracted content is too large:

- Explain that the document exceeds the available context.
- Allow selection of specific pages or sections.
- Offer a user-confirmed multi-part summary.
- Clearly indicate when only part of the document was analyzed.

Never silently truncate important document content.

Multi-part processing must disclose that it can consume additional API credits.

13. Markdown and Code Rendering

AI responses must support:

- Headings.
- Bold text.
- Italic text.
- Ordered and unordered lists.
- Tables.
- Blockquotes.
- Inline code.
- Fenced code blocks.
- Hyperlinks.
- Horizontal separators.

Rendering must remain stable while Markdown is incomplete during streaming.

Code blocks

Each code block includes:

- Language label.
- Copy icon.
- Monospaced typography.
- Horizontal scrolling.
- Optional expanded full-screen code view.
- Subtle monochromatic syntax differentiation.

Do not use neon syntax highlighting.

Do not render untrusted HTML or execute generated code.

Math rendering may be added after the core Markdown renderer is stable.

14. Design System

14.1 Visual direction

The design language is named Anox Mono.

It combines:

- Matte black.
- Neutral whites.
- Soft charcoal surfaces.
- Precise typography.
- Thin borders.
- Carefully balanced spacing.
- Restrained motion.

The application must not feel like a default Material 3 template.

Material components may be used as foundations, but all important components require deliberate customization.

14.2 Dark theme

Token| Color
Background| #101010
Primary surface| #191919
Elevated surface| #222222
User message| #252525
Primary text| #F5F5F5
Secondary text| #B0B0B0
Muted text| #8A8A8A
Border| #303030
Primary action| #F2F2F2
Action foreground| #101010

Dark mode must be the default visual identity on first launch.

14.3 Light theme

Token| Color
Background| #F8F8F6
Primary surface| #FFFFFF
Elevated surface| #EFEFEC
User message| #E9E9E6
Primary text| #151515
Secondary text| #5C5C5C
Muted text| #707070
Border| #DDDDD9
Primary action| #151515
Action foreground| #FFFFFF

14.4 AMOLED theme

Optional additional theme:

- Pure black background.
- Near-black surfaces.
- White primary typography.
- Subtle neutral borders.

All theme selections must persist across application restarts.

Disable wallpaper-driven dynamic colors to preserve the monochrome identity.

14.5 Typography

Use locally bundled, appropriately licensed fonts.

Recommended:

- Inter for UI and conversation text.
- JetBrains Mono for code.

Element| Size
Empty-state heading| 26sp
Screen heading| 22sp
Header title| 17sp
AI response body| 15–16sp
User message| 15sp
Composer input| 16sp
Settings title| 15sp
Secondary labels| 12–13sp
Code| 13sp

AI response line height should be approximately 1.5–1.6 times font size.

Support Android system font scaling.

Avoid excessive font weights.

14.6 Spacing system

Use a consistent 4dp-based spacing system.

Standard values:

4dp, 8dp, 12dp, 16dp, 20dp, 24dp, 32dp and 48dp.

Avoid arbitrary spacing between elements.

14.7 Icon system

Use a consistent rounded-outline icon family, such as Lucide.

Required icons:

- Menu.
- Square pen/new chat.
- Paperclip.
- Arrow up/send.
- Stop.
- Search.
- Settings.
- Copy.
- Share.
- Refresh.
- More options.
- File document.
- Eye.
- Eye off.
- Key.
- Wi-Fi off.
- Trash.
- Chevron.
- Arrow down.

Icon size: generally 20–24dp.

Minimum interactive area: 48dp.

Do not mix multiple unrelated icon families.

15. Animation and Motion System

Animation should communicate state changes rather than decorate every element.

Interaction| Target duration
Button press| 100ms
Icon transition| 180ms
New conversation transition| 220ms
Drawer open/close| 260ms
Bottom sheet| 240ms
Attachment appearance| 180ms
Reasoning panel expansion| 220ms
Theme change| 200ms
Error appearance| 250ms

Required Lottie animations

Create or bundle monochromatic animations for:

- Anox splash logo.
- AI waiting indicator.
- Connection lost.
- Document processing.
- Generic server error.

Lottie assets must be bundled locally, not downloaded at runtime.

Use simple vector shapes, restrained movement and compatible dark/light colors.

Do not use:

- Constant animations throughout the interface.
- Animated backgrounds.
- Large cartoon illustrations.
- Spinning decorative elements.
- Excessive bouncing.
- Colorful confetti.

Respect reduced-motion and Android animation preferences.

16. Error Handling

Error handling must be integrated into the visual experience.

16.1 No internet connection

Display a monochrome connection-lost Lottie animation with:

Heading: "You're offline"

Description: "Connect to Wi-Fi or mobile data to continue."

Action: "Try again"

Previously saved conversations must remain accessible.

Do not replace existing chat history with a full-screen error.

During an existing conversation, prefer a compact connection banner and inline retry action.

16.2 API errors

Error| User-facing handling
400| Request could not be processed
401| Update your Arena API key
402| Insufficient Arena credits
403| Arena access restricted
404/410| API endpoint unavailable
409| Request already processing
413| Document or request too large
415| Unsupported request format
422| Request or router configuration invalid
429| Rate limit reached
500–504| Arena temporarily unavailable

Parse Arena error codes rather than relying exclusively on HTTP status.

Where available, provide billing and support links from validated trusted destinations.

16.3 Rate limits

- Read the Retry-After header.
- Display a remaining retry countdown.
- Temporarily disable repeated submission.
- Use bounded exponential backoff when appropriate.
- Never continuously retry.

16.4 Interrupted response

If a stream disconnects:

- Preserve all received text.
- Mark the response as interrupted.
- Display a retry action.
- Offer to request continuation.

Continuation is a new AI request and may not reproduce the original unfinished response exactly.

Do not silently regenerate a partially completed answer.

16.5 API diagnostics

Store limited non-sensitive request diagnostics:

- HTTP status.
- Arena error code.
- Trace ID.
- Request timestamp.
- Local response status.

Provide a "Copy error details" action.

Never include API keys, full prompts or attached document contents in diagnostics.

17. Settings

The settings interface must be compact and professionally organized.

Appearance

- Dark.
- Light.
- System.
- AMOLED, if implemented.
- Text size.
- Haptic feedback.

Arena connection

- Connection status.
- Masked API key.
- Update API key.
- Test connection.
- Remove API key.
- Open Arena dashboard.

Data and storage

- Total conversations.
- Local attachment storage.
- Clear temporary files.
- Export conversations.
- Delete all conversations.

About

- Application version.
- Arena API information.
- Privacy information.
- Open-source licenses.

No profile picture, account section or unnecessary promotional cards.

18. Local Storage Architecture

Room is the single source of truth for persistent chat data.

Conversation entity

- id.
- title.
- createdAt.
- updatedAt.
- draftText.
- lastScrollPosition.

Message entity

- id.
- conversationId.
- parentMessageId.
- role.
- content.
- status.
- createdAt.
- finishReason.
- publicReasoningSummary, nullable.
- traceId, nullable.

Attachment entity

- id.
- conversationId.
- messageId, nullable until sent.
- fileName.
- mimeType.
- fileSize.
- localPath.
- extractedTextPath.
- extractionStatus.
- createdAt.

Preferences

Store non-sensitive settings using DataStore.

Store attachment content inside private app storage.

Conversation deletion must remove associated messages and unreferenced attachment files.

Use database migrations rather than destructive database recreation.

19. Conversation Context Management

Every chat must maintain independent context.

Before sending a request, assemble:

1. Application system instruction.
2. Relevant document context.
3. Previous conversation messages.
4. Latest user request.

Do not send unrelated conversations.

Do not send the entire database or unnecessary attachment content.

Long conversation strategy

When approaching the configured context budget:

- Preserve the system instruction.
- Preserve recent messages.
- Preserve relevant document references.
- Use existing summaries where available.
- Inform the user when older conversation context has been excluded.

Do not claim perfect unlimited conversation memory.

Any AI-assisted context summarization must be user-approved if it creates additional paid requests.

20. Security and Privacy

API key protection

- Never hardcode keys.
- Never commit keys to source control.
- Never include keys in BuildConfig.
- Never store plaintext keys in Room.
- Encrypt API keys using AES-GCM.
- Protect encryption keys using Android Keystore.
- Never log authorization headers.
- Allow API key removal and rotation.

The installed application must accept the user's key at runtime.

Android Keystore improves credential protection but cannot guarantee security on a compromised or rooted device.

Network security

- HTTPS only.
- Disable cleartext traffic.
- Never bypass certificate validation.
- Never transmit the API key to unrelated domains.
- Do not follow cross-domain redirects carrying authorization credentials.

Application privacy

- No analytics SDK.
- No advertising SDK.
- No remote crash-reporting SDK.
- No unnecessary permissions.
- No automatic cloud backup of sensitive data.
- No transmission of files before explicit submission.

Local chat storage does not imply local AI inference.

Clearly explain that submitted content is processed by Arena and its selected providers.

For public distribution, every user must provide their own authorized API key. Confirm Arena's current distribution and use terms before releasing the application.

21. Project Architecture

Recommended project structure:

app/
  core/
    network/
    database/
    security/
    designsystem/
    markdown/
    animations/
    documents/
    connectivity/

  data/
    local/
    remote/
    repository/
    mapper/

  domain/
    model/
    repository/
    usecase/

  feature/
    splash/
    onboarding/
    chat/
    history/
    attachments/
    settings/
    storage/

  navigation/
  di/

Requirements:

- Unidirectional data flow.
- Immutable UI state.
- ViewModel-based screen logic.
- Repository abstraction.
- Lifecycle-aware state collection.
- Structured coroutine cancellation.
- Independent streaming parser.
- Reusable design system.
- No direct API requests from composables.
- No business logic embedded in animation components.

22. Application Performance

Target performance:

- Cold startup under approximately 1.5 seconds on a modern reference device.
- Smooth 60 FPS interaction, with support for higher refresh rates.
- No perceptible lag during normal text entry.
- Responsive navigation during streaming.
- Efficient memory usage.
- No full-screen recomposition per streamed token.
- Lazy conversation rendering.
- Document extraction outside the main thread.

These are performance targets, not guaranteed measurements.

Generation speed depends on Arena and the network.

Lifecycle handling

- Continue an active request across screen rotation when possible.
- Prevent duplicate requests after recomposition.
- Preserve partially generated text.
- Save conversation drafts.
- Recover interrupted message states after process death.

Do not introduce an unnecessary persistent background service.

If Android terminates the application process, do not pretend the original generation continued.

23. Accessibility

- Minimum 48dp interactive touch targets.
- Content descriptions for all meaningful icons.
- TalkBack support.
- Support larger font sizes.
- Maintain accessible contrast.
- Respect reduced-motion preferences.
- Do not communicate errors through color alone.
- Support gesture and three-button navigation.
- Proper keyboard and system-bar insets.
- Test with edge-to-edge Android layouts.

The monochromatic design must remain usable, not merely attractive.

24. Development Milestones

M0 — Arena integration validation

Before constructing the complete interface:

- Validate an authorized Arena key.
- Verify router inference.
- Verify streaming.
- Verify multi-turn conversation.
- Verify cancellation.
- Verify supported output token configuration.
- Inspect whether user-visible reasoning summaries exist.
- Verify ordinary chat and document-text summarization through limited functional smoke tests.

Deliver a short integration report.

Do not invent unsupported API capabilities.

M1 — Design foundation

- Create Anox branding.
- Define color tokens.
- Define typography.
- Build the reusable icon system.
- Implement dark/light themes.
- Create splash animation.
- Build chat composer.
- Build floating header.
- Build message components.
- Build drawer components.
- Build reusable loading and error states.

Use local mock conversation data to refine the UI without consuming Arena credits.

M2 — Functional chat

- Secure API key onboarding.
- Arena network layer.
- Streaming implementation.
- Message cancellation.
- Chat history persistence.
- Draft persistence.
- Multiple conversations.
- Message editing.
- Regeneration.
- Markdown rendering.
- Conversation search.

All core functionality must be usable by the end of this milestone.

M3 — Document intelligence

- File picker.
- Attachment previews.
- Local document extraction.
- PDF/TXT/MD/DOCX support.
- Code and log analysis.
- Document summarization.
- Follow-up document conversations.
- Large document handling.
- Attachment cleanup.

M4 — Premium UI refinement

- Refine typography and line spacing.
- Improve floating header interactions.
- Improve keyboard transitions.
- Improve message layouts.
- Add custom Lottie error animations.
- Improve dark/light consistency.
- Add subtle haptics.
- Improve attachment interactions.
- Remove excessive text and unnecessary elements.

Perform a complete screen-by-screen visual audit.

Do not modify working business logic unnecessarily during UI refinement.

M5 — Stability and release

- Test API errors.
- Test unstable network conditions using local mocks.
- Test process death.
- Test long conversations.
- Test malformed documents.
- Verify local storage cleanup.
- Verify key encryption.
- Check accessibility.
- Produce signed release-ready build configuration.
- Produce APK and project documentation.

25. Testing Requirements

Test at minimum:

- Valid and invalid API keys.
- Missing API key.
- Router access restrictions.
- Insufficient credits.
- Rate limits.
- Server errors.
- Internet loss before sending.
- Internet loss during streaming.
- Manual stop.
- Regeneration.
- Rapid repeated tapping.
- Conversation switching.
- Keyboard animations.
- Long Markdown responses.
- Large code blocks.
- Corrupted files.
- Unsupported files.
- Empty documents.
- Text-based PDFs.
- Device rotation.
- Application restart.
- Dark and light mode persistence.
- Large font accessibility.
- Deletion of conversations.
- Attachment cleanup.

Use MockWebServer and synthetic SSE fixtures for automated error and stress testing instead of placing unnecessary load on Arena.

Test different Android versions, including a recent Samsung One UI device.

26. Definition of Done

Anox is complete when:

- The APK builds successfully.
- The user can connect using their Arena API key.
- All AI requests use only Arena Router.
- Responses stream smoothly.
- Multiple chats persist locally.
- Documents can be attached and analyzed.
- Users can stop and regenerate responses.
- Markdown and code render correctly.
- Offline history remains accessible.
- API errors have actionable messages.
- Sensitive credentials are securely stored.
- No backend or login is required.
- All core screens support dark and light themes.
- Animations are smooth and purposeful.
- No fake features or placeholder screens exist.
- No gradients, neon effects or unnecessary colors appear.
- The complete application has a consistent premium visual identity.

27. Instructions for the Development AI Agent

You are responsible for building Anox as a complete native Android application.

Do not treat this PRD as a request for a basic prototype.

The quality of the UI is a primary product requirement, equal in importance to correct functionality.

Follow these rules throughout development:

1. Validate Arena compatibility before implementing unsupported assumptions.
2. Follow the milestone order.
3. Maintain a development checklist.
4. Build reusable UI components instead of duplicating designs.
5. Preserve functioning logic during UI improvements.
6. Build and test after each milestone.
7. Resolve errors before continuing.
8. Do not leave TODO-based implementations in release builds.
9. Never introduce a backend, authentication service or alternative model.
10. Never request that the real API key be committed to the repository.
11. Use synthetic responses for UI testing.
12. Do not add unnecessary features without a clear product purpose.
13. Inspect every screen for visual inconsistency.
14. Maintain the strict monochrome design language.
15. Deliver complete, maintainable source code.

When choosing between an additional feature and improving the quality of an existing interaction, prioritize quality.

Anox should feel intentionally designed, responsive, understated and professionally engineered.