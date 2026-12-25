package fruly.game;

import java.util.Locale;

final class SkinCatalog {
    static final int PROMO_CODE_MAX_LENGTH = 8;
    static final String PASSION_PROMO_CODE = "thankyou";
    static final int SKIN_PRICE = 1000;

    enum Id {
        STRAWBERRY("strawberry", "Fraise lyophilisée"),
        KIWI("kiwi", "Kiwi lyophilisé"),
        PASSION_FRUIT("passion_fruit", "Fruit de la passion lyophilisé"),
        DRAGON_FRUIT("dragon_fruit", "Fruit du dragon rouge lyophilisé"),
        BANANA("banana", "Rondelle de banane"),
        MANGO("mango", "Quartier de mangue"),
        PEACH("peach", "Pêche rose"),
        FIG("fig", "Rondelle de figue"),
        PINEAPPLE("pineapple", "Huitième d’ananas");

        final String storageId;
        final String displayName;
        final int cost;

        Id(String storageId, String displayName) {
            this.storageId = storageId;
            this.displayName = displayName;
            this.cost = storageId.equals("strawberry") ? 0 : SKIN_PRICE;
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
        return skin != null && skin.cost > 0;
    }

    static boolean canPurchase(Id skin, int coins, boolean owned) {
        return isPurchasable(skin) && !owned && coins >= skin.cost;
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
