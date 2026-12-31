# Our build of Wholphin

A fork of [damontecres/Wholphin](https://github.com/damontecres/Wholphin) (GPLv2) with our own fixes, installed on the TVs
by Orbit as "Wholphin D" (`dev.darious.wholphin`), beside the original if that is there too.

- `main` is upstream's `main`, unchanged. `darious` is `main` plus our commits and is what gets released.
- Each fix has its own branch from `main`, so it can be offered upstream; its commit is then cherry-picked to `darious`.
- Take in upstream by rebasing `darious` on it, never by merging.

| Task | Command |
|---|---|
| Fetch the MPV, ffmpeg and AV1 modules | `fork/fetch-extensions.sh` |
| Build and check a signed release | `fork/release.sh --build-only` |
| Publish it to the app catalogue | `fork/release.sh [--dry-run]` |

What differs in the build is the `darious` flavor in `app/build.gradle.kts`: app id, name, key, no built-in updater, and version
`0.<commits>`. The upstream version it is based on stays in `BuildConfig.UPSTREAM_VERSION`, which the settings upgrades
(`AppUpgradeHandler`) compare. The release key is in `~/.config/wholphin/`.

`fork/app.json` is the catalogue entry. Its `shortcuts` are the screens Orbit's remote can open (Home, TV shows, Movies,
Search), as `wholphin://` links: see [Intents.md](../Intents.md).
