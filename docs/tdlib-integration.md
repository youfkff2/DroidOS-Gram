# TDLib integration & Telegram-iOS behavior mapping

This document describes how DroidOSGram (0.2.0-alpha.1) uses TDLib as its base for all Telegram
functionality, with a restyled UI modeled after the open-source Telegram-iOS client.

## TDLib lifecycle (`core/TdEngine.kt`)

- One `TdlClient` is created for the application process.
- All requests and update handling run on one dedicated single-thread coroutine dispatcher, as
  recommended in TDLib's "Getting Started" guide. `client.allUpdates` is collected on that scope.
- Authorization: `getAuthorizationState` → `setTdlibParameters` → `setAuthenticationPhoneNumber` →
  `checkAuthenticationCode` → `checkAuthenticationPassword` → `Ready`.
  Unsupported TDLib states (email login, registration, other-device confirmation) surface a clear
  message instead of silently stalling.
- TDLib parameters use `filesDir/tdlib/database` and `filesDir/tdlib/files`, `useTestDc=false`,
  message/chat/file databases enabled, secret chats disabled, credentials from `BuildConfig`.

### Caches and updates

`ChatRec`/`User`/`Supergroup`/`BasicGroup`/file caches are maintained from updates:
`updateNewChat`, `updateChatTitle`, `updateChatPhoto`, `updateChatPermissions`,
`updateChatLastMessage`, `updateChatPosition`, `updateChatReadInbox/Outbox`,
`updateChatDraftMessage`, `updateChatIsMarkedAsUnread`, `updateChatBlockList`,
`updateChatNotificationSettings`, `updateChatDefaultDisableNotification`, `updateUser`,
`updateUserStatus`, `updateUserFullInfo`, `updateSupergroup(FullInfo)`,
`updateBasicGroup(FullInfo)`, `updateNewMessage`, `updateMessageContent`, `updateMessageEdited`,
`updateDeleteMessages`, `updateMessageSendSucceeded/Failed`, `updateChatAction`, `updateFile`.
Republishes to `StateFlow`s are coalesced with a 60 ms debounce.

### Chat list

- Main-list chats are those with a `ChatPosition` whose list is `ChatListMain` and `order != 0`.
- Sorting follows TDLib docs: descending `(position.order, chat.id)`; never local timestamps.
- Initial bootstrap calls `loadChats(ChatListMain, 100)` + `getChats(ChatListMain, 100)` for up to
  three pages; scrolling near the end calls `loadMoreChats()` for one more page. TDLib's 404
  "list is already loaded" marks the list complete.

### History

- Initial page: `getChatHistory(chatId, fromMessageId = 0, offset = 0, limit = 50, onlyLocal = false)`,
  returning newest-first. Messages are stored in an ascending `TreeMap` keyed by message id.
- Older pages use the oldest stored positive message id as `fromMessageId`; results are filtered to
  `id < oldest` and added to the map. Empty batches mark the beginning of history.
- After the first page (and whenever the newest messages are shown), `viewMessages` is called with
  the actual ids of up to 25 newest server messages. TDLib ignores an empty id list; passing real
  ids marks the chat read and makes TDLib poll reactions / view counters for recently viewed
  messages, which it then delivers through `updateMessageInteractionInfo`.
- Message edits, content changes and interaction info (reactions, view counters) are tracked in
  per-message override maps keyed by `(chatId, messageId)`, so updates apply even before a chat is
  reopened. The conversation flow republishes on each relevant update.
- Reactions map from `MessageInteractionInfo.reactions`: emoji (`ReactionTypeEmoji`, rendered with
  the bundled Apple-style artwork), custom emoji (`ReactionTypeCustomEmoji`, resolved via
  `getCustomEmojiStickers` like inline custom emoji) and paid reactions (`ReactionTypePaid`).
- Live updates mutate the per-chat map in id order and the conversation flow republishes.

### Files: avatars, photos, stickers, custom emoji

- Every `File` is tracked through `updateFile`. `pathFor(file)` returns the local path if complete,
  otherwise calls `downloadFile(id, priority = 16, offset = 0, limit = 0, synchronous = false)`
  once and returns `null` (UI shows a placeholder or emoji fallback).
- **Custom emoji** in `FormattedText.entities` (`textEntityTypeCustomEmoji`) are resolved lazily via
  `getCustomEmojiStickers([id])`. The sticker's format decides rendering:
  - `stickerFormatTgs` → gzip-compressed Lottie JSON; decompressed off-main-thread and rendered
    with `lottie-compose` (`LottieCompositionSpec.JsonString`).
  - `stickerFormatWebp` → Coil image.
  - `stickerFormatWebm` → the actual `.webm` file is downloaded and played with its VP9 alpha
    channel through `dev.mediacache:alpha-video` (+ `alpha-video-vpx` software fallback), drawn
    in Compose via `AndroidView` around `AlphaVideoView`; playback loops while visible, pauses
    with the activity lifecycle, and falls back to the thumbnail / original emoji while loading or
    if decoding fails. This covers both video stickers and animated Premium custom emoji
    (`alpha-video` MIT + libwebm/libvpx BSD notices are bundled in `assets/licenses/`).
  - Until the asset is ready (or if it fails), the original emoji character is shown inline.
