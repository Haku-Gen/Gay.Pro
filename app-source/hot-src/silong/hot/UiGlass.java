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
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.ValueCallback;
import android.webkit.WebView;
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
 * 11.3.12 原生 Java / XML 界面统一「液态灰玻璃」系统：
 *  - 可在「主题设置 → UI 设置」里统一调节不透明度（默认 5%）与毛玻璃模糊度（默认 5%）；
 *  - 底部导航栏不做任何实时/定时抓屏：滑动时零抓屏零模糊计算、零 Handler 重排/零反射，保持 5% 透明玻璃；
 *    仅当用户停止滑动后做一次极小的条形 PixelCopy（反射调用，兼容 API 24），生成静态模糊底图后持久复用；
 *  - 参考青音液态玻璃 3.0 的分层高光/镜面边缘做法：透明底图只按约 59% 叠入，加对角高光、内镜面渐变描边与底部压暗，
 *    让底栏真正透出背后的页面，同时浅灰图标仍然清晰、不靠提高底色不透明度；
 *  - 弹窗（设置 / 主题设置 / UI 设置 / 标签页 / 各类 AlertDialog）在 Android 12+ 使用窗口背景模糊；
 *  - 所有原生填充色统一改成浅灰描边 + 当前不透明度的深灰玻璃，彻底去掉紫色残留。
 */
public final class UiGlass {

    public static final String PREFS = "silong_ui_glass";
    public static final String KEY_OPACITY = "ui_opacity_percent";
    public static final String KEY_BLUR = "ui_blur_percent";
    public static final String KEY_OPACITY_VER = "ui_opacity_semantics";
    public static final String KEY_BASE_COLOR = "ui_base_color";
    public static final String KEY_AUTO_THEME = "ui_auto_page_theme";
    public static final String KEY_AUTO_VER = "ui_auto_page_theme_ver";
    /** 11.3.15：不透明度 = 毛玻璃卡片本身的不透明度（0 全透，100 不透明），默认 50%。 */
    public static final int DEFAULT_OPACITY = 50;
    /** 11.3.16：模糊度参数已移除，固定 5%（不可调）。 */
    public static final int DEFAULT_BLUR = 5;
    public static final int DEFAULT_PERCENT = DEFAULT_OPACITY;
    /** 卡片默认色：黑色（0xFF000000）；用户可在 主题设置 → UI 用色盘自定义整体基调色。 */
    public static final int DEFAULT_BASE_COLOR = 0xFF000000;

    private static final int EDGE = 0x42FFFFFF;

