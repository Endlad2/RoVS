#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/release-common.sh"
expected="$(main_assets)"
actual="$(find release-assets -maxdepth 1 -type f -size +0c -printf '%f\n' | sort)"
test "$actual" = "$expected"
release="$(matching_release)"
if [ -n "$release" ]; then
  tag="$(jq -r '.tag_name' <<< "$release")"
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
  tag="$(date -u +'%Y.%m.%d.%H.%M')"
  gh release create "$tag" release-assets/* --draft --target "$GITHUB_SHA" --title "Release $tag" --generate-notes
fi
release="$(matching_release)"
test -n "$release"
test "$(jq -r '.tag_name' <<< "$release")" = "$tag"
actual="$(release_assets <<< "$release")"
test -z "$(comm -23 <(printf '%s\n' "$expected") <(printf '%s\n' "$actual"))"
echo "Staged $tag; Apple workflow will attach its assets and publish."
