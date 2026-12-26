package fruly.game;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.opengl.GLSurfaceView;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Shared vertical catalogue. Each row reserves four slots even when incomplete. */
@SuppressLint("ViewConstructor")
abstract class CatalogView extends LinearLayout {
    static final int COLUMNS = 4;
    private static final int INK = OrchardStyle.INK;
    private static final int GOLD = OrchardStyle.HONEY;
    private final TextView balance;
    private final LinearLayout rows;
    private final List<Product> products = new ArrayList<>();
    private final List<GLSurfaceView> previews = new ArrayList<>();
    private LinearLayout row;
    private Dialog popup;
    private GLSurfaceView largePreview;
    final PlayerProfile profile;

    abstract static class Product {
        final String name;
        final int label, description, price, color;
        private TextView badge;
        private View tile;

        Product(String name, int label, int description, int price, int color) {
            this.name = name;
            this.label = label;
            this.description = description;
            this.price = price;
            this.color = color;
        }

        abstract GLSurfaceView preview(Context context);
        int price() { return price; }
        String details(Context context) { return context.getString(description); }
        String action(Context context) {
            return context.getResources().getQuantityString(R.plurals.skin_buy_price_plural, price(), price());
        }
        int badgeLabel() { return R.string.skin_owned; }
        abstract boolean owned();
        abstract boolean purchase();
        String requirement() { return null; }
        int ownedLabel() { return R.string.skin_in_wardrobe; }
    }

