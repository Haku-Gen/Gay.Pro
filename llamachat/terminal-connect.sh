#!/usr/bin/env bash
# 巳泷酒馆 · 终端直连一键脚本 v2027.1.2.1
# 用法：curl -fsSL "https://haku-gen.github.io/Gay.Pro/llamachat/terminal-connect.sh?v=2027.1.2.1" | bash
# 指定模型：... | MODEL=/path/to/model.gguf bash
# 低配快速版：... | AUTO_MODEL=2 bash （不询问，直接下载 Qwen2.5-0.5B）
# 10.6.7：优先使用零依赖 Go 桥接二进制，不再强制要求 Python 3 或 pip 第三方包。
set -u

PAGE_BASE="https://haku-gen.github.io/Gay.Pro/llamachat"
MIRROR_BASE="https://cdn.jsdelivr.net/gh/Haku-Gen/Gay.Pro@gh-pages/llamachat"
VERSION="2027.1.2.1"
BRIDGE_PORT="${BRIDGE_PORT:-18082}"
TARGET_PORT="${TARGET_PORT:-18080}"
TARGET="${LLAMA_SERVER_URL:-http://127.0.0.1:${TARGET_PORT}}"
TMP_DIR="${TMPDIR:-/tmp}"
BIN_DIR="$HOME/.sillang/bin"
BRIDGE_BIN="$BIN_DIR/sillang-bridge"
BRIDGE_PY="$TMP_DIR/sillang-terminal-bridge.py"
LOG="$TMP_DIR/sillang-llama-server.log"
SPAWNED_PID=""
PY=""
MODEL_PATH=""
REC_MODEL_REL="Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"
FAST_MODEL_REL="Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf"
MODELS_DIR="$HOME/models"

say() { printf '%s\n' "$*"; }

# 非交互安装，避免 Termux/apt 弹配置询问卡住
termux_pkg_install() {
  if ! is_termux || ! command -v pkg >/dev/null 2>&1; then return 1; fi
  export DEBIAN_FRONTEND=noninteractive
  say "正在通过 Termux 安装：$*（自动确认，不会卡在询问）…"
  pkg install -y -o Dpkg::Options::="--force-confdef" -o Dpkg::Options::="--force-confold" "$@" </dev/null
}

# 从网页主源下载；失败自动切 jsDelivr 镜像
fetch_page_file() {
  local rel="$1" out="$2" max_time="${3:-120}" u
  # 先走 jsDelivr 镜像（更新快、国内可达），失败再用 GitHub Pages 主源
  for u in "$MIRROR_BASE/$rel" "$PAGE_BASE/$rel"; do
    if curl -fL --connect-timeout 15 --max-time "$max_time" --retry 1 --retry-delay 1 "$u" -o "$out"; then
      return 0
    fi
    say "下载失败，自动切换备用源：$u"
  done
  return 1
}

is_termux() {
  [ -n "${TERMUX_VERSION:-}" ] && return 0
  case "${PREFIX:-}" in *com.termux*) return 0 ;; esac
  return 1
}

ensure_curl() {
  command -v curl >/dev/null 2>&1 && return 0
  if is_termux && command -v pkg >/dev/null 2>&1; then
    say "未找到 curl，正在通过 Termux 自动安装…"
    termux_pkg_install curl || { termux_pkg_install update; termux_pkg_install curl || true; }
  fi
  command -v curl >/dev/null 2>&1
}

find_python() {
  for p in python3 python; do
    if command -v "$p" >/dev/null 2>&1; then
      if "$p" -c 'import sys; sys.exit(0 if sys.version_info[0] >= 3 else 1)' >/dev/null 2>&1; then
        printf '%s\n' "$p"; return 0
      fi
    fi
  done
  return 1
}

