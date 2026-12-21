# Working on this fork

This checkout is the user's personal fork. Implement requested changes for the fork; an upstream pull request is not the default goal. `CONTRIBUTING.md` describes what the upstream maintainers accept in pull requests, so consult it when the user asks to contribute a change upstream.

## Git remotes and branches

- `origin`: `madsykle/NuvioMobile-Enhanced` (the user's fork).
- `upstream`: `luqmanfadlli/NuvioMobile-Enhanced` (the Enhanced repository to sync from).
- The working branch is `madsykle`, tracking `origin/madsykle`; it is the fork's default branch. Verify the current remotes and branch before Git operations; this list records the intended setup.
- Android builds use the fork's application IDs in `androidApp/build.gradle.kts`. Preserve those IDs when merging upstream changes so this fork remains separately installable.
- For Android CI builds or signing changes, follow `docs/fork/BUILD.md`.

## Syncing Enhanced changes

1. Check the working tree and commit or safely set aside local edits before merging.
2. Run `git fetch upstream`, then merge `upstream/enhanced` into the branch being updated.
3. Resolve conflicts in a way that preserves the user's fork changes and the intended upstream updates. Ask about genuinely ambiguous behavior choices.
4. Verify the result with checks appropriate to the changed code. Push to `origin` when the user asks to publish the result.

Keep the fork's history and existing commits intact during routine syncs. Use a normal merge; reset, force push, or history rewriting requires a specific user request. Open a pull request to the Enhanced repository only when the user explicitly asks for one.

## Work log

After completing a fork-specific change or upstream sync, add a dated entry to `docs/fork/WORKLOG.md` with the change, reason, verification, and any open follow-up. Keep entries factual and update an open follow-up when it is resolved.
