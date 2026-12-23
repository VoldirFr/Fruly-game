package fruly.game;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

final class RunnerGame {
    enum State {
        READY,
        INTRO,
        RUNNING,
        PAUSED,
        GAME_OVER
    }

    static final int LANE_COUNT = 5;
    static final float LANE_WIDTH = 1.35f;
    static final float PLAYER_Z = 0f;
    static final float PLANK_LENGTH = 4f;
    static final float SPAWN_Z = -68f;
    static final float DESPAWN_Z = 8f;

    static final class Coin {
        final float x;
        final float y;
        final float phase;
        float z;

        Coin(float x, float y, float z, float phase) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.phase = phase;
        }
    }

    static final class Obstacle {
        final float x;
        final float width;
        final float height;
        final float depth;
        float z;

        Obstacle(float x, float z, float width, float height, float depth) {
            this.x = x;
            this.z = z;
            this.width = width;
            this.height = height;
            this.depth = depth;
        }
    }

    static final class Particle {
        float x;
        float y;
        float z;
        float velocityX;
        float velocityY;
        float velocityZ;
        float life;
        final float maxLife;
        final int color;

        Particle(float x, float y, float z, float velocityX, float velocityY, float velocityZ, float life) {
            this(x, y, z, velocityX, velocityY, velocityZ, life, 0xFFD95A);
        }

        Particle(
                float x,
                float y,
                float z,
                float velocityX,
                float velocityY,
                float velocityZ,
                float life,
                int color
        ) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.velocityZ = velocityZ;
            this.life = life;
            this.maxLife = life;
            this.color = color;
        }
    }

    private final Random random;
    private final List<Coin> coinItems = new ArrayList<>();
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();

    private volatile State state = State.READY;
    private volatile int coinCount;
    private int targetLane = 2;
    private float playerX;
    private float targetX;
    private float playerY;
    private float playerVelocityY;
    private float distance;
    private float speed = 10f;
    private float runPhase;
    private float elapsed;
    private float spawnDistance = 8f;
    private int rowCounter;
    private float introTime;
    private float waterX;
    private float waterZ;
    private float glassAngle;
    private float crumbTimer;

    RunnerGame() {
        this(new Random());
    }

    RunnerGame(Random random) {
        this.random = random;
        reset();
    }

    private void reset() {
        coinItems.clear();
        obstacles.clear();
        particles.clear();
        coinCount = 0;
        targetLane = 2;
        playerX = laneX(targetLane);
        targetX = playerX;
        playerY = 0f;
        playerVelocityY = 0f;
        distance = 0f;
        speed = 10f;
        runPhase = 0f;
        elapsed = 0f;
        spawnDistance = 8f;
        rowCounter = 0;
        introTime = 0f;
        waterX = playerX;
        waterZ = 3.4f;
        glassAngle = 0f;
        crumbTimer = 0.1f;
        for (int index = 0; index < 6; index++) {
            spawnRow(-14f - index * 10f);
        }
    }

    void start() {
        reset();
        state = State.RUNNING;
    }

    void startIntro() {
        reset();
        for (Coin coin : coinItems) {
            coin.z -= 8f;
        }
        for (Obstacle obstacle : obstacles) {
            obstacle.z -= 8f;
        }
        state = State.INTRO;
    }

    void updateIdle(float deltaSeconds) {
        float delta = Math.min(deltaSeconds, 0.05f);
        elapsed += delta;
        runPhase += delta * 4f;
        if (state == State.GAME_OVER) {
            waterZ = Math.max(-1.2f, waterZ - delta * 1.4f);
            waterX += (playerX - waterX) * Math.min(1f, delta * 2.8f);
        }
    }

    void updateIntro(float deltaSeconds) {
        if (state != State.INTRO) {
            return;
        }
        float delta = Math.min(deltaSeconds, 0.05f);
        introTime += delta;
        elapsed += delta;
        runPhase += delta * 5f;
        glassAngle = Math.min(105f, Math.max(0f, (introTime - 0.7f) * 75f));
        if (introTime > 1.4f) {
            waterZ = Math.max(2.2f, 3.4f - (introTime - 1.4f) * 0.8f);
        }
        waterX += (playerX - waterX) * Math.min(1f, delta * 2.8f);
        if (introTime > 2.2f) {
            float introSpeed = 4f;
            distance += introSpeed * delta;
            runPhase += delta * 4f;
            for (Coin coin : coinItems) {
                coin.z += introSpeed * delta;
            }
            for (Obstacle obstacle : obstacles) {
                obstacle.z += introSpeed * delta;
            }
        }
        if (introTime >= 4.6f) {
            waterZ = 2.2f;
            state = State.RUNNING;
        }
    }

    void update(float deltaSeconds) {
        if (state != State.RUNNING) {
            return;
        }
        float delta = Math.min(deltaSeconds, 0.05f);
        elapsed += delta;
        speed = Math.min(20f, 10f + distance * 0.008f);
        distance += speed * delta;
        runPhase += delta * (6f + speed * 0.4f);
        playerX += (targetX - playerX) * Math.min(1f, delta * 12f);
        waterX += (playerX - waterX) * Math.min(1f, delta * 2.8f);
        waterZ = 2.2f + (float) Math.sin(elapsed * 1.8f) * 0.12f;
        crumbTimer -= delta;
        if (crumbTimer <= 0f) {
            crumbTimer = 0.12f + random.nextFloat() * 0.08f;
            spawnCrumb();
        }

        if (playerY > 0f || playerVelocityY > 0f) {
            playerVelocityY = Math.max(-22f, playerVelocityY - 20f * delta);
            playerY += playerVelocityY * delta;
            if (playerY <= 0f) {
                playerY = 0f;
                playerVelocityY = 0f;
            }
        }

        for (Coin coin : coinItems) {
            coin.z += speed * delta;
        }
        for (Obstacle obstacle : obstacles) {
            obstacle.z += speed * delta;
        }
        updateParticles(delta);

        spawnDistance -= speed * delta;
        if (spawnDistance <= 0f) {
            spawnRow(SPAWN_Z);
            spawnDistance = 7.5f;
        }
        recycleObjects();
        collectCoins();
        checkObstacleCollisions();
    }

    private void updateParticles(float delta) {
        Iterator<Particle> iterator = particles.iterator();
        while (iterator.hasNext()) {
            Particle particle = iterator.next();
            particle.life -= delta;
            if (particle.life <= 0f) {
                iterator.remove();
                continue;
            }
            particle.x += particle.velocityX * delta;
            particle.y += particle.velocityY * delta;
            particle.z += particle.velocityZ * delta;
            particle.velocityY -= 9f * delta;
        }
    }

    private void recycleObjects() {
        Iterator<Coin> coinIterator = coinItems.iterator();
        while (coinIterator.hasNext()) {
            if (coinIterator.next().z > DESPAWN_Z) {
                coinIterator.remove();
            }
        }
        Iterator<Obstacle> obstacleIterator = obstacles.iterator();
        while (obstacleIterator.hasNext()) {
            if (obstacleIterator.next().z > DESPAWN_Z) {
                obstacleIterator.remove();
            }
        }
    }

    private void collectCoins() {
        Iterator<Coin> iterator = coinItems.iterator();
        while (iterator.hasNext()) {
            Coin coin = iterator.next();
            boolean horizontalHit = Math.abs(coin.z - PLAYER_Z) < 0.65f
                    && Math.abs(coin.x - playerX) < 0.62f;
            boolean verticalHit = Math.abs(playerY + 0.8f - coin.y) < 0.95f;
            if (horizontalHit && verticalHit) {
                iterator.remove();
                coinCount++;
                spawnCoinParticles(coin);
            }
        }
    }

    private void checkObstacleCollisions() {
        for (Obstacle obstacle : obstacles) {
            boolean horizontalHit = Math.abs(obstacle.z - PLAYER_Z) < 0.55f
                    && Math.abs(obstacle.x - playerX) < 0.55f;
            if (horizontalHit && playerY < obstacle.height - 0.15f) {
                state = State.GAME_OVER;
                return;
            }
        }
    }

    private void spawnCoinParticles(Coin coin) {
        for (int index = 0; index < 10; index++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            float speed = 1.5f + random.nextFloat() * 2.5f;
            particles.add(new Particle(
                    coin.x,
                    coin.y,
                    coin.z,
                    (float) Math.cos(angle) * speed,
                    1.5f + random.nextFloat() * 2.5f,
                    (float) Math.sin(angle) * speed,
                    0.45f + random.nextFloat() * 0.35f
            ));
        }
    }

    private void spawnCrumb() {
        int color = random.nextBoolean() ? 0xE85A68 : 0xF3A0A8;
        particles.add(new Particle(
                playerX + (random.nextFloat() - 0.5f) * 0.5f,
                0.25f + random.nextFloat() * 0.5f,
                0.25f,
                (random.nextFloat() - 0.5f) * 0.8f,
                0.6f + random.nextFloat(),
                1f + random.nextFloat() * 1.5f,
                0.35f + random.nextFloat() * 0.25f,
                color
        ));
    }

    void spawnRow(float z) {
        boolean[] blocked = new boolean[LANE_COUNT];
        int obstacleCount = distance > 250f && random.nextFloat() < 0.45f ? 2 : 1;
        for (int index = 0; index < obstacleCount; index++) {
            int lane = random.nextInt(LANE_COUNT);
            while (blocked[lane]) {
                lane = random.nextInt(LANE_COUNT);
            }
            blocked[lane] = true;
            obstacles.add(new Obstacle(laneX(lane), z, 0.95f, 0.75f, 0.85f));
        }

        int freeLaneCount = 0;
        int lastFreeLane = 2;
        boolean[] coinPlaced = new boolean[LANE_COUNT];
        for (int lane = 0; lane < LANE_COUNT; lane++) {
            if (!blocked[lane]) {
                freeLaneCount++;
                lastFreeLane = lane;
                if (random.nextFloat() < 0.72f) {
                    addCoin(lane, 0.75f, z);
                    coinPlaced[lane] = true;
                }
            }
        }
        if (freeLaneCount > 0 && rowCounter % 2 == 0 && !coinPlaced[lastFreeLane]) {
            addCoin(lastFreeLane, 0.75f, z);
        }
        if (freeLaneCount > 0 && rowCounter % 3 == 0) {
            addCoin(lastFreeLane, 1.20f, z - 1.4f);
            addCoin(lastFreeLane, 1.55f, z - 2.8f);
        }
        rowCounter++;
    }

    private void addCoin(int lane, float y, float z) {
        coinItems.add(new Coin(laneX(lane), y, z, random.nextFloat() * 6.2831855f));
    }

    void changeLane(int direction) {
        if (state != State.RUNNING) {
            return;
        }
        targetLane = Math.max(0, Math.min(LANE_COUNT - 1, targetLane + direction));
        targetX = laneX(targetLane);
    }

    void jump() {
        if (state == State.RUNNING && playerY == 0f && playerVelocityY == 0f) {
            playerVelocityY = 7.8f;
        }
    }

    void togglePause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
        } else if (state == State.PAUSED) {
            state = State.RUNNING;
        }
    }

    void pause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
        }
    }

    static float laneX(int lane) {
        return (lane - 2) * LANE_WIDTH;
    }

    State getState() {
        return state;
    }

    int getCoinCount() {
        return coinCount;
    }

    int getTargetLane() {
        return targetLane;
    }

    float getPlayerX() {
        return playerX;
    }

    float getTargetX() {
        return targetX;
    }

    float getPlayerY() {
        return playerY;
    }

    float getDistance() {
        return distance;
    }

    float getSpeed() {
        return speed;
    }

    float getRunPhase() {
        return runPhase;
    }

    float getElapsed() {
        return elapsed;
    }

    float getIntroTime() {
        return introTime;
    }

    float getGlassAngle() {
        return glassAngle;
    }

    float getWaterX() {
        return waterX;
    }

    float getWaterZ() {
        return waterZ;
    }

    List<Coin> getCoinItems() {
        return coinItems;
    }

    List<Obstacle> getObstacles() {
        return obstacles;
    }

    List<Particle> getParticles() {
        return particles;
    }
}