    private static volatile int sOpacity = DEFAULT_OPACITY;
    private static volatile int sBlur = DEFAULT_BLUR;
    private static volatile int sManualColor = DEFAULT_BASE_COLOR;
    private static volatile int sAutoColor = 0;
    /** 网页里占比最多的文字颜色（0 表示未知）；只用来决定 UI 文字/图标取黑还是白。 */
    private static volatile int sPageTextColor = 0;
    private static volatile boolean sAutoTheme = false;
    private static volatile boolean sLoaded = false;
    private static volatile Context sApp;
    private static volatile Runnable sThemeListener;
    private static volatile String sLastExtractUrl = "";
    private static volatile long sLastAutoExtractAt = 0L;
    private static volatile long sLastEvalAt = 0L;
    private static volatile WeakReference<Activity> sAutoActivity;
    private static final long AUTO_POLL_MS = 2400L;
    private static final Object LOCK = new Object();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final Set<Drawable> ALL_DRAWABLES = Collections.newSetFromMap(new WeakHashMap<Drawable, Boolean>());
    private static final Map<Dialog, Boolean> DIALOGS = new WeakHashMap<Dialog, Boolean>();
    private static final Set<JellyNavBar> NAVS = Collections.newSetFromMap(new WeakHashMap<JellyNavBar, Boolean>());
    private static final Map<Activity, WeakReference<View>> NAV_BARS = new WeakHashMap<Activity, WeakReference<View>>();
    private static final Map<Activity, NavDebounce> NAV_DEBOUNCE = new WeakHashMap<Activity, NavDebounce>();
    private static final Map<Activity, Integer> NAV_TOKENS = new WeakHashMap<Activity, Integer>();
    private static int sNavTokenCounter = 0;
    private static volatile Bitmap sFrost;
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
                int oldOpacity = sp.getInt(KEY_OPACITY, DEFAULT_OPACITY);
                int ver = sp.getInt(KEY_OPACITY_VER, 1);
                if (ver < 2) {
                    // 旧版 5% 是深灰色叠加的覆盖度，不是卡片透明度；升级时换算成直观的卡片不透明度。
                    if (oldOpacity <= 20) oldOpacity = DEFAULT_OPACITY;
                    else oldOpacity = Math.max(35, Math.min(100, 35 + Math.round(oldOpacity * 0.65f)));
                    sp.edit().putInt(KEY_OPACITY, oldOpacity).putInt(KEY_OPACITY_VER, 2).apply();
                }
                sOpacity = clampPercent(oldOpacity);
                sBlur = DEFAULT_BLUR;
                sManualColor = normalizeColor(sp.getInt(KEY_BASE_COLOR, DEFAULT_BASE_COLOR));
                // 11.3.16d：自动适配网页颜色改为默认开启；旧版本（旧默认是关闭，且曾被手动选色误关）升级后一次性迁移为开启，之后仍由用户手动开关决定。
                int autoVer = sp.getInt(KEY_AUTO_VER, 1);
                if (autoVer < 3) {
                    // 11.3.17：修复旧版取色失效后“自动适配被卡在关闭/手动紫色”的问题：升级到新取色逻辑时一次性恢复默认开启，之后仍可由用户手动关闭。
                    sAutoTheme = true;
                    sp.edit().putBoolean(KEY_AUTO_THEME, true).putInt(KEY_AUTO_VER, 3).apply();
                } else {
                    sAutoTheme = sp.getBoolean(KEY_AUTO_THEME, true);
                }
                sAutoColor = 0;
                sPageTextColor = 0;
            } catch (Throwable ignore) {
                sOpacity = DEFAULT_OPACITY;
                sBlur = DEFAULT_BLUR;
                sManualColor = DEFAULT_BASE_COLOR;
                sAutoTheme = true;
                sAutoColor = 0;
                sPageTextColor = 0;
            }
            sLoaded = true;
        }
    }

    private static void ensureInit() {
        if (!sLoaded) {
            Context c = sApp;
            if (c != null) init(c);
        }
    }

    /** 卡片默认色/基调色（不透明白色、灰、黑、彩色均可）。 */
    public static int normalizeColor(int c) {
        return 0xFF000000 | (c & 0x00FFFFFF);
    }

    public static int manualBaseColor() {
        ensureInit();
        return sManualColor;
    }

    /** 当前实际生效的基调色：自动适配开启且已取到网页色时用网页色，否则用用户手动色。 */
    public static int currentBaseColor() {
        ensureInit();
        if (sAutoTheme) {
            int auto = sAutoColor;
            // 自动适配开启但当前页面还没取到颜色（或正在加载/跳转）时用默认黑色，不回退到旧的手动色，避免莫名闪紫/闪旧色。
            return auto != 0 ? auto : DEFAULT_BASE_COLOR;
        }
        return sManualColor;
    }

    public static boolean autoThemeEnabled() {
        ensureInit();
        return sAutoTheme;
    }

    public static int opacityPercent() {
        ensureInit();
        return sOpacity;
    }

    /** 11.3.16：模糊度固定 5%，不再提供参数。 */
    public static int blurPercent() {
        return DEFAULT_BLUR;
    }

    public static void setOpacityPercent(Context c, int percent) {
        init(c);
        int v = clampPercent(percent);
        sOpacity = v;
        Context ctx = sApp != null ? sApp : c;
        try { if (ctx != null) ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_OPACITY, v).putInt(KEY_OPACITY_VER, 2).apply(); } catch (Throwable ignore) {}
        refreshAll();
    }

    /** 兼容旧调用：模糊度参数已移除，固定 5%。 */
    public static void setBlurPercent(Context c, int percent) { /* no-op */ }

    /** 用户通过色盘/预设选色：更新手动基调色（若自动适配开着，由调用方决定是否关闭自动适配）。 */
    public static void setBaseColor(Context c, int color) {
        init(c);
        int v = normalizeColor(color);
        if (v == sManualColor) { refreshAll(); return; }
        sManualColor = v;
        Context ctx = sApp != null ? sApp : c;
        try { if (ctx != null) ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_BASE_COLOR, v).apply(); } catch (Throwable ignore) {}
        notifyBaseChanged();
    }

    /** 自动适配网页颜色开关（默认关闭）。开启后一直保持到用户手动关闭，期间自动实时跟随网页主色。 */
    public static void setAutoThemeEnabled(Context c, boolean on) {
        init(c);
        if (sAutoTheme == on) {
            if (on) { startAutoPolling(); Activity a = autoActivity(); if (a != null) extractFromCurrentTab(a, true); }
            else stopAutoPolling();
            notifyBaseChanged();
            return;
        }
        sAutoTheme = on;
        if (!on) {
            sAutoColor = 0;
            sPageTextColor = 0;
            stopAutoPolling();
        } else {
            startAutoPolling();
        }
        Context ctx = sApp != null ? sApp : c;
        try { if (ctx != null) ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO_THEME, on).putInt(KEY_AUTO_VER, 3).apply(); } catch (Throwable ignore) {}
        notifyBaseChanged();
        if (on) {
            Activity a = autoActivity();
            if (a != null) extractFromCurrentTab(a, true);
        }
    }

    /**
     * 收到网页提取出的主色/主文字色后调用；只在自动适配开启时生效。
     * 正常颜色把 HSV 明度降低 20%（0.20），偏暗（V&lt;0.5）的则提高 20%（0.20），让基调更容易融入网页。
     * textColor 为 0 表示页面没有可检测文字，此时按基调色明度的相反黑白自动判定。
     */
    public static boolean applyAutoPageColors(int bgColor, int textColor) {
        ensureInit();
        if (!sAutoTheme) return false;
        int c = normalizeColor(bgColor);
        float[] hsv = new float[3];
        Color.RGBToHSV(Color.red(c), Color.green(c), Color.blue(c), hsv);
        float v = hsv[2];
        if (v < 0.50f) {
            hsv[2] = Math.min(1f, v + 0.20f);
        } else {
            hsv[2] = Math.max(0.10f, v - 0.20f);
        }
        c = Color.HSVToColor(hsv);
        int t = textColor == 0 ? 0 : normalizeColor(textColor);
        boolean changed = false;
        if (c != sAutoColor) { sAutoColor = c; changed = true; }
        if (t != sPageTextColor) { sPageTextColor = t; changed = true; }
        if (!changed) return false;
        notifyBaseChanged();
        return true;
    }

    public static boolean applyAutoColor(int color) {
        return applyAutoPageColors(color, sPageTextColor);
    }

    private static void notifyBaseChanged() {
        try { UiV2Helper.onBaseColorChanged(); } catch (Throwable ignore) {}
        refreshAll();
        try { Runnable r = sThemeListener; if (r != null) r.run(); } catch (Throwable ignore) {}
    }

    public static void resetDefaults(Context c) {
        init(c);
        sOpacity = DEFAULT_OPACITY;
        sBlur = DEFAULT_BLUR;
        sManualColor = DEFAULT_BASE_COLOR;
        sAutoTheme = true;
        sAutoColor = 0;
        sPageTextColor = 0;
        Context ctx = sApp != null ? sApp : c;
        try {
            if (ctx != null) ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putInt(KEY_OPACITY, DEFAULT_OPACITY).putInt(KEY_BLUR, DEFAULT_BLUR).putInt(KEY_OPACITY_VER, 2)
                    .putInt(KEY_BASE_COLOR, DEFAULT_BASE_COLOR).putBoolean(KEY_AUTO_THEME, true).putInt(KEY_AUTO_VER, 3).apply();
        } catch (Throwable ignore) {}
        notifyBaseChanged();
        // 恢复默认后自动适配为开启状态：立即开始实时取色并马上生效。
        startAutoPolling();
        Activity a = activityOf(c);
        if (a != null) {
            sAutoActivity = new WeakReference<Activity>(a);
            extractFromCurrentTab(a, true);
        }
    }

    public static void setThemeListener(Runnable r) { sThemeListener = r; }

    private static int clampPercent(int v) {
        return v < 0 ? 0 : (v > 100 ? 100 : v);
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

    /** 当前设置下，某个深色/彩色表面色 -> 当前基调色的半透明玻璃填充色。 */
    public static int surfaceColor(int baseColor) {
        if (Color.alpha(baseColor) == 0) return baseColor;
        int base = currentBaseColor();
        // 11.3.15：卡片本身由 FROSTED 背景按 opacityPercent 控制；按钮/输入框/小色块等扁平元素用更轻的透明度，避免颜色发重。
        int flatAlpha = Math.min(90, Math.max(10, Math.round(alphaFor(opacityPercent()) * 0.36f)));
        return Color.argb(flatAlpha, Color.red(base), Color.green(base), Color.blue(base));
    }

    // ------------------------------------------------------------------ 主题色计算（11.3.16）

    public static float luminance(int c) {
        return (Color.red(c) * 299f + Color.green(c) * 587f + Color.blue(c) * 114f) / 1000f;
    }

    /** 感知相对亮度（sRGB 线性化后按 0.2126/0.7152/0.0722 加权，0~1）。 */
    public static float relativeLuminance(int c) {
        float r = Color.red(c) / 255f, g = Color.green(c) / 255f, b = Color.blue(c) / 255f;
        r = r <= 0.04045f ? r / 12.92f : (float) Math.pow((r + 0.055f) / 1.055f, 2.4f);
        g = g <= 0.04045f ? g / 12.92f : (float) Math.pow((g + 0.055f) / 1.055f, 2.4f);
        b = b <= 0.04045f ? b / 12.92f : (float) Math.pow((b + 0.055f) / 1.055f, 2.4f);
        return 0.2126f * r + 0.7152f * g + 0.0722f * b;
    }

    /** 任意颜色是否属于「明亮/浅色」：是则用黑字黑图标，否则用白字白图标。 */
    public static boolean isLightColor(int c) {
        return relativeLuminance(c) > 0.23f;
    }

    public static boolean isLightBase() {
        return isLightColor(currentBaseColor());
    }

    /** WCAG 对比度（1~21）。 */
    public static float contrastRatio(int a, int b) {
        float la = relativeLuminance(a), lb = relativeLuminance(b);
        float hi = Math.max(la, lb), lo = Math.min(la, lb);
        return (hi + 0.05f) / (lo + 0.05f);
    }

    /** 任意底色上对比度更高的黑白文字色（只有纯黑或纯白）。 */
    public static int contrastTextColor(int bg) {
        float cw = contrastRatio(0xFFFFFFFF, bg);
        float cb = contrastRatio(0xFF000000, bg);
        return cw > cb ? 0xFFFFFFFF : 0xFF000000;
    }

    /** 网页主文字是否属于白色/近白（只有这种情况把 UI 文字图标定成白色，其余一律先按黑色）。 */
    public static boolean isWhitishText(int c) {
        int r = Color.red(c), g = Color.green(c), b = Color.blue(c);
        int mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b));
        return mn >= 170 && (mx - mn) <= 70;
    }

    /**
     * 11.3.16f 文字/图标只取纯黑或纯白：
     *  - 自动适配开启且已检测到网页占比最多的文字颜色时：网页主文字偏白 -> 候选白色，否则候选黑色（网页主文字是蓝/红/黄等非白颜色也归黑色）；
     *  - 候选色和当前提取出来的 UI 基调色对比度不足（< 4.5，说明两者明度相近/看不清）时，自动翻转到黑白对立色；
     *  - 手动调色或还没检测到网页文字时，直接取与当前基调色对比度更高的黑/白（即相反明度）。
     */
    public static boolean shouldUseWhiteText() {
        ensureInit();
        int bg = currentBaseColor();
        float cb = contrastRatio(0xFF000000, bg);
        float cw = contrastRatio(0xFFFFFFFF, bg);
        int pageText = sPageTextColor;
        if (sAutoTheme && pageText != 0) {
            boolean wantWhite = isWhitishText(pageText);
            float cho = wantWhite ? cw : cb;
            float opp = wantWhite ? cb : cw;
            if (cho >= 4.5f) return wantWhite;
            return opp > cho;
        }
        return cw > cb;
    }

    public static int mixColor(int a, int b, float t) {
        if (t <= 0f) return a;
        if (t >= 1f) return b;
        int ar = Color.red(a), ag = Color.green(a), ab = Color.blue(a);
        int br = Color.red(b), bg = Color.green(b), bb = Color.blue(b);
        return Color.argb(255,
                Math.round(ar + (br - ar) * t),
                Math.round(ag + (bg - ag) * t),
                Math.round(ab + (bb - ab) * t));
    }

    /** 主文字色：只有纯黑或纯白，按网页主文字与提取色的对比度自动决定。 */
    public static int textPrimary() {
        return shouldUseWhiteText() ? 0xFFFFFFFF : 0xFF000000;
    }

    /** 次要文字：同样只用纯黑或纯白，保证任何基调下都清晰。 */
    public static int textSecondary() {
        return shouldUseWhiteText() ? 0xFFFFFFFF : 0xFF000000;
    }

    /** 图标色：与文字一致，只有纯黑或纯白。 */
    public static int textIcon() {
        return shouldUseWhiteText() ? 0xFFFFFFFF : 0xFF000000;
    }

    /** 强调/数值文字：与主文字同色，浅基调黑、深基调白，不再额外染色。 */
    public static int textAccent() {
        return textPrimary();
    }

    /** 图标/文字用的主次色。 */
    public static int textGray(boolean primary) {
        return primary ? textPrimary() : textSecondary();
    }

    /** 底栏选中胶囊色：由当前基调色派生（默认黑 -> 深灰胶囊，彩色 -> 同色系亮一点的胶囊）。 */
    public static int selectedCapsuleColor() {
        int base = currentBaseColor();
        int r = Color.red(base), g = Color.green(base), b = Color.blue(base);
        int sat = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
        if (isLightBase()) return mixColor(base, 0xFF000000, 0.26f);
        return mixColor(base, 0xFFFFFFFF, sat < 24 ? 0.22f : 0.26f);
    }

    public static int cardStrokeColor() {
        return isLightBase() ? 0x33000000 : 0x2EFFFFFF;
    }

    public static int cardInnerStrokeColor() {
        return isLightBase() ? 0x26000000 : 0x24FFFFFF;
    }

    /** 当前模糊度对应的窗口/控件模糊半径（px）。固定 5% ≈ 3dp，只是轻毛玻璃。 */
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
        return new FrostedDrawable(c, new float[]{topRadiusDp, topRadiusDp, topRadiusDp, topRadiusDp, 0f, 0f, 0f, 0f}, true, true);
    }

    /** 11.3.13：ALH Pro 风格悬浮胶囊 Dock（四角全圆角、静态模糊底图 + 深/浅玻璃渐变）。 */
    public static FrostedDrawable navDrawable(Context c, float radiusDp, boolean dark) {
        return new FrostedDrawable(c,
                new float[]{radiusDp, radiusDp, radiusDp, radiusDp, radiusDp, radiusDp, radiusDp, radiusDp},
                true, true, true, dark);
    }

    /** 兼容旧调用：按系统深浅色判断。 */
    public static FrostedDrawable navDrawable(Context c, float radiusDp) {
        boolean dark = true;
        try {
            dark = c == null || (c.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable ignore) {}
        return navDrawable(c, radiusDp, dark);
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
            List<JellyNavBar> ns = new ArrayList<JellyNavBar>(NAVS);
            for (JellyNavBar v : ns) {
                try {
                    if (v != null) {
                        v.refreshGlass();
                        Activity a = activityOf(v.getContext());
                        if (a != null) {
                            NAV_BARS.put(a, new WeakReference<View>(v));
                            if (sBlur <= 0) { incrementNavToken(a); clearNavGlassBitmap(v); }
                            else requestNavCapture(a, 420L);
                        }
                    }
                } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
        try { retintOpenDialogs(); } catch (Throwable ignore) {}
    }

    private static void retintOpenDialogs() {
        List<Dialog> dl = new ArrayList<Dialog>(DIALOGS.keySet());
        for (Dialog d : dl) {
            try {
                if (d != null && d.isShowing() && d.getWindow() != null) {
                    retintTree(d.getWindow().getDecorView());
                }
            } catch (Throwable ignore) {}
        }
    }

    /** 把单个文字控件统一成纯黑/纯白（用户要求文字和图标只有黑白对立色）。 */
    private static void tintTextView(TextView tv) {
        if (tv == null) return;
        if (tv instanceof EditText) {
            tv.setTextColor(textPrimary());
            try { ((EditText) tv).setHintTextColor(textSecondary()); } catch (Throwable ignore) {}
            return;
        }
        int col = textPrimary(); // 11.3.16f：主/次/强调文字统一纯黑或纯白，不再有灰阶或彩色文字
        tv.setTextColor(col);
    }

    /** 主题色变化后，把已打开弹窗里的文字、输入框、图标、开关/滑条按新的明暗重新上色。 */
    public static void retintTree(View v) {
        if (v == null) return;
        try {
            if (v instanceof TextView) {
                tintTextView((TextView) v);
            }
            if (v instanceof ImageView) {
                ImageView iv = (ImageView) v;
                try { if (iv.getColorFilter() != null) iv.setColorFilter(textIcon()); } catch (Throwable ignore) {}
                try {
                    if (Build.VERSION.SDK_INT >= 21 && iv.getImageTintList() != null) {
                        iv.setImageTintList(ColorStateList.valueOf(textIcon()));
                    }
                } catch (Throwable ignore) {}
            }
            if (v instanceof CompoundButton) {
                CompoundButton cb = (CompoundButton) v;
                try { cb.setTextColor(textPrimary()); } catch (Throwable ignore) {}
                if (v instanceof android.widget.Switch) {
                    android.widget.Switch sw = (android.widget.Switch) v;
                    int onCol = textPrimary(), offCol = textSecondary();
                    try {
                        sw.setThumbTintList(new ColorStateList(
                                new int[][]{ new int[]{android.R.attr.state_checked}, new int[0] },
                                new int[]{onCol, offCol}));
                        sw.setTrackTintList(new ColorStateList(
                                new int[][]{ new int[]{android.R.attr.state_checked}, new int[0] },
                                new int[]{Color.argb(0x88, Color.red(onCol), Color.green(onCol), Color.blue(onCol)),
                                        Color.argb(0x44, Color.red(offCol), Color.green(offCol), Color.blue(offCol))}));
                    } catch (Throwable ignore) {}
                } else if (Build.VERSION.SDK_INT >= 21) {
                    try { cb.setButtonTintList(ColorStateList.valueOf(textIcon())); } catch (Throwable ignore) {}
                }
            }
            if (v instanceof android.widget.SeekBar) {
                android.widget.SeekBar sb = (android.widget.SeekBar) v;
                try { sb.setProgressTintList(ColorStateList.valueOf(textPrimary())); } catch (Throwable ignore) {}
                try { sb.setThumbTintList(ColorStateList.valueOf(textPrimary())); } catch (Throwable ignore) {}
                try { sb.setProgressBackgroundTintList(ColorStateList.valueOf(isLightBase() ? 0x33000000 : 0x33FFFFFF)); } catch (Throwable ignore) {}
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) retintTree(g.getChildAt(i));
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

    // ------------------------------------------------------------------ 底栏 / 上拉菜单静态毛玻璃

    private static View navBarOf(Activity a) {
        if (a == null) return null;
        try {
            WeakReference<View> w = NAV_BARS.get(a);
            View v = w != null ? w.get() : null;
            return v != null && v.isAttachedToWindow() ? v : null;
        } catch (Throwable ignore) { return null; }
    }

    private static void clearNavGlassBitmap(View bar) {
        try {
            Drawable d = bar != null ? bar.getBackground() : null;
            if (d instanceof FrostedDrawable) ((FrostedDrawable) d).clearBitmap();
        } catch (Throwable ignore) {}
    }

    private static int incrementNavToken(Activity a) {
        Integer cur = NAV_TOKENS.get(a);
        int n = (cur == null ? 0 : cur.intValue()) + 1;
        if (n <= 0) n = sNavTokenCounter + 1;
        NAV_TOKENS.put(a, n);
        sNavTokenCounter = n;
        return n;
    }

    /**
     * 11.3.12：零分配防抖器。滚动事件只更新 lastAt（一个 long 赋值），不 new Runnable、不反复 post/removeCallbacks，
     * 因此 WebView 滚动时主线程不再被 Handler 队列操作或 GC 拖慢。停止滚动后才触发一次静态抓屏。
     */
    private static final class NavDebounce implements Runnable {
        final WeakReference<Activity> ref;
        long lastAt;
        long delayMs = 420L;
        boolean posted;

        NavDebounce(Activity a) { ref = new WeakReference<Activity>(a); }

        void schedule(long delay) {
            lastAt = SystemClock.uptimeMillis();
            delayMs = Math.max(120L, delay);
            if (!posted) {
                posted = true;
                MAIN.postDelayed(this, delayMs);
            }
        }

        void cancel() {
            posted = false;
            MAIN.removeCallbacks(this);
        }

        @Override public void run() {
            posted = false;
            Activity a = ref.get();
            if (a == null || a.isFinishing()) return;
            long remain = lastAt + delayMs - SystemClock.uptimeMillis();
            if (remain > 0) {
                posted = true;
                MAIN.postDelayed(this, remain);
                return;
            }
            runNavCapture(a);
            maybeAutoExtract(a);
        }
    }

    private static NavDebounce debounceOf(Activity a) {
        NavDebounce d = NAV_DEBOUNCE.get(a);
        if (d == null) {
            d = new NavDebounce(a);
            NAV_DEBOUNCE.put(a, d);
        }
        return d;
    }

    /** 滑动过程中只做防抖重置，绝不抓屏；等滚动停止后才生成一张静态模糊底图。 */
    public static void onWebContentScrolled(final Activity a) {
        if (a == null) return;
        if (blurPercent() <= 0) return;
        // 快速路径：底栏未显示/未挂载时不做任何队列操作
        if (navBarOf(a) == null) return;
        debounceOf(a).schedule(420L);
    }

    /** 11.3.12：零分配一次性（非定时循环）请求生成底栏静态毛玻璃底图。 */
    public static void requestNavCapture(final Activity a, long delayMs) {
        if (a == null) return;
        init(a);
        final View bar = navBarOf(a);
        if (bar == null) return;
        if (blurPercent() <= 0) {
            NavDebounce d = NAV_DEBOUNCE.get(a);
            if (d != null) d.cancel();
            incrementNavToken(a);
            clearNavGlassBitmap(bar);
            return;
        }
        debounceOf(a).schedule(delayMs);
    }

    private static void runNavCapture(final Activity a) {
        try {
            if (a == null || a.isFinishing() || blurPercent() <= 0) return;
            final View bar = navBarOf(a);
            if (bar == null || a.getWindow() == null) return;
            final int token = incrementNavToken(a);
            captureNavBlur(a, token);
        } catch (Throwable ignore) {}
    }

    private interface CopyDone { void onDone(int result); }

    /** 反射调用 PixelCopy（API 26+），避免 API 24/25 类校验问题；失败自动退回静态磨砂纹理。 */
    private static boolean requestPixelCopy(Window window, Rect src, final Bitmap dest, final CopyDone done) {
        if (Build.VERSION.SDK_INT < 26 || window == null || src == null || dest == null) return false;
        try {
            Class<?> pcCls = Class.forName("android.view.PixelCopy");
            Class<?> lCls = Class.forName("android.view.PixelCopy$OnPixelCopyFinishedListener");
            Object listener = java.lang.reflect.Proxy.newProxyInstance(lCls.getClassLoader(), new Class<?>[]{lCls},
                    new java.lang.reflect.InvocationHandler() {
                        @Override public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) {
                            try {
                                if (method != null && "onPixelCopyFinished".equals(method.getName())
                                        && args != null && args.length > 0 && args[0] instanceof Integer) {
                                    final int res = ((Integer) args[0]).intValue();
                                    MAIN.post(new Runnable() {
                                        @Override public void run() {
                                            try { if (done != null) done.onDone(res); } catch (Throwable ignore) {}
                                        }
                                    });
                                }
                            } catch (Throwable ignore) {}
                            return null;
                        }
                    });
            java.lang.reflect.Method req = pcCls.getMethod("request", Window.class, Rect.class, Bitmap.class, lCls, Handler.class);
            req.invoke(null, window, src, dest, listener, MAIN);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void captureNavBlur(final Activity a, final int token) {
        final Bitmap raw;
        final int ow, oh;
        try {
            if (Build.VERSION.SDK_INT < 26 || a == null || a.isFinishing() || blurPercent() <= 0) return;
            final View bar = navBarOf(a);
            if (bar == null || a.getWindow() == null) return;
            View panel = ACTIVE_PANELS.get(a);
            if (panel != null && panel.getVisibility() == View.VISIBLE) return;
            int w = bar.getWidth(), h = bar.getHeight();
            if (w < 8 || h < 8) return;
            int[] loc = new int[2];
            bar.getLocationInWindow(loc);
            int top = loc[1];
            Rect src = new Rect(loc[0], Math.max(0, top - h), loc[0] + w, top);
            if (src.width() < 8 || src.height() < 6) return;
            ow = Math.max(24, Math.round(src.width() / 12f));
            oh = Math.max(8, Math.round(src.height() / 12f));
            raw = Bitmap.createBitmap(src.width(), src.height(), Bitmap.Config.ARGB_8888);
            if (!requestPixelCopy(a.getWindow(), src, raw, new CopyDone() {
                @Override public void onDone(int result) {
                    try {
                        if (result != 0) { raw.recycle(); return; }
                        Bitmap tiny = downsampleAndBlur(raw, ow, oh);
                        raw.recycle();
                        if (tiny == null) return;
                        Integer cur = NAV_TOKENS.get(a);
                        View curBar = navBarOf(a);
                        if (cur == null || cur.intValue() != token || curBar == null) { tiny.recycle(); return; }
                        FrostedDrawable fd = bgOf(curBar);
                        if (fd != null) fd.setBitmap(tiny); else tiny.recycle();
                    } catch (Throwable ignore) { try { raw.recycle(); } catch (Throwable ignore2) {} }
                }
            })) {
                raw.recycle();
            }
        } catch (Throwable ignore) {}
    }

    private static Bitmap downsampleAndBlur(Bitmap raw, int outW, int outH) {
        try {
            int w = Math.max(8, outW), h = Math.max(8, outH);
            Bitmap tiny = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(tiny);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
            canvas.drawBitmap(raw, new Rect(0, 0, raw.getWidth(), raw.getHeight()), new Rect(0, 0, w, h), p);
            int pct = blurPercent();
            int radius = Math.max(0, Math.round(pct / 100f * 12f)); // 5% -> 1px（叠加 12 倍降采样）
            if (radius <= 0) return tiny;
            int[] pix = new int[w * h];
            tiny.getPixels(pix, 0, w, 0, 0, w, h);
            pix = boxBlur(pix, w, h, radius);
            pix = boxBlur(pix, w, h, radius);
            tiny.setPixels(pix, 0, w, 0, 0, w, h);
            return tiny;
        } catch (Throwable ignore) { return null; }
    }

    private static int[] boxBlur(int[] src, int w, int h, int radius) {
        int[] tmp = new int[w * h];
        int[] out = new int[w * h];
        int div = radius * 2 + 1;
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

    /** 登记底栏并安排一次初始静态模糊（不是定时循环）。 */
    public static void attachNavBackdrop(View bar) {
        if (bar == null) return;
        init(bar.getContext());
        if (bar instanceof JellyNavBar) NAVS.add((JellyNavBar) bar);
        Activity a = activityOf(bar.getContext());
        if (a != null) {
            NAV_BARS.put(a, new WeakReference<View>(bar));
            requestNavCapture(a, 650L);
        }
    }

    /** 上拉菜单显示：立即显示，不做 PixelCopy 抓屏，不闪屏。 */
    public static void onPanelShown(Activity a, View panel) {
        if (a == null || panel == null) return;
        init(a);
        ACTIVE_PANELS.put(a, panel);
        try { panel.setAlpha(1f); } catch (Throwable ignore) {}
    }

    /** 11.3.15：快捷菜单打开时抓一次面板背后的页面，做成静态模糊卡片；只抓一次，后续复用，不实时刷新。 */
    public static void capturePanelBackdrop(final Activity a, final View panel) {
        if (a == null || panel == null) return;
        try {
            init(a);
            if (blurPercent() <= 0) return;
            final FrostedDrawable fd = bgOf(panel);
            if (fd == null || fd.hasBitmap()) return;
            panel.postDelayed(new Runnable() {
                @Override public void run() {
                    try {
                        if (!panel.isAttachedToWindow() || panel.getVisibility() != View.VISIBLE || fd.hasBitmap()) return;
                        final int w = panel.getWidth(), h = panel.getHeight();
                        if (w < 16 || h < 16) return;
                        int[] loc = new int[2];
                        panel.getLocationInWindow(loc);
                        final Rect src = new Rect(loc[0], loc[1], loc[0] + w, loc[1] + h);
                        final Bitmap raw;
                        try { raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); } catch (Throwable t) { return; }
                        // 先让面板透明一帧，抓到的是它背后的页面（不是面板自己）
                        panel.setAlpha(0f);
                        // 保险：万一 PixelCopy 回调异常，350ms 后强制恢复显示，绝不让面板卡在透明
                        panel.postDelayed(new Runnable() {
                            @Override public void run() {
                                try { if (panel.getAlpha() == 0f) panel.setAlpha(1f); } catch (Throwable ignore) {}
                            }
                        }, 350L);
                        panel.postOnAnimationDelayed(new Runnable() {
                            @Override public void run() {
                                try {
                                    boolean ok = requestPixelCopy(a.getWindow(), src, raw, new CopyDone() {
                                        @Override public void onDone(int result) {
                                            try {
                                                if (result == 0) {
                                                    int ow = Math.max(24, Math.round(w / 12f));
                                                    int oh = Math.max(12, Math.round(h / 12f));
                                                    Bitmap tiny = downsampleAndBlur(raw, ow, oh);
                                                    if (tiny != null) fd.setBitmap(tiny);
                                                }
                                            } catch (Throwable ignore) {}
                                            try { raw.recycle(); } catch (Throwable ignore) {}
                                            try { panel.setAlpha(1f); } catch (Throwable ignore) {}
                                        }
                                    });
                                    if (!ok) {
                                        try { raw.recycle(); } catch (Throwable ignore) {}
                                        try { panel.setAlpha(1f); } catch (Throwable ignore) {}
                                    }
                                } catch (Throwable t) {
                                    try { raw.recycle(); } catch (Throwable ignore) {}
                                    try { panel.setAlpha(1f); } catch (Throwable ignore) {}
                                }
                            }
                        }, 32L);
                    } catch (Throwable ignore) {}
                }
            }, 50L);
        } catch (Throwable ignore) {}
    }

    public static void onPanelHidden(Activity a, View panel) {
        if (panel == null) return;
        if (a != null && ACTIVE_PANELS.get(a) == panel) ACTIVE_PANELS.remove(a);
        try { panel.setAlpha(1f); } catch (Throwable ignore) {}
        // 收起后清掉面板自己的旧模糊图，下次打开重新抓一张当前页面的静态模糊卡片
        try { FrostedDrawable fd = bgOf(panel); if (fd != null) fd.clearBitmap(); } catch (Throwable ignore) {}
        if (a != null) requestNavCapture(a, 320L);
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
            if (v instanceof TextView) {
                tintTextView((TextView) v);
            }
            if (v instanceof CompoundButton) {
                try {
                    CompoundButton cb = (CompoundButton) v;
                    cb.setTextColor(textPrimary());
                } catch (Throwable ignore) {}
            }
            if (v instanceof ImageView) {
                // 只改已经带 tint / colorFilter 的原生图标：浅基调变黑、深基调变白；不碰普通图片内容
                try {
                    ImageView iv = (ImageView) v;
                    if (iv.getColorFilter() != null) iv.setColorFilter(textIcon());
                    if (Build.VERSION.SDK_INT >= 21 && iv.getImageTintList() != null) {
                        iv.setImageTintList(ColorStateList.valueOf(textIcon()));
                    }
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

    /** 11.3.16：原生 XML 圆角块统一成单纯半透明「当前基调色」底，不加纹理。 */
    private static int[] glassGradientColors() {
        int a = alphaFor(opacityPercent());
        if (a <= 0) return new int[]{0, 0, 0};
        int t = Math.min(110, Math.max(10, Math.round(a * 0.36f)));
        int base = currentBaseColor();
        int c = Color.argb(t, Color.red(base), Color.green(base), Color.blue(base));
        return new int[]{c, c, c};
    }

    private static void mapGradient(GradientDrawable gd, Context c) {
        boolean had = false;
        try {
            int[] cols = null;
            try { cols = gd.getColors(); } catch (Throwable ignore) {}
            if (cols != null && cols.length > 0) {
                for (int col : cols) {
                    if (Color.alpha(col) > 0) { had = true; break; }
                }
            } else {
                int col = 0;
                try {
                    ColorStateList csl = gd.getColor();
                    if (csl != null) col = csl.getDefaultColor();
                } catch (Throwable ignore) {}
                if (col != 0 && Color.alpha(col) > 0) had = true;
            }
            if (had) {
                try {
                    gd.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
                    gd.setColors(glassGradientColors());
                } catch (Throwable ignore) {}
                try { gd.setStroke(Math.max(1, Math.round(dp(c, 0.8f))), cardInnerStrokeColor()); } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
    }

    // ------------------------------------------------------------------ 11.3.16 网页主色自动适配

    private static Object getField(Object o, String name) throws Exception {
        if (o == null) return null;
        Class<?> c = o.getClass();
        while (c != null) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException ignore) {
                c = c.getSuperclass();
            }
        }
        return null;
    }

    private static WebView currentWebView(Activity a) {
        try {
            Object tab = getField(a, "currentTab");
            Object w = tab != null ? getField(tab, "webView") : null;
            if (w instanceof WebView) return (WebView) w;
        } catch (Throwable ignore) {}
        return null;
    }

    private static final Runnable AUTO_POLL = new Runnable() {
        @Override public void run() {
            try {
                if (!sAutoTheme) return;
                Activity a = autoActivity();
                if (a == null || a.isFinishing()) return;
                extractFromCurrentTab(a, true);
                MAIN.postDelayed(this, AUTO_POLL_MS);
            } catch (Throwable ignore) {
                try { if (sAutoTheme) MAIN.postDelayed(this, AUTO_POLL_MS); } catch (Throwable ignore2) {}
            }
        }
    };

    private static Activity autoActivity() {
        try {
            WeakReference<Activity> ref = sAutoActivity;
            Activity a = ref != null ? ref.get() : null;
            if (a != null && !a.isFinishing()) return a;
        } catch (Throwable ignore) {}
        return null;
    }

    private static void startAutoPolling() {
        try { MAIN.removeCallbacks(AUTO_POLL); } catch (Throwable ignore) {}
        if (!sAutoTheme) return;
        MAIN.postDelayed(AUTO_POLL, 400L);
    }

    private static void stopAutoPolling() {
        try { MAIN.removeCallbacks(AUTO_POLL); } catch (Throwable ignore) {}
    }

    /** MainActivity.onResume 时调用：自动适配开着就恢复实时读取网页主色。 */
    public static void onMainResume(Activity a) {
        if (a == null) return;
        init(a);
        sAutoActivity = new WeakReference<Activity>(a);
        if (sAutoTheme) {
            startAutoPolling();
            extractFromCurrentTab(a, true);
        }
    }

    /** MainActivity.onPause 时调用：停掉网页取色轮询，后台不耗电。 */
    public static void onMainPause(Activity a) {
        stopAutoPolling();
    }

    /** 页面加载完成钩子（UiV2Helper.injectEnhancements 调用）：自动适配开启时立即提取当前网站主色并保持实时轮询。 */
    public static void onPageLoaded(final WebView wv, final String url) {
        if (wv == null) return;
        init(wv.getContext());
        try {
            Activity act = activityOf(wv.getContext());
            if (act != null && !act.isFinishing()) sAutoActivity = new WeakReference<Activity>(act);
        } catch (Throwable ignore) {}
        if (!autoThemeEnabled()) return;
        startAutoPolling();
        wv.postDelayed(new Runnable() {
            @Override public void run() {
                try { if (autoThemeEnabled()) extractFromWebView(wv, true); } catch (Throwable ignore) {}
            }
        }, 550L);
    }

    /** 从主界面当前标签页提取网站主色（滚动停止/打开菜单/开关打开时调用）。 */
    public static void extractFromCurrentTab(Activity a) {
        extractFromCurrentTab(a, false);
    }

    private static void extractFromCurrentTab(Activity a, boolean force) {
        if (a == null) return;
        init(a);
        if (!autoThemeEnabled()) return;
        WebView wv = currentWebView(a);
        if (wv != null) extractFromWebView(wv, force);
    }

    private static void maybeAutoExtract(Activity a) {
        try {
            if (!autoThemeEnabled()) return;
            long now = SystemClock.uptimeMillis();
            if (now - sLastAutoExtractAt < 1800L) return;
            sLastAutoExtractAt = now;
            extractFromCurrentTab(a, true);
        } catch (Throwable ignore) {}
    }

    private static void extractFromWebView(final WebView wv, boolean force) {
        if (wv == null) return;
        try {
            long now = SystemClock.uptimeMillis();
            if (!force && now - sLastEvalAt < 600L) return;
            String url = "";
            try { url = String.valueOf(wv.getUrl()); } catch (Throwable ignore) {}
            if (!force && url.equals(sLastExtractUrl) && now - sLastEvalAt < 1000L) return;
            sLastExtractUrl = url;
            sLastEvalAt = now;
            wv.evaluateJavascript(PAGE_COLOR_JS, new ValueCallback<String>() {
                @Override public void onReceiveValue(String value) {
                    try {
                        if (!autoThemeEnabled()) return;
                        int[] cols = parsePageColorsFromJs(value);
                        if (cols != null) applyAutoPageColors(cols[0], cols[1]);
                    } catch (Throwable ignore) {}
                }
            });
        } catch (Throwable ignore) {}
    }

    /** 解析取色脚本返回的 "#底色,#主文字色"（主文字色可为空）。 */
    private static int[] parsePageColorsFromJs(String value) {
        if (value == null || value.isEmpty() || "null".equals(value)) return null;
        String s = value;
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("#[0-9a-fA-F]{6}").matcher(s);
        int bg = -1, tx = 0;
        if (m.find()) {
            try { bg = Color.parseColor(m.group()); } catch (Throwable ignore) {}
        }
        if (bg < 0) return null;
        if (m.find()) {
            try { tx = Color.parseColor(m.group()); } catch (Throwable ignore) {}
        }
        return new int[]{bg, tx};
    }

    /** 11.3.16f：实时读取页面里占比最多/数量最多的元素颜色作基调，同时统计画面中占比最多的文字颜色（按可见字符数×不透明度），一起返回 "#底色,#主文字色"。 */
    private static final String PAGE_COLOR_JS =
        "(function(){try{\nif(document.visibilityState&&document.visibilityState!=='visible')return '';\nvar de=document.documentElement,bd=document.body;if(!bd)return '';\nvar vw=window.innerWidth||de.clientWidth||0,vh=window.innerHeight||de.clientHeight||0;\nif(vw<=0||vh<=0)return '';\nfunction P(s){if(!s)return null;var m=s.match(/rgba?\\((\\d+)[,\\s]+(\\d+)[,\\s]+(\\d+)(?:[,\\s\\/]+([\\d.]+))?\\)/i);if(!m)return null;var a=m[4]===undefined?1:parseFloat(m[4]);if(a<0.55)return null;return [parseInt(m[1],10),parseInt(m[2],10),parseInt(m[3],10),a];}\nvar buckets={},total=0;\nfunction add(rgb,w,isText){if(!rgb||w<=0)return;var r=rgb[0],g=rgb[1],b=rgb[2];var key=(Math.round(r/20)*20)+','+(Math.round(g/20)*20)+','+(Math" +
        ".round(b/20)*20);var bk=buckets[key];if(!bk){bk={w:0,r:0,g:0,b:0,c:0};buckets[key]=bk;}bk.w+=w;bk.r+=r*w;bk.g+=g*w;bk.b+=b*w;bk.c+=isText?0.35:1;total+=w;}\nvar tb={};\nfunction addT(rgb,w){if(!rgb||w<=0)return;var r=rgb[0],g=rgb[1],b=rgb[2];var key=(Math.round(r/24)*24)+','+(Math.round(g/24)*24)+','+(Math.round(b/24)*24);var bk=tb[key];if(!bk){bk={w:0,r:0,g:0,b:0};tb[key]=bk;}bk.w+=w;bk.r+=r*w;bk.g+=g*w;bk.b+=b*w;}\ntry{var bcs=getComputedStyle(bd);var bbg=P(bcs.backgroundColor);if(bbg)add(bbg,vw*vh*bbg[3],false);else{var dcs=getComputedStyle(de);var dbg=P(dcs.backgroundColor);if(dbg)add(dbg,vw*vh*dbg[3],false);}}catch(e){}\nvar els=bd.getElementsByTagName('*');var n=Math.min(els.length,1000);\n" +
        "for(var i=0;i<n;i++){\n var el=els[i],tag=el.tagName;\n if(tag==='SCRIPT'||tag==='STYLE'||tag==='LINK'||tag==='META'||tag==='NOSCRIPT'||tag==='BR'||tag==='TEMPLATE')continue;\n var rc;try{rc=el.getBoundingClientRect();}catch(e){continue;}\n if(!rc||rc.width<4||rc.height<4)continue;\n var x0=Math.max(0,rc.left),y0=Math.max(0,rc.top),x1=Math.min(vw,rc.right),y1=Math.min(vh,rc.bottom);\n if(x1<=x0||y1<=y0)continue;\n var area=(x1-x0)*(y1-y0);if(area<64)continue;\n var cs;try{cs=getComputedStyle(el);}catch(e){continue;}\n if(cs.display==='none'||cs.visibility==='hidden')continue;\n var op=parseFloat(cs.opacity||'1');if(!(op>0.15))continue;\n var bg=P(cs.backgroundColor);if(bg)add(bg,area*op*bg[3],false);\n " +
        "var tl=0;\n try{for(var ci=0;ci<el.childNodes.length;ci++){var nd=el.childNodes[ci];if(nd.nodeType===3){var tx=nd.nodeValue;if(tx){tx=tx.replace(/\\s+/g,'');tl+=tx.length;}}}}catch(e){}\n if(tl>0){var fg=P(cs.color);if(fg){add(fg,area*op*fg[3]*0.28,true);addT(fg,tl*op*fg[3]);}}\n}\nvar best=null,bestScore=-1,bestChroma=null,bestChromaScore=-1,totalW=total;\nfor(var k in buckets){if(!buckets.hasOwnProperty(k))continue;var bk=buckets[k];if(bk.w<=0)continue;var score=bk.w*(1+Math.min(0.4,bk.c*0.008));\n var cr=bk.r/bk.w,cg=bk.g/bk.w,cb=bk.b/bk.w;var cmax=Math.max(cr,Math.max(cg,cb)),cmin=Math.min(cr,Math.min(cg,cb));\n var chroma=(cmax-cmin)/255;var sat=cmax>0?(cmax-cmin)/cmax:0;\n if(chroma>=0.10&&cmax" +
        ">=32&&bk.w>=totalW*0.015){var cs=score*(0.6+sat*0.5);if(cs>bestChromaScore){bestChromaScore=cs;bestChroma=bk;}}\n if(score>bestScore){bestScore=score;best=bk;}}\nif(bestChroma)best=bestChroma;\nfunction H(v){var s=v.toString(16);return s.length<2?'0'+s:s;}\nvar bgHex='';\nif(best){var R=Math.max(0,Math.min(255,Math.round(best.r/best.w))),G=Math.max(0,Math.min(255,Math.round(best.g/best.w))),B=Math.max(0,Math.min(255,Math.round(best.b/best.w)));bgHex='#'+H(R)+H(G)+H(B);}\nif(!bgHex){\n try{var ms=document.querySelectorAll('meta[name=\"theme-color\"]');if(ms&&ms.length){var mc=(ms[0].content||'').replace(/^\\s+|\\s+$/g,'');if(/^#[0-9a-fA-F]{6}$/.test(mc))bgHex=mc.toLowerCase();else if(/^#[0-9a-fA-F]{3}$/" +
        ".test(mc))bgHex=('#'+mc.charAt(1)+mc.charAt(1)+mc.charAt(2)+mc.charAt(2)+mc.charAt(3)+mc.charAt(3)).toLowerCase();}}catch(e){}\n}\nif(!bgHex)return '';\nvar tbest=null,tbestW=-1;\nfor(var tk in tb){if(!tb.hasOwnProperty(tk))continue;var tbk=tb[tk];if(tbk.w>tbestW){tbestW=tbk.w;tbest=tbk;}}\nvar txHex='';\nif(tbest&&tbest.w>0){var TR=Math.max(0,Math.min(255,Math.round(tbest.r/tbest.w))),TG=Math.max(0,Math.min(255,Math.round(tbest.g/tbest.w))),TB=Math.max(0,Math.min(255,Math.round(tbest.b/tbest.w)));txHex='#'+H(TR)+H(TG)+H(TB);}\nreturn bgHex+','+txHex;\n}catch(e){return '';}})()\n";

    // ------------------------------------------------------------------ 自定义 Drawable

    /** 一次性生成的静态磨砂纹理：96×32，低透明度的柔和明暗波纹，GPU 拉伸绘制，零实时计算。 */
    private static Bitmap frostTexture() {
        Bitmap b = sFrost;
        if (b != null && !b.isRecycled()) return b;
        synchronized (LOCK) {
            b = sFrost;
            if (b != null && !b.isRecycled()) return b;
            final int w = 96, h = 32;
            Bitmap tiny = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            int[] pix = new int[w * h];
            for (int y = 0; y < h; y++) {
                float fy = y / (float) (h - 1);
                for (int x = 0; x < w; x++) {
                    float fx = x / (float) (w - 1);
                    float v = (float) (Math.sin(fx * 7.2f + fy * 2.1f) * 0.45
                            + Math.sin(fx * 15.7f - fy * 5.3f) * 0.25
                            + Math.sin((fx + fy) * 11.0f) * 0.20
                            + Math.sin(fy * 21.0f) * 0.10);
                    if (v >= 0f) {
                        int a = Math.min(24, Math.round(v * 28f));
                        pix[y * w + x] = Color.argb(a, 255, 255, 255);
                    } else {
                        int a = Math.min(30, Math.round(-v * 36f));
                        pix[y * w + x] = Color.argb(a, 0, 0, 0);
                    }
                }
            }
            tiny.setPixels(pix, 0, w, 0, 0, w, h);
            sFrost = tiny;
            return tiny;
        }
    }

    public static final class FrostedDrawable extends Drawable {
        private final Paint texturePaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path path = new Path();
        private final float[] radiiPx;
        private final boolean stroke;
        private final boolean frost;
        private final boolean dock;
        private final boolean dockDark;
        private final float density;
        private final float strokeWidth;
        private final float outlineRadius;
        private int opacityPercent;
        private float dockDepth = 0f;
        private Bitmap bitmap;
        private Shader sheenShader;
        private Shader rimShader;
        private int shaderW;
        private int shaderH;

        FrostedDrawable(Context c, float[] radiiDp, boolean stroke) {
            this(c, radiiDp, stroke, false, false, false);
        }

        FrostedDrawable(Context c, float[] radiiDp, boolean stroke, boolean frost) {
            this(c, radiiDp, stroke, frost, false, false);
        }

        FrostedDrawable(Context c, float[] radiiDp, boolean stroke, boolean frost, boolean dock, boolean dockDark) {
            if (c != null) init(c);
            float density = 3f;
            try { if (c != null) density = c.getResources().getDisplayMetrics().density; } catch (Throwable ignore) {}
            this.density = density;
            radiiPx = new float[8];
            if (radiiDp != null && radiiDp.length >= 8) {
                for (int i = 0; i < 8; i++) radiiPx[i] = Math.max(0f, radiiDp[i] * density);
            }
            float r = radiiPx[0];
            boolean same = true;
            for (int i = 1; i < 8; i++) if (Math.abs(radiiPx[i] - r) > 0.01f) { same = false; break; }
            outlineRadius = same ? r : 0f;
            this.stroke = stroke;
            this.frost = frost;
            this.dock = dock;
            this.dockDark = dockDark;
            // 内高光边约 1.1dp（裁剪后只露内半边）
            this.strokeWidth = Math.max(2f, density * 2.2f);
            this.opacityPercent = opacityPercent();
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(strokeWidth);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setColor(EDGE);
            ALL_DRAWABLES.add(this);
        }

        /** 11.3.13：悬浮 Dock 按压深度 0..1；按下时玻璃变透一点（ALH DockSurface.depth）。 */
        public void setDockDepth(float d) {
            if (!dock) return;
            float v = Math.max(0f, Math.min(1f, d));
            if (Math.abs(v - dockDepth) < 0.002f) return;
            dockDepth = v;
            invalidateSelf();
        }

        public void setOpacityPercent(int p) { opacityPercent = clampPercent(p); }
        public int getOpacityPercent() { return opacityPercent; }

        /** 设置滚动停止后一次性生成的静态模糊底图；不回收旧图，交给 GC，避免渲染线程正在绘制。 */
        public void setBitmap(Bitmap b) {
            if (b == null) return;
            bitmap = b;
            invalidateSelf();
        }

        public boolean hasBitmap() { return bitmap != null && !bitmap.isRecycled(); }

        public void clearBitmap() {
            if (bitmap != null) {
                bitmap = null;
                invalidateSelf();
            }
        }

        private int snapshotAlpha() {
            // 11.3.15：不透明度滑条直接控制「模糊卡片」的透明度（0 全透，100 不透明，默认 50）。
            return alphaFor(opacityPercent);
        }

        /**
         * 11.3.15 Dock 玻璃：不再参考 ALH，也不做任何纹理/高光/渐变面纱，只保留
         * 「页面静态模糊快照 × 卡片不透明度 + 很淡的中性底 + 一条极细描边」。
         * 静态快照只在滚动停止后抓一次，平时直接复用，零实时模糊、零每帧计算。
         */
        private void drawDock(Canvas canvas, Rect b) {
            float w = b.width(), h = b.height();
            float rr = Math.min(w, h) * 0.5f;
            path.reset();
            path.addRoundRect(rect, rr, rr, Path.Direction.CW);

            float depth = Math.max(0f, Math.min(1f, dockDepth));
            boolean hasBlur = blurPercent() > 0;
            int cardA = snapshotAlpha();
            int save = canvas.save();
            try {
                canvas.clipPath(path);
                boolean drew = false;
                if (hasBlur && cardA > 0) {
                    try {
                        if (bitmap != null && !bitmap.isRecycled()) {
                            texturePaint.setAlpha(cardA);
                            canvas.drawBitmap(bitmap, null, rect, texturePaint);
                            drew = true;
                        }
                    } catch (Throwable ignore) {}
                }
                // 模糊卡片上叠一层很淡的中性底，保证浅色图标/文字在亮网页上也看得清；不搞纹理和面纱渐变。
                int tintA;
                if (drew) tintA = Math.round(cardA * 0.66f);
                else tintA = Math.min(240, Math.max(172, cardA));
                tintA = Math.round(tintA * (1f - 0.16f * depth));
                fillPaint.setShader(null);
                fillPaint.setAlpha(255);
                int base = currentBaseColor();
                fillPaint.setColor(Color.argb(tintA, Color.red(base), Color.green(base), Color.blue(base)));
                canvas.drawRect(rect, fillPaint);

                if (stroke) {
                    strokePaint.setShader(null);
                    strokePaint.setColor(isLightBase() ? 0x33000000 : 0x2EFFFFFF);
                    strokePaint.setStrokeWidth(Math.max(1f, density * 0.9f));
                    canvas.drawPath(path, strokePaint);
                }
            } finally {
                canvas.restoreToCount(save);
            }
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b == null || b.isEmpty()) return;
            rect.set(b);
            if (dock) {
                drawDock(canvas, b);
                return;
            }
            path.reset();
            path.addRoundRect(rect, radiiPx, Path.Direction.CW);
            canvas.save();
            try {
                canvas.clipPath(path);
                int cardA = snapshotAlpha();
                boolean drew = false;
                if (blurPercent() > 0 && cardA > 0) {
                    try {
                        if (bitmap != null && !bitmap.isRecycled()) {
                            texturePaint.setAlpha(cardA);
                            canvas.drawBitmap(bitmap, null, rect, texturePaint);
                            drew = true;
                        }
                    } catch (Throwable ignore) {}
                }
                // 卡片底：有静态模糊底图时只需薄薄一层中性底；没有底图时（普通弹窗卡片）直接用不透明度当半透明灰底，
                // Android 12+ 由窗口背景模糊负责把背后内容变糊，全程没有纹理、亮边或渐变高光。
                fillPaint.setShader(null);
                fillPaint.setAlpha(255);
                int fillA = drew ? Math.round(cardA * 0.34f) : cardA;
                int base = currentBaseColor();
                fillPaint.setColor(Color.argb(fillA, Color.red(base), Color.green(base), Color.blue(base)));
                canvas.drawRect(rect, fillPaint);
                if (stroke) {
                    strokePaint.setShader(null);
                    strokePaint.setColor(cardInnerStrokeColor());
                    strokePaint.setStrokeWidth(Math.max(1f, density * 0.85f));
                    canvas.drawPath(path, strokePaint);
                }
            } finally {
                canvas.restore();
            }
        }

        @Override public void getOutline(Outline outline) {
            try {
                Rect ob = getBounds();
                if (dock) {
                    // 悬浮胶囊：四角半径始终等于高度的一半，让系统 elevation 投影贴合胶囊形状
                    float r = Math.min(ob.width(), ob.height()) * 0.5f;
                    outline.setRoundRect(ob, r);
                } else if (outlineRadius > 0f) {
                    outline.setRoundRect(ob, outlineRadius);
                } else {
                    outline.setRect(ob);
                }
            } catch (Throwable ignore) {}
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter colorFilter) { fillPaint.setColorFilter(colorFilter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
