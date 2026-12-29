package fruly.game;

public final class LaboratoryStateTest {
    private static int checks;

    public static void main(String[] args) {
        LaboratoryState state = new LaboratoryState();
        check(!state.isItemSelected(), "actions are hidden initially");
        state.toggleItem();
        check(state.isItemSelected(), "tapping a case selects the item");
        state.toggleItem();
        check(!state.isItemSelected(), "tapping the selected case hides actions again");
        check(Float.compare(LaboratoryState.TILT_X_DEGREES, 12f) == 0,
                "item has a slight forward tilt");
        check(Float.compare(LaboratoryState.TILT_Z_DEGREES, -8f) == 0,
                "item has a slight side tilt");
        check(Float.compare(LaboratoryState.SPIN_DEGREES_PER_SECOND, 32f) == 0,
                "item rotates at a readable speed");
        check(Float.compare(LaboratoryState.spinDegrees(0f), 0f) == 0,
                "rotation starts at zero");
        check(Float.compare(LaboratoryState.spinDegrees(-1f), 0f) == 0,
                "negative time is safe");
        check(Float.compare(LaboratoryState.spinDegrees(Float.NaN), 0f) == 0,
                "NaN time is safe");
        check(Float.compare(LaboratoryState.spinDegrees(Float.POSITIVE_INFINITY), 0f) == 0,
                "infinite time is safe");
        float period = 360f / LaboratoryState.SPIN_DEGREES_PER_SECOND;
        check(Float.compare(LaboratoryState.spinDegrees(period * 0.25f), 90f) == 0,
                "quarter turn is correct");
        check(Float.compare(LaboratoryState.spinDegrees(period * 0.5f), 180f) == 0,
                "half turn is correct");
        check(Float.compare(LaboratoryState.spinDegrees(period), 0f) == 0,
                "rotation wraps without a jump");
        System.out.println("LaboratoryStateTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
