package fruly.game;

final class MatchaProduct {
    static final int COST = 30;

    private MatchaProduct() {
    }

    static boolean canPurchase(int coins, boolean owned) {
        return !owned && coins >= COST;
    }
}
