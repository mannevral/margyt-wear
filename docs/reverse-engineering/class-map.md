# MargyTPlus DEX class map and Wear integration notes

This map is based on the supplied `0.8.0-beta` APK, not upstream Kotlin source.

## Main object graph

```text
Wear MainActivity
  ├─ WebAccountTransport(Activity)
  │    ├─ hidden WebView attached to Activity decor
  │    ├─ account_action.js
  │    └─ im_bridge.js
  └─ MobileRepository(Activity, WebAccountTransport)
       ├─ AccountStorage
       ├─ MobileFeedClient
       │    ├─ NativeSignatures
       │    └─ FeedParser
       ├─ NativePassport
       ├─ NativeSocial
       └─ FeedPlayback(Context, userAgent)
            ├─ FeedPreloader
            ├─ FeedMediaCache
            └─ TikTokMediaDataSource
                 └─ MediaRequestHeaders
```

The Wear activity is a new DEX class. The objects in the diagram under `cat.narezany.margytplus` are the original compiled classes retained from the base APK.

## Key class signatures

### `data.mobile.MobileRepository`

Constructor:

```text
MobileRepository(Context, AccountWebApi)
```

Methods called by the Wear UI:

| Method | Parameters | Result |
|---|---|---|
| `restoreAccount` | Boolean | suspend Unit |
| `getAccount` | — | MobileAccount? |
| `getUserAgent` | — | String |
| `feed` | cursor: Long, refresh: Boolean | suspend FeedPage |
| `like` | FeedVideo, liked: Boolean | suspend Boolean |
| `comments` | videoId: String, cursor: Long, parentId: String | suspend CommentPage |
| `publish` | videoId, text, parentId, replyToId | suspend NativeComment? |
| `search` | query, users, cursor, searchId | suspend SearchPage |
| `profile` | — | suspend NativeProfile |
| `logout` | — | Unit |

Other recovered repository operations include follow, collect, user profile, posts, following/follower lists, liked videos, reposts and chat/IM methods.

### `WebAccountTransport`

- Constructor: `WebAccountTransport(Context)`
- `ready(MobileAccount, String)`: suspend; creates/initializes the hidden TikTok WebView transport.
- `close()`: tears down the WebView.
- Implements `data.mobile.AccountWebApi`.

The `ready` method creates a WebView, configures JavaScript and DOM storage, attaches the view to the supplied Activity's decor view, and loads the TikTok origin. It checks that the account and current page match before reusing an existing view. The Activity context is required; passing `applicationContext` is incorrect. The Wear Activity therefore owns one transport instance, passes it into the repository, calls `ready(account, "https://www.tiktok.com")` after session restoration, and closes it from `onDestroy`.

The original web transport executes the bundled `account_action.js` in the loaded TikTok page context. This bridge relies on the site's request service, CSRF/session context and request signing; it is not equivalent to making unsigned HTTP requests.

### `ui.FeedPlayback`

- Constructor: `FeedPlayback(Context, userAgent)`
- `bind(PlayerView, videoId)`
- `select(FeedVideo)`
- `setForeground(Boolean)`
- `setMuted(Boolean)`
- `dispose()`

This is the original player controller, not a new ExoPlayer implementation. Reusing it preserves the original media URL selection, request headers, cache/preloader behavior and TikTok media data source.

## Session and login path

1. The Wear activity creates `WebAccountTransport(this)` and `MobileRepository(this, webTransport)`.
2. `restoreAccount(false)` restores the persisted `MobileSession`, then runs the original upgrade/verification path.
3. If there is no account, the UI launches the original `TikTokWebLoginActivity`.
4. The login activity reads the TikTok WebView session and calls `MobileRepository.importWebSession(...)`.
5. `NativePassport.fromWebCookies` builds a `MobileSession` from the web cookies; the DEX constructor path marks it as a web session and not yet mobile-verified.
6. On return to the Wear activity, the repository restores the saved account and `WebAccountTransport.ready` initializes a fresh hidden WebView using the persisted WebView cookies.
7. Native-capable operations continue through `MobileFeedClient`; web-routed actions use the initialized `AccountWebApi`.

Relevant session classes are `MobileSession`, `SessionCookies` and `AccountStorage`. The `MobileSession` includes separate web-session and mobile-verification state; do not assume every logged-in account is already a native mobile session.

## Data models

- Feed: `FeedPage`, `FeedVideo`, `FeedUser`, `FeedPhoto`, `FeedMusic`, `FeedTag`
- Search: `SearchPage`
- Comments: `CommentPage`, `NativeComment`
- Profile/social: `NativeProfile`, `MobileAccount`
- Session: `MobileSession`, `SessionCookies`

## Endpoint families found in the DEX

These are route strings observed in the APK. Their presence does not imply that a request will work without the original signing, cookies, device context and required parameters.

| Feature | Route examples |
|---|---|
| Feed/video | `/aweme/v1/feed/`, `/aweme/v1/aweme/detail/`, `/aweme/v1/aweme/stats/`, `/aweme/v1/aweme/post/` |
| Comments | `/aweme/v2/comment/list/`, `/aweme/v1/comment/list/reply/`, `/aweme/v1/comment/publish/` |
| Likes/follow/collect | `/aweme/v1/commit/item/digg/`, `/aweme/v1/commit/follow/user/`, `/aweme/v1/aweme/collect/` |
| Search | `/aweme/v1/discover/search/`, `/aweme/v1/search/item/` |
| Profiles | `/aweme/v1/user/profile/self/`, `/aweme/v1/user/profile/other/` |
| Passport | `/passport/user/login/`, `/passport/user/login/pre_check/`, `/passport/mobile/get_qrcode/` |
| IM | `/api/im/multi_user/` |

The web bridge also exposes comments, likes, collect, follow, repost, search, user info and profile-list operations.

## Static compatibility check

For the current Wear payload built from commit `9b139cb`:

- 2 payload DEX shards.
- 82 payload class definitions.
- 11 referenced original MargyTPlus classes.
- 43 referenced original MargyTPlus method descriptors.
- Every referenced original class and method descriptor exists in the supplied base APK.
- No compile-only `cat.narezany.margytplus` stub class is packaged.

This verifies static DEX linkage, not Android runtime behavior. The final merged APK still needs installation and interaction testing on the OnePlus Watch 4.
