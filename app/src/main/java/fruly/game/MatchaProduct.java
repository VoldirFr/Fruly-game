package fruly.game;

/** Shared progression for the two laboratory pickups. Level zero is locked. */
final class MatchaProduct {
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
