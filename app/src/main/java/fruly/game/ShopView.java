package fruly.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.EnumMap;
import java.util.Map;

@SuppressLint("ViewConstructor")
final class ShopView extends FrameLayout {
    interface Listener {
        boolean onPurchaseRequested(SkinCatalog.Id skin);
        void onBackRequested();
    }

    private final PlayerProfile playerProfile;
    private final TextView coinsView;
    private final Map<SkinCatalog.Id, TextView> statusViews = new EnumMap<>(SkinCatalog.Id.class);
    private final Map<SkinCatalog.Id, Button> actionButtons = new EnumMap<>(SkinCatalog.Id.class);

    ShopView(Context context, PlayerProfile playerProfile, Listener listener) {
        super(context);
        this.playerProfile = playerProfile;
        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFFFF7E8, 0xFFF1D5AE}
        ));
        addView(scrollView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int padding = dp(24);
        content.setPadding(padding, padding, padding, padding);
        scrollView.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        addText(content, getContext().getString(R.string.shop_title),
                32f, Color.rgb(184, 126, 20), true);
        coinsView = addText(content, "", 18f, Color.rgb(184, 126, 20), true);
        addText(content, getContext().getString(R.string.shop_skins_hint),
                16f, Color.rgb(120, 78, 48), false);
        addProductCard(content, SkinCatalog.Id.KIWI,
                getContext().getString(R.string.skin_kiwi_description), listener);
        addProductCard(content, SkinCatalog.Id.DRAGON_FRUIT,
                getContext().getString(R.string.skin_dragon_description), listener);
        addButton(content, R.string.back, Color.rgb(120, 78, 48),
                view -> listener.onBackRequested());
        refresh();
    }

    void refresh() {
        int coins = playerProfile.getCoins();
        int bestSteps = playerProfile.getBestSteps();
        coinsView.setText(getResources().getQuantityString(
                R.plurals.menu_coins_plural,
                coins,
                coins
        ));
        for (Map.Entry<SkinCatalog.Id, Button> entry : actionButtons.entrySet()) {
            SkinCatalog.Id skin = entry.getKey();
            TextView statusView = statusViews.get(skin);
            Button actionButton = entry.getValue();
            boolean owned = playerProfile.isSkinOwned(skin);
            boolean challengeLocked = skin == SkinCatalog.Id.DRAGON_FRUIT
                    && !SkinCatalog.isDragonChallengeMet(bestSteps);
            if (owned) {
                statusView.setText(R.string.skin_owned_status);
                actionButton.setText(R.string.skin_owned);
                setActionEnabled(actionButton, false, skin);
            } else if (challengeLocked) {
                statusView.setText(getResources().getQuantityString(
                        R.plurals.skin_dragon_progress_plural,
                        bestSteps,
                        bestSteps,
                        SkinCatalog.DRAGON_FRUIT_REQUIRED_STEPS
                ));
                actionButton.setText(R.string.skin_locked);
                setActionEnabled(actionButton, false, skin);
            } else {
                if (skin == SkinCatalog.Id.DRAGON_FRUIT) {
                    statusView.setText(getResources().getQuantityString(
                            R.plurals.skin_dragon_ready_plural,
                            skin.cost,
                            skin.cost
                    ));
                } else {
                    statusView.setText(getResources().getQuantityString(
                            R.plurals.skin_price_plural,
                            skin.cost,
                            skin.cost
                    ));
                }
                actionButton.setText(getResources().getQuantityString(
                        R.plurals.skin_buy_price_plural,
                        skin.cost,
                        skin.cost
                ));
                setActionEnabled(actionButton, true, skin);
            }
        }
    }

    private void addProductCard(
            LinearLayout content,
            SkinCatalog.Id skin,
            String description,
            Listener listener
    ) {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(roundRect(Color.WHITE, colorFor(skin), 2));
        card.setContentDescription(skin.displayName);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, dp(10), 0, dp(12));
        content.addView(card, cardParams);
        addText(card, skin.displayName, 22f, colorFor(skin), true);
        addText(card, description, 16f, Color.rgb(120, 78, 48), false);
        TextView statusView = addText(card, "", 17f, Color.rgb(184, 126, 20), true);
        Button actionButton = addButton(card, R.string.skin_buy, colorFor(skin), view -> {
            if (listener.onPurchaseRequested(skin)) {
                refresh();
            }
        });
        statusViews.put(skin, statusView);
        actionButtons.put(skin, actionButton);
    }

    private void setActionEnabled(Button button, boolean enabled, SkinCatalog.Id skin) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
        int color = enabled ? colorFor(skin) : Color.rgb(145, 145, 145);
        button.setBackground(roundRect(color, color, 0));
    }

    private int colorFor(SkinCatalog.Id skin) {
        return skin == SkinCatalog.Id.DRAGON_FRUIT
                ? Color.rgb(190, 35, 125)
                : Color.rgb(105, 145, 55);
    }

    private TextView addText(
            LinearLayout layout,
            CharSequence text,
            float size,
            int color,
            boolean bold
    ) {
        TextView textView = new TextView(getContext());
        textView.setText(text);
        textView.setTextColor(color);
        textView.setTextSize(size);
        textView.setGravity(Gravity.CENTER);
        if (bold) {
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dp(5), 0, dp(5));
        layout.addView(textView, params);
        return textView;
    }

    private Button addButton(
            LinearLayout layout,
            int textResource,
            int color,
            OnClickListener listener
    ) {
        Button button = new Button(getContext());
        button.setText(textResource);
        button.setTextColor(Color.WHITE);
        button.setTextSize(18f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setAllCaps(false);
        button.setBackground(roundRect(color, color, 0));
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52)
        );
        params.setMargins(dp(8), dp(8), dp(8), dp(8));
        layout.addView(button, params);
        return button;
    }

    private GradientDrawable roundRect(int fillColor, int strokeColor, int strokeWidth) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fillColor);
        background.setCornerRadius(dp(16));
        if (strokeWidth > 0) {
            background.setStroke(dp(strokeWidth), strokeColor);
        }
        return background;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
