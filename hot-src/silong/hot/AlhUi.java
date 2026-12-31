package silong.hot;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * 11.3.14 ALH Pro 1.2.4 原生 UI 设计系统。
 *
 * 参考 GitHub AlLHHH/ALH-Pro-Mobile 最新 main（1.2.4）的 Flutter UI 与 Kyant Dock：
 *   - 页面底 #101113；卡片 #1C1D20，20dp 圆角、无描边；第二层 #2B2C30
 *   - 主文字 #F5F5F6，次文字 #ADAFB6；强调只用于底栏选中（#0091FF / #B6DFFF）
 *   - 行高 50dp、15sp 标签、13sp 右侧值 + 箭头；按钮 52dp 药丸；开关为白轨深钮
 *   - 菜单/设置统一为「纯色卡片」，不使用紫色、不使用花哨亮边
 */
public final class AlhUi {
    public static final int BG = 0xFF101113;
    public static final int SURFACE = 0xFF1C1D20;
    public static final int SURFACE2 = 0xFF2B2C30;
    public static final int SURFACE3 = 0xFF3A3C42;
    public static final int INK = 0xFFF5F5F6;
    public static final int MUTED = 0xFFADAFB6;
    public static final int FAINT = 0xFF7C7E85;
    public static final int ACCENT = 0xFF0091FF;
    public static final int ACCENT_LABEL = 0xFFB6DFFF;
    public static final int DANGER = 0xFFFF9C9C;

    private AlhUi() {}

