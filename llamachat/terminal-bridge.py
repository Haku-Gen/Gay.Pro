#!/usr/bin/env python3
"""Sillang Tavern terminal bridge.

Listens on 127.0.0.1:18082 and:
  1) proxies OpenAI-compatible API requests to a local llama-server / Ollama;
  2) serves the llamachat web app from the same local origin, so the browser
     does not need Local Network Access permission or CORS from an HTTPS page.

Open http://127.0.0.1:18082/ in a browser to use the local terminal edition.
"""
import argparse
import http.server
import json
import os
import subprocess
import sys
import tempfile
import threading
import time
import urllib.error
import urllib.parse
import urllib.request

CORS = {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Headers": "Content-Type, Authorization, X-Requested-With, Accept",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Private-Network": "true",
    "Access-Control-Max-Age": "600",
}

DEFAULT_WEB_UPSTREAM = "https://haku-gen.github.io/Gay.Pro/llamachat"
BRIDGE_VERSION = "2027.1.2.1"
LOG_LOCK = threading.Lock()
BRIDGE_LOGS = []

def add_log(line):
    text = time.strftime("%H:%M:%S") + " " + str(line)
    with LOG_LOCK:
        BRIDGE_LOGS.append(text)
        del BRIDGE_LOGS[:-200]

def origin_allowed(origin):
    if not origin:
        return True
    if origin == "https://haku-gen.github.io" or origin.startswith("https://haku-gen.github.io/"):
        return True
    if origin.startswith("https://cdn.jsdelivr.net"):
        return True
    if origin.startswith("http://127.0.0.1:") or origin == "http://127.0.0.1":
        return True
    if origin.startswith("http://localhost:") or origin == "http://localhost":
        return True
    return False
STATIC_FILES = {
    "index.html",
    "app.js",
    "styles.css",
    "favicon.svg",
    "resource_data.js",
    "vendor/wllama.js",
    "vendor/wllama.wasm",
}
CONTENT_TYPES = {
    ".html": "text/html; charset=utf-8",
    ".js": "application/javascript; charset=utf-8",
    ".css": "text/css; charset=utf-8",
    ".svg": "image/svg+xml; charset=utf-8",
    ".wasm": "application/wasm",
    ".json": "application/json; charset=utf-8",
}

cache_lock = threading.Lock()


def choose_cache_dir():
    candidates = []
    env_dir = os.environ.get("SILLANG_WEB_CACHE")
    if env_dir:
        candidates.append(env_dir)
    try:
        candidates.append(os.path.join(os.path.expanduser("~"), ".sillang-terminal-web"))
    except Exception:
        pass
    candidates.append(os.path.join(tempfile.gettempdir(), "sillang-terminal-web"))
    for path in candidates:
        try:
            os.makedirs(path, exist_ok=True)
            probe = os.path.join(path, ".write-test")
            with open(probe, "w", encoding="utf-8") as fh:
                fh.write("ok")
            os.remove(probe)
            return path
        except Exception:
            continue
    return tempfile.gettempdir()


CACHE_DIR = choose_cache_dir()


