#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/release-common.sh"
release="$(matching_release)"
if [ -n "$release" ]; then
  tag="$(jq -r '.tag_name' <<< "$release")"
else
  tag="$(date -u +'%Y.%m.%d.%H.%M.%S')"
  gh release create "$tag" --draft --target "$GITHUB_SHA" --title "Release $tag" --generate-notes
fi
[[ "$tag" =~ ^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$ && "${tag,,}" != latest ]]
release="$(matching_release)"
test -n "$release"
test "$(jq -r '.tag_name' <<< "$release")" = "$tag"
printf 'tag=%s\n' "$tag" >> "$GITHUB_OUTPUT"
echo "Reserved release $tag for $GITHUB_SHA"
