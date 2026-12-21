# Build the Android fork

The fork's `enhanced` branch builds a sideloadable debug APK with GitHub Actions. Its package ID is `com.madsykle.nuvio.debug`, so it can coexist with the upstream app.

1. Open the fork's [PR Full Debug Build workflow](https://github.com/madsykle/NuvioMobile-Enhanced/actions/workflows/pr-full-debug-build.yml).
2. Select **Run workflow**, choose `enhanced`, and start the run.
3. When the run succeeds, open it and download the APK under **Artifacts**. GitHub keeps this artifact for seven days.

From the CLI, run `gh workflow run pr-full-debug-build.yml --repo madsykle/NuvioMobile-Enhanced --ref enhanced`, then use `gh run download RUN_ID --repo madsykle/NuvioMobile-Enhanced -D OUTPUT_DIR` to download the APK.

Manual builds use the `FORK_DEBUG_KEYSTORE_BASE64` repository secret to sign each APK with the same debug key. Keep a private backup of that key: changing it prevents Android from installing a new build over an existing one. The in-app updater still points to upstream releases, so use this workflow for fork updates.
