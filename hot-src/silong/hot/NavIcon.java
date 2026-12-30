package silong.hot;
import silong.gay.*;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/* loaded from: /home/user/Doubao/chats/38460898608422146/work/newapp_input/dex/classes3.dex */
final class NavIcon extends Drawable {
    private final String kind;
    private final Paint p;
    private final Paint halo;
    private final Path path;

    void setColor(int color) {
        if (this.p.getColor() != color) {
            this.p.setColor(color);
            invalidateSelf();
        }
    }

    @Override // android.graphics.drawable.Drawable
    public int getOpacity() {
        return -3;
    }

    NavIcon(String kind, int color, float stroke) {
        Paint paint = new Paint(1);
        this.p = paint;
        this.kind = kind;
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        // 11.3.12：图标路径在构造时建好，动画/拖动帧不再 new Path/RectF，减少 GC 与掉帧
        this.path = buildPath(kind);
        // 极淡的深色轮廓衬底：5% 超透玻璃下也能压住背景杂色，保证浅灰图标清楚，不必提高底色不透明度
        Paint hp = new Paint(Paint.ANTI_ALIAS_FLAG);
        hp.setColor(0x52000000);
        hp.setStyle(Paint.Style.STROKE);
        hp.setStrokeWidth(stroke * 0.85f + stroke);
        hp.setStrokeCap(Paint.Cap.ROUND);
        hp.setStrokeJoin(Paint.Join.ROUND);
        this.halo = hp;
    }

    private static Path buildPath(String kind) {
        Path path = new Path();
        if ("←".equals(kind)) {
            path.moveTo(15.0f, 5.0f);
            path.lineTo(8.0f, 12.0f);
            path.lineTo(15.0f, 19.0f);
        } else if ("→".equals(kind)) {
            path.moveTo(9.0f, 5.0f);
            path.lineTo(16.0f, 12.0f);
            path.lineTo(9.0f, 19.0f);
        } else if ("⌂".equals(kind)) {
            path.moveTo(3.5f, 11.0f);
            path.lineTo(12.0f, 3.5f);
            path.lineTo(20.5f, 11.0f);
            path.moveTo(6.0f, 9.5f);
            path.lineTo(6.0f, 20.0f);
            path.lineTo(18.0f, 20.0f);
            path.lineTo(18.0f, 9.5f);
            path.moveTo(10.0f, 20.0f);
            path.lineTo(10.0f, 14.0f);
            path.lineTo(14.0f, 14.0f);
            path.lineTo(14.0f, 20.0f);
        } else if ("▣".equals(kind)) {
            path.addRoundRect(new RectF(4.0f, 4.0f, 20.0f, 20.0f), 4.0f, 4.0f, Path.Direction.CW);
            path.moveTo(4.0f, 9.0f);
            path.lineTo(20.0f, 9.0f);
        } else if ("☰".equals(kind)) {
            path.moveTo(4.0f, 7.0f);
            path.lineTo(20.0f, 7.0f);
            path.moveTo(4.0f, 12.0f);
            path.lineTo(20.0f, 12.0f);
            path.moveTo(4.0f, 17.0f);
            path.lineTo(20.0f, 17.0f);
        } else if ("★".equals(kind)) {
            path.moveTo(12.0f, 3.5f);
            path.lineTo(14.7f, 9.2f);
            path.lineTo(21.0f, 10.1f);
            path.lineTo(16.4f, 14.6f);
            path.lineTo(17.5f, 20.8f);
            path.lineTo(12.0f, 17.8f);
            path.lineTo(6.5f, 20.8f);
            path.lineTo(7.6f, 14.6f);
            path.lineTo(3.0f, 10.1f);
            path.lineTo(9.3f, 9.2f);
            path.close();
        } else if ("⚙".equals(kind)) {
            path.addCircle(12.0f, 12.0f, 3.2f, Path.Direction.CW);
            path.addCircle(12.0f, 12.0f, 7.6f, Path.Direction.CW);
            path.moveTo(12.0f, 2.5f);
            path.lineTo(12.0f, 5.2f);
            path.moveTo(12.0f, 18.8f);
            path.lineTo(12.0f, 21.5f);
            path.moveTo(2.5f, 12.0f);
            path.lineTo(5.2f, 12.0f);
            path.moveTo(18.8f, 12.0f);
            path.lineTo(21.5f, 12.0f);
        } else {
            path.addCircle(12.0f, 12.0f, 7.0f, Path.Direction.CW);
        }
        return path;
    }

    @Override // android.graphics.drawable.Drawable
    public void draw(Canvas c) {
        Rect bounds = getBounds();
        float fWidth = bounds.width() / 24.0f;
        if (fWidth <= 0f) return;
        c.save();
        c.translate(bounds.left, bounds.top);
        c.scale(fWidth, fWidth);
        float strokeWidth = this.p.getStrokeWidth();
        float haloWidth = this.halo.getStrokeWidth();
        this.halo.setStrokeWidth(haloWidth / fWidth);
        c.drawPath(this.path, this.halo);
        this.halo.setStrokeWidth(haloWidth);
        this.p.setStrokeWidth(strokeWidth / fWidth);
        c.drawPath(this.path, this.p);
        this.p.setStrokeWidth(strokeWidth);
        c.restore();
    }

    @Override // android.graphics.drawable.Drawable
    public void setAlpha(int a) {
        this.p.setAlpha(a);
        this.halo.setAlpha(Math.min(a, 120));
    }

    @Override // android.graphics.drawable.Drawable
    public void setColorFilter(ColorFilter f) {
        this.p.setColorFilter(f);
    }
}
