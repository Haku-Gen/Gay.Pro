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
# 注入本轮新增原生超分库（arm64-v8a）
mkdir -p "$TMP_PROJ/lib/arm64-v8a"
if [ -d "$PROJ_SRC/lib/arm64-v8a" ]; then
  cp -a "$PROJ_SRC/lib/arm64-v8a/." "$TMP_PROJ/lib/arm64-v8a/"
fi
# 如果仓库里也放了旧 smali_classes3，先移除，稍后注入新编译的 classes3.dex
rm -rf "$TMP_PROJ/smali_classes3"
sed -i "s/^apkFileName:.*/apkFileName: SilongResource-${VER_NAME}.apk/" "$TMP_PROJ/apktool.yml"
sed -i "s/^  versionCode:.*/  versionCode: ${VER_CODE}/; s/^  versionName:.*/  versionName: ${VER_NAME}/" "$TMP_PROJ/apktool.yml"

# 2. 编译稳定内核（kernel-src + 编译桩）为 classes3.dex
LIBBOX_JAR="$WORK/libbox-classes.jar"
unzip -p "$ROOT/java-src/libs/libbox.aar" classes.jar > "$LIBBOX_JAR"
KERNEL_CLASSES="$WORK/kernel-classes"
HOT_CLASSES="$WORK/hot-classes"
mkdir -p "$KERNEL_CLASSES" "$HOT_CLASSES"
mapfile -t KERNEL_JAVA < <(find "$ROOT/kernel-src" "$ROOT/java-src/app/stubs" -name '*.java' -type f | sort)
mapfile -t HOT_STUB_JAVA < <( [ -d "$ROOT/hot-stubs" ] && find "$ROOT/hot-stubs" -name '*.java' -type f | sort || true )
[ "${#KERNEL_JAVA[@]}" -gt 0 ] || { echo "错误：未找到 kernel-src Java 源码"; exit 1; }
echo "[1/6] javac 编译内核 ${#KERNEL_JAVA[@]} 个 Java 文件..."
"$JAVAC_BIN" -encoding UTF-8 -source 8 -target 8 -Xlint:-options -nowarn \
  -classpath "$ANDROID_JAR:$LIBBOX_JAR:$JLT_JAR" -d "$KERNEL_CLASSES" "${KERNEL_JAVA[@]}"

DEX_DIR="$WORK/dex"
mkdir -p "$DEX_DIR"
# 编译桩仅用于 javac 解析符号，不打进内核 DEX：这些类（EdgeTts/LocalLlm/ModelStore/ModelHub/LocalTts）
# 的真实实现保留在基础运行时 classes2.dex 的 smali 中，重复打包会遮蔽真实实现。
mapfile -t CLASS_FILES < <(find "$KERNEL_CLASSES" -name '*.class' -type f   ! -path '*/silong/gay/EdgeTtsClient*.class' ! -path '*/silong/gay/EdgeTtsCore*.class'   ! -path '*/silong/gay/LocalLlm*.class' ! -path '*/silong/gay/LocalModelStore*.class'   ! -path '*/silong/gay/LocalTts*.class' ! -path '*/silong/gay/ModelHub*.class' | sort)
echo "[2/6] d8 生成稳定内核 classes3.dex（${#CLASS_FILES[@]} 个 class）..."
"$JAVA_BIN" -Xmx2g -cp "$D8_JAR" com.android.tools.r8.D8 \
  --release --min-api 24 --lib "$ANDROID_JAR" --output "$DEX_DIR" "${CLASS_FILES[@]}"
if [ ! -f "$DEX_DIR/classes.dex" ] || [ -f "$DEX_DIR/classes2.dex" ]; then
  echo "错误：内核 d8 输出不符合预期，应只生成单个 classes.dex（用于重命名为 classes3.dex）"
  ls -l "$DEX_DIR"; exit 1
fi
mv "$DEX_DIR/classes.dex" "$DEX_DIR/classes3.dex"

# 3. 编译可热更业务模块（hot-src）为 bootstrap.dex，放进 assets/hot/ 供 HotRuntime 加载
KERNEL_JAR="$WORK/kernel-classes.jar"
( cd "$KERNEL_CLASSES" && zip -q -r "$KERNEL_JAR" . )
HOT_STUB_CLASSES="$WORK/hot-stub-classes"
mkdir -p "$HOT_STUB_CLASSES"
HOT_STUB_CP=""
if [ "${#HOT_STUB_JAVA[@]}" -gt 0 ]; then
  "$JAVAC_BIN" -encoding UTF-8 -source 8 -target 8 -Xlint:-options -nowarn \
    -classpath "$ANDROID_JAR:$LIBBOX_JAR:$JLT_JAR" -d "$HOT_STUB_CLASSES" "${HOT_STUB_JAVA[@]}"
  HOT_STUB_CP=":$HOT_STUB_CLASSES"
