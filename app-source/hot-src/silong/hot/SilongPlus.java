package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 巳泷资源库 10.5.0 · 增强能力
 * 1) 精简模式：文字 / 图片 / 视频 多选过滤（纯视频参考 vivo 观影模式），页面可逆、自动重扫懒加载。
 * 2) 元素屏蔽：任意元素、不限数量、单选/多选/默认父级，确认后立即结束模式、零刷新生效并永久持久化。
 */
public final class SilongPlus {
    private static final String PREF = "silong_plus";
    private static final String KEY_MASK = "compact_mask";
    private static final String KEY_LAST = "compact_last";

    private static final int COL_BG = 0x661A1A1A;
    private static final int COL_BTN = 0x331F1F1F;
    private static final int COL_BTN_STROKE = 0x2EFFFFFF;
    private static final int COL_CARD = 0x331F1F1F;
    private static final int COL_CARD_STROKE = 0x2EFFFFFF;
    private static final int COL_ACCENT = 0xFFE0E0E0;
    private static final int COL_ACCENT_LIGHT = 0xFFECECEC;
    private static final int COL_TEXT = 0xFFECECEC;
    private static final int COL_MUTED = 0xFFB3B3B3;

    private static final WeakHashMap<WebView, BlockBridge> BRIDGES = new WeakHashMap<WebView, BlockBridge>();
    // 只在 WebView 创建阶段（页面加载前）注入一次 JS 接口，避免加载完成后注入对当前文档不可见
    private static final WeakHashMap<WebView, Boolean> BRIDGE_ATTACHED = new WeakHashMap<WebView, Boolean>();

    private SilongPlus() {}

    // ================================================================ 通用小工具

    private static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    private static GradientDrawable bg(int color, float radiusPx, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        if (strokeColor != 0) g.setStroke(3, strokeColor);
        return g;
    }

