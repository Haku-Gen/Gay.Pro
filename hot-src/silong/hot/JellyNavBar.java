package silong.hot;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 11.3.2 底部导航「果冻岛」原生 View（Java + XML item / resource，禁止 Compose / WebView / Rust / C++）。
 *
 * 设计目标：
 *  - 悬浮圆角胶囊、半透明纯色 #66FFFFFF / #66000000、1dp 半透明描边、轻高光与阴影，不使用任何模糊；
 *  - 选中指示器胶囊平滑移动，伴随水平拉伸、垂直压缩和 Overshoot 回弹；
 *  - 图标选中放大并平滑变色；全部在 dispatchDraw 内用预分配 Paint/RectF 绘制，动画帧零对象分配；
 *  - 支持浅色 / 深色 / 跟随系统，颜色优先读取 res/values/jelly_nav_colors.xml；
 *  - 根容器消费自身触摸，按钮区域优先由子 View 处理，不穿透到 WebView。
 */
public final class JellyNavBar extends LinearLayout {

    public static final int THEME_AUTO = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    private static final String PREFS = "silong_jelly_nav";
    private static final String PREF_THEME = "theme_mode";
    private static volatile int sWebPadDp = 84;

    private static final int DEF_BG_LIGHT = 0x0DE6E6E6;
    private static final int DEF_BG_DARK = 0x0DE6E6E6;
    private static final int DEF_STROKE_LIGHT = 0x1FFFFFFF;
    private static final int DEF_STROKE_DARK = 0x1FFFFFFF;
    private static final int DEF_ICON_LIGHT = 0xD9E6E6E6;
    private static final int DEF_ICON_LIGHT_SEL = 0xFFFFFFFF;
    private static final int DEF_ICON_DARK = 0xFFD9D9D9;
    private static final int DEF_ICON_DARK_SEL = 0xFFFFFFFF;
    private static final int DEF_IND_LIGHT = 0x0AFFFFFF;
    private static final int DEF_IND_DARK = 0x0AFFFFFF;
    private static final int DEF_IND_STROKE_LIGHT = 0x2EFFFFFF;
    private static final int DEF_IND_STROKE_DARK = 0x2EFFFFFF;
    private static final int DEF_HL_LIGHT = 0x0DFFFFFF;
    private static final int DEF_HL_DARK = 0x0DFFFFFF;

    private final float density;
    private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorEdgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorSheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF indicatorRect = new RectF();
    private final RectF highlightRect = new RectF();
    private final Path shellPath = new Path();
    private final Path indicatorPath = new Path();
    private final OvershootInterpolator jellyInterpolator = new OvershootInterpolator(1.45f);
    private final DecelerateInterpolator fadeInterpolator = new DecelerateInterpolator();
    private final float touchSlop;

    private final List<Item> items = new ArrayList<Item>();
    private int selectedIndex = -1;
    private int fromIndex = -1;
    private float animFraction = 1f;
    private ValueAnimator moveAnim;
    private boolean layoutReady = false;
    private int themeMode = THEME_AUTO;
    private int insetBottom = 0;

    // 11.3.12：液态玻璃交互——触摸高光、横向拖动选页、松手回弹
    private Shader indicatorSheenShader;
    private Shader indicatorEdgeShader;
    private Shader glintShader;
    private float glintRadiusPx;
    private float glintX, glintY, glintAlpha;
    private ValueAnimator glintAnim;
    private boolean dragActive;
    private float dragDownX, dragDownY, dragCx, dragW, dragH;
    private int dragIndex = -1;
    private boolean freeActive;
    private float freeCx, freeW, freeH, freeFromCx, freeFromW, freeFromH;
    private ValueAnimator returnAnim;

    private int colBg;
    private int colStroke;
    private int colIconIdle;
    private int colIconSel;
    private int colLabelIdle;
    private int colLabelSel;
    private int colIndicator;
    private int colIndicatorStroke;
    private int colHighlight;

