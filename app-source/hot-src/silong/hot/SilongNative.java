package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Base64;
import android.view.accessibility.AccessibilityManager;
import android.webkit.JavascriptInterface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLDecoder;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 巳泷资源库 10.7 原生桥：
 * - 局域网互控服务端（48990 HTTP + 48991 UDP 发现，6 位配对码）
 * - 文件互传（下载目录 SilongShare，局域网/WebDAV/HTTP 上传下载）
 * - 安全中心开关同步
 * - 远程桌面/电脑助手调用入口
 */
public class SilongNative {
    public static final int HTTP_PORT = 48990;
    public static final int UDP_PORT = 48991;
    private static final String TAG = "SilongNative";
    private static volatile boolean sHubStarted = false;
    private static volatile String sPairCode = null;
    private static int sBadCode = 0;
    private static long sLockUntil = 0L;
    private static volatile String sDeviceName = "巳泷设备";
    private static volatile ServerSocket sServer = null;
    private static volatile DatagramSocket sUdp = null;
    private static final ExecutorService POOL = Executors.newCachedThreadPool();
    private final Activity act;

    public SilongNative(Activity a) { this.act = a; }

    // ---- 超分辨率原生 AI 引擎桥（热更 DEX 内实现，内核门面转发） ----
    @JavascriptInterface public String srModels() { return silong.hot.sr.SrJobs.modelsJson(ctx()); }
    @JavascriptInterface public String srDownloadModel(String key) { return silong.hot.sr.SrJobs.downloadModel(ctx(), key); }
    @JavascriptInterface public String srUploadBegin(String name, long size) { return silong.hot.sr.SrJobs.uploadBegin(ctx(), name, size); }
    @JavascriptInterface public String srUploadChunk(String id, String base64) { return silong.hot.sr.SrJobs.uploadChunk(id, base64); }
    @JavascriptInterface public String srUploadEnd(String id) { return silong.hot.sr.SrJobs.uploadEnd(id); }
    @JavascriptInterface public String srStartJob(String uploadId, String name, String paramsJson) { return silong.hot.sr.SrJobs.startJob(ctx(), uploadId, name, paramsJson); }
    @JavascriptInterface public String srStartUrl(String url, String name, String paramsJson) { return silong.hot.sr.SrJobs.startUrl(ctx(), url, name, paramsJson); }
    @JavascriptInterface public String srJobStatus(String jobId) { return silong.hot.sr.SrJobs.statusJson(jobId); }
    @JavascriptInterface public String srPauseJob(String jobId, boolean paused) { return silong.hot.sr.SrJobs.pauseJob(jobId, paused); }
    @JavascriptInterface public String srCancelJob(String jobId) { return silong.hot.sr.SrJobs.cancelJob(jobId); }
    @JavascriptInterface public String srExportResult(String jobId) { return silong.hot.sr.SrJobs.exportResult(ctx(), jobId); }
    @JavascriptInterface public String srReadResultBase64(String jobId) { return silong.hot.sr.SrJobs.readResultBase64(jobId); }

    private Context ctx() { return act; }

    private static String genCode() {
        int n = new SecureRandom().nextInt(900000) + 100000;
        return String.valueOf(n);
    }

    public static synchronized void ensurePairCode(Context c) {
        if (sPairCode != null) return;
        try {
            sPairCode = c.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getString("slx_lan_pair_code", null);
            if (sPairCode == null || sPairCode.length() != 6) {
                sPairCode = genCode();
                c.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().putString("slx_lan_pair_code", sPairCode).apply();
            }
        } catch (Throwable t) { sPairCode = genCode(); }
        try {
            String nm = android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL;
            sDeviceName = nm.trim();
        } catch (Throwable t) {}
    }

