package fruly.game;

import fruly.game.MatchaProduct.Kind;

import android.app.Activity;
import android.app.Dialog;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private PlayerProfile playerProfile;
    private GameView gameView;
    private HomeView homeView;
    private CatalogView catalogView;
    private SkinsView skinsView;
    private Dialog wardrobe;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        playerProfile = new PlayerProfile(this);
        if (playerProfile.isRegistered()) {
            showHome();
        } else {
            showRegistration();
        }
        hideSystemUi();
        checkForUpdates();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (updater != null) updater.foreground(true);
        if (gameView != null) {
            gameView.onHostResume();
        }
        if (homeView != null) {
            homeView.refresh();
        }
        if (catalogView != null) {
            catalogView.onHostResume();
        }
        if (skinsView != null) {
            skinsView.onHostResume();
        }
        hideSystemUi();
    }

    @Override
    protected void onPause() {
        if (updater != null) updater.foreground(false);
        if (gameView != null) {
            gameView.onHostPause();
        }
        if (catalogView != null) {
            catalogView.onHostPause();
        }
        if (skinsView != null) {
            skinsView.onHostPause();
        }
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (homeView != null || !playerProfile.isRegistered()) {
            finish();
            return;
        }
        showHome();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
        }
    }

    private void showScreen(View screen) {
        setContentView(screen);
        reveal();
    }

    // Fade a light veil rather than transforming a SurfaceView (separate GL layer).
    private void reveal() {
        ViewGroup root = findViewById(android.R.id.content);
        View veil = new View(this);
        veil.setBackgroundColor(OrchardStyle.CREAM);
        veil.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(veil, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        veil.animate().alpha(0f).setDuration(210)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .withEndAction(() -> root.removeView(veil)).start();
    }

    private void showRegistration() {
        releaseGame();
        homeView = null;
        LinearLayout layout = createScreenLayout();
        addText(layout, getString(R.string.registration_title), 32f,
                OrchardStyle.BERRY, true);
        addText(layout, getString(R.string.registration_message), 17f,
                OrchardStyle.INK, false);
        EditText pseudoInput = addPseudoInput(layout, "");
        addButton(layout, R.string.registration_button, OrchardStyle.BERRY, view -> {
            if (playerProfile.setPseudo(pseudoInput.getText().toString())) {
                showHome();
            } else {
                pseudoInput.setError(getString(R.string.registration_error));
            }
        });
    }

    private void showHome() {
        releaseSkins();
        releaseCatalog();
        releaseGame();
        gameView = new GameView(this, playerProfile, this::showHome);
        gameView.setMenuPreview(true);
        homeView = new HomeView(this, playerProfile, new HomeView.Listener() {
            @Override
            public void onPlay() {
                showGame();
            }

            @Override
            public void onSkins() {
                showSkins();
            }

            @Override
            public void onBuyFruit() {
                Uri profile = Uri.parse("https://www.tiktok.com/@fruly.fruit?_r=1&_t=ZG-9CZylEgSmRT");
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, profile));
                } catch (ActivityNotFoundException | SecurityException unavailable) {
                    Toast.makeText(MainActivity.this, R.string.buy_fruit_unavailable, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onShop() {
                showShop();
            }

            @Override
            public void onLaboratory() {
                showLaboratory();
            }

            @Override
            public void onSettings() {
                showSettings();
            }
        });
        gameView.addView(homeView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        showScreen(gameView);
        gameView.onHostResume();
        hideSystemUi();
    }

    private void showGame() {
        releaseSkins();
        releaseCatalog();
        if (gameView == null) {
            gameView = new GameView(this, playerProfile, this::showHome);
            showScreen(gameView);
        }
        if (homeView != null) {
            gameView.removeView(homeView);
            reveal();
            homeView = null;
        }
        gameView.onHostResume();
        gameView.startIntro();
        hideSystemUi();
    }

    private void showShop() {
        releaseSkins();
        releaseCatalog();
        releaseGame();
        homeView = null;
        catalogView = new ShopView(this, playerProfile, new ShopView.Listener() {
            @Override
            public boolean onPurchaseRequested(SkinCatalog.Id skin) {
                return handleSkinPurchase(skin);
            }

            @Override
            public void onBackRequested() {
                showHome();
            }
        });
        showScreen(catalogView);
        catalogView.onHostResume();
        hideSystemUi();
    }

    private void showSkins() {
        if (wardrobe != null || homeView == null) return;
        Dialog popup = new Dialog(this);
        popup.requestWindowFeature(Window.FEATURE_NO_TITLE);
        wardrobe = popup;
        skinsView = new SkinsView(this, playerProfile, () -> {
            gameView.refreshSkin();
            homeView.refresh();
            popup.dismiss();
        });
        popup.setContentView(skinsView);
        popup.setCanceledOnTouchOutside(true);
        popup.setOnDismissListener(d -> {
            if (wardrobe == popup) releaseSkins();
        });
        Window window = popup.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(.58f);
        window.setGravity(Gravity.CENTER);
        int width = Math.min(dp(420), Math.round(gameView.getWidth()*.90f));
        int height = Math.min(dp(550), Math.round(gameView.getHeight()*.76f));
        window.setLayout(width, height);
        popup.show();
        skinsView.onHostResume();
    }

    private boolean handleSkinPurchase(SkinCatalog.Id skin) {
        if (playerProfile.purchaseSkin(skin)) {
            Toast.makeText(
                    this,
                    getString(R.string.skin_purchase_success, skin.displayName),
                    Toast.LENGTH_LONG
            ).show();
            return true;
        }
        Toast.makeText(
                this,
                getResources().getQuantityString(
                        R.plurals.skin_not_enough_plural,
                        skin.cost,
                        skin.cost,
                        skin.displayName
                ),
                Toast.LENGTH_LONG
        ).show();
        return false;
    }

    private void showLaboratory() {
        releaseSkins();
        releaseCatalog();
        releaseGame();
        homeView = null;
        catalogView = new LaboratoryView(this, playerProfile, new LaboratoryView.Listener() {
            @Override
            public boolean onPurchaseRequested(Kind kind) {
                int level = playerProfile.bonusLevel(kind);
                int price = MatchaProduct.cost(level);
                if (playerProfile.purchaseBonus(kind)) {
                    Toast.makeText(
                            MainActivity.this,
                            getString(R.string.bonus_success, getString(LaboratoryView.shortName(kind)),
                                    MatchaProduct.seconds(level + 1)),
                            Toast.LENGTH_SHORT
                    ).show();
                    return true;
                } else {
                    Toast.makeText(
                            MainActivity.this,
                            getResources().getQuantityString(
                                    R.plurals.matcha_not_enough_plural,
                                    price, price
                            ),
                            Toast.LENGTH_LONG
                    ).show();
                    return false;
                }
            }

            @Override
            public void onBackRequested() {
                showHome();
            }
        });
        showScreen(catalogView);
        catalogView.onHostResume();
        hideSystemUi();
    }

    private void showTutorial() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.tutorial_title)
                .setMessage(R.string.tutorial_controls)
                .setPositiveButton(R.string.back, null)
                .show();
    }

    private void showSettings() {
        homeView = null;
        LinearLayout layout = createScreenLayout();
        addText(layout, getString(R.string.settings_title), 32f,
                OrchardStyle.INK, true);
        addText(layout, getString(R.string.settings_pseudo), 17f,
                OrchardStyle.INK, true);
        EditText pseudoInput = addPseudoInput(layout, playerProfile.getPseudo());

        Switch soundSwitch = new Switch(this);
        soundSwitch.setText(R.string.settings_sound);
        soundSwitch.setTextColor(OrchardStyle.INK);
        soundSwitch.setTextSize(18f);
        soundSwitch.setChecked(playerProfile.isSoundEnabled());
        soundSwitch.setPadding(0, dp(12), 0, dp(12));
        soundSwitch.setOnCheckedChangeListener((button, checked) ->
                playerProfile.setSoundEnabled(checked));
        layout.addView(soundSwitch, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        addButton(layout, R.string.play_backup, OrchardStyle.LEAF, view -> {
            if (getApplication() instanceof PlayBackup) {
                ((PlayBackup)getApplication()).open(this,(Button)view,playerProfile,this::showHome);
            } else {
                new AlertDialog.Builder(this).setTitle(R.string.play_backup)
                        .setMessage(R.string.play_backup_local)
                        .setPositiveButton(android.R.string.ok,null).show();
            }
        });
        addButton(layout, R.string.menu_tutorial, OrchardStyle.PINE, view -> showTutorial());
        addButton(layout, R.string.settings_enter_code, OrchardStyle.LEAF,
                view -> showPromoCodeDialog());
        addButton(layout, R.string.settings_save, OrchardStyle.BERRY, view -> {
            if (playerProfile.setPseudo(pseudoInput.getText().toString())) {
                Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show();
                showHome();
            } else {
                pseudoInput.setError(getString(R.string.registration_error));
            }
        });
        addButton(layout, R.string.back, OrchardStyle.INK, view -> showHome());
    }

    private void showPromoCodeDialog() {
        EditText input = new EditText(this);
        input.setHint(R.string.promo_hint);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setSingleLine(true);
        input.setMaxLines(1);
        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(SkinCatalog.PROMO_CODE_MAX_LENGTH)
        });
        input.setPadding(dp(20), dp(12), dp(20), dp(12));
        new AlertDialog.Builder(this)
                .setTitle(R.string.promo_dialog_title)
                .setMessage(R.string.promo_dialog_message)
                .setView(input)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.promo_validate,
                        (dialog, which) -> handlePromoCode(input.getText().toString()))
                .show();
    }

    private void handlePromoCode(String rawCode) {
        SkinCatalog.PromoResult result = playerProfile.redeemPromoCode(rawCode);
        int message;
        switch (result) {
            case COINS_GRANTED:
                message = R.string.promo_coins;
                break;
            case COINS_CLAIMED:
                message = R.string.promo_used;
                break;
            case UNLOCKED:
                message = R.string.promo_success;
                break;
            case ALREADY_OWNED:
                message = R.string.promo_already_owned;
                break;
            case INVALID:
            default:
                message = R.string.promo_invalid;
                break;
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void releaseSkins() {
        Dialog popup = wardrobe;
        wardrobe = null;
        if (popup != null && popup.isShowing()) popup.dismiss();
        if (skinsView != null) {
            skinsView.onHostPause();
            skinsView = null;
        }
    }

    private void releaseCatalog() {
        if (catalogView != null) {
            catalogView.onHostPause();
            catalogView = null;
        }
    }

    private void releaseGame() {
        if (gameView != null) {
            gameView.onHostPause();
            gameView = null;
        }
    }

    private LinearLayout createScreenLayout() {
        releaseSkins();
        releaseGame();
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{OrchardStyle.CREAM, OrchardStyle.MINT}
        );
        scrollView.setBackground(background);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        int padding = dp(28);
        layout.setPadding(padding, padding, padding, padding);
        scrollView.addView(layout, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        showScreen(scrollView);
        return layout;
    }

    private void addText(
            LinearLayout layout,
            CharSequence text,
            float size,
            int color,
            boolean bold
    ) {
        TextView textView = new TextView(this);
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
        params.setMargins(0, dp(12), 0, dp(12));
        layout.addView(textView, params);
    }

    private EditText addPseudoInput(LinearLayout layout, String currentPseudo) {
        EditText input = new EditText(this);
        input.setHint(R.string.registration_hint);
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setSingleLine(true);
        input.setMaxLines(1);
        input.setText(currentPseudo);
        input.setSelection(input.getText().length());
        input.setTextSize(20f);
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dp(12), 0, dp(16));
        layout.addView(input, params);
        return input;
    }

    private Button addButton(
            LinearLayout layout,
            int textResource,
            int color,
            View.OnClickListener listener
    ) {
        Button button = new Button(this);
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
        params.setMargins(dp(8), dp(10), dp(8), dp(10));
        layout.addView(button, params);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private BetaUpdater updater;

    @Override protected void onActivityResult(int request, int code, Intent data) {
        super.onActivityResult(request, code, data);
        if (request == BetaUpdater.SETTINGS && updater != null) updater.resumeInstall();
    }

    @Override protected void onDestroy() {
        releaseSkins();
        if (updater != null) updater.cancel();
        super.onDestroy();
    }

    private void checkForUpdates() {
        UpdateChecker updateChecker = new UpdateChecker(BuildConfig.UPDATE_URL);
        updateChecker.check(this::handleUpdateResult);
    }

    private void handleUpdateResult(UpdateChecker.Result result) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        switch (result.status) {
            case UPDATE_AVAILABLE:
                showUpdateDialog(result);
                break;
            case UP_TO_DATE:
                Toast.makeText(
                        this,
                        getString(R.string.update_current, BuildConfig.VERSION_NAME),
                        Toast.LENGTH_SHORT
                ).show();
                break;
            case NO_RELEASE:
                Toast.makeText(this, R.string.update_no_release, Toast.LENGTH_LONG).show();
                break;
            case ERROR:
            default:
                String message = result.errorMessage == null || result.errorMessage.isEmpty()
                        ? getString(R.string.update_error)
                        : getString(R.string.update_error_detail, result.errorMessage);
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                break;
        }
    }

    private void showUpdateDialog(UpdateChecker.Result result) {
        int title = result.debug
                ? R.string.update_debug_available_title
                : R.string.update_available_title;
        int message = result.debug
                ? R.string.update_debug_available_message
                : R.string.update_available_message;
        int download = result.debug ? R.string.update_download_debug : R.string.update_download;
        new AlertDialog.Builder(this)
                .setTitle(getString(title, result.versionTag))
                .setMessage(getString(
                        message,
                        BuildConfig.VERSION_NAME,
                        result.versionTag
                ))
                .setNegativeButton(R.string.update_later, null)
                .setPositiveButton(download, (dialog, which) -> openDownload(result))
                .show();
    }

    private void openDownload(UpdateChecker.Result result) {
        boolean officialPage = SecurityUtils.isOfficialReleaseUrl(
                result.downloadUrl,
                result.versionTag
        );
        boolean officialAsset = SecurityUtils.isOfficialReleaseAsset(
                result.downloadUrl,
                result.versionTag
        );
        boolean officialDebug = result.debug
                && BuildConfig.DEBUG_UPDATES_ENABLED
                && SecurityUtils.isOfficialDebugApkUrl(
                        result.downloadUrl,
                        result.versionTag,
                        BuildConfig.UPDATE_BRANCH
                );
        if (!officialPage && !officialAsset && !officialDebug) {
            Toast.makeText(this, R.string.update_unsafe_url, Toast.LENGTH_LONG).show();
            return;
        }
        if (officialDebug && getPackageManager().queryBroadcastReceivers(
                new Intent(this, InstallResult.class), 0).size() > 0) {
            updater = new BetaUpdater(this, result, () -> openBrowser(result));
            updater.start();
            return;
        }
        openBrowser(result);
    }

    private void openBrowser(UpdateChecker.Result result) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(result.downloadUrl)));
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.update_browser_error, Toast.LENGTH_LONG).show();
        }
    }

    private void hideSystemUi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            );
        }
    }
}
