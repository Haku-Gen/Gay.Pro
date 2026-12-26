#!/usr/bin/env bash
# 巳泷资源库 / 巳泷酒馆 Android APP 一键重建脚本
# 默认使用仓库自带构建工具（Linux x86_64），产物输出到 app-source/dist/
# 用法：
#   ./build-apk.sh
#   KEYSTORE=/path/to/haku-new.keystore ./build-apk.sh
# 可选环境变量：JAVA / JAVAC / VERSION_NAME / VERSION_CODE / OUT_DIR / OUT_NAME
#              KEYSTORE / KEY_ALIAS / KEYSTORE_PASS / KEY_PASS / WORK_DIR / KEEP_WORK
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAVA_BIN="${JAVA:-java}"
JAVAC_BIN="${JAVAC:-javac}"
TOOLS_DIR="${TOOLS_DIR:-$ROOT/tools}"
ANDROID_JAR="${ANDROID_JAR:-$TOOLS_DIR/android.jar}"
APKTOOL_JAR="${APKTOOL_JAR:-$TOOLS_DIR/apktool.jar}"
D8_JAR="${D8_JAR:-$TOOLS_DIR/d8.jar}"
APKSIGNER_JAR="${APKSIGNER_JAR:-$TOOLS_DIR/apksigner.jar}"
ZIPALIGN="${ZIPALIGN:-$TOOLS_DIR/zipalign}"
JLT_JAR="${JLT_JAR:-$ROOT/java-src/libs/jlt.jar}"

if [ -z "${WORK_DIR:-}" ]; then
  WORK="$(mktemp -d "${TMPDIR:-/tmp}/silong-apk-build.XXXXXX")"
else
  WORK="$WORK_DIR"
  rm -rf "$WORK"
  mkdir -p "$WORK"
fi
cleanup() {
  if [ "${KEEP_WORK:-0}" != "1" ]; then
    rm -rf "$WORK"
  else
    echo "[保留中间目录] $WORK"
  fi
}
trap cleanup EXIT

for bin in "$JAVA_BIN" "$JAVAC_BIN"; do
  command -v "$bin" >/dev/null 2>&1 || { echo "错误：找不到 $bin，请安装 JDK 11 或 JDK 17 并设置 JAVA/JAVAC"; exit 1; }
done
for f in "$ANDROID_JAR" "$APKTOOL_JAR" "$D8_JAR" "$APKSIGNER_JAR" "$JLT_JAR"; do
  [ -f "$f" ] || { echo "错误：缺少构建工具/依赖文件 $f"; exit 1; }
done
[ -x "$ZIPALIGN" ] || { echo "错误：缺少可执行文件 $ZIPALIGN（Linux x86_64）"; exit 1; }
command -v zip >/dev/null 2>&1 || { echo "错误：缺少 zip 命令"; exit 1; }
command -v tar >/dev/null 2>&1 || { echo "错误：缺少 tar 命令"; exit 1; }
command -v unzip >/dev/null 2>&1 || { echo "错误：缺少 unzip 命令"; exit 1; }

PROJ_SRC="$ROOT/project"
TMP_PROJ="$WORK/project"
mkdir -p "$TMP_PROJ"

# 读取 apktool.yml 中的版本号
BASE_VER_NAME="$(awk '/^  versionName:/{print $2; exit}' "$PROJ_SRC/apktool.yml")"
BASE_VER_CODE="$(awk '/^  versionCode:/{print $2; exit}' "$PROJ_SRC/apktool.yml")"
VER_NAME="${VERSION_NAME:-$BASE_VER_NAME}"
VER_CODE="${VERSION_CODE:-$BASE_VER_CODE}"
[ -n "$VER_NAME" ] && [ -n "$VER_CODE" ] || { echo "错误：apktool.yml 缺少 versionName/versionCode"; exit 1; }

OUT_DIR="${OUT_DIR:-$ROOT/dist}"
mkdir -p "$OUT_DIR"

# 1. 准备可编译 apktool 工程副本（不污染仓库）
cp "$PROJ_SRC/AndroidManifest.xml" "$PROJ_SRC/apktool.yml" "$TMP_PROJ/"
cp -a "$PROJ_SRC/res" "$PROJ_SRC/assets" "$TMP_PROJ/"
for extra in original unknown; do
  [ -e "$PROJ_SRC/$extra" ] && cp -a "$PROJ_SRC/$extra" "$TMP_PROJ/"
done
# 支持两种布局：直接展开的 smali/lib，或仓库默认的 base-runtime.tar.gz
if [ -d "$PROJ_SRC/smali" ] && [ -d "$PROJ_SRC/smali_classes2" ]; then
  cp -a "$PROJ_SRC/smali" "$PROJ_SRC/smali_classes2" "$TMP_PROJ/"
  [ -d "$PROJ_SRC/lib" ] && cp -a "$PROJ_SRC/lib" "$TMP_PROJ/"
else
  tar -xzf "$PROJ_SRC/base-runtime.tar.gz" -C "$TMP_PROJ"
fi
# 覆盖基础 DEX 的 smali 补丁（安全修复 / 延迟标签页 / Twitter 原图与快速解析插桩）
if [ -d "$PROJ_SRC/base-overrides" ]; then
  cp -a "$PROJ_SRC/base-overrides/." "$TMP_PROJ/"