class BridgeHandler(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    server_version = "SillangTerminalBridge/2.0"

    def log_message(self, fmt, *args):
        line = fmt % args
        add_log(line)
        sys.stdout.write("[bridge] " + line + "\n")
        sys.stdout.flush()

    def _origin_ok(self):
        parsed = urllib.parse.urlsplit(self.path)
        if not (parsed.path.startswith("/api/") or parsed.path.startswith("/v1/")):
            return True
        origin = self.headers.get("Origin") or ""
        return origin_allowed(origin)

    def _api_exec(self):
        try:
            length = min(int(self.headers.get("Content-Length") or 0), 64 * 1024)
            raw = self.rfile.read(length) if length > 0 else b"{}"
            req = json.loads(raw.decode("utf-8"))
            cmd = str(req.get("cmd") or "").strip()
        except Exception:
            cmd = ""
        if not cmd:
            self._json(400, {"ok": False, "error": "empty cmd"})
            return
        code = 0
        out = ""
        err = ""
        try:
            proc = subprocess.run(cmd, shell=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=28)
            code = proc.returncode
            out = (proc.stdout or b"").decode("utf-8", "replace")
        except subprocess.TimeoutExpired as e:
            code = 124
            out = (e.stdout or b"").decode("utf-8", "replace") if isinstance(e.stdout, bytes) else str(e.stdout or "")
            err = "timeout (28s)"
        except Exception as e:
            code = -1
            err = str(e)
        if len(out) > 200 * 1024:
            out = out[:200 * 1024]
        add_log("exec: %s (exit %s)" % (cmd, code))
        self._json(200, {"ok": True, "code": code, "out": out, "err": err})

    def _headers(self, status, content_type=None, length=None, chunked=False, close=False):
        self.send_response(status)
        origin = self.headers.get("Origin") if getattr(self, "headers", None) else ""
        for k, v in CORS.items():
            if k == "Access-Control-Allow-Origin":
                v = origin if (origin and origin_allowed(origin)) else "*"
            self.send_header(k, v)
        if origin:
            self.send_header("Vary", "Origin")
        if content_type:
            self.send_header("Content-Type", content_type)
        if length is not None:
            self.send_header("Content-Length", str(length))
        if chunked:
            self.send_header("Transfer-Encoding", "chunked")
        if close:
            self.send_header("Connection", "close")
            self.close_connection = True
        self.end_headers()

    def _json(self, status, obj):
        data = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self._headers(status, "application/json; charset=utf-8", len(data), close=True)
        try:
            self.wfile.write(data)
            self.wfile.flush()
        except Exception:
            pass

    def _html(self, status, text):
        data = text.encode("utf-8")
        self._headers(status, "text/html; charset=utf-8", len(data), close=True)
        try:
            self.wfile.write(data)
            self.wfile.flush()
        except Exception:
            pass

    def do_OPTIONS(self):
        self._headers(204, length=0)
        try:
            self.wfile.flush()
        except Exception:
            pass

    def _read_body(self):
        length = int(self.headers.get("Content-Length") or 0)
        return self.rfile.read(length) if length > 0 else None

    def _cache_path(self, rel, version):
        safe_ver = "".join(ch for ch in (version or "") if ch.isalnum() or ch in "._-")[:48] or "latest"
        return os.path.join(CACHE_DIR, safe_ver, *rel.split("/"))

    def _fetch_web_file(self, rel, version):
        cache_path = self._cache_path(rel, version)
        cached = None
        if os.path.isfile(cache_path) and os.path.getsize(cache_path) > 0:
            try:
                with open(cache_path, "rb") as fh:
                    cached = fh.read()
            except Exception:
                cached = None
        # index.html is tiny: always try fresh so new versions are picked up after redeploy.
        if rel != "index.html" and cached is not None:
            return cached
        url = self.server.web_upstream.rstrip("/") + "/" + rel
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "SillangTerminalBridge/2.0"})
            with urllib.request.urlopen(req, timeout=(4 if rel == "index.html" else 25)) as resp:
                data = resp.read()
            if data:
                try:
                    os.makedirs(os.path.dirname(cache_path), exist_ok=True)
                    tmp_path = cache_path + ".tmp.%d" % os.getpid()
                    with open(tmp_path, "wb") as fh:
                        fh.write(data)
                    os.replace(tmp_path, cache_path)
                except Exception:
                    pass
                return data
        except Exception as exc:
            if cached is not None:
                return cached
            self._html(
                502,
                "<!doctype html><meta charset='utf-8'><body style='font:16px system-ui;padding:24px;line-height:1.7'>"
                "<h3>无法载入巳泷酒馆网页资源</h3>"
                "<p>终端桥接需要联网一次以缓存网页文件：%s</p>"
                "<p>请检查网络后刷新。模型推理本身仍在本机终端运行。</p></body>"
                % str(exc).replace("<", "&lt;"),
            )
            return None
        return cached

    def _serve_static(self, rel):
        parsed = urllib.parse.urlsplit(self.path)
        query = urllib.parse.parse_qs(parsed.query)
        version = (query.get("v") or [""])[0]
        data = self._fetch_web_file(rel, version)
        if data is None:
            return
        ext = os.path.splitext(rel)[1].lower()
        ctype = CONTENT_TYPES.get(ext, "application/octet-stream")
        self._headers(200, ctype, len(data), close=False)
        try:
            self.wfile.write(data)
            self.wfile.flush()
        except (BrokenPipeError, ConnectionResetError):
            pass

    def _proxy(self):
        target = self.server.target.rstrip("/")
        path = self.path
        body = self._read_body() if self.command in ("POST", "PUT", "PATCH") else None

        # A lightweight health check that works for both llama-server and Ollama.
        if self.command == "GET" and path in ("/health", "/v1/health"):
            self._json(200, {
                "status": "ok",
                "target": target,
                "bridge": "sillang",
                "web": True,
                "version": BRIDGE_VERSION,
                "local_url": "http://127.0.0.1:%d/" % self.server.server_address[1],
            })
            return

        headers = {}
        for name in ("Content-Type", "Authorization", "Accept"):
            if self.headers.get(name):
                headers[name] = self.headers.get(name)

        is_chat = self.command == "POST" and path.startswith("/v1/chat/completions")
        if is_chat:
            add_log("收到对话请求，转发到 %s" % target)
        want_stream = False
        if self.command == "POST" and path.startswith("/v1/chat/completions") and body:
            try:
                parsed = json.loads(body.decode("utf-8"))
                want_stream = bool(parsed.get("stream"))
            except Exception:
                want_stream = False

        req = urllib.request.Request(target + path, data=body, headers=headers, method=self.command)
        try:
            resp = urllib.request.urlopen(req, timeout=900)
        except urllib.error.HTTPError as e:
            resp = e
        except Exception as e:
            add_log("转发失败：%s" % e)
            self._json(502, {"error": {"message": "无法连接本地模型服务 %s：%s" % (target, e)}})
            return

        status = getattr(resp, "status", None) or resp.getcode()
        if is_chat:
            add_log("模型服务已响应（HTTP %s），开始流式返回" % status)
        ctype = resp.headers.get("Content-Type", "application/json; charset=utf-8")
        try:
            if want_stream:
                self._headers(status, ctype, chunked=True, close=True)
                while True:
                    chunk = resp.read1(4096) if hasattr(resp, "read1") else resp.read(1024)
                    if not chunk:
                        break
                    self.wfile.write(("%x\r\n" % len(chunk)).encode("ascii") + chunk + b"\r\n")
                    self.wfile.flush()
                self.wfile.write(b"0\r\n\r\n")
                self.wfile.flush()
            else:
                data = resp.read()
                self._headers(status, ctype, len(data), close=False)
                self.wfile.write(data)
                self.wfile.flush()
        except (BrokenPipeError, ConnectionResetError):
            pass
        except Exception as e:
            try:
                self._json(502, {"error": {"message": "桥接转发失败：%s" % e}})
            except Exception:
                pass
        finally:
            try:
                resp.close()
            except Exception:
                pass

    def do_GET(self):
        if not self._origin_ok():
            self._json(403, {"ok": False, "error": "origin not allowed"})
            return
        parsed = urllib.parse.urlsplit(self.path)
        path = parsed.path
        if path == "/api/logs":
            with LOG_LOCK:
                logs = list(BRIDGE_LOGS)
            self._json(200, {"ok": True, "logs": logs})
            return
        if path == "/api/status":
            self._json(200, {
                "ok": True, "app": "HakuGen Tavern Terminal Bridge", "version": BRIDGE_VERSION,
                "bridge": "sillang-python", "env": "terminal", "web": True,
                "target": self.server.target, "port": self.server.server_address[1],
            })
            return
        if path == "/health":
            self._json(200, {"status": "ok", "target": self.server.target, "bridge": "sillang-python",
                             "web": True, "version": BRIDGE_VERSION,
                             "local_url": "http://127.0.0.1:%d/" % self.server.server_address[1]})
            return
        if path in ("/", "/index.html"):
            self._serve_static("index.html")
            return
        rel = path.lstrip("/")
        if rel in STATIC_FILES:
            self._serve_static(rel)
            return
        self._proxy()

    def do_POST(self):
        if not self._origin_ok():
            self._json(403, {"ok": False, "error": "origin not allowed"})
            return
        parsed = urllib.parse.urlsplit(self.path)
        if parsed.path == "/api/exec":
            self._api_exec()
            return
        self._proxy()


