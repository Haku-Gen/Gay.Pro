package silong.hot;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * 11.3.16：UI 基调色色盘（外圈色相环 + 内嵌饱和度/明度方块）。
 * 纯 View 绘制，只有手指拖动时重绘，无动画、无定时器。
 */
public final class UiColorWheel extends View {

    public interface OnColorChangedListener { void onColorChanged(int color); }

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint satPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint svBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF svRect = new RectF();
    private final float[] hsv = new float[]{0f, 0f, 0f};
    private final float density;
    private float cx, cy, outerR, innerR, ringW, sqHalf;
    private int mode; // 0 none, 1 hue ring, 2 sv square
    private int currentColor = 0xFF000000;
    private OnColorChangedListener listener;

    public UiColorWheel(Context c) {
        this(c, null);
    }

    public UiColorWheel(Context c, AttributeSet attrs) {
        super(c, attrs);
        density = c != null ? c.getResources().getDisplayMetrics().density : 3f;
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeCap(Paint.Cap.BUTT);
        svBorderPaint.setStyle(Paint.Style.STROKE);
        svBorderPaint.setStrokeWidth(dp(1f));
        svBorderPaint.setColor(0x33FFFFFF);
        markStroke.setStyle(Paint.Style.STROKE);
        markStroke.setStrokeWidth(dp(1.8f));
        markStroke.setColor(0xCC000000);
        markFill.setStyle(Paint.Style.FILL);
        markFill.setColor(0xFFFFFFFF);
    }

    private float dp(float v) { return v * density; }

    public void setOnColorChangedListener(OnColorChangedListener l) { listener = l; }

    public int getColor() { return currentColor; }

    public void setColor(int color) {
        int c = 0xFF000000 | color;
        currentColor = c;
        Color.colorToHSV(c, hsv);
        invalidate();
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
        int size = w > 0 && h > 0 ? Math.min(w, h) : Math.max(w, h);
        setMeasuredDimension(size, size);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        cx = w * 0.5f;
        cy = h * 0.5f;
        outerR = Math.min(w, h) * 0.5f - dp(3f);
        ringW = dp(20f);
        innerR = outerR - ringW - dp(4f);
        sqHalf = innerR * 0.66f;
        svRect.set(cx - sqHalf, cy - sqHalf, cx + sqHalf, cy + sqHalf);
        ringPaint.setStrokeWidth(ringW);
        int[] colors = new int[]{0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};
        ringPaint.setShader(new SweepGradient(cx, cy, colors, null));
    }

    @Override protected void onDraw(Canvas canvas) {
        if (outerR <= 0f) return;
        float ringMid = outerR - ringW * 0.5f;
        canvas.drawCircle(cx, cy, ringMid, ringPaint);

        int hueColor = Color.HSVToColor(new float[]{hsv[0], 1f, 1f});
        satPaint.setShader(new LinearGradient(svRect.left, svRect.top, svRect.right, svRect.top,
                0xFFFFFFFF, hueColor, Shader.TileMode.CLAMP));
        valPaint.setShader(new LinearGradient(svRect.left, svRect.top, svRect.left, svRect.bottom,
                0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
        float rad = dp(7f);
        canvas.drawRoundRect(svRect, rad, rad, satPaint);
        canvas.drawRoundRect(svRect, rad, rad, valPaint);
        canvas.drawRoundRect(svRect, rad, rad, svBorderPaint);

        // 色相环标记
        double ang = Math.toRadians(hsv[0]);
        float hx = cx + (float) Math.cos(ang) * ringMid;
        float hy = cy + (float) Math.sin(ang) * ringMid;
        drawMarker(canvas, hx, hy, dp(7.5f));

        // 饱和度/明度方块标记
        float sx = svRect.left + hsv[1] * svRect.width();
        float sy = svRect.top + (1f - hsv[2]) * svRect.height();
        drawMarker(canvas, sx, sy, dp(7f));
    }

    private void drawMarker(Canvas canvas, float x, float y, float r) {
        canvas.drawCircle(x, y, r, markFill);
        canvas.drawCircle(x, y, r, markStroke);
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (!isEnabled()) return false;
        float x = ev.getX(), y = ev.getY();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                float dx = x - cx, dy = y - cy;
                float r = (float) Math.hypot(dx, dy);
                if (r >= innerR - dp(4f) && r <= outerR + dp(10f)) mode = 1;
                else if (x >= svRect.left - dp(12f) && x <= svRect.right + dp(12f)
                        && y >= svRect.top - dp(12f) && y <= svRect.bottom + dp(12f)) mode = 2;
                else return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                handleTouch(x, y);
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (mode == 0) return false;
                handleTouch(x, y);
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                mode = 0;
                try { getParent().requestDisallowInterceptTouchEvent(false); } catch (Throwable ignore) {}
                return true;
            }
        }
        return super.onTouchEvent(ev);
    }

    private void handleTouch(float x, float y) {
        if (mode == 1) {
            float deg = (float) Math.toDegrees(Math.atan2(y - cy, x - cx));
            if (deg < 0f) deg += 360f;
            hsv[0] = deg;
            // 从纯黑/纯白开始拖色环时，给一个看得见的中等饱和度和亮度
            if (hsv[2] < 0.30f) hsv[2] = 0.92f;
            if (hsv[1] < 0.12f) hsv[1] = 0.72f;
        } else if (mode == 2) {
            float w = Math.max(1f, svRect.width()), h = Math.max(1f, svRect.height());
            hsv[1] = clamp01((x - svRect.left) / w);
            hsv[2] = clamp01(1f - (y - svRect.top) / h);
        } else return;
        currentColor = Color.HSVToColor(hsv);
        invalidate();
        if (listener != null) {
            try { listener.onColorChanged(currentColor); } catch (Throwable ignore) {}
        }
    }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
