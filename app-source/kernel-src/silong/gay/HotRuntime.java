package silong.gay;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.WeakHashMap;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import dalvik.system.DexClassLoader;

/**
 * 稳定内核里的热更新运行时：
 *  - 启动时优先加载已验签的远程 DEX 模块（失败自动回退 APK 内置 bootstrap.dex）
 *  - 远程 manifest 用 Ed25519 验签后才解析，制品再做 SHA-256 校验
 *  - ui.zip 安全解压到独立版本目录，WebView 的首页/超分页/JS/CSS 优先读这里
 *  - 任一步失败保留上一可用版本；手动同步刷新 + 回前台自动轮询
 */
public final class HotRuntime {
    public static final String PREFS = "silong_hot";
    public static final String DEFAULT_MANIFEST = "https://haku-gen.github.io/Gay.Pro/update/manifest.json";
    public static final String FALLBACK_MANIFEST = "https://cdn.jsdelivr.net/gh/Haku-Gen/Gay.Pro@gh-pages/update/manifest.json";
    public static final String HOT_PACKAGE = "silong.hot.";
    private static final int MAX_MANIFEST_BYTES = 2 * 1024 * 1024;
    private static final long MAX_UI_ZIP_BYTES = 60L * 1024 * 1024;
    private static final long MAX_UI_UNPACKED = 90L * 1024 * 1024;
    private static final int MAX_UI_FILES = 3000;
    private static final long MAX_DEX_BYTES = 24L * 1024 * 1024;
    private static final long AUTO_CHECK_INTERVAL_MS = 60L * 1000;

    private static final Object INIT_LOCK = new Object();
    private static final Object CHECK_LOCK = new Object();
    private static volatile boolean initialized;
    private static volatile Context appContext;
    private static volatile DexClassLoader loader;
    private static volatile long currentDexVersion;
    private static volatile File activeUiDir;
    private static volatile long currentUiVersion;
    private static volatile boolean checking;
    private static final Map<Object, Object> boundInstances = new WeakHashMap<Object, Object>();

    private HotRuntime() {}

    public static void ensure(Context c) {
        if (c != null) {
            Context app = c.getApplicationContext();
            if (app != null) appContext = app;
        }
        if (initialized) return;
        synchronized (INIT_LOCK) {
            if (initialized) return;
            if (appContext == null) appContext = currentApp();
            try {
                initLocked(appContext);
            } finally {
                initialized = true;
            }
        }
    }

    public static void init(Context c) {
        ensure(c);
    }

