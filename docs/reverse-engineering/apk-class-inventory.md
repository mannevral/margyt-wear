# MargyTPlus APK — extracted first-party class inventory

> Generated from DEX metadata in the user-provided `cat.narezany.margytplus` APK, version `0.8.0-beta`. This is a structural map, not recovered original Kotlin source. Kotlin coroutine/Compose compiler artifacts are omitted.

## Scope

- 492 first-party class definitions across all three DEX files.
- 135 classes under `data.mobile`, 157 under `data` including `data.mobile`, and 256 under `ui`.
- 69 principal non-generated classes across `data`, `data.mobile`, and `ui` are represented below.
- DEX suspend signatures include a `Continuation` parameter; an `Object` return descriptor is not the source-level return type.

## Principal data/mobile classes

| Class | Key fields | Key methods |
|---|---|---|
| `MobileRepository` | client, identity, passport, social, storage, webApi, postsCache, webPosts, preferences, repostCache, authGeneration, authLock | beginLogin, login, logout, restoreAccount, createQr, pollQr, confirmQr, importWebSession, feed, followingFeed, hashtagFeed, comments, publish, like, collect, follow, repost, search, profile, userProfile, userList, posts, chats, chatMessages, sendChat, readChat, reportView |
| `MobileFeedClient` | identity, session, http, countries, lastCall, pausedUntil, guestFeedUntil, strikes, observe, save | commonParams, appHeaders, fetchPage, feed, social, socialAs, passport, request, register, idc, withInstallationCookies, pace, limited, resetDevice |
| `MobileIdentity` | apiHost, brand, cdid, clientId, created, deviceId, installId, localId, model, osApi, osVersion, resetAt | fromJson, toJson, reset, getUserAgent |
| `MobileSession` | account, cookies, host, mobileVerified, token, web | restore, json |
| `SessionCookies` | entries | approved, addIssuedSessionKey, hasSession, header, json, receive |
| `AccountStorage` | alias, file | key, read, save, clear |
| `NativePassport` | SERVICE, client, country, gateway | password, createQr, poll, verify, upgrade, fromWebCookies, exchange |
| `NativeSignatures` | random | headers, gorgon, ladon, argus, stub, md5, sm3, byte/hex helpers |
| `NativeSocial` | client, country, gateway, postsCache, publicCache, previewLoader, viewFailures | profile, profileData, comments, replies, publish, like, collect, follow, posts, publicPosts, collection, liked, musicFeed, hashtagFeed, reposts, reposters, search, reportView |
| `AccountWebApi` | interface | comments, publish, like, collect, follow, following, posts, liked, music, repost, reposts, reposters, search, users, userInfo, im |
| `WebAccountProtocol` | singleton | command, page, result, userList, videoList |
| `WebSessionImport` | singleton, cookie-name set | cookies, header, accountHost, isHttps, isLoginLanding, isGoogleAuth |
| `ProfilePostsCache` | directory, entries, clock | file, read, write, get, save, clear, limited, retryAfter |
| `ProfilePostsLoader` | cache, preview, primary | load, rememberLimit |
| `SocialParser` | singleton | more, repost, repostPage, searchPage |
| `ChatParser` | singleton | chats, message, page |
| `ProfileMetadata` | singleton | links, banner, externalUrl, image, native, user |
| `PublicProfile` | singleton | load, parse |
| `ProfilePreview` | singleton | html, load, parse |
| `UserSearchFallback` | profile | recover |
| `Proto` | singleton | decode, encode, integer, message, text |

## Principal data models

| Class | Recovered fields |
|---|---|
| `FeedVideo` | id, description, author/authorHandle/authorId/authorSecId/avatar, coverUrl, playUrls, audioUrls, photos, music, tags, createdAt, likes, comments, views, collectCount, repostCount, liked/collected/reposted flags |
| `FeedPage` | items, cursor, hasMore, cached, previewOnly |
| `FeedUser` | id, secId, handle, name, avatar |
| `FeedMusic` | id, title, author, cover |
| `FeedPhoto` | urls, width, height |
| `FeedTag` | id, name, start, end |
| `NativeProfile` | id, secId, handle, name, avatar, avatarFull, banner, bio, followers, following, likes, videoCount, followStatus, privateAccount, likedPublic, links |
| `NativeComment` | id, text, author, handle, userId, avatar, createdAt, likes, replyCount, parentId, replyToId, replyToName, image, sticker |
| `SearchPage` | users, videos, cursor, hasMore, searchId, exactHandleOnly |
| `CommentPage` | items, cursor, hasMore, total |
| `UserListPage` | users, cursor, hasMore |
| `QrChallenge` | expiresAt, image, link, redirect, session, token |
| `Chat` | id, peer, secUid, name, handle, avatar, group, muted, pinned, time, unread, last |
| `ChatMessage` | id, sender, self, time, type, text, video, cover, title, sticker, pending, known |

## Principal UI and media classes

- Feed: `FeedScreenKt`, `FeedUiState`, `FeedPlayback`, `FeedPreloader`, `FeedMediaCache`, `FeedOptions`.
- Comments: `CommentsSheetKt`, `CommentsUiState`.
- Search: `SearchScreenKt`, `SearchUiState`.
- Profile: `ProfileScreenKt`, `ProfileUiState`, `ProfileList`, `ProfileTab`, `ProfileBioKt`.
- Account/login: `TikTokWebLoginActivity`, `LoginSheetKt`, `AccountSheetKt`.
- Media: `TikTokMediaDataSource`, `MediaRequestHeaders`, `TikTokTunnel`.

## Notes

- Kotlin data classes generate many `componentN`, `copy`, `equals`, and getter methods; those are not listed unless meaningful to the API.
- Some field names are compiler-generated backing fields; nullability and generic element types require additional source-level analysis.
- See [`apk-architecture.md`](./apk-architecture.md) for responsibilities, native/web routes, request flow, media behavior, and porting decisions.
