#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/release-common.sh"
release="$(matching_release)"
if [ -z "$release" ]; then
  tag="$(date -u +'%Y.%m.%d.%H.%M.%S')"
  # Use the creation response; a newly created draft may not appear in list requests immediately.
  release="$(gh api --method POST "repos/$GITHUB_REPOSITORY/releases" \
    -f "tag_name=$tag" -f "target_commitish=$GITHUB_SHA" -f "name=Release $tag" \
    -F draft=true -F prerelease=false -F generate_release_notes=true)"
else
  tag="$(jq -er '.tag_name' <<< "$release")"
fi
if ! [[ "$tag" =~ ^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$ && "${tag,,}" != latest ]]; then
  echo "::error::Invalid reserved release tag"
  exit 1
fi
if ! jq -e --arg tag "$tag" --arg sha "$GITHUB_SHA" \
  '.tag_name == $tag and .target_commitish == $sha and .prerelease == false' <<< "$release" >/dev/null; then
  echo "::error::Release reservation returned a different tag or commit"
  exit 1
fi
printf 'tag=%s\n' "$tag" >> "$GITHUB_OUTPUT"
echo "Reserved release $tag for $GITHUB_SHA"
