# Candidate implementation: add a Wear activity to the original MargyTPlus APK

## Why this is preferable to a source rewrite

DEX inspection confirms:

- `WebAccountTransport` has a constructor taking only `android.content.Context`.
- Its DEX class definition explicitly implements `data.mobile.AccountWebApi`.
- `MobileRepository` has a constructor taking `Context` and `AccountWebApi`.
- The repository constructor itself creates/wires `MobileFeedClient`, `AccountStorage`, `NativePassport`, `NativeSocial`, profile cache and posts loader.
- The original APK already contains Compose, Media3, the TikTok media data source, the web account JS assets and all three DEX files.

This means a new Wear activity can potentially instantiate the original repository as:

```kotlin
val webApi = WebAccountTransport(applicationContext)
val repository = MobileRepository(applicationContext, webApi)
```

This exact integration has not yet been runtime-tested, but the constructor and interface descriptors are confirmed in the DEX.

## Proposed APK layout

Keep the original APK's:

- `classes.dex`
- `classes2.dex`
- `classes3.dex`
- `resources.arsc`, original assets and original native libraries

Add a new `classes4.dex` containing only the new Wear UI/activity classes. Add a launcher activity and the Wear OS standalone feature/metadata to the original binary manifest. The new activity and original repository classes then share the app class loader; no dynamic `DexClassLoader` is needed.

The new UI should compile against small compile-only stubs whose JVM descriptors match the original DEX classes. Those stubs must not be packaged into the final APK. Compose, Kotlin and Media3 dependencies should also be compile-only where the original APK already supplies the runtime classes, to avoid duplicate classes.

## Existing original components to reuse

- Repository: `MobileRepository`
- Web account implementation: `WebAccountTransport`
- Native feed transport and signing: `MobileFeedClient`, `NativeSignatures`
- Session persistence: `AccountStorage`, `MobileSession`, `SessionCookies`
- Login: `NativePassport` and existing `TikTokWebLoginActivity`
- Models/parsers: `FeedPage`, `FeedVideo`, `FeedParser`, `NativeProfile`, `NativeComment`, `SocialParser`
- Playback: `FeedPlayback`, `TikTokMediaDataSource`, `FeedMediaCache`, `FeedPreloader`

## Manifest facts from the original APK

- Package: `cat.narezany.margytplus`
- minSdk 26, targetSdk 35
- Existing permissions include INTERNET and ACCESS_NETWORK_STATE.
- Existing activities: `MainActivity`, `SettingsActivity`, `TikTokWebLoginActivity`.
- No `android.hardware.type.watch` feature is currently declared.
- The original launcher is `cat.narezany.margytplus.MainActivity`.

The patcher must add `android.hardware.type.watch`, add a standalone Wear OS metadata flag, and register the new Wear activity. The existing phone launcher should not be exposed as the watch's primary entry point.

## Build and signing constraints

1. The original APK must be supplied as a build input. It should not be committed to this public repository because it contains third-party application code.
2. Build the new UI as a DEX-only artifact using compile-only stubs and runtime dependencies already present in the base APK.
3. Merge the new DEX as `classes4.dex` and patch the binary manifest without dropping the original assets or DEX files.
4. Sign the modified APK. This changes its signing certificate; it cannot be installed as an in-place update over an existing installation signed with the original developer's key. On the watch, uninstall any previous copy first.
5. Verify package parsing, DEX loading, activity launch, repository construction, session restore, feed paging and video playback on a real Wear OS device.

## Risks to resolve before claiming success

- The original APK's exact Compose/Kotlin runtime versions must be matched to the new UI compiler output.
- The original repository may read app package metadata or resources in places not yet traced.
- The original web login activity is designed for a phone-sized screen and may need a watch-specific WebView login surface.
- Some TikTok routes/signatures may have changed server-side since this APK was built.
- APK DEX merging and binary manifest patching need a successful end-to-end install test.

This is a candidate integration strategy, not a completed or verified build. If the class-loader and manifest merge test succeeds, it preserves far more original behavior than a from-scratch port.


## Runtime versions recovered from the original APK

The APK's `kotlin-tooling-metadata.json` and `META-INF/*.version` entries identify the original build stack:

- Kotlin Gradle plugin: 2.1.21
- Gradle: 8.11.1
- Compose UI and Foundation: 1.7.8
- Compose Material 3: 1.3.1
- Activity Compose: 1.10.0
- Lifecycle runtime: 2.8.7
- kotlinx.coroutines: 1.9.0
- Media3: 1.5.1 (also observed in DEX strings)

The Wear payload compiler dependencies should match these versions rather than merely use a nearby current release. This reduces binary-compatibility risk when the new activity shares the original APK's Compose, Kotlin and coroutine runtime.


## Web-account transport lifecycle

A further DEX trace shows that `WebAccountTransport.ready(account, page)` creates a hidden WebView, restores the web account context, and attaches it to the supplied Activity window. It must not be constructed with `applicationContext`. The Wear activity now owns a `WebAccountTransport(this)`, passes that same instance to `MobileRepository`, calls `ready(account, "https://www.tiktok.com")` after session restoration, and closes it from `onDestroy()`. This is required for operations routed through the original web-account API (likes, comments, search, follow/collect actions) when the persisted session is marked as a web session.
