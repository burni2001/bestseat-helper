package tv.bestseat.helper;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;

/** Translucent panel with the glass edge and sheen. Top-level class: d8 fails on inner classes. */
final class GlassPanel extends GradientDrawable {
    private final float density;
    private final RectF box = new RectF();

    GlassPanel(float density) {
        this.density = density;
    }

    /** Every tint follows Best Seat's "Glass opacity". */
    @Override
    public void setColor(int argb) {
        super.setColor(Glass.color(argb));
    }

    @Override
    public void draw(Canvas canvas) {
        box.set(getBounds());
        float radius = Math.min(getCornerRadius(), Math.min(box.width(), box.height()) / 2f);
        super.draw(canvas);
        Glass.draw(canvas, box, radius, density, 1f);
    }
}
