#!/usr/bin/env bash
# 巳泷酒馆 · 终端直连一键脚本
# 用法：curl -fsSL "https://haku-gen.github.io/Gay.Pro/llamachat/terminal-connect.sh?v=2026.12.23.8" | bash
# 指定模型：... | MODEL=/path/to/model.gguf bash
set -u

PAGE_BASE="https://haku-gen.github.io/Gay.Pro/llamachat"
VERSION="2026.12.23.8"
BRIDGE_PORT="${BRIDGE_PORT:-18082}"
TARGET_PORT="${TARGET_PORT:-18080}"
TARGET="${LLAMA_SERVER_URL:-http://127.0.0.1:${TARGET_PORT}}"
TMP_DIR="${TMPDIR:-/tmp}"
BRIDGE="$TMP_DIR/sillang-terminal-bridge.py"
LOG="$TMP_DIR/sillang-llama-server.log"
SPAWNED_PID=""

say() { printf '%s\n' "$*"; }

find_python() {
  for p in python3 python; do
    if command -v "$p" >/dev/null 2>&1; then
      if "$p" -c 'import sys; sys.exit(0 if sys.version_info[0] >= 3 else 1)' >/dev/null 2>&1; then
        echo "$p"; return 0
      fi
    fi
  done
  return 1
}

PY="$(find_python || true)"
if [ -z "$PY" ]; then
  say "未找到 Python 3。请先安装 Python 3（Termux: pkg install python；Debian/Ubuntu: sudo apt install python3），再重新运行本命令。"
  exit 1
fi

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
}
trap cleanup INT TERM EXIT

# 已经启动过桥接就直接复用
if http_ok "http://127.0.0.1:${BRIDGE_PORT}/health"; then
  say "终端桥接已经在运行：http://127.0.0.1:${BRIDGE_PORT}/v1"
  say "回到巳泷酒馆网页即可连接；本窗口可以保持或关闭。"
  exit 0
fi

find_model() {
  if [ -n "${MODEL:-}" ] && [ -f "${MODEL}" ]; then echo "$MODEL"; return 0; fi
  if [ -n "${1:-}" ] && [ -f "${1}" ]; then echo "$1"; return 0; fi
  for dir in "$PWD" "$PWD/models" "$HOME/models" "$HOME/Downloads" "/root/models" "$HOME/.cache/llama.cpp"; do
    [ -d "$dir" ] || continue
    f=$(find "$dir" -maxdepth 3 -type f -iname '*.gguf' ! -iname '*mmproj*' ! -iname '*vision*' 2>/dev/null | head -n 1)
    if [ -n "$f" ]; then echo "$f"; return 0; fi
  done
  return 1
}

spawn_llama_server() {
  local bin="$1" model="$2"
  say "找到模型：$model"
  say "正在启动 llama-server（原生 CPU/GPU，日志：$LOG）…"
  : > "$LOG"
  nohup "$bin" -m "$model" --host 127.0.0.1 --port "$TARGET_PORT" \
    -c "${CTX:-4096}" -t "${THREADS:-4}" -ngl "${NGL:-99}" >> "$LOG" 2>&1 &
  SPAWNED_PID=$!
  local i=0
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

if [ -z "${LLAMA_SERVER_URL:-}" ] && ! target_ready; then
  LLAMA_BIN="${LLAMA_SERVER_BIN:-$(command -v llama-server 2>/dev/null || true)}"
  if [ -z "$LLAMA_BIN" ]; then
    for cand in "$HOME/llama.cpp/build/bin/llama-server" "/usr/local/bin/llama-server" "/opt/llama.cpp/llama-server"; do
      [ -x "$cand" ] && LLAMA_BIN="$cand" && break
    done
  fi
  if [ -n "$LLAMA_BIN" ]; then
    MODEL_PATH="$(find_model "${1:-}" || true)"
    if [ -z "$MODEL_PATH" ]; then
      say "找到了 llama-server，但没有找到 GGUF 模型。请指定模型路径后重试："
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
      say "Ollama 已启动，但还没有模型。请先运行：ollama pull qwen2.5:1.5b"
      exit 1
    fi
    TARGET="http://127.0.0.1:11434"
    say "使用 Ollama 模型：$MODELS"
  else
    say "未找到本地模型服务。请先准备以下任意一种："
    say "  1) llama.cpp 的 llama-server 和一个 .gguf 模型（推荐）；"
    say "  2) Ollama（先 ollama pull qwen2.5:1.5b）。"
    say "指定模型重试：curl -fsSL \"${PAGE_BASE}/terminal-connect.sh?v=${VERSION}\" | MODEL=/路径/模型.gguf bash"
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
say "桥接地址：http://127.0.0.1:${BRIDGE_PORT}/v1"
say "请保持此终端窗口开启，回到巳泷酒馆网页；网页会自动检测并切换到终端直连。"
"$PY" "$BRIDGE" --port "$BRIDGE_PORT" --target "$TARGET"
