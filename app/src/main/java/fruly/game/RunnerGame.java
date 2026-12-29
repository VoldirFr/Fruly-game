package fruly.game;

import fruly.game.MatchaProduct.Kind;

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
    static final float LANE_WIDTH = 1.35f;
    static final float TRACK_WIDTH = LANE_COUNT * LANE_WIDTH;
    static final float PLAYER_Z = 0f;
    static final float PLANK_LENGTH = 4f;
    // Keep the full warning window even at the speed cap.
    static final float SPAWN_Z = -80f;
    static final float KITCHEN_CUE = 1.32f;
    static final float KITCHEN_START = 1.26f;
    static final float WAVE_SPAWN_Z = SPAWN_Z;
    static final float CAMERA_Y = 4.2f;
    static final float CAMERA_Z = 9.4f;
    static final float CAMERA_LOOK_Y = 0.7f;
    static final float CAMERA_LOOK_Z = -6f;
    static final float DESPAWN_Z = 8f;
    static final float MAX_SPEED = 60f;
    // 100 physics ticks per second, 20 ticks per base step, in tenths.
    private static final int STEP_UNITS = 200;
    static final float BASE_JUMP_VELOCITY = 7.8f;
    static final float MAX_JUMP_CHARGE = 0.45f;
    static final float FAST_FALL_VELOCITY = -32f;
    static final float ROLL_DURATION = 0.65f;
    static final float SPEED_INCREASE_INTERVAL = 10f;
    static final float SPEED_INCREASE_STEP = 0.05f;
    static final float SALT_HEIGHT = 2.62f * .90f;
    private float matchaDuration = MatchaProduct.seconds(1);
    private float bucketDuration = MatchaProduct.seconds(1);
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
    static final float COIN_HITBOX_RADIUS = 0.34f;
    static final float GROUND_COIN_Y = 0.75f;
    static final float JUMP_COIN_Y = 1.95f;
    enum Pattern { TRAIN, ACROSS, SHORT, LONG }
    private static final float TAP_GRAVITY=20f, HELD_GRAVITY=8f;
    private static final float ACCELERATION=.008f;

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
        float x, y;
        final float phase;
        boolean air;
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

    // All laboratory items use the same lane, lifetime and collection rules.
    static final class MatchaPickup {
        boolean air;
        Kind bonus = Kind.MATCHA;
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
            PEPPER, SALT_LONG, PEPPER_CROSS,
            CROUTON,
            FORKS, TOAST, TAP, PIN, KNIFE, MIXER, PLATES, ICE_WAVE
        }

        final float x;
        final float width;
        final float height;
        final float depth;
        final Kind kind;
        boolean rolledUnder;
        int knifeMask;
        int brokenLane=-1;
        static final int SLICES=6;
        static float toastProgress(float t,int slice) {
            return clamp((t-.28f*slice)/.55f,0,1);
        }
        int toastCount(float speed) {
            int n=0;
            while(n<SLICES && toastProgress((KITCHEN_START-eta(speed))/.64f,n)>=1) n++;
            return n;
        }
        boolean rackLeader;
        int pinDirection=1;
        float pinTravel, pinDelta;
        float z;

        static Obstacle kitchen(Kind kind,float x,float z) {
            switch(kind) {
                case KNIFE: return new Obstacle(x,z,1.08f,4.12f,.34f,kind);
                case MIXER: return new Obstacle(0,z,TRACK_WIDTH,4.7f,.9f,kind);
                case PLATES: return new Obstacle(x,z,1.17f,4.08f,1.17f,kind);
                case TOAST: return new Obstacle(x,z,1.08f,1.2f,1.24f,kind);
                case TAP: return new Obstacle(x,z,.81f,4.35f,.81f,kind);
                case PIN: return new Obstacle(0,z,TRACK_WIDTH,1.04f,1.04f,kind);
                default: throw new IllegalArgumentException("Obstacle de cuisine inconnu");
            }
        }

        boolean kitchenEvent() { return kind==Kind.TOAST || kind==Kind.TAP || kind==Kind.PIN ||
                kind==Kind.KNIFE || kind==Kind.MIXER || kind==Kind.PLATES; }
        boolean across() { return kind==Kind.PEPPER_CROSS || kind==Kind.PIN || kind==Kind.MIXER; }
        float eta(float speed) { return -z/Math.max(1f,speed); }
        float deployment(float speed) {
            return clamp((KITCHEN_START-eta(speed))/.64f,0f,1f);
        }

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
        float redirectSpeed;

        float strength() {
            if (matchaRedirectTime <= 0f) return 1f;
            float t = Math.min(1f, matchaRedirectTime / .85f);
            return t*t*(3f-2f*t);
        }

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
    private int stepUnits;
    private float speed = 10f;
    // Simulate in 10 ms ticks, independent of display refresh rate.
    private double pendingSeconds;
    private static final double STEP_SECONDS = 0.01;
    private float speedBonus;
    private float speedIncreaseTimer;
    private float runPhase;
    private float elapsed;
    private float spawnDistance = 8f;
    private float nextPattern;
    private float waveTimer = 2.5f;
    private float kitchenTimer;
    private Obstacle.Kind nextKitchen;
    private volatile String kitchenWarning;
    String getKitchenWarning() { return kitchenWarning; }

    private float forkTimer = 9f;

    private float introTime;
    private float waterX;
    private float waterZ;
    static final float FLOAT_SECONDS = 3.6f;
    private volatile float lossTime;
    private float lossFront;
    private int escapeLane;
    private float glassAngle;
    private float crumbTimer;

    RunnerGame() {
        this(new Random());
    }

    RunnerGame(Random random) {
        this.random = random;
        reset();
    }

    private boolean bucketUnlocked;
    private float bucketSpawnTimer;
    private volatile float bucketTime;

    private int freezeLevel,flightLevel;
    private volatile int frozen, flying;
    private int descent,flightTotal,landingGuard,punchTicks,airTick,airLane,airBranch;
    private float freezeTimer,flightTimer,takeoffY;
    private static final float SKY=5.55f;
    private static final int DESCENT=52;
    static final int ICE=0x94EFFF;
    private final List<IceShot> shots=new ArrayList<>();
    private static final Kind[] REWARDS={Kind.MATCHA,Kind.BUCKET,Kind.VEGAN,Kind.NO_SUGAR,Kind.FREEZE};
    private final float[] skyDistance=new float[100*MatchaProduct.seconds(MatchaProduct.MAX_LEVEL)+1];
    private int prizeTick,prizeLane;
    private Kind prize;
    private boolean prizePlaced;
    private int veganPower;

    int freezeSeconds() { return (frozen+99)/100; }
    int flightSeconds() { return (flying+99)/100; }
    boolean airborne() { return flying>0 || descent>0; }
    float flightBlend() { return !airborne()?0:Math.min(1,playerY/SKY); }
    float punch() { return (float)Math.sin(Math.PI*punchTicks/26f); }
    List<IceShot> shots() { return shots; }

    private void takeOff() {
        flightTotal=flying=100*MatchaProduct.seconds(flightLevel);
        takeoffY=playerY;
        playerVelocityY=rollTime=jumpChargeTime=0;
        jumpCharging=fastFalling=false;
        descent=landingGuard=0;
        airTick=49;
        airLane=targetLane;
        airBranch=0;
        prizeTick=flightTotal-18;
        prizeLane=random.nextInt(LANE_COUNT);
        prize=null;
        int options=0;
        for(Kind kind:REWARDS) {
            boolean owned=kind==Kind.MATCHA?matchaUnlocked:kind==Kind.BUCKET?bucketUnlocked:
                    kind==Kind.VEGAN?veganLevel>0:kind==Kind.NO_SUGAR?sugarLevel>0:freezeLevel>0;
            if(owned && random.nextInt(++options)==0) prize=kind;
        }
        prizePlaced=false;
        // Predict the exact fixed-step travel, including speed caps and boosts.
        float d=distance,bonus=speedBonus,timer=speedIncreaseTimer;
        for(int i=1;i<=flightTotal;i++) {
            timer+=.01f;
            if(timer>=SPEED_INCREASE_INTERVAL) {
                timer-=SPEED_INCREASE_INTERVAL;
                bonus+=SPEED_INCREASE_STEP;
            }
            d+=.01f*Math.min(MAX_SPEED,10f+d*ACCELERATION+bonus);
            skyDistance[i]=d-distance;
        }
    }

    private void updateFlight() {
        if(flying>0) {
            flying--;
            int age=flightTotal-flying;
            playerY=takeoffY+(SKY-takeoffY)*CharacterAnimation.smoothStep(age/42f);
            // Branches of six coins. Keep every new path within one swipe.
            while(airTick<prizeTick-20 && skyDistance[airTick]-skyDistance[age]<=45f) {
                if(airBranch%6==0 && airBranch!=0)
                    airLane=airLane==CENTER_LANE?(random.nextBoolean()?0:2):CENTER_LANE;
                float z=skyDistance[age]-skyDistance[airTick];
                skyCoin(airLane,z);
                airTick+=14;
                airBranch++;
            }
            if(prize!=null && !prizePlaced && age>=prizeTick-105 && skyDistance[prizeTick]-skyDistance[age]<=64) {
                MatchaPickup reward=new MatchaPickup(laneX(prizeLane),SKY+1.31f,
                        skyDistance[age]-skyDistance[prizeTick],0);
                reward.bonus=prize;
                reward.air=true;
                matchaItems.add(reward);
                prizePlaced=true;
            }
            if(flying==0) descent=DESCENT;
        } else if(descent>0) {
            playerY=SKY*CharacterAnimation.smoothStep((float)--descent/DESCENT);
            // Reserve the entire landing before the fruit drops through a tall row.
            float clearance=speed*(.85f+.01f*descent);
            for(Iterator<Obstacle> it=obstacles.iterator();it.hasNext();) {
                Obstacle o=it.next();
                if(o.z+o.depth*.5f>=-clearance) it.remove();
            }
            for(Iterator<Wave> it=waves.iterator();it.hasNext();) {
                Wave w=it.next();
                if(w.matchaRedirectTime==0 && w.z+w.depth*.5f>=-clearance*w.motionSpeed.multiplier) it.remove();
            }
            if(descent==0) landingGuard=85;
        }
    }

    private void skyCoin(int lane,float z) {
        Coin c=new Coin(laneX(lane),SKY+.8f,z,airBranch*.41f);
        c.air=true;
        coinItems.add(c);
    }

    static final class IceShot {
        final Obstacle source;
        final Obstacle target;
        final float duration;
        float age,x,y,z;
        final float returnZ;
        IceShot(Obstacle from,Obstacle to,float speed) {
            source=from;
            target=to;
            x=from.x; z=from.z; y=from.kind==Obstacle.Kind.PIN?.52f:.92f;
            duration=to==null?.55f:Math.max(.01f,Math.min(.46f,-to.z*.66f/speed));
            returnZ=to==null?-35f:to.z+speed*duration;
        }
    }

    private void launch(Obstacle source) {
        Obstacle next=null;
        for(Obstacle o:obstacles) {
            if(o==source || o.z>=Math.min(-.4f,source.z-.06f) || o.rolledUnder) continue;
            boolean reserved=false;
            for(IceShot shot:shots) if(shot.target==o) reserved=true;
            if(reserved) continue;
            if(next==null || o.z>next.z || (o.z==next.z && Math.abs(o.x-source.x)<Math.abs(next.x-source.x))) next=o;
        }
        punchTicks=26;
        shots.add(new IceShot(source,next,speed));
        iceBurst(source.x,1,source.z,8);
    }

    private void updateShots(float dt) {
        for(Iterator<IceShot> it=shots.iterator();it.hasNext();) {
            IceShot s=it.next();
            s.age+=dt;
            float t=Math.min(1,s.age/s.duration);
            float x=s.target==null?s.source.x:s.target.x;
            float z=s.target==null?-35f:s.target.z;
            boolean rolling=s.source.kind==Obstacle.Kind.PIN;
            s.x=rolling?0:s.source.x+(x-s.source.x)*t;
            // A rolling pin must never turn around as its target approaches.
            float end=rolling && t<1?s.returnZ:z;
            s.z=s.source.z+(end-s.source.z)*t;
            s.y=rolling?.52f:.92f+4.4f*t*(1-t);
            if(t>=1) {
                if(s.target!=null && obstacles.remove(s.target))
                    iceBurst(x,Math.min(2,s.target.height*.55f),z,26);
                iceBurst(s.x,s.y,s.z,24);
                it.remove();
            }
        }
    }

    private void iceBurst(float x,float y,float z,int count) {
        for(int i=0;i<count;i++) {
            float a=i*2.39996f, r=2.2f+i%5;
            particles.add(new Particle(x,y,z,r*(float)Math.cos(a),1.2f+i%6,
                    r*(float)Math.sin(a)+speed*.26f,.37f+.05f*(i%6),ICE));
        }
    }

    private int sugarLevel;
    private float sugarTimer;
    private volatile int sugarRemaining;
    int sugarSeconds() { return (sugarRemaining+99)/100; }

    private int veganLevel;
    private float veganTimer;
    private volatile int veganRemaining;

    void setBonusLevels(int matcha, int bucket, int vegan, int sugar) {
        setBonusLevels(matcha,bucket,vegan,sugar,0,0);
    }
    void setBonusLevels(int matcha,int bucket,int vegan,int sugar,int freeze,int flight) {
        freezeLevel=freeze;
        flightLevel=flight;
        veganPower=vegan;
        sugarLevel = sugar;
        veganLevel = vegan;
        matchaDuration = MatchaProduct.seconds(matcha);
        bucketDuration = MatchaProduct.seconds(bucket);
        setMatchaUnlocked(matcha > 0);
        setBucketUnlocked(bucket > 0);
    }

    void setBucketUnlocked(boolean owned) { bucketUnlocked = owned; }
    int veganSeconds() { return (veganRemaining+99)/100; }
    int veganLevel() { return veganPower; }
    float getBucketTime() { return bucketTime; }

    void setMatchaUnlocked(boolean unlocked) {
        matchaUnlocked = unlocked;
        if (!unlocked) {
            Iterator<MatchaPickup> it = matchaItems.iterator();
            while (it.hasNext()) if (it.next().bonus==Kind.MATCHA) it.remove();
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
        shots.clear();
        frozen=flying=descent=landingGuard=punchTicks=0;
        freezeTimer=4.5f;
        flightTimer=13f;
        sugarTimer = 10f;
        sugarRemaining = 0;
        veganTimer = 6f;
        veganRemaining = 0;
        bucketSpawnTimer = 4f;
        bucketTime = 0f;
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
        stepUnits = 0;
        speed = 10f;
        pendingSeconds = 0;
        speedBonus = 0f;
        speedIncreaseTimer = 0f;
        runPhase = 0f;
        elapsed = 0f;
        spawnDistance = 8f;
        nextPattern = 14f;
        waveTimer = 2.5f;
        forkTimer = 9f;
        kitchenTimer=1.5f;
        nextKitchen=Obstacle.Kind.KNIFE;
        kitchenWarning=null;

        introTime = 0f;
        waterX = playerX;
        lossTime = 0f;
        escapeLane = CENTER_LANE;
        waterZ = 3.4f;
        glassAngle = 0f;
        crumbTimer = 0.1f;
        for(float z=-14f;z>SPAWN_Z;z-=rowGap(z)) spawnRow(z);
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
            lossTime = Math.min(FLOAT_SECONDS, lossTime + delta);
            // The front passes the runner first, then spreads along the whole table.
            waterZ = lossFront - 10f*lossTime - 48f*CharacterAnimation.smoothStep(lossTime/2.5f);
            waterX *= Math.max(0,1f-3f*delta);
            updateParticles(delta);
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
        glassAngle = TipMotion.angle(introTime);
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
        speed = Math.min(MAX_SPEED, 10f + distance * ACCELERATION + speedBonus);
        float traveled = speed * delta;
        distance += traveled;
        if(frozen>0) frozen--;
        if(punchTicks>0) punchTicks--;
        if(landingGuard>0) landingGuard--;
        stepUnits += veganRemaining > 0 ? MatchaProduct.tenths(veganPower) : 10;
        if (veganRemaining > 0) veganRemaining--;
        if (sugarRemaining > 0) sugarRemaining--;
        if (stepUnits >= STEP_UNITS) {
            stepUnits -= STEP_UNITS;
            stepCount++;
        }
        runPhase += delta * (6f + speed * 0.4f);
        playerX += (targetX - playerX) * Math.min(1f, delta * 12f);
        waterX += (playerX - waterX) * Math.min(1f, delta * 2.8f);
        waterZ = 2.2f + (float) Math.sin(elapsed * 1.8f) * 0.12f;
        updateMatchaEffect(delta);
        bucketTime = Math.max(0f, bucketTime-delta);
        if (bucketTime < .0005f) bucketTime = 0f;
        crumbTimer -= delta;
        if (!airborne() && crumbTimer <= 0f) {
            crumbTimer = 0.12f + random.nextFloat() * 0.08f;
            spawnCrumb();
        }

        if (!airborne() && (playerY > 0f || playerVelocityY > 0f)) {
            float gravity = jumpCharging ? HELD_GRAVITY : TAP_GRAVITY;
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
        for (Obstacle o : obstacles) {
            if (o.kind==Obstacle.Kind.PIN) rollPin(o,delta);
        }
        Iterator<Wave> moving = waves.iterator();
        while (moving.hasNext()) {
            Wave wave = moving.next();
            wave.previousZ = wave.z;
            if (wave.matchaRedirectTime > 0f) {
                if (wave.redirectSpeed == 0f) {
                    wave.redirectSpeed = Math.min(speed*MATCHA_WAVE_SPEED_MULTIPLIER,
                            (wave.z-SPAWN_Z)/(MATCHA_WAVE_DURATION-.425f));
                }
                wave.z -= wave.redirectSpeed * wave.strength() * delta;
                wave.matchaRedirectTime = Math.max(0f, wave.matchaRedirectTime-delta);
                if (wave.matchaRedirectTime < .0005f) {
                    wave.matchaRedirectTime = 0f;
                    moving.remove();
                }
            } else {
                wave.z += traveled * wave.motionSpeed.multiplier;
            }
        }
        updateShots(delta);
        clearRedirectedWaveObstacles();
        clearRedirectedWaveCoins();
        clearRedirectedWaveObjects();
        updateParticles(delta);

        if(sugarRemaining==0) kitchenTimer-=delta;
        spawnDistance -= traveled;
        if (spawnDistance <= 0f) {
            int rowsBefore = obstacles.size(), coinsBefore = coinItems.size();
            boolean forkPlaced = false;
            if (sugarRemaining==0 && forkTimer <= delta) {
                spawnForks(SPAWN_Z);
                forkPlaced = obstacles.size()>rowsBefore;
                if (forkPlaced) forkTimer = 12f + random.nextFloat()*8f;
            } else {
                spawnRow(SPAWN_Z);
            }
            // A protected landing or fork exit can end between two scheduled rows.
            // Retry soon instead of losing an entire interval. Keep the fractional step.
            boolean placed = obstacles.size()!=rowsBefore || coinItems.size()!=coinsBefore;
            if (forkPlaced) {
                // A fast runner may recycle the fork before its recovery zone ends.
                spawnDistance = forkRecovery(SPAWN_Z);
            } else {
                float gap = rowGap(SPAWN_Z);
                float retry = Math.max(.085f, .65f - distance*.0005f);
                spawnDistance += placed ? gap : Math.min(gap,speed*retry);
            }
        }
        if (sugarRemaining==0) waveTimer -= delta;
        if (waveTimer <= 0f) {
            int before = waves.size();
            spawnWave(WAVE_SPAWN_Z);
            waveTimer = waves.size()==before ? .32f : 5f + random.nextFloat() * 3.5f;
        }
        if (sugarRemaining==0) forkTimer -= delta;
        // Half the original pickup rate. Durations and physics still use real time.
        float spawnDelta=.5f*delta;
        if (matchaUnlocked) {
            matchaSpawnTimer -= spawnDelta;
            if (matchaSpawnTimer <= 0f) {
                spawnMatcha(SPAWN_Z);
                matchaSpawnTimer = 12f + random.nextFloat()*10f;
            }
        }
        if (bucketUnlocked && (bucketSpawnTimer -= spawnDelta) <= 0f) {
            bucketSpawnTimer = spawnPickup(SPAWN_Z,Kind.BUCKET) ? 15f + random.nextFloat()*7f : .55f;
        }
        if (veganLevel>0 && (veganTimer-=spawnDelta)<=0f) {
            veganTimer = spawnPickup(SPAWN_Z,Kind.VEGAN) ? 15f+random.nextFloat()*7f : .55f;
        }
        if (sugarLevel>0 && (sugarTimer-=spawnDelta)<=0f) {
            sugarTimer = spawnPickup(SPAWN_Z,Kind.NO_SUGAR) ? 15f+random.nextFloat()*7f : .55f;
        }
        if(!airborne()) {
            if(freezeLevel>0 && (freezeTimer-=spawnDelta)<=0)
                freezeTimer=spawnPickup(SPAWN_Z,Kind.FREEZE)?16+random.nextFloat()*8:.55f;
            if(flightLevel>0 && (flightTimer-=spawnDelta)<=0)
                flightTimer=spawnPickup(SPAWN_Z,Kind.FLIGHT)?25+random.nextFloat()*9:.55f;
        }
        updateFlight();
        collectLabPickups(traveled);
        collectCoins(traveled);
        if(!airborne() && landingGuard==0) {
            checkObstacleCollisions(traveled);
            if(state==State.RUNNING) checkWaveCollisions();
        }
        recycleObjects();
        if(airborne()) {
            waveWarning=0;
            kitchenWarning=flying>0 && prizePlaced && flightTotal-flying<=prizeTick?
                    (prizeLane==0?"BONUS À GAUCHE":prizeLane==1?"BONUS AU CENTRE":"BONUS À DROITE"):null;
        } else if(state==State.RUNNING) updateWaveWarning();
    }

    private void updateMatchaEffect(float delta) {
        if (matchaEffectTime <= 0f) {
            return;
        }
        matchaEffectTime = Math.max(0f, matchaEffectTime - delta);
        if (matchaEffectTime < .0005f) matchaEffectTime = 0f;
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

    // Approximate the silhouette with coin-sized cells. Crossed forks use
    // diagonals rather than a solid rectangle, with one shared centre.
    private void convertObstacle(Obstacle o) {
        if (o.kind==Obstacle.Kind.FORKS) {
            for (int i=-2;i<=2;i++) {
                float x=o.x+i*LANE_WIDTH/2f;
                greenAt(x,1.56f+i*.51f,o.z);
                if (i!=0) greenAt(x,1.56f-i*.51f,o.z);
            }
            return;
        }
        if(o.kind==Obstacle.Kind.TOAST) {
            for(int layer=0;layer<2;layer++) for(int row=-1;row<=1;row+=2)
                greenAt(o.x,.32f+layer*.6f,o.z+row*.31f);
            return;
        }
        int nx=o.across() ? 2*LANE_COUNT-1 : Math.max(1,Math.round(o.width/.78f));
        float base=o.kind==Obstacle.Kind.MIXER?1.12f:0;
        int ny=Math.max(1,Math.round((o.height-base)/.75f));
        int nz=Math.max(1,Math.round(o.depth/.8f));
        for (int i=0;i<nx;i++) for (int j=0;j<ny;j++) for (int k=0;k<nz;k++) {
            float x=o.across() ? (i-2)*LANE_WIDTH*.5f : o.x+((i+.5f)/nx-.5f)*o.width;
            float y=ny==1 ? GROUND_COIN_Y : base+(j+.5f)*(o.height-base)/ny;
            float z=o.z+((k+.5f)/nz-.5f)*o.depth;
            greenAt(x,y,z);
        }
    }

    private void greenAt(float x,float y,float z) {
        coinItems.add(new Coin(x,y,z,random.nextFloat()*6.2831855f,true));
    }

    private void clearRedirectedWaveObstacles() {
        Iterator<Obstacle> iterator = obstacles.iterator();
        while (iterator.hasNext()) {
            Obstacle obstacle = iterator.next();
            for (Wave wave : waves) {
                if (wave.matchaRedirectTime > 0f
                        && Math.abs(obstacle.z-wave.z) < 1.8f + obstacle.depth*.5f
                        && wave.overlapsX(obstacle.x, obstacle.width)) {
                    convertObstacle(obstacle);
                    smoke(obstacle.x, .68f, obstacle.z);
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
            if (coin.green || coin.air) {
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
                if (target.matchaRedirectTime>0 || destroyedWaves.contains(target)) {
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
        String cue=null;
        for(Obstacle o:obstacles) {
            if(!o.kitchenEvent() || o.z>=0 || o.eta(speed)>KITCHEN_CUE || -o.z>=nearest) continue;
            nearest=-o.z;
            if(o.kind==Obstacle.Kind.KNIFE) {
                switch(o.knifeMask) {
                    case 3: cue="PASSE À DROITE"; break;
                    case 5: cue="PASSE AU CENTRE"; break;
                    case 6: cue="PASSE À GAUCHE"; break;
                    default: cue=o.x<0?"LAME À GAUCHE":o.x>0?"LAME À DROITE":"LAME AU CENTRE";
                }
            } else if(o.kind==Obstacle.Kind.MIXER) {
                cue=o.eta(speed)>.43f?(o.brokenLane<0?"BATTEUR":
                        o.brokenLane==0?"ÉVITE LA GAUCHE":o.brokenLane==1?"ÉVITE LE CENTRE":"ÉVITE LA DROITE"):"ROULADE !";
            } else if(o.kind==Obstacle.Kind.PLATES) {
                cue=o.x<0?"PILE À GAUCHE":o.x>0?"PILE À DROITE":"PILE AU CENTRE";
            } else if(o.kind==Obstacle.Kind.TAP) {
                cue=o.x<0?"JET À GAUCHE":o.x>0?"JET À DROITE":"JET AU CENTRE";
            } else if(o.kind==Obstacle.Kind.TOAST) {
                cue=o.x<0?"TARTINE À GAUCHE":o.x>0?"TARTINE À DROITE":"TARTINE AU CENTRE";
            } else cue=o.eta(speed)>.48f?"ROULEAU":"SAUTE !";
        }
        kitchenWarning=cue;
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
            if (coin.z > DESPAWN_Z || coin.z < NEGATIVE_DESPAWN_Z - speed*1.6f) {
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
            if (obstacle.z > DESPAWN_Z || obstacle.z < NEGATIVE_DESPAWN_Z - speed*.8f) {
                obstacleIterator.remove();
            }
        }
        Iterator<Wave> waveIterator = waves.iterator();
        while (waveIterator.hasNext()) {
            Wave wave = waveIterator.next();
            if (wave.z > DESPAWN_Z || wave.z < NEGATIVE_DESPAWN_Z - speed*4f) {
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
        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= radius * radius + 1e-7f; // Roundoff at a tangent contact.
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

    // Resolve each flying row once as it crosses the runner. A swipe must
    // have reached the chosen lane before that instant for bonuses and non-magnetic coins.
    private boolean airContact(float x, float z, float traveled) {
        return z > PLAYER_Z && z <= PLAYER_Z + traveled
                && x == laneX(targetLane) && Math.abs(x-playerX) <= PLAYER_HITBOX_HALF_X;
    }

    private void collectCoins(float traveled) {
        Iterator<Coin> iterator = coinItems.iterator();
        while (iterator.hasNext()) {
            Coin coin = iterator.next();
            if(coin.air!=airborne()) continue;
            boolean attracted = bucketTime > 0 && coin.z >= -7f && coin.z-traveled <= 2f;
            if(coin.air && !attracted && !airContact(coin.x,coin.z,traveled)) continue;
            if (attracted) {
                float pull = Math.min(1f, Math.max(.18f, traveled*.85f));
                coin.x += (playerX-coin.x)*pull;
                coin.y += (playerY+PLAYER_HITBOX_CENTER_Y-coin.y)*pull;
                coin.z += Math.signum(-coin.z)*Math.min(Math.abs(coin.z),.14f+traveled);
            }
            if ((attracted && Math.abs(coin.z)<.55f && Math.abs(coin.x-playerX)<.42f
                    && Math.abs(coin.y-playerY-PLAYER_HITBOX_CENTER_Y)<.45f)
                    || hitsPlayer(coin.x, coin.y, !attracted && coin.z>=0 && coin.z<=traveled ? 0f : coin.z, COIN_HITBOX_RADIUS)) {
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

    private void collectLabPickups(float traveled) {
        Iterator<MatchaPickup> iterator = matchaItems.iterator();
        while (iterator.hasNext()) {
            MatchaPickup matcha = iterator.next();
            if(matcha.air!=airborne()) continue;
            if(matcha.air && !airContact(matcha.x,matcha.z,traveled)) continue;
            boolean horizontalHit = reachesPlayer(matcha.z-traveled, matcha.z, .65f)
                    && Math.abs(matcha.x - playerX) < 0.62f;
            boolean verticalHit = Math.abs(playerY + 0.8f - matcha.y) < 0.95f;
            if (horizontalHit && verticalHit) {
                iterator.remove();
                if(matcha.bonus==Kind.FLIGHT) {
                    if(flightLevel>0 && !airborne()) takeOff();
                    continue;
                }
                if(matcha.bonus==Kind.FREEZE) {
                    frozen=100*MatchaProduct.seconds(Math.max(1,freezeLevel));
                    iceBurst(playerX,playerY+.76f,0,16);
                    continue;
                }
                if (matcha.bonus==Kind.NO_SUGAR) {
                    if (sugarLevel>0 || matcha.air) activateNoSugar();
                    continue;
                }
                if (matcha.bonus==Kind.VEGAN) {
                    veganPower=Math.max(1,veganLevel);
                    veganRemaining = 100*MatchaProduct.seconds(veganPower);
                    continue;
                }
                if (matcha.bonus==Kind.BUCKET) {
                    bucketTime = matcha.air?Math.max(7f,bucketDuration):bucketDuration;
                    continue;
                }
                matchaEffectTime = matcha.air?Math.max(7f,matchaDuration):matchaDuration;
                matchaBubbleTimer = 0f;
                spawnMatchaBurst(matcha.x, matcha.y, matcha.z, 18);
            }
        }
    }

    private void activateNoSugar() {
        sugarRemaining = 100*MatchaProduct.seconds(Math.max(1,sugarLevel));
        for (Iterator<Wave> it=waves.iterator();it.hasNext();) {
            if (it.next().matchaRedirectTime<=0) it.remove();
        }
        // Keep only low rows with enough space to land and jump again.
        float gap = speed*.95f;
        float last = Float.POSITIVE_INFINITY;
        for (Iterator<Obstacle> it=obstacles.iterator();it.hasNext();) {
            Obstacle o=it.next();
            if ((o.kind!=Obstacle.Kind.CROUTON && o.kind!=Obstacle.Kind.PEPPER_CROSS)
                    || o.z>-.52f*speed || (o.z!=last && last-o.z<gap)) it.remove();
            else last=o.z;
        }
    }

    private final RunnerPose pose=new RunnerPose();
    private boolean stackedFeet;
    void setStackedFeet(boolean stacked) { stackedFeet=stacked; }

    // Sample the lower hemisphere at the sole, heel, toe and sides.
    // Arms, decorative crumbs and surface trim do not trigger a loss.
    private static final float[] SOLE={0,-1,0, 0,-.8f,.6f, 0,-.8f,-.6f,
            .6f,-.8f,0, -.6f,-.8f,0, 0,-.436f,.9f, 0,-.436f,-.9f};

    // All obstacles have already advanced with the track. Only the relative
    // motion spins the cylinder. Resolve the closest face, even on multi-lane rows.
    private void rollPin(Obstacle pin,float dt) {
        float move=pin.pinDirection*Math.min(9f,speed*.18f)*dt;
        float limit=Math.abs(move);
        Obstacle hit=null;
        for(Obstacle other:obstacles) {
            if(other==pin) continue;
            float ahead=(other.z-pin.z)*pin.pinDirection;
            if(ahead<=0) continue;
            float gap=Math.max(0,ahead-(pin.depth+other.depth)*.5f);
            if(gap<=limit) {
                hit=other;
                limit=gap;
            }
        }
        if(hit!=null) {
            move=pin.pinDirection*limit;
            if(hit.kind==Obstacle.Kind.PIN) hit.pinDirection=pin.pinDirection;
            pin.pinDirection=-pin.pinDirection;
        }
        pin.pinDelta=move;
        pin.pinTravel+=move;
        pin.z+=move;
    }

    private boolean touchesModel(Obstacle o,float traveled) {
        float roll=isRolling()?1f-rollTime/ROLL_DURATION:0;
        pose.update(runPhase,playerY,playerVelocityY,jumpChargeTime/MAX_JUMP_CHARGE,roll,true);
        pose.orient(speed,playerVelocityY,targetX-playerX);
        for(int side=-1;side<=1;side+=2) {
            pose.foot(side,runPhase,stackedFeet,true);
            for(int i=0;i<SOLE.length;i+=3) {
                pose.point(pose.leg+SOLE[i]*pose.footWidth*.5f,
                        .125f+pose.lift+SOLE[i+1]*RunnerPose.FOOT_HEIGHT*.5f,
                        pose.footZ+.065f+SOLE[i+2]*RunnerPose.FOOT_DEPTH*.5f);
                if (contact(o,traveled)) return true;
            }
        }
        // Keep a small common core for side impacts and for a tucked roll.
        for(int side=-1;side<=1;side++) {
            pose.point(.25f*side,.60f,0);
            if(contact(o,traveled)) return true;
        }
        return false;
    }

    private boolean contact(Obstacle o,float traveled) {
        float x=playerX+pose.x-o.x, y=playerY+pose.y;
        if(y>o.height || Math.abs(x)>o.width*.5f+.06f) return false;
        // Test the swept interval, including fast crossings between simulation ticks.
        float lo=pose.z-o.z, hi=lo+traveled, half=o.depth*.5f;
        if(lo>half+.05f || hi< -half-.05f) return false;
        float z=clamp(0,lo,hi);
        boolean pepper=o.kind==Obstacle.Kind.PEPPER || o.kind==Obstacle.Kind.PEPPER_CROSS;
        float r;
        switch(o.kind) {
            case TOAST:
                return Math.abs(x)<.51f && Math.abs(z)<half && y<o.toastCount(speed)*.20f;
            case KNIFE:
                return Math.abs(x)<.51f && Math.abs(z)<half && y<o.height;
            case PLATES:
            case TAP:
                return x*x+z*z<half*half;
            case PIN:
                float top=Math.max(0,y-o.height*.5f);
                return z*z+top*top<(half-.012f)*(half-.012f);
            case SALT_LONG:
                // The neck faces the approaching player. Use the circular section
                // under each foot rather than the top of a full-length box.
                float from=Math.max(-half,lo), to=Math.min(half,hi);
                if(from>to) return false;
                float above=Math.max(0,y-o.height*.5f);
                for(float a=from;;a=Math.min(to,a+.06f)) {
                    r=o.height*ShakerShape.radius(false,.5f+a/o.depth)-.016f;
                    if(x*x+above*above<r*r) return true;
                    if(a>=to) return false;
                }
            case PEPPER_CROSS:
                r=o.height*ShakerShape.radius(true,.5f+x/o.width)-.016f;
                float dy=Math.max(0,y-o.height*.5f);
                return r>0 && z*z+dy*dy<r*r;
            case CROUTON:
                float angle=o.x==0f?-.08726646f:.08726646f;
                float u=.9961947f*x-(float)Math.sin(angle)*z;
                float w=.9961947f*z+(float)Math.sin(angle)*x;
                return Math.abs(u)<o.width*.48f && Math.abs(w)<o.depth*.47f && y<o.height-.03f;
            default:
                r=ShakerShape.radius(pepper,Math.max(0,y/o.height));
                return x*x/(o.width*o.width)+z*z/(o.depth*o.depth)<r*r;
        }
    }

    private void checkObstacleCollisions(float traveled) {
        Iterator<Obstacle> iterator = obstacles.iterator();
        while (iterator.hasNext()) {
            Obstacle obstacle = iterator.next();
            float offset = Math.abs(obstacle.x - playerX);
            boolean mixer=obstacle.kind==Obstacle.Kind.MIXER;
            boolean fork=obstacle.kind==Obstacle.Kind.FORKS || mixer;
            float reach=fork?.55f:obstacle.depth*.5f+1.25f;
            if (obstacle.kitchenEvent() && obstacle.deployment(speed)<1f) continue;
            float sweep=traveled+obstacle.pinDelta;
            if (obstacle.rolledUnder || !reachesPlayer(obstacle.z-sweep, obstacle.z, reach)
                    || offset >= obstacle.width*.5f + (fork?.28f:.70f)) continue;

            // Resolve evasions before spending the single-use shield.
            if (fork) {
                boolean jammed=mixer && obstacle.brokenLane>=0
                        && Math.abs(playerX-laneX(obstacle.brokenLane))<.77f;
                if (isRolling() && !jammed && (mixer || offset < FORK_PASS_HALF_WIDTH) && playerY <= .05f) {
                    obstacle.rolledUnder = true;
                    continue;
                }
            } else if (!touchesModel(obstacle,sweep)) {
                continue;
            }
            if(matchaEffectTime<=0 && frozen>0) {
                iterator.remove();
                launch(obstacle);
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
        for (Iterator<Wave> it=waves.iterator();it.hasNext();) {
            Wave wave=it.next();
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
                if(frozen>0) {
                    it.remove();
                    launch(new Obstacle(wave.x,wave.z,wave.width,wave.height,wave.depth,Obstacle.Kind.ICE_WAVE));
                    continue;
                }
                gameOver();
                return;
            }
        }
    }

    float lossTime() { return lossTime; }

    boolean resultsReady() { return state == State.GAME_OVER && lossTime >= FLOAT_SECONDS; }

    float floodRise() { return CharacterAnimation.smoothStep((lossTime-.12f)/.62f); }

    float driftX() {
        return playerX*(1f-.76f*CharacterAnimation.smoothStep(lossTime/FLOAT_SECONDS))
                + floodRise()*.29f*(float)Math.sin(3.3f*lossTime);
    }

    float driftZ() {
        float t = Math.max(0f, lossTime-.22f);
        return -1.65f*t*t;
    }

    private void gameOver() {
        lossFront = waterZ;
        lossTime = 0f;
        state = State.GAME_OVER;
        frozen=punchTicks=0;
        shots.clear();
        jumpCharging = false;
        jumpChargeTime = 0f;
        rollTime = 0f;
        fastFalling = false;
        waveWarning = 0;
        kitchenWarning=null;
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

    private float forkRecovery(float z) {
        return Math.max(14f,arrivalSpeed(z)*1.35f)+2f;
    }

    private boolean reservedForRecovery(float z) {
        for (Obstacle o : obstacles) {
            float gap = o.z-z;
            if (gap<0) continue;
            if (o.kind==Obstacle.Kind.FORKS && gap < forkRecovery(o.z)) return true;
            if (o.across() && gap < Math.max(8f,arrivalSpeed(o.z)*.86f)) return true;
        }
        return false;
    }

    private float arrivalSpeed(float z) {
        return speed + Math.max(0,-z)*ACCELERATION;
    }

    private float pressure() {
        return CharacterAnimation.smoothStep((speed-17f)/43f);
    }

    private float rowGap(float z) {
        float v = arrivalSpeed(z);
        // At top speed the short lateral rows offset the longer recovery
        // windows after jumps and rolls (about two rows per second overall).
        float normal = Math.max(v*.50f, Math.min(v*.86f, 7.6f+v*.28f));
        return normal + (v*.20f-normal)*pressure();
    }

    private boolean nearPattern(float z,float margin) {
        for (Coin c:coinItems) {
            if (!c.green && !c.air && Math.abs(c.z-z)<margin) return true;
        }
        return false;
    }

    private static final Obstacle.Kind[] EVENTS={Obstacle.Kind.TOAST,Obstacle.Kind.TAP,
            Obstacle.Kind.PIN,Obstacle.Kind.KNIFE,Obstacle.Kind.MIXER,Obstacle.Kind.PLATES};

    void spawnRack(float z,int mask) {
        if(mask<=0 || mask>=7) throw new IllegalArgumentException("Invalid rack");
        boolean first=true;
        for(int i=0;i<LANE_COUNT;i++) if((mask&(1<<i))!=0) {
            Obstacle blade=Obstacle.kitchen(Obstacle.Kind.KNIFE,laneX(i),z);
            blade.knifeMask=mask;
            blade.rackLeader=first;
            first=false;
            obstacles.add(blade);
        }
    }

    // One kitchen event owns a whole row. Reserve its footprint before the
    // visual cue appears so a later coin arc can't promise a blocked route.
    private boolean kitchenRow(float z,float v) {
        if (kitchenTimer>0 || sugarRemaining>0) return false;
        boolean full=nextKitchen==Obstacle.Kind.PIN || nextKitchen==Obstacle.Kind.MIXER;
        float lead=full?.56f:nextKitchen==Obstacle.Kind.KNIFE?.42f:.25f;
        for(Wave wave:waves) {
            if(wave.matchaRedirectTime<=0 && Math.abs(wave.z/wave.motionSpeed.multiplier-z)<v*.95f+1)
                return false;
        }
        for(MatchaPickup pickup:matchaItems)
            if(!pickup.air && Math.abs(pickup.z-z)<v*.42f) return false;
        for(Obstacle o:obstacles) {
            if(Math.abs(o.z-z)<v*lead) return true; // wait for room, retry next tick
        }
        if(full && nearPattern(z,v*.62f)) return true;

        int lane=CENTER_LANE;
        if(!full) {
            lane=random.nextInt(LANE_COUNT);
            if(lane==escapeLane) {
                // Leave a guaranteed route at most one swipe from the last safe lane.
                escapeLane=lane==CENTER_LANE ? (random.nextBoolean()?0:2) : CENTER_LANE;
            }
        }
        if(nextKitchen==Obstacle.Kind.KNIFE) {
            int mask=1<<lane;
            if(random.nextBoolean()) mask=7^(1<<escapeLane);
            spawnRack(z,mask);
        } else {
            Obstacle event=Obstacle.kitchen(nextKitchen,laneX(lane),z);
            if(nextKitchen==Obstacle.Kind.MIXER && random.nextFloat()<.35f)
                event.brokenLane=(escapeLane+1+random.nextInt(2))%LANE_COUNT;
            obstacles.add(event);
        }
        int pick=random.nextInt(EVENTS.length-1);
        nextKitchen=EVENTS[pick]==nextKitchen?EVENTS[EVENTS.length-1]:EVENTS[pick];
        kitchenTimer=5.8f-2.6f*pressure()+random.nextFloat()*2.2f;
        return true;
    }

    static float doubleRowChance(int steps) {
        return Math.min(1f,(steps/200)*.2f);
    }

    void spawnRow(float z) {
        float v=arrivalSpeed(z);
        if (reservedForRecovery(z) || nearPattern(z,v*.43f)) return;
        if (sugarRemaining>0) {
            for (Obstacle o:obstacles) if (Math.abs(o.z-z)<v*.95f) return;
        }
        for (Wave wave : waves) {
            if (wave.matchaRedirectTime <= 0f
                    && Math.abs(wave.z/wave.motionSpeed.multiplier-z) < Math.max(5f,v*.45f)) return;
        }
        if (kitchenRow(z,v)) return;
        if (distance-z>=nextPattern && z<=-8f) {
            Pattern pattern=Pattern.values()[random.nextInt(4)];
            if (sugarRemaining>0 && pattern==Pattern.LONG) pattern=Pattern.SHORT;
            int lane=random.nextInt(LANE_COUNT);
            if (placePattern(pattern,lane,z,true)) {
                nextPattern=distance-z+Math.max(28f,v*(1.65f+1.05f*pressure()));
                if (pattern==Pattern.TRAIN && distance>=500f) {
                    int side=(lane+1+random.nextInt(LANE_COUNT-1))%LANE_COUNT;
                    obstacles.add(new Obstacle(laneX(side),z,1.02f,1.36f,1.02f,Obstacle.Kind.CROUTON));
                }
            }
            // If the previous row is too close, leave room and retry the pattern.
            return;
        }
        if (sugarRemaining>0) {
            if (random.nextBoolean()) obstacles.add(new Obstacle(0,z,TRACK_WIDTH,1.08f,1.08f,Obstacle.Kind.PEPPER_CROSS));
            else obstacles.add(new Obstacle(laneX(random.nextInt(LANE_COUNT)),z,1.02f,1.36f,1.02f,Obstacle.Kind.CROUTON));
            return;
        }
        boolean[] blocked = new boolean[LANE_COUNT];
        float intensity = pressure();
        int obstacleCount = stepCount >= 200 && random.nextFloat() < doubleRowChance(stepCount) ? 2 : 1;
        // A tight sequence always has a route requiring at most one swipe per row.
        if (intensity > 0) {
            if (random.nextFloat() < .48f+.43f*intensity)
                escapeLane = escapeLane == CENTER_LANE ? (random.nextBoolean()?0:2) : CENTER_LANE;
            blocked[escapeLane] = true;
        }
        Obstacle.Kind[] kinds = {Obstacle.Kind.SALT, Obstacle.Kind.PEPPER,
                Obstacle.Kind.CROUTON, Obstacle.Kind.SALT_LONG, Obstacle.Kind.PEPPER_CROSS};
        for (int index = 0; index < obstacleCount; index++) {
            int lane = random.nextInt(LANE_COUNT);
            while (blocked[lane]) lane = (lane + 1) % LANE_COUNT;
            Obstacle.Kind kind = kinds[random.nextInt(index==0 ? (obstacleCount==2 ? 4 : kinds.length) : 3)];
            // Do not demand a full-width jump immediately after a quick lane change.
            if (kind == Obstacle.Kind.PEPPER_CROSS && intensity>0) {
                for (Obstacle prior : obstacles) {
                    if (Math.abs(prior.z-z)<v*.48f) {
                        kind = Obstacle.Kind.CROUTON;
                        break;
                    }
                }
            }
            if (kind == Obstacle.Kind.PEPPER_CROSS) {
                for (Wave wave : waves) {
                    if (wave.matchaRedirectTime<=0f && Math.abs(wave.z/wave.motionSpeed.multiplier-z)<speed*.85f) return;
                }
                obstacles.add(new Obstacle(0f,z,TRACK_WIDTH,1.08f,1.08f,kind));
                return;
            }
            blocked[lane] = true;
            float width = 1.02f, height = 1.36f, depth = 1.02f;
            switch (kind) {
                case PEPPER: height = 4.05f; width = depth = 1.08f; break;
                case SALT: height = SALT_HEIGHT; width = depth = 1.12f; break;
                case SALT_LONG:
                    height = width = 1.12f;
                    depth = 3.35f;
                    break;
                default: break;
            }
            obstacles.add(new Obstacle(laneX(lane), z, width, height, depth, kind));
        }

    }

    void spawnForks(float z) {
        if (sugarRemaining>0) return;
        if (reservedForRecovery(z) || nearPattern(z,arrivalSpeed(z)*1.20f)) return;
        for (Wave wave : waves) {
            if (wave.matchaRedirectTime<=0 && Math.abs(wave.z/wave.motionSpeed.multiplier-z) < speed*1.35f) {
                return;
            }
        }
        for (Obstacle obstacle : obstacles) {
            float gap = obstacle.z-z;
            if (gap < Math.max(5f,speed*.48f) + obstacle.depth*.5f
                    && gap > -Math.max(14f,speed*1.35f)-obstacle.depth*.5f) {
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
        if (matchaUnlocked) spawnPickup(z,Kind.MATCHA);
    }

    private boolean spawnPickup(float z, Kind bonus) {
        int lane = random.nextInt(LANE_COUNT);
        float x = laneX(lane);
        for (MatchaPickup matcha : matchaItems) {
            if (!matcha.air && Math.abs(matcha.z - z) < 4f) {
                return false;
            }
        }
        for (Obstacle obstacle : obstacles) {
            if (obstacle.kitchenEvent() && Math.abs(obstacle.z-z)<speed*.42f) return false;
            if (Math.abs(obstacle.z - z) < 3f && Math.abs(obstacle.x - x) < obstacle.width*.5f+.45f) {
                return false;
            }
        }
        for (Wave wave : waves) {
            if (Math.abs(wave.z - z) < 5f && wave.coversX(x)) {
                return false;
            }
        }
        MatchaPickup pickup = new MatchaPickup(
                x,
                0.85f,
                z,
                random.nextFloat() * 6.2831855f
        );
        pickup.bonus = bonus;
        matchaItems.add(pickup);
        return true;
    }

    void spawnWave(float z) {
        if (sugarRemaining>0) return;
        boolean fullWidth = random.nextBoolean();
        int laneCount = fullWidth ? LANE_COUNT : LANE_COUNT - 1;
        int firstLane = fullWidth ? 0 : random.nextInt(LANE_COUNT - laneCount + 1);
        MotionSpeed[] speeds = MotionSpeed.values();
        MotionSpeed motionSpeed = speeds[random.nextInt(speeds.length)];
        float phase = random.nextFloat() * 6.2831855f;
        // A wave moves faster than the table. Reserve its arrival, not its current Z.
        // At speed the visible track can be full. Reserve a later arrival beyond
        // the horizon rather than repeatedly waiting for a random opening.
        float limit = z==WAVE_SPAWN_Z ? (z-speed*1.45f)*motionSpeed.multiplier : z;
        for (float start=z; start>=limit; start-=1f) {
            float arrival = -start/motionSpeed.multiplier;
            if (nearPattern(-arrival,arrivalSpeed(-arrival)*.58f)) continue;
            boolean clear = true;
            for (Obstacle o : obstacles) {
                float gap = arrival + o.z;
                float margin = o.kind==Obstacle.Kind.FORKS ? 1.35f :
                        o.kitchenEvent() ? .95f : o.across() ? .8f : .27f;
                if (Math.abs(gap) < speed*margin + o.depth*.5f + .65f) {
                    clear = false;
                    break;
                }
            }
            if (clear) {
                waves.add(new Wave(firstLane, laneCount, start, phase, motionSpeed));
                return;
            }
        }
    }

    private void addCoin(int lane, float y, float z) {
        coinItems.add(new Coin(laneX(lane), y, z, random.nextFloat() * 6.2831855f));
    }

    // Use the same semi-implicit 10 ms steps as the runner, including the
    // gravity switch on release. The last sample is the first grounded tick.
    private static float[] jumpProfile(boolean held) {
        float[] heights=new float[200];
        float vy=BASE_JUMP_VELOCITY, y=0, charge=0;
        for(int tick=1;tick<heights.length;tick++) {
            vy-=(held ? HELD_GRAVITY : TAP_GRAVITY)*(float)STEP_SECONDS;
            y+=vy*(float)STEP_SECONDS;
            if (held) {
                charge+=(float)STEP_SECONDS;
                held=charge<MAX_JUMP_CHARGE;
            }
            if (y<=0) return java.util.Arrays.copyOf(heights,tick+1);
            heights[tick]=y;
        }
        throw new IllegalStateException("Jump never lands");
    }

    private static final float[] SHORT_PATH=jumpProfile(false), LONG_PATH=jumpProfile(true);

    // Advance the same distance-dependent speed law from the takeoff point.
    private static float travel(float v,int ticks) {
        return (float)(v*Math.expm1(ticks*Math.log1p(ACCELERATION*STEP_SECONDS))/ACCELERATION);
    }

    boolean placePattern(Pattern pattern,int lane,float z,boolean withObstacle) {
        boolean high=pattern==Pattern.LONG, arc=high || pattern==Pattern.SHORT;
        float[] path=high ? LONG_PATH : SHORT_PATH;
        int n=arc ? (high?8:6) : 3;
        float v=arrivalSpeed(z);
        int ticks=arc ? path.length-1 : pattern==Pattern.TRAIN ? 30 : 0;
        float end=z-travel(v,ticks);
        for(Obstacle o:obstacles) {
            float margin=o.depth*.5f+v*(o.kind==Obstacle.Kind.FORKS?1.35f:.48f);
            if(o.z>=end-margin && o.z<=z+margin) return false;
        }
        for(Wave wave:waves) {
            float pos=wave.z/wave.motionSpeed.multiplier;
            if(wave.matchaRedirectTime<=0 && pos>=end-v*.65f && pos<=z+v*.65f) return false;
        }
        for(Coin coin:coinItems) {
            if(!coin.air && coin.z>=end-v*.5f && coin.z<=z+v*.5f) return false;
        }
        if (arc && withObstacle) {
            int apex=0;
            for(int t=1;t<=ticks;t++) if(path[t]>path[apex]) apex=t;
            float offset=travel(v,apex);
            Obstacle.Kind kind=high ? (random.nextBoolean()?Obstacle.Kind.SALT:Obstacle.Kind.SALT_LONG)
                    : (random.nextBoolean()?Obstacle.Kind.CROUTON:Obstacle.Kind.PEPPER_CROSS);
            float w=high?1.12f:kind==Obstacle.Kind.CROUTON?1.02f:TRACK_WIDTH;
            float h=kind==Obstacle.Kind.SALT?SALT_HEIGHT:kind==Obstacle.Kind.SALT_LONG?1.12f:
                    kind==Obstacle.Kind.CROUTON?1.36f:1.08f;
            float d=kind==Obstacle.Kind.SALT_LONG?3.35f:high?1.12f:kind==Obstacle.Kind.CROUTON?1.02f:1.08f;
            boolean safe=true;
            for(int t=0;t<=ticks;t++) {
                if(Math.abs(travel(v,t)-offset)<=d*.5f+.18f+v*.04f && path[t]<h-.15f) {
                    safe=false;
                    break;
                }
            }
            if(safe) obstacles.add(new Obstacle(kind==Obstacle.Kind.PEPPER_CROSS?0:laneX(lane),
                    z-offset,w,h,d,kind));
        }
        for(int i=0;i<n;i++) {
            int t=Math.round(i*ticks/(float)(n-1));
            addCoin(pattern==Pattern.ACROSS?i:lane,GROUND_COIN_Y+(arc?path[t]:0),z-travel(v,t));
        }
        return true;
    }

    void slideDown() {
        if (state != State.RUNNING || airborne()) {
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
        return state == State.RUNNING && !airborne() && playerY == 0f && playerVelocityY == 0f && rollTime <= 0f;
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
