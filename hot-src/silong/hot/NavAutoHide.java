package silong.hot;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.webkit.WebView;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.WeakHashMap;

/**
 * 11.3.7 底部导航栏自动隐藏 / 全屏模式统一控制器。
 *
 * 默认开启自动隐藏，默认 5 秒；无操作（含滑动页面）超过设定秒数后底栏收起，
 * 页面滑动或触摸时再次显现并重新计时。全屏模式下底栏立即隐藏且不走计时器，
 * 11.3.9 起：全屏模式下不再因滑动页面唤出底栏，改为在网页上长按 3 秒后重新唤出。
 */
public final class NavAutoHide {

    private static final String PREFS = "silong_jelly_nav";
    private static final String KEY_ENABLED = "nav_auto_hide_enabled";
    private static final String KEY_TIMEOUT = "nav_auto_hide_seconds";
    private static final String KEY_FULLSCREEN = "nav_fullscreen_mode";
    public static final long DEFAULT_TIMEOUT_SEC = 5L;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final WeakHashMap<Activity, Controller> CONTROLLERS = new WeakHashMap<Activity, Controller>();
    private static final WeakHashMap<WebView, WeakReference<Activity>> WEBVIEW_ACTS = new WeakHashMap<WebView, WeakReference<Activity>>();
    private static final WeakHashMap<WebView, Boolean> BOUND = new WeakHashMap<WebView, Boolean>();

    private NavAutoHide() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isAutoHideEnabled(Context c) {
        if (c == null) return true;
        try { return sp(c).getBoolean(KEY_ENABLED, true); } catch (Throwable ignore) { return true; }
    }

    public static long getTimeoutSec(Context c) {
        if (c == null) return DEFAULT_TIMEOUT_SEC;
        try {
            long v = sp(c).getLong(KEY_TIMEOUT, DEFAULT_TIMEOUT_SEC);
            return Math.max(1L, v);
        } catch (Throwable ignore) { return DEFAULT_TIMEOUT_SEC; }
    }

    public static boolean isFullscreen(Context c) {
        if (c == null) return false;
        try { return sp(c).getBoolean(KEY_FULLSCREEN, false); } catch (Throwable ignore) { return false; }
    }

    public static void setAutoHideEnabled(Context c, boolean on) {
        if (c == null) return;
        try { sp(c).edit().putBoolean(KEY_ENABLED, on).apply(); } catch (Throwable ignore) {}
        Controller ctl = controller(c);
        if (ctl != null) ctl.applySettings(false);
    }

    public static void setTimeoutSec(Context c, long sec) {
        if (c == null) return;
        long v = Math.max(1L, sec);
        try { sp(c).edit().putLong(KEY_TIMEOUT, v).apply(); } catch (Throwable ignore) {}
        Controller ctl = controller(c);
        if (ctl != null) ctl.applySettings(false);
    }

