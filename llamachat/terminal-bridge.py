#!/usr/bin/env python3
"""Small local CORS bridge for Sillang Tavern terminal-direct mode.
Listens on 127.0.0.1:18082 and forwards OpenAI-compatible requests to a local
llama-server / Ollama endpoint (default http://127.0.0.1:18080).
"""
import argparse
import http.server
import json
import sys
import urllib.error
import urllib.request

CORS = {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Headers": "Content-Type, Authorization, X-Requested-With, Accept",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Private-Network": "true",
    "Access-Control-Max-Age": "600",
}


class BridgeHandler(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    server_version = "SillangTerminalBridge/1.0"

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

    def do_OPTIONS(self):
        self._headers(204, length=0)
        try:
            self.wfile.flush()
        except Exception:
            pass

    def _read_body(self):
        length = int(self.headers.get("Content-Length") or 0)
        return self.rfile.read(length) if length > 0 else None

    def _proxy(self):
        target = self.server.target.rstrip("/")
        path = self.path
        body = self._read_body() if self.command in ("POST", "PUT", "PATCH") else None

        # A lightweight health check that works for both llama-server and Ollama.
        if self.command == "GET" and path in ("/health", "/v1/health"):
            self._json(200, {"status": "ok", "target": target, "bridge": "sillang"})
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

    do_GET = _proxy
    do_POST = _proxy


class BridgeServer(http.server.ThreadingHTTPServer):
    daemon_threads = True
    allow_reuse_address = True


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--port", type=int, default=18082)
    ap.add_argument("--target", default="http://127.0.0.1:18080")
    args = ap.parse_args()
    srv = BridgeServer(("127.0.0.1", args.port), BridgeHandler)
    srv.target = args.target
    print("巳泷酒馆终端桥接已启动：http://127.0.0.1:%d/v1  →  %s" % (args.port, args.target))
    print("保持这个终端窗口开启；回到网页点「连接终端模型」或等待自动连接。按 Ctrl+C 停止。")
    sys.stdout.flush()
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        print("\n已停止终端桥接。")
    finally:
        srv.server_close()


if __name__ == "__main__":
    main()
