package silong.hot;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 酒馆前端单一来源：在线时直接从仓库网页版（main → gh-pages 自动同步）读取
 * llamachat 下的 HTML / JS / CSS / 字体 / wasm，本机服务只做模型与原生接口。
 *
 * 磁盘缓存只用于断网兜底与 ETag 条件请求，不再维护 APK 内置的旧版酒馆副本。
 * 网页版改完推送 main 后，App 重新打开酒馆即可拿到最新版，无需重装或二次同步。
 */
public final class TavernWebProxy {
    public static final String REMOTE_BASE = "https://haku-gen.github.io/Gay.Pro/llamachat/";
    public static final String FALLBACK_BASE = "https://cdn.jsdelivr.net/gh/Haku-Gen/Gay.Pro@gh-pages/llamachat/";
    private static final long MAX_BYTES = 64L * 1024 * 1024;
    private static final long FAIL_TTL_MS = 3000L;
    private static final int CONNECT_TIMEOUT = 2800;
    private static final int READ_TIMEOUT_TEXT = 9000;
    private static final int READ_TIMEOUT_BIG = 25000;
    private static volatile long lastFailAt = 0L;

    public static final class Result {
        public final byte[] data;
        public final boolean fromCache;
        public final boolean fromRemote;

        Result(byte[] data, boolean fromCache, boolean fromRemote) {
            this.data = data;
            this.fromCache = fromCache;
            this.fromRemote = fromRemote;
        }
    }

    private static final class HttpResp {
        int code;
        byte[] data;
        String etag;
    }

    private TavernWebProxy() {}

    public static Result fetch(String rel, String query, File cacheDir) {
        return fetch(rel, query, cacheDir, new String[]{REMOTE_BASE, FALLBACK_BASE});
    }

    /** 包内可见：允许用本地 HTTP 服务替换远端地址做单测。 */
    static Result fetch(String rel, String query, File cacheDir, String[] bases) {
        if (rel == null || rel.isEmpty()) return null;
        if (rel.startsWith("/") || rel.indexOf('\\') >= 0 || rel.contains("..")) return null;
        boolean text = isTextAsset(rel);
        File cacheFile = cacheFile(cacheDir, rel);
        byte[] cached = readCache(cacheFile);
        long now = System.currentTimeMillis();
        // 图片 / wasm 等大文件：有缓存就直接用，避免每次重复走网络
        if (!text && cached != null) return new Result(cached, true, false);
        // 断网/连续失败 3 秒内直接用最近缓存，避免每个资源都等连接超时
        if (cached != null && lastFailAt > 0 && now - lastFailAt < FAIL_TTL_MS) {
            return new Result(cached, true, false);
        }
        // 网页文件改用 ETag 条件请求（304 只回极少字节，没变就不重新下载整份 app.js / html）
        // 不再追加 _=时间戳 强制全量刷新，否则每次打开酒馆都会重新下载几百 KB~几 MB，非常慢。
        String etag = cached == null ? null : readEtag(cacheFile);
        String qs = "";
        for (int i = 0; bases != null && i < bases.length; i++) {
            String base = bases[i];
            if (base == null || base.isEmpty()) continue;
            if (!base.endsWith("/")) base = base + "/";
            String url = base + rel + (qs.isEmpty() ? "" : "?" + qs);
            HttpResp r = get(url, etag, rel);
            if (r == null) continue;
            if (r.code == 304) {
                if (cached != null) return new Result(cached, true, false);
                // 缓存丢了但服务端认为没变化：补一次不带 ETag 的请求
                r = get(url, null, rel);
                if (r == null) continue;
            }
            if (r.code == 200 && r.data != null && r.data.length > 0) {
                lastFailAt = 0L;
                writeCache(cacheFile, r.data, r.etag);
                return new Result(r.data, false, true);
            }
        }
        lastFailAt = System.currentTimeMillis();
        return cached == null ? null : new Result(cached, true, false);
    }

