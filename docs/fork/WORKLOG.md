# Fork work log

Record completed fork-specific changes and upstream syncs here, newest first. Include what changed, why, how it was verified, and any remaining follow-up. This log is for our fork; Git history remains the source of truth for exact diffs.

## 2026-12-22 — Serializd connector in progress

- Added an experimental Tracking settings account form, per-profile protected token storage on Android/iOS, and a persistent completed-episode queue. Passwords are only used for login.
- Connected the queue to the actual playback completion decision, including external-player completion. Added TMDB show/season/episode resolution and watched writes through the unofficial API.
- Local compile could not start because downloading Gradle 9.8.2 timed out. Authenticated requests and installation remain unverified.
- Remaining work: compile and fix integration errors, verify login/watched writes with a test account, implement ratings without overwriting existing Serializd reviews. Diary entries and history import remain planned.

## 2026-12-21 — Serializd integration plan

- Added `docs/fork/SERIALIZD_PLAN.md` for one-way TV episode watched sync, explicit ratings, and optional diary/backfill stages.
- Mapped the Nuvio completion and rating paths and checked current Serializd/community integration sources. All local source links resolve.
- Follow-up: verify Serializd's unofficial write API with a test account and decide the diary and rewatch behavior before implementing the connector.

## 2026-12-21 — Personal branch and arm64 releases

- Created `madsykle` from the fork's `enhanced` branch, set it as the fork's default branch, and made it the active development branch.
- Added a push-triggered GitHub prerelease workflow for one signed arm64-v8a Android APK. Android Gradle now supports opt-in arm64-only builds and a CI version-code override.
- Created a dedicated release signing key outside the repository and configured GitHub Actions secrets for it. The key and password backup remain on the development device.
- Verified the workflow YAML and shell syntax and ran `git diff --check`.
- [Release `fork-arm64-1`](https://github.com/madsykle/NuvioMobile-Enhanced/releases/tag/fork-arm64-1) succeeded from [Actions run 50767921827](https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50767921827). Its single APK is 71,924,277 bytes, versus 257,729,895 bytes for the earlier debug APK.
- Downloaded the APK and verified `com.madsykle.nuvio`, version code `200001`, only `arm64-v8a` native libraries, and a signing certificate matching the private release key backup. Installation on the device remains unverified.

## 2026-12-21 — Repeatable Android CI signing

- The manual fullDebug workflow restores a stable fork debug key from the `FORK_DEBUG_KEYSTORE_BASE64` repository secret and uploads an APK artifact. The key is backed up outside the repository on the development device.
- This keeps successive debug APKs signed with the same key so they can update an installed fork debug build.
- [GitHub Actions run 50764447811](https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50764447811) succeeded for commit `899c6715d`; the APK artifact uploaded successfully. Installation on Android remains unverified.

## 2026-12-21 — Separate Android app identity

- Changed the Android release application ID to `com.madsykle.nuvio` and the debug ID to `com.madsykle.nuvio.debug` so both can install separately from upstream builds.
- Changed Android launcher labels to `Nuvio Madsykle` and `Nuvio Madsykle Dev`, including the Spanish and Bengali resource overrides.
- Verified the ID and label values, parsed the XML resources, checked that the file provider authority uses `${applicationId}`, and ran `git diff --check`.
- The local Gradle wrapper timed out downloading Gradle 9.8.2. The same fork configuration built successfully in [GitHub Actions run 50764447811](https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50764447811).
- Follow-up: the in-app updater still fetches luqmanfadlli releases, whose APKs will not update this fork's package.

## 2026-12-21 — Fork setup

- Set `origin` to `madsykle/NuvioMobile-Enhanced` and `upstream` to `luqmanfadlli/NuvioMobile-Enhanced`; `enhanced` tracks `origin/enhanced`.
- Added `AGENTS.md` to describe fork development and safe upstream merges. Removed its `.gitignore` rule so the instructions can be tracked in the fork.
- Verified the remotes and branch tracking with Git; `git diff --check` passed for the tracked-file change.

## 2026-12-22 — Serializd retry handling and CI validation

- Added persisted retry attempts with backoff, a five-attempt limit, and a Retry sync action. Completion events remain tied to their playback profile across a profile switch.
- Committed the work on `serializd-integration` and added an Android Kotlin compile workflow for that branch. This branch does not trigger fork releases.
- [Android Kotlin compile run 50975127512](https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50975127512) passed for commit `90f3179dd`. Authenticated watched writes, rating preservation, and installation remain unverified.

## 2026-12-22 — Device install and agent handoff

- Installed the baseline `fork-arm64-1` APK via `adb -s emulator-5554 install -r`; ADB reported Success. Confirmed installed package `com.madsykle.nuvio`, versionCode `200001`, versionName `1.1.0-beta.9-fork.1`, and primary ABI `arm64-v8a` using dumpsys.
- This installed APK predates Serializd; authenticated connector testing still requires a new APK from `serializd-integration`.
- Added `docs/fork/HANDOFF.md` with current branch/commits, verified CI and release links, implementation map, known gaps, environment details, and ordered next actions. Updated AGENTS.md to require reading and refreshing the handoff at session boundaries and during long tasks.
- Documentation whitespace checks passed. Credentials and private logs are excluded from handoff content.

## 2026-12-22 — Nuvio account login configuration

- Diagnosed the installed baseline build's account login failure: its official backend URL and public client key were blank because the build runtime configuration secret was absent.
- Configured `NUVIO_LOCAL_PROPERTIES_BASE64` using the first-party public discovery document at `https://api.nuvio.tv/.well-known/nuvio`. No account password was used.
- Started [arm64 rebuild 50977367390](https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50977367390); build succeeded and published fork-arm64-2. Signature verification and ADB install -r succeeded. Confirmed installed versionCode 200002/versionName 1.1.0-beta.9-fork.2 and backend URL presence in the APK. Public auth settings returned HTTP 200 with email auth enabled; actual account sign-in awaits user confirmation.

## 2026-12-22 — Serializd APK build in progress

- User explicitly requested building and installing Serializd after confirming Nuvio account login works in release fork.2.
- Updated the manual debug workflow to build arm64 only and enabled debug ABI splits when arm64Only is set. Committed/pushed as `fb256c934` on `serializd-integration`.
- Started [APK build 50979736142](https://github.com/madsykle/NuvioMobile-Enhanced/actions/runs/50979736142). Last checked: in progress at Build fullDebug APK. Signing and Rust setup passed.
- Handoff contains exact download, verification, ADB install, and launch commands. Pending APK package is `com.madsykle.nuvio.debug`; label Nuvio Madsykle Dev. No Serializd APK is installed yet.

- Build attempt 1 subsequently failed at dependency resolution with HTTP 429 Too Many Requests. Reran the failed job on the same run ID; attempt 2 is pending/running. Do not confuse this with a Kotlin source failure or start a duplicate workflow.
