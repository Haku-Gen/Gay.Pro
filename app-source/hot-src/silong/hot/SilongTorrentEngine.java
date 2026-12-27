package silong.hot;
import silong.gay.*;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import com.frostwire.jlibtorrent.AddTorrentParams;
import com.frostwire.jlibtorrent.AlertListener;
import com.frostwire.jlibtorrent.ErrorCode;
import com.frostwire.jlibtorrent.SessionManager;
import com.frostwire.jlibtorrent.Sha1Hash;
import com.frostwire.jlibtorrent.TorrentHandle;
import com.frostwire.jlibtorrent.TorrentInfo;
import com.frostwire.jlibtorrent.TorrentStatus;
import com.frostwire.jlibtorrent.alerts.AddTorrentAlert;
import com.frostwire.jlibtorrent.alerts.Alert;
import com.frostwire.jlibtorrent.alerts.AlertType;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 巳泷原生 BT/磁力引擎（10.7.2）：基于开源 jlibtorrent（libtorrent 1.2.0.18 arm64），
 * Java 原生启动 Session，支持 magnet、.torrent 文件/链接、暂停/继续/删除、进度与速度读取。
 */
public final class SilongTorrentEngine {
    private static final String TAG = "SilongTorrentEngine";
    private static final String[] PUBLIC_TRACKERS = new String[]{
        "udp://tracker.opentrackr.org:1337/announce",
        "udp://open.tracker.cl:1337/announce",
        "udp://tracker.openbittorrent.com:6969/announce",
        "udp://exodus.desync.com:6969/announce",
        "udp://tracker.torrent.eu.org:451/announce"
    };
    private static final Map<String, TTask> TASKS = new LinkedHashMap<String, TTask>();
    private static SessionManager session;
    private static boolean started = false;
    private static boolean available = true;
    private static String initError = "";
    private static Context appCtx;

    private SilongTorrentEngine() {}

    private static class TTask {
        String id;       // infohash hex
        String name;
        String url;
        String saveDir;
        String status = "pending";
        String error = "";
        boolean paused = false;
        TorrentHandle handle;
        long total;
        long downloaded;
        double speed;
        long addedAt = System.currentTimeMillis();
    }

    public static boolean isAvailable() { return available; }
    public static String initError() { return initError == null ? "" : initError; }

    private static String normalizeMagnet(String magnet) {
        if (magnet == null) return "";
        String m = magnet.trim();
        if (m.toLowerCase(Locale.ROOT).startsWith("magnet:") && !m.contains("tr=")) {
            StringBuilder sb = new StringBuilder(m);
            for (String tr : PUBLIC_TRACKERS) {
                sb.append(sb.indexOf("?") >= 0 ? "&" : "?").append("tr=").append(Uri.encode(tr));
            }
            return sb.toString();
        }
        return m;
    }

