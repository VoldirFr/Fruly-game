package fruly.game;

import java.util.Locale;

final class SkinCatalog {
    static final int PROMO_CODE_MAX_LENGTH = 8;
    static final String PASSION_PROMO_CODE = "thankyou";
    static final int DRAGON_FRUIT_REQUIRED_STEPS = 1000;

    enum Id {
        STRAWBERRY("strawberry", "Fraise lyophilisée", 0, 0),
        KIWI("kiwi", "Kiwi lyophilisé", 100, 0),
        PASSION_FRUIT("passion_fruit", "Fruit de la passion lyophilisé", 0, 0),
        DRAGON_FRUIT("dragon_fruit", "Fruit du dragon rouge lyophilisé", 5000, 1000),
        BANANA("banana", "Rondelle de banane", 0, 0),
        MANGO("mango", "Quartier de mangue", 0, 0);

        final String storageId;
        final String displayName;
        final int cost;
        final int requiredSteps;

        Id(String storageId, String displayName, int cost, int requiredSteps) {
            this.storageId = storageId;
            this.displayName = displayName;
            this.cost = cost;
            this.requiredSteps = requiredSteps;
        }
    }

    enum PromoResult {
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
        return skin == Id.KIWI || skin == Id.DRAGON_FRUIT;
    }

    static boolean canPurchase(Id skin, int coins, int bestSteps, boolean owned) {
        return skin != null
                && isPurchasable(skin)
                && !owned
                && coins >= skin.cost
                && bestSteps >= skin.requiredSteps;
    }

    static boolean isDragonChallengeMet(int bestSteps) {
        return bestSteps >= DRAGON_FRUIT_REQUIRED_STEPS;
    }

    static PromoResult redeemPromoCode(String rawCode, boolean passionOwned) {
        if (rawCode == null || rawCode.length() > PROMO_CODE_MAX_LENGTH) {
            return PromoResult.INVALID;
        }
        String normalized = rawCode.trim().toLowerCase(Locale.ROOT);
        if (!PASSION_PROMO_CODE.equals(normalized)) {
            return PromoResult.INVALID;
        }
        return passionOwned ? PromoResult.ALREADY_OWNED : PromoResult.UNLOCKED;
    }
}