    private static final class Item {
        int index;
        View root;
        TextView icon;
        TextView label;
        NavIcon drawable;
        float active = 0f;
        ValueAnimator anim;
    }

    public JellyNavBar(Context context) {
        this(context, null);
    }

    public JellyNavBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        try { UiGlass.init(context); } catch (Throwable ignore) {}
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setWillNotDraw(false);
        indicatorEdgePaint.setStyle(Paint.Style.STROKE);
        indicatorSheenPaint.setStyle(Paint.Style.FILL);
        glintPaint.setStyle(Paint.Style.FILL);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setClipToOutline(false);
        setClickable(true);
        setFocusable(true);
        setPadding(dp(7), dp(6), dp(7), dp(6));
        try { themeMode = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(PREF_THEME, THEME_AUTO); } catch (Throwable ignore) {}
        resolvePalette();
        applyShellBackground();
        try { setElevation(dp(5)); } catch (Throwable ignore) {}
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    private int dp(float v) {
        return Math.round(v * density);
    }

    private int colorRes(String name, int fallback) {
        try {
            int id = getResources().getIdentifier(name, "color", getContext().getPackageName());
            if (id != 0) return getResources().getColor(id);
        } catch (Throwable ignore) {}
        return fallback;
    }

    private void resolvePalette() {
        boolean night;
        if (themeMode == THEME_LIGHT) night = false;
        else if (themeMode == THEME_DARK) night = true;
        else night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        // 11.3.7：5% 超透水感参数直接走代码常量，确保热更模块在旧 APK 上也能立即生效，不被旧资源色覆盖。
        // 11.3.9：底栏组件的实际透明度/模糊度由 UiGlass 的 FrostedDrawable 统一控制；
        // 图标与文字保持浅灰不变，选中胶囊改成 5% 浅灰半透明（不再出现紫色）。
        colBg = UiGlass.surfaceColor(0x331A1A1A);
        colStroke = night ? DEF_STROKE_DARK : DEF_STROKE_LIGHT;
        colIconIdle = night ? DEF_ICON_DARK : DEF_ICON_LIGHT;
        colIconSel = night ? DEF_ICON_DARK_SEL : DEF_ICON_LIGHT_SEL;
        colLabelIdle = colIconIdle;
        colLabelSel = colIconSel;
        int indAlpha = Math.max(14, UiGlass.alphaFor(UiGlass.opacityPercent()));
        colIndicator = Color.argb(indAlpha, 0xEC, 0xEC, 0xEC);
        colIndicatorStroke = night ? DEF_IND_STROKE_DARK : DEF_IND_STROKE_LIGHT;
        colHighlight = night ? DEF_HL_DARK : DEF_HL_LIGHT;
        indicatorPaint.setColor(colIndicator);
        indicatorEdgePaint.setColor(colIndicatorStroke);
        indicatorEdgePaint.setStrokeWidth(Math.max(1.2f, dp(1.1f)));
        highlightPaint.setColor(colHighlight);
        glintPaint.setColor(0xFFFFFFFF);
    }

