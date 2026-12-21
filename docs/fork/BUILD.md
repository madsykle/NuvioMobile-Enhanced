# Build the Android fork

`madsykle` is this fork's default development branch. Pushes to it run [Fork ARM64 Release](https://github.com/madsykle/NuvioMobile-Enhanced/actions/workflows/fork-arm64-release.yml), which builds one signed `arm64-v8a` APK and publishes a GitHub prerelease. Install the APK from the fork's [Releases page](https://github.com/madsykle/NuvioMobile-Enhanced/releases). Its package ID is `com.madsykle.nuvio`, separate from upstream Nuvio.

The release signing key is stored as GitHub Actions secrets, with a private backup on the development device at `~/.local/share/nuvio-fork/release-signing/`. Keep that backup safe: Android requires future APKs for the same package to use the same key. The in-app updater still points to upstream releases, so use this fork's Releases page for updates.

## Manual debug build

The [PR Full Debug Build workflow](https://github.com/madsykle/NuvioMobile-Enhanced/actions/workflows/pr-full-debug-build.yml) can still build a debug APK on demand:

1. Select **Run workflow**, choose `madsykle`, and start the run.
2. When the run succeeds, open it and download the APK under **Artifacts**. GitHub keeps this artifact for seven days.

The debug APK uses `com.madsykle.nuvio.debug`, so it installs separately from the release APK too. Manual debug builds use `FORK_DEBUG_KEYSTORE_BASE64` for repeatable signing. From the CLI, run `gh workflow run pr-full-debug-build.yml --repo madsykle/NuvioMobile-Enhanced --ref madsykle`, then `gh run download RUN_ID --repo madsykle/NuvioMobile-Enhanced -D OUTPUT_DIR`.
