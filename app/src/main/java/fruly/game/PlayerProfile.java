package fruly.game;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Set;

final class PlayerProfile {
    private static final String PREFERENCES_NAME = "fruly_runner_preferences";
    private static final String PSEUDO_KEY = "runner_player_pseudo";
    private static final String BEST_STEPS_KEY = "runner_best_steps";
    private static final String PLAYER_COINS_KEY = "runner_player_coins";
    private static final String SOUND_ENABLED_KEY = "runner_sound_enabled";
    private static final String BUCKET_OWNED_KEY = "runner_bucket_owned";
    private volatile boolean bucketOwned;
    static final int BUCKET_COST = 30;
    private static final String MATCHA_OWNED_KEY = "runner_matcha_owned";
    private static final String OWNED_SKINS_KEY = "runner_owned_skins";
    private static final String SELECTED_SKIN_KEY = "runner_selected_skin";

    private final SharedPreferences preferences;
    private SkinInventory skinInventory;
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
        bucketOwned = preferences.getBoolean(BUCKET_OWNED_KEY,false);
        matchaOwned = preferences.getBoolean(MATCHA_OWNED_KEY, false);
        skinInventory = new SkinInventory(
                preferences.getStringSet(OWNED_SKINS_KEY, null),
                preferences.getString(SELECTED_SKIN_KEY, null)
        );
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

    boolean isBucketOwned() { return bucketOwned; }

    synchronized boolean purchaseBucket() {
        if (bucketOwned || coins < BUCKET_COST) return false;
        coins -= BUCKET_COST;
        bucketOwned = true;
        preferences.edit().putInt(PLAYER_COINS_KEY,coins).putBoolean(BUCKET_OWNED_KEY,true).apply();
        return true;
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

    synchronized boolean isSkinOwned(SkinCatalog.Id skin) {
        return skinInventory.isOwned(skin);
    }

    synchronized SkinCatalog.Id getSelectedSkin() {
        return skinInventory.getSelectedSkin();
    }

    synchronized Set<SkinCatalog.Id> getOwnedSkins() {
        return skinInventory.getOwnedSkins();
    }

    synchronized boolean selectSkin(SkinCatalog.Id skin) {
        if (!skinInventory.select(skin)) {
            return false;
        }
        preferences.edit()
                .putString(SELECTED_SKIN_KEY, skinInventory.getSelectedStorageId())
                .putStringSet(OWNED_SKINS_KEY, skinInventory.getOwnedStorageIds())
                .apply();
        return true;
    }

    synchronized boolean purchaseSkin(SkinCatalog.Id skin) {
        if (!SkinCatalog.canPurchase(skin, coins, bestSteps, skinInventory.isOwned(skin))) {
            return false;
        }
        coins -= skin.cost;
        skinInventory.unlock(skin);
        preferences.edit()
                .putInt(PLAYER_COINS_KEY, coins)
                .putStringSet(OWNED_SKINS_KEY, skinInventory.getOwnedStorageIds())
                .apply();
        return true;
    }

    synchronized SkinCatalog.PromoResult redeemPromoCode(String rawCode) {
        SkinCatalog.PromoResult result = SkinCatalog.redeemPromoCode(
                rawCode,
                skinInventory.isOwned(SkinCatalog.Id.PASSION_FRUIT)
        );
        if (result == SkinCatalog.PromoResult.UNLOCKED) {
            skinInventory.unlock(SkinCatalog.Id.PASSION_FRUIT);
            preferences.edit()
                    .putStringSet(OWNED_SKINS_KEY, skinInventory.getOwnedStorageIds())
                    .apply();
        }
        return result;
    }

    synchronized ProgressSave snapshot() {
        return new ProgressSave(pseudo,bestSteps,coins,bucketOwned,matchaOwned,skinInventory);
    }

    synchronized void restore(ProgressSave saved) {
        pseudo=saved.name;
        bestSteps=saved.steps;
        coins=saved.coins;
        matchaOwned=saved.matcha;
        bucketOwned=saved.bucket;
        skinInventory=new SkinInventory(saved.inventory.getOwnedStorageIds(),saved.inventory.getSelectedStorageId());
        preferences.edit().putString(PSEUDO_KEY,pseudo).putInt(BEST_STEPS_KEY,bestSteps)
                .putInt(PLAYER_COINS_KEY,coins).putBoolean(BUCKET_OWNED_KEY,bucketOwned)
                .putBoolean(MATCHA_OWNED_KEY,matchaOwned)
                .putString(SELECTED_SKIN_KEY,skinInventory.getSelectedStorageId())
                .putStringSet(OWNED_SKINS_KEY,skinInventory.getOwnedStorageIds()).apply();
    }

    boolean isSoundEnabled() {
        return soundEnabled;
    }

    void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
        preferences.edit().putBoolean(SOUND_ENABLED_KEY, enabled).apply();
    }
}
