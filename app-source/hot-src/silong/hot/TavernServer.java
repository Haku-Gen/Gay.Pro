package silong.hot;
import silong.gay.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HakuGen Tavern local server.
 * Serves the SillyTavern-style UI and OpenAI-compatible local/remote chat APIs.
 */
public final class TavernServer {
    public static final String VERSION = "11.3.7";
    public static final String WEB_VERSION = "11.3.7";
    private static final int[] PORTS = new int[]{18090, 18091, 18092, 18093, 18094, 18095};
    private static final AtomicBoolean STARTED = new AtomicBoolean(false);
    private static final AtomicBoolean AUTO_LOADING = new AtomicBoolean(false);
    private static final Object GEN_LOCK = new Object();
    private static final java.util.Random RANDOM = new java.util.Random();
    private static final Object LOG_LOCK = new Object();
    private static final Object TASK_LOCK = new Object();

    private static volatile Context app;
    private static volatile int port = -1;
    private static volatile LocalLlm llm;
    private static volatile String loadedId = "";
    private static volatile String loadedPath = "";
    private static volatile boolean loading = false;
    private static volatile String loadingId = "";
    private static volatile String loadError = "";
    private static volatile long startedAt = 0;

    private static final Map<String, byte[]> ASSET_CACHE = new ConcurrentHashMap<String, byte[]>();
    private static final Map<String, DownloadTask> TASKS = new ConcurrentHashMap<String, DownloadTask>();
    private static final List<String> LOGS = new ArrayList<String>();
    private static final Map<String, Object> EXT_CACHE = new HashMap<String, Object>();
    private static int taskSeq = 0;
    private static final Pattern P_LI = Pattern.compile("<li[^>]*class=\"[^\"]*b_algo[^\"]*\"[^>]*>(.*?)</li>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern P_A = Pattern.compile("<h2[^>]*>\\s*<a[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern P_TITLE = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern P_THINK_BLOCK = Pattern.compile("(?is)<\\s*(think|thinking|reasoning|analysis)\\b[^>]*>.*?<\\s*/\\s*\\1\\s*>");
    private static final Pattern P_OPEN_THINK = Pattern.compile("(?is)<\\s*(think|thinking|reasoning|analysis)\\b[^>]*>.*$");
    private static final Pattern P_SPECIAL_TOKEN = Pattern.compile("<\\|[^|>\\r\\n]{1,64}\\|>");
    private static final Pattern P_STRAY_THINK_TAG = Pattern.compile("(?i)</?\\s*(think|thinking|reasoning|analysis)\\s*>");

    private TavernServer() {}

    public static int getPort() { return port; }
    public static boolean isRunning() { return port > 0; }

    /** APK 工坊 AI 逆向助手：列出已导入的本地模型（不扫描公共目录）。 */
    public static JSONObject aiModels() {
        try { return app == null ? new JSONObject() : modelsJson(); } catch (Throwable t) { return new JSONObject(); }
    }

    /** APK 工坊 AI 逆向助手：载入指定本地 GGUF 模型。 */
    public static JSONObject aiLoadModel(File f, int ctx, int threads) {
        JSONObject r = new JSONObject();
        try {
            if (app == null) { r.put("ok", false); r.put("error", "本地服务未初始化"); return r; }
            if (f == null || !f.isFile()) { r.put("ok", false); r.put("error", "模型文件不存在"); return r; }
            boolean ok;
            synchronized (GEN_LOCK) { ok = loadModel(f, clamp(ctx, 1024, 8192), clamp(threads, 1, 8)); }
            r.put("ok", ok);
            r.put("id", loadedId);
            if (!ok) r.put("error", loadError == null || loadError.isEmpty() ? "加载失败" : loadError);
        } catch (Throwable t) { try { r.put("ok", false); r.put("error", String.valueOf(t)); } catch (Throwable ignore) {} }
        return r;
    }

    /**
     * APK 工坊 AI 逆向助手：单轮补全。apiBase 非空走远程 OpenAI 兼容接口；否则走已加载的本地 GGUF 模型。
     * 与酒馆角色扮演包装无关，原样发送系统提示词与用户任务。
     */
    public static String aiComplete(String system, String user, String apiBase, String apiKey, String apiModel, int maxTokens, float temperature) throws Exception {
        if (app == null) throw new Exception("本地服务未初始化，请先打开一次应用");
        apiBase = apiBase == null ? "" : apiBase.trim();
        if (!apiBase.isEmpty()) {
            String url = apiBase;
            while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
            if (!url.endsWith("/chat/completions")) url = url + "/chat/completions";
            JSONObject payload = new JSONObject();
            payload.put("model", apiModel == null ? "" : apiModel.trim());
            JSONArray msgs = new JSONArray();
            JSONObject sm = new JSONObject(); sm.put("role", "system"); sm.put("content", system == null ? "" : system); msgs.put(sm);
            JSONObject um = new JSONObject(); um.put("role", "user"); um.put("content", user == null ? "" : user); msgs.put(um);
            payload.put("messages", msgs);
            payload.put("stream", false);
            payload.put("temperature", temperature);
            payload.put("max_tokens", maxTokens > 0 ? maxTokens : 4096);
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(300000);
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                if (apiKey != null && !apiKey.trim().isEmpty()) conn.setRequestProperty("Authorization", "Bearer " + apiKey.trim());
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("User-Agent", "SilongApkAi/1.0");
                byte[] data = payload.toString().getBytes("UTF-8");
                conn.setFixedLengthStreamingMode(data.length);
                OutputStream os = conn.getOutputStream(); os.write(data); os.flush(); os.close();
                int code = conn.getResponseCode();
                InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                if (is != null) { byte[] b = new byte[8192]; int n; while ((n = is.read(b)) > 0 && bos.size() < 8 * 1024 * 1024) bos.write(b, 0, n); is.close(); }
                String text = new String(bos.toByteArray(), "UTF-8");
                if (code >= 400) throw new Exception("接口 HTTP " + code + "：" + (text.length() > 500 ? text.substring(0, 500) : text));
                JSONObject obj = new JSONObject(text);
                if (obj.has("error")) throw new Exception("接口返回错误：" + obj.opt("error"));
                JSONArray choices = obj.optJSONArray("choices");
                if (choices != null && choices.length() > 0) {
                    JSONObject c0 = choices.optJSONObject(0);
                    JSONObject msg = c0 == null ? null : c0.optJSONObject("message");
                    String content = msg == null ? "" : extractText(msg.opt("content"));
                    if (content == null) content = "";
                    if (content.isEmpty() && c0 != null) content = extractText(c0.opt("text"));
                    return content;
                }
                return extractText(obj.opt("content"));
            } finally { try { if (conn != null) conn.disconnect(); } catch (Throwable ignore) {} }
        }
        LocalLlm l = llm();
        if (l == null || !l.isLoaded()) throw new Exception("本地模型尚未加载：请在「上传/加载本地模型」里导入并载入 GGUF");
        final CountDownLatch done = new CountDownLatch(1);
        final StringBuilder raw = new StringBuilder();
        final String[] err = new String[]{null};
        int threads = clamp(prefs().getInt("threads", defaultThreads()), 1, 8);
        synchronized (GEN_LOCK) {
            try {
                l.generate(system == null ? "" : system, (user == null ? "" : user) + "\n/no_think", maxTokens > 0 ? Math.min(maxTokens, 4096) : 4096, temperature, 0.9f, threads, new LocalLlm.Callback() {
                    @Override public void onToken(String s) { if (s != null) raw.append(s); }
                    @Override public void onError(String s) { err[0] = s == null ? "本地模型生成失败" : s; done.countDown(); }
                    @Override public void onDone(int code, boolean cancelled) { done.countDown(); }
                });
            } catch (Throwable t) { err[0] = String.valueOf(t); done.countDown(); }
            try { done.await(6, TimeUnit.MINUTES); } catch (Throwable ignore) {}
        }
        if (err[0] != null && raw.length() == 0) throw new Exception(err[0]);
        String out = cleanVisible(raw.toString(), false).replace("/no_think", "").trim();
        if (out.isEmpty()) throw new Exception(err[0] != null ? err[0] : "本地模型没有返回可见内容");
        return out;
    }

    public static void ensure(Context ctx) {
        if (ctx == null) return;
        app = ctx.getApplicationContext();
        if (!STARTED.compareAndSet(false, true)) return;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    ServerSocket ss = null;
                    for (int p : PORTS) {
                        try {
                            ServerSocket candidate = new ServerSocket();
                            candidate.setReuseAddress(true);
                            candidate.bind(new InetSocketAddress("127.0.0.1", p));
                            ss = candidate;
                            port = p;
                            break;
                        } catch (Throwable ignore) {}
                    }
                    if (ss == null) {
                        STARTED.set(false);
                        return;
                    }
                    startedAt = System.currentTimeMillis();
                    log("Tavern server listening on 127.0.0.1:" + port);
                    try { VoiceTts.warmIfReady(app); } catch (Throwable ignore) {}
                    // restore last model in background so the UI can load immediately
                    Thread rt = new Thread(new Runnable() {
                        @Override public void run() { restorePrefs(); }
                    }, "tavern-restore");
                    rt.setDaemon(true);
                    rt.start();
                    final ServerSocket server = ss;
                    while (true) {
                        final Socket s = server.accept();
                        Thread c = new Thread(new Runnable() {
                            @Override public void run() { handle(s); }
                        }, "tavern-conn");
                        c.setDaemon(true);
                        c.start();
                    }
                } catch (Throwable e) {
                    STARTED.set(false);
                    log("server loop error: " + e);
                }
            }
        }, "tavern-server");
        t.setDaemon(true);
        t.start();
    }

    private static SharedPreferences prefs() {
        return app.getSharedPreferences("tavern_prefs", Context.MODE_PRIVATE);
    }

    private static void restorePrefs() {
        boolean ok = false;
        try {
            SharedPreferences p = prefs();
            if (!p.getBoolean("cfg_v14", false)) {
                // 旧版迁移：默认 1024 上下文 + 4 线程（用户要求的默认值）
                p.edit().putInt("ctx", 1024).putInt("threads", 4).putBoolean("cfg_v14", true).putBoolean("cfg_v13", true).apply();
            } else {
                int cc = clamp(p.getInt("ctx", 1024), 1024, 8192);
                int tt = clamp(p.getInt("threads", 4), 1, 8);
                if (cc != p.getInt("ctx", 1024) || tt != p.getInt("threads", 4)) p.edit().putInt("ctx", cc).putInt("threads", tt).apply();
            }
            if (!p.getBoolean("cfg_v15", false)) {
                // 10.8.3：纠正 10.8.1 强推的 8 线程回到默认 4；并初始化“单次最大输出=0（无上限，按剩余上下文自动判断）”
                int cc = clamp(p.getInt("ctx", 1024), 1024, 8192);
                int tt = clamp(p.getInt("threads", 4), 1, 8);
                if (tt == 8) tt = 4;
                p.edit().putInt("ctx", cc).putInt("threads", tt).putInt("max_tokens", p.contains("max_tokens") ? clamp(p.getInt("max_tokens", 0), 0, 8192) : 0).putBoolean("cfg_v15", true).apply();
            }
            if (!p.getBoolean("cfg_v16", false)) {
                // 10.8.4：主动遗忘默认关闭并只能由用户在设置里手动勾选；清掉旧版本遗留的原生“遗忘线”开关
                app.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().putBoolean("slx_llm_forget", false).apply();
                p.edit().putBoolean("cfg_v16", true).apply();
            }
            if (!p.getBoolean("cfg_v17", false)) {
                // 10.8.5：上下文压缩比例改为用户自定义（默认 90%，范围 50-98）
                p.edit().putInt("compress_ratio", clamp(p.getInt("compress_ratio", 90), 50, 98)).putBoolean("cfg_v17", true).apply();
            }
            if (!p.getBoolean("cfg_v18", false)) {
                // 11.2.0：按设备核数自动全速多线程，告别写死 4 线程。
                p.edit().putInt("threads", defaultThreads()).putBoolean("cfg_v18", true).apply();
            }
            String prevId = p.getString("active_id", "");
            String prevPath = p.getString("active_path", "");
            File d = LocalModelStore.llmDir(app);
            File f = null;
            if (!prevPath.isEmpty()) {
                try {
                    File cand = new File(prevPath);
                    if (cand.isFile() && cand.getCanonicalPath().startsWith(d.getCanonicalPath())) f = cand;
                } catch (Throwable ignore) {}
            }
            if (f == null && !prevId.isEmpty()) f = LocalModelStore.findById(d, prevId);
            if (f != null && f.isFile()) {
                loadedId = prevId.isEmpty() ? f.getName() : prevId;
                int c = clamp(p.getInt("ctx", 4096), 1024, 8192);
                int th = clamp(p.getInt("threads", 6), 1, 8);
                synchronized (GEN_LOCK) { ok = loadModel(f, c, th); }
                if (ok) log("auto-loaded last model: " + loadedId);
                else log("last model load failed: " + loadedId);
            } else if (!prevId.isEmpty()) {
                log("last model missing: " + prevId);
            }
        } catch (Throwable ignore) {}
        // 不再自动加载设备里扫描到的任意模型：未主动加载过就保持未连接，等用户选择/下载。
    }

    private static int defaultThreads() {
        // 11.2.0：按设备 CPU 核数自动全速多线程（2~8 线程），不再写死 4 线程拖慢生成。
        try {
            int c = Runtime.getRuntime().availableProcessors();
            return Math.max(2, Math.min(8, c));
        } catch (Throwable ignore) { return 4; }
    }

    /** Find the first usable GGUF already present on the device (internal dir first, then Download/Documents). */
    private static List<File> autoModelCandidates() {
        List<File> out = new ArrayList<File>();
        try {
            JSONArray arr = collectModels();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m == null || m.optBoolean("dir", false)) continue;
                String p = m.optString("path", "");
                if (p.isEmpty()) continue;
                File f = new File(p);
                if (f.isFile() && f.getName().toLowerCase(Locale.US).endsWith(".gguf") && f.length() > 0) out.add(f);
            }
        } catch (Throwable ignore) {}
        return out;
    }

    /** Load first available local model, synchronously. Returns true if a model is loaded. */
    private static boolean autoLoadFirstLocked() {
        if (llm != null && llm.isLoaded()) return true;
        try {
            List<File> cands = autoModelCandidates();
            int ctx = clamp(prefs().getInt("ctx", 4096), 1024, 8192);
            int th = clamp(prefs().getInt("threads", defaultThreads()), 1, 8);
            for (int i = 0; i < cands.size() && i < 2; i++) {
                File f = cands.get(i);
                log("auto-loading device model: " + f.getName());
                if (loadModel(f, ctx, th)) return true;
            }
        } catch (Throwable e) { log("autoLoad error: " + e); }
        return false;
    }

    /** Start auto-loading in the background without blocking the HTTP request. */
    private static void kickAutoLoad() {
        if (llm != null && llm.isLoaded()) return;
        if (!AUTO_LOADING.compareAndSet(false, true)) return;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    synchronized (GEN_LOCK) { autoLoadFirstLocked(); }
                } catch (Throwable ignore) {
                } finally { AUTO_LOADING.set(false); }
            }
        }, "tavern-autoload");
        t.setDaemon(true);
        t.start();
    }

    private static LocalLlm llm() {
        LocalLlm l = llm;
        if (l == null) {
            synchronized (TavernServer.class) {
                l = llm;
                if (l == null) {
                    l = new LocalLlm();
                    llm = l;
                }
            }
        }
        return l;
    }

    private static void log(String s) {
        if (s == null) return;
        String line = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + "  " + s;
        synchronized (LOG_LOCK) {
            LOGS.add(line);
            while (LOGS.size() > 300) LOGS.remove(0);
        }
    }

    private static boolean loadModel(File f, int ctx, int threads) {
        loading = true;
        loadingId = "";
        loadError = "";
        try {
            if (f == null || !f.exists()) { loadError = "模型文件不存在"; return false; }
            if (f.isDirectory()) {
                File best = null;
                File[] arr = f.listFiles();
                if (arr != null) {
                    for (File c : arr) {
                        if (c.isFile() && c.getName().toLowerCase(Locale.US).endsWith(".gguf")) {
                            if (best == null || c.length() > best.length()) best = c;
                        }
                    }
                }
                f = best;
            }
            if (f == null || !f.isFile()) { loadError = "没有找到有效的 GGUF 模型文件"; return false; }
            if (!f.getName().toLowerCase(Locale.US).endsWith(".gguf")) { loadError = "只支持 .gguf 模型文件"; return false; }
            final File modelFile = f;
            loadingId = modelFile.getName();
            log("loading model: " + loadingId + " (ctx=" + ctx + ", threads=" + threads + ")");
            LocalLlm l = llm();
            try { l.cancel(); } catch (Throwable ignore) {}
            if (l.isLoaded()) l.free();
            boolean ok = l.load(modelFile.getAbsolutePath(), ctx, threads);
            if (ok && l.isLoaded()) {
                loadedId = modelFile.getName();
                loadedPath = modelFile.getAbsolutePath();
                SharedPreferences.Editor e = prefs().edit();
                e.putString("active_id", loadedId);
                e.putString("active_path", loadedPath);
                e.putInt("ctx", ctx);
                e.putInt("threads", threads);
                e.apply();
                log("loaded model: " + loadedId + " (ctx=" + ctx + ", threads=" + threads + ")");
                return true;
            } else {
                loadedId = "";
                loadedPath = "";
                loadError = "加载失败：请确认是有效的 GGUF 模型，且可用内存充足";
                log("failed to load model: " + modelFile.getName());
                return false;
            }
        } catch (Throwable e) {
            loadedId = "";
            loadedPath = "";
            loadError = "加载失败：" + e;
            log("loadModel error: " + e);
            return false;
        } finally {
            loading = false;
        }
    }

    // ------------------------------------------------------------------ HTTP core

    private static void handle(Socket sock) {
        InputStream in = null;
        OutputStream out = null;
        try {
            sock.setSoTimeout(30000);
            in = new BufferedInputStream(sock.getInputStream());
            out = sock.getOutputStream();
            String reqLine = readLine(in);
            if (reqLine == null || reqLine.isEmpty()) return;
            String[] parts = reqLine.split(" ");
            if (parts.length < 2) return;
            String method = parts[0].toUpperCase(Locale.US);
            String target = parts[1];
            String path = target;
            String query = "";
            int qi = target.indexOf('?');
            if (qi >= 0) {
                path = target.substring(0, qi);
                query = target.substring(qi + 1);
            }
            Map<String, String> headers = new HashMap<String, String>();
            String line;
            while ((line = readLine(in)) != null && !line.isEmpty()) {
                int c = line.indexOf(':');
                if (c > 0) headers.put(line.substring(0, c).trim().toLowerCase(Locale.US), line.substring(c + 1).trim());
            }
            // 防 DNS rebinding / 跨站网页调用本地模型接口与上传接口
            if (!LocalGuard.originOk(headers.get("origin")) || !LocalGuard.hostOk(headers.get("host"))) {
                send(out, 403, "application/json; charset=utf-8", "{\"ok\":false,\"error\":\"forbidden\"}".getBytes("UTF-8"));
                return;
            }
            if ("OPTIONS".equals(method)) {
                writeCorsPreflight(out);
                return;
            }
            if ("POST".equals(method) && "/api/models/upload".equals(path)) {
                handleUpload(in, out, query, headers);
                return;
            }
            if ("POST".equals(method) && "/api/models/upload-tts".equals(path)) {
                handleTtsUpload(in, out, query, headers);
                return;
            }
            byte[] body = readBody(in, headers);
            if ("/".equals(path) || "/index.html".equals(path)) {
                serveAsset(out, "index.html", "text/html; charset=utf-8", query);
                return;
            }
            if ("/favicon.ico".equals(path)) {
                send(out, 204, "image/x-icon", new byte[0]);
                return;
            }
            if (isStaticWebPath(path)) {
                String rel = path.startsWith("/assets/") ? path.substring("/assets/".length()) : path.substring(1);
                serveAsset(out, rel, contentType(rel), query);
                return;
            }
            if (path.startsWith("/api/") || path.startsWith("/v1/")) {
                routeApi(method, path, query, headers, body, out);
                return;
            }
            sendText(out, 404, "not found");
        } catch (Throwable e) {
            try { log("conn error: " + e); } catch (Throwable ignore) {}
        } finally {
            try { if (out != null) out.flush(); } catch (Throwable ignore) {}
            try { if (sock != null) sock.close(); } catch (Throwable ignore) {}
        }
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        int c;
        boolean any = false;
        while ((c = in.read()) >= 0) {
            any = true;
            if (c == '\n') break;
            if (c != '\r') b.write(c);
        }
        if (!any && b.size() == 0) return null;
        return b.toString("UTF-8");
    }

    private static byte[] readBody(InputStream in, Map<String, String> headers) throws IOException {
        String te = headers.get("transfer-encoding");
        if (te != null && te.toLowerCase(Locale.US).contains("chunked")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            while (true) {
                String sz = readLine(in);
                if (sz == null) break;
                int semi = sz.indexOf(';');
                if (semi >= 0) sz = sz.substring(0, semi);
                sz = sz.trim();
                if (sz.isEmpty()) continue;
                int n;
                try { n = Integer.parseInt(sz, 16); } catch (Throwable e) { break; }
                if (n <= 0) break;
                byte[] buf = new byte[n];
                int off = 0;
                while (off < n) {
                    int r = in.read(buf, off, n - off);
                    if (r < 0) break;
                    off += r;
                }
                out.write(buf, 0, off);
                readLine(in);
                if (out.size() > 12 * 1024 * 1024) break;
            }
            return out.toByteArray();
        }
        int len = 0;
        String cl = headers.get("content-length");
        if (cl != null) {
            try { len = Integer.parseInt(cl.trim()); } catch (Throwable ignore) {}
        }
        if (len <= 0) return new byte[0];
        if (len > 12 * 1024 * 1024) len = 12 * 1024 * 1024;
        byte[] buf = new byte[len];
        int off = 0;
        while (off < len) {
            int r = in.read(buf, off, len - off);
            if (r < 0) break;
            off += r;
        }
        if (off == len) return buf;
        byte[] smaller = new byte[off];
        System.arraycopy(buf, 0, smaller, 0, off);
        return smaller;
    }

    private static void writeCorsPreflight(OutputStream out) throws IOException {
        String s = "HTTP/1.1 204 No Content\r\nAccess-Control-Allow-Origin: *\r\nAccess-Control-Allow-Methods: GET, POST, OPTIONS\r\nAccess-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With, *\r\nAccess-Control-Allow-Private-Network: true\r\nAccess-Control-Max-Age: 86400\r\nContent-Length: 0\r\nConnection: close\r\n\r\n";
        out.write(s.getBytes("UTF-8"));
        out.flush();
    }

    private static void sendHeaders(OutputStream out, int code, String type, long length) throws IOException {
        StringBuilder h = new StringBuilder();
        h.append("HTTP/1.1 ").append(code).append(" ").append(code == 200 ? "OK" : (code == 404 ? "Not Found" : code == 204 ? "No Content" : "Status")).append("\r\n");
        h.append("Access-Control-Allow-Origin: *\r\n");
        h.append("Access-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With, *\r\n");
        h.append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n");
        h.append("Access-Control-Expose-Headers: *\r\n");
        h.append("Access-Control-Allow-Private-Network: true\r\n");
        if (type != null) h.append("Content-Type: ").append(type).append("\r\n");
        if (length >= 0) h.append("Content-Length: ").append(length).append("\r\n");
        h.append("Cache-Control: no-store\r\n");
        h.append("Connection: close\r\n\r\n");
        out.write(h.toString().getBytes("UTF-8"));
    }

    private static void send(OutputStream out, int code, String type, byte[] body) throws IOException {
        if (body == null) body = new byte[0];
        sendHeaders(out, code, type, body.length);
        if (body.length > 0) out.write(body);
        out.flush();
    }

    private static void sendText(OutputStream out, int code, String text) throws IOException {
        send(out, code, "text/plain; charset=utf-8", text.getBytes("UTF-8"));
    }

    private static void sendJson(OutputStream out, int code, JSONObject obj) throws IOException {
        send(out, code, "application/json; charset=utf-8", obj.toString().getBytes("UTF-8"));
    }

    private static void sendError(OutputStream out, int code, String msg) throws IOException {
        JSONObject o = new JSONObject();
        try { o.put("ok", false); o.put("error", msg); } catch (Throwable ignore) {}
        sendJson(out, code, o);
    }

    private static byte[] readFileAll(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int r;
            while ((r = in.read(buf)) > 0) b.write(buf, 0, r);
            return b.toByteArray();
        } finally { try { in.close(); } catch (Throwable ignore) {} }
    }

    private static void serveAsset(OutputStream out, String rel, String type, String query) throws IOException {
        if (rel == null || rel.contains("..") || rel.startsWith("/")) {
            sendText(out, 404, "not found");
            return;
        }
        // 11.3.23：酒馆前端只有网页版一份（llamachat/），不再读取 APK 内置旧副本或旧热更 ui 副本；
        // 在线拿最新版，断网用最近一次在线缓存；两者都没有才显示重试页，避免旧版本冒充新版。
        try {
            File cacheDir = app == null ? null : new File(app.getFilesDir(), "tavern_web_cache");
            TavernWebProxy.Result web = TavernWebProxy.fetch(rel, query, cacheDir);
            if (web != null && web.data != null && web.data.length > 0) {
                send(out, 200, type, web.data);
                return;
            }
        } catch (Throwable ignore) {}
        if ("index.html".equalsIgnoreCase(rel)) {
            String html = "<!doctype html><html lang=\"zh\"><head><meta charset=\"utf-8\">"
                    + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1,viewport-fit=cover\">"
                    + "<title>巳泷酒馆</title><style>body{margin:0;background:#0b0b0d;color:#eee;font:15px/1.6 system-ui,sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;text-align:center}"
                    + "button{margin-top:14px;padding:10px 22px;border:0;border-radius:10px;background:#eaeaea;color:#111;font:inherit}</style>"
                    + "</head><body><div><div>酒馆网页版暂时加载失败</div><div style=\"opacity:.6;font-size:13px;margin-top:6px\">联网后会自动重试</div>"
                    + "<button onclick=\"location.reload()\">立即重试</button></div>"
                    + "<script>setTimeout(function(){location.reload()},5000)</script></body></html>";
            send(out, 200, "text/html; charset=utf-8", html.getBytes("UTF-8"));
            return;
        }
        sendText(out, 404, "not found: " + rel);
    }

    private static boolean isStaticWebPath(String path) {
        if (path == null) return false;
        if (path.startsWith("/assets/") || path.startsWith("/vendor/")) return true;
        if (path.indexOf("..") >= 0 || path.indexOf('\\') >= 0) return false;
        String rel = path.startsWith("/") ? path.substring(1) : path;
        // 只放行酒馆根目录下的纯静态资源（含 tarkh.css / tarkh-logo.png 等全部页面资源），
        // 之前手写白名单漏掉 tarkh.css 会导致 APK 内样式 404、界面退回旧版丑陋样式。
        if (rel.isEmpty() || rel.indexOf('/') >= 0) return false;
        String l = rel.toLowerCase(Locale.US);
        return l.endsWith(".css") || l.endsWith(".js") || l.endsWith(".mjs")
                || l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg")
                || l.endsWith(".webp") || l.endsWith(".gif") || l.endsWith(".svg") || l.endsWith(".ico")
                || l.endsWith(".json") || l.endsWith(".woff") || l.endsWith(".woff2") || l.endsWith(".ttf")
                || l.endsWith(".wasm") || l.endsWith(".txt");
    }

    private static String contentType(String rel) {
        String r = rel.toLowerCase(Locale.US);
        if (r.endsWith(".html")) return "text/html; charset=utf-8";
        if (r.endsWith(".js") || r.endsWith(".mjs")) return "application/javascript; charset=utf-8";
        if (r.endsWith(".wasm")) return "application/wasm";
        if (r.endsWith(".css")) return "text/css; charset=utf-8";
        if (r.endsWith(".json")) return "application/json; charset=utf-8";
        if (r.endsWith(".svg")) return "image/svg+xml";
        if (r.endsWith(".png")) return "image/png";
        if (r.endsWith(".jpg") || r.endsWith(".jpeg")) return "image/jpeg";
        if (r.endsWith(".webp")) return "image/webp";
        if (r.endsWith(".gif")) return "image/gif";
        if (r.endsWith(".woff2")) return "font/woff2";
        if (r.endsWith(".woff")) return "font/woff";
        if (r.endsWith(".ttf")) return "font/ttf";
        if (r.endsWith(".mp4")) return "video/mp4";
        if (r.endsWith(".webm")) return "video/webm";
        if (r.endsWith(".mp3")) return "audio/mpeg";
        return "application/octet-stream";
    }

    private static JSONObject parseJson(byte[] body) {
        try { return new JSONObject(new String(body, "UTF-8")); } catch (Throwable e) { return new JSONObject(); }
    }

    private static Map<String, String> parseQuery(String q) {
        Map<String, String> m = new HashMap<String, String>();
        if (q == null || q.isEmpty()) return m;
        String[] arr = q.split("&");
        for (String kv : arr) {
            int i = kv.indexOf('=');
            try {
                if (i >= 0) m.put(URLDecoder.decode(kv.substring(0, i), "UTF-8"), URLDecoder.decode(kv.substring(i + 1), "UTF-8"));
                else m.put(URLDecoder.decode(kv, "UTF-8"), "");
            } catch (Throwable ignore) {}
        }
        return m;
    }

    // ------------------------------------------------------------------ API router

    private static void routeApi(String method, String path, String query, Map<String, String> headers, byte[] body, OutputStream out) throws IOException {
        try {
            if ("/api/device/status".equals(path)) {
                JSONObject o = new JSONObject();
                try {
                    String r = (app != null) ? SilongAgentBridge.deviceAction(app, "{\"action\":\"status\"}") : "{}";
                    o = new JSONObject(r);
                } catch (Throwable e) { o.put("ok", false); o.put("error", String.valueOf(e.getMessage())); }
                sendJson(out, 200, o);
                return;
            }
            if ("/api/device/action".equals(path)) {
                if (!"POST".equals(method)) { sendError(out, 405, "请使用 POST"); return; }
                String js = "";
                try { js = new String(body, "UTF-8").trim(); } catch (Throwable ignore) {}
                if (js.isEmpty()) js = "{\"action\":\"status\"}";
                JSONObject o = new JSONObject();
                try {
                    String r = (app != null) ? SilongAgentBridge.deviceAction(app, js) : "{\"ok\":false,\"error\":\"本机服务未就绪\"}";
                    o = new JSONObject(r);
                } catch (Throwable e) { o.put("ok", false); o.put("error", String.valueOf(e.getMessage())); }
                sendJson(out, 200, o);
                return;
            }
            if ("/api/status".equals(path)) {
                JSONObject o = statusJson();
                sendJson(out, 200, o);
                return;
            }
            if ("/api/models".equals(path)) {
                sendJson(out, 200, modelsJson());
                return;
            }
            if ("/api/models/load".equals(path)) {
                JSONObject j = parseJson(body);
                String id = j.optString("id", "");
                String pathIn = j.optString("path", "");
                int ctx = clamp(j.optInt("ctx", prefs().getInt("ctx", 4096)), 1024, 8192);
                int threads = clamp(j.optInt("threads", prefs().getInt("threads", defaultThreads())), 1, 8);
                File f = resolveModel(pathIn, id);
                if (f == null) { sendError(out, 404, "模型文件未找到"); return; }
                boolean ok;
                synchronized (GEN_LOCK) { ok = loadModel(f, ctx, threads); }
                JSONObject r = new JSONObject();
                r.put("ok", ok);
                r.put("id", loadedId);
                if (!ok) r.put("error", (storageReady() ? "加载失败：请确认是有效的 GGUF 模型，且内存充足" : "加载失败：读取设备存储需要「所有文件访问权限」，或内存不足"));
                sendJson(out, 200, r);
                return;
            }
            if ("/api/models/unload".equals(path)) {
                synchronized (GEN_LOCK) {
                    try { llm().cancel(); llm().free(); } catch (Throwable ignore) {}
                    loadedId = "";
                    loadedPath = "";
                    loadError = "";
                    prefs().edit().remove("active_id").remove("active_path").apply();
                }
                log("model unloaded");
                JSONObject r = new JSONObject(); r.put("ok", true);
                sendJson(out, 200, r);
                return;
            }
            if ("/api/models/delete".equals(path)) {
                JSONObject j = parseJson(body);
                String id = j.optString("id", "");
                File d = LocalModelStore.llmDir(app);
                File f = LocalModelStore.findById(d, id);
                boolean ok = false;
                if (f != null) {
                    if (id.equals(loadedId)) {
                        synchronized (GEN_LOCK) { try { llm().free(); } catch (Throwable ignore) {} loadedId = ""; loadedPath = ""; prefs().edit().remove("active_id").remove("active_path").apply(); }
                    }
                    ok = LocalModelStore.delete(f);
                    log("delete model " + id + " -> " + ok);
                }
                JSONObject r = new JSONObject(); r.put("ok", ok);
                sendJson(out, 200, r);
                return;
            }
            if ("/api/models/scan".equals(path)) {
                synchronized (EXT_CACHE) { EXT_CACHE.clear(); }
                sendJson(out, 200, modelsJson());
                return;
            }
            if ("/api/hub/search".equals(path) || "/api/hub/files".equals(path)) {
                Map<String, String> qm = parseQuery(query);
                JSONObject j = parseJson(body);
                String q = qm.containsKey("q") ? qm.get("q") : j.optString("q", "");
                boolean mirror = "1".equals(qm.get("mirror")) || j.optBoolean("mirror", true);
                String base = mirror ? ModelHub.BASE_MIRROR : ModelHub.BASE_HF;
                JSONObject r = new JSONObject();
                if ("/api/hub/search".equals(path)) {
                    List<ModelHub.Hit> hits = ModelHub.search(q, base);
                    JSONArray arr = new JSONArray();
                    if (hits != null) {
                        for (ModelHub.Hit h : hits) {
                            JSONObject x = new JSONObject();
                            x.put("id", h.id == null ? "" : h.id);
                            x.put("downloads", h.downloads);
                            arr.put(x);
                        }
                    }
                    r.put("ok", true); r.put("results", arr);
                } else {
                    String repo = qm.containsKey("repo") ? qm.get("repo") : j.optString("repo", "");
                    List<String> files = ModelHub.listGguf(repo, base);
                    JSONArray arr = new JSONArray();
                    if (files != null) {
                        for (String f : files) {
                            if (f == null) continue;
                            String bn = new File(f).getName().toLowerCase(Locale.US);
                            if (bn.matches(".*-\\d{5}-of-\\d{5}\\.gguf$") || bn.contains("mmproj")) continue;
                            JSONObject x = new JSONObject();
                            x.put("file", f);
                            x.put("url", ModelHub.url(base, repo, f));
                            arr.put(x);
                        }
                    }
                    r.put("ok", true); r.put("repo", repo); r.put("files", arr);
                }
                sendJson(out, 200, r);
                return;
            }
            if ("/api/models/download".equals(path)) {
                JSONObject j = parseJson(body);
                String repo = j.optString("repo", "").trim();
                String file = j.optString("file", "").trim();
                String directUrl = j.optString("url", "").trim();
                String kind = j.optString("kind", "llm").trim().toLowerCase(Locale.US);
                String subdir = j.optString("subdir", "").trim();
                boolean mirror = j.optBoolean("mirror", true);
                if (directUrl.isEmpty() && (repo.isEmpty() || file.isEmpty())) {
                    sendError(out, 400, "缺少 repo / file 或直接下载链接 url");
                    return;
                }
                if (!directUrl.isEmpty() && !(directUrl.startsWith("https://") || directUrl.startsWith("http://"))) {
                    sendError(out, 400, "下载链接格式不正确");
                    return;
                }
                if (!subdir.isEmpty() && !safeSubdir(subdir)) {
                    sendError(out, 400, "subdir 路径不合法（只允许单层/多层普通目录名，禁止 .. 与绝对路径）");
                    return;
                }
                DownloadTask task = startDownload(repo, file, mirror, directUrl, kind, subdir);
                JSONObject r = new JSONObject();
                r.put("ok", true); r.put("id", task.id);
                sendJson(out, 200, r);
                return;
            }
            if ("/api/models/download/status".equals(path)) {
                Map<String, String> qm = parseQuery(query);
                DownloadTask t = TASKS.get(qm.get("id"));
                if (t == null) { sendError(out, 404, "任务不存在"); return; }
                sendJson(out, 200, t.toJson());
                return;
            }
            if ("/api/models/download/cancel".equals(path)) {
                String id = parseJson(body).optString("id", "");
                DownloadTask t = TASKS.get(id);
                if (t != null) {
                    t.cancel[0] = true; t.status = "cancelling";
                    if (t.engineId != null && !t.engineId.isEmpty()) { try { SilongDownloadEngine.remove(t.engineId); } catch (Throwable ignore) {} }
                    log("cancel download " + t.file);
                }
                JSONObject r = new JSONObject(); r.put("ok", t != null);
                sendJson(out, 200, r);
                return;
            }
            if ("/api/mm/models".equals(path)) {
                JSONObject r = new JSONObject();
                r.put("ok", true);
                r.put("tts", mmListKind("tts"));
                r.put("image", mmListKind("image"));
                r.put("video", mmListKind("video"));
                sendJson(out, 200, r);
                return;
            }
            if ("/api/mm/infer".equals(path)) {
                JSONObject j = parseJson(body);
                JSONObject r = new JSONObject();
                r.put("ok", false);
                r.put("error", "安装包未内置扩散推理内核；已选模型「" + j.optString("model", "") + "」文件已就绪，可安装 stable-diffusion.cpp / Wan / LTX 运行器执行，或回退内置生成引擎。");
                sendJson(out, 200, r);
                return;
            }
            if ("/api/chat".equals(path) || "/v1/chat/completions".equals(path)) {
                handleChat(path, parseJson(body), out);
                return;
            }
            if ("/v1/models".equals(path)) {
                JSONArray arr = new JSONArray();
                if (llm != null && llm.isLoaded() && !loadedId.isEmpty()) {
                    JSONObject m = new JSONObject();
                    m.put("id", loadedId);
                    m.put("object", "model");
                    arr.put(m);
                }
                JSONObject r = new JSONObject(); r.put("object", "list"); r.put("data", arr);
                sendJson(out, 200, r);
                return;
            }
            if ("/api/stop".equals(path)) {
                try { llm().cancel(); } catch (Throwable ignore) {}
                JSONObject r = new JSONObject(); r.put("ok", true);
                sendJson(out, 200, r);
                return;
            }
            if ("/api/exec".equals(path)) {
                String cmd = parseJson(body).optString("cmd", "").trim();
                JSONObject r = exec(cmd);
                log("exec: " + cmd);
                sendJson(out, 200, r);
                return;
            }
            if ("/api/logs".equals(path)) {
                JSONArray arr = new JSONArray();
                synchronized (LOG_LOCK) {
                    for (int i = Math.max(0, LOGS.size() - 200); i < LOGS.size(); i++) arr.put(LOGS.get(i));
                }
                JSONObject r = new JSONObject(); r.put("ok", true); r.put("logs", arr);
                sendJson(out, 200, r);
                return;
            }
            if ("/api/config".equals(path)) {
                SharedPreferences ap = app.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
                if ("POST".equals(method)) {
                    JSONObject j = parseJson(body);
                    SharedPreferences.Editor e = prefs().edit();
                    if (j.has("api_base")) e.putString("api_base", j.optString("api_base", ""));
                    if (j.has("api_key")) e.putString("api_key", j.optString("api_key", ""));
                    if (j.has("api_model")) e.putString("api_model", j.optString("api_model", ""));
                    if (j.has("ctx")) e.putInt("ctx", clamp(j.optInt("ctx", 1024), 1024, 8192));
                    if (j.has("threads")) e.putInt("threads", clamp(j.optInt("threads", 4), 1, 8));
                    if (j.has("max_tokens")) e.putInt("max_tokens", clamp(j.optInt("max_tokens", 0), 0, 8192));
                    e.putBoolean("cfg_v13", true).putBoolean("cfg_v15", true).apply();
                    SharedPreferences.Editor ae = ap.edit();
                    if (j.has("gpu")) ae.putInt("slx_llm_gpu", Math.max(-1, Math.min(999, j.optInt("gpu", -1))));
                    if (j.has("batch")) ae.putInt("slx_llm_batch", Math.max(32, Math.min(2048, j.optInt("batch", 256))));
                    if (j.has("kv")) {
                        String kv = j.optString("kv", "f16").toLowerCase(Locale.ROOT);
                        if (!("stable".equals(kv) || "q8_0".equals(kv) || "f16".equals(kv))) kv = "f16";
                        ae.putString("slx_llm_kv", kv);
                    }
                    if (j.has("flash_attn")) ae.putBoolean("slx_llm_flash", j.optBoolean("flash_attn", false));
                    if (j.has("cache_k")) ae.putString("slx_llm_cache_k", j.optString("cache_k", "f16"));
                    if (j.has("cache_v")) ae.putString("slx_llm_cache_v", j.optString("cache_v", "f16"));
                    ae.apply();
                }
                JSONObject r = new JSONObject();
                SharedPreferences p = prefs();
                r.put("ok", true);
                r.put("api_base", p.getString("api_base", ""));
                r.put("api_key", p.getString("api_key", ""));
                r.put("api_model", p.getString("api_model", ""));
                r.put("ctx", clamp(p.getInt("ctx", 1024), 1024, 8192));
                r.put("threads", clamp(p.getInt("threads", 4), 1, 8));
                r.put("max_tokens", clamp(p.getInt("max_tokens", 0), 0, 8192));
                r.put("gpu", ap.getInt("slx_llm_gpu", -1));
                r.put("batch", ap.getInt("slx_llm_batch", 256));
                r.put("kv", ap.getString("slx_llm_kv", "f16"));
                r.put("flash_attn", ap.getBoolean("slx_llm_flash", false));
                r.put("cache_k", ap.getString("slx_llm_cache_k", "f16"));
                r.put("cache_v", ap.getString("slx_llm_cache_v", "f16"));
                sendJson(out, 200, r);
                return;
            }
            if ("/api/fetch".equals(path)) {
                JSONObject j = parseJson(body);
                String url = j.optString("url", "");
                if (url.isEmpty()) {
                    Map<String, String> qm = parseQuery(query);
                    url = qm.containsKey("url") ? qm.get("url") : "";
                }
                sendJson(out, 200, fetchUrl(url));
                return;
            }
            if ("/api/search".equals(path)) {
                String q = parseJson(body).optString("q", "");
                if (q.isEmpty()) {
                    Map<String, String> qm = parseQuery(query);
                    q = qm.containsKey("q") ? qm.get("q") : "";
                }
                sendJson(out, 200, webSearch(q));
                return;
            }
            if ("/api/proxy".equals(path)) {
                Map<String, String> qm = parseQuery(query);
                String url = qm.get("url");
                if (url == null || url.isEmpty()) { sendText(out, 400, "missing url"); return; }
                proxyStream(url, out);
                return;
            }
            sendError(out, 404, "unknown api: " + path);
        } catch (Throwable e) {
            log("api error " + path + ": " + e);
            try { sendError(out, 500, "服务端错误：" + e); } catch (Throwable ignore) {}
        }
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    public static String statusJsonText() {
        try { return statusJson().toString(); } catch (Throwable e) { return "{\"error\":\"status unavailable\"}"; }
    }

    private static JSONObject statusJson() throws Exception {
        JSONObject o = new JSONObject();
        o.put("ok", true);
        o.put("app", "HakuGen Tavern");
        o.put("version", VERSION);
        o.put("webVersion", WEB_VERSION);
        o.put("bridge", "native");
        o.put("env", "terminal");
        o.put("engine", "libsilongllama");
        o.put("nativeSpeed", true);
        o.put("port", port);
        o.put("startedAt", startedAt);
        o.put("loaded", llm != null && llm.isLoaded());
        o.put("model", loadedId);
        o.put("modelPath", loadedPath);
        o.put("loading", loading);
        o.put("loadingId", loadingId);
        o.put("loadError", loadError);
        o.put("lastModel", prefs().getString("active_id", ""));
        o.put("local", true);
        SharedPreferences p = prefs();
        o.put("apiConfigured", !p.getString("api_base", "").isEmpty());
        o.put("ctx", clamp(p.getInt("ctx", 4096), 1024, 8192));
        o.put("threads", clamp(p.getInt("threads", 6), 1, 8));
        return o;
    }

    private static boolean storageReady() {
        try {
            if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
            if (app != null) return app.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED;
            return false;
        } catch (Throwable e) { return false; }
    }

    private static boolean looksLikeModelFile(File f) {
        if (f == null || !f.isFile()) return false;
        String name = f.getName();
        String low = name.toLowerCase(Locale.US);
        if (!low.endsWith(".gguf")) return false;
        if (low.endsWith(".part") || low.matches(".*-\\d{5}-of-\\d{5}\\.gguf$") || low.contains("mmproj")) return false;
        long len = f.length();
        return len > 1024L * 1024L;
    }

    private static void collectGgufDeep(File dir, List<File> out, java.util.HashSet<String> seen, int depth, int maxDepth) {
        if (dir == null || depth > maxDepth || out.size() > 60) return;
        File[] arr;
        try { arr = dir.listFiles(); } catch (Throwable e) { return; }
        if (arr == null) return;
        for (File f : arr) {
            if (f == null || out.size() > 60) continue;
            try {
                if (f.isDirectory()) {
                    if (depth >= maxDepth) continue;
                    String dn = f.getName();
                    if (dn.startsWith(".") || "Android".equals(dn) || "obb".equals(dn) || "DCIM".equals(dn) || "Pictures".equals(dn) || "Music".equals(dn) || "Movies".equals(dn) || "WhatsApp".equals(dn) || "Telegram".equals(dn)) continue;
                    collectGgufDeep(f, out, seen, depth + 1, maxDepth);
                } else if (looksLikeModelFile(f)) {
                    String cp = f.getCanonicalPath();
                    if (seen.add(cp)) out.add(f);
                }
            } catch (Throwable ignore) {}
        }
    }

    private static List<File> scanExternalModels(Context ctx) {
        List<File> out = new ArrayList<File>();
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        // 不再等待「所有文件访问权限」弹窗：应用目录和可读的公共目录都直接扫描
        try {
            File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            collectGgufDeep(dl, out, seen, 0, 3);
            File docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS);
            collectGgufDeep(docs, out, seen, 0, 2);
            File root = Environment.getExternalStorageDirectory();
            if (root != null) {
                // 常见模型目录优先扫描，避免用户把模型放在 Download/Models、models、LLM 里扫不到
                String[] hot = new String[]{"models", "Models", "LLM", "llm", "gguf", "GGUF", "Download/models", "Download/Models", "Download/LLM", "Download/gguf", "HakuGen/models"};
                for (String h : hot) {
                    try { collectGgufDeep(new File(root, h), out, seen, 0, 4); } catch (Throwable ignore) {}
                }
                File[] top;
                try { top = root.listFiles(); } catch (Throwable e) { top = null; }
                if (top != null) {
                    for (File f : top) {
                        if (f == null) continue;
                        try {
                            if (f.isFile() && looksLikeModelFile(f)) {
                                String cp = f.getCanonicalPath();
                                if (seen.add(cp)) out.add(f);
                            } else if (f.isDirectory()) {
                                String dn = f.getName().toLowerCase(Locale.US);
                                if (!dn.startsWith(".") && !"android".equals(dn) && (dn.contains("model") || dn.contains("llm") || dn.contains("hugg") || dn.contains("gguf") || dn.contains("下载") || dn.contains("models"))) {
                                    collectGgufDeep(f, out, seen, 0, 3);
                                }
                            }
                        } catch (Throwable ignore) {}
                    }
                }
            }
        } catch (Throwable ignore) {}
        try {
            File ext = ctx != null && ctx.getExternalFilesDir(null) != null ? new File(ctx.getExternalFilesDir(null), "models") : null;
            collectGgufDeep(ext, out, seen, 0, 4);
        } catch (Throwable ignore) {}
        try {
            if (ctx != null) collectGgufDeep(new File(ctx.getFilesDir(), "models"), out, seen, 0, 4);
        } catch (Throwable ignore) {}
        return out;
    }

    private static File resolveModel(String path, String id) {
        try {
            File d = LocalModelStore.llmDir(app);
            String root = d.getCanonicalPath();
            File f = null;
            if (path != null && !path.isEmpty()) {
                File cand = new File(path);
                if (cand.isFile() && cand.getCanonicalPath().startsWith(root)) f = cand;
            }
            if (f == null && id != null && !id.isEmpty()) f = LocalModelStore.findById(d, id);
            return f;
        } catch (Throwable e) { return null; }
    }

    private static boolean isListedModel(File cand) {
        try {
            String p = cand.getCanonicalPath();
            JSONArray arr = collectModels();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m != null && p.equals(m.optString("path", ""))) return true;
            }
        } catch (Throwable ignore) {}
        return false;
    }

    private static JSONObject modelsJson() throws Exception {
        JSONObject o = new JSONObject();
        o.put("ok", true);
        o.put("loaded", llm != null && llm.isLoaded());
        o.put("loadedId", loadedId);
        o.put("loading", loading);
        o.put("loadingId", loadingId);
        o.put("loadError", loadError);
        o.put("activeId", prefs().getString("active_id", ""));
        o.put("dir", LocalModelStore.llmDir(app).getAbsolutePath());
        boolean sok = storageReady();
        o.put("storageOk", true);
        o.put("storageGranted", sok);
        o.put("storageHint", "");
        o.put("models", collectModels());
        return o;
    }

    private static JSONArray collectModels() throws Exception {
        // 只列应用自己的模型目录：不再扫描手机公共目录，用户通过「导入 GGUF」或下载添加。
        JSONArray internal = LocalModelStore.list(app, LocalModelStore.llmDir(app));
        return internal == null ? new JSONArray() : internal;
    }

    // ------------------------------------------------------------------ upload (local TTS model)

    private static final String[] TTS_EXT = {".onnx", ".txt", ".json", ".fst", ".utf8", ".bin", ".model", ".zip"};

    private static boolean ttsFileNameOk(String n) {
        String l = n.toLowerCase(Locale.US);
        for (String e : TTS_EXT) if (l.endsWith(e)) return true;
        return false;
    }

    private static void handleTtsUpload(InputStream in, OutputStream out, String query, Map<String, String> headers) throws IOException {
        File tmpZip = null;
        try {
            Map<String, String> qm = parseQuery(query);
            String name = qm.containsKey("name") ? qm.get("name") : "model.onnx";
            name = new File(name).getName().replaceAll("[\\\\/:*?\"<>|]", "_");
            boolean isZip = "1".equals(qm.get("zip")) || name.toLowerCase(Locale.US).endsWith(".zip");
            long contentLength = 0;
            try { contentLength = Long.parseLong(headers.get("content-length")); } catch (Throwable ignore) {}
            if (isZip) {
                if (contentLength > 420L * 1024 * 1024) { sendError(out, 413, "压缩包过大"); return; }
                File cache = app.getCacheDir();
                if (cache == null) cache = app.getFilesDir();
                tmpZip = new File(cache, "tts_upload_" + System.currentTimeMillis() + ".zip");
                long total = streamToFile(in, tmpZip, contentLength);
                if (!tmpZip.exists() || tmpZip.length() < 22) { sendError(out, 400, "压缩包为空或上传中断"); return; }
                File ttsRoot = kindDir("tts");
                File target = new File(ttsRoot, "vits-zh-ll");
                if (!target.exists()) target.mkdirs();
                File work = new File(cache, "tts_unzip_" + System.currentTimeMillis());
                if (!work.exists()) work.mkdirs();
                int files = unzipTo(tmpZip, work);
                if (files <= 0) { deleteTree(work); sendError(out, 400, "压缩包内没有可用文件"); return; }
                File model = findFile(work, "model.onnx", 0);
                File srcRoot = model != null ? model.getParentFile() : work;
                int copied = copyTree(srcRoot, target);
                deleteTree(work);
                log("tts zip uploaded " + name + " (" + total + " bytes, " + copied + " files)");
                JSONObject r = new JSONObject();
                r.put("ok", true);
                r.put("zip", true);
                r.put("files", copied);
                r.put("size", total);
                r.put("dir", target.getAbsolutePath());
                sendJson(out, 200, r);
                return;
            }
            if (!ttsFileNameOk(name)) { sendError(out, 400, "不支持的文件类型：" + name); return; }
            String subdir = qm.containsKey("subdir") ? qm.get("subdir") : "vits-zh-ll";
            if (subdir == null) subdir = "vits-zh-ll";
            subdir = subdir.replace("\\", "/");
            while (subdir.startsWith("/")) subdir = subdir.substring(1);
            if (!subdir.startsWith("vits-zh-ll") || !safeSubdir(subdir)) { sendError(out, 400, "非法的模型目录"); return; }
            if (contentLength > 520L * 1024 * 1024) { sendError(out, 413, "文件过大"); return; }
            File dir = new File(kindDir("tts"), subdir);
            if (!dir.exists()) dir.mkdirs();
            File target = new File(dir, name);
            File part = new File(target.getAbsolutePath() + ".part");
            long total = streamToFile(in, part, contentLength);
            if (total <= 0) { part.delete(); sendError(out, 400, "上传内容为空"); return; }
            if (!part.renameTo(target)) {
                try { copyFile(part, target); part.delete(); } catch (Throwable e) { part.delete(); sendError(out, 500, "无法保存文件：" + name); return; }
            }
            log("tts file uploaded " + subdir + "/" + name + " (" + total + " bytes)");
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("name", name);
            r.put("subdir", subdir);
            r.put("size", total);
            r.put("dir", dir.getAbsolutePath());
            sendJson(out, 200, r);
        } catch (Throwable e) {
            try { sendError(out, 500, "上传失败：" + e); } catch (Throwable ignore) {}
        } finally {
            if (tmpZip != null && tmpZip.exists()) tmpZip.delete();
        }
    }

    private static long streamToFile(InputStream in, File target, long contentLength) throws IOException {
        FileOutputStream fos = new FileOutputStream(target);
        byte[] buf = new byte[65536];
        long total = 0;
        try {
            if (contentLength > 0) {
                long left = contentLength;
                while (left > 0) {
                    int r = in.read(buf, 0, (int) Math.min(buf.length, left));
                    if (r < 0) break;
                    fos.write(buf, 0, r);
                    left -= r; total += r;
                }
            } else {
                int r;
                while ((r = in.read(buf)) > 0) { fos.write(buf, 0, r); total += r; }
            }
            fos.flush();
        } finally { try { fos.close(); } catch (Throwable ignore) {} }
        return total;
    }

    private static int unzipTo(File zip, File dir) throws IOException {
        int count = 0;
        long total = 0;
        ZipInputStream zis = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip)));
        try {
            ZipEntry e;
            byte[] buf = new byte[65536];
            while ((e = zis.getNextEntry()) != null) {
                String n = e.getName() == null ? "" : e.getName().replace("\\", "/");
                if (n.isEmpty() || e.isDirectory()) continue;
                if (n.startsWith("/") || n.contains("../") || n.startsWith("..") || n.contains(":")) continue;
                if (++count > 600) throw new IOException("压缩包文件过多");
                File f = new File(dir, n);
                String cp = dir.getCanonicalPath();
                if (!f.getCanonicalPath().startsWith(cp + File.separator)) continue;
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream fos = new FileOutputStream(f);
                try {
                    int r;
                    while ((r = zis.read(buf)) > 0) {
                        total += r;
                        if (total > 520L * 1024 * 1024) throw new IOException("压缩包解压后过大");
                        fos.write(buf, 0, r);
                    }
                    fos.flush();
                } finally { try { fos.close(); } catch (Throwable ignore) {} }
                zis.closeEntry();
            }
        } finally { try { zis.close(); } catch (Throwable ignore) {} }
        return count;
    }

    private static File findFile(File dir, String name, int depth) {
        if (dir == null || depth > 4) return null;
        File direct = new File(dir, name);
        if (direct.isFile()) return direct;
        File[] kids = dir.listFiles();
        if (kids == null) return null;
        for (File k : kids) {
            if (k.isDirectory()) {
                File r = findFile(k, name, depth + 1);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static int copyTree(File src, File dst) throws IOException {
        int n = 0;
        if (src.isFile()) {
            if (!dst.exists()) { File p = dst.getParentFile(); if (p != null && !p.exists()) p.mkdirs(); }
            copyFile(src, dst);
            return 1;
        }
        File[] kids = src.listFiles();
        if (kids == null) return 0;
        if (!dst.exists()) dst.mkdirs();
        for (File k : kids) {
            if (k.isDirectory()) n += copyTree(k, new File(dst, k.getName()));
            else {
                copyFile(k, new File(dst, k.getName()));
                n++;
            }
        }
        return n;
    }

    private static void copyFile(File src, File dst) throws IOException {
        FileInputStream fis = new FileInputStream(src);
        FileOutputStream fos = new FileOutputStream(dst);
        try {
            byte[] buf = new byte[65536];
            int r;
            while ((r = fis.read(buf)) > 0) fos.write(buf, 0, r);
            fos.flush();
        } finally {
            try { fis.close(); } catch (Throwable ignore) {}
            try { fos.close(); } catch (Throwable ignore) {}
        }
    }

    private static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteTree(k);
        }
        f.delete();
    }

    // ------------------------------------------------------------------ upload

    private static void handleUpload(InputStream in, OutputStream out, String query, Map<String, String> headers) throws IOException {
        try {
            Map<String, String> qm = parseQuery(query);
            String name = qm.containsKey("name") ? qm.get("name") : "model.gguf";
            name = new File(name).getName().replaceAll("[\\\\/:*?\"<>|]", "_");
            if (!name.toLowerCase(Locale.US).endsWith(".gguf")) name = name + ".gguf";
            File dir = LocalModelStore.llmDir(app);
            if (!dir.exists()) dir.mkdirs();
            File target = new File(dir, name);
            int seq = 1;
            while (target.exists()) {
                target = new File(dir, name.substring(0, name.length() - 5) + "-" + seq + ".gguf");
                seq++;
            }
            File part = new File(target.getAbsolutePath() + ".part");
            long contentLength = 0;
            try { contentLength = Long.parseLong(headers.get("content-length")); } catch (Throwable ignore) {}
            FileOutputStream fos = new FileOutputStream(part);
            byte[] buf = new byte[65536];
            long total = 0;
            if (contentLength > 0) {
                long left = contentLength;
                while (left > 0) {
                    int r = in.read(buf, 0, (int) Math.min(buf.length, left));
                    if (r < 0) break;
                    fos.write(buf, 0, r);
                    left -= r;
                    total += r;
                }
            } else {
                int r;
                while ((r = in.read(buf)) > 0) { fos.write(buf, 0, r); total += r; }
            }
            fos.flush();
            fos.close();
            if (!part.renameTo(target)) {
                part.delete();
                sendError(out, 500, "无法保存模型文件");
                return;
            }
            log("uploaded model " + target.getName() + " (" + total + " bytes)");
            JSONObject r = new JSONObject();
            r.put("ok", true);
            r.put("name", target.getName());
            r.put("size", total);
            sendJson(out, 200, r);
        } catch (Throwable e) {
            try { sendError(out, 500, "上传失败：" + e); } catch (Throwable ignore) {}
        }
    }

    // ------------------------------------------------------------------ chat

    /**
     * Strip model reasoning blocks (<think>...</think>) and special tokens so the UI only shows final text.
     * While streaming, an unclosed think block hides everything after the opening tag.
     */
    static String cleanVisible(String raw, boolean streaming) {
        if (raw == null) return "";
        String s = raw.replace("\r\n", "\n").replace('\r', '\n');
        s = P_THINK_BLOCK.matcher(s).replaceAll("");
        s = P_OPEN_THINK.matcher(s).replaceAll("");
        s = P_SPECIAL_TOKEN.matcher(s).replaceAll("");
        s = P_STRAY_THINK_TAG.matcher(s).replaceAll("");
        if (streaming) {
            int lt = s.lastIndexOf('<');
            if (lt >= 0 && s.indexOf('>', lt) < 0) {
                String tail = s.substring(lt);
                if (tail.length() <= 28 && tail.indexOf('\n') < 0) {
                    String tl = tail.toLowerCase(Locale.US);
                    if (tl.length() > 1 && (Character.isLetter(tl.charAt(1)) || tl.charAt(1) == '/' || tl.charAt(1) == '|')) {
                        s = s.substring(0, lt);
                    }
                }
            }
        }
        return s.trim();
    }

    private static int estimateTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        int cjk = 0, other = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= 0x3400 && c <= 0x9fff) || (c >= 0xf900 && c <= 0xfaff) || (c >= 0x3000 && c <= 0x303f) || (c >= 0xff00 && c <= 0xffef)) cjk++;
            else other++;
        }
        return (int) Math.ceil(cjk * 1.05 + other * 0.32) + 2;
    }

    private static String cutByTokens(String text, int maxTok, boolean keepHead) {
        if (text == null) return "";
        if (maxTok <= 0) return "";
        if (estimateTokens(text) <= maxTok) return text;
        int lo = 0, hi = text.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            String part = keepHead ? text.substring(0, mid) : text.substring(text.length() - mid);
            if (estimateTokens(part) <= maxTok) lo = mid; else hi = mid - 1;
        }
        String part = keepHead ? text.substring(0, lo) : text.substring(text.length() - lo);
        return part.trim();
    }

    private static String sanitizeConvField(String s) {
        if (s == null) return "";
        return s.replace('\u001e', ' ').replace('\u001f', ' ').trim();
    }

    private static void handleChat(String path, JSONObject req, OutputStream out) throws IOException {
        boolean stream = req.optBoolean("stream", "/api/chat".equals(path));
        JSONArray messages = req.optJSONArray("messages");
        if (messages == null) messages = new JSONArray();
        ArrayList<String> sys = new ArrayList<String>();
        ArrayList<String[]> conv = new ArrayList<String[]>();
        int lastUserIdx = -1;
        for (int i = 0; i < messages.length(); i++) {
            JSONObject m = messages.optJSONObject(i);
            if (m == null) continue;
            if ("user".equals(m.optString("role", ""))) lastUserIdx = i;
        }
        String lastUser = "";
        for (int i = 0; i < messages.length(); i++) {
            JSONObject m = messages.optJSONObject(i);
            if (m == null) continue;
            String role = m.optString("role", "user");
            String content = extractText(m.opt("content"));
            if ("system".equals(role)) {
                sys.add(content);
            } else if ("user".equals(role)) {
                String c = sanitizeConvField(content);
                if (!c.isEmpty()) conv.add(new String[]{"user", c});
                if (i == lastUserIdx) lastUser = c;
            } else if ("assistant".equals(role)) {
                String c = sanitizeConvField(content);
                if (!c.isEmpty() && i < lastUserIdx) conv.add(new String[]{"assistant", c});
            }
        }
        if (lastUser.isEmpty()) {
            for (int i = conv.size() - 1; i >= 0; i--) {
                if ("user".equals(conv.get(i)[0])) { lastUser = conv.get(i)[1]; break; }
            }
        }
        if (lastUser.isEmpty()) {
            sendError(out, 400, "消息不能为空");
            return;
        }
        // 原生引擎保留 system 稳定不变，把多轮对话作为真正的 chat messages 送进模板。
        // 新原生库会复用上一轮 KV 前缀缓存，第二轮起几乎不用重新 prefill，回复速度接近 Tarkh。
        boolean wantThink = req.optBoolean("think", false) || req.optBoolean("thinking", false);
        int ctx = clamp(prefs().getInt("ctx", 1024), 1024, 8192);
        // 单次最大输出默认 0 = 自适应无上限：按本轮内容随机决定合理预算，避免固定短回复；
        // 用户显式设置 >0 时必须严格遵循，若当前上下文装不下则自动扩大上下文后重载模型，而不是偷偷截短。
        int rawMax = req.has("max_tokens") ? req.optInt("max_tokens", 0) : prefs().getInt("max_tokens", 0);
        boolean unlimited = rawMax <= 0;
        if (!unlimited) {
            int desiredCtx = clamp(Math.max(ctx, rawMax + 1024), 1024, 8192);
            if (desiredCtx > ctx && llm != null && llm.isLoaded() && loadedPath != null && !loadedPath.isEmpty()) {
                try {
                    File mf = new File(loadedPath);
                    if (mf.isFile()) {
                        int thForReload = clamp(prefs().getInt("threads", defaultThreads()), 1, 8);
                        log("max_tokens=" + rawMax + " needs larger context " + ctx + " -> " + desiredCtx + ", reloading model");
                        boolean reloaded;
                        synchronized (GEN_LOCK) { reloaded = loadModel(mf, desiredCtx, thForReload); }
                        if (reloaded) ctx = desiredCtx;
                    }
                } catch (Throwable e) { log("auto expand ctx failed: " + e); }
            }
        }
        // 10.8.5：上下文压缩比例由用户自定义（默认 90%，范围 50-98）；达到设定比例之前绝不提前裁剪历史；
        // 到设定比例才由前端压缩成摘要；只有用户手动勾选“主动遗忘”时才永久移除最早消息。
        int compressRatio = clamp(prefs().getInt("compress_ratio", 90), 50, 98);
        int compactTrigger = Math.max(64, (int) Math.floor(ctx * compressRatio / 100.0));
        int promptBudget = Math.max(96, compactTrigger);

        String systemBase = joinLines(sys).trim();
        if (systemBase.isEmpty()) {
            systemBase = "你正在进行沉浸式角色扮演，请始终使用简体中文，直接以当前角色身份自然回复用户。";
        }
        String rules = wantThink
            ? "\n\n直接以当前角色身份回复最后一条消息；不要复述用户原话，不要替用户行动，不要输出「用户：」「助手：」等标签。"
            : "\n\n直接以当前角色身份回复最后一条消息；不要复述用户原话，不要替用户行动，不要输出角色标签。只输出最终回复正文，不要输出任何思考过程、分析或 <think> 标签。\n/no_think";
        int rulesTok = estimateTokens(rules);
        int userTok = estimateTokens(lastUser);
        int maxUserTok = Math.max(48, promptBudget - rulesTok - 24);
        String lastUserSafe = cutByTokens(lastUser, maxUserTok, true);
        userTok = estimateTokens(lastUserSafe);
        int sysAllow = Math.max(24, promptBudget - rulesTok - userTok - 16);
        String system = cutByTokens(systemBase, sysAllow, true) + rules;
        int histBudget = Math.max(0, promptBudget - estimateTokens(system) - userTok - 12);
        ArrayList<String[]> selected = new ArrayList<String[]>();
        if (histBudget > 0) {
            int used = 0;
            int endIdx = conv.size() - 1;
            if (endIdx >= 0 && "user".equals(conv.get(endIdx)[0]) && lastUserSafe.equals(conv.get(endIdx)[1])) endIdx--;
            for (int i = endIdx; i >= 0 && selected.size() < 200; i--) {
                String role = conv.get(i)[0];
                String content = conv.get(i)[1];
                int t = estimateTokens(content) + 4;
                if (used + t > histBudget) break;
                selected.add(0, new String[]{role, content});
                used += t;
            }
        }
        StringBuilder blob = new StringBuilder("\u001eCHAT\u001e");
        for (String[] mm : selected) {
            blob.append(mm[0]).append('\u001f').append(mm[1]).append('\u001e');
        }
        String lastUserForModel = wantThink ? lastUserSafe : (lastUserSafe + "\n/no_think");
        blob.append("user").append('\u001f').append(lastUserForModel).append('\u001e');
        String user = blob.toString();
        int promptTokEst = estimateTokens(system) + estimateTokens(user) + 16;
        int maxTokens;
        int physicalOut = Math.max(32, ctx - promptTokEst - 24);
        if (unlimited) {
            // 自适应随机预算：相同问题每次点击回复长度也会自然变化，长文/代码/小说给更大预算。
            String probe = (lastUser == null ? "" : lastUser) + " " + systemBase;
            boolean longForm = probe.matches("(?s).*(写|续写|继续写|小说|故事|章节|代码|程序|完整|详细|展开|分析|论文|文章|方案|教程|设计|重构|翻译).*");
            int low = longForm ? 1024 : 384;
            int high = longForm ? 2048 : 1280;
            if (wantThink) { low = Math.min(2048, low + 256); high = 2048; }
            int cap = Math.min(2048, Math.max(64, physicalOut));
            int lo = Math.min(cap, Math.max(64, low));
            int hi = Math.min(cap, Math.max(lo, high));
            int pick = lo + RANDOM.nextInt(Math.max(1, hi - lo + 1));
            maxTokens = Math.max(48, Math.min(pick, physicalOut));
        } else {
            // 显式设置必须尊重用户：先按用户值，仅当上下文确实装不下时用物理剩余兜底。
            maxTokens = Math.max(16, Math.min(8192, rawMax));
            if (maxTokens > physicalOut) maxTokens = Math.max(32, physicalOut);
        }

        String reqApiBase = req.optString("api_base", "");
        String reqApiKey = req.optString("api_key", "");
        String reqApiModel = req.optString("api_model", "");
        boolean explicitApi = !reqApiBase.isEmpty();
        String apiBase = reqApiBase;
        String apiKey = reqApiKey;
        String apiModel = reqApiModel;
        if (apiBase.isEmpty()) {
            SharedPreferences p = prefs();
            apiBase = p.getString("api_base", "");
            apiKey = p.getString("api_key", "");
            apiModel = p.getString("api_model", apiModel);
        }
        final float temp = (float) Math.max(0.0, Math.min(2.0, req.optDouble("temperature", 0.7)));
        final float topP = (float) Math.max(0.05, Math.min(1.0, req.optDouble("top_p", 0.9)));
        final int threads = clamp(req.optInt("threads", prefs().getInt("threads", defaultThreads())), 1, 8);
        boolean hasLocal = llm != null && llm.isLoaded();
        boolean remoteReady = !apiBase.isEmpty() && (!apiKey.isEmpty() || isLocalEndpoint(apiBase));
        if ((explicitApi || !hasLocal) && remoteReady) {
            forwardRemote(apiBase, apiKey, apiModel, req, stream, out);
            return;
        }
        if (!hasLocal) {
            sendError(out, 503, "未连接模型：请在「模型与引擎」里下载或导入 GGUF 模型，然后点击加载。");
            return;
        }

        final LocalLlm local = llm();
        final CountDownLatch done = new CountDownLatch(1);
        final StringBuilder full = new StringBuilder();
        final StringBuilder rawAll = new StringBuilder();
        final boolean[] complex = new boolean[]{false};
        final String[] lastVis = new String[]{""};
        final boolean[] cancelledBox = new boolean[]{false};
        final boolean sse = stream;
        final OutputStream streamOut = out;
        final boolean[] headersSent = new boolean[]{false};
        final String[] err = new String[]{null};
        final int[] codeBox = new int[]{0};
        final int[] tokenCount = new int[]{0};

        synchronized (GEN_LOCK) {
            if (!local.isLoaded()) {
                sendError(out, 503, "本地模型尚未加载完成，请稍后再试。");
                return;
            }
            if (sse) {
                String h = "HTTP/1.1 200 OK\r\nContent-Type: text/event-stream; charset=utf-8\r\nCache-Control: no-store\r\nAccess-Control-Allow-Origin: *\r\nX-Accel-Buffering: no\r\nConnection: close\r\n\r\n";
                out.write(h.getBytes("UTF-8"));
                out.flush();
                headersSent[0] = true;
            }
            final long tChatStart = System.currentTimeMillis();
            log("chat start (model=" + loadedId + ", engine=libsilongllama-native, stream=" + sse + ", ctx=" + ctx + ", threads=" + threads + ", maxOut=" + maxTokens + ", keepMsgs=" + selected.size() + ", think=" + wantThink + ")");
            try {
                local.generate(system, user, maxTokens, temp, topP, threads, new LocalLlm.Callback() {
                    private void emit(String delta) {
                        if (delta == null || delta.isEmpty()) return;
                        full.append(delta);
                        if (!sse) return;
                        try {
                            String chunk = "data: {\"id\":\"chatcmpl-local\",\"object\":\"chat.completion.chunk\",\"created\":" + (System.currentTimeMillis() / 1000) + ",\"model\":" + JSONObject.quote(loadedId) + ",\"choices\":[{\"index\":0,\"delta\":{\"content\":" + JSONObject.quote(delta) + "},\"finish_reason\":null}]}\n\n";
                            streamOut.write(chunk.getBytes("UTF-8"));
                            streamOut.flush();
                        } catch (Throwable e) {
                            try { local.cancel(); } catch (Throwable ignore) {}
                        }
                    }
                    @Override public void onToken(String s) {
                        if (s == null || s.isEmpty()) return;
                        tokenCount[0]++;
                        rawAll.append(s);
                        // 快速路径：普通正文 token 不做正则扫描，逐 token 直接下发（和参考 HTML 一样快）
                        if (!complex[0]) {
                            String low = s.toLowerCase();
                            boolean needSlow = s.indexOf('|') >= 0 || low.contains("think") || low.contains("reason") || low.contains("analys") || s.equals("<") || s.equals("<｜");
                            if (!needSlow) {
                                emit(s);
                                return;
                            }
                            complex[0] = true;
                        }
                        String vis = cleanVisible(rawAll.toString(), true);
                        if (vis.length() > full.length() && vis.startsWith(full.toString())) {
                            String delta = vis.substring(full.length());
                            emit(delta);
                        }
                    }
                    @Override public void onError(String s) {
                        err[0] = s == null ? "生成失败" : s;
                        done.countDown();
                    }
                    @Override public void onDone(int code, boolean cancelled) {
                        codeBox[0] = code;
                        cancelledBox[0] = cancelled;
                        done.countDown();
                    }
                });
            } catch (Throwable e) {
                err[0] = String.valueOf(e);
                done.countDown();
            }
            try { done.await(15, TimeUnit.MINUTES); } catch (Throwable ignore) {}
            String rawText = rawAll.toString();
            String finalVis = stripEchoedVisible(cleanVisible(rawText, false), lastUser).replace("/no_think", "").trim();
            if (!cancelledBox[0] && finalVis.isEmpty() && err[0] == null) {
                err[0] = rawText.trim().length() > 0 ? "模型只输出了思考过程，没有给出正文。请重试，或在预设里适当调大「最大输出 tokens」。" : "本地模型没有返回内容，请重试。";
            }
            if (err[0] == null) {
                full.setLength(0);
                full.append(finalVis);
            }
            long elapsed = Math.max(1L, System.currentTimeMillis() - tChatStart);
            double tps = tokenCount[0] * 1000.0 / elapsed;
            log("chat done (" + full.length() + " visible chars, tokens=" + tokenCount[0] + ", raw " + rawText.length() + ", " + elapsed + "ms, " + String.format(Locale.US, "%.1f", tps) + " tok/s" + (cancelledBox[0] ? ", cancelled" : "") + ")");
        }

        if (sse) {
            try {
                if (err[0] != null && !cancelledBox[0]) {
                    out.write(("data: {\"error\":" + JSONObject.quote(err[0]) + "}\n\n").getBytes("UTF-8"));
                } else {
                    String fin = "data: {\"id\":\"chatcmpl-local\",\"object\":\"chat.completion.chunk\",\"choices\":[{\"index\":0,\"delta\":{},\"finish_reason\":\"stop\"}]}\n\ndata: [DONE]\n\n";
                    out.write(fin.getBytes("UTF-8"));
                }
                out.flush();
            } catch (Throwable ignore) {}
            return;
        }
        if (err[0] != null) {
            sendError(out, 500, err[0]);
            return;
        }
        try {
            JSONObject msg = new JSONObject();
            msg.put("role", "assistant");
            msg.put("content", full.toString());
            JSONObject choice = new JSONObject();
            choice.put("index", 0);
            choice.put("message", msg);
            choice.put("finish_reason", "stop");
            JSONArray choices = new JSONArray();
            choices.put(choice);
            JSONObject r = new JSONObject();
            r.put("id", "chatcmpl-local");
            r.put("object", "chat.completion");
            r.put("created", System.currentTimeMillis() / 1000);
            r.put("model", loadedId);
            r.put("choices", choices);
            if (err[0] != null) r.put("error", err[0]);
            sendJson(out, 200, r);
        } catch (Throwable e) {
            sendError(out, 500, String.valueOf(e));
        }
    }

    /** 清掉模型开头复读的「用户：」类标签和用户原话；只处理开头完整复读，不误伤正文 */
    private static String stripEchoedVisible(String text, String userText) {
        if (text == null) return "";
        String s = text.replaceFirst("^\\s+", "");
        for (int g = 0; g < 3; g++) {
            String t = s.replaceFirst("^(?:用户|user|玩家|对方|助手|assistant|AI|角色|回复)\\s*[:：]\\s*", "");
            if (t.equals(s)) break;
            s = t.replaceFirst("^\\s+", "");
        }
        String u = userText == null ? "" : userText.trim();
        if (u.length() >= 6) {
            String[] wrapped = new String[]{"「" + u + "」", "“" + u + "”", "\"" + u + "\"", "『" + u + "』"};
            for (String w : wrapped) {
                if (s.startsWith(w) && s.length() > w.length() + 1) {
                    s = s.substring(w.length()).replaceFirst("^[\\s\\n,，。.、!！?？:：;；~～—\\-]+", "");
                    break;
                }
            }
            if (s.startsWith(u) && s.length() > u.length() + 2) {
                s = s.substring(u.length()).replaceFirst("^[\\s\\n,，。.、!！?？:：;；~～—\\-]+", "");
            }
        }
        return s.replaceFirst("^(?:用户|user|玩家|对方|助手|assistant|AI|角色|回复)\\s*[:：]\\s*", "").trim();
    }

    private static String extractText(Object content) {
        if (content == null) return "";
        if (content instanceof String) return (String) content;
        if (content instanceof JSONArray) {
            StringBuilder b = new StringBuilder();
            JSONArray a = (JSONArray) content;
            for (int i = 0; i < a.length(); i++) {
                Object it = a.opt(i);
                if (it instanceof JSONObject) {
                    JSONObject o = (JSONObject) it;
                    if ("text".equals(o.optString("type", "")) || o.has("text")) {
                        if (b.length() > 0) b.append("\n");
                        b.append(o.optString("text", ""));
                    }
                } else if (it instanceof String) {
                    b.append((String) it);
                }
            }
            return b.toString();
        }
        return String.valueOf(content);
    }

    private static String joinLines(List<String> list) {
        StringBuilder b = new StringBuilder();
        for (String s : list) {
            if (s == null) continue;
            if (b.length() > 0) b.append("\n");
            b.append(s);
        }
        return b.toString();
    }

    private static boolean isLocalEndpoint(String base) {
        if (base == null) return false;
        String b = base.toLowerCase(Locale.US);
        return b.contains("127.0.0.1") || b.contains("localhost") || b.contains("10.0.2.2") || b.contains("0.0.0.0") || b.startsWith("http://192.168.") || b.startsWith("http://10.");
    }

    private static void forwardRemote(String base, String key, String model, JSONObject reqIn, boolean stream, OutputStream out) throws IOException {
        HttpURLConnection conn = null;
        try {
            String url = base.trim();
            while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
            if (!url.endsWith("/chat/completions")) url = url + "/chat/completions";
            JSONObject payload = new JSONObject();
            payload.put("model", model);
            payload.put("messages", reqIn.optJSONArray("messages") != null ? reqIn.optJSONArray("messages") : new JSONArray());
            payload.put("stream", stream);
            if (reqIn.has("temperature")) payload.put("temperature", reqIn.optDouble("temperature", 0.7));
            if (reqIn.has("top_p")) payload.put("top_p", reqIn.optDouble("top_p", 0.9));
            if (reqIn.has("max_tokens")) payload.put("max_tokens", reqIn.optInt("max_tokens", 1024));
            if (reqIn.has("top_k")) payload.put("top_k", reqIn.optInt("top_k", 40));
            if (reqIn.has("repeat_penalty")) payload.put("repeat_penalty", reqIn.optDouble("repeat_penalty", 1.1));
            if (reqIn.has("frequency_penalty")) payload.put("frequency_penalty", reqIn.optDouble("frequency_penalty", 0.0));
            if (reqIn.has("presence_penalty")) payload.put("presence_penalty", reqIn.optDouble("presence_penalty", 0.0));
            if (reqIn.has("min_p")) payload.put("min_p", reqIn.optDouble("min_p", 0.05));
            if (reqIn.has("seed")) payload.put("seed", reqIn.optLong("seed", -1));
            if (reqIn.has("stop")) payload.put("stop", reqIn.opt("stop"));
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(300000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            if (key != null && !key.isEmpty()) conn.setRequestProperty("Authorization", "Bearer " + key);
            conn.setRequestProperty("Accept", stream ? "text/event-stream, application/json" : "application/json");
            conn.setRequestProperty("User-Agent", "HakuGen-Tavern/" + VERSION);
            byte[] data = payload.toString().getBytes("UTF-8");
            conn.setFixedLengthStreamingMode(data.length);
            OutputStream os = conn.getOutputStream();
            os.write(data);
            os.flush();
            os.close();
            int code = conn.getResponseCode();
            String ct = conn.getContentType();
            if (ct == null) ct = stream ? "text/event-stream; charset=utf-8" : "application/json; charset=utf-8";
            InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (stream && code < 400) {
                String h = "HTTP/1.1 200 OK\r\nContent-Type: " + ct + "\r\nCache-Control: no-store\r\nAccess-Control-Allow-Origin: *\r\nX-Accel-Buffering: no\r\nConnection: close\r\n\r\n";
                out.write(h.getBytes("UTF-8"));
                out.flush();
                if (is != null) {
                    byte[] buf = new byte[4096];
                    int r;
                    while ((r = is.read(buf)) > 0) { out.write(buf, 0, r); out.flush(); }
                }
                return;
            }
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            if (is != null) {
                byte[] buf = new byte[8192];
                int r;
                while ((r = is.read(buf)) > 0 && b.size() < 8 * 1024 * 1024) b.write(buf, 0, r);
                is.close();
            }
            send(out, code, ct, b.toByteArray());
        } catch (Throwable e) {
            sendError(out, 502, "远程接口请求失败：" + e);
        } finally {
            try { if (conn != null) conn.disconnect(); } catch (Throwable ignore) {}
        }
    }

    // ------------------------------------------------------------------ exec

    private static JSONObject exec(String cmd) {
        JSONObject r = new JSONObject();
        try {
            if (cmd == null || cmd.trim().isEmpty()) {
                r.put("code", 1); r.put("out", ""); r.put("err", "empty cmd");
                return r;
            }
            final Process p = new ProcessBuilder(new String[]{"sh", "-c", cmd}).redirectErrorStream(true).start();
            final Thread watchdog = new Thread(new Runnable() {
                @Override public void run() {
                    try { Thread.sleep(30000L); p.destroy(); } catch (Throwable ignore) {}
                }
            });
            watchdog.setDaemon(true);
            watchdog.start();
            InputStream is = p.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) {
                if (b.size() < 400 * 1024) b.write(buf, 0, n);
            }
            is.close();
            int code = p.waitFor();
            watchdog.interrupt();
            r.put("code", code);
            r.put("out", b.toString("UTF-8"));
            r.put("err", "");
        } catch (Throwable e) {
            try { r.put("code", 1); r.put("out", ""); r.put("err", String.valueOf(e)); } catch (Throwable ignore) {}
        }
        return r;
    }

    // ------------------------------------------------------------------ fetch / search / proxy

    private static String cleanHtml(String html) {
        if (html == null) return "";
        String s = html.replaceAll("(?is)<(script|style|noscript|svg|canvas)[^>]*>.*?</\\1>", " ");
        s = s.replaceAll("(?is)<br\\s*/?>", "\n");
        s = s.replaceAll("(?is)</(p|div|li|h[1-6]|tr|section|article)>", "\n");
        s = s.replaceAll("(?s)<[^>]+>", " ");
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'");
        s = s.replaceAll("[ \\t\\x0B\\f\\r]+", " ");
        s = s.replaceAll(" *\\n *", "\n");
        s = s.replaceAll("\\n{3,}", "\n\n");
        return s.trim();
    }

    private static JSONObject fetchUrl(String url) {
        JSONObject r = new JSONObject();
        try {
            if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) {
                r.put("ok", false); r.put("error", "只支持 http/https 链接");
                return r;
            }
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(20000); c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36");
            c.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.6");
            c.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/json,text/plain;q=0.9,*/*;q=0.5");
            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            if (is != null) {
                byte[] buf = new byte[8192]; int n;
                while ((n = is.read(buf)) > 0 && b.size() < 2 * 1024 * 1024) b.write(buf, 0, n);
                is.close();
            }
            String html = b.toString("UTF-8");
            String title = "";
            Matcher tm = P_TITLE.matcher(html);
            if (tm.find()) title = cleanHtml(tm.group(1));
            r.put("ok", true);
            r.put("status", code);
            r.put("url", c.getURL().toString());
            r.put("title", title);
            r.put("html", html);
            r.put("text", cleanHtml(html));
            c.disconnect();
        } catch (Throwable e) {
            try { r.put("ok", false); r.put("error", "抓取失败：" + e); } catch (Throwable ignore) {}
        }
        return r;
    }

    private static JSONObject webSearch(String q) {
        JSONObject r = new JSONObject();
        try {
            if (q == null || q.trim().isEmpty()) { r.put("ok", false); r.put("error", "empty query"); return r; }
            String url = "https://cn.bing.com/search?q=" + URLEncoder.encode(q, "UTF-8") + "&count=10&setlang=zh-Hans";
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36");
            c.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.6");
            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            if (is != null) {
                byte[] buf = new byte[8192]; int n;
                while ((n = is.read(buf)) > 0 && b.size() < 2 * 1024 * 1024) b.write(buf, 0, n);
                is.close();
            }
            String html = b.toString("UTF-8");
            c.disconnect();
            JSONArray arr = new JSONArray();
            Matcher m = P_LI.matcher(html);
            while (m.find() && arr.length() < 10) {
                String block = m.group(1);
                Matcher am = P_A.matcher(block);
                if (!am.find()) continue;
                String u = am.group(1);
                String title = cleanHtml(am.group(2));
                String text = cleanHtml(block);
                if (text.startsWith(title)) text = text.substring(title.length()).trim();
                if (text.length() > 260) text = text.substring(0, 260);
                JSONObject it = new JSONObject();
                it.put("title", title);
                it.put("url", u);
                it.put("snippet", text);
                arr.put(it);
            }
            r.put("ok", true);
            r.put("results", arr);
        } catch (Throwable e) {
            try { r.put("ok", false); r.put("error", "搜索失败：" + e); r.put("results", new JSONArray()); } catch (Throwable ignore) {}
        }
        return r;
    }

    private static void proxyStream(String url, OutputStream out) throws IOException {
        HttpURLConnection c = null;
        try {
            if (!(url.startsWith("http://") || url.startsWith("https://"))) { sendText(out, 400, "bad url"); return; }
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(20000); c.setReadTimeout(60000); c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36");
            int code = c.getResponseCode();
            String ct = c.getContentType();
            if (ct == null) ct = "application/octet-stream";
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String h = "HTTP/1.1 " + code + " OK\r\nContent-Type: " + ct + "\r\nAccess-Control-Allow-Origin: *\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n";
            out.write(h.getBytes("UTF-8"));
            if (is != null) {
                byte[] buf = new byte[16384]; int n;
                while ((n = is.read(buf)) > 0) { out.write(buf, 0, n); }
                is.close();
            }
            out.flush();
        } catch (Throwable e) {
            try { sendText(out, 502, "proxy error: " + e); } catch (Throwable ignore) {}
        } finally {
            try { if (c != null) c.disconnect(); } catch (Throwable ignore) {}
        }
    }

    private static JSONArray mmListKind(String kind) {
        JSONArray arr = new JSONArray();
        try {
            File dir = kindDir(kind);
            java.util.HashSet<String> seen = new java.util.HashSet<String>();
            // tts 还兼容旧版下载到外部 models/tts 的文件
            List<File> roots = new ArrayList<File>();
            roots.add(dir);
            if ("tts".equals(kind)) {
                try { File ext = app.getExternalFilesDir(null); if (ext != null) roots.add(new File(new File(ext, "models"), "tts")); } catch (Throwable ignore) {}
            }
            for (File root : roots) {
                if (root == null || !root.exists()) continue;
                File[] fs = root.listFiles();
                if (fs == null) continue;
                for (File f : fs) {
                    if (f == null) continue;
                    String low = f.getName().toLowerCase(Locale.US);
                    boolean ok;
                    if ("tts".equals(kind)) ok = f.isDirectory() || low.endsWith(".tar.bz2") || low.endsWith(".zip") || low.endsWith(".onnx");
                    else ok = f.isFile() && (low.endsWith(".safetensors") || low.endsWith(".gguf") || low.endsWith(".ckpt") || low.endsWith(".onnx") || low.endsWith(".bin"));
                    if (!ok) continue;
                    try { if (!seen.add(f.getCanonicalPath())) continue; } catch (Throwable ignore) { continue; }
                    JSONObject o = new JSONObject();
                    o.put("id", f.getName()); o.put("name", f.getName()); o.put("path", f.getAbsolutePath());
                    long sz = 0;
                    if (f.isFile()) sz = f.length();
                    else sz = dirSize(f);
                    o.put("size", sz);
                    o.put("dir", f.isDirectory());
                    arr.put(o);
                }
            }
        } catch (Throwable ignore) {}
        return arr;
    }

    // ------------------------------------------------------------------ downloads

    private static File kindDir(String kind) {
        String k = kind == null ? "llm" : kind.toLowerCase(Locale.US);
        if (!k.equals("tts") && !k.equals("image") && !k.equals("video")) k = "llm";
        if (k.equals("llm")) {
            File d = LocalModelStore.llmDir(app);
            if (d != null && !d.exists()) d.mkdirs();
            return d;
        }
        if (k.equals("tts")) {
            File d = LocalModelStore.ttsDir(app);
            if (d != null) { if (!d.exists()) d.mkdirs(); return d; }
        }
        File base = null;
        try { base = app.getExternalFilesDir(null); } catch (Throwable ignore) {}
        if (base == null) base = app.getFilesDir();
        File d = new File(new File(base, "models"), k);
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static boolean safeSubdir(String s) {
        if (s == null || s.isEmpty() || s.length() > 160) return false;
        if (s.startsWith("/") || s.endsWith("/") || s.indexOf('\\') >= 0 || s.contains("..")) return false;
        String[] parts = s.split("/");
        if (parts.length > 4) return false;
        for (String p : parts) {
            if (p.isEmpty() || p.equals(".") || p.equals("..")) return false;
            for (int i = 0; i < p.length(); i++) {
                char c = p.charAt(i);
                if (!(Character.isLetterOrDigit(c) || c == '.' || c == '_' || c == '-')) return false;
            }
        }
        return true;
    }

    private static long dirSize(File d) {
        long n = 0; if (d == null || !d.exists()) return 0;
        if (d.isFile()) return d.length();
        File[] fs = d.listFiles(); if (fs != null) for (File x : fs) { if (x != null) n += dirSize(x); }
        return n;
    }

    private static DownloadTask startDownload(String repo, String file, boolean mirror) {
        return startDownload(repo, file, mirror, "", "llm", "");
    }

    private static DownloadTask startDownload(String repo, String file, boolean mirror, final String directUrl, final String kind) {
        return startDownload(repo, file, mirror, directUrl, kind, "");
    }

    private static DownloadTask startDownload(String repo, String file, boolean mirror, final String directUrl, final String kind, final String subdir) {
        synchronized (TASK_LOCK) {
            for (DownloadTask t : TASKS.values()) {
                if (!t.done && t.error == null && ((!directUrl.isEmpty() && directUrl.equals(t.url)) || (directUrl.isEmpty() && t.repo.equals(repo) && t.file.equals(file) && t.kind.equals(kind)))) return t;
            }
            final DownloadTask t = new DownloadTask();
            t.id = "dl" + (++taskSeq);
            t.repo = repo;
            t.file = file;
            t.url = directUrl;
            t.mirror = mirror;
            t.kind = kind == null || kind.isEmpty() ? "llm" : kind;
            t.subdir = subdir == null ? "" : subdir;
            t.status = "queued";
            t.createdAt = System.currentTimeMillis();
            TASKS.put(t.id, t);
            Thread th = new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        t.status = "downloading";
                        File kindRoot = kindDir(t.kind);
                        File dir = t.subdir == null || t.subdir.isEmpty() ? kindRoot : new File(kindRoot, t.subdir);
                        if (!dir.exists()) dir.mkdirs();
                        try {
                            if (!dir.getCanonicalPath().startsWith(kindRoot.getCanonicalPath())) throw new IOException("非法子目录");
                        } catch (Throwable te) { throw new IOException("非法子目录: " + te); }
                        log("download start: " + (t.url.isEmpty() ? (t.repo + "/" + t.file) : t.url) + " -> " + dir + (t.mirror ? " (mirror)" : ""));
                        File f = null;
                        String nm = downloadNameFromUrl(t.url, t.file);
                        if (!t.url.isEmpty() && "llm".equals(t.kind)) {
                            String[] candidates = mirrorUrls(t.url);
                            String lastErr = "";
                            for (int ci = 0; ci < candidates.length && !t.cancel[0]; ci++) {
                                String tryUrl = candidates[ci];
                                t.status = ci == 0 && candidates.length > 1 ? "connecting-mirror" : "downloading";
                                String res = SilongDownloadEngine.startHttpTo(app, tryUrl, nm, dir);
                                JSONObject rj;
                                try { rj = new JSONObject(res); } catch (Throwable ignore) { rj = new JSONObject(); }
                                String eid = rj.optString("id", "");
                                if (eid.isEmpty()) {
                                    lastErr = rj.optString("error", "极速下载启动失败");
                                    log("fast download start failed: " + tryUrl + " -> " + lastErr);
                                    continue;
                                }
                                t.engineId = eid;
                                String outcome = "error";
                                while (true) {
                                    if (t.cancel[0]) {
                                        try { SilongDownloadEngine.remove(eid); } catch (Throwable ignore) {}
                                        outcome = "cancelled";
                                        break;
                                    }
                                    String sj = SilongDownloadEngine.getTaskJson(eid);
                                    if (sj == null) { lastErr = "下载任务丢失"; outcome = "error"; break; }
                                    JSONObject st = new JSONObject(sj);
                                    long got = st.optLong("downloaded", 0);
                                    long tot = st.optLong("size", 0);
                                    t.progress = got;
                                    if (tot > 0) t.total = tot;
                                    String stt = st.optString("status", "");
                                    if ("done".equals(stt)) {
                                        t.resultPath = st.optString("path", "");
                                        t.progress = got;
                                        if (tot > 0) t.total = tot;
                                        t.status = "done";
                                        t.done = true;
                                        outcome = "done";
                                        break;
                                    }
                                    if ("error".equals(stt) || "cancelled".equals(stt)) {
                                        lastErr = st.optString("error", "下载失败");
                                        outcome = "error";
                                        break;
                                    }
                                    if ("paused".equals(stt)) t.status = "paused";
                                    try { Thread.sleep(350); } catch (InterruptedException ignore) {}
                                }
                                t.engineId = "";
                                if ("done".equals(outcome)) {
                                    if (!t.resultPath.isEmpty()) f = new File(t.resultPath);
                                    break;
                                }
                                if ("cancelled".equals(outcome)) break;
                                log("fast download attempt failed: " + tryUrl + " -> " + lastErr);
                            }
                            if ((f == null || !f.isFile()) && !t.cancel[0]) {
                                throw new IOException(lastErr.isEmpty() ? "下载失败" : lastErr);
                            }
                        } else if (!t.url.isEmpty()) {
                            f = new File(dir, nm);
                            downloadUrl(t.url, f, t);
                        } else {
                            f = ModelHub.download(t.repo, t.file, dir, t.mirror, new ModelHub.Progress() {
                                @Override public void onProgress(long done, long total) {
                                    t.progress = done;
                                    if (total > 0) t.total = total;
                                }
                                @Override public void onStatus(String s) {
                                    if (s != null && !s.isEmpty()) t.status = s;
                                }
                            }, t.cancel);
                        }
                        if (t.cancel[0]) {
                            t.status = "cancelled";
                            t.error = "已取消";
                            try { if (f != null && f.exists()) f.delete(); } catch (Throwable ignore) {}
                        } else if (f == null || !f.exists()) {
                            t.error = "下载失败：未得到文件";
                            t.status = "failed";
                        } else {
                            t.resultPath = f.getAbsolutePath();
                            t.progress = f.length();
                            t.total = f.length();
                            // tar.bz2 语音/图片资源包尝试自动解压到同目录（Android 自带 toybox tar）
                            if (f.getName().toLowerCase(Locale.US).endsWith(".tar.bz2")) {
                                try {
                                    t.status = "extracting";
                                    Process p = new ProcessBuilder(new String[]{"tar", "-xjf", f.getAbsolutePath(), "-C", dir.getAbsolutePath()}).redirectErrorStream(true).start();
                                    int code = p.waitFor();
                                    p.getInputStream().close();
                                    t.status = code == 0 ? "extracted" : "downloaded (解压失败，请手动解压)";
                                    log("extract " + f.getName() + " -> " + code);
                                } catch (Throwable e) { t.status = "downloaded"; log("extract failed: " + e); }
                            }
                            t.done = true;
                            t.status = (t.status != null && t.status.startsWith("downloaded")) ? t.status : "done";
                            log("download done: " + f.getName() + " (" + f.length() + " bytes)");
                        }
                    } catch (Throwable e) {
                        t.error = "下载失败：" + e;
                        t.status = "failed";
                        log("download error: " + e);
                    }
                }
            }, "tavern-download");
            th.setDaemon(true);
            th.start();
            return t;
        }
    }

    private static String downloadNameFromUrl(String url, String file) {
        String nm = file == null ? "" : file.trim();
        if (nm.isEmpty() && url != null && !url.isEmpty()) {
            String u = url;
            int q = u.indexOf('?'); if (q >= 0) u = u.substring(0, q);
            int sl = u.lastIndexOf('/');
            nm = sl >= 0 ? u.substring(sl + 1) : "";
        }
        try { nm = URLDecoder.decode(nm, "UTF-8"); } catch (Throwable ignore) {}
        nm = nm == null ? "" : nm.replaceAll("[\\/:*?\"<>|\r\n]", "_").trim();
        if (nm.isEmpty()) nm = "model_" + System.currentTimeMillis() + ".gguf";
        return nm;
    }

    private static String[] mirrorUrls(String url) {
        String u = url == null ? "" : url.trim();
        if (u.contains("huggingface.co")) {
            return new String[]{u.replace("https://huggingface.co", "https://hf-mirror.com"), u};
        }
        if (u.contains("hf-mirror.com")) {
            return new String[]{u, u.replace("https://hf-mirror.com", "https://huggingface.co")};
        }
        return new String[]{u};
    }

    private static void downloadUrl(String urlStr, File dst, DownloadTask t) throws Exception {
        HttpURLConnection c = null;
        InputStream is = null;
        FileOutputStream fos = null;
        try {
            c = (HttpURLConnection) new URL(urlStr).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(20000);
            c.setReadTimeout(120000);
            c.setRequestProperty("User-Agent", "HakuGen-Tavern/" + VERSION);
            int code = c.getResponseCode();
            if (code >= 400) throw new IOException("HTTP " + code);
            long total = c.getContentLengthLong();
            if (total <= 0) total = c.getContentLength();
            t.total = total > 0 ? total : 0;
            is = new BufferedInputStream(c.getInputStream(), 65536);
            fos = new FileOutputStream(dst);
            byte[] buf = new byte[65536];
            int n;
            while ((n = is.read(buf)) > 0) {
                if (t.cancel[0]) break;
                fos.write(buf, 0, n);
                t.progress += n;
            }
            fos.flush();
        } finally {
            try { if (fos != null) fos.close(); } catch (Throwable ignore) {}
            try { if (is != null) is.close(); } catch (Throwable ignore) {}
            try { if (c != null) c.disconnect(); } catch (Throwable ignore) {}
            if (t.cancel[0] && dst.exists()) { try { dst.delete(); } catch (Throwable ignore) {} }
        }
    }

    private static class DownloadTask {
        String id, repo, file, url, kind = "llm", subdir = "", status, error, resultPath, engineId = "";
        boolean mirror, done;
        boolean[] cancel = new boolean[]{false};
        long progress, total, createdAt;

        JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("ok", true);
                o.put("id", id);
                o.put("repo", repo);
                o.put("file", file);
                o.put("kind", kind);
                if (subdir != null && !subdir.isEmpty()) o.put("subdir", subdir);
                o.put("status", status);
                o.put("done", done);
                o.put("progress", progress);
                o.put("total", total);
                if (error != null) o.put("error", error);
                if (resultPath != null) o.put("path", resultPath);
            } catch (Throwable ignore) {}
            return o;
        }
    }
}