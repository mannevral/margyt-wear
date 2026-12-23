# MargyTPlus 0.8.0-beta — recovered architecture

> Source: user-provided APK `cat.narezany.margytplus`, SHA-256 `adca29fd17a1a0eac95580d655867993b7f93a0fc93a77a3d59c1cb0602e867b`. This records DEX metadata, string references, and a best-effort Dalvik call/reference walk. It is not original source code and does not claim that every branch has been decompiled or executed.

## APK facts

- Package: `cat.narezany.margytplus`
- Version: `0.8.0-beta`
- Three DEX files: `classes.dex`, `classes2.dex`, `classes3.dex`
- 492 first-party class definitions across the DEX files.
- 135 classes under `data.mobile`; 157 under `data` including `data.mobile`; 256 under `ui`.
- Assets: `assets/account_action.js`, `assets/im_bridge.js`.

## High-level component graph

```text
MainActivity / Compose UI
  ├─ FeedScreen / FeedUiState / FeedPlayback / FeedPreloader
  ├─ CommentsSheet / CommentsUiState
  ├─ SearchScreen / SearchUiState
  ├─ ProfileScreen / ProfileUiState / ProfileList
  └─ TikTokWebLoginActivity
       └─ WebView + WebAccountTransport

MobileRepository (composition root / application facade)
  ├─ MobileFeedClient       native HTTP + app/device params + session cookies
  ├─ NativePassport         password / QR / web-cookie session exchange
  ├─ NativeSocial           native feed/profile/comments/social operations
  ├─ AccountStorage         encrypted session persistence
  ├─ ProfilePostsCache      cached profile pages
  ├─ ProfilePostsLoader     cache + native/web fallback
  └─ AccountWebApi          interface to web-account operations

FeedParser / SocialParser / model classes
  └─ FeedPage, FeedVideo, FeedUser, NativeComment, NativeProfile, SearchPage, ...

TikTokMediaDataSource (Media3 DataSource)
  └─ HTTP media requests, Range support, cookies, redirect validation
```

## Core classes and responsibilities

### `data.mobile.MobileRepository`

The main app-facing API. Its constructor wires the client, account storage, passport, social layer, caches, and web posts loader. Public operations recovered from the DEX:

- Session/account: `beginLogin`, `login`, `createQr`, `pollQr`, `confirmQr`, `importWebSession`, `restoreAccount`, `logout`, `activate`, `profile`, `getAccount`.
- Feed: `feed`, `followingFeed`, `hashtagFeed`, `videoList`, `authorPosts`, `authorPostsWithCounts`, `posts`, `saved`, `musicList`.
- Social: `like`, `collect`, `follow`, `repost`, `reposters`, `reposts`, `likedList`, `userList`, `userProfile`, `authorProfile`.
- Comments: `comments`, `publish`.
- Search: `search`.
- Messaging: `chats`, `chatMessages`, `readChat`, `sendChat`, `im`.
- Playback analytics: `reportView`.
- Diagnostics/device: `profileDiagnostics`, `resetDevice`, `setCountry`, `setLanguage`, `getUserAgent`, `pauseRemaining`.

Important fields: `client`, `identity`, `passport`, `social`, `storage`, `webApi`, `postsCache`, `webPosts`, `preferences`, `repostCache`, and auth-generation/lock state. This is the best seam for a Wear UI: retain repository semantics and replace the phone UI layer.

### `data.mobile.MobileFeedClient`

Native HTTP transport and request builder. Confirmed methods include `commonParams`, `appHeaders`, `fetchPage`, `feed`, `social`, `socialAs`, `passport`, `request`, `register`, `idc`, `withInstallationCookies`, `pace`, and device reset/pause handling.

Observed request flow:

1. Builds app/device query parameters and app headers.
2. Selects a country/carrier/timezone profile.
3. Chooses an API host and handles API-host redirects with an allow-list.
4. Adds session cookies and `x-tt-token` where available.
5. Calls `NativeSignatures.headers(...)` for native request signature headers.
6. Executes HTTP with OkHttp, reads response headers/body, updates the cookie jar, and decodes JSON.
7. Converts feed responses through `FeedParser.parse`.
8. Applies pacing, retry-after and pause/strike state rather than firing requests without limits.

