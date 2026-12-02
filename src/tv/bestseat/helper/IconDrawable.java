package tv.bestseat.helper;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * Line icons drawn as vectors on a 100x100 grid, so they stay sharp at any size (the big page icon
 * and the small row icons). Tint through ImageView.setImageTintList. Top-level class: d8 fails on inner classes.
 */
final class IconDrawable extends Drawable {

    static final int REMOTE = 1;
    static final int APPS = 2;
    static final int SHIELD = 3;
    static final int SLIDERS = 4;
    static final int PLAY = 5;
    static final int REFRESH = 6;
    static final int BLOCK = 7;
    static final int INFO = 8;
    static final int BACKUP = 9;

    private final int kind;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF();
    private int color = Color.WHITE;

    IconDrawable(int kind) {
        this.kind = kind;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    public void setTintList(ColorStateList tint) {
        color = tint == null ? Color.WHITE : tint.getDefaultColor();
        invalidateSelf();
    }

    @Override
    public void draw(Canvas c) {
        android.graphics.Rect b = getBounds();
        c.save();
        c.translate(b.left, b.top);
        c.scale(b.width() / 100f, b.height() / 100f);
        paint.setColor(color);
        stroke();
        switch (kind) {
            case REMOTE:
                box.set(30, 8, 70, 92);
                c.drawRoundRect(box, 14, 14, paint);
                c.drawCircle(50, 30, 8, paint);
                fill();
                c.drawCircle(41, 60, 3.5f, paint);
                c.drawCircle(59, 60, 3.5f, paint);
                c.drawCircle(41, 76, 3.5f, paint);
                c.drawCircle(59, 76, 3.5f, paint);
                break;
            case APPS:
                fill();
                for (int i = 0; i < 4; i++) {
                    float x = i % 2 == 0 ? 14 : 54;
                    float y = i < 2 ? 14 : 54;
                    box.set(x, y, x + 32, y + 32);
                    c.drawRoundRect(box, 9, 9, paint);
                }
                break;
            case SHIELD:
                path.reset();
                path.moveTo(50, 8);
                path.lineTo(84, 20);
                path.lineTo(84, 48);
                path.cubicTo(84, 70, 68, 86, 50, 94);
                path.cubicTo(32, 86, 16, 70, 16, 48);
                path.lineTo(16, 20);
                path.close();
                c.drawPath(path, paint);
                path.reset();
                path.moveTo(35, 50);
                path.lineTo(46, 61);
                path.lineTo(66, 38);
                c.drawPath(path, paint);
                break;
            case SLIDERS:
                c.drawLine(14, 24, 86, 24, paint);
                c.drawLine(14, 50, 86, 50, paint);
                c.drawLine(14, 76, 86, 76, paint);
                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(34, 24, 11, paint);
                c.drawCircle(66, 50, 11, paint);
                c.drawCircle(42, 76, 11, paint);
                break;
            case PLAY:
                path.reset();
                path.moveTo(32, 18);
                path.lineTo(84, 50);
                path.lineTo(32, 82);
                path.close();
                paint.setStyle(Paint.Style.FILL_AND_STROKE);
                paint.setStrokeWidth(8);
                c.drawPath(path, paint);
                break;
            case REFRESH:
                box.set(20, 20, 80, 80);
                c.drawArc(box, 20, 290, false, paint);
                path.reset();
                path.moveTo(77, 33.4f);
                path.lineTo(75.1f, 20.1f);
                path.lineTo(63.5f, 33.9f);
                path.close();
                paint.setStyle(Paint.Style.FILL_AND_STROKE);
                c.drawPath(path, paint);
                break;
            case INFO:
                c.drawCircle(50, 50, 38, paint);
                c.drawLine(50, 46, 50, 70, paint);
                fill();
                c.drawCircle(50, 31, 4.5f, paint);
                break;
            case BACKUP:
                path.reset();
                path.moveTo(18, 62);
                path.lineTo(18, 82);
                path.lineTo(82, 82);
                path.lineTo(82, 62);
                c.drawPath(path, paint);
                c.drawLine(50, 14, 50, 62, paint);
                path.reset();
                path.moveTo(32, 46);
                path.lineTo(50, 64);
                path.lineTo(68, 46);
                c.drawPath(path, paint);
                break;
            default:
                c.drawCircle(50, 50, 36, paint);
                c.drawLine(25, 25, 75, 75, paint);
                break;
        }
        c.restore();
    }

    private void stroke() {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(7);
    }

    private void fill() {
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
