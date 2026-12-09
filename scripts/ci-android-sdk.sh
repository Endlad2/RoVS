#!/usr/bin/env bash
# Use GitHub's preinstalled SDK without the retired SDK package named "tools".
set -euo pipefail
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
manager="$sdk/cmdline-tools/latest/bin/sdkmanager"
if [ ! -x "$manager" ]; then
  manager="$(find "$sdk/cmdline-tools" -path '*/bin/sdkmanager' -type f | sort -V | tail -n 1)"
fi
test -x "$manager"
"$manager" --sdk_root="$sdk" --version
# sdkmanager can exit before yes; only sdkmanager's exit code is relevant.
set +o pipefail
yes | "$manager" --sdk_root="$sdk" --licenses >/dev/null
set -o pipefail
# API 37 can be listed only in preview channels. Keep the requested API,
# never silently substitute a different compileSdk.
if [ ! -f "$sdk/platforms/android-37/android.jar" ]; then
  "$manager" --sdk_root="$sdk" --list --channel=3 --include_obsolete > "$RUNNER_TEMP/rovs-sdk-packages.txt"
  grep -E 'platforms;android-(37|CinnamonBun)' "$RUNNER_TEMP/rovs-sdk-packages.txt" || true
  "$manager" --sdk_root="$sdk" --install --channel=3 'platforms;android-37'
fi
test -f "$sdk/platforms/android-37/android.jar"
echo "ANDROID_HOME=$sdk" >> "$GITHUB_ENV"
echo "ANDROID_SDK_ROOT=$sdk" >> "$GITHUB_ENV"
