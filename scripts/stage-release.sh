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
  if [ -n "$missing" ]; then
    if [ "$(jq -r '.draft' <<< "$release")" != true ]; then
      echo "::error::Existing published release for this commit is incomplete"
      exit 1
    fi
    while IFS= read -r asset; do
      gh release upload "$tag" "release-assets/$asset"
    done <<< "$missing"
  fi
else
  echo "::error::Reserved release $tag for $GITHUB_SHA is missing"
  exit 1
fi
release="$(matching_release)"
test -n "$release"
test "$(jq -r '.tag_name' <<< "$release")" = "$tag"
actual="$(release_assets <<< "$release")"
test -z "$(comm -23 <(printf '%s\n' "$expected") <(printf '%s\n' "$actual"))"
# Publish as soon as the APKs and their matching server binaries are ready.
# Apple builds attach to this release independently, even on a later retry.
if [ "$(jq -r '.draft' <<< "$release")" = true ]; then
  git fetch origin main
  if [ "$(git rev-parse origin/main)" = "$GITHUB_SHA" ]; then
    gh release edit "$tag" --draft=false --latest
  else
    gh release edit "$tag" --draft=false --latest=false
  fi
fi
echo "Published $tag with all non-Apple assets"
git fetch origin main
if [ "$(git rev-parse origin/main)" != "$GITHUB_SHA" ]; then
  echo "::notice::main advanced; leaving LATEST unchanged"
  exit 0
fi
git checkout -B main origin/main
printf '%s\n' "$tag" > LATEST
git config user.name "github-actions[bot]"
git config user.email "github-actions[bot]@users.noreply.github.com"
git add LATEST
git diff --cached --quiet && exit 0
git commit -m "Update LATEST to $tag [skip ci]"
git push origin HEAD:main
