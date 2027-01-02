package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Picture;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Switch;
import android.text.TextWatcher;
import android.text.InputType;
import android.text.Editable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.CheckedTextView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.WeakHashMap;

/**
 * 10.5.0 原生 UI / 行为补丁：
 *  - ChatLLM 深紫底栏：首页 / 收藏 / 菜单 / 标签 / 设置，五按钮更紧凑
 *  - 三行内联上拉菜单（位于底栏上方、不遮挡底栏）：历史/下载/阅读/广告/外部打开、
 *    嗅探/分享/拉黑/复制/全屏、上一页/刷新/下一页，标题栏保留查看源码
 *  - 阅读模式入口统一走 openReaderMode；嗅探总开关只保留在菜单第二行
 *  - 标签页弹窗去掉历史/收藏分段与嗅探块，后台播放/小窗模式上移
 *  - 设置弹窗 / 原生 AlertDialog / Dialog 全部统一深紫罗兰配色
 *  - 智能模式启动自动进入 巳泷酒馆（HakuTavern）；原生模式进入资源库
 *  - 首页 HTML 本地缓存 + 远端源码差异自动覆盖
 */
public final class UiV2Helper {
    // 11.3.4：原生 UI 改成半透明深灰玻璃 + 浅灰图标/文字，不再使用紫色底或紫色描边
    private static final int COL_BG = 0x661A1A1A;
    private static final int COL_BAR = 0x661E1E1E;
    private static final int COL_BTN = 0x331F1F1F;
    private static final int COL_BTN2 = 0x40171717;
    private static final int COL_BTN3 = 0x332A2A2A;
    private static final int COL_BTN_STROKE = 0x2EFFFFFF;
    private static final int COL_CARD = 0x331F1F1F;
    private static final int COL_CARD_STROKE = 0x2EFFFFFF;
    private static final int COL_DANGER = 0xFFFF8A9E;
    private static final int COL_DANGER_BG = 0x662A1A1A;
    private static final int GLASS_EDGE = 0x2EFFFFFF;

    private static final WeakHashMap<Activity, View> QUICK_PANELS = new WeakHashMap<Activity, View>();

    private UiV2Helper() {}

    private static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    private static GradientDrawable bg(int color, float radiusDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        // 11.3.9：所有原生填充色统一走 UiGlass 的当前不透明度（默认 5%）和中性浅灰玻璃
        g.setColor(UiGlass.surfaceColor(color));
        g.setCornerRadius(radiusDp);
        if (strokeColor != 0) g.setStroke(3, strokeColor);
        return g;
    }

    private static GradientDrawable topBg(int color, float radiusDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(UiGlass.surfaceColor(color));
        g.setCornerRadii(new float[]{radiusDp, radiusDp, radiusDp, radiusDp, 0, 0, 0, 0});
        if (strokeColor != 0) g.setStroke(3, strokeColor);
        return g;
    }

