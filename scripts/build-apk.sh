#!/bin/bash
# 无 Gradle 构建：aapt2 + kotlinc + d8 + zipalign + apksigner
# 用法：./scripts/build-apk.sh [模块名]   默认 toolbox
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APP="${1:-toolbox}"
MOD="$ROOT/apps/$APP"
SRC="$MOD/src/main"

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
BT="${BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
AJ="$SDK/platforms/android-35/android.jar"
OUT="$ROOT/build"

# 版本号按模块独立管理
# shellcheck disable=SC1090
source "$MOD/version.properties"

# Kotlin 编译器：优先 KOTLIN_HOME，默认使用 Android Studio 自带的 kotlinc
KOTLIN_HOME="${KOTLIN_HOME:-/Applications/Android Studio.app/Contents/plugins/Kotlin/kotlinc}"
KOTLINC="$KOTLIN_HOME/bin/kotlinc"
STDLIB="$KOTLIN_HOME/lib/kotlin-stdlib.jar"

if [ ! -f "$KOTLINC" ] || [ ! -f "$STDLIB" ]; then
    echo "找不到 Kotlin 编译器：$KOTLIN_HOME" >&2
    echo "请设置 KOTLIN_HOME，例如 /opt/homebrew/opt/kotlin/libexec" >&2
    exit 1
fi
if [ ! -x "$BT/aapt2" ]; then
    echo "找不到 build-tools：$BT" >&2
    echo "请设置 ANDROID_SDK_ROOT 或 BUILD_TOOLS 环境变量" >&2
    exit 1
fi

echo "==> 清理 $OUT"
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/gen" "$OUT/dex"

echo "==> aapt2 compile"
"$BT/aapt2" compile --dir "$SRC/res" -o "$OUT/res.zip"

echo "==> aapt2 link"
"$BT/aapt2" link \
    -o "$OUT/base.apk" \
    -I "$AJ" \
    --manifest "$SRC/AndroidManifest.xml" \
    --java "$OUT/gen" \
    --min-sdk-version 29 \
    --target-sdk-version 34 \
    --version-code "$VERSION_CODE" \
    --version-name "$VERSION_NAME" \
    --auto-add-overlay \
    "$OUT/res.zip"

echo "==> javac (R.java)"
# shellcheck disable=SC2046
javac -source 8 -target 8 -Xlint:-options \
    -classpath "$AJ" \
    -d "$OUT/classes" \
    $(find "$OUT/gen" -name 'R.java')

echo "==> kotlinc"
KTS=()
while IFS= read -r file; do KTS+=("$file"); done < <(find "$SRC/kotlin" -name '*.kt')
bash "$KOTLINC" \
    -no-jdk -no-stdlib \
    -classpath "$AJ:$STDLIB:$OUT/classes" \
    -jvm-target 1.8 \
    -d "$OUT/classes" \
    "${KTS[@]}"

echo "==> d8"
{
    find "$OUT/classes" -name '*.class'
    echo "$STDLIB"
} > "$OUT/d8-inputs.txt"
"$BT/d8" --lib "$AJ" --min-api 29 --output "$OUT/dex" @"$OUT/d8-inputs.txt"

echo "==> package"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q "../unsigned.apk" classes.dex)

echo "==> zipalign"
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "==> sign"
"$BT/apksigner" sign \
    --ks "${KEYSTORE:-$HOME/.android/debug.keystore}" \
    --ks-pass "pass:${KS_PASS:-android}" \
    --key-pass "pass:${KEY_PASS:-android}" \
    --out "$OUT/$APP.apk" \
    "$OUT/aligned.apk"

"$BT/apksigner" verify "$OUT/$APP.apk"
echo "OK -> $OUT/$APP.apk ($VERSION_NAME / $VERSION_CODE)"
