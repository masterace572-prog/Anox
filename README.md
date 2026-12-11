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
  Keystore (AES-GCM), provisioned by the developer at build time — never
  committed, never entered by the user.
- **Web search**: Tavily Search integration with Auto/Search/Off control,
  real source citations, and bounded search usage.
- **TTS pronunciation**: Read AI responses aloud with selectable
  India/UK/US voices and Slow/Normal/Fast speeds.
- **Voice-to-text input**: Mic button in composer, recognized speech
  inserted for editing (no auto-send).
- **Document intelligence**: Attach TXT/MD/PRD/JSON/CSV/DOCX/PDF for
  context-grounded responses with follow-up questions.
- **Strict monochrome "Anox Mono" design**: matte black/white, no
  gradients, no emoji in UI chrome.

## Building

GitHub Actions is the primary build environment.

### Debug APK

1. Push to any branch (or run the **Android CI** workflow manually:
   Actions → Android CI → Run workflow).
2. Download the **`anox-debug-apk`** artifact from the workflow run.

### Release APK (signed, private)

The **Release** workflow (`Actions → Release → Run workflow`) runs unit
tests, instrumentation tests, builds the release APK with R8 + resource
shrinking, signs it, verifies the signature with `apksigner`, generates
SHA-256 checksums, and uploads the artifact.

**Prerequisites — set up GitHub Actions Secrets before running:**

1. **Signing keystore** — Generate a permanent signing keystore:

   ```bash
   keytool -genkeypair -v \
     -keystore anox-release.jks \
     -keyalg RSA -keysize 2048 -validity 10000 \
     -alias anox
   ```

   Store the keystore file securely. Never commit it to the repository.

2. **Add repository secrets** (Settings → Secrets → Actions → New
   repository secret):

   | Secret | Value |
   | --- | --- |
   | `ANOX_KEYSTORE_B64` | Base64-encoded contents of `anox-release.jks` |
   | `ANOX_KEYSTORE_PASSWORD` | Keystore password |
   | `ANOX_KEY_ALIAS` | Key alias (e.g. `anox`) |
   | `ANOX_KEY_PASSWORD` | Key password |

3. **Run the Release workflow** with the version name input (e.g. `1.0.0`).
   Download the **`anox-v1.0.0-release`** artifact.

### Local builds

Locally (JDK 17 + Android SDK 35 required):

```bash
./gradlew testDebugUnitTest   # JVM unit tests
./gradlew assembleDebug       # debug APK → app/build/outputs/apk/debug/
```

## Configuration

Credentials are provisioned by the developer before build time. The
final app has no user-facing configuration screens — users install and
start chatting immediately.

### Arena API Key (developer — GitHub Secrets)

1. Create a key at `https://platform.arena.ai/dashboard/keys`.
2. Add a repository secret: **Settings → Secrets → Actions → New
   repository secret** → name `ANOX_ARENA_KEY` → value = your Arena key.
3. The Release workflow reads this secret at build time and
   XOR-obfuscates it into the APK. The app auto-provisions it into
   Android Keystore on first launch — no user input needed.

### Tavily Search Token (developer — GitHub Secrets)

1. Create a subscription token at `https://app.tavily.com/`.
2. Add a repository secret: **Settings → Secrets → Actions → New
   repository secret** → name `ANOX_TAVILY_KEY` → value = your Tavily
   token.
3. The Release workflow reads this secret at build time and
   XOR-obfuscates it into the APK. The app auto-provisions it into
   Android Keystore on first launch.

> **Local builds**: For local `./gradlew assembleRelease`, copy
> `app/credentials.properties.template` to `app/credentials.properties`
> (gitignored) and fill in the keys. CI builds use GitHub Secrets only.

> **Security note**: Obfuscation and signing reduce casual extraction
> but do NOT make credentials embedded in an APK impossible to extract.
> This mechanism is appropriate for a private two-person deployment
> where the APK is distributed directly by the developer. For truly
> secure configuration-free deployment, a gateway would be required.

### Installation from debug to release

The release signing certificate differs from the debug certificate.
**Uninstall the debug build before installing the release build.**
Before uninstalling, export conversations via **Settings → Export
conversations** to preserve chat history. Never silently delete
application data.

To retain signing identity for future updates, keep the same release
keystore and passwords — store them securely offline.

## Status

**V1 complete + M6 final signed release**: M0–M6 all delivered. CI
green with unit tests, instrumentation tests, and debug APK artifact.
Release workflow ready for signed APK builds. See
`REQUIREMENTS_UPDATE.md` for the full V1 feature matrix and
`PROGRESS.md` for the session log.
<!-- Trigger CI re-run for transient KSP resolution failure -->
