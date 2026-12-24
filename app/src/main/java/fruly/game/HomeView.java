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

        void onShop();

        void onLaboratory();

        void onTutorial();

        void onSettings();
    }

    private final PlayerProfile playerProfile;
    private final TextView pseudoView;
    private final TextView coinsView;
    private final TextView recordView;

    HomeView(Context context, PlayerProfile playerProfile, Listener listener) {
        super(context);
        this.playerProfile = playerProfile;
        setFillViewport(true);
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xD9FFF7E8, 0xA8F1D5AE}
        );
        setBackground(background);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int padding = dp(24);
        content.setPadding(padding, padding, padding, padding);
        addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout topBar = new LinearLayout(context);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        pseudoView = new TextView(context);
        pseudoView.setTextColor(Color.rgb(120, 78, 48));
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
        coinsView.setTextColor(Color.rgb(154, 106, 18));
        coinsView.setTextSize(16f);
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
                dp(36)
        ));

        TextView logoView = new TextView(context);
        logoView.setText(R.string.menu_logo);
        logoView.setTextColor(Color.rgb(201, 45, 73));
        logoView.setTextSize(42f);
        logoView.setTypeface(Typeface.DEFAULT_BOLD);
        logoView.setGravity(Gravity.CENTER);
        content.addView(logoView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView subtitleView = new TextView(context);
        subtitleView.setText(R.string.menu_subtitle);
        subtitleView.setTextColor(Color.rgb(120, 78, 48));
        subtitleView.setTextSize(16f);
        subtitleView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        subtitleParams.setMargins(0, dp(8), 0, dp(20));
        content.addView(subtitleView, subtitleParams);

        addButton(content, R.string.menu_play, Color.rgb(201, 45, 73), view -> listener.onPlay());
        addButton(content, R.string.menu_shop, Color.rgb(184, 126, 20), view -> listener.onShop());
        addButton(content, R.string.menu_laboratory, Color.rgb(45, 139, 150),
                view -> listener.onLaboratory());
        addButton(content, R.string.menu_tutorial, Color.rgb(105, 90, 160),
                view -> listener.onTutorial());

        Space bottomSpace = new Space(context);
        content.addView(bottomSpace, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(28)
        ));
        recordView = new TextView(context);
        recordView.setTextColor(Color.rgb(120, 78, 48));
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
        coinsView.setText(getResources().getQuantityString(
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

    private void addButton(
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
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(14));
        button.setBackground(background);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(56)
        );
        params.setMargins(dp(12), dp(8), dp(12), dp(8));
        content.addView(button, params);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
