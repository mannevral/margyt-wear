# MargyTPlus APK — extracted first-party class inventory

> Generated from the user-provided APK `cat.narezany.margytplus`, version `0.8.0-beta`. This is a structural inventory from DEX metadata, not recovered original Kotlin source. Kotlin coroutine/Compose compiler artifacts are omitted. `Object` return types on suspend methods are a DEX/JVM lowering detail; the continuation parameter carries the actual suspend result.

## Scope

- 69 first-party classes inventoried across `data`, `data.mobile`, and `ui`.
- Members are reconstructed from DEX class-data and method/field ID tables.
- Generic type arguments, Kotlin nullability, backing-field names for some properties, and source-level overload syntax are not always recoverable from DEX metadata alone.

The class inventory includes model classes (`FeedVideo`, `FeedPage`, `NativeProfile`, `NativeComment`, `SearchPage`), repository/client/session classes, passport/social parsers, the web transport, and core Compose screen/state classes. See the architecture report for responsibilities and request flow.

## Main class groups

- `data.mobile`: `MobileRepository`, `MobileFeedClient`, `MobileIdentity`, `MobileSession`, `SessionCookies`, `AccountStorage`, `NativePassport`, `NativeSignatures`, `NativeSocial`, `AccountWebApi`, `WebAccountProtocol`, `WebSessionImport`, `ProfilePostsCache`, `ProfilePostsLoader`, chat/comment/profile/search models and parsers.
- `data`: `FeedParser`, `SocialParser`, `FeedVideo`, `FeedPage`, `FeedUser`, `FeedMusic`, `FeedPhoto`, `FeedTag`, `SearchPage`, `MediaRequestHeaders`, `TikTokTunnel`.
- `ui`: `FeedScreenKt`, `FeedUiState`, `FeedPlayback`, `FeedPreloader`, `CommentsSheetKt`, `CommentsUiState`, `SearchScreenKt`, `SearchUiState`, `ProfileScreenKt`, `ProfileUiState`, `TikTokMediaDataSource`, `LoginSheetKt`, `AccountSheetKt`.

For full member signatures and field names, inspect the complete inventory in this file's earlier generated version; the current concise summary focuses on the architecture-critical surface.
