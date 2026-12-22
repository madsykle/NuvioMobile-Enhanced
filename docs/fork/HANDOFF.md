# Agent handoff

Updated: 2026-12-22 (Asia/Kolkata). Read this before continuing; verify Git and external state rather than assuming a recorded run is still active.

## User objective and preferences

Develop a personal Nuvio fork, merge Enhanced upstream changes while preserving personal commits, and add Serializd TV tracking: automatic episode watched status and explicit in-app ratings. User authorized agent delegation and GitHub Actions builds. Keep progress in the repo so another AI can continue. User requested APK installation over configured ADB.

## Repository and branches

- Workspace: `~/Dev/NuvioMobile-Enhanced` in ARM64 Termux.
- `origin`: `https://github.com/madsykle/NuvioMobile-Enhanced`.
- `upstream`: `https://github.com/luqmanfadlli/NuvioMobile-Enhanced` (`enhanced`).
- Default/release branch: `madsykle`. Code pushes automatically publish a signed arm64 prerelease; docs-only pushes are excluded.
- Active development branch: `serializd-integration`. Last implementation commit: `90f3179dd`. Compile result documented in `924097367`; inspect current HEAD for later changes.
- Do not merge unfinished Serializd code to `madsykle`: doing so publishes a release. Upstream PR approval rules apply only when contributing upstream.

## Verified baseline release

