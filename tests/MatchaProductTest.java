package fruly.game;

public final class MatchaProductTest {
    private static int checks;

    public static void main(String[] args) {
        check(MatchaProduct.COST == 500, "matcha costs 500 coins");
        check(MatchaProduct.canPurchase(500, false), "exact price can be purchased");
        check(MatchaProduct.canPurchase(501, false), "larger balance can be purchased");
        check(!MatchaProduct.canPurchase(499, false), "insufficient balance rejected");
        check(!MatchaProduct.canPurchase(500, true), "owned product cannot be repurchased");
        System.out.println("MatchaProductTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