- Text entities map to span styles: bold, italic, underline, strikethrough, spoiler, code/pre,
  quote, mention/hashtag, url/text-url links (clickable `LinkAnnotation.Url`).
- **Apple-style emoji** (`ui/components/AppleEmoji.kt`): Unicode emoji clusters in message rich
  text are replaced with inline artwork from the bundled `emoji-datasource-apple` 16.0 sprite sheet
  (`assets/apple_emoji/sheet64.png`, ~4.5 MB, decoded per glyph with `BitmapRegionDecoder` and an
  LRU cache). `EmojiText` applies the same rendering to chat titles, previews, reactions, names,
  bios, polls, reply snippets and other user-provided labels. Emoji are matched by canonical
  Unicode sequence (variation selectors stripped), covering skin-tone modifiers, flags, keycaps
  and ZWJ sequences. The `emoji-datasource-apple` MIT license is bundled in `assets/licenses/`.

### Profile & contacts

- `getContacts()` gives user ids; missing users are fetched with `getUser`.
- Bios/descriptions come from `getUserFullInfo`, `getSupergroupFullInfo` and
  `getBasicGroupFullInfo`, cached and refreshed through their `update*FullInfo` updates.
- `openPrivateChat(userId)` uses `createPrivateChat(userId, false)`.
- `setName` / `setBio` implement profile editing.

## Telegram-iOS behavior mapping

| Telegram-iOS source (reference checkout) | DroidOSGram equivalent |
| --- | --- |
| `ChatInterfaceStateInputPanels.swift` — broadcast channels use `ChatChannelSubscriberInputPanelNode` when the user is not a member or lacks `sendSomething`; otherwise the composer | `core/Logic.kt#computeInputMode` + `ui/chats/ConversationScreen.kt#InputPanel`: non-member channel/supergroup → **Join** bar (`joinChat` on tap only); member channel without posting rights → **Mute/Unmute** bar (`setChatNotificationSettings`); restricted group → locked bar; blocked private chat → blocked bar; composer only with posting permission. `TdEngine#canPostInSupergroup/canPostInBasicGroup` resolves effective rights: creator, administrator (`rights.canPostMessages` for channels, always for groups), `ChatMemberStatusRestricted.permissions`, otherwise `Chat.permissions.canSendBasicMessages`; non-members can never post |
| Channel membership status checks | `ChatMemberStatusMember/Administrator/Creator`, `ChatMemberStatusRestricted.isMember`, `ChatMemberStatusLeft/Banned` from `Supergroup.status` / `BasicGroup.status` |
| Chat list sections & ordering from TDLib positions | `ChatListScreen` with pinned/unread/muted indicators, `ChatPosition.order` sorting |
| Large title headers, grouped inset cards, floating translucent bars, Liquid Glass chrome | `components/LiquidGlass.kt` — Haze 2.3.0 real backdrop blur (`chromeBlur`, `LargeTitleHeader`) and Liquid Glass surfaces (`liquidGlass`, `GlassCircleButton`, `GlassPillButton`) with scrolling content marked `hazeSource`; used by the floating tab bar, chat list/contacts/settings/search/profile/conversation bars and composer, and the auth card. Grouped cards use the lighter `glassSurface` material. |
| Bubble tails, reply strips, sender colors, sticker sizing | `ui/chats/MessageContent.kt` |

## Tests

`app/src/test/java/com/droidosgram/app/core/LogicTest.kt` covers the pure logic:

- input-mode matrix (the channel-composer regression: channels never get a composer unless member
  with posting permission),
- mute state resolution, phone normalization/validation,
- relative time labels, day headers, compact counts, member counts, duration and file sizes,
- chat preview composition (media without caption shows the label exactly once),
- friendly TDLib error translation.

## Known limitations / next slices

- Sending is text-only; no attachments, replies, forwarding, editing, deletion from UI yet.
- Audio/voice/video messages are metadata cards; no playback or streaming of message media.
- `.tgs` (Lottie) and `.webm` (VP9 alpha video) stickers and custom emoji animate; animated
  custom emoji outside opened conversations are still plain text.
- Stories, calls, live locations, poll voting, message search on server, folders/archive tab,
  and push notifications are not part of this slice.
- Video playback and richer video previews are not implemented yet (photo/video posts currently
  show their TDLib thumbnail; tapping opens the zoomable image viewer).
- Tab-switch / screen transition animations are not implemented yet.
- Custom (Premium) emoji currently render inside opened conversations (where `FormattedText`
  entities are mapped). They are not yet rendered in chat-list previews, profile names/bios or
  other plain-string labels, which fall back to the text/emoji character.
- Unread badges rely on TDLib updates; viewing messages calls `viewMessages` with real message ids.
