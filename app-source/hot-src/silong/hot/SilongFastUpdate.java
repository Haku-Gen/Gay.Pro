package silong.hot;
import silong.gay.*;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.util.Log;


import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 10.7 极速更新下载器：复用嗅探下载引擎的多线程 Range 分片与线程数设置
 * （SharedPreferences silong_download_engine / mt_threads，默认 6 线程），
 * 下载完成后校验 ZIP/APK 完整性、包名与签名一致性，再自动唤起安装。
 */
public final class SilongFastUpdate {
    private static final String TAG = "SilongFastUpdate";
    public static final String ACTION_COMPLETE = "silong.gay.download.COMPLETE";
    public static final String ACTION_ERROR = "silong.gay.download.ERROR";
    public static final String ACTION_PROGRESS = "silong.gay.download.PROGRESS";
    private static final String CHANNEL_ID = "bg_download_channel";
    private static final int NOTIFY_ID = 3001;
    private static final int DEFAULT_THREADS = 12;
    private static final AtomicBoolean sCancelled = new AtomicBoolean(false);

    private SilongFastUpdate() {}

    public static void cancel() { sCancelled.set(true); }

    private static int threadCount(Context c) {
        try {
            SharedPreferences sp = c.getApplicationContext().getSharedPreferences("silong_download_engine", 0);
            int n = sp.getInt("mt_threads", DEFAULT_THREADS);
            return Math.max(2, Math.min(64, n));
        } catch (Throwable t) { return DEFAULT_THREADS; }
    }

    private static boolean isCancelled(Object service) {
        if (sCancelled.get()) return true;
        if (service == null) return false;
        try {
            java.lang.reflect.Field f = service.getClass().getDeclaredField("isCancelled");
            f.setAccessible(true);
            return f.getBoolean(service);
        } catch (Throwable t) { return false; }
    }

    private static void send(Context c, String action, String version, Object... kv) {
        try {
            Intent i = new Intent(action);
            i.putExtra("version", version == null ? "" : version);
            for (int k = 0; k + 1 < kv.length; k += 2) {
                String key = String.valueOf(kv[k]);
                Object val = kv[k + 1];
                if (val instanceof String) i.putExtra(key, (String) val);
                else if (val instanceof Long) i.putExtra(key, (Long) val);
                else if (val instanceof Integer) i.putExtra(key, (Integer) val);
                else if (val instanceof Double) i.putExtra(key, (Double) val);
            }
            c.sendBroadcast(i);
        } catch (Throwable t) {}
    }

