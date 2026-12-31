# DroidOSGram

A third-party Telegram client for Android built on Telegram's official
[TDLib](https://core.telegram.org/tdlib), styled after the open-source
[Telegram-iOS](https://github.com/TelegramMessenger/Telegram-iOS) app with a liquid-glass
interface and the Inter typeface.

> A third-party Telegram client powered by the official TDLib API.

## What's inside

- **Official TDLib is the base** for all Telegram functionality, via the coroutine bindings
  `dev.g000sha256:tdl-coroutines-android` (which package the official `libtdjsonjava` library).
  Authorization, chats, history, profiles, photos, custom emoji, stickers, updates and downloads
  all come from TDLib; nothing is mocked or bundled.
- **Restyled like Telegram-iOS**: the UI is built with Kotlin + Jetpack Compose using Telegram-iOS
  interaction patterns with the Inter typeface. Navigation bars, search fields, the floating tab
  bar, conversation bars and the composer use real backdrop blur and Liquid Glass materials
  (Haze 2.3.0: progressive blur, refraction, specular rim, tint and press response) over the
  scrolling content, rather than flat translucent fills.
- **No credentials in the repository.** `TELEGRAM_API_ID` / `TELEGRAM_API_HASH` are read at build
  time from Gradle properties or environment variables and compiled into `BuildConfig`.

## Features in this build (0.2.0-alpha.1)

- Phone / login-code / two-step-password authorization handled directly through TDLib.
- Chat list driven by TDLib `ChatPosition` ordering, with unread badges, muted/pinned markers,
  online indicators and incremental list loading (`loadChats`).
- Full conversation history from Telegram (`getChatHistory`) with paging into older messages,
  day separators, replies, forwards, reactions, view counts, service messages, polls,
  documents, audio/voice metadata and photo/video thumbnails.
- **Channel & restricted-chat input panels** ported from Telegram-iOS
  `ChatInterfaceStateInputPanels.swift`: non-members see **Join**, channel members without posting
  rights see a **Mute/Unmute** bar, restricted groups get a locked notice, and only chats where
  TDLib reports `canSendBasicMessages` (as a member) get a text composer.
- Custom emoji and stickers resolved from Telegram (`getCustomEmojiStickers` + sticker files):
  animated `.tgs` assets render with Lottie, static `.webp`/thumbnail assets with Coil, and
  animated `.webm` video stickers / custom emoji play with their alpha channel intact through the
  `alpha-video` player (MIT/BSD notices in `assets/licenses/`), with the original emoji character
  as fallback while downloading.
- **Apple-style emoji** across message text, captions, reactions, previews, names and bios via
  bundled `emoji-datasource-apple` artwork (MIT notice in `assets/licenses/`), plus custom-emoji
  and paid reactions refreshed through TDLib `viewMessages` and `updateMessageInteractionInfo`.
- Contacts, profiles (bio via `getUserFullInfo` / full group info), Saved Messages,
  local search across loaded chats and contacts, fullscreen zoomable photo viewer.
- Settings: edit first/last name and bio (`setName` / `setBio`), System/Light/Dark appearance,
  about screen, logout.
- Premium star beside the "Chats" title **only** when `user.isPremium` is true.

### Not implemented yet (shown honestly, never faked)

- Real VoIP calls, stories, voice/audio/video playback, video previews, sending media or stickers,
  live location, polls voting, message deletion/forwarding/replying from the composer, and push
  notifications.
- Tab-switch and screen transition animations.
- Custom (Premium) emoji outside opened conversations: chat-list previews and profile names/bios
  currently show plain text/emoji characters rather than resolving `FormattedText` custom emoji.

## Build

Requirements: JDK 17+ (CI uses 21), Android SDK with API 37 platform + build-tools 37.0.0.

```bash
export TELEGRAM_API_ID=12345
export TELEGRAM_API_HASH=your_api_hash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Without the two variables the app still builds and runs, but the sign-in screen explains that
Telegram API credentials are missing instead of contacting Telegram.

## Architecture

```
app/src/main/java/com/droidosgram/app/
  DroidOsGramApplication.kt   Application-scoped TdEngine + preferences
  MainActivity.kt             Edge-to-edge Compose host
  core/
    TdEngine.kt               Single-dispatcher TDLib client, caches, update handling, downloads
    Models.kt                 UI-facing immutable models (TDLib DTOs never reach the UI)
    Logic.kt                  Pure formatting / input-mode / error helpers (unit tested)
  ui/
    theme/Theme.kt            DroidColors, Inter typography, glass modifiers, AppPrefs
    components/LiquidGlass.kt Haze liquid glass surfaces, chrome blur, large-title headers
    components/Components.kt  Avatar, glass text field/buttons, cards, badges
    auth/AuthScreen.kt        Phone, code and 2FA password flows
    home/HomeScreen.kt        Floating glass tab bar (Chats / Contacts / Settings)
    chats/                    Chat list, conversation, message bubbles, rich text, media viewer
    contacts/                 Contacts list
    profile/                  User/channel/group profile
    search/                   Local chat & contact search
    settings/                 Settings, edit profile, about, logout
```

See [docs/tdlib-integration.md](docs/tdlib-integration.md) for the TDLib call/update map and
the Telegram-iOS behavior mapping.
