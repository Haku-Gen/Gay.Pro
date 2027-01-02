package main

import (
	"context"
	"encoding/json"
	"flag"
	"fmt"
	"io"
	"net/http"
	"os"
	"os/exec"
	"os/signal"
	"path/filepath"
	"runtime"
	"strings"
	"sync"
	"syscall"
	"time"
)

const bridgeVersion = "2027.1.2.1"

const defaultWebUpstream = "https://haku-gen.github.io/Gay.Pro/llamachat"

var staticFiles = map[string]string{
	"index.html":         "text/html; charset=utf-8",
	"app.js":             "application/javascript; charset=utf-8",
	"styles.css":         "text/css; charset=utf-8",
	"favicon.svg":        "image/svg+xml; charset=utf-8",
	"resource_data.js":   "application/javascript; charset=utf-8",
	"vendor/wllama.js":   "application/javascript; charset=utf-8",
	"vendor/wllama.wasm": "application/wasm",
}

func cors(w http.ResponseWriter) {
	h := w.Header()
	if h.Get("Access-Control-Allow-Origin") == "" {
		h.Set("Access-Control-Allow-Origin", "*")
	}
	h.Set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With, Accept")
	h.Set("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
	h.Set("Access-Control-Allow-Private-Network", "true")
	h.Set("Access-Control-Max-Age", "600")
}

func originAllowed(origin string) bool {
	if origin == "" {
		return true
	}
	if origin == "https://haku-gen.github.io" {
		return true
	}
	if strings.HasPrefix(origin, "https://haku-gen.github.io/") {
		return true
	}
	if strings.HasPrefix(origin, "https://cdn.jsdelivr.net") {
		return true
	}
	if strings.HasPrefix(origin, "http://127.0.0.1:") || origin == "http://127.0.0.1" {
		return true
	}
	if strings.HasPrefix(origin, "http://localhost:") || origin == "http://localhost" {
		return true
	}
	return false
}

func applyCors(w http.ResponseWriter, r *http.Request) bool {
	origin := r.Header.Get("Origin")
	restricted := strings.HasPrefix(r.URL.Path, "/api/") || strings.HasPrefix(r.URL.Path, "/v1/")
	if origin != "" && !originAllowed(origin) && restricted {
		return false
	}
	if origin != "" {
		w.Header().Set("Access-Control-Allow-Origin", origin)
		w.Header().Add("Vary", "Origin")
	} else {
		w.Header().Set("Access-Control-Allow-Origin", "*")
	}
	w.Header().Set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With, Accept")
	w.Header().Set("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
	w.Header().Set("Access-Control-Allow-Private-Network", "true")
	w.Header().Set("Access-Control-Max-Age", "600")
	return true
}

func writeJSON(w http.ResponseWriter, status int, body string) {
	cors(w)
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(status)
	_, _ = io.WriteString(w, body)
}

func writeHTML(w http.ResponseWriter, status int, body string) {
	cors(w)
	w.Header().Set("Content-Type", "text/html; charset=utf-8")
	w.WriteHeader(status)
	_, _ = io.WriteString(w, body)
}

type Bridge struct {
	port        int
	target      string
	webUpstream string
	cacheDir    string
	client      *http.Client
	shortClient *http.Client
	logMu       sync.Mutex
	logs        []string
}

func (b *Bridge) logf(format string, args ...interface{}) {
	line := time.Now().Format("15:04:05") + " " + fmt.Sprintf(format, args...)
	b.logMu.Lock()
	b.logs = append(b.logs, line)
	if len(b.logs) > 200 {
		b.logs = b.logs[len(b.logs)-200:]
	}
	b.logMu.Unlock()
}

func (b *Bridge) logsSnapshot() []string {
	b.logMu.Lock()
	defer b.logMu.Unlock()
	out := make([]string, len(b.logs))
	copy(out, b.logs)
	return out
}

func (b *Bridge) handleLogs(w http.ResponseWriter) {
	body, _ := json.Marshal(map[string]interface{}{"ok": true, "logs": b.logsSnapshot()})
	writeJSON(w, 200, string(body))
}

func (b *Bridge) handleStatus(w http.ResponseWriter) {
	body, _ := json.Marshal(map[string]interface{}{
		"ok": true, "app": "HakuGen Tavern Terminal Bridge", "version": bridgeVersion,
		"bridge": "sillang-go", "env": "terminal", "web": true, "target": b.target, "port": b.port,
	})
	writeJSON(w, 200, string(body))
}

func (b *Bridge) handleExec(w http.ResponseWriter, r *http.Request) {
	var req struct {
		Cmd string `json:"cmd"`
	}
	if err := json.NewDecoder(io.LimitReader(r.Body, 64<<10)).Decode(&req); err != nil || strings.TrimSpace(req.Cmd) == "" {
		writeJSON(w, 400, `{"ok":false,"error":"empty cmd"}`)
		return
	}
	ctx, cancel := context.WithTimeout(context.Background(), 28*time.Second)
	defer cancel()
	var cmd *exec.Cmd
	if runtime.GOOS == "windows" {
		cmd = exec.CommandContext(ctx, "cmd", "/C", req.Cmd)
	} else {
		cmd = exec.CommandContext(ctx, "sh", "-c", req.Cmd)
	}
	out, err := cmd.CombinedOutput()
	code := 0
	errText := ""
	if err != nil {
		if ee, ok := err.(*exec.ExitError); ok {
			code = ee.ExitCode()
		} else {
			code = -1
			errText = err.Error()
		}
		if ctx.Err() == context.DeadlineExceeded {
			code = 124
			errText = "timeout (28s)"
		}
	}
	if len(out) > 200*1024 {
		out = out[:200*1024]
	}
	b.logf("exec: %s (exit %d)", req.Cmd, code)
	body, _ := json.Marshal(map[string]interface{}{"ok": true, "code": code, "out": string(out), "err": errText})
	writeJSON(w, 200, string(body))
}

func sanitizeVersion(v string) string {
	var b strings.Builder
	for _, r := range v {
		if (r >= 'a' && r <= 'z') || (r >= 'A' && r <= 'Z') || (r >= '0' && r <= '9') || r == '.' || r == '_' || r == '-' {
			b.WriteRune(r)
		}
	}
	s := b.String()
	if len(s) > 48 {
		s = s[:48]
	}
	if s == "" {
		s = "latest"
	}
	return s
}

func (b *Bridge) cachePath(rel, version string) string {
	parts := append([]string{b.cacheDir, sanitizeVersion(version)}, strings.Split(rel, "/")...)
	return filepath.Join(parts...)
}

func (b *Bridge) fetchWebFile(rel, version string) ([]byte, error) {
	cachePath := b.cachePath(rel, version)
	cached, cacheErr := os.ReadFile(cachePath)
	hasCache := cacheErr == nil && len(cached) > 0
	if rel != "index.html" && hasCache {
		return cached, nil
	}
	url := strings.TrimRight(b.webUpstream, "/") + "/" + rel
	req, err := http.NewRequest("GET", url, nil)
	if err != nil {
		return cached, err
	}
	req.Header.Set("User-Agent", "SillangTerminalBridge/3.0 (Go; "+runtime.GOOS+"/"+runtime.GOARCH+")")
	req.Header.Set("Cache-Control", "no-cache")
	client := b.client
	if rel == "index.html" {
		client = b.shortClient
	}
	resp, err := client.Do(req)
	if err != nil {
		if hasCache {
			return cached, nil
		}
		return nil, err
	}
	defer resp.Body.Close()
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		if hasCache {
			return cached, nil
		}
		return nil, fmt.Errorf("HTTP %d", resp.StatusCode)
	}
	data, err := io.ReadAll(resp.Body)
	if err != nil || len(data) == 0 {
		if hasCache {
			return cached, nil
		}
		if err == nil {
			err = fmt.Errorf("empty response")
		}
		return nil, err
	}
	_ = os.MkdirAll(filepath.Dir(cachePath), 0o755)
	tmp := fmt.Sprintf("%s.tmp.%d", cachePath, os.Getpid())
	if werr := os.WriteFile(tmp, data, 0o644); werr == nil {
		_ = os.Rename(tmp, cachePath)
	}
	return data, nil
}

func copyProxyHeaders(dst, src http.Header) {
	for _, name := range []string{"Content-Type", "Authorization", "Accept", "X-Requested-With"} {
		if v := src.Get(name); v != "" {
			dst.Set(name, v)
		}
	}
}

func (b *Bridge) proxy(w http.ResponseWriter, r *http.Request) {
	cors(w)
	target := strings.TrimRight(b.target, "/")
	if r.Method == "GET" && (r.URL.Path == "/health" || r.URL.Path == "/v1/health") {
		writeJSON(w, 200, fmt.Sprintf(`{"status":"ok","target":%q,"bridge":"sillang-go","web":true,"version":%q,"local_url":"http://127.0.0.1:%d/"}`, target, bridgeVersion, b.port))
		return
	}
	u := target + r.URL.RequestURI()
	var body io.Reader
	if r.Body != nil {
		body = r.Body
	}
	req, err := http.NewRequest(r.Method, u, body)
	if err != nil {
		writeJSON(w, 502, fmt.Sprintf(`{"error":{"message":"无法创建转发请求：%s"}}`, escapeJSON(err.Error())))
		return
	}
	req.ContentLength = r.ContentLength
	copyProxyHeaders(req.Header, r.Header)
	isChat := r.Method == "POST" && strings.Contains(r.URL.Path, "/chat/completions")
	if isChat {
		b.logf("收到对话请求，转发到 %s", target)
	}
	resp, err := b.client.Do(req)
	if err != nil {
		b.logf("转发失败：%s", err.Error())
		writeJSON(w, 502, fmt.Sprintf(`{"error":{"message":"无法连接本地模型服务 %s：%s"}}`, escapeJSON(target), escapeJSON(err.Error())))
		return
	}
	defer resp.Body.Close()
	if isChat {
		b.logf("模型服务已响应（HTTP %d），开始流式返回", resp.StatusCode)
	}
	if ct := resp.Header.Get("Content-Type"); ct != "" {
		w.Header().Set("Content-Type", ct)
	} else {
		w.Header().Set("Content-Type", "application/json; charset=utf-8")
	}
	if resp.Header.Get("Cache-Control") != "" {
		w.Header().Set("Cache-Control", resp.Header.Get("Cache-Control"))
	}
	w.WriteHeader(resp.StatusCode)
	flusher, _ := w.(http.Flusher)
	buf := make([]byte, 8192)
	for {
		n, rerr := resp.Body.Read(buf)
		if n > 0 {
			_, werr := w.Write(buf[:n])
			if flusher != nil {
				flusher.Flush()
			}
			if werr != nil {
				return
			}
		}
		if rerr != nil {
			return
		}
	}
}

func escapeJSON(s string) string {
	s = strings.ReplaceAll(s, `\`, `\\`)
	s = strings.ReplaceAll(s, `"`, `\"`)
	s = strings.ReplaceAll(s, "\n", " ")
	s = strings.ReplaceAll(s, "\r", " ")
	return s
}

func (b *Bridge) ServeHTTP(w http.ResponseWriter, r *http.Request) {
	if !applyCors(w, r) {
		w.Header().Set("Content-Type", "application/json; charset=utf-8")
		w.WriteHeader(403)
		_, _ = io.WriteString(w, `{"ok":false,"error":"origin not allowed"}`)
		return
	}
	if r.Method == "OPTIONS" {
		w.WriteHeader(204)
		return
	}
	path := r.URL.Path
	if path == "/api/logs" && r.Method == "GET" {
		b.handleLogs(w)
		return
	}
	if path == "/api/status" && r.Method == "GET" {
		b.handleStatus(w)
		return
	}
	if path == "/api/exec" && r.Method == "POST" {
		b.handleExec(w, r)
		return
	}
	if r.Method == "GET" {
		if path == "/" || path == "/index.html" {
			b.serveStatic(w, r, "index.html")
			return
		}
		rel := strings.TrimPrefix(path, "/")
		if _, ok := staticFiles[rel]; ok {
			b.serveStatic(w, r, rel)
			return
		}
	}
	b.proxy(w, r)
}

func (b *Bridge) serveStatic(w http.ResponseWriter, r *http.Request, rel string) {
	version := sanitizeVersion(r.URL.Query().Get("v"))
	data, err := b.fetchWebFile(rel, version)
	if err != nil {
		b.logf("网页资源加载失败 %s：%v", rel, err)
		writeHTML(w, 502, `<!doctype html><meta charset="utf-8"><body style="font:16px system-ui;padding:24px;line-height:1.7"><h3>无法载入巳泷酒馆网页资源</h3><p>终端桥接需要联网一次以缓存网页文件：`+escapeJSON(err.Error())+`</p><p>请检查网络后刷新。模型推理本身仍在本机终端运行。</p></body>`)
		return
	}
	ctype := staticFiles[rel]
	if ctype == "" {
		ctype = "application/octet-stream"
	}
	cors(w)
	w.Header().Set("Content-Type", ctype)
	w.Header().Set("Cache-Control", "no-cache")
	w.WriteHeader(200)
	if r.Method != "HEAD" {
		_, _ = w.Write(data)
	}
}

func findCacheDir() string {
	candidates := []string{}
	if v := os.Getenv("SILLANG_WEB_CACHE"); v != "" {
		candidates = append(candidates, v)
	}
	if home, err := os.UserHomeDir(); err == nil && home != "" {
		candidates = append(candidates, filepath.Join(home, ".sillang-terminal-web"))
	}
	candidates = append(candidates, filepath.Join(os.TempDir(), "sillang-terminal-web"))
	for _, dir := range candidates {
		if err := os.MkdirAll(dir, 0o755); err != nil {
			continue
		}
		probe := filepath.Join(dir, ".write-test")
		if err := os.WriteFile(probe, []byte("ok"), 0o644); err == nil {
			_ = os.Remove(probe)
			return dir
		}
	}
	return os.TempDir()
}

func openBrowser(url string) {
	time.Sleep(1500 * time.Millisecond)
	var cmd *exec.Cmd
	switch runtime.GOOS {
	case "android", "linux":
		if _, err := exec.LookPath("termux-open-url"); err == nil {
			cmd = exec.Command("termux-open-url", url)
		} else if os.Getenv("TERMUX_VERSION") != "" || strings.Contains(os.Getenv("PREFIX"), "com.termux") {
			cmd = exec.Command("termux-open-url", url)
		} else if os.Getenv("DISPLAY") != "" && os.Getenv("SILLANG_NO_OPEN") == "" {
			if p, err := exec.LookPath("xdg-open"); err == nil {
				cmd = exec.Command(p, url)
			}
		}
		if cmd == nil && strings.Contains(os.Getenv("PREFIX"), "com.termux") {
			cmd = exec.Command("am", "start", "-a", "android.intent.action.VIEW", "-d", url)
		}
	case "darwin":
		cmd = exec.Command("open", url)
	case "windows":
		cmd = exec.Command("rundll32", "url.dll,FileProtocolHandler", url)
	}
	if cmd != nil {
		_ = cmd.Start()
	}
}

func main() {
	port := flag.Int("port", 18082, "bridge port")
	target := flag.String("target", "http://127.0.0.1:18080", "local model server")
	upstream := flag.String("web-upstream", defaultWebUpstream, "web app upstream")
	noOpen := flag.Bool("no-open", false, "do not open local browser")
	showVersion := flag.Bool("version", false, "print version")
	flag.Parse()
	if *showVersion {
		fmt.Printf("sillang-terminal-bridge %s (%s/%s)\n", bridgeVersion, runtime.GOOS, runtime.GOARCH)
		return
	}
	if os.Getenv("SILLANG_NO_OPEN") != "" {
		*noOpen = true
	}
	b := &Bridge{
		port:        *port,
		target:      *target,
		webUpstream: *upstream,
		cacheDir:    findCacheDir(),
		client: &http.Client{
			Timeout: 0,
			Transport: &http.Transport{
				Proxy:                 nil,
				MaxIdleConns:          32,
				IdleConnTimeout:       90 * time.Second,
				ResponseHeaderTimeout: 900 * time.Second,
				DisableCompression:    true,
			},
		},
		shortClient: &http.Client{Timeout: 5 * time.Second},
	}
	addr := fmt.Sprintf("127.0.0.1:%d", *port)
	srv := &http.Server{
		Addr:              addr,
		Handler:           b,
		ReadHeaderTimeout: 15 * time.Second,
	}
	localURL := fmt.Sprintf("http://127.0.0.1:%d/", *port)
	fmt.Printf("巳泷酒馆终端桥接 %s 已启动：http://127.0.0.1:%d/v1  ->  %s\n", bridgeVersion, *port, *target)
	fmt.Printf("本地终端版（推荐直接打开）：%s\n", localURL)
	fmt.Printf("缓存目录：%s\n", b.cacheDir)
	fmt.Printf("保持本终端窗口开启；按 Ctrl+C 停止。\n")
	b.logf("终端桥接已启动 %s", bridgeVersion)
	b.logf("模型服务地址：%s", *target)
	b.logf("本地酒馆地址：%s", localURL)
	os.Stdout.Sync()

	go func() {
		sig := make(chan os.Signal, 2)
		signal.Notify(sig, os.Interrupt, syscall.SIGTERM)
		<-sig
		fmt.Println("\n正在停止终端桥接…")
		_ = srv.Close()
	}()
	if !*noOpen {
		go openBrowser(localURL)
	}
	if err := srv.ListenAndServe(); err != nil && err != http.ErrServerClosed {
		fmt.Fprintf(os.Stderr, "终端桥接启动失败：%v\n", err)
		os.Exit(1)
	}
}
