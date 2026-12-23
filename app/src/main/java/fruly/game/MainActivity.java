package fruly.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Toast;

public class MainActivity extends Activity {
    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        gameView = new GameView(this);
        setContentView(gameView);
        hideSystemUi();
        checkForUpdates();
    }

    @Override
    protected void onResume() {
        super.onResume();
        gameView.onHostResume();
        hideSystemUi();
    }

    @Override
    protected void onPause() {
        gameView.onHostPause();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
        }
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
            case ERROR:
            default:
                Toast.makeText(this, R.string.update_error, Toast.LENGTH_LONG).show();
                break;
        }
    }

    private void showUpdateDialog(UpdateChecker.Result result) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.update_available_title, result.versionTag))
                .setMessage(getString(
                        R.string.update_available_message,
                        BuildConfig.VERSION_NAME,
                        result.versionTag
                ))
                .setNegativeButton(R.string.update_later, null)
                .setPositiveButton(R.string.update_download, (dialog, which) ->
                        openDownload(result.downloadUrl)
                )
                .show();
    }

    private void openDownload(String downloadUrl) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)));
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