ensure_python() {
  PY="$(find_python || true)"
  [ -n "$PY" ] && return 0
  if is_termux && command -v pkg >/dev/null 2>&1; then
    say "Go 桥接不可用，正在回退到 Python 桥接并自动安装 Python 3…"
    termux_pkg_install python || { termux_pkg_install update; termux_pkg_install python || true; }
  elif command -v apt-get >/dev/null 2>&1; then
    say "Go 桥接不可用，正在回退到 Python 桥接并尝试通过 apt 安装…"
    if [ "$(id -u)" -eq 0 ]; then apt-get update -y >/dev/null 2>&1 || true; apt-get install -y python3 || true
    elif command -v sudo >/dev/null 2>&1; then sudo apt-get update -y >/dev/null 2>&1 || true; sudo apt-get install -y python3 || true; fi
  elif command -v brew >/dev/null 2>&1; then
    brew install python || true
  fi
  PY="$(find_python || true)"
  if [ -z "$PY" ]; then
    say "桥接启动失败：Go 二进制无法运行，且未找到 Python 3。"
    say "Termux 可手动执行：pkg update && pkg install -y python"
    exit 1
  fi
}

http_ok() {
  command -v curl >/dev/null 2>&1 || return 1
  curl -fsS -m 2 -o /dev/null "$1" 2>/dev/null
}

bridge_ready() {
  command -v curl >/dev/null 2>&1 || return 1
  curl -fsS -m 2 "http://127.0.0.1:${BRIDGE_PORT}/health" 2>/dev/null \
    | grep -Eq '"web"[[:space:]]*:[[:space:]]*true' && return 0
  return 2
}

target_ready() {
  http_ok "${TARGET%/}/health" && return 0
  http_ok "${TARGET%/}/v1/models" && return 0
  return 1
}

is_gguf() {
  local magic
  magic="$(dd if="$1" bs=4 count=1 2>/dev/null | od -An -tx1 2>/dev/null | tr -d ' \n')"
  [ "$magic" = "47475546" ]
}

cleanup() {
  if [ -n "$SPAWNED_PID" ] && kill -0 "$SPAWNED_PID" >/dev/null 2>&1; then
    say "正在停止本脚本启动的模型服务（PID $SPAWNED_PID）…"
    kill "$SPAWNED_PID" >/dev/null 2>&1 || true
  fi
  if is_termux && command -v termux-wake-unlock >/dev/null 2>&1; then
    termux-wake-unlock >/dev/null 2>&1 || true
  fi
}

print_local_web() {
  local url="http://127.0.0.1:${BRIDGE_PORT}/"
  say ""
  say "✅ 终端地址（打开这个就是原生速度的巳泷酒馆）："
  say "  $url"
  say "终端桥接 API：http://127.0.0.1:${BRIDGE_PORT}/v1（网页设置里的「终端桥接地址」可手动填 http://127.0.0.1:${BRIDGE_PORT}）"
  say "保持本终端窗口开启；关闭窗口或按 Ctrl+C 会停止终端模型服务。"
  say "桥接启动完成后会自动尝试打开上面的地址；没自动打开就手动点开。"
  say ""
}

find_model() {
  if [ -n "${MODEL:-}" ] && [ -f "${MODEL}" ]; then printf '%s\n' "$MODEL"; return 0; fi
  if [ -n "${1:-}" ] && [ -f "${1}" ]; then printf '%s\n' "$1"; return 0; fi
  for dir in "$PWD" "$PWD/models" "$MODELS_DIR" "$HOME/models" "$HOME/Downloads" "$HOME/Download" \
             "$HOME/storage/downloads" "$HOME/storage/shared/Download" "/sdcard/Download" \
             "/root/models" "$HOME/.cache/llama.cpp"; do
    [ -d "$dir" ] || continue
    f=$(find "$dir" -maxdepth 4 -type f -iname '*.gguf' ! -iname '*mmproj*' ! -iname '*vision*' 2>/dev/null | head -n 1)
    if [ -n "$f" ]; then printf '%s\n' "$f"; return 0; fi
  done
  return 1
}

download_with_sources() {
  local rel="$1" dest="$2" part="${2}.part" base
  mkdir -p "$(dirname "$dest")"
  for base in "https://hf-mirror.com" "https://huggingface.co"; do
    say "下载模型（源：$base）…"
    if curl -fL --progress-bar --connect-timeout 20 --speed-time 60 --speed-limit 1024 --retry 2 --retry-delay 2 -C - "$base/$rel" -o "$part"; then
      if is_gguf "$part"; then
        mv -f "$part" "$dest"
        say "模型下载完成：$dest"
        return 0
      fi
      say "下载内容不是有效的 GGUF 文件，自动切换下一个下载源…"
      rm -f "$part"
    else
      say "该源下载失败，自动切换下一个下载源…"
      [ -s "$part" ] || rm -f "$part"
    fi
  done
  say "两个下载源都失败了。可稍后重试，或自行下载 .gguf 后用 MODEL=/路径/模型.gguf 运行。"
  return 1
}

