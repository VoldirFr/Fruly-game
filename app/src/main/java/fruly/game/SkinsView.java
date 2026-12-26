package fruly.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

@SuppressLint("ViewConstructor")
final class SkinsView extends FrameLayout {
    interface Listener {
        void onBackRequested();
    }

    private final SkinInventory.Carousel carousel;
    private final SkinPreviewView preview;
    private final TextView name;
    private final TextView position;

    SkinsView(Context context, PlayerProfile profile, Listener listener) {
        super(context);
        android.graphics.drawable.GradientDrawable card = new android.graphics.drawable.GradientDrawable();
        card.setColor(OrchardStyle.CREAM);
        card.setCornerRadius(dp(26));
        setBackground(card);
        setPadding(dp(6),0,dp(6),0);
        carousel = new SkinInventory.Carousel(profile.getOwnedSkins(), profile.getSelectedSkin());
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, dp(12), 0, dp(20));
        addView(page, new LayoutParams(-1, -1));

        FrameLayout header = new FrameLayout(context);
        TextView title = label(20);
        title.setText(R.string.skins_title);
        title.setPadding(dp(64), 0, dp(64), 0);
        header.addView(title, new LayoutParams(-1, -1));
        Button close = control("×", R.string.skin_close, OrchardStyle.PINE);
        close.setOnClickListener(v -> {
            if (profile.selectSkin(carousel.current())) listener.onBackRequested();
        });
        LayoutParams corner = new LayoutParams(dp(48), dp(48), Gravity.CENTER_VERTICAL | Gravity.END);
        corner.setMarginEnd(dp(12));
        header.addView(close, corner);
        page.addView(header, new LinearLayout.LayoutParams(-1, dp(60)));

        preview = new SkinPreviewView(context, carousel.current(), true);
        page.addView(preview, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout row = new LinearLayout(context);
        row.setPadding(dp(12), 0, dp(12), 0);
        row.setGravity(Gravity.CENTER);
        page.addView(row, new LinearLayout.LayoutParams(-1, -2));
        arrow(row, -1, "‹", R.string.skin_previous);
        name = label(18);
        name.setMaxLines(3);
        name.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        name.setPadding(dp(6), 0, dp(6), 0);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        arrow(row, 1, "›", R.string.skin_next);
        position = label(15);
        position.setTextColor(OrchardStyle.LEAF);
        position.setPadding(0, dp(6), 0, dp(10));
        page.addView(position);
        TextView hint = label(14);
        hint.setTypeface(Typeface.DEFAULT);
        hint.setPadding(dp(12),0,dp(12),0);
        hint.setText(R.string.skins_hint);
        page.addView(hint);
        showCurrent();
    }

    private void arrow(LinearLayout row, int direction, String glyph, int description) {
        if (carousel.size() == 1) return;
        Button button = control(glyph, description, OrchardStyle.LEAF);
        button.setOnClickListener(v -> {
            carousel.move(direction);
            showCurrent();
        });
        row.addView(button, new LinearLayout.LayoutParams(dp(54), dp(54)));
    }

    private void showCurrent() {
        SkinCatalog.Id skin = carousel.current();
        preview.setSkin(skin);
        name.setText(skin.displayName);
        position.setText(getResources().getString(R.string.skin_position,
                carousel.position(), carousel.size()));
    }

    private Button control(String glyph, int description, int color) {
        Button button = new Button(getContext());
        button.setContentDescription(getResources().getString(description));
        button.setText(glyph);
        button.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 34);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setPadding(0, 0, 0, 0);
        button.setBackground(OrchardStyle.button(color, dp(28)));
        return button;
    }

    private TextView label(int size) {
        TextView text = new TextView(getContext());
        text.setGravity(Gravity.CENTER);
        text.setTextColor(OrchardStyle.PINE);
        text.setTextSize(size);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        return text;
    }

    void onHostPause() { preview.onHostPause(); }
    void onHostResume() { preview.onHostResume(); }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
