package fruly.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

@SuppressLint("ViewConstructor")
final class LaboratoryView extends FrameLayout {
    interface Listener {
        void onPurchaseRequested();
        void onBackRequested();
    }

    private final PlayerProfile playerProfile;
    private final LaboratoryState state = new LaboratoryState();
    private final LaboratoryItemView itemView;
    private final LinearLayout itemCard;
    private final LinearLayout detailPanel;
    private final TextView coinsView;
    private final TextView statusView;
    private final Button actionButton;

    LaboratoryView(Context context, PlayerProfile playerProfile, Listener listener) {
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

        addText(content, getContext().getString(R.string.laboratory_title),
                32f, Color.rgb(45, 139, 150), true);
        coinsView = addText(content, "", 17f, Color.rgb(184, 126, 20), true);
        addText(content, getContext().getString(R.string.laboratory_hint),
                16f, Color.rgb(120, 78, 48), false);

        LinearLayout itemList = new LinearLayout(context);
        itemList.setOrientation(LinearLayout.VERTICAL);
        content.addView(itemList, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        itemCard = new LinearLayout(context);
        itemCard.setOrientation(LinearLayout.VERTICAL);
        itemCard.setGravity(Gravity.CENTER_HORIZONTAL);
        itemCard.setPadding(dp(12), dp(12), dp(12), dp(12));
        itemCard.setClickable(true);
        itemCard.setFocusable(true);
        itemCard.setContentDescription(getContext().getString(R.string.matcha_name));
        itemCard.setOnClickListener(view -> toggleItem());
        itemList.addView(itemCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        itemView = new LaboratoryItemView(context);
        itemCard.addView(itemView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(190)
        ));
        addText(itemCard, getContext().getString(R.string.matcha_name),
                22f, Color.rgb(62, 145, 85), true);
        addText(itemCard, getContext().getString(R.string.matcha_description),
                16f, Color.rgb(120, 78, 48), false);

        detailPanel = new LinearLayout(context);
        detailPanel.setOrientation(LinearLayout.VERTICAL);
        detailPanel.setGravity(Gravity.CENTER_HORIZONTAL);
        detailPanel.setPadding(dp(18), dp(14), dp(18), dp(14));
        detailPanel.setBackground(roundRect(0xFFFFFCF5, Color.rgb(62, 145, 85), 2));
        detailPanel.setElevation(dp(4));
        detailPanel.setVisibility(GONE);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        detailParams.setMargins(0, dp(18), 0, dp(8));
        content.addView(detailPanel, detailParams);

        addText(detailPanel, getContext().getString(R.string.matcha_name),
                24f, Color.rgb(62, 145, 85), true);
        addText(detailPanel, getContext().getString(R.string.matcha_description),
                18f, Color.rgb(120, 78, 48), false);
        statusView = addText(detailPanel, "", 18f, Color.rgb(184, 126, 20), true);
        actionButton = addButton(detailPanel, R.string.matcha_buy,
                Color.rgb(62, 145, 85), view -> listener.onPurchaseRequested());
        addButton(detailPanel, R.string.back,
                Color.rgb(120, 78, 48), view -> listener.onBackRequested());

        updateSelection();
        refresh();
    }

    void onHostPause() {
        itemView.onHostPause();
    }

    void onHostResume() {
        itemView.onHostResume();
    }

    void refresh() {
        int coins = playerProfile.getCoins();
        boolean owned = playerProfile.isMatchaOwned();
        coinsView.setText(getResources().getQuantityString(
                R.plurals.menu_coins_plural,
                coins,
                coins
        ));
        if (owned) {
            statusView.setText(R.string.matcha_unlocked);
            statusView.setTextColor(Color.rgb(62, 145, 85));
            actionButton.setText(R.string.matcha_improve);
            actionButton.setEnabled(false);
            actionButton.setAlpha(0.45f);
            actionButton.setBackground(roundRect(
                    Color.rgb(145, 145, 145),
                    Color.rgb(145, 145, 145),
                    0
            ));
        } else {
            statusView.setText(getResources().getQuantityString(
                    R.plurals.matcha_price_plural,
                    MatchaProduct.COST,
                    MatchaProduct.COST
            ));
            statusView.setTextColor(Color.rgb(184, 126, 20));
            actionButton.setText(R.string.matcha_buy);
            actionButton.setEnabled(true);
            actionButton.setAlpha(1f);
            actionButton.setBackground(roundRect(
                    Color.rgb(62, 145, 85),
                    Color.rgb(62, 145, 85),
                    0
            ));
        }
    }

    private void toggleItem() {
        state.toggleItem();
        updateSelection();
    }

    private void updateSelection() {
        boolean selected = state.isItemSelected();
        itemCard.setSelected(selected);
        itemCard.setBackground(roundRect(
                Color.WHITE,
                selected ? Color.rgb(62, 145, 85) : Color.rgb(218, 190, 155),
                selected ? 3 : 1
        ));
        itemCard.setElevation(dp(selected ? 5 : 2));
        detailPanel.setVisibility(selected ? VISIBLE : GONE);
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
        textView.setTextSize(size);
        textView.setTextColor(color);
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
        params.setMargins(dp(8), dp(7), dp(8), dp(7));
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