The DEX contains these app profile constants in `commonParams`: `aid=1233`, `app_name=musical_ly`, channel `googleplay`, app version `47.2.41` / version code `470241`, Android platform fields, language/region/timezone, resolution/dpi, and generated installation/device identifiers. Do not blindly copy the original phone's static display/resolution values to the watch; preserve parameter-generation logic and adapt the device profile deliberately.

### `data.mobile.NativeSignatures`

The native transport has an in-app signing implementation, not just a generic OkHttp call. Method inventory includes `headers`, `gorgon`, `ladon`, `argus`, `stub`, `md5`, `sm3`, byte/hex helpers, and random-byte helpers. `headers` emits `X-Khronos`, `X-Gorgon`, `X-Ladon`, `X-Argus`, and `X-SS-STUB` based on URL/query/body/cookie/params/time inputs. This is a core dependency of native requests; replacing it with unsigned HTTP would not be equivalent.

### `data.mobile.NativePassport`

Login/session flow includes `password`, `createQr`, `poll`, `verify`, `upgrade`, `fromWebCookies`, and `exchange`. QR challenge state is represented by `QrChallenge` and `QrStatus` (`NEW`, `SCANNED`, `CONFIRMED`, `EXPIRED`, `REFUSED`). The web-cookie import path calls `WebSessionImport.cookies`, derives an account host, builds `SessionCookies`, and verifies the resulting session.

### `data.mobile.MobileSession`, `SessionCookies`, `AccountStorage`

`MobileSession` holds account, cookies, host, token, and flags for mobile verification/web session. `SessionCookies` stores cookie entries, filters approved cookies, creates a request Cookie header, accepts response `Set-Cookie` values, and serializes its state. `AccountStorage` persists/restores the session using a `SecretKey` and encrypted file storage. These must remain isolated from UI and must not be logged or copied into diagnostics.

### `data.mobile.NativeSocial`

Native social/data service. Methods include `profile`, `comments`, `replies`, `publish`, `like`, `collect`, `follow`, `posts`, `publicPosts`, `collection`, `liked`, `musicFeed`, `hashtagFeed`, `reposts`, `reposters`, `search`, and `reportView`. It owns profile parsing (`profileData`), own-profile field construction, and public-profile/cache handling. `SocialParser` maps social/search/repost JSON into app models.

### `data.mobile.AccountWebApi` and `WebAccountTransport`

`AccountWebApi` is an interface for web-session account operations: comments, follow/following, like/liked, collect, posts, music, repost/reposters/reposts, search, user info/users, publish, and IM. `WebAccountTransport` implements the web side by evaluating JavaScript through a WebView. This is not a second generic HTTP client: the JS retrieves TikTok's already-loaded website request service and lets the site's own SDK supply request parameters, CSRF token, and request signing.

### `TikTokWebLoginActivity` and JS assets

`TikTokWebLoginActivity` owns the login WebView, checks session state, and exposes the site-account bridge. `assets/account_action.js` supports `like`, `collect`, `publish`, `comments`, `repost`, `reposters`, `search`, `liked`, `music`, `follow`, `following`, `users`, `userinfo`, `reposts`, and posts fallback. It checks same-origin TikTok context and validates the expected account before authenticated mutations. Mutations are sent through the site's request service and then independently verified where possible.

`assets/im_bridge.js` exposes `chats`, `messages`, `send`, and `read`. It locates TikTok's messenger page and its in-page ConversationManager/MessageManager, then uses those managers for conversation state and sending. It also fetches public peer metadata through `/api/im/multi_user/`.

### Feed and media models

- `FeedVideo`: identifiers, description, author identity/avatar, cover, play/audio URLs, photo pages, music, tags, created time, likes/comments/views/collect/repost counts and known/unknown flags.
- `FeedPage`: `items`, `cursor`, `hasMore`, `cached`, `previewOnly`.
- `FeedUser`: `id`, `secId`, `handle`, `name`, `avatar`.
- `NativeProfile`: `id`, `secId`, handle/name, avatar/full avatar/banner, bio, follower/following/likes/video counts, follow status, privacy and links.
- `NativeComment`: id/text/author/user/avatar/time/likes/reply count/parent/reply-to/image/sticker.
- `SearchPage`: user and video result lists, cursor, hasMore, searchId, exactHandleOnly.

`FeedParser` converts native feed JSON into `FeedPage`/`FeedVideo`; `SocialParser` converts search/repost/social payloads. This model layer can be reused by Wear screens with minimal changes.

