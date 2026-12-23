package fruly.game;

import android.content.Context;
import android.content.SharedPreferences;

final class PlayerProfile {
    private static final String PREFERENCES_NAME = "fruly_runner_preferences";
    private static final String PSEUDO_KEY = "runner_player_pseudo";
    private static final String BEST_STEPS_KEY = "runner_best_steps";
    private static final String PLAYER_COINS_KEY = "runner_player_coins";
    private static final String SOUND_ENABLED_KEY = "runner_sound_enabled";
    private static final String MATCHA_OWNED_KEY = "runner_matcha_owned";

    private final SharedPreferences preferences;
    private volatile String pseudo;
    private volatile int bestSteps;
    private volatile int coins;
    private volatile boolean soundEnabled;
    private volatile boolean matchaOwned;

    PlayerProfile(Context context) {
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        String savedPseudo = preferences.getString(PSEUDO_KEY, "");
        String normalizedPseudo = PlayerName.normalize(savedPseudo);
        pseudo = normalizedPseudo == null ? "" : normalizedPseudo;
        bestSteps = preferences.getInt(BEST_STEPS_KEY, 0);
        coins = preferences.getInt(PLAYER_COINS_KEY, 0);
        soundEnabled = preferences.getBoolean(SOUND_ENABLED_KEY, true);
        matchaOwned = preferences.getBoolean(MATCHA_OWNED_KEY, false);
    }

    boolean isRegistered() {
        return !pseudo.isEmpty();
    }

    String getPseudo() {
        return pseudo;
    }

    synchronized boolean setPseudo(String rawValue) {
        String normalized = PlayerName.normalize(rawValue);
        if (normalized == null) {
            return false;
        }
        pseudo = normalized;
        preferences.edit().putString(PSEUDO_KEY, normalized).apply();
        return true;
    }

    int getBestSteps() {
        return bestSteps;
    }

    synchronized void recordSteps(int steps) {
        if (steps <= bestSteps) {
            return;
        }
        bestSteps = steps;
        preferences.edit().putInt(BEST_STEPS_KEY, steps).apply();
    }

    int getCoins() {
        return coins;
    }

    synchronized void addCoins(int count) {
        if (count <= 0) {
            return;
        }
        coins += count;
        preferences.edit().putInt(PLAYER_COINS_KEY, coins).apply();
    }

    boolean isMatchaOwned() {
        return matchaOwned;
    }

    synchronized boolean purchaseMatcha() {
        if (!MatchaProduct.canPurchase(coins, matchaOwned)) {
            return false;
        }
        coins -= MatchaProduct.COST;
        matchaOwned = true;
        preferences.edit()
                .putInt(PLAYER_COINS_KEY, coins)
                .putBoolean(MATCHA_OWNED_KEY, true)
                .apply();
        return true;
    }

    boolean isSoundEnabled() {
        return soundEnabled;
    }

    void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
        preferences.edit().putBoolean(SOUND_ENABLED_KEY, enabled).apply();
    }
}
