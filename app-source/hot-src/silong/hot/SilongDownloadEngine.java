package silong.hot;
import silong.gay.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 巳泷原生下载引擎（10.7.2）：
 * - HTTP/HTTPS 多线程 Range 分片极速下载，线程数与嗅探/更新共用设置；
 * - 统一路由：magnet / .torrent 与 ed2k 走原生 BT 引擎或外部下载器；
 * - 任务列表可被原生设置面板与网页桥读取，支持暂停/继续/删除。
 */
public final class SilongDownloadEngine {
    private static final String TAG = "SilongDownloadEngine";
    public static final String PREF_ENGINE = "silong_download_engine";
    public static final String PREF_APP = "app_prefs";
    public static final String KEY_THREADS = "mt_threads";
    public static final String KEY_DIR = "slx_dl_dir";
    private static final String KEY_APP_THREADS = "slx_dl_threads";
    private static final int DEFAULT_THREADS = 12;
    private static final int MAX_THREADS = 64;
    private static final String UA_DESKTOP = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final Map<String, Task> TASKS = new LinkedHashMap<String, Task>();
    private static final Map<String, Task> EXTERNAL = new LinkedHashMap<String, Task>();
    private static int seq = 0;

    private SilongDownloadEngine() {}

    public static class Task {
        public String id;
        public String url;
        public String name;
        public String status; // running / paused / done / error / cancelled
        public volatile long downloaded;
        public volatile long total;
        public volatile double speed;
        public volatile String error = "";
        public String path = "";
        public volatile boolean pauseFlag = false;
        public volatile boolean cancelFlag = false;
        public final AtomicBoolean failed = new AtomicBoolean(false);
        public long addedAt = System.currentTimeMillis();
        public int threads = DEFAULT_THREADS;
        public String headersJson = "";
        public String source = "";
        public String dirPath = "";
        public Context appCtx;
        public long lastStoreAt = 0L;
    }

    public static int threads(Context c) {
        try {
            SharedPreferences sp = c.getApplicationContext().getSharedPreferences(PREF_ENGINE, Context.MODE_PRIVATE);
            int n = sp.getInt(KEY_THREADS, -1);
            if (n < 0) n = c.getApplicationContext().getSharedPreferences(PREF_APP, Context.MODE_PRIVATE).getInt(KEY_APP_THREADS, DEFAULT_THREADS);
            if (n <= 0) n = DEFAULT_THREADS;
            return Math.max(2, Math.min(MAX_THREADS, n));
        } catch (Throwable t) { return DEFAULT_THREADS; }
    }

    public static File defaultDir(Context c) {
        try {
            SharedPreferences sp = c.getApplicationContext().getSharedPreferences(PREF_APP, Context.MODE_PRIVATE);
            String p = sp.getString(KEY_DIR, "");
            if (p != null && p.trim().length() > 0) {
                File d = new File(p.trim());
                if (!d.exists()) d.mkdirs();
                if (d.isDirectory() && d.canWrite()) return d;
            }
        } catch (Throwable t) {}
        return SilongNative.shareDir(c);
    }