    private static int dp(Context c, float v) {
        if (c == null) return Math.round(v * 3f);
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    private static boolean isNight(Context c) {
        try {
            int mode = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            return mode != android.content.res.Configuration.UI_MODE_NIGHT_NO;
        } catch (Throwable ignore) { return true; }
    }

    public static int bg(Context c) { return isNight(c) ? BG : 0xFFF5F6F8; }
    public static int surface(Context c) { return isNight(c) ? SURFACE : 0xFFFFFFFF; }
    public static int surface2(Context c) { return isNight(c) ? SURFACE2 : 0xFFF1F2F4; }
    public static int ink(Context c) { return isNight(c) ? INK : 0xFF191A1C; }
    public static int muted(Context c) { return isNight(c) ? MUTED : 0xFF676A73; }

    public static GradientDrawable solid(Context c, int color, float radiusDp, int strokeDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        if (strokeDp > 0) g.setStroke(Math.max(1, dp(c, strokeDp)), strokeColor);
        return g;
    }

    public static GradientDrawable cardBg(Context c) {
        return solid(c, surface(c), 20f, 0, 0);
    }

    public static GradientDrawable sheetBg(Context c, float radiusDp) {
        return topBg(c, surface(c), radiusDp);
    }

    public static GradientDrawable topBg(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        float r = dp(c, radiusDp);
        g.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
        return g;
    }

    public static GradientDrawable circleBg(Context c, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    public static Drawable rippleRound(Context c, int fill, float radiusDp) {
        GradientDrawable content = solid(c, fill, radiusDp, 0, 0);
        try {
            return new RippleDrawable(ColorStateList.valueOf(isNight(c) ? 0x33FFFFFF : 0x22000000), content, null);
        } catch (Throwable ignore) {
            return content;
        }
    }

    public static Drawable ripplePill(Context c, int fill) {
        return rippleRound(c, fill, 999f);
    }

    public static void stylePageRoot(View root, Context c) {
        if (root == null) return;
        try {
            root.setBackground(solid(c, bg(c), 26f, 0, 0));
            root.setElevation(0f);
        } catch (Throwable ignore) {}
    }

    /** 对所有弹窗/设置页应用 ALH 1.2.4 外观，可重复调用（幂等）。 */
    public static void restyleDialog(Activity host, Dialog d) {
        if (d == null) return;
        try {
            Window w = d.getWindow();
            if (w == null) return;
            Context c = d.getContext();
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            try {
                WindowManager.LayoutParams lp = w.getAttributes();
                if (lp != null) {
                    lp.dimAmount = Math.max(lp.dimAmount, 0.62f);
                    w.setAttributes(lp);
                }
            } catch (Throwable ignore) {}
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            View decor = w.getDecorView();
            restyleDecor(decor, c);
        } catch (Throwable ignore) {}
    }

    public static void restyleDecor(View decor, Context c) {
        if (decor == null) return;
        try {
            View content = decor.findViewById(android.R.id.content);
            if (content != null) content.setBackgroundColor(Color.TRANSPARENT);
            int ppId = c.getResources().getIdentifier("parentPanel", "id", "android");
            View pp = ppId != 0 ? decor.findViewById(ppId) : null;
            if (pp != null) pp.setBackgroundColor(Color.TRANSPARENT);
        } catch (Throwable ignore) {}
        // 找出承载内容的主面板（包含半数以上文本的最近容器），设为页面底 #101113
        int total = countTexts(decor);
        View rootPanel = findRootPanel(decor, Math.max(1, total));
        restyleTree(decor, c, rootPanel, 0);
        if (rootPanel != null) {
            try {
                rootPanel.setBackground(solid(c, bg(c), 26f, 0, 0));
                rootPanel.setElevation(0f);
            } catch (Throwable ignore) {}
        }
    }

    private static int countTexts(View v) {
        if (v == null) return 0;
        int n = (v instanceof TextView) ? 1 : 0;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += countTexts(g.getChildAt(i));
        }
        return n;
    }

    private static View findRootPanel(View decor, int total) {
        View content = null;
        try { content = decor.findViewById(android.R.id.content); } catch (Throwable ignore) {}
        View best = null;
        if (content instanceof ViewGroup) {
            ViewGroup cg = (ViewGroup) content;
            for (int i = 0; i < cg.getChildCount(); i++) {
                View ch = cg.getChildAt(i);
                int n = countTexts(ch);
                if (n * 2 >= total && ch instanceof ViewGroup) {
                    // 继续向下找到最贴近内容的那个大容器（真正的根布局）
                    best = descendRoot(ch, total);
                    if (best != null) return best;
                }
            }
        }
        return best;
    }

    private static View descendRoot(View v, int total) {
        if (!(v instanceof ViewGroup)) return v;
        ViewGroup g = (ViewGroup) v;
        // 若只有一个子容器且文本数没变，继续下钻（跳过 FrameLayout 包装）
        if (g.getChildCount() == 1) {
            View ch = g.getChildAt(0);
            if (ch instanceof ViewGroup && countTexts(ch) == countTexts(v)) return descendRoot(ch, total);
        }
        return v;
    }

    private static boolean isCardLike(View v, Context c) {
        if (!(v instanceof ViewGroup) || v instanceof Button || v instanceof CompoundButton) return false;
        Drawable d = null;
        try { d = v.getBackground(); } catch (Throwable ignore) {}
        if (d == null) return false;
        String name = d.getClass().getName();
        if (name.contains("FrostedDrawable")) return true;
        GradientDrawable gd = null;
        if (d instanceof GradientDrawable) gd = (GradientDrawable) d;
        else if (d instanceof RippleDrawable) {
            try {
                Drawable layer = ((RippleDrawable) d).getDrawable(0);
                if (layer instanceof GradientDrawable) gd = (GradientDrawable) layer;
            } catch (Throwable ignore) {}
        }
        if (gd == null) return false;
        try {
            float r = gd.getCornerRadius();
            if (r >= dp(c, 8f)) return true;
            float[] radii = gd.getCornerRadii();
            if (radii != null && radii.length > 0 && radii[0] >= dp(c, 8f)) return true;
        } catch (Throwable ignore) {}
        return false;
    }

    public static void restyleTree(View root, Context c, View rootPanel) {
        restyleTree(root, c, rootPanel, 0);
    }

    private static void restyleTree(View v, Context c, View rootPanel, int depth) {
        if (v == null) return;
        try {
            if (v == rootPanel) {
                v.setBackground(solid(c, bg(c), 26f, 0, 0));
                v.setElevation(0f);
            } else if (v instanceof Button) {
                styleButton((Button) v, c);
            } else if (v instanceof EditText) {
                styleEdit((EditText) v, c);
            } else if (v instanceof SeekBar) {
                styleSeek((SeekBar) v, c);
            } else if (v instanceof CompoundButton) {
                styleCompound((CompoundButton) v, c);
            } else if (v instanceof TextView) {
                styleText((TextView) v, c);
            } else if (v instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) v;
                if (isCardLike(vg, c)) {
                    boolean clickable = vg.isClickable();
                    vg.setBackground(clickable ? rippleRound(c, surface(c), 20f) : solid(c, surface(c), 20f, 0, 0));
                    vg.setElevation(0f);
                    try { vg.setClipToOutline(true); } catch (Throwable ignore) {}
                }
            } else if (v instanceof View) {
                try {
                    Drawable d = v.getBackground();
                    if (d instanceof ColorDrawable) {
                        int h = v.getLayoutParams() != null ? v.getLayoutParams().height : 0;
                        if (h > 0 && h <= dp(c, 3f)) v.setBackgroundColor(isNight(c) ? 0x1FFFFFFF : 0x14000000);
                    }
                } catch (Throwable ignore) {}
            }
            if (v instanceof ViewGroup && v != rootPanel) {
                ViewGroup vg = (ViewGroup) v;
                for (int i = 0; i < vg.getChildCount(); i++) restyleTree(vg.getChildAt(i), c, rootPanel, depth + 1);
            } else if (v instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) v;
                for (int i = 0; i < vg.getChildCount(); i++) restyleTree(vg.getChildAt(i), c, rootPanel, depth + 1);
            }
        } catch (Throwable ignore) {}
    }

    private static void styleButton(Button b, Context c) {
        if (b == null) return;
        try {
            String t = b.getText() == null ? "" : b.getText().toString();
            boolean danger = t.contains("删除") || t.contains("清空") || t.contains("拉黑") || t.contains("退出") || t.contains("卸载");
            boolean primary = t.contains("完成") || t.contains("确定") || t.contains("保存") || t.contains("应用")
                    || t.contains("确认") || t.contains("立即") || t.contains("打开") || t.contains("新建")
                    || t.contains("重置") || t.contains("开始") || t.contains("同意") || t.contains("发送")
                    || t.contains("搜索") || t.contains("前往") || t.contains("导入") || t.contains("导出")
                    || t.contains("登录") || t.contains("提交") || t.contains("恢复");
            b.setAllCaps(false);
            b.setElevation(0f);
            try { b.setStateListAnimator(null); } catch (Throwable ignore) {}
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, t.length() <= 4 ? 15f : 14f);
            b.setTextColor(primary ? (isNight(c) ? BG : 0xFFFFFFFF) : (danger ? DANGER : ink(c)));
            b.setTypeface(Typeface.create("sans-serif-medium", primary ? Typeface.BOLD : Typeface.NORMAL));
            b.setBackground(ripplePill(c, primary ? ink(c) : surface2(c)));
            b.setPadding(dp(c, 16), dp(c, 4), dp(c, 16), dp(c, 4));
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
        } catch (Throwable ignore) {}
    }

    private static void styleEdit(EditText et, Context c) {
        if (et == null) return;
        try {
            et.setTextColor(ink(c));
            et.setHintTextColor(muted(c));
            et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            et.setBackground(rippleRound(c, surface2(c), 14f));
            et.setPadding(dp(c, 12), et.getPaddingTop(), dp(c, 12), et.getPaddingBottom());
        } catch (Throwable ignore) {}
    }

    private static void styleSeek(SeekBar sb, Context c) {
        if (sb == null) return;
        try {
            sb.setProgressTintList(ColorStateList.valueOf(ink(c)));
            sb.setThumbTintList(ColorStateList.valueOf(ink(c)));
            sb.setProgressBackgroundTintList(ColorStateList.valueOf(surface2(c)));
            sb.setPadding(0, 0, 0, 0);
        } catch (Throwable ignore) {}
    }

    private static void styleCompound(CompoundButton sw, Context c) {
        if (sw == null) return;
        try {
            try { sw.getClass().getMethod("setShowText", boolean.class).invoke(sw, Boolean.FALSE); } catch (Throwable ignore) {}
            sw.setPadding(0, 0, 0, 0);
            ColorStateList track = new ColorStateList(
                    new int[][]{ new int[]{android.R.attr.state_checked}, new int[0] },
                    new int[]{ isNight(c) ? INK : 0xFF191A1C, surface3(c) });
            ColorStateList thumb = new ColorStateList(
                    new int[][]{ new int[]{android.R.attr.state_checked}, new int[0] },
                    new int[]{ isNight(c) ? BG : 0xFFFFFFFF, isNight(c) ? MUTED : 0xFF8A8D95 });
            tint(sw, "setTrackTintList", track);
            tint(sw, "setThumbTintList", thumb);
            tint(sw, "setButtonTintList", track);
        } catch (Throwable ignore) {}
    }

    private static void tint(CompoundButton sw, String method, ColorStateList csl) {
        try {
            java.lang.reflect.Method m = sw.getClass().getMethod(method, ColorStateList.class);
            m.invoke(sw, csl);
        } catch (Throwable ignore) {}
    }

    public static int surface3(Context c) { return isNight(c) ? SURFACE3 : 0xFFD8DADF; }

    private static void styleText(TextView tv, Context c) {
        if (tv == null) return;
        try {
            if (tv instanceof Button || tv instanceof EditText || tv instanceof CompoundButton) return;
            float sp = tv.getTextSize() / c.getResources().getDisplayMetrics().scaledDensity;
            boolean bold = tv.getTypeface() != null && tv.getTypeface().isBold();
            CharSequence cs = tv.getText();
            String text = cs == null ? "" : cs.toString();
            boolean clickable = tv.isClickable() && !(tv instanceof Button);
            if (clickable && text.length() > 0 && text.length() <= 10 && tv.getBackground() != null
                    && !(tv.getBackground() instanceof ColorDrawable)) {
                // 小号可点击文字做成 ALH 的药丸按钮
                tv.setTextColor(ink(c));
                tv.setBackground(rippleRound(c, surface2(c), 18f));
                tv.setPadding(dp(c, 10), dp(c, 5), dp(c, 10), dp(c, 5));
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                return;
            }
            int col;
            if (sp >= 15.5f || bold) col = ink(c);
            else if (sp <= 12.6f) col = muted(c);
            else col = clickable && text.length() > 0 && text.length() <= 10 ? ACCENT : ink(c);
            // 纯符号关闭键保持次文字色
            if ("×".equals(text) || "‹".equals(text) || "›".equals(text)) col = muted(c);
            tv.setTextColor(col);
        } catch (Throwable ignore) {}
    }
}
