package silong.hot;
import silong.gay.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

/**
 * 更新提醒（10.7.2）：
 * - 默认弱提醒：发现新版本只在底栏「设置」图标右上角叠加红点（绝对定位，不占位、不影响文字对齐）；
 * - 强提醒：发现新版本弹窗（立即更新 / 后台更新 / 暂不更新）；
 * - 静默更新：自动后台极速下载并安装；
 * - 设置弹窗顶部固定提供「更新与提醒」面板：检查新版本、下载管理、弱/强/静默三种模式可调。
 */
public final class SilongUpdateHelper {
    private static final int DOT_RED = 0xFFFF3B30;
    private static final int COL_CARD = 0x331F1F1F;
    private static final int COL_LINE = 0x2EFFFFFF;
    private static final int COL_TEXT = 0xFFECECEC;
    private static final int COL_TXT2 = 0xFFB3B3B3;
    private static final int COL_ACCENT = 0xFFE6E6E6;
    private static final String PREF_FILE = "app_prefs";
    private static final String PREF_PENDING_VERSION = "pref_pending_update_version";
    private static final String PREF_UPDATE_PROMPT = "pref_update_prompt";
    private static final String PREF_AUTO_SILENT = "pref_update_auto_install_silent";
    private static final String PREF_UPDATE_MODE = "pref_update_mode";
    private static final String TAG_CARD = "silong_update_card";
    private static final String TAG_RESUME = "silong_resume_card";
    private static final WeakHashMap<Activity, TextView> SETTINGS_ICONS = new WeakHashMap<Activity, TextView>();
    private static final WeakHashMap<Activity, View> DOT_VIEWS = new WeakHashMap<Activity, View>();

    private SilongUpdateHelper() {}

