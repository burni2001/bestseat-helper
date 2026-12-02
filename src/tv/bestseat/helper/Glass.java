package tv.bestseat.helper;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;

/**
 * Glass look of Best Seat (light edge and soft sheen on a translucent surface), without the blurred
 * backdrop. Ported from the launcher's Glass; "opacity" comes from Best Seat's "Glass opacity" setting.
 */
final class Glass {

    static final int OPACITY_DEFAULT = 40;
    /** Set by Ui.apply from Best Seat's settings. */
    static int opacity = OPACITY_DEFAULT;

    private static final Paint SHEEN = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint RIM = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint GLOW = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        RIM.setStyle(Paint.Style.STROKE);
        GLOW.setStyle(Paint.Style.STROKE);
        SHEEN.setDither(true);
        RIM.setDither(true);
        GLOW.setDither(true);
    }

    private Glass() {}

    /** Alpha of a glass surface after the opacity setting; opaque colours stay. */
    static int alpha(int a) {
        if (!Ui.glass || a >= 255) return a;
        int v = Math.max(0, Math.min(100, opacity));
        float f = v <= OPACITY_DEFAULT ? 0.6f + 0.4f * v / OPACITY_DEFAULT
                : 1f + 1.5f * (v - OPACITY_DEFAULT) / (100f - OPACITY_DEFAULT);
        return Math.max(1, Math.min(Ui.light ? 245 : 212, Math.round(a * f)));
    }

    static int color(int c) {
        return Color.argb(alpha(Color.alpha(c)), Color.red(c), Color.green(c), Color.blue(c));
    }

    static void draw(Canvas c, RectF r, float radius, float density, float strength) {
        if (r.width() <= 0 || r.height() <= 0) return;
        Path shape = new Path();
        shape.addRoundRect(r, radius, radius, Path.Direction.CW);
        boolean light = Ui.light;
        float s = Math.max(0f, Math.min(1f, strength)) * 0.7f;
        c.save();
        c.clipPath(shape);
        int sheenTop = Color.argb(Math.round((light ? 70 : 38) * s), 255, 255, 255);
        SHEEN.setShader(new LinearGradient(0, r.top, 0, r.top + r.height() * 0.45f,
                sheenTop, Color.TRANSPARENT, Shader.TileMode.CLAMP));
        c.drawRect(r, SHEEN);
        float cx = r.centerX(), cy = r.centerY();
        int n = 8;
        float maxW = 14f;
        float total = light ? 0.417f : 0.327f;
        float each = 1f - (float) Math.pow(1f - total, 1f / n);
        for (int i = 0; i < n; i++) {
            GLOW.setStrokeWidth(maxW * (n - i) / n * density);
            GLOW.setShader(lightSweep(cx, cy, Math.round(each * 255f * s)));
            c.drawPath(shape, GLOW);
        }
        RIM.setStrokeWidth(Math.max(1f, 1.3f * density) * 2f);
        RIM.setShader(lightSweep(cx, cy, Math.round((light ? 230 : 215) * s)));
        c.drawPath(shape, RIM);
        c.restore();
    }

    private static SweepGradient lightSweep(float cx, float cy, int alpha) {
        int lo = Color.argb(Math.round(alpha * 0.05f), 255, 255, 255);
        int bottom = Color.argb(Math.round(alpha * 0.45f), 255, 255, 255);
        int top = Color.argb(alpha, 255, 255, 255);
        return new SweepGradient(cx, cy,
                new int[] {lo, lo, bottom, bottom, lo, lo, top, top, lo, lo},
                new float[] {0f, 0.07f, 0.16f, 0.34f, 0.43f, 0.57f, 0.66f, 0.84f, 0.93f, 1f});
    }
}
