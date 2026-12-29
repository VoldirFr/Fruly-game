package fruly.game;

import android.graphics.drawable.GradientDrawable;

/** Shared menu, wardrobe and on-track palette. */
final class OrchardStyle {
    static final int CREAM = 0xffFFFAED;
    static final int MINT = 0xffDDEEDB;
    static final int PINE = 0xff134939;
    static final int LEAF = 0xff217250;
    static final int BERRY = 0xffC53451;
    static final int HONEY = 0xff925012;
    static final int INK = 0xff203F37;

    private OrchardStyle() {}

    static GradientDrawable button(int color, int radius) {
        int base = android.graphics.Color.rgb(
                android.graphics.Color.red(color)*4/5,
                android.graphics.Color.green(color)*4/5,
                android.graphics.Color.blue(color)*4/5);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{color,color,base});
        bg.setCornerRadius(radius);
        bg.setStroke(2,0x33FFFFFF);
        return bg;
    }
}
