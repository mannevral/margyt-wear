# MargyTPlus APK reconnaissance

This note records observations from the user-provided `0.8.0-beta` APK
(package `cat.narezany.margytplus`). It is not a claim that the Wear port is
already implemented.

## Architecture confirmed in the APK

The app is not just a WebView wrapper. Its DEX contains a native mobile data
layer and models, including:

- `MobileFeedClient`, `MobileSession`, `MobileAccount`
- `NativeComment`, `NativeProfile`, `SessionCookies`
- `FeedVideo`, `FeedPage`, `FeedUser`
- UI state and screens for feed, comments, search, profiles, people, reposts,
  chats and settings
- Media3 playback integration

There is also a separate WebView account path (`TikTokWebLoginActivity`,
`WebAccountTransport`) and two JavaScript bridge assets:
`assets/account_action.js` and `assets/im_bridge.js`.

## Native TikTok routes found in DEX strings

The APK contains route strings for these native API groups:

- Feed and video: `/aweme/v1/feed/`, `/aweme/v1/aweme/detail/`,
  `/aweme/v1/aweme/stats/`, `/aweme/v1/aweme/post/`
- Comments: `/aweme/v2/comment/list/`, `/aweme/v1/comment/list/reply/`,
  `/aweme/v1/comment/publish/`
- Social actions: `/aweme/v1/commit/item/digg/`,
  `/aweme/v1/commit/follow/user/`, `/aweme/v1/aweme/collect/`
- Search: `/aweme/v1/discover/search/`, `/aweme/v1/search/item/`
- Profiles: `/aweme/v1/user/profile/self/`,
  `/aweme/v1/user/profile/other/`
- Passport: `/passport/user/login/`, `/passport/user/login/pre_check/`,
  `/passport/mobile/get_qrcode/`

These are route strings observed in the APK, not a guarantee that every route
works without the app's required parameters, signing, cookies, device context,
or current server-side support.

## Web bridge routes found in assets

`account_action.js` uses the TikTok website's already-loaded request service
and browser session context. Its operations include comments, likes, collect,
follow, repost, search, user info and profile lists. It explicitly relies on
the site's request SDK, CSRF token and request signing.

`im_bridge.js` exposes chat/message/read/send operations and uses the
`/api/im/multi_user/` route.

## Porting implications

1. Preserve and adapt the native mobile data layer where possible; do not
   reimplement endpoints based only on route names.
2. Keep the WebView account/session bridge if native session import requires it.
3. Separate data/session/player code from phone UI so Wear OS screens can call
   the same repositories.
4. Port the real feed and playback first, then comments/actions, profiles and
   search; verify each against a real signed-in account on the watch.
5. The APK contains compiled DEX, not Kotlin source. Full source-level reuse
   requires the upstream source tree or a careful decompilation/reconstruction.
