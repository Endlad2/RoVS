#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/release-common.sh"
mkdir -p apple-release-assets
install -m 755 apple-artifacts/macos/client-universal apple-release-assets/client-macos-universal
install -m 755 apple-artifacts/macos/client-x86_64 apple-release-assets/client-macos-x86_64
install -m 644 apple-artifacts/ios/librovs_ios_core.a apple-release-assets/librovs_ios_core.a
test -s apple-release-assets/client-macos-universal
test -s apple-release-assets/client-macos-x86_64
test -s apple-release-assets/librovs_ios_core.a
expected_main="$(main_assets)"
expected_all="$(complete_assets)"
# Wait for the matching published release and all of its non-Apple files.
tag=""
for attempt in $(seq 1 240); do
  release="$(matching_release)"
  if [ -n "$release" ] && [ "$(jq -r '.draft' <<< "$release")" = false ]; then
    actual="$(release_assets <<< "$release")"
    if [ -z "$(comm -23 <(printf '%s\n' "$expected_main") <(printf '%s\n' "$actual"))" ]; then
      tag="$(jq -r '.tag_name' <<< "$release")"
      break
    fi
  fi
  sleep 30
done
if [ -z "$tag" ]; then
  echo "::error::No complete published non-Apple release for commit $GITHUB_SHA"
  exit 1
fi
# Do not republish, change the tag, or replace server/APK assets.
missing="$(comm -23 <(printf '%s\n' "$expected_all") <(printf '%s\n' "$actual"))"
if [ -n "$missing" ]; then
  while IFS= read -r asset; do
    case "$asset" in
      client-macos-universal|client-macos-x86_64|librovs_ios_core.a)
        gh release upload "$tag" "apple-release-assets/$asset"
        ;;
      *) echo "::error::Unexpected missing asset $asset"; exit 1 ;;
    esac
  done <<< "$missing"
fi
release="$(matching_release)"
test -n "$release"
test "$(jq -r '.tag_name' <<< "$release")" = "$tag"
actual="$(release_assets <<< "$release")"
test -z "$(comm -23 <(printf '%s\n' "$expected_all") <(printf '%s\n' "$actual"))"
echo "Apple assets attached to published release $tag"
