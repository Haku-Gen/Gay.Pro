package silong.hot.sr;

import android.content.Context;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 按需下载超分模型：双源/镜像回退、.part 临时文件、大小与 SHA-256 校验后再落盘。 */
public final class SrModelStore {
    public interface Listener { void onProgress(int percent, String text); }

    private SrModelStore() {}

    public static File dir(Context ctx) {
        File d = new File(ctx.getFilesDir(), "sr_models");
        if (!d.isDirectory()) d.mkdirs();
        return d;
    }

    public static File modelFile(Context ctx, String name) {
        String safe = name == null ? "" : name.replace('/', '_').replace('\\', '_');
        return new File(dir(ctx), safe);
    }

    private static String readAsset(Context ctx, String path) {
        try {
            InputStream in = ctx.getAssets().open(path);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) { return "{}"; }
    }

    public static String sha256(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[32768]; int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            in.close();
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format(Locale.US, "%02x", x & 0xff));
            return sb.toString();
        } catch (Throwable t) { return null; }
    }

    private static String urlEncodePath(String name) {
        try { return java.net.URLEncoder.encode(name, "UTF-8").replace("+", "%20"); }
        catch (Throwable t) { return name; }
    }

    private static List<String> candidateUrls(Context ctx, String name) {
        List<String> urls = new ArrayList<String>();
        try {
            JSONObject idx = new JSONObject(readAsset(ctx, "sr_models/index.json"));
            String base = idx.optString("base", "");
            if (!base.isEmpty()) urls.add(base + urlEncodePath(name));
            org.json.JSONArray ms = idx.optJSONArray("mirrors");
            if (ms != null) {
                for (int i = 0; i < ms.length(); i++) {
                    String m = ms.optString(i, "");
                    if (!m.isEmpty()) urls.add(m + urlEncodePath(name));
                }
            }
        } catch (Throwable ignore) {}
        return urls;
    }

    /** 读取模型文件信息；返回 {size, sha256, url...} */
    private static JSONObject fileInfo(Context ctx, String name) {
        try {
            JSONObject idx = new JSONObject(readAsset(ctx, "sr_models/index.json"));
            JSONObject files = idx.optJSONObject("files");
            if (files != null && files.has(name)) return files.getJSONObject(name);
        } catch (Throwable ignore) {}
        return null;
    }

    public static boolean hasValidFile(Context ctx, String name) {
        try {
            JSONObject info = fileInfo(ctx, name);
            File f = modelFile(ctx, name);
            if (info == null || !f.isFile()) return false;
            return f.length() == info.optLong("size", -1);
        } catch (Throwable t) { return false; }
    }

    public static void ensureFiles(Context ctx, List<String> names, Listener l) throws Exception {
        int total = names.size();
        for (int i = 0; i < total; i++) {
            String name = names.get(i);
            if (hasValidFile(ctx, name)) {
                if (l != null) l.onProgress((int) ((i + 1) * 100.0 / total), "已就绪 " + name);
                continue;
            }
            JSONObject info = fileInfo(ctx, name);
            long size = info != null ? info.optLong("size", 0) : 0;
            String expectSha = info != null ? info.optString("sha256", "") : "";
            File dst = modelFile(ctx, name);
            File part = new File(dst.getParentFile(), dst.getName() + ".part");
            List<String> urls = candidateUrls(ctx, name);
            Exception last = null;
            boolean ok = false;
            for (String url : urls) {
                try {
                    downloadOne(url, part, size, expectSha, l, i, total, name);
                    if (part.isFile() && (size <= 0 || part.length() == size)) {
                        if (dst.exists()) dst.delete();
                        if (!part.renameTo(dst)) {
                            copy(part, dst); part.delete();
                        }
                        if (expectSha.isEmpty() || expectSha.equalsIgnoreCase(sha256(dst))) { ok = true; break; }
                        if (dst.exists()) dst.delete();
                    }
                } catch (Exception e) {
                    last = e;
                    if (part.exists()) part.delete();
                }
            }
            if (!ok) {
                throw new Exception("模型下载失败：" + name + (last != null ? "（" + last.getMessage() + "）" : ""));
            }
            if (l != null) l.onProgress((int) ((i + 1) * 100.0 / total), "已下载 " + name);
        }
    }

    private static void copy(File src, File dst) throws Exception {
        FileInputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[32768]; int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close(); out.close();
    }

    private static void downloadOne(String urlStr, File part, long expectedSize, String expectSha,
                                    Listener l, int fileIndex, int fileTotal, String name) throws Exception {
        HttpURLConnection conn = null;
        URL u = new URL(urlStr);
        for (int redirect = 0; redirect < 6; redirect++) {
            conn = (HttpURLConnection) u.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(45000);
            conn.setRequestProperty("User-Agent", "SilongResource/11.0 HotSR");
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null) throw new Exception("重定向无地址");
                if (loc.startsWith("/")) {
                    URL prev = u;
                    loc = prev.getProtocol() + "://" + prev.getHost() + loc;
                }
                u = new URL(loc);
                continue;
            }
            if (code != 200 && code != 206) {
                conn.disconnect();
                throw new Exception("HTTP " + code);
            }
            break;
        }
        if (conn == null) throw new Exception("无法连接");
        InputStream in = conn.getInputStream();
        FileOutputStream out = new FileOutputStream(part, false);
        byte[] buf = new byte[65536];
        long total = 0; int n; long lastUpdate = 0;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            total += n;
            if (l != null) {
                long now = System.currentTimeMillis();
                if (now - lastUpdate > 180 || total == expectedSize) {
                    lastUpdate = now;
                    int inner = expectedSize > 0 ? (int) Math.min(100, total * 100 / expectedSize) : 0;
                    int overall = (int) (((fileIndex + inner / 100.0) / Math.max(1, fileTotal)) * 100);
                    l.onProgress(overall, "下载 " + name + " " + inner + "%");
                }
            }
            if (expectedSize > 0 && total > expectedSize + 1024 * 1024) break;
        }
        out.flush(); out.close(); in.close();
        conn.disconnect();
    }
}
