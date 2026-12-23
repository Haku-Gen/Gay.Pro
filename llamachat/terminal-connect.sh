#!/usr/bin/env bash
# 巳泷酒馆 · 终端直连一键脚本
# 用法：curl -fsSL "https://haku-gen.github.io/Gay.Pro/llamachat/terminal-connect.sh?v=2026.12.23.10" | bash
# 指定模型：... | MODEL=/path/to/model.gguf bash
# 低配快速版：... | AUTO_MODEL=2 bash （不询问，直接下载 Qwen2.5-0.5B）
set -u

PAGE_BASE="https://haku-gen.github.io/Gay.Pro/llamachat"
VERSION="2026.12.23.10"
BRIDGE_PORT="${BRIDGE_PORT:-18082}"
TARGET_PORT="${TARGET_PORT:-18080}"
TARGET="${LLAMA_SERVER_URL:-http://127.0.0.1:${TARGET_PORT}}"
TMP_DIR="${TMPDIR:-/tmp}"
BRIDGE="$TMP_DIR/sillang-terminal-bridge.py"
LOG="$TMP_DIR/sillang-llama-server.log"
SPAWNED_PID=""
PY=""
MODEL_PATH=""
REC_MODEL_REL="Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"
FAST_MODEL_REL="Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf"
MODELS_DIR="$HOME/models"

say() { printf '%s\n' "$*"; }

is_termux() {
  [ -n "${TERMUX_VERSION:-}" ] && return 0
  case "${PREFIX:-}" in *com.termux*) return 0 ;; esac
  return 1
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
    say "未找到 Python 3，正在通过 Termux 自动安装（pkg install -y python）…"
    if ! pkg install -y python; then
      say "直接安装失败，正在更新 Termux 软件源后重试（pkg update -y）…"
      pkg update -y || true
      pkg install -y python || true
    fi
  elif command -v apt-get >/dev/null 2>&1; then
    say "未找到 Python 3，正在尝试通过 apt 安装…"
    if [ "$(id -u)" -eq 0 ]; then
      apt-get update -y >/dev/null 2>&1 || true
      apt-get install -y python3 || true
    elif command -v sudo >/dev/null 2>&1; then
      sudo apt-get update -y >/dev/null 2>&1 || true
      sudo apt-get install -y python3 || true
    fi
  elif command -v brew >/dev/null 2>&1; then
    say "未找到 Python 3，正在通过 Homebrew 安装…"
    brew install python || true
  fi
  PY="$(find_python || true)"
  if [ -z "$PY" ]; then
    say "自动安装 Python 3 未成功，请手动执行后重试："
    say "  Termux: pkg update && pkg install -y python"
    say "  Debian/Ubuntu: sudo apt update && sudo apt install -y python3"
    say "  macOS: brew install python"
    exit 1
  fi
  say "Python 3 已就绪：$PY"
}

http_ok() {
  "$PY" - "$1" <<'PY'
import sys, urllib.request
try:
    r = urllib.request.urlopen(sys.argv[1], timeout=1.2)
    sys.exit(0 if 200 <= r.status < 300 else 1)
except Exception:
    sys.exit(1)
PY
}

bridge_ready() {
  "$PY" - "http://127.0.0.1:${BRIDGE_PORT}/health" <<'PY'
import sys, json, urllib.request
try:
    r = urllib.request.urlopen(sys.argv[1], timeout=1.2)
    data = json.loads(r.read().decode("utf-8", "replace"))
    sys.exit(0 if data.get("web") is True else 2)
except Exception:
    sys.exit(1)
PY
}

