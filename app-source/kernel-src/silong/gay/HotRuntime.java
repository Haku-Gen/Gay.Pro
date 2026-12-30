package silong.gay;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.util.Base64;
import android.widget.Toast;
import android.webkit.WebView;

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
    private static volatile boolean foregroundCheckDone;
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
        // 11.2.0：APK 升级后清掉旧版远程热更覆盖，确保新版内置模块与酒馆页面立即生效，
        // 不会被上一版残留的 hot/ui 或旧 modules-*.dex 抢先覆盖。
        try {
            int code = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
            if (sp.getInt("apk_version_code", -1) != code) {
                sp.edit().remove("dex_version").remove("dex_path").remove("ui_version").remove("ui_dir").remove("boot_pending_dex").putInt("apk_version_code", code).apply();
                try { deleteRec(new File(hotRoot(c), "ui")); } catch (Throwable ignore) {}
                try {
                    File dd = new File(hotRoot(c), "dex");
                    File[] fs = dd.listFiles();
                    if (fs != null) for (File f : fs) if (f.isFile() && f.getName().startsWith("modules-") && f.getName().endsWith(".dex")) f.delete();
                } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
        String storedDexPath = sp.getString("dex_path", "");
        String pendingBootDex = sp.getString("boot_pending_dex", "");
        // 11.3.7 启动安全阀：若上一次冷启动已加载远程热更 DEX，但在健康确认（约 1.2 秒）之前闪退，
        // 说明该远程 DEX 与当前设备不兼容；本次直接丢弃并回退 APK 内置 bootstrap，杜绝启动闪退循环。
        if (pendingBootDex != null && pendingBootDex.length() > 0
                && pendingBootDex.equals(storedDexPath)) {
            try { File bad = new File(pendingBootDex); if (bad.isFile()) bad.delete(); } catch (Throwable ignore) {}
            sp.edit().remove("dex_version").remove("dex_path").remove("boot_pending_dex")
                    .putString("last_error", "检测到热更模块上次启动异常，已自动回退内置模块").apply();
            storedDexPath = "";
            currentDexVersion = 1L;
        } else {
            currentDexVersion = sp.getLong("dex_version", 1L);
            if (pendingBootDex != null && pendingBootDex.length() > 0) {
                sp.edit().remove("boot_pending_dex").apply();
            }
        }
        currentUiVersion = sp.getLong("ui_version", 0L);
        File ui = new File(sp.getString("ui_dir", ""));
        if (ui.isDirectory() && new File(ui, "index.html").isFile()) activeUiDir = ui;

        File activeDex = new File(storedDexPath);
        DexClassLoader loaded = null;
        boolean remoteLoaded = false;
        if (activeDex.isFile()) {
            try {
                loaded = createLoader(activeDex, currentDexVersion);
                remoteLoaded = true;
            } catch (Throwable t) {
                try { if (activeDex.isFile()) activeDex.delete(); } catch (Throwable ignore) {}
                sp.edit().remove("dex_version").remove("dex_path").remove("boot_pending_dex")
                        .putString("last_error", "远程DEX加载失败，已回退内置模块: " + t.getClass().getSimpleName()).apply();
                currentDexVersion = 1L;
                loaded = null;
            }
        }
        if (loaded == null) {
            try {
                File boot = ensureBootstrap(c);
                currentDexVersion = 1L;
                loaded = createLoader(boot, 1L);
                activeDex = boot;
                remoteLoaded = false;
            } catch (Throwable t) {
                sp.edit().remove("boot_pending_dex")
                        .putString("last_error", "内置热更模块加载失败: " + t.getMessage()).apply();
            }
        }
        loader = loaded;
        if (loaded != null) {
            if (remoteLoaded && activeDex != null && activeDex.isFile()) {
                // 标记本次尝试加载的是远程 DEX；只有应用健康存活约 1.2 秒后才会清除该标记。
                sp.edit().putString("boot_pending_dex", activeDex.getAbsolutePath()).apply();
            } else {
                sp.edit().remove("boot_pending_dex").apply();
            }
            try { if (activeDex != null && activeDex.isFile()) cleanupOldDex(new File(hotRoot(c), "dex"), activeDex); } catch (Throwable ignore) {}
        }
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

    /** 应用完成启动并健康存活后调用：清除远程 DEX 启动保护标记，下次可继续正常加载热更模块。 */
    public static void markBootHealthy() {
        try {
            Context c = appContext;
            if (c == null) return;
            prefs(c).edit().remove("boot_pending_dex").apply();
        } catch (Throwable ignore) {}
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
        // 每次冷启动/重新进入进程后至少检查一次，不受上次进程的 last_check 节流影响；
        // 同一进程内后续回前台仍按 60 秒节流。
        if (!foregroundCheckDone) {
            foregroundCheckDone = true;
        } else {
            SharedPreferences sp = prefs(activity);
            long last = sp.getLong("last_check", 0L);
            if (System.currentTimeMillis() - last < AUTO_CHECK_INTERVAL_MS) return;
        }
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                if (!activity.isFinishing()) {
                    try { markBootHealthy(); } catch (Throwable ignore) {}
                    checkNow(activity, false);
                }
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
                final JSONObject result = doCheck(ctx);
                checking = false;
                if (activity.isFinishing()) return;
                activity.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (!activity.isFinishing()) handleCheckResult(activity, result, manual);
                    }
                });
            }
        }, "silong-hot-check").start();
    }

    /** 11.3.5：热更新全静默——发现更新自动下载并替换，不弹窗、不提示重启；
     *  ui.zip 更新立即切换 activeUiDir（首页刷新/重新打开即生效，首页 WebView 会静默刷新一次），
     *  原生模块 dex 仅落盘校验，下次冷启动自然加载生效。 */
    private static void handleCheckResult(final Activity activity, JSONObject result, boolean manual) {
        try {
            boolean ok = result.optBoolean("ok", false);
            boolean available = result.optBoolean("available", false);
            String msg = result.optString("message", ok ? "已是最新版本" : "同步失败");
            if (!ok) {
                if (manual) toast(activity, msg);
                return;
            }
            if (!available) {
                if (manual) toast(activity, msg);
                return;
            }
            // 不再弹窗询问，直接静默下载并替换。
            applyPendingUpdate(activity, result, !manual);
        } catch (Throwable t) {
            if (manual) toast(activity, "检查更新失败：" + t.getClass().getSimpleName());
        }
    }

    private static void applyPendingUpdate(final Activity activity, final JSONObject result, final boolean quiet) {
        if (activity == null || activity.isFinishing()) return;
        synchronized (CHECK_LOCK) {
            if (checking) {
                if (!quiet) toast(activity, "正在下载更新，请稍候…");
                return;
            }
            checking = true;
        }
        final JSONObject payload = result.optJSONObject("payload");
        if (payload == null) {
            checking = false;
            if (!quiet) toast(activity, "更新清单无效");
            return;
        }
        final Context ctx = activity.getApplicationContext();
        if (!quiet) toast(activity, "正在静默下载更新…");
        new Thread(new Runnable() {
            @Override public void run() {
                final JSONObject applied = doApply(ctx, payload);
                checking = false;
                if (activity.isFinishing()) return;
                activity.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (activity.isFinishing()) return;
                        boolean ok = applied.optBoolean("ok", false);
                        if (!ok) {
                            // 静默失败：只记录 last_error，不弹窗、不打断用户。
                            try { prefs(ctx).edit().putString("last_error", applied.optString("message", "更新失败")).apply(); } catch (Throwable ignore) {}
                            if (!quiet) toast(activity, applied.optString("message", "更新失败"));
                            return;
                        }
                        if (applied.optBoolean("uiUpdated", false)) {
                            softRefreshIfOnHome(activity);
                        }
                        if (!quiet) toast(activity, "已静默同步，页面刷新或下次打开自然生效");
                    }
                });
            }
        }, "silong-hot-apply").start();
    }

    /** UI 热更成功后：若当前主页面正停留在资源库首页，静默 reload 一次让新 UI 立即生效；
     *  其他页面/酒馆不打断当前会话，用户点击刷新/首页或下次打开时自然加载新版本。 */
    private static void softRefreshIfOnHome(final Activity activity) {
        try {
            Object wv = null;
            try {
                java.lang.reflect.Field f = activity.getClass().getDeclaredField("webView");
                f.setAccessible(true);
                wv = f.get(activity);
            } catch (Throwable ignore) {
                try {
                    java.lang.reflect.Field tf = activity.getClass().getDeclaredField("currentTab");
                    tf.setAccessible(true);
                    Object tab = tf.get(activity);
                    if (tab != null) {
                        java.lang.reflect.Field wf = tab.getClass().getField("webView");
                        wf.setAccessible(true);
                        wv = wf.get(tab);
                    }
                } catch (Throwable ignore2) {}
            }
            if (!(wv instanceof WebView)) return;
            WebView web = (WebView) wv;
            String url = web.getUrl();
            if (url == null) return;
            // 只刷新资源库首页（含主站内页面），避免打断第三方网站或酒馆聊天。
            if (url.startsWith("https://haku-gen.github.io/Gay.Pro")) {
                web.reload();
            }
        } catch (Throwable ignore) {}
    }

    private static void restartApp(Activity activity) {
        try {
            Context ctx = activity.getApplicationContext();
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                ctx.startActivity(i);
            }
            activity.finishAffinity();
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override public void run() {
                    try { Process.killProcess(Process.myPid()); } catch (Throwable ignore) {}
                }
            }, 450L);
        } catch (Throwable ignore) {}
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

    private static JSONObject doCheck(Context ctx) {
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

            boolean uiAvailable = false, dexAvailable = false;
            StringBuilder msg = new StringBuilder("发现新版本：");
            JSONObject ui = p.optJSONObject("ui");
            if (ui != null) {
                long ver = ui.optLong("version", 0L);
                if (ver > currentUiVersion) { uiAvailable = true; msg.append("网页资源 v").append(ver).append(" "); }
            }
            JSONObject dex = p.optJSONObject("dex");
            if (dex != null) {
                long ver = dex.optLong("version", 0L);
                if (ver > currentDexVersion) { dexAvailable = true; msg.append("原生模块 v").append(ver).append(" "); }
            }
            boolean available = uiAvailable || dexAvailable;
            if (!available) {
                msg.setLength(0);
                msg.append("已是最新版本（网页 ").append(currentUiVersion > 0 ? currentUiVersion : "内置")
                        .append(" / 模块 ").append(currentDexVersion).append("）");
            } else {
                String sigId = (ui != null ? "u" + ui.optLong("version", 0L) : "") + "_" + (dex != null ? "d" + dex.optLong("version", 0L) : "");
                out.put("signature", sigId);
            }
            out.put("ok", true);
            out.put("available", available);
            out.put("updated", false);
            out.put("uiAvailable", uiAvailable);
            out.put("dexAvailable", dexAvailable);
            out.put("payload", p);
            out.put("uiVersion", currentUiVersion);
            out.put("dexVersion", currentDexVersion);
            out.put("message", msg.toString().trim());
            return out;
        } catch (Throwable t) {
            String err = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage());
            try { prefs(ctx).edit().putString("last_error", err).apply(); } catch (Throwable ignore) {}
            try {
                out.put("ok", false);
                out.put("available", false);
                out.put("updated", false);
                out.put("message", "同步失败：" + err);
            } catch (Throwable ignore) {}
            return out;
        }
    }

    private static JSONObject doApply(Context ctx, JSONObject p) {
        JSONObject out = new JSONObject();
        try {
            SharedPreferences sp = prefs(ctx);
            boolean uiUpdated = false, dexUpdated = false;
            StringBuilder msg = new StringBuilder("已更新：");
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
                        msg.append("网页资源 v").append(ver).append(" ");
                    }
                }
            }
            JSONObject dex = p.optJSONObject("dex");
            if (dex != null) {
                long ver = dex.optLong("version", 0L);
                if (ver > currentDexVersion) {
                    // 只校验并写入磁盘，不在当前进程热切 DexClassLoader；下次冷启动由 initLocked 加载，避免闪退。
                    if (applyDex(ctx, dex, ver)) {
                        dexUpdated = true;
                        msg.append("原生模块 v").append(ver).append(" ");
                    }
                }
            }
            if (!uiUpdated && !dexUpdated) msg.append("没有需要替换的更新");
            out.put("ok", true);
            out.put("updated", uiUpdated || dexUpdated);
            out.put("uiUpdated", uiUpdated);
            out.put("dexUpdated", dexUpdated);
            out.put("uiVersion", currentUiVersion);
            out.put("dexVersion", dexUpdated ? p.optJSONObject("dex").optLong("version", currentDexVersion) : currentDexVersion);
            out.put("needRestart", dexUpdated);
            out.put("message", msg.toString().trim());
            return out;
        } catch (Throwable t) {
            try {
                out.put("ok", false);
                out.put("message", "更新失败：" + t.getClass().getSimpleName() + ": " + t.getMessage());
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
            // 11.2.0：只在磁盘校验新 DEX，不切换当前进程的 ClassLoader，也不删除正在使用的旧 DEX；
            // 下次冷启动 initLocked 会加载新 DEX，彻底避免热切 loader 导致闪退。
            if (dl == null) throw new IllegalStateException("新 DEX 加载校验失败");
            currentDexVersion = ver;
            prefs(ctx).edit().putLong("dex_version", ver).putString("dex_path", dst.getAbsolutePath()).apply();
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

    private static void deleteRec(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] arr = f.listFiles();
            if (arr != null) for (File c : arr) deleteRec(c);
        }
        try { f.delete(); } catch (Throwable ignore) {}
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

    private static void toast(final Activity a, final String msg) {
        if (a == null) return;
        a.runOnUiThread(new Runnable() {
            @Override public void run() {
                try { Toast.makeText(a, msg, Toast.LENGTH_LONG).show(); } catch (Throwable ignore) {}
            }
        });
    }
}