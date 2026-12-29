package fruly.game;

public final class CharacterAnimationTest {
    private static int checks;

    public static void main(String[] args) {
        testEasingAndBounds();
        testRunCycle();
        for (int tick=0;tick<=65;tick++) {
            float t=tick/65f;
            float under=CharacterAnimation.forkRoll(t,1f);
            check(CharacterAnimation.tuck(under)>.999f, "compact under fork throughout roll");
            check(CharacterAnimation.forkRoll(t,0f)==t, "no adjustment away from forks");
        }
        check(CharacterAnimation.jumpPose(0)==0, "neutral at landing");
        check(CharacterAnimation.jumpPose(1)==1, "full pose in flight");
        check(CharacterAnimation.highPose(.15f)==0, "short input keeps normal jump");
        check(CharacterAnimation.highPose(1)==1, "held jump reaches up");
        check(CharacterAnimation.tuck(0)==0 && CharacterAnimation.tuck(1)==0, "standing at roll boundaries");
        check(CharacterAnimation.tuck(.5f)==1, "compact during roll");
        check(CharacterAnimation.rollDegrees(0)==0 && CharacterAnimation.rollDegrees(1)==360, "one turn");
        for(int i=1;i<=100;i++) {
            float t=i/100f;
            check(CharacterAnimation.rollDegrees(t)>=CharacterAnimation.rollDegrees(t-.01f),
                    "roll only moves forward");
        }
        for (int i=0;i<32;i++) {
            float t=i*.1f;
            float gap=CharacterAnimation.passionGap(t,1,true);
            check(gap>=0 && gap<=.115f, "bounded gap");
            check(Math.abs(gap-CharacterAnimation.passionGap(t+(float)Math.PI,1,true))<.00001f, "repeat per footfall");
        }
        check(CharacterAnimation.passionGap(.44f,2,true)>CharacterAnimation.passionGap(.44f,1,true), "offset rebounds");
        check(CharacterAnimation.heading(true, false, 1f) == 0f, "face camera in lobby");
        check(CharacterAnimation.heading(false, true, 0f) == 0f, "start facing camera");
        check(CharacterAnimation.heading(false, true, .275f) == 90f, "half turn midpoint");
        check(CharacterAnimation.heading(false, true, .55f) == 180f, "finish turn");
        check(CharacterAnimation.heading(false, false, 0f) == 180f, "face down the track");
        testBlinking();
        testPhaseSanitizing();
        System.out.println("CharacterAnimationTest: " + checks + " checks passed");
    }

    private static void testEasingAndBounds() {
        check(CharacterAnimation.clamp01(-1f) == 0f, "negative values clamp to zero");
        check(CharacterAnimation.clamp01(2f) == 1f, "large values clamp to one");
        check(CharacterAnimation.clamp01(Float.NaN) == 0f, "NaN is safe");
        check(CharacterAnimation.smoothStep(0f) == 0f, "ease starts at zero");
        check(CharacterAnimation.smoothStep(1f) == 1f, "ease ends at one");
        check(CharacterAnimation.smoothStep(0.5f) == 0.5f, "ease is symmetric");
        check(CharacterAnimation.smoothStep(0.25f) < 0.25f,
                "ease starts gently");
        check(CharacterAnimation.smoothStep(0.75f) > 0.75f,
                "ease finishes gently");
    }

    private static void testRunCycle() {
        check(CharacterAnimation.swing(0f, 0f) == 0f, "stride starts neutral");
        check(CharacterAnimation.bounce(0f) == 0f, "bounce starts at contact");
        check(CharacterAnimation.bounce((float) Math.PI * 0.5f) == 1f,
                "bounce reaches its peak");
        float minimumSquash = Float.MAX_VALUE;
        float maximumSquash = -Float.MAX_VALUE;
        for (int index = 0; index < 64; index++) {
            float phase = index * 0.1f;
            float squash = CharacterAnimation.squash(phase);
            minimumSquash = Math.min(minimumSquash, squash);
            maximumSquash = Math.max(maximumSquash, squash);
            check(CharacterAnimation.bounce(phase) >= 0f
                    && CharacterAnimation.bounce(phase) <= 1f,
                    "bounce stays normalized");
        }
        check(minimumSquash >= 0.96f && maximumSquash <= 1.04f,
                "squash remains subtle and stable");
        check(CharacterAnimation.idleSway(0f) == 0f, "idle sway starts neutral");
    }

    private static void testBlinking() {
        float minimum = 1f;
        float maximum = 0f;
        for (int index = 0; index < 170; index++) {
            float blink = CharacterAnimation.blink(index * 0.05f);
            minimum = Math.min(minimum, blink);
            maximum = Math.max(maximum, blink);
            check(blink >= 0.15f && blink <= 1f, "blink stays in a valid range");
        }
        check(minimum < 0.2f, "eyes close during a blink");
        check(maximum == 1f, "eyes open between blinks");
    }

    private static void testPhaseSanitizing() {
        check(CharacterAnimation.positiveModulo(-1f, 8f) == 7f,
                "negative phases wrap positively");
        check(CharacterAnimation.positiveModulo(9f, 8f) == 1f,
                "large phases wrap");
        check(CharacterAnimation.positiveModulo(Float.NaN, 8f) == 0f,
                "NaN phase is safe");
        check(CharacterAnimation.positiveModulo(1f, 0f) == 0f,
                "zero modulus is safe");
        check(CharacterAnimation.phase((float) (Math.PI * 2d)) == 0f,
                "full turn wraps to zero");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