    public static String localIp() {
        try {
            List<String> ips = new ArrayList<String>();
            Enumeration<NetworkInterface> ifs = NetworkInterface.getNetworkInterfaces();
            while (ifs.hasMoreElements()) {
                NetworkInterface ni = ifs.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (!a.isLoopbackAddress() && a instanceof java.net.Inet4Address) ips.add(a.getHostAddress());
                }
            }
            for (String ip : ips) if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) return ip;
            if (!ips.isEmpty()) return ips.get(0);
        } catch (Throwable t) {}
        return "127.0.0.1";
    }

    public static File shareDir(Context c) {
        File dir;
        try {
            dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "SilongShare");
            if (!dir.exists()) dir.mkdirs();
            if (dir.canWrite()) return dir;
        } catch (Throwable t) {}
        dir = new File(c.getExternalFilesDir(null), "SilongShare");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static String safeName(String name) {
        String n = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        if (n.isEmpty() || n.equals(".") || n.equals("..")) n = "silong_" + System.currentTimeMillis();
        return n.length() > 160 ? n.substring(n.length() - 160) : n;
    }

    private JSONObject infoObj() {
        JSONObject o = new JSONObject();
        try {
            ensurePairCode(ctx());
            o.put("ok", true);
            o.put("port", HTTP_PORT);
            o.put("udpPort", UDP_PORT);
            o.put("code", sPairCode);
            o.put("name", sDeviceName);
            o.put("ip", localIp());
            o.put("accessibility", SilongControlService.isReady());
            o.put("hub", sHubStarted);
            o.put("running", sHubStarted);
            o.put("shareDir", shareDir(ctx()).getAbsolutePath());
        } catch (Throwable t) {}
        return o;
    }

    @JavascriptInterface
    public String startLanHub() {
        try {
            ensurePairCode(ctx());
            startServer();
            startUdp();
            JSONObject o = infoObj();
            o.put("hub", sHubStarted);
            return o.toString();
        } catch (Throwable t) { return err(t); }
    }

    @JavascriptInterface
    public String getLanInfo() { return infoObj().toString(); }

    @JavascriptInterface
    public String stopLanHub() {
        try {
            sHubStarted = false;
            try { if (sServer != null) sServer.close(); } catch (Throwable t) {}
            try { if (sUdp != null) sUdp.close(); } catch (Throwable t) {}
            sServer = null; sUdp = null;
            JSONObject o = new JSONObject(); o.put("ok", true); return o.toString();
        } catch (Throwable t) { return err(t); }
    }

    private void startServer() throws Exception {
        if (sServer != null) { sHubStarted = true; return; }
        synchronized (SilongNative.class) {
            if (sServer != null) { sHubStarted = true; return; }
            ServerSocket ss = new ServerSocket();
            ss.setReuseAddress(true);
            ss.bind(new InetSocketAddress(HTTP_PORT));
            sServer = ss;
            sHubStarted = true;
            Thread th = new Thread(new Runnable() {
                @Override public void run() {
                    while (sHubStarted && sServer != null && !sServer.isClosed()) {
                        try {
                            final Socket sock = sServer.accept();
                            POOL.execute(new Runnable() { @Override public void run() { handleConn(sock); } });
                        } catch (Throwable t) {
                            if (sServer == null || sServer.isClosed()) break;
                        }
                    }
                }
            }, "SilongLanAccept");
            th.setDaemon(true); th.start();
        }
    }

    private void startUdp() throws Exception {
        if (sUdp != null) return;
        synchronized (SilongNative.class) {
            if (sUdp != null) return;
            final DatagramSocket ds = new DatagramSocket(null);
            ds.setReuseAddress(true);
            ds.setBroadcast(true);
            ds.bind(new InetSocketAddress(UDP_PORT));
            sUdp = ds;
            Thread th = new Thread(new Runnable() {
                @Override public void run() {
                    byte[] buf = new byte[1024];
                    while (sHubStarted && sUdp != null && !sUdp.isClosed()) {
                        try {
                            DatagramPacket p = new DatagramPacket(buf, buf.length);
                            ds.receive(p);
                            String msg = new String(p.getData(), p.getOffset(), p.getLength(), "UTF-8");
                            if (!msg.startsWith("SILONG_DISCOVER")) continue;
                            JSONObject o = infoObj();
                            o.put("type", "silong_hub");
                            byte[] out = o.toString().getBytes("UTF-8");
                            ds.send(new DatagramPacket(out, out.length, p.getAddress(), p.getPort()));
                        } catch (Throwable t) {
                            if (sUdp == null || sUdp.isClosed()) break;
                        }
                    }
                }
            }, "SilongUdpResponder");
            th.setDaemon(true); th.start();
        }
    }

    @JavascriptInterface
    public String discoverPeers(String timeoutMs) {
        JSONArray arr = new JSONArray();
        DatagramSocket sock = null;
        try {
            ensurePairCode(ctx());
            sock = new DatagramSocket();
            sock.setBroadcast(true);
            sock.setSoTimeout(500);
            byte[] req = "SILONG_DISCOVER_V1".getBytes("UTF-8");
            DatagramPacket p = new DatagramPacket(req, req.length, InetAddress.getByName("255.255.255.255"), UDP_PORT);
            sock.send(p);
            Map<String, JSONObject> seen = new HashMap<String, JSONObject>();
            long end = System.currentTimeMillis() + 1600;
            byte[] buf = new byte[2048];
            while (System.currentTimeMillis() < end) {
                try {
                    DatagramPacket rp = new DatagramPacket(buf, buf.length);
                    sock.receive(rp);
                    String s = new String(rp.getData(), rp.getOffset(), rp.getLength(), "UTF-8");
                    JSONObject o = new JSONObject(s);
                    if (!"silong_hub".equals(o.optString("type"))) continue;
                    String ip = rp.getAddress().getHostAddress();
                    if (ip.equals(localIp())) continue;
                    o.put("ip", ip);
                    seen.put(ip + ":" + o.optInt("port", HTTP_PORT), o);
                } catch (SocketTimeoutException te) {
                    // keep listening until window ends
                } catch (Throwable t) { break; }
            }
            for (JSONObject o : seen.values()) arr.put(o);
        } catch (Throwable t) {
        } finally { try { if (sock != null) sock.close(); } catch (Throwable t) {} }
        try { JSONObject out = new JSONObject(); out.put("ok", true); out.put("peers", arr); return out.toString(); } catch (Throwable t) { return "{\"ok\":true,\"peers\":[]}"; }
    }

    @JavascriptInterface
    public void openAccessibilitySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx().startActivity(i);
        } catch (Throwable t) {}
    }

    @JavascriptInterface
    public boolean isAccessibilityEnabled() { return SilongControlService.isReady(); }

    @JavascriptInterface
    public void openExternal(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx().startActivity(i);
        } catch (Throwable t) {}
    }

    @JavascriptInterface
    public String setSecurity(String json) {
        SilongSecurity.applyJson(ctx(), json);
        return SilongSecurity.securityJson(ctx());
    }

    @JavascriptInterface
    public String getSecurity() { return SilongSecurity.securityJson(ctx()); }

    /** 兼容局域网页面：url 形如 http://ip:port/files/upload?name=x&code=xxx，上传到对方接收站；否则保存到本机。 */
    @JavascriptInterface
    public String uploadBase64(String url, String name, String base64, String code) {
        HttpURLConnection c = null;
        try {
            String data = base64 == null ? "" : base64;
            int comma = data.indexOf(',');
            if (comma >= 0 && data.startsWith("data:")) data = data.substring(comma + 1);
            byte[] bytes = Base64.decode(data, Base64.DEFAULT);
            if (url != null && url.startsWith("http")) {
                c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(60000);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(bytes.length);
                c.setRequestProperty("Content-Type", "application/octet-stream");
                if (code != null) c.setRequestProperty("X-Silong-Code", code);
                OutputStream os = c.getOutputStream(); os.write(bytes); os.flush(); os.close();
                int sc = c.getResponseCode();
                JSONObject o = new JSONObject(); o.put("ok", sc >= 200 && sc < 300); o.put("status", sc);
                return o.toString();
            }
            File f = new File(shareDir(ctx()), safeName(name));
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(bytes); fo.close();
            JSONObject o = new JSONObject(); o.put("ok", true); o.put("path", f.getAbsolutePath()); o.put("size", f.length());
            return o.toString();
        } catch (Throwable t) { return err(t); } finally { try { if (c != null) c.disconnect(); } catch (Throwable t) {} }
    }

    @JavascriptInterface
    public String httpPutBase64(String url, String headersJson, String base64) {
        HttpURLConnection c = null;
        try {
            String data = base64 == null ? "" : base64;
            byte[] bytes = Base64.decode(data, Base64.NO_WRAP);
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(120000);
            c.setRequestMethod("PUT");
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(bytes.length);
            c.setRequestProperty("Content-Type", "application/octet-stream");
            if (headersJson != null && headersJson.startsWith("{")) {
                JSONObject h = new JSONObject(headersJson);
                java.util.Iterator<String> it = h.keys();
                while (it.hasNext()) { String k = it.next(); c.setRequestProperty(k, h.optString(k)); }
            }
            OutputStream os = c.getOutputStream(); os.write(bytes); os.flush(); os.close();
            int sc = c.getResponseCode();
            JSONObject o = new JSONObject(); o.put("ok", sc >= 200 && sc < 300); o.put("status", sc);
            return o.toString();
        } catch (Throwable t) { return err(t); } finally { try { if (c != null) c.disconnect(); } catch (Throwable t) {} }
    }

    @JavascriptInterface
    public String saveTextFile(String name, String text) {
        try {
            String n = safeName(name);
            File f = new File(shareDir(ctx()), n);
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(String.valueOf(text == null ? "" : text).getBytes("UTF-8")); fo.close();
            JSONObject o = new JSONObject(); o.put("ok", true); o.put("path", f.getAbsolutePath());
            return o.toString();
        } catch (Throwable t) { return err(t); }
    }

    @JavascriptInterface
    public String fetchBase64(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000); c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 SilongResource/10.7");
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            JSONObject o = new JSONObject();
            o.put("ok", code >= 200 && code < 400);
            o.put("status", code);
            o.put("mime", String.valueOf(c.getContentType()));
            o.put("base64", Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP));
            return o.toString();
        } catch (Throwable t) { return err(t); } finally { try { if (c != null) c.disconnect(); } catch (Throwable t) {} }
    }

    @JavascriptInterface
    public String downloadUrl(String url, String name, String extra) {
        HttpURLConnection c = null;
        try {
            String n = safeName(name == null || name.trim().isEmpty() ? ("file_" + System.currentTimeMillis()) : name);
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(15000); c.setReadTimeout(60000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 SilongResource/10.7");
            int code = c.getResponseCode();
            if (code < 200 || code >= 400) throw new Exception("HTTP " + code);
            File f = new File(shareDir(ctx()), n);
            File tmp = new File(f.getAbsolutePath() + ".part");
            InputStream in = c.getInputStream();
            FileOutputStream fo = new FileOutputStream(tmp);
            byte[] buf = new byte[65536]; int r; long total = 0;
            while ((r = in.read(buf)) > 0) { fo.write(buf, 0, r); total += r; }
            fo.flush(); fo.close(); in.close();
            if (!tmp.renameTo(f)) { tmp.delete(); throw new Exception("写入失败"); }
            JSONObject o = new JSONObject(); o.put("ok", true); o.put("path", f.getAbsolutePath()); o.put("size", total);
            return o.toString();
        } catch (Throwable t) { return err(t); } finally { try { if (c != null) c.disconnect(); } catch (Throwable t) {} }
    }

    /* ======================== 10.7.1 原生设置 / 原生下载 / 本地模型桥 ======================== */
    @JavascriptInterface
    public void openNativeSettings() {
        try {
            final Activity a = act;
            if (a == null) return;
            a.runOnUiThread(new Runnable() { @Override public void run() { SilongNativeCenter.open(a); } });
        } catch (Throwable t) {}
    }

    @JavascriptInterface
    public String getDownloadConfig() { return SilongDownloadEngine.configJson(ctx()); }

    @JavascriptInterface
    public String setDownloadConfig(String json) {
        try {
            JSONObject o = new JSONObject(json == null ? "{}" : json);
            int th = o.optInt("threads", SilongDownloadEngine.threads(ctx()));
            String dir = o.optString("dir", "");
            return SilongDownloadEngine.setConfig(ctx(), th, dir);
        } catch (Throwable t) { return "{\"ok\":false}"; }
    }

    @JavascriptInterface
    public void showToast(final String msg) {
        try {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                @Override public void run() { try { android.widget.Toast.makeText(ctx(), msg == null ? "" : msg, android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {} }
            });
        } catch (Throwable ignore) {}
    }

    @JavascriptInterface
    public String nativeDownloadStart(String url, String name) { return SilongDownloadEngine.startAny(ctx(), url, name); }

    @JavascriptInterface
    public String nativeDownloadList() { return SilongDownloadEngine.listJson(); }

    @JavascriptInterface
    public String nativeDownloadAction(String id, String action) {
        try {
            String type = "http";
            JSONObject all = new JSONObject(SilongDownloadEngine.listJson());
            JSONArray arr = all.optJSONArray("tasks");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject t = arr.optJSONObject(i);
                    if (t != null && id.equals(t.optString("id"))) { type = t.optString("type", "http"); break; }
                }
            }
            String act = action == null ? "" : action.toLowerCase(Locale.ROOT);
            if ("bt".equals(type)) {
                if ("pause".equals(act)) return SilongTorrentEngine.pause(id);
                if ("resume".equals(act) || "continue".equals(act)) return SilongTorrentEngine.resume(id);
                return SilongTorrentEngine.remove(id);
            }
            if ("pause".equals(act)) return SilongDownloadEngine.pause(id);
            if ("resume".equals(act) || "continue".equals(act)) return SilongDownloadEngine.resume(ctx(), id);
            return SilongDownloadEngine.remove(id);
        } catch (Throwable t) { return "{\"ok\":false}"; }
    }

        @JavascriptInterface
    public String panParse(String input, String passcode, String pdirFid) { return SilongPanDownloader.parseShare(ctx(), input, passcode, pdirFid); }

    @JavascriptInterface
    public String panDownload(String input, String passcode, String pdirFid, String fid, String token, String name) { return SilongPanDownloader.downloadShare(ctx(), input, passcode, pdirFid, fid, token, name); }

    @JavascriptInterface
    public String panDirectDownload(String url, String name) { return SilongPanDownloader.directDownload(ctx(), url, name); }

    @JavascriptInterface
    public String panLogin(String kind) { return SilongPanDownloader.openLogin(act, kind); }

    @JavascriptInterface
    public String panAuthStatus() { return SilongPanDownloader.authStatus(ctx()); }

    @JavascriptInterface
    public String panLogout(String kind) { return SilongPanDownloader.logout(ctx(), kind); }

