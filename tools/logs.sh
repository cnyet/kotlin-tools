#!/bin/bash
# 实时查看规则引擎日志
set -euo pipefail
ADB="${ADB:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}/platform-tools/adb}"
exec "$ADB" logcat -s "KeepOn:D" "AndroidRuntime:E"
