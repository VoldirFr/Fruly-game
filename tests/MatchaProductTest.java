package fruly.game;

public final class MatchaProductTest {
    private static int checks;

    public static void main(String[] args) {
        check(MatchaProduct.COST == 30, "matcha costs 30 coins");
        check(MatchaProduct.canPurchase(30, false), "exact price can be purchased");
        check(MatchaProduct.canPurchase(31, false), "larger balance can be purchased");
        check(!MatchaProduct.canPurchase(29, false), "insufficient balance rejected");
        check(!MatchaProduct.canPurchase(30, true), "owned product cannot be repurchased");
        System.out.println("MatchaProductTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