    private static Drawable ripple(int color, float radiusPx, int strokeColor) {
        GradientDrawable content = bg(color, radiusPx, strokeColor);
        try {
            return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), content, null);
        } catch (Throwable t) {
            return content;
        }
    }

    private static void toast(Activity a, String s) {
        try { Toast.makeText(a, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
    }

    private static Object getField(Object obj, String name) {
        if (obj == null) return null;
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(obj);
        } catch (Throwable ignore) { return null; }
    }

    private static void setField(Object obj, String name, Object value) {
        if (obj == null) return;
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(obj, value);
        } catch (Throwable ignore) {}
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

    private static WebView currentWebView(Activity a) {
        Object tab = getField(a, "currentTab");
        if (tab == null) return null;
        Object wv = getField(tab, "webView");
        return (wv instanceof WebView) ? (WebView) wv : null;
    }

    private static String currentUrl(Activity a, WebView wv) {
        try {
            Object tab = getField(a, "currentTab");
            Object u = getField(tab, "url");
            if (u instanceof String && ((String) u).trim().length() > 0) return (String) u;
        } catch (Throwable ignore) {}
        try { if (wv != null && wv.getUrl() != null) return wv.getUrl(); } catch (Throwable ignore) {}
        return "";
    }

    private static Activity activityOf(WebView wv) {
        if (wv == null) return null;
        try {
            Context c = wv.getContext();
            int guard = 0;
            while (c != null && guard < 6) {
                if (c instanceof Activity) return (Activity) c;
                if (c instanceof ContextWrapper) c = ((ContextWrapper) c).getBaseContext(); else break;
                guard++;
            }
        } catch (Throwable ignore) {}
        return null;
    }

    private static String readAsset(Activity a, String name) {
        InputStream in = null;
        try {
            // 优先读取热更 ui.zip 中的新版脚本（assets/sl_*.js），旧 APK 也能随热更获得新粒子/屏蔽逻辑。
            try {
                java.io.File hf = HotRuntime.uiOverrideFile(a.getApplicationContext(), "assets/" + name);
                if (hf != null && hf.isFile()) in = new java.io.FileInputStream(hf);
            } catch (Throwable ignore) {}
            if (in == null) in = a.getAssets().open(name);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) {}
        }
    }

    private static int getCompactMask(Activity a) {
        try { return a.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY_MASK, 0); } catch (Throwable t) { return 0; }
    }

    private static String maskLabel(int mask) {
        List<String> names = new ArrayList<String>();
        if ((mask & 1) != 0) names.add("文字");
        if ((mask & 2) != 0) names.add("图片");
        if ((mask & 4) != 0) names.add("视频");
        if (names.isEmpty()) return "关闭";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) sb.append(" + ");
            sb.append(names.get(i));
        }
        return sb.toString();
    }

    // ================================================================ 精简模式

    public static void openCompactDialog(final Activity a) {
        if (a == null || a.isFinishing()) return;
        final WebView probe = currentWebView(a);
        if (probe == null) { toast(a, "当前没有可操作的页面"); return; }
        final SharedPreferences sp = a.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        int active = sp.getInt(KEY_MASK, 0);
        int last = sp.getInt(KEY_LAST, 3);
        if (last <= 0) last = 3;
        int init = active > 0 ? active : last;
        final boolean[] sel = new boolean[]{ (init & 1) != 0, (init & 2) != 0, (init & 4) != 0 };
        final int[] bits = new int[]{ 1, 2, 4 };
        final String[] titles = new String[]{ "文字", "图片", "视频" };
        final String[] subs = new String[]{ "只保留正文文字", "只保留图片画面", "只保留视频播放器" };

        final Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(bg(COL_BG, dp(a, 22), COL_BTN_STROKE));
        box.setPadding(dp(a, 18), dp(a, 16), dp(a, 18), dp(a, 16));
        box.setElevation(dp(a, 10));

        TextView title = new TextView(a);
        title.setText("精简模式");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView subTitle = new TextView(a);
        subTitle.setText(active > 0 ? ("当前已开启：" + maskLabel(active)) : "选择要保留的内容，可多选，确认后立即生效");
        subTitle.setTextColor(COL_ACCENT_LIGHT);
        subTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        subTitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(a, 5);
        slp.bottomMargin = dp(a, 12);
        box.addView(subTitle, slp);

        LinearLayout cards = new LinearLayout(a);
        cards.setOrientation(LinearLayout.HORIZONTAL);
        cards.setGravity(Gravity.CENTER);
        final LinearLayout[] cardViews = new LinearLayout[3];
        final TextView[] checkViews = new TextView[3];
        final TextView[] subViews = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            final LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setPadding(dp(a, 5), dp(a, 11), dp(a, 5), dp(a, 10));
            card.setFocusable(true);
            card.setClickable(true);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sel[idx] = !sel[idx];
                    updateCompactCards(a, sel, cardViews, checkViews, subViews, titles, subs, bits);
                }
            });
            final TextView tv = new TextView(a);
            tv.setText(titles[i]);
            tv.setTextColor(COL_TEXT);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            card.addView(tv);
            final TextView sv = new TextView(a);
            sv.setText(subs[i]);
            sv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
            sv.setGravity(Gravity.CENTER);
            sv.setSingleLine(true);
            sv.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams svlp = new LinearLayout.LayoutParams(-1, -2);
            svlp.topMargin = dp(a, 4);
            card.addView(sv, svlp);
            final TextView cv = new TextView(a);
            cv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            cv.setTypeface(null, android.graphics.Typeface.BOLD);
            cv.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams cvlp = new LinearLayout.LayoutParams(-1, -2);
            cvlp.topMargin = dp(a, 7);
            card.addView(cv, cvlp);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
            clp.setMargins(dp(a, 3), 0, dp(a, 3), 0);
            cards.addView(card, clp);
            cardViews[i] = card; checkViews[i] = cv; subViews[i] = sv;
        }
        box.addView(cards);
        updateCompactCards(a, sel, cardViews, checkViews, subViews, titles, subs, bits);

        TextView videoHint = new TextView(a);
        videoHint.setText("视频模式参考 vivo 浏览器的观影模式：只保留播放器并居中铺满，隐藏其余页面元素。");
        videoHint.setTextColor(COL_MUTED);
        videoHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        videoHint.setLineSpacing(dp(a, 1.5f), 1f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = dp(a, 9);
        hlp.bottomMargin = dp(a, 12);
        box.addView(videoHint, hlp);

        Button confirm = new Button(a);
        confirm.setAllCaps(false);
        confirm.setText("确认应用精简模式");
        confirm.setTextColor(Color.WHITE);
        confirm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        confirm.setTypeface(null, android.graphics.Typeface.BOLD);
        confirm.setBackground(ripple(0x2EFFFFFF, dp(a, 13), 0x66FFFFFF));
        confirm.setElevation(dp(a, 3));
        confirm.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int mask = 0;
                if (sel[0]) mask |= 1;
                if (sel[1]) mask |= 2;
                if (sel[2]) mask |= 4;
                if (mask == 0) { toast(a, "请至少选择文字、图片、视频中的一项"); return; }
                sp.edit().putInt(KEY_MASK, mask).putInt(KEY_LAST, mask).commit();
                d.dismiss();
                applyCompactToCurrent(a, mask);
                toast(a, "精简模式已开启：仅显示 " + maskLabel(mask));
            }
        });
        box.addView(confirm, new LinearLayout.LayoutParams(-1, dp(a, 46)));

        LinearLayout bottomRow = new LinearLayout(a);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(-1, -2);
        brlp.topMargin = dp(a, 8);
        if (active > 0) {
            Button close = new Button(a);
            close.setAllCaps(false);
            close.setText("关闭精简");
            close.setTextColor(COL_TEXT);
            close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            close.setTypeface(null, android.graphics.Typeface.BOLD);
            close.setBackground(ripple(COL_BTN, dp(a, 12), COL_CARD_STROKE));
            close.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sp.edit().putInt(KEY_MASK, 0).commit();
                    d.dismiss();
                    applyCompactToCurrent(a, 0);
                    toast(a, "已关闭精简模式，页面已恢复完整显示");
                }
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(a, 40), 1f);
            clp.setMargins(0, 0, dp(a, 5), 0);
            bottomRow.addView(close, clp);
        }
        Button cancel = new Button(a);
        cancel.setAllCaps(false);
        cancel.setText("取消");
        cancel.setTextColor(COL_MUTED);
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        cancel.setTypeface(null, android.graphics.Typeface.BOLD);
        cancel.setBackground(ripple(0x331F1F1F, dp(a, 12), COL_BTN_STROKE));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignore) {} }
        });
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(active > 0 ? 0 : -1, dp(a, 40), active > 0 ? 1f : 0f);
        bottomRow.addView(cancel, cancelLp);
        box.addView(bottomRow, brlp);

        d.setContentView(box);
        d.setCanceledOnTouchOutside(true);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setDimAmount(0.62f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
        if (w != null) {
            try {
                int screenW = a.getResources().getDisplayMetrics().widthPixels;
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.width = (int) (screenW * 0.92f);
                lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
                lp.gravity = Gravity.CENTER;
                w.setAttributes(lp);
            } catch (Throwable ignore) {}
        }
    }

    private static void updateCompactCards(Activity a, boolean[] sel, LinearLayout[] cards, TextView[] checks,
                                           TextView[] subs, String[] titles, String[] subTexts, int[] bits) {
        for (int i = 0; i < 3 && i < cards.length; i++) {
            boolean on = sel[i];
            LinearLayout card = cards[i];
            if (card == null) continue;
            card.setBackground(bg(on ? 0x66FFFFFF : COL_CARD, dp(a, 14), on ? 0x66FFFFFF : COL_CARD_STROKE));
            card.setElevation(dp(a, on ? 5 : 1.5f));
            try {
                if (card.getChildCount() > 0 && card.getChildAt(0) instanceof TextView) {
                    ((TextView) card.getChildAt(0)).setTextColor(on ? Color.WHITE : COL_TEXT);
                }
            } catch (Throwable ignore) {}
            if (checks[i] != null) {
                checks[i].setText(on ? "✓ 已选" : "未选");
                checks[i].setTextColor(on ? COL_ACCENT_LIGHT : COL_MUTED);
            }
            if (subs[i] != null) subs[i].setTextColor(on ? COL_TEXT : COL_MUTED);
        }
    }

    private static String buildCompactJs(Activity a, int mask) {
        String js = readAsset(a, "sl_compact.js");
        if (js == null || js.length() == 0) return "(function(){})();";
        return js.replace("__SL_MASK__", String.valueOf(mask));
    }

    private static void applyCompactToCurrent(Activity a, int mask) {
        WebView wv = currentWebView(a);
        if (wv == null) { toast(a, "当前没有可操作的页面"); return; }
        try { wv.evaluateJavascript(buildCompactJs(a, mask), null); }
        catch (Throwable t) { toast(a, "精简模式应用失败"); }
    }

    // ================================================================ 元素屏蔽即时生效

    public static void startElementBlock(final Activity a) {
        if (a == null || a.isFinishing()) return;
        final WebView wv = currentWebView(a);
        if (wv == null) { toast(a, "当前没有可操作的页面"); return; }
        final String url = currentUrl(a, wv);
        setField(a, "isBlockSelectMode", Boolean.TRUE);
        setField(a, "isBlockMultiSelect", Boolean.TRUE);
        setField(a, "silongBlockSelectUrl", url);
        setField(a, "silongLastClickSelector", null);
        Object ms = getField(a, "multiSelectedSelectors");
        if (ms instanceof List) { try { ((List<?>) ms).clear(); } catch (Throwable ignore) {} }
        ensureBridge(wv, a, url);
        try {
            String engine = readAsset(a, "sl_block_apply.js");
            String picker = readAsset(a, "sl_block_picker.js");
            wv.evaluateJavascript(engine + "\n" + picker, null);
        } catch (Throwable t) {
            toast(a, "开启元素屏蔽失败");
            return;
        }
        toast(a, "元素屏蔽已开启：任意元素可选，支持单选 / 多选 / 选父级，确认后立即生效并自动补位");
    }

    /** 在 WebView 创建、页面开始加载之前绑定原生桥；之后页面内随时可用 window.SilongBlock。 */
    public static void attachBridge(WebView wv, Activity a) {
        if (wv == null || a == null) return;
        try {
            BlockBridge bridge = BRIDGES.get(wv);
            if (bridge == null) bridge = new BlockBridge(a, wv, "");
            bridge.act = a;
            bridge.wv = wv;
            BRIDGES.put(wv, bridge);
            if (!BRIDGE_ATTACHED.containsKey(wv)) {
                wv.addJavascriptInterface(bridge, "SilongBlock");
                BRIDGE_ATTACHED.put(wv, Boolean.TRUE);
            }
        } catch (Throwable ignore) {}
    }

    /** 复用已绑定的桥对象，只刷新当前页面 URL，不重复 addJavascriptInterface。 */
    private static void ensureBridge(WebView wv, Activity a, String url) {
        if (wv == null || a == null) return;
        try {
            attachBridge(wv, a);
            BlockBridge bridge = BRIDGES.get(wv);
            if (bridge != null) bridge.url = url == null ? "" : url;
            if (!BRIDGE_ATTACHED.containsKey(wv)) {
                if (bridge == null) { bridge = new BlockBridge(a, wv, url); BRIDGES.put(wv, bridge); }
                wv.addJavascriptInterface(bridge, "SilongBlock");
                BRIDGE_ATTACHED.put(wv, Boolean.TRUE);
            }
        } catch (Throwable ignore) {}
    }

    /** 强制退出屏蔽状态：清理原生标记与旧浮层，供首页按钮/异常恢复兜底。 */
    public static void forceExitBlock(final Activity a) {
        if (a == null) return;
        try {
            setField(a, "isBlockSelectMode", Boolean.FALSE);
            setField(a, "isBlockMultiSelect", Boolean.FALSE);
            Object ms = getField(a, "multiSelectedSelectors");
            if (ms instanceof List) { try { ((List<?>) ms).clear(); } catch (Throwable ignore) {} }
            call(a, "exitBlockSelectMode", new Class<?>[0]);
        } catch (Throwable ignore) {}
    }

    /** 必须为 public：保证 WebView 的 JavaBridge 能稳定反射到 @JavascriptInterface 方法。 */
    public static final class BlockBridge {
        Activity act;
        WebView wv;
        volatile String url;

        BlockBridge(Activity act, WebView wv, String url) {
            this.act = act;
            this.wv = wv;
            this.url = url == null ? "" : url;
        }

        @JavascriptInterface
        public void commit(final String json) {
            final Activity a = act;
            final WebView w = wv;
            if (a == null || w == null) return;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override public void run() {
                    try {
                        JSONArray arr = new JSONArray(json == null ? "[]" : json);
                        String cur = currentUrl(a, w);
                        if (cur == null || cur.trim().length() == 0) cur = url;
                        int saved = 0;
                        List<String> selList = new ArrayList<String>();
                        for (int i = 0; i < arr.length(); i++) {
                            String sel = arr.optString(i, "").trim();
                            if (sel.length() == 0) continue;
                            selList.add(sel);
                            if (persistSelector(a, cur, sel)) saved++;
                        }
                        // 确认屏蔽 = 立即结束屏蔽模式，恢复原生导航与返回能力
                        try {
                            setField(a, "isBlockSelectMode", Boolean.FALSE);
                            setField(a, "isBlockMultiSelect", Boolean.FALSE);
                        } catch (Throwable ignore) {}
                        try { call(a, "exitBlockSelectMode", new Class<?>[0]); } catch (Throwable ignore) {}
                        // 原生旧管线同步一次持久化规则，再注入增强引擎（立即回流 + 后续动态节点 + 空壳折叠）
                        try { call(a, "applyBlockedSelectors", new Class<?>[]{ WebView.class, String.class }, w, cur); } catch (Throwable ignore) {}
                        injectBlockedApply(a, w, cur, selList);
                        if (saved > 0) toast(a, "已屏蔽 " + saved + " 个元素，已保存并自动补位");
                        else toast(a, "屏蔽已生效，但保存规则失败");
                    } catch (Throwable t) {
                        try { forceExitBlock(a); } catch (Throwable ignore) {}
                        toast(a, "屏蔽保存失败，已退出屏蔽模式");
                    }
                }
            });
        }

        @JavascriptInterface
        public void exitMode() {
            final Activity a = act;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override public void run() { forceExitBlock(a); }
            });
        }

        @JavascriptInterface
        public void openManager() {
            final Activity a = act;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override public void run() {
                    forceExitBlock(a);
                    try { call(a, "showBlockedElementsManagerDialog", new Class<?>[0]); }
                    catch (Throwable ignore) { toast(a, "屏蔽管理打开失败"); }
                }
            });
        }

        @JavascriptInterface
        public void setCompact(final int mask) {
            final Activity a = act;
            final WebView w = wv;
            if (a == null) return;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override public void run() {
                    try {
                        SharedPreferences sp = a.getSharedPreferences(PREF, Context.MODE_PRIVATE);
                        if (mask <= 0) {
                            sp.edit().putInt(KEY_MASK, 0).commit();
                            if (w != null) {
                                try { w.evaluateJavascript(buildCompactJs(a, 0), null); } catch (Throwable ignore) {}
                            }
                            toast(a, "已退出精简模式，刷新后不会恢复");
                        } else {
                            sp.edit().putInt(KEY_MASK, mask).putInt(KEY_LAST, mask).commit();
                            if (w != null) {
                                try { w.evaluateJavascript(buildCompactJs(a, mask), null); } catch (Throwable ignore) {}
                            }
                            toast(a, "精简模式已开启：仅显示 " + maskLabel(mask));
                        }
                    } catch (Throwable ignore) {}
                }
            });
        }

        /** 11.3.7：页面滑动桥：通知原生重新唤出底部导航栏（也兼容内层滚动容器）。 */
        @JavascriptInterface
        public void navScroll() {
            final WebView w = wv;
            if (w == null) return;
            try { NavAutoHide.onWebViewScrolled(w); } catch (Throwable ignore) {}
        }

        /** 11.3.5：异步截取当前窗口像素，返回每个被选元素的真实颜色网格（红花/绿叶等原始色彩），
         *  供网页端按位置生成粉碎粒子；失败时回退 CSS 颜色，不影响屏蔽本身。
         *  11.3.7：PixelCopy 改为反射调用并限制 API 26+，避免 Android 7/8 启动校验 NoClassDefFoundError。 */
        @JavascriptInterface
        public void sampleColors(final String itemsJson, final String cbId) {
            final Activity a = act;
            final WebView w = wv;
            if (a == null || w == null || itemsJson == null) return;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override public void run() {
                    try {
                        final int[] loc = new int[2];
                        w.getLocationInWindow(loc);
                        final int dw = a.getWindow().getDecorView().getWidth();
                        final int dh = a.getWindow().getDecorView().getHeight();
                        if (dw <= 0 || dh <= 0) { replyColors(w, cbId, "[]"); return; }
                        try {
                            final Bitmap bmp = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888);
                            if (android.os.Build.VERSION.SDK_INT >= 26) {
                                if (requestPixelCopy(a, w, loc, dw, dh, bmp, itemsJson, cbId)) return;
                            }
                        } catch (Throwable ignore) {}
                        fallbackDrawColors(w, itemsJson, cbId);
                    } catch (Throwable t) { replyColors(w, cbId, "[]"); }
                }
            });
        }

        private boolean requestPixelCopy(final Activity a, final WebView w, final int[] loc,
                                         final int dw, final int dh, final Bitmap bmp,
                                         final String itemsJson, final String cbId) {
            try {
                if (a.getWindow() == null) return false;
                Class<?> pc = Class.forName("android.view.PixelCopy");
                Class<?> listenerCls = Class.forName("android.view.PixelCopy$OnPixelCopyFinishedListener");
                Object listener = java.lang.reflect.Proxy.newProxyInstance(
                        listenerCls.getClassLoader(), new Class<?>[]{listenerCls},
                        new java.lang.reflect.InvocationHandler() {
                            @Override public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) {
                                try {
                                    int result = (args != null && args.length > 0 && args[0] instanceof Integer) ? (Integer) args[0] : -1;
                                    if (result == 0) { // PixelCopy.SUCCESS
                                        String out = sampleItems(bmp, loc[0], loc[1], w.getScale(), itemsJson);
                                        replyColors(w, cbId, out);
                                    } else {
                                        fallbackDrawColors(w, itemsJson, cbId);
                                    }
                                } catch (Throwable t) { replyColors(w, cbId, "[]"); }
                                return null;
                            }
                        });
                java.lang.reflect.Method req = pc.getMethod("request", android.view.Window.class, Rect.class,
                        Bitmap.class, listenerCls, Handler.class);
                req.invoke(null, a.getWindow(), new Rect(0, 0, dw, dh), bmp, listener,
                        new Handler(Looper.getMainLooper()));
                return true;
            } catch (Throwable t) {
                return false;
            }
        }

        private void fallbackDrawColors(final WebView w, final String itemsJson, final String cbId) {
            try {
                int vw = w.getWidth(), vh = w.getHeight();
                if (vw <= 0 || vh <= 0) { replyColors(w, cbId, "[]"); return; }
                Bitmap bmp = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                w.draw(c);
                String out = sampleItems(bmp, 0, 0, w.getScale(), itemsJson);
                replyColors(w, cbId, out);
            } catch (Throwable t) { replyColors(w, cbId, "[]"); }
        }

        private void replyColors(final WebView w, final String cbId, final String json) {
            if (w == null || cbId == null) return;
            final String script = "window.__silongPixelColors&&window.__silongPixelColors("
                    + JSONObject.quote(cbId) + "," + JSONObject.quote(json == null ? "[]" : json) + ")";
            w.post(new Runnable() {
                @Override public void run() {
                    try { w.evaluateJavascript(script, null); } catch (Throwable ignore) {}
                }
            });
        }

        private String sampleItems(final Bitmap bmp, int offX, int offY, float scale, final String itemsJson) {
            JSONArray out = new JSONArray();
            try {
                if (bmp == null || bmp.isRecycled()) return "[]";
                if (scale < 0.2f) scale = bmp.getDensity() > 0 ? bmp.getDensity() / 160f : 1f;
                JSONArray items = new JSONArray(itemsJson == null ? "[]" : itemsJson);
                int bw = bmp.getWidth(), bh = bmp.getHeight();
                for (int idx = 0; idx < items.length(); idx++) {
                    JSONObject it = items.optJSONObject(idx);
                    if (it == null) { out.put(new JSONObject()); continue; }
                    double dl = it.optDouble("l", 0), dt = it.optDouble("t", 0);
                    double dw = it.optDouble("w", 0), dh = it.optDouble("h", 0);
                    if (dw < 2 || dh < 2) { out.put(new JSONObject()); continue; }
                    int x0 = (int) Math.floor(offX + dl * scale);
                    int y0 = (int) Math.floor(offY + dt * scale);
                    int x1 = (int) Math.ceil(offX + (dl + dw) * scale);
                    int y1 = (int) Math.ceil(offY + (dt + dh) * scale);
                    x0 = Math.max(0, Math.min(bw - 1, x0)); y0 = Math.max(0, Math.min(bh - 1, y0));
                    x1 = Math.max(x0 + 1, Math.min(bw, x1)); y1 = Math.max(y0 + 1, Math.min(bh, y1));
                    int gw = 12, gh = 8;
                    JSONArray grid = new JSONArray();
                    Map<Integer, long[]> buckets = new java.util.HashMap<Integer, long[]>();
                    for (int gy = 0; gy < gh; gy++) {
                        for (int gx = 0; gx < gw; gx++) {
                            int px = x0 + (int) (((gx + 0.5) / gw) * (x1 - x0));
                            int py = y0 + (int) (((gy + 0.5) / gh) * (y1 - y0));
                            px = Math.max(0, Math.min(bw - 1, px)); py = Math.max(0, Math.min(bh - 1, py));
                            int argb = 0;
                            try { argb = bmp.getPixel(px, py); } catch (Throwable ignore) {}
                            int aa = (argb >>> 24) & 255, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
                            // 跳过透明、高光白底、极暗阴影，让花瓣/叶子等主体颜色成为粒子主色。
                            boolean skip = aa < 96 || (r > 244 && g > 244 && b > 244) || (r < 8 && g < 8 && b < 8);
                            if (skip) { grid.put(""); continue; }
                            grid.put(String.format("#%02X%02X%02X", r, g, b));
                            int key = ((r >> 4) << 8) | ((g >> 4) << 4) | (b >> 4);
                            long[] acc = buckets.get(key);
                            if (acc == null) { acc = new long[]{0, 0, 0, 0}; buckets.put(key, acc); }
                            acc[0]++; acc[1] += r; acc[2] += g; acc[3] += b;
                        }
                    }
                    java.util.List<long[]> list = new java.util.ArrayList<long[]>(buckets.values());
                    java.util.Collections.sort(list, new java.util.Comparator<long[]>() {
                        @Override public int compare(long[] a, long[] b) { return Long.compare(b[0], a[0]); }
                    });
                    JSONArray palette = new JSONArray();
                    java.util.List<int[]> picked = new java.util.ArrayList<int[]>();
                    for (int k = 0; k < list.size() && palette.length() < 8; k++) {
                        long[] acc = list.get(k);
                        if (acc[0] <= 0) continue;
                        int r = (int) (acc[1] / acc[0]), g = (int) (acc[2] / acc[0]), b = (int) (acc[3] / acc[0]);
                        boolean tooClose = false;
                        for (int q = 0; q < picked.size(); q++) {
                            int[] p = picked.get(q);
                            int dr = p[0] - r, dg = p[1] - g, db = p[2] - b;
                            if (dr * dr + dg * dg + db * db < 1600) { tooClose = true; break; }
                        }
                        if (tooClose && palette.length() >= 4) continue;
                        picked.add(new int[]{r, g, b});
                        palette.put(String.format("#%02X%02X%02X", r, g, b));
                    }
                    JSONObject res = new JSONObject();
                    res.put("g", grid); res.put("w", gw); res.put("h", gh); res.put("c", palette);
                    out.put(res);
                }
            } catch (Throwable t) { return "[]"; }
            return out.toString();
        }

        @JavascriptInterface
        public void toastMsg(final String msg) {
            final Activity a = act;
            if (a == null || msg == null) return;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override public void run() { toast(a, msg); }
            });
        }
    }

    private static boolean persistSelector(Activity a, String url, String sel) {
        try {
            Method m = a.getClass().getDeclaredMethod("persistBlockedSelector", String.class, String.class);
            m.setAccessible(true);
            m.invoke(a, url, sel);
            return true;
        } catch (Throwable t) {
            try {
                Method m1 = a.getClass().getDeclaredMethod("persistBlockedSelector", String.class);
                m1.setAccessible(true);
                m1.invoke(a, sel);
                return true;
            } catch (Throwable t2) {
                return false;
            }
        }
    }

    private static List<String> collectBlockedSelectors(Activity a, String url) {
        LinkedHashSet<String> out = new LinkedHashSet<String>();
        try {
            Object mapObj = getField(a, "blockedSelectors");
            if (!(mapObj instanceof Map)) return new ArrayList<String>();
            Map<?, ?> map = (Map<?, ?>) mapObj;
            String hostKey = null;
            try {
                Object hk = call(a, "getHostKey", new Class<?>[]{ String.class }, url);
                if (hk instanceof String) hostKey = (String) hk;
            } catch (Throwable ignore) {}
            if (hostKey == null || hostKey.length() == 0) {
                try {
                    Uri u = Uri.parse(url);
                    String h = u == null ? null : u.getHost();
                    if (h != null) {
                        h = h.toLowerCase(Locale.US);
                        if (h.startsWith("www.")) h = h.substring(4);
                        hostKey = h;
                    }
                } catch (Throwable ignore) {}
            }
            if (hostKey != null) addSelectorSet(out, map.get(hostKey));
            addSelectorSet(out, map.get("::global::"));
        } catch (Throwable ignore) {}
        return new ArrayList<String>(out);
    }

    private static void addSelectorSet(LinkedHashSet<String> out, Object setObj) {
        if (setObj instanceof Set) {
            for (Object o : (Set<?>) setObj) {
                if (o instanceof String) {
                    String s = ((String) o).trim();
                    if (s.length() > 0) out.add(s);
                }
            }
        } else if (setObj instanceof Iterable) {
            for (Object o : (Iterable<?>) setObj) {
                if (o instanceof String) {
                    String s = ((String) o).trim();
                    if (s.length() > 0) out.add(s);
                }
            }
        }
    }

    private static void injectBlockedApply(Activity a, WebView wv, String url, List<String> extra) {
        if (wv == null) return;
        try {
            List<String> selList = collectBlockedSelectors(a, url);
            if (extra != null && !extra.isEmpty()) {
                LinkedHashSet<String> merged = new LinkedHashSet<String>(extra);
                merged.addAll(selList);
                selList = new ArrayList<String>(merged);
            }
            JSONArray ja = new JSONArray();
            for (String s : selList) { if (s != null && s.trim().length() > 0) ja.put(s.trim()); }
            String engine = readAsset(a, "sl_block_apply.js");
            if (engine == null || engine.length() == 0) return;
            String js = engine + "\n;try{window.__slBlockPlus&&window.__slBlockPlus.apply(" + ja.toString() + ");}catch(e){}";
            wv.evaluateJavascript(js, null);
        } catch (Throwable ignore) {}
    }

    // ================================================================ 页面加载完成后的自动应用

    public static void onPageStarted(WebView wv, String url) {
        // 页面真正开始加载时，上一轮注入的选择器/屏蔽浮条已随文档销毁；同步清理原生状态，杜绝卡死在“未选中元素”
        Activity a = activityOf(wv);
        if (a == null) return;
        try {
            Object bs = getField(a, "isBlockSelectMode");
            Object bm = getField(a, "isBlockMultiSelect");
            if (Boolean.TRUE.equals(bs) || Boolean.TRUE.equals(bm)) forceExitBlock(a);
        } catch (Throwable ignore) {}
    }

    public static void onPageFinished(final WebView wv, final String url) {
        if (wv == null || url == null) return;
        final String low = url.toLowerCase(Locale.US);
        if (!(low.startsWith("http://") || low.startsWith("https://"))) return;
        final Activity a = activityOf(wv);
        if (a == null) return;
        ensureBridge(wv, a, url);
        final Handler h = new Handler(Looper.getMainLooper());
        final int mask = getCompactMask(a);
        if (mask > 0) {
            wv.postDelayed(new Runnable() {
                @Override public void run() {
                    try { wv.evaluateJavascript(buildCompactJs(a, mask), null); } catch (Throwable ignore) {}
                }
            }, 180);
        }
        final List<String> sels = collectBlockedSelectors(a, url);
        if (!sels.isEmpty()) {
            wv.postDelayed(new Runnable() {
                @Override public void run() {
                    try { injectBlockedApply(a, wv, url, null); } catch (Throwable ignore) {}
                }
            }, 120);
        }
    }
}