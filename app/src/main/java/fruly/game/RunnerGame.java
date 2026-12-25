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
        SLOW(1.15f),
        NORMAL(1.30f),
        FAST(1.50f);

        final float multiplier;

        MotionSpeed(float multiplier) {
            this.multiplier = multiplier;
        }
    }

    static final int LANE_COUNT = 3;
    static final int CENTER_LANE = LANE_COUNT / 2;
    static final int COIN_DENSITY_DIVISOR = 3;
    static final float LANE_WIDTH = 1.35f;
    static final float TRACK_WIDTH = LANE_COUNT * LANE_WIDTH;
    static final float PLAYER_Z = 0f;
    static final float PLANK_LENGTH = 4f;
    static final float SPAWN_Z = -68f;
    static final float WAVE_SPAWN_Z = SPAWN_Z;
    static final float CAMERA_Y = 4.2f;
    static final float CAMERA_Z = 9.4f;
    static final float CAMERA_LOOK_Y = 0.7f;
    static final float CAMERA_LOOK_Z = -6f;
    static final float DESPAWN_Z = 8f;
    static final float STEP_DISTANCE = 2f;
    static final float BASE_JUMP_VELOCITY = 7.8f;
    static final float MAX_JUMP_CHARGE = 0.45f;
    static final float FAST_FALL_VELOCITY = -32f;
    static final float ROLL_DURATION = 0.65f;
    static final float SPEED_INCREASE_INTERVAL = 10f;
    static final float SPEED_INCREASE_STEP = 0.05f;
    static final float MATCHA_EFFECT_DURATION = 10f;
    static final float MATCHA_WAVE_DURATION = 3f;
    static final float MATCHA_WAVE_SPEED_MULTIPLIER = 1.2f;
    static final int GREEN_COIN_VALUE = 3;
    static final int MATCHA_SMOKE = 0xA7D66B;
    static final float FORK_PASS_HALF_WIDTH = LANE_WIDTH * .45f;
    static final int MATCHA_GREEN = 0x63D68B;
    static final float NEGATIVE_DESPAWN_Z = -90f;
    static final float PLAYER_HITBOX_CENTER_Y = 0.60f;
    static final float PLAYER_HITBOX_HALF_X = 0.38f;
    static final float PLAYER_HITBOX_HALF_Y = 0.25f;
    static final float PLAYER_HITBOX_HALF_Z = 0.32f;
    static final float COIN_HITBOX_RADIUS = 0.30f;
    static final float GROUND_COIN_Y = 0.75f;
    static final float JUMP_COIN_Y = 1.95f;
    static final float JUMP_COIN_HIGH_Y = 2.15f;
    static final int ARC_COIN_COUNT = 7;
    static final float ARC_COIN_SPACING = 0.8f;
    static final float ARC_COIN_MIN_Y = 3.35f;
    static final float ARC_COIN_PEAK_Y = 3.95f;
    static final float ARC_SPAWN_Z = SPAWN_Z - 12f;
    static final float ARC_SPAWN_INTERVAL = 42f;

    static final class Vec3 {
        final float x;
        final float y;
        final float z;

        Vec3(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    static final Vec3 PLAYER_HITBOX_HALF_EXTENTS = new Vec3(
            PLAYER_HITBOX_HALF_X,
            PLAYER_HITBOX_HALF_Y,
            PLAYER_HITBOX_HALF_Z
    );

    static final class Coin {
        final float x;
        final float y;
        final float phase;
        final boolean green;
        final int value;
        float z;

        Coin(float x, float y, float z, float phase) {
            this(x, y, z, phase, false);
        }

        Coin(float x, float y, float z, float phase, boolean green) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.phase = phase;
            this.green = green;
            value = green ? GREEN_COIN_VALUE : 1;
        }
    }

    static final class MatchaPickup {
        final float x;
        final float y;
        final float phase;
        float z;

        MatchaPickup(float x, float y, float z, float phase) {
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
            GLASS,
            FORKS
        }

        final float x;
        final float width;
        final float height;
        final float depth;
        final Kind kind;
        boolean rolledUnder;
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
        float previousZ;
        float matchaRedirectTime;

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
            previousZ = z;
            this.motionSpeed = motionSpeed;
            x = (firstLane + (laneCount - 1) * 0.5f - CENTER_LANE) * LANE_WIDTH;
            width = laneCount * LANE_WIDTH;
            jumpable = laneCount == LANE_COUNT;
            height = jumpable ? 0.85f : 5.2f;
            depth = jumpable ? 0.85f : 1.15f;
        }

        boolean coversX(float playerX) {
            return overlapsX(playerX, 0f);
        }

        boolean overlapsX(float centerX, float objectWidth) {
            float minimum = laneX(firstLane) - LANE_WIDTH * 0.5f;
            float maximum = laneX(firstLane + laneCount - 1) + LANE_WIDTH * 0.5f;
            float halfWidth = objectWidth * 0.5f;
            return centerX + halfWidth >= minimum - 0.20f
                    && centerX - halfWidth <= maximum + 0.20f;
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
    private final List<MatchaPickup> matchaItems = new ArrayList<>();
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();

    private volatile State state = State.READY;
    private volatile int coinCount;
    private volatile int stepCount;
    private volatile int waveWarning;
    private volatile int safeLane = -1;
    private volatile float matchaEffectTime;
    private volatile boolean matchaUnlocked;
    private float matchaSpawnTimer;
    private float matchaBubbleTimer;
    private int targetLane = CENTER_LANE;
    private float playerX;
    private float targetX;
    private float playerY;
    private float playerVelocityY;
    private volatile boolean jumpCharging;
    private float jumpChargeTime;
    private float rollTime;
    private boolean fastFalling;
    private float distance;
    private float stepDistance;
    private float speed = 10f;
    // Simulate in 10 ms ticks, independent of display refresh rate.
    private double pendingSeconds;
    private static final double STEP_SECONDS = 0.01;
    private float speedBonus;
    private float speedIncreaseTimer;
    private float runPhase;
    private float elapsed;
    private float spawnDistance = 8f;
    private float arcSpawnDistance = 24f;
    private float waveTimer = 2.5f;
    private float forkTimer = 9f;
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

    void setMatchaUnlocked(boolean unlocked) {
        matchaUnlocked = unlocked;
        if (!unlocked) {
            matchaItems.clear();
            matchaEffectTime = 0f;
        }
    }

    private void reset() {
        coinItems.clear();
        matchaItems.clear();
        obstacles.clear();
        waves.clear();
        particles.clear();
        coinCount = 0;
        stepCount = 0;
        waveWarning = 0;
        safeLane = -1;
        matchaEffectTime = 0f;
        matchaSpawnTimer = 8f;
        matchaBubbleTimer = 0f;
        targetLane = CENTER_LANE;
        playerX = laneX(targetLane);
        targetX = playerX;
        playerY = 0f;
        playerVelocityY = 0f;
        jumpCharging = false;
        jumpChargeTime = 0f;
        rollTime = 0f;
        fastFalling = false;
        distance = 0f;
        stepDistance = 0f;
        speed = 10f;
        pendingSeconds = 0;
        speedBonus = 0f;
        speedIncreaseTimer = 0f;
        runPhase = 0f;
        elapsed = 0f;
        spawnDistance = 8f;
        arcSpawnDistance = 24f;
        waveTimer = 2.5f;
        forkTimer = 9f;
        rowCounter = 0;
        introTime = 0f;
        waterX = playerX;
        waterZ = 3.4f;
        glassAngle = 0f;
        crumbTimer = 0.1f;
        for (int index = 0; index < 6; index++) {
            spawnRow(-14f - index * 10f);
        }
        spawnCoinArc(-26f);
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
        for (MatchaPickup matcha : matchaItems) {
            matcha.z -= 8f;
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
        float tip = clamp((introTime-.55f)/1.95f,0f,1f);
        glassAngle = 105f*tip*tip*(3f-2f*tip);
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
            for (MatchaPickup matcha : matchaItems) {
                matcha.z += introSpeed * delta;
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
        if (!(deltaSeconds > 0f)) return;
        pendingSeconds += Math.min(deltaSeconds, 0.05f);
        while (pendingSeconds + 1e-8 >= STEP_SECONDS && state == State.RUNNING) {
            pendingSeconds = Math.max(0, pendingSeconds - STEP_SECONDS);
            simulateStep((float) STEP_SECONDS);
        }
    }

    private void simulateStep(float delta) {
        elapsed += delta;
        rollTime = Math.max(0f, rollTime - delta);
        speedIncreaseTimer += delta;
        while (speedIncreaseTimer >= SPEED_INCREASE_INTERVAL) {
            speedIncreaseTimer -= SPEED_INCREASE_INTERVAL;
            speedBonus += SPEED_INCREASE_STEP;
        }
        speed = 10f + distance * 0.008f + speedBonus;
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
        updateMatchaEffect(delta);
        crumbTimer -= delta;
        if (crumbTimer <= 0f) {
            crumbTimer = 0.12f + random.nextFloat() * 0.08f;
            spawnCrumb();
        }

        if (playerY > 0f || playerVelocityY > 0f) {
            float gravity = jumpCharging ? 8f : 20f;
            float minimumVelocity = fastFalling ? FAST_FALL_VELOCITY : -22f;
            playerVelocityY = Math.max(minimumVelocity, playerVelocityY - gravity * delta);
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
                fastFalling = false;
            }
        }

        for (Coin coin : coinItems) {
            coin.z += traveled;
        }
        for (MatchaPickup matcha : matchaItems) {
            matcha.z += traveled;
        }
        for (Obstacle obstacle : obstacles) {
            obstacle.z += traveled;
        }
        for (Wave wave : waves) {
            wave.previousZ = wave.z;
            if (wave.matchaRedirectTime > 0f) {
                float redirectedDelta = Math.min(delta, wave.matchaRedirectTime);
                wave.z -= speed * MATCHA_WAVE_SPEED_MULTIPLIER * redirectedDelta;
                wave.matchaRedirectTime -= redirectedDelta;
                float normalDelta = delta - redirectedDelta;
                if (normalDelta > 0f) {
                    wave.z += speed * normalDelta * wave.motionSpeed.multiplier;
                }
            } else {
                wave.z += traveled * wave.motionSpeed.multiplier;
            }
        }
        clearWavePaths();
        clearRedirectedWaveCoins();
        clearRedirectedWaveObjects();
        updateParticles(delta);

        spawnDistance -= traveled;
        if (spawnDistance <= 0f) {
            spawnRow(SPAWN_Z);
            spawnDistance = 7.5f;
        }
        arcSpawnDistance -= traveled;
        if (arcSpawnDistance <= 0f) {
            spawnCoinArc(ARC_SPAWN_Z);
            arcSpawnDistance = ARC_SPAWN_INTERVAL;
        }
        waveTimer -= delta;
        if (waveTimer <= 0f) {
            spawnWave(WAVE_SPAWN_Z);
            waveTimer = 7f + random.nextFloat() * 5f;
        }
        forkTimer -= delta;
        if (forkTimer <= 0f) {
            spawnForks(SPAWN_Z);
            forkTimer = 12f + random.nextFloat() * 8f;
        }
        if (matchaUnlocked) {
            matchaSpawnTimer -= delta;
            if (matchaSpawnTimer <= 0f) {
                spawnMatcha(SPAWN_Z);
                matchaSpawnTimer = 12f + random.nextFloat() * 10f;
            }
        }
        updateWaveWarning();
        collectCoins();
        collectMatcha(traveled);
        checkObstacleCollisions(traveled);
        if (state == State.RUNNING) {
            checkWaveCollisions();
        }
        recycleObjects();
    }

    private void updateMatchaEffect(float delta) {
        if (matchaEffectTime <= 0f) {
            return;
        }
        matchaEffectTime = Math.max(0f, matchaEffectTime - delta);
        matchaBubbleTimer -= delta;
        while (matchaBubbleTimer <= 0f && matchaEffectTime > 0f) {
            spawnMatchaBubble();
            matchaBubbleTimer += 0.12f;
        }
    }

    private void spawnMatchaBubble() {
        particles.add(new Particle(
                playerX + (random.nextFloat() - 0.5f) * 0.65f,
                playerY + 0.35f + random.nextFloat() * 0.75f,
                PLAYER_Z + 0.25f,
                (random.nextFloat() - 0.5f) * 0.35f,
                0.35f + random.nextFloat() * 0.45f,
                0.25f + random.nextFloat() * 0.45f,
                0.65f + random.nextFloat() * 0.35f,
                MATCHA_GREEN
        ));
    }

    private void spawnMatchaBurst(float x, float y, float z, int count) {
        for (int index = 0; index < count; index++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            float particleSpeed = 1f + random.nextFloat() * 2.5f;
            particles.add(new Particle(
                    x,
                    y,
                    z,
                    (float) Math.cos(angle) * particleSpeed,
                    0.8f + random.nextFloat() * 2f,
                    (float) Math.sin(angle) * particleSpeed,
                    0.45f + random.nextFloat() * 0.45f,
                    MATCHA_GREEN
            ));
        }
    }

    private void consumeMatcha() {
        matchaEffectTime = 0f;
        matchaBubbleTimer = 0f;
    }

    // Small expanding puffs. Cosmetic effects must not alter course generation.
    private void smoke(float x, float y, float z) {
        for (int i=0; i<7; i++) {
            double angle = i * (2*Math.PI/7);
            float dx = (float)Math.cos(angle);
            float dz = (float)Math.sin(angle);
            particles.add(new Particle(x + dx*.08f, y, z + dz*.08f,
                    dx*.85f, .52f + (i%3)*.44f, dz*.85f,
                    .32f + (i%4)*.045f, MATCHA_SMOKE));
        }
    }

    private void addGreenCoin(float x, float z) {
        coinItems.add(new Coin(
                x,
                GROUND_COIN_Y,
                z,
                random.nextFloat() * 6.2831855f,
                true
        ));
    }

    private void clearWavePaths() {
        Iterator<Obstacle> iterator = obstacles.iterator();
        while (iterator.hasNext()) {
            Obstacle obstacle = iterator.next();
            for (Wave wave : waves) {
                boolean redirected = wave.matchaRedirectTime > 0f;
                // Do not trap a runner in the only escape lane as a fast wall catches a row.
                boolean escape = !redirected && !wave.jumpable && wave.z > -15f
                        && wave.z < 1f && Math.abs(obstacle.z-wave.z)<Math.max(3f,speed*.32f);
                if (escape || (Math.abs(obstacle.z - wave.z) < 2.5f
                        && wave.overlapsX(obstacle.x, obstacle.width))) {
                    if (redirected) {
                        addGreenCoin(obstacle.x, obstacle.z);
                        smoke(obstacle.x, .68f, obstacle.z);
                    }
                    iterator.remove();
                    break;
                }
            }
        }
    }

    private void clearRedirectedWaveCoins() {
        List<Coin> greenDrops = new ArrayList<>();
        Iterator<Coin> iterator = coinItems.iterator();
        while (iterator.hasNext()) {
            Coin coin = iterator.next();
            if (coin.green) {
                continue;
            }
            for (Wave wave : waves) {
                if (wave.matchaRedirectTime > 0f
                        && Math.abs(coin.z - wave.z) < 2.5f
                        && wave.coversX(coin.x)) {
                    iterator.remove();
                    smoke(coin.x, coin.y, coin.z);
                    greenDrops.add(new Coin(
                            coin.x,
                            coin.y,
                            coin.z,
                            coin.phase,
                            true
                    ));
                    break;
                }
            }
        }
        coinItems.addAll(greenDrops);
    }

    private void clearRedirectedWaveObjects() {
        List<Wave> destroyedWaves = new ArrayList<>();
        for (Wave source : waves) {
            if (source.matchaRedirectTime <= 0f || destroyedWaves.contains(source)) {
                continue;
            }
            for (Wave target : waves) {
                if (target == source || destroyedWaves.contains(target)) {
                    continue;
                }
                boolean overlapsX = Math.abs(source.x - target.x)
                        < (source.width + target.width) * 0.5f;
                if (overlapsX && Math.abs(source.z - target.z) < 2.5f) {
                    destroyedWaves.add(target);
                    smoke(target.x, target.height*.5f, target.z);
                    for (int lane = target.firstLane;
                            lane < target.firstLane + target.laneCount;
                            lane++) {
                        addGreenCoin(laneX(lane), target.z);
                    }
                }
            }
        }
        if (!destroyedWaves.isEmpty()) {
            waves.removeAll(destroyedWaves);
        }
        Iterator<MatchaPickup> iterator = matchaItems.iterator();
        while (iterator.hasNext()) {
            MatchaPickup matcha = iterator.next();
            for (Wave wave : waves) {
                if (wave.matchaRedirectTime > 0f
                        && Math.abs(matcha.z - wave.z) < 2.5f
                        && wave.coversX(matcha.x)) {
                    smoke(matcha.x, matcha.y, matcha.z);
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
            if (particle.color != MATCHA_GREEN && particle.color != MATCHA_SMOKE) {
                particle.velocityY -= 9f * delta;
            }
        }
    }

    private void updateWaveWarning() {
        waveWarning = 0;
        safeLane = -1;
        float nearest = Float.POSITIVE_INFINITY;
        for (Wave wave : waves) {
            if (wave.matchaRedirectTime > 0f || wave.z >= -.25f) continue;
            float distance = -wave.z / wave.motionSpeed.multiplier;
            if (distance >= Math.max(35f, speed*1.35f) || distance >= nearest) continue;
            nearest = distance;
            waveWarning = wave.jumpable ? 1 : 2;
            safeLane = wave.jumpable ? -1 : wave.firstLane == 0 ? LANE_COUNT-1 : 0;
        }
    }

    int getSafeLane() {
        return safeLane;
    }

    private void recycleObjects() {
        Iterator<Coin> coinIterator = coinItems.iterator();
        while (coinIterator.hasNext()) {
            Coin coin = coinIterator.next();
            if (coin.z > DESPAWN_Z || coin.z < NEGATIVE_DESPAWN_Z) {
                coinIterator.remove();
            }
        }
        Iterator<MatchaPickup> matchaIterator = matchaItems.iterator();
        while (matchaIterator.hasNext()) {
            MatchaPickup matcha = matchaIterator.next();
            if (matcha.z > DESPAWN_Z || matcha.z < NEGATIVE_DESPAWN_Z) {
                matchaIterator.remove();
            }
        }
        Iterator<Obstacle> obstacleIterator = obstacles.iterator();
        while (obstacleIterator.hasNext()) {
            Obstacle obstacle = obstacleIterator.next();
            if (obstacle.z > DESPAWN_Z || obstacle.z < NEGATIVE_DESPAWN_Z) {
                obstacleIterator.remove();
            }
        }
        Iterator<Wave> waveIterator = waves.iterator();
        while (waveIterator.hasNext()) {
            Wave wave = waveIterator.next();
            if (wave.z > DESPAWN_Z || wave.z < NEGATIVE_DESPAWN_Z) {
                waveIterator.remove();
            }
        }
    }

    static boolean sphereIntersectsBox(
            Vec3 sphereCenter,
            float radius,
            Vec3 boxCenter,
            Vec3 boxHalfExtents
    ) {
        float closestX = clamp(
                sphereCenter.x,
                boxCenter.x - boxHalfExtents.x,
                boxCenter.x + boxHalfExtents.x
        );
        float closestY = clamp(
                sphereCenter.y,
                boxCenter.y - boxHalfExtents.y,
                boxCenter.y + boxHalfExtents.y
        );
        float closestZ = clamp(
                sphereCenter.z,
                boxCenter.z - boxHalfExtents.z,
                boxCenter.z + boxHalfExtents.z
        );
        float deltaX = sphereCenter.x - closestX;
        float deltaY = sphereCenter.y - closestY;
        float deltaZ = sphereCenter.z - closestZ;
        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= radius * radius;
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private boolean hitsPlayer(float x, float y, float z, float radius) {
        return sphereIntersectsBox(
                new Vec3(x, y, z),
                radius,
                new Vec3(playerX, playerY + PLAYER_HITBOX_CENTER_Y, PLAYER_Z),
                PLAYER_HITBOX_HALF_EXTENTS
        );
    }

    private void collectCoins() {
        Iterator<Coin> iterator = coinItems.iterator();
        while (iterator.hasNext()) {
            Coin coin = iterator.next();
            if (hitsPlayer(coin.x, coin.y, coin.z, COIN_HITBOX_RADIUS)) {
                iterator.remove();
                coinCount += coin.value;
                spawnCoinParticles(coin);
            }
        }
    }

    // Also catch a complete crossing between two fixed simulation steps.
    private static boolean reachesPlayer(float before, float after, float halfDepth) {
        return Math.abs(after - PLAYER_Z) < halfDepth
                || (before <= PLAYER_Z - halfDepth && after >= PLAYER_Z + halfDepth);
    }

    private void collectMatcha(float traveled) {
        Iterator<MatchaPickup> iterator = matchaItems.iterator();
        while (iterator.hasNext()) {
            MatchaPickup matcha = iterator.next();
            boolean horizontalHit = reachesPlayer(matcha.z-traveled, matcha.z, .65f)
                    && Math.abs(matcha.x - playerX) < 0.62f;
            boolean verticalHit = Math.abs(playerY + 0.8f - matcha.y) < 0.95f;
            if (horizontalHit && verticalHit) {
                iterator.remove();
                matchaEffectTime = MATCHA_EFFECT_DURATION;
                matchaBubbleTimer = 0f;
                spawnMatchaBurst(matcha.x, matcha.y, matcha.z, 18);
            }
        }
    }

    private void checkObstacleCollisions(float traveled) {
        Iterator<Obstacle> iterator = obstacles.iterator();
        while (iterator.hasNext()) {
            Obstacle obstacle = iterator.next();
            float offset = Math.abs(obstacle.x - playerX);
            if (!reachesPlayer(obstacle.z-traveled, obstacle.z, .55f)
                    || offset >= obstacle.width*.5f + .28f) continue;

            // Resolve evasions before spending the single-use shield.
            if (obstacle.kind == Obstacle.Kind.FORKS) {
                if (isRolling() && offset < FORK_PASS_HALF_WIDTH && playerY <= .05f) {
                    obstacle.rolledUnder = true;
                    continue;
                }
            } else if (playerY >= obstacle.height - .15f) {
                continue;
            }
            if (matchaEffectTime <= 0f) {
                gameOver();
                return;
            }
            iterator.remove();
            consumeMatcha();
            smoke(obstacle.x, .68f, obstacle.z);
        }
    }

    private void checkWaveCollisions() {
        for (Wave wave : waves) {
            boolean horizontalHit = reachesPlayer(wave.previousZ, wave.z, (wave.depth + .5f) * .5f)
                    && wave.coversX(playerX);
            if (horizontalHit && (!wave.jumpable || playerY < wave.height - 0.12f)) {
                if (wave.matchaRedirectTime > 0f) {
                    continue;
                }
                if (matchaEffectTime > 0f) {
                    wave.matchaRedirectTime = MATCHA_WAVE_DURATION;
                    wave.z = Math.min(wave.z, PLAYER_Z) - .65f;
                    consumeMatcha();
                    spawnMatchaBurst(wave.x, wave.height * 0.6f, wave.z, 24);
                    continue;
                }
                gameOver();
                return;
            }
        }
    }

    private void gameOver() {
        state = State.GAME_OVER;
        jumpCharging = false;
        jumpChargeTime = 0f;
        rollTime = 0f;
        fastFalling = false;
        waveWarning = 0;
        safeLane = -1;
        matchaEffectTime = 0f;
        matchaBubbleTimer = 0f;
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
                    0.45f + random.nextFloat() * 0.35f,
                    coin.green ? MATCHA_GREEN : 0xFFD95A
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
        Obstacle.Kind[] kinds = {
                Obstacle.Kind.SALT,
                Obstacle.Kind.PEPPER,
                Obstacle.Kind.GLASS
        };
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
                    width = 1.02f;
                    height = 1.36f;
                    depth = 1.02f;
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
        int lastFreeLane = CENTER_LANE;
        boolean[] coinPlaced = new boolean[LANE_COUNT];
        for (int lane = 0; lane < LANE_COUNT; lane++) {
            if (!blocked[lane]) {
                freeLaneCount++;
                lastFreeLane = lane;
                if (random.nextFloat() < 0.72f / COIN_DENSITY_DIVISOR) {
                    addCoin(lane, GROUND_COIN_Y, z);
                    coinPlaced[lane] = true;
                }
            }
        }
        if (freeLaneCount > 0 && rowCounter % (2 * COIN_DENSITY_DIVISOR) == 0
                && !coinPlaced[lastFreeLane]) {
            addCoin(lastFreeLane, GROUND_COIN_Y, z);
        }
        if (freeLaneCount > 0 && rowCounter % (3 * COIN_DENSITY_DIVISOR) == 0) {
            addCoin(lastFreeLane, JUMP_COIN_Y, z - 1.4f);
            addCoin(lastFreeLane, JUMP_COIN_HIGH_Y, z - 2.8f);
        }
        rowCounter++;
    }

    void spawnForks(float z) {
        for (Wave wave : waves) {
            if (Math.abs(wave.z - z) < 5f) {
                return;
            }
        }
        for (Obstacle obstacle : obstacles) {
            if (Math.abs(obstacle.z - z) < 4f) {
                return;
            }
        }
        int middleLane = CENTER_LANE;
        obstacles.add(new Obstacle(
                laneX(middleLane),
                z,
                LANE_WIDTH * 3f,
                2.5f,
                0.9f,
                Obstacle.Kind.FORKS
        ));
    }

    void spawnMatcha(float z) {
        if (!matchaUnlocked) {
            return;
        }
        int lane = random.nextInt(LANE_COUNT);
        float x = laneX(lane);
        for (MatchaPickup matcha : matchaItems) {
            if (Math.abs(matcha.z - z) < 4f) {
                return;
            }
        }
        for (Obstacle obstacle : obstacles) {
            if (Math.abs(obstacle.z - z) < 3f && Math.abs(obstacle.x - x) < 1f) {
                return;
            }
        }
        for (Wave wave : waves) {
            if (Math.abs(wave.z - z) < 5f && wave.coversX(x)) {
                return;
            }
        }
        matchaItems.add(new MatchaPickup(
                x,
                0.85f,
                z,
                random.nextFloat() * 6.2831855f
        ));
    }

    void spawnWave(float z) {
        boolean fullWidth = random.nextBoolean();
        int laneCount = fullWidth ? LANE_COUNT : LANE_COUNT - 1;
        int firstLane = fullWidth ? 0 : random.nextInt(LANE_COUNT - laneCount + 1);
        MotionSpeed[] speeds = MotionSpeed.values();
        MotionSpeed motionSpeed = speeds[random.nextInt(speeds.length)];
        float phase = random.nextFloat() * 6.2831855f;
        Wave wave = new Wave(firstLane, laneCount, z, phase, motionSpeed);
        waves.add(wave);
        Iterator<Obstacle> obstacleIterator = obstacles.iterator();
        while (obstacleIterator.hasNext()) {
            Obstacle obstacle = obstacleIterator.next();
            if (Math.abs(obstacle.z - z) < 5f
                    && wave.overlapsX(obstacle.x, obstacle.width)) {
                obstacleIterator.remove();
            }
        }
        Iterator<Coin> coinIterator = coinItems.iterator();
        while (coinIterator.hasNext()) {
            Coin coin = coinIterator.next();
            if (Math.abs(coin.z - z) < 3f && wave.coversX(coin.x)) {
                coinIterator.remove();
            }
        }
        Iterator<MatchaPickup> matchaIterator = matchaItems.iterator();
        while (matchaIterator.hasNext()) {
            MatchaPickup matcha = matchaIterator.next();
            if (Math.abs(matcha.z - z) < 4f && wave.coversX(matcha.x)) {
                matchaIterator.remove();
            }
        }
        spawnDistance = Math.max(spawnDistance, 7.5f);
    }

    private void addCoin(int lane, float y, float z) {
        coinItems.add(new Coin(laneX(lane), y, z, random.nextFloat() * 6.2831855f));
    }

    void spawnCoinArc(float z) {
        int firstLane = random.nextInt(LANE_COUNT);
        for (int offset = 0; offset < LANE_COUNT; offset++) {
            int lane = (firstLane + offset) % LANE_COUNT;
            if (isArcLaneClear(lane, z)) {
                spawnCoinArc(lane, z);
                return;
            }
        }
    }

    void spawnCoinArc(int lane, float z) {
        if (lane < 0 || lane >= LANE_COUNT) {
            throw new IllegalArgumentException("Voie d’arc invalide");
        }
        for (int index = 0; index < ARC_COIN_COUNT; index++) {
            float progress = index / (float) (ARC_COIN_COUNT - 1);
            float height = ARC_COIN_MIN_Y
                    + (ARC_COIN_PEAK_Y - ARC_COIN_MIN_Y)
                    * (float) Math.sin(progress * Math.PI);
            addCoin(lane, height, z - index * ARC_COIN_SPACING);
        }
    }

    private boolean isArcLaneClear(int lane, float z) {
        float x = laneX(lane);
        float minimumZ = z - (ARC_COIN_COUNT - 1) * ARC_COIN_SPACING - 1f;
        float maximumZ = z + 1f;
        for (Obstacle obstacle : obstacles) {
            if (obstacle.z >= minimumZ
                    && obstacle.z <= maximumZ
                    && Math.abs(obstacle.x - x) < obstacle.width * 0.5f + 0.45f) {
                return false;
            }
        }
        for (Wave wave : waves) {
            if (wave.z >= minimumZ - wave.depth
                    && wave.z <= maximumZ + wave.depth
                    && wave.coversX(x)) {
                return false;
            }
        }
        for (Coin coin : coinItems) {
            if (coin.z >= minimumZ
                    && coin.z <= maximumZ
                    && Math.abs(coin.x - x) < 0.01f) {
                return false;
            }
        }
        for (MatchaPickup matcha : matchaItems) {
            if (matcha.z >= minimumZ
                    && matcha.z <= maximumZ
                    && Math.abs(matcha.x - x) < 0.01f) {
                return false;
            }
        }
        return true;
    }

    void slideDown() {
        if (state != State.RUNNING) {
            return;
        }
        if (playerY > 0f || playerVelocityY > 0f) {
            fastFalling = true;
            playerVelocityY = FAST_FALL_VELOCITY;
            jumpCharging = false;
            jumpChargeTime = 0f;
        } else if (rollTime <= 0f) {
            rollTime = ROLL_DURATION;
            fastFalling = false;
        }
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
        return state == State.RUNNING && playerY == 0f && playerVelocityY == 0f && rollTime <= 0f;
    }

    boolean isRolling() {
        return rollTime > 0f;
    }

    float getRollTime() {
        return rollTime;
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
        return (lane - CENTER_LANE) * LANE_WIDTH;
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

    float getMatchaEffectTime() {
        return matchaEffectTime;
    }

    boolean isMatchaUnlocked() {
        return matchaUnlocked;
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

    float getPlayerVelocityY() {
        return playerVelocityY;
    }

    boolean isFastFalling() {
        return fastFalling;
    }

    float getDistance() {
        return distance;
    }

    float getSpeed() {
        return speed;
    }

    float getSpeedBonus() {
        return speedBonus;
    }

    float getSpeedIncreaseTimer() {
        return speedIncreaseTimer;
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

    List<MatchaPickup> getMatchaItems() {
        return matchaItems;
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