    private static HttpResp get(String url, String etag, String rel) {
        HttpURLConnection conn = null;
        try {
            URL u = new URL(url);
            conn = (HttpURLConnection) u.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(rel != null && (rel.endsWith(".wasm") || rel.endsWith(".png") || rel.endsWith(".jpg") || rel.endsWith(".webp"))
                    ? READ_TIMEOUT_BIG : READ_TIMEOUT_TEXT);
            conn.setInstanceFollowRedirects(true);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", "SilongTavernWeb/" + TavernServer.VERSION);
            conn.setRequestProperty("Accept-Encoding", "identity");
            conn.setRequestProperty("Cache-Control", "no-cache");
            if (etag != null && !etag.isEmpty()) conn.setRequestProperty("If-None-Match", etag);
            HttpResp out = new HttpResp();
            out.code = conn.getResponseCode();
            if (out.code == 200) {
                InputStream is = conn.getInputStream();
                try {
                    out.data = readAll(is, MAX_BYTES);
                } finally {
                    try { is.close(); } catch (Throwable ignore) {}
                }
            }
            out.etag = conn.getHeaderField("ETag");
            return out;
        } catch (Throwable ignore) {
            return null;
        } finally {
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignore) {}
            }
        }
    }

    private static byte[] readAll(InputStream in, long max) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > max) throw new IOException("too large");
            bo.write(buf, 0, n);
        }
        return bo.toByteArray();
    }

    private static File cacheFile(File dir, String rel) {
        if (dir == null) return null;
        try {
            File root = dir.getCanonicalFile();
            File f = new File(root, rel);
            String rootPath = root.getPath();
            String p = f.getCanonicalPath();
            if (!p.startsWith(rootPath + File.separator)) return null;
            return f;
        } catch (Throwable ignore) {
            return null;
        }
    }

    private static byte[] readCache(File f) {
        if (f == null || !f.isFile() || f.length() <= 0 || f.length() > MAX_BYTES) return null;
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            return readAll(in, MAX_BYTES);
        } catch (Throwable ignore) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) {}
        }
    }

    private static String readEtag(File cacheFile) {
        if (cacheFile == null) return null;
        File meta = new File(cacheFile.getPath() + ".etag");
        if (!meta.isFile() || meta.length() <= 0 || meta.length() > 4096) return null;
        FileInputStream in = null;
        try {
            in = new FileInputStream(meta);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[512];
            int n;
            while ((n = in.read(buf)) > 0 && bo.size() < 4096) bo.write(buf, 0, n);
            String s = new String(bo.toByteArray(), "UTF-8").trim();
            return s.isEmpty() ? null : s;
        } catch (Throwable ignore) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) {}
        }
    }

    private static void writeCache(File f, byte[] data, String etag) {
        if (f == null || data == null || data.length == 0) return;
        File parent = f.getParentFile();
        File tmp = null;
        FileOutputStream out = null;
        try {
            if (parent != null && !parent.exists()) parent.mkdirs();
            tmp = new File(f.getPath() + ".tmp-" + Thread.currentThread().getId());
            out = new FileOutputStream(tmp);
            out.write(data);
            out.flush();
            out.close();
            out = null;
            if (f.exists()) f.delete();
            if (!tmp.renameTo(f)) {
                // 某些文件系统不能跨路径原子改名时退化为直接写
                out = new FileOutputStream(f);
                out.write(data);
                out.flush();
            }
        } catch (Throwable ignore) {
        } finally {
            try { if (out != null) out.close(); } catch (Throwable ignore) {}
            try { if (tmp != null && tmp.exists()) tmp.delete(); } catch (Throwable ignore) {}
        }
        File meta = new File(f.getPath() + ".etag");
        if (etag == null || etag.isEmpty()) {
            try { if (meta.exists()) meta.delete(); } catch (Throwable ignore) {}
            return;
        }
        FileOutputStream mo = null;
        try {
            mo = new FileOutputStream(meta);
            mo.write(etag.getBytes("UTF-8"));
            mo.flush();
        } catch (Throwable ignore) {
        } finally {
            try { if (mo != null) mo.close(); } catch (Throwable ignore) {}
        }
    }

    private static boolean isTextAsset(String rel) {
        String r = rel == null ? "" : rel.toLowerCase(java.util.Locale.US);
        return r.endsWith(".html") || r.endsWith(".htm") || r.endsWith(".js") || r.endsWith(".mjs")
                || r.endsWith(".css") || r.endsWith(".json") || r.endsWith(".svg") || r.endsWith(".txt");
    }

    private static String safeQuery(String q) {
        if (q == null || q.isEmpty() || q.length() > 200) return "";
        for (int i = 0; i < q.length(); i++) {
            char c = q.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '=' || c == '&' || c == '.' || c == '_' || c == '-' || c == '%' || c == '+';
            if (!ok) return "";
        }
        return q;
    }
}
