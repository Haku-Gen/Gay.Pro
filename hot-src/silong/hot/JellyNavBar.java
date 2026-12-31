package silong.hot;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 11.3.14 底部悬浮「液态玻璃 Dock」——按 ALH Pro 1.2.4（GitHub AlLHHH/ALH-Pro-Mobile main）
 * 的 Kyant Dock 视觉重做：
 *  - 全圆角悬浮胶囊：高 56dp、左右 22dp、底 12dp + 手势安全区，最宽 380dp；
 *  - 页面底图静态模糊 + #121212 渐变面纱（顶部 46% → 底部 88%，按压变透），滚动时只更新静态快照，零实时模糊；
 *  - 选中镜片不再是实心灰块：透明玻璃胶囊叠在面纱上（10% 白/黑 tint + 克制的上缘柔光 + 下缘冷灰），
 *    圆角随拖动速度做液态形变，按压上浮、松手回弹，近似 Kyant 的折射镜片；
 *  - 4 项风格一致：21.5dp 线条图标 + 10.5sp 标签常显；未选 #FAFAFA/#131416，选中图标 #0091FF/#0088FF，
 *    选中标签 #B6DFFF/#003B86，文字不参与形变；
 *  - 按住可左右拖动、首尾不循环，松手按 190~280ms settleCurve 落位。
 *
 * 性能：滚动时零抓屏循环、零 Shader 重建；静态快照由 UiGlass 在滚动停止后一次性生成。
 */
public final class JellyNavBar extends LinearLayout {

    public static final int THEME_AUTO = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    private static final String PREFS = "silong_jelly_nav";
    private static final String PREF_THEME = "theme_mode";
    private static volatile int sWebPadDp = 88;

    // ALH Pro 1.2.4 DockMetrics
    public static final float DOCK_HEIGHT_DP = 56f;
    public static final float INSET_DP = 4f;
    public static final float LENS_HEIGHT_DP = 48f;
    private static final float LIFT_DP = 12f;
    private static final float ICON_DP = 21.5f;
    private static final float ITEM_H_DP = 48f;
    private static final float SIDE_MARGIN_DP = 22f;
    private static final float BOTTOM_MARGIN_DP = 12f;
    private static final float MAX_WIDTH_DP = 380f;

    private static final PathInterpolator SETTLE = new PathInterpolator(0.22f, 0.74f, 0.2f, 1f);
    private static final PathInterpolator RELEASE = new PathInterpolator(0.3f, 0.03f, 0.25f, 1f);

    private final float density;
    private final float touchSlop;
    private final Choreographer choreographer = Choreographer.getInstance();

    private final Paint capsulePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bevelStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bevelFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF capsuleRect = new RectF();
    private final Path capsulePath = new Path();
    private final float[] contourRadii = new float[8];

    private final List<Item> items = new ArrayList<Item>();

    private int selectedIndex = -1;
    private int highlightIndex = -1;
    private int moveGoal = -1;

    /** 当前胶囊所在的连续槽位（0 .. n-1），可带小数。 */
    private float pos = 0f;
    /** 按压深度 0..1（ALH press）。 */
    private float press = 0f;
    /** 过滤后的拖动速度 -1..1（ALH speed）。 */
    private float speed = 0f;
    /** 松手弹簧脉冲（ALH recoil），0..~1.3。 */
    private float recoil = 0f;

    private ValueAnimator moveAnim;
    private ValueAnimator pressAnim;
    private ValueAnimator recoilAnim;
    private boolean layoutReady = false;

    private int themeMode = THEME_AUTO;
    private boolean night = true;
    private int insetBottom = 0;

    // 触摸/拖动状态（与 ALH Dock 一致：整条 Dock 都能按、都能拖）
    private int activePointer = -1;
    private float downX, downY;
    private int downSlot = -1;
    private boolean dragging = false;

    // 速度采样流（只在移动/拖动时运行，停止后自动退出，空闲零帧回调）
    private boolean flowRunning = false;
    private long lastFrameNanos = 0L;
    private float lastFlowPos = 0f;

    private int colIconIdle;
    private int colIconSel;
    private int colLabelIdle;
    private int colLabelSel;
    private int colCapsule;
    private int colCapsuleTinted;
    private int colBevelTint;

