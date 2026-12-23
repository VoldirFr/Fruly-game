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

    enum MotionSpeed {
        SLOW(0.80f),
        NORMAL(1.15f),
        FAST(1.50f);

        final float multiplier;

        MotionSpeed(float multiplier) {
            this.multiplier = multiplier;
        }
    }

    static final int LANE_COUNT = 5;
    static final int COIN_DENSITY_DIVISOR = 3;
    static final float LANE_WIDTH = 1.35f;
    static final float PLAYER_Z = 0f;
    static final float PLANK_LENGTH = 4f;
    static final float SPAWN_Z = -68f;
    static final float WAVE_SPAWN_Z = SPAWN_Z;
    static final float CAMERA_Z = 10.5f;
    static final float DESPAWN_Z = 8f;
    static final float STEP_DISTANCE = 2f;
    static final float BASE_JUMP_VELOCITY = 7.8f;
    static final float MAX_JUMP_CHARGE = 0.45f;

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
        enum Kind {
            SALT,
            PEPPER,
            GLASS
        }

        final float x;
        final float width;
        final float height;
        final float depth;
        final Kind kind;
        float z;

        Obstacle(float x, float z, float width, float height, float depth) {
            this(x, z, width, height, depth, Kind.SALT);
        }

        Obstacle(float x, float z, float width, float height, float depth, Kind kind) {
            this.x = x;
            this.z = z;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.kind = kind;
        }
    }

    static final class Wave {
        final int firstLane;
        final int laneCount;
        final float x;
        final float width;
        final float height;
        final float depth;
        final boolean jumpable;
        final float phase;
        final MotionSpeed motionSpeed;
        float z;

        Wave(int firstLane, int laneCount, float z, float phase) {
            this(firstLane, laneCount, z, phase, MotionSpeed.NORMAL);
        }

        Wave(int firstLane, int laneCount, float z, float phase, MotionSpeed motionSpeed) {
            if (firstLane < 0 || laneCount < 1 || firstLane + laneCount > LANE_COUNT) {
                throw new IllegalArgumentException("Voies de vague invalides");
            }
            if (motionSpeed == null) {
                throw new IllegalArgumentException("Vitesse de vague invalide");
            }
            this.firstLane = firstLane;
            this.laneCount = laneCount;
            this.z = z;
            this.phase = phase;
            this.motionSpeed = motionSpeed;
            x = (firstLane + (laneCount - 1) * 0.5f - 2f) * LANE_WIDTH;
            width = laneCount * LANE_WIDTH;
            jumpable = laneCount == LANE_COUNT;
            height = jumpable ? 0.85f : 2.35f;
            depth = jumpable ? 0.85f : 1.15f;
        }

        boolean coversX(float playerX) {
            float minimum = laneX(firstLane) - LANE_WIDTH * 0.5f;
            float maximum = laneX(firstLane + laneCount - 1) + LANE_WIDTH * 0.5f;
            return playerX >= minimum - 0.20f && playerX <= maximum + 0.20f;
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
    private final List<Wave> waves = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();

    private volatile State state = State.READY;
    private volatile int coinCount;
    private volatile int stepCount;
    private volatile int waveWarning;
    private int targetLane = 2;
    private float playerX;
    private float targetX;
    private float playerY;
    private float playerVelocityY;
    private volatile boolean jumpCharging;
    private float jumpChargeTime;
    private float distance;
    private float stepDistance;
    private float speed = 10f;
    private float runPhase;
    private float elapsed;
    private float spawnDistance = 8f;
    private float waveTimer = 2.5f;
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
        waves.clear();
        particles.clear();
        coinCount = 0;
        stepCount = 0;
        waveWarning = 0;
        targetLane = 2;
        playerX = laneX(targetLane);
        targetX = playerX;
        playerY = 0f;
        playerVelocityY = 0f;
        jumpCharging = false;
        jumpChargeTime = 0f;
        distance = 0f;
        stepDistance = 0f;
        speed = 10f;
        runPhase = 0f;
        elapsed = 0f;
        spawnDistance = 8f;
        waveTimer = 2.5f;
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
        for (Wave wave : waves) {
            wave.z -= 8f;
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
            for (Wave wave : waves) {
                wave.z += introSpeed * delta * wave.motionSpeed.multiplier;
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
        float traveled = speed * delta;
        distance += traveled;
        stepDistance += traveled;
        while (stepDistance >= STEP_DISTANCE) {
            stepDistance -= STEP_DISTANCE;
            stepCount++;
        }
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
            float gravity = jumpCharging ? 8f : 20f;
            playerVelocityY = Math.max(-22f, playerVelocityY - gravity * delta);
            playerY += playerVelocityY * delta;
            if (jumpCharging) {
                jumpChargeTime = Math.min(MAX_JUMP_CHARGE, jumpChargeTime + delta);
                if (jumpChargeTime >= MAX_JUMP_CHARGE) {
                    jumpCharging = false;
                }
            }
            if (playerY <= 0f) {
                playerY = 0f;
                playerVelocityY = 0f;
                jumpCharging = false;
                jumpChargeTime = 0f;
            }
        }

        for (Coin coin : coinItems) {
            coin.z += traveled;
        }
        for (Obstacle obstacle : obstacles) {
            obstacle.z += traveled;
        }
        for (Wave wave : waves) {
            wave.z += traveled * wave.motionSpeed.multiplier;
        }
        clearWavePaths();
        updateParticles(delta);

        spawnDistance -= traveled;
        if (spawnDistance <= 0f) {
            spawnRow(SPAWN_Z);
            spawnDistance = 7.5f;
        }
        waveTimer -= delta;
        if (waveTimer <= 0f) {
            spawnWave(WAVE_SPAWN_Z);
            waveTimer = 7f + random.nextFloat() * 5f;
        }
        updateWaveWarning();
        recycleObjects();
        collectCoins();
        checkObstacleCollisions();
        if (state == State.RUNNING) {
            checkWaveCollisions();
        }
    }

    private void clearWavePaths() {
        Iterator<Obstacle> iterator = obstacles.iterator();
        while (iterator.hasNext()) {
            Obstacle obstacle = iterator.next();
            for (Wave wave : waves) {
                if (Math.abs(obstacle.z - wave.z) < 2.5f) {
                    iterator.remove();
                    break;
                }
            }
        }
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

    private void updateWaveWarning() {
        int warning = 0;
        for (Wave wave : waves) {
            float warningDistance = 35f * wave.motionSpeed.multiplier;
            if (wave.z > -warningDistance && wave.z < -5f) {
                if (!wave.jumpable) {
                    warning = 2;
                    break;
                }
                warning = 1;
            }
        }
        waveWarning = warning;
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
        Iterator<Wave> waveIterator = waves.iterator();
        while (waveIterator.hasNext()) {
            if (waveIterator.next().z > DESPAWN_Z) {
                waveIterator.remove();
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
                    && Math.abs(obstacle.x - playerX) < obstacle.width * 0.5f + 0.28f;
            if (horizontalHit && playerY < obstacle.height - 0.15f) {
                gameOver();
                return;
            }
        }
    }

    private void checkWaveCollisions() {
        for (Wave wave : waves) {
            boolean horizontalHit = Math.abs(wave.z - PLAYER_Z) < (wave.depth + 0.5f) * 0.5f
                    && wave.coversX(playerX);
            if (horizontalHit && (!wave.jumpable || playerY < wave.height - 0.12f)) {
                gameOver();
                return;
            }
        }
    }

    private void gameOver() {
        state = State.GAME_OVER;
        jumpCharging = false;
        jumpChargeTime = 0f;
        waveWarning = 0;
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
        for (Wave wave : waves) {
            if (Math.abs(wave.z - z) < 5f) {
                return;
            }
        }
        boolean[] blocked = new boolean[LANE_COUNT];
        int obstacleCount = distance > 250f && random.nextFloat() < 0.45f ? 2 : 1;
        Obstacle.Kind[] kinds = Obstacle.Kind.values();
        for (int index = 0; index < obstacleCount; index++) {
            int lane = random.nextInt(LANE_COUNT);
            while (blocked[lane]) {
                lane = random.nextInt(LANE_COUNT);
            }
            blocked[lane] = true;
            Obstacle.Kind kind = kinds[random.nextInt(kinds.length)];
            float width;
            float height;
            float depth;
            switch (kind) {
                case PEPPER:
                    width = 0.62f;
                    height = 1.08f;
                    depth = 0.62f;
                    break;
                case GLASS:
                    width = 0.72f;
                    height = 0.88f;
                    depth = 0.72f;
                    break;
                case SALT:
                default:
                    width = 0.58f;
                    height = 0.92f;
                    depth = 0.58f;
                    break;
            }
            obstacles.add(new Obstacle(laneX(lane), z, width, height, depth, kind));
        }

        int freeLaneCount = 0;
        int lastFreeLane = 2;
        boolean[] coinPlaced = new boolean[LANE_COUNT];
        for (int lane = 0; lane < LANE_COUNT; lane++) {
            if (!blocked[lane]) {
                freeLaneCount++;
                lastFreeLane = lane;
                if (random.nextFloat() < 0.72f / COIN_DENSITY_DIVISOR) {
                    addCoin(lane, 0.75f, z);
                    coinPlaced[lane] = true;
                }
            }
        }
        if (freeLaneCount > 0 && rowCounter % (2 * COIN_DENSITY_DIVISOR) == 0
                && !coinPlaced[lastFreeLane]) {
            addCoin(lastFreeLane, 0.75f, z);
        }
        if (freeLaneCount > 0 && rowCounter % (3 * COIN_DENSITY_DIVISOR) == 0) {
            addCoin(lastFreeLane, 1.20f, z - 1.4f);
            addCoin(lastFreeLane, 1.55f, z - 2.8f);
        }
        rowCounter++;
    }

    void spawnWave(float z) {
        boolean fullWidth = random.nextBoolean();
        int firstLane = fullWidth ? 0 : random.nextInt(LANE_COUNT - 2);
        int laneCount = fullWidth ? LANE_COUNT : 3;
        MotionSpeed[] speeds = MotionSpeed.values();
        MotionSpeed motionSpeed = speeds[random.nextInt(speeds.length)];
        float phase = random.nextFloat() * 6.2831855f;
        waves.add(new Wave(firstLane, laneCount, z, phase, motionSpeed));
        Iterator<Obstacle> obstacleIterator = obstacles.iterator();
        while (obstacleIterator.hasNext()) {
            if (Math.abs(obstacleIterator.next().z - z) < 5f) {
                obstacleIterator.remove();
            }
        }
        Iterator<Coin> coinIterator = coinItems.iterator();
        while (coinIterator.hasNext()) {
            if (Math.abs(coinIterator.next().z - z) < 3f) {
                coinIterator.remove();
            }
        }
        spawnDistance = Math.max(spawnDistance, 7.5f);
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
        if (canJump()) {
            playerVelocityY = BASE_JUMP_VELOCITY;
            jumpCharging = false;
            jumpChargeTime = 0f;
        }
    }

    void startJumpCharge() {
        if (canJump()) {
            playerVelocityY = BASE_JUMP_VELOCITY;
            jumpCharging = true;
            jumpChargeTime = 0f;
        }
    }

    void endJumpCharge() {
        jumpCharging = false;
    }

    private boolean canJump() {
        return state == State.RUNNING && playerY == 0f && playerVelocityY == 0f;
    }

    void togglePause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
            endJumpCharge();
        } else if (state == State.PAUSED) {
            state = State.RUNNING;
        }
    }

    void pause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
            endJumpCharge();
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

    int getStepCount() {
        return stepCount;
    }

    int getWaveWarning() {
        return waveWarning;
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

    boolean isJumpCharging() {
        return jumpCharging;
    }

    float getJumpChargeTime() {
        return jumpChargeTime;
    }

    List<Coin> getCoinItems() {
        return coinItems;
    }

    List<Obstacle> getObstacles() {
        return obstacles;
    }

    List<Wave> getWaveItems() {
        return waves;
    }

    List<Particle> getParticles() {
        return particles;
    }
}