    private static synchronized boolean ensure(final Context c) {
        if (started) return true;
        if (!available) return false;
        try {
            appCtx = c.getApplicationContext();
            session = new SessionManager();
            session.addListener(new AlertListener() {
                @Override public int[] types() {
                    return new int[]{AlertType.ADD_TORRENT.swig(), AlertType.TORRENT_FINISHED.swig(), AlertType.TORRENT_ERROR.swig()};
                }
                @Override public void alert(Alert<?> alert) {
                    try {
                        if (alert instanceof AddTorrentAlert) {
                            AddTorrentAlert a = (AddTorrentAlert) alert;
                            AddTorrentParams p = a.params();
                            Sha1Hash h = p == null ? null : p.infoHash();
                            String hash = h == null ? "" : h.toHex();
                            if (hash == null || hash.isEmpty()) return;
                            TTask t;
                            synchronized (TASKS) {
                                t = TASKS.get(hash);
                                if (t == null) {
                                    t = new TTask();
                                    t.id = hash;
                                    String nm = "";
                                    try { nm = a.torrentName(); } catch (Throwable ignore) {}
                                    if (nm == null || nm.isEmpty()) { try { nm = p.name(); } catch (Throwable ignore) {} }
                                    t.name = (nm == null || nm.isEmpty()) ? hash : nm;
                                    t.status = "downloading";
                                    TASKS.put(hash, t);
                                }
                                t.handle = a.handle();
                            }
                            Log.i(TAG, "torrent added " + hash + " " + t.name);
                        }
                    } catch (Throwable t) { Log.w(TAG, "alert error", t); }
                }
            });
            session.start();
            try { session.startDht(); } catch (Throwable ignore) {}
            try { session.maxConnections(200); } catch (Throwable ignore) {}
            started = true;
            return true;
        } catch (Throwable t) {
            available = false;
            initError = String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage());
            Log.e(TAG, "init failed", t);
            return false;
        }
    }

    public static String start(Context c, final String url, String name, String dir) {
        try {
            if (!ensure(c)) return err("原生 BT 引擎初始化失败：" + initError);
            String u = url == null ? "" : url.trim();
            String low = u.toLowerCase(Locale.ROOT);
            final File saveDir;
            if (dir != null && dir.trim().length() > 0) {
                saveDir = new File(dir.trim());
                if (!saveDir.exists()) saveDir.mkdirs();
            } else saveDir = SilongDownloadEngine.defaultDir(c);
            if (low.startsWith("magnet:")) {
                session.download(normalizeMagnet(u), saveDir);
                return ok("magnet");
            }
            if (low.startsWith("http://") || low.startsWith("https://")) {
                final String nm = name == null ? "" : name;
                Thread th = new Thread(new Runnable() {
                    @Override public void run() {
                        HttpURLConnection conn = null;
                        try {
                            conn = (HttpURLConnection) new URL(url).openConnection();
                            conn.setInstanceFollowRedirects(true);
                            conn.setConnectTimeout(20000); conn.setReadTimeout(60000);
                            conn.setRequestProperty("User-Agent", "Mozilla/5.0 SilongResource/10.8.1");
                            int code = conn.getResponseCode();
                            if (code != 200) throw new Exception("HTTP " + code);
                            InputStream in = conn.getInputStream();
                            ByteArrayOutputStream bos = new ByteArrayOutputStream();
                            byte[] buf = new byte[32768]; int n;
                            while ((n = in.read(buf)) > 0) { bos.write(buf, 0, n); if (bos.size() > 16 * 1024 * 1024) throw new Exception("种子文件过大"); }
                            in.close();
                            TorrentInfo ti = new TorrentInfo(bos.toByteArray());
                            String hash = ti.infoHash().toHex();
                            TTask t;
                            synchronized (TASKS) {
                                t = TASKS.get(hash);
                                if (t == null) { t = new TTask(); t.id = hash; TASKS.put(hash, t); }
                                t.url = url;
                                t.name = (nm == null || nm.isEmpty() || !nm.toLowerCase(Locale.ROOT).endsWith(".torrent")) ? (nm == null || nm.isEmpty() ? hash : nm) : nm.substring(0, nm.length() - 8);
                                t.saveDir = saveDir.getAbsolutePath();
                                t.status = "downloading";
                                t.error = "";
                            }
                            session.download(ti, saveDir);
                            try {
                                TorrentHandle h = session.find(ti.infoHash());
                                if (h != null) synchronized (TASKS) { t.handle = h; }
                            } catch (Throwable ignore) {}
                            Log.i(TAG, "torrent file added " + hash + " " + t.name);
                        } catch (Throwable e) {
                            String msg = String.valueOf(e.getMessage() == null ? e.toString() : e.getMessage());
                            synchronized (TASKS) {
                                TTask t = new TTask(); t.id = "file" + System.currentTimeMillis(); t.name = nm == null || nm.isEmpty() ? url : nm;
                                t.url = url; t.status = "error"; t.error = msg; t.saveDir = saveDir.getAbsolutePath();
                                TASKS.put(t.id, t);
                            }
                        } finally { try { if (conn != null) conn.disconnect(); } catch (Throwable ignore) {} }
                    }
                }, "SilongTorrentFetch");
                th.setDaemon(true); th.start();
                return ok("torrent");
            }
            return err("仅支持 magnet 或 .torrent 链接");
        } catch (Throwable t) { return err(String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage())); }
    }

    public static String startExternal(Context c, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return ok("external");
        } catch (Throwable t) { return err("未找到可处理该链接的下载器"); }
    }

    public static String pause(String id) {
        synchronized (TASKS) {
            TTask t = TASKS.get(id);
            if (t == null || t.handle == null) return err("任务不存在");
            try { t.handle.pause(); t.paused = true; t.status = "paused"; t.speed = 0; return ok(id); }
            catch (Throwable e) { return err(String.valueOf(e.getMessage())); }
        }
    }

    public static String resume(String id) {
        synchronized (TASKS) {
            TTask t = TASKS.get(id);
            if (t == null || t.handle == null) return err("任务不存在");
            try { t.handle.resume(); t.paused = false; t.status = "downloading"; return ok(id); }
            catch (Throwable e) { return err(String.valueOf(e.getMessage())); }
        }
    }

    public static String remove(String id) {
        synchronized (TASKS) {
            TTask t = TASKS.remove(id);
            if (t == null) return err("任务不存在");
            try { if (session != null && t.handle != null) session.remove(t.handle); } catch (Throwable ignore) {}
            return ok(id);
        }
    }

    public static String listJson() {
        JSONArray arr = new JSONArray();
        synchronized (TASKS) {
            List<TTask> list = new ArrayList<TTask>(TASKS.values());
            java.util.Collections.reverse(list);
            for (TTask t : list) arr.put(json(t));
        }
        return arr.toString();
    }

    private static JSONObject json(TTask t) {
        JSONObject o = new JSONObject();
        try {
            if (t.handle != null) {
                try {
                    TorrentStatus st = t.handle.status();
                    if (st != null) {
                        float pr = st.progress();
                        t.total = st.total();
                        t.downloaded = st.totalDone();
                        t.speed = st.downloadRate();
                        try {
                            String nm = st.name();
                            if (nm != null && !nm.isEmpty()) t.name = nm;
                        } catch (Throwable ignore) {}
                        if (st.isFinished()) { t.status = "done"; t.speed = 0; }
                        else if (t.paused) { t.status = "paused"; t.speed = 0; }
                        else {
                            TorrentStatus.State state = st.state();
                            if (state == TorrentStatus.State.FINISHED || state == TorrentStatus.State.SEEDING) { t.status = "done"; t.speed = 0; }
                            else if (state == TorrentStatus.State.DOWNLOADING_METADATA) t.status = "metadata";
                            else t.status = "downloading";
                        }
                        try {
                            ErrorCode ec = st.errorCode();
                            if (ec != null && ec.isError()) { t.error = ec.message(); t.status = "error"; }
                        } catch (Throwable ignore) {}
                        o.put("percent", Math.round(pr * 100));
                    }
                } catch (Throwable ignore) {}
            }
            if (!o.has("percent")) {
                if ("done".equals(t.status)) o.put("percent", 100);
                else if (t.total > 0) o.put("percent", Math.round(t.downloaded * 100.0 / t.total));
                else o.put("percent", 0);
            }
            o.put("id", t.id);
            o.put("type", "bt");
            o.put("name", t.name == null ? t.id : t.name);
            o.put("status", t.status);
            o.put("size", t.total);
            o.put("downloaded", t.downloaded);
            o.put("speed", t.speed);
            o.put("path", t.saveDir == null ? "" : t.saveDir);
            o.put("error", t.error == null ? "" : t.error);
            o.put("addedAt", t.addedAt);
        } catch (Throwable ignore) {}
        return o;
    }

    private static String ok(String id) {
        try { JSONObject o = new JSONObject(); o.put("ok", true); o.put("id", id); o.put("engine", "jlibtorrent"); return o.toString(); }
        catch (Throwable e) { return "{\"ok\":true}"; }
    }

    private static String err(String msg) {
        try { JSONObject o = new JSONObject(); o.put("ok", false); o.put("error", msg == null ? "unknown" : msg); return o.toString(); }
        catch (Throwable e) { return "{\"ok\":false}"; }
    }
}