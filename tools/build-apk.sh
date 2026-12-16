#!/bin/bash
# 无 Gradle 构建：aapt2 + javac + d8 + zipalign + apksigner
# 依赖：JDK (8+)、Android SDK build-tools 35.0.0、platform android-35
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
BT="${BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
AJ="$SDK/platforms/android-35/android.jar"
SRC="$ROOT/app/src/main"
OUT="$ROOT/build"

# shellcheck disable=SC1091
source "$ROOT/version.properties"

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

echo "==> javac"
find "$SRC/java" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -source 8 -target 8 -Xlint:-options \
    -classpath "$AJ" \
    -d "$OUT/classes" \
    @"$OUT/sources.txt"

echo "==> d8"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$AJ" --min-api 29 --output "$OUT/dex" @"$OUT/classes.txt"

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
    --out "$OUT/keepon.apk" \
    "$OUT/aligned.apk"

"$BT/apksigner" verify "$OUT/keepon.apk"
echo "OK -> $OUT/keepon.apk ($VERSION_NAME / $VERSION_CODE)"
