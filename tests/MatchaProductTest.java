package fruly.game;

public final class MatchaProductTest {
    private static int checks;

    public static void main(String[] args) {
        int[] costs = {300, 300, 750};
        int[] seconds = {7, 10, 15};
        for (int i=0; i<3; i++) {
            check(MatchaProduct.cost(i)==costs[i], "price");
            check(MatchaProduct.canPurchase(costs[i],i), "exact balance");
            check(!MatchaProduct.canPurchase(costs[i]-1,i), "insufficient coins");
            check(MatchaProduct.seconds(i+1)==seconds[i], "duration");
        }
        check(!MatchaProduct.canPurchase(9999,3), "maximum reached");
        System.out.println("MatchaProductTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
