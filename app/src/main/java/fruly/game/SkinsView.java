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
import android.widget.Toast;

import java.util.EnumMap;
import java.util.Map;

@SuppressLint("ViewConstructor")
final class SkinsView extends FrameLayout {
    interface Listener {
        void onBackRequested();
    }

    private final PlayerProfile playerProfile;
    private final SkinPreviewView previewView;
    private final TextView selectedView;
    private final Map<SkinCatalog.Id, LinearLayout> cards = new EnumMap<>(SkinCatalog.Id.class);
    private final Map<SkinCatalog.Id, TextView> statusViews = new EnumMap<>(SkinCatalog.Id.class);
    private final Map<SkinCatalog.Id, Button> actionButtons = new EnumMap<>(SkinCatalog.Id.class);

    SkinsView(Context context, PlayerProfile playerProfile, Listener listener) {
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
        addText(content, getContext().getString(R.string.skins_title),
                32f, Color.rgb(105, 90, 160), true);
        addText(content, getContext().getString(R.string.skins_hint),
                16f, Color.rgb(120, 78, 48), false);
        previewView = new SkinPreviewView(context, playerProfile.getSelectedSkin());
        content.addView(previewView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(220)
        ));
        selectedView = addText(content, "", 20f, Color.rgb(105, 90, 160), true);
        for (SkinCatalog.Id skin : SkinCatalog.Id.values()) {
            addSkinCard(content, skin);
        }
        addButton(content, R.string.back, Color.rgb(120, 78, 48),
                view -> listener.onBackRequested());
        refresh();
    }

    void onHostPause() {
        previewView.onHostPause();
    }

    void onHostResume() {
        refresh();
        previewView.onHostResume();
    }

    void refresh() {
        SkinCatalog.Id selected = playerProfile.getSelectedSkin();
        selectedView.setText(getContext().getString(R.string.menu_selected_skin,
                selected.displayName));
        previewView.setSkin(selected);
        previewView.setContentDescription(selected.displayName);
        for (SkinCatalog.Id skin : SkinCatalog.Id.values()) {
            LinearLayout card = cards.get(skin);
            TextView statusView = statusViews.get(skin);
            Button actionButton = actionButtons.get(skin);
            boolean owned = playerProfile.isSkinOwned(skin);
            boolean isSelected = selected == skin;
            card.setBackground(roundRect(
                    Color.WHITE,
                    isSelected ? colorFor(skin) : Color.rgb(218, 190, 155),
                    isSelected ? 3 : 1
            ));
            card.setElevation(dp(isSelected ? 5 : 2));
            if (!owned) {
                statusView.setText(unlockHint(skin));
                actionButton.setText(R.string.skin_not_owned);
                setActionEnabled(actionButton, false, skin);
            } else if (isSelected) {
                statusView.setText(R.string.skin_current);
                actionButton.setText(R.string.skin_selected);
                setActionEnabled(actionButton, false, skin);
            } else {
                statusView.setText(R.string.skin_owned_status);
                actionButton.setText(R.string.skin_select);
                setActionEnabled(actionButton, true, skin);
            }
        }
    }

    private void addSkinCard(LinearLayout content, SkinCatalog.Id skin) {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setContentDescription(skin.displayName);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, dp(8), 0, dp(10));
        content.addView(card, cardParams);
        addText(card, skin.displayName, 20f, colorFor(skin), true);
        TextView statusView = addText(card, "", 15f, Color.rgb(120, 78, 48), false);
        Button actionButton = addButton(card, R.string.skin_select, colorFor(skin), view -> {
            if (playerProfile.selectSkin(skin)) {
                previewView.setSkin(skin);
                refresh();
                Toast.makeText(
                        getContext(),
                        getContext().getString(R.string.skin_selected_toast, skin.displayName),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
        cards.put(skin, card);
        statusViews.put(skin, statusView);
        actionButtons.put(skin, actionButton);
    }

    private int unlockHint(SkinCatalog.Id skin) {
        switch (skin) {
            case KIWI:
                return R.string.skin_kiwi_unlock_hint;
            case PASSION_FRUIT:
                return R.string.skin_passion_unlock_hint;
            case DRAGON_FRUIT:
                return R.string.skin_dragon_unlock_hint;
            case STRAWBERRY:
            default:
                return R.string.skin_owned_status;
        }
    }

    private void setActionEnabled(Button button, boolean enabled, SkinCatalog.Id skin) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
        int color = enabled ? colorFor(skin) : Color.rgb(145, 145, 145);
        button.setBackground(roundRect(color, color, 0));
    }

    private int colorFor(SkinCatalog.Id skin) {
        switch (skin) {
            case MANGO: return Color.rgb(176, 75, 4);
            case BANANA: return Color.rgb(146, 97, 27);
            case KIWI:
                return Color.rgb(105, 145, 55);
            case PASSION_FRUIT:
                return Color.rgb(184, 126, 20);
            case DRAGON_FRUIT:
                return Color.rgb(190, 35, 125);
            case STRAWBERRY:
            default:
                return Color.rgb(201, 45, 73);
        }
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
