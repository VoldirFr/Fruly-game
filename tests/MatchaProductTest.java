package fruly.game;

public final class MatchaProductTest {
    private static int checks;

    public static void main(String[] args) {
        int[] costs = {300, 300, 750, 1000};
        int[] seconds = {7, 10, 15, 20};
        int[] required={0,1000,2000,4000};
        for (int i=0; i<4; i++) {
            check(MatchaProduct.cost(i)==costs[i], "price");
            check(MatchaProduct.canPurchase(costs[i],i,required[i]), "exact balance");
            check(!MatchaProduct.canPurchase(costs[i]-1,i,required[i]), "insufficient coins");
            check(MatchaProduct.requiredSteps(i)==required[i],"required record");
            if(i>0) check(!MatchaProduct.canPurchase(9999,i,required[i]-1),"one step short");
            check(MatchaProduct.multiplier(i+1).equals(new String[]{"×2","×2,5","×3","×3,5"}[i]),"step label");
            check(MatchaProduct.seconds(i+1)==seconds[i], "duration");
        }
        check(!MatchaProduct.canPurchase(9999,4,9999), "maximum reached");
        System.out.println("MatchaProductTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