    private final Choreographer.FrameCallback flowCallback = new Choreographer.FrameCallback() {
        @Override public void doFrame(long frameTimeNanos) {
            if (!flowRunning) return;
            if (lastFrameNanos == 0L) {
                lastFrameNanos = frameTimeNanos;
                lastFlowPos = pos;
                if (flowRunning) choreographer.postFrameCallback(this);
                return;
            }
            float dt = (frameTimeNanos - lastFrameNanos) / 1000000000f;
            if (dt < 0.001f) dt = 0.001f;
            if (dt > 0.05f) dt = 0.05f;
            float delta = pos - lastFlowPos;
            lastFlowPos = pos;
            lastFrameNanos = frameTimeNanos;
            float rate = delta / dt;
            float target = rate / (float) Math.sqrt(rate * rate + 25f);
            speed += (target - speed) * (1f - (float) Math.exp(-dt / 0.052f));
            boolean moving = dragging || (moveAnim != null && moveAnim.isRunning());
            if (!moving && Math.abs(delta) < 0.0001f && Math.abs(speed) < 0.004f) {
                speed = 0f;
                flowRunning = false;
                invalidate();
                return;
            }
            invalidate();
            if (flowRunning) choreographer.postFrameCallback(this);
        }
    };

    private static final class Item {
        int index;
        View root;
        TextView icon;
        TextView label;
        NavIcon drawable;
        float active = 0f;
        boolean bold = false;
        ValueAnimator anim;
    }

    public JellyNavBar(Context context) {
        this(context, null);
    }

    public JellyNavBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        try { UiGlass.init(context); } catch (Throwable ignore) {}
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setWillNotDraw(false);
        setClipToOutline(false);
        setClipChildren(false);
        setClickable(true);
        setFocusable(true);
        setPadding(dp(INSET_DP), dp(INSET_DP), dp(INSET_DP), dp(INSET_DP));
        bevelStrokePaint.setStyle(Paint.Style.STROKE);
        bevelStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        bevelStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        bevelFillPaint.setStyle(Paint.Style.FILL);
        try { themeMode = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(PREF_THEME, THEME_AUTO); } catch (Throwable ignore) {}
        resolvePalette();
        applyShellBackground();
        try {
            setElevation(dp(10));
            if (Build.VERSION.SDK_INT >= 21) setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        } catch (Throwable ignore) {}
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    private int dp(float v) {
        return Math.round(v * density);
    }

    private void resolvePalette() {
        if (themeMode == THEME_LIGHT) night = false;
        else if (themeMode == THEME_DARK) night = true;
        else night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

        // ALH Pro 1.2.4 DockSurface：secondaryInk / accent / accentLabel
        colIconIdle = night ? 0xFFFAFAFA : 0xFF131416;
        colIconSel = night ? 0xFF0091FF : 0xFF0088FF;
        colLabelIdle = night ? 0xFFFAFAFA : 0xFF131416;
        colLabelSel = night ? 0xFFB6DFFF : 0xFF003B86;
        // 镜片是透明玻璃，不再是实心灰胶囊；这里保留字段兼容旧逻辑
        colCapsule = night ? 0x1AFFFFFF : 0x1A000000;
        colCapsuleTinted = night ? 0x14000000 : 0x14000000;
        colBevelTint = night ? 0xFFC3CFE3 : 0xFF63738C;
        capsulePaint.setColor(colCapsule);
    }

    private static int blendOver(int top, int bottom) {
        float a = Color.alpha(top) / 255f;
        int r = Math.round(Color.red(top) * a + Color.red(bottom) * (1f - a));
        int g = Math.round(Color.green(top) * a + Color.green(bottom) * (1f - a));
        int b = Math.round(Color.blue(top) * a + Color.blue(bottom) * (1f - a));
        return Color.argb(Color.alpha(bottom), r, g, b);
    }