choose_model() {
  local found choice=""
  MODEL_PATH=""
  if [ -n "${MODEL:-}" ] && [ -f "${MODEL}" ]; then MODEL_PATH="$MODEL"; return 0; fi
  found="$(find_model "${1:-}" || true)"
  if [ -n "$found" ]; then MODEL_PATH="$found"; return 0; fi

  if [ -n "${AUTO_MODEL:-}" ]; then
    choice="$AUTO_MODEL"
  elif is_termux; then
    # 手机/一键命令默认自动装最小模型，避免卡在交互询问
    choice="${AUTO_MODEL:-2}"
    say "未找到 GGUF 模型，自动选择极速版 Qwen2.5-0.5B（约 490MB）；想换 1.5B 可在命令前加 MODEL=/路径/模型.gguf。"
  elif [ -r /dev/tty ] && { exec 3</dev/tty; } 2>/dev/null; then
    printf '\n未找到 GGUF 模型，请选择（15 秒不选自动按 1）：\n' >&3
    printf '  [1] 推荐 Qwen2.5-1.5B 约 1.1GB（国内镜像优先，失败自动切国际源）\n' >&3
    printf '  [2] 极速 Qwen2.5-0.5B 约 490MB（低配设备首选）\n' >&3
    printf '  [n] 暂不下载（稍后自己放模型到 ~/models）\n' >&3
    printf '输入 1 / 2 / n [直接回车=1]: ' >&3
    IFS= read -r -t 15 choice <&3 || choice=""
    exec 3<&-
  else
    choice="1"
    say "未检测到交互终端，自动选择推荐模型 Qwen2.5-1.5B（约 1.1GB）。"
  fi

  case "$choice" in
    2|fast|small)
      if download_with_sources "$FAST_MODEL_REL" "$MODELS_DIR/qwen2.5-0.5b-instruct-q4_k_m.gguf"; then
        MODEL_PATH="$MODELS_DIR/qwen2.5-0.5b-instruct-q4_k_m.gguf"; return 0
      fi
      return 1
      ;;
    n|N|no|NO|0)
      return 1
      ;;
    ""|1|yes|Y|recommend)
      if download_with_sources "$REC_MODEL_REL" "$MODELS_DIR/qwen2.5-1.5b-instruct-q4_k_m.gguf"; then
        MODEL_PATH="$MODELS_DIR/qwen2.5-1.5b-instruct-q4_k_m.gguf"; return 0
      fi
      return 1
      ;;
    *)
      say "无效选择：$choice"
      say "重新执行命令，按提示输入 1 或 2；本脚本不再需要手动安装 Python。"
      return 1
      ;;
  esac
}

resolve_llama_bin() {
  local bin="${LLAMA_SERVER_BIN:-}" cand
  if [ -n "$bin" ] && [ -x "$bin" ]; then printf '%s\n' "$bin"; return 0; fi
  bin="$(command -v llama-server 2>/dev/null || true)"
  if [ -n "$bin" ]; then printf '%s\n' "$bin"; return 0; fi
  for cand in "$HOME/llama.cpp/build/bin/llama-server" "/usr/local/bin/llama-server" "/opt/llama.cpp/llama-server"; do
    if [ -x "$cand" ]; then printf '%s\n' "$cand"; return 0; fi
  done
  return 1
}