    private void applyShellBackground() {
        try {
            UiGlass.init(getContext());
            // 11.3.10：贴合屏幕底部（顶部圆角、底部直角）+ 静态磨砂纹理，不再实时抓屏
            UiGlass.FrostedDrawable glass = UiGlass.navDrawable(getContext(), 26f);
            setBackground(glass);
            UiGlass.attachNavBackdrop(this);
        } catch (Throwable t) {
            try {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.RECTANGLE);
                bg.setColor(colBg);
                bg.setCornerRadius(dp(26));
                bg.setStroke(Math.max(1, dp(1)), colStroke);
                setBackground(bg);
            } catch (Throwable ignore) {}
        }
    }

    /** 11.3.9：UI 设置里改动不透明度/模糊度后立即刷新底栏（保留毛玻璃背景）。 */
    public void refreshGlass() {
        UiGlass.init(getContext());
        resolvePalette();
        applyShellBackground();
        for (Item it : items) applyItemVisual(it);
        invalidate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        UiGlass.attachNavBackdrop(this);
    }

    /**
     * 切换浅色/深色接口（THEME_AUTO / THEME_LIGHT / THEME_DARK）。不跟网页实时染色。
     */
    public void setThemeMode(int mode, boolean persist) {
        if (mode != THEME_AUTO && mode != THEME_LIGHT && mode != THEME_DARK) return;
        themeMode = mode;
        if (persist) {
            try { getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(PREF_THEME, mode).apply(); } catch (Throwable ignore) {}
        }
        refreshGlass();
    }

    public int getThemeMode() { return themeMode; }

    /** 设置底部手势条/安全区高度（px），用于更新网页底部预留。 */
    public void setBottomInsetPx(int bottomPx) {
        int v = Math.max(0, bottomPx);
        if (insetBottom == v) return;
        insetBottom = v;
        int insetDp = Math.round(insetBottom / density);
        sWebPadDp = 84 + insetDp;
    }

    /** 11.3.10：仅主页面边缘贴合模式使用——底栏一直铺到屏幕最底部，手势条安全区作为内部底部 padding。 */
    public void setGlassBottomInsetPx(int bottomPx) {
        setBottomInsetPx(bottomPx);
        int v = Math.max(0, bottomPx);
        if (getPaddingBottom() != dp(6) + v) {
            try {
                setPadding(dp(7), dp(6), dp(7), dp(6) + v);
                requestLayout();
            } catch (Throwable ignore) {}
        }
    }

    public static int getWebPadDp() { return sWebPadDp; }

    private Drawable rippleFlat() {
        try {
            return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, null);
        } catch (Throwable ignore) {
            return new GradientDrawable();
        }
    }

    private View createItemView() {
        int layoutId = 0;
        try { layoutId = getResources().getIdentifier("item_jelly_nav", "layout", getContext().getPackageName()); } catch (Throwable ignore) {}
        if (layoutId != 0) {
            try {
                LayoutInflater inflater = LayoutInflater.from(getContext());
                View v = inflater.inflate(layoutId, this, false);
                if (v != null) return v;
            } catch (Throwable ignore) {}
        }
        // 旧 APK 只收到热更 dex、没有新 XML 资源时的回退：等价 Java 构建
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView icon = new TextView(getContext());
        icon.setTag("jelly_icon");
        icon.setGravity(Gravity.CENTER);
        box.addView(icon, new LayoutParams(dp(24), dp(24)));
        TextView label = new TextView(getContext());
        label.setTag("jelly_label");
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(3);
        box.addView(label, lp);
        return box;
    }

    /**
     * 添加导航项。active=true 的项作为初始选中项（不参与动画）。
     */
    public View addNavItem(String iconText, String labelText, boolean active, final Runnable action) {
        final int index = items.size();
        final Item it = new Item();
        it.index = index;
        it.root = createItemView();
        it.root.setClickable(true);
        it.root.setFocusable(true);
        it.root.setContentDescription(labelText);
        it.root.setBackground(rippleFlat());
        // 11.3.9：只保留图标时上下严格居中，避免 XML 的 paddingTop/Bottom 或空文字造成上偏
        try { it.root.setPadding(0, 0, 0, 0); it.root.setMinimumHeight(0); } catch (Throwable ignore) {}
        try { if (it.root instanceof LinearLayout) { LinearLayout ll = (LinearLayout) it.root; ll.setGravity(Gravity.CENTER); ll.setOrientation(LinearLayout.VERTICAL); } } catch (Throwable ignore) {}
        int iconId = 0, labelId = 0;
        try {
            iconId = getResources().getIdentifier("jelly_nav_icon", "id", getContext().getPackageName());
            labelId = getResources().getIdentifier("jelly_nav_label", "id", getContext().getPackageName());
        } catch (Throwable ignore) {}
        it.icon = (TextView) (iconId != 0 ? it.root.findViewById(iconId) : it.root.findViewWithTag("jelly_icon"));
        it.label = (TextView) (labelId != 0 ? it.root.findViewById(labelId) : it.root.findViewWithTag("jelly_label"));
        if (it.icon == null) return it.root;
        it.icon.setText("");
        int iconPx = dp(23);
        it.drawable = new NavIcon(iconText == null ? "●" : iconText, colIconIdle, dp(1) * 1.8f);
        it.drawable.setBounds(0, 0, iconPx, iconPx);
        it.icon.setCompoundDrawables(it.drawable, null, null, null);
        it.icon.setGravity(Gravity.CENTER);
        try { it.icon.setIncludeFontPadding(false); it.icon.setPadding(0, 0, 0, 0); } catch (Throwable ignore) {}
        if (it.label != null) {
            // 11.3.4：底部导航栏只保留图标，文字隐藏（快捷菜单/设置等其它页面文字保留）
            it.label.setText(labelText == null ? "" : labelText);
            it.label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            it.label.setGravity(Gravity.CENTER);
            it.label.setSingleLine(true);
            it.label.setIncludeFontPadding(false);
            it.label.setVisibility(View.GONE);
        }
        it.root.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                selectItem(index, true);
                if (action != null) action.run();
            }
        });
        LayoutParams lp = new LayoutParams(0, dp(52), 1f);
        addView(it.root, lp);
        items.add(it);
        applyItemVisual(it);
        if (active) {
            selectedIndex = index;
            fromIndex = index;
            animFraction = 1f;
            it.active = 1f;
            applyItemVisual(it);
        }
        return it.root;
    }

    /** 手动同步选中态；animate=true 时触发果冻移动与回弹。 */
    public void selectItem(int index, boolean animate) {
        if (index < 0 || index >= items.size()) return;
        if (index == selectedIndex) return;
        if (!animate || !layoutReady) {
            selectedIndex = index;
            fromIndex = index;
            animFraction = 1f;
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                if (it.anim != null) { it.anim.cancel(); it.anim = null; }
                it.active = i == index ? 1f : 0f;
                applyItemVisual(it);
            }
            invalidate();
            return;
        }
        fromIndex = selectedIndex < 0 ? index : selectedIndex;
        selectedIndex = index;
        if (moveAnim != null) moveAnim.cancel();
        moveAnim = ValueAnimator.ofFloat(0f, 1f);
        moveAnim.setDuration(380L);
        moveAnim.setInterpolator(jellyInterpolator);
        moveAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                animFraction = ((Float) animation.getAnimatedValue()).floatValue();
                invalidate();
            }
        });
        moveAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                animFraction = 1f;
                fromIndex = selectedIndex;
                invalidate();
            }
        });
        moveAnim.start();
        for (int i = 0; i < items.size(); i++) {
            final Item it = items.get(i);
            float target = i == index ? 1f : 0f;
            if (it.anim != null) { it.anim.cancel(); it.anim = null; }
            if (Math.abs(it.active - target) < 0.001f) { it.active = target; applyItemVisual(it); continue; }
            it.anim = ValueAnimator.ofFloat(it.active, target);
            it.anim.setDuration(220L);
            it.anim.setInterpolator(fadeInterpolator);
            it.anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator animation) {
                    it.active = ((Float) animation.getAnimatedValue()).floatValue();
                    applyItemVisual(it);
                }
            });
            it.anim.start();
        }
    }

    public int getSelectedIndex() { return selectedIndex; }

    private void applyItemVisual(Item it) {
        if (it == null) return;
        float a = Math.max(0f, Math.min(1f, it.active));
        if (it.drawable != null) it.drawable.setColor(blendColor(colIconIdle, colIconSel, a));
        if (it.label != null) it.label.setTextColor(blendColor(colLabelIdle, colLabelSel, a));
        float hover = (dragActive && dragIndex == it.index) ? 0.06f : 0f;
        float scale = 1f + 0.14f * a + hover;
        if (it.icon != null) {
            it.icon.setScaleX(scale);
            it.icon.setScaleY(scale);
            it.icon.setAlpha(Math.min(1f, 0.86f + 0.14f * a + (hover > 0f ? 0.08f : 0f)));
        }
    }

    private static int blendColor(int from, int to, float f) {
        float t = Math.max(0f, Math.min(1f, f));
        int a = (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        try {
            // 顶部轻高光 + 液态玻璃各层 Shader 只在尺寸变化时重建，动画/滚动帧零分配
            float bodyH = Math.max(dp(52), h - insetBottom);
            highlightRect.set(dp(1), dp(1), Math.max(dp(2), w - dp(1)), Math.max(dp(2), bodyH * 0.46f));
            highlightPaint.setShader(new LinearGradient(0f, dp(1), 0f, Math.max(dp(2), bodyH * 0.46f),
                    colHighlight, 0x00FFFFFF, Shader.TileMode.CLAMP));
            float r = dp(26);
            shellPath.reset();
            shellPath.addRoundRect(new RectF(0, 0, w, h),
                    new float[]{r, r, r, r, 0, 0, 0, 0}, Path.Direction.CW);
            indicatorSheenShader = new LinearGradient(0f, 0f, 0f, Math.max(dp(2), dp(46)),
                    new int[]{0x3AFFFFFF, 0x14FFFFFF, 0x00000000},
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP);
            indicatorEdgeShader = new LinearGradient(0f, 0f, Math.max(1, w), 0f,
                    new int[]{0xD9FFFFFF, 0x42FFFFFF, 0x66FFFFFF, 0xA8FFFFFF, 0xD9FFFFFF},
                    new float[]{0f, 0.28f, 0.52f, 0.78f, 1f}, Shader.TileMode.CLAMP);
            glintRadiusPx = Math.max(dp(40), dp(86));
            glintShader = new RadialGradient(0f, 0f, glintRadiusPx,
                    new int[]{0x66FFFFFF, 0x22E8F6FF, 0x00000000},
                    new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP);
        } catch (Throwable ignore) {}
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (!layoutReady) {
            layoutReady = true;
            if (selectedIndex < 0 && !items.isEmpty()) selectedIndex = 0;
            fromIndex = selectedIndex;
            animFraction = 1f;
        }
    }

    private float itemCenterX(int index) {
        if (index < 0 || index >= items.size()) return getWidth() / 2f;
        View v = items.get(index).root;
        return v.getLeft() + v.getWidth() / 2f;
    }

    private float indicatorBaseHeight() {
        return Math.max(dp(30), getHeight() - getPaddingTop() - getPaddingBottom() - dp(6));
    }

    private float indicatorBaseWidth(int index) {
        if (items.isEmpty()) return dp(36);
        int idx = index < 0 || index >= items.size() ? 0 : index;
        View v = items.get(idx).root;
        return Math.max(dp(36), v.getWidth() - dp(8));
    }

    private float indicatorCenterY() {
        return (getPaddingTop() + getHeight() - getPaddingBottom()) / 2f;
    }

    private void computeIndicatorRect() {
        if (items.isEmpty()) { indicatorRect.setEmpty(); return; }
        float cy = indicatorCenterY();
        if (dragActive && dragW > 0f) {
            indicatorRect.set(dragCx - dragW / 2f, cy - dragH / 2f,
                    dragCx + dragW / 2f, cy + dragH / 2f);
            return;
        }
        if (freeActive && freeW > 0f) {
            float h = freeH > 0f ? freeH : indicatorBaseHeight();
            indicatorRect.set(freeCx - freeW / 2f, cy - h / 2f,
                    freeCx + freeW / 2f, cy + h / 2f);
            return;
        }
        int toIdx = selectedIndex < 0 ? 0 : selectedIndex;
        int fromIdx = fromIndex < 0 ? toIdx : fromIndex;
        float f = animFraction;
        float t = f < 0f ? 0f : (f > 1f ? 1f : f);
        float cx = itemCenterX(fromIdx) + (itemCenterX(toIdx) - itemCenterX(fromIdx)) * f;
        float pulse = (float) Math.sin(Math.PI * t);
        float over = f > 1f ? (f - 1f) : 0f;
        float baseW = indicatorBaseWidth(toIdx);
        float baseH = indicatorBaseHeight();
        float w = baseW * (1f + 0.17f * pulse + 0.07f * over);
        float h = baseH * (1f - 0.13f * pulse - 0.05f * over);
        float minCx = getPaddingLeft() + w / 2f;
        float maxCx = getWidth() - getPaddingRight() - w / 2f;
        if (maxCx >= minCx) cx = Math.max(minCx, Math.min(maxCx, cx));
        indicatorRect.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        // 顶部轻高光（不模糊，静态 Shader）
        if (highlightRect.width() > 0f && highlightPaint.getShader() != null) {
            canvas.drawRoundRect(highlightRect, dp(22), dp(22), highlightPaint);
        }
        // 11.3.12：触摸跟随的径向高光（只在按住/淡出 260ms 内绘制，平时零开销）
        if (glintAlpha > 0.01f && glintShader != null) {
            int save = canvas.save();
            try {
                canvas.clipPath(shellPath);
                canvas.translate(glintX, glintY);
                glintPaint.setShader(glintShader);
                glintPaint.setAlpha(Math.round(255f * Math.min(1f, glintAlpha)));
                canvas.drawCircle(0f, 0f, glintRadiusPx, glintPaint);
            } catch (Throwable ignore) {
            } finally {
                canvas.restoreToCount(save);
            }
        }
        computeIndicatorRect();
        if (!indicatorRect.isEmpty()) {
            float rad = indicatorRect.height() / 2f;
            canvas.drawRoundRect(indicatorRect, rad, rad, indicatorPaint);
            // 选中胶囊上半部薄高光 + 液态镜面渐变边，都只在尺寸变化时建 Shader
            if (indicatorSheenShader != null) {
                int save = canvas.save();
                try {
                    indicatorPath.reset();
                    indicatorPath.addRoundRect(indicatorRect, rad, rad, Path.Direction.CW);
                    canvas.clipPath(indicatorPath);
                    indicatorSheenPaint.setShader(indicatorSheenShader);
                    indicatorSheenPaint.setAlpha(255);
                    canvas.drawRect(indicatorRect, indicatorSheenPaint);
                } catch (Throwable ignore) {
                } finally {
                    canvas.restoreToCount(save);
                }
            }
            if (indicatorEdgeShader != null) {
                indicatorEdgePaint.setShader(indicatorEdgeShader);
            }
            canvas.drawRoundRect(indicatorRect, rad, rad, indicatorEdgePaint);
        }
        super.dispatchDraw(canvas);
    }

    // ------------------------------------------------------------------ 11.3.12 液态拖动 / 触摸高光

    private int nearestItem(float x) {
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int i = 0; i < items.size(); i++) {
            float d = Math.abs(itemCenterX(i) - x);
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    private void beginDrag(float x) {
        dragActive = true;
        if (moveAnim != null) {
            try { moveAnim.cancel(); } catch (Throwable ignore) {}
            moveAnim = null;
        }
        if (returnAnim != null) {
            try { returnAnim.cancel(); } catch (Throwable ignore) {}
            returnAnim = null;
        }
        freeActive = false;
        try {
            ViewParent p = getParent();
            if (p != null) p.requestDisallowInterceptTouchEvent(true);
        } catch (Throwable ignore) {}
        updateDrag(x);
        invalidate();
    }

    private void updateDrag(float x) {
        if (items.isEmpty()) return;
        float first = itemCenterX(0);
        float last = itemCenterX(items.size() - 1);
        float cx = Math.max(first, Math.min(last, x));
        int idx = 0;
        float best = Float.MAX_VALUE;
        for (int i = 0; i < items.size(); i++) {
            float d = Math.abs(itemCenterX(i) - cx);
            if (d < best) { best = d; idx = i; }
        }
        View target = items.get(idx).root;
        float itemW = Math.max(1f, target.getWidth());
        float stretch = Math.min(0.45f, Math.abs(cx - itemCenterX(idx)) / itemW);
        float baseW = indicatorBaseWidth(idx);
        float baseH = indicatorBaseHeight();
        dragCx = cx;
        dragW = baseW * (1f + 0.16f * stretch);
        dragH = baseH * (1f - 0.10f * stretch);
        if (idx != dragIndex) {
            dragIndex = idx;
            for (Item it : items) applyItemVisual(it);
        }
    }

    private void releaseParentIntercept() {
        try {
            ViewParent p = getParent();
            if (p != null) p.requestDisallowInterceptTouchEvent(false);
        } catch (Throwable ignore) {}
    }

    private void finishDrag(float x, float y) {
        if (!dragActive) return;
        float fromCx = dragCx, fromW = dragW, fromH = dragH;
        boolean validY = y >= -dp(24) && y <= getHeight() + dp(24);
        int target = validY ? nearestItem(x) : -1;
        dragActive = false;
        dragIndex = -1;
        releaseParentIntercept();
        for (Item it : items) applyItemVisual(it);
        if (target >= 0 && target != selectedIndex) {
            freeActive = false;
            View root = items.get(target).root;
            // 复用原点击逻辑（选中态 + 业务动作）；随后把指示器从松手位置顺滑弹到新目标
            root.performClick();
            if (moveAnim != null) {
                try { moveAnim.cancel(); } catch (Throwable ignore) {}
                moveAnim = null;
            }
            animFraction = 1f;
            fromIndex = selectedIndex;
            startReturnAnim(fromCx, fromW, fromH);
        } else {
            startReturnAnim(fromCx, fromW, fromH);
        }
    }

    private void cancelDrag() {
        if (!dragActive) return;
        float fromCx = dragCx, fromW = dragW, fromH = dragH;
        dragActive = false;
        dragIndex = -1;
        releaseParentIntercept();
        for (Item it : items) applyItemVisual(it);
        startReturnAnim(fromCx, fromW, fromH);
    }

    private void startReturnAnim(final float fromCx, final float fromW, final float fromH) {
        if (!layoutReady || items.isEmpty() || fromW <= 0f) {
            freeActive = false;
            invalidate();
            return;
        }
        final int target = selectedIndex < 0 ? 0 : selectedIndex;
        final float toCx = itemCenterX(target);
        final float toW = indicatorBaseWidth(target);
        final float toH = indicatorBaseHeight();
        if (returnAnim != null) {
            try { returnAnim.cancel(); } catch (Throwable ignore) {}
            returnAnim = null;
        }
        freeFromCx = fromCx; freeFromW = fromW; freeFromH = fromH;
        freeCx = fromCx; freeW = fromW; freeH = fromH;
        freeActive = true;
        returnAnim = ValueAnimator.ofFloat(0f, 1f);
        returnAnim.setDuration(260L);
        returnAnim.setInterpolator(new OvershootInterpolator(0.85f));
        returnAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                float f = ((Float) animation.getAnimatedValue()).floatValue();
                freeCx = freeFromCx + (toCx - freeFromCx) * f;
                freeW = freeFromW + (toW - freeFromW) * f;
                freeH = freeFromH + (toH - freeFromH) * f;
                invalidate();
            }
        });
        returnAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                freeActive = false;
                returnAnim = null;
                invalidate();
            }
        });
        returnAnim.start();
        invalidate();
    }

    private void stopGlintAnim() {
        if (glintAnim != null) {
            try { glintAnim.cancel(); } catch (Throwable ignore) {}
            glintAnim = null;
        }
    }

    private void fadeGlint() {
        stopGlintAnim();
        if (glintAlpha <= 0.01f) { glintAlpha = 0f; return; }
        glintAnim = ValueAnimator.ofFloat(glintAlpha, 0f);
        glintAnim.setDuration(260L);
        glintAnim.setInterpolator(new DecelerateInterpolator());
        glintAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                glintAlpha = ((Float) animation.getAnimatedValue()).floatValue();
                invalidate();
            }
        });
        glintAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                glintAlpha = 0f;
                glintAnim = null;
                invalidate();
            }
        });
        glintAnim.start();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        try {
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                NavAutoHide.onBarTouch(getContext());
            }
        } catch (Throwable ignore) {}
        try {
            if (action == MotionEvent.ACTION_DOWN) {
                stopGlintAnim();
                glintX = event.getX();
                glintY = event.getY();
                glintAlpha = 1f;
                invalidate();
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (glintAlpha > 0.01f) {
                    glintX = event.getX();
                    glintY = event.getY();
                    invalidate();
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                fadeGlint();
            }
        } catch (Throwable ignore) {}
        return super.dispatchTouchEvent(event);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            dragDownX = ev.getX();
            dragDownY = ev.getY();
            dragActive = false;
            dragIndex = -1;
            freeActive = false;
            if (returnAnim != null) {
                try { returnAnim.cancel(); } catch (Throwable ignore) {}
                returnAnim = null;
            }
            return false;
        }
        if (action == MotionEvent.ACTION_MOVE && !dragActive && !items.isEmpty()) {
            float dx = ev.getX() - dragDownX;
            float dy = ev.getY() - dragDownY;
            if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.15f) {
                beginDrag(ev.getX());
                return true;
            }
        }
        return dragActive;
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (dragActive) {
            if (action == MotionEvent.ACTION_MOVE) {
                updateDrag(event.getX());
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                finishDrag(event.getX(), event.getY());
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                cancelDrag();
                return true;
            }
        }
        // 根容器消费自身区域触摸，避免空白点击穿透到下层 WebView；子按钮仍优先接收点击
        return true;
    }

    @Override protected void onDetachedFromWindow() {
        try { if (moveAnim != null) moveAnim.cancel(); } catch (Throwable ignore) {}
        try { if (returnAnim != null) returnAnim.cancel(); } catch (Throwable ignore) {}
        try { if (glintAnim != null) glintAnim.cancel(); } catch (Throwable ignore) {}
        for (Item it : items) {
            try { if (it.anim != null) it.anim.cancel(); } catch (Throwable ignore) {}
        }
        super.onDetachedFromWindow();
    }

    /** 默认底部外边距（不含手势条安全区）。 */
    public static int baseBottomMarginDp() { return 10; }

    /**
     * 给 WebView 页面底部预留导航栏高度：注入独立 style，不修改页面 DOM 结构与导航栏无关的逻辑。
     * 页面自身的 fixed 底栏不会被 body padding 顶起，需按项目文档处理（见集成说明）。
     */
    public static void applyWebPadding(WebView wv) {
        if (wv == null) return;
        final int pad = sWebPadDp;
        // 11.3.10：只注入静态留白样式，不再挂滚动监听实时 elementFromPoint，页面滚动更顺滑。
        final String js = "(function(){try{var P=" + pad + ";var id='silong-jelly-pad';var s=document.getElementById(id);" +
                "if(!s){s=document.createElement('style');s.id=id;(document.head||document.documentElement).appendChild(s);}" +
                "s.textContent='html{scroll-padding-bottom:'+P+'px!important;}'+" +
                "'body{padding-bottom:0!important;box-sizing:border-box!important;}'+" +
                "'body::after{content:\\'\\';display:block;height:'+P+'px;width:100%;background:transparent;pointer-events:none;}'+" +
                "'.side{padding-bottom:calc('+P+'px + env(safe-area-inset-bottom,0px))!important;scroll-padding-bottom:calc('+P+'px + env(safe-area-inset-bottom,0px))!important;}'+" +
                "'.side__scroll{padding-bottom:24px!important;}';" +
                "if(window.__silongJellyFill){try{window.removeEventListener('scroll',window.__silongJellyFill,true);window.removeEventListener('resize',window.__silongJellyFill);}catch(e){}window.__silongJellyFill=null;}" +
                "}catch(e){}})();";
        try { wv.evaluateJavascript(js, null); } catch (Throwable ignore) {}
    }
}
