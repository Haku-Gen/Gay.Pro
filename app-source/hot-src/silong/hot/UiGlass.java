package silong.hot;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 11.3.9 原生 Java / XML 界面统一「水感灰玻璃」系统：
 *  - 可在「菜单设置 → UI 设置」里统一调节不透明度（默认 5%）与毛玻璃模糊度（默认 5%）；
 *  - 底部导航栏、快捷上拉菜单使用 PixelCopy 抓取背景并做轻度模糊（真毛玻璃，不是灰色遮罩）；
 *  - 弹窗（设置 / 菜单设置 / UI 设置 / 标签页 / 各类 AlertDialog）在 Android 12+ 使用窗口背景模糊；
 *  - 所有原生填充色统一改成浅灰描边 + 当前不透明度的深灰玻璃，彻底去掉紫色残留。
 */
public final class UiGlass {

    public static final String PREFS = "silong_ui_glass";
    public static final String KEY_OPACITY = "ui_opacity_percent";
    public static final String KEY_BLUR = "ui_blur_percent";
    public static final int DEFAULT_PERCENT = 5;

    private static final int EDGE = 0x2EFFFFFF;
    private static final int COL_TEXT = 0xFFECECEC;
    private static final int COL_MUTED = 0xFFB3B3B3;

    private static volatile int sOpacity = DEFAULT_PERCENT;
    private static volatile int sBlur = DEFAULT_PERCENT;
    private static volatile boolean sLoaded = false;
    private static volatile Context sApp;
    private static final Object LOCK = new Object();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final Set<Drawable> ALL_DRAWABLES = Collections.newSetFromMap(new WeakHashMap<Drawable, Boolean>());
    private static final Map<Dialog, Boolean> DIALOGS = new WeakHashMap<Dialog, Boolean>();
    private static final Map<View, NavTracker> TRACKERS = new WeakHashMap<View, NavTracker>();
    private static final Map<Activity, View> ACTIVE_PANELS = new WeakHashMap<Activity, View>();
    private static final Map<View, Integer> PANEL_TOKENS = new WeakHashMap<View, Integer>();
    private static int sPanelTokenCounter = 0;

    private UiGlass() {}

    // ------------------------------------------------------------------ 偏好设置

    public static void init(Context c) {
        if (c == null) return;
        Context app = null;
        try { app = c.getApplicationContext(); } catch (Throwable ignore) {}
        if (app != null) sApp = app;
        if (sLoaded) return;
        synchronized (LOCK) {
            if (sLoaded) return;
            Context ctx = sApp;
            if (ctx == null) ctx = c;
            try {
                SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                sOpacity = clampPercent(sp.getInt(KEY_OPACITY, DEFAULT_PERCENT));
                sBlur = clampPercent(sp.getInt(KEY_BLUR, DEFAULT_PERCENT));
            } catch (Throwable ignore) {
                sOpacity = DEFAULT_PERCENT;
                sBlur = DEFAULT_PERCENT;
            }
            sLoaded = true;
        }
    }

    private static int clampPercent(int v) {
        return v < 0 ? 0 : (v > 100 ? 100 : v);
    }

    public static int opacityPercent() {
        if (!sLoaded && sApp != null) init(sApp);
        return sOpacity;
    }

    public static int blurPercent() {
        if (!sLoaded && sApp != null) init(sApp);
        return sBlur;
    }