    private static void notifyProgress(Context c, int percent, String text) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "后台下载", NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("应用更新极速下载进度");
                nm.createNotificationChannel(ch);
                b = new Notification.Builder(c, CHANNEL_ID);
            } else b = new Notification.Builder(c);
            b.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle("正在极速下载更新").setContentText(text)
                .setOngoing(true).setOnlyAlertOnce(true).setProgress(100, Math.max(0, Math.min(100, percent)), false);
            nm.notify(NOTIFY_ID, b.build());
        } catch (Throwable t) {}
    }

    public static void run(Context ctx, String url, String version) {
        sCancelled.set(false);
        File outFile = null;
        File partFile = null;
        final String taskId = "update_" + (version == null ? "" : version);
        final String taskName = "巳泷资源库更新 v" + (version == null ? "" : version) + ".apk";
        long total = -1;
        try {
            Log.i(TAG, "fast update start " + version + " " + url);
            File dir = new File(ctx.getFilesDir(), "updates");
            if (!dir.exists()) dir.mkdirs();
            outFile = new File(dir, "silong_update_v" + version + ".apk");
            partFile = new File(outFile.getAbsolutePath() + ".part");
            if (partFile.exists()) partFile.delete();
            if (outFile.exists()) outFile.delete();
            SilongDownloadEngine.updateExternalTask(taskId, taskName, "running", 0, -1, 0, "", "");

            // 1. 探测大小与是否支持 Range
            HttpURLConnection probe = (HttpURLConnection) new URL(url).openConnection();
            probe.setConnectTimeout(20000);
            probe.setReadTimeout(30000);
            probe.setInstanceFollowRedirects(true);
            probe.setRequestProperty("Range", "bytes=0-0");
            probe.setRequestProperty("User-Agent", "Mozilla/5.0 SilongResource/10.8.1");
            int pcode = probe.getResponseCode();
            String cr = probe.getHeaderField("Content-Range");
            boolean rangeOk = pcode == 206 && cr != null && cr.contains("/");
            if (rangeOk) {
                try { total = Long.parseLong(cr.substring(cr.lastIndexOf('/') + 1).trim()); } catch (Throwable t) { total = -1; }
            }
            if (total <= 0) {
                long cl = probe.getContentLengthLong();
                if (cl > 0) total = cl;
            }
            String finalUrl = probe.getURL().toString();
            probe.disconnect();
            int threads = threadCount(ctx);
            Log.i(TAG, "probe code=" + pcode + " total=" + total + " threads=" + threads + " url=" + finalUrl);
            SilongDownloadEngine.updateExternalTask(taskId, taskName, "running", 0, total > 0 ? total : -1, 0, "", "");

            if (rangeOk && total > 1024 * 1024) {
                // 2. 多线程 Range 分片极速下载
                final File partF = partFile;
                RandomAccessFile raf = new RandomAccessFile(partF, "rw");
                raf.setLength(total);
                raf.close();
                final long totalLen = total;
                final AtomicLong downloaded = new AtomicLong(0);
                final AtomicBoolean failed = new AtomicBoolean(false);
                final String[] lastErr = new String[]{""};
                List<Thread> workers = new ArrayList<Thread>();
                long chunk = (totalLen + threads - 1) / threads;
                final String dlUrl = finalUrl;
                for (int i = 0; i < threads; i++) {
                    final long start = i * chunk;
                    final long end = Math.min(totalLen - 1, start + chunk - 1);
                    if (start > end) break;
                    Thread th = new Thread(new Runnable() {
                        @Override public void run() {
                            RandomAccessFile f = null;
                            HttpURLConnection c = null;
                            try {
                                f = new RandomAccessFile(partF, "rw");
                                f.seek(start);
                                c = (HttpURLConnection) new URL(dlUrl).openConnection();
                                c.setConnectTimeout(20000); c.setReadTimeout(60000);
                                c.setRequestProperty("Range", "bytes=" + start + "-" + end);
                                c.setRequestProperty("User-Agent", "Mozilla/5.0 SilongResource/10.8.1");
                                c.setRequestProperty("Accept-Encoding", "identity");
                                int code = c.getResponseCode();
                                if (code != 206 && code != 200) throw new Exception("HTTP " + code);
                                InputStream in = c.getInputStream();
                                byte[] buf = new byte[65536];
                                long remain = end - start + 1;
                                if (code == 200) {
                                    // 服务器忽略 Range：只让 0 号线程从头顺序写
                                    if (start != 0) { in.close(); return; }
                                    f.seek(0);
                                    int n;
                                    while ((n = in.read(buf)) > 0) {
                                        if (sCancelled.get()) break;
                                        f.write(buf, 0, n); downloaded.addAndGet(n);
                                    }
                                } else {
                                    while (remain > 0) {
                                        if (sCancelled.get()) break;
                                        int want = (int) Math.min(buf.length, remain);
                                        int n = in.read(buf, 0, want);
                                        if (n < 0) throw new Exception("分片提前结束");
                                        f.write(buf, 0, n);
                                        remain -= n;
                                        downloaded.addAndGet(n);
                                    }
                                }
                                in.close();
                            } catch (Throwable t) {
                                failed.set(true); lastErr[0] = String.valueOf(t.getMessage());
                            } finally {
                                try { if (f != null) f.close(); } catch (Throwable t) {}
                                try { if (c != null) c.disconnect(); } catch (Throwable t) {}
                            }
                        }
                    }, "SilongFastPart-" + i);
                    th.setDaemon(true);
                    workers.add(th); th.start();
                }
                long lastNotify = 0, lastBytes = 0;
                while (true) {
                    boolean alive = false;
                    for (Thread th : workers) if (th.isAlive()) { alive = true; break; }
                    long now = System.currentTimeMillis();
                    long got = downloaded.get();
                    if (now - lastNotify > 450) {
                        int pct = totalLen > 0 ? (int) Math.min(100, got * 100 / totalLen) : 0;
                        double speed = (now - lastNotify) > 0 ? (got - lastBytes) * 1000.0 / (now - lastNotify) : 0;
                        send(ctx, ACTION_PROGRESS, version, "downloaded", got, "total", totalLen, "percent", pct, "speed", speed);
                        notifyProgress(ctx, pct, pct + "% · " + fmt(speed) + "/s · " + threads + " 线程极速下载");
                        SilongDownloadEngine.updateExternalTask(taskId, taskName, "running", got, totalLen, speed, "", "");
                        lastNotify = now; lastBytes = got;
                    }
                    if (sCancelled.get()) { failed.set(true); lastErr[0] = "已取消"; break; }
                    if (!alive) break;
                    try { Thread.sleep(120); } catch (InterruptedException ie) {}
                }
                for (Thread th : workers) { try { th.join(3000); } catch (Throwable t) {} }
                if (failed.get() || isCancelled(null)) {
                    long got = downloaded.get();
                    if (!"已取消".equals(lastErr[0]) && got < totalLen * 98 / 100) throw new Exception("分片下载失败：" + lastErr[0]);
                }
                long got = downloaded.get();
                if (got < totalLen) {
                    // 失败尝试回退单线程重下，确保最终 APK 完整
                    Log.w(TAG, "range result incomplete " + got + "/" + totalLen + ", fallback single stream");
                    singleDownload(url, partFile, ctx, version, total, taskId, taskName);
                }
            } else {
                singleDownload(url, partFile, ctx, version, total, taskId, taskName);
            }

            // 3. 完整性 + 包名/签名校验
            long fsize = partFile.length();
            if (total > 0 && fsize != total) throw new Exception("文件大小不一致 " + fsize + "/" + total);
            verifyApk(ctx, partFile, version);
            if (outFile.exists()) outFile.delete();
            if (!partFile.renameTo(outFile)) throw new Exception("重命名失败");
            Log.i(TAG, "fast update complete " + outFile.getAbsolutePath() + " size=" + fsize);
            SilongDownloadEngine.updateExternalTask(taskId, taskName, "done", fsize, fsize, 0, outFile.getAbsolutePath(), "");
            complete(ctx, outFile, version);
        } catch (Throwable t) {
            Log.e(TAG, "fast update failed", t);
            try {
                String em = t.getMessage() == null ? t.toString() : t.getMessage();
                SilongDownloadEngine.updateExternalTask(taskId, taskName, "error", -1, total > 0 ? total : -1, 0, "", em);
            } catch (Throwable ignore) {}
            try { if (partFile != null && partFile.exists()) partFile.delete(); } catch (Throwable e) {}
            send(ctx, ACTION_ERROR, version, "error_msg", String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage()));
            try { NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE); if (nm != null) nm.cancel(NOTIFY_ID); } catch (Throwable e) {}
        } finally {
            try {
                Intent stop = new Intent(ctx, Class.forName("silong.gay.MainActivity$BackgroundDownloadService"));
                ctx.stopService(stop);
            } catch (Throwable t) {}
        }
    }

    private static void singleDownload(String url, File partFile, Context ctx, String version, long total, String taskId, String taskName) throws Exception {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(20000); c.setReadTimeout(60000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 SilongResource/10.8.1");
            int code = c.getResponseCode();
            if (code != 200 && code != 206) throw new Exception("HTTP " + code);
            InputStream in = c.getInputStream();
            FileOutputStream fo = new FileOutputStream(partFile);
            byte[] buf = new byte[65536]; int n; long got = 0, lastNotify = 0, lastBytes = 0;
            long startAt = System.currentTimeMillis();
            SilongDownloadEngine.updateExternalTask(taskId, taskName, "running", 0, total > 0 ? total : -1, 0, "", "");
            while ((n = in.read(buf)) > 0) {
                if (sCancelled.get()) throw new Exception("已取消");
                fo.write(buf, 0, n); got += n;
                long now = System.currentTimeMillis();
                if (now - lastNotify > 450) {
                    int pct = total > 0 ? (int) Math.min(100, got * 100 / total) : 0;
                    double speed = (got - lastBytes) * 1000.0 / Math.max(1, now - lastNotify);
                    send(ctx, ACTION_PROGRESS, version, "downloaded", got, "total", total, "percent", pct, "speed", speed);
                    notifyProgress(ctx, pct, pct + "% · " + fmt(speed) + "/s");
                    SilongDownloadEngine.updateExternalTask(taskId, taskName, "running", got, total > 0 ? total : -1, speed, "", "");
                    lastNotify = now; lastBytes = got;
                }
            }
            fo.flush(); fo.close(); in.close();
            SilongDownloadEngine.updateExternalTask(taskId, taskName, "running", got, total > 0 ? total : got, 0, "", "");
        } finally { try { if (c != null) c.disconnect(); } catch (Throwable t) {} }
    }

    private static void verifyApk(Context ctx, File f, String version) throws Exception {
        if (!f.exists() || f.length() < 1024 * 1024) throw new Exception("安装包过小或不存在");
        byte[] magic = new byte[4];
        java.io.FileInputStream fi = new java.io.FileInputStream(f);
        int r = fi.read(magic); fi.close();
        if (r < 4 || magic[0] != 'P' || magic[1] != 'K') throw new Exception("不是有效的 APK/ZIP 文件");
        ZipFile zf = new ZipFile(f);
        try {
            boolean hasManifest = false, hasDex = false;
            java.util.Enumeration<? extends ZipEntry> en = zf.entries();
            byte[] buf = new byte[32768];
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                if ("AndroidManifest.xml".equals(e.getName())) hasManifest = true;
                if (e.getName().endsWith(".dex")) hasDex = true;
                InputStream in = zf.getInputStream(e);
                while (in.read(buf) > 0) { /* 读取全部条目触发 CRC 校验 */ }
                in.close();
            }
            if (!hasManifest || !hasDex) throw new Exception("APK 内容缺失（清单或 DEX）");
        } finally { try { zf.close(); } catch (Throwable t) {} }
        PackageManager pm = ctx.getPackageManager();
        PackageInfo archive = null;
        try {
            if (Build.VERSION.SDK_INT >= 28) archive = pm.getPackageArchiveInfo(f.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
            else archive = pm.getPackageArchiveInfo(f.getAbsolutePath(), PackageManager.GET_SIGNATURES);
        } catch (Throwable t) {}
        if (archive == null) throw new Exception("系统无法解析该安装包");
        if (!ctx.getPackageName().equals(archive.packageName)) throw new Exception("包名不一致：" + archive.packageName);
        PackageInfo current = pm.getPackageInfo(ctx.getPackageName(), Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES);
        String sigA = signatureDigest(archive), sigB = signatureDigest(current);
        if (sigA.length() > 0 && sigB.length() > 0 && !sigA.equals(sigB)) throw new Exception("安装包签名与当前应用不一致");
        Log.i(TAG, "APK 校验通过：package=" + archive.packageName + " version=" + archive.versionName + " size=" + f.length());
    }

    private static String signatureDigest(PackageInfo pi) {
        try {
            Signature[] sigs = null;
            if (Build.VERSION.SDK_INT >= 28 && pi.signingInfo != null) {
                sigs = pi.signingInfo.hasMultipleSigners() ? pi.signingInfo.getApkContentsSigners() : pi.signingInfo.getSigningCertificateHistory();
            } else if (pi.signatures != null) sigs = pi.signatures;
            if (sigs == null || sigs.length == 0) return "";
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(sigs[0].toByteArray());
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Throwable t) { return ""; }
    }

    private static void complete(Context ctx, File apk, String version) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        Uri apkUri = null;
        try {
            Class<?> fp = Class.forName("androidx.core.content.FileProvider");
            java.lang.reflect.Method m = fp.getMethod("getUriForFile", Context.class, String.class, File.class);
            apkUri = (Uri) m.invoke(null, ctx, ctx.getPackageName() + ".fileprovider", apk);
        } catch (Throwable t) { Log.w(TAG, "FileProvider uri failed: " + t); }
        PendingIntent pi = null;
        try {
            if (apkUri != null) {
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(apkUri, "application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                pi = PendingIntent.getActivity(ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            } else {
                Intent i = new Intent(ctx, Class.forName("silong.gay.MainActivity"));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                i.putExtra("install_apk_path", apk.getAbsolutePath());
                pi = PendingIntent.getActivity(ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            }
        } catch (Throwable t) {}
        try {
            if (nm != null) {
                Notification.Builder b;
                if (Build.VERSION.SDK_INT >= 26) {
                    NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "后台下载", NotificationManager.IMPORTANCE_LOW);
                    ch.setDescription("应用更新下载进度");
                    nm.createNotificationChannel(ch);
                    b = new Notification.Builder(ctx, CHANNEL_ID);
                } else b = new Notification.Builder(ctx);
                b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("下载完成").setContentText("点击安装更新").setAutoCancel(true);
                if (pi != null) b.setContentIntent(pi);
                nm.notify(NOTIFY_ID, b.build());
            }
        } catch (Throwable t) {}
        send(ctx, ACTION_COMPLETE, version, "file_path", apk.getAbsolutePath());
        try {
            if (apkUri != null) {
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(apkUri, "application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            }
        } catch (Throwable t) { Log.w(TAG, "auto install launch failed: " + t); }
    }

    private static String fmt(double bps) {
        if (bps >= 1048576) return String.format(Locale.ROOT, "%.1fMB", bps / 1048576.0);
        if (bps >= 1024) return String.format(Locale.ROOT, "%.0fKB", bps / 1024.0);
        return String.format(Locale.ROOT, "%.0fB", bps);
    }
}