    private static Drawable ripple(int color, float radiusDp, int strokeColor) {
        GradientDrawable content = bg(color, radiusDp, strokeColor);
        try {
            return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), content, null);
        } catch (Throwable t) {
            return content;
        }
    }

    /** 极简无边框点击反馈：透明底，仅保留水波纹。 */
    private static Drawable rippleFlat() {
        try {
            return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, null);
        } catch (Throwable t) {
            return new ColorDrawable(Color.TRANSPARENT);
        }
    }

    private static Object call(Activity a, String name, Class<?>[] types, Object... args) {
        try {
            Method m = a.getClass().getDeclaredMethod(name, types);
            m.setAccessible(true);
            return m.invoke(a, args);
        } catch (Throwable t) {
            try {
                Method m2 = a.getClass().getMethod(name, types);
                m2.setAccessible(true);
                return m2.invoke(a, args);
            } catch (Throwable ignore) { return null; }
        }
    }

    private static Object call0(Activity a, String name) {
        return call(a, name, new Class<?>[0]);
    }

    private static Object getField(Object obj, String name) {
        if (obj == null) return null;
        Class<?> c = obj.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(obj);
            } catch (NoSuchFieldException ignore) {
                c = c.getSuperclass();
            } catch (Throwable ignore) { return null; }
        }
        return null;
    }

    private static void setField(Activity a, String name, Object value) {
        try {
            Field f = a.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(a, value);
        } catch (Throwable ignore) {}
    }

    // ------------------------------------------------------------------ 底栏

    private static View menuIconOf(View item) {
        if (item == null) return null;
        try {
            int iconId = item.getResources().getIdentifier("jelly_nav_icon", "id", item.getContext().getPackageName());
            View v = iconId != 0 ? item.findViewById(iconId) : null;
            if (v != null) return v;
            int navIconId = item.getResources().getIdentifier("jelly_nav_icon", "id", item.getContext().getPackageName());
            if (navIconId != 0) return item.findViewById(navIconId);
        } catch (Throwable ignore) {}
        return null;
    }

    private static void applyBarMargins(View bar, int bottomPx, int sidePx) {
        if (bar == null) return;
        try {
            ViewGroup.LayoutParams lp = bar.getLayoutParams();
            if (lp instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams f = (FrameLayout.LayoutParams) lp;
                f.gravity = Gravity.BOTTOM;
                f.leftMargin = sidePx; f.rightMargin = sidePx; f.bottomMargin = bottomPx;
                bar.setLayoutParams(f);
            } else if (lp instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams l = (LinearLayout.LayoutParams) lp;
                l.leftMargin = sidePx; l.rightMargin = sidePx; l.bottomMargin = bottomPx;
                bar.setLayoutParams(l);
            }
        } catch (Throwable ignore) {}
    }

    /** 把底栏变为悬浮在 WebView 之上的胶囊岛，并处理底部安全区。 */
    private static final Set<Activity> EDGE_NAV_DONE = Collections.newSetFromMap(new WeakHashMap<Activity, Boolean>());

    /** 11.3.10：主页面启用底部沉浸；11.3.13：悬浮 Dock 下方露出的窗口底色改为中性深灰，彻底杜绝紫色空条。 */
    private static void enableMainEdgeToEdge(final Activity a, final FrameLayout root) {
        if (a == null || root == null) return;
        try {
            Window w = a.getWindow();
            if (w == null) return;
            try { root.setBackgroundColor(0xFF0E0E12); } catch (Throwable ignore) {}
            try { w.setNavigationBarColor(Color.TRANSPARENT); } catch (Throwable ignore) {}
            if (Build.VERSION.SDK_INT >= 29) {
                try { w.setNavigationBarContrastEnforced(false); } catch (Throwable ignore) {}
            }
            if (Build.VERSION.SDK_INT >= 30) {
                try { w.setDecorFitsSystemWindows(false); } catch (Throwable ignore) {}
                if (EDGE_NAV_DONE.add(a)) {
                    root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                        @Override public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets insets) {
                            int top = 0, ime = 0;
                            try {
                                top = insets.getInsets(android.view.WindowInsets.Type.statusBars()).top;
                                ime = insets.getInsets(android.view.WindowInsets.Type.ime()).bottom;
                            } catch (Throwable ignore) {}
                            int curTop = v.getPaddingTop(), curBottom = v.getPaddingBottom();
                            if (curTop != top || curBottom != ime) {
                                try { v.setPadding(v.getPaddingLeft(), top, v.getPaddingRight(), ime); } catch (Throwable ignore) {}
                            }
                            return insets;
                        }
                    });
                }
                root.requestApplyInsets();
            } else {
                try {
                    View decor = w.getDecorView();
                    decor.setSystemUiVisibility(decor.getSystemUiVisibility() | 0x100 | 0x200);
                } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
    }

    private static void attachJellyOverlay(final Activity a, final LinearLayout bar, final String kind) {
        if (a == null || bar == null) return;
        final int floatMargin = JellyNavBar.dp(a, JellyNavBar.baseBottomMarginDp());
        // 11.3.13：悬浮 Dock 与屏幕左右各留 16dp，视觉宽度与 ALH Pro 底栏一致
        final int baseMargin = floatMargin;
        final int sideMargin = JellyNavBar.dp(a, 16);
        try {
            bar.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets insets) {
                    int bottom = 0;
                    try {
                        if (Build.VERSION.SDK_INT >= 30) bottom = insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom;
                        else bottom = insets.getStableInsetBottom();
                    } catch (Throwable ignore) {
                        try { bottom = insets.getSystemWindowInsetBottom(); } catch (Throwable ignore2) {}
                    }
                    // 11.3.13：所有页面统一为「悬浮胶囊 Dock」——底部 = 10dp 悬浮间距 + 系统手势条安全区，
                    // 页面内容可以从玻璃后面透出来，不再在导航栏下面垫一条不透明底。
                    applyBarMargins(bar, floatMargin + bottom, sideMargin);
                    if (bar instanceof JellyNavBar) ((JellyNavBar) bar).setBottomInsetPx(bottom);
                    View wv = getField(a, "webView") instanceof WebView ? (View) getField(a, "webView") : null;
                    if (wv instanceof WebView) JellyNavBar.applyWebPadding((WebView) wv);
                    View qp = QUICK_PANELS.get(a);
                    if (qp != null && qp.getVisibility() == View.VISIBLE) positionQuickPanel(a, qp);
                    return insets;
                }
            });
        } catch (Throwable ignore) {}
        bar.post(new Runnable() {
            @Override public void run() {
                try {
                    if ("main".equals(kind)) {
                        Object rootObj = getField(a, "rootLayout");
                        if (rootObj instanceof FrameLayout) {
                            FrameLayout root = (FrameLayout) rootObj;
                            if (bar.getParent() != root) {
                                try { if (bar.getParent() instanceof ViewGroup) ((ViewGroup) bar.getParent()).removeView(bar); } catch (Throwable ignore) {}
                                FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
                                flp.leftMargin = sideMargin; flp.rightMargin = sideMargin; flp.bottomMargin = baseMargin;
                                root.addView(bar, flp);
                            }
                            applyBarMargins(bar, baseMargin, sideMargin);
                            enableMainEdgeToEdge(a, root);
                            bar.requestApplyInsets();
                        }
                    } else if ("tavern".equals(kind)) {
                        Object wvObj = getField(a, "webView");
                        if (wvObj instanceof WebView) {
                            WebView wv = (WebView) wvObj;
                            ViewParent pp = wv.getParent();
                            if (pp instanceof FrameLayout) {
                                FrameLayout root = (FrameLayout) pp;
                                if (bar.getParent() != root) {
                                    try { if (bar.getParent() instanceof ViewGroup) ((ViewGroup) bar.getParent()).removeView(bar); } catch (Throwable ignore) {}
                                    FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                                            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
                                    flp.leftMargin = sideMargin; flp.rightMargin = sideMargin; flp.bottomMargin = floatMargin;
                                    root.addView(bar, flp);
                                }
                                applyBarMargins(bar, floatMargin, sideMargin);
                            } else if (pp instanceof LinearLayout) {
                                // 兼容 11.3.1 旧 APK：把「WebView + 底栏」重排成 FrameLayout 叠放
                                LinearLayout oldRoot = (LinearLayout) pp;
                                LinearLayout.LayoutParams wlp = (LinearLayout.LayoutParams) wv.getLayoutParams();
                                oldRoot.removeView(wv);
                                try { oldRoot.removeView(bar); } catch (Throwable ignore) {}
                                FrameLayout frame = new FrameLayout(a);
                                frame.addView(wv, new FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
                                FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
                                flp.leftMargin = sideMargin; flp.rightMargin = sideMargin; flp.bottomMargin = floatMargin;
                                frame.addView(bar, flp);
                                LinearLayout.LayoutParams wrapLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
                                if (wlp != null) { wrapLp.weight = wlp.weight > 0 ? wlp.weight : 1f; wrapLp.height = wlp.height; }
                                oldRoot.addView(frame, 0, wrapLp);
                            }
                            bar.requestApplyInsets();
                            JellyNavBar.applyWebPadding(wv);
                        }
                    } else {
                        applyBarMargins(bar, floatMargin, sideMargin);
                        bar.requestApplyInsets();
                    }
                } catch (Throwable ignore) {}
                try { NavAutoHide.attach(a, bar); } catch (Throwable ignore) {}
            }
        });
    }

    private static JellyNavBar newJellyBar(Activity a) {
        JellyNavBar bar = new JellyNavBar(a);
        bar.setTag("silong_jelly_nav");
        return bar;
    }

    /**
     * 11.3.2 资源库底栏：← 返回 / → 前进 / ⌂ 首页 / ▣ 标签 / ☰ 菜单。
     * 语言选型：UI 层 Java + 原生 View + XML 资源，不进入 Rust/C++ 范围。
     */
    public static LinearLayout createNavBar(final Activity a) {
        final JellyNavBar bar = newJellyBar(a);
        bar.addNavItem("←", "返回", false, new Runnable() {
            @Override public void run() { dismissQuick(a); navigateCurrent(a, -1); }
        });
        bar.addNavItem("→", "前进", false, new Runnable() {
            @Override public void run() { dismissQuick(a); navigateCurrent(a, 1); }
        });
        bar.addNavItem("⌂", "首页", true, new Runnable() {
            @Override public void run() {
                dismissQuick(a);
                try {
                    if (Boolean.TRUE.equals(getField(a, "isBlockSelectMode"))
                            || Boolean.TRUE.equals(getField(a, "isBlockMultiSelect"))) {
                        SilongPlus.forceExitBlock(a);
                    }
                } catch (Throwable ignore) {}
                call0(a, "onNavHomeClick");
            }
        });
        bar.addNavItem("▣", "标签", false, new Runnable() {
            @Override public void run() { dismissQuick(a); call0(a, "showTabManager"); }
        });
        View menuBox = bar.addNavItem("☰", "菜单", false, new Runnable() {
            @Override public void run() { toggleQuickMenu(a); }
        });
        TextView hiddenHome = new TextView(a);
        hiddenHome.setText("已选 0");
        hiddenHome.setVisibility(View.GONE);
        setField(a, "navHomeBtn", hiddenHome);
        try {
            View menuAnchor = menuIconOf(menuBox);
            if (menuAnchor == null) menuAnchor = ((ViewGroup) menuBox).getChildAt(0);
            setField(a, "navBackBtn", menuAnchor);
            setField(a, "navRefreshBtn", menuAnchor);
        } catch (Throwable ignore) {}
        attachJellyOverlay(a, bar, "main");
        return bar;
    }

    /** SilongTerminalActivity 原生底栏：资源库 / AI管家 / 终端(当前) / 清屏。 */
    public static LinearLayout createTerminalNavBar(final Activity a) {
        final JellyNavBar bar = newJellyBar(a);
        bar.addNavItem("⌂", "资源库", false, new Runnable() {
            @Override public void run() {
                try {
                    Intent i = new Intent();
                    i.setClassName(a, "silong.gay.MainActivity");
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    a.startActivity(i);
                } catch (Throwable ignore) {}
            }
        });
        bar.addNavItem("◉", "AI管家", false, new Runnable() {
            @Override public void run() {
                try {
                    Intent i = new Intent();
                    i.setClassName(a, "silong.gay.TavernActivity");
                    a.startActivity(i);
                } catch (Throwable ignore) {}
            }
        });
        bar.addNavItem(">_", "终端", true, new Runnable() {
            @Override public void run() { }
        });
        bar.addNavItem("×", "清屏", false, new Runnable() {
            @Override public void run() {
                try {
                    Object out = getField(a, "out");
                    if (out instanceof TextView) ((TextView) out).setText("");
                } catch (Throwable ignore) {}
            }
        });
        attachJellyOverlay(a, bar, "terminal");
        return bar;
    }

    private static void runJs(Activity a, String code) {
        try {
            Object wv = getField(a, "webView");
            if (wv instanceof WebView) ((WebView) wv).evaluateJavascript(code, null);
        } catch (Throwable ignore) {}
    }

    /** 酒馆底栏：收藏 / 菜单 / 首页 / 标签 / 设置。 */
    public static LinearLayout createTavernNavBar(final Activity a) {
        final JellyNavBar bar = newJellyBar(a);
        bar.addNavItem("★", "收藏", false, new Runnable() {
            @Override public void run() { runJs(a, "window.__silongNav && window.__silongNav('favorites')"); }
        });
        bar.addNavItem("☰", "菜单", false, new Runnable() {
            @Override public void run() { runJs(a, "window.__silongNav && window.__silongNav('menu')"); }
        });
        bar.addNavItem("⌂", "首页", true, new Runnable() {
            @Override public void run() {
                runJs(a, "window.__silongNav && window.__silongNav('home')");
                try {
                    Intent i = new Intent();
                    i.setClassName(a, "silong.gay.MainActivity");
                    i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    a.startActivity(i);
                    a.finish();
                } catch (Throwable ignore) {}
            }
        });
        bar.addNavItem("▣", "标签", false, new Runnable() {
            @Override public void run() { runJs(a, "window.__silongNav && window.__silongNav('tabs')"); }
        });
        View tavernSettings = bar.addNavItem("⚙", "设置", false, new Runnable() {
            @Override public void run() {
                try {
                    if (SilongUpdateHelper.hasPendingUpdate(a)) { SilongUpdateHelper.openUpdatePanel(a); return; }
                } catch (Throwable ignore) {}
                runJs(a, "window.__silongNav && window.__silongNav('settings')");
            }
        });
        if (tavernSettings instanceof LinearLayout) {
            try { SilongUpdateHelper.bindSettingsButton(a, (LinearLayout) tavernSettings); } catch (Throwable ignore) {}
        }
        attachJellyOverlay(a, bar, "tavern");
        return bar;
    }

    // ------------------------------------------------------------------ 三行内联上拉菜单

    private static LinearLayout quickRowButton(Activity a, String iconText, String labelText, boolean primary, final Runnable action) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, dp(a, 4), 0, dp(a, 4));
        box.setClickable(true);
        box.setFocusable(true);
        box.setBackground(rippleFlat());
        box.setElevation(0f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(a, 46), 1f);
        lp.setMargins(0, 0, 0, 0);
        box.setLayoutParams(lp);
        TextView ic = new TextView(a);
        ic.setText(iconText);
        ic.setTextColor(primary ? UiGlass.textAccent() : UiGlass.textIcon());
        ic.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        ic.setGravity(Gravity.CENTER);
        ic.setIncludeFontPadding(false);
        box.addView(ic, new LinearLayout.LayoutParams(-1, -2));
        TextView lb = new TextView(a);
        lb.setText(labelText);
        lb.setTextColor(primary ? UiGlass.textAccent() : UiGlass.textPrimary());
        lb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        lb.setGravity(Gravity.CENTER);
        lb.setSingleLine(true);
        lb.setIncludeFontPadding(false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
        llp.topMargin = dp(a, 2);
        box.addView(lb, llp);
        if (action != null) {
            box.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { action.run(); }
            });
        }
        box.setTag(labelText);
        return box;
    }

    private static LinearLayout arrowButton(Activity a, String text, boolean primary, final Runnable action) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(a, 4), dp(a, 8), dp(a, 4), dp(a, 8));
        box.setClickable(true);
        box.setFocusable(true);
        box.setBackground(rippleFlat());
        box.setElevation(0f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(a, 38), 1f);
        lp.setMargins(0, 0, 0, 0);
        box.setLayoutParams(lp);
        TextView tv = new TextView(a);
        tv.setText(text);
        tv.setTextColor(primary ? UiGlass.textAccent() : UiGlass.textPrimary());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        box.addView(tv);
        box.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (action != null) action.run(); }
        });
        return box;
    }

    private static void styleQuickToggle(LinearLayout box, boolean on) {
        if (box == null) return;
        box.setBackground(rippleFlat());
        box.setElevation(0f);
        if (box.getChildCount() > 0 && box.getChildAt(0) instanceof TextView) {
            TextView ic = (TextView) box.getChildAt(0);
            ic.setText(on ? "◉" : "◎");
            ic.setTextColor(on ? UiGlass.textAccent() : UiGlass.textIcon());
        }
        if (box.getChildCount() > 1 && box.getChildAt(1) instanceof TextView) {
            ((TextView) box.getChildAt(1)).setTextColor(on ? UiGlass.textAccent() : UiGlass.textPrimary());
        }
        box.setContentDescription(on ? "嗅探下载已开启" : "嗅探下载已关闭");
    }

    private static void dismissQuick(Activity a) {
        View v = QUICK_PANELS.get(a);
        boolean wasOpen = v != null && v.getVisibility() != View.GONE;
        if (v != null && v.getVisibility() != View.GONE) {
            v.setVisibility(View.GONE);
            try { UiGlass.onPanelHidden(a, v); } catch (Throwable ignore) {}
        }
        if (wasOpen) { try { NavAutoHide.setQuickPanelOpen(a, false); } catch (Throwable ignore) {} }
    }

    public static void openInternalPage(Activity a, String path) {
        try {
            Object tab = getField(a, "currentTab");
            Object wv = tab != null ? getField(tab, "webView") : null;
            if (wv instanceof WebView) {
                String base = "https://haku-gen.github.io/Gay.Pro/";
                try {
                    String cur = ((WebView) wv).getUrl();
                    if (cur != null && cur.startsWith("http")) {
                        java.net.URL u = new java.net.URL(cur);
                        base = u.getProtocol() + "://" + u.getHost() + (u.getPort() > 0 ? ":" + u.getPort() : "") + (u.getPath() != null && u.getPath().startsWith("/Gay.Pro/") ? "/Gay.Pro/" : "/");
                    }
                } catch (Throwable ignore) {}
                dismissQuick(a);
                ((WebView) wv).loadUrl(base + path);
                return;
            }
        } catch (Throwable ignore) {}
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://haku-gen.github.io/Gay.Pro/" + path));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable ignore) {}
    }

    private static View quickPage(Activity a, View[] items, int perRow) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int i = 0; i < items.length; i++) {
            if (i % perRow == 0) {
                row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER);
                page.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            View it = items[i];
            if (it.getParent() instanceof ViewGroup) ((ViewGroup) it.getParent()).removeView(it);
            row.addView(it, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        if (row != null && items.length % perRow != 0) {
            for (int k = items.length % perRow; k < perRow; k++) {
                View sp = new View(a);
                row.addView(sp, new LinearLayout.LayoutParams(0, dp(a, 52), 1f));
            }
        }
        return page;
    }

    private static View quickItem(final Activity a, String icon, String label, final Runnable action) {
        return quickRowButton(a, icon, label, false, new Runnable() {
            @Override public void run() { dismissQuick(a); if (action != null) action.run(); }
        });
    }

    /** 11.3.5：横向跟手滑动翻页容器：拖动时当前页与目标页跟手水平位移，
     *  松手按距离吸附/回弹，首尾循环无缝，替代原先直接切换 visibility 的闪现。 */
    private static class SwipePager extends android.widget.FrameLayout {
        interface OnPageChanged { void onPageChanged(int index); }
        private float downX, downY;
        private boolean dragging, animating, dragActive;
        private final int slop;
        private OnPageChanged listener;
        private View[] pages = new View[0];
        private int cur = 0;
        private int dragDir = 1, dragTarget = 0;
        private View dragOut, dragIn;
        private float dragW = 1f;
        SwipePager(Context c) {
            super(c);
            slop = android.view.ViewConfiguration.get(c).getScaledTouchSlop();
            setClipChildren(true);
            setClipToPadding(false);
        }
        void setOnPageChanged(OnPageChanged l) { listener = l; }
        void setPages(View[] pg) {
            pages = pg == null ? new View[0] : pg;
            cur = 0;
            removeAllViews();
            for (int i = 0; i < pages.length; i++) {
                pages[i].setVisibility(i == 0 ? View.VISIBLE : View.GONE);
                pages[i].setTranslationX(0f);
                pages[i].setAlpha(1f);
                addView(pages[i], new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            }
        }
        int getCurrent() { return cur; }
        void goTo(int idx, boolean animate) {
            if (pages.length == 0 || idx < 0 || idx >= pages.length || idx == cur || animating || dragActive) return;
            if (!animate) {
                for (int i = 0; i < pages.length; i++) pages[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
                cur = idx;
                if (listener != null) listener.onPageChanged(cur);
                return;
            }
            int n = pages.length;
            int dir;
            if (cur == n - 1 && idx == 0) dir = 1;
            else if (cur == 0 && idx == n - 1) dir = -1;
            else dir = idx > cur ? 1 : -1;
            animateTo(idx, dir);
        }
        private float pageWidth() {
            int w = getWidth();
            if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
            return Math.max(1f, w);
        }
        private boolean beginDrag(float dx) {
            if (animating || pages.length < 2) return false;
            int dir = dx < 0 ? 1 : -1;
            int target = (cur + dir + pages.length) % pages.length;
            dragOut = pages[cur];
            dragIn = pages[target];
            dragDir = dir;
            dragTarget = target;
            dragW = pageWidth();
            for (int i = 0; i < pages.length; i++) {
                if (pages[i] != dragOut && pages[i] != dragIn) pages[i].setVisibility(View.GONE);
            }
            dragIn.setVisibility(View.VISIBLE);
            dragIn.setTranslationX(dir > 0 ? dragW : -dragW);
            dragIn.setAlpha(0.88f);
            dragOut.setTranslationX(0f);
            dragOut.setAlpha(1f);
            dragActive = true;
            applyDrag(dx);
            return true;
        }
        private void applyDrag(float dx) {
            if (!dragActive || dragOut == null || dragIn == null) return;
            float max = dragW * 0.92f;
            if (dx > max) dx = max; else if (dx < -max) dx = -max;
            dragOut.setTranslationX(dx);
            dragIn.setTranslationX(dragDir > 0 ? dragW + dx : -dragW + dx);
            float k = Math.min(1f, Math.abs(dx) / dragW);
            dragOut.setAlpha(1f - 0.18f * k);
            dragIn.setAlpha(0.88f + 0.12f * k);
        }
        private void settleDrag(final boolean complete) {
            if (!dragActive || dragOut == null || dragIn == null) return;
            dragActive = false;
            final View out = dragOut, in = dragIn;
            final int dir = dragDir, target = dragTarget;
            final float w = dragW;
            final float outStart = out.getTranslationX(), inStart = in.getTranslationX();
            final float outEnd = complete ? (dir > 0 ? -w : w) : 0f;
            final float inEnd = complete ? 0f : (dir > 0 ? w : -w);
            final float outAlpha0 = out.getAlpha(), inAlpha0 = in.getAlpha();
            animating = true;
            ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(complete ? 250 : 190);
            va.setInterpolator(new DecelerateInterpolator(1.7f));
            va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) {
                    float t = ((Number) a.getAnimatedValue()).floatValue();
                    out.setTranslationX(outStart + (outEnd - outStart) * t);
                    in.setTranslationX(inStart + (inEnd - inStart) * t);
                    out.setAlpha(outAlpha0 + ((complete ? 0.82f : 1f) - outAlpha0) * t);
                    in.setAlpha(inAlpha0 + ((complete ? 1f : 0.88f) - inAlpha0) * t);
                }
            });
            va.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator a) {
                    out.setTranslationX(0f); out.setAlpha(1f); in.setTranslationX(0f); in.setAlpha(1f);
                    if (complete) {
                        out.setVisibility(View.GONE);
                        in.setVisibility(View.VISIBLE);
                        cur = target;
                        if (listener != null) listener.onPageChanged(cur);
                    } else {
                        in.setVisibility(View.GONE);
                        out.setVisibility(View.VISIBLE);
                    }
                    animating = false;
                    dragOut = null; dragIn = null;
                }
            });
            va.start();
        }
        private void animateTo(final int target, final int dir) {
            if (animating || target == cur || pages.length < 2) return;
            final View out = pages[cur], in = pages[target];
            final float w = pageWidth();
            for (int i = 0; i < pages.length; i++) {
                if (pages[i] != out && pages[i] != in) pages[i].setVisibility(View.GONE);
            }
            in.setVisibility(View.VISIBLE);
            in.setTranslationX(dir > 0 ? w : -w);
            in.setAlpha(0.88f);
            out.setTranslationX(0f);
            out.setAlpha(1f);
            animating = true;
            ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(280);
            va.setInterpolator(new DecelerateInterpolator(1.7f));
            va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) {
                    float t = ((Number) a.getAnimatedValue()).floatValue();
                    out.setTranslationX((dir > 0 ? -w : w) * t);
                    in.setTranslationX((dir > 0 ? w : -w) * (1f - t));
                    out.setAlpha(1f - 0.18f * t);
                    in.setAlpha(0.88f + 0.12f * t);
                }
            });
            va.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator a) {
                    out.setVisibility(View.GONE);
                    out.setTranslationX(0f); out.setAlpha(1f);
                    in.setTranslationX(0f); in.setAlpha(1f);
                    cur = target;
                    animating = false;
                    if (listener != null) listener.onPageChanged(cur);
                }
            });
            va.start();
        }
        @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e) {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    downX = e.getX(); downY = e.getY(); dragging = false;
                    break;
                case android.view.MotionEvent.ACTION_MOVE:
                    if (animating || dragActive) return true;
                    float dx = e.getX() - downX, dy = e.getY() - downY;
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.12f) {
                        if (beginDrag(dx)) { dragging = true; return true; }
                    }
                    break;
                case android.view.MotionEvent.ACTION_CANCEL:
                case android.view.MotionEvent.ACTION_UP:
                    dragging = false;
                    break;
            }
            return false;
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    downX = e.getX(); downY = e.getY();
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    if (dragActive) { applyDrag(e.getX() - downX); return true; }
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    if (dragActive) {
                        float dx = e.getX() - downX;
                        float need = Math.min(dragW * 0.5f, Math.max(slop * 3.2f, dp(getContext(), 42)));
                        settleDrag(Math.abs(dx) > need && Math.abs(dx) > slop);
                    }
                    dragging = false;
                    return true;
                case android.view.MotionEvent.ACTION_CANCEL:
                    if (dragActive) settleDrag(false);
                    dragging = false;
                    return true;
            }
            return super.onTouchEvent(e);
        }
    }

    /** 10.9.0：Via 风格多页快捷菜单。页 1 常用快捷 + 超分辨率；页 2 设置快捷；页 3 常用入口；底部固定 分享 / 刷新 / 拉黑。 */
    private static LinearLayout buildQuickPanel(final Activity a) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        UiGlass.init(a);
        // 11.3.9：上拉菜单背景改用可抓取网页底图做真毛玻璃的 FrostedDrawable
        root.setBackground(UiGlass.panelDrawable(a, 16f));
        root.setPadding(dp(a, 14), dp(a, 5), dp(a, 14), dp(a, 8));
        root.setElevation(dp(a, 6));
        root.setClickable(true);
        root.setFocusable(true);
        root.setTag("sl_quick_panel");

        View handle = new View(a);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setShape(GradientDrawable.RECTANGLE);
        handleBg.setColor(0x66FFFFFF);
        handleBg.setCornerRadius(dp(a, 3));
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(a, 36), dp(a, 3));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(handle, hlp);

        LinearLayout titleRow = new LinearLayout(a);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(a);
        title.setText("快捷操作 · 左右滑动翻页");
        title.setTextColor(UiGlass.textSecondary());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        titleRow.addView(title);
        TextView accelBtn = new TextView(a);
        accelBtn.setText("开启VPN");
        accelBtn.setTextColor(UiGlass.textAccent());
        accelBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        accelBtn.setGravity(Gravity.CENTER);
        accelBtn.setPadding(dp(a, 8), dp(a, 4), dp(a, 8), dp(a, 4));
        accelBtn.setBackground(rippleFlat());
        accelBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dismissQuick(a); openAccelerator(a); } });
        titleRow.addView(accelBtn);
        TextView sourceBtn = new TextView(a);
        sourceBtn.setText("查看源码");
        sourceBtn.setTextColor(UiGlass.textSecondary());
        sourceBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        sourceBtn.setGravity(Gravity.CENTER);
        sourceBtn.setPadding(dp(a, 8), dp(a, 4), dp(a, 8), dp(a, 4));
        sourceBtn.setBackground(rippleFlat());
        sourceBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dismissQuick(a); call0(a, "fetchAndShowSource"); } });
        titleRow.addView(sourceBtn);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(a, 2); tlp.bottomMargin = dp(a, 2);
        root.addView(titleRow, tlp);

        final boolean[] sniffOn = new boolean[]{isOverlayOn(a)};
        final LinearLayout sniffBtn = quickRowButton(a, sniffOn[0] ? "◉" : "◎", "嗅探下载", sniffOn[0], null);
        styleQuickToggle(sniffBtn, sniffOn[0]);
        sniffBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean on = !sniffOn[0]; sniffOn[0] = on; setOverlayOn(a, on); styleQuickToggle(sniffBtn, on);
                toast(a, on ? "已开启嗅探下载：网页检测到视频/图片时显示下载按钮" : "已关闭嗅探下载：不再显示下载按钮");
            }
        });

        // 页 1：常用快捷（11.3.16g 新增「应用扫描」）
        View p1 = quickPage(a, new View[]{
                quickItem(a, "↺", "浏览历史", new Runnable() { @Override public void run() { call0(a, "showHistoryDialog"); } }),
                quickItem(a, "↓", "下载管理", new Runnable() { @Override public void run() { call0(a, "showDownloadManagerDialog"); } }),
                quickItem(a, "扫", "应用扫描", new Runnable() { @Override public void run() { try { AppScanner.open(a); } catch (Throwable t) { toast(a, "应用扫描打开失败：" + t); } } }),
                quickItem(a, "◈", "超分辨率", new Runnable() { @Override public void run() { openInternalPage(a, "apps/superres/index.html"); } }),
                quickItem(a, "⚙", "设置", new Runnable() { @Override public void run() { call0(a, "showSettingsDialog"); } }),
                sniffBtn,
                quickItem(a, "⊘", "屏蔽广告", new Runnable() { @Override public void run() { startElementBlock(a); } }),
                quickItem(a, "◎", "巳泷酒馆", new Runnable() { @Override public void run() { openTavern(a); } }),
                quickItem(a, "↗", "外部打开", new Runnable() { @Override public void run() { call0(a, "openInExternalBrowser"); } }),
        }, 4);
        // 页 2：页面操作与实用工具（不再重复放历史/下载）
        View p2 = quickPage(a, new View[]{
                quickItem(a, "★", "我的收藏", new Runnable() { @Override public void run() { call0(a, "showFavoritesDialog"); } }),
                quickItem(a, "▣", "标签管理", new Runnable() { @Override public void run() { call0(a, "showTabManager"); } }),
                quickItem(a, "⟳", "刷新页面", new Runnable() { @Override public void run() { call0(a, "onNavRefreshClick"); } }),
                quickItem(a, "⌂", "回主页", new Runnable() { @Override public void run() { call0(a, "onNavHomeClick"); } }),
                quickItem(a, "调", "主题设置", new Runnable() { @Override public void run() { showMenuSettingsDialog(a); } }),
                quickItem(a, "▤", "精简模式", new Runnable() { @Override public void run() { SilongPlus.openCompactDialog(a); } }),
                quickItem(a, "译", "翻译", new Runnable() { @Override public void run() { showTranslateDialog(a); } }),
                quickItem(a, "具", "工具大全", new Runnable() { @Override public void run() { openInternalPage(a, "apps/tools/index.html"); } }),
        }, 4);
        // 页 3：常用独立入口（去掉与页 1 重复的超分辨率）
        View p3 = quickPage(a, new View[]{
                quickItem(a, "3D", "3D 工作台", new Runnable() { @Override public void run() { openInternalPage(a, "apps/3d/index.html"); } }),
                quickItem(a, "图", "图像工坊", new Runnable() { @Override public void run() { openInternalPage(a, "apps/imagepro/index.html"); } }),
                quickItem(a, "音", "音律", new Runnable() { @Override public void run() { openInternalPage(a, "apps/music/index.html"); } }),
                quickItem(a, "影", "影视乐园", new Runnable() { @Override public void run() { openInternalPage(a, "apps/video/index.html"); } }),
                quickItem(a, "盘", "网盘聚合", new Runnable() { @Override public void run() { openInternalPage(a, "apps/cloud/index.html"); } }),
                quickItem(a, "传", "文件互传", new Runnable() { @Override public void run() { openInternalPage(a, "apps/lan/index.html"); } }),
                quickItem(a, "书", "小说书架", new Runnable() { @Override public void run() { openInternalPage(a, "apps/books/index.html"); } }),
                quickItem(a, "全", "全部功能", new Runnable() { @Override public void run() { openInternalPage(a, "apps/hub/index.html"); } }),
        }, 4);
        // 页 4：更多不同功能入口
        View p4 = quickPage(a, new View[]{
                quickItem(a, "游", "游戏乐园", new Runnable() { @Override public void run() { openInternalPage(a, "apps/games/index.html"); } }),
                quickItem(a, "远", "远程控制", new Runnable() { @Override public void run() { openInternalPage(a, "apps/remote/index.html"); } }),
                quickItem(a, "安", "安全中心", new Runnable() { @Override public void run() { openInternalPage(a, "apps/security/index.html"); } }),
                quickItem(a, "AI", "AI 对话", new Runnable() { @Override public void run() { openInternalPage(a, "apps/llm/index.html"); } }),
                quickItem(a, "2D", "2D 工坊", new Runnable() { @Override public void run() { openInternalPage(a, "apps/2d/index.html"); } }),
                quickItem(a, "L2D", "Live2D", new Runnable() { @Override public void run() { openInternalPage(a, "apps/live2d/index.html"); } }),
                quickItem(a, "讯", "资讯", new Runnable() { @Override public void run() { openInternalPage(a, "apps/news/index.html"); } }),
                quickItem(a, "故", "故事创作", new Runnable() { @Override public void run() { openInternalPage(a, "apps/story/index.html"); } }),
        }, 4);

        final SwipePager host = new SwipePager(a);
        final View[] pages = new View[]{p1, p2, p3, p4};
        host.setPages(pages);
        root.addView(host, new LinearLayout.LayoutParams(-1, -2));

        final int[] cur = new int[]{0};
        final LinearLayout dots = new LinearLayout(a);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = dp(a, 4); dlp.bottomMargin = dp(a, 2);
        root.addView(dots, dlp);
        final Runnable[] refreshDots = new Runnable[1];
        refreshDots[0] = new Runnable() {
            @Override public void run() {
                dots.removeAllViews();
                for (int i = 0; i < pages.length; i++) {
                    final int idx = i;
                    TextView dot = new TextView(a);
                    dot.setText(i == cur[0] ? "●" : "○");
                    dot.setTextColor(i == cur[0] ? UiGlass.textAccent() : UiGlass.textSecondary());
                    dot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                    dot.setPadding(dp(a, 6), 0, dp(a, 6), 0);
                    dot.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { host.goTo(idx, true); } });
                    dots.addView(dot);
                }
                TextView hint = new TextView(a);
                hint.setText("  " + (cur[0] + 1) + "/" + pages.length);
                hint.setTextColor(UiGlass.textSecondary());
                hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                dots.addView(hint);
            }
        };
        refreshDots[0].run();
        host.setOnPageChanged(new SwipePager.OnPageChanged() {
            @Override public void onPageChanged(int index) {
                // 首尾循环：1↔4 无缝切换；水平跟手滑动 + 回弹吸附动画
                cur[0] = index;
                refreshDots[0].run();
            }
        });
        root.addView(flatDivider(a));
        LinearLayout row3 = new LinearLayout(a);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams r3lp = new LinearLayout.LayoutParams(-1, -2);
        r3lp.topMargin = dp(a, 0);
        root.addView(row3, r3lp);
        row3.addView(arrowButton(a, "↑  分享", false, new Runnable() {
            @Override public void run() { dismissQuick(a); showShareChoiceDialog(a); }
        }));
        row3.addView(arrowButton(a, "⟳  刷新", true, new Runnable() {
            @Override public void run() { call0(a, "onNavRefreshClick"); }
        }));
        row3.addView(arrowButton(a, "×  拉黑", false, new Runnable() {
            @Override public void run() { dismissQuick(a); call0(a, "blockCurrentWebsite"); }
        }));
        return root;
    }

    private static View flatDivider(Activity a) {
        View v = new View(a);
        v.setBackgroundColor(0x33FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1)));
        lp.topMargin = dp(a, 2);
        lp.bottomMargin = dp(a, 2);
        v.setLayoutParams(lp);
        return v;
    }

    /** 11.3.4：把上拉菜单贴在底部导航栏上边界，不覆盖导航栏。 */
    private static void positionQuickPanel(final Activity a, final View panel) {
        if (a == null || panel == null) return;
        try {
            Object rootObj = getField(a, "rootLayout");
            Object navObj = getField(a, "navBar");
            View nav = navObj instanceof View ? (View) navObj : null;
            if (!(rootObj instanceof FrameLayout) || nav == null || nav.getParent() != rootObj) return;
            FrameLayout root = (FrameLayout) rootObj;
            int side = dp(a, 12);
            int bottomMargin = 0;
            if (nav.getLayoutParams() instanceof FrameLayout.LayoutParams) {
                bottomMargin = ((FrameLayout.LayoutParams) nav.getLayoutParams()).bottomMargin;
            }
            final int navH = nav.getHeight();
            int reserve = navH > 0 ? navH : dp(a, 64);
            FrameLayout.LayoutParams lp;
            if (panel.getParent() != root) {
                if (panel.getParent() instanceof ViewGroup) {
                    try { ((ViewGroup) panel.getParent()).removeView(panel); } catch (Throwable ignore) {}
                }
                lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
                root.addView(panel, lp);
            } else {
                lp = panel.getLayoutParams() instanceof FrameLayout.LayoutParams ? (FrameLayout.LayoutParams) panel.getLayoutParams()
                        : new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
            }
            lp.gravity = Gravity.BOTTOM;
            lp.leftMargin = side;
            lp.rightMargin = side;
            lp.bottomMargin = Math.max(0, bottomMargin + reserve);
            panel.setLayoutParams(lp);
            if (navH <= 0) {
                nav.post(new Runnable() {
                    @Override public void run() { if (panel.getVisibility() == View.VISIBLE) positionQuickPanel(a, panel); }
                });
            }
        } catch (Throwable ignore) {}
    }

    /** 上拉快捷菜单：贴在底部导航栏分割线上方拼接，不覆盖底栏；再次点击菜单键收起。 */
    public static void toggleQuickMenu(final Activity a) {
        Object rootObj = getField(a, "rootLayout");
        Object navObj = getField(a, "navBar");
        View nav = navObj instanceof View ? (View) navObj : null;
        boolean useOverlay = (rootObj instanceof FrameLayout) && nav != null && nav.getParent() == rootObj;
        Object hostObj = useOverlay ? rootObj : getField(a, "mAppContentLayout");
        if (!(hostObj instanceof ViewGroup)) return;
        ViewGroup host = (ViewGroup) hostObj;
        View panel = QUICK_PANELS.get(a);
        if (panel != null && panel.getParent() == host && panel.getVisibility() == View.VISIBLE) {
            panel.setVisibility(View.GONE);
            try { UiGlass.onPanelHidden(a, panel); } catch (Throwable ignore) {}
            try { NavAutoHide.setQuickPanelOpen(a, false); } catch (Throwable ignore) {}
            return;
        }
        if (panel != null && panel.getParent() instanceof ViewGroup && panel.getParent() != host) {
            try { ((ViewGroup) panel.getParent()).removeView(panel); } catch (Throwable ignore) {}
            panel = null;
        }
        if (panel == null) {
            panel = buildQuickPanel(a);
            QUICK_PANELS.put(a, panel);
        }
        if (useOverlay) {
            if (panel.getParent() != host) {
                FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
                ((FrameLayout) host).addView(panel, flp);
            }
            panel.setVisibility(View.VISIBLE);
            positionQuickPanel(a, panel);
            try { NavAutoHide.setQuickPanelOpen(a, true); } catch (Throwable ignore) {}
            try { UiGlass.onPanelShown(a, panel); } catch (Throwable ignore) {}
            try { UiGlass.capturePanelBackdrop(a, panel); } catch (Throwable ignore) {}
            try { UiGlass.extractFromCurrentTab(a); } catch (Throwable ignore) {}
        } else {
            if (panel.getParent() != host) {
                int idx = host.getChildCount();
                if (navObj instanceof View && ((View) navObj).getParent() == host) {
                    idx = host.indexOfChild((View) navObj);
                }
                host.addView(panel, idx, new LinearLayout.LayoutParams(-1, -2));
            }
            panel.setVisibility(View.VISIBLE);
            try { NavAutoHide.setQuickPanelOpen(a, true); } catch (Throwable ignore) {}
            try { UiGlass.onPanelShown(a, panel); } catch (Throwable ignore) {}
            try { UiGlass.capturePanelBackdrop(a, panel); } catch (Throwable ignore) {}
            try { UiGlass.extractFromCurrentTab(a); } catch (Throwable ignore) {}
        }
    }

    private static void navigateCurrent(Activity a, int dir) {
        try {
            Object tab = getField(a, "currentTab");
            Object wv = getField(tab, "webView");
            if (!(wv instanceof WebView)) return;
            WebView web = (WebView) wv;
            if (dir < 0) { if (web.canGoBack()) web.goBack(); else Toast.makeText(a, "没有可返回的上一页", Toast.LENGTH_SHORT).show(); }
            else { if (web.canGoForward()) web.goForward(); else Toast.makeText(a, "没有可前进的下一页", Toast.LENGTH_SHORT).show(); }
        } catch (Throwable ignore) {}
    }

    private static void openTavern(Activity a) {
        try {
            Intent i = new Intent();
            i.setClassName(a, "silong.gay.TavernActivity");
            a.startActivity(i);
        } catch (Throwable t) { toast(a, "打开巳泷酒馆失败：" + String.valueOf(t.getMessage())); }
    }

    private static String currentPageUrl(Activity a) {
        String url = null;
        try {
            Object tab = getField(a, "currentTab");
            Object u = tab != null ? getField(tab, "url") : null;
            if (u instanceof String) url = (String) u;
            if ((url == null || url.trim().isEmpty()) && tab != null) {
                Object wv = getField(tab, "webView");
                if (wv instanceof WebView) url = ((WebView) wv).getUrl();
            }
        } catch (Throwable ignore) {}
        return url == null ? "" : url.trim();
    }

    private static void copyUrlToClipboard(Activity a, String url) {
        if (url == null || url.trim().isEmpty()) { toast(a, "没有有效页面地址"); return; }
        try {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("url", url));
            toast(a, "已复制当前链接");
        } catch (Throwable ignore) { toast(a, "复制失败"); }
    }

    private static void copyCurrentUrl(Activity a) {
        copyUrlToClipboard(a, currentPageUrl(a));
    }

    private static void shareUrlText(Activity a, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_SUBJECT, "分享网站");
            i.putExtra(Intent.EXTRA_TEXT, url);
            a.startActivity(Intent.createChooser(i, "分享网站"));
        } catch (Throwable t) { toast(a, "分享失败：" + t.getMessage()); }
    }

    /** 快捷菜单「分享网站」：弹窗二选一，仅分享（系统分享面板）/ 仅复制链接。 */
    /** 11.3.5：快捷菜单新增翻译功能——输入文字选目标语言后在当前 WebView 打开百度翻译。 */
    private static void showTranslateDialog(final Activity a) {
        try {
            final Dialog dlg = new Dialog(a);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(a, 18), dp(a, 16), dp(a, 16), dp(a, 14));
            GradientDrawable bgd = new GradientDrawable();
            bgd.setColor(COL_BG);
            bgd.setCornerRadius(dp(a, 18));
            bgd.setStroke(Math.max(1, dp(a, 1)), COL_BTN_STROKE);
            box.setBackground(bgd);

            TextView title = new TextView(a);
            title.setText("翻译");
            title.setTextColor(UiGlass.textPrimary());
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            box.addView(title);

            TextView sub = new TextView(a);
            sub.setText("输入或粘贴文字，选择目标语言后直接打开翻译");
            sub.setTextColor(UiGlass.textSecondary());
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            sub.setPadding(0, dp(a, 4), 0, dp(a, 10));
            box.addView(sub);

            final EditText input = new EditText(a);
            input.setHint("输入要翻译的文字…");
            input.setHintTextColor(UiGlass.textSecondary());
            input.setTextColor(UiGlass.textPrimary());
            input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            input.setGravity(Gravity.TOP | Gravity.START);
            input.setMinHeight(dp(a, 92));
            input.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10));
            GradientDrawable ibg = new GradientDrawable();
            ibg.setColor(COL_CARD);
            ibg.setCornerRadius(dp(a, 12));
            ibg.setStroke(Math.max(1, dp(a, 1)), COL_BTN_STROKE);
            input.setBackground(ibg);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
            box.addView(input, ilp);

            final String[][] langs = new String[][]{
                    {"译成中文", "auto2zh"}, {"译成英文", "zh2en"}, {"译成日文", "zh2jp"}, {"译成韩文", "zh2kor"}
            };
            final int[] sel = new int[]{0};
            LinearLayout langRow = new LinearLayout(a);
            langRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lrlp = new LinearLayout.LayoutParams(-1, -2);
            lrlp.topMargin = dp(a, 10);
            box.addView(langRow, lrlp);
            final Button[] langBtns = new Button[langs.length];
            for (int i = 0; i < langs.length; i++) {
                final int idx = i;
                Button b = new Button(a);
                b.setText(langs[i][0]);
                b.setAllCaps(false);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                b.setPadding(0, 0, 0, 0);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(a, 38), 1f);
                blp.rightMargin = i < langs.length - 1 ? dp(a, 6) : 0;
                langRow.addView(b, blp);
                langBtns[i] = b;
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        sel[0] = idx;
                        for (int k = 0; k < langBtns.length; k++) styleTranslateLang(langBtns[k], k == sel[0]);
                    }
                });
            }
            for (int i = 0; i < langBtns.length; i++) styleTranslateLang(langBtns[i], i == 0);

            Button go = new Button(a);
            go.setText("打开翻译");
            go.setAllCaps(false);
            go.setTextColor(UiGlass.textPrimary());
            go.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            go.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            GradientDrawable gbg = new GradientDrawable();
            gbg.setColor(0x66FFFFFF);
            gbg.setCornerRadius(dp(a, 12));
            gbg.setStroke(Math.max(1, dp(a, 1)), COL_BTN_STROKE);
            go.setBackground(gbg);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, dp(a, 46));
            glp.topMargin = dp(a, 12);
            box.addView(go, glp);

            Button cancel = new Button(a);
            cancel.setText("取消");
            cancel.setAllCaps(false);
            cancel.setTextColor(UiGlass.textSecondary());
            cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            cancel.setBackground(rippleFlat());
            LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(-1, dp(a, 40));
            xlp.topMargin = dp(a, 4);
            box.addView(cancel, xlp);

            go.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String txt = input.getText() == null ? "" : input.getText().toString().trim();
                    if (txt.length() == 0) { toast(a, "先输入要翻译的文字"); return; }
                    try { dlg.dismiss(); } catch (Throwable ignore) {}
                    try {
                        String enc = java.net.URLEncoder.encode(txt, "UTF-8");
                        String url = "https://fanyi.baidu.com/mtpe-individual/multimodal?query=" + enc + "&lang=" + langs[sel[0]][1];
                        openUrlInCurrentPage(a, url);
                    } catch (Throwable t) { toast(a, "打开翻译失败：" + t.getMessage()); }
                }
            });
            cancel.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { dlg.dismiss(); } catch (Throwable ignore) {} } });

            dlg.setContentView(box);
            Window w = dlg.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.88f);
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                w.setAttributes(lp);
            }
            dlg.show();
            try { styleVioletDialog(dlg); } catch (Throwable ignore) {}
        } catch (Throwable t) { toast(a, "打开翻译弹窗失败：" + t.getMessage()); }
    }

    private static void styleTranslateLang(Button b, boolean on) {
        if (b == null) return;
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(b.getContext(), 10));
        g.setColor(on ? UiGlass.surfaceColor(0x66FFFFFF) : UiGlass.surfaceColor(0x331F1F1F));
        g.setStroke(Math.max(1, dp(b.getContext(), 1)), on ? UiGlass.textAccent() : COL_BTN_STROKE);
        b.setBackground(g);
        b.setTextColor(on ? UiGlass.textPrimary() : UiGlass.textSecondary());
    }

    private static void openUrlInCurrentPage(final Activity a, final String url) {
        try {
            Object tab = getField(a, "currentTab");
            Object wv = tab != null ? getField(tab, "webView") : null;
            if (wv instanceof WebView) {
                ((WebView) wv).loadUrl(url);
                return;
            }
        } catch (Throwable ignore) {}
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable t) { toast(a, "没有可用的浏览器打开链接"); }
    }

    private static void showShareChoiceDialog(final Activity a) {
        final String url = currentPageUrl(a);
        if (url.isEmpty()) { toast(a, "没有有效页面地址"); return; }
        try {
            final Dialog dlg = new Dialog(a);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(a, 18), dp(a, 16), dp(a, 16), dp(a, 14));
            GradientDrawable bgd = new GradientDrawable();
            bgd.setColor(COL_BG);
            bgd.setCornerRadius(dp(a, 18));
            bgd.setStroke(Math.max(1, dp(a, 1)), COL_BTN_STROKE);
            box.setBackground(bgd);

            TextView title = new TextView(a);
            title.setText("分享网站");
            title.setTextColor(UiGlass.textPrimary());
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            box.addView(title);

            TextView sub = new TextView(a);
            sub.setText(url);
            sub.setTextColor(UiGlass.textSecondary());
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            sub.setPadding(0, dp(a, 6), 0, dp(a, 14));
            box.addView(sub);

            Button share = new Button(a);
            share.setText("仅分享");
            share.setAllCaps(false);
            share.setTextColor(UiGlass.textPrimary());
            share.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            share.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            GradientDrawable sbg = new GradientDrawable();
            sbg.setColor(0x66FFFFFF);
            sbg.setCornerRadius(dp(a, 12));
            sbg.setStroke(Math.max(1, dp(a, 1)), COL_BTN_STROKE);
            share.setBackground(sbg);
            share.setTextColor(UiGlass.textPrimary());
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(a, 46));
            box.addView(share, slp);

            Button copy = new Button(a);
            copy.setText("仅复制链接");
            copy.setAllCaps(false);
            copy.setTextColor(UiGlass.textPrimary());
            copy.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            GradientDrawable cbg = new GradientDrawable();
            cbg.setColor(COL_CARD);
            cbg.setCornerRadius(dp(a, 12));
            cbg.setStroke(Math.max(1, dp(a, 1)), COL_BTN_STROKE);
            copy.setBackground(cbg);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, dp(a, 44));
            clp.topMargin = dp(a, 9);
            box.addView(copy, clp);

            Button cancel = new Button(a);
            cancel.setText("取消");
            cancel.setAllCaps(false);
            cancel.setTextColor(UiGlass.textSecondary());
            cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            cancel.setBackground(rippleFlat());
            LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(-1, dp(a, 40));
            xlp.topMargin = dp(a, 4);
            box.addView(cancel, xlp);

            share.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try { dlg.dismiss(); } catch (Throwable ignore) {}
                    shareUrlText(a, url);
                }
            });
            copy.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try { dlg.dismiss(); } catch (Throwable ignore) {}
                    copyUrlToClipboard(a, url);
                }
            });
            cancel.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { dlg.dismiss(); } catch (Throwable ignore) {} } });
            dlg.setContentView(box);
            Window w = dlg.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.88f);
                lp.height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
                w.setAttributes(lp);
            }
            dlg.show();
            try { styleVioletDialog(dlg); } catch (Throwable ignore) {}
        } catch (Throwable t) { toast(a, "打开分享弹窗失败：" + t.getMessage()); }
    }

    // ------------------------------------------------------------------ 通用视图查找 / 文本处理

    private static void collectTextViews(View v, List<View> out) {
        if (v == null) return;
        if (v instanceof TextView) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectTextViews(g.getChildAt(i), out);
        }
    }

    private static String textOf(View v) {
        return v instanceof TextView ? String.valueOf(((TextView) v).getText() == null ? "" : ((TextView) v).getText()).trim() : "";
    }

    private static View findByText(Dialog d, String exact) {
        if (d == null || d.getWindow() == null) return null;
        List<View> all = new ArrayList<View>();
        collectTextViews(d.getWindow().getDecorView(), all);
        for (View v : all) if (exact.equals(textOf(v))) return v;
        return null;
    }

    private static View findByPrefix(Dialog d, String prefix) {
        if (d == null || d.getWindow() == null) return null;
        List<View> all = new ArrayList<View>();
        collectTextViews(d.getWindow().getDecorView(), all);
        for (View v : all) if (textOf(v).startsWith(prefix)) return v;
        return null;
    }

    private static void removeView(View v) {
        if (v == null || v.getParent() == null) return;
        try { ((ViewGroup) v.getParent()).removeView(v); } catch (Throwable ignore) {}
    }

    /** 删除包含某段文字的整张卡片 / 整个分区（向上找到滚动容器内的直接子节点）。 */
    private static void removeSectionCard(View textView) {
        if (textView == null) return;
        View cur = textView;
        for (int i = 0; i < 10 && cur.getParent() instanceof ViewGroup; i++) {
            ViewGroup p = (ViewGroup) cur.getParent();
            if (p instanceof ScrollView || p.getParent() instanceof ScrollView) {
                p.removeView(cur);
                return;
            }
            cur = p;
        }
        removeView(cur);
    }

    // ------------------------------------------------------------------ 设置 / 工具面板 / 标签页

    private static void reflowButtons(Activity a, ViewGroup row, int heightDp) {
        if (row == null) return;
        List<View> vis = new ArrayList<View>();
        for (int i = 0; i < row.getChildCount(); i++) {
            View ch = row.getChildAt(i);
            if (ch.getVisibility() == View.VISIBLE) vis.add(ch);
        }
        if (vis.isEmpty()) return;
        if (row instanceof LinearLayout) ((LinearLayout) row).setWeightSum(vis.size());
        for (View ch : vis) {
            if (ch instanceof Button) {
                styleEntryButton(a, (Button) ch);
            }
            if (ch instanceof TextView) {
                TextView tv = (TextView) ch;
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                tv.setSingleLine(true);
                tv.setEllipsize(TextUtils.TruncateAt.END);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(a, heightDp), 1f);
            lp.setMargins(dp(a, 2), 0, dp(a, 2), 0);
            ch.setLayoutParams(lp);
        }
    }

    private static void setupAiButlerRow(final Activity a, final Dialog d) {
        removeView(findByText(d, "AI 核心区"));
        removeView(findByText(d, "爬取资源"));
        removeView(findByText(d, "DSH-GO"));
        removeView(findByText(d, "DSH-GO · AI 与插件"));
        View oldChat = findByText(d, "ChatLLM");
        if (oldChat != null) removeView(oldChat);
        View reading = findByText(d, "阅读模式");
        if (reading == null) reading = findByText(d, "阅读模式 · 去广告");
        if (reading == null) reading = findByText(d, "精简模式");
        if (reading == null || !(reading.getParent() instanceof LinearLayout)) return;
        if (reading instanceof TextView) ((TextView) reading).setText("精简模式");
        reading.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { d.dismiss(); } catch (Throwable ignore) {}
                SilongPlus.openCompactDialog(a);
            }
        });
        LinearLayout row = (LinearLayout) reading.getParent();
        View existing = null;
        for (int i = 0; i < row.getChildCount(); i++) {
            View ch = row.getChildAt(i);
            String tx = textOf(ch);
            if ("巳泷酒馆".equals(tx) || "巳泷酒馆".equals(tx) || "巳泷酒馆".equals(tx)) { existing = ch; break; }
        }
        View.OnClickListener openListener = new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { d.dismiss(); } catch (Throwable ignore) {}
                openTavern(a);
            }
        };
        if (existing == null) {
            Button b = new Button(a);
            b.setAllCaps(false);
            b.setText("巳泷酒馆");
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            b.setTextColor(UiGlass.textPrimary());
            b.setPadding(0, 0, 0, 0);
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setSingleLine(true);
            b.setEllipsize(TextUtils.TruncateAt.END);
            b.setOnClickListener(openListener);
            styleEntryButton(a, b);
            row.addView(b);
        } else {
            if (existing instanceof TextView) ((TextView) existing).setText("巳泷酒馆");
            existing.setOnClickListener(openListener);
            existing.setVisibility(View.VISIBLE);
            if (existing instanceof Button) styleEntryButton(a, (Button) existing);
        }
        reflowButtons(a, row, 42);

        // 常用入口第二行：完整版 / 轻量版（替代旧的智能/原生模式切换）
        View mode = findByText(d, "模式切换");
        if (mode == null) mode = findByText(d, "完整版 / 轻量版");
        if (mode != null) {
            if (mode instanceof TextView) ((TextView) mode).setText("完整版 / 轻量版");
            mode.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try { d.dismiss(); } catch (Throwable ignore) {}
                    try { SilongEdition.showEditionDialog(a); } catch (Throwable t) { toast(a, "打开版本设置失败：" + t.getMessage()); }
                }
            });
            if (mode.getParent() instanceof LinearLayout) reflowButtons(a, (LinearLayout) mode.getParent(), 42);
        }
        // 原 AI 核心区 / ChatLLM 所在行只剩桌宠时铺满整行
        View desk = findByText(d, "桌宠");
        if (desk != null && desk.getParent() instanceof LinearLayout) {
            LinearLayout row2 = (LinearLayout) desk.getParent();
            int visible = 0;
            for (int i = 0; i < row2.getChildCount(); i++) if (row2.getChildAt(i).getVisibility() == View.VISIBLE) visible++;
            if (visible == 1) {
                row2.setWeightSum(1f);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(a, 42));
                dlp.setMargins(0, 0, 0, 0);
                desk.setLayoutParams(dlp);
            }
        }
    }

    private static void scrubDialogText(Dialog d, boolean settings) {
        if (d == null || d.getWindow() == null) return;
        List<View> all = new ArrayList<View>();
        collectTextViews(d.getWindow().getDecorView(), all);
        for (View v : all) {
            String s = textOf(v);
            if (s.length() < 18) continue;
            boolean changed = false;
            String ns = s;
            if (ns.contains("DSH-GO")) { ns = ns.replace("DSH-GO · AI 与插件", "巳泷酒馆").replace("DSH-GO：", "巳泷酒馆：").replace("DSH-GO 智能界面", "巳泷酒馆（HakuTavern）").replace("DSH-GO", "巳泷酒馆"); changed = true; }
            if (ns.contains("ChatLLM")) { ns = ns.replace("ChatLLM", "巳泷酒馆"); changed = true; }
            if (settings) {
                if (ns.contains("下载管理器、爬取网页资源")) { ns = ns.replace("下载管理器、爬取网页资源", "下载管理器、网页嗅探下载开关"); changed = true; }
                if (ns.contains("爬取：自动提取页面中的图片/视频/音频等资源，支持翻页查看。")) {
                    ns = ns.replace("爬取：自动提取页面中的图片/视频/音频等资源，支持翻页查看。", "嗅探下载：由底部「菜单」上拉抽屉第二行的总开关控制，检测到视频/图片后显示下载按钮，支持多线程分段下载。");
                    changed = true;
                }
                if (ns.contains("浏览记录、收藏与标签页已整合到底部导航的「标签页」面板")) {
                    ns = ns.replace("浏览记录、收藏与标签页已整合到底部导航的「标签页」面板：点击标签按钮后，在顶部切换到「历史浏览」或「收藏」页签即可查看、打开或删除。", "收藏已移至底部导航「收藏」按钮，浏览历史在底部「菜单」上拉抽屉；「标签页」面板只保留标签页管理。");
                    changed = true;
                }
                if (ns.contains("已移至「标签页」面板")) { ns = ns.replace("已移至「标签页」面板", "已移至底部「菜单」上拉抽屉"); changed = true; }
                if (ns.contains("「下载管理」顶部")) { ns = ns.replace("「下载管理」顶部", "底部「菜单」上拉抽屉第二行"); changed = true; }
                if (ns.contains("下载管理顶部")) { ns = ns.replace("下载管理顶部", "底部「菜单」上拉抽屉第二行"); changed = true; }
            }
            if (changed && v instanceof TextView) ((TextView) v).setText(ns);
        }
    }

    /** 设置弹窗：移除 AI 核心区 / DSH-GO，巳泷酒馆放阅读模式旁；清理过期收藏记录区块；统一紫罗兰配色。 */
    public static void afterSettingsDialog(Activity a, Dialog d) {
        if (d == null) return;
        try {
            setupAiButlerRow(a, d);
            rebuildCommonEntries(a, d);
            View hist = findByText(d, "浏览记录与收藏");
            if (hist != null) removeSectionCard(hist);
            List<View> all = new ArrayList<View>();
            if (d.getWindow() != null) collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                String s = textOf(v);
                if ("下载与爬取".equals(s) && v instanceof TextView) ((TextView) v).setText("下载与嗅探");
                if (s.startsWith("爬取：") && v instanceof TextView) ((TextView) v).setText("嗅探下载：网页检测到视频/图片时显示下载按钮，开关在底部「菜单」上拉抽屉第二行，支持多线程下载。");
                if (s.startsWith("下载管理：巳泷极速下载 2.0") && v instanceof TextView) ((TextView) v).setText("下载管理：巳泷极速下载 3.0（多线程分段 + 断点续传 + HLS 分片并发 + 多源解析）。\n嗅探下载：由底部「菜单」上拉抽屉第二行的总开关控制，网页检测到视频/图片即显示下载按钮。");
            }
            scrubDialogText(d, true);
            updateSettingsCopy(d);
            styleVioletDialog(d);
            styleSettingsSections(a, d);
            simplifySettingsText(a, d);
            try { SilongUpdateHelper.injectSettingsPanel(a, d); } catch (Throwable ignore) {}
            try { rebuildSettingsHierarchy(a, d); } catch (Throwable ignore) {}
            try { applyGlassSettings(a, d); } catch (Throwable ignore) {}
        } catch (Throwable ignore) {}
    }

    /** 11.3.9：所有弹窗统一为 5% 可调不透明度 + 毛玻璃（Android 12+ 窗口模糊），去紫并保留浅灰文字。 */
    private static void applyGlassSettings(Activity a, Dialog d) {
        if (a == null || d == null || d.getWindow() == null) return;
        try {
            UiGlass.init(a);
            Window w = d.getWindow();
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            View decor = w.getDecorView();
            View content = decor.findViewById(android.R.id.content);
            if (content != null) {
                content.setBackgroundColor(Color.TRANSPARENT);
                if (content instanceof ViewGroup) {
                    ViewGroup cg = (ViewGroup) content;
                    for (int i = 0; i < cg.getChildCount(); i++) {
                        View ch = cg.getChildAt(i);
                        if (ch instanceof ViewGroup) ch.setBackground(UiGlass.dialogDrawable(a, 22f));
                    }
                }
            }
            int ppId = a.getResources().getIdentifier("parentPanel", "id", "android");
            View pp = ppId != 0 ? decor.findViewById(ppId) : null;
            if (pp != null) pp.setBackground(UiGlass.dialogDrawable(a, 22f));
            neutralizeSettingsTree(decor);
            UiGlass.applyTreeSurfaces(decor);
            UiGlass.applyWindowBlur(d);
        } catch (Throwable ignore) {}
    }

    private static boolean isPurpleTint(int col) {
        int r = Color.red(col), g = Color.green(col), b = Color.blue(col);
        return b > g + 5 && r >= g - 4 && b >= r - 4;
    }

    private static int glassifyColor(int col) {
        int al = Color.alpha(col);
        int r = Color.red(col), g = Color.green(col), b = Color.blue(col);
        int avg = (r + g + b) / 3;
        if (avg < 80) return Color.argb(Math.min(al, 0x66), 0x1F, 0x1F, 0x1F);
        if (avg < 170) return Color.argb(Math.min(al, 0x66), 0x3A, 0x3A, 0x3A);
        return Color.argb(al, 0xEC, 0xEC, 0xEC);
    }

    private static void neutralizeSettingsTree(View v) {
        if (v == null) return;
        try {
            try {
                android.graphics.drawable.Drawable bgd = v.getBackground();
                if (bgd instanceof GradientDrawable) {
                    GradientDrawable gd = (GradientDrawable) bgd.mutate();
                    int[] gcols = null;
                    try { gcols = gd.getColors(); } catch (Throwable ignore) {}
                    if (gcols != null) {
                        boolean ch = false;
                        for (int i = 0; i < gcols.length; i++) {
                            if (isPurpleTint(gcols[i])) { gcols[i] = glassifyColor(gcols[i]); ch = true; }
                        }
                        if (ch) { try { gd.setColors(gcols); } catch (Throwable ignore) {} }
                    } else {
                        ColorStateList csl = null;
                        try { csl = gd.getColor(); } catch (Throwable ignore) {}
                        if (csl != null && isPurpleTint(csl.getDefaultColor())) {
                            gd.setColor(glassifyColor(csl.getDefaultColor()));
                        }
                    }
                    try { gd.setStroke(Math.max(1, dp(v.getContext(), 1)), GLASS_EDGE); } catch (Throwable ignore) {}
                } else if (bgd instanceof ColorDrawable) {
                    int cc = ((ColorDrawable) bgd).getColor();
                    if (isPurpleTint(cc)) v.setBackgroundColor(glassifyColor(cc));
                } else if (bgd instanceof RippleDrawable) {
                    try {
                        Drawable layer = ((RippleDrawable) bgd).getDrawable(0);
                        if (layer instanceof GradientDrawable) {
                            GradientDrawable gd = (GradientDrawable) layer.mutate();
                            int[] gcols = null;
                            try { gcols = gd.getColors(); } catch (Throwable ignore) {}
                            if (gcols != null) {
                                boolean ch = false;
                                for (int i = 0; i < gcols.length; i++) if (isPurpleTint(gcols[i])) { gcols[i] = glassifyColor(gcols[i]); ch = true; }
                                if (ch) { try { gd.setColors(gcols); } catch (Throwable ignore) {} }
                            } else {
                                ColorStateList csl = null;
                                try { csl = gd.getColor(); } catch (Throwable ignore) {}
                                if (csl != null && isPurpleTint(csl.getDefaultColor())) gd.setColor(glassifyColor(csl.getDefaultColor()));
                            }
                            try { gd.setStroke(Math.max(1, dp(v.getContext(), 1)), GLASS_EDGE); } catch (Throwable ignore) {}
                            v.invalidate();
                        }
                    } catch (Throwable ignore) {}
                }
            } catch (Throwable ignore) {}
            if (v instanceof TextView) {
                TextView tv = (TextView) v;
                int col = tv.getCurrentTextColor();
                if (isPurpleTint(col)) {
                    int lum = (Color.red(col) * 30 + Color.green(col) * 59 + Color.blue(col) * 11) / 100;
                    int nc = lum >= 120 ? UiGlass.textPrimary() : UiGlass.textSecondary();
                    tv.setTextColor(Color.argb(Color.alpha(col), Color.red(nc), Color.green(nc), Color.blue(nc)));
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) v;
                for (int i = 0; i < vg.getChildCount(); i++) neutralizeSettingsTree(vg.getChildAt(i));
            }
        } catch (Throwable ignore) {}
    }

    /** 工具与设置弹窗：移除重复入口，巳泷酒馆并入阅读模式旁，统一紫罗兰配色。 */
    public static void afterToolPanel(Activity a, Dialog d) {
        if (d == null) return;
        try {
            setupAiButlerRow(a, d);
            scrubDialogText(d, false);
            List<View> all = new ArrayList<View>();
            if (d.getWindow() != null) collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                String s = textOf(v);
                if (s.startsWith("嗅探总开关已移至") && v instanceof TextView) {
                    ((TextView) v).setText("嗅探下载总开关位于底部「菜单」上拉抽屉第二行，默认关闭；打开后才会读取当前页面加载的图片/视频并显示下载按钮，支持多线程下载。关闭时完全停止嗅探与附着下载按钮。");
                }
                if (s.startsWith("嗅探总开关：") && v instanceof TextView) {
                    boolean on = isOverlayOn(a);
                    ((TextView) v).setText("嗅探下载开关：" + (on ? "已开启" : "已关闭") + "（在底部「菜单」上拉抽屉第二行切换）");
                }
            }
            styleVioletDialog(d);
            simplifySettingsText(a, d);
            try { SilongUpdateHelper.injectSettingsPanel(a, d); } catch (Throwable ignore) {}
        } catch (Throwable ignore) {}
    }

    private static Button findButtonByPrefix(Dialog d, String prefix) {
        try {
            List<View> all = new ArrayList<View>();
            if (d.getWindow() != null) collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                if (v instanceof Button && textOf(v).startsWith(prefix)) return (Button) v;
            }
        } catch (Throwable ignore) {}
        return null;
    }

    /** 标签页管理：移除整个“标签页/历史浏览/收藏”分段栏与嗅探块，后台播放/小窗模式上移。 */
    public static void afterTabManager(Activity a, Dialog d) {
        if (d == null) return;
        try {
            List<View> all = new ArrayList<View>();
            if (d.getWindow() != null) collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                String s = textOf(v);
                if ("标签与记录".equals(s) && v instanceof TextView) ((TextView) v).setText("标签页");
            }
            Button tabBtn = findButtonByPrefix(d, "标签页");
            if (tabBtn != null && tabBtn.getParent() instanceof LinearLayout) {
                LinearLayout segRow = (LinearLayout) tabBtn.getParent();
                // 原始分段栏包含“历史浏览 / 收藏”按钮，整条移除
                boolean hasHistoryOrFav = false;
                for (int i = 0; i < segRow.getChildCount(); i++) {
                    String st = textOf(segRow.getChildAt(i));
                    if (st.startsWith("历史浏览") || st.startsWith("收藏")) { hasHistoryOrFav = true; break; }
                }
                if (hasHistoryOrFav) {
                    ViewGroup outer = segRow.getParent() instanceof ViewGroup ? (ViewGroup) segRow.getParent() : null;
                    removeView(segRow);
                    if (outer != null) {
                        // 如果外层卡片只剩空壳，一并移除
                        boolean empty = true;
                        for (int i = 0; i < outer.getChildCount(); i++) {
                            View ch = outer.getChildAt(i);
                            if (ch.getVisibility() == View.VISIBLE && !textOf(ch).trim().isEmpty()) { empty = false; break; }
                        }
                        if (empty) removeView(outer);
                    }
                }
            }
            View sniff = findByPrefix(d, "嗅探总开关");
            if (sniff != null) removeSectionCard(sniff);
            styleVioletDialog(d);
            styleTabManager(a, d);
            refreshTabManagerPreviews(a, d);
            final View decorFinal = d.getWindow() != null ? d.getWindow().getDecorView() : null;
            if (decorFinal != null) {
                decorFinal.postDelayed(new Runnable() {
                    @Override public void run() {
                        try { refreshTabManagerPreviews(a, d); } catch (Throwable ignore) {}
                    }
                }, 450);
            }
        } catch (Throwable ignore) {}
    }

    private static void toast(Activity a, String s) {
        try { Toast.makeText(a, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
    }

    private static boolean isOverlayOn(Context c) {
        try {
            Class<?> cl = Class.forName("silong.gay.MediaDownloadHelper");
            Method m = cl.getMethod("isOverlayEnabled", Context.class);
            return Boolean.TRUE.equals(m.invoke(null, c));
        } catch (Throwable ignore) { return false; }
    }

    private static void setOverlayOn(Context c, boolean on) {
        try {
            Class<?> cl = Class.forName("silong.gay.MediaDownloadHelper");
            Method m = cl.getMethod("setOverlayEnabled", Context.class, boolean.class);
            m.invoke(null, c, on);
        } catch (Throwable ignore) {}
    }

    /** 下载管理器不再注入嗅探开关（已移到菜单第二行），仅统一弹窗配色与文案。 */
    public static void afterDownloadDialog(final Activity a, final Dialog d) {
        if (d == null) return;
        try {
            scrubDialogText(d, false);
            styleVioletDialog(d);
        } catch (Throwable ignore) {}
    }

    // ------------------------------------------------------------------ 原生弹窗全局紫罗兰配色

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private static int mapBgColor(int col) {
        int a = Color.alpha(col);
        if (a == 0) return col;
        int r = Color.red(col), g = Color.green(col), b = Color.blue(col);
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (col == 0xFF2F3348) return withAlpha(COL_BTN, a);
        if (col == 0xFF26272A) return withAlpha(0xFF2A2148, a);
        if (r > 210 && g > 210 && b > 210 && max - min < 26) return withAlpha(COL_BG, a);
        // 旧蓝色强调色（#6f8fff / #a9bcff 等）→ 紫罗兰
        if (b > 150 && g > r + 8 && b > g + 15) {
            if (r >= 140) return withAlpha(UiGlass.textIcon(), a);
            return withAlpha(UiGlass.textAccent(), a);
        }
        if (max - min <= 10) return col;
        return col;
    }

    private static int mapTextColor(int col) {
        int a = Color.alpha(col);
        if (a < 40) return col;
        int r = Color.red(col), g = Color.green(col), b = Color.blue(col);
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (max - min <= 20 && b >= g - 8) {
            int avg = (r + g + b) / 3;
            if (avg >= 190) return withAlpha(UiGlass.textPrimary(), a);
            if (avg >= 105) return withAlpha(UiGlass.textSecondary(), a);
            return withAlpha(UiGlass.textPrimary(), a);
        }
        if (b > 150 && g > r + 8 && b > g + 12) return withAlpha(UiGlass.textIcon(), a);
        return col;
    }

    private static void recolorGradient(GradientDrawable g, Context c) {
        boolean hadColor = false;
        try {
            int[] colors = null;
            try { colors = g.getColors(); } catch (Throwable ignore) {}
            if (colors != null && colors.length > 0) {
                int[] nc = new int[colors.length];
                for (int i = 0; i < colors.length; i++) {
                    nc[i] = mapBgColor(colors[i]);
                    if (nc[i] != colors[i]) hadColor = true;
                }
                if (hadColor) {
                    try { g.setColors(nc); } catch (Throwable ignore) {}
                }
                hadColor = true;
            } else {
                int col = 0;
                try {
                    ColorStateList csl = g.getColor();
                    if (csl != null) col = csl.getDefaultColor();
                } catch (Throwable ignore) {}
                if (col != 0) {
                    int m = mapBgColor(col);
                    if (m != col) { try { g.setColor(m); } catch (Throwable ignore) {} }
                    hadColor = true;
                }
            }
            if (hadColor) {
                // 10.3.0：所有圆角卡片 / 按钮统一加粗描边，避免糊成一整块
                try { g.setStroke(dp(c, 1.2f), COL_BTN_STROKE); } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
    }

    private static void recolorTree(View v, Context c) {
        if (v == null) return;
        try {
            Drawable d = v.getBackground();
            if (d instanceof GradientDrawable) {
                recolorGradient((GradientDrawable) d.mutate(), c);
                v.invalidate();
            } else if (d instanceof ColorDrawable) {
                int col = ((ColorDrawable) d).getColor();
                int m = mapBgColor(col);
                if (m != col) v.setBackgroundColor(m);
            } else if (d instanceof RippleDrawable) {
                try {
                    Drawable layer = ((RippleDrawable) d).getDrawable(0);
                    if (layer instanceof GradientDrawable) {
                        recolorGradient((GradientDrawable) layer.mutate(), c);
                        v.invalidate();
                    }
                } catch (Throwable ignore) {}
            }
            if (v instanceof TextView) {
                TextView tv = (TextView) v;
                int col = tv.getCurrentTextColor();
                int m = mapTextColor(col);
                if (m != col) tv.setTextColor(m);
                if (v instanceof EditText) {
                    tv.setTextColor(UiGlass.textPrimary());
                    ((EditText) v).setHintTextColor(UiGlass.textSecondary());
                    try { ((EditText) v).setHighlightColor(0x55FFFFFF); } catch (Throwable ignore) {}
                }
                if (v instanceof CheckedTextView) {
                    try { ((CheckedTextView) v).setCheckMarkTintList(ColorStateList.valueOf(UiGlass.textIcon())); } catch (Throwable ignore) {}
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) recolorTree(g.getChildAt(i), c);
            }
        } catch (Throwable ignore) {}
    }

    private static void scrubAnyDialog(Dialog d) {
        if (d == null || d.getWindow() == null) return;
        try {
            List<View> all = new ArrayList<View>();
            collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                if (!(v instanceof TextView)) continue;
                String s = textOf(v);
                if (s.isEmpty()) continue;
                String ns = s;
                ns = ns.replace("智能模式（DSH-GO 智能界面）", "智能模式（巳泷酒馆）");
                ns = ns.replace("原生模式（经典界面）", "原生模式（资源库界面）");
                ns = ns.replace("智能模式：DSH-GO 智能界面（问 AI 找资源、装插件、做项目）。", "智能模式：打开后进入 巳泷酒馆（HakuTavern 聊天 / 找资源 / 插件）。");
                ns = ns.replace("原生模式：经典资源库界面（浏览器 / 设置 / AI 聊天）。", "原生模式：打开即进入巳泷资源库（浏览器 / 设置）。");
                if (ns.contains("DSH-GO")) ns = ns.replace("DSH-GO", "巳泷酒馆");
                if (!ns.equals(s)) ((TextView) v).setText(ns);
            }
        } catch (Throwable ignore) {}
    }

    private static Drawable dialogBg(Context c, float radiusDp) {
        UiGlass.init(c);
        return UiGlass.dialogDrawable(c, radiusDp);
    }

    /** 递归强化弹窗层次：按钮 / 可点击文字 / 输入框明显描边、阴影与对比度。 */
    private static void enhanceDialogTree(View v, Context c) {
        if (v == null) return;
        try {
            if (v instanceof EditText) {
                EditText et = (EditText) v;
                et.setTextColor(UiGlass.textPrimary());
                et.setHintTextColor(UiGlass.textSecondary());
                et.setBackground(bg(0x33101010, dp(c, 10), GLASS_EDGE));
                et.setPadding(dp(c, 12), dp(c, 9), dp(c, 12), dp(c, 9));
                et.setElevation(dp(c, 1.5f));
            } else if (v instanceof Button) {
                Button b = (Button) v;
                Object tg = b.getTag();
                if ("sl_entry_btn".equals(tg) || "sl_tab_btn".equals(tg)) {
                    if (v instanceof ViewGroup) {
                        ViewGroup vg0 = (ViewGroup) v;
                        for (int i0 = 0; i0 < vg0.getChildCount(); i0++) enhanceDialogTree(vg0.getChildAt(i0), c);
                    }
                    return;
                }
                boolean primary = false, danger = false;
                String tx = textOf(b);
                if (tx.contains("删除") || tx.contains("清空") || tx.contains("关闭")) danger = true;
                if (tx.contains("新建") || tx.contains("打开") || tx.contains("立即") || tx.contains("确认") || tx.contains("保存") || tx.contains("确定")) primary = true;
                // 保留原有高亮强调色判断
                int bgc = 0;
                try {
                    Drawable dd = b.getBackground();
                    if (dd instanceof GradientDrawable) {
                        ColorStateList csl = ((GradientDrawable) dd).getColor();
                        if (csl != null) bgc = csl.getDefaultColor();
                    }
                } catch (Throwable ignore) {}
                if (!primary && bgc != 0 && Color.blue(bgc) > 120 && Color.red(bgc) > 70) primary = true;
                styleOutlinedButton(c, b, primary, danger);
            } else if (v instanceof TextView && v.isClickable() && !(v instanceof EditText)) {
                String tx = textOf(v);
                Drawable dd = v.getBackground();
                if (tx.length() > 0 && tx.length() <= 16 && dd instanceof GradientDrawable) {
                    TextView tv = (TextView) v;
                    int bgc = 0;
                    try {
                        ColorStateList csl = ((GradientDrawable) dd.mutate()).getColor();
                        if (csl != null) bgc = csl.getDefaultColor();
                    } catch (Throwable ignore) {}
                    boolean primary = bgc != 0 && Color.blue(bgc) > 130 && Color.red(bgc) > 70;
                    tv.setBackground(rippleFlat());
                    tv.setTextColor(primary ? UiGlass.textAccent() : UiGlass.textPrimary());
                    tv.setElevation(0f);
                    tv.setGravity(Gravity.CENTER);
                    tv.setPadding(dp(c, 6), dp(c, 4), dp(c, 6), dp(c, 4));
                }
            } else if (v instanceof TextView) {
                String cn = v.getClass().getName();
                if (cn.endsWith("Switch") || cn.endsWith("CheckBox") || cn.endsWith("RadioButton") || cn.endsWith("ToggleButton")) {
                    try {
                        Method mt = v.getClass().getMethod("setButtonTintList", ColorStateList.class);
                        mt.invoke(v, ColorStateList.valueOf(UiGlass.textAccent()));
                    } catch (Throwable ignore) {}
                    try {
                        Method mt = v.getClass().getMethod("setThumbTintList", ColorStateList.class);
                        mt.invoke(v, ColorStateList.valueOf(UiGlass.textAccent()));
                    } catch (Throwable ignore) {}
                    try {
                        Method mt = v.getClass().getMethod("setTrackTintList", ColorStateList.class);
                        mt.invoke(v, ColorStateList.valueOf(0xFF555555));
                    } catch (Throwable ignore) {}
                }
            }
            if (v instanceof ViewGroup) {
                if (v.getBackground() instanceof GradientDrawable && !"sl_elev".equals(v.getTag())) {
                    GradientDrawable gd = (GradientDrawable) v.getBackground();
                    // 有一定圆角的卡片才加抬升阴影
                    try {
                        float rad = gd.getCornerRadius();
                        if (rad > 2f) {
                            v.setElevation(dp(c, 2f));
                            v.setTag("sl_elev");
                        }
                    } catch (Throwable ignore) {}
                }
                ViewGroup vg = (ViewGroup) v;
                for (int i = 0; i < vg.getChildCount(); i++) enhanceDialogTree(vg.getChildAt(i), c);
            }
        } catch (Throwable ignore) {}
    }

    private static void styleOutlinedButton(Context c, Button b, boolean primary, boolean danger) {
        if (b == null) return;
        try {
            b.setAllCaps(false);
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
            if (primary) {
                b.setTextColor(UiGlass.textPrimary());
                b.setBackground(ripple(0x33FFFFFF, dp(c, 10), GLASS_EDGE));
            } else {
                b.setTextColor(UiGlass.textPrimary());
                b.setBackground(rippleFlat());
            }
            b.setElevation(0f);
            try {
                ViewGroup.LayoutParams lp = b.getLayoutParams();
                if (lp != null && lp.height == ViewGroup.LayoutParams.WRAP_CONTENT) b.setMinHeight(dp(c, 36));
            } catch (Throwable ignore) {}
        } catch (Throwable ignore) {}
    }

    /** 弹窗内输入框 / 普通按钮统一 14dp 圆角，避免系统直角控件破坏整体风格。 */
    private static void roundTree(View v, Context c) {
        if (v == null) return;
        boolean edit = v instanceof EditText;
        if (edit || ((v instanceof Button) && !(v instanceof CompoundButton))) {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(c, 14));
            g.setColor(edit ? 0x66101010 : 0x331F1F1F);
            g.setStroke(Math.max(1, dp(c, 1)), GLASS_EDGE);
            try { v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), g, null)); }
            catch (Throwable ignore) { v.setBackground(g); }
            if (v instanceof TextView) ((TextView) v).setTextColor(UiGlass.textPrimary());
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) roundTree(vg.getChildAt(i), c);
        }
    }

    /** 所有原生 Dialog / AlertDialog show() 后调用：统一深紫罗兰背景、描边与文字配色。 */
    public static void styleVioletDialog(Dialog d) {
        if (d == null) return;
        try {
            scrubAnyDialog(d);
            Window w = d.getWindow();
            if (w == null) return;
            Context c = d.getContext();
            View decor = w.getDecorView();
            boolean alert = (d instanceof AlertDialog) || d.getClass().getName().contains("AlertDialog")
                    || decor.findViewById(android.R.id.button1) != null;
            if (alert) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                int ppId = c.getResources().getIdentifier("parentPanel", "id", "android");
                View pp = ppId != 0 ? decor.findViewById(ppId) : null;
                View content = decor.findViewById(android.R.id.content);
                if (content != null) {
                    content.setBackground(dialogBg(c, 18));
                    content.setElevation(dp(c, 8));
                    if (content instanceof ViewGroup) {
                        ViewGroup cg = (ViewGroup) content;
                        for (int i = 0; i < cg.getChildCount(); i++) {
                            cg.getChildAt(i).setBackground(dialogBg(c, 18));
                        }
                    }
                }
                if (pp != null) { pp.setBackground(dialogBg(c, 18)); pp.setElevation(dp(c, 8)); }
                decor.setBackgroundColor(Color.TRANSPARENT);
            } else {
                w.setBackgroundDrawable(dialogBg(c, 22));
            }
            try {
                WindowManager.LayoutParams lp = w.getAttributes();
                if (lp != null && lp.dimAmount < 0.42f) {
                    lp.dimAmount = 0.56f;
                    w.setAttributes(lp);
                }
            } catch (Throwable ignore) {}
            recolorTree(decor, c);
            enhanceDialogTree(decor, c);
            roundTree(decor, c);
            try { UiGlass.init(c); UiGlass.applyTreeSurfaces(decor); UiGlass.applyWindowBlur(d); } catch (Throwable ignore) {}
        } catch (Throwable ignore) {}
        try { if (d.getContext() instanceof Activity) applyGlassSettings((Activity) d.getContext(), d); } catch (Throwable ignore) {}
        try { SilongUpdateHelper.afterDialogStyled(d); } catch (Throwable ignore) {}
    }

    /**
     * MainActivity.onCreate 末尾调用：
     *  - 原生模式：停留在资源库界面；
     *  - 智能模式（已选择过）：自动打开 巳泷酒馆 HakuTavern 界面。
     */
    public static void afterMainCreate(final Activity a) {
        try { UiGlass.init(a); } catch (Throwable ignore) {}
        try { SilongEdition.afterMainCreate(a); } catch (Throwable ignore) {}
        // 10.9.0：用资源库首页真实底色 #0E0923 代替纯黑 WebView 背景，加载期间不再黑屏
        try { silongFixMainWebBackground(a); } catch (Throwable ignore) {}
        // 11.0.0：回前台自动检查签名热更新（网页 ui.zip + 原生 DEX 模块）
        try { HotRuntime.onForeground(a); } catch (Throwable ignore) {}
    }

    /** 把所有当前 WebView 与页面根背景改成资源库真实深紫底色，避免加载瞬间黑屏。 */
    public static void silongFixMainWebBackground(final Activity a) {
        if (a == null) return;
        try { setField(a, "appBgColor", 0xFF0E0923); } catch (Throwable ignore) {}
        try {
            Object tab = getField(a, "currentTab");
            Object wv = tab != null ? getField(tab, "webView") : null;
            if (wv instanceof WebView) {
                ((WebView) wv).setBackgroundColor(0xFF0E0923);
                View root = a.getWindow() != null ? a.getWindow().getDecorView() : null;
                if (root != null) root.setBackgroundColor(0xFF0E0923);
            }
        } catch (Throwable ignore) {}
    }

    // ------------------------------------------------------------------ 前后台恢复 / 回到上次界面或主页面

    private static volatile long MAIN_PAUSED_AT = 0L;

    /** MainActivity.onPause 末尾调用：记录停留页面与时间，供返回前台时恢复。 */
    public static void onMainPause(Activity a) {
        MAIN_PAUSED_AT = System.currentTimeMillis();
        try { UiGlass.onMainPause(a); } catch (Throwable ignore) {}
        if (a == null) return;
        try {
            SharedPreferences sp = a.getSharedPreferences("app_prefs", 0);
            Object tab = getField(a, "currentTab");
            Object wv = tab != null ? getField(tab, "webView") : null;
            String url = (wv instanceof WebView) ? ((WebView) wv).getUrl() : null;
            if ((url == null || url.isEmpty()) && tab != null) {
                Object u = getField(tab, "url");
                if (u != null) url = String.valueOf(u);
            }
            if (url != null && (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file://"))) {
                sp.edit().putString("last_page_url", url).apply();
            }
        } catch (Throwable ignore) {}
    }

    /**
     * MainActivity.onResume 末尾调用：
     *  - 默认「回到上次访问的界面」：保留当前标签/页面，强制重绘 WebView 修复后台返回黑屏；
     *  - 用户在设置里关闭后：返回主页面；
     *  - 若页面渲染失效/空白，自动重新加载上次页面，快速恢复而不是黑屏。
     */
    public static void onMainResume(final Activity a) {
        if (a == null) return;
        try { UiGlass.onMainResume(a); } catch (Throwable ignore) {}
        try { AppScanner.onMainResume(a); } catch (Throwable ignore) {}
        try { NavAutoHide.onResume(a); } catch (Throwable ignore) {}
        try { HotRuntime.onForeground(a); } catch (Throwable ignore) {}
        final long now = System.currentTimeMillis();
        final long away = MAIN_PAUSED_AT > 0 ? (now - MAIN_PAUSED_AT) : 0L;
        MAIN_PAUSED_AT = 0L;
        try {
            final SharedPreferences sp = a.getSharedPreferences("app_prefs", 0);
            final boolean resumeLast = sp.getBoolean("resume_last_page", true);
            final String savedUrl = sp.getString("last_page_url", "");
            if (!resumeLast) {
                Object tab0 = getField(a, "currentTab");
                boolean onHome = tab0 != null && Boolean.TRUE.equals(getField(tab0, "isHomeTab"));
                if (!onHome) {
                    try { call0(a, "onNavHomeClick"); } catch (Throwable ignore) {}
                }
            }
            Runnable fix = new Runnable() {
                @Override public void run() {
                    try {
                        Object tab = getField(a, "currentTab");
                        Object wvObj = tab != null ? getField(tab, "webView") : null;
                        if (!(wvObj instanceof WebView)) return;
                        final WebView wv = (WebView) wvObj;
                        try { wv.resumeTimers(); wv.onResume(); } catch (Throwable ignore) {}
                        try {
                            if (resumeLast) {
                                String cur = wv.getUrl();
                                if ((cur == null || cur.isEmpty()) && savedUrl != null
                                        && (savedUrl.startsWith("http://") || savedUrl.startsWith("https://") || savedUrl.startsWith("file://"))) {
                                    wv.loadUrl(savedUrl);
                                    return;
                                }
                            }
                        } catch (Throwable ignore) {}
                        try { if (wv.getVisibility() != View.VISIBLE) wv.setVisibility(View.VISIBLE); } catch (Throwable ignore) {}
                        if (away > 350L) {
                            // 后台期间 WebView 的 Surface 可能失效变黑：短暂隐藏后重新显示，强制重绑并重绘。
                            try { wv.setVisibility(View.INVISIBLE); } catch (Throwable ignore) {}
                            wv.postDelayed(new Runnable() {
                                @Override public void run() {
                                    try {
                                        wv.setVisibility(View.VISIBLE);
                                        wv.requestLayout();
                                        wv.invalidate();
                                        wv.postInvalidateOnAnimation();
                                        wv.evaluateJavascript("(function(){try{window.dispatchEvent(new Event('resize'));window.dispatchEvent(new Event('pageshow'));var d=document.documentElement;if(d){d.style.transform='translateZ(0)';requestAnimationFrame(function(){d.style.transform='';});}}catch(e){}})();", null);
                                    } catch (Throwable ignore) {}
                                }
                            }, 45L);
                        } else {
                            try { wv.requestLayout(); wv.invalidate(); } catch (Throwable ignore) {}
                        }
                    } catch (Throwable ignore) {}
                }
            };
            View decor = a.getWindow() != null ? a.getWindow().getDecorView() : null;
            if (decor != null) decor.postDelayed(fix, 30L); else fix.run();
        } catch (Throwable ignore) {}
        try { SilongEdition.onMainResume(a); } catch (Throwable ignore) {}
    }    // ------------------------------------------------------------------ 首页 HTML 本地缓存
    private static final Object HOME_LOCK = new Object();
    private static volatile long lastHomeCheck = 0L;
    private static volatile boolean homeChecking = false;

    private static File homeCacheFile(Context c) {
        File dir = new File(c.getFilesDir(), "home_cache");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "index.html");
    }

    private static byte[] readAll(File f) {
        if (f == null || !f.exists()) return null;
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
            return bo.toByteArray();
        } catch (Throwable ignore) { return null; }
        finally { try { if (in != null) in.close(); } catch (Throwable ignore) {} }
    }

    private static boolean looksLikeHtml(byte[] data) {
        if (data == null || data.length < 1024) return false;
        try {
            int n = Math.min(data.length, 768);
            String head = new String(data, 0, n, "UTF-8").toLowerCase(Locale.US);
            if (head.contains("<html") || head.contains("<!doctype html")) return true;
            return false;
        } catch (Throwable ignore) { return false; }
    }

    private static boolean isHomeDocument(Uri u) {
        if (u == null) return false;
        String host = u.getHost();
        if (host == null || !"haku-gen.github.io".equalsIgnoreCase(host)) return false;
        String path = u.getPath();
        if (path == null) path = "/";
        String p = path.toLowerCase(Locale.US);
        return p.equals("/gay.pro/index.html") || p.equals("/gay.pro/") || p.equals("/gay.pro") || p.equals("/gay.pro/index.htm");
    }

    /** 计算资源库首页及其内置静态资源对应的相对路径；其它路径返回 null 交还网络/本地服务。 */
    private static String homeAssetRelativePath(Uri u) {
        if (u == null) return null;
        String host = u.getHost();
        String scheme = u.getScheme();
        if (host == null || !"haku-gen.github.io".equalsIgnoreCase(host)) return null;
        if (scheme != null && !"https".equalsIgnoreCase(scheme)) return null;
        String path = u.getPath();
        if (path == null) path = "/";
        String low = path.toLowerCase(Locale.US);
        if (low.equals("/gay.pro") || low.equals("/gay.pro/") || low.equals("/gay.pro/index.htm") || low.equals("/gay.pro/index.html")) {
            return "index.html";
        }
        if (!low.startsWith("/gay.pro/")) return null;
        String rel = path.substring("/gay.pro/".length());
        if (rel.isEmpty()) return "index.html";
        if (rel.indexOf("..") >= 0 || rel.indexOf('\\') >= 0 || rel.charAt(0) == '/' || rel.indexOf((char) 0) >= 0) return null;
        String rl = rel.toLowerCase(Locale.US);
        if (rl.equals("index.htm") || rl.equals("index.html")) return "index.html";
        // 11.3.9：把 data/（分类资源脚本 data/categories/*.js 等）也纳入本地资源拦截，避免主页面框架能打开但资源列表拉取失败
        if (rl.startsWith("js/") || rl.startsWith("data/") || rl.startsWith("assets/") || rl.startsWith("apps/superres/")) return rel;
        // 11.3.21：根目录的推特查看器脚本/关注列表也纳入离线兜底（在线时仍直接走网络，不拦截）
        if (rl.equals("twitter-following.js") || rl.equals("twitter-viewer.config.example.js")) return rel;
        return null;
    }

    private static final java.util.HashMap<String, byte[]> HOME_ASSET_CACHE = new java.util.HashMap<String, byte[]>();
    private static volatile Method WS_ENABLED_METHOD;
    private static volatile Method WS_OVERRIDE_METHOD;
    private static volatile boolean WS_METHODS_LOADED = false;

    private static void loadWebSyncMethods() {
        if (WS_METHODS_LOADED) return;
        synchronized (HOME_LOCK) {
            if (WS_METHODS_LOADED) return;
            try {
                Class<?> wm = Class.forName("silong.gay.WebSyncManager");
                WS_ENABLED_METHOD = wm.getMethod("enabled", Context.class);
                WS_OVERRIDE_METHOD = wm.getMethod("overrideFile", Context.class, String.class);
            } catch (Throwable ignore) {}
            WS_METHODS_LOADED = true;
        }
    }

    /** 优先读取新版签名热更新 ui.zip 目录（HotRuntime.uiOverrideFile），再读旧版 WebSyncManager 覆盖。 */
    private static byte[] readWebSyncOverride(Context ctx, String rel) {
        try {
            File hf = HotRuntime.uiOverrideFile(ctx, rel);
            if (hf != null && hf.isFile() && hf.length() > 0 && hf.length() <= 16 * 1024 * 1024) {
                return readAll(hf);
            }
            loadWebSyncMethods();
            if (WS_ENABLED_METHOD == null || WS_OVERRIDE_METHOD == null) return null;
            if (!Boolean.TRUE.equals(WS_ENABLED_METHOD.invoke(null, ctx))) return null;
            Object f = WS_OVERRIDE_METHOD.invoke(null, ctx, rel);
            if (!(f instanceof File)) return null;
            File ff = (File) f;
            if (!ff.isFile() || ff.length() <= 0 || ff.length() > 16 * 1024 * 1024) return null;
            return readAll(ff);
        } catch (Throwable ignore) { return null; }
    }

    /** 读取 APK assets/home 下内置的首页/超分页面/静态资源（首屏秒开、离线不黑屏）。 */
    private static byte[] readBundledAsset(Context ctx, String rel) {
        if (ctx == null || rel == null) return null;
        synchronized (HOME_LOCK) {
            byte[] hit = HOME_ASSET_CACHE.get(rel);
            if (hit != null) return hit;
        }
        InputStream in = null;
        try {
            in = ctx.getAssets().open("home/" + rel);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n, total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 6 * 1024 * 1024) return null;
                bo.write(buf, 0, n);
            }
            byte[] data = bo.toByteArray();
            if (data.length == 0) return null;
            synchronized (HOME_LOCK) { HOME_ASSET_CACHE.put(rel, data); }
            return data;
        } catch (Throwable ignore) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) {}
        }
    }

    private static String homeMime(String rel) {
        String r = rel == null ? "" : rel.toLowerCase(Locale.US);
        if (r.endsWith(".html") || r.endsWith(".htm")) return "text/html";
        if (r.endsWith(".js") || r.endsWith(".mjs")) return "application/javascript";
        if (r.endsWith(".css")) return "text/css";
        if (r.endsWith(".json") || r.endsWith(".webmanifest")) return "application/json";
        if (r.endsWith(".webp")) return "image/webp";
        if (r.endsWith(".png")) return "image/png";
        if (r.endsWith(".jpg") || r.endsWith(".jpeg")) return "image/jpeg";
        if (r.endsWith(".gif")) return "image/gif";
        if (r.endsWith(".svg")) return "image/svg+xml";
        if (r.endsWith(".ico")) return "image/x-icon";
        if (r.endsWith(".woff2")) return "font/woff2";
        if (r.endsWith(".woff")) return "font/woff";
        if (r.endsWith(".ttf")) return "font/ttf";
        if (r.endsWith(".mp3")) return "audio/mpeg";
        if (r.endsWith(".wasm")) return "application/wasm";
        return "application/octet-stream";
    }

    private static WebResourceResponse makeHomeResponse(byte[] data, String rel) {
        String mime = homeMime(rel);
        boolean textual = mime.startsWith("text/") || mime.contains("javascript") || mime.contains("json") || mime.contains("svg");
        WebResourceResponse r = new WebResourceResponse(mime, textual ? "UTF-8" : null, new ByteArrayInputStream(data));
        try {
            java.util.Map<String, String> h = new java.util.HashMap<String, String>();
            h.put("Access-Control-Allow-Origin", "*");
            h.put("Cache-Control", mime.startsWith("text/html") ? "no-cache" : "public, max-age=86400");
            h.put("X-Content-Type-Options", "nosniff");
            r.setResponseHeaders(h);
        } catch (Throwable ignore) {}
        return r;
    }

    private static void startHomeCheck(final Context ctx, final WebView wv, final String url, final File file, final boolean hadCache) {
        // 首页更新改由 WebSyncManager 的签名/版本机制驱动；这里不再后台偷偷覆盖本地首页，避免卡顿和闪烁。
    }

    /** MainActivity.CustomWebViewClient.shouldInterceptRequest 顶部调用：
     *  11.3.20 起：有网时直接返回 null，让 WebView 老老实实走网络拉取仓库线上站点（轻量版在线直连，改完仓库即同步）；
     *  只有断网时才用 APK 内置首页/超分/关键 JS/CSS/图片兜底，离线不黑屏。 */
    public static WebResourceResponse interceptHome(WebView wv, WebResourceRequest req) {
        try {
            if (req == null || wv == null) return null;
            return interceptHomeUri(wv, req.getUrl());
        } catch (Throwable ignore) { return null; }
    }

    public static WebResourceResponse interceptHomeUrl(WebView wv, String url) {
        try {
            if (wv == null || url == null) return null;
            return interceptHomeUri(wv, Uri.parse(url));
        } catch (Throwable ignore) { return null; }
    }

    private static volatile long NET_CHECK_AT = 0L;
    private static volatile boolean NET_CHECK_OK = true;

    /** 当前有没有可用网络；结果缓存 2 秒，避免每个子资源请求都去问系统。 */
    private static boolean hasNetwork(Context ctx) {
        long now = System.currentTimeMillis();
        if (now - NET_CHECK_AT < 2000L && NET_CHECK_AT > 0L) return NET_CHECK_OK;
        boolean ok = true;
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                    ctx.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                android.net.Network n = cm.getActiveNetwork();
                if (n == null) {
                    ok = false;
                } else {
                    android.net.NetworkCapabilities caps = cm.getNetworkCapabilities(n);
                    ok = caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
                }
            }
        } catch (Throwable ignore) { ok = true; }
        NET_CHECK_OK = ok;
        NET_CHECK_AT = now;
        return ok;
    }

    private static WebResourceResponse interceptHomeUri(WebView wv, Uri uri) {
        String rel = homeAssetRelativePath(uri);
        if (rel == null) return null;
        final Context ctx = wv.getContext();
        if (ctx == null) return null;
        // 11.3.20：轻量版 / 在线访问时老老实实走网络拉取仓库线上站点，不再用 APK 内置旧快照或旧本地覆盖拦截
        // （以前默认拦截 index/js/data/assets，仓库网页改完软件里还是旧页面）。只有断网时才用内置资源兜底，避免黑屏。
        if (hasNetwork(ctx)) return null;
        byte[] asset = readBundledAsset(ctx, rel);
        if (asset != null) return makeHomeResponse(asset, rel);
        if ("index.html".equals(rel)) {
            File f = homeCacheFile(ctx);
            byte[] cached;
            synchronized (HOME_LOCK) { cached = readAll(f); }
            if (looksLikeHtml(cached)) return makeHomeResponse(cached, rel);
        }
        return null;
    }

    /** 冷启动恢复上次停留页面的滚动位置（等页面渲染后多次校准）。 */
    public static void restoreInitialScroll(final Activity a) {
        try {
            Object p = getField(a, "prefs");
            if (!(p instanceof android.content.SharedPreferences)) return;
            final int y = ((android.content.SharedPreferences) p).getInt("current_tab_scroll", 0);
            if (y <= 0) return;
            final Handler h = new Handler(Looper.getMainLooper());
            final int[] delays = new int[]{450, 1100, 2200, 3600};
            for (final int delay : delays) {
                h.postDelayed(new Runnable() {
                    @Override public void run() {
                        try {
                            Object tab = getField(a, "currentTab");
                            Object wv = getField(tab, "webView");
                            if (wv instanceof WebView) {
                                WebView web = (WebView) wv;
                                if (web.getScrollY() < 2) web.scrollTo(0, y);
                            }
                        } catch (Throwable ignore) {}
                    }
                }, delay);
            }
        } catch (Throwable ignore) {}
    }

    // ================================================================ 10.3.0 全屏蔽元素选择入口

    /** 菜单「屏蔽广告」直接进入全屏蔽元素选择：默认单选点击即屏蔽，底部栏可随时切多选与任意类型。 */
    public static void startElementBlock(Activity a) {
        SilongPlus.startElementBlock(a);
    }

    /** 打开内置加速器（独立原生 Activity：sing-box 内核 + awesome-vpn 节点源）。 */
    private static void openAccelerator(Activity a) {
        try {
            Intent it = new Intent();
            it.setClassName(a.getPackageName(), "silong.gay.accel.AcceleratorActivity");
            a.startActivity(it);
        } catch (Throwable t) {
            try { toast(a, "加速器启动失败：" + String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
    }

    // ================================================================ 设置页常用入口重排

    private static final String[] COMMON_ORDER = new String[]{
            "精简模式", "开启VPN", "巳泷酒馆", "完整版", "输入法", "浏览器", "音效", "桌宠",
            "默认应用", "更新与提醒", "更新与缓存", "悬浮窗权限", "私密图库", "开发者功能面板",
            "巳泷桌面（设为主屏幕）", "终端"
    };

    private static int commonRank(String text) {
        if (text == null) return 999;
        String t = text.trim();
        int best = 999, bestLen = 0;
        for (int i = 0; i < COMMON_ORDER.length; i++) {
            String o = COMMON_ORDER[i];
            if (t.equals(o)) return i;
            if (t.startsWith(o) && o.length() > bestLen) { best = i; bestLen = o.length(); }
        }
        return best;
    }

    private static void collectButtons(View v, List<Button> out) {
        if (v == null) return;
        if (v instanceof Button) {
            if (v.getVisibility() != View.GONE && textOf(v).trim().length() > 0) out.add((Button) v);
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectButtons(g.getChildAt(i), out);
        }
    }

    private static String shortEntryLabel(String raw) {
        String s = raw == null ? "" : raw.trim();
        s = s.replaceAll("[（(].*?[）)]", "").trim();
        if ("AI".equals(s) || "输入法".equals(s) || "浏览器".equals(s) || "音效".equals(s) || "桌宠".equals(s)) return s;
        if (s.startsWith("巳泷酒馆")) return "巳泷酒馆";
        if (s.startsWith("完整版")) return "完整/轻量";
        if (s.startsWith("白噪音与音量")) return "白噪音";
        if (s.startsWith("更新与缓存")) return "更新缓存";
        if (s.startsWith("悬浮窗权限")) return "悬浮窗";
        if (s.startsWith("输入法 DIY")) return "输入法DIY";
        if (s.startsWith("资源库输入法")) return "资源库输入法";
        if (s.startsWith("输入法外观")) return "输入法外观";
        if (s.startsWith("网页同步")) return "网页同步";
        if (s.startsWith("开发者功能面板")) return "开发者";
        if (s.startsWith("巳泷桌面")) return "巳泷桌面";
        if (s.startsWith("桌宠设置")) return "桌宠设置";
        if (s.startsWith("多模态")) return "多模态";
        if (s.startsWith("浏览器内核信息")) return "内核信息";
        return s;
    }

    /** 精简设置文案：按钮去括号说明，隐藏冗长解释段落，只保留必要状态与标题。 */
    private static void simplifySettingsText(Activity a, Dialog d) {
        try {
            if (d == null || d.getWindow() == null) return;
            List<View> all = new ArrayList<View>();
            collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                if (!(v instanceof TextView) || v instanceof Button) continue;
                String s = textOf(v).trim();
                if (s.length() == 0) continue;
                if (s.equals("常用入口") || s.startsWith("▸") || s.startsWith("⊘")) continue;
                String ns = s;
                if (ns.startsWith("下载管理：巳泷极速下载")) {
                    ns = "极速下载 3.0";
                } else if (ns.startsWith("嗅探下载：") || ns.startsWith("收藏已移至") || ns.startsWith("内置 12 个广告订阅源")
                        || ns.startsWith("首次启动后台自动同步") || ns.startsWith("当前已加载") && ns.contains("规则")) {
                    v.setVisibility(View.GONE);
                    continue;
                }
                if (ns.length() > 28 && (ns.contains("。") || ns.contains("；"))) {
                    v.setVisibility(View.GONE);
                    continue;
                }
                if (ns.length() > 20) {
                    String cut = ns.replaceAll("[（(][^）)]*[）)]", "").trim();
                    if (cut.length() > 0) ns = cut;
                }
                if (!ns.equals(s)) ((TextView) v).setText(ns);
            }
        } catch (Throwable ignore) {}
    }

    private static void styleEntryButton(Context c, Button b) {
        if (b == null) return;
        try {
            b.setAllCaps(false);
            b.setTextColor(UiGlass.textPrimary());
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            b.setTypeface(null, android.graphics.Typeface.NORMAL);
            b.setSingleLine(true);
            b.setMaxLines(1);
            b.setEllipsize(TextUtils.TruncateAt.END);
            b.setGravity(Gravity.CENTER);
            b.setIncludeFontPadding(false);
            b.setPadding(dp(c, 3), dp(c, 2), dp(c, 3), dp(c, 2));
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setBackground(rippleFlat());
            b.setElevation(0f);
            b.setTag("sl_entry_btn");
        } catch (Throwable ignore) {}
    }

    /** 创建一个合并入口按钮：点开后选择原来的子功能。 */
    private static Button makeMergedEntry(final Activity a, final String label, final String[][] specs,
                                         List<Button> pool, List<Button> active, Set<Button> consumed) {
        try {
            final List<Button> targets = new ArrayList<Button>();
            final List<String> names = new ArrayList<String>();
            for (String[] sp : specs) {
                if (sp == null || sp.length < 2) continue;
                String want = sp[0];
                Button found = null;
                for (Button b : pool) {
                    if (consumed.contains(b) || targets.contains(b)) continue;
                    if (textOf(b).trim().equals(want)) { found = b; break; }
                }
                if (found == null) {
                    for (Button b : pool) {
                        if (consumed.contains(b) || targets.contains(b)) continue;
                        if (textOf(b).trim().startsWith(want)) { found = b; break; }
                    }
                }
                if (found != null) {
                    targets.add(found);
                    names.add(sp[1]);
                }
            }
            if (targets.size() < 2) return null;
            consumed.addAll(targets);
            active.removeAll(targets);
            Button hub = new Button(a);
            hub.setText(label);
            hub.setTag("sl_merged_entry");
            hub.setAllCaps(false);
            hub.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showEntryHub(a, label, targets, names);
                }
            });
            return hub;
        } catch (Throwable ignore) {
            return null;
        }
    }

    /** 合并入口的二级选项弹窗，子按钮保留原监听，点击后延迟到弹窗关闭再执行。 */
    private static void showEntryHub(final Activity a, final String title,
                                     final List<Button> targets, final List<String> names) {
        try {
            final LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = dp(a, 16);
            box.setPadding(pad, dp(a, 4), pad, dp(a, 2));
            final List<Button> subButtons = new ArrayList<Button>();
            final Dialog[] holder = new Dialog[1];
            for (int i = 0; i < targets.size(); i++) {
                final Button src = targets.get(i);
                String subName = i < names.size() ? names.get(i) : textOf(src);
                Button b = new Button(a);
                b.setText(subName);
                b.setAllCaps(false);
                b.setTag("sl_hub_sub_btn");
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        try { if (holder[0] != null) holder[0].dismiss(); } catch (Throwable ignore) {}
                        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                            @Override public void run() {
                                try {
                                    src.performClick();
                                } catch (Throwable t) {
                                    try { toast(a, "打开失败：" + String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
                                }
                            }
                        }, 180);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(a, 48));
                lp.setMargins(0, dp(a, 5), 0, dp(a, 5));
                box.addView(b, lp);
                subButtons.add(b);
            }
            AlertDialog dlg = new AlertDialog.Builder(a).setTitle(title).setView(box)
                    .setNegativeButton("关闭", null).create();
            holder[0] = dlg;
            dlg.show();
            styleVioletDialog(dlg);
            for (Button b : subButtons) styleEntryButton(a, b);
        } catch (Throwable t) {
            try { toast(a, "打开失败：" + String.valueOf(t.getMessage())); } catch (Throwable ignore) {}
        }
    }

    /** 把「常用入口」里的全部按钮收集后按使用频率重排为三等分 / 二等分 / 满行栅格，杜绝多余空位。 */
    /** 11.3.7：独立半透明弹窗页「主题设置」：自动隐藏开关 / 隐藏触发时间 / 全屏模式。 */
    public static void showMenuSettingsDialog(final Activity a) {
        if (a == null || a.isFinishing()) return;
        try {
            UiGlass.init(a);
            final Dialog dlg = new Dialog(a);
            final LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dp(a, 18), dp(a, 16), dp(a, 18), dp(a, 14));
            root.setBackground(settingsBg(0x661A1A1A, GLASS_EDGE, 20, a));
            root.setElevation(dp(a, 8));

            LinearLayout header = new LinearLayout(a);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = new TextView(a);
            title.setText("主题设置");
            title.setTextColor(UiGlass.textPrimary());
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView closeBtn = new TextView(a);
            closeBtn.setText("×");
            closeBtn.setTextColor(UiGlass.textSecondary());
            closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
            closeBtn.setGravity(Gravity.CENTER);
            closeBtn.setClickable(true);
            closeBtn.setPadding(dp(a, 8), dp(a, 2), dp(a, 8), dp(a, 4));
            closeBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { try { dlg.dismiss(); } catch (Throwable ignore) {} }
            });
            header.addView(closeBtn, new LinearLayout.LayoutParams(dp(a, 38), dp(a, 38)));
            root.addView(header);

            TextView sub = new TextView(a);
            sub.setText("控制底部导航栏的自动隐藏与全屏行为，立即生效");
            sub.setTextColor(UiGlass.textSecondary());
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            sub.setPadding(0, dp(a, 2), 0, dp(a, 12));
            root.addView(sub);

            ScrollView sv = new ScrollView(a);
            sv.setFillViewport(true);
            LinearLayout content = new LinearLayout(a);
            content.setOrientation(LinearLayout.VERTICAL);
            sv.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            // 1. 自动隐藏
            LinearLayout card1 = new LinearLayout(a);
            card1.setOrientation(LinearLayout.VERTICAL);
            card1.setPadding(dp(a, 13), dp(a, 11), dp(a, 13), dp(a, 10));
            card1.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
            LinearLayout row1 = new LinearLayout(a);
            row1.setOrientation(LinearLayout.HORIZONTAL);
            row1.setGravity(Gravity.CENTER_VERTICAL);
            TextView t1 = new TextView(a);
            t1.setText("自动隐藏底部导航栏");
            t1.setTextColor(UiGlass.textPrimary());
            t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            t1.setTypeface(null, android.graphics.Typeface.BOLD);
            row1.addView(t1, new LinearLayout.LayoutParams(0, -2, 1f));
            final Switch swAuto = new Switch(a);
            styleGraySwitch(swAuto);
            swAuto.setChecked(NavAutoHide.isAutoHideEnabled(a));
            row1.addView(swAuto, new LinearLayout.LayoutParams(-2, -2));
            card1.addView(row1);
            final TextView d1 = new TextView(a);
            d1.setTextColor(UiGlass.textSecondary());
            d1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            d1.setPadding(0, dp(a, 5), 0, 0);
            card1.addView(d1);
            LinearLayout.LayoutParams c1lp = new LinearLayout.LayoutParams(-1, -2);
            c1lp.bottomMargin = dp(a, 10);
            content.addView(card1, c1lp);

            // 2. 隐藏触发时间
            final LinearLayout card2 = new LinearLayout(a);
            card2.setOrientation(LinearLayout.VERTICAL);
            card2.setPadding(dp(a, 13), dp(a, 11), dp(a, 13), dp(a, 10));
            card2.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
            TextView t2 = new TextView(a);
            t2.setText("隐藏触发时间");
            t2.setTextColor(UiGlass.textPrimary());
            t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            t2.setTypeface(null, android.graphics.Typeface.BOLD);
            card2.addView(t2);
            final TextView d2 = new TextView(a);
            d2.setTextColor(UiGlass.textSecondary());
            d2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            d2.setPadding(0, dp(a, 4), 0, dp(a, 8));
            card2.addView(d2);

            LinearLayout timeRow = new LinearLayout(a);
            timeRow.setOrientation(LinearLayout.HORIZONTAL);
            timeRow.setGravity(Gravity.CENTER_VERTICAL);
            final EditText et = new EditText(a);
            et.setInputType(InputType.TYPE_CLASS_NUMBER);
            et.setSingleLine(true);
            et.setText(String.valueOf(NavAutoHide.getTimeoutSec(a)));
            et.setTextColor(UiGlass.textPrimary());
            et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            et.setGravity(Gravity.CENTER);
            et.setPadding(dp(a, 6), 0, dp(a, 6), 0);
            et.setSelectAllOnFocus(true);
            et.setBackground(settingsBg(0x33101010, GLASS_EDGE, 10, a));
            timeRow.addView(et, new LinearLayout.LayoutParams(0, dp(a, 42), 1f));
            TextView unit = new TextView(a);
            unit.setText("秒");
            unit.setTextColor(UiGlass.textSecondary());
            unit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            unit.setPadding(dp(a, 8), 0, dp(a, 8), 0);
            timeRow.addView(unit, new LinearLayout.LayoutParams(-2, -2));
            Button applyBtn = new Button(a);
            applyBtn.setText("应用");
            styleSettingsBorderedButton(a, applyBtn);
            applyBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            applyBtn.setPadding(dp(a, 12), 0, dp(a, 12), 0);
            applyBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (applyNavTimeoutInput(a, et, true)) refreshMenuSettingsTexts(a, d1, d2);
                }
            });
            timeRow.addView(applyBtn, new LinearLayout.LayoutParams(-2, dp(a, 42)));
            card2.addView(timeRow);

            LinearLayout presetRow = new LinearLayout(a);
            presetRow.setOrientation(LinearLayout.HORIZONTAL);
            presetRow.setGravity(Gravity.CENTER_VERTICAL);
            final long[] presets = new long[]{1L, 3L, 5L, 10L, 30L};
            for (int i = 0; i < presets.length; i++) {
                final long pv = presets[i];
                Button pb = new Button(a);
                pb.setText(pv + "秒");
                styleSettingsBorderedButton(a, pb);
                pb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                pb.setPadding(dp(a, 2), 0, dp(a, 2), 0);
                bp_fix(pb);
                pb.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        et.setText(String.valueOf(pv));
                        try { et.setSelection(et.getText().length()); } catch (Throwable ignore) {}
                        NavAutoHide.setTimeoutSec(a, pv);
                        refreshMenuSettingsTexts(a, d1, d2);
                    }
                });
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, dp(a, 32), 1f);
                plp.leftMargin = i == 0 ? 0 : dp(a, 5);
                presetRow.addView(pb, plp);
            }
            LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(-1, -2);
            prlp.topMargin = dp(a, 8);
            card2.addView(presetRow, prlp);
            LinearLayout.LayoutParams c2lp = new LinearLayout.LayoutParams(-1, -2);
            c2lp.bottomMargin = dp(a, 10);
            content.addView(card2, c2lp);

            // 3. 全屏模式（与主题设置融合）
            LinearLayout card3 = new LinearLayout(a);
            card3.setOrientation(LinearLayout.VERTICAL);
            card3.setPadding(dp(a, 13), dp(a, 11), dp(a, 13), dp(a, 10));
            card3.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
            LinearLayout row3 = new LinearLayout(a);
            row3.setOrientation(LinearLayout.HORIZONTAL);
            row3.setGravity(Gravity.CENTER_VERTICAL);
            TextView t3 = new TextView(a);
            t3.setText("全屏模式");
            t3.setTextColor(UiGlass.textPrimary());
            t3.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            t3.setTypeface(null, android.graphics.Typeface.BOLD);
            row3.addView(t3, new LinearLayout.LayoutParams(0, -2, 1f));
            final Switch swFull = new Switch(a);
            styleGraySwitch(swFull);
            swFull.setChecked(NavAutoHide.isFullscreen(a));
            row3.addView(swFull, new LinearLayout.LayoutParams(-2, -2));
            card3.addView(row3);
            final TextView d3 = new TextView(a);
            d3.setTextColor(UiGlass.textSecondary());
            d3.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            d3.setPadding(0, dp(a, 5), 0, 0);
            card3.addView(d3);
            LinearLayout.LayoutParams c3lp = new LinearLayout.LayoutParams(-1, -2);
            c3lp.bottomMargin = dp(a, 10);
            content.addView(card3, c3lp);

            // 4. UI 设置（11.3.9 新增）：统一调节所有原生 Java / XML UI 的不透明度与毛玻璃模糊度
            LinearLayout card4 = new LinearLayout(a);
            card4.setOrientation(LinearLayout.VERTICAL);
            card4.setPadding(dp(a, 13), dp(a, 11), dp(a, 13), dp(a, 10));
            card4.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
            TextView t4 = new TextView(a);
            t4.setText("UI 设置");
            t4.setTextColor(UiGlass.textPrimary());
            t4.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            t4.setTypeface(null, android.graphics.Typeface.BOLD);
            card4.addView(t4);
            TextView d4 = new TextView(a);
            d4.setText("统一调节底部导航栏、快捷菜单、所有弹窗、设置页、标签页的背景不透明度与毛玻璃模糊度，默认均为 5%。");
            d4.setTextColor(UiGlass.textSecondary());
            d4.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            d4.setPadding(0, dp(a, 4), 0, dp(a, 8));
            card4.addView(d4);
            Button openUi = new Button(a);
            openUi.setText("打开 UI 设置");
            styleSettingsBorderedButton(a, openUi);
            openUi.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            openUi.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try { dlg.dismiss(); } catch (Throwable ignore) {}
                    showUiSettingsDialog(a);
                }
            });
            card4.addView(openUi, new LinearLayout.LayoutParams(-1, dp(a, 40)));
            content.addView(card4, new LinearLayout.LayoutParams(-1, -2));

            refreshMenuSettingsTexts(a, d1, d2);
            try {
                d3.setText(NavAutoHide.isFullscreen(a)
                        ? "已开启：底栏立即隐藏、不走计时器；在网页上长按 3 秒才重新唤出底栏（滑动页面不会唤出）。"
                        : "未开启：按自动隐藏设置工作，无操作超时后收起底栏。");
            } catch (Throwable ignore) {}

            swAuto.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    NavAutoHide.setAutoHideEnabled(a, isChecked);
                    refreshMenuSettingsTexts(a, d1, d2);
                }
            });
            swFull.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    NavAutoHide.setFullscreen(a, isChecked);
                    try {
                        d3.setText(isChecked
                                ? "已开启：底栏立即隐藏、不走计时器；在网页上长按 3 秒才重新唤出底栏（滑动页面不会唤出）。"
                                : "未开启：按自动隐藏设置工作，无操作超时后收起底栏。");
                    } catch (Throwable ignore) {}
                    refreshMenuSettingsTexts(a, d1, d2);
                }
            });

            et.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) {
                    try {
                        String raw = s == null ? "" : s.toString().trim();
                        if (raw.length() == 0) return;
                        long v = Long.parseLong(raw);
                        if (v < 1L) return;
                        NavAutoHide.setTimeoutSec(a, v);
                        refreshMenuSettingsTexts(a, d1, d2);
                    } catch (Throwable ignore) {}
                }
            });

            root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            Button doneBtn = new Button(a);
            doneBtn.setText("完成");
            styleSettingsBorderedButton(a, doneBtn);
            doneBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            doneBtn.setTypeface(null, android.graphics.Typeface.BOLD);
            doneBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (applyNavTimeoutInput(a, et, false)) {
                        try { dlg.dismiss(); } catch (Throwable ignore) {}
                    } else {
                        applyNavTimeoutInput(a, et, true);
                    }
                }
            });
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 44));
            dlp.topMargin = dp(a, 12);
            root.addView(doneBtn, dlp);

            dlg.setContentView(root);
            Window win = dlg.getWindow();
            if (win != null) {
                win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                WindowManager.LayoutParams lp = win.getAttributes();
                int sw = a.getResources().getDisplayMetrics().widthPixels;
                int sh = a.getResources().getDisplayMetrics().heightPixels;
                lp.width = (int) Math.min(sw * 0.92f, dp(a, 420));
                lp.height = (int) (sh * 0.80f);
                lp.dimAmount = 0.55f;
                win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                win.setAttributes(lp);
            }
            dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                @Override public void onDismiss(android.content.DialogInterface dialog) {
                    try { applyNavTimeoutInput(a, et, false); } catch (Throwable ignore) {}
                    try { NavAutoHide.endHold(a); } catch (Throwable ignore) {}
                }
            });
            NavAutoHide.beginHold(a);
            dlg.show();
            try { UiGlass.applyWindowBlur(dlg); } catch (Throwable ignore) {}
        } catch (Throwable t) {
            toast(a, "主题设置打开失败：" + String.valueOf(t.getMessage()));
            try { NavAutoHide.endHold(a); } catch (Throwable ignore) {}
        }
    }

    /** 11.3.16：基调色/自动取色变化后，清掉缓存的上拉快捷菜单，下次打开按新颜色重建。 */
    public static void onBaseColorChanged() {
        try {
            List<Activity> keys = new ArrayList<Activity>(QUICK_PANELS.keySet());
            for (Activity a : keys) {
                try {
                    View p = QUICK_PANELS.get(a);
                    // 当前正打开的快捷菜单：原地重上色，保持打开，不要求用户重新点底栏；隐藏的缓存菜单直接销毁重建。
                    if (p != null && p.getVisibility() == View.VISIBLE && p.getParent() != null) {
                        try { UiGlass.applyTreeSurfaces(p); UiGlass.retintTree(p); p.invalidate(); } catch (Throwable ignore) {}
                        continue;
                    }
                    if (p != null && p.getParent() instanceof ViewGroup) {
                        ((ViewGroup) p.getParent()).removeView(p);
                    }
                    QUICK_PANELS.remove(a);
                    if (a != null) { try { NavAutoHide.setQuickPanelOpen(a, false); } catch (Throwable ignore) {} }
                } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
    }

    /** 11.3.16：UI 设置 —— 卡片不透明度（默认 50%，模糊度固定 5% 不调）、UI 基调色色盘、自动适配网页颜色。 */
    public static void showUiSettingsDialog(final Activity a) {
        if (a == null || a.isFinishing()) return;
        try {
            UiGlass.init(a);
            final Dialog dlg = new Dialog(a);
            final LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dp(a, 18), dp(a, 16), dp(a, 18), dp(a, 14));
            root.setBackground(UiGlass.roundedDrawable(a, 20f, true));
            root.setElevation(dp(a, 8));

            LinearLayout header = new LinearLayout(a);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = new TextView(a);
            title.setText("UI 设置");
            title.setTextColor(UiGlass.textPrimary());
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView closeBtn = new TextView(a);
            closeBtn.setText("×");
            closeBtn.setTextColor(UiGlass.textSecondary());
            closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
            closeBtn.setGravity(Gravity.CENTER);
            closeBtn.setClickable(true);
            closeBtn.setPadding(dp(a, 8), dp(a, 2), dp(a, 8), dp(a, 4));
            closeBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { try { dlg.dismiss(); } catch (Throwable ignore) {} }
            });
            header.addView(closeBtn, new LinearLayout.LayoutParams(dp(a, 38), dp(a, 38)));
            root.addView(header);

            TextView sub = new TextView(a);
            sub.setText("卡片默认黑色、不透明度默认 50%，模糊度固定 5%。在下面调不透明度、用色盘改整体 UI 基调色；开启自动适配后会实时读取网页主色（占比最多的元素颜色，明度 -20%/偏暗 +20%），并一直保持开启。");
            sub.setTextColor(UiGlass.textSecondary());
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            sub.setPadding(0, dp(a, 2), 0, dp(a, 10));
            root.addView(sub);

            ScrollView sv = new ScrollView(a);
            LinearLayout content = new LinearLayout(a);
            content.setOrientation(LinearLayout.VERTICAL);

            // 1. 界面不透明度
            LinearLayout cardO = new LinearLayout(a);
            cardO.setOrientation(LinearLayout.VERTICAL);
            cardO.setPadding(dp(a, 13), dp(a, 11), dp(a, 13), dp(a, 10));
            cardO.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
            LinearLayout rowO = new LinearLayout(a);
            rowO.setOrientation(LinearLayout.HORIZONTAL);
            rowO.setGravity(Gravity.CENTER_VERTICAL);
            TextView tO = new TextView(a);
            tO.setText("毛玻璃卡片不透明度");
            tO.setTextColor(UiGlass.textPrimary());
            tO.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            tO.setTypeface(null, android.graphics.Typeface.BOLD);
            rowO.addView(tO, new LinearLayout.LayoutParams(0, -2, 1f));
            final TextView valO = new TextView(a);
            valO.setTextColor(UiGlass.textAccent());
            valO.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            rowO.addView(valO);
            cardO.addView(rowO);
            final SeekBar sbO = new SeekBar(a);
            sbO.setMax(100);
            styleGlassSeekBar(sbO);
            sbO.setProgress(UiGlass.opacityPercent());
            LinearLayout.LayoutParams solp = new LinearLayout.LayoutParams(-1, dp(a, 36));
            solp.topMargin = dp(a, 4);
            cardO.addView(sbO, solp);
            TextView dO = new TextView(a);
            dO.setText("默认 50%。滑条调的是模糊卡片本身的不透明度：0% 全透，100% 不透明；卡片用一次性静态模糊图，不持续渲染计算。");
            dO.setTextColor(UiGlass.textSecondary());
            dO.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            cardO.addView(dO);
            LinearLayout.LayoutParams colp = new LinearLayout.LayoutParams(-1, -2);
            colp.bottomMargin = dp(a, 10);
            content.addView(cardO, colp);

            // 2. UI 基调色（色盘）
            LinearLayout cardC = new LinearLayout(a);
            cardC.setOrientation(LinearLayout.VERTICAL);
            cardC.setPadding(dp(a, 13), dp(a, 11), dp(a, 13), dp(a, 12));
            cardC.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
            LinearLayout rowC = new LinearLayout(a);
            rowC.setOrientation(LinearLayout.HORIZONTAL);
            rowC.setGravity(Gravity.CENTER_VERTICAL);
            TextView tC = new TextView(a);
            tC.setText("UI 基调色");
            tC.setTextColor(UiGlass.textPrimary());
            tC.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            tC.setTypeface(null, android.graphics.Typeface.BOLD);
            rowC.addView(tC, new LinearLayout.LayoutParams(0, -2, 1f));
            final TextView valC = new TextView(a);
            valC.setTextColor(UiGlass.textAccent());
            valC.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            rowC.addView(valC);
            cardC.addView(rowC);

            LinearLayout rowP = new LinearLayout(a);
            rowP.setOrientation(LinearLayout.HORIZONTAL);
            rowP.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rplp = new LinearLayout.LayoutParams(-1, -2);
            rplp.topMargin = dp(a, 9);
            final View preview = new View(a);
            LinearLayout.LayoutParams pvlp = new LinearLayout.LayoutParams(dp(a, 34), dp(a, 34));
            pvlp.rightMargin = dp(a, 10);
            rowP.addView(preview, pvlp);

            final int[] presets = new int[]{
                    0xFF000000, 0xFFFFFFFF, 0xFF2B2D31, 0xFF2F6BFF,
                    0xFF00A8A8, 0xFF2E9E5B, 0xFFF08A24, 0xFFE5484D
            };
            final View[] swatches = new View[presets.length];
            final android.widget.HorizontalScrollView presetScroll = new android.widget.HorizontalScrollView(a);
            presetScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout swRow = new LinearLayout(a);
            swRow.setOrientation(LinearLayout.HORIZONTAL);
            swRow.setGravity(Gravity.CENTER_VERTICAL);
            for (int i = 0; i < presets.length; i++) {
                final int pc = presets[i];
                View sw = new View(a);
                sw.setBackground(ovalSwatch(pc, a));
                sw.setElevation(dp(a, 1));
                LinearLayout.LayoutParams swlp = new LinearLayout.LayoutParams(dp(a, 30), dp(a, 30));
                swlp.leftMargin = dp(a, 2);
                swlp.rightMargin = dp(a, 6);
                swRow.addView(sw, swlp);
                swatches[i] = sw;
            }
            presetScroll.addView(swRow);
            rowP.addView(presetScroll, new LinearLayout.LayoutParams(0, -2, 1f));
            cardC.addView(rowP, rplp);

            final UiColorWheel wheel = new UiColorWheel(a);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, dp(a, 186));
            wlp.topMargin = dp(a, 10);
            wlp.gravity = Gravity.CENTER_HORIZONTAL;
            cardC.addView(wheel, wlp);

            TextView dC = new TextView(a);
            dC.setText("默认黑色。拖色盘（外圈选色相、内方块选浓淡明暗）或点上面的色块，整体 UI 的底色/基调色——卡片、底栏、菜单、弹窗、文字强调色都会跟着变。文字和图标只用纯黑或纯白：检测网页里占比最多的文字颜色（白色文字→白色，其他颜色→黑色），如果它和提取出的基调色太接近、看不清，会自动反转成对比更清楚的黑/白。自动适配开启时色盘锁定为备用色，关闭自动适配后恢复手动调色。");
            dC.setTextColor(UiGlass.textSecondary());
            dC.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            LinearLayout.LayoutParams dclp = new LinearLayout.LayoutParams(-1, -2);
            dclp.topMargin = dp(a, 6);
            cardC.addView(dC, dclp);
            LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(-1, -2);
            cclp.bottomMargin = dp(a, 10);
            content.addView(cardC, cclp);

            // 3. 自动适配网页颜色（默认关闭）
            LinearLayout cardA = new LinearLayout(a);
            cardA.setOrientation(LinearLayout.VERTICAL);
            cardA.setPadding(dp(a, 13), dp(a, 11), dp(a, 13), dp(a, 10));
            cardA.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
            LinearLayout rowA = new LinearLayout(a);
            rowA.setOrientation(LinearLayout.HORIZONTAL);
            rowA.setGravity(Gravity.CENTER_VERTICAL);
            TextView tA = new TextView(a);
            tA.setText("自动适配网页颜色");
            tA.setTextColor(UiGlass.textPrimary());
            tA.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            tA.setTypeface(null, android.graphics.Typeface.BOLD);
            rowA.addView(tA, new LinearLayout.LayoutParams(0, -2, 1f));
            final Switch swAuto = new Switch(a);
            styleGraySwitch(swAuto);
            swAuto.setChecked(UiGlass.autoThemeEnabled());
            rowA.addView(swAuto);
            cardA.addView(rowA);
            TextView dA = new TextView(a);
            dA.setText("默认开启。自动实时读取当前页面里颜色占比最多/数量最多的元素颜色作为 UI 基调色，并把这颜色的明度降低 20%（颜色偏暗则提高 20%）来融入网页；同时检测画面中占比最多的文字颜色来决定 UI 文字和图标用黑还是白，两者太接近时自动黑白反转。提取成功后立即生效，无需再点击底部导航栏。开启后一直保持到你自己手动关闭；关闭后回到你手动选的颜色。");
            dA.setTextColor(UiGlass.textSecondary());
            dA.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            dA.setPadding(0, dp(a, 5), 0, 0);
            cardA.addView(dA);
            content.addView(cardA, new LinearLayout.LayoutParams(-1, -2));

            sv.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            final boolean[] syncing = new boolean[1];
            final Runnable refreshOpacity = new Runnable() {
                @Override public void run() {
                    try {
                        int p = UiGlass.opacityPercent();
                        valO.setText(p + "%" + (p == UiGlass.DEFAULT_OPACITY ? "（默认）" : ""));
                        valO.setTextColor(UiGlass.textAccent());
                    } catch (Throwable ignore) {}
                }
            };
            final Runnable updateColors = new Runnable() {
                @Override public void run() {
                    try {
                        int cur = UiGlass.currentBaseColor();
                        String hex = String.format(Locale.US, "#%06X", (cur & 0xFFFFFF));
                        boolean auto = UiGlass.autoThemeEnabled();
                        valC.setText(hex + (auto ? " · 自动" : ""));
                        valC.setTextColor(UiGlass.textAccent());
                        preview.setBackground(ovalPreview(cur, a));
                        if (swAuto.isChecked() != auto) {
                            boolean old = syncing[0];
                            syncing[0] = true;
                            try { swAuto.setChecked(auto); } catch (Throwable ignore) {}
                            syncing[0] = old;
                        }
                        if (wheel.getColor() != cur) {
                            boolean old = syncing[0];
                            syncing[0] = true;
                            try { wheel.setColor(cur); } catch (Throwable ignore) {}
                            syncing[0] = old;
                        }
                        // 自动适配开启时锁住手动色盘/色块，避免误触关掉自动适配；关闭后恢复手动。
                        boolean manualEnabled = !auto;
                        float ma = manualEnabled ? 1f : 0.38f;
                        try { wheel.setEnabled(manualEnabled); wheel.setAlpha(ma); } catch (Throwable ignore) {}
                        try { presetScroll.setAlpha(manualEnabled ? 1f : 0.55f); } catch (Throwable ignore) {}
                        for (View sw : swatches) {
                            try { sw.setEnabled(manualEnabled); sw.setAlpha(ma); } catch (Throwable ignore) {}
                        }
                    } catch (Throwable ignore) {}
                }
            };
            UiGlass.setThemeListener(updateColors);

            wheel.setOnColorChangedListener(new UiColorWheel.OnColorChangedListener() {
                @Override public void onColorChanged(int color) {
                    if (syncing[0]) return;
                    if (UiGlass.autoThemeEnabled()) return; // 开启自动适配后不会被选色关掉
                    UiGlass.setBaseColor(a, color);
                }
            });
            for (int i = 0; i < swatches.length; i++) {
                final int pc = presets[i];
                swatches[i].setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (syncing[0]) return;
                        if (UiGlass.autoThemeEnabled()) return; // 开启自动适配后不会被选色关掉
                        UiGlass.setBaseColor(a, pc);
                    }
                });
            }
            swAuto.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    if (syncing[0]) return;
                    UiGlass.setAutoThemeEnabled(a, isChecked);
                    if (isChecked) {
                        toast(a, "已开启自动适配：实时读取当前网页主色（明度 -20%，偏暗 +20%）");
                        try { UiGlass.extractFromCurrentTab(a); } catch (Throwable ignore) {}
                    } else {
                        toast(a, "已关闭自动适配：恢复你手动选的基调色");
                    }
                }
            });

            refreshOpacity.run();
            updateColors.run();

            LinearLayout foot = new LinearLayout(a);
            foot.setOrientation(LinearLayout.HORIZONTAL);
            Button reset = new Button(a);
            reset.setText("恢复默认（50% / 黑色）");
            styleSettingsBorderedButton(a, reset);
            reset.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            reset.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    boolean old = syncing[0];
                    syncing[0] = true;
                    UiGlass.resetDefaults(a);
                    try { sbO.setProgress(UiGlass.DEFAULT_OPACITY); } catch (Throwable ignore) {}
                    try { swAuto.setChecked(true); } catch (Throwable ignore) {}
                    try { wheel.setColor(UiGlass.DEFAULT_BASE_COLOR); } catch (Throwable ignore) {}
                    syncing[0] = old;
                    refreshOpacity.run();
                    updateColors.run();
                    toast(a, "已恢复默认：不透明度 50%，基调色黑色，自动适配开启");
                }
            });
            Button done = new Button(a);
            done.setText("完成");
            styleSettingsBorderedButton(a, done);
            done.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            done.setTypeface(null, android.graphics.Typeface.BOLD);
            done.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { try { dlg.dismiss(); } catch (Throwable ignore) {} }
            });
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(a, 44), 1.15f);
            rlp.rightMargin = dp(a, 8);
            foot.addView(reset, rlp);
            foot.addView(done, new LinearLayout.LayoutParams(0, dp(a, 44), 0.85f));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
            flp.topMargin = dp(a, 12);
            root.addView(foot, flp);

            sbO.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (!fromUser) return;
                    UiGlass.setOpacityPercent(a, progress);
                    refreshOpacity.run();
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });

            dlg.setContentView(root);
            Window win = dlg.getWindow();
            if (win != null) {
                win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                WindowManager.LayoutParams lp = win.getAttributes();
                int sw = a.getResources().getDisplayMetrics().widthPixels;
                int sh = a.getResources().getDisplayMetrics().heightPixels;
                lp.width = (int) Math.min(sw * 0.92f, dp(a, 420));
                lp.height = (int) (sh * 0.86f);
                lp.dimAmount = 0.55f;
                lp.gravity = Gravity.CENTER;
                win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                win.setAttributes(lp);
            }
            dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                @Override public void onDismiss(android.content.DialogInterface dialog) {
                    try { UiGlass.setThemeListener(null); } catch (Throwable ignore) {}
                }
            });
            dlg.show();
            try { UiGlass.applyWindowBlur(dlg); } catch (Throwable ignore) {}
            try { UiGlass.refreshAll(); } catch (Throwable ignore) {}
            updateColors.run();
        } catch (Throwable t) {
            try { UiGlass.setThemeListener(null); } catch (Throwable ignore) {}
            toast(a, "UI 设置打开失败：" + String.valueOf(t.getMessage()));
        }
    }

    private static Drawable ovalPreview(int color, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xFF000000 | color);
        g.setStroke(Math.max(1, dp(c, 1.2f)), UiGlass.isLightBase() ? 0x44000000 : 0x66FFFFFF);
        return g;
    }

    private static Drawable ovalSwatch(int color, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xFF000000 | color);
        g.setStroke(Math.max(1, dp(c, 1.3f)), 0x66FFFFFF);
        return g;
    }

    private static void styleGlassSeekBar(SeekBar sb) {
        if (sb == null) return;
        try {
            sb.setProgressTintList(ColorStateList.valueOf(UiGlass.textAccent()));
            sb.setThumbTintList(ColorStateList.valueOf(UiGlass.textPrimary()));
            sb.setProgressBackgroundTintList(ColorStateList.valueOf(UiGlass.isLightBase() ? 0x33000000 : 0x33FFFFFF));
            try { sb.setSplitTrack(false); } catch (Throwable ignore) {}
            sb.setPadding(0, 0, 0, 0);
        } catch (Throwable ignore) {}
    }

    private static void bp_fix(Button b) {
        if (b == null) return;
        try { b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0); } catch (Throwable ignore) {}
    }

    private static void refreshMenuSettingsTexts(Activity a, TextView d1, TextView d2) {
        try {
            long sec = NavAutoHide.getTimeoutSec(a);
            boolean on = NavAutoHide.isAutoHideEnabled(a);
            if (d2 != null) d2.setText("无人操作超过设定时间后自动隐藏；最低 1 秒，最高不设上限（当前 " + sec + " 秒，默认 5 秒）。");
            if (d1 != null) d1.setText(on
                    ? "默认开启：无操作超过 " + sec + " 秒后自动收起，滑动页面或触摸时再次显现。"
                    : "已关闭：底部导航栏始终显示，不会自动收起。");
        } catch (Throwable ignore) {}
    }

    private static boolean applyNavTimeoutInput(Activity a, EditText et, boolean notify) {
        try {
            String raw = et == null || et.getText() == null ? "" : et.getText().toString().trim();
            if (raw.length() == 0) {
                if (notify) toast(a, "请输入隐藏触发时间");
                return false;
            }
            long v;
            try { v = Long.parseLong(raw); } catch (Throwable t) {
                if (notify) toast(a, "请输入有效数字");
                return false;
            }
            if (v < 1L) {
                if (notify) toast(a, "最低 1 秒");
                return false;
            }
            NavAutoHide.setTimeoutSec(a, v);
            if (notify) toast(a, "隐藏触发时间已设为 " + v + " 秒");
            return true;
        } catch (Throwable ignore) {
            return false;
        }
    }

    private static void styleGraySwitch(Switch sw) {
        if (sw == null) return;
        try {
            sw.setShowText(false);
            sw.setTextColor(UiGlass.textPrimary());
            sw.setPadding(0, 0, 0, 0);
            int onCol = UiGlass.textAccent();
            int offCol = UiGlass.textSecondary();
            sw.setThumbTintList(new ColorStateList(
                    new int[][]{ new int[]{android.R.attr.state_checked}, new int[0] },
                    new int[]{onCol, offCol}));
            sw.setTrackTintList(new ColorStateList(
                    new int[][]{ new int[]{android.R.attr.state_checked}, new int[0] },
                    new int[]{withAlpha(onCol, 0x88), withAlpha(offCol, 0x44)}));
        } catch (Throwable ignore) {}
    }

    private static void rebuildCommonEntries(Activity a, Dialog d) {
        try {
            if (d == null || d.getWindow() == null) return;
            TextView title = null;
            List<View> all = new ArrayList<View>();
            collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                if (v instanceof TextView && "常用入口".equals(textOf(v).trim())) { title = (TextView) v; break; }
            }
            if (title == null) {
                for (View v : all) {
                    if (v instanceof TextView && textOf(v).contains("常用入口")) { title = (TextView) v; break; }
                }
            }
            if (title == null || !(title.getParent() instanceof ViewGroup)) return;
            ViewGroup card = (ViewGroup) title.getParent();
            List<Button> probe = new ArrayList<Button>();
            collectButtons(card, probe);
            int climb = 0;
            while (probe.size() < 2 && card.getParent() instanceof ViewGroup && climb < 2
                    && !(card.getParent() instanceof ScrollView)) {
                card = (ViewGroup) card.getParent();
                probe.clear();
                collectButtons(card, probe);
                climb++;
            }
            final List<Button> buttons = new ArrayList<Button>();
            collectButtons(card, buttons);
            // 网页端现已直接访问站点，移除设置里已无意义的"网页同步 / 回滚"入口
            for (int bi = buttons.size() - 1; bi >= 0; bi--) {
                String bl = textOf(buttons.get(bi));
                if (bl.contains("网页同步") || bl.contains("回滚")) buttons.remove(bi);
            }
            if (buttons.isEmpty()) return;
            Button accelEntry = new Button(a);
            accelEntry.setText("开启VPN");
            accelEntry.setTag("sl_accel_entry");
            accelEntry.setAllCaps(false);
            accelEntry.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openAccelerator(a); }
            });
            buttons.add(accelEntry);
            boolean hasMenuSettingsEntry = false;
            for (Button eb : buttons) {
                String ebt = textOf(eb);
                if (ebt.contains("主题设置") || ebt.contains("菜单设置")) { hasMenuSettingsEntry = true; break; }
            }
            if (!hasMenuSettingsEntry) {
                Button menuEntry = new Button(a);
                menuEntry.setText("主题设置");
                menuEntry.setTag("sl_menu_settings_entry");
                menuEntry.setAllCaps(false);
                menuEntry.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { showMenuSettingsDialog(a); }
                });
                buttons.add(menuEntry);
            }

            // 合并重复/同类入口：设置里只保留一个总入口，点进去再选原功能
            final List<Button> mergePool = new ArrayList<Button>(buttons);
            final Set<Button> mergeConsumed = new HashSet<Button>();
            Button mergeInput = makeMergedEntry(a, "输入法", new String[][]{
                    {"输入法 DIY", "输入法 DIY"},
                    {"资源库输入法", "资源库输入法"},
                    {"输入法外观", "输入法外观"}
            }, mergePool, buttons, mergeConsumed);
            if (mergeInput != null) buttons.add(mergeInput);
            Button mergePet = makeMergedEntry(a, "桌宠", new String[][]{
                    {"桌宠设置", "桌宠设置"},
                    {"桌宠", "桌宠"}
            }, mergePool, buttons, mergeConsumed);
            if (mergePet != null) buttons.add(mergePet);
            Button mergeBrowser = makeMergedEntry(a, "浏览器", new String[][]{
                    {"内置浏览器", "内置浏览器"},
                    {"外部浏览器", "外部浏览器"},
                    {"浏览器内核信息", "内核信息 / 自适应"}
            }, mergePool, buttons, mergeConsumed);
            if (mergeBrowser != null) buttons.add(mergeBrowser);
            Button mergeSound = makeMergedEntry(a, "音效", new String[][]{
                    {"音效管理", "音效管理"},
                    {"白噪音与音量", "白噪音"}
            }, mergePool, buttons, mergeConsumed);
            if (mergeSound != null) buttons.add(mergeSound);

            boolean hasTavern = false, hasEdition = false;
            for (Button b : buttons) {
                String bt = textOf(b);
                if (bt.contains("巳泷酒馆")) hasTavern = true;
                if (bt.contains("完整版") || bt.contains("轻量版")) hasEdition = true;
            }
            if (!hasTavern) {
                Button tavernEntry = new Button(a);
                tavernEntry.setText("巳泷酒馆");
                tavernEntry.setAllCaps(false);
                tavernEntry.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { openTavern(a); }
                });
                buttons.add(tavernEntry);
            }
            if (!hasEdition) {
                Button editionEntry = new Button(a);
                editionEntry.setText("完整版 / 轻量版");
                editionEntry.setAllCaps(false);
                editionEntry.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { try { SilongEdition.showEditionDialog(a); } catch (Throwable ignore) {} }
                });
                buttons.add(editionEntry);
            }

            // 10.7.1：原生设置功能中心（更新极速下载 / 原生下载引擎 / 安全 / 互控 / 本地模型）直接写入 Java 原生
            Button nativeCenterEntry = new Button(a);
            nativeCenterEntry.setText("原生设置");
            nativeCenterEntry.setTag("sl_native_center");
            nativeCenterEntry.setAllCaps(false);
            nativeCenterEntry.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { try { SilongNativeCenter.open(a); } catch (Throwable ignore) {} }
            });
            buttons.add(nativeCenterEntry);

            // 11.3.9：设置页常用入口也直接提供「UI 设置」（不透明度 / 毛玻璃模糊度）
            Button uiGlassEntry = new Button(a);
            uiGlassEntry.setText("UI设置");
            uiGlassEntry.setTag("sl_ui_settings");
            uiGlassEntry.setAllCaps(false);
            uiGlassEntry.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try { d.dismiss(); } catch (Throwable ignore) {}
                    showUiSettingsDialog(a);
                }
            });
            buttons.add(uiGlassEntry);

            // 10.7.2：更新与提醒（检查新版本 / 弱提醒 / 强提醒 / 静默更新）
            Button updateEntry = new Button(a);
            updateEntry.setText("更新与提醒");
            updateEntry.setTag("sl_update_entry");
            updateEntry.setAllCaps(false);
            updateEntry.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { try { SilongUpdateHelper.openUpdatePanel(a); } catch (Throwable ignore) {} }
            });
            buttons.add(updateEntry);

            // 按确认结果移除低频入口 HentaiPark（巳泷桌面、终端保留）
            for (int bi = buttons.size() - 1; bi >= 0; bi--) {
                if (textOf(buttons.get(bi)).trim().startsWith("HentaiPark")) buttons.remove(bi);
            }

            // 稳定排序：常用功能在前，未知项保持原顺序；同时记住原始完整名称用于排序匹配
            final List<Button> original = new ArrayList<Button>(buttons);
            final java.util.Map<Button, String> origLabels = new java.util.HashMap<Button, String>();
            for (Button ob : buttons) origLabels.put(ob, textOf(ob));
            final java.util.Map<Button, Integer> origOrder = new java.util.HashMap<Button, Integer>();
            for (int oi = 0; oi < original.size(); oi++) origOrder.put(original.get(oi), oi);
            Collections.sort(buttons, new Comparator<Button>() {
                @Override public int compare(Button x, Button y) {
                    String lx = origLabels.get(x), ly = origLabels.get(y);
                    int rx = commonRank(lx), ry = commonRank(ly);
                    if (rx != ry) return rx < ry ? -1 : 1;
                    int ox = origOrder.containsKey(x) ? origOrder.get(x) : 0;
                    int oy = origOrder.containsKey(y) ? origOrder.get(y) : 0;
                    return ox - oy;
                }
            });

            // 记录按钮旧行并移除按钮
            Set<ViewGroup> oldRows = new HashSet<ViewGroup>();
            // 被合并掉的原按钮和 HentaiPark 不在新列表里，也要从旧行摘掉，避免旧行残留
            for (Button ob : mergePool) {
                if (buttons.contains(ob)) continue;
                if (ob.getParent() instanceof ViewGroup) {
                    ViewGroup par = (ViewGroup) ob.getParent();
                    oldRows.add(par);
                    try { par.removeView(ob); } catch (Throwable ignore) {}
                }
            }
            for (Button b : buttons) {
                if (b.getParent() instanceof ViewGroup) {
                    ViewGroup par = (ViewGroup) b.getParent();
                    oldRows.add(par);
                    try { par.removeView(b); } catch (Throwable ignore) {}
                }
            }
            // 整行移除按钮旧容器（即使行里残留说明文字也一并清掉，避免旧解释段落占位）
            for (ViewGroup row : oldRows) {
                try {
                    if (row != card && row.getParent() instanceof ViewGroup) ((ViewGroup) row.getParent()).removeView(row);
                } catch (Throwable ignore) {}
            }
            // 清理卡片里除标题外的旧说明文字与空壳
            for (int i = card.getChildCount() - 1; i >= 0; i--) {
                View ch = card.getChildAt(i);
                if (ch == title) continue;
                if (ch instanceof TextView) {
                    card.removeViewAt(i);
                } else if (ch instanceof ViewGroup && allChildrenEmpty((ViewGroup) ch)) {
                    card.removeViewAt(i);
                }
            }

            card.setBackground(null);
            card.setElevation(0f);
            card.setPadding(dp(a, 2), dp(a, 2), dp(a, 2), dp(a, 2));
            if (title != null) {
                title.setTextColor(UiGlass.textAccent());
                title.getPaint().setFakeBoldText(true);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                try {
                    ViewGroup.LayoutParams tlp = title.getLayoutParams();
                    if (tlp instanceof LinearLayout.LayoutParams) {
                        ((LinearLayout.LayoutParams) tlp).bottomMargin = dp(a, 8);
                        title.setLayoutParams(tlp);
                    }
                } catch (Throwable ignore) {}
            }

            int n = buttons.size();
            int idx = 0;
            while (idx < n) {
                int count = Math.min(3, n - idx);
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER);
                row.setWeightSum(3);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.setMargins(0, dp(a, 1), 0, dp(a, 1));
                row.setLayoutParams(rlp);
                for (int j = 0; j < count; j++) {
                    Button b = buttons.get(idx + j);
                    String orig = origLabels.containsKey(b) ? origLabels.get(b) : textOf(b);
                    b.setText(shortEntryLabel(orig));
                    styleEntryButton(a, b);
                    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(a, 40), 1f);
                    blp.setMargins(dp(a, 1), 0, dp(a, 1), 0);
                    row.addView(b, blp);
                }
                card.addView(row, rlp);
                idx += count;
            }
        } catch (Throwable ignore) {}
    }

    private static boolean allChildrenEmpty(ViewGroup g) {
        if (g == null) return true;
        for (int i = 0; i < g.getChildCount(); i++) {
            View ch = g.getChildAt(i);
            if (ch == null || ch.getVisibility() == View.GONE) continue;
            if (ch instanceof Button) return false;
            if (ch instanceof ViewGroup) {
                if (!allChildrenEmpty((ViewGroup) ch)) return false;
            } else if (textOf(ch).trim().length() > 0) {
                return false;
            }
        }
        return true;
    }

    private static void updateSettingsCopy(Dialog d) {
        try {
            if (d == null || d.getWindow() == null) return;
            List<View> all = new ArrayList<View>();
            collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                if (!(v instanceof TextView)) continue;
                String s = textOf(v);
                String ns = s;
                if (s.contains("开源规则：EasyList") || s.startsWith("开源规则：")) {
                    ns = "内置 12 个广告订阅源，自动更新";
                } else if (s.contains("当前已加载") && s.contains("条广告域名规则")) {
                    ns = s.replace("首次启动会在后台自动同步，之后每 3 天自动更新。", "首次启动后台自动同步，之后每 3 天自动更新；另内置 300+ 常见广告域名与增强元素规则，离线即时生效。");
                } else if (s.contains("10.2.0")) {
                    ns = s.replace("10.2.0", "10.3.0");
                } else if (s.contains("激进（页面广告全清）")) {
                    ns = s.replace("激进（页面广告全清）", "全屏蔽（页面广告与元素全清）");
                }
                if (!ns.equals(s)) ((TextView) v).setText(ns);
            }
        } catch (Throwable ignore) {}
    }

    // ================================================================ 10.8.5 设置页三级分类（大分类 → 子分类 → 详细功能）

    private static class SettingsSub {
        String title; String summary; String[] keys;
        SettingsSub(String t, String s, String[] k) { title = t; summary = s; keys = k; }
    }
    private static class SettingsCat {
        String title; String desc; List<SettingsSub> subs = new ArrayList<SettingsSub>();
        SettingsCat(String t, String desc) { this.title = t; this.desc = desc; }
    }
    private static class SettingsVals {
        String key; View view;
        SettingsVals(String k, View v) { key = k; view = v; }
    }

    private static Drawable settingsBg(int fill, int stroke, int radius, Context c) {
        // 11.3.9：改用登记在 UiGlass 里的 FrostedDrawable，拖动 UI 设置滑条时已打开的弹窗也会实时更新
        UiGlass.init(c);
        return UiGlass.roundedDrawable(c, (float) radius, stroke != 0);
    }

    private static View settingsDivider(Activity a) {
        View v = new View(a);
        v.setBackgroundColor(0x33FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1)));
        lp.topMargin = dp(a, 5);
        lp.bottomMargin = dp(a, 5);
        v.setLayoutParams(lp);
        return v;
    }

    private static void collectAllViews(View v, List<View> out) {
        if (v == null) return;
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectAllViews(g.getChildAt(i), out);
        }
    }

    private static void styleSettingsBorderedButton(Context c, Button b) {
        if (b == null) return;
        try {
            b.setAllCaps(false);
            b.setTextColor(UiGlass.textPrimary());
            b.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 10, c));
            b.setElevation(0f);
            b.setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2));
            b.setMinHeight(0);
            b.setMinimumHeight(0);
        } catch (Throwable ignore) {}
    }

    private static Button settingsBackButton(final Activity a, final Runnable action) {
        Button back = new Button(a);
        back.setText("‹ 返回");
        back.setAllCaps(false);
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        styleSettingsBorderedButton(a, back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (action != null) action.run(); }
        });
        return back;
    }

    private static void addSettingsNavCard(Activity a, LinearLayout parent, String title, String desc, final Runnable action) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(a, 14), dp(a, 12), dp(a, 12), dp(a, 12));
        card.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
        card.setElevation(0f);
        card.setClickable(true);
        LinearLayout left = new LinearLayout(a);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        TextView tv = new TextView(a);
        tv.setText(title == null ? "" : title);
        tv.setTextColor(UiGlass.textPrimary());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        left.addView(tv);
        if (desc != null && !desc.isEmpty()) {
            TextView sub = new TextView(a);
            sub.setText(desc);
            sub.setTextColor(UiGlass.textSecondary());
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            sub.setPadding(0, dp(a, 3), 0, 0);
            left.addView(sub);
        }
        card.addView(left);
        TextView arrow = new TextView(a);
        arrow.setText("›");
        arrow.setTextColor(UiGlass.textAccent());
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        arrow.setPadding(dp(a, 10), 0, dp(a, 2), 0);
        card.addView(arrow);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (action != null) action.run(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(a, 4);
        parent.addView(card, lp);
    }

    private static void styleDetailCard(Activity a, View card) {
        if (card == null) return;
        try {
            card.setBackground(settingsBg(0x331F1F1F, GLASS_EDGE, 14, a));
            card.setElevation(0f);
            card.setPadding(dp(a, 10), dp(a, 8), dp(a, 10), dp(a, 10));
            ViewGroup.LayoutParams lp = card.getLayoutParams();
            if (!(lp instanceof LinearLayout.LayoutParams)) lp = new LinearLayout.LayoutParams(-1, -2);
            if (lp instanceof LinearLayout.LayoutParams) {
                ((LinearLayout.LayoutParams) lp).bottomMargin = dp(a, 10);
                ((LinearLayout.LayoutParams) lp).topMargin = dp(a, 2);
                card.setLayoutParams(lp);
            }
            if (card instanceof ViewGroup) {
                ViewGroup cg = (ViewGroup) card;
                if (cg.getChildCount() >= 2) {
                    View first = cg.getChildAt(0);
                    View body = cg.getChildAt(1);
                    boolean isCollapse = false;
                    List<View> hv = new ArrayList<View>();
                    collectTextViews(first, hv);
                    for (View tv : hv) {
                        String tx = textOf(tv);
                        if (tx.equals("▾") || tx.equals("▴")) {
                            isCollapse = true;
                            if (tv instanceof TextView) ((TextView) tv).setText("▴");
                        }
                    }
                    first.setOnClickListener(null);
                    first.setClickable(false);
                    first.setFocusable(false);
                    first.setBackground(null);
                    first.setPadding(dp(a, 4), dp(a, 6), dp(a, 4), dp(a, 6));
                    if (isCollapse && body instanceof ViewGroup) {
                        body.setVisibility(View.VISIBLE);
                        body.setBackground(null);
                        body.setPadding(dp(a, 8), dp(a, 6), dp(a, 8), dp(a, 8));
                    }
                }
            }
            List<Button> bs = new ArrayList<Button>();
            collectButtons(card, bs);
            for (Button b : bs) styleSettingsBorderedButton(a, b);
            List<View> all = new ArrayList<View>();
            collectAllViews(card, all);
            for (View v : all) {
                if (v instanceof EditText) {
                    v.setBackground(settingsBg(0x33101010, GLASS_EDGE, 10, a));
                    ((EditText) v).setTextColor(UiGlass.textPrimary());
                    ((EditText) v).setHintTextColor(UiGlass.textSecondary());
                    v.setPadding(dp(a, 10), dp(a, 8), dp(a, 10), dp(a, 8));
                }
            }
        } catch (Throwable ignore) {}
    }

    private static void rebuildSettingsHierarchy(final Activity a, final Dialog d) {
        try {
            if (a == null || d == null || d.getWindow() == null) return;
            List<ScrollView> svs = new ArrayList<ScrollView>();
            collectScrollViews(d.getWindow().getDecorView(), svs);
            if (svs.isEmpty()) return;
            final ScrollView sv = svs.get(0);
            if (sv.getChildCount() == 0 || !(sv.getChildAt(0) instanceof ViewGroup)) return;
            final ViewGroup content = (ViewGroup) sv.getChildAt(0);

            final List<String> titles = new ArrayList<String>();
            titles.add("网页源与本地化"); titles.add("显示与外观"); titles.add("页面操作");
            titles.add("下载与嗅探"); titles.add("下载与爬取"); titles.add("浏览记录与收藏");
            titles.add("网络与访问协议"); titles.add("播放控制"); titles.add("安全与容错");
            titles.add("朗读设置"); titles.add("广告屏蔽"); titles.add("隐私与安全");
            titles.add("浏览器插件"); titles.add("默认浏览器"); titles.add("搜索引擎");
            titles.add("公告与更新"); titles.add("数据清理");

            List<View> originals = new ArrayList<View>();
            for (int i = 0; i < content.getChildCount(); i++) originals.add(content.getChildAt(i));
            final List<SettingsVals> found = new ArrayList<SettingsVals>();
            for (int ci = 0; ci < originals.size(); ci++) {
                View ch = originals.get(ci);
                String key = null;
                Object tag = ch.getTag();
                if (tag != null && "silong_update_card".equals(String.valueOf(tag))) key = "UPDATE";
                else if (tag != null && "silong_resume_card".equals(String.valueOf(tag))) key = "RESUME";
                if (key == null) {
                    List<View> tvs = new ArrayList<View>();
                    collectTextViews(ch, tvs);
                    List<String> ts = new ArrayList<String>();
                    for (View tv : tvs) ts.add(textOf(tv));
                    if (ts.contains("常用入口")) key = "COMMON";
                    for (String t : titles) {
                        if (key != null) break;
                        if (ts.contains(t)) key = ("下载与爬取".equals(t)) ? "下载与嗅探" : t;
                    }
                    if (key == null) {
                        for (String t : ts) {
                            if (t.contains("网络加速") && (t.contains("免费加速器") || t.contains("节点"))) { key = "ACCEL"; break; }
                        }
                    }
                }
                if (key != null) {
                    boolean dup = false;
                    for (SettingsVals sv0 : found) if (sv0.key.equals(key)) { dup = true; break; }
                    if (!dup) found.add(new SettingsVals(key, ch));
                }
            }
            if (found.isEmpty()) return;

            List<SettingsCat> cats = new ArrayList<SettingsCat>();
            SettingsCat c1 = new SettingsCat("常用与扩展", "常用功能、扩展工具与网络加速");
            c1.subs.add(new SettingsSub("常用功能", "精简模式、巳泷酒馆、完整/轻量版、终端等常用入口", new String[]{"COMMON"}));
            c1.subs.add(new SettingsSub("扩展工具", "页面操作、浏览器插件、默认浏览器、搜索引擎", new String[]{"页面操作", "浏览器插件", "默认浏览器", "搜索引擎"}));
            c1.subs.add(new SettingsSub("网络加速", "内置免费加速器与节点选择", new String[]{"ACCEL"}));
            cats.add(c1);

            SettingsCat c2 = new SettingsCat("网页与显示", "网页来源、外观与访问播放");
            c2.subs.add(new SettingsSub("网页源与本地化", "网页来源、本地化与首页设置", new String[]{"网页源与本地化"}));
            c2.subs.add(new SettingsSub("外观与显示", "主题、显示与界面外观", new String[]{"显示与外观"}));
            c2.subs.add(new SettingsSub("访问与播放", "访问协议、播放控制、安全容错", new String[]{"网络与访问协议", "播放控制", "安全与容错"}));
            cats.add(c2);

            SettingsCat c3 = new SettingsCat("下载与记录", "下载嗅探与浏览记录");
            c3.subs.add(new SettingsSub("下载与嗅探", "极速下载、嗅探下载与相关设置", new String[]{"下载与嗅探"}));
            c3.subs.add(new SettingsSub("浏览记录与收藏", "历史记录、收藏与标签页", new String[]{"浏览记录与收藏"}));
            cats.add(c3);

            SettingsCat c4 = new SettingsCat("阅读与语音", "朗读与音色");
            c4.subs.add(new SettingsSub("朗读设置", "朗读引擎、音色与语速", new String[]{"朗读设置"}));
            cats.add(c4);

            SettingsCat c5 = new SettingsCat("广告与隐私", "广告屏蔽与隐私安全");
            c5.subs.add(new SettingsSub("广告屏蔽", "广告订阅源、元素屏蔽与增强规则", new String[]{"广告屏蔽"}));
            c5.subs.add(new SettingsSub("隐私与安全", "隐私保护与安全设置", new String[]{"隐私与安全"}));
            cats.add(c5);

            SettingsCat c6 = new SettingsCat("系统与维护", "更新公告、启动恢复与数据清理");
            c6.subs.add(new SettingsSub("更新与公告", "检查更新、更新提醒与公告", new String[]{"UPDATE", "公告与更新"}));
            c6.subs.add(new SettingsSub("启动与恢复", "返回应用时的界面与启动恢复", new String[]{"RESUME"}));
            c6.subs.add(new SettingsSub("清理与重置", "缓存与数据清理", new String[]{"数据清理"}));
            cats.add(c6);

            final List<SettingsCat> tree = new ArrayList<SettingsCat>();
            for (SettingsCat c : cats) {
                List<SettingsSub> keep = new ArrayList<SettingsSub>();
                for (SettingsSub sub : c.subs) {
                    boolean has = false;
                    for (String k : sub.keys) {
                        for (SettingsVals sv0 : found) if (sv0.key.equals(k)) { has = true; break; }
                        if (has) break;
                    }
                    if (has) keep.add(sub);
                }
                c.subs = keep;
                if (!c.subs.isEmpty()) tree.add(c);
            }
            if (tree.isEmpty()) return;

            final java.util.HashMap<String, View> viewByKey = new java.util.HashMap<String, View>();
            for (SettingsVals sv0 : found) {
                viewByKey.put(sv0.key, sv0.view);
                if (sv0.view.getParent() instanceof ViewGroup) {
                    try { ((ViewGroup) sv0.view.getParent()).removeView(sv0.view); } catch (Throwable ignore) {}
                }
            }

            content.removeAllViews();
            content.setBackgroundColor(Color.TRANSPARENT);
            content.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 12));

            TextView rootTitle = new TextView(a);
            rootTitle.setText("设置");
            rootTitle.setTextColor(UiGlass.textPrimary());
            rootTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
            rootTitle.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            rootTitle.setPadding(dp(a, 2), dp(a, 2), dp(a, 2), dp(a, 4));
            content.addView(rootTitle);
            TextView rootSub = new TextView(a);
            rootSub.setText("按 大分类 → 子分类 → 详细功能 逐级打开，更精简好找");
            rootSub.setTextColor(UiGlass.textSecondary());
            rootSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            rootSub.setPadding(dp(a, 2), 0, dp(a, 2), dp(a, 6));
            content.addView(rootSub);
            content.addView(settingsDivider(a));

            final LinearLayout pageHost = new LinearLayout(a);
            pageHost.setOrientation(LinearLayout.VERTICAL);
            content.addView(pageHost, new LinearLayout.LayoutParams(-1, -2));

            final int[] level = new int[]{1};
            final SettingsCat[] selCat = new SettingsCat[]{null};
            final SettingsSub[] selSub = new SettingsSub[]{null};
            final Runnable[] show = new Runnable[1];

            show[0] = new Runnable() {
                @Override public void run() {
                    try {
                        for (View v : viewByKey.values()) {
                            if (v.getParent() instanceof ViewGroup) {
                                try { ((ViewGroup) v.getParent()).removeView(v); } catch (Throwable ignore) {}
                            }
                        }
                        pageHost.removeAllViews();
                        try { sv.scrollTo(0, 0); } catch (Throwable ignore) {}
                        if (level[0] == 1) {
                            TextView tip = new TextView(a);
                            tip.setText("选择大分类");
                            tip.setTextColor(UiGlass.textAccent());
                            tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                            tip.getPaint().setFakeBoldText(true);
                            tip.setPadding(dp(a, 2), dp(a, 4), dp(a, 2), dp(a, 6));
                            pageHost.addView(tip);
                            for (int i = 0; i < tree.size(); i++) {
                                final SettingsCat cat = tree.get(i);
                                addSettingsNavCard(a, pageHost, cat.title, cat.desc + " · " + cat.subs.size() + " 个子分类", new Runnable() {
                                    @Override public void run() {
                                        selCat[0] = cat; level[0] = 2; show[0].run();
                                    }
                                });
                                if (i < tree.size() - 1) pageHost.addView(settingsDivider(a));
                            }
                        } else if (level[0] == 2) {
                            final SettingsCat cat = selCat[0];
                            if (cat == null) { level[0] = 1; show[0].run(); return; }
                            Button back = settingsBackButton(a, new Runnable() {
                                @Override public void run() { level[0] = 1; show[0].run(); }
                            });
                            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(a, 86), dp(a, 34));
                            pageHost.addView(back, blp);
                            TextView ct = new TextView(a);
                            ct.setText(cat.title);
                            ct.setTextColor(UiGlass.textPrimary());
                            ct.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
                            ct.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                            ct.setPadding(0, dp(a, 10), 0, dp(a, 2));
                            pageHost.addView(ct);
                            TextView cs = new TextView(a);
                            cs.setText(cat.desc + " · 选择子分类");
                            cs.setTextColor(UiGlass.textSecondary());
                            cs.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                            cs.setPadding(0, 0, 0, dp(a, 8));
                            pageHost.addView(cs);
                            pageHost.addView(settingsDivider(a));
                            for (int i = 0; i < cat.subs.size(); i++) {
                                final SettingsSub sub = cat.subs.get(i);
                                addSettingsNavCard(a, pageHost, sub.title, sub.summary, new Runnable() {
                                    @Override public void run() { selSub[0] = sub; level[0] = 3; show[0].run(); }
                                });
                                if (i < cat.subs.size() - 1) pageHost.addView(settingsDivider(a));
                            }
                        } else {
                            final SettingsCat cat = selCat[0];
                            final SettingsSub sub = selSub[0];
                            if (cat == null || sub == null) { level[0] = 1; show[0].run(); return; }
                            Button back = settingsBackButton(a, new Runnable() {
                                @Override public void run() { level[0] = 2; show[0].run(); }
                            });
                            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(a, 86), dp(a, 34));
                            pageHost.addView(back, blp);
                            TextView st = new TextView(a);
                            st.setText(sub.title);
                            st.setTextColor(UiGlass.textPrimary());
                            st.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
                            st.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                            st.setPadding(0, dp(a, 10), 0, dp(a, 2));
                            pageHost.addView(st);
                            TextView ss = new TextView(a);
                            ss.setText(cat.title + " · " + sub.summary);
                            ss.setTextColor(UiGlass.textSecondary());
                            ss.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                            ss.setPadding(0, 0, 0, dp(a, 8));
                            pageHost.addView(ss);
                            pageHost.addView(settingsDivider(a));
                            boolean any = false;
                            List<View> cards = new ArrayList<View>();
                            for (String k : sub.keys) {
                                View card = viewByKey.get(k);
                                if (card != null) cards.add(card);
                            }
                            for (int i = 0; i < cards.size(); i++) {
                                View card = cards.get(i);
                                styleDetailCard(a, card);
                                pageHost.addView(card, new LinearLayout.LayoutParams(-1, -2));
                                if (i < cards.size() - 1) pageHost.addView(settingsDivider(a));
                                any = true;
                            }
                            if (!any) {
                                TextView empty = new TextView(a);
                                empty.setText("这个子分类下暂时没有可调整的设置项。");
                                empty.setTextColor(UiGlass.textSecondary());
                                empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                                empty.setPadding(dp(a, 4), dp(a, 20), dp(a, 4), dp(a, 20));
                                pageHost.addView(empty);
                            }
                        }
                    } catch (Throwable ignore) {}
                }
            };
            show[0].run();
        } catch (Throwable ignore) {}
    }

    private static void styleSettingsSections(Activity a, Dialog d) {
        try {
            if (d == null || d.getWindow() == null) return;
            ScrollView sv = null;
            List<ScrollView> sVS = new ArrayList<ScrollView>();
            collectScrollViews(d.getWindow().getDecorView(), sVS);
            if (!sVS.isEmpty()) sv = sVS.get(0);
            if (sv != null && sv.getChildCount() > 0 && sv.getChildAt(0) instanceof ViewGroup) {
                ViewGroup content = (ViewGroup) sv.getChildAt(0);
                for (int i = 0; i < content.getChildCount(); i++) {
                    View ch = content.getChildAt(i);
                    if (ch instanceof ViewGroup && ((ViewGroup) ch).getChildCount() >= 2) {
                        try {
                            ch.setBackground(null);
                            ch.setElevation(0f);
                            ViewGroup.LayoutParams lp = ch.getLayoutParams();
                            if (lp instanceof LinearLayout.LayoutParams) {
                                LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) lp;
                                if (llp.bottomMargin < dp(a, 6)) llp.bottomMargin = dp(a, 6);
                                ch.setLayoutParams(llp);
                            }
                            ch.setPadding(dp(a, 2), dp(a, 4), dp(a, 2), dp(a, 2));
                        } catch (Throwable ignore) {}
                    }
                }
            }
            List<View> all = new ArrayList<View>();
            collectTextViews(d.getWindow().getDecorView(), all);
            for (View v : all) {
                if (!(v instanceof TextView)) continue;
                String s = textOf(v);
                if (s.equals("常用入口") || s.startsWith("▸") || s.startsWith("⊘")) {
                    ((TextView) v).setTextColor(UiGlass.textAccent());
                    ((TextView) v).getPaint().setFakeBoldText(true);
                }
            }
        } catch (Throwable ignore) {}
    }

    private static void collectScrollViews(View v, List<ScrollView> out) {
        if (v == null) return;
        if (v instanceof ScrollView) out.add((ScrollView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectScrollViews(g.getChildAt(i), out);
        }
    }

    // ================================================================ 标签页卡片 / 预览 / 新建按钮

    private static Button findButtonByText(View root, String text) {
        try {
            List<Button> bs = new ArrayList<Button>();
            collectButtons(root, bs);
            for (Button b : bs) if (textOf(b).trim().equals(text)) return b;
        } catch (Throwable ignore) {}
        return null;
    }

    private static void collectTabCards(View v, List<LinearLayout> out) {
        if (v == null) return;
        if (v instanceof LinearLayout && ((LinearLayout) v).getOrientation() == LinearLayout.VERTICAL && ((ViewGroup) v).getChildCount() >= 2) {
            LinearLayout ll = (LinearLayout) v;
            View first = ll.getChildAt(0);
            if (first instanceof FrameLayout) {
                boolean hasImg = false;
                ViewGroup fg = (ViewGroup) first;
                for (int i = 0; i < fg.getChildCount(); i++) if (fg.getChildAt(i) instanceof ImageView) { hasImg = true; break; }
                if (hasImg) out.add(ll);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectTabCards(g.getChildAt(i), out);
        }
    }

    private static void styleCardButton(Context c, Button b, String tx) {
        if (b == null) return;
        boolean danger = tx.contains("删除") || tx.contains("关闭");
        boolean primary = tx.contains("打开") || tx.contains("新建") || tx.contains("切回");
        styleOutlinedButton(c, b, primary, danger);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        b.setSingleLine(true);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setIncludeFontPadding(false);
        b.setPadding(0, 0, 0, 0);
        b.setAllCaps(false);
        b.setElevation(dp(c, 1.5f));
        b.setTag("sl_tab_btn");
    }

    private static void styleTabManager(Activity a, Dialog d) {
        try {
            if (d == null || d.getWindow() == null) return;
            View decor = d.getWindow().getDecorView();
            List<LinearLayout> cards = new ArrayList<LinearLayout>();
            collectTabCards(decor, cards);
            List<LinearLayout> rows = new ArrayList<LinearLayout>();
            for (LinearLayout card : cards) {
                try {
                    card.setOrientation(LinearLayout.VERTICAL);
                    card.setBackground(bg(COL_CARD, dp(a, 16), COL_CARD_STROKE));
                    card.setElevation(dp(a, 4.5f));
                    card.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
                    card.setClipToOutline(true);
                    card.setMinimumHeight(0);
                    // 11.3.9：标签页卡片改为容器内权重自适应（0dp + weight=1），不再用固定宽度叠加边距导致右列被裁切
                    ViewGroup.LayoutParams lp = card.getLayoutParams();
                    LinearLayout.LayoutParams clp = lp instanceof LinearLayout.LayoutParams
                            ? (LinearLayout.LayoutParams) lp : new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    clp.width = 0;
                    clp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    clp.weight = 1f;
                    clp.leftMargin = dp(a, 4);
                    clp.rightMargin = dp(a, 4);
                    clp.topMargin = dp(a, 5);
                    clp.bottomMargin = dp(a, 5);
                    clp.gravity = Gravity.TOP;
                    card.setLayoutParams(clp);
                    View first = card.getChildAt(0);
                    if (first instanceof FrameLayout) {
                        FrameLayout prev = (FrameLayout) first;
                        prev.setBackground(bg(0x33111111, dp(a, 10), GLASS_EDGE));
                        prev.setClipToOutline(true);
                        prev.setPadding(0, 0, 0, 0);
                        prev.setElevation(dp(a, 2f));
                        prev.setClipChildren(true);
                        ViewGroup.LayoutParams plp = prev.getLayoutParams();
                        if (plp != null) { plp.height = dp(a, 122); prev.setLayoutParams(plp); }
                        for (int i = 0; i < prev.getChildCount(); i++) {
                            View pv = prev.getChildAt(i);
                            if (pv instanceof ImageView) {
                                ImageView iv = (ImageView) pv;
                                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                                iv.setBackgroundColor(0x33111111);
                                iv.setAdjustViewBounds(false);
                                iv.setPadding(dp(a, 2), dp(a, 2), dp(a, 2), dp(a, 2));
                                iv.setClipToOutline(true);
                            } else if (pv instanceof TextView) {
                                TextView badge = (TextView) pv;
                                String ptx = textOf(badge).trim();
                                if ("直连".equals(ptx) || ptx.contains("加速")) {
                                    styleTabToggleText(a, badge, ptx.contains("加速"));
                                } else if ("静".equals(ptx) || "♪".equals(ptx)) {
                                    badge.setBackground(ripple(0x331F1F1F, dp(a, 9), GLASS_EDGE));
                                    badge.setTextColor(UiGlass.textPrimary());
                                    badge.setPadding(dp(a, 7), dp(a, 3), dp(a, 7), dp(a, 3));
                                    badge.setElevation(dp(a, 1.2f));
                                } else {
                                    badge.setBackground(ripple(0x331F1F1F, dp(a, 8), GLASS_EDGE));
                                    badge.setTextColor(UiGlass.textPrimary());
                                    badge.setPadding(dp(a, 7), dp(a, 3), dp(a, 7), dp(a, 3));
                                    badge.setElevation(dp(a, 1.5f));
                                }
                            }
                        }
                    }
                    TextView title = null;
                    for (int i = 1; i < card.getChildCount(); i++) {
                        View ch = card.getChildAt(i);
                        if (ch instanceof LinearLayout && ((LinearLayout) ch).getOrientation() == LinearLayout.HORIZONTAL) {
                            LinearLayout footer = (LinearLayout) ch;
                            footer.setGravity(Gravity.CENTER);
                            footer.setClipChildren(false);
                            int btnCount = 0;
                            for (int j = 0; j < footer.getChildCount(); j++) if (footer.getChildAt(j) instanceof Button) btnCount++;
                            footer.setWeightSum(btnCount);
                            for (int j = 0; j < footer.getChildCount(); j++) {
                                View fv = footer.getChildAt(j);
                                if (fv instanceof Button) {
                                    Button fb = (Button) fv;
                                    String ft = textOf(fb);
                                    styleCardButton(a, fb, ft);
                                    LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, dp(a, 36), 1f);
                                    flp.setMargins(dp(a, 3), 0, dp(a, 3), 0);
                                    fb.setLayoutParams(flp);
                                }
                            }
                            ViewGroup.LayoutParams flp0 = footer.getLayoutParams();
                            if (flp0 instanceof LinearLayout.LayoutParams) {
                                ((LinearLayout.LayoutParams) flp0).topMargin = dp(a, 6);
                                footer.setLayoutParams(flp0);
                            }
                        } else if (ch instanceof TextView) {
                            TextView tv = (TextView) ch;
                            String s = textOf(tv);
                            if (title == null && !s.contains("窗口") && !s.contains("主页")) {
                                title = tv;
                                tv.setTextColor(UiGlass.textPrimary());
                                tv.getPaint().setFakeBoldText(true);
                                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                                tv.setSingleLine(true);
                                tv.setEllipsize(TextUtils.TruncateAt.END);
                            } else {
                                tv.setTextColor(UiGlass.textSecondary());
                                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
                                tv.setSingleLine(true);
                                tv.setEllipsize(TextUtils.TruncateAt.END);
                            }
                        }
                    }
                    if (card.getParent() instanceof LinearLayout) {
                        LinearLayout row = (LinearLayout) card.getParent();
                        if (!rows.contains(row)) rows.add(row);
                    }
                } catch (Throwable ignore) {}
            }

            // 11.3.9：统一每行双列卡片的左右留白、权重与单卡片半宽占位，任何屏幕宽度都不会超出弹窗容器
            for (LinearLayout row : rows) {
                try {
                    if (row.getOrientation() != LinearLayout.HORIZONTAL) continue;
                    ViewGroup.LayoutParams rlp0 = row.getLayoutParams();
                    if (rlp0 == null) rlp0 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    else rlp0.width = ViewGroup.LayoutParams.MATCH_PARENT;
                    row.setLayoutParams(rlp0);
                    row.setBaselineAligned(false);
                    row.setClipChildren(false);
                    row.setClipToPadding(false);
                    row.setPadding(0, 0, 0, dp(a, 2));
                    row.setWeightSum(2f);
                    boolean hasCard = false, hasSpacer = false;
                    for (int i = 0; i < row.getChildCount(); i++) {
                        View rc = row.getChildAt(i);
                        if ("sl_tab_spacer".equals(rc.getTag())) hasSpacer = true;
                        else if (rc instanceof LinearLayout) hasCard = true;
                    }
                    if (hasCard && !hasSpacer) {
                        // 统计实际卡片数；只有 1 张时在右侧补等权重占位，保持半宽整齐排列
                        int cardCount = 0;
                        for (int i = 0; i < row.getChildCount(); i++) {
                            View rc = row.getChildAt(i);
                            if (rc instanceof LinearLayout && !"sl_tab_spacer".equals(rc.getTag())) cardCount++;
                        }
                        if (cardCount == 1) {
                            View sp = new View(a);
                            sp.setTag("sl_tab_spacer");
                            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(a, 1), 1f);
                            slp.leftMargin = dp(a, 4);
                            slp.rightMargin = dp(a, 4);
                            row.addView(sp, slp);
                        }
                    }
                } catch (Throwable ignore) {}
            }

            // 11.3.9：滚动容器不再叠加左右内边距，边缘留白由弹窗根容器 14dp + 卡片 4dp 保证整齐
            try {
                List<ScrollView> svs = new ArrayList<ScrollView>();
                collectScrollViews(decor, svs);
                for (ScrollView sv : svs) {
                    sv.setClipToPadding(false);
                    sv.setPadding(0, dp(a, 2), 0, dp(a, 6));
                }
            } catch (Throwable ignore) {}
            // 底部：只保留一个全宽「关闭」按钮，宽度与上方双列卡片总宽对齐；不再重复注入新建按钮
            Button close = findButtonByText(decor, "关闭");
            if (close != null) {
                ViewParent closeParent = close.getParent();
                if (closeParent instanceof LinearLayout) {
                    LinearLayout parent = (LinearLayout) closeParent;
                    List<View> removeViews = new ArrayList<View>();
                    for (int i = 0; i < parent.getChildCount(); i++) {
                        View cv = parent.getChildAt(i);
                        if (cv != close && cv instanceof Button) {
                            String ct = textOf((Button) cv);
                            if (ct.contains("新建标签") || ct.contains("新标签") || ct.contains("＋")) removeViews.add(cv);
                        }
                    }
                    for (View rv : removeViews) parent.removeView(rv);
                    parent.setGravity(Gravity.CENTER);
                    parent.setPadding(0, dp(a, 4), 0, 0);
                }
                styleOutlinedButton(a, close, false, false);
                close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                close.getPaint().setFakeBoldText(true);
                close.setElevation(dp(a, 2.6f));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, dp(a, 46));
                clp.setMargins(dp(a, 4), 0, dp(a, 4), 0);
                close.setLayoutParams(clp);
            }
            bindPerTabAccelButtons(a, d, cards);
            // 最后再整体中和一次残留的紫色圆角/点击态，确保标签页打开后没有任何紫色控件。
            try { neutralizeSettingsTree(decor); } catch (Throwable ignore) {}
        } catch (Throwable ignore) {}
    }

    private static void styleTabToggleText(Activity a, TextView tv, boolean on) {
        try {
            if (tv == null) return;
            tv.setText(on ? "▸ 加速" : "直连");
            tv.setTextColor(on ? UiGlass.textPrimary() : UiGlass.textSecondary());
            // 11.3.6：标签页加速/直连按钮不再使用紫色，统一半透明灰玻璃+浅灰描边与文字
            tv.setBackground(on ? bg(0x33FFFFFF, dp(a, 8), 0x66FFFFFF) : bg(0x331F1F1F, dp(a, 8), GLASS_EDGE));
            tv.setPadding(dp(a, 7), dp(a, 3), dp(a, 7), dp(a, 3));
            tv.setElevation(dp(a, 1.2f));
            tv.setSingleLine(true);
        } catch (Throwable ignore) {}
    }

    private static void bindPerTabAccelButtons(final Activity a, final Dialog d, List<LinearLayout> cards) {
        try {
            final List<Object> tabs = orderedTabsForCards(a);
            int n = Math.min(cards.size(), tabs.size());
            for (int i = 0; i < n; i++) {
                final Object tab = tabs.get(i);
                if (tab == null) continue;
                LinearLayout card = cards.get(i);
                if (card == null || card.getChildCount() == 0) continue;
                View first = card.getChildAt(0);
                if (!(first instanceof ViewGroup)) continue;
                ViewGroup preview = (ViewGroup) first;
                TextView toggle = null;
                for (int j = 0; j < preview.getChildCount(); j++) {
                    View pv = preview.getChildAt(j);
                    if (!(pv instanceof TextView)) continue;
                    String tx = textOf((TextView) pv).trim();
                    if ("直连".equals(tx) || tx.contains("加速")) { toggle = (TextView) pv; break; }
                }
                boolean cur = Boolean.TRUE.equals(getField(tab, "acceleratorEnabled"));
                if (toggle == null) {
                    // 每个标签窗口都有独立的“加速 / 直连”开关（之前只有主页标签带开关）
                    toggle = new TextView(a);
                    toggle.setGravity(Gravity.CENTER);
                    toggle.setIncludeFontPadding(false);
                    toggle.setClickable(true);
                    toggle.setFocusable(true);
                    styleTabToggleText(a, toggle, cur);
                    FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
                    tlp.setMargins(dp(a, 6), 0, 0, dp(a, 6));
                    preview.addView(toggle, tlp);
                    try { toggle.bringToFront(); } catch (Throwable ignore) {}
                } else {
                    styleTabToggleText(a, toggle, cur);
                }
                attachTabAccelToggle(a, d, tab, toggle);
            }
        } catch (Throwable ignore) {}
    }

    private static void attachTabAccelToggle(final Activity a, final Dialog d, final Object tab, final TextView toggle) {
        if (toggle == null) return;
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    boolean was = Boolean.TRUE.equals(getField(tab, "acceleratorEnabled"));
                    boolean now = !was;
                    setFieldOn(tab, "acceleratorEnabled", Boolean.valueOf(now));
                    styleTabToggleText(a, toggle, now);
                    if (now) {
                        if (silong.gay.accel.SilongVpnService.isActive()) {
                            try { toast(a, "本窗口已开启独立加速：刷新页面后完全生效"); } catch (Throwable ignore) {}
                        } else {
                            try { toast(a, "本窗口已开启独立加速：请先连接VPN"); } catch (Throwable ignore) {}
                            try { if (d != null) d.dismiss(); } catch (Throwable ignore) {}
                            openAccelerator(a);
                        }
                    } else {
                        try { toast(a, "本窗口已切为直连：不走VPN，不影响其他窗口"); } catch (Throwable ignore) {}
                    }
                } catch (Throwable ignore) {}
            }
        });
    }

    private static void collectPreviewImageViews(View v, List<ImageView> out) {
        if (v == null) return;
        if (v instanceof ImageView) {
            ImageView iv = (ImageView) v;
            ViewGroup.LayoutParams lp = iv.getLayoutParams();
            boolean big = false;
            if (lp != null && lp.height > dp(iv.getContext(), 55)) big = true;
            if (iv.getParent() instanceof FrameLayout) {
                ViewGroup.LayoutParams plp = ((View) iv.getParent()).getLayoutParams();
                if (plp != null && plp.height > dp(iv.getContext(), 55)) big = true;
                if (((ViewGroup) iv.getParent()).getChildCount() <= 3) big = true;
            }
            if (big) out.add(iv);
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectPreviewImageViews(g.getChildAt(i), out);
        }
    }

    private static List<Object> orderedTabsForCards(Activity a) {
        List<Object> out = new ArrayList<Object>();
        try {
            Object current = getField(a, "currentTab");
            Object tabsObj = getField(a, "tabs");
            if (!(tabsObj instanceof List)) return out;
            List<?> tabs = (List<?>) tabsObj;
            for (Object t : tabs) {
                Object home = getField(t, "isHomeTab");
                if (Boolean.TRUE.equals(home) && !out.contains(t)) out.add(t);
            }
            if (current != null) {
                Object home = getField(current, "isHomeTab");
                if (!Boolean.TRUE.equals(home) && !out.contains(current)) out.add(current);
            }
            final List<Object> others = new ArrayList<Object>();
            for (Object t : tabs) if (!out.contains(t)) others.add(t);
            Collections.sort(others, new Comparator<Object>() {
                @Override public int compare(Object x, Object y) {
                    long lx = 0, ly = 0;
                    Object ax = getField(x, "lastAccessTime"), ay = getField(y, "lastAccessTime");
                    if (ax instanceof Long) lx = (Long) ax;
                    if (ay instanceof Long) ly = (Long) ay;
                    return ly > lx ? 1 : (ly < lx ? -1 : 0);
                }
            });
            out.addAll(others);
        } catch (Throwable ignore) {}
        return out;
    }

    private static void refreshTabManagerPreviews(Activity a, Dialog d) {
        try {
            if (d == null || d.getWindow() == null) return;
            List<ImageView> views = new ArrayList<ImageView>();
            collectPreviewImageViews(d.getWindow().getDecorView(), views);
            if (views.isEmpty()) return;
            List<Object> tabs = orderedTabsForCards(a);
            int n = Math.min(views.size(), tabs.size());
            for (int i = 0; i < n; i++) {
                Object tab = tabs.get(i);
                ImageView iv = views.get(i);
                String title = null, url = null;
                Object ot = getField(tab, "title"), ou = getField(tab, "url");
                if (ot instanceof String) title = (String) ot;
                if (ou instanceof String) url = (String) ou;
                String host = null;
                try { if (url != null) host = Uri.parse(url).getHost(); } catch (Throwable ignore) {}
                // 所有窗口统一刷新快照：优先当前 WebView 真实画面，其次历史图，再回退到同视口比例的占位缩略
                captureTabPreviewNow(a, tab);
                Object snap = getField(tab, "lastSnapshot");
                Bitmap bmp = (snap instanceof Bitmap && !((Bitmap) snap).isRecycled()) ? (Bitmap) snap : null;
                if (bmp == null) bmp = SilongBoost.makeFallbackThumb(a, title, host);
                try {
                    iv.setImageBitmap(bmp);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    iv.setVisibility(View.VISIBLE);
                } catch (Throwable ignore) {}
            }
        } catch (Throwable ignore) {}
    }

    private static void setFieldOn(Object obj, String name, Object value) {
        if (obj == null) return;
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(obj, value);
        } catch (Throwable ignore) {}
    }

    private static boolean isBitmapBlank(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled() || bmp.getWidth() <= 0 || bmp.getHeight() <= 0) return true;
        try {
            Set<Integer> cols = new HashSet<Integer>();
            int w = bmp.getWidth(), h = bmp.getHeight();
            for (int y = 0; y < 12; y++) {
                for (int x = 0; x < 12; x++) {
                    int px = bmp.getPixel(Math.min(w - 1, x * w / 12 + 2), Math.min(h - 1, y * h / 12 + 2));
                    if (Color.alpha(px) < 12) continue;
                    cols.add(px & 0xF0F0F0F0);
                    if (cols.size() >= 4) return false;
                }
            }
            return cols.size() < 3;
        } catch (Throwable ignore) { return false; }
    }

    private static Bitmap drawWebViewBitmap(WebView wv) {
        try {
            int w = wv.getWidth(), h = wv.getHeight();
            if (w <= 0 || h <= 0) return null;
            float scale = Math.min(1f, 720f / w);
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(h * scale));
            Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            c.drawColor(0xFF14111F);
            c.save();
            c.scale(bw / (float) w, bh / (float) h);
            wv.draw(c);
            c.restore();
            if (isBitmapBlank(bmp)) { try { bmp.recycle(); } catch (Throwable ignore) {} return null; }
            return bmp;
        } catch (Throwable ignore) { return null; }
    }

    private static Bitmap capturePictureBitmap(WebView wv) {
        try {
            Picture pic = wv.capturePicture();
            if (pic == null) return null;
            int pw = pic.getWidth(), ph = pic.getHeight();
            if (pw <= 0 || ph <= 0) return null;
            float ratio = pw / (float) ph;
            int bw, bh;
            if (ratio >= 1f) { bw = 720; bh = Math.max(180, Math.round(bw / ratio)); }
            else { bh = 900; bw = Math.max(180, Math.round(bh * ratio)); }
            bw = Math.min(bw, 720); bh = Math.min(bh, 1200);
            Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            c.drawColor(0xFF0E0B17);
            float sx = bw / (float) pw;
            float sy = bh / (float) ph;
            float scale = Math.min(sx, sy);
            c.save();
            c.translate((bw - pw * scale) / 2f, (bh - ph * scale) / 2f);
            c.scale(scale, scale);
            c.drawPicture(pic);
            c.restore();
            if (isBitmapBlank(bmp)) { try { bmp.recycle(); } catch (Throwable ignore) {} return null; }
            return bmp;
        } catch (Throwable ignore) { return null; }
    }

    /** 标签页截图：先按可见 WebView 真实绘制，失败再尝试 capturePicture；空白时保留旧快照。 */
    public static void captureTabPreviewNow(Object activity, Object tab) {
        try {
            if (tab == null) return;
            Object wvObj = getField(tab, "webView");
            if (!(wvObj instanceof WebView)) return;
            WebView wv = (WebView) wvObj;
            boolean visible = wv.getVisibility() == View.VISIBLE && wv.getWidth() > 0 && wv.getHeight() > 0;
            Bitmap captured = null;
            if (visible) captured = drawWebViewBitmap(wv);
            if (captured == null) captured = capturePictureBitmap(wv);
            if (captured == null && wv.getWidth() > 0 && wv.getHeight() > 0) captured = drawWebViewBitmap(wv);
            if (captured != null) {
                Object oldSnap = getField(tab, "lastSnapshot");
                if (!(oldSnap instanceof Bitmap && !((Bitmap) oldSnap).isRecycled())) setFieldOn(tab, "lastSnapshot", captured);
                else setFieldOn(tab, "lastSnapshot", captured);
            }
        } catch (Throwable ignore) {}
    }

    // ================================================================ SilongBoost 路由（smali hooks）

    public static void prepareWebView(WebView wv, Activity a) {
        SilongBoost.prepareWebView(wv, a);
        try { SilongPlus.attachBridge(wv, a); } catch (Throwable ignore) {}
        try { NavAutoHide.bindWebView(wv, a); } catch (Throwable ignore) {}
    }

    /** 10.8.5：全站下载链接统一拦截为直接下载并进入下载管理，不跳转/不打开空白页。 */
    private static String buildDownloadHookJs() {
        return "(function(){try{if(document.__silongDlHook)return;document.__silongDlHook=true;" +
            "function fn(el,url){var n=el.getAttribute('data-dl-name')||el.getAttribute('download')||'';if(!n||n==='true'){try{var u=new URL(url,location.href);var p=u.pathname;n=decodeURIComponent((p.substring(p.lastIndexOf('/')+1)||''));}catch(e){}}return n||('silong_'+Date.now());}" +
            "function isDl(el,url){try{if(el.hasAttribute('data-dl-url')||el.hasAttribute('download'))return true;var u=url.toLowerCase().split('?')[0].split('#')[0];if(/\\.(apk|zip|rar|7z|dmg|exe|msi|tgz|tar\\.gz|mobileconfig|ipa|pdf|gguf|mp4|mp3|docx?|xlsx?|pptx?)$/.test(u))return true;if(/github\\.com\\/[^/]+\\/[^/]+\\/releases\\/download\\//.test(u))return true;}catch(e){}return false;}" +
            "document.addEventListener('click',function(e){try{if(e.defaultPrevented)return;var a=e.target&&e.target.closest?e.target.closest('a[href]'):null;if(!a)return;var href=a.getAttribute('href')||'';if(!href||href.charAt(0)==='#'||href.indexOf('javascript:')===0||href.indexOf('blob:')===0)return;var abs=new URL(href,location.href).href;if(!/^https?:/i.test(abs))return;if(!isDl(a,abs))return;if(window.SilongNative&&typeof window.SilongNative.nativeDownloadStart==='function'){e.preventDefault();e.stopPropagation();var name=fn(a,abs);var ok=true;try{var r=window.SilongNative.nativeDownloadStart(abs,name);var j=typeof r==='string'?JSON.parse(r):r;if(j&&j.ok===false)ok=false;}catch(_){ok=false;}if(ok){try{if(window.SilongNative.showToast)window.SilongNative.showToast('已开始下载：'+name+'（可在下载管理查看）');}catch(_){}}else{try{location.href=abs;}catch(_){}}}}catch(_){}},true);" +
            "}catch(e){}})();";
    }

    private static String buildNavScrollHookJs() {
        return "(function(){try{if(window.__silongNavScrollHook)return;window.__silongNavScrollHook=true;" +
            "var t=0;function fire(){if(t)return;t=setTimeout(function(){t=0;try{if(window.SilongBlock&&window.SilongBlock.navScroll)window.SilongBlock.navScroll();}catch(e){}},60);}" +
            "window.addEventListener('scroll',fire,true);document.addEventListener('scroll',fire,true);" +
            "document.addEventListener('touchmove',fire,{capture:true,passive:true});" +
            "}catch(e){}})();";
    }

    public static void injectEnhancements(WebView wv, String url) {
        SilongBoost.injectEnhancements(wv, url);
        try { wv.evaluateJavascript(buildDownloadHookJs(), null); } catch (Throwable ignore) {}
        try { wv.evaluateJavascript(buildNavScrollHookJs(), null); } catch (Throwable ignore) {}
        try { JellyNavBar.applyWebPadding(wv); } catch (Throwable ignore) {}
        try { Activity nact = activityOf(wv != null ? wv.getContext() : null); if (nact != null) UiGlass.requestNavCapture(nact, 700L); } catch (Throwable ignore) {}
        try { if (wv != null) UiGlass.onPageLoaded(wv, url); } catch (Throwable ignore) {}
        try { SilongPlus.onPageFinished(wv, url); } catch (Throwable ignore) {}
        try {
            if (wv != null && wv.getContext() instanceof Activity) {
                final Activity act = (Activity) wv.getContext();
                Object tabsObj = getField(act, "tabs");
                if (tabsObj instanceof List) {
                    for (Object t : (List<?>) tabsObj) {
                        if (getField(t, "webView") == wv) {
                            final Object tabRef = t;
                            wv.postDelayed(new Runnable() {
                                @Override public void run() {
                                    try { captureTabPreviewNow(act, tabRef); } catch (Throwable ignore) {}
                                }
                            }, 650);
                            break;
                        }
                    }
                }
            }
        } catch (Throwable ignore) {}
    }

    public static WebResourceResponse interceptMainFrame(WebView wv, WebResourceRequest req) {
        return SilongBoost.interceptMainFrame(wv, req);
    }

    public static WebResourceResponse interceptMainFrameUrl(WebView wv, String url) {
        return SilongBoost.interceptMainFrameUrl(wv, url);
    }

    private static Activity activityOf(Context c) {
        try {
            while (c instanceof android.content.ContextWrapper && !(c instanceof Activity)) {
                c = ((android.content.ContextWrapper) c).getBaseContext();
            }
            if (c instanceof Activity) return (Activity) c;
        } catch (Throwable ignore) {}
        return null;
    }

    public static void onPageStarted(WebView wv, String url) {
        SilongBoost.onPageStarted(wv, url);
        try { SilongPlus.onPageStarted(wv, url); } catch (Throwable ignore) {}
        try {
            if (wv != null) SilongDawnUi.onPageStarted(activityOf(wv.getContext()), wv, url);
        } catch (Throwable ignore) {}
    }

    public static boolean isExtraBlockedHost(String host) {
        return SilongBoost.isExtraBlockedHost(host);
    }
}