    private static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }

    private static GradientDrawable round(int fill, int stroke, int radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    /** 底栏「设置」绑定：把红点改成图标右上角绝对叠加的小圆点，不改文字、不占布局。 */
    public static void bindSettingsButton(Activity a, LinearLayout settingsBox) {
        if (a == null || settingsBox == null) return;
        try {
            if (settingsBox.getChildCount() > 0) {
                View first = settingsBox.getChildAt(0);
                if (first instanceof TextView) {
                    TextView icon = (TextView) first;
                    if (icon.getParent() instanceof FrameLayout && "sl_icon_holder".equals(((View) icon.getParent()).getTag())) {
                        SETTINGS_ICONS.put(a, icon);
                        View dot = ((FrameLayout) icon.getParent()).findViewWithTag("sl_red_dot");
                        if (dot != null) DOT_VIEWS.put(a, dot);
                    } else if (icon.getParent() instanceof ViewGroup) {
                        ViewGroup parent = (ViewGroup) icon.getParent();
                        int idx = parent.indexOfChild(icon);
                        ViewGroup.LayoutParams oldLp = icon.getLayoutParams();
                        parent.removeViewAt(idx);
                        FrameLayout holder = new FrameLayout(a);
                        holder.setTag("sl_icon_holder");
                        if (oldLp instanceof LinearLayout.LayoutParams) {
                            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) oldLp;
                            holder.setLayoutParams(new LinearLayout.LayoutParams(lp.width, lp.height, lp.weight));
                        } else if (oldLp != null) {
                            holder.setLayoutParams(new LinearLayout.LayoutParams(oldLp.width, oldLp.height));
                        } else {
                            holder.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
                        }
                        icon.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));
                        holder.addView(icon);
                        View dot = new View(a);
                        dot.setTag("sl_red_dot");
                        GradientDrawable g = new GradientDrawable();
                        g.setShape(GradientDrawable.OVAL);
                        g.setColor(DOT_RED);
                        dot.setBackground(g);
                        dot.setVisibility(View.GONE);
                        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(dp(a, 8), dp(a, 8));
                        dlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                        dlp.leftMargin = dp(a, 12);
                        dlp.topMargin = dp(a, 0);
                        holder.addView(dot, dlp);
                        parent.addView(holder, idx);
                        SETTINGS_ICONS.put(a, icon);
                        DOT_VIEWS.put(a, dot);
                    }
                }
            }
            refreshBadge(a);
        } catch (Throwable ignore) {}
    }

    /** 自动检查发现新版本后走弱提醒：仅刷新红点，不弹窗、不后台下载。 */
    public static void showWeakBadge(Activity a) { refreshBadge(a); }

    /** 根据 app_prefs 中的待更新版本与当前版本比较，刷新底栏设置红点。 */
    public static void refreshBadge(Activity a) {
        if (a == null) return;
        try {
            boolean show = hasPendingUpdate(a);
            View dot = DOT_VIEWS.get(a);
            if (dot != null) dot.setVisibility(show ? View.VISIBLE : View.GONE);
        } catch (Throwable ignore) {}
    }

    public static boolean hasPendingUpdate(Context c) {
        if (c == null) return false;
        try {
            SharedPreferences sp = c.getSharedPreferences(PREF_FILE, 0);
            String pending = sp.getString(PREF_PENDING_VERSION, "");
            if (pending == null || pending.trim().isEmpty()) return false;
            String current = currentVersion(c);
            return compareVersions(pending, current) > 0;
        } catch (Throwable ignore) { return false; }
    }

    private static String currentVersion(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName == null ? "" : pi.versionName;
        } catch (Throwable ignore) { return ""; }
    }

    private static int compareVersions(String a, String b) {
        int[] va = parseVersion(a), vb = parseVersion(b);
        int n = Math.max(va.length, vb.length);
        for (int i = 0; i < n; i++) {
            int x = i < va.length ? va[i] : 0, y = i < vb.length ? vb[i] : 0;
            if (x != y) return x > y ? 1 : -1;
        }
        return 0;
    }

    private static int[] parseVersion(String v) {
        if (v == null) return new int[0];
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        List<Integer> nums = new ArrayList<Integer>();
        int cur = -1;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') { if (cur < 0) cur = 0; cur = cur * 10 + (ch - '0'); }
            else if (cur >= 0) { nums.add(cur); cur = -1; }
        }
        if (cur >= 0) nums.add(cur);
        int[] out = new int[nums.size()];
        for (int i = 0; i < out.length; i++) out[i] = nums.get(i);
        return out;
    }

    // ------------------------------------------------------------------ 更新模式（弱 / 强 / 静默）

    public static String modeOf(Context c) {
        SharedPreferences sp = c.getSharedPreferences(PREF_FILE, 0);
        String m = sp.getString(PREF_UPDATE_MODE, "");
        if ("weak".equals(m) || "strong".equals(m) || "silent".equals(m)) return m;
        boolean silent = sp.getBoolean(PREF_AUTO_SILENT, false);
        boolean prompt = sp.getBoolean(PREF_UPDATE_PROMPT, false);
        if (silent) return "silent";
        return prompt ? "strong" : "weak";
    }

    private static String modeLabel(String mode) {
        if ("strong".equals(mode)) return "强提醒（发现新版弹窗）";
        if ("silent".equals(mode)) return "静默更新（后台自动下载安装）";
        return "弱提醒（设置按钮右上角红点）";
    }

    public static void setMode(Activity a, String mode) {
        if (a == null || mode == null) return;
        boolean strong = "strong".equals(mode), silent = "silent".equals(mode);
        SharedPreferences sp = a.getSharedPreferences(PREF_FILE, 0);
        sp.edit().putString(PREF_UPDATE_MODE, mode)
                .putBoolean(PREF_UPDATE_PROMPT, strong)
                .putBoolean(PREF_AUTO_SILENT, silent).apply();
        // 同步原有 MainActivity 内存字段，立即生效（无需重启）
        try { setField(a, "updatePromptEnabled", strong); } catch (Throwable ignore) {}
        try { setField(a, "updateAutoInstallSilent", silent); } catch (Throwable ignore) {}
        refreshBadge(a);
    }

    private static void setField(Object o, String name, boolean val) throws Exception {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.setBoolean(o, val);
    }

    /** 自动检查发现新版本后的动作：0=弱提醒红点，1=强提醒弹窗，2=静默后台下载安装。 */
    public static int autoDecision(Activity a) {
        try {
            String m = modeOf(a);
            if ("silent".equals(m)) return 2;
            if ("strong".equals(m)) return 1;
            return 0;
        } catch (Throwable ignore) { return 0; }
    }

    // ------------------------------------------------------------------ 设置内嵌「更新与提醒」面板

    private static TextView tv(Activity a, String text, float sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(a, 2), 1f);
        return t;
    }

    private static Button btn(Activity a, String text, boolean primary) {
        Button b = new Button(a);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        b.setTextColor(primary ? 0xFFFFFFFF : COL_TEXT);
        b.setPadding(dp(a, 10), dp(a, 6), dp(a, 10), dp(a, 6));
        b.setMinHeight(dp(a, 40));
        b.setMinWidth(0);
        b.setBackground(round(primary ? 0x2EFFFFFF : 0x331F1F1F, primary ? 0x66FFFFFF : COL_LINE, 11, a));
        return b;
    }

    private static Button modeBtn(Activity a, String label, boolean on) {
        Button b = btn(a, label, on);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        b.setPadding(dp(a, 4), dp(a, 6), dp(a, 4), dp(a, 6));
        return b;
    }

    /** 构造「更新与提醒」卡片：检查新版本 + 下载管理 + 弱/强/静默模式。 */
    public static LinearLayout buildUpdateCard(final Activity a) {
        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setTag(TAG_CARD);
        card.setPadding(dp(a, 13), dp(a, 12), dp(a, 13), dp(a, 12));
        card.setBackground(round(COL_CARD, COL_LINE, 16, a));

        TextView h = tv(a, "更新与提醒", 15.5f, COL_ACCENT, true);
        card.addView(h);
        final TextView status = tv(a, "", 12f, COL_TXT2, false);
        status.setPadding(0, dp(a, 4), 0, dp(a, 6));
        card.addView(status);

        LinearLayout row1 = new LinearLayout(a);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        Button check = btn(a, "检查新版本", true);
        check.setTag("silong_settings_check_update");
        check.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { SilongNativeCenter.checkUpdate(a, status); }
        });
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, -2, 1f);
        lp1.setMargins(0, 0, dp(a, 4), 0);
        row1.addView(check, lp1);
        Button mgr = btn(a, "下载管理", false);
        mgr.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { SilongNativeCenter.openDownloadManager(a); }
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -2, 1f);
        lp2.setMargins(dp(a, 4), 0, 0, 0);
        row1.addView(mgr, lp2);
        card.addView(row1);

        boolean lightMode = true;
        try { lightMode = !SilongEdition.isFullEdition(a); } catch (Throwable ignore) {}
        Button hotSync = btn(a, lightMode ? "同步仓库网页" : "同步刷新（网页 + 原生模块）", false);
        hotSync.setTag("silong_hot_sync");
        hotSync.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    if (SilongEdition.isFullEdition(a)) {
                        HotRuntime.checkNow(a, true);
                    } else {
                        SilongEdition.checkLightVersion(a, true);
                    }
                } catch (Throwable ignore) {}
            }
        });
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(-1, -2);
        lp3.setMargins(0, dp(a, 7), 0, 0);
        card.addView(hotSync, lp3);

        final String[] modes = new String[]{"weak", "strong", "silent"};
        final String[] labels = new String[]{"弱提醒", "强提醒", "静默更新"};
        final Button[] mbs = new Button[3];
        final Runnable refresh = new Runnable() {
            @Override public void run() {
                String cur = modeOf(a);
                for (int i = 0; i < 3; i++) {
                    boolean on = modes[i].equals(cur);
                    Button b = mbs[i];
                    b.setTextColor(on ? 0xFFFFFFFF : COL_TEXT);
                    b.setBackground(round(on ? 0x2EFFFFFF : 0x331F1F1F, on ? 0x66FFFFFF : COL_LINE, 11, a));
                }
                status.setText("当前版本 " + currentVersion(a) + " · " + modeLabel(cur)
                        + "\n弱提醒：设置右上角红点｜强提醒：弹窗｜静默更新：自动后台下载安装");
            }
        };
        LinearLayout row2 = new LinearLayout(a);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lpr = new LinearLayout.LayoutParams(-1, -2);
        lpr.setMargins(0, dp(a, 7), 0, 0);
        row2.setLayoutParams(lpr);
        for (int i = 0; i < 3; i++) {
            final String m = modes[i];
            final Button b = modeBtn(a, labels[i], false);
            mbs[i] = b;
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    setMode(a, m);
                    try { if (v.getParent() != null && v.getParent().getParent() != null) v.getParent().getParent().requestLayout(); } catch (Throwable ignore) {}
                    // 找到卡片内状态文本并刷新
                    refreshModesInCard(a, card);
                }
            });
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.setMargins(dp(a, 3), 0, dp(a, 3), 0);
            row2.addView(b, mlp);
        }
        card.addView(row2);
        refresh.run();
        TextView tip = tv(a, "更新包走多线程极速下载 + ZIP/CRC/包名/签名完整校验，校验通过才安装。", 11.5f, COL_TXT2, false);
        tip.setPadding(0, dp(a, 7), 0, 0);
        card.addView(tip);
        return card;
    }

    /** 只刷新卡片里的模式按钮与状态文本（不重建卡片）。 */
    private static void refreshModesInCard(final Activity a, final LinearLayout card) {
        try {
            String cur = modeOf(a);
            String[] modes = new String[]{"weak", "strong", "silent"};
            String[] labels = new String[]{"弱提醒", "强提醒", "静默更新"};
            for (int i = 0; i < 3; i++) {
                Button b = findButtonInCard(card, labels[i]);
                if (b != null) {
                    boolean on = modes[i].equals(cur);
                    b.setTextColor(on ? 0xFFFFFFFF : COL_TEXT);
                    b.setBackground(round(on ? 0x2EFFFFFF : 0x331F1F1F, on ? 0x66FFFFFF : COL_LINE, 11, a));
                }
            }
            TextView status = null;
            List<View> all = new ArrayList<View>();
            collectViews(card, all);
            for (View v : all) {
                if (v instanceof TextView && !(v instanceof Button)) {
                    CharSequence cs = ((TextView) v).getText();
                    if (cs != null && cs.toString().startsWith("当前版本")) { status = (TextView) v; break; }
                }
            }
            if (status != null) {
                status.setText("当前版本 " + currentVersion(a) + " · " + modeLabel(cur)
                        + "\n弱提醒：设置右上角红点｜强提醒：弹窗｜静默更新：自动后台下载安装");
            }
        } catch (Throwable ignore) {}
    }

    private static Button findButtonInCard(ViewGroup card, String text) {
        List<View> all = new ArrayList<View>();
        collectViews(card, all);
        for (View v : all) {
            if (v instanceof Button) {
                CharSequence cs = ((Button) v).getText();
                if (cs != null && text.equals(cs.toString().trim())) return (Button) v;
            }
        }
        return null;
    }

    /** 设置弹窗末尾调用：把「更新与提醒」卡片固定塞到设置面板最顶部。 */
    public static void injectSettingsPanel(Activity a, Dialog d) {
        if (a == null || d == null) return;
        try {
            View decor = d.getWindow() != null ? d.getWindow().getDecorView() : null;
            if (decor == null) return;
            if (decor.findViewWithTag(TAG_CARD) != null) return;
            ViewGroup host = findSettingsRoot(decor);
            if (host == null) return;
            LinearLayout card = buildUpdateCard(a);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, 0, 0, dp(a, 10));
            host.addView(card, 0, lp);
            if (decor.findViewWithTag(TAG_RESUME) == null) {
                LinearLayout resume = buildResumeCard(a);
                LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-1, -2);
                lp2.setMargins(0, 0, 0, dp(a, 10));
                host.addView(resume, Math.min(1, host.getChildCount()), lp2);
            }
        } catch (Throwable ignore) {}
    }

    /** 「返回应用时的界面」开关：默认回到上次访问的界面，关闭后返回主页面。 */
    private static LinearLayout buildResumeCard(final Activity a) {
        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setTag(TAG_RESUME);
        card.setPadding(dp(a, 13), dp(a, 12), dp(a, 13), dp(a, 10));
        card.setBackground(round(COL_CARD, COL_LINE, 16, a));
        TextView h = tv(a, "返回应用时的界面", 15.5f, COL_ACCENT, true);
        card.addView(h);
        final TextView desc = tv(a, "", 12f, COL_TXT2, false);
        desc.setPadding(0, dp(a, 4), 0, dp(a, 4));
        card.addView(desc);
        final android.widget.Switch sw = new android.widget.Switch(a);
        sw.setText("回到上次访问的界面");
        sw.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        sw.setTextColor(COL_TEXT);
        sw.setPadding(dp(a, 0), dp(a, 4), dp(a, 0), dp(a, 4));
        boolean on = true;
        try { on = a.getSharedPreferences(PREF_FILE, 0).getBoolean("resume_last_page", true); } catch (Throwable ignore) {}
        sw.setChecked(on);
        final Runnable refresh = new Runnable() {
            @Override public void run() {
                desc.setText(sw.isChecked()
                        ? "默认开启：挂后台再回来立即恢复上一次查看的页面，并自动修复黑屏。"
                        : "已关闭：每次从后台回来都会回到主页面。");
            }
        };
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                try { a.getSharedPreferences(PREF_FILE, 0).edit().putBoolean("resume_last_page", isChecked).apply(); } catch (Throwable ignore) {}
                refresh.run();
            }
        });
        refresh.run();
        card.addView(sw);
        return card;
    }

    private static ViewGroup findSettingsRoot(View decor) {
        List<View> all = new ArrayList<View>();
        collectViews(decor, all);
        // 优先滚动容器内部根布局
        for (View v : all) {
            if (v instanceof ScrollView) {
                ViewGroup sv = (ViewGroup) v;
                for (int i = 0; i < sv.getChildCount(); i++) {
                    View ch = sv.getChildAt(i);
                    if (ch instanceof LinearLayout) return (LinearLayout) ch;
                }
            }
        }
        ViewGroup best = null; int bestCount = 0;
        for (View v : all) {
            if (v instanceof LinearLayout && ((LinearLayout) v).getOrientation() == LinearLayout.VERTICAL) {
                int c = ((ViewGroup) v).getChildCount();
                if (c > bestCount) { bestCount = c; best = (ViewGroup) v; }
            }
        }
        return bestCount >= 3 ? best : null;
    }

    /** 从「常用入口 → 更新与提醒」按钮打开独立面板。 */
    public static void openUpdatePanel(final Activity a) {
        if (a == null) return;
        try {
            LinearLayout card = buildUpdateCard(a);
            int pad = dp(a, 12);
            FrameLayout wrap = new FrameLayout(a);
            wrap.setPadding(pad, pad, pad, pad);
            wrap.setBackgroundColor(0x00000000);
            wrap.addView(card, new FrameLayout.LayoutParams(-1, -2));
            AlertDialog dlg = new AlertDialog.Builder(a).setView(wrap)
                    .setNegativeButton("关闭", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {}
                    }).create();
            dlg.show();
            try {
                if (dlg.getWindow() != null) {
                    dlg.getWindow().setBackgroundDrawable(round(0x661A1A1A, COL_LINE, 18, a));
                    dlg.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                }
            } catch (Throwable ignore) {}
        } catch (Throwable t) {
            try { android.widget.Toast.makeText(a, "打开更新面板失败：" + t.getMessage(), android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable ignore) {}
        }
    }

    /** 所有原生弹窗 styleVioletDialog 末尾调用：强更新弹窗补「暂不更新」，设置页补红点。 */
    public static void afterDialogStyled(final Dialog d) {
        if (d == null) return;
        try {
            View decor = d.getWindow() != null ? d.getWindow().getDecorView() : null;
            if (decor == null) return;
            decor.post(new Runnable() {
                @Override public void run() { try { decorateDialog(d); } catch (Throwable ignore) {} }
            });
        } catch (Throwable ignore) {}
    }

    private static void decorateDialog(Dialog d) {
        View decor = d.getWindow() != null ? d.getWindow().getDecorView() : null;
        if (decor == null) return;
        List<View> views = new ArrayList<View>();
        collectViews(decor, views);
        TextView btnNow = null, btnBg = null, btnCheck = null, sectionTitle = null, title = null;
        boolean hasSkip = false;
        for (View v : views) {
            if (!(v instanceof TextView)) continue;
            CharSequence cs = ((TextView) v).getText();
            String t = cs == null ? "" : cs.toString().trim();
            if (t.equals("\u7acb\u5373\u66f4\u65b0")) btnNow = (TextView) v;
            else if (t.equals("\u540e\u53f0\u66f4\u65b0")) btnBg = (TextView) v;
            else if (t.equals("\u6682\u4e0d\u66f4\u65b0")) hasSkip = true;
            else if (t.startsWith("\u68c0\u67e5\u66f4\u65b0")) btnCheck = (TextView) v;
            else if (t.startsWith("\u516c\u544a\u4e0e\u66f4\u65b0")) sectionTitle = (TextView) v;
            else if (t.startsWith("\u53d1\u73b0\u65b0\u7248\u672c")) title = (TextView) v;
        }
        if (btnNow != null && btnBg != null && !hasSkip) addSkipButton(d, btnNow, btnBg);
        if (btnCheck != null && hasPendingUpdate(d.getContext())) {
            appendRedDot(btnCheck, true);
            if (sectionTitle != null) appendRedDot(sectionTitle, false);
        }
    }

    private static void collectViews(View v, List<View> out) {
        if (v == null) return;
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectViews(g.getChildAt(i), out);
        }
    }

    private static void addSkipButton(Dialog d, TextView btnNow, TextView btnBg) {
        try {
            if (!(btnNow.getParent() instanceof ViewGroup)) return;
            ViewGroup parent = (ViewGroup) btnNow.getParent();
            if (!(btnBg.getParent() == parent)) return;
            Context c = d.getContext();
            Button skip = new Button(c);
            skip.setTag("silong_update_skip_btn");
            skip.setText("\u6682\u4e0d\u66f4\u65b0");
            skip.setAllCaps(false);
            skip.setTextColor(btnBg.getCurrentTextColor());
            skip.setTextSize(TypedValue.COMPLEX_UNIT_PX, btnBg.getTextSize());
            skip.setPadding(btnBg.getPaddingLeft(), btnBg.getPaddingTop(), btnBg.getPaddingRight(), btnBg.getPaddingBottom());
            skip.setMinWidth(0); skip.setMinHeight(0); skip.setIncludeFontPadding(false);
            try {
                Drawable bg = btnBg.getBackground();
                if (bg != null) {
                    Drawable.ConstantState cs = bg.getConstantState();
                    if (cs != null) skip.setBackground(cs.newDrawable().mutate());
                    else skip.setBackground(bg);
                }
            } catch (Throwable ignore) {}
            skip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignore) {} }
            });
            int height = dp(c, 44), margin = dp(c, 4);
            if (btnBg.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams src = (LinearLayout.LayoutParams) btnBg.getLayoutParams();
                if (src.height > 0) height = src.height;
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, height, 1f);
            lp.leftMargin = margin; lp.rightMargin = margin;
            parent.addView(skip, lp);
            if (parent instanceof LinearLayout && ((LinearLayout) parent).getOrientation() == LinearLayout.HORIZONTAL) {
                LinearLayout ll = (LinearLayout) parent;
                ll.setWeightSum(3f);
                for (int i = 0; i < ll.getChildCount(); i++) {
                    View child = ll.getChildAt(i);
                    if (child instanceof Button) {
                        Button b = (Button) child;
                        b.setAllCaps(false); b.setMinWidth(0); b.setMinHeight(0); b.setIncludeFontPadding(false);
                        ViewGroup.LayoutParams clp = b.getLayoutParams();
                        if (clp instanceof LinearLayout.LayoutParams) {
                            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) clp;
                            p.width = 0; p.weight = 1f; p.leftMargin = margin; p.rightMargin = margin;
                            b.setLayoutParams(p);
                        }
                    }
                }
            }
        } catch (Throwable ignore) {}
    }

    private static void appendRedDot(TextView tv, boolean small) {
        try {
            CharSequence old = tv.getText();
            String s = old == null ? "" : old.toString();
            if (s.indexOf("\u25CF") >= 0) return;
            SpannableStringBuilder sb = new SpannableStringBuilder(s);
            sb.append(" ");
            int start = sb.length();
            sb.append("\u25CF");
            int end = sb.length();
            sb.setSpan(new ForegroundColorSpan(DOT_RED), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (small) sb.setSpan(new RelativeSizeSpan(0.72f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tv.setText(sb);
        } catch (Throwable ignore) {}
    }
}
