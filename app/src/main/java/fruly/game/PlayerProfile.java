package fruly.game;

import fruly.game.MatchaProduct.Kind;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Set;

final class PlayerProfile {
    private static final String PREFERENCES_NAME = "fruly_runner_preferences";
    private static final String COIN_CODE_USED = "promo_frulybox_claimed";
    private static final String PSEUDO_KEY = "runner_player_pseudo";
    private static final String BEST_STEPS_KEY = "runner_best_steps";
    private static final String PLAYER_COINS_KEY = "runner_player_coins";
    private static final String SOUND_ENABLED_KEY = "runner_sound_enabled";
    private static final String BUCKET_OWNED_KEY = "runner_bucket_owned";
    private static final String VEGAN_LEVEL = "runner_vegan_level";
    private static final String SUGAR_LEVEL = "runner_no_sugar_level";
    private static final String FREEZE_LEVEL="runner_freeze_level", FLIGHT_LEVEL="runner_flight_level";
    private volatile int freezeLevel,flightLevel;
    private volatile int sugarLevel;
    private volatile int veganLevel;
    private volatile int bucketLevel;
    private static final String BUCKET_LEVEL = "runner_bucket_level";
    private static final String MATCHA_LEVEL = "runner_matcha_level";
    private static final String MATCHA_OWNED_KEY = "runner_matcha_owned";
    private static final String OWNED_SKINS_KEY = "runner_owned_skins";
    private static final String SELECTED_SKIN_KEY = "runner_selected_skin";

    private final SharedPreferences preferences;
    private SkinInventory skinInventory;
    private volatile String pseudo;
    private volatile int bestSteps;
    private volatile int coins;
    private volatile boolean soundEnabled;
    private volatile int matchaLevel;

    PlayerProfile(Context context) {
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        String savedPseudo = preferences.getString(PSEUDO_KEY, "");
        String normalizedPseudo = PlayerName.normalize(savedPseudo);
        pseudo = normalizedPseudo == null ? "" : normalizedPseudo;
        bestSteps = preferences.getInt(BEST_STEPS_KEY, 0);
        coins = preferences.getInt(PLAYER_COINS_KEY, 0);
        soundEnabled = preferences.getBoolean(SOUND_ENABLED_KEY, true);
        // v29: retire only the old lab flags, never clear later purchases on startup.
        if (preferences.contains(BUCKET_OWNED_KEY) || preferences.contains(MATCHA_OWNED_KEY)) {
            preferences.edit().remove(BUCKET_OWNED_KEY).remove(MATCHA_OWNED_KEY).apply();
        }
        freezeLevel=readLevel(FREEZE_LEVEL);
        flightLevel=readLevel(FLIGHT_LEVEL);
        sugarLevel = readLevel(SUGAR_LEVEL);
        veganLevel = readLevel(VEGAN_LEVEL);
        bucketLevel = readLevel(BUCKET_LEVEL);
        matchaLevel = readLevel(MATCHA_LEVEL);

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

    private int readLevel(String key) {
        return Math.max(0, Math.min(MatchaProduct.MAX_LEVEL, preferences.getInt(key, 0)));
    }

    int bonusLevel(Kind kind) {
        if (kind==Kind.FREEZE) return freezeLevel;
        if (kind==Kind.FLIGHT) return flightLevel;
        if (kind==Kind.NO_SUGAR) return sugarLevel;
        return kind==Kind.VEGAN ? veganLevel : kind==Kind.BUCKET ? bucketLevel : matchaLevel;
    }

    synchronized boolean purchaseBonus(Kind kind) {
        int level = bonusLevel(kind);
        if (!MatchaProduct.canPurchase(coins, level, bestSteps)) return false;
        coins -= MatchaProduct.cost(level);
        String key;
        switch (kind) {
            case FREEZE: freezeLevel++; key=FREEZE_LEVEL; break;
            case FLIGHT: flightLevel++; key=FLIGHT_LEVEL; break;
            case NO_SUGAR: sugarLevel++; key=SUGAR_LEVEL; break;
            case VEGAN: veganLevel++; key=VEGAN_LEVEL; break;
            case BUCKET: bucketLevel++; key=BUCKET_LEVEL; break;
            default: matchaLevel++; key=MATCHA_LEVEL;
        }
        preferences.edit().putInt(PLAYER_COINS_KEY, coins)
                .putInt(key, level + 1).apply();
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
                skinInventory.isOwned(SkinCatalog.Id.PASSION_FRUIT),
                preferences.getBoolean(COIN_CODE_USED, false)
        );
        if (result == SkinCatalog.PromoResult.COINS_GRANTED) {
            coins = (int)Math.min(Integer.MAX_VALUE, (long)coins + SkinCatalog.COIN_REWARD);
            preferences.edit().putInt(PLAYER_COINS_KEY, coins).putBoolean(COIN_CODE_USED, true).apply();
        } else if (result == SkinCatalog.PromoResult.UNLOCKED) {
            skinInventory.unlock(SkinCatalog.Id.PASSION_FRUIT);
            preferences.edit()
                    .putStringSet(OWNED_SKINS_KEY, skinInventory.getOwnedStorageIds())
                    .apply();
        }
        return result;
    }

    synchronized ProgressSave snapshot() {
        return new ProgressSave(pseudo,bestSteps,coins,bucketLevel,matchaLevel,veganLevel,sugarLevel,freezeLevel,flightLevel,skinInventory);
    }

    synchronized void restore(ProgressSave saved) {
        pseudo=saved.name;
        bestSteps=saved.steps;
        coins=saved.coins;
        matchaLevel=saved.matchaLevel;
        bucketLevel=saved.bucketLevel;
        freezeLevel=saved.freezeLevel;
        flightLevel=saved.flightLevel;
        sugarLevel=saved.sugarLevel;
        veganLevel=saved.veganLevel;
        skinInventory=new SkinInventory(saved.inventory.getOwnedStorageIds(),saved.inventory.getSelectedStorageId());
        preferences.edit().putString(PSEUDO_KEY,pseudo).putInt(BEST_STEPS_KEY,bestSteps)
                .putInt(PLAYER_COINS_KEY,coins)
                .putInt(BUCKET_LEVEL,bucketLevel).putInt(MATCHA_LEVEL,matchaLevel).putInt(VEGAN_LEVEL,veganLevel)
                .putInt(SUGAR_LEVEL,sugarLevel).putInt(FREEZE_LEVEL,freezeLevel).putInt(FLIGHT_LEVEL,flightLevel)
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