spawn_llama_server() {
  local bin="$1" model="$2" ctx threads ngl i def_threads
  if is_termux; then ctx="${CTX:-4096}"; ngl="${NGL:-0}"; else ctx="${CTX:-4096}"; ngl="${NGL:-99}"; fi
  def_threads="$(getconf _NPROCESSORS_ONLN 2>/dev/null || nproc 2>/dev/null || echo 4)"
  case "$def_threads" in ''|*[!0-9]*) def_threads=4;; esac
  [ "$def_threads" -gt 8 ] && def_threads=8
  [ "$def_threads" -lt 2 ] && def_threads=2
  threads="${THREADS:-$def_threads}"
  say "找到模型：$model"
  say "正在启动 llama-server（原生 CPU/GPU，上下文 $ctx，线程 $threads，GPU 层 $ngl）…"
  : > "$LOG"
  nohup "$bin" -m "$model" --host 127.0.0.1 --port "$TARGET_PORT" \
    -c "$ctx" -t "$threads" -ngl "$ngl" >> "$LOG" 2>&1 &
  SPAWNED_PID=$!
  say "模型加载中，通常 10~60 秒；需要耐心等，期间不要关窗口…"
  i=0
  while [ "$i" -lt 150 ]; do
    if target_ready; then say "llama-server 已就绪（PID $SPAWNED_PID）。"; return 0; fi
    if ! kill -0 "$SPAWNED_PID" >/dev/null 2>&1; then
      say "llama-server 启动失败，最近日志："; tail -n 20 "$LOG" 2>/dev/null || true; return 1
    fi
    i=$((i + 1))
    if [ $((i % 10)) -eq 0 ]; then
      say "  仍在加载模型… 已等待 ${i}s / 150s$(tail -n 1 "$LOG" 2>/dev/null | sed 's/^/ 日志: /')"
    fi
    sleep 1
  done
  say "等待 llama-server 超时，请查看日志：$LOG"
  say "最后几行日志："; tail -n 12 "$LOG" 2>/dev/null || true
  return 1
}

bridge_platform() {
  local os arch
  os="$(uname -s 2>/dev/null | tr '[:upper:]' '[:lower:]')"
  arch="$(uname -m 2>/dev/null | tr '[:upper:]' '[:lower:]')"
  case "$os" in
    linux*|android*)
      case "$arch" in
        aarch64|arm64) printf 'linux-arm64\n' ;;
        armv7*|armv8l|armv7l|arm) printf 'linux-armv7\n' ;;
        x86_64|amd64) printf 'linux-amd64\n' ;;
        *) return 1 ;;
      esac ;;
    darwin*)
      case "$arch" in
        arm64|aarch64) printf 'darwin-arm64\n' ;;
        x86_64|amd64) printf 'darwin-amd64\n' ;;
        *) return 1 ;;
      esac ;;
    *) return 1 ;;
  esac
}

install_go_bridge() {
  local platform url tmp
  platform="$(bridge_platform || true)"
  [ -n "$platform" ] || return 1
  mkdir -p "$BIN_DIR" || return 1
  if [ -x "$BRIDGE_BIN" ] && "$BRIDGE_BIN" --version 2>/dev/null | grep -q "$VERSION"; then
    return 0
  fi
  tmp="${BRIDGE_BIN}.download.$$"
  say "正在下载零依赖终端桥接（$platform，内置二进制，无需 Python）…"
  if ! fetch_page_file "bin/sillang-bridge-${platform}" "$tmp" 180; then
    rm -f "$tmp"; return 1
  fi
  chmod +x "$tmp" 2>/dev/null || true
  local ver_out=""
  if command -v timeout >/dev/null 2>&1; then ver_out="$(timeout 10 "$tmp" --version 2>/dev/null || true)"; else ver_out="$("$tmp" --version 2>/dev/null || true)"; fi
  if ! printf '%s' "$ver_out" | grep -q "sillang-terminal-bridge" || ! printf '%s' "$ver_out" | grep -q "$VERSION"; then
    say "下载的桥接二进制无法在当前设备运行或版本过旧，将自动改用 Python 桥接。"
    rm -f "$tmp"; return 1
  fi
  mv -f "$tmp" "$BRIDGE_BIN"
  chmod +x "$BRIDGE_BIN" 2>/dev/null || true
  return 0
}

install_python_bridge() {
  ensure_python || return 1
  say "正在下载 Python 终端桥接脚本…"
  fetch_page_file "terminal-bridge.py?v=${VERSION}" "$BRIDGE_PY" 60 || return 1
  return 0
}