- [fork-arm64-1](https://github.com/madsykle/NuvioMobile-Enhanced/releases/tag/fork-arm64-1), source `42f5a7c4b`, [successful build](https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50767921827).
- APK: `~/.local/share/nuvio-fork/artifacts/nuvio-madsykle-arm64-v8a.apk`, 71,924,277 bytes. Package `com.madsykle.nuvio`, versionCode `200001`, label Nuvio Madsykle. Only arm64 native libraries; signature matched the private release key backup.
- Both baseline releases fork-arm64-1 and fork-arm64-2 DO NOT contain Serializd. Debug package is separately `com.madsykle.nuvio.debug`.
- In-app updater still points to luqmanfadlli releases; use fork release downloads until fixed.
- Signing keys/backups are outside the repo in `~/.local/share/nuvio-fork/`; secrets are configured in GitHub. Never print their contents. See [build guide](BUILD.md).

## Serializd status

Implemented on the validation branch:

- `features/serializd/SerializdApi.kt`: unofficial login, TMDB show lookup, Serializd season ID resolution, episode validation, watched writes.
- `SerializdTracker.kt`: registered auth provider, profile-scoped token storage, persistent queue, deduplication, retry backoff with five-attempt limit, manual retry.
- Platform persistence uses Android Keystore and iOS Keychain patterns from existing providers. Password is transient and not persisted.
- `features/settings/SerializdProviderCard.kt`: connect/disconnect, pending count, retry UI.
- `features/watchprogress/WatchProgressCompletionSink.kt` and repository hook: episode completion events, including external playback and profile-switch handling.
- Registry/bootstrap and Android MainActivity initialization are wired.

[Android Kotlin compilation passed](https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50975127512) at `90f3179dd`. Serializd arm64 debug APK build/retry is at https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50979736142 (source fb256c934). After success download the artifact, verify package com.madsykle.nuvio.debug and arm64 ABI, install using adb -r and open Nuvio Madsykle Dev. Installation is user-authorized; account runtime checks remain pending. Login and authenticated watched writes have NOT been tested. iOS compilation has NOT been checked. Ratings, manual watched/unwatched forwarding, diary logging, and history import are NOT implemented.

## Next actions — active task checkpoint

The user explicitly said to BUILD AND INSTALL the Serializd APK. Continue this task through installation; do not just repeat that Serializd is not installed.

1. Check the already-running build: `gh run view 50979736142 --repo madsykle/NuvioMobile-Enhanced --json status,conclusion`. Attempt 1 FAILED before compilation due to a dependency server HTTP 429 Too Many Requests (Gradle dependency resolution). Failed job was rerun with gh run rerun --failed; check attempt 2 status. Source is `fb256c934` on `serializd-integration`. Avoid starting a duplicate build.
2. If it fails, inspect its log and fix the branch. If successful, download with `gh run download 50979736142 --repo madsykle/NuvioMobile-Enhanced -D "$HOME/.local/share/nuvio-fork/artifacts/serializd-debug-50979736142"`. List the resulting files to find the APK (upload-artifact archive:false may use the filename as artifact name).
3. Verify the APK using `apksigner verify` and `aapt2 dump badging`. Expected package `com.madsykle.nuvio.debug`, label Nuvio Madsykle Dev, native ABI arm64-v8a. Expected output filename `androidApp-full-arm64-v8a-debug.apk`.
4. Recheck `adb devices -l`; last observed device is `emulator-5554`, model RMX2001, ARM64. Install the downloaded APK with `adb -s emulator-5554 install -r APK_PATH`. Keep the release app and its data. Open debug app via `adb -s emulator-5554 shell am start -n com.madsykle.nuvio.debug/com.nuvio.app.MainActivity`.
5. Confirm installed version through dumpsys. Tell user Serializd is under Settings → Tracking in **Nuvio Madsykle Dev**. It is a separate app from the release they just signed into; they may need to log in again. Let user enter credentials privately in the app.
6. Record the actual artifact, installation outcome, and any runtime errors here and in WORKLOG.md. Then continue authenticated Serializd verification, and later ratings. Do not claim account login or watched writes work until checked.

Build changes at fb256c934: `arm64Only` now enables ABI splits for debug too; manual PR Full Debug Build workflow builds only arm64 Rust target and passes `-Pnuvio.android.arm64Only=true`. It restores the existing stable debug signing key and consumes `NUVIO_LOCAL_PROPERTIES_BASE64`, which now contains valid official Nuvio login configuration. This manual build creates an APK artifact and does not publish a release.

Remaining connector work after install: review account/profile lifecycle and durable deduplication, test a completed episode and retry behavior, and implement TrackingRatingProvider only after confirming updates preserve existing review text, dates, likes and spoiler flags. Diary/history import are not implemented. iOS compilation is unverified. Keep unfinished code off madsykle because code pushes there publish prereleases.

## Important research and integration details

See [Serializd plan](SERIALIZD_PLAN.md) for source links. Serializd is TV-only; its write API is unofficial and may change. Base URL currently used: `https://serializd.onrender.com/api`. No user account credentials have been supplied.

Nuvio STOP scrobble can fire at 80%, while actual watched threshold normally defaults to 90%. Completion must use the actual `WatchProgressRepository.upsertPlaybackProgress` decision. The usual watched-provider mirror is skipped on playback completion; WatchingActions callbacks can also be skipped when Trakt owns progress. Respect private viewing, live TV/disc extras exclusions, and per-profile account ownership. IMDb IDs may need TMDB mapping and a configured TMDB key. Baseline fork-arm64-1 lacked account backend configuration, causing Nuvio login to fail. On 2026-12-22, configured NUVIO_LOCAL_PROPERTIES_BASE64 from the first-party public https://api.nuvio.tv/.well-known/nuvio discovery document (backend URL + publishable anonymous key only). Rebuild run 50977367390 succeeded and published fork-arm64-2. APK at ~/.local/share/nuvio-fork/artifacts/fork-arm64-2/nuvio-madsykle-arm64-v8a.apk was signature-verified and installed via adb -r successfully. Installed versionCode 200002/versionName 1.1.0-beta.9-fork.2 confirmed. Public auth settings returned HTTP 200 with email auth enabled; actual account login awaits user confirmation. No user password is required for build configuration.

## Environment and validation

Local Gradle 9.8.2 download times out; GitHub Actions compiled successfully. Avoid treating that timeout as a source compilation error. Java, Python, gh, adb, aapt2, and apksigner are available. No new tools are required for the current work.

ADB was observed connected as `emulator-5554`, model RMX2001, with arm64-v8a support. Re-run `adb devices -l` before using it; its serial label is not proof that it is an emulator. Do not enable debugging or elevate privileges automatically. Installation outcome is recorded in WORKLOG.md.
