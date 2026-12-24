#!/usr/bin/env bash
set -euo pipefail

main_assets() {
  printf '%s\n' client-linux-x86_64 client-linux-arm64 client-linux-armv7 client-linux-i686 client-windows-x86_64.exe client-openwrt-aarch64 client-openwrt-x86_64 client-openwrt-i386 client-openwrt-armv7 client-openwrt-armv5 client-openwrt-mips client-openwrt-mipsel_24kc libclient-android-arm64-v8a.so libclient-android-armeabi-v7a.so libclient-android-x86_64.so server-linux-amd64 server-linux-arm64 RoVS-arm64-v8a.apk RoVS-armeabi-v7a.apk RoVS-x86_64.apk RoVS-universal.apk | sort
}

complete_assets() {
  { main_assets; printf '%s\n' client-macos-universal client-macos-x86_64 librovs_ios_core.a; } | sort
}

matching_release() {
  gh api --paginate "repos/$GITHUB_REPOSITORY/releases?per_page=100" |
    jq -s -c --arg sha "$GITHUB_SHA" '
      [ .[][] | select(.target_commitish == $sha and .prerelease == false) ]
      | sort_by(.draft, .created_at)
      | last // empty'
}

release_assets() {
  jq -r '.assets[] | select(.size > 0) | .name' | sort
}
