package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 10.8.5 完整版 / 轻量版：
 * - 轻量版：主页面在线访问，即开即用；
 * - 完整版：把仓库文件下载到本机，后台下载不阻塞使用；下载完成后提示安装，也可在设置中稍后安装；
 * - 完整版安装后自动静默对比网页文件，有变动即覆盖并备份，可在下载日志里回退；
 * - 切回轻量版时可一键清理本地完整版文件。
 */
public final class SilongEdition {
    private static final String PREF = "silong_edition";
    private static final String K_EDITION = "edition";          // light / full
    private static final String K_ASKED = "asked";
    private static final String K_STATE = "dl_state";           // idle / downloading / done / error
    private static final String K_PROGRESS = "dl_progress";
    private static final String K_MSG = "dl_message";
    private static final String K_PROMPTED = "install_prompted";
    private static final String K_LOGS = "edition_logs";
    private static final String K_LIGHT_VER = "light_seen_ver";
    private static final String K_LIGHT_CHECK_AT = "light_check_at";
    /** 11.3.20：版本模式初始化 schema；低于当前值（全新安装/旧版升级）一律重置为轻量版在线直连。 */
    private static final int EDITION_SCHEMA = 2;
    private static final String MIRROR_URL = "https://haku-gen.github.io/Gay.Pro/mirror.json";
    private static final String BASE_URL = "https://haku-gen.github.io/Gay.Pro/";
    private static final String[] LIGHT_MANIFEST_URLS = new String[]{
            MIRROR_URL,
            "https://raw.githubusercontent.com/Haku-Gen/Gay.Pro/gh-pages/mirror.json",
            "https://cdn.jsdelivr.net/gh/Haku-Gen/Gay.Pro@gh-pages/mirror.json"
    };

    private static final int COL_BG = 0x661A1A1A;
    private static final int COL_CARD = 0x331F1F1F;
    private static final int COL_LINE = 0x2EFFFFFF;
    private static final int COL_TEXT = 0xFFECECEC;
    private static final int COL_MUTED = 0xFFB3B3B3;
    private static final int COL_ACCENT = 0xFFE0E0E0;
    private static final int COL_GREEN = 0xFF4ADE80;
    private static final int COL_RED = 0xFFFF8FA3;

    private static final AtomicBoolean SYNCING = new AtomicBoolean(false);
    private static volatile long LAST_SYNC_AT = 0L;

    private SilongEdition() {}

    // ------------------------------------------------------------ 基础状态与反射

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static void toast(final Activity a, final String s) {
        if (a == null) return;
        try {
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override public void run() {
                    try { if (!a.isFinishing()) Toast.makeText(a, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
                }
            });
        } catch (Throwable ignore) {}
    }

    public static String edition(Context c) {
        try { return sp(c).getString(K_EDITION, "light"); } catch (Throwable t) { return "light"; }
    }

    public static boolean isFullEdition(Context c) {
        return "full".equals(edition(c));
    }

    public static boolean isDownloading(Context c) {
        try {
            return "downloading".equals(sp(c).getString(K_STATE, "idle")) || mirrorRunning();
        } catch (Throwable t) { return false; }
    }

    public static boolean isFullDownloaded(Context c) {
        return mirrorReady(c);
    }

    private static boolean mirrorReady(Context c) {
        try {
            Method m = Class.forName("silong.gay.WebMirror").getMethod("isReady", Context.class);
            return Boolean.TRUE.equals(m.invoke(null, c.getApplicationContext()));
        } catch (Throwable t) { return false; }
    }

    private static boolean mirrorRunning() {
        try {
            Method m = Class.forName("silong.gay.WebMirror").getMethod("isRunning");
            return Boolean.TRUE.equals(m.invoke(null));
        } catch (Throwable t) { return false; }
    }

    private static void setSyncSource(Context c, String source) {
        try {
            Method m = Class.forName("silong.gay.WebSyncManager").getMethod("setSource", Context.class, String.class);
            m.invoke(null, c.getApplicationContext(), source);
        } catch (Throwable ignore) {}
    }