    public static void setFullscreen(Context c, boolean on) {
        if (c == null) return;
        try { sp(c).edit().putBoolean(KEY_FULLSCREEN, on).apply(); } catch (Throwable ignore) {}
        Controller ctl = controller(c);
        if (ctl != null) ctl.applySettings(true);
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

    private static Controller controller(Context c) {
        Activity a = activityOf(c);
        if (a == null) return null;
        return CONTROLLERS.get(a);
    }

    /** 由 attachJellyOverlay 在底栏真正加入布局后调用。 */
    public static void attach(final Activity a, final View bar) {
        if (a == null || bar == null) return;
        MAIN.post(new Runnable() {
            @Override public void run() {
                try {
                    Controller ctl = CONTROLLERS.get(a);
                    if (ctl == null) {
                        ctl = new Controller(a);
                        CONTROLLERS.put(a, ctl);
                    }
                    ctl.bar = bar;
                    ctl.bindCurrentWebView();
                    ctl.applySettings(true);
                } catch (Throwable ignore) {}
            }
        });
    }

    /** 在 WebView 创建阶段由 UiV2Helper.prepareWebView 调用，绑定触摸与滚动监听。 */
    public static void bindWebView(WebView wv, Activity a) {
        if (wv == null) return;
        final Activity act = a != null ? a : activityOf(wv.getContext());
        if (act == null) return;
        try {
            WEBVIEW_ACTS.put(wv, new WeakReference<Activity>(act));
            if (BOUND.containsKey(wv)) return;
            BOUND.put(wv, Boolean.TRUE);
            try {
                wv.setOnScrollChangeListener(new View.OnScrollChangeListener() {
                    @Override public void onScrollChange(View v, int scrollX, int scrollY, int oldScrollX, int oldScrollY) {
                        if (scrollX == oldScrollX && scrollY == oldScrollY) return;
                        onWebViewScrolled((WebView) v);
                    }
                });
            } catch (Throwable ignore) {}
            final float[] downY = new float[]{0f};
            final float[] downX = new float[]{0f};
            final boolean[] dragged = new boolean[]{false};
            final boolean[] fingerDown = new boolean[]{false};
            final Runnable[] longPress = new Runnable[1];
            final int slop = Math.max(24, Math.round(12f * wv.getResources().getDisplayMetrics().density));
            wv.setOnTouchListener(new View.OnTouchListener() {
                @Override public boolean onTouch(View v, MotionEvent event) {
                    try {
                        int action = event.getActionMasked();
                        Activity cur = activityOf(v.getContext());
                        if (cur == null) cur = act;
                        final Controller ctl = cur != null ? CONTROLLERS.get(cur) : null;
                        if (ctl == null) return false;
                        if (action == MotionEvent.ACTION_DOWN) {
                            downY[0] = event.getY();
                            downX[0] = event.getX();
                            dragged[0] = false;
                            fingerDown[0] = true;
                            Runnable oldPress = longPress[0];
                            if (oldPress != null) { MAIN.removeCallbacks(oldPress); longPress[0] = null; }
                            ctl.onTouch();
                            // 11.3.9：全屏模式按住网页任意位置 3 秒才唤出底栏；滑动/轻点不再唤出
                            if (ctl.isFullscreenNow()) {
                                final WebView web = (WebView) v;
                                Runnable press = new Runnable() {
                                    @Override public void run() {
                                        try {
                                            if (!fingerDown[0] || !ctl.isFullscreenNow()) return;
                                            fingerDown[0] = false;
                                            ctl.wakeFromFullscreen();
                                            try { web.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignore) {}
                                        } catch (Throwable ignore) {}
                                    }
                                };
                                longPress[0] = press;
                                MAIN.postDelayed(press, 3000L);
                            }
                        } else if (action == MotionEvent.ACTION_MOVE) {
                            float dx = event.getX() - downX[0];
                            float dy = event.getY() - downY[0];
                            if (!dragged[0] && (Math.abs(dx) > slop || Math.abs(dy) > slop)) {
                                dragged[0] = true;
                                Runnable oldPress = longPress[0];
                                if (oldPress != null) { MAIN.removeCallbacks(oldPress); longPress[0] = null; }
                                // 非全屏：滑动页面会重新显示底栏并重新计时；全屏：忽略滑动，只认长按 3 秒
                                if (!ctl.isFullscreenNow()) ctl.onScroll((WebView) v);
                            } else if (!dragged[0] && !ctl.isFullscreenNow()) {
                                ctl.onTouch();
                            }
                        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                            fingerDown[0] = false;
                            dragged[0] = false;
                            Runnable oldPress = longPress[0];
                            if (oldPress != null) { MAIN.removeCallbacks(oldPress); longPress[0] = null; }
                        }
                    } catch (Throwable ignore) {}
                    return false;
                }
            });
        } catch (Throwable ignore) {}
    }

    /** 页面滑动（原生滚动回调或网页 JS 桥）触发：这是唯一能在全屏模式下唤出底栏的入口。 */
    public static void onWebViewScrolled(final WebView wv) {
        if (wv == null) return;
        MAIN.post(new Runnable() {
            @Override public void run() {
                try {
                    WeakReference<Activity> ref = WEBVIEW_ACTS.get(wv);
                    Activity a = ref != null ? ref.get() : null;
                    if (a == null) a = activityOf(wv.getContext());
                    if (a == null) return;
                    Controller ctl = CONTROLLERS.get(a);
                    if (ctl != null) ctl.onScroll(wv);
                    // 11.3.11：只重置防抖计时，滚动中绝不抓屏；停止 420ms 后才生成一张静态毛玻璃底图
                    try { UiGlass.onWebContentScrolled(a); } catch (Throwable ignore) {}
                } catch (Throwable ignore) {}
            }
        });
    }

    /** 底栏自身被触摸：重置计时，但全屏模式不参与。 */
    public static void onBarTouch(Context c) {
        Controller ctl = controller(c);
        if (ctl != null) ctl.onTouch();
    }

    /** 快捷菜单打开期间暂停自动隐藏，关闭后恢复计时。 */
    public static void setQuickPanelOpen(Activity a, boolean open) {
        if (a == null) return;
        Controller ctl = CONTROLLERS.get(a);
        if (ctl == null) return;
        ctl.panelOpen = open;
        if (open) {
            ctl.cancelTimer();
            ctl.showNow(true);
        } else {
            ctl.applySettings(false);
        }
    }

    /** 回到前台：非全屏时重新显示底栏并按当前设置重新计时；全屏模式保持隐藏。 */
    public static void onResume(Activity a) {
        if (a == null) return;
        Controller ctl = CONTROLLERS.get(a);
        if (ctl != null) ctl.onResume();
    }

    /** 打开菜单设置弹窗期间保持底栏显示、暂停计时；关闭后按设置立即生效。 */
    public static void beginHold(Activity a) {
        if (a == null) return;
        Controller ctl = CONTROLLERS.get(a);
        if (ctl != null) ctl.hold();
    }

    public static void endHold(Activity a) {
        if (a == null) return;
        Controller ctl = CONTROLLERS.get(a);
        if (ctl != null) ctl.unhold();
    }

    private static int dp(Activity a, float v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    private static WebView findCurrentWebView(Activity a) {
        if (a == null) return null;
        try {
            Field f = a.getClass().getDeclaredField("webView");
            f.setAccessible(true);
            Object o = f.get(a);
            if (o instanceof WebView) return (WebView) o;
        } catch (Throwable ignore) {}
        try {
            Field tf = a.getClass().getDeclaredField("currentTab");
            tf.setAccessible(true);
            Object tab = tf.get(a);
            if (tab != null) {
                Field wf = tab.getClass().getDeclaredField("webView");
                wf.setAccessible(true);
                Object o = wf.get(tab);
                if (o instanceof WebView) return (WebView) o;
            }
        } catch (Throwable ignore) {}
        return null;
    }

    private static boolean isCurrentWebView(Activity a, WebView wv) {
        WebView cur = findCurrentWebView(a);
        return cur == null || cur == wv;
    }

    private static final class Controller implements Runnable {
        final WeakReference<Activity> actRef;
        View bar;
        int holdCount;
        boolean panelOpen;
        int animToken;

        Controller(Activity a) {
            actRef = new WeakReference<Activity>(a);
        }

        void bindCurrentWebView() {
            Activity a = actRef.get();
            if (a == null) return;
            WebView wv = findCurrentWebView(a);
            if (wv != null) bindWebView(wv, a);
        }

        void cancelTimer() {
            MAIN.removeCallbacks(this);
        }

        void schedule() {
            MAIN.removeCallbacks(this);
            Activity a = actRef.get();
            if (a == null || bar == null || a.isFinishing()) return;
            if (holdCount > 0 || panelOpen) return;
            if (isFullscreen(a) || !isAutoHideEnabled(a)) return;
            long sec = getTimeoutSec(a);
            long delay = sec > 1000000000L ? 1000000000000L : sec * 1000L;
            MAIN.postDelayed(this, delay);
        }

        @Override public void run() {
            Activity a = actRef.get();
            if (a == null || bar == null || a.isFinishing()) return;
            if (holdCount > 0 || isFullscreen(a) || !isAutoHideEnabled(a)) return;
            if (panelOpen) {
                MAIN.postDelayed(this, 600L);
                return;
            }
            if (bar.getVisibility() != View.VISIBLE) return;
            hideNow(true);
        }

        void applySettings(boolean showBar) {
            cancelTimer();
            Activity a = actRef.get();
            if (a == null || bar == null) return;
            if (isFullscreen(a)) {
                hideNow(true);
                return;
            }
            if (!isAutoHideEnabled(a)) {
                showNow(true);
                return;
            }
            if (showBar) showNow(true);
            schedule();
        }

        void onResume() {
            cancelTimer();
            Activity a = actRef.get();
            if (a == null || bar == null) return;
            if (isFullscreen(a)) { hideNow(false); return; }
            showNow(false);
            if (isAutoHideEnabled(a)) schedule();
        }

        void onTouch() {
            Activity a = actRef.get();
            if (a == null || bar == null) return;
            if (isFullscreen(a)) return;
            if (holdCount > 0 || panelOpen) return;
            if (!isAutoHideEnabled(a)) {
                showNow(true);
                return;
            }
            showNow(true);
            schedule();
        }

        boolean isFullscreenNow() {
            Activity a = actRef.get();
            return a != null && isFullscreen(a);
        }

        void wakeFromFullscreen() {
            Activity a = actRef.get();
            if (a == null || bar == null) return;
            if (!isFullscreen(a)) return;
            // 全屏模式：长按 3 秒后重新显示底栏；没有自动隐藏计时器
            showNow(true);
        }

        void onScroll(WebView source) {
            Activity a = actRef.get();
            if (a == null || bar == null) return;
            if (source != null && !isCurrentWebView(a, source)) return;
            if (isFullscreen(a)) {
                // 11.3.9：全屏模式滑动不再唤出底栏，只有长按 3 秒才唤出
                return;
            }
            if (!isAutoHideEnabled(a)) {
                showNow(true);
                return;
            }
            showNow(true);
            schedule();
        }

        void hold() {
            holdCount++;
            cancelTimer();
            showNow(true);
        }

        void unhold() {
            if (holdCount > 0) holdCount--;
            if (holdCount == 0) applySettings(false);
        }

        void showNow(boolean animate) {
            Activity a = actRef.get();
            if (bar == null) return;
            animToken++;
            try { bar.animate().cancel(); } catch (Throwable ignore) {}
            boolean wasVisible = bar.getVisibility() == View.VISIBLE;
            try { bar.setVisibility(View.VISIBLE); } catch (Throwable ignore) {}
            if (!animate || wasVisible || a == null) {
                bar.setAlpha(1f);
                bar.setTranslationY(0f);
                return;
            }
            bar.setAlpha(0f);
            bar.setTranslationY(dp(a, 14));
            bar.animate().alpha(1f).translationY(0f).setDuration(200L)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }

        void hideNow(boolean animate) {
            cancelTimer();
            Activity a = actRef.get();
            if (bar == null) return;
            if (bar.getVisibility() != View.VISIBLE) return;
            final int token = ++animToken;
            try { bar.animate().cancel(); } catch (Throwable ignore) {}
            if (!animate || a == null) {
                bar.setAlpha(1f);
                bar.setTranslationY(0f);
                bar.setVisibility(View.GONE);
                return;
            }
            final View target = bar;
            target.animate().alpha(0f).translationY(dp(a, 14)).setDuration(180L)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override public void run() {
                            if (token == animToken && target == bar) {
                                target.setVisibility(View.GONE);
                                target.setAlpha(1f);
                                target.setTranslationY(0f);
                            }
                        }
                    }).start();
        }
    }
}
