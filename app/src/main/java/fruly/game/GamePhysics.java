package fruly.game;

final class GamePhysics {
    private GamePhysics() {
    }

    static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    static float nextVelocity(float velocity, float gravity, float maxFallSpeed, float deltaSeconds) {
        return Math.min(maxFallSpeed, velocity + gravity * deltaSeconds);
    }

    static float nextY(float y, float velocity, float deltaSeconds) {
        return y + velocity * deltaSeconds;
    }

    static boolean circleIntersectsRect(
            float centerX,
            float centerY,
            float radius,
            float left,
            float top,
            float right,
            float bottom
    ) {
        float closestX = clamp(centerX, left, right);
        float closestY = clamp(centerY, top, bottom);
        float deltaX = centerX - closestX;
        float deltaY = centerY - closestY;
        return deltaX * deltaX + deltaY * deltaY <= radius * radius;
    }

    static boolean circleIntersectsCircle(
            float firstX,
            float firstY,
            float firstRadius,
            float secondX,
            float secondY,
            float secondRadius
    ) {
        float deltaX = firstX - secondX;
        float deltaY = firstY - secondY;
        float combinedRadius = firstRadius + secondRadius;
        return deltaX * deltaX + deltaY * deltaY <= combinedRadius * combinedRadius;
    }
}
