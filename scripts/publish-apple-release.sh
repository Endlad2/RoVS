#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/release-common.sh"
mkdir -p apple-release-assets
install -m 755 apple-artifacts/macos/client apple-release-assets/client-macos-x86_64
install -m 644 apple-artifacts/ios/librovs_ios_core.a apple-release-assets/librovs_ios_core.a
test -s apple-release-assets/client-macos-x86_64
test -s apple-release-assets/librovs_ios_core.a
expected_main="$(main_assets)"
expected_all="$(complete_assets)"
# Wait for the matching draft and all of its non-Apple files.
tag=""
for attempt in $(seq 1 240); do
  release="$(matching_release)"
  if [ -n "$release" ]; then
    actual="$(release_assets <<< "$release")"
    if [ -z "$(comm -23 <(printf '%s\n' "$expected_main") <(printf '%s\n' "$actual"))" ]; then
      tag="$(jq -r '.tag_name' <<< "$release")"
      break
    fi
  fi
  sleep 30
done
if [ -z "$tag" ]; then
  echo "::error::No complete non-Apple draft for commit $GITHUB_SHA"
  exit 1
fi
if [ "$(jq -r '.draft' <<< "$release")" = true ]; then
  gh release upload "$tag" apple-release-assets/* --clobber
  release="$(matching_release)"
  test "$(jq -r '.tag_name' <<< "$release")" = "$tag"
  actual="$(release_assets <<< "$release")"
  test "$actual" = "$expected_all"
  git fetch origin main
  if [ "$(git rev-parse origin/main)" = "$GITHUB_SHA" ]; then
    gh release edit "$tag" --draft=false --latest
  else
    gh release edit "$tag" --draft=false --latest=false
  fi
else
  test "$actual" = "$expected_all"
  echo "Release already published: $tag"
fi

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