target_ready() {
  http_ok "${TARGET%/}/health" && return 0
  http_ok "${TARGET%/}/v1/models" && return 0
  return 1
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

open_local_web() {
  local url="http://127.0.0.1:${BRIDGE_PORT}/"
  say ""
  say "本地终端版（推荐直接打开，不再受在线网页本地网络权限限制）："
  say "  $url"
  say "终端桥接 API：http://127.0.0.1:${BRIDGE_PORT}/v1（网页设置里的「终端桥接地址」可手动填 http://127.0.0.1:${BRIDGE_PORT}）"
  say "保持本终端窗口开启；关闭窗口或按 Ctrl+C 会停止终端模型服务。"
  say ""
  if is_termux; then
    (
      sleep 1.6
      if command -v termux-open-url >/dev/null 2>&1; then
        termux-open-url "$url" >/dev/null 2>&1 || true
      elif command -v am >/dev/null 2>&1; then
        am start -a android.intent.action.VIEW -d "$url" >/dev/null 2>&1 || true
      fi
    ) &
  fi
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
  local rel="$1" dest="$2" part="${2}.part" base magic
  mkdir -p "$(dirname "$dest")"
  for base in "https://hf-mirror.com" "https://huggingface.co"; do
    say "下载模型（源：$base）…"
    if curl -fL --progress-bar --retry 1 --retry-delay 2 -C - "$base/$rel" -o "$part"; then
      if "$PY" - "$part" <<'PY'
import sys
try:
    with open(sys.argv[1], "rb") as fh:
        sys.exit(0 if fh.read(4) == b"GGUF" else 1)
except Exception:
    sys.exit(1)
PY
      then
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
  elif [ -r /dev/tty ] && exec 3</dev/tty 2>/dev/null; then
    printf '\n未找到 GGUF 模型，请选择：\n' >&3
    printf '  [1] 推荐 Qwen2.5-1.5B 约 1.1GB（国内镜像优先，失败自动切国际源）\n' >&3
    printf '  [2] 极速 Qwen2.5-0.5B 约 490MB（低配设备首选）\n' >&3
    printf '  [n] 暂不下载（稍后自己放模型到 ~/models）\n' >&3
    printf '输入 1 / 2 / n [直接回车=1]: ' >&3
    IFS= read -r choice <&3 || choice=""
    exec 3<&-
  else
    choice="n"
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
  local bin="$1" model="$2" ctx threads ngl i
  if is_termux; then
    ctx="${CTX:-2048}"
    ngl="${NGL:-0}"
  else
    ctx="${CTX:-4096}"
    ngl="${NGL:-99}"
  fi
  threads="${THREADS:-4}"
  say "找到模型：$model"
  say "正在启动 llama-server（原生 CPU/GPU，上下文 $ctx，线程 $threads，GPU 层 $ngl）…"
  : > "$LOG"
  nohup "$bin" -m "$model" --host 127.0.0.1 --port "$TARGET_PORT" \
    -c "$ctx" -t "$threads" -ngl "$ngl" >> "$LOG" 2>&1 &
  SPAWNED_PID=$!
  i=0
  while [ "$i" -lt 180 ]; do
    if target_ready; then
      say "llama-server 已就绪（PID $SPAWNED_PID）。"
      return 0
    fi
    if ! kill -0 "$SPAWNED_PID" >/dev/null 2>&1; then
      say "llama-server 启动失败，最近日志："
      tail -n 20 "$LOG" 2>/dev/null || true
      return 1
    fi
    i=$((i + 1))
    sleep 1
  done
  say "等待 llama-server 超时，请查看日志：$LOG"
  return 1
}

ensure_python
if is_termux && command -v termux-wake-lock >/dev/null 2>&1; then
  termux-wake-lock >/dev/null 2>&1 || true
fi
trap cleanup INT TERM EXIT

# 已经启动过新版桥接就直接复用
bridge_ready
case $? in
  0)
    say "终端桥接已经在运行：http://127.0.0.1:${BRIDGE_PORT}/v1"
    open_local_web
    exit 0
    ;;
  2)
    say "端口 ${BRIDGE_PORT} 上是旧版终端桥接；请先回到原终端窗口按 Ctrl+C 关闭它，再重新运行本命令。"
    exit 1
    ;;
esac

if [ -z "${LLAMA_SERVER_URL:-}" ] && ! target_ready; then
  LLAMA_BIN="$(resolve_llama_bin || true)"
  if [ -z "$LLAMA_BIN" ] && is_termux && command -v pkg >/dev/null 2>&1; then
    say "未找到 llama-server，正在通过 Termux 自动安装 llama-cpp（pkg install -y llama-cpp）…"
    pkg install -y llama-cpp || true
    LLAMA_BIN="$(resolve_llama_bin || true)"
    if [ -z "$LLAMA_BIN" ]; then
      say "llama-cpp 尚未就绪，正在更新 Termux 软件源后重试（pkg update -y）…"
      pkg update -y || true
      pkg install -y llama-cpp || true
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
      while [ "$i" -lt 30 ]; do
        http_ok "http://127.0.0.1:11434/api/tags" && break
        i=$((i + 1)); sleep 1
      done
    fi
    if ! http_ok "http://127.0.0.1:11434/api/tags"; then
      say "Ollama 启动失败，日志：$TMP_DIR/sillang-ollama.log"; exit 1
    fi
    MODELS="$(ollama list 2>/dev/null | awk 'NR>1 && NF {print $1}' | head -n 1)"
    if [ -z "$MODELS" ]; then
      say "Ollama 已启动但还没有模型。请先运行：ollama pull qwen2.5:1.5b"
      exit 1
    fi
    TARGET="http://127.0.0.1:11434"
    say "使用 Ollama 模型：$MODELS"
  else
    say "未找到本地模型服务。请先准备以下任意一种："
    if is_termux; then
      say "  Termux 自动安装：pkg update && pkg install -y python llama-cpp"
    else
      say "  1) llama.cpp 的 llama-server 和一个 .gguf 模型（推荐）"
    fi
    say "  2) Ollama（先 ollama pull qwen2.5:1.5b）"
    say "安装后重新运行本命令；已有模型可指定：MODEL=/路径/模型.gguf"
    exit 1
  fi
fi

say "正在下载终端桥接脚本…"
BRIDGE_URL="${PAGE_BASE}/terminal-bridge.py?v=${VERSION}"
if command -v curl >/dev/null 2>&1; then
  curl -fsSL "$BRIDGE_URL" -o "$BRIDGE" || {
    say "桥接脚本下载失败，请检查网络。"; exit 1;
  }
else
  "$PY" - "$BRIDGE_URL" "$BRIDGE" <<'PY' || { say "桥接脚本下载失败，请检查网络。"; exit 1; }
import sys, urllib.request
urllib.request.urlretrieve(sys.argv[1], sys.argv[2])
PY
fi

say "本地模型地址：$TARGET"
say "桥接 API 地址：http://127.0.0.1:${BRIDGE_PORT}/v1"
open_local_web
"$PY" "$BRIDGE" --port "$BRIDGE_PORT" --target "$TARGET"
