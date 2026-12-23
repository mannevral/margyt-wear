# MargyTPlus DEX — repository dispatch and call map

This map is based on method signatures and invoke references recovered from the DEX. It records confirmed references and cautious control-flow interpretations; it is not a source-level decompilation.

## Repository dispatch

`MobileRepository` is not merely a thin wrapper around one API. It coordinates native mobile sessions and web sessions, and dispatches operations through the appropriate transport.

| Repository operation | DEX references observed | Interpretation |
|---|---|---|
| `feed(cursor, ...)` | runs on `Dispatchers.IO`; lambda calls `MobileFeedClient.feed(country, cursor, ..., language)` | Main feed uses native mobile transport. |
| `comments(videoId, cursor, parentId)` | references `AccountWebApi.comments`, `NativeSocial.comments`, `NativeSocial.replies`, and `NativeSocial.commentPage` | Supports web-account and native comment paths; parent ID selects replies. |
| `like(video, liked)` | reads `MobileSession.web`; web branch references `AccountWebApi.like`; native lambda calls `NativeSocial.like(video.id, liked)` | The session type determines which implementation is used. |
| `publish(videoId, text, parentId, replyToId)` | reads session/account; references `AccountWebApi.publish`; native lambda calls `NativeSocial.publish`; parses `NativeComment` and compares its user ID with the active account | Both account transports exist; the repository checks the returned comment identity. |
| `collect(video, liked)` | native lambda calls `NativeSocial.collect(video.id, liked)`; web API interface includes collect | Collection is exposed through both native and web account layers. |
| `follow(profile, liked)` | native lambda calls `NativeSocial.follow(profile, liked)`; web API interface includes follow | Follow is exposed through both transports. |
| `search(query, users, cursor, searchId)` | native lambda calls `NativeSocial.search`; references `AccountWebApi.search` and `SocialParser.searchPage` | Native search has a web-account fallback/alternate path. |
| `profile()` | calls `PublicProfile.load` and `NativeSocial.profile`; reads session account and mobile verification | Own profile can combine public-page metadata with authenticated native profile data. |
| `login(...)` | executes on IO, calls native login lambda, then `activate` | Passport result is activated into repository/session state. |
| `createQr()` | executes on IO and invokes the repository QR lambda | QR flow is a first-class login path, not a UI-only mock. |

The branch condition is visible in the DEX for `like` and is also supported by the method structure of the other dual-transport operations. The exact fallback policy for each error code still needs complete control-flow recovery before reimplementation.

## Native feed request path

```text
MobileRepository.feed
  -> Dispatchers.IO / runInterruptible
  -> MobileFeedClient.feed
  -> MobileFeedClient.fetchPage
       -> select Country
       -> commonParams + feed query
       -> MobileSession / SessionCookies
       -> API host validation / IDC routing
       -> NativeSignatures.headers
       -> MobileFeedClient.request (OkHttp)
       -> receive Set-Cookie
       -> Reply.json
       -> FeedParser.parse
  -> FeedPage
```

The DEX body for `fetchPage` references the feed route `/aweme/v1/feed/`, response keys `status_code` and `aweme_list`, `SessionCookies.header`, `NativeSignatures.headers`, and `FeedParser.parse`. It also checks the session's mobile-verification state and the API host allow-list.

## Native social request path

```text
MobileRepository social operation
  -> NativeSocial
       -> validate identifiers
       -> build query/body fields
       -> MobileFeedClient.social
       -> MobileFeedClient.socialAs
       -> NativeSignatures + SessionCookies
       -> MobileFeedClient.request
       -> JSON response
       -> NativeSocial / FeedParser / SocialParser
       -> typed domain model
```

Examples confirmed directly in DEX strings and method references:

- `NativeSocial.profile()` uses `/aweme/v1/user/profile/self/` and checks the returned user ID against the active account.
- `NativeSocial.like(videoId, liked)` builds `aweme_id`, `type`, `enter_from`, and `channel_id`, then calls `/aweme/v1/commit/item/digg/`.
- `NativeSocial.publish(...)` builds `aweme_id`, `text`, `text_extra`, `is_self_see`, `channel_id`, `reply_id`, and `reply_to_reply_id`, then calls `/aweme/v1/comment/publish/`. It parses the returned comment and verifies the author matches the active account.
- `NativeSocial.comments` and `replies` use the comment-list and reply-list routes through the shared request method.

## Passport/session path

```text
MobileRepository.login / createQr / pollQr
  -> NativePassport
       -> MobileFeedClient.passport
       -> passport route + common app params
       -> session cookies / token updates
       -> MobileSession
  -> MobileRepository.activate
  -> AccountStorage.save
```

The DEX contains the passport routes `/passport/mobile/get_qrcode/`, `/passport/mobile/check_qrconnect/`, `/passport/user/login/pre_check/`, `/passport/user/login/`, and `/passport/account/info/v2/`. The `NativePassport.fromWebCookies` path uses `WebSessionImport`, then verifies the resulting session. The account storage has a `SecretKey` helper and read/save/clear methods.

## Web-account path

```text
TikTokWebLoginActivity
  -> WebView
  -> WebAccountTransport.ready / execute / evaluate
  -> account_action.js or im_bridge.js
  -> TikTok website's loaded request SDK / IM managers
  -> structured JSON result
  -> AccountWebApi
  -> MobileRepository
```

The web bridge intentionally depends on the TikTok page's own request service, account context, CSRF token and site-side signing. It verifies account identity before authenticated writes and verifies some mutations with a separate read. This is not equivalent to issuing raw HTTP requests from Wear.

## Playback path

```text
FeedScreen / FeedPlayback
  -> ExoPlayer
  -> TikTokMediaDataSource
       -> MediaRequestHeaders.build
       -> URL + cookies + user-agent
       -> GET/HEAD + Range
       -> manual redirect validation
       -> streaming InputStream
  -> FeedMediaCache / FeedPreloader
```

The media source manually validates HTTPS redirects, supports byte-range requests, reads content-range/content-length, and exposes Media3 transfer callbacks. This behavior is part of the working client and should be reused rather than replaced by a bare ExoPlayer URL.

## Wear implementation consequence

The first reusable unit is not a screen: it is the data/session stack behind `MobileRepository`. Port order should be:

1. Data models and parsers.
2. `MobileIdentity`, `MobileSession`, `SessionCookies`, encrypted `AccountStorage`.
3. `MobileFeedClient` and its request/signature/cookie pipeline.
4. `NativePassport` and login/session activation.
5. `NativeSocial` and `MobileRepository` dispatch.
6. WebView account bridge and media data source.
7. New Wear Compose screens, rotary interactions, lifecycle and watch-specific resource policy.

Do not attempt to import the original phone's live session or hard-code any user credentials into the repository. The watch build should use its own secure app storage and an explicit login flow.