    public static String configJson(Context c) {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("threads", threads(c));
            o.put("dir", defaultDir(c).getAbsolutePath());
            o.put("defaultDir", SilongNative.shareDir(c).getAbsolutePath());
            o.put("btAvailable", SilongTorrentEngine.isAvailable());
            return o.toString();
        } catch (Throwable t) { return "{\"ok\":false}"; }
    }

    public static String setConfig(Context c, int threads, String dir) {
        try {
            int n = Math.max(2, Math.min(MAX_THREADS, threads));
            SharedPreferences.Editor e = c.getApplicationContext().getSharedPreferences(PREF_ENGINE, Context.MODE_PRIVATE).edit();
            e.putInt(KEY_THREADS, n);
            e.apply();
            SharedPreferences.Editor a = c.getApplicationContext().getSharedPreferences(PREF_APP, Context.MODE_PRIVATE).edit();
            a.putInt(KEY_APP_THREADS, n);
            if (dir != null && dir.trim().length() > 0) {
                File d = new File(dir.trim());
                if (!d.exists()) d.mkdirs();
                if (d.isDirectory() && d.canWrite()) a.putString(KEY_DIR, d.getAbsolutePath());
            }
            a.apply();
            return configJson(c);
        } catch (Throwable t) { return "{\"ok\":false,\"error\":" + JSONObject.quote(String.valueOf(t.getMessage())) + "}"; }
    }

    private static String safeName(String name, String url) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty() || n.equals(".") || n.equals("..")) {
            try {
                String path = new URL(url).getPath();
                int i = path.lastIndexOf('/');
                n = i >= 0 ? path.substring(i + 1) : "";
            } catch (Throwable t) {}
        }
        n = n == null ? "" : n.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        if (n.isEmpty()) n = "silong_" + System.currentTimeMillis();
        if (n.length() > 140) n = n.substring(n.length() - 140);
        return n;
    }

    private static String nextId() {
        seq = (seq + 1) % 100000;
        return "n" + System.currentTimeMillis() + "_" + seq;
    }

    /** 统一入口：magnet/ed2k/thunder/.torrent -> BT 引擎；http/https -> 多线程 HTTP 引擎。 */
    public static String startAny(Context c, String url, String name) {
        try {
            String u = url == null ? "" : url.trim();
            if (u.isEmpty()) return err("链接为空");
            String low = u.toLowerCase(Locale.ROOT);
            if (low.startsWith("magnet:") || low.startsWith("ed2k:") || low.startsWith("thunder:")) {
                if (low.startsWith("magnet:")) return SilongTorrentEngine.start(c, u, name, null);
                return SilongTorrentEngine.startExternal(c, u);
            }
            if (low.startsWith("http://") || low.startsWith("https://")) {
                if (low.contains(".torrent") || (name != null && name.toLowerCase(Locale.ROOT).endsWith(".torrent"))) {
                    return SilongTorrentEngine.start(c, u, name, null);
                }
                return startHttp(c, u, name);
            }
            if (low.startsWith("ftp://") || low.startsWith("ftps://")) return err("FTP 请用系统/外部下载器打开");
            return err("不支持的链接类型");
        } catch (Throwable t) { return err(String.valueOf(t.getMessage())); }
    }

    public static String startHttp(final Context c, final String url, String name) {
        return startHttpTo(c, url, name, null, "", 0);
    }

    /** 带自定义请求头（Cookie / Referer / UA 等）下载，供嗅探保存、推特媒体、网盘直链使用。 */
    public static String startHttpWithHeaders(final Context c, final String url, String name, String headersJson) {
        return startHttpTo(c, url, name, null, headersJson, 0);
    }

    public static String startHttpWithHeaders(final Context c, final String url, String name, String headersJson, int threadsOverride) {
        return startHttpTo(c, url, name, null, headersJson, threadsOverride);
    }

    private static void applyHeaders(HttpURLConnection c, Task t) {
        try { c.setRequestProperty("User-Agent", UA_DESKTOP); } catch (Throwable ignore) {}
        try { c.setRequestProperty("Accept", "*/*"); } catch (Throwable ignore) {}
        try { c.setRequestProperty("Accept-Encoding", "identity"); } catch (Throwable ignore) {}
        if (t == null || t.headersJson == null || t.headersJson.trim().isEmpty()) return;
        try {
            JSONObject h = new JSONObject(t.headersJson);
            Iterator<String> it = h.keys();
            while (it.hasNext()) {
                String k = it.next();
                String v = h.optString(k, "");
                if (k == null || k.trim().isEmpty() || v == null || v.isEmpty()) continue;
                String lk = k.toLowerCase(Locale.ROOT);
                if (lk.equals("range") || lk.equals("accept-encoding") || lk.equals("content-length")) continue;
                c.setRequestProperty(k, v);
            }
        } catch (Throwable ignore) {}
    }

    private static void reportStore(Context c, Task t, boolean done, boolean failed, boolean force) {
        if (t == null) return;
        if (c == null) c = t.appCtx;
        if (c == null) return;
        long now = System.currentTimeMillis();
        if (!force && now - t.lastStoreAt < 600L) return;
        t.lastStoreAt = now;
        int pct = done ? 100 : (t.total > 0 ? (int) Math.min(99L, t.downloaded * 100L / t.total) : 0);
        addStoreRecord(c, t, done, failed, failed ? pct : (done ? 100 : pct));
    }

    // ---- 10.8.5：把原生引擎下载同步写入主界面「下载管理」使用的 SilongDownloadStore 记录（直接读写同一份 Prefs JSON，避免重复 add bug）
    private static final String STORE_PREF = "silong_download_store";
    private static final String STORE_KEY = "records_v1";

    private static synchronized void addStoreRecord(Context c, Task t, boolean done, boolean failed, int progress) {
        try {
            SharedPreferences sp = c.getApplicationContext().getSharedPreferences(STORE_PREF, Context.MODE_PRIVATE);
            JSONArray arr;
            try { arr = new JSONArray(sp.getString(STORE_KEY, "[]")); } catch (Throwable e) { arr = new JSONArray(); }
            JSONObject rec = new JSONObject();
            rec.put("url", t.url == null ? "" : t.url);
            rec.put("fileName", t.name == null ? "" : t.name);
            rec.put("mimeType", guessMime(t.name));
            rec.put("downloadId", -1);
            rec.put("progress", progress);
            rec.put("completed", done);
            rec.put("failed", failed);
            rec.put("postHandled", true);
            rec.put("convertPrompted", true);
            rec.put("localPath", t.path == null ? "" : t.path);
            rec.put("time", t.addedAt);
            JSONArray next = new JSONArray();
            next.put(rec);
            for (int i = 0; i < arr.length() && next.length() < 300; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (o.optLong("time", 0) == t.addedAt && t.name != null && t.name.equals(o.optString("fileName", ""))) continue;
                next.put(o);
            }
            sp.edit().putString(STORE_KEY, next.toString()).apply();
        } catch (Throwable ignore) {}
    }

    private static String guessMime(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".apk")) return "application/vnd.android.package-archive";
        if (n.endsWith(".zip")) return "application/zip";
        if (n.endsWith(".rar")) return "application/vnd.rar";
        if (n.endsWith(".7z")) return "application/x-7z-compressed";
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".mp4")) return "video/mp4";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        if (n.endsWith(".gguf")) return "application/octet-stream";
        if (n.endsWith(".mobileconfig")) return "application/x-apple-aspen-config";
        if (n.endsWith(".tar.gz") || n.endsWith(".tgz")) return "application/gzip";
        return "application/octet-stream";
    }

    /** 指定保存目录的极速 HTTP 下载（模型下载用），复用多线程 Range 分片与完整性校验。 */
    public static String startHttpTo(final Context c, final String url, String name, File dirOverride) {
        return startHttpTo(c, url, name, dirOverride, "", 0);
    }

    private static String startHttpTo(final Context c, final String url, String name, File dirOverride, String headersJson, int threadsOverride) {
        try {
            final Task t = new Task();
            t.id = nextId();
            t.url = url;
            t.name = safeName(name, url);
            t.status = "running";
            t.threads = threadsOverride > 0 ? Math.max(2, Math.min(MAX_THREADS, threadsOverride)) : threads(c);
            t.headersJson = headersJson == null ? "" : headersJson;
            t.appCtx = c.getApplicationContext();
            t.source = "http";
            final File dir = dirOverride != null ? dirOverride : defaultDir(c);
            t.dirPath = dir.getAbsolutePath();
            try { if (!dir.exists()) dir.mkdirs(); } catch (Throwable ignore) {}
            final File out = new File(dir, t.name);
            final File part = new File(out.getAbsolutePath() + ".part");
            if (out.exists() && out.length() > 0) {
                t.status = "done"; t.path = out.getAbsolutePath(); t.total = out.length(); t.downloaded = out.length();
                synchronized (TASKS) { TASKS.put(t.id, t); }
                reportStore(c, t, true, false, true);
                return ok(t.id);
            }
            synchronized (TASKS) { TASKS.put(t.id, t); }
            reportStore(c, t, false, false, true);
            Thread th = new Thread(new Runnable() { @Override public void run() { runHttp(c, t, part, out); } }, "SilongHttp-" + t.id);
            th.setDaemon(true);
            th.start();
            return ok(t.id);
        } catch (Throwable e) { return err(String.valueOf(e.getMessage())); }
    }

    /**
     * 供应用更新下载器等外部下载流程登记实时任务，让「下载管理」能显示进度 / 速度。
     * 该类任务不由本引擎线程控制，不会提供暂停/继续按钮。
     */
    public static synchronized void updateExternalTask(String id, String name, String status, long downloaded, long total, double speed, String path, String error) {
        try {
            if (id == null || id.trim().isEmpty()) return;
            Task t = EXTERNAL.get(id);
            if (t == null) {
                t = new Task();
                t.id = id;
                t.addedAt = System.currentTimeMillis();
                t.source = "external";
                t.name = safeName(name, "https://local/external");
                EXTERNAL.put(id, t);
            }
            if (name != null && !name.trim().isEmpty()) t.name = safeName(name, "https://local/external");
            if (status != null && !status.isEmpty()) t.status = status;
            if (downloaded >= 0) t.downloaded = downloaded;
            if (total > 0) t.total = total;
            if (speed >= 0) t.speed = speed;
            if (path != null && !path.isEmpty()) t.path = path;
            if (error != null && !error.isEmpty()) t.error = error;
        } catch (Throwable ignore) {}
    }

    public static synchronized void removeExternalTask(String id) {
        try { if (id != null) EXTERNAL.remove(id); } catch (Throwable ignore) {}
    }

    private static String twitterOrigFallback(String url) {
        try {
            if (url == null) return null;
            String low = url.toLowerCase(Locale.ROOT);
            if (!low.startsWith("http://pbs.twimg.com/") && !low.startsWith("https://pbs.twimg.com/")) return null;
            if (!url.contains("name=orig")) return null;
            String out = url.replaceAll("([?&])name=orig(&|$)", "$1name=large$2");
            out = out.replaceAll("[?&]+$", "");
            out = out.replaceAll("[?&]{2,}", "&");
            if (out.contains("?") && out.indexOf('?') > out.indexOf('&')) out = out.replaceFirst("&", "?");
            return out.equals(url) ? null : out;
        } catch (Throwable t) { return null; }
    }

    private static void runHttp(Context ctx, final Task t, final File part, final File out) {
        if (ctx == null) ctx = t.appCtx;
        final Context cctx = ctx;
        HttpURLConnection probe = null;
        try {
            if (part.exists()) part.delete();
            long total = -1;
            boolean rangeOk = false;
            String finalUrl = t.url;
            int pcode = -1;
            String cr = null;
            try {
                probe = (HttpURLConnection) new URL(t.url).openConnection();
                probe.setInstanceFollowRedirects(true);
                probe.setConnectTimeout(20000);
                probe.setReadTimeout(30000);
                applyHeaders(probe, t);
                probe.setRequestProperty("Range", "bytes=0-0");
                pcode = probe.getResponseCode();
                cr = probe.getHeaderField("Content-Range");
                if (pcode == 206 && cr != null && cr.contains("/")) {
                    rangeOk = true;
                    try { total = Long.parseLong(cr.substring(cr.lastIndexOf('/') + 1).trim()); } catch (Throwable ignore) {}
                }
                if (total <= 0) {
                    long cl = probe.getContentLengthLong();
                    if (cl > 0) total = cl;
                }
                finalUrl = probe.getURL().toString();
                try { probe.disconnect(); } catch (Throwable ignore) {}
                probe = null;
            } catch (Throwable pe) {
                try { if (probe != null) probe.disconnect(); } catch (Throwable ignore) {}
                probe = null;
                pcode = -1;
            }
            if (pcode != 200 && pcode != 206) {
                // 推特原图 name=orig 不存在时自动回退到 large（帖子原始分辨率）
                String alt = twitterOrigFallback(t.url);
                if (alt != null && !alt.equals(t.url)) {
                    try {
                        probe = (HttpURLConnection) new URL(alt).openConnection();
                        probe.setInstanceFollowRedirects(true);
                        probe.setConnectTimeout(20000);
                        probe.setReadTimeout(30000);
                        applyHeaders(probe, t);
                        probe.setRequestProperty("Range", "bytes=0-0");
                        int ac = probe.getResponseCode();
                        if (ac == 200 || ac == 206) {
                            t.url = alt;
                            pcode = ac;
                            finalUrl = probe.getURL().toString();
                            cr = probe.getHeaderField("Content-Range");
                            if (ac == 206 && cr != null && cr.contains("/")) {
                                rangeOk = true;
                                try { total = Long.parseLong(cr.substring(cr.lastIndexOf('/') + 1).trim()); } catch (Throwable ignore) {}
                            }
                            if (total <= 0) { long cl = probe.getContentLengthLong(); if (cl > 0) total = cl; }
                            if (t.name != null && t.name.contains("_orig.")) t.name = t.name.replace("_orig.", "_large.");
                        }
                    } catch (Throwable ignore) {
                    } finally {
                        try { if (probe != null) probe.disconnect(); } catch (Throwable ignore) {}
                        probe = null;
                    }
                }
            }
            if (pcode != 200 && pcode != 206) {
                // 部分 CDN 拒绝 Range: bytes=0-0，退化为普通 GET 探测
                try {
                    probe = (HttpURLConnection) new URL(t.url).openConnection();
                    probe.setInstanceFollowRedirects(true);
                    probe.setConnectTimeout(20000);
                    probe.setReadTimeout(30000);
                    applyHeaders(probe, t);
                    pcode = probe.getResponseCode();
                    if (pcode != 200 && pcode != 206) throw new Exception("HTTP " + pcode);
                    long cl = probe.getContentLengthLong();
                    if (cl > 0) total = cl;
                    finalUrl = probe.getURL().toString();
                    rangeOk = pcode == 206 && rangeOk;
                } finally {
                    try { if (probe != null) probe.disconnect(); } catch (Throwable ignore) {}
                    probe = null;
                }
            }
            t.total = total;
            int threads = Math.max(1, t.threads);
            Log.i(TAG, "http start " + t.name + " total=" + total + " range=" + rangeOk + " threads=" + threads);

            if (rangeOk && total > 512 * 1024 && threads > 1) {
                RandomAccessFile raf = new RandomAccessFile(part, "rw");
                raf.setLength(total);
                raf.close();
                final long totalLen = total;
                final AtomicLong done = new AtomicLong(0);
                final String dlUrl = finalUrl;
                List<Thread> workers = new ArrayList<Thread>();
                long chunk = (totalLen + threads - 1) / threads;
                for (int i = 0; i < threads; i++) {
                    final long start = i * chunk;
                    final long end = Math.min(totalLen - 1, start + chunk - 1);
                    if (start > end) break;
                    Thread w = new Thread(new Runnable() {
                        @Override public void run() {
                            RandomAccessFile f = null;
                            Exception lastErr = null;
                            for (int attempt = 0; attempt < 4; attempt++) {
                                if (t.cancelFlag || t.pauseFlag) return;
                                HttpURLConnection c = null;
                                try {
                                    f = new RandomAccessFile(part, "rw");
                                    f.seek(start);
                                    c = (HttpURLConnection) new URL(dlUrl).openConnection();
                                    c.setInstanceFollowRedirects(true);
                                    c.setConnectTimeout(20000); c.setReadTimeout(60000);
                                    applyHeaders(c, t);
                                    c.setRequestProperty("Range", "bytes=" + start + "-" + end);
                                    int code = c.getResponseCode();
                                    if (code == 206) {
                                        InputStream in = c.getInputStream();
                                        byte[] buf = new byte[65536];
                                        long remain = end - start + 1;
                                        while (remain > 0) {
                                            if (t.cancelFlag || t.pauseFlag) break;
                                            int want = (int) Math.min(buf.length, remain);
                                            int n = in.read(buf, 0, want);
                                            if (n < 0) throw new Exception("分片提前结束");
                                            f.write(buf, 0, n);
                                            remain -= n;
                                            done.addAndGet(n);
                                        }
                                        in.close();
                                        if (remain > 0 && !t.pauseFlag && !t.cancelFlag) throw new Exception("分片未完成");
                                        return;
                                    } else if (code == 200) {
                                        if (start != 0) return; // 服务端不支持 Range，交给 0 号分片或单线程兜底
                                        InputStream in = c.getInputStream();
                                        byte[] buf = new byte[65536];
                                        f.seek(0);
                                        int n;
                                        while ((n = in.read(buf)) > 0) {
                                            if (t.cancelFlag || t.pauseFlag) break;
                                            f.write(buf, 0, n);
                                            done.addAndGet(n);
                                        }
                                        in.close();
                                        return;
                                    } else {
                                        throw new Exception("HTTP " + code);
                                    }
                                } catch (Exception e) {
                                    lastErr = e;
                                    if (t.cancelFlag || t.pauseFlag) return;
                                    try { Thread.sleep(250L * (attempt + 1)); } catch (InterruptedException ignore) {}
                                } finally {
                                    try { if (f != null) f.close(); } catch (Throwable ignore) {}
                                    try { if (c != null) c.disconnect(); } catch (Throwable ignore) {}
                                    f = null;
                                }
                            }
                            if (!t.pauseFlag && !t.cancelFlag) {
                                t.failed.set(true);
                                t.error = String.valueOf(lastErr == null ? "分片下载失败" : (lastErr.getMessage() == null ? lastErr.toString() : lastErr.getMessage()));
                            }
                        }
                    }, "SilongHttpPart-" + i);
                    w.setDaemon(true);
                    workers.add(w);
                    w.start();
                }
                long lastAt = System.currentTimeMillis(), lastBytes = 0;
                while (true) {
                    boolean alive = false;
                    for (Thread w : workers) if (w.isAlive()) { alive = true; break; }
                    long now = System.currentTimeMillis();
                    long got = done.get();
                    t.downloaded = got;
                    if (now - lastAt >= 300) {
                        t.speed = (got - lastBytes) * 1000.0 / Math.max(1, now - lastAt);
                        lastAt = now; lastBytes = got;
                        reportStore(cctx, t, false, false, false);
                    }
                    if (t.cancelFlag || t.pauseFlag) break;
                    if (!alive) break;
                    try { Thread.sleep(80); } catch (InterruptedException ignore) {}
                }
                for (Thread w : workers) { try { w.join(2500); } catch (Throwable ignore) {} }
                if (t.cancelFlag) { t.status = "cancelled"; try { part.delete(); } catch (Throwable ignore) {} return; }
                if (t.pauseFlag) { t.status = "paused"; t.speed = 0; reportStore(cctx, t, false, false, true); return; }
                long got = done.get();
                t.downloaded = got;
                if (t.failed.get() || got < totalLen) {
                    Log.w(TAG, "range incomplete " + got + "/" + totalLen + " fallback single");
                    t.failed.set(false);
                    t.error = "";
                    t.downloaded = 0;
                    reportStore(cctx, t, false, false, true);
                    singleDownload(t, finalUrl, part, totalLen, cctx);
                }
            } else {
                singleDownload(t, finalUrl, part, total, cctx);
            }
            if (t.cancelFlag) { t.status = "cancelled"; try { part.delete(); } catch (Throwable ignore) {} reportStore(cctx, t, false, true, true); return; }
            if (t.pauseFlag) { t.status = "paused"; t.speed = 0; reportStore(cctx, t, false, false, true); return; }
            if (t.failed.get()) { t.status = "error"; t.speed = 0; reportStore(cctx, t, false, true, true); return; }
            long fsize = part.length();
            if (t.total > 0 && fsize != t.total) throw new Exception("文件大小不一致 " + fsize + "/" + t.total);
            if (out.exists()) out.delete();
            if (!part.renameTo(out)) throw new Exception("保存失败");
            t.path = out.getAbsolutePath();
            t.downloaded = fsize;
            t.total = fsize;
            t.status = "done";
            t.speed = 0;
            reportStore(cctx, t, true, false, true);
            Log.i(TAG, "http done " + t.path + " size=" + fsize);
        } catch (Throwable e) {
            if (t.cancelFlag) { t.status = "cancelled"; try { part.delete(); } catch (Throwable ignore) {} }
            else if (t.pauseFlag) { t.status = "paused"; }
            else { t.status = "error"; t.error = String.valueOf(e.getMessage() == null ? e.toString() : e.getMessage()); }
            t.speed = 0;
            if (!t.pauseFlag) {
                try { reportStore(cctx, t, false, true, true); } catch (Throwable ignore) {}
            } else {
                try { reportStore(cctx, t, false, false, true); } catch (Throwable ignore) {}
            }
            Log.e(TAG, "http failed", e);
        } finally { try { if (probe != null) probe.disconnect(); } catch (Throwable ignore) {} }
    }

    private static void singleDownload(Task t, String url, File part, long total, Context ctx) throws Exception {
        if (ctx == null) ctx = t.appCtx;
        Exception last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (t.cancelFlag || t.pauseFlag) return;
            HttpURLConnection c = null;
            FileOutputStream fo = null;
            InputStream in = null;
            try {
                c = (HttpURLConnection) new URL(url).openConnection();
                c.setInstanceFollowRedirects(true);
                c.setConnectTimeout(20000); c.setReadTimeout(60000);
                applyHeaders(c, t);
                int code = c.getResponseCode();
                if (code != 200 && code != 206) throw new Exception("HTTP " + code);
                long cl = c.getContentLengthLong();
                if (total <= 0 && cl > 0) { total = cl; t.total = total; }
                in = c.getInputStream();
                fo = new FileOutputStream(part);
                byte[] buf = new byte[65536];
                long got = 0, lastAt = System.currentTimeMillis(), lastBytes = 0;
                t.downloaded = 0;
                t.speed = 0;
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (t.cancelFlag || t.pauseFlag) break;
                    fo.write(buf, 0, n);
                    got += n;
                    long now = System.currentTimeMillis();
                    if (now - lastAt >= 300) {
                        t.speed = (got - lastBytes) * 1000.0 / Math.max(1, now - lastAt);
                        t.downloaded = got;
                        lastAt = now; lastBytes = got;
                        reportStore(ctx, t, false, false, false);
                    }
                }
                fo.flush();
                fo.close(); fo = null;
                in.close(); in = null;
                t.downloaded = got;
                if (t.cancelFlag || t.pauseFlag) return;
                if (total > 0 && got < total) throw new Exception("连接中断 " + got + "/" + total);
                return;
            } catch (Exception e) {
                last = e;
                if (t.cancelFlag || t.pauseFlag) return;
                try { Thread.sleep(400L * (attempt + 1)); } catch (InterruptedException ignore) {}
            } finally {
                try { if (fo != null) fo.close(); } catch (Throwable ignore) {}
                try { if (in != null) in.close(); } catch (Throwable ignore) {}
                try { if (c != null) c.disconnect(); } catch (Throwable ignore) {}
            }
        }
        throw last != null ? last : new Exception("下载失败");
    }

    public static String pause(String id) {
        synchronized (TASKS) {
            Task t = TASKS.get(id);
            if (t == null) return err("任务不存在");
            if ("running".equals(t.status)) { t.pauseFlag = true; t.status = "paused"; t.speed = 0; }
            return ok(id);
        }
    }

    public static String resume(Context c, String id) {
        Task t;
        synchronized (TASKS) {
            t = TASKS.get(id);
            if (t == null) return err("任务不存在");
            if (!"paused".equals(t.status)) return ok(id);
            t.pauseFlag = false;
            t.cancelFlag = false;
            t.failed.set(false);
            t.error = "";
            t.status = "running";
            final Task ft = t;
            if (ft.appCtx == null && c != null) ft.appCtx = c.getApplicationContext();
            final Context rctx = c != null ? c : ft.appCtx;
            if (rctx == null) return err("缺少上下文，无法继续下载");
            File dir = (ft.dirPath != null && !ft.dirPath.isEmpty()) ? new File(ft.dirPath) : defaultDir(rctx);
            try { if (!dir.exists()) dir.mkdirs(); } catch (Throwable ignore) {}
            final File out = new File(dir, ft.name);
            final File part = new File(out.getAbsolutePath() + ".part");
            reportStore(rctx, ft, false, false, true);
            Thread th = new Thread(new Runnable() { @Override public void run() { runHttp(rctx, ft, part, out); } }, "SilongHttp-" + ft.id);
            th.setDaemon(true);
            th.start();
            return ok(id);
        }
    }

    public static String remove(String id) {
        synchronized (TASKS) {
            Task t = TASKS.remove(id);
            if (t == null) return err("任务不存在");
            t.cancelFlag = true;
            t.status = "cancelled";
            return ok(id);
        }
    }

    public static String listJson() {
        JSONArray arr = new JSONArray();
        synchronized (SilongDownloadEngine.class) {
            List<Task> ext = new ArrayList<Task>(EXTERNAL.values());
            java.util.Collections.reverse(ext);
            for (Task t : ext) arr.put(taskJson(t));
        }
        synchronized (TASKS) {
            List<Task> list = new ArrayList<Task>(TASKS.values());
            java.util.Collections.reverse(list);
            for (Task t : list) arr.put(taskJson(t));
        }
        try {
            JSONArray bt = new JSONArray(SilongTorrentEngine.listJson());
            for (int i = 0; i < bt.length(); i++) arr.put(bt.get(i));
        } catch (Throwable ignore) {}
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("tasks", arr);
            return o.toString();
        } catch (Throwable e) { return "{\"ok\":true,\"tasks\":[]}"; }
    }

    public static String getTaskJson(String id) {
        Task t = TASKS.get(id);
        if (t == null) return null;
        return taskJson(t).toString();
    }

    private static JSONObject taskJson(Task t) {
        JSONObject o = new JSONObject();
        try {
            o.put("id", t.id);
            o.put("type", "http");
            o.put("name", t.name);
            o.put("status", t.status);
            o.put("downloaded", t.downloaded);
            o.put("size", t.total);
            o.put("speed", t.speed);
            o.put("path", t.path == null ? "" : t.path);
            o.put("error", t.error == null ? "" : t.error);
            o.put("addedAt", t.addedAt);
            o.put("external", "external".equals(t.source));
            int pct = t.total > 0 ? (int) Math.min(100, t.downloaded * 100 / t.total) : ("done".equals(t.status) ? 100 : 0);
            o.put("percent", pct);
            o.put("threads", t.threads);
        } catch (Throwable ignore) {}
        return o;
    }

    public static String summaryText(Context c) {
        StringBuilder sb = new StringBuilder();
        try {
            JSONObject o = new JSONObject(listJson());
            JSONArray arr = o.optJSONArray("tasks");
            if (arr == null || arr.length() == 0) return "暂无下载任务";
            int max = Math.min(arr.length(), 6);
            for (int i = 0; i < max; i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null) continue;
                String st = t.optString("status");
                String label = "running".equals(st) ? "下载中" : "paused".equals(st) ? "已暂停" : "done".equals(st) ? "已完成" : "failed".equals(st) || "error".equals(st) ? "失败" : st;
                sb.append("[").append(t.optString("type").toUpperCase(Locale.ROOT)).append("] ").append(t.optString("name")).append("\n")
                  .append("  ").append(label).append(" ").append(t.optInt("percent")).append("%");
                long size = t.optLong("size"), got = t.optLong("downloaded");
                if (size > 0) sb.append(" · ").append(fmt(got)).append("/").append(fmt(size));
                double sp = t.optDouble("speed", 0);
                if (sp > 0) sb.append(" · ").append(fmt((long) sp)).append("/s");
                String path = t.optString("path");
                if (!path.isEmpty()) sb.append("\n  ").append(path);
                String er = t.optString("error");
                if (!er.isEmpty()) sb.append("\n  ").append(er);
                sb.append("\n");
            }
            if (arr.length() > max) sb.append("……另有 ").append(arr.length() - max).append(" 个任务");
        } catch (Throwable ignore) {}
        return sb.toString().trim();
    }

    public static String fmt(long b) {
        if (b >= 1073741824L) return String.format(Locale.ROOT, "%.2fGB", b / 1073741824.0);
        if (b >= 1048576L) return String.format(Locale.ROOT, "%.1fMB", b / 1048576.0);
        if (b >= 1024L) return String.format(Locale.ROOT, "%.0fKB", b / 1024.0);
        return b + "B";
    }

    private static String ok(String id) {
        try { JSONObject o = new JSONObject(); o.put("ok", true); o.put("id", id); return o.toString(); } catch (Throwable e) { return "{\"ok\":true}"; }
    }

    private static String err(String msg) {
        try { JSONObject o = new JSONObject(); o.put("ok", false); o.put("error", msg == null ? "unknown" : msg); return o.toString(); } catch (Throwable e) { return "{\"ok\":false}"; }
    }
}