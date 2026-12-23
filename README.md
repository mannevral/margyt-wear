# MargyT Wear

Wear OS adaptation workspace for the uploaded MargyTPlus APK.

## Current status

This branch is the first Wear OS UI/build scaffold, not a finished TikTok port.

- Compose-based round-screen layout.
- Feed page navigation by swipe and rotary crown.
- Rotary scrolling for comments and list screens.
- Media3 dependencies are present; the real video source/player adapter is not connected yet.
- Search, profile, and settings are interface placeholders until the APK's data/auth flows are recovered.

## Build

Requires JDK 17 and Android SDK 35. With Gradle 8.11.1:

```sh
gradle --no-daemon :app:assembleDebug
```

The CI workflow builds a debug APK and publishes it as a workflow artifact.

## Porting notes

The supplied APK is a compiled MargyTPlus application, not an Android source project. Its DEX code and resources must be inspected before replacing its authentication, API, feed, comments, and playback layers. No TikTok APK, proprietary TikTok resources, credentials, or signing keys are included in this repository.

The Wear target currently uses package ID `dev.mannevral.margytwear`, minSdk 30, and targetSdk 35. The original APK's package and login/session behavior must not be copied blindly to Wear OS.

## Planned work

1. Recover and document the APK's actual data and authentication boundaries.
2. Connect real feed items and playable media URLs.
3. Replace sample comments with the real comments repository.
4. Implement search and profile data flows.
5. Audit every scrollable surface for rotary input.
6. Profile memory, battery, startup, and APK size on OnePlus Watch 4.

## Attribution and licensing

Preserve applicable upstream notices and attribution requirements when integrating upstream MargyT code. Do not redistribute proprietary TikTok application code or assets.
