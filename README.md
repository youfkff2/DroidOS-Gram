# DroidOS-Gram

![Android CI](https://github.com/youfkff2/DroidOS-Gram/actions/workflows/android-ci.yml/badge.svg?branch=main)

An independent, clean-room **Telegram client for Android** that recreates the iPhone Telegram (2026, Liquid Glass) interface in Jetpack Compose, backed by Telegram's official **TDLib**.

> **Status: `0.1.0-alpha.1`** — early alpha. The Liquid Glass UI slice, the debug-only Demo Mode and the real TDLib backend all build locally and in CI; on-device QA and a live end-to-end Telegram sign-in test are still pending (see [Verification](#verification)). Real mode requires your own Telegram API credentials.

DroidOS-Gram is not affiliated with, endorsed by, or sponsored by Telegram or Apple. It contains no code or assets copied from Telegram's official apps, Re:Ext, exteraGram, or other third-party clients. See [Disclaimer](#disclaimer).

---

## What's in this alpha

### Liquid Glass design language
- Compose-drawn translucent glass surfaces: layered gradient fills, top/bottom rims, specular highlights and soft shadows, on light and dark palettes. No platform blur or `RenderEffect` is used, so the look degrades gracefully from **Android 8 (API 26)** to **Android 17 (API 37)**.
- Floating glass tab bar (Contacts, Calls, Chats, Settings) with a separate search circle, capsule headers, segmented controls, grouped cards, action sheets and counter badges.
- Bundled **Inter** typeface and original vector/Compose-drawn wallpapers, media art and patterns.
- Layout and measurements follow the official [`telegram-ios`](https://github.com/telegrammessenger/telegram-ios) design docs and public App Store screenshots (2026). See [Design references](#design-references).

### Chat list
- Glass header: Edit pill, centered “Chats ★” with the new-chat / inbox capsule, and overlapping mini story avatars that appear once you scroll past the stories row.
- **Stories row**: My Story with blue ring and “+” badge, peer stories with per-peer gradient rings (grey once read) and a red LIVE badge. In debug Demo Mode, tapping opens a full-screen story viewer with segmented progress bars, captions and a glass reply bar. In real mode active stories come from TDLib's `UpdateChatActiveStories` (rings and LIVE only); opening or posting a story explains that it is not available yet.
- **Folder strip**: pinned glass capsule with unread-accented titles and count badges. Demo Mode seeds All / Groups / WORK / Bots / Personal / Unread; real mode shows your Telegram folders.
- **Chat rows**: pinned first, 56 dp avatars, pinned/muted markers, unread blue/grey counters, delivery ticks, swipe actions (Mute/Unmute, Delete) and a long-press action sheet (mute, pin, mark read/unread, delete).

### Calls tab
- iPhone-style Calls tab with rounded call rows: missed calls in red, direction arrow, video-camera marker, formatted duration, time and a glass call-back button.
- Demo Mode seeds sample calls; real mode shows an honest empty state — **no VoIP or real call log is wired yet**. Call-back and add-call buttons explain that calls are not part of this alpha.

### Profile page
- Full-bleed coloured gradient header with a subtle cat pattern, blue-tinted glass back button and Edit pill, large ringed avatar, name with verified star, status line, and five translucent action tiles.
- Optional music strip, white bio card, segmented glass tab switcher (**Gifts · Media · Files · Links · Music**) and an edge-to-edge 3-column media grid with video duration badges; Files and Links render as list rows; Gifts and Music show honest empty states.
- Your own profile opens from Settings; peer profiles open from the chat title/avatar. Actions include edit profile (own), copy username/phone/link, open chat, pin, mute, block (private chats) and delete chat with confirmation.

### Conversations
- Glass top bar: back circle with unread badge for other chats, centered title pill (name + status/typing, plus a DEMO pill in Demo Mode) and round avatar that opens the profile.
- Message bubbles: grouping by sender/time, tails, reply quotes, forwarded labels, edited marker, delivery ticks, plus **colored sender names** in group chats, **reaction pills** inside bubbles, centered **service pills**, photo and video bubbles, document cards, and **voice bubbles** with play button, waveform, duration and translate shortcut (playback and transcription show a banner instead of pretending to work).
- Scroll-to-bottom glass circle, typing indicator, and a glass composer with attach, Message field, send arrow / mic.
- Send and receive text, reply, edit, copy, delete (for me / for everyone), forward, and attach photos or documents. Incoming photos, videos, documents and voice notes are fetched from TDLib on demand.

### Search, contacts and settings
- Unified search screen with recent chats, matching contacts/chats and message history results.
- Contacts tab with alphabet index, presence text and tap-to-chat.
- Edit profile (first name, last name, bio up to 140 characters).
- Settings: profile card (opens your profile), Appearance (System / Light / Dark), haptics toggle, Demo Mode controls (Reset / Exit, debug only), About, and open-source licenses with the bundled Inter license.
- Sign-in and sessions: real Telegram sign-in through TDLib (phone → code → two-step password), session persistence in TDLib's local database, sign-out, retry/recovery states, plus a **debug-only** “Debug setup” form for entering API ID / hash on-device.

### Not yet implemented / known gaps
- **Real Telegram end-to-end is unverified**: no credentials, physical device or emulator were available in the build environment.
- **Calls**: no VoIP signalling, outgoing calls, ringing or call log from TDLib; real-mode calls list is empty on purpose.
- **Stories**: real mode shows TDLib active-story rings/LIVE only; viewing, replying, reactions and posting stories are not implemented (the demo viewer is sample content).
- **Gifts, music playback, voice playback/transcription**: shown as honest empty states or banners.
- **Polls, quizzes, locations, contacts, dice, games, invoices** and other rich message types are labelled placeholders; poll cards are not rendered yet.
- **Media viewer, galleries, pinch-to-zoom grid levels (3/5/15), paging beyond loaded history**: tapping media explains that the viewer isn't available yet.
- **No push notifications or background message sync**; TDLib runs while the app process is alive.
- Conversations load the latest 50 messages; older-history pagination is missing.
- Chat folders/archive cannot be created or edited in the app; archive has no dedicated UI.
- Profile photo upload, username editing, group/channel administration, album/multi-photo sending, voice recording and drafts are not implemented.
- Blocking is only offered for private chats.
- TDLib's local database uses an empty encryption key and relies on Android's app sandbox.

---

## Design references

The 2026 look was recreated from public first-party material only:

- Official [`telegrammessenger/telegram-ios`](https://github.com/telegrammessenger/telegram-ios) repository docs: chat list v2 design, settings v2 design, shared media grid design, profile gifts design, rich-text composer and context-menu notes, plus component/theme references (`ChatListFilterTabContainerNode`, `ChatListV2ScreenStories`, `TabBarComponent`, `DefaultDayPresentationTheme`, `DefaultDarkPresentationTheme`) for measurements and color values.
- Public App Store screenshots of Telegram for iPhone (2026): chat list (“Fast”), rich group chat (“Powerful”), profile / cloud media (“Cloud-based”) and companion light/dark chat frames.

Only those references informed sizes, spacing, colors and structure. All Kotlin/Compose code, vector artwork, patterns, media placeholders and demo content are original to this project.

---

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin (built-in Kotlin in AGP 9.5.3), Compose compiler plugin 2.5.0 |
| UI | Jetpack Compose + Material3 foundations, custom iOS 26 / Liquid Glass component layer, Compose BOM 2026.12.00 |
| Telegram | Official TDLib 1.8.72 via `dev.g000sha256:tdl-coroutines-android:20.0.0` |
| State | Kotlin coroutines / `StateFlow`, manual DI through `AppViewModel` |
| Persistence | AndroidX DataStore (theme, haptics, session mode, debug credentials), TDLib local database |
| Images | Coil 2 |
| Build | AGP 9.5.3, Gradle 9.6.0, `compileSdk 37` (`compileSdkMinor 1`, API 37.1), `targetSdk 37`, `minSdk 26` |
| Tests | JUnit 4, `kotlinx-coroutines-test` |

---

## Project structure

```
app/src/main/java/com/droidosgram/app/
├── AppViewModel.kt              # Session lifecycle, repositories, banners
├── DroidOsGramApplication.kt
├── MainActivity.kt              # Edge-to-edge Compose host, theme + system bars
├── core/
│   ├── data/
│   │   ├── TelegramRepository.kt        # Backend contract, AuthState, ConnectionState
│   │   ├── TdLibTelegramRepository.kt   # Real TDLib backend (chats, messages, stories rings, reactions…)
│   │   └── SettingsStore.kt             # DataStore preferences
│   └── model/
│       ├── Models.kt             # Chat, Message, Story, CallEntry, ProfileMusic, reactions, sorting helpers
│       └── ProfileContent.kt     # Profile media/files/links aggregation + call/story formatting
└── ui/
    ├── AppNavigation.kt         # Custom route stack, 4-tab Home shell, story viewer overlay
    ├── auth/                    # Phone / code / 2FA screens
    ├── onboarding/              # Welcome screen, debug setup dialog
    ├── chats/                   # Chat list, stories row, sticky folders, swipe rows, story viewer
    ├── calls/                   # Calls tab
    ├── profile/                 # Full profile page (header, tiles, music strip, tabs, media grid)
    ├── search/                  # Unified chat + message search
    ├── chat/                    # Conversation, bubbles, reactions, service pills, voice/video content
    ├── contacts/                # Contacts tab
    ├── settings/                # Settings, Edit profile, licenses/about
    ├── components/              # Liquid Glass primitives, iOS-style controls, wallpapers, ticks
    ├── theme/                   # Colors (incl. sender palettes), typography, theme
    └── util/                    # Formatting helpers

app/src/debug/.../demo/          # Debug-only Demo Mode engine + repository + previews
app/src/release/.../demo/        # Release stub: DemoSupport.available = false
app/src/test/                    # JVM unit tests (formatting, models, profile content, conversation items)
app/src/testDebug/               # Demo engine tests
.github/workflows/android-ci.yml # CI: tests, lint, debug + release APK builds
```

Architecture notes:
- **Single module, single Activity.** Navigation uses a small state-driven route stack with animated transitions; there is no Navigation Compose dependency.
- **`TelegramRepository`** is the only boundary between UI and backend. `TdLibTelegramRepository` (real) and the debug-only `DemoTelegramRepository` both implement it.
- **Demo Mode cannot leak into release builds.** `DemoSupport` lives in source-set-specific folders; the release version reports unavailable and `DemoTelegramRepository` is not compiled into release.
- **Real mode never falls back to fake data.** If TDLib cannot authenticate or load data, the UI shows an explicit error/empty state or an honest “not available yet” banner.

---

## Getting started

### Prerequisites
- JDK 21 (CI uses Temurin 21).
- Android SDK with:
  - Platform **Android 37.1** (`platforms;android-37.1`) and Platform 37.0 (`platforms;android-37.0`)
  - Build-Tools **37.0.0**
  - Platform-Tools
- Set `ANDROID_HOME` (or create an untracked `local.properties` with `sdk.dir=...`).

### Build and test

```bash
# Unit tests (the debug variant also runs the Demo Mode tests)
./gradlew :app:testDebugUnitTest

# Android Lint
./gradlew :app:lintDebug

# Debug APK (Demo Mode available)
./gradlew :app:assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk

# Release APK (R8, unsigned; real mode only)
./gradlew :app:assembleRelease
# -> app/build/outputs/apk/release/app-release-unsigned.apk
```

On Windows use `gradlew.bat`. The debug application ID is `com.droidosgram.app.debug`, the release ID is `com.droidosgram.app`.

---

## Connecting real Telegram

DroidOS-Gram ships **no API credentials**. Create your own application at [my.telegram.org](https://my.telegram.org) → *API development tools* to get an **API ID** and **API hash**, then choose one of:

1. **Local Gradle properties (recommended for local builds)** — add to `~/.gradle/gradle.properties` (never to this repo):

   ```properties
   TELEGRAM_API_ID=1234567
   TELEGRAM_API_HASH=your_api_hash_here
   ```

   Environment variables with the same names are also read.

2. **CI secrets** — add `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` as GitHub Actions repository secrets. They are passed only as environment variables and compiled into `BuildConfig`. When set, the debug APK downloaded from CI can sign in immediately; note that anyone who obtains that APK can extract the embedded credentials. Leave the secrets unset if you don't want that.

3. **Debug-only in-app setup** — in a debug build, tap **Sign in with Telegram** without build-time credentials. The “Debug setup” screen accepts an API ID and API hash and stores them in the app's private DataStore. This path is disabled in release builds.

After credentials are present, the app starts a TDLib client with a local database under the app's private files directory (`<filesDir>/tdlib/`), and walks through phone number → login code → 2FA password (if enabled). Login code / 2FA errors and flood waits are shown inline.

> **Note:** TDLib's local database in this alpha uses an empty database encryption key and relies on Android's app sandbox for protection. Do not use it on rooted or shared devices with sensitive accounts yet.

### Demo Mode
Debug builds only. Demo Mode seeds sample chats, folders, contacts, messages, stories, calls, profile music, reactions, service pills and Saved Messages media locally, simulates sending/sent/read ticks and auto-replies, and never opens a network connection. It is intentionally absent from release builds.

---

## Continuous integration

Workflow: [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) ([runs](https://github.com/youfkff2/DroidOS-Gram/actions/workflows/android-ci.yml))

- Triggers on pull requests to `main`, pushes to `main`, and manual `workflow_dispatch`.
- Runs on `ubuntu-latest` with JDK 21: installs SDK packages, runs the unit tests, Android Lint, `assembleDebug` and R8 `assembleRelease`.
- Uploads artifacts (14-day retention):
  - `droidosgram-debug-apk` — installable debug APK (`app-debug.apk`).
  - `droidosgram-release-apk-unsigned` — unsigned release APK.
  - `droidosgram-reports` — lint HTML report and unit-test reports.
- Optional `TELEGRAM_API_ID` / `TELEGRAM_API_HASH` repository secrets are wired through as environment variables (never echoed). Fork pull requests do not receive secrets.

---

## Verification

Last verified locally on 2026-12-31 (Windows 11, JDK 21, Android SDK API 37.1):

| Check | Result |
| --- | --- |
| `:app:testDebugUnitTest` | Passed — 32 tests, 0 failures (`FormattingTest` 6, `ModelsTest` 6, `ConversationItemsTest` 5, `ProfileContentTest` 6, `DemoChatEngineTest` 9) |
| `:app:lintDebug` | Passed — 0 errors, 12 warnings (non-blocking; `abortOnError = true`) |
| `:app:assembleDebug` | Passed — `app-debug.apk` produced (90.3 MB, includes TDLib native libraries) |
| `:app:assembleRelease` | Passed — R8 + resource shrinking, unsigned release APK produced (69.5 MB) |
| Headless Compose preview renders | 12 previews rendered with Android Studio's `preview render`: light/dark chat list, calls, profile (own + peer), conversation (1:1 + group) and more; compared against the public App Store frames and official `telegram-ios` measurements |
| GitHub Actions CI | See the [latest runs](https://github.com/youfkff2/DroidOS-Gram/actions/workflows/android-ci.yml) — runs on the PR |

**Not yet verified:**
- Installing and using the APK on a physical device or emulator (the build environment had no device/AVD and hardware virtualization disabled).
- Live Telegram sign-in, chat syncing, sending/receiving, media upload/download, story rings and logout against real Telegram servers with real API credentials.
- Motion, animations, haptics, keyboard/insets and Android 8–17 runtime behavior on-device.

Demo Mode behavior and UI data helpers are covered by unit tests, and key screens were visually reviewed through preview renders, but neither substitutes for real-device and real-account testing.

---

## Roadmap ideas (post-alpha)

- On-device QA pass and real-account end-to-end test, then issue triage.
- Real voice message playback and transcription; voice recording; media gallery with paging and pinch zoom levels (3 / 5 / 15).
- Poll cards and richer message types; stories viewing, reactions and posting; gifts and profile music playback.
- Calls (VoIP) integration.
- Background message sync + push notifications (FCM or TDLib background mode).
- Folder management, archive UI, channel and group administration.
- Signed release configuration and Play-ready packaging.

---

## Disclaimer

DroidOS-Gram is an independent open-source project. It is **not** affiliated with Telegram FZ-LLC, Telegram Messenger Inc., or Apple Inc. “Telegram” is a trademark of its respective owner; “iOS”, “iPhone” and “Liquid Glass” are trademarks of Apple Inc. The iOS-inspired look is an original Compose implementation and does not include Apple's proprietary assets or system chrome.

Third-party components retain their own licenses: official TDLib (Telegram), `tdl-coroutines` wrapper, AndroidX / Jetpack Compose / Material Icons (Apache 2.0), Coil (Apache 2.0), and the Inter typeface (SIL OFL 1.1 — license text bundled at `app/src/main/assets/licenses/Inter-OFL.txt`).
