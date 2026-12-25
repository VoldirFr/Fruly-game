package fruly.game;

import java.util.Arrays;
import java.util.Set;

public final class SkinCatalogTest {
    private static int checks;

    public static void main(String[] args) {
        testPricesAndPurchaseRules();
        testPromoCodes();
        testInventoryPersistence();
        System.out.println("SkinCatalogTest: " + checks + " checks passed");
    }

    private static void testPricesAndPurchaseRules() {
        check(SkinCatalog.Id.KIWI.cost == 100, "kiwi costs 100 coins");
        check(SkinCatalog.Id.DRAGON_FRUIT.cost == 5000, "dragon fruit costs 5000 coins");
        check(SkinCatalog.DRAGON_FRUIT_REQUIRED_STEPS == 1000,
                "dragon fruit challenge is 1000 steps");
        check(SkinCatalog.canPurchase(SkinCatalog.Id.KIWI, 100, 0, false),
                "kiwi can be bought with the exact price");
        check(!SkinCatalog.canPurchase(SkinCatalog.Id.KIWI, 99, 0, false),
                "kiwi rejects an insufficient balance");
        check(!SkinCatalog.canPurchase(SkinCatalog.Id.KIWI, 100, 0, true),
                "owned kiwi cannot be bought again");
        check(!SkinCatalog.canPurchase(SkinCatalog.Id.DRAGON_FRUIT, 5000, 999, false),
                "dragon fruit stays locked below 1000 steps");
        check(SkinCatalog.canPurchase(SkinCatalog.Id.DRAGON_FRUIT, 5000, 1000, false),
                "dragon fruit unlocks its purchase at exactly 1000 steps");
        check(SkinCatalog.canPurchase(SkinCatalog.Id.DRAGON_FRUIT, 5001, 1200, false),
                "dragon fruit remains purchasable above the challenge");
        check(!SkinCatalog.canPurchase(SkinCatalog.Id.DRAGON_FRUIT, 4999, 1000, false),
                "dragon fruit still requires its full price");
        check(!SkinCatalog.isDragonChallengeMet(999), "999 steps do not meet the challenge");
        check(SkinCatalog.isDragonChallengeMet(1000), "1000 steps meet the challenge");
        check(!SkinCatalog.canPurchase(SkinCatalog.Id.PASSION_FRUIT,
                        Integer.MAX_VALUE, Integer.MAX_VALUE, false),
                "passion fruit is not sold for coins");
        check(!SkinCatalog.canPurchase(SkinCatalog.Id.STRAWBERRY, 0, 0, false),
                "default strawberry is not a shop product");
    }

    private static void testPromoCodes() {
        check(SkinCatalog.PROMO_CODE_MAX_LENGTH == 8, "promo input is limited to 8 characters");
        check(SkinCatalog.PASSION_PROMO_CODE.length() == 8, "thankyou contains 8 characters");
        check(SkinCatalog.redeemPromoCode("thankyou", false)
                        == SkinCatalog.PromoResult.UNLOCKED,
                "thankyou unlocks passion fruit");
        check(SkinCatalog.redeemPromoCode("ThankYou", false)
                        == SkinCatalog.PromoResult.UNLOCKED,
                "promo code is case insensitive");
        check(SkinCatalog.redeemPromoCode("thankyou", true)
                        == SkinCatalog.PromoResult.ALREADY_OWNED,
                "valid code reports an owned passion fruit");
        check(SkinCatalog.redeemPromoCode("thanks", false)
                        == SkinCatalog.PromoResult.INVALID,
                "wrong code is rejected");
        check(SkinCatalog.redeemPromoCode("thankyouu", false)
                        == SkinCatalog.PromoResult.INVALID,
                "code longer than 8 characters is rejected");
        check(SkinCatalog.redeemPromoCode(null, false)
                        == SkinCatalog.PromoResult.INVALID,
                "null code is rejected");
        check(SkinCatalog.redeemPromoCode("", false)
                        == SkinCatalog.PromoResult.INVALID,
                "empty code is rejected");
    }

    private static void testInventoryPersistence() {
        SkinInventory inventory = new SkinInventory();
        check(inventory.isOwned(SkinCatalog.Id.STRAWBERRY),
                "strawberry is owned by default");
        check(inventory.getSelectedSkin() == SkinCatalog.Id.STRAWBERRY,
                "strawberry is selected by default");
        check(inventory.getOwnedSkins().size() == 3,
                "new profile owns three skins");
        check(!inventory.select(SkinCatalog.Id.KIWI),
                "unowned kiwi cannot be selected");
        inventory.unlock(SkinCatalog.Id.KIWI);
        check(inventory.select(SkinCatalog.Id.KIWI), "owned kiwi can be selected");
        check(inventory.getSelectedSkin() == SkinCatalog.Id.KIWI,
                "kiwi becomes the selected skin");
        check(inventory.isOwned(SkinCatalog.Id.BANANA) && inventory.isOwned(SkinCatalog.Id.MANGO), "new slices available");
        Set<String> saved = inventory.getOwnedStorageIds();
        check(saved.contains("strawberry") && saved.contains("kiwi") && saved.size() == 4,
                "owned skins serialize with stable identifiers");
        SkinInventory restored = new SkinInventory(saved, inventory.getSelectedStorageId());
        check(restored.isOwned(SkinCatalog.Id.KIWI), "purchase survives restoration");
        check(restored.getSelectedSkin() == SkinCatalog.Id.KIWI,
                "selection survives restoration");
        SkinInventory malformed = new SkinInventory(
                Arrays.asList("unknown", "passion_fruit", "passion_fruit"),
                "dragon_fruit");
        check(malformed.isOwned(SkinCatalog.Id.PASSION_FRUIT),
                "valid owned identifiers survive malformed input");
        check(malformed.getOwnedSkins().size() == 4,
                "unknown and duplicate identifiers are ignored");
        check(malformed.getSelectedSkin() == SkinCatalog.Id.STRAWBERRY,
                "unowned saved selection falls back to strawberry");
        check(SkinCatalog.fromStorage("not_a_skin") == null,
                "unknown storage identifier is rejected");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