class BridgeServer(http.server.ThreadingHTTPServer):
    daemon_threads = True
    allow_reuse_address = True


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--port", type=int, default=18082)
    ap.add_argument("--target", default="http://127.0.0.1:18080")
    ap.add_argument("--web-upstream", default=DEFAULT_WEB_UPSTREAM)
    args = ap.parse_args()
    srv = BridgeServer(("127.0.0.1", args.port), BridgeHandler)
    srv.target = args.target
    srv.web_upstream = args.web_upstream
    def _open_later():
        time.sleep(2.0)
        url = "http://127.0.0.1:%d/" % args.port
        try:
            if os.environ.get("SILLANG_NO_OPEN"):
                return
            candidates = ["termux-open-url", "xdg-open", "open"]
            for name in candidates:
                exe = None
                for d in os.environ.get("PATH", "").split(os.pathsep):
                    cand = os.path.join(d, name)
                    if os.path.isfile(cand) and os.access(cand, os.X_OK):
                        exe = cand
                        break
                if exe:
                    subprocess.Popen([exe, url], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                    return
            import webbrowser
            webbrowser.open(url)
        except Exception:
            pass
    threading.Thread(target=_open_later, daemon=True).start()
    print("巳泷酒馆终端桥接已启动：http://127.0.0.1:%d/v1  →  %s" % (args.port, args.target))
    print("本地终端版（推荐直接打开）：http://127.0.0.1:%d/" % args.port)
    print("在线网页若被浏览器拦截本地网络访问，请打开上面的本地终端版；保持终端窗口开启，按 Ctrl+C 停止。")
    add_log("终端桥接已启动 %s" % BRIDGE_VERSION)
    add_log("模型服务地址：%s" % args.target)
    add_log("本地酒馆地址：http://127.0.0.1:%d/" % args.port)
    sys.stdout.flush()
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        print("\n已停止终端桥接。")
    finally:
        srv.server_close()


if __name__ == "__main__":
    main()
