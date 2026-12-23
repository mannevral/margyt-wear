# MargyT Wear

Wear OS port of MargyTPlus for a standalone round-screen TikTok client.

## Architecture

This branch no longer tries to recreate TikTok networking from scratch. It builds a small Wear UI DEX payload against compile-only API stubs matching the supplied MargyTPlus APK, then merges that payload into the original APK.

The new Wear activity directly calls the original compiled classes:

- `MobileRepository` for session restore, feed, likes, comments, publishing, search and profile.
- `WebAccountTransport` for the original web-account transport.
- `TikTokWebLoginActivity` for the existing TikTok web login flow.
- `FeedPlayback` for the original Media3 playback path, including the original TikTok media data source, headers, cookies and cache behavior.

The `margyt-stubs` module exists only to compile against the original class descriptors. It is compile-only and must never be packaged into the final APK. The CI verifier checks this.

## Current implementation status

The Wear UI is wired to the original repository and playback classes:

- Session restoration and existing TikTok login activity.
- Real feed paging.
- Original video playback controller.
- Like action.
- Comment loading and publishing.
- Video search.
- Own profile.
- Logout.
- Rotary-crown navigation for the feed and rotary scrolling for comment/search lists.

The DEX payload has been built and statically checked against the supplied APK: the current build has 82 payload classes, 11 referenced original classes and 43 referenced original method descriptors; every reference resolves in the original three DEX files and no compile-only stubs are packaged. This is not yet a substitute for an install/runtime test on the OnePlus Watch 4; session restore, login, feed responses and playback still need on-device verification.

## Build an installable APK in GitHub Actions

Open **Actions → Build installable MargyT Wear APK → Run workflow** on the `wear/dex-integration` branch. Paste a **direct download URL** for the original MargyTPlus APK into `base_apk_url`. The workflow builds the Wear DEX payload, downloads the supplied base APK, merges the payload, performs 16 KiB native-library alignment, signs the result with a temporary CI key, and uploads `MargyTPlus-Wear.apk` as a workflow artifact.

Download the APK from the completed run under **Artifacts**. The artifact is retained for 14 days. The original APK is not committed to this repository. Because each run uses a new temporary signing key, uninstall a previous test build before installing a newly generated APK.

## Build the Wear DEX payload

The GitHub Actions workflow builds the UI and publishes the `margyt-wear-dex` artifact. The artifact contains all generated `classes*.dex` shards, not a standalone installable APK.

To merge it with the original MargyTPlus APK, install Android SDK Build-Tools and make sure `zipalign` is available in `PATH`. The merge script now performs and verifies 16 KiB native-library alignment automatically before signing:

```sh
python3 tools/merge_original_apk.py \
  --base-apk /path/to/original-MargyTPlus.apk \
  --dex-zip /path/to/downloaded-margyt-wear-dex-artifact.zip \
  --output MargyTPlus-Wear-unsigned.apk
```

Optionally run the static linkage checker against the exact base APK before merging:

```sh
python3 tools/verify_payload_against_base.py --base-apk /path/to/original-MargyTPlus.apk --dex-zip /path/to/downloaded-margyt-wear-dex-artifact.zip
```

Then sign the merged APK with your own Android signing key, for example:

```sh
apksigner sign --ks your-release-key.jks \
  --out MargyTPlus-Wear.apk MargyTPlus-Wear-unsigned.apk
```

The merge script keeps the original resources/assets and three DEX files, adds the Wear DEX shards, patches the binary manifest, then runs `zipalign -P 16` and verifies the result. Sign only after this alignment step. The manifest changes:

- declare `android.hardware.type.watch`;
- mark the app standalone for Wear OS;
- register the Wear activity as the launcher;
- hide the original phone MainActivity from the watch launcher.

The original APK is deliberately not stored in this public repository. Supply the exact MargyTPlus build used for reverse engineering.

## Important installation note

The final APK keeps the original package name `cat.narezany.margytplus` but is signed with a different certificate after modification. Uninstall any existing MargyTPlus installation from the watch before installing the port. The phone installation on a separate device is unaffected.

## Project layout

- `app/` — Wear UI code; compiled into a DEX payload.
- `margyt-stubs/` — compile-only signatures for classes supplied by the original APK.
- `docs/reverse-engineering/` — recovered architecture and DEX call maps.
- `tools/merge_original_apk.py` — DEX merge and binary-manifest patcher.
- `tools/verify_dex_payload.py` — checks the Wear entry point and rejects packaged stubs.

## Licensing

The original MargyTPlus APK is a user-supplied compiled artifact and is not redistributed here. Preserve applicable upstream notices and attribution requirements. Do not include TikTok credentials or private session data in the repository.
