package fruly.game;

import java.util.Locale;

final class SkinCatalog {
    static final int PROMO_CODE_MAX_LENGTH = 8;
    static final int COIN_REWARD = 1000;
    static final String COIN_CODE = "frulybox";
    static final String PASSION_PROMO_CODE = "thankyou";
    static final int SKIN_PRICE = 1000;

    enum Id {
        STRAWBERRY("strawberry", "Fraise lyophilisée", 0),
        KIWI("kiwi", "Kiwi lyophilisé", 1750),
        PASSION_FRUIT("passion_fruit", "Fruit de la passion lyophilisé", 0),
        DRAGON_FRUIT("dragon_fruit", "Fruit du dragon rouge lyophilisé", 4750),
        BANANA("banana", "Rondelle de banane", 5500),
        MANGO("mango", "Quartier de mangue", 250),
        PEACH("peach", "Pêche rose", 4000),
        FIG("fig", "Rondelle de figue", 3250),
        PINEAPPLE("pineapple", "Huitième d’ananas", 2500),
        YOGURT_STRAWBERRY("yogurt_strawberry", "Yaourt à la fraise", 6250),
        YOGURT_BLUEBERRY("yogurt_blueberry", "Yaourt à la myrtille", 7000);

        final String storageId;
        final String displayName;
        final int cost;
        final int requiredSteps;

        Id(String storageId, String displayName, int requiredSteps) {
            this.storageId = storageId;
            this.displayName = displayName;
            this.requiredSteps = requiredSteps;
            // The code-only passion fruit leaves the 1,000-step slot empty.
            int tier = requiredSteps <= 250 ? 0 : (requiredSteps-250)/750-1;
            this.cost = requiredSteps == 0 ? 0 : SKIN_PRICE + 200*tier;
        }
    }

    enum PromoResult {
        COINS_GRANTED, COINS_CLAIMED,
        UNLOCKED,
        ALREADY_OWNED,
        INVALID
    }

    private SkinCatalog() {
    }

    static Id fromStorage(String value) {
        if (value == null) {
            return null;
        }
        for (Id skin : Id.values()) {
            if (skin.storageId.equals(value)) {
                return skin;
            }
        }
        return null;
    }

    static boolean isPurchasable(Id skin) {
        return skin != null && skin != Id.PASSION_FRUIT && skin.cost > 0;
    }

    static boolean canPurchase(Id skin, int coins, int bestSteps, boolean owned) {
        return isPurchasable(skin) && !owned && coins >= skin.cost && bestSteps >= skin.requiredSteps;
    }

    static PromoResult redeemPromoCode(String rawCode, boolean passionOwned) {
        return redeemPromoCode(rawCode,passionOwned,false);
    }

    static PromoResult redeemPromoCode(String rawCode, boolean passionOwned, boolean claimed) {
        if (rawCode == null || rawCode.length() > PROMO_CODE_MAX_LENGTH) {
            return PromoResult.INVALID;
        }
        String normalized = rawCode.trim().toLowerCase(Locale.ROOT);
        if (COIN_CODE.equals(normalized)) {
            return claimed ? PromoResult.COINS_CLAIMED : PromoResult.COINS_GRANTED;
        }
        if (!PASSION_PROMO_CODE.equals(normalized)) {
            return PromoResult.INVALID;
        }
        return passionOwned ? PromoResult.ALREADY_OWNED : PromoResult.UNLOCKED;
    }
}
