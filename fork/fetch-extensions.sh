#!/usr/bin/env bash
# Downloads the prebuilt MPV, ffmpeg and AV1 modules into app/libs (gitignored), where the build prefers them.
# GitHub's package server wants a login even for public packages: this uses the GitHub CLI's, for the download only.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")/.."
version=$(sed -n 's/^wholphin-extensions = "\(.*\)"$/\1/p' gradle/libs.versions.toml)
[[ -n "$version" ]] || { echo "no wholphin-extensions version in gradle/libs.versions.toml" >&2; exit 1; }
[[ "$(cat app/libs/.version 2>/dev/null || true)" != "$version" ]] || { echo "extensions $version are here already"; exit 0; }
base=https://maven.pkg.github.com/damontecres/wholphin-extensions/com/github/damontecres/wholphin
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT

get() { printf 'header = "Authorization: Bearer %s"\n' "$(gh auth token)" | curl -fsSL --max-time 300 -K - -o "$2" "$base/$1"; }
fetch() { # <group>/<artifact> <file in app/libs>
  local path="$1/$version/${1##*/}-$version.aar"
  get "$path" "$tmp/$2"
  get "$path.sha1" "$tmp/$2.sha1"
  [[ "$(sha1sum < "$tmp/$2" | cut -d' ' -f1)" == "$(cat "$tmp/$2.sha1")" ]] || { echo "$2: wrong checksum" >&2; exit 1; }
}
fetch mpv/wholphin-mpv wholphin-mpv-release.aar
fetch media3/decoder-ffmpeg lib-decoder-ffmpeg-release.aar
fetch media3/decoder-av1 lib-decoder-av1-release.aar
mkdir -p app/libs
mv "$tmp"/*.aar app/libs/
echo "$version" > app/libs/.version
echo "extensions $version are in app/libs"
