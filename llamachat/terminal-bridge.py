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
import sys
import tempfile
import threading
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
        sys.stdout.write("[bridge] " + (fmt % args) + "\n")
        sys.stdout.flush()

    def _headers(self, status, content_type=None, length=None, chunked=False, close=False):
        self.send_response(status)
        for k, v in CORS.items():
            self.send_header(k, v)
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
                "version": "2026.12.23.11",
                "local_url": "http://127.0.0.1:%d/" % self.server.server_address[1],
            })
            return

        headers = {}
        for name in ("Content-Type", "Authorization", "Accept"):
            if self.headers.get(name):
                headers[name] = self.headers.get(name)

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
            self._json(502, {"error": {"message": "无法连接本地模型服务 %s：%s" % (target, e)}})
            return

        status = getattr(resp, "status", None) or resp.getcode()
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
        parsed = urllib.parse.urlsplit(self.path)
        path = parsed.path
        if path in ("/", "/index.html"):
            self._serve_static("index.html")
            return
        rel = path.lstrip("/")
        if rel in STATIC_FILES:
            self._serve_static(rel)
            return
        self._proxy()

    def do_POST(self):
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
    print("巳泷酒馆终端桥接已启动：http://127.0.0.1:%d/v1  →  %s" % (args.port, args.target))
    print("本地终端版（推荐直接打开）：http://127.0.0.1:%d/" % args.port)
    print("在线网页若被浏览器拦截本地网络访问，请打开上面的本地终端版；保持终端窗口开启，按 Ctrl+C 停止。")
    sys.stdout.flush()
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        print("\n已停止终端桥接。")
    finally:
        srv.server_close()


if __name__ == "__main__":
    main()
