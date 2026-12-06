#!/bin/sh
# Optional Git Bash helper for this project's own explicitly selected release.
set -eu
REPO="YooShare/Own"
TAG="${1:-}"
if [ -z "$TAG" ]; then
  printf 'Usage: sh scripts/download_release_apk.sh <existing-release-tag>\nNo release or APK is assumed to exist.\n' >&2
  exit 2
fi
cd "$(dirname "$0")/.."
mkdir -p dist
gh release download "$TAG" --repo "$REPO" --pattern 'Own-*.apk' --dir dist
printf 'Downloaded existing Own release assets from %s at tag %s.\n' "$REPO" "$TAG"
