package fruly.game;

/** Shared progression for all laboratory pickups. Level zero is locked. */
final class MatchaProduct {
    enum Kind { MATCHA, BUCKET, VEGAN, NO_SUGAR, FREEZE, FLIGHT }
    private static final int[] TENTHS = {10,12,15,17};
    static int tenths(int level) { return TENTHS[level]; }
    static String multiplier(int level) { return "×1," + (tenths(level)-10); }
    static final int MAX_LEVEL = 3;
    private static final int[] SECONDS = {0, 7, 10, 15};
    private static final int[] COSTS = {300, 300, 750, 0};

    private MatchaProduct() {}

    static int cost(int level) { return COSTS[level]; }
    static int seconds(int level) { return SECONDS[level]; }
    static boolean canPurchase(int coins, int level) {
        return level >= 0 && level < MAX_LEVEL && coins >= cost(level);
    }
}
