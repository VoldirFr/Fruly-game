package fruly.game;

final class MatchaProduct {
    static final int COST = 500;

    private MatchaProduct() {
    }

    static boolean canPurchase(int coins, boolean owned) {
        return !owned && coins >= COST;
    }
}
