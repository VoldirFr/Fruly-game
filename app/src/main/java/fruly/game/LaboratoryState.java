package fruly.game;

final class LaboratoryState {
    static final float TILT_X_DEGREES = 12f;
    static final float TILT_Z_DEGREES = -8f;
    static final float SPIN_DEGREES_PER_SECOND = 32f;
    private static final float SPIN_PERIOD_SECONDS = 360f / SPIN_DEGREES_PER_SECOND;

    private boolean itemSelected;

    boolean isItemSelected() {
        return itemSelected;
    }

    void toggleItem() {
        itemSelected = !itemSelected;
    }

    static float spinDegrees(float elapsedSeconds) {
        if (elapsedSeconds <= 0f
                || Float.isNaN(elapsedSeconds)
                || Float.isInfinite(elapsedSeconds)) {
            return 0f;
        }
        return (elapsedSeconds % SPIN_PERIOD_SECONDS) * SPIN_DEGREES_PER_SECOND;
    }
}
