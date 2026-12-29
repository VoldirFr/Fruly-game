package fruly.game;

import java.util.Arrays;
import java.util.Set;

public final class SkinCatalogTest {
    private static int checks;

    public static void main(String[] args) {
        testPricesAndPurchaseRules();
        testPromoCodes();
        testInventoryPersistence();
        testCarousel();
        System.out.println("SkinCatalogTest: " + checks + " checks passed");
    }

    private static void testCarousel() {
        SkinInventory inventory = new SkinInventory();
        SkinInventory.Carousel single = new SkinInventory.Carousel(
                inventory.getOwnedSkins(), inventory.getSelectedSkin());
        single.move(-1);
        check(single.size() == 1 && single.current() == SkinCatalog.Id.STRAWBERRY, "starter alone");
        inventory.unlock(SkinCatalog.Id.FIG);
        inventory.unlock(SkinCatalog.Id.KIWI);
        inventory.select(SkinCatalog.Id.KIWI);
        SkinInventory.Carousel carousel = new SkinInventory.Carousel(
                inventory.getOwnedSkins(), inventory.getSelectedSkin());
        check(carousel.size() == 3 && carousel.position() == 2, "opens at equipped fruit");
        carousel.move(1);
        check(carousel.current() == SkinCatalog.Id.FIG, "skip all locked fruits");
        carousel.move(1);
        check(carousel.current() == SkinCatalog.Id.STRAWBERRY, "wrap forward");
        carousel.move(-1);
        check(carousel.current() == SkinCatalog.Id.FIG, "wrap backward");
        check(inventory.getSelectedSkin() == SkinCatalog.Id.KIWI, "browsing does not equip");
        check(inventory.select(carousel.current()), "equip visible fruit on confirmation");
        SkinInventory restored = new SkinInventory(inventory.getOwnedStorageIds(),
                inventory.getSelectedStorageId());
        check(restored.getSelectedSkin() == SkinCatalog.Id.FIG, "choice survives restart");
    }

    private static void testPricesAndPurchaseRules() {
        check(SkinCatalog.Id.values().length == 11, "eleven runners");
        Set<Integer> thresholds = new java.util.HashSet<>();
        for (SkinCatalog.Id skin : SkinCatalog.Id.values()) {
            int steps = skin.requiredSteps;
            boolean offered = skin != SkinCatalog.Id.STRAWBERRY && skin != SkinCatalog.Id.PASSION_FRUIT;
            if (offered) {
                check(thresholds.add(steps) && steps >= 250 && steps <= 7000
                        && (steps-250)%750 == 0, "unique step threshold " + skin);
                check(!SkinCatalog.canPurchase(skin,skin.cost,steps-1,false), "below threshold");
            }
            check(SkinCatalog.isPurchasable(skin)==offered, "catalogue " + skin);
            check(skin.cost == new int[]{0,1200,0,2000,2200,1000,1800,1600,1400,2400,2600}[skin.ordinal()], "price " + skin);
            check(SkinCatalog.canPurchase(skin,skin.cost,steps,false) == offered, "offer " + skin);
            check(!SkinCatalog.canPurchase(skin,skin.cost-1,steps,false), "insufficient coins");
            check(!SkinCatalog.canPurchase(skin,skin.cost,steps,true), "no duplicates");
            check(SkinCatalog.fromStorage(skin.storageId) == skin, "save ID");
        }
    }

    private static void testPromoCodes() {
        check(SkinCatalog.COIN_REWARD==1000 && SkinCatalog.COIN_CODE.matches("[a-z]{8}"), "coin code format");
        check(SkinCatalog.redeemPromoCode("FRULYBOX",true,false)==SkinCatalog.PromoResult.COINS_GRANTED,"grant");
        check(SkinCatalog.redeemPromoCode("FrulyBox",false,true)==SkinCatalog.PromoResult.COINS_CLAIMED,"single use");
        check(!SkinCatalog.canPurchase(SkinCatalog.Id.PASSION_FRUIT,Integer.MAX_VALUE,
                Integer.MAX_VALUE,false),"no purchase even with unlimited currency and steps");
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
        check(inventory.getOwnedSkins().size() == 1,
                "new profile owns only strawberry");
        check(!inventory.select(SkinCatalog.Id.KIWI),
                "unowned kiwi cannot be selected");
        inventory.unlock(SkinCatalog.Id.KIWI);
        check(inventory.select(SkinCatalog.Id.KIWI), "owned kiwi can be selected");
        check(inventory.getSelectedSkin() == SkinCatalog.Id.KIWI,
                "kiwi becomes the selected skin");
        check(new SkinInventory(null, "banana").getSelectedSkin() == SkinCatalog.Id.BANANA, "legacy selection");
        SkinInventory legacy = new SkinInventory(Arrays.asList("banana","mango"),"mango");
        check(legacy.isOwned(SkinCatalog.Id.BANANA) && legacy.getSelectedSkin()==SkinCatalog.Id.MANGO,
                "saved slices remain available");
        Set<String> saved = inventory.getOwnedStorageIds();
        check(saved.contains("strawberry") && saved.contains("kiwi") && saved.size() == 2,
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
        check(malformed.getOwnedSkins().size() == 2,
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