fi
# 如果仓库里也放了旧 smali_classes3，先移除，稍后注入新编译的 classes3.dex
rm -rf "$TMP_PROJ/smali_classes3"
sed -i "s/^apkFileName:.*/apkFileName: SilongResource-${VER_NAME}.apk/" "$TMP_PROJ/apktool.yml"
sed -i "s/^  versionCode:.*/  versionCode: ${VER_CODE}/; s/^  versionName:.*/  versionName: ${VER_NAME}/" "$TMP_PROJ/apktool.yml"

# 2. 编译 Java 源码（app/src 为业务源码，app/stubs 为编译占位）
LIBBOX_JAR="$WORK/libbox-classes.jar"
unzip -p "$ROOT/java-src/libs/libbox.aar" classes.jar > "$LIBBOX_JAR"
CLASSES_DIR="$WORK/classes"
mkdir -p "$CLASSES_DIR"
mapfile -t JAVA_FILES < <(find "$ROOT/java-src/app/src" "$ROOT/java-src/app/stubs" -name '*.java' -type f | sort)
[ "${#JAVA_FILES[@]}" -gt 0 ] || { echo "错误：未找到 Java 源码"; exit 1; }
echo "[1/5] javac 编译 ${#JAVA_FILES[@]} 个 Java 文件..."
"$JAVAC_BIN" -encoding UTF-8 -source 8 -target 8 -Xlint:-options -nowarn \
  -classpath "$ANDROID_JAR:$LIBBOX_JAR:$JLT_JAR" -d "$CLASSES_DIR" "${JAVA_FILES[@]}"

# 3. d8 打包为 classes3.dex（自定义源码独立成第 3 个 dex，绝不覆盖 classes.dex）
DEX_DIR="$WORK/dex"
mkdir -p "$DEX_DIR"
mapfile -t CLASS_FILES < <(find "$CLASSES_DIR" -name '*.class' -type f | sort)
echo "[2/5] d8 生成自定义 classes3.dex（${#CLASS_FILES[@]} 个 class）..."
"$JAVA_BIN" -Xmx2g -cp "$D8_JAR" com.android.tools.r8.D8 \
  --release --min-api 24 --lib "$ANDROID_JAR" --output "$DEX_DIR" "${CLASS_FILES[@]}"
if [ ! -f "$DEX_DIR/classes.dex" ] || [ -f "$DEX_DIR/classes2.dex" ]; then
  echo "错误：d8 输出不符合预期，应只生成单个 classes.dex（用于重命名为 classes3.dex）"
  ls -l "$DEX_DIR"
  exit 1
fi
mv "$DEX_DIR/classes.dex" "$DEX_DIR/classes3.dex"

# 4. apktool 回编基础工程并注入 classes3.dex
echo "[3/5] apktool 回编基础工程..."
UNSIGNED="$WORK/unsigned.apk"
"$JAVA_BIN" -jar "$APKTOOL_JAR" b "$TMP_PROJ" -o "$UNSIGNED"
zip -q -d "$UNSIGNED" 'classes3.dex' >/dev/null 2>&1 || true
( cd "$DEX_DIR" && zip -q -j "$UNSIGNED" classes3.dex )

# 5. zipalign 对齐，可选签名
echo "[4/5] zipalign 对齐..."
ALIGNED="$WORK/aligned.apk"
LD_LIBRARY_PATH="$(dirname "$ZIPALIGN")${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}" \
  "$ZIPALIGN" -p -f 4 "$UNSIGNED" "$ALIGNED"

if [ -n "${KEYSTORE:-}" ]; then
  [ -f "$KEYSTORE" ] || { echo "错误：KEYSTORE 文件不存在：$KEYSTORE"; exit 1; }
  KEY_ALIAS="${KEY_ALIAS:-haku}"
  KEYSTORE_PASS="${KEYSTORE_PASS:-haku2026}"
  KEY_PASS="${KEY_PASS:-$KEYSTORE_PASS}"
  OUT_FILE="$OUT_DIR/${OUT_NAME:-SilongResource-${VER_NAME}.apk}"
  echo "[5/5] apksigner 签名 -> $OUT_FILE"
  rm -f "$OUT_FILE" "$OUT_FILE.idsig"
  "$JAVA_BIN" -jar "$APKSIGNER_JAR" sign \
    --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEY_PASS" \
    --out "$OUT_FILE" "$ALIGNED"
  rm -f "$OUT_FILE.idsig" >/dev/null 2>&1 || true
else
  OUT_FILE="$OUT_DIR/${OUT_NAME:-SilongResource-${VER_NAME}-unsigned.apk}"
  echo "[5/5] 未提供 KEYSTORE，输出未签名对齐包 -> $OUT_FILE"
  cp "$ALIGNED" "$OUT_FILE"
fi

SIZE="$(stat -c%s "$OUT_FILE" 2>/dev/null || stat -f%z "$OUT_FILE")"
echo "完成：$OUT_FILE"
echo "版本：$VER_NAME (versionCode $VER_CODE)，大小：$SIZE bytes"
if command -v sha256sum >/dev/null 2>&1; then
  echo "SHA-256：$(sha256sum "$OUT_FILE" | awk '{print $1}')"
fi