    private void applyShellBackground() {
        try {
            UiGlass.init(getContext());
            UiGlass.FrostedDrawable glass = UiGlass.navDrawable(getContext(), 28f, night);
            setBackground(glass);
            setDockDepth(press);
            UiGlass.attachNavBackdrop(this);
            try { if (Build.VERSION.SDK_INT >= 21) setOutlineProvider(ViewOutlineProvider.BACKGROUND); } catch (Throwable ignore) {}
        } catch (Throwable t) {
            try {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.RECTANGLE);
                bg.setColor(night ? 0xE6222328 : 0xE6FDFDFE);
                bg.setCornerRadius(dp(28));
                bg.setStroke(Math.max(1, dp(1)), 0x33FFFFFF);
                setBackground(bg);
            } catch (Throwable ignore) {}
        }
    }

    private void setDockDepth(float d) {
        try {
            Drawable bg = getBackground();
            if (bg instanceof UiGlass.FrostedDrawable) ((UiGlass.FrostedDrawable) bg).setDockDepth(d);
        } catch (Throwable ignore) {}
    }

    /** UI 设置里改动不透明度/模糊度后立即刷新底栏。 */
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
        sWebPadDp = 88 + insetDp;
    }

    /** 兼容旧 API：新 Dock 悬浮在手势条上方，安全区由外层 margin 处理，不再增加内部 padding。 */
    public void setGlassBottomInsetPx(int bottomPx) {
        setBottomInsetPx(bottomPx);
    }

    public static int getWebPadDp() { return sWebPadDp; }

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
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView icon = new TextView(getContext());
        icon.setTag("jelly_icon");
        icon.setGravity(Gravity.CENTER);
        box.addView(icon, new LayoutParams(dp(ICON_DP), dp(ICON_DP)));
        TextView label = new TextView(getContext());
        label.setTag("jelly_label");
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(1f);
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
        // 触摸由 Dock 统一接管（ALH 的 Listener 模式），不挂 Ripple / 背景，避免出现方形水波纹或多余色块
        it.root.setBackground(null);
        try { it.root.setPadding(0, 0, 0, 0); it.root.setMinimumHeight(0); it.root.setMinimumWidth(0); } catch (Throwable ignore) {}
        try {
            if (it.root instanceof LinearLayout) {
                LinearLayout ll = (LinearLayout) it.root;
                ll.setGravity(Gravity.CENTER);
                ll.setOrientation(LinearLayout.VERTICAL);
            }
        } catch (Throwable ignore) {}
        int iconId = 0, labelId = 0;
        try {
            iconId = getResources().getIdentifier("jelly_nav_icon", "id", getContext().getPackageName());
            labelId = getResources().getIdentifier("jelly_nav_label", "id", getContext().getPackageName());
        } catch (Throwable ignore) {}
        it.icon = (TextView) (iconId != 0 ? it.root.findViewById(iconId) : it.root.findViewWithTag("jelly_icon"));
        it.label = (TextView) (labelId != 0 ? it.root.findViewById(labelId) : it.root.findViewWithTag("jelly_label"));
        if (it.icon == null) return it.root;
        it.icon.setText("");
        int iconPx = dp(ICON_DP);
        it.drawable = new NavIcon(iconText == null ? "●" : iconText, colIconIdle, density * 1.82f);
        it.drawable.setBounds(0, 0, iconPx, iconPx);
        it.icon.setCompoundDrawables(it.drawable, null, null, null);
        it.icon.setGravity(Gravity.CENTER);
        try {
            it.icon.setIncludeFontPadding(false);
            it.icon.setPadding(0, 0, 0, 0);
            ViewGroup.LayoutParams ilp = it.icon.getLayoutParams();
            if (ilp != null) { ilp.width = iconPx; ilp.height = iconPx; it.icon.setLayoutParams(ilp); }
        } catch (Throwable ignore) {}
        if (it.label != null) {
            // ALH 1.2.4：图标下方常显 10.5sp 标签，文字在折射层之外保持不动
            it.label.setText(labelText == null ? "" : labelText);
            it.label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            it.label.setGravity(Gravity.CENTER);
            it.label.setSingleLine(true);
            it.label.setIncludeFontPadding(false);
            it.label.setVisibility(View.VISIBLE);
            it.label.setLetterSpacing(0f);
            try { it.label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL)); } catch (Throwable ignore) {}
        }
        it.root.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (index != selectedIndex) selectItem(index, true);
                if (action != null) action.run();
            }
        });
        LayoutParams lp = new LayoutParams(0, dp(ITEM_H_DP), 1f);
        addView(it.root, lp);
        items.add(it);
        applyItemVisual(it);
        if (active) {
            selectedIndex = index;
            highlightIndex = index;
            moveGoal = index;
            pos = index;
            it.active = 1f;
            applyItemVisual(it);
        }
        return it.root;
    }

    /** 手动同步选中态；animate=true 时触发胶囊平滑滑动。 */
    public void selectItem(int index, boolean animate) {
        if (index < 0 || index >= items.size()) return;
        if (index == selectedIndex) return;
        if (!animate || !layoutReady) {
            selectedIndex = index;
            moveGoal = index;
            cancelMove();
            pos = index;
            setHighlightImmediate(index);
            invalidate();
            return;
        }
        selectedIndex = index;
        setHighlight(index);
        moveTo(index);
    }

    public int getSelectedIndex() { return selectedIndex; }

    private void setHighlight(int index) {
        index = clampIndex(index);
        if (index == highlightIndex) return;
        highlightIndex = index;
        for (int i = 0; i < items.size(); i++) {
            final Item it = items.get(i);
            float target = i == index ? 1f : 0f;
            if (it.anim != null) {
                try { it.anim.cancel(); } catch (Throwable ignore) {}
                it.anim = null;
            }
            if (Math.abs(it.active - target) < 0.001f) {
                it.active = target;
                applyItemVisual(it);
                continue;
            }
            it.anim = ValueAnimator.ofFloat(it.active, target);
            it.anim.setDuration(170L);
            it.anim.setInterpolator(new DecelerateInterpolator(1.6f));
            it.anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator animation) {
                    it.active = ((Float) animation.getAnimatedValue()).floatValue();
                    applyItemVisual(it);
                }
            });
            it.anim.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    it.anim = null;
                }
            });
            it.anim.start();
        }
    }

    private void setHighlightImmediate(int index) {
        index = clampIndex(index);
        highlightIndex = index;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it.anim != null) {
                try { it.anim.cancel(); } catch (Throwable ignore) {}
                it.anim = null;
            }
            it.active = i == index ? 1f : 0f;
            applyItemVisual(it);
        }
    }

    private int clampIndex(int index) {
        if (items.isEmpty()) return 0;
        return Math.max(0, Math.min(items.size() - 1, index));
    }

    private void applyItemVisual(Item it) {
        if (it == null) return;
        float a = Math.max(0f, Math.min(1f, it.active));
        int iconCol = blendColor(colIconIdle, colIconSel, a);
        if (it.drawable != null) it.drawable.setColor(iconCol);
        if (it.label != null) {
            it.label.setTextColor(blendColor(colLabelIdle, colLabelSel, a));
            boolean wantBold = a > 0.5f;
            if (it.bold != wantBold) {
                it.bold = wantBold;
                try { it.label.setTypeface(Typeface.create("sans-serif-medium", wantBold ? Typeface.BOLD : Typeface.NORMAL)); } catch (Throwable ignore) {}
            }
        }
        if (it.icon != null) {
            // ALH 图标不做缩放跳动，只做颜色渐变，保持干净利落的原生质感
            it.icon.setScaleX(1f);
            it.icon.setScaleY(1f);
            it.icon.setAlpha(1f);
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
        invalidate();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (!layoutReady) {
            layoutReady = true;
            if (selectedIndex < 0 && !items.isEmpty()) selectedIndex = 0;
            moveGoal = selectedIndex;
            pos = selectedIndex;
            speed = 0f;
            setHighlightImmediate(selectedIndex);
            invalidate();
        }
    }

    // ------------------------------------------------------------------ 位置与形变计算（ALH Dock 参数）

    private float stepPx() {
        if (items.isEmpty()) return Math.max(1f, getWidth());
        View v = items.get(0).root;
        int w = v != null ? v.getWidth() : 0;
        return Math.max(1f, w > 0 ? w : (getWidth() - getPaddingLeft() - getPaddingRight()) / (float) items.size());
    }

    private float firstCenterX() {
        if (items.isEmpty()) return getWidth() / 2f;
        View v = items.get(0).root;
        int w = v != null ? v.getWidth() : 0;
        return getPaddingLeft() + w / 2f;
    }

    private float slotAt(float x) {
        float step = stepPx();
        return (x - firstCenterX()) / step;
    }

    private float indicatorBaseWidth() {
        return Math.max(dp(24), stepPx());
    }

    private float indicatorBaseHeight() {
        return Math.min(dp(LENS_HEIGHT_DP), Math.max(dp(24), getHeight() - dp(INSET_DP * 2)));
    }

    private void computeCapsuleGeometry() {
        if (items.isEmpty() || getWidth() <= 0 || getHeight() <= 0) {
            capsuleRect.setEmpty();
            return;
        }
        float step = stepPx();
        float cx = firstCenterX() + pos * step;
        float cy = getHeight() / 2f;
        float depth = clamp01(press);
        float bend = speed * depth;
        float travel = Math.abs(speed);
        float pulse = Math.max(0f, recoil);
        float baseW = indicatorBaseWidth();
        float baseH = indicatorBaseHeight();

        // ALH 1.2.4：宽 = step * (1 + (lift/lensHeight + .19*travel) * expansion)
        float expansion = Math.max(0f, depth + pulse * 0.32f);
        float stretch = (LIFT_DP / LENS_HEIGHT_DP) + 0.19f * travel;
        float w = baseW * (1f + stretch * expansion);
        float maxW = 2f * Math.max(dp(8f), Math.min(cx - dp(3f), getWidth() - cx - dp(3f)));
        if (w > maxW) w = maxW;
        if (w < dp(8f)) w = dp(8f);
        float h = baseH + depth * dp(LIFT_DP) - travel * depth * dp(8f) + pulse * dp(2.4f);
        float maxH = getHeight() - dp(0.5f);
        if (h > maxH) h = maxH;
        if (h < dp(16f)) h = dp(16f);
        capsuleRect.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);

        // Kyant 圆角：后缘肩部拉长、前缘收紧；静止时是标准全圆角胶囊
        float r = Math.min(w, h) * 0.5f;
        float dx = Math.max(-r * 0.30f, Math.min(r * 0.30f, bend * r * 0.18f));
        float rxL = r + dx;
        float rxR = r - dx;
        contourRadii[0] = rxL; contourRadii[1] = r;
        contourRadii[2] = rxR; contourRadii[3] = r;
        contourRadii[4] = rxR; contourRadii[5] = r;
        contourRadii[6] = rxL; contourRadii[7] = r;
        capsulePath.reset();
        capsulePath.addRoundRect(capsuleRect, contourRadii, Path.Direction.CW);
    }

    private void drawCapsule(Canvas canvas) {
        if (capsuleRect.isEmpty()) return;
        float depth = clamp01(press);
        float cx = capsuleRect.centerX();
        float top = capsuleRect.top;
        float bottom = capsuleRect.bottom;
        float w = Math.max(1f, capsuleRect.width());
        float h = Math.max(1f, bottom - top);
        int save = canvas.save();
        try {
            // 1) 镜片染色：静止时叠 10% 白（浅色为 10% 黑），按下淡出并转 8% 黑，近似 Kyant 的 overlay。
            canvas.clipPath(capsulePath);
            int whiteA = Math.round(25.5f * (1f - depth));
            int blackA = Math.round(12f * depth);
            if (night) {
                capsulePaint.setShader(null);
                capsulePaint.setStyle(Paint.Style.FILL);
                capsulePaint.setColor(Color.argb(whiteA, 255, 255, 255));
                canvas.drawPath(capsulePath, capsulePaint);
                capsulePaint.setColor(Color.argb(blackA, 0, 0, 0));
                canvas.drawPath(capsulePath, capsulePaint);
            } else {
                capsulePaint.setShader(null);
                capsulePaint.setStyle(Paint.Style.FILL);
                capsulePaint.setColor(Color.argb(whiteA, 0, 0, 0));
                canvas.drawPath(capsulePath, capsulePaint);
                capsulePaint.setColor(Color.argb(blackA, 0, 0, 0));
                canvas.drawPath(capsulePath, capsulePaint);
            }

            // 2) 镜片内弧面：顶部微亮、底部托光、两侧冷灰，中心保持通透（不做实心填充）。
            float shift = speed * depth * 0.18f;
            float gx0 = cx - w * (0.5f + shift);
            float gx1 = cx + w * (0.5f - shift);
            int topA = Math.round((night ? 26f : 40f) + 22f * depth);
            int midA = Math.round((night ? 3f : 6f) + 14f * depth);
            int botA = night ? Math.round(8f + 8f * depth) : Math.round(14f + 16f * depth);
            try {
                bevelFillPaint.setShader(new LinearGradient(gx0, top, gx1, bottom,
                        new int[]{
                                Color.argb(topA, 255, 255, 255),
                                Color.argb(midA, 255, 255, 255),
                                Color.argb(botA, night ? 0 : 0, night ? 0 : 0, night ? 0 : 0)
                        },
                        new float[]{0f, 0.46f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(capsuleRect, bevelFillPaint);
            } catch (Throwable ignore) {}

            // 3) 弧面最厚处（镜边）一圈很淡的折射亮带：左上冷白 → 右下深灰，ALH 1.2.2 起已调淡。
            float rimW = Math.max(1f, dp(1.15f));
            if (depth > 0.02f) rimW = Math.max(1f, dp(1.15f + 0.55f * depth));
            int r0 = Math.round((night ? 64f : 96f) * (0.55f + 0.45f * depth));
            int r1 = Math.round((night ? 14f : 22f) * (0.55f + 0.45f * depth));
            int r2 = Math.round((night ? 34f : 44f) * (0.55f + 0.45f * depth));
            try {
                bevelStrokePaint.setStrokeWidth(rimW * 2f); // 裁剪后只露内半边
                bevelStrokePaint.setShader(new LinearGradient(gx0, top, gx1, bottom,
                        new int[]{
                                Color.argb(r0, 255, 255, 255),
                                Color.argb(r1, 225, 240, 255),
                                Color.argb(r2, 0, 0, 0),
                                Color.argb(Math.max(1, r1 / 2), 255, 255, 255)
                        },
                        new float[]{0f, 0.38f, 0.74f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawPath(capsulePath, bevelStrokePaint);
            } catch (Throwable ignore) {}

            // 4) 底部托光：一条只贴内底边的柔光，让镜片有“浮起来”的体积感
            try {
                int fy0 = Math.round(bottom - Math.min(dp(10f), h * 0.22f));
                bevelFillPaint.setShader(new LinearGradient(cx, fy0, cx, bottom,
                        new int[]{0x00FFFFFF, night ? 0x12FFFFFF : 0x1FFFFFFF, night ? 0x06FFFFFF : 0x0FFFFFFF},
                        new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(capsuleRect.left, fy0, capsuleRect.right, bottom, bevelFillPaint);
            } catch (Throwable ignore) {}
        } catch (Throwable ignore) {
        } finally {
            canvas.restoreToCount(save);
        }
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        computeCapsuleGeometry();
        if (!capsuleRect.isEmpty()) drawCapsule(canvas);
        super.dispatchDraw(canvas);
    }

    // ------------------------------------------------------------------ 运动：平滑落位 + 按压 + 回弹弹簧

    private void startFlow() {
        if (flowRunning) return;
        flowRunning = true;
        lastFrameNanos = 0L;
        lastFlowPos = pos;
        try { choreographer.postFrameCallback(flowCallback); } catch (Throwable ignore) { flowRunning = false; }
    }

    private void stopFlow() {
        flowRunning = false;
        try { choreographer.removeFrameCallback(flowCallback); } catch (Throwable ignore) {}
    }

    private void cancelMove() {
        if (moveAnim != null) {
            try { moveAnim.cancel(); } catch (Throwable ignore) {}
            moveAnim = null;
        }
        moveGoal = -1;
    }

    private void onPosChanged() {
        if (dragging) {
            int h = clampIndex(Math.round(pos));
            if (Math.abs(pos - highlightIndex) > 0.53f && h != highlightIndex) setHighlight(h);
        } else {
            int h = clampIndex(Math.round(pos));
            if (h != highlightIndex) setHighlight(h);
        }
    }

    /** 胶囊滑动到指定槽位（ALH _move：190~280ms settleCurve，可被新的目标打断）。 */
    private void moveTo(final int to) {
        final int targetIdx = clampIndex(to);
        if (!layoutReady) {
            pos = targetIdx;
            moveGoal = targetIdx;
            return;
        }
        if (moveAnim != null && moveAnim.isRunning() && moveGoal == targetIdx) return;
        cancelMove();
        final float target = targetIdx;
        final float dist = Math.abs(pos - target);
        if (dist < 0.001f) {
            pos = target;
            moveGoal = targetIdx;
            onPosChanged();
            invalidate();
            return;
        }
        moveGoal = targetIdx;
        startFlow();
        moveAnim = ValueAnimator.ofFloat(pos, target);
        long dur = Math.round(188f + 32f * dist);
        moveAnim.setDuration(Math.max(190L, Math.min(280L, dur)));
        moveAnim.setInterpolator(SETTLE);
        moveAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                pos = ((Float) animation.getAnimatedValue()).floatValue();
                onPosChanged();
                invalidate();
            }
        });
        moveAnim.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled = false;
            @Override public void onAnimationCancel(Animator animation) { cancelled = true; }
            @Override public void onAnimationEnd(Animator animation) {
                if (cancelled) return;
                moveAnim = null;
                moveGoal = -1;
                pos = target;
                if (!dragging) setHighlight(targetIdx);
                invalidate();
            }
        });
        moveAnim.start();
    }

    private void pressDown() {
        if (pressAnim != null) {
            try { pressAnim.cancel(); } catch (Throwable ignore) {}
            pressAnim = null;
        }
        pressAnim = ValueAnimator.ofFloat(press, 1f);
        pressAnim.setDuration(162L);
        pressAnim.setInterpolator(SETTLE);
        pressAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                press = ((Float) animation.getAnimatedValue()).floatValue();
                setDockDepth(press);
                invalidate();
            }
        });
        pressAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) { pressAnim = null; }
        });
        pressAnim.start();
        startFlow();
    }

    private void releasePress(boolean cancel) {
        if (pressAnim != null) {
            try { pressAnim.cancel(); } catch (Throwable ignore) {}
            pressAnim = null;
        }
        if (cancel || press >= 0.72f) {
            animatePressToZero();
            return;
        }
        pressAnim = ValueAnimator.ofFloat(press, 0.72f);
        pressAnim.setDuration(96L);
        pressAnim.setInterpolator(SETTLE);
        pressAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                press = ((Float) animation.getAnimatedValue()).floatValue();
                setDockDepth(press);
                invalidate();
            }
        });
        pressAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                pressAnim = null;
                animatePressToZero();
            }
        });
        pressAnim.start();
    }

    private void animatePressToZero() {
        if (pressAnim != null) {
            try { pressAnim.cancel(); } catch (Throwable ignore) {}
            pressAnim = null;
        }
        if (press <= 0.0001f) {
            press = 0f;
            setDockDepth(0f);
            invalidate();
            return;
        }
        pressAnim = ValueAnimator.ofFloat(press, 0f);
        pressAnim.setDuration(276L);
        pressAnim.setInterpolator(RELEASE);
        pressAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                press = ((Float) animation.getAnimatedValue()).floatValue();
                setDockDepth(press);
                invalidate();
            }
        });
        pressAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                pressAnim = null;
                press = 0f;
                setDockDepth(0f);
                invalidate();
            }
        });
        pressAnim.start();
    }

    /** 松手弹簧：mass=1, stiffness=470, damping=19，初速度 19 + 13*|speed|（ALH 同参数）。 */
    private void triggerRecoil() {
        if (recoilAnim != null) {
            try { recoilAnim.cancel(); } catch (Throwable ignore) {}
            recoilAnim = null;
        }
        final double omega = Math.sqrt(470.0);
        final double zeta = 19.0 / (2.0 * Math.sqrt(470.0));
        final double omegaD = omega * Math.sqrt(1.0 - zeta * zeta);
        final double v0 = 19.0 + 13.0 * Math.abs(speed);
        recoilAnim = ValueAnimator.ofFloat(0f, 1f);
        recoilAnim.setDuration(460L);
        recoilAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                float f = ((Float) animation.getAnimatedValue()).floatValue();
                double t = f * 0.46d;
                double y = (v0 / omegaD) * Math.exp(-zeta * omega * t) * Math.sin(omegaD * t);
                recoil = (float) Math.max(0f, y);
                invalidate();
            }
        });
        recoilAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                recoilAnim = null;
                recoil = 0f;
                invalidate();
            }
        });
        recoilAnim.start();
    }

    private void cancelRecoil() {
        if (recoilAnim != null) {
            try { recoilAnim.cancel(); } catch (Throwable ignore) {}
            recoilAnim = null;
        }
        if (recoil > 0.001f) {
            // 按下时把回弹残余快速收回，和 ALH 的 72ms easeOut 一致
            final float from = recoil;
            recoilAnim = ValueAnimator.ofFloat(0f, 1f);
            recoilAnim.setDuration(72L);
            recoilAnim.setInterpolator(new DecelerateInterpolator());
            recoilAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator animation) {
                    float f = ((Float) animation.getAnimatedValue()).floatValue();
                    recoil = from * (1f - f);
                    invalidate();
                }
            });
            recoilAnim.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    recoilAnim = null;
                    recoil = 0f;
                    invalidate();
                }
            });
            recoilAnim.start();
        } else {
            recoil = 0f;
        }
    }

    // ------------------------------------------------------------------ 触摸：整条 Dock 可点、可按住横拖

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        try {
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                NavAutoHide.onBarTouch(getContext());
            }
        } catch (Throwable ignore) {}
        if (items.isEmpty()) return super.dispatchTouchEvent(event);
        try {
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    handleDown(event);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    handleMove(event);
                    return true;
                case MotionEvent.ACTION_UP:
                    handleUp(event);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    handleCancel();
                    return true;
                default:
                    return true;
            }
        } catch (Throwable t) {
            handleCancel();
            return true;
        }
    }

    private void handleDown(MotionEvent ev) {
        activePointer = ev.getPointerId(0);
        downX = ev.getX();
        downY = ev.getY();
        dragging = false;
        try {
            ViewParent p = getParent();
            if (p != null) p.requestDisallowInterceptTouchEvent(true);
        } catch (Throwable ignore) {}
        cancelRecoil();
        float slot = slotAt(downX);
        float clamped = Math.max(0f, Math.min(items.size() - 1, slot));
        downSlot = Math.max(0, Math.min(items.size() - 1, Math.round(clamped)));
        cancelMove();
        moveTo(downSlot);
        pressDown();
        invalidate();
    }

    private void handleMove(MotionEvent ev) {
        if (activePointer < 0) return;
        int idx = ev.findPointerIndex(activePointer);
        if (idx < 0) return;
        float x = ev.getX(idx);
        float y = ev.getY(idx);
        float dx = x - downX;
        float dy = y - downY;
        if (!dragging) {
            float cancelDy = dp(11f);
            if (Math.abs(dy) > cancelDy && Math.abs(dy) > Math.abs(dx)) {
                handleCancel();
                return;
            }
            float startDx = Math.max(dp(6f), touchSlop * 0.75f);
            if (Math.abs(dx) < startDx || Math.abs(dx) < Math.abs(dy)) return;
            dragging = true;
            cancelMove();
        }
        float step = stepPx();
        float to = downSlot + dx / step;
        to = Math.max(0f, Math.min(items.size() - 1, to));
        float error = (to - pos) * step;
        if (Math.abs(error) < dp(0.65f)) return;
        pos += (to - pos) * Math.max(0f, Math.min(1f, Math.abs(error) / Math.max(1f, dp(3f))));
        onPosChanged();
        startFlow();
        invalidate();
    }

    private void handleUp(MotionEvent ev) {
        if (activePointer < 0) return;
        boolean wasDragging = dragging;
        int target = wasDragging ? clampIndex(Math.round(pos)) : downSlot;
        target = clampIndex(target);
        activePointer = -1;
        dragging = false;
        releaseParentIntercept();
        if (wasDragging) triggerRecoil();
        moveTo(target);
        releasePress(false);
        if (target >= 0 && target < items.size()) {
            try { items.get(target).root.performClick(); } catch (Throwable ignore) {}
        }
    }

    private void handleCancel() {
        if (activePointer < 0 && !dragging) return;
        activePointer = -1;
        dragging = false;
        releaseParentIntercept();
        releasePress(true);
        if (selectedIndex >= 0) moveTo(selectedIndex);
        invalidate();
    }

    private void releaseParentIntercept() {
        try {
            ViewParent p = getParent();
            if (p != null) p.requestDisallowInterceptTouchEvent(false);
        } catch (Throwable ignore) {}
    }

    @Override protected void onDetachedFromWindow() {
        stopFlow();
        cancelMove();
        if (pressAnim != null) { try { pressAnim.cancel(); } catch (Throwable ignore) {} pressAnim = null; }
        if (recoilAnim != null) { try { recoilAnim.cancel(); } catch (Throwable ignore) {} recoilAnim = null; }
        for (Item it : items) {
            try { if (it.anim != null) it.anim.cancel(); } catch (Throwable ignore) {}
        }
        super.onDetachedFromWindow();
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    /** 默认底部外边距（不含手势条安全区）。 */
    public static int baseBottomMarginDp() { return Math.round(BOTTOM_MARGIN_DP); }

    public static float sideMarginDp() { return SIDE_MARGIN_DP; }

    public static float maxWidthDp() { return MAX_WIDTH_DP; }

    /**
     * 给 WebView 页面底部预留悬浮 Dock 高度：注入独立 style，不修改页面 DOM 结构与导航栏无关的逻辑。
     */
    public static void applyWebPadding(WebView wv) {
        if (wv == null) return;
        final int pad = sWebPadDp;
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
