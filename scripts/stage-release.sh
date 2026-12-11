#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/release-common.sh"
expected="$(main_assets)"
actual="$(find release-assets -maxdepth 1 -type f -size +0c -printf '%f\n' | sort)"
test "$actual" = "$expected"
tag="${ROVS_RELEASE_TAG:?Missing reserved release tag}"
release="$(matching_release)"
if [ -n "$release" ]; then
  test "$(jq -r '.tag_name' <<< "$release")" = "$tag"
  existing="$(release_assets <<< "$release")"
  missing="$(comm -23 <(printf '%s\n' "$expected") <(printf '%s\n' "$existing"))"
  if [ -z "$missing" ]; then
    echo "Matching release already contains every non-Apple asset: $tag"
    exit 0
  fi
  if [ "$(jq -r '.draft' <<< "$release")" != true ]; then
    echo "::error::Existing published release for this commit is incomplete"
    exit 1
  fi
  while IFS= read -r asset; do
    gh release upload "$tag" "release-assets/$asset" --clobber
  done <<< "$missing"
else
  echo "::error::Reserved release $tag for $GITHUB_SHA is missing"
  exit 1
fi
release="$(matching_release)"
test -n "$release"
test "$(jq -r '.tag_name' <<< "$release")" = "$tag"
actual="$(release_assets <<< "$release")"
test -z "$(comm -23 <(printf '%s\n' "$expected") <(printf '%s\n' "$actual"))"
echo "Staged $tag; Apple workflow will attach its assets and publish."