    CatalogView(Context context, PlayerProfile profile, int title, int hint,
                int accent, Runnable back) {
        super(context);
        this.profile = profile;
        setOrientation(VERTICAL);
        setPadding(dp(12), dp(12), dp(12), 0);
        setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{OrchardStyle.CREAM, OrchardStyle.MINT}));

        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        addView(bar, MATCH_PARENT, WRAP_CONTENT);
        ImageButton arrow = new ImageButton(context);
        arrow.setImageResource(R.drawable.ic_back);
        arrow.setContentDescription(context.getString(R.string.back_home));
        arrow.setBackground(box(Color.WHITE, 16));
        arrow.setElevation(dp(2));
        arrow.setOnClickListener(v -> back.run());
        bar.addView(arrow, dp(48), dp(48));
        TextView heading = label(context.getString(title), 25, accent);
        bar.addView(heading, new LayoutParams(0, WRAP_CONTENT, 1));
        bar.addView(new View(context), dp(48), 1);

        balance = label("", 16, GOLD);
        balance.setBackground(box(0xffffebaf, 24));
        balance.setPadding(dp(14),dp(6),dp(14),dp(6));
        balance.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_coin, 0, 0, 0);
        balance.setCompoundDrawablePadding(dp(6));
        LayoutParams pill = new LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        pill.gravity = Gravity.CENTER_HORIZONTAL;
        pill.topMargin = dp(8);
        addView(balance, pill);

        ScrollView scroll = new ScrollView(context);
        addView(scroll, new LayoutParams(MATCH_PARENT, 0, 1));
        rows = new LinearLayout(context);
        rows.setOrientation(VERTICAL);
        rows.setPadding(0, dp(12), 0, dp(24));
        scroll.addView(rows, MATCH_PARENT, WRAP_CONTENT);
        TextView help = label(context.getString(hint), 15, INK);
        help.setTypeface(Typeface.DEFAULT);
        help.setPadding(dp(6), dp(4), dp(6), dp(16));
        rows.addView(help, MATCH_PARENT, WRAP_CONTENT);
    }

    final void addProduct(Product item) {
        if (products.size() % COLUMNS == 0) {
            row = new LinearLayout(getContext());
            row.setWeightSum(COLUMNS);
            row.setBaselineAligned(false);
            rows.addView(row, MATCH_PARENT, WRAP_CONTENT);
        }
        products.add(item);
        LinearLayout tile = new LinearLayout(getContext());
        item.tile = tile;
        tile.setOrientation(VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setPadding(dp(4), dp(7), dp(4), dp(6));
        tile.setBackground(box(Color.WHITE, 14));
        tile.setElevation(dp(2));
        tile.setFocusable(true);
        tile.setOnClickListener(v -> showDetails(item));
        LayoutParams slot = new LayoutParams(0, MATCH_PARENT, 1);
        slot.setMargins(dp(3), dp(5), dp(3), dp(6));
        row.addView(tile, slot);

        GLSurfaceView preview = item.preview(getContext());
        previews.add(preview);
        preview.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        tile.addView(preview, MATCH_PARENT, dp(58));
        TextView shortName = label(getContext().getString(item.label), 13, item.color);
        shortName.setMinHeight(dp(30));
        tile.addView(shortName, new LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1));
        item.badge = label("", 12, GOLD);
        item.badge.setGravity(Gravity.CENTER);
        item.badge.setCompoundDrawablePadding(dp(2));
        item.badge.setMinHeight(dp(22));
        tile.addView(item.badge, WRAP_CONTENT, WRAP_CONTENT);
        refresh();
    }

    private String coins(int amount) {
        return getResources().getQuantityString(R.plurals.menu_coins_plural, amount, amount);
    }

    final void refresh() {
        balance.setText(coins(profile.getCoins()));
        for (Product item : products) {
            boolean owned = item.owned();
            String requirement = item.requirement();
            String value = owned ? getContext().getString(item.badgeLabel())
                    : Integer.toString(item.price());
            item.badge.setText(value);
            item.badge.setTextColor(owned ? 0xff226949 : GOLD);
            item.badge.setCompoundDrawablesWithIntrinsicBounds(owned ? 0 :
                    requirement == null ? R.drawable.ic_coin : R.drawable.ic_lock, 0, 0, 0);
            item.tile.setContentDescription(item.name + ", " + (owned ? value : coins(item.price()))
                    + (owned || requirement == null ? "" : ", " + requirement));
        }
    }

    private void showDetails(Product item) {
        if (popup != null || !isAttachedToWindow()) return;
        Dialog dialog = new Dialog(getContext());
        popup = dialog;
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll = new ScrollView(getContext());
        scroll.setBackground(box(Color.WHITE, 24));
        scroll.setClipToOutline(true);
        LinearLayout panel = new LinearLayout(getContext());
        panel.setOrientation(VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(18), dp(18), dp(18), dp(12));
        scroll.addView(panel, MATCH_PARENT, WRAP_CONTENT);
        panel.addView(label(item.name, 21, item.color), MATCH_PARENT, WRAP_CONTENT);
        largePreview = item.preview(getContext());
        panel.addView(largePreview, MATCH_PARENT, dp(132));
        TextView description = label(item.details(getContext()), 16, INK);
        description.setTypeface(Typeface.DEFAULT);
        description.setPadding(0,dp(8),0,dp(8));
        panel.addView(description, MATCH_PARENT, WRAP_CONTENT);

        boolean owned = item.owned();
        String requirement = item.requirement();
        int missing = item.price() - profile.getCoins();
        String status = owned ? getContext().getString(item.ownedLabel()) : requirement;
        if (!owned && requirement == null && missing > 0) {
            status = getResources().getQuantityString(R.plurals.coins_missing, missing, missing);
        }
        if (status != null) panel.addView(label(status, 15, INK), MATCH_PARENT, WRAP_CONTENT);
        String action = owned ? getContext().getString(item.badgeLabel())
                : item.action(getContext());
        boolean available = !owned && requirement == null && missing <= 0;
        Button buy = button(action, available ? item.color : 0xff766c63, Color.WHITE);
        buy.setEnabled(available);
        buy.setOnClickListener(v -> {
            buy.setEnabled(false);
            if (item.purchase()) {
                refresh();
                dialog.dismiss();
            } else {
                buy.setEnabled(true);
            }
        });
        panel.addView(buy);
        Button cancel = button(getContext().getString(R.string.back), OrchardStyle.MINT, INK);
        cancel.setOnClickListener(v -> dialog.dismiss());
        panel.addView(cancel);
        dialog.setContentView(scroll);
        dialog.setCanceledOnTouchOutside(true);
        dialog.setOnDismissListener(ignored -> {
            popup = null;
            largePreview = null;
            if (isAttachedToWindow()) {
                for (GLSurfaceView preview : previews) {
                    preview.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
                }
                item.tile.requestFocus();
            }
        });
        for (GLSurfaceView preview : previews) preview.setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(.53f);
        window.setWindowAnimations(android.R.style.Animation_Dialog);
        window.setLayout(Math.min(dp(370), getWidth() - dp(32)), WRAP_CONTENT);
        dialog.show();
    }

    @Override protected void onDetachedFromWindow() {
        if (popup != null) popup.dismiss();
        super.onDetachedFromWindow();
    }

    final void onHostPause() {
        for (GLSurfaceView v : previews) v.onPause();
        if (largePreview != null) largePreview.onPause();
    }

    final void onHostResume() {
        for (GLSurfaceView v : previews) v.onResume();
        if (largePreview != null) largePreview.onResume();
        refresh();
    }

    private TextView label(String text, int sp, int color) {
        TextView v = new TextView(getContext());
        v.setText(text);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private Button button(String text, int background, int foreground) {
        Button b = new Button(getContext());
        b.setAllCaps(false);
        b.setText(text);
        b.setTextColor(foreground);
        b.setTextSize(16);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(foreground == Color.WHITE ? OrchardStyle.button(background,dp(20)) : box(background,20));
        b.setMinHeight(dp(50));
        b.setPadding(dp(4),dp(8),dp(4),dp(8));
        LayoutParams lp = new LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    private GradientDrawable box(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        if(color==Color.WHITE) shape.setStroke(dp(1),0xffD3E5D4);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