@JavascriptInterface
    public String getLlmConfig() {
        try {
            android.content.SharedPreferences tp = ctx().getSharedPreferences("tavern_prefs", Context.MODE_PRIVATE);
            android.content.SharedPreferences ap = ctx().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("ctx", tp.getInt("ctx", 1024));
            o.put("threads", tp.getInt("threads", 4));
            o.put("max_tokens", tp.getInt("max_tokens", 0));
            o.put("gpu", ap.getInt("slx_llm_gpu", -1));
            o.put("batch", ap.getInt("slx_llm_batch", 256));
            o.put("kv", ap.getString("slx_llm_kv", "f16"));
            o.put("flash_attn", ap.getBoolean("slx_llm_flash", false));
            o.put("cache_k", ap.getString("slx_llm_cache_k", "f16"));
            o.put("cache_v", ap.getString("slx_llm_cache_v", "f16"));
            o.put("forget", ap.getBoolean("slx_llm_forget", false));
            o.put("compress_ratio", Math.max(50, Math.min(98, tp.getInt("compress_ratio", 90))));
            return o.toString();
        } catch (Throwable t) { return "{\"ok\":false}"; }
    }

    @JavascriptInterface
    public String setLlmConfig(String json) {
        try {
            JSONObject o = new JSONObject(json == null ? "{}" : json);
            int c = Math.max(1024, Math.min(8192, o.optInt("ctx", 1024)));
            int th = Math.max(1, Math.min(8, o.optInt("threads", 4)));
            int maxTok = Math.max(0, Math.min(8192, o.optInt("max_tokens", 0)));
            if (maxTok > 0) c = Math.max(c, Math.min(8192, maxTok + 1024));
            int gpu = Math.max(-1, Math.min(999, o.optInt("gpu", -1)));
            int batch = Math.max(32, Math.min(2048, o.optInt("batch", 256)));
            String kv = o.optString("kv", "f16").toLowerCase(Locale.ROOT);
            if (!("stable".equals(kv) || "q8_0".equals(kv) || "f16".equals(kv))) kv = "f16";
            String ck = o.optString("cache_k", "f16").toLowerCase(Locale.ROOT);
            String cv = o.optString("cache_v", "f16").toLowerCase(Locale.ROOT);
            if (!java.util.Arrays.asList("f16","q8_0","q4_0","q5_0","q5_1","q4_1","f32").contains(ck)) ck = "f16";
            if (!java.util.Arrays.asList("f16","q8_0","q4_0","q5_0","q5_1","q4_1","f32").contains(cv)) cv = "f16";
            int cr = Math.max(50, Math.min(98, o.optInt("compress_ratio", 90)));
            ctx().getSharedPreferences("tavern_prefs", Context.MODE_PRIVATE).edit().putInt("ctx", c).putInt("threads", th).putInt("max_tokens", maxTok).putInt("compress_ratio", cr).putBoolean("cfg_v13", true).putBoolean("cfg_v15", true).putBoolean("cfg_v17", true).apply();
            ctx().getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().putInt("slx_llm_gpu", gpu).putInt("slx_llm_batch", batch).putString("slx_llm_kv", kv).putBoolean("slx_llm_flash", o.optBoolean("flash_attn", false)).putString("slx_llm_cache_k", ck).putString("slx_llm_cache_v", cv).putBoolean("slx_llm_forget", false).apply();
            return getLlmConfig();
        } catch (Throwable t) { return "{\"ok\":false}"; }
    }

    private static String err(Throwable t) {
        try {
            JSONObject o = new JSONObject(); o.put("ok", false); o.put("error", t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()));
            return o.toString();
        } catch (Throwable e) { return "{\"ok\":false}"; }
    }

    /* ======================== 局域网 HTTP 服务 ======================== */
    private void handleConn(Socket sock) {
        try {
            sock.setSoTimeout(20000);
            InputStream rawIn = sock.getInputStream();
            BufferedInputStream in = new BufferedInputStream(rawIn);
            String reqLine = readLine(in);
            if (reqLine == null || reqLine.isEmpty()) { sock.close(); return; }
            String[] parts = reqLine.split(" ");
            String method = parts.length > 0 ? parts[0].toUpperCase(Locale.ROOT) : "GET";
            String target = parts.length > 1 ? parts[1] : "/";
            Map<String, String> headers = new HashMap<String, String>();
            String line;
            while ((line = readLine(in)) != null && !line.isEmpty()) {
                int idx = line.indexOf(':');
                if (idx > 0) headers.put(line.substring(0, idx).trim().toLowerCase(Locale.ROOT), line.substring(idx + 1).trim());
            }
            int clen = 0;
            try { clen = Integer.parseInt(headers.get("content-length")); } catch (Throwable t) {}
            if (clen < 0) clen = 0;
            if (clen > 200 * 1024 * 1024) { sendJson(sock, 413, "{\"ok\":false,\"error\":\"body too large\"}"); return; }
            byte[] body = new byte[clen];
            int read = 0;
            while (read < clen) {
                int r = in.read(body, read, clen - read);
                if (r < 0) break;
                read += r;
            }
            URI2 uri = parseTarget(target);
            String path = uri.path;
            OutputStream out = sock.getOutputStream();
            if ("OPTIONS".equals(method)) { send(out, 204, "text/plain", new byte[0], true); return; }
            if ("/ping".equals(path)) {
                JSONObject o = infoObj(); o.put("type", "silong_hub");
                sendJsonOut(out, 200, o.toString()); return;
            }
            if ("/".equals(path) && "GET".equals(method)) {
                send(out, 200, "text/html; charset=utf-8", lanPageHtml().getBytes("UTF-8"), true); return;
            }
            if ("/screen.jpg".equals(path)) {
                if (!auth(uri)) { sendJsonOut(out, 401, "{\"ok\":false,\"error\":\"配对码错误\"}"); return; }
                if (!SilongControlService.isReady()) { sendJsonOut(out, 503, "{\"ok\":false,\"error\":\"请先在手机上开启无障碍服务\"}"); return; }
                byte[] jpg = SilongControlService.captureJpeg(4500);
                if (jpg == null) { sendJsonOut(out, 502, "{\"ok\":false,\"error\":\"截屏失败\"}"); return; }
                send(out, 200, "image/jpeg", jpg, true); return;
            }
            if ("/tap".equals(path) || "/swipe".equals(path) || "/key".equals(path) || "/shell".equals(path)) {
                if (!auth(uri)) { sendJsonOut(out, 401, "{\"ok\":false,\"error\":\"配对码错误\"}"); return; }
                if ("/tap".equals(path)) {
                    float x = f(uri.q.get("x")), y = f(uri.q.get("y"));
                    boolean ok = SilongControlService.tap(x, y);
                    sendJsonOut(out, 200, "{\"ok\":" + ok + "}"); return;
                }
                if ("/swipe".equals(path)) {
                    float x1 = f(uri.q.get("x1")), y1 = f(uri.q.get("y1")), x2 = f(uri.q.get("x2")), y2 = f(uri.q.get("y2"));
                    long dur = (long) f(uri.q.get("dur")); if (dur <= 0) dur = 260;
                    boolean ok = SilongControlService.swipe(x1, y1, x2, y2, dur);
                    sendJsonOut(out, 200, "{\"ok\":" + ok + "}"); return;
                }
                if ("/key".equals(path)) {
                    String k = uri.q.get("code") == null ? "" : uri.q.get("code").toLowerCase(Locale.ROOT);
                    boolean ok = false;
                    if ("back".equals(k)) ok = SilongControlService.globalAction(AccessibilityService_ACTION_BACK);
                    else if ("home".equals(k)) ok = SilongControlService.globalAction(AccessibilityService_ACTION_HOME);
                    else if ("recents".equals(k)) ok = SilongControlService.globalAction(AccessibilityService_ACTION_RECENTS);
                    else if ("notifications".equals(k)) ok = SilongControlService.globalAction(AccessibilityService_ACTION_NOTIFICATIONS);
                    else if (k.matches("[0-9]+")) ok = SilongControlService.globalAction(2); // 自动 try 常用按键
                    if (!ok) { try { ok = exec(new String[]{"sh", "-c", "input keyevent " + safeKey(k)}).contains(""); } catch (Throwable t) {} }
                    sendJsonOut(out, 200, "{\"ok\":" + ok + "}"); return;
                }
                if ("/shell".equals(path)) {
                    String cmd = new String(body, "UTF-8");
                    String outStr = exec(new String[]{"sh", "-c", cmd});
                    JSONObject o = new JSONObject(); o.put("ok", true); o.put("output", outStr);
                    sendJsonOut(out, 200, o.toString()); return;
                }
            }
            if (path.startsWith("/files/")) {
                if (!auth(uri)) { sendJsonOut(out, 401, "{\"ok\":false,\"error\":\"配对码错误\"}"); return; }
                File dir = shareDir(ctx());
                if ("/files/list".equals(path)) {
                    JSONArray arr = new JSONArray();
                    File[] fs = dir.listFiles();
                    if (fs != null) {
                        for (File f : fs) {
                            if (f.getName().endsWith(".part")) continue;
                            JSONObject o = new JSONObject();
                            o.put("name", f.getName()); o.put("dir", f.isDirectory()); o.put("size", f.length()); o.put("mtime", f.lastModified());
                            arr.put(o);
                        }
                    }
                    JSONObject wrap = new JSONObject(); wrap.put("ok", true); wrap.put("files", arr);
                    sendJsonOut(out, 200, wrap.toString()); return;
                }
                if ("/files/get".equals(path)) {
                    String nmRaw = uri.q.get("name");
                    if (nmRaw == null && uri.q.get("path") != null) { String pp = uri.q.get("path"); int slash = pp.lastIndexOf('/'); nmRaw = slash >= 0 ? pp.substring(slash + 1) : pp; }
                    String nm = safeName(nmRaw);
                    File f = new File(dir, nm);
                    if (!f.exists() || !f.isFile()) { sendJsonOut(out, 404, "{\"ok\":false,\"error\":\"not found\"}"); return; }
                    FileInputStream fi = new FileInputStream(f);
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[32768]; int r; while ((r = fi.read(buf)) > 0) bos.write(buf, 0, r); fi.close();
                    send(out, 200, "application/octet-stream", bos.toByteArray(), true); return;
                }
                if ("/files/upload".equals(path)) {
                    String nm = safeName(uri.q.get("name"));
                    File f = new File(dir, nm);
                    FileOutputStream fo = new FileOutputStream(f);
                    fo.write(body); fo.close();
                    JSONObject o = new JSONObject(); o.put("ok", true); o.put("name", nm); o.put("size", f.length());
                    sendJsonOut(out, 200, o.toString()); return;
                }
            }
            sendJsonOut(out, 404, "{\"ok\":false,\"error\":\"not found\"}");
        } catch (Throwable t) {
            try { sock.close(); } catch (Throwable e) {}
        } finally {
            try { sock.close(); } catch (Throwable e) {}
        }
    }

    private static final int AccessibilityService_ACTION_BACK = 2;
    private static final int AccessibilityService_ACTION_HOME = 3;
    private static final int AccessibilityService_ACTION_RECENTS = 6;
    private static final int AccessibilityService_ACTION_NOTIFICATIONS = 4;

    private static String safeKey(String k) {
        if (k == null) return "3";
        if (k.matches("[a-z0-9_]+")) return k.toUpperCase(Locale.ROOT);
        return "3";
    }

    private static String exec(String[] cmd) {
        try {
            Process p = Runtime.getRuntime().exec(cmd);
            InputStream in = p.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096]; int n;
            long end = System.currentTimeMillis() + 8000;
            while (System.currentTimeMillis() < end) {
                if (in.available() > 0) { n = in.read(buf); if (n > 0) bos.write(buf, 0, n); }
                else { try { if (p.exitValue() >= 0) break; } catch (Exception e) {} try { Thread.sleep(30); } catch (Exception e) {} }
                if (bos.size() > 200000) break;
            }
            p.destroy();
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable t) { return ""; }
    }

    private synchronized boolean auth(URI2 u) {
        if (System.currentTimeMillis() < sLockUntil) return false;
        boolean ok = codeOk(u);
        if (ok) {
            sBadCode = 0;
        } else {
            sBadCode++;
            if (sBadCode >= 5) {
                sBadCode = 0;
                sLockUntil = System.currentTimeMillis() + 600000L; // 连续 5 次错误锁定 10 分钟
            }
        }
        return ok;
    }

    private boolean codeOk(URI2 u) {
        ensurePairCode(ctx());
        String t = u.q.get("token");
        if (t == null) t = u.q.get("code");
        return t != null && sPairCode != null && t.equals(sPairCode);
    }

    private static float f(String s) { try { return Float.parseFloat(s); } catch (Throwable t) { return 0f; } }

    private static String readLine(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) >= 0) {
            if (b == '\n') break;
            if (b != '\r') bos.write(b);
            if (bos.size() > 16384) break;
        }
        if (b < 0 && bos.size() == 0) return null;
        return new String(bos.toByteArray(), "ISO-8859-1");
    }

    private static void sendJson(Socket s, int code, String json) {
        try { send(s.getOutputStream(), code, "application/json; charset=utf-8", json.getBytes("UTF-8"), true); } catch (Throwable t) {}
    }
    private static void sendJsonOut(OutputStream out, int code, String json) {
        try { send(out, code, "application/json; charset=utf-8", json.getBytes("UTF-8"), true); } catch (Throwable t) {}
    }
    private static void send(OutputStream out, int code, String type, byte[] body, boolean cors) {
        try {
            StringBuilder h = new StringBuilder();
            h.append("HTTP/1.1 ").append(code).append(" ").append(code == 200 ? "OK" : code == 204 ? "No Content" : "Status").append("\r\n");
            h.append("Content-Type: ").append(type).append("\r\n");
            h.append("Content-Length: ").append(body.length).append("\r\n");
            h.append("Cache-Control: no-store\r\n");
            if (cors) {
                h.append("Access-Control-Allow-Origin: *\r\n");
                h.append("Access-Control-Allow-Methods: GET,POST,PUT,OPTIONS\r\n");
                h.append("Access-Control-Allow-Headers: *\r\n");
                h.append("Access-Control-Expose-Headers: Content-Length,Content-Disposition\r\n");
            }
            h.append("Connection: close\r\n\r\n");
            out.write(h.toString().getBytes("UTF-8"));
            if (body.length > 0) out.write(body);
            out.flush();
        } catch (Throwable t) {}
    }

    private String lanPageHtml() {
        return "<!doctype html><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>巳泷互传</title>" +
            "<body style='margin:0;background:#0b0618;color:#efe9fb;font-family:system-ui;padding:22px'><h2 style='margin:0 0 6px'>巳泷互传 · 局域网文件站</h2>" +
            "<p style='color:#a99cc6;font-size:13px'>支持 LocalSend 风格 HTTP 互传，上传文件保存到手机 Download/SilongShare。</p>" +
            "<form method='POST' action='/files/upload' enctype='multipart/form-data' style='display:none'></form>" +
            "<input id='f' type='file' multiple><button onclick='up()' style='margin-left:8px;padding:8px 14px;border-radius:8px;border:0;background:#7c3aed;color:#fff'>上传</button>" +
            "<p id='msg' style='font-size:12px;color:#c9a7ff'></p><script>" +
            "const code=new URLSearchParams(location.search).get('token')||'';window.SILONG_TOKEN=code;" +
            "async function up(){const fs=document.getElementById('f').files;for(const f of fs){document.getElementById('msg').textContent='上传中 '+f.name;const r=await fetch('/files/upload?token='+encodeURIComponent(window.SILONG_TOKEN||prompt('输入手机上的6位配对码')||'')+'&name='+encodeURIComponent(f.name),{method:'POST',body:f});document.getElementById('msg').textContent=r.ok?'完成：'+f.name:'失败';}}" +
            "</script></body>";
    }

    private static class URI2 {
        String path = "/";
        Map<String, String> q = new HashMap<String, String>();
    }

    private static URI2 parseTarget(String target) {
        URI2 u = new URI2();
        try {
            int qi = target.indexOf('?');
            String p = qi >= 0 ? target.substring(0, qi) : target;
            u.path = p;
            if (qi >= 0) {
                String qs = target.substring(qi + 1);
                for (String pair : qs.split("&")) {
                    int e = pair.indexOf('=');
                    if (e > 0) u.q.put(URLDecoder.decode(pair.substring(0, e), "UTF-8"), URLDecoder.decode(pair.substring(e + 1), "UTF-8"));
                    else if (!pair.isEmpty()) u.q.put(URLDecoder.decode(pair, "UTF-8"), "");
                }
            }
        } catch (Throwable t) {}
        return u;
    }
}
