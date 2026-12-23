package fruly.game;

final class WaterGate {
    float x;
    final float width;
    final float gapCenter;
    final float gapHeight;
    final float gapTop;
    final float gapBottom;
    final int seed;

    WaterGate(float x, float width, float gapCenter, float gapHeight, int seed) {
        this.x = x;
        this.width = width;
        this.gapCenter = gapCenter;
        this.gapHeight = gapHeight;
        this.gapTop = gapCenter - gapHeight / 2f;
        this.gapBottom = gapCenter + gapHeight / 2f;
        this.seed = seed;
    }
}

final class Fruit {
    static final int APPLE = 0;
    static final int ORANGE = 1;
    static final int BANANA = 2;
    static final int STRAWBERRY = 3;

    float x;
    final float y;
    final float phase;
    final int type;
    boolean collected;

    Fruit(float x, float y, float phase, int type) {
        this.x = x;
        this.y = y;
        this.phase = phase;
        this.type = type;
    }
}

final class Particle {
    float x;
    float y;
    float velocityX;
    float velocityY;
    float life;
    final float maxLife;
    final float size;
    final int color;
    final boolean droplet;

    Particle(
            float x,
            float y,
            float velocityX,
            float velocityY,
            float life,
            float size,
            int color,
            boolean droplet
    ) {
        this.x = x;
        this.y = y;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.life = life;
        this.maxLife = life;
        this.size = size;
        this.color = color;
        this.droplet = droplet;
    }
}

final class FloatingText {
    float x;
    float y;
    float life;
    final String text;

    FloatingText(float x, float y, String text) {
        this.x = x;
        this.y = y;
        this.life = 0.8f;
        this.text = text;
    }
}
