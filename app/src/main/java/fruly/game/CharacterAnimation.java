package fruly.game;

final class CharacterAnimation {
    private static final float TWO_PI = (float) (Math.PI * 2d);

    private CharacterAnimation() {
    }

    static float clamp01(float value) {
        if (Float.isNaN(value)) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, value));
    }

    static float smoothStep(float value) {
        float clamped = clamp01(value);
        return clamped * clamped * (3f - 2f * clamped);
    }

    static float heading(boolean lobby, boolean intro, float seconds) {
        if (lobby) return 0f;
        return intro ? 180f * smoothStep(seconds / .55f) : 180f;
    }

    static float swing(float phase, float offset) {
        return (float) Math.sin(phase + offset);
    }

    static float bounce(float phase) {
        return Math.abs((float) Math.sin(phase));
    }

    // Two contacts per stride. Each gap opens after the one below it.
    static float passionGap(float phase, int level, boolean moving) {
        float rise = bounce(phase - .44f * level);
        return (moving ? .115f : .012f) * rise * rise;
    }

    // Blend near liftoff and landing, including a forced descent.
    static float jumpPose(float height) {
        return smoothStep(height / .62f);
    }

    static float highPose(float chargeFraction) {
        return smoothStep((chargeFraction - .22f) / .58f);
    }

    // Keep a compact pose across the opening without changing the roll timer.
    static float forkRoll(float progress, float clearance) {
        float compact = Math.max(.12f, Math.min(.88f, progress));
        return progress + clearance*(compact-progress);
    }

    static float tuck(float progress) {
        return smoothStep(Math.min(progress, 1f-progress) / .12f);
    }

    static float rollDegrees(float progress) {
        return 360f * smoothStep((progress-.12f)/.76f);
    }

    static float squash(float phase) {
        return 1f + (float) Math.cos(phase * 2f) * 0.035f;
    }

    static float blink(float phase) {
        float cycle = positiveModulo(phase + 1.7f, 8.5f);
        float distance = Math.abs(cycle - 4.25f);
        if (distance >= 0.22f) {
            return 1f;
        }
        return 0.16f + 0.84f * smoothStep(distance / 0.22f);
    }

    static float idleSway(float phase) {
        return (float) Math.sin(phase * 0.63f);
    }

    static float positiveModulo(float value, float modulus) {
        if (Float.isNaN(value) || Float.isInfinite(value)
                || Float.isNaN(modulus) || Float.isInfinite(modulus) || modulus <= 0f) {
            return 0f;
        }
        float result = value % modulus;
        return result < 0f ? result + modulus : result;
    }

    static float phase(float phase) {
        return positiveModulo(phase, TWO_PI);
    }
}
