package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 巳泷资源库 10.6.7 · 统一加载提示与组合内核自动切换（DawnUI 10.6.7）
 * - 每次打开网站先显示原生加载提示，页面首帧可见后淡出，解决黑屏/无提示。
 * - 组合内核：系统 WebView 内核 -> 无缓存兼容模式 -> 系统已安装浏览器内核，失败自动切换。
 */
public final class SilongDawnUi {
    private static final int BG = 0xFF14111F;
    private static final int FG = 0xFFF1ECFF;
    private static final int MUTED = 0xFFA99BC9;
    private static final int LINE = 0xFF2E2450;
    private static final int ACCENT = 0xFF7C4DFF;
    private static final long STAGE1_MS = 10500L;
    private static final long STAGE2_MS = 7500L;

    private static final Map<Activity, LoadState> STATES = new WeakHashMap<Activity, LoadState>();

    private static final class LoadState {
        FrameLayout overlay;
        TextView title;
        TextView subtitle;
        TextView hint;
        ProgressBar bar;
        Handler handler = new Handler(Looper.getMainLooper());
        Runnable stage1;
        Runnable stage2;
        String url;
        WeakReference<WebView> webRef;
        long startedAt;
        boolean committed;
        int stage;
    }

    private SilongDawnUi() {}

    private static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static GradientDrawable round(int fill, int stroke, int radius, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radius));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    private static LoadState state(Activity a) {
        if (a == null || a.isFinishing()) return null;
        LoadState s = STATES.get(a);
        if (s == null) {
            s = new LoadState();
            STATES.put(a, s);
        }
        return s;
    }

    private static void ensureView(final Activity a, LoadState s) {
        if (s.overlay != null) return;
        final FrameLayout root = new FrameLayout(a);
        root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setBackgroundColor(BG);
        root.setClickable(true);
        root.setFocusable(true);

        LinearLayout center = new LinearLayout(a);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        center.setPadding(dp(a, 28), dp(a, 28), dp(a, 28), dp(a, 28));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        root.addView(center, clp);

        TextView mark = new TextView(a);
        mark.setText("巳");
        mark.setTextColor(0xFFFFFFFF);
        mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        mark.setTypeface(Typeface.DEFAULT_BOLD);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(round(ACCENT, 0, 14, a));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52));
        center.addView(mark, mlp);

        s.title = new TextView(a);
        s.title.setText("正在打开网页");
        s.title.setTextColor(FG);
        s.title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        s.title.setTypeface(Typeface.DEFAULT_BOLD);
        s.title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(a, 18);
        center.addView(s.title, tlp);

        s.subtitle = new TextView(a);
        s.subtitle.setText("");
        s.subtitle.setTextColor(0xFFA99BC9);
        s.subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        s.subtitle.setGravity(Gravity.CENTER);
        s.subtitle.setSingleLine(true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(a, 8);
        center.addView(s.subtitle, slp);

        s.bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        s.bar.setMax(100);
        s.bar.setProgress(8);
        try { s.bar.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT)); } catch (Throwable ignore) {}
        try { s.bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(LINE)); } catch (Throwable ignore) {}
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(a, 190), dp(a, 4));
        blp.topMargin = dp(a, 22);
        center.addView(s.bar, blp);

        s.hint = new TextView(a);
        s.hint.setText("组合内核自动加速 · 失败自动切换");
        s.hint.setTextColor(MUTED);
        s.hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        s.hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(a, 14);
        center.addView(s.hint, hlp);

        s.overlay = root;
        ViewGroup content = (ViewGroup) a.findViewById(android.R.id.content);
        if (content != null) {
            content.addView(root);
            root.bringToFront();
        }
    }

    private static String hostOf(String url) {
        try {
            Uri u = Uri.parse(url);
            String h = u.getHost();
            return h == null ? url : h;
        } catch (Throwable ignore) { return url; }
    }

    private static void cancelTimers(LoadState s) {
        if (s == null) return;
        if (s.stage1 != null) s.handler.removeCallbacks(s.stage1);
        if (s.stage2 != null) s.handler.removeCallbacks(s.stage2);
        s.stage1 = null;
        s.stage2 = null;
    }

    /** 10.8.5：彻底移除人为黑屏加载遮罩与“正在打开网页”页，交回原生 WebView 直接渲染，避免慢和黑屏。 */
    public static void showLoading(final Activity a) {
        hideLoading(a);
    }

    /** 10.8.5：不再显示加载页，也不再在 10.5s 后清空缓存重载或跳外部浏览器。 */
    public static void onPageStarted(final Activity a, final WebView wv, final String url) {
        if (a == null) return;
        final LoadState s = state(a);
        if (s != null) cancelTimers(s);
    }

    public static void updateLoading(final Activity a, final int progress) {
        if (a == null || a.isFinishing()) return;
        if (Looper.myLooper() != Looper.getMainLooper()) {
            try { a.runOnUiThread(new Runnable() { @Override public void run() { updateLoading(a, progress); } }); } catch (Throwable ignore) {}
            return;
        }
        try {
            View decor = a.getWindow() != null ? a.getWindow().getDecorView() : null;
            View content = decor != null ? decor.findViewById(android.R.id.content) : null;
            if (!(content instanceof ViewGroup)) return;
            ViewGroup root = (ViewGroup) content;
            ProgressBar bar = null;
            try { View f = root.findViewWithTag("sl_load_bar"); if (f instanceof ProgressBar) bar = (ProgressBar) f; } catch (Throwable ignore) {}
            if (bar == null) {
                ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
                pb.setTag("sl_load_bar");
                pb.setMax(100);
                pb.setProgress(0);
                try { pb.setProgressTintList(ColorStateList.valueOf(0xFF9D6CFF)); } catch (Throwable ignore) {}
                try { pb.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF)); } catch (Throwable ignore) {}
                try { pb.setIndeterminate(false); } catch (Throwable ignore) {}
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(2, dp(a, 3)));
                lp.gravity = Gravity.TOP;
                root.addView(pb, lp);
                bar = pb;
            }
            int p = Math.max(0, Math.min(100, progress));
            bar.setProgress(p);
            bar.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
        } catch (Throwable ignore) {}
    }

    public static void hideLoading(final Activity a) {
        if (a == null) return;
        try {
            View decor = a.getWindow() != null ? a.getWindow().getDecorView() : null;
            View f = decor != null ? decor.findViewById(android.R.id.content) : null;
            if (f instanceof ViewGroup) {
                View bar = ((ViewGroup) f).findViewWithTag("sl_load_bar");
                if (bar != null) bar.setVisibility(View.GONE);
            }
        } catch (Throwable ignore) {}
        final LoadState s = STATES.get(a);
        if (s == null || s.overlay == null) return;
        cancelTimers(s);
        try {
            s.overlay.clearAnimation();
            s.overlay.setVisibility(View.GONE);
            if (s.overlay.getParent() instanceof ViewGroup) ((ViewGroup) s.overlay.getParent()).removeView(s.overlay);
            s.overlay = null;
        } catch (Throwable ignore) {}
    }

    private static void switchToCompatEngine(final Activity a, final LoadState s, final WebView wv, final String url) {
        if (s.committed || a.isFinishing()) return;
        s.stage = 1;
        s.title.setText("正在切换兼容内核");
        s.hint.setText("当前内核响应较慢 · 已自动启用无缓存兼容模式");
        s.bar.setProgress(35);
        boolean retried = false;
        if (wv != null) {
            try {
                wv.stopLoading();
                wv.clearCache(true);
                WebSettings ws = wv.getSettings();
                ws.setJavaScriptEnabled(true);
                ws.setDomStorageEnabled(true);
                ws.setDatabaseEnabled(true);
                try { ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW); } catch (Throwable ignore) {}
                try { ws.setCacheMode(WebSettings.LOAD_NO_CACHE); } catch (Throwable ignore) {}
                String ua = ws.getUserAgentString();
                if (ua != null && !ua.contains("SilongEngine/10.6.7")) {
                    ws.setUserAgentString(ua + " SilongEngine/10.6.7");
                }
                wv.loadUrl(url);
                retried = true;
            } catch (Throwable ignore) {}
        }
        if (!retried) {
            switchToExternalEngine(a, s, url, true);
            return;
        }
        s.stage2 = new Runnable() {
            @Override public void run() {
                if (s.committed || s.stage >= 2) return;
                s.stage = 2;
                switchToExternalEngine(a, s, url, false);
            }
        };
        s.handler.postDelayed(s.stage2, STAGE2_MS);
    }

    private static void switchToExternalEngine(final Activity a, final LoadState s, final String url, boolean immediate) {
        String label = immediate ? "内置内核不可用" : "内置内核仍然超时";
        if (s.title != null) s.title.setText("正在切换系统浏览器内核");
        if (s.hint != null) s.hint.setText(label + " · 自动调用设备已安装浏览器");
        if (s.bar != null) s.bar.setProgress(88);
        boolean ok = openBestBrowser(a, url);
        if (ok) {
            Toast.makeText(a, label + "，已自动切换到系统浏览器内核", Toast.LENGTH_SHORT).show();
            s.handler.postDelayed(new Runnable() {
                @Override public void run() { hideLoading(a); }
            }, 500);
        } else {
            if (s.hint != null) s.hint.setText("未找到可用浏览器内核 · 请检查网络后重试");
            s.handler.postDelayed(new Runnable() {
                @Override public void run() { hideLoading(a); }
            }, 1800);
        }
    }

    /** 组合内核：依次尝试已安装的 Chrome / Edge / Firefox / 夸克 / UC / 系统浏览器。 */
    public static boolean openBestBrowser(Context ctx, String url) {
        if (ctx == null || url == null || url.trim().isEmpty()) return false;
        final String[] pkgs = new String[]{
                "com.android.chrome", "com.chrome.beta", "com.chrome.dev",
                "com.microsoft.emmx", "org.mozilla.firefox", "org.mozilla.firefox_beta",
                "com.quark.browser", "com.UCMobile", "com.tencent.mtt",
                "com.android.browser", "com.sec.android.app.sbrowser",
                "com.huawei.browser", "com.heytap.browser", "com.vivo.browser", "com.miui.browser"
        };
        Uri uri = Uri.parse(url);
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : pkgs) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, uri);
                i.setPackage(pkg);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (i.resolveActivity(pm) != null) {
                    ctx.startActivity(i);
                    return true;
                }
            } catch (Throwable ignore) {}
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, uri);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return true;
        } catch (Throwable ignore) { return false; }
    }

    public static void toast(final Activity a, final String msg) {
        if (a == null) return;
        try { Toast.makeText(a, msg, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
    }
}
