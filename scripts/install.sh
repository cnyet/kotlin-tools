#!/bin/bash
# 构建（可选）+ 安装 + 一次性授权
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ADB="${ADB:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}/platform-tools/adb}"
PKG="dev.yet.keepon"
APK="${1:-$ROOT/build/toolbox.apk}"

if [ ! -f "$APK" ]; then
    echo "未找到 $APK，先执行构建"
    "$ROOT/scripts/build-apk.sh"
fi

if ! "$ADB" get-state >/dev/null 2>&1; then
    echo "没有检测到设备，请检查 USB 连接与「USB 调试」" >&2
    exit 1
fi

echo "==> 安装"
# 小米机型在锁屏状态下会拒绝安装，先唤醒
"$ADB" shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1 || true
"$ADB" install -r "$APK"

echo "==> 授权"
"$ADB" shell appops set "$PKG" GET_USAGE_STATS allow
"$ADB" shell appops set "$PKG" WRITE_SETTINGS allow
"$ADB" shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS 2>/dev/null || true
"$ADB" shell dumpsys deviceidle whitelist +"$PKG" >/dev/null

echo "==> 启动"
"$ADB" shell am start -n "$PKG"/.ToolboxActivity

cat <<'EOF'

安装完成。小米 / 澎湃 OS 还需要在手机上确认两项（否则后台会被冻结）：
  设置 → 应用设置 → 应用管理 → 工具箱
    · 省电策略 → 无限制
    · 自启动   → 允许
EOF