    /** 让主界面按当前来源（在线/本地）重新加载主页；用于安装完整版或切回轻量版后刷新。 */
    public static void reloadHome(final Activity a) {
        if (a == null) return;
        try {
            a.runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        Class<?> mc = Class.forName("silong.gay.MainActivity");
                        Method m = mc.getDeclaredMethod("getCurrentHomeUrl");
                        m.setAccessible(true);
                        String url = String.valueOf(m.invoke(a));
                        if (url != null && (url.startsWith("http://") || url.startsWith("https://"))
                                && !url.contains("127.0.0.1") && !url.contains("localhost")) {
                            url = url + (url.contains("?") ? "&" : "?") + "_t=" + System.currentTimeMillis();
                        }
                        Field tf = mc.getDeclaredField("currentTab");
                        tf.setAccessible(true);
                        Object tab = tf.get(a);
                        if (tab != null) {
                            Field wf = tab.getClass().getDeclaredField("webView");
                            wf.setAccessible(true);
                            Object wv = wf.get(tab);
                            if (wv instanceof WebView) {
                                WebView webView = (WebView) wv;
                                try {
                                    if (!isFullEdition(a)) {
                                        webView.getSettings().setCacheMode(android.webkit.WebSettings.LOAD_NO_CACHE);
                                    }
                                } catch (Throwable ignore) {}
                                webView.loadUrl(url);
                                try { webView.clearHistory(); } catch (Throwable ignore) {}
                            }
                        }
                    } catch (Throwable ignore) {}
                }
            });
        } catch (Throwable ignore) {}
    }

    // ------------------------------------------------------------ 首次启动选择 / 生命周期

    /** 11.5.0：不再首次强制弹窗选择；默认轻量版，用户可在 设置 → 完整版 / 轻量版 里自行切换。 */
    public static void maybeAskOnFirstRun(final Activity a) {
        if (a == null || a.isFinishing()) return;
        try {
            final SharedPreferences p = sp(a);
            if (migrateToLightIfNeeded(a)) return;
            if (p.getBoolean(K_ASKED, false)) return;
            p.edit().putBoolean(K_ASKED, true).putString(K_EDITION, "light").putString(K_STATE, "idle").apply();
            setSyncSource(a, "online");
        } catch (Throwable ignore) {}
    }

    /**
     * 11.3.20：新包体统一从轻量版开始。全新安装或旧版覆盖升级后第一次启动时（edition_schema 缺失/过旧）：
     * 重置为轻量版（在线直连），并清掉旧版留下的完整版本地文件、备份和日志，避免初始化还在读「旧的那个包」。
     */
    private static boolean migrateToLightIfNeeded(final Context c) {
        try {
            final SharedPreferences p = sp(c);
            if (p.getInt("edition_schema", 0) >= EDITION_SCHEMA) return false;
            p.edit().putInt("edition_schema", EDITION_SCHEMA)
                    .putBoolean(K_ASKED, true)
                    .putString(K_EDITION, "light")
                    .putString(K_STATE, "idle")
                    .putInt(K_PROGRESS, 0)
                    .putString(K_MSG, "")
                    .putBoolean(K_PROMPTED, false)
                    .remove(K_LOGS)
                    .remove(K_LIGHT_VER)
                    .remove(K_LIGHT_CHECK_AT)
                    .apply();
            setSyncSource(c, "online");
            final Context app = c.getApplicationContext();
            new Thread(new Runnable() {
                @Override public void run() {
                    try { deleteTree(new File(app.getFilesDir(), "web")); } catch (Throwable ignore) {}
                    try { deleteTree(new File(app.getFilesDir(), "edition_backup")); } catch (Throwable ignore) {}
                    try {
                        File sf = new File(app.getFilesDir(), "edition_state.json");
                        if (sf.exists()) sf.delete();
                    } catch (Throwable ignore) {}
                }
            }, "silong-edition-migrate").start();
            return true;
        } catch (Throwable t) { return false; }
    }

    /** MainActivity.onCreate 末尾调用。 */
    public static void afterMainCreate(final Activity a) {
        if (a == null) return;
        try {
            SharedPreferences p = sp(a);
            migrateToLightIfNeeded(a);
            if (!p.getBoolean(K_ASKED, false)) return;
            String edition = p.getString(K_EDITION, "light");
            if ("full".equals(edition)) {
                if (mirrorReady(a)) {
                    setSyncSource(a, "local");
                    // 如果当前主页还在在线地址，切到本地完整版主页
                    String home = currentWebUrl(a);
                    if (home == null || !home.contains("localhost")) reloadHome(a);
                    syncInBackground(a, false);
                } else {
                    setSyncSource(a, "online");
                    if (!mirrorRunning()) startBackgroundDownload(a);
                }
            } else {
                // 11.5.0：默认轻量版不弹窗；每次启动带时间戳刷新在线主页，绕过 WebView 旧缓存
                setSyncSource(a, "online");
                reloadHome(a);
            }
            String st = p.getString(K_STATE, "idle");
            if ("full".equals(edition) && "done".equals(st) && !p.getBoolean(K_PROMPTED, false) && mirrorReady(a)) {
                a.getWindow().getDecorView().post(new Runnable() {
                    @Override public void run() { promptInstallIfNeeded(a); }
                });
            }
            startEditionWatch(a);
        } catch (Throwable ignore) {}
    }

    /** MainActivity.onResume 末尾调用。 */
    public static void onMainResume(final Activity a) {
        if (a == null) return;
        try {
            SharedPreferences p = sp(a);
            if (!p.getBoolean(K_ASKED, false)) return;
            String st = p.getString(K_STATE, "idle");
            String ed = p.getString(K_EDITION, "light");
            if ("full".equals(ed) && "done".equals(st) && !p.getBoolean(K_PROMPTED, false) && mirrorReady(a)) {
                a.getWindow().getDecorView().post(new Runnable() {
                    @Override public void run() { promptInstallIfNeeded(a); }
                });
            }
            startEditionWatch(a);
            if ("full".equals(ed) && mirrorReady(a)) {
                long now = System.currentTimeMillis();
                if (now - LAST_SYNC_AT > 30 * 1000L) syncInBackground(a, false);
            } else if (!"full".equals(ed)) {
                // 轻量版：回到前台时轻量检查仓库版本，有变化立即带时间戳刷新在线主页，避免 WebView 旧缓存
                long now = System.currentTimeMillis();
                long last = p.getLong(K_LIGHT_CHECK_AT, 0L);
                if (now - last > 15 * 1000L) {
                    p.edit().putLong(K_LIGHT_CHECK_AT, now).apply();
                    checkLightVersion(a);
                }
            }
        } catch (Throwable ignore) {}
    }

    private static String currentWebUrl(Activity a) {
        try {
            Class<?> mc = Class.forName("silong.gay.MainActivity");
            Field tf = mc.getDeclaredField("currentTab");
            tf.setAccessible(true);
            Object tab = tf.get(a);
            if (tab != null) {
                Field wf = tab.getClass().getDeclaredField("webView");
                wf.setAccessible(true);
                Object wv = wf.get(tab);
                if (wv instanceof WebView) return ((WebView) wv).getUrl();
            }
        } catch (Throwable ignore) {}
        return null;
    }

    // ------------------------------------------------------------ 后台下载完整包

    public static void startBackgroundDownload(final Activity a) {
        if (a == null) return;
        try {
            final Context ctx = a.getApplicationContext();
            final SharedPreferences p = sp(ctx);
            if (mirrorReady(ctx)) {
                // 已下载过：直接标记完成并提示安装
                if (!"full".equals(p.getString(K_EDITION, "light"))) {
                    p.edit().putString(K_STATE, "done").putInt(K_PROGRESS, 100).putString(K_MSG, "本地完整包已就绪").putBoolean(K_PROMPTED, false).apply();
                }
                promptInstallIfNeeded(a);
                return;
            }
            if (mirrorRunning()) {
                toast(a, "完整版正在后台下载中，可继续使用轻量版");
                return;
            }
            p.edit().putString(K_STATE, "downloading").putInt(K_PROGRESS, 0).putString(K_MSG, "准备下载完整包…").putBoolean(K_PROMPTED, false).apply();
            Class<?> wm = Class.forName("silong.gay.WebMirror");
            Class<?> listenerCls = Class.forName("silong.gay.WebMirror$Listener");
            Object proxy = Proxy.newProxyInstance(listenerCls.getClassLoader(), new Class<?>[]{listenerCls}, new InvocationHandler() {
                @Override public Object invoke(Object proxy, Method method, Object[] args) {
                    try {
                        String name = method.getName();
                        if ("onProgress".equals(name)) {
                            int done = args != null && args.length > 0 && args[0] instanceof Number ? ((Number) args[0]).intValue() : 0;
                            int total = args != null && args.length > 1 && args[1] instanceof Number ? ((Number) args[1]).intValue() : 0;
                            String label = args != null && args.length > 2 && args[2] != null ? String.valueOf(args[2]) : "";
                            int pct = total > 0 ? Math.min(99, Math.max(0, (int) (done * 100L / total))) : 0;
                            sp(ctx).edit().putInt(K_PROGRESS, pct).putString(K_MSG, "后台下载中 " + pct + "%" + (label.isEmpty() ? "" : " · " + label)).apply();
                            return null;
                        }
                        if ("onFinish".equals(name)) {
                            boolean ok = args != null && args.length > 0 && Boolean.TRUE.equals(args[0]);
                            String msg = args != null && args.length > 1 && args[1] != null ? String.valueOf(args[1]) : "";
                            if (ok && mirrorReady(ctx)) {
                                sp(ctx).edit().putString(K_STATE, "done").putInt(K_PROGRESS, 100).putString(K_MSG, "完整包下载完成").putBoolean(K_PROMPTED, false).apply();
                                new Thread(new Runnable() { @Override public void run() { saveBaselineFromRemote(ctx); } }, "silong-edition-baseline").start();
                                new Handler(Looper.getMainLooper()).post(new Runnable() {
                                    @Override public void run() { promptInstallIfNeeded(a); }
                                });
                            } else {
                                sp(ctx).edit().putString(K_STATE, "error").putString(K_MSG, msg == null || msg.isEmpty() ? "下载失败" : msg).apply();
                                toast(a, "完整版后台下载失败：" + (msg == null || msg.isEmpty() ? "网络异常" : msg) + "，可稍后在设置里重试");
                            }
                            return null;
                        }
                    } catch (Throwable ignore) {}
                    return null;
                }
            });
            Method sync = wm.getMethod("sync", Context.class, listenerCls);
            sync.invoke(null, ctx, proxy);
            toast(a, "完整版已在后台开始下载，可先继续使用轻量版；下载完成后会提示安装");
        } catch (Throwable t) {
            try { sp(a).edit().putString(K_STATE, "error").putString(K_MSG, String.valueOf(t.getMessage())).apply(); } catch (Throwable ignore) {}
            toast(a, "无法开始后台下载：" + t.getMessage());
        }
    }

    // ------------------------------------------------------------ 安装 / 清理

    public static void promptInstallIfNeeded(final Activity a) {
        if (a == null || a.isFinishing() || a.isDestroyed()) return;
        try {
            final SharedPreferences p = sp(a);
            if (!mirrorReady(a)) return;
            if (p.getBoolean(K_PROMPTED, false)) return;
            p.edit().putBoolean(K_PROMPTED, true).apply();
            AlertDialog d = new AlertDialog.Builder(a)
                    .setTitle("完整包数据已下载完毕")
                    .setMessage("完整包数据已下载完毕，是否安装？\n\n温馨提示：点击「安装并刷新」后页面会自动刷新，请在此之前保护好自己当前页面的数据（例如正在编辑的内容、未保存的聊天或草稿）。\n\n也可以点「暂不安装」，准备好之后在 设置 → 常用功能 → 完整版 / 轻量版 里直接点击「安装」。")
                    .setPositiveButton("安装并刷新", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) { installFull(a); }
                    })
                    .setNegativeButton("暂不安装", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) { toast(a, "已暂存完整包，可在 设置 → 完整版 / 轻量版 里随时点击「安装」"); }
                    })
                    .show();
            UiV2Helper.styleVioletDialog(d);
        } catch (Throwable ignore) {}
    }

    public static void confirmInstall(final Activity a) {
        if (a == null) return;
        if (!mirrorReady(a)) { toast(a, "完整包还没有下载完成"); return; }
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle("安装完整版并刷新页面")
                .setMessage("安装后将切换到本地完整版并自动刷新页面。\n\n温馨提示：刷新前请先保存/备份好当前页面的数据（正在编辑的内容、聊天草稿等）。")
                .setPositiveButton("安装并刷新", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { installFull(a); }
                })
                .setNegativeButton("暂不安装", null)
                .show();
        UiV2Helper.styleVioletDialog(d);
    }

    public static void installFull(final Activity a) {
        if (a == null) return;
        try {
            if (!mirrorReady(a)) { toast(a, "完整包尚未下载完成，请先下载"); return; }
            final SharedPreferences p = sp(a);
            p.edit().putString(K_EDITION, "full").putString(K_STATE, "done").putInt(K_PROGRESS, 100).putString(K_MSG, "完整版已安装").putBoolean(K_PROMPTED, true).apply();
            setSyncSource(a, "local");
            reloadHome(a);
            toast(a, "已安装完整版并刷新页面；之后网页有更新会自动静默对比");
            syncInBackground(a, false);
        } catch (Throwable t) { toast(a, "安装失败：" + t.getMessage()); }
    }

    public static void confirmClearToLight(final Activity a) {
        if (a == null) return;
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle("清理完整版文件并切换回轻量版")
                .setMessage("将删除手机中已下载的完整版本地文件，并切换回在线访问的轻量版；页面随后自动刷新。\n\n是否继续？")
                .setPositiveButton("清理并切换轻量版", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { clearFullToLight(a); }
                })
                .setNegativeButton("取消", null)
                .show();
        UiV2Helper.styleVioletDialog(d);
    }

    public static void clearFullToLight(final Activity a) {
        if (a == null) return;
        final Context ctx = a.getApplicationContext();
        try {
            setSyncSource(ctx, "online");
            SharedPreferences p = sp(ctx);
            p.edit().putString(K_EDITION, "light").putString(K_STATE, "idle").putInt(K_PROGRESS, 0).putString(K_MSG, "").putBoolean(K_PROMPTED, false).remove(K_LOGS).apply();
            final File webDir = new File(ctx.getFilesDir(), "web");
            final File backupDir = new File(ctx.getFilesDir(), "edition_backup");
            final File stateFile = new File(ctx.getFilesDir(), "edition_state.json");
            new Thread(new Runnable() {
                @Override public void run() {
                    try { deleteTree(webDir); } catch (Throwable ignore) {}
                    try { deleteTree(backupDir); } catch (Throwable ignore) {}
                    try { if (stateFile.exists()) stateFile.delete(); } catch (Throwable ignore) {}
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override public void run() {
                            reloadHome(a);
                            toast(a, "已清理完整版文件并切换回轻量版在线访问");
                        }
                    });
                }
            }, "silong-edition-clear").start();
        } catch (Throwable t) { toast(a, "清理失败：" + t.getMessage()); }
    }

    // ------------------------------------------------------------ 设置里的 完整版 / 轻量版 面板

    public static void showEditionDialog(final Activity a) {
        if (a == null || a.isFinishing()) return;
        final Dialog d = new Dialog(a);
        final LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 14));
        root.setBackground(cardBg(a, COL_CARD, COL_LINE, 18));
        ScrollView sv = new ScrollView(a);
        final LinearLayout content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);
        sv.addView(content);

        TextView title = new TextView(a);
        title.setText("完整版 / 轻量版");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        content.addView(title);

        TextView desc = new TextView(a);
        desc.setText("轻量版：主页面在线访问，即开即用。\n完整版：仓库文件下载到本机，加载更快更稳定；支持后台下载、完成后再安装、网页更新自动静默对比下载、下载日志可回退。");
        desc.setTextColor(COL_MUTED);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        desc.setPadding(0, dp(a, 6), 0, dp(a, 10));
        content.addView(desc);

        final TextView mode = new TextView(a);
        mode.setTextColor(COL_TEXT);
        mode.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        mode.setTypeface(Typeface.DEFAULT_BOLD);
        mode.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 6));
        mode.setBackground(cardBg(a, 0x331F1F1F, 0x2EFFFFFF, 12));
        content.addView(mode);

        final TextView status = new TextView(a);
        status.setTextColor(COL_MUTED);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        status.setPadding(dp(a, 12), 0, dp(a, 12), dp(a, 10));
        status.setBackground(cardBg(a, 0x331F1F1F, 0x2EFFFFFF, 12));
        content.addView(status);

        final ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(a, 8));
        plp.topMargin = dp(a, 8);
        content.addView(pb, plp);

        final Button mainBtn = new Button(a);
        mainBtn.setAllCaps(false);
        mainBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        mainBtn.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, dp(a, 46));
        mlp.topMargin = dp(a, 12);
        content.addView(mainBtn, mlp);

        final Button logBtn = new Button(a);
        logBtn.setText("下载日志与回退");
        logBtn.setAllCaps(false);
        logBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, dp(a, 44));
        llp.topMargin = dp(a, 8);
        content.addView(logBtn, llp);

        final Button syncBtn = new Button(a);
        syncBtn.setText("立即对比网页更新");
        syncBtn.setAllCaps(false);
        syncBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(a, 44));
        slp.topMargin = dp(a, 8);
        content.addView(syncBtn, slp);

        Button close = new Button(a);
        close.setText("关闭");
        close.setAllCaps(false);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, dp(a, 42));
        clp.topMargin = dp(a, 14);
        content.addView(close, clp);
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignore) {} } });

        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable[] tick = new Runnable[1];
        final Runnable refresh = new Runnable() {
            @Override public void run() {
                try {
                    if (!d.isShowing()) return;
                    SharedPreferences p = sp(a);
                    boolean full = "full".equals(p.getString(K_EDITION, "light"));
                    boolean ready = mirrorReady(a);
                    boolean running = mirrorRunning() || "downloading".equals(p.getString(K_STATE, "idle"));
                    String st = p.getString(K_STATE, "idle");
                    int pct = p.getInt(K_PROGRESS, 0);
                    String msg = p.getString(K_MSG, "");
                    mode.setText(full ? "当前版本：完整版（本地文件 · 稳定加速）" : (ready ? "当前版本：轻量版（完整包已下载，待安装）" : "当前版本：轻量版（在线访问）"));
                    if (full) {
                        status.setText("完整版运行中：自动静默对比网页更新" + (msg.isEmpty() ? "" : " · " + msg));
                    } else if (running) {
                        status.setText("后台下载中 " + pct + "%" + (msg.isEmpty() ? "" : " · " + msg));
                    } else if ("error".equals(st)) {
                        status.setText("上次下载失败" + (msg.isEmpty() ? "" : "：" + msg) + "，可重新下载");
                    } else if (ready) {
                        status.setText("完整包已下载到本地，点击下方「安装」即可切换（安装会刷新页面，请先保护好当前页面数据）");
                    } else {
                        status.setText("未下载完整版：保持轻量版在线访问；点击下方按钮后会在后台下载，可继续使用当前页面");
                    }
                    pb.setVisibility((running && !full) ? View.VISIBLE : View.GONE);
                    pb.setProgress(pct);
                    if (full) {
                        mainBtn.setText("清理文件并切换回轻量版");
                        styleDangerBtn(a, mainBtn);
                        syncBtn.setVisibility(View.VISIBLE);
                        logBtn.setVisibility(View.VISIBLE);
                    } else if (running) {
                        mainBtn.setText("后台下载中 " + pct + "%（可继续使用）");
                        styleGhostBtn(a, mainBtn);
                        syncBtn.setVisibility(View.GONE);
                        logBtn.setVisibility(ready ? View.VISIBLE : View.GONE);
                    } else if (ready) {
                        mainBtn.setText("安装");
                        stylePrimaryBtn(a, mainBtn);
                        syncBtn.setVisibility(View.GONE);
                        logBtn.setVisibility(View.GONE);
                    } else {
                        mainBtn.setText("下载完整版（后台下载）");
                        stylePrimaryBtn(a, mainBtn);
                        syncBtn.setVisibility(View.GONE);
                        logBtn.setVisibility(View.GONE);
                    }
                    // 若主界面不在前台也继续更新状态即可
                } catch (Throwable ignore) {}
            }
        };
        tick[0] = new Runnable() {
            @Override public void run() {
                refresh.run();
                try {
                    if (d.isShowing()) h.postDelayed(this, 700);
                } catch (Throwable ignore) {}
            }
        };
        mainBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                SharedPreferences p = sp(a);
                boolean full = "full".equals(p.getString(K_EDITION, "light"));
                boolean ready = mirrorReady(a);
                boolean running = mirrorRunning() || "downloading".equals(p.getString(K_STATE, "idle"));
                if (full) { confirmClearToLight(a); try { d.dismiss(); } catch (Throwable ignore) {} }
                else if (running) { toast(a, "完整版正在后台下载中，可返回继续使用当前页面"); }
                else if (ready) { d.dismiss(); confirmInstall(a); }
                else { startBackgroundDownload(a); refresh.run(); }
            }
        });
        logBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { d.dismiss(); showDownloadLogs(a); }
        });
        syncBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!mirrorReady(a)) { toast(a, "请先下载并安装完整版"); return; }
                LAST_SYNC_AT = 0;
                syncInBackground(a, true);
                h.postDelayed(new Runnable() { @Override public void run() { try { refresh.run(); } catch (Throwable ignore) {} } }, 1500);
            }
        });
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface dialog) { try { h.removeCallbacks(tick[0]); } catch (Throwable ignore) {} }
        });
        d.setContentView(sv);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            try {
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.92f);
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                w.setAttributes(lp);
            } catch (Throwable ignore) {}
        }
        d.show();
        refresh.run();
        h.postDelayed(tick[0], 700);
    }

    // ------------------------------------------------------------ 静默对比更新 + 备份 + 回退日志

    private static File webDir(Context c) {
        return new File(c.getApplicationContext().getFilesDir(), "web");
    }

    private static File stateFile(Context c) {
        return new File(c.getApplicationContext().getFilesDir(), "edition_state.json");
    }

    private static File backupRoot(Context c) {
        return new File(c.getApplicationContext().getFilesDir(), "edition_backup");
    }

    private static void saveBaselineFromRemote(Context ctx) {
        try {
            byte[] raw = fetchBytes(MIRROR_URL + "?_=" + System.currentTimeMillis(), 15000, 30000);
            JSONObject root = new JSONObject(new String(raw, "UTF-8"));
            JSONArray files = root.optJSONArray("files");
            if (files == null) return;
            JSONObject state = new JSONObject();
            for (int i = 0; i < files.length(); i++) {
                JSONObject o = files.optJSONObject(i);
                if (o == null) continue;
                String p = o.optString("path", "");
                String sha = o.optString("sha256", o.optString("sha", ""));
                if (!p.isEmpty()) state.put(p, sha);
            }
            writeText(stateFile(ctx), state.toString());
        } catch (Throwable ignore) {}
    }

    public static void syncInBackground(final Activity a, final boolean manual) {
        if (a == null) return;
        final Context ctx = a.getApplicationContext();
        if (!mirrorReady(ctx)) {
            if (manual) toast(a, "请先在完整版下载完成并安装");
            return;
        }
        if (!SYNCING.compareAndSet(false, true)) {
            if (manual) toast(a, "正在对比网页更新，请稍等…");
            return;
        }
        LAST_SYNC_AT = System.currentTimeMillis();
        if (manual) toast(a, "正在对比网页与本地完整版文件…");
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final int changedCount = doSync(ctx);
                    if (changedCount > 0) {
                        // 11.5.0：完整版后台静默下载完成后，提示用户热更新并一键重启生效
                        a.runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (!a.isFinishing() && !a.isDestroyed()) promptFullUpdate(a, changedCount);
                            }
                        });
                    } else if (manual) {
                        toast(a, "本地完整版已是最新，无需更新");
                    }
                } catch (Throwable t) {
                    if (manual) toast(a, "对比更新失败：" + t.getMessage());
                } finally {
                    SYNCING.set(false);
                }
            }
        }, "silong-edition-sync").start();
    }

    private static volatile boolean EDITION_WATCHING = false;

    /** 11.5.0：前台每 30 秒检查一次：轻量版发现仓库版本变了就刷新主页；完整版有变化后台下载并提示重启。 */
    private static void startEditionWatch(final Activity a) {
        if (a == null || EDITION_WATCHING) return;
        EDITION_WATCHING = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    while (true) {
                        Thread.sleep(30000);
                        if (a.isFinishing() || a.isDestroyed()) break;
                        SharedPreferences p = sp(a);
                        if (!p.getBoolean(K_ASKED, false)) continue;
                        String ed = p.getString(K_EDITION, "light");
                        if ("full".equals(ed)) {
                            if (mirrorReady(a) && System.currentTimeMillis() - LAST_SYNC_AT > 28000L) syncInBackground(a, false);
                        } else {
                            long now = System.currentTimeMillis();
                            long last = p.getLong(K_LIGHT_CHECK_AT, 0L);
                            if (now - last > 20000L) {
                                p.edit().putLong(K_LIGHT_CHECK_AT, now).apply();
                                checkLightVersion(a);
                            }
                        }
                    }
                } catch (Throwable ignore) {
                } finally {
                    EDITION_WATCHING = false;
                }
            }
        }, "silong-edition-watch").start();
    }

    public static void checkLightVersion(final Activity a) {
        checkLightVersion(a, false);
    }

    public static void checkLightVersion(final Activity a, final boolean manual) {
        final Context ctx = a.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    byte[] raw = null;
                    for (String u : LIGHT_MANIFEST_URLS) {
                        raw = fetchBytes(u + "?_=" + System.currentTimeMillis(), 10000, 18000);
                        if (raw != null && raw.length >= 20) break;
                        raw = null;
                    }
                    if (raw == null || raw.length < 20) {
                        if (manual) toast(a, "暂时连不上仓库版本信息");
                        return;
                    }
                    JSONObject root = new JSONObject(new String(raw, "UTF-8"));
                    String ver = root.optString("version", "");
                    if (ver.isEmpty()) {
                        if (manual) toast(a, "仓库版本信息为空");
                        return;
                    }
                    SharedPreferences p = sp(ctx);
                    String seen = p.getString(K_LIGHT_VER, "");
                    p.edit().putString(K_LIGHT_VER, ver).apply();
                    if (ver.equals(seen)) {
                        if (manual) {
                            toast(a, "已经是仓库最新内容，正在刷新页面…");
                            reloadHome(a);
                        }
                        return;
                    }
                    if (seen.isEmpty() && !manual) return; // 首次记录，不刷新
                    toast(a, "发现仓库新内容，正在同步刷新…");
                    reloadHome(a);
                } catch (Throwable ignore) {
                    if (manual) toast(a, "检查仓库更新失败");
                }
            }
        }, "silong-light-check").start();
    }

    /** 完整版：后台已经下载好，提示用户立即重启载入新内容（轻量版不走这里，直接刷新）。 */
    private static void promptFullUpdate(final Activity a, int changed) {
        try {
            AlertDialog d = new AlertDialog.Builder(a)
                    .setTitle("完整版发现新内容")
                    .setMessage("已自动后台下载 " + changed + " 个更新文件，内容已保存在本机。\n\n点击「立即重启」热更新并载入最新版本；点「稍后」会在下次打开软件时自动生效，也可以在 设置 → 完整版 / 轻量版 的下载日志里回退。")
                    .setPositiveButton("立即重启", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {
                            setSyncSource(a, "local");
                            try { a.recreate(); } catch (Throwable t) { reloadHome(a); }
                        }
                    })
                    .setNegativeButton("稍后", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {
                            toast(a, "更新已保存，下次重启自动生效");
                        }
                    })
                    .setCancelable(true)
                    .show();
            UiV2Helper.styleVioletDialog(d);
        } catch (Throwable t) {
            toast(a, "完整版已更新 " + changed + " 个文件，重启软件生效");
        }
    }

    private static int doSync(Context ctx) throws Exception {
        // 10.9.0：清单与单个文件都支持多线路（Pages → raw.githubusercontent → jsDelivr）自动回退；
        // 大文件按体积放宽读取超时；单个文件失败不再中断整批，成功项照常落盘并写入日志，失败项下次静默同步继续补。
        byte[] raw = null;
        Exception manifestErr = null;
        String[] manifests = new String[]{
                MIRROR_URL + "?_=" + System.currentTimeMillis(),
                "https://raw.githubusercontent.com/Haku-Gen/Gay.Pro/gh-pages/mirror.json?_=" + System.currentTimeMillis(),
                "https://cdn.jsdelivr.net/gh/Haku-Gen/Gay.Pro@gh-pages/mirror.json?_=" + System.currentTimeMillis()
        };
        for (int i = 0; i < manifests.length && raw == null; i++) {
            try {
                raw = fetchBytes(manifests[i], 15000, 45000);
                if (raw == null || raw.length < 20) { raw = null; throw new Exception("清单为空"); }
            } catch (Exception e) { manifestErr = e; try { Thread.sleep(350); } catch (Throwable ignore) {} }
        }
        if (raw == null) throw new Exception("读取更新清单失败：" + (manifestErr == null ? "网络错误" : manifestErr.getMessage()));
        JSONObject root = new JSONObject(new String(raw, "UTF-8"));
        JSONArray files = root.optJSONArray("files");
        if (files == null) throw new Exception("镜像清单格式错误");
        String ver = root.optString("version", "");
        File wd = webDir(ctx);
        File sf = stateFile(ctx);
        JSONObject state = null;
        if (sf.isFile()) {
            try { state = new JSONObject(readText(sf)); } catch (Throwable ignore) {}
        }
        boolean baseline = state == null;
        if (state == null) state = new JSONObject();
        // 11.1.2：旧版完整包里的 chatllm 是 10.9.1 酒馆副本，已删除；同步时一并清掉本机残留。
        try {
            File legacyChat = new File(wd, "chatllm");
            if (legacyChat.exists()) deleteTree(legacyChat);
            java.util.Iterator<String> kit = state.keys();
            while (kit.hasNext()) {
                String k = kit.next();
                if (k.startsWith("chatllm/")) kit.remove();
            }
        } catch (Throwable ignore) {}
        String batchId = "b" + System.currentTimeMillis();
        File batchDir = new File(backupRoot(ctx), batchId);
        JSONArray changed = new JSONArray();
        JSONArray added = new JSONArray();
        JSONArray failures = new JSONArray();
        int count = 0;
        for (int i = 0; i < files.length(); i++) {
            JSONObject o = files.optJSONObject(i);
            if (o == null) continue;
            String path = o.optString("path", "");
            String sha = o.optString("sha256", o.optString("sha", ""));
            long expectedSize = o.optLong("size", 0);
            if (path.isEmpty() || path.contains("..")) continue;
            File dest = new File(wd, path);
            String prevSha = state.optString(path, "");
            boolean need;
            if (baseline) {
                String localSha = dest.isFile() ? sha256(dest) : "";
                if (!localSha.isEmpty() && (sha.isEmpty() || localSha.equalsIgnoreCase(sha))) {
                    state.put(path, sha.isEmpty() ? localSha : sha);
                    continue;
                }
                need = true;
            } else if (!dest.isFile()) {
                need = true;
            } else if (sha.isEmpty()) {
                need = false;
            } else {
                need = !sha.equalsIgnoreCase(prevSha);
            }
            if (!need) continue;
            boolean existed = dest.isFile();
            String encoded = encodePath(path);
            String ts = "?_=" + System.currentTimeMillis();
            String[] urls = new String[]{
                    BASE_URL + encoded + ts,
                    "https://raw.githubusercontent.com/Haku-Gen/Gay.Pro/gh-pages/" + encoded + ts,
                    "https://cdn.jsdelivr.net/gh/Haku-Gen/Gay.Pro@gh-pages/" + encoded + ts
            };
            int readTimeout = (int) Math.max(70000L, Math.min(300000L, 60000L + expectedSize / 256L));
            byte[] data = null;
            Exception lastErr = null;
            // 每条线路轮询最多尝试 3 轮；每条线路失败后切换下一条
            for (int attempt = 0; attempt < 9 && data == null; attempt++) {
                String url = urls[attempt % urls.length];
                try {
                    byte[] d = fetchBytes(url, 18000, readTimeout);
                    if (d == null || d.length == 0) throw new Exception("响应为空");
                    if (expectedSize > 0 && d.length != expectedSize) throw new Exception("大小不一致 " + d.length + "/" + expectedSize);
                    if (!sha.isEmpty()) {
                        String got = sha256(d);
                        if (!got.equalsIgnoreCase(sha)) throw new Exception("校验不一致");
                    }
                    data = d;
                } catch (Exception e) {
                    lastErr = e;
                    try { Thread.sleep(250L + attempt * 150L); } catch (Throwable ignore) {}
                }
            }
            if (data == null) {
                JSONObject fail = new JSONObject();
                fail.put("path", path);
                fail.put("error", lastErr == null ? "下载失败" : String.valueOf(lastErr.getMessage()));
                failures.put(fail);
                continue;
            }
            try {
                // 覆盖前备份旧文件
                if (existed) {
                    File bak = new File(batchDir, path);
                    mkdirs(bak.getParentFile());
                    copyFile(dest, bak);
                    JSONObject ch = new JSONObject();
                    ch.put("path", path);
                    ch.put("prev", prevSha);
                    changed.put(ch);
                } else {
                    added.put(path);
                }
                mkdirs(dest.getParentFile());
                File tmp = new File(dest.getParentFile(), dest.getName() + ".edtmp");
                FileOutputStream fo = new FileOutputStream(tmp);
                try { fo.write(data); fo.flush(); } finally { try { fo.close(); } catch (Throwable ignore) {} }
                if (dest.exists()) dest.delete();
                if (!tmp.renameTo(dest)) { tmp.delete(); throw new Exception("写入失败"); }
                state.put(path, sha);
                count++;
            } catch (Exception e) {
                // 备份/写入失败同样只记录该项，不让整批静默更新失败
                JSONObject fail = new JSONObject();
                fail.put("path", path);
                fail.put("error", e.getMessage() == null ? "写入失败" : e.getMessage());
                failures.put(fail);
            }
        }
        try { writeText(sf, state.toString()); } catch (Throwable ignore) {}
        int failedCount = failures.length();
        if (count > 0) {
            JSONObject log = new JSONObject();
            log.put("id", batchId);
            log.put("ver", ver);
            log.put("time", System.currentTimeMillis());
            log.put("n", count);
            log.put("failed", failedCount);
            if (failedCount > 0) log.put("errors", failures);
            log.put("changed", changed);
            log.put("added", added);
            JSONArray logs = loadLogs(ctx);
            JSONArray next = new JSONArray();
            next.put(log);
            for (int i = 0; i < logs.length() && next.length() < 10; i++) next.put(logs.get(i));
            saveLogs(ctx, next);
            // 清理过期批次的备份目录
            try {
                File br = backupRoot(ctx);
                File[] arr = br.listFiles();
                if (arr != null) {
                    for (File f : arr) {
                        boolean keep = false;
                        for (int i = 0; i < next.length(); i++) {
                            JSONObject l = next.optJSONObject(i);
                            if (l != null && f.getName().equals(l.optString("id"))) { keep = true; break; }
                        }
                        if (!keep) deleteTree(f);
                    }
                }
            } catch (Throwable ignore) {}
        } else {
            try { if (batchDir.exists()) deleteTree(batchDir); } catch (Throwable ignore) {}
        }
        if (failedCount > 0) {
            String first = "";
            try { first = failures.optJSONObject(0).optString("path", ""); } catch (Throwable ignore) {}
            throw new Exception("已更新 " + count + " 个文件，仍有 " + failedCount + " 个下载失败" + (first.isEmpty() ? "" : "（如 " + first + "）") + "，已保留成功文件，下次同步会继续重试");
        }
        return count;
    }

    private static JSONArray loadLogs(Context c) {
        try {
            String s = sp(c).getString(K_LOGS, "[]");
            return new JSONArray(s == null || s.isEmpty() ? "[]" : s);
        } catch (Throwable t) { return new JSONArray(); }
    }

    private static void saveLogs(Context c, JSONArray logs) {
        try { sp(c).edit().putString(K_LOGS, logs.toString()).apply(); } catch (Throwable ignore) {}
    }

    public static void showDownloadLogs(final Activity a) {
        if (a == null || a.isFinishing()) return;
        final Dialog d = new Dialog(a);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 14));
        root.setBackground(cardBg(a, COL_CARD, COL_LINE, 18));
        TextView title = new TextView(a);
        title.setText("下载日志与回退");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        TextView tip = new TextView(a);
        tip.setText("完整版与网页对比发现变化后会静默下载覆盖，覆盖前自动备份旧文件。点任意一条的「回退」即可恢复该批次更新前的文件，并自动刷新页面。");
        tip.setTextColor(COL_MUTED);
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tip.setPadding(0, dp(a, 6), 0, dp(a, 10));
        root.addView(tip);
        ScrollView sv = new ScrollView(a);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        JSONArray logs = loadLogs(a);
        if (logs.length() == 0) {
            TextView empty = new TextView(a);
            empty.setText("暂无更新记录。\n完整版安装后，每次从网页静默同步到更新都会记录在这里，可随时回退。");
            empty.setTextColor(COL_MUTED);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            empty.setPadding(0, dp(a, 20), 0, dp(a, 20));
            list.addView(empty);
        } else {
            SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA);
            for (int i = 0; i < logs.length(); i++) {
                final JSONObject log = logs.optJSONObject(i);
                if (log == null) continue;
                final String id = log.optString("id", "");
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
                row.setBackground(cardBg(a, 0x331F1F1F, 0x2EFFFFFF, 12));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = dp(a, 8);
                row.setLayoutParams(rlp);
                TextView info = new TextView(a);
                String ver = log.optString("ver", "");
                info.setText((ver.isEmpty() ? "" : "v" + ver + " · ") + fmt.format(new Date(log.optLong("time", System.currentTimeMillis()))) + "\n更新 " + log.optInt("n", 0) + " 个本地文件（旧文件已备份）");
                info.setTextColor(COL_TEXT);
                info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                info.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                row.addView(info);
                Button back = new Button(a);
                back.setText("回退");
                back.setAllCaps(false);
                back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                styleGhostBtn(a, back);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(a, 72), dp(a, 38));
                row.addView(back, blp);
                back.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        try { d.dismiss(); } catch (Throwable ignore) {}
                        AlertDialog c = new AlertDialog.Builder(a)
                                .setTitle("回退这次更新？")
                                .setMessage("将把该批次更新的本地文件恢复到更新前的版本，页面随后自动刷新；当前页面数据请先保存好。")
                                .setPositiveButton("回退并刷新", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface dialog, int which) { rollbackLog(a, id); }
                                })
                                .setNegativeButton("取消", null).show();
                        UiV2Helper.styleVioletDialog(c);
                    }
                });
                list.addView(row);
            }
        }
        Button close = new Button(a);
        close.setText("关闭");
        close.setAllCaps(false);
        styleGhostBtn(a, close);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, dp(a, 42));
        clp.topMargin = dp(a, 10);
        root.addView(close, clp);
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignore) {} } });
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            try {
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.92f);
                lp.height = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.7f);
                w.setAttributes(lp);
            } catch (Throwable ignore) {}
        }
        d.show();
    }

    public static void rollbackLog(final Activity a, final String id) {
        if (a == null || id == null || id.isEmpty()) return;
        final Context ctx = a.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    JSONArray logs = loadLogs(ctx);
                    JSONObject target = null;
                    JSONArray next = new JSONArray();
                    for (int i = 0; i < logs.length(); i++) {
                        JSONObject l = logs.optJSONObject(i);
                        if (l == null) continue;
                        if (id.equals(l.optString("id"))) target = l; else next.put(l);
                    }
                    if (target == null) return;
                    File wd = webDir(ctx);
                    File sf = stateFile(ctx);
                    JSONObject state = sf.isFile() ? new JSONObject(readText(sf)) : new JSONObject();
                    File batchDir = new File(backupRoot(ctx), id);
                    JSONArray changed = target.optJSONArray("changed");
                    if (changed != null) {
                        for (int i = 0; i < changed.length(); i++) {
                            JSONObject ch = changed.optJSONObject(i);
                            if (ch == null) continue;
                            String path = ch.optString("path", "");
                            String prev = ch.optString("prev", "");
                            if (path.isEmpty()) continue;
                            File dest = new File(wd, path);
                            File bak = new File(batchDir, path);
                            if (!prev.isEmpty() && bak.isFile()) {
                                mkdirs(dest.getParentFile());
                                File tmp = new File(dest.getParentFile(), dest.getName() + ".rbtmp");
                                copyFile(bak, tmp);
                                if (dest.exists()) dest.delete();
                                tmp.renameTo(dest);
                                state.put(path, prev);
                            } else {
                                try { dest.delete(); } catch (Throwable ignore) {}
                                state.remove(path);
                            }
                        }
                    }
                    JSONArray added = target.optJSONArray("added");
                    if (added != null) {
                        for (int i = 0; i < added.length(); i++) {
                            String path = added.optString(i, "");
                            if (!path.isEmpty()) {
                                try { new File(wd, path).delete(); } catch (Throwable ignore) {}
                                state.remove(path);
                            }
                        }
                    }
                    writeText(sf, state.toString());
                    saveLogs(ctx, next);
                    try { deleteTree(batchDir); } catch (Throwable ignore) {}
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override public void run() {
                            toast(a, "已回退到更新前的本地文件，页面刷新中…");
                            if ("full".equals(edition(a))) reloadHome(a);
                        }
                    });
                } catch (Throwable t) {
                    toast(a, "回退失败：" + t.getMessage());
                }
            }
        }, "silong-edition-rollback").start();
    }

    // ------------------------------------------------------------ 工具

    private static GradientDrawable cardBg(Context c, int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radius));
        g.setStroke(dp(c, 1), stroke);
        return g;
    }

    private static void stylePrimaryBtn(Context c, Button b) {
        if (b == null) return;
        b.setTextColor(Color.WHITE);
        b.setBackground(cardBg(c, COL_ACCENT, 0x66FFFFFF, 12));
        b.setPadding(dp(c, 10), 0, dp(c, 10), 0);
    }

    private static void styleGhostBtn(Context c, Button b) {
        if (b == null) return;
        b.setTextColor(COL_TEXT);
        b.setBackground(cardBg(c, 0x331F1F1F, COL_LINE, 12));
        b.setPadding(dp(c, 10), 0, dp(c, 10), 0);
    }

    private static void styleDangerBtn(Context c, Button b) {
        if (b == null) return;
        b.setTextColor(0xFFECECEC);
        b.setBackground(cardBg(c, 0x662A1A1A, 0x66FF8A9E, 12));
        b.setPadding(dp(c, 10), 0, dp(c, 10), 0);
    }

    private static void mkdirs(File d) {
        try { if (d != null && !d.exists()) d.mkdirs(); } catch (Throwable ignore) {}
    }

    private static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] arr = f.listFiles();
            if (arr != null) for (File x : arr) deleteTree(x);
        }
        try { f.delete(); } catch (Throwable ignore) {}
    }

    private static void copyFile(File src, File dst) throws Exception {
        mkdirs(dst.getParentFile());
        FileInputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        try {
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
        } finally {
            try { in.close(); } catch (Throwable ignore) {}
            try { out.close(); } catch (Throwable ignore) {}
        }
    }

    private static String readText(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        } finally { try { in.close(); } catch (Throwable ignore) {} }
        return new String(bo.toByteArray(), "UTF-8");
    }

    private static void writeText(File f, String s) throws Exception {
        mkdirs(f.getParentFile());
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        FileOutputStream fo = new FileOutputStream(tmp);
        try { fo.write(s.getBytes("UTF-8")); fo.flush(); } finally { try { fo.close(); } catch (Throwable ignore) {} }
        if (f.exists()) f.delete();
        if (!tmp.renameTo(f)) throw new Exception("写入失败");
    }

    private static byte[] fetchBytes(String urlStr, int connectTimeout, int readTimeout) throws Exception {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL u = new URL(urlStr);
            conn = (HttpURLConnection) u.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Cache-Control", "no-cache");
            conn.setRequestProperty("Pragma", "no-cache");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) SilongEdition/10.8.5");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            in = new BufferedInputStream(conn.getInputStream());
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toByteArray();
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) {}
            try { if (conn != null) conn.disconnect(); } catch (Throwable ignore) {}
        }
    }

    private static String sha256(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            FileInputStream in = new FileInputStream(f);
            try {
                byte[] buf = new byte[32768];
                int n;
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            } finally { try { in.close(); } catch (Throwable ignore) {} }
            return hex(md.digest());
        } catch (Throwable t) { return ""; }
    }

    private static String sha256(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest(data));
        } catch (Throwable t) { return ""; }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        return sb.toString();
    }

    private static String encodePath(String path) {
        try {
            String[] parts = path.split("/");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) sb.append('/');
                sb.append(URLEncoder.encode(parts[i], "UTF-8").replace("+", "%20"));
            }
            return sb.toString();
        } catch (Throwable t) { return path; }
    }
}