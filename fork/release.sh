#!/usr/bin/env bash
# Builds our signed release and publishes it to the app catalogue Orbit installs from.
#   fork/release.sh [--build-only | --dry-run]
#   --build-only builds and checks the APK, from any state of the checkout; --dry-run also shows what would be published.
# The unit tests run first. Version = 0.<commits on HEAD>. Publishing needs a clean `darious` branch equal to origin/darious.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")/.."
export JAVA_HOME="${JAVA_HOME:-$HOME/Android/jdk}" ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export PATH="$JAVA_HOME/bin:$PATH"
PUBLISH_APP="${PUBLISH_APP:-$PWD/../scripts/android/publish_app.py}"
die() { echo "release: $*" >&2; exit 1; }
mode=publish
case "${1:-}" in
  "") ;;
  --build-only | --dry-run) mode=${1#--} ;;
  *) die "unknown argument $1" ;;
esac

[[ -f ~/.config/wholphin/signing.properties ]] || die "no ~/.config/wholphin/signing.properties (the release key)"
if [[ $mode != build-only ]]; then
  [[ -x "$PUBLISH_APP" ]] || die "no publish_app.py at $PUBLISH_APP: check out the scripts repo beside this one, or set PUBLISH_APP"
  [[ -z "$(git status --porcelain)" ]] || die "commit or stash your changes first"
  [[ "$(git branch --show-current)" == darious ]] || die "release from the darious branch"
  git fetch -q origin darious
  [[ "$(git rev-parse HEAD)" == "$(git rev-parse origin/darious)" ]] || die "darious must match origin/darious"
fi

fork/fetch-extensions.sh
count=$(git rev-list --count HEAD)
out=app/build/outputs/apk/darious/release
rm -rf "$out"
./gradlew testDefaultDebugUnitTest assembleDariousRelease
apks=("$out"/*-0."$count"-"$count".apk) # the universal one: the others end in their ABI
apk=${apks[0]}
[[ -f "$apk" ]] || die "no universal APK in $out"
dm="$out/baselineProfiles/0/$(basename "${apk%.apk}").dm" # startup profile for Android 12+, compiled at install
[[ -f "$dm" ]] || die "no startup profile at $dm"

bt="$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | sort -V | tail -1)"
want=$(sed -n 's/.*"certSha256": "\([0-9a-f]*\)".*/\1/p' fork/app.json)
cert=$("$bt/apksigner" verify --print-certs "$apk" | sed -n 's/.*certificate SHA-256 digest: //p' | head -1)
[[ "$cert" == "$want" ]] || die "the APK is signed with $cert, not the release key"
badging=$("$bt/aapt2" dump badging "$apk")
[[ "$badging" == *"name='dev.darious.wholphin' versionCode='$count' versionName='0.$count'"* ]] || die "unexpected package or version: ${badging%%$'\n'*}"
libs=$(unzip -l "$apk")
for lib in libmpv libffmpegJNI libdav1dJNI; do
  [[ "$libs" == *"lib/armeabi-v7a/$lib.so"* && "$libs" == *"lib/arm64-v8a/$lib.so"* ]] || die "$lib is missing from the APK"
done
echo "Built 0.$count: $apk"

case $mode in
  dry-run) "$PUBLISH_APP" publish --app fork/app.json --apk "$apk" --dm "$dm" --dry-run ;;
  publish) "$PUBLISH_APP" publish --app fork/app.json --apk "$apk" --dm "$dm" ;;
esac
