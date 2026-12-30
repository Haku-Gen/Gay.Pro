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
import android.graphics.Paint;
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
import android.view.View;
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
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF indicatorRect = new RectF();
    private final RectF highlightRect = new RectF();
    private final OvershootInterpolator jellyInterpolator = new OvershootInterpolator(1.45f);
    private final DecelerateInterpolator fadeInterpolator = new DecelerateInterpolator();

    private final List<Item> items = new ArrayList<Item>();
    private int selectedIndex = -1;
    private int fromIndex = -1;
    private float animFraction = 1f;
    private ValueAnimator moveAnim;
    private boolean layoutReady = false;
    private int themeMode = THEME_AUTO;
    private int insetBottom = 0;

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
        indicatorEdgePaint.setStrokeWidth(Math.max(1f, dp(1)));
        highlightPaint.setColor(colHighlight);
    }

    private void applyShellBackground() {
        try {
            UiGlass.init(getContext());
            UiGlass.FrostedDrawable glass = UiGlass.roundedDrawable(getContext(), 26f, true);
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
        insetBottom = Math.max(0, bottomPx);
        int insetDp = Math.round(insetBottom / density);
        sWebPadDp = 84 + insetDp;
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
        float scale = 1f + 0.14f * a;
        if (it.icon != null) {
            it.icon.setScaleX(scale);
            it.icon.setScaleY(scale);
            it.icon.setAlpha(0.86f + 0.14f * a);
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
            // 顶部轻高光：仅在尺寸变化时重建 Shader，不在每帧分配
            highlightRect.set(dp(1), dp(1), Math.max(dp(2), w - dp(1)), Math.max(dp(2), h * 0.46f));
            highlightPaint.setShader(new LinearGradient(0f, dp(1), 0f, Math.max(dp(2), h * 0.46f),
                    colHighlight, 0x00FFFFFF, Shader.TileMode.CLAMP));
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

    private void computeIndicatorRect() {
        if (items.isEmpty()) { indicatorRect.setEmpty(); return; }
        int toIdx = selectedIndex < 0 ? 0 : selectedIndex;
        int fromIdx = fromIndex < 0 ? toIdx : fromIndex;
        float f = animFraction;
        float t = f < 0f ? 0f : (f > 1f ? 1f : f);
        float cx = itemCenterX(fromIdx) + (itemCenterX(toIdx) - itemCenterX(fromIdx)) * f;
        float pulse = (float) Math.sin(Math.PI * t);
        float over = f > 1f ? (f - 1f) : 0f;
        View target = items.get(toIdx).root;
        float baseW = Math.max(dp(36), target.getWidth() - dp(8));
        float baseH = Math.max(dp(30), getHeight() - getPaddingTop() - getPaddingBottom() - dp(6));
        float w = baseW * (1f + 0.17f * pulse + 0.07f * over);
        float h = baseH * (1f - 0.13f * pulse - 0.05f * over);
        float cy = getHeight() / 2f;
        float minCx = getPaddingLeft() + w / 2f;
        float maxCx = getWidth() - getPaddingRight() - w / 2f;
        if (maxCx >= minCx) cx = Math.max(minCx, Math.min(maxCx, cx));
        indicatorRect.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        // 轻高光（不模糊）
        if (highlightRect.width() > 0f && highlightPaint.getShader() != null) {
            canvas.drawRoundRect(highlightRect, dp(22), dp(22), highlightPaint);
        }
        computeIndicatorRect();
        if (!indicatorRect.isEmpty()) {
            float rad = indicatorRect.height() / 2f;
            canvas.drawRoundRect(indicatorRect, rad, rad, indicatorPaint);
            canvas.drawRoundRect(indicatorRect, rad, rad, indicatorEdgePaint);
        }
        super.dispatchDraw(canvas);
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event) {
        try {
            int action = event.getActionMasked();
            if (action == android.view.MotionEvent.ACTION_DOWN || action == android.view.MotionEvent.ACTION_MOVE) {
                NavAutoHide.onBarTouch(getContext());
            }
        } catch (Throwable ignore) {}
        return super.dispatchTouchEvent(event);
    }

    @Override public boolean onTouchEvent(android.view.MotionEvent event) {
        // 根容器消费自身区域触摸，避免空白点击穿透到下层 WebView；子按钮仍优先接收点击
        return true;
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
        final String js = "(function(){try{var P=" + pad + ";var id='silong-jelly-pad';var s=document.getElementById(id);" +
                "if(!s){s=document.createElement('style');s.id=id;(document.head||document.documentElement).appendChild(s);}" +
                "s.textContent='html{scroll-padding-bottom:'+P+'px!important;}'+" +
                "'body{padding-bottom:0!important;box-sizing:border-box!important;}'+" +
                "'body::after{content:\\'\\';display:block;height:'+P+'px;width:100%;background:var(--silong-jelly-fill,transparent);pointer-events:none;}'+" +
                "'.side{padding-bottom:calc('+P+'px + env(safe-area-inset-bottom,0px))!important;scroll-padding-bottom:calc('+P+'px + env(safe-area-inset-bottom,0px))!important;}'+" +
                "'.side__scroll{padding-bottom:24px!important;}';" +
                "var side=document.getElementById('side');" +
                "function rgbOf(el){try{var c=getComputedStyle(el).backgroundColor;var m=c&&c.match(/rgba?\\((\\d+),\\s*(\\d+),\\s*(\\d+)(?:,\\s*([\\d.]+))?\\)/);if(!m)return null;if(m[4]!==undefined&&parseFloat(m[4])<0.45)return null;return m[1]+','+m[2]+','+m[3];}catch(e){return null;}}" +
                "function pick(){if(!side)return;try{var w=window.innerWidth||document.documentElement.clientWidth||360;var h=window.innerHeight||document.documentElement.clientHeight||640;" +
                "var counts={},best=null,bn=0;var rr=side.getBoundingClientRect();var inSide=rr.width>40&&rr.right>0&&rr.left<w-20;" +
                "for(var ix=0;ix<6;ix++){for(var iy=0;iy<4;iy++){var x=inSide?(rr.left+rr.width*(ix+0.5)/6):(w*(ix+0.5)/6);var y=h-P-6-iy*18;if(y<4)continue;" +
                "var el=document.elementFromPoint(Math.max(1,Math.min(w-1,x)),Math.max(1,Math.min(h-1,y)));var n=0;" +
                "while(el&&n<10){var c=rgbOf(el);if(c){counts[c]=(counts[c]||0)+1;if(counts[c]>bn){bn=counts[c];best=c;}break;}el=el.parentElement;n++;}}}" +
                "if(!best){var bb=rgbOf(document.body);if(bb)best=bb;}" +
                "if(best){document.documentElement.style.setProperty('--silong-jelly-fill','rgb('+best+')');}}catch(e){}}" +
                "if(window.__silongJellyFill){window.removeEventListener('scroll',window.__silongJellyFill,true);}" +
                "var raf=0;window.__silongJellyFill=function(){if(raf)return;raf=setTimeout(function(){raf=0;pick();},90);};" +
                "window.addEventListener('scroll',window.__silongJellyFill,true);window.addEventListener('resize',window.__silongJellyFill);" +
                "if(side){side.addEventListener('scroll',window.__silongJellyFill,{passive:true});}" +
                "setTimeout(pick,120);setTimeout(pick,650);" +
                "}catch(e){}})();";
        try { wv.evaluateJavascript(js, null); } catch (Throwable ignore) {}
    }
}
