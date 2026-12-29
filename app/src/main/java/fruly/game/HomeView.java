package fruly.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;

@SuppressLint("ViewConstructor")
final class HomeView extends ScrollView {
    interface Listener {
        void onPlay();

        void onSkins();

        void onShop();

        void onBuyFruit();

        void onLaboratory();

        void onSettings();
    }

    private final PlayerProfile playerProfile;
    private final TextView pseudoView;
    private final TextView coinsView;
    private final TextView skinView;
    private final TextView recordView;

    HomeView(Context context, PlayerProfile playerProfile, Listener listener) {
        super(context);
        this.playerProfile = playerProfile;
        setFillViewport(true);
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{OrchardStyle.CREAM, 0xeffff7e8, 0x55fff7e8, 0x00fff7e8, 0xeedbeedc}
        );
        setBackground(background);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(12), dp(12), dp(12), dp(12));
        addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout topBar = new LinearLayout(context);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        pseudoView = new TextView(context);
        pseudoView.setTextColor(OrchardStyle.INK);
        pseudoView.setTextSize(16f);
        pseudoView.setTypeface(Typeface.DEFAULT_BOLD);
        pseudoView.setMaxLines(1);
        pseudoView.setEllipsize(TextUtils.TruncateAt.END);
        topBar.addView(pseudoView, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));

        coinsView = new TextView(context);
        coinsView.setTextColor(OrchardStyle.HONEY);
        coinsView.setTextSize(21f);
        coinsView.setBackground(OrchardStyle.button(0xffffe39b,dp(22)));
        coinsView.setPadding(dp(10),dp(5),dp(12),dp(5));
        coinsView.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.Drawable coin = context.getDrawable(R.drawable.ic_coin);
        coin.setBounds(0,0,dp(26),dp(26));
        coinsView.setCompoundDrawablesRelative(coin,null,null,null);
        coinsView.setCompoundDrawablePadding(dp(5));
        coinsView.setTypeface(Typeface.DEFAULT_BOLD);
        coinsView.setMaxLines(1);
        LinearLayout.LayoutParams coinsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        coinsParams.setMargins(dp(8), 0, dp(8), 0);
        topBar.addView(coinsView, coinsParams);

        ImageButton settingsButton = new ImageButton(context);
        settingsButton.setImageResource(R.drawable.ic_settings);
        settingsButton.setBackgroundColor(Color.TRANSPARENT);
        settingsButton.setContentDescription(getContext().getText(R.string.menu_settings));
        settingsButton.setPadding(dp(10), dp(10), dp(10), dp(10));
        settingsButton.setOnClickListener(view -> listener.onSettings());
        topBar.addView(settingsButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        content.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        Space topSpace = new Space(context);
        content.addView(topSpace, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(8)
        ));

        TextView logoView = new TextView(context);
        logoView.setText(R.string.menu_logo);
        logoView.setTextColor(OrchardStyle.BERRY);
        logoView.setTextSize(27f);
        logoView.setTypeface(Typeface.DEFAULT_BOLD);
        logoView.setGravity(Gravity.CENTER);
        content.addView(logoView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView subtitleView = new TextView(context);
        subtitleView.setText(R.string.menu_subtitle);
        subtitleView.setTextColor(OrchardStyle.INK);
        subtitleView.setTextSize(16f);
        subtitleView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        subtitleParams.setMargins(0, dp(8), 0, dp(8));
        content.addView(subtitleView, subtitleParams);

        skinView = new TextView(context);
        skinView.setTextColor(OrchardStyle.LEAF);
        skinView.setTextSize(16f);
        skinView.setTypeface(Typeface.DEFAULT_BOLD);
        skinView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams skinViewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        skinViewParams.setMargins(0, 0, 0, dp(12));
        content.addView(skinView, skinViewParams);

        Button buyFruit = addButton(content, R.string.menu_buy_fruit,
                OrchardStyle.PINE, v -> listener.onBuyFruit());
        buyFruit.setTextSize(16f);
        buyFruit.setContentDescription(context.getString(R.string.buy_fruit_accessibility));
        LinearLayout.LayoutParams fruitParams = (LinearLayout.LayoutParams) buyFruit.getLayoutParams();
        fruitParams.height = dp(48);
        fruitParams.setMargins(dp(12), 0, dp(12), dp(4));
        buyFruit.setLayoutParams(fruitParams);

        // The player stands at about 60% of the viewport. Keep this strip free.
        content.addView(new Space(context), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(115), 1f));

        LinearLayout playRow = new LinearLayout(context);
        playRow.setOrientation(LinearLayout.HORIZONTAL);
        playRow.setGravity(Gravity.CENTER_VERTICAL);
        Button playButton = addButton(playRow, R.string.menu_play,
                OrchardStyle.BERRY, view -> listener.onPlay());
        LinearLayout.LayoutParams playParams =
                (LinearLayout.LayoutParams) playButton.getLayoutParams();
        playParams.width = 0;
        playParams.weight = 1f;
        playParams.setMargins(dp(12), dp(8), dp(4), dp(8));
        playButton.setLayoutParams(playParams);
        ImageButton skinsButton = new ImageButton(context);
        skinsButton.setImageResource(R.drawable.ic_skins);
        skinsButton.setContentDescription(getContext().getText(R.string.menu_skins));
        skinsButton.setPadding(dp(14), dp(14), dp(14), dp(14));
        skinsButton.setBackground(OrchardStyle.button(OrchardStyle.LEAF, dp(22)));
        skinsButton.setOnClickListener(view -> listener.onSkins());
        LinearLayout.LayoutParams skinsParams = new LinearLayout.LayoutParams(dp(56), dp(56));
        skinsParams.setMargins(dp(4), dp(8), dp(12), dp(8));
        playRow.addView(skinsButton, skinsParams);
        content.addView(playRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout stores = new LinearLayout(context);
        stores.setBaselineAligned(false);
        content.addView(stores, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        Button shop = addButton(stores, R.string.menu_shop, OrchardStyle.HONEY, v -> listener.onShop());
        Button lab = addButton(stores, R.string.menu_laboratory, OrchardStyle.LEAF, v -> listener.onLaboratory());
        for (Button store : new Button[]{shop, lab}) {
            store.setTextSize(16f);
            store.setMinHeight(dp(52));
            store.setPadding(dp(2), 0, dp(2), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(store == shop ? 12 : 4), dp(4), dp(store == lab ? 12 : 4), dp(8));
            store.setLayoutParams(lp);
        }
        recordView = new TextView(context);
        recordView.setTextColor(OrchardStyle.PINE);
        GradientDrawable recordChip = new GradientDrawable();
        recordChip.setColor(OrchardStyle.MINT);
        recordChip.setCornerRadius(dp(18));
        recordView.setBackground(recordChip);
        recordView.setPadding(dp(6),dp(5),dp(6),dp(5));
        recordView.setTextSize(14f);
        recordView.setGravity(Gravity.CENTER);
        content.addView(recordView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        refresh();
    }

    void refresh() {
        int coins = playerProfile.getCoins();
        int bestSteps = playerProfile.getBestSteps();
        pseudoView.setText(getContext().getString(R.string.menu_pseudo, playerProfile.getPseudo()));
        skinView.setText(getContext().getString(R.string.menu_selected_skin,
                playerProfile.getSelectedSkin().displayName));
        coinsView.setText(java.text.NumberFormat.getIntegerInstance(java.util.Locale.FRANCE).format(coins));
        coinsView.setContentDescription(getResources().getQuantityString(
                R.plurals.menu_coins_plural,
                coins,
                coins
        ));
        recordView.setText(getResources().getQuantityString(
                R.plurals.menu_record_plural,
                bestSteps,
                bestSteps,
                BuildConfig.VERSION_NAME
        ));
    }

    private Button addButton(
            LinearLayout content,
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
        button.setBackground(OrchardStyle.button(color, dp(22)));
        button.setElevation(dp(3));
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(56)
        );
        params.setMargins(dp(12), dp(8), dp(12), dp(8));
        content.addView(button, params);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
