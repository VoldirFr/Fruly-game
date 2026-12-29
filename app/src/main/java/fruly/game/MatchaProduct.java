package fruly.game;

/** Shared progression for all laboratory pickups. Level zero is locked. */
final class MatchaProduct {
    enum Kind { MATCHA, BUCKET, VEGAN, NO_SUGAR, FREEZE, FLIGHT }
    private static final int[] TENTHS = {10,20,25,30,35};
    static int tenths(int level) { return TENTHS[level]; }
    static String multiplier(int level) {
        int n=tenths(level);
        return "×" + n/10 + (n%10==0 ? "" : "," + n%10);
    }
    static final int MAX_LEVEL = 4;
    private static final int[] SECONDS = {0, 7, 10, 15, 20};
    private static final int[] COSTS = {300, 300, 750, 1000, 0};

    // Indexed by current level, like the price of the next purchase.
    private static final int[] RECORD = {0, 1000, 2000, 4000, 0};
    static int requiredSteps(int level) { return RECORD[level]; }

    private MatchaProduct() {}

    static int cost(int level) { return COSTS[level]; }
    static int seconds(int level) { return SECONDS[level]; }
    static boolean canPurchase(int coins, int level, int record) {
        return level >= 0 && level < MAX_LEVEL && coins >= cost(level) && record >= requiredSteps(level);
    }
}