    public static void setOpacityPercent(Context c, int percent) {
        init(c);
        int v = clampPercent(percent);
        sOpacity = v;
        Context ctx = sApp != null ? sApp : c;
        try { if (ctx != null) ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_OPACITY, v).apply(); } catch (Throwable ignore) {}
        refreshAll();
    }

    public static void setBlurPercent(Context c, int percent) {
        init(c);
        int v = clampPercent(percent);
        sBlur = v;
        Context ctx = sApp != null ? sApp : c;
        try { if (ctx != null) ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_BLUR, v).apply(); } catch (Throwable ignore) {}
        refreshAll();
        refreshDialogBlur();
    }

    public static void resetDefaults(Context c) {
        init(c);
        sOpacity = DEFAULT_PERCENT;
        sBlur = DEFAULT_PERCENT;
        Context ctx = sApp != null ? sApp : c;
        try {
            if (ctx != null) ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putInt(KEY_OPACITY, DEFAULT_PERCENT).putInt(KEY_BLUR, DEFAULT_PERCENT).apply();
        } catch (Throwable ignore) {}
        refreshAll();
        refreshDialogBlur();
    }

    private static void refreshDialogBlur() {
        try {
            List<Dialog> dl = new ArrayList<Dialog>(DIALOGS.keySet());
            for (Dialog d : dl) {
                try { if (d != null && d.isShowing()) applyWindowBlur(d); } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
    }

    /** 某个 0-100 百分比对应的透明度（默认 5% -> 13/255）。 */
    public static int alphaFor(int percent) {
        int v = clampPercent(percent);
        return Math.round(255f * v / 100f);
    }

    /** 当前设置下，某个深色/彩色表面色 -> 浅灰玻璃填充色（保留水感透明度）。 */
    public static int surfaceColor(int baseColor) {
        if (Color.alpha(baseColor) == 0) return baseColor;
        int r = Color.red(baseColor), g = Color.green(baseColor), b = Color.blue(baseColor);
        int avg = (r * 30 + g * 59 + b * 11) / 100;
        int neutral;
        if (avg < 70) neutral = 0x1A1A1A;
        else if (avg < 165) neutral = 0x242424;
        else neutral = 0x323232;
        return Color.argb(alphaFor(opacityPercent()), neutral, neutral, neutral);
    }

    /** 图标/文字用的浅灰（0xFFECECEC / 0xFFB3B3B3）。 */
    public static int textGray(boolean primary) {
        return primary ? COL_TEXT : COL_MUTED;
    }

    /** 当前模糊度对应的窗口/控件模糊半径（px）。5% 约等于 3dp，只是轻毛玻璃。 */
    public static int blurRadiusPx(Context c) {
        int p = blurPercent();
        if (p <= 0) return 0;
        float density = 3f;
        try { if (c != null) density = c.getResources().getDisplayMetrics().density; } catch (Throwable ignore) {}
        float dp = (p / 100f) * 60f; // 100% = 60dp，5% = 3dp
        return Math.max(1, Math.round(dp * density));
    }

    private static int dp(Context c, float v) {
        try { return Math.round(v * c.getResources().getDisplayMetrics().density); } catch (Throwable ignore) { return Math.round(v * 3f); }
    }

    private static Activity activityOf(Context c) {
        try {
            int guard = 0;
            while (c instanceof ContextWrapper && !(c instanceof Activity) && guard++ < 8) {
                c = ((ContextWrapper) c).getBaseContext();
            }
            if (c instanceof Activity) return (Activity) c;
        } catch (Throwable ignore) {}
        return null;
    }

    // ------------------------------------------------------------------ 毛玻璃 Drawable

    public static FrostedDrawable roundedDrawable(Context c, float radiusDp, boolean stroke) {
        return new FrostedDrawable(c, new float[]{radiusDp, radiusDp, radiusDp, radiusDp, radiusDp, radiusDp, radiusDp, radiusDp}, stroke);
    }

    public static FrostedDrawable roundedDrawable(Context c, float[] radiiDp, boolean stroke) {
        return new FrostedDrawable(c, radiiDp, stroke);
    }

    /** 弹窗/卡片用：当前不透明度的深灰玻璃 + 浅灰描边。 */
    public static Drawable dialogDrawable(Context c, float radiusDp) {
        return roundedDrawable(c, radiusDp, true);
    }

    /** 上拉菜单用：顶部圆角、底部直角，与底栏上边界拼接。 */
    public static Drawable panelDrawable(Context c, float topRadiusDp) {
        return roundedDrawable(c, new float[]{topRadiusDp, topRadiusDp, topRadiusDp, topRadiusDp, 0f, 0f, 0f, 0f}, true);
    }

    public static void setBackground(View v, Drawable d) {
        if (v == null || d == null) return;
        v.setBackground(d);
    }

    public static void refreshAll() {
        try {
            List<Drawable> ds = new ArrayList<Drawable>(ALL_DRAWABLES);
            for (Drawable d : ds) {
                if (d instanceof FrostedDrawable) {
                    FrostedDrawable f = (FrostedDrawable) d;
                    f.setOpacityPercent(sOpacity);
                    f.invalidateSelf();
                }
            }
        } catch (Throwable ignore) {}
        try {
            List<View> ns = new ArrayList<View>(TRACKERS.keySet());
            for (View v : ns) {
                if (v != null) {
                    if (v instanceof JellyNavBar) {
                        try { ((JellyNavBar) v).refreshGlass(); } catch (Throwable ignore) {}
                    }
                    FrostedDrawable fd = bgOf(v);
                    if (fd != null && sBlur <= 0) fd.clearBitmap();
                    NavTracker t = TRACKERS.get(v);
                    if (t != null) t.captureNow();
                }
            }
            for (Map.Entry<Activity, View> e : new ArrayList<Map.Entry<Activity, View>>(ACTIVE_PANELS.entrySet())) {
                final Activity a = e.getKey();
                final View panel = e.getValue();
                if (a != null && panel != null && panel.getVisibility() == View.VISIBLE) capturePanel(a, panel);
            }
        } catch (Throwable ignore) {}
    }

    private static FrostedDrawable bgOf(View v) {
        if (v == null) return null;
        try { Drawable d = v.getBackground(); return d instanceof FrostedDrawable ? (FrostedDrawable) d : null; } catch (Throwable ignore) { return null; }
    }

    /** 弹窗窗口级毛玻璃（Android 12+ 真模糊；旧系统自动退化为纯半透明）。 */
    public static void applyWindowBlur(Dialog d) {
        if (d == null) return;
        try {
            init(d.getContext());
            DIALOGS.put(d, Boolean.TRUE);
            Window w = d.getWindow();
            if (w == null) return;
            Context c = d.getContext();
            int px = blurRadiusPx(c);
            WindowManager.LayoutParams lp = w.getAttributes();
            if (lp == null) return;
            if (Build.VERSION.SDK_INT >= 31) {
                if (px > 0) {
                    lp.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
                    try { lp.setBlurBehindRadius(px); } catch (Throwable ignore) {}
                    try { w.setBackgroundBlurRadius(px); } catch (Throwable ignore) {}
                } else {
                    lp.flags &= ~WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
                    try { lp.setBlurBehindRadius(0); } catch (Throwable ignore) {}
                    try { w.setBackgroundBlurRadius(0); } catch (Throwable ignore) {}
                }
                try { w.setAttributes(lp); } catch (Throwable ignore) {}
            } else if (px > 0) {
                lp.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
                try { w.setAttributes(lp); } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
    }

    /** 只更新窗口模糊，不重复登记（给 UI 设置弹窗实时调模糊度用）。 */
    public static void updateWindowBlur(Dialog d) {
        applyWindowBlur(d);
    }

    // ------------------------------------------------------------------ 底栏 / 上拉菜单背景抓取

    public static void attachNavBackdrop(View bar) {
        if (bar == null) return;
        init(bar.getContext());
        NavTracker t = TRACKERS.get(bar);
        if (t == null) {
            t = new NavTracker(bar);
            TRACKERS.put(bar, t);
        }
        t.start();
    }

    private static void capturePanel(final Activity a, final View panel) {
        if (a == null || panel == null) return;
        FrostedDrawable fd = bgOf(panel);
        if (fd == null) return;
        if (blurPercent() <= 0) {
            fd.clearBitmap();
            if (panel.getAlpha() < 0.99f) panel.setAlpha(1f);
            return;
        }
        Integer old = PANEL_TOKENS.get(panel);
        final int token = ++sPanelTokenCounter;
        PANEL_TOKENS.put(panel, token);
        panel.setAlpha(0f);
        panel.post(new Runnable() {
            @Override public void run() {
                try {
                    if (ACTIVE_PANELS.get(a) != panel || panel.getVisibility() != View.VISIBLE) return;
                    int w = panel.getWidth(), h = panel.getHeight();
                    if (w < 8 || h < 8) return;
                    int[] loc = new int[2];
                    panel.getLocationInWindow(loc);
                    Rect src = new Rect(loc[0], loc[1], loc[0] + w, loc[1] + h);
                    int ow = Math.max(24, w / 10), oh = Math.max(16, h / 10);
                    captureRect(a, src, ow, oh, new CaptureCallback() {
                        @Override public void onBitmap(Bitmap b) {
                            if (b == null) { restorePanelAlpha(a, panel, token); return; }
                            if (ACTIVE_PANELS.get(a) != panel || !panel.isAttachedToWindow()) { b.recycle(); return; }
                            Integer cur = PANEL_TOKENS.get(panel);
                            if (cur == null || cur != token) { b.recycle(); return; }
                            FrostedDrawable f = bgOf(panel);
                            if (f != null) f.setBitmap(b);
                            restorePanelAlpha(a, panel, token);
                        }
                    });
                    panel.postDelayed(new Runnable() {
                        @Override public void run() { restorePanelAlpha(a, panel, token); }
                    }, 480L);
                } catch (Throwable t) { restorePanelAlpha(a, panel, token); }
            }
        });
    }

    private static void restorePanelAlpha(final Activity a, final View panel, final int token) {
        try {
            Integer cur = PANEL_TOKENS.get(panel);
            if (cur != null && cur == token && ACTIVE_PANELS.get(a) == panel && panel.getAlpha() < 0.99f) {
                panel.animate().alpha(1f).setDuration(140L).start();
            }
        } catch (Throwable ignore) { try { panel.setAlpha(1f); } catch (Throwable ignore2) {} }
    }

    /** 上拉菜单显示前调用：记录它并抓取被菜单盖住的网页画面做真毛玻璃。 */
    public static void onPanelShown(Activity a, View panel) {
        if (a == null || panel == null) return;
        init(a);
        ACTIVE_PANELS.put(a, panel);
        if (blurPercent() > 0) capturePanel(a, panel);
        else {
            FrostedDrawable fd = bgOf(panel);
            if (fd != null) fd.clearBitmap();
            panel.setAlpha(1f);
        }
    }

    public static void onPanelHidden(Activity a, View panel) {
        if (panel == null) return;
        if (a != null && ACTIVE_PANELS.get(a) == panel) ACTIVE_PANELS.remove(a);
        PANEL_TOKENS.remove(panel);
        FrostedDrawable fd = bgOf(panel);
        if (fd != null) fd.clearBitmap();
        try { panel.setAlpha(1f); } catch (Throwable ignore) {}
    }

    private static void captureRect(final Activity a, Rect src, int outW, int outH, final CaptureCallback cb) {
        if (Build.VERSION.SDK_INT < 26 || a == null || a.getWindow() == null || src == null) {
            if (cb != null) cb.onBitmap(null);
            return;
        }
        final Bitmap raw;
        final Rect r;
        try {
            Window w = a.getWindow();
            View decor = w.getDecorView();
            int dw = decor.getWidth(), dh = decor.getHeight();
            r = new Rect(src);
            if (dw > 0 && dh > 0) {
                r.left = Math.max(0, Math.min(dw - 1, r.left));
                r.top = Math.max(0, Math.min(dh - 1, r.top));
                r.right = Math.max(r.left + 1, Math.min(dw, r.right));
                r.bottom = Math.max(r.top + 1, Math.min(dh, r.bottom));
            }
            if (r.width() < 3 || r.height() < 3) { if (cb != null) cb.onBitmap(null); return; }
            raw = Bitmap.createBitmap(r.width(), r.height(), Bitmap.Config.ARGB_8888);
        } catch (Throwable t) {
            if (cb != null) cb.onBitmap(null);
            return;
        }
        try {
            PixelCopy.request(a.getWindow(), r, raw, new PixelCopy.OnPixelCopyFinishedListener() {
                @Override public void onPixelCopyFinished(int copyResult) {
                    try {
                        Bitmap tiny = null;
                        if (copyResult == PixelCopy.SUCCESS) {
                            tiny = downsampleAndBlur(raw, outW, outH);
                        }
                        raw.recycle();
                        if (cb != null) cb.onBitmap(tiny);
                    } catch (Throwable t) {
                        try { raw.recycle(); } catch (Throwable ignore) {}
                        if (cb != null) cb.onBitmap(null);
                    }
                }
            }, MAIN);
        } catch (Throwable t) {
            try { raw.recycle(); } catch (Throwable ignore) {}
            if (cb != null) cb.onBitmap(null);
        }
    }

    private static Bitmap downsampleAndBlur(Bitmap raw, int outW, int outH) {
        int w = Math.max(8, outW), h = Math.max(8, outH);
        Bitmap tiny = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(tiny);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        canvas.drawBitmap(raw, new Rect(0, 0, raw.getWidth(), raw.getHeight()), new Rect(0, 0, w, h), p);
        int pct = blurPercent();
        int radius = Math.max(0, Math.round(pct / 100f * 10f)); // 5% -> 1px（已叠加 10 倍降采样柔化）
        if (radius <= 0) return tiny;
        try {
            int[] pix = new int[w * h];
            tiny.getPixels(pix, 0, w, 0, 0, w, h);
            pix = boxBlur(pix, w, h, radius);
            pix = boxBlur(pix, w, h, radius);
            tiny.setPixels(pix, 0, w, 0, 0, w, h);
        } catch (Throwable ignore) {}
        return tiny;
    }

    private static int[] boxBlur(int[] src, int w, int h, int radius) {
        int[] tmp = new int[w * h];
        int[] out = new int[w * h];
        int div = radius * 2 + 1;
        // horizontal
        for (int y = 0; y < h; y++) {
            int a = 0, r = 0, g = 0, b = 0;
            for (int x = -radius; x <= radius; x++) {
                int c = src[y * w + Math.max(0, Math.min(w - 1, x))];
                a += Color.alpha(c); r += Color.red(c); g += Color.green(c); b += Color.blue(c);
            }
            for (int x = 0; x < w; x++) {
                tmp[y * w + x] = Color.argb(a / div, r / div, g / div, b / div);
                int outX = Math.max(0, Math.min(w - 1, x - radius));
                int inX = Math.max(0, Math.min(w - 1, x + radius + 1));
                int co = src[y * w + outX], ci = src[y * w + inX];
                a += Color.alpha(ci) - Color.alpha(co);
                r += Color.red(ci) - Color.red(co);
                g += Color.green(ci) - Color.green(co);
                b += Color.blue(ci) - Color.blue(co);
            }
        }
        // vertical
        for (int x = 0; x < w; x++) {
            int a = 0, r = 0, g = 0, b = 0;
            for (int y = -radius; y <= radius; y++) {
                int c = tmp[Math.max(0, Math.min(h - 1, y)) * w + x];
                a += Color.alpha(c); r += Color.red(c); g += Color.green(c); b += Color.blue(c);
            }
            for (int y = 0; y < h; y++) {
                out[y * w + x] = Color.argb(a / div, r / div, g / div, b / div);
                int outY = Math.max(0, Math.min(h - 1, y - radius));
                int inY = Math.max(0, Math.min(h - 1, y + radius + 1));
                int co = tmp[outY * w + x], ci = tmp[inY * w + x];
                a += Color.alpha(ci) - Color.alpha(co);
                r += Color.red(ci) - Color.red(co);
                g += Color.green(ci) - Color.green(co);
                b += Color.blue(ci) - Color.blue(co);
            }
        }
        return out;
    }

    private interface CaptureCallback { void onBitmap(Bitmap b); }

    /** 底栏持续抓取正上方一条画面作为背景：随滚动/切换页面自动更新，不包含底栏自身。 */
    private static final class NavTracker implements Runnable {
        final WeakReference<View> ref;
        boolean busy;
        boolean started;

        NavTracker(View bar) { ref = new WeakReference<View>(bar); }

        void start() {
            if (started) return;
            started = true;
            MAIN.postDelayed(this, 120L);
        }

        void captureNow() {
            View bar = ref.get();
            if (bar == null) return;
            MAIN.removeCallbacks(this);
            MAIN.post(this);
        }

        @Override public void run() {
            final View bar = ref.get();
            if (bar == null) return;
            try {
                if (!bar.isAttachedToWindow()) {
                    MAIN.postDelayed(this, 900L);
                    return;
                }
                Activity a = activityOf(bar.getContext());
                if (a != null) {
                    View panel = ACTIVE_PANELS.get(a);
                    boolean panelOpen = panel != null && panel.getVisibility() == View.VISIBLE;
                    if (bar.getVisibility() == View.VISIBLE && bar.getAlpha() > 0.05f && blurPercent() > 0
                            && !panelOpen && !busy && a.hasWindowFocus()) {
                        int w = bar.getWidth(), h = bar.getHeight();
                        if (w > 8 && h > 8) {
                            int[] loc = new int[2];
                            bar.getLocationInWindow(loc);
                            int top = loc[1];
                            int bottom = Math.min(top, Math.max(1, top));
                            Rect src = new Rect(loc[0], Math.max(0, top - h), loc[0] + w, bottom);
                            if (src.height() >= 6 && src.width() >= 8) {
                                busy = true;
                                int ow = Math.max(24, w / 10), oh = Math.max(8, h / 10);
                                captureRect(a, src, ow, oh, new CaptureCallback() {
                                    @Override public void onBitmap(Bitmap b) {
                                        busy = false;
                                        View v = ref.get();
                                        if (v == null || b == null) { if (b != null) b.recycle(); return; }
                                        if (blurPercent() <= 0) { b.recycle(); return; }
                                        FrostedDrawable fd = bgOf(v);
                                        if (fd != null) fd.setBitmap(b); else b.recycle();
                                    }
                                });
                            }
                        }
                    } else if (blurPercent() <= 0) {
                        FrostedDrawable fd = bgOf(bar);
                        if (fd != null) fd.clearBitmap();
                    }
                }
            } catch (Throwable ignore) {}
            MAIN.postDelayed(this, 480L);
        }
    }

    // ------------------------------------------------------------------ 树遍历：统一不透明度、去紫、浅灰

    public static boolean isPurple(int col) {
        int r = Color.red(col), g = Color.green(col), b = Color.blue(col);
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (max - min < 10) return false;
        return (b > g + 8 && r > g - 6) || (b > 140 && r > g + 20);
    }

    /** 把弹窗/卡片/按钮/输入框的全部背景统一为当前不透明度的灰玻璃，并中和紫色文字。 */
    public static void applyTreeSurfaces(View v) {
        if (v == null) return;
        try {
            Context c = v.getContext();
            init(c);
            Drawable d = v.getBackground();
            if (d instanceof GradientDrawable) {
                mapGradient((GradientDrawable) d.mutate(), c);
            } else if (d instanceof RippleDrawable) {
                try {
                    Drawable layer = ((RippleDrawable) d).getDrawable(0);
                    if (layer instanceof GradientDrawable) mapGradient((GradientDrawable) layer.mutate(), c);
                } catch (Throwable ignore) {}
                v.invalidate();
            } else if (d instanceof ColorDrawable) {
                int col = ((ColorDrawable) d).getColor();
                if (Color.alpha(col) > 0 && !isBrightAccent(col)) {
                    int m = surfaceColor(col);
                    if (m != col) v.setBackgroundColor(m);
                }
            }
            if (v instanceof TextView && !(v instanceof EditText)) {
                TextView tv = (TextView) v;
                int col = tv.getCurrentTextColor();
                if (isPurple(col)) {
                    int lum = (Color.red(col) * 30 + Color.green(col) * 59 + Color.blue(col) * 11) / 100;
                    tv.setTextColor(Color.argb(Color.alpha(col), Color.red(lum >= 120 ? COL_TEXT : COL_MUTED),
                            Color.green(lum >= 120 ? COL_TEXT : COL_MUTED), Color.blue(lum >= 120 ? COL_TEXT : COL_MUTED)));
                } else if (col == 0xFFFFFFFF) {
                    tv.setTextColor(COL_TEXT);
                }
            }
            if (v instanceof CompoundButton) {
                try {
                    CompoundButton cb = (CompoundButton) v;
                    int cur = cb.getCurrentTextColor();
                    if (isPurple(cur)) cb.setTextColor(COL_TEXT);
                } catch (Throwable ignore) {}
            }
            if (v instanceof ImageView) {
                // 原生图标若被染成紫色，换成浅灰；不碰实际图片内容
                try {
                    ImageView iv = (ImageView) v;
                    if (iv.getColorFilter() != null) iv.setColorFilter(COL_TEXT);
                } catch (Throwable ignore) {}
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) applyTreeSurfaces(g.getChildAt(i));
            }
        } catch (Throwable ignore) {}
    }

    private static boolean isBrightAccent(int col) {
        int r = Color.red(col), g = Color.green(col), b = Color.blue(col);
        return r > 205 && g > 205 && b > 205;
    }

    private static void mapGradient(GradientDrawable gd, Context c) {
        boolean had = false;
        try {
            int[] cols = null;
            try { cols = gd.getColors(); } catch (Throwable ignore) {}
            if (cols != null && cols.length > 0) {
                int[] nc = new int[cols.length];
                boolean any = false;
                for (int i = 0; i < cols.length; i++) {
                    int col = cols[i];
                    if (Color.alpha(col) == 0) { nc[i] = col; continue; }
                    nc[i] = surfaceColor(col);
                    any = true;
                }
                if (any) { try { gd.setColors(nc); } catch (Throwable ignore) {} }
                had = any;
            } else {
                int col = 0;
                try {
                    ColorStateList csl = gd.getColor();
                    if (csl != null) col = csl.getDefaultColor();
                } catch (Throwable ignore) {}
                if (col != 0 && Color.alpha(col) > 0) {
                    int m = surfaceColor(col);
                    if (m != col) { gd.setColor(m); had = true; }
                }
            }
            if (had) {
                try { gd.setStroke(Math.max(1, dp(c, 1f)), EDGE); } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
    }

    // ------------------------------------------------------------------ 自定义 Drawable

    public static final class FrostedDrawable extends Drawable {
        private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path path = new Path();
        private final float[] radiiPx;
        private final boolean stroke;
        private final float strokeWidth;
        private final float outlineRadius;
        private int opacityPercent;
        private Bitmap bitmap;

        FrostedDrawable(Context c, float[] radiiDp, boolean stroke) {
            if (c != null) init(c);
            float density = 3f;
            try { if (c != null) density = c.getResources().getDisplayMetrics().density; } catch (Throwable ignore) {}
            radiiPx = new float[8];
            if (radiiDp != null && radiiDp.length >= 8) {
                for (int i = 0; i < 8; i++) radiiPx[i] = Math.max(0f, radiiDp[i] * density);
            }
            float r = radiiPx[0];
            boolean same = true;
            for (int i = 1; i < 8; i++) if (Math.abs(radiiPx[i] - r) > 0.01f) { same = false; break; }
            outlineRadius = same ? r : 0f;
            this.stroke = stroke;
            this.strokeWidth = Math.max(1f, density);
            this.opacityPercent = opacityPercent();
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setColor(EDGE);
            strokePaint.setStrokeWidth(strokeWidth);
            ALL_DRAWABLES.add(this);
        }

        public void setOpacityPercent(int p) { opacityPercent = clampPercent(p); }
        public int getOpacityPercent() { return opacityPercent; }

        public void setBitmap(Bitmap b) {
            bitmap = b;
            invalidateSelf();
        }

        public boolean hasBitmap() { return bitmap != null; }

        public void clearBitmap() {
            if (bitmap != null) {
                bitmap = null;
                invalidateSelf();
            }
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b == null || b.isEmpty()) return;
            rect.set(b);
            path.reset();
            path.addRoundRect(rect, radiiPx, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(path);
            if (bitmap != null && !bitmap.isRecycled()) {
                canvas.drawBitmap(bitmap, null, rect, bitmapPaint);
            }
            int alpha = alphaFor(opacityPercent);
            fillPaint.setColor(Color.argb(alpha, 0x18, 0x18, 0x18));
            canvas.drawRect(rect, fillPaint);
            canvas.restore();
            if (stroke) canvas.drawPath(path, strokePaint);
        }

        @Override public void getOutline(Outline outline) {
            try {
                if (outlineRadius > 0f) outline.setRoundRect(getBounds(), outlineRadius);
                else outline.setRect(getBounds());
            } catch (Throwable ignore) {}
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter colorFilter) { fillPaint.setColorFilter(colorFilter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