    private static Context currentApp() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object app = at.getMethod("currentApplication").invoke(null);
            if (app instanceof Context) return (Context) app;
        } catch (Throwable ignore) {}
        return null;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static File hotRoot(Context c) {
        File f = new File(c.getFilesDir(), "hot");
        if (!f.exists()) f.mkdirs();
        return f;
    }

    private static void initLocked(Context c) {
        if (c == null) return;
        SharedPreferences sp = prefs(c);
        currentDexVersion = sp.getLong("dex_version", 1L);
        currentUiVersion = sp.getLong("ui_version", 0L);
        File ui = new File(sp.getString("ui_dir", ""));
        if (ui.isDirectory() && new File(ui, "index.html").isFile()) activeUiDir = ui;

        File activeDex = new File(sp.getString("dex_path", ""));
        DexClassLoader loaded = null;
        if (activeDex.isFile()) {
            try {
                loaded = createLoader(activeDex, currentDexVersion);
            } catch (Throwable t) {
                sp.edit().putString("last_error", "远程DEX加载失败，已回退内置模块: " + t.getClass().getSimpleName()).apply();
            }
        }
        if (loaded == null) {
            try {
                File boot = ensureBootstrap(c);
                currentDexVersion = 1L;
                loaded = createLoader(boot, 1L);
                activeDex = boot;
            } catch (Throwable t) {
                sp.edit().putString("last_error", "内置热更模块加载失败: " + t.getMessage()).apply();
            }
        }
        loader = loaded;
    }

    private static File ensureBootstrap(Context c) throws Exception {
        File dir = new File(hotRoot(c), "dex");
        if (!dir.exists()) dir.mkdirs();
        File dst = new File(dir, "bootstrap.dex");
        InputStream in = c.getAssets().open("hot/bootstrap.dex");
        try {
            if (dst.isFile() && dst.length() > 0) {
                // 每次 APK 升级后覆盖内置引导模块，避免沿用旧 bootstrap
                long apkStamp = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime;
                if (prefs(c).getLong("bootstrap_stamp", -1L) == apkStamp) return dst;
            }
            copyStream(in, dst);
            long apkStamp = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime;
            prefs(c).edit().putLong("bootstrap_stamp", apkStamp).apply();
        } finally {
            try { in.close(); } catch (Throwable ignore) {}
        }
        return dst;
    }

    private static DexClassLoader createLoader(File dex, long version) throws Exception {
        Context c = appContext;
        if (c == null) throw new IllegalStateException("no context");
        File opt = new File(hotRoot(c), "opt/" + version);
        if (!opt.exists()) opt.mkdirs();
        DexClassLoader dl = new DexClassLoader(dex.getAbsolutePath(), opt.getAbsolutePath(), null,
                HotRuntime.class.getClassLoader());
        // 必须能解析关键模块才切换，防止坏 DEX 覆盖旧版本
        dl.loadClass(HOT_PACKAGE + "UiV2Helper");
        dl.loadClass(HOT_PACKAGE + "SilongNative");
        return dl;
    }

    public static File uiOverrideFile(Context c, String rel) {
        try {
            ensure(c);
            if (rel == null || rel.isEmpty()) return null;
            String r = rel.replace('\\', '/');
            while (r.startsWith("/")) r = r.substring(1);
            if (r.contains("..") || r.indexOf('\0') >= 0) return null;
            File dir = activeUiDir;
            if (dir == null || !dir.isDirectory()) return null;
            File f = new File(dir, r);
            String base = dir.getCanonicalPath();
            String path = f.getCanonicalPath();
            if (!path.startsWith(base + File.separator) && !path.equals(base)) return null;
            return f.isFile() ? f : null;
        } catch (Throwable t) {
            return null;
        }
    }

    // ---------------- reflection bridge for kernel facades ----------------

    private static DexClassLoader loaderOrThrow() {
        if (!initialized) ensure(appContext != null ? appContext : currentApp());
        DexClassLoader l = loader;
        if (l == null) throw new IllegalStateException("热更模块未加载");
        return l;
    }

    public static Object callStatic(String simpleName, String method, Object... args) {
        try {
            Class<?> cls = loaderOrThrow().loadClass(HOT_PACKAGE + simpleName);
            Method m = findMethod(cls, method, args);
            m.setAccessible(true);
            return m.invoke(null, args);
        } catch (InvocationTargetException e) {
            Throwable t = e.getCause() != null ? e.getCause() : e;
            if (t instanceof RuntimeException) throw (RuntimeException) t;
            if (t instanceof Error) throw (Error) t;
            throw new RuntimeException(t);
        } catch (RuntimeException e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException("调用热更模块失败 " + simpleName + "." + method + ": " + t, t);
        }
    }

    public static Object callInstance(Object impl, String method, Object... args) {
        try {
            Method m = findMethod(impl.getClass(), method, args);
            m.setAccessible(true);
            return m.invoke(impl, args);
        } catch (InvocationTargetException e) {
            Throwable t = e.getCause() != null ? e.getCause() : e;
            if (t instanceof RuntimeException) throw (RuntimeException) t;
            if (t instanceof Error) throw (Error) t;
            throw new RuntimeException(t);
        } catch (RuntimeException e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException("调用热更模块失败 " + method + ": " + t, t);
        }
    }

    public static Object getOrCreateInstance(String simpleName, Class<?>[] sig, Object[] args, Object owner, Context c) {
        ensure(c);
        synchronized (boundInstances) {
            Object cur = boundInstances.get(owner);
            if (cur != null && cur.getClass().getName().startsWith(HOT_PACKAGE + simpleName)) return cur;
            try {
                Class<?> cls = loaderOrThrow().loadClass(HOT_PACKAGE + simpleName);
                Constructor<?> ctor = cls.getConstructor(sig);
                ctor.setAccessible(true);
                Object impl = ctor.newInstance(args);
                boundInstances.put(owner, impl);
                return impl;
            } catch (InvocationTargetException e) {
                Throwable t = e.getCause() != null ? e.getCause() : e;
                if (t instanceof RuntimeException) throw (RuntimeException) t;
                throw new RuntimeException(t);
            } catch (Throwable t) {
                throw new RuntimeException("创建热更实例失败 " + simpleName + ": " + t, t);
            }
        }
    }

    private static Method findMethod(Class<?> cls, String name, Object[] args) throws NoSuchMethodException {
        int n = args == null ? 0 : args.length;
        Method fallback = null;
        for (Method m : cls.getMethods()) {
            if (!m.getName().equals(name) || m.getParameterTypes().length != n) continue;
            if (fallback == null) fallback = m;
            Class<?>[] pt = m.getParameterTypes();
            boolean ok = true;
            for (int i = 0; i < n; i++) {
                Object a = args[i];
                if (a == null) {
                    if (pt[i].isPrimitive()) { ok = false; break; }
                } else if (!box(pt[i]).isInstance(a)) {
                    ok = false; break;
                }
            }
            if (ok) return m;
        }
        if (fallback != null) return fallback;
        throw new NoSuchMethodException(cls.getName() + "." + name + "/" + n);
    }

    private static Class<?> box(Class<?> c) {
        if (!c.isPrimitive()) return c;
        if (c == int.class) return Integer.class;
        if (c == long.class) return Long.class;
        if (c == boolean.class) return Boolean.class;
        if (c == float.class) return Float.class;
        if (c == double.class) return Double.class;
        if (c == byte.class) return Byte.class;
        if (c == short.class) return Short.class;
        if (c == char.class) return Character.class;
        return c;
    }

    // ---------------- update check / apply ----------------

    public static void onForeground(Activity activity) {
        if (activity == null) return;
        ensure(activity);
        SharedPreferences sp = prefs(activity);
        long last = sp.getLong("last_check", 0L);
        if (System.currentTimeMillis() - last < AUTO_CHECK_INTERVAL_MS) return;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                if (!activity.isFinishing()) checkNow(activity, false);
            }
        }, 1200L);
    }

    public static void checkNow(final Activity activity, final boolean manual) {
        if (activity == null) return;
        ensure(activity);
        synchronized (CHECK_LOCK) {
            if (checking) {
                if (manual) toast(activity, "正在检查更新，请稍候…");
                return;
            }
            checking = true;
        }
        if (manual) toast(activity, "正在检查网页与原生模块更新…");
        final Context ctx = activity.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                final JSONObject result = doCheckAndApply(ctx);
                checking = false;
                final boolean updated = result.optBoolean("updated", false);
                final String msg = result.optString("message", result.optBoolean("ok") ? "已是最新版本" : "同步失败");
                if (activity.isFinishing()) return;
                activity.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        toast(activity, msg);
                        if (updated) {
                            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                                @Override public void run() {
                                    try { if (!activity.isFinishing()) activity.recreate(); } catch (Throwable ignore) {}
                                }
                            }, 900L);
                        }
                    }
                });
            }
        }, "silong-hot-sync").start();
    }

    public static String statusJson(Context c) {
        try {
            ensure(c);
            JSONObject o = new JSONObject();
            o.put("uiVersion", currentUiVersion);
            o.put("dexVersion", currentDexVersion);
            o.put("hasUiOverride", activeUiDir != null);
            o.put("busy", checking);
            SharedPreferences sp = prefs(c);
            o.put("lastCheck", sp.getLong("last_check", 0L));
            o.put("lastError", sp.getString("last_error", ""));
            return o.toString();
        } catch (Throwable t) {
            return "{\"uiVersion\":0,\"dexVersion\":0,\"lastError\":\"" + t.getClass().getSimpleName() + "\"}";
        }
    }

    private static JSONObject doCheckAndApply(Context ctx) {
        JSONObject out = new JSONObject();
        try {
            SharedPreferences sp = prefs(ctx);
            String[] urls = manifestUrls(ctx);
            Exception last = null;
            byte[] raw = null;
            for (String u : urls) {
                try { raw = httpGetBytes(u, MAX_MANIFEST_BYTES); if (raw != null && raw.length > 0) break; }
                catch (Exception e) { last = e; }
            }
            if (raw == null) throw last != null ? last : new IllegalStateException("无法获取更新清单");
            JSONObject signed = new JSONObject(new String(raw, "UTF-8"));
            String payloadB64 = signed.getString("payload");
            byte[] payloadBytes = Base64.decode(payloadB64, Base64.DEFAULT);
            byte[] sig = Base64.decode(signed.getString("signature"), Base64.DEFAULT);
            byte[] pub = loadPublicKey(ctx);
            if (!Ed25519.verify(pub, payloadBytes, sig)) {
                throw new SecurityException("manifest Ed25519 验签失败");
            }
            JSONObject p = new JSONObject(new String(payloadBytes, "UTF-8"));
            sp.edit().putLong("last_check", System.currentTimeMillis()).remove("last_error").apply();

            boolean uiUpdated = false, dexUpdated = false;
            StringBuilder msg = new StringBuilder();
            // ---- UI zip ----
            JSONObject ui = p.optJSONObject("ui");
            if (ui != null) {
                long ver = ui.optLong("version", 0L);
                if (ver > currentUiVersion) {
                    File dir = applyUi(ctx, ui, ver);
                    if (dir != null) {
                        activeUiDir = dir;
                        currentUiVersion = ver;
                        sp.edit().putLong("ui_version", ver).putString("ui_dir", dir.getAbsolutePath()).apply();
                        uiUpdated = true;
                    }
                }
            }
            // ---- DEX ----
            JSONObject dex = p.optJSONObject("dex");
            if (dex != null) {
                long ver = dex.optLong("version", 0L);
                if (ver > currentDexVersion) {
                    if (applyDex(ctx, dex, ver)) {
                        currentDexVersion = ver;
                        dexUpdated = true;
                    }
                }
            }
            if (uiUpdated) msg.append("网页资源已更新");
            if (dexUpdated) {
                if (msg.length() > 0) msg.append("，");
                msg.append("原生模块已更新");
            }
            if (msg.length() == 0) msg.append("已是最新版本（网页 ").append(currentUiVersion > 0 ? currentUiVersion : "内置")
                    .append(" / 模块 ").append(currentDexVersion).append("）");
            out.put("ok", true);
            out.put("updated", uiUpdated || dexUpdated);
            out.put("uiVersion", currentUiVersion);
            out.put("dexVersion", currentDexVersion);
            out.put("message", msg.toString());
            return out;
        } catch (Throwable t) {
            String err = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage());
            try { prefs(ctx).edit().putString("last_error", err).apply(); } catch (Throwable ignore) {}
            try {
                out.put("ok", false);
                out.put("updated", false);
                out.put("message", "同步失败：" + err);
            } catch (Throwable ignore) {}
            return out;
        }
    }

    private static String[] manifestUrls(Context ctx) {
        List<String> list = new ArrayList<String>();
        String custom = prefs(ctx).getString("manifest_url", "");
        if (custom != null && !custom.trim().isEmpty()) list.add(custom.trim());
        list.add(DEFAULT_MANIFEST);
        list.add(FALLBACK_MANIFEST);
        return list.toArray(new String[0]);
    }

    private static byte[] loadPublicKey(Context ctx) throws Exception {
        InputStream in = ctx.getAssets().open("hot/update_pub.b64");
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[256];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        byte[] key = Base64.decode(bos.toString("UTF-8").replaceAll("\\s+", ""), Base64.DEFAULT);
        if (key.length != 32) throw new SecurityException("内置 Ed25519 公钥长度错误");
        return key;
    }

    private static File applyUi(Context ctx, JSONObject ui, long ver) throws Exception {
        String url = ui.getString("url");
        String sha = ui.getString("sha256").toLowerCase();
        long size = ui.optLong("size", -1L);
        File root = new File(hotRoot(ctx), "ui");
        if (!root.exists()) root.mkdirs();
        File tmpZip = new File(root, ver + ".zip.tmp");
        File tmpDir = new File(root, ver + ".tmp");
        File finalDir = new File(root, String.valueOf(ver));
        deleteRec(tmpZip);
        deleteRec(tmpDir);
        try {
            downloadTo(url, tmpZip, sha, size, MAX_UI_ZIP_BYTES);
            if (!tmpDir.mkdirs()) throw new IllegalStateException("无法创建 UI 解压目录");
            unzipSafe(tmpZip, tmpDir);
            if (!new File(tmpDir, "index.html").isFile()) throw new IllegalStateException("ui.zip 缺少 index.html");
            deleteRec(finalDir);
            if (!tmpDir.renameTo(finalDir)) throw new IllegalStateException("UI 版本目录切换失败");
            cleanupOldDirs(root, finalDir);
            return finalDir;
        } finally {
            deleteRec(tmpZip);
            deleteRec(tmpDir);
        }
    }

    private static boolean applyDex(Context ctx, JSONObject dex, long ver) throws Exception {
        String url = dex.getString("url");
        String sha = dex.getString("sha256").toLowerCase();
        long size = dex.optLong("size", -1L);
        File dir = new File(hotRoot(ctx), "dex");
        if (!dir.exists()) dir.mkdirs();
        File tmp = new File(dir, "modules-" + ver + ".dex.tmp");
        File dst = new File(dir, "modules-" + ver + ".dex");
        deleteRec(tmp);
        try {
            downloadTo(url, tmp, sha, size, MAX_DEX_BYTES);
            // 11.1.2：先改名为正式 .dex 并加载验证，成功后才切换 loader 与写入配置；
            // 避免旧逻辑用 .dex.tmp 构造 DexClassLoader 在部分 Android 版本上加载失败。
            if (dst.exists()) deleteRec(dst);
            if (!tmp.renameTo(dst)) throw new IllegalStateException("DEX 版本文件写入失败");
            DexClassLoader dl = createLoader(dst, ver);
            // 记录切换；加载失败时保留旧 loader，不写 prefs
            loader = dl;
            boundInstances.clear();
            prefs(ctx).edit().putLong("dex_version", ver).putString("dex_path", dst.getAbsolutePath()).apply();
            // 保留最近 2 个版本，失败可回退
            cleanupOldDex(dir, dst);
            return true;
        } finally {
            deleteRec(tmp);
        }
    }

    private static void cleanupOldDirs(File root, File keep) {
        try {
            File[] fs = root.listFiles();
            if (fs == null) return;
            for (File f : fs) if (f.isDirectory() && !f.getName().equals(keep.getName())) deleteRec(f);
        } catch (Throwable ignore) {}
    }

    private static void cleanupOldDex(File dir, File keep) {
        try {
            File[] fs = dir.listFiles();
            if (fs == null) return;
            for (File f : fs) {
                if (f.isFile() && f.getName().endsWith(".dex") && !f.getName().equals("bootstrap.dex")
                        && !f.getName().equals(keep.getName())) deleteRec(f);
            }
        } catch (Throwable ignore) {}
    }

    private static void downloadTo(String urlStr, File dst, String expectedSha, long expectedSize, long maxBytes) throws Exception {
        if (!isAllowedUrl(urlStr)) throw new SecurityException("更新源必须为 HTTPS：" + urlStr);
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(30000);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("Cache-Control", "no-cache");
        int code = conn.getResponseCode();
        if (code != 200) throw new IllegalStateException("下载失败 HTTP " + code);
        long cl = conn.getContentLengthLong();
        if (cl > maxBytes) throw new IllegalStateException("制品超过大小上限");
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        long total = 0;
        InputStream in = conn.getInputStream();
        FileOutputStream out = new FileOutputStream(dst);
        try {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > maxBytes) throw new IllegalStateException("制品超过大小上限");
                md.update(buf, 0, n);
                out.write(buf, 0, n);
            }
        } finally {
            try { out.close(); } catch (Throwable ignore) {}
            try { in.close(); } catch (Throwable ignore) {}
            conn.disconnect();
        }
        if (expectedSize >= 0 && total != expectedSize) throw new SecurityException("制品大小不符: " + total + " != " + expectedSize);
        String got = toHex(md.digest());
        if (!got.equalsIgnoreCase(expectedSha)) throw new SecurityException("制品 SHA-256 校验失败");
    }

    private static void unzipSafe(File zip, File targetDir) throws Exception {
        String base = targetDir.getCanonicalPath();
        long total = 0;
        int count = 0;
        ZipInputStream zin = new ZipInputStream(new FileInputStream(zip));
        try {
            ZipEntry e;
            byte[] buf = new byte[16384];
            while ((e = zin.getNextEntry()) != null) {
                if (e.isDirectory()) continue;
                count++;
                if (count > MAX_UI_FILES) throw new SecurityException("ui.zip 文件数量超限");
                String name = e.getName();
                if (name == null || name.isEmpty() || name.startsWith("/") || name.startsWith("\\")
                        || name.contains("\\") || name.contains("..") || name.indexOf('\0') >= 0) {
                    throw new SecurityException("ui.zip 含非法路径: " + name);
                }
                File out = new File(targetDir, name);
                String p = out.getCanonicalPath();
                if (!p.startsWith(base + File.separator)) throw new SecurityException("ui.zip 路径穿越: " + name);
                File parent = out.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) throw new IllegalStateException("无法创建解压目录");
                FileOutputStream fos = new FileOutputStream(out);
                try {
                    int n;
                    while ((n = zin.read(buf)) > 0) {
                        total += n;
                        if (total > MAX_UI_UNPACKED) throw new SecurityException("ui.zip 解压体积超限");
                        fos.write(buf, 0, n);
                    }
                } finally {
                    try { fos.close(); } catch (Throwable ignore) {}
                }
            }
        } finally {
            try { zin.close(); } catch (Throwable ignore) {}
        }
    }

    public static boolean isAllowedUrl(String u) {
        try {
            URL url = new URL(u);
            String p = url.getProtocol();
            if ("https".equalsIgnoreCase(p)) return true;
            if ("http".equalsIgnoreCase(p)) {
                String h = url.getHost();
                return "127.0.0.1".equals(h) || "localhost".equals(h) || "10.0.2.2".equals(h);
            }
            return false;
        } catch (Throwable t) { return false; }
    }

    private static byte[] httpGetBytes(String urlStr, int max) throws Exception {
        if (!isAllowedUrl(urlStr)) throw new SecurityException("更新源必须为 HTTPS");
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(12000);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("Cache-Control", "no-cache");
        int code = conn.getResponseCode();
        if (code != 200) throw new IllegalStateException("HTTP " + code);
        InputStream in = conn.getInputStream();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
                if (bos.size() > max) throw new IllegalStateException("manifest 过大");
            }
        } finally {
            try { in.close(); } catch (Throwable ignore) {}
            conn.disconnect();
        }
        return bos.toByteArray();
    }

    private static String toHex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x & 0xff));
        return sb.toString();
    }

    private static void copyStream(InputStream in, File dst) throws Exception {
        File parent = dst.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        FileOutputStream out = new FileOutputStream(dst);
        try {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } finally {
            try { out.close(); } catch (Throwable ignore) {}
        }
    }

    private static void deleteRec(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) for (File x : fs) deleteRec(x);
        }
        try { f.delete(); } catch (Throwable ignore) {}
    }

    private static void toast(final Activity a, final String msg) {
        if (a == null) return;
        a.runOnUiThread(new Runnable() {
            @Override public void run() {
                try { Toast.makeText(a, msg, Toast.LENGTH_LONG).show(); } catch (Throwable ignore) {}
            }
        });
    }
}