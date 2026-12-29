package app.kyvi;

import android.graphics.drawable.GradientDrawable;

class Ui {
    static final int BG = 0xFF0F0A24;
    static final int CARD = 0xFF1C1640;

    static GradientDrawable round(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }
}
