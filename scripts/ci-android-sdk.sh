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
"$manager" --sdk_root="$sdk" --install 'platforms;android-37'
test -f "$sdk/platforms/android-37/android.jar"
echo "ANDROID_HOME=$sdk" >> "$GITHUB_ENV"
echo "ANDROID_SDK_ROOT=$sdk" >> "$GITHUB_ENV"