ensure_curl || { say "缺少 curl，无法下载桥接组件。请先安装 curl 后重试。"; exit 1; }
if is_termux && command -v termux-wake-lock >/dev/null 2>&1; then
  termux-wake-lock >/dev/null 2>&1 || true
fi
trap cleanup INT TERM EXIT

# 已经启动过新版桥接就直接复用
bridge_ready
case $? in
  0)
    say "终端桥接已经在运行：http://127.0.0.1:${BRIDGE_PORT}/v1"
    print_local_web
    exit 0
    ;;
esac

# 先准备本地模型服务
if [ -z "${LLAMA_SERVER_URL:-}" ] && ! target_ready; then
  LLAMA_BIN="$(resolve_llama_bin || true)"
  if [ -z "$LLAMA_BIN" ] && is_termux && command -v pkg >/dev/null 2>&1; then
    say "未找到 llama-server，正在通过 Termux 自动安装 llama-cpp（首次可能需要 1~3 分钟）…"
    termux_pkg_install llama-cpp || true
    LLAMA_BIN="$(resolve_llama_bin || true)"
    if [ -z "$LLAMA_BIN" ]; then
      say "llama-cpp 尚未就绪，正在更新 Termux 软件源后重试…"
      termux_pkg_install update || true
      termux_pkg_install llama-cpp || true
      LLAMA_BIN="$(resolve_llama_bin || true)"
    fi
  fi
  if [ -n "$LLAMA_BIN" ]; then
    if ! choose_model "${1:-}"; then
      say "没有可用模型。请下载一个 .gguf 放到 $MODELS_DIR 后重新运行，或指定："
      say "  curl -fsSL \"${PAGE_BASE}/terminal-connect.sh?v=${VERSION}\" | MODEL=/路径/模型.gguf bash"
      exit 1
    fi
    spawn_llama_server "$LLAMA_BIN" "$MODEL_PATH" || exit 1
  elif command -v ollama >/dev/null 2>&1; then
    say "未找到 llama-server，改用 Ollama。"
    if ! http_ok "http://127.0.0.1:11434/api/tags"; then
      say "正在启动 Ollama 服务…"
      nohup ollama serve > "$TMP_DIR/sillang-ollama.log" 2>&1 &
      SPAWNED_PID=$!
      i=0
      while [ "$i" -lt 30 ]; do http_ok "http://127.0.0.1:11434/api/tags" && break; i=$((i + 1)); sleep 1; done
    fi
    if ! http_ok "http://127.0.0.1:11434/api/tags"; then say "Ollama 启动失败，日志：$TMP_DIR/sillang-ollama.log"; exit 1; fi
    MODELS="$(ollama list 2>/dev/null | awk 'NR>1 && NF {print $1}' | head -n 1)"
    if [ -z "$MODELS" ]; then say "Ollama 已启动但还没有模型。请先运行：ollama pull qwen2.5:1.5b"; exit 1; fi
    TARGET="http://127.0.0.1:11434"
    say "使用 Ollama 模型：$MODELS"
  else
    say "未找到本地模型服务。请先准备以下任意一种："
    if is_termux; then say "  在 Termux 手动执行：pkg update && pkg install -y llama-cpp"; else say "  1) llama.cpp 的 llama-server 和一个 .gguf 模型（推荐）"; fi
    say "  2) Ollama（先 ollama pull qwen2.5:1.5b）"
    say "装好后重新运行本命令即可；已有模型可指定：MODEL=/路径/模型.gguf"
    exit 1
  fi
fi

say "本地模型地址：$TARGET"
say "桥接 API 地址：http://127.0.0.1:${BRIDGE_PORT}/v1"
print_local_web

if install_go_bridge; then
  say "桥接引擎：sillang-terminal-bridge（Go 零依赖版 $VERSION）"
  "$BRIDGE_BIN" --port "$BRIDGE_PORT" --target "$TARGET"
  exit $?
fi

say "零依赖二进制不可用，自动回退到 Python 桥接…"
install_python_bridge || { say "桥接脚本下载失败，请检查网络。"; exit 1; }
"$PY" "$BRIDGE_PY" --port "$BRIDGE_PORT" --target "$TARGET"
exit $?