fi
mapfile -t HOT_JAVA < <(find "$ROOT/hot-src" -name '*.java' -type f | sort)
[ "${#HOT_JAVA[@]}" -gt 0 ] || { echo "错误：未找到 hot-src 热更源码"; exit 1; }
# 11.3.17 起的 APK 工坊（ApkWorkbench/ApkAiAssistant）需要 tools/aptools 下的 apksig、APKEditor、smali 等 jar
mapfile -t APTOOLS_JARS < <(find "$TOOLS_DIR/aptools" -maxdepth 1 -name '*.jar' -type f 2>/dev/null | sort)
APT_CP=""
for j in "${APTOOLS_JARS[@]}"; do APT_CP="$APT_CP:$j"; done
echo "[3/6] javac 编译热更模块 ${#HOT_JAVA[@]} 个 Java 文件..."
"$JAVAC_BIN" -encoding UTF-8 -source 8 -target 8 -Xlint:-options -nowarn \
  -classpath "$ANDROID_JAR:$LIBBOX_JAR:$JLT_JAR:$KERNEL_CLASSES$HOT_STUB_CP$APT_CP" -d "$HOT_CLASSES" "${HOT_JAVA[@]}"

HOT_DEX_DIR="$WORK/hot-dex"
mkdir -p "$HOT_DEX_DIR"
mapfile -t HOT_CLASS_FILES < <(find "$HOT_CLASSES" -name '*.class' -type f | sort)
echo "[4/6] d8 生成热更模块 bootstrap.dex（${#HOT_CLASS_FILES[@]} 个 class + ${#APTOOLS_JARS[@]} 个依赖 jar）..."
"$JAVA_BIN" -Xmx2g -cp "$D8_JAR" com.android.tools.r8.D8 \
  --release --min-api 24 --lib "$ANDROID_JAR" --classpath "$KERNEL_JAR" \
  --output "$HOT_DEX_DIR" "${HOT_CLASS_FILES[@]}" "${APTOOLS_JARS[@]}"
if [ ! -f "$HOT_DEX_DIR/classes.dex" ] || [ -f "$HOT_DEX_DIR/classes2.dex" ]; then
  echo "错误：热更 d8 输出不符合预期，应只生成单个 bootstrap.dex"
  ls -l "$HOT_DEX_DIR"; exit 1
fi
mkdir -p "$TMP_PROJ/assets/hot"
cp "$HOT_DEX_DIR/classes.dex" "$TMP_PROJ/assets/hot/bootstrap.dex"

# 4. apktool 回编基础工程并注入 classes3.dex
[ -f "$TMP_PROJ/assets/hot/update_pub.b64" ] || { echo "错误：缺少 assets/hot/update_pub.b64 更新公钥"; exit 1; }
[ -f "$TMP_PROJ/assets/sr_models/index.json" ] || { echo "错误：缺少 assets/sr_models/index.json 模型清单"; exit 1; }
echo "[5/6] apktool 回编基础工程（注入 libncnn/libsilongsr 与 bootstrap.dex）..."
UNSIGNED="$WORK/unsigned.apk"
"$JAVA_BIN" -jar "$APKTOOL_JAR" b "$TMP_PROJ" -o "$UNSIGNED"
zip -q -d "$UNSIGNED" 'classes3.dex' >/dev/null 2>&1 || true
( cd "$DEX_DIR" && zip -q -j "$UNSIGNED" classes3.dex )

# 5. zipalign 对齐，可选签名
echo "[6/6] zipalign 对齐..."
ALIGNED="$WORK/aligned.apk"
LD_LIBRARY_PATH="$(dirname "$ZIPALIGN")${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}" \
  "$ZIPALIGN" -p -f 4 "$UNSIGNED" "$ALIGNED"

if [ -n "${KEYSTORE:-}" ]; then
  [ -f "$KEYSTORE" ] || { echo "错误：KEYSTORE 文件不存在：$KEYSTORE"; exit 1; }
  KEY_ALIAS="${KEY_ALIAS:-haku}"
  KEYSTORE_PASS="${KEYSTORE_PASS:-haku2026}"
  KEY_PASS="${KEY_PASS:-$KEYSTORE_PASS}"
  OUT_FILE="$OUT_DIR/${OUT_NAME:-SilongResource-${VER_NAME}.apk}"
  echo "签名 -> $OUT_FILE"
  rm -f "$OUT_FILE" "$OUT_FILE.idsig"
  "$JAVA_BIN" -jar "$APKSIGNER_JAR" sign \
    --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEY_PASS" \
    --out "$OUT_FILE" "$ALIGNED"
  rm -f "$OUT_FILE.idsig" >/dev/null 2>&1 || true
else
  OUT_FILE="$OUT_DIR/${OUT_NAME:-SilongResource-${VER_NAME}-unsigned.apk}"
  echo "未提供 KEYSTORE，输出未签名对齐包 -> $OUT_FILE"
  cp "$ALIGNED" "$OUT_FILE"
fi

SIZE="$(stat -c%s "$OUT_FILE" 2>/dev/null || stat -f%z "$OUT_FILE")"
echo "完成：$OUT_FILE"
echo "版本：$VER_NAME (versionCode $VER_CODE)，大小：$SIZE bytes"
if command -v sha256sum >/dev/null 2>&1; then
  echo "SHA-256：$(sha256sum "$OUT_FILE" | awk '{print $1}')"
fi