### `ui.TikTokMediaDataSource`

A custom Media3 `BaseDataSource`, configured with user-agent and cookie provider. It builds browser/media request headers, supports GET/HEAD and byte ranges, reads content-range/length, handles redirects manually, rejects insecure or invalid media redirects, and streams bytes with skip/read support. It is a key reusable part of video playback; simply adding the Media3 dependency to the Wear scaffold does not reproduce this behavior.

## Native routes found in DEX strings

The presence of a route string does not prove that the route is currently accepted by TikTok or reveal every required parameter. Embedded native routes:

| Feature | Routes |
|---|---|
| Feed / video | `/aweme/v1/feed/`, `/aweme/v1/aweme/detail/`, `/aweme/v1/aweme/post/`, `/aweme/v1/aweme/stats/`, `/aweme/v1/fast/stats/` |
| Comments | `/aweme/v2/comment/list/`, `/aweme/v1/comment/list/reply/`, `/aweme/v1/comment/publish/` |
| Likes / collections | `/aweme/v1/commit/item/digg/`, `/aweme/v1/aweme/favorite/`, `/aweme/v1/aweme/collect/`, `/aweme/v1/aweme/listcollection/` |
| Profiles / follows | `/aweme/v1/user/profile/self/`, `/aweme/v1/user/profile/other/`, `/tiktok/user/profile/self/v1`, `/tiktok/user/profile/other/v1`, `/aweme/v1/commit/follow/user/` |
| Search / discovery | `/aweme/v1/search/item/`, `/aweme/v1/discover/search/` |
| Music / hashtags | `/aweme/v1/music/aweme/`, `/aweme/v1/music/detail/`, `/aweme/v1/challenge/aweme/`, `/aweme/v1/challenge/detail/` |
| Reposts/upvotes | `/tiktok/v1/upvote/list`, `/tiktok/v1/upvote/item/list`, `/tiktok/v1/upvote/batch_list` |
| Passport | `/passport/user/login/`, `/passport/user/login/pre_check/`, `/passport/mobile/get_qrcode/`, `/passport/mobile/check_qrconnect/`, `/passport/account/info/v2/` |

## Web transport routes found in JS assets

- Comments: `/api/comment/list/`, `/api/comment/list/reply/`, `/api/comment/publish/`.
- Social writes: `/api/commit/item/digg/`, `/api/item/collect/`, `/api/commit/follow/user/`.
- Search/profile: `/api/search/user/full/`, `/api/search/item/full/`, `/api/user/detail/`, `/api/user/list/`.
- Lists: `/api/favorite/item_list/`, `/api/music/item_list/`, `/api/following/item_list/`, `/api/post/item_list/`, `/api/repost/item_list/`, `/api/user/collect/item_list/`.
- Item details/repost data: `/api/item/detail/`, `/tiktok/v1/upvote/list`.
- Messaging peer metadata: `/api/im/multi_user/`; messages themselves use TikTok's in-page messaging managers.

## Porting decisions

1. Keep `MobileRepository` as the domain facade and port the native data layer in dependency order: models/parsers → identity/session/cookies → request/signature client → passport/social → repository.
2. Do not ship phone UI classes as the Wear UI. Rebuild the Compose presentation for the round screen and rotary input.
3. Keep the web account bridge as a separate fallback. The site SDK supplies current CSRF/signing and web-account context; raw `fetch` is not equivalent.
4. Reuse the custom Media3 data source. Adapt its cookie/user-agent provider and redirect/range handling to Wear OS.
5. Treat session material as secrets. Do not commit cookies, tokens, generated account data, or real user session exports.
6. Validate in stages on a real account/device: registration/device identity, QR login, feed paging, video playback, comments, likes/follow/collect, profiles/search, then messaging. Respect rate limits and do not assume embedded endpoints are permanently stable.

## Confidence and remaining work

- **High confidence:** class names, fields, method signatures, DEX route strings, JS bridge operations, and many direct method references.
- **Medium confidence:** call relationships inferred from Dalvik invoke instructions; generated code and compiler artifacts complicate source-level interpretation.
- **Not yet recovered:** clean original Kotlin source, full control-flow reconstruction of every core method, exact runtime network traces, all dynamic endpoint parameters, and a tested Wear build using the original repository logic.
- The APK is compiled and optimized; decompilation is inherently approximate. A source tree or runtime traces from the original app would improve accuracy.
