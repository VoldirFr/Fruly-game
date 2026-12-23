package fruly.game;

public final class GamePhysicsTest {
    private static int checks;

    public static void main(String[] args) {
        testClamp();
        testGravityAndIntegration();
        testTerminalVelocity();
        testRectCollision();
        testFruitCollectionCollision();
        System.out.println("GamePhysicsTest: " + checks + " checks passed");
    }

    private static void testClamp() {
        check(GamePhysics.clamp(5f, 0f, 10f) == 5f, "clamp keeps an in-range value");
        check(GamePhysics.clamp(-2f, 0f, 10f) == 0f, "clamp applies the minimum");
        check(GamePhysics.clamp(12f, 0f, 10f) == 10f, "clamp applies the maximum");
    }

    private static void testGravityAndIntegration() {
        float velocity = GamePhysics.nextVelocity(-100f, 500f, 1000f, 0.2f);
        check(velocity == 0f, "gravity changes upward velocity");
        check(GamePhysics.nextY(100f, velocity, 0.2f) == 100f, "integration uses velocity");
        check(GamePhysics.nextY(100f, -50f, 0.2f) == 90f, "a flap moves the player up");
    }

    private static void testTerminalVelocity() {
        float velocity = GamePhysics.nextVelocity(990f, 500f, 1000f, 0.2f);
        check(velocity == 1000f, "fall speed is capped");
    }

    private static void testRectCollision() {
        check(GamePhysics.circleIntersectsRect(10f, 10f, 5f, 0f, 0f, 20f, 20f), "circle inside water collides");
        check(GamePhysics.circleIntersectsRect(25f, 10f, 6f, 0f, 0f, 20f, 20f), "circle edge touching water collides");
        check(!GamePhysics.circleIntersectsRect(30f, 10f, 5f, 0f, 0f, 20f, 20f), "distant circle avoids water");
        check(GamePhysics.circleIntersectsRect(20f, 20f, 3f, 0f, 0f, 20f, 20f), "corner contact collides");
    }

    private static void testFruitCollectionCollision() {
        check(GamePhysics.circleIntersectsCircle(0f, 0f, 10f, 15f, 0f, 6f), "near fruit is collected");
        check(!GamePhysics.circleIntersectsCircle(0f, 0f, 10f, 30f, 0f, 6f), "far fruit is not collected");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
