package fruly.game;

import java.util.Random;

public final class RunnerGameTest {
    private static int checks;

    public static void main(String[] args) {
        testLanes();
        testCameraPlacement();
        testIntroClearance();
        testJumpAndLanding();
        testRefreshRates();
        testChargedJumpHigher();
        testStepScore();
        testCoinCollection();
        testLateCourse();
        testHighSpeedCadence();
        testPickupFrequency();
        testVegan();
        testNoSugar();
        testConversions();
        testPinAndDensity();
        testKitchenEvents();
        testRacks();
        testNewHazards();
        testIce();
        testFlight();
        testAirLane();
        testCoinHitboxVectors();
        testHighCoinsRequireJump();
        testPatterns();

        testObstacleCollision();
        testJumpClearsObstacle();
        testObstacleKinds();
        testSpawnLeavesFreeLanes();
        testNoDuplicateCoins();
        testCoinDensityReduced();
        testWaveTypes();
        testThreeLaneChoices();
        testWaveSpeeds();
        testWaveAdvancesAtSelectedSpeed();
        testClassicWavePreservesPath();
        testClassicWavePreservesAllLanes();
        testWaveSpawnPreservesObjects();
        testFullWaveCollisionAndJump();
        testGiantWaveRequiresLaneChange();
        testWaveWarning();
        testIntroSequence();
        testWaterFollowsPlayer();
        testFreezeDriedCrumbs();
        testObjectRecycling();
        testSpeedIncrease();
        testMatchaUnlockAndCollection();
        testMatchaDestroysFixedObstacle();
        testMatchaRedirectsWaveAndDropsGreenCoins();
        testWaveLifetime();
        testRecovery();
        testBucket();
        testShakerJumps();
        testFootClearance();
        testGreenCoinValue();
        testFastFallAndRoll();
        testForkObstacles();
        testMatchaForks();
        testFastCrossing();
        System.out.println("RunnerGameTest: " + checks + " checks passed");
    }

    private static void testLanes() {
        RunnerGame game = new RunnerGame(new Random(1));
        check(RunnerGame.LANE_COUNT == 3, "three lanes");
        check(game.getTargetLane() == 1, "central starting lane");
        game.start();
        for (int index = 0; index < 10; index++) {
            game.changeLane(-1);
        }
        check(game.getTargetLane() == 0, "left boundary");
        for (int index = 0; index < 10; index++) {
            game.changeLane(1);
        }
        check(game.getTargetLane() == 2, "right boundary");
        check(RunnerGame.laneX(0) == -1.35f, "outer left lane position");
        check(RunnerGame.laneX(2) == 1.35f, "outer right lane position");
    }

    private static void testIntroClearance() {
        IntroCamera camera = new IntroCamera();
        for (int lane=0;lane<RunnerGame.LANE_COUNT;lane++) {
            float x=RunnerGame.laneX(lane);
            float maxX=0,maxY=0,shortest=Float.MAX_VALUE;
            for (int tick=0;tick<=460;tick++) {
                camera.update(tick*.01f,x);
                maxX=Math.max(maxX, Math.abs(camera.x));
                maxY=Math.max(maxY, camera.y);
                shortest=Math.min(shortest,(float)Math.hypot(camera.x-camera.lookX,camera.z-camera.lookZ));
            }
            check(maxX+.25f<5.4f, "near plane clears upper cupboards");
            check(maxY+.25f<5.18f, "camera clears ceiling lights");
            check(shortest>3f, "continuous viewing direction during orbit");
            check(Math.abs(camera.x-x*.32f)<.001f && camera.y==RunnerGame.CAMERA_Y &&
                    Math.abs(camera.z-RunnerGame.CAMERA_Z)<.001f, "orbit ends at gameplay camera");
        }
    }

    private static void testCameraPlacement() {
        double previousAngle = Math.atan2(4.8f - 0.7f, 10.5f - (-6f));
        double currentAngle = Math.atan2(
                RunnerGame.CAMERA_Y - RunnerGame.CAMERA_LOOK_Y,
                RunnerGame.CAMERA_Z - RunnerGame.CAMERA_LOOK_Z
        );
        double previousDistance = Math.hypot(4.8f - 0.7f, 10.5f - (-6f));
        double currentDistance = Math.hypot(
                RunnerGame.CAMERA_Y - RunnerGame.CAMERA_LOOK_Y,
                RunnerGame.CAMERA_Z - RunnerGame.CAMERA_LOOK_Z
        );
        check(RunnerGame.CAMERA_Y < 4.8f, "camera height is lower");
        check(RunnerGame.CAMERA_Z < 10.5f, "camera is closer to the player");
        check(currentAngle < previousAngle, "camera pitch angle is lower");
        check(currentDistance < previousDistance, "camera look-target distance is shorter");
        check(RunnerGame.CAMERA_LOOK_Z < RunnerGame.PLAYER_Z,
                "camera still looks down the runnable table");
    }

    private static void testRefreshRates() {
        for (int fps : new int[]{20, 24, 30, 45, 60, 90, 120, 144}) {
            RunnerGame game = new RunnerGame(new Random(5));
            game.start();
            clearCourse(game);
            game.getObstacles().add(new RunnerGame.Obstacle(0f, -5.5f, 0.62f,
                    1.08f, 0.62f, RunnerGame.Obstacle.Kind.PEPPER_CROSS));
            game.jump();
            float peak = 0f;
            for (int i = 0; i < fps; i++) {
                game.update(1f / fps);
                peak = Math.max(peak, game.getPlayerY());
            }
            check(game.getState() == RunnerGame.State.RUNNING, "pepper cleared at " + fps);
            check(Math.abs(peak - 1.482f) < 0.005f, "jump height at " + fps);
            check(game.getStepCount() == 5, "step count at " + fps);
            game.start();
            clearCourse(game);
            game.placePattern(RunnerGame.Pattern.LONG,1,0,false);
            game.startJumpCharge();
            for (int i = 0; i < fps * 2; i++) game.update(1f / fps);
            check(game.getCoinCount() == 8, "charged arc at " + fps);
        }
    }

    private static void testJumpAndLanding() {
        RunnerGame game = new RunnerGame(new Random(2));
        game.start();
        clearCourse(game);
        game.jump();
        game.update(0.1f);
        check(game.getPlayerY() > 0f, "jump leaves the table");
        for (int index = 0; index < 100; index++) {
            game.update(0.02f);
        }
        check(game.getPlayerY() == 0f, "jump lands on the table");
    }

    private static void testChargedJumpHigher() {
        RunnerGame simple = new RunnerGame(new Random(12));
        RunnerGame charged = new RunnerGame(new Random(13));
        simple.start();
        charged.start();
        clearCourse(simple);
        clearCourse(charged);
        simple.jump();
        charged.startJumpCharge();
        check(charged.isJumpCharging(), "maintained slide starts charge");
        float simpleMaximum = 0f;
        float chargedMaximum = 0f;
        for (int index = 0; index < 200; index++) {
            simple.update(0.02f);
            charged.update(0.02f);
            simpleMaximum = Math.max(simpleMaximum, simple.getPlayerY());
            chargedMaximum = Math.max(chargedMaximum, charged.getPlayerY());
            if (index == 0) {
                check(charged.getPlayerY() > 0f, "slide jumps before finger release");
            }
        }
        check(simpleMaximum > 1f, "simple jump has useful height");
        check(chargedMaximum > simpleMaximum * 1.5f, "maintained slide jumps higher");
        check(simple.getPlayerY() == 0f, "simple jump lands");
        check(charged.getPlayerY() == 0f, "charged jump lands");
        check(!charged.isJumpCharging(), "charge stops after landing");
    }

    private static void testStepScore() {
        RunnerGame game = new RunnerGame(new Random(14));
        game.start();
        clearCourse(game);
        for (int index = 0; index < 20; index++) {
            game.update(0.05f);
        }
        check(game.getStepCount() == 5, "distance scores steps");
        check(game.getCoinCount() == 0, "steps do not require coins");
        game.getCoinItems().add(new RunnerGame.Coin(game.getPlayerX(), 0.75f, 0.1f, 0f));
        game.update(0.01f);
        check(game.getCoinCount() == 1, "coin enters run currency");
        check(game.getStepCount() == 5, "coin does not increment step score");
    }

    private static void testHighSpeedCadence() {
        int[] frames=new int[2], rows=new int[2];
        for (int seed=0;seed<8;seed++) {
            RunnerGame g=new RunnerGame(new Random(seed));
            g.start();
            while (g.getStepCount()<3000) {
                int band=g.getStepCount()/500;
                int before=g.getObstacles().size();
                g.getObstacles().removeIf(o -> o.z>=-4);
                g.getWaveItems().removeIf(w -> w.z>=-4);
                if (band==0 || band==5) {
                    int i=band==0 ? 0 : 1;
                    frames[i]++;
                    if (before>g.getObstacles().size()) rows[i]++;
                }
                g.update(.016f);
                if (g.getState()!=RunnerGame.State.RUNNING) throw new AssertionError("course stopped");
            }
        }
        float rate=rows[1]/(.016f*frames[1]);
        check(rate>1.85f && rate<2.15f,"two rows/sec at full speed: "+rate);
        check(rows[1]*frames[0]>1.20f*rows[0]*frames[1],"faster decisions beyond 2500 steps");
    }

    private static void testNoSugar() {
        for(int level=1;level<=4;level++) {
            RunnerGame g=new RunnerGame(new Random(level));
            g.setBonusLevels(0,0,0,level);
            g.start(); clearCourse(g);
            RunnerGame.MatchaPickup badge=new RunnerGame.MatchaPickup(0,.85f,0,0);
            badge.bonus=MatchaProduct.Kind.NO_SUGAR;
            g.getMatchaItems().add(badge);
            g.getObstacles().add(new RunnerGame.Obstacle(0,0,1,4,1,RunnerGame.Obstacle.Kind.PEPPER));
            g.getObstacles().add(new RunnerGame.Obstacle(0,-25,4,2,1,RunnerGame.Obstacle.Kind.FORKS));
            g.getObstacles().add(RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.TAP,0,-11));
            g.getObstacles().add(RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.TOAST,0,-22));
            g.getObstacles().add(RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.PIN,0,-35));
            g.getWaveItems().add(new RunnerGame.Wave(0,2,-6,0));
            RunnerGame.Wave green=new RunnerGame.Wave(0,3,-40,0);
            green.matchaRedirectTime=3;
            g.getWaveItems().add(green);
            g.update(.01f);
            int seconds=MatchaProduct.seconds(level);
            check(g.getState()==RunnerGame.State.RUNNING && g.getObstacles().isEmpty(),"instant protection");
            check(g.getWaveItems().size()==1 && g.getWaveItems().contains(green),"preserve matcha");
            g.togglePause(); g.update(.05f); g.togglePause();
            check(g.sugarSeconds()==seconds,"timer pauses");
            clearCourse(g);
            g.spawnForks(-30); g.spawnWave(-50);
            check(g.getObstacles().isEmpty() && g.getWaveItems().isEmpty(),"no forks or waves");
            int count=0;
            for(int i=1;i<seconds*100;i++) {
                g.getMatchaItems().clear(); // Measure one activation without refreshing it.
                g.update(.01f);
                for(RunnerGame.Obstacle o:g.getObstacles()) {
                    if(o.kind!=RunnerGame.Obstacle.Kind.CROUTON && o.kind!=RunnerGame.Obstacle.Kind.PEPPER_CROSS)
                        throw new AssertionError("unexpected ground obstacle");
                    count++;
                }
                g.getObstacles().removeIf(o->o.z>-4);
                if(!g.getWaveItems().isEmpty()) throw new AssertionError("wave during label");
            }
            check(count>0 && g.sugarSeconds()==1,"low obstacles while active");
            g.update(.01f); clearCourse(g); g.spawnForks(-30);
            check(g.sugarSeconds()==0 && g.getObstacles().size()==1,"fork returns on expiry");
        }
    }

    private static void testPickupFrequency() {
        RunnerGame game=new RunnerGame(new Random(34));
        game.setBonusLevels(1,1,1,1,1,1);
        game.start();
        int[] first={16,8,12,20,9,26};
        boolean[] seen=new boolean[first.length];
        for(int tick=1;tick<=3200;tick++) {
            clearCourse(game);
            game.update(.01f);
            for(RunnerGame.MatchaPickup item:game.getMatchaItems()) {
                int i=item.bonus.ordinal();
                if(!seen[i]) check(tick>=100*first[i],"early pickup "+item.bonus);
                seen[i]=true;
            }
        }
        for(boolean found:seen) check(found,"each unlocked pickup remains available");
    }

    private static void testVegan() {
        for(int level=1;level<=4;level++) {
            RunnerGame g=new RunnerGame(new Random(level));
            g.setBonusLevels(0,0,level,0);
            g.start();
            clearCourse(g);
            RunnerGame.MatchaPickup label=new RunnerGame.MatchaPickup(0,.85f,0,0);
            label.bonus=MatchaProduct.Kind.VEGAN;
            g.getMatchaItems().add(label);
            g.update(.01f);
            int seconds=new int[]{0,7,10,15,20}[level];
            check(g.veganSeconds()==seconds,"label duration");
            g.togglePause(); g.update(.05f); g.togglePause();
            check(g.veganSeconds()==seconds,"pause preserves label");
            for(int i=0;i<seconds*20;i++){clearCourse(g);g.update(.05f);}
            check(g.veganSeconds()==0,"label expires");
            check(g.getStepCount()==new int[]{0,70,125,225,350}[level],"multiplied steps");
            for(int i=0;i<9;i++) {clearCourse(g);g.update(.01f);}
            check(g.getStepCount()==new int[]{0,70,125,225,350}[level],"normal cadence after expiry");
            g.start();
            check(g.getStepCount()==0 && g.veganSeconds()==0,"score reset");
        }
        RunnerGame g=new RunnerGame(new Random(89));
        g.start();
        for(int i=0;i<5000;i++) {clearCourse(g);g.update(.05f);}
        check(g.getSpeed()==RunnerGame.MAX_SPEED && g.getStepCount()==1250,"five steps/sec at any speed");
    }

    private static void give(RunnerGame g, MatchaProduct.Kind kind) {
        RunnerGame.MatchaPickup item=new RunnerGame.MatchaPickup(0,.85f,0,0);
        item.bonus=kind;
        g.getMatchaItems().add(item);
        g.update(.01f);
    }

    private static void testNewHazards() {
        for(int broken=0;broken<3;broken++) {
            RunnerGame g=new RunnerGame(new Random(301));
            g.start(); clearCourse(g);
            RunnerGame.Obstacle mixer=RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.MIXER,0,-1);
            mixer.brokenLane=broken;
            g.getObstacles().add(mixer);
            g.slideDown();
            for(int i=0;i<20;i++) g.update(.01f);
            check((g.getState()==RunnerGame.State.RUNNING)==(broken!=1),"floor whisk blocks its own lane");
        }
        RunnerGame g=new RunnerGame(new Random(891));
        g.setBonusLevels(0,0,0,0,1,1);
        g.start(); clearCourse(g);
        give(g,MatchaProduct.Kind.FREEZE);
        RunnerGame.Obstacle pin=RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.PIN,0,0);
        g.getObstacles().add(pin);
        g.getObstacles().add(RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.PLATES,1.35f,-15));
        g.update(.01f);
        float start=g.shots().get(0).z;
        g.update(.05f);
        RunnerGame.IceShot rolling=g.shots().get(0);
        check(rolling.x==0 && rolling.y==.52f && rolling.z<start,"frozen pin returns along table");
        RunnerGame.Obstacle toast=RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.TOAST,0,-13);
        int last=0;
        for(int i=0;i<=130;i++){
            toast.z=-13+.1f*i;
            int n=toast.toastCount(10);
            check(n>=last && n<=last+1,"stack grows one slice at a time");
            last=n;
        }
        check(last==6,"full toast stack at impact");
        for(int mode=0;mode<2;mode++) {
            g.setBonusLevels(0,mode,0,0,0,1);
            g.start(); clearCourse(g);
            if(mode==1) give(g,MatchaProduct.Kind.BUCKET);
            give(g,MatchaProduct.Kind.FLIGHT);
            boolean reward=false;
            java.util.Set<Float> paths=new java.util.HashSet<>();
            for(int tick=0;tick<700;tick++) {
                g.update(.01f);
                java.util.Set<Float> z=new java.util.HashSet<>();
                for(RunnerGame.Coin c:g.getCoinItems()) if(c.air) {
                    paths.add(c.x);
                    if(!z.add(c.z)) throw new AssertionError("parallel flight coins");
                }
                for(RunnerGame.MatchaPickup p:g.getMatchaItems()) if(p.air) {
                    reward=true;
                    if(p.bonus!=MatchaProduct.Kind.BUCKET) throw new AssertionError("unowned prize");
                }
            }
            check(reward==(mode==1),"flight reward gated by ownership");
            check(paths.size()>=2 && (mode==1 ? g.getCoinCount()==44 : g.getCoinCount()>0 && g.getCoinCount()<32),
                    "flight path collection: "+g.getCoinCount());
        }
    }

    private static void testRacks() {
        for(int mask=1;mask<=6;mask++) for(int lane=0;lane<3;lane++) {
            RunnerGame g=new RunnerGame(new Random(mask));
            g.start(); clearCourse(g);
            g.spawnRack(-7,mask);
            check(g.getObstacles().size()==Integer.bitCount(mask),"blade count");
            g.changeLane(lane-1);
            for(int t=0;t<90;t++) g.update(.01f);
            check((g.getState()==RunnerGame.State.RUNNING)==((mask&(1<<lane))==0),
                    "knife mask "+mask+" lane "+lane);
        }
    }

    private static void testIce() {
        for(int n=1;n<=4;n++) {
            RunnerGame g=new RunnerGame(new Random(65));
            g.setBonusLevels(1,0,0,0,n,0);
            g.start(); clearCourse(g);
            give(g,MatchaProduct.Kind.FREEZE);
            int seconds=MatchaProduct.seconds(n);
            check(g.freezeSeconds()==seconds,"ice duration");
            give(g,MatchaProduct.Kind.MATCHA);
            g.getObstacles().add(RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.PLATES,0,0));
            g.update(.01f);
            check(g.getMatchaEffectTime()==0 && g.shots().isEmpty() && g.freezeSeconds()>0,"shield first");
            RunnerGame.Obstacle source=RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.MIXER,0,0);
            RunnerGame.Obstacle target=RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.PLATES,1.35f,-9);
            RunnerGame.Obstacle distant=RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.TAP,0,-13);
            g.getObstacles().add(source);
            g.getObstacles().add(distant);
            g.getObstacles().add(target);
            g.update(.01f);
            check(g.shots().size()==1 && g.shots().get(0).source==source && g.shots().get(0).target==target,
                    "punch tracks nearest obstacle across lanes");
            g.togglePause(); g.update(.05f); g.togglePause();
            check(g.shots().get(0).age==0,"paused punch");
            g.update(.05f);
            check(g.punch()>0 && !g.getObstacles().contains(source) && g.getObstacles().contains(target),"in flight");
            for(int t=0;t<45;t++) g.update(.01f);
            int ice=0;
            for(RunnerGame.Particle p:g.getParticles()) if(p.color==RunnerGame.ICE) ice++;
            check(ice>=50 && g.shots().isEmpty() && !g.getObstacles().contains(target) &&
                  g.getObstacles().contains(distant),"both shatter on impact");
            for(int t=53;t<seconds*100;t++) { clearCourse(g); g.update(.01f); }
            check(g.freezeSeconds()==0,"freeze expires");
        }
    }

    private static void testAirLane() {
        for(boolean bucket:new boolean[]{false,true}) for(int lane=0;lane<3;lane++) {
            RunnerGame g=new RunnerGame(new Random(25));
            g.setBonusLevels(1,1,1,1,1,1);
            g.start(); clearCourse(g);
            if(bucket) give(g,MatchaProduct.Kind.BUCKET);
            give(g,MatchaProduct.Kind.FLIGHT);
            g.changeLane(lane-1);
            for(int t=0;t<45;t++) g.update(.01f);
            clearCourse(g);
            int before=g.getCoinCount();
            for(int i=0;i<3;i++) {
                RunnerGame.Coin c=new RunnerGame.Coin(RunnerGame.laneX(i),g.getPlayerY()+.8f,-.04f,0);
                c.air=true;
                g.getCoinItems().add(c);
                RunnerGame.MatchaPickup p=new RunnerGame.MatchaPickup(c.x,c.y,c.z,0);
                p.air=true;
                p.bonus=i==lane ? MatchaProduct.Kind.VEGAN : MatchaProduct.Kind.FREEZE;
                g.getMatchaItems().add(p);
            }
            g.update(.01f);
            check(g.veganSeconds()>0 && g.freezeSeconds()==0,"only current lane for airborne bonuses");
            for(int t=0;t<12;t++) g.update(.01f);
            int expected=before+(bucket?3:1);
            check(g.getCoinCount()==expected,"only bucket attracts adjacent flight coins");
            g.changeLane(lane==2?-1:1);
            for(int t=0;t<12;t++) g.update(.01f);
            check(g.getCoinCount()==expected && g.freezeSeconds()==0,"no collection after crossing");
        }
    }

    private static void testFlight() {
        int lanes=0,rewards=0;
        for(int seed=1;seed<=24;seed++) {
            RunnerGame g=new RunnerGame(new Random(seed));
            int level=1+seed%4;
            g.setBonusLevels(1,1,1,1,1,level);
            g.start();
            if(seed%4==0) for(int i=0;i<5000;i++) {clearCourse(g);g.update(.05f);}
            clearCourse(g);
            give(g,MatchaProduct.Kind.FLIGHT);
            int ticks=MatchaProduct.seconds(level)*100;
            check(g.airborne() && g.flightSeconds()*100==ticks,"flight duration");
            g.togglePause(); g.update(.05f); g.togglePause();
            int coins=0;
            RunnerGame.MatchaPickup reward=null;
            for(int t=1;t<=ticks;t++) {
                if(t==55) {g.jump();g.slideDown();g.spawnRack(-1,3);}
                g.update(.01f);
                if(t==80) check(g.getPlayerY()>5 && g.airborne(),"cannot dive during flight");
                for(RunnerGame.Coin c:g.getCoinItems()) if(c.air) coins++;
                for(RunnerGame.MatchaPickup m:g.getMatchaItems()) if(m.air && reward!=m) {
                    check(reward==null && m.bonus!=MatchaProduct.Kind.FLIGHT,"one prize, no flight loop");
                    reward=m;
                    int dir=Float.compare(m.x,0f);
                    lanes|=1<<(dir+1);
                    rewards|=1<<m.bonus.ordinal();
                    g.changeLane(dir);
                }
            }
            check(reward!=null && coins>0 && g.getCoinCount()>8,"sky trails and reward");
            check(g.getBucketTime()>0 || g.freezeSeconds()>0 || g.getMatchaEffectTime()>0 ||
                    g.sugarSeconds()>0 || g.veganSeconds()>0,"owned prize works for this run");
            check(g.flightSeconds()==0 && g.airborne(),"gentle descent");
            g.getObstacles().add(RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.MIXER,0,-.7f*g.getSpeed()));
            for(int i=0;i<120;i++) g.update(.01f);
            check(!g.airborne() && g.getPlayerY()==0 && g.getState()==RunnerGame.State.RUNNING,"safe landing");
        }
        check(lanes==7 && rewards==31,"three lanes and all five rewards "+lanes+" "+rewards);
    }

    private static void testPinAndDensity() {
        for(int i=0;i<7;i++) {
            float expected=Math.min(1f,i*.2f);
            check(RunnerGame.doubleRowChance(i*200)==expected &&
                    RunnerGame.doubleRowChance(i*200+199)==expected,"row tier "+i);
        }
        RunnerGame g=new RunnerGame(new Random(94));
        g.start(); clearCourse(g);
        RunnerGame.Obstacle pin=RunnerGame.Obstacle.kitchen(RunnerGame.Obstacle.Kind.PIN,0,-18);
        RunnerGame.Obstacle front=new RunnerGame.Obstacle(2,-16.8f,1,1,1);
        RunnerGame.Obstacle back=new RunnerGame.Obstacle(-2,-19.2f,1,1,1);
        g.getObstacles().add(front);
        g.getObstacles().add(back);
        g.getObstacles().add(pin);
        int turns=0;
        for(int i=0;i<50;i++) {
            int dir=pin.pinDirection;
            g.update(.01f);
            if(i==0) check(front.z-pin.z<1.2f && pin.pinTravel>0,"pin moves relative to track");
            if(dir!=pin.pinDirection) turns++;
            check(front.z-pin.z>=1.0199f && pin.z-back.z>=1.0199f,"pin stays between faces");
        }
        check(turns>=2,"pin bounces in both directions");
    }

    private static void testKitchenEvents() {
        check(-RunnerGame.SPAWN_Z/RunnerGame.MAX_SPEED>=RunnerGame.KITCHEN_CUE,"full warning even at speed cap");
        for (RunnerGame.Obstacle.Kind kind : new RunnerGame.Obstacle.Kind[]{
                RunnerGame.Obstacle.Kind.TOAST,RunnerGame.Obstacle.Kind.TAP,RunnerGame.Obstacle.Kind.PIN,
                RunnerGame.Obstacle.Kind.KNIFE,RunnerGame.Obstacle.Kind.MIXER,RunnerGame.Obstacle.Kind.PLATES}) {
            for(int fast=0;fast<=1;fast++) for(int move=0;move<5;move++) {
                RunnerGame g=new RunnerGame(new Random(25));
                g.setMatchaUnlocked(true);
                g.start();
                if(fast==1) for(int i=0;i<5000;i++) { clearCourse(g);g.update(.05f); }
                clearCourse(g);
                float speed=g.getSpeed();
                RunnerGame.Obstacle o=RunnerGame.Obstacle.kitchen(kind,0,-speed*RunnerGame.KITCHEN_START);
                g.getObstacles().add(o);
                if(move==3) g.getMatchaItems().add(new RunnerGame.MatchaPickup(0,.84f,0,0));
                g.update(.01f);
                check(g.getKitchenWarning()!=null && o.deployment(speed)<.05f,"cue before motion "+kind);
                g.togglePause();
                float paused=o.z;
                g.update(.05f); g.togglePause();
                check(paused==o.z,"paused event");
                for(int tick=1;tick<146 && g.getState()==RunnerGame.State.RUNNING;tick++) {
                    g.getObstacles().removeIf(other -> other!=o); // isolate the event from later warnings
                    if(tick==86 && move==1) g.jump();
                    if(tick==87 && move==2) g.changeLane(1);
                    if(tick==105 && move==4) g.slideDown();
                    g.update(.01f);
                    if(tick==69) check(o.deployment(g.getSpeed())==1,"fully deployed before contact");
                }
                boolean safe=move==3 || (move==1 && (kind==RunnerGame.Obstacle.Kind.TOAST || kind==RunnerGame.Obstacle.Kind.PIN))
                        || (move==4 && kind==RunnerGame.Obstacle.Kind.MIXER)
                        || (move==2 && !o.across());
                check((g.getState()==RunnerGame.State.RUNNING)==safe,
                        "event "+kind+" at "+speed+" move "+move);
                if(move==3) check(g.getMatchaEffectTime()==0 && !g.getObstacles().contains(o),
                        "one matcha charge removes the event");
                if(safe) check(g.getKitchenWarning()==null,"cue clears after passing "+kind+" "+g.getKitchenWarning()+" "+o.z+" "+g.getSpeed());
            }
        }
        RunnerGame g=new RunnerGame(new Random(98));
        g.start();
        int seen=0,late=0;
        RunnerGame.Obstacle last=null;
        for(int tick=0;tick<25000;tick++) {
            for(RunnerGame.Obstacle o:g.getObstacles()) {
                if(o.kind==RunnerGame.Obstacle.Kind.KNIFE && !o.rackLeader) continue;
                if(!o.kitchenEvent() || o.z>=-65 || o==last) continue;
                check(last==null || o.kind!=last.kind,"no consecutive identical events");
                last=o;
                int flag=1<<(o.kind.ordinal()-RunnerGame.Obstacle.Kind.TOAST.ordinal());
                seen|=flag;
                if(g.getSpeed()==RunnerGame.MAX_SPEED) late|=flag;
                for(RunnerGame.Obstacle other:g.getObstacles())
                    if(o!=other && !(o.rackLeader && o.z==other.z && other.knifeMask==o.knifeMask))
                        check(Math.abs(o.z-other.z)>.22f*g.getSpeed(),"event owns a row");
            }
            g.getObstacles().removeIf(o->o.z>=-4);
            g.getWaveItems().removeIf(w->w.z>=-4);
            g.update(.02f);
        }
        check(seen==63 && late==63,"all six kitchen events spawn even at full speed "+seen+" "+late+" "+g.getSpeed()+" "+g.getStepCount());
    }

    private static void testConversions() {
        for (RunnerGame.Obstacle.Kind kind : RunnerGame.Obstacle.Kind.values()) {
            RunnerGame g=new RunnerGame(new Random(15));
            g.start(); clearCourse(g);
            float w=1.12f,h=RunnerGame.SALT_HEIGHT,d=1.12f;
            int expected=3;
            switch(kind) {
                case TOAST: w=1.08f;h=1.2f;d=1.24f;expected=4;break;
                case TAP: w=d=.81f;h=4.35f;expected=6;break;
                case KNIFE: w=1.08f;h=4.12f;d=.34f;expected=5;break;
                case MIXER: w=RunnerGame.TRACK_WIDTH;h=4.7f;d=.9f;expected=25;break;
                case PLATES: w=d=1.17f;h=4.08f;expected=10;break;
                case ICE_WAVE: continue;
                case PIN: w=RunnerGame.TRACK_WIDTH;h=d=1.04f;expected=5;break;
                case CROUTON: h=1.36f; expected=2; break;
                case PEPPER: h=4.05f; expected=5; break;
                case PEPPER_CROSS: w=RunnerGame.TRACK_WIDTH;h=1.08f; expected=5;break;
                case SALT_LONG: h=1.12f;d=3.35f;expected=4;break;
                case FORKS: w=RunnerGame.TRACK_WIDTH;h=2.5f;expected=9;break;
                default:break;
            }
            RunnerGame.Wave wave=new RunnerGame.Wave(0,3,-15f,0);
            wave.matchaRedirectTime=3;
            g.getWaveItems().add(wave);
            g.getObstacles().add(new RunnerGame.Obstacle(0,-15f,w,h,d,kind));
            g.update(.01f);
            check(g.getObstacles().isEmpty() && g.getCoinItems().size()==expected,"green layout "+kind);
            java.util.Set<String> cells=new java.util.HashSet<>();
            for(RunnerGame.Coin c:g.getCoinItems())
                check(c.green && cells.add(c.x+"/"+c.y+"/"+c.z),"distinct green coins");
            g.update(.01f);
            check(g.getCoinItems().size()==expected,"no duplicate conversion");
        }
    }

    private static void testLateCourse() {
        int rows=0, coins=0;
        for(int seed=0;seed<8;seed++) {
            RunnerGame g=new RunnerGame(new Random(seed));
            g.start();
            java.util.Set<Integer> positions=new java.util.HashSet<>();
            java.util.Set<RunnerGame.Coin> seen=new java.util.HashSet<>();
            while(g.getStepCount()<1250) {
                for(RunnerGame.Obstacle o:g.getObstacles()) {
                    if(o.z>=-6 && o.z<-5) {
                        float at=g.getDistance()-o.z;
                        if(g.getStepCount()>=750) positions.add(Math.round(at));
                    }
                }
                for(RunnerGame.Coin c:g.getCoinItems()) {
                    if(g.getStepCount()>=750 && seen.add(c)) coins++;
                }
                // Remove only after measuring so the normal spacing rules still run.
                g.getObstacles().removeIf(o->o.z>=-5);
                g.getWaveItems().removeIf(w->w.z>=-5);
                g.update(.02f);
                if(g.getState()!=RunnerGame.State.RUNNING) throw new AssertionError("course stopped");
            }
            rows+=positions.size();
        }
        check(rows>=8*32,"maintain obstacle density from 750 to 1250 steps");
        check(coins>=8*25,"late formations still spawn");
    }

    private static void testCoinCollection() {
        RunnerGame game = new RunnerGame(new Random(3));
        game.start();
        clearCourse(game);
        game.getCoinItems().add(new RunnerGame.Coin(game.getPlayerX(), 0.75f, 0.1f, 0f));
        game.update(0.01f);
        check(game.getCoinCount() == 1, "coin increments run currency");
        check(game.getStepCount() == 0, "coin is not score");
        check(game.getCoinItems().isEmpty(), "collected coin is removed");
        check(!game.getParticles().isEmpty(), "collection creates particles");
        game.getCoinItems().add(new RunnerGame.Coin(.70f,.75f,-.1f,0f));
        game.getCoinItems().add(new RunnerGame.Coin(.74f,.75f,-.1f,0f));
        game.getCoinItems().add(new RunnerGame.Coin(RunnerGame.laneX(2),.75f,-.1f,0f));
        game.update(.01f);
        check(game.getCoinCount()==2 && game.getCoinItems().size()==2,"slightly wider reach stays in lane");
    }

    private static void testCoinHitboxVectors() {
        RunnerGame.Vec3 groundedCenter = new RunnerGame.Vec3(
                0f, RunnerGame.PLAYER_HITBOX_CENTER_Y, RunnerGame.PLAYER_Z);
        RunnerGame.Vec3 halfExtents = RunnerGame.PLAYER_HITBOX_HALF_EXTENTS;
        check(RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(0f, RunnerGame.GROUND_COIN_Y, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, groundedCenter, halfExtents),
                "vector: ground coin overlaps the body");
        check(!RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(0f, 1.20f, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, groundedCenter, halfExtents),
                "vector: old lower high coin cannot be collected grounded");
        check(!RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(0f, 1.55f, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, groundedCenter, halfExtents),
                "vector: old upper high coin cannot be collected grounded");
        check(!RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(0f, RunnerGame.JUMP_COIN_Y, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, groundedCenter, halfExtents),
                "vector: jump coin is above the grounded body");
        check(!RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(0f, 3.35f, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, groundedCenter, halfExtents),
                "vector: arc coin is above the grounded body");
        check(RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(RunnerGame.PLAYER_HITBOX_HALF_X
                                        + RunnerGame.COIN_HITBOX_RADIUS,
                                RunnerGame.PLAYER_HITBOX_CENTER_Y, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, groundedCenter, halfExtents),
                "vector: horizontal boundary uses the sphere radius");
        check(!RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(RunnerGame.PLAYER_HITBOX_HALF_X
                                        + RunnerGame.COIN_HITBOX_RADIUS + 0.01f,
                                RunnerGame.PLAYER_HITBOX_CENTER_Y, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, groundedCenter, halfExtents),
                "vector: horizontal outside point does not hit");

        RunnerGame.Vec3 simplePeakCenter = new RunnerGame.Vec3(
                0f, RunnerGame.PLAYER_HITBOX_CENTER_Y + 1.45f, RunnerGame.PLAYER_Z);
        RunnerGame.Vec3 chargedPeakCenter = new RunnerGame.Vec3(
                0f, RunnerGame.PLAYER_HITBOX_CENTER_Y + 3.10f, RunnerGame.PLAYER_Z);
        check(RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(0f, RunnerGame.JUMP_COIN_Y, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, simplePeakCenter, halfExtents),
                "vector: simple jump reaches a jump coin");
        check(!RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(0f, 3.35f, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, simplePeakCenter, halfExtents),
                "vector: simple jump cannot reach an arc");
        check(RunnerGame.sphereIntersectsBox(
                        new RunnerGame.Vec3(0f, 3.95f, 0f),
                        RunnerGame.COIN_HITBOX_RADIUS, chargedPeakCenter, halfExtents),
                "vector: charged jump reaches the arc peak");
    }

    private static void testHighCoinsRequireJump() {
        RunnerGame grounded = new RunnerGame(new Random(39));
        grounded.start();
        clearCourse(grounded);
        grounded.getCoinItems().add(new RunnerGame.Coin(
                grounded.getPlayerX(), RunnerGame.JUMP_COIN_Y, 0.1f, 0f));
        grounded.update(0.01f);
        check(grounded.getCoinCount() == 0, "grounded player cannot collect a high coin");
        check(grounded.getCoinItems().size() == 1, "uncollected high coin remains");

        RunnerGame jumping = new RunnerGame(new Random(40));
        jumping.start();
        clearCourse(jumping);
        jumping.jump();
        for (int index = 0; index < 5; index++) {
            jumping.update(0.05f);
        }
        jumping.getCoinItems().add(new RunnerGame.Coin(
                jumping.getPlayerX(), RunnerGame.JUMP_COIN_Y, 0f, 0f));
        jumping.update(0.01f);
        check(jumping.getCoinCount() == 1, "simple jump collects a high coin");
    }

    private static void testPatterns() {
        for (RunnerGame.Pattern pattern: RunnerGame.Pattern.values()) {
            float previous=-1;
            for (int target:new int[]{10,18,35,50,60}) {
                RunnerGame g=new RunnerGame(new Random(25+target));
                g.start();
                while (g.getSpeed()<target) {
                    clearCourse(g);
                    g.update(.05f);
                }
                clearCourse(g);
                check(g.placePattern(pattern,1,0,true),"clear pattern");
                java.util.List<RunnerGame.Coin> coins=g.getCoinItems();
                int n=pattern==RunnerGame.Pattern.SHORT?6:pattern==RunnerGame.Pattern.LONG?8:3;
                check(coins.size()==n,"pattern size");
                check(coins.get(0).y==RunnerGame.GROUND_COIN_Y &&
                        coins.get(n-1).y==RunnerGame.GROUND_COIN_Y,"ground endpoints");
                if(pattern==RunnerGame.Pattern.ACROSS) {
                    for(int i=0;i<3;i++) check(coins.get(i).x==RunnerGame.laneX(i)
                            && coins.get(i).z==0,"transverse line");
                    continue;
                }
                float range=-coins.get(n-1).z;
                check(range>previous,"formation stretches with speed");
                previous=range;
                for(int i=1;i<n;i++) check(coins.get(i).z<coins.get(i-1).z,"ordered coins");
                if(n>3) {
                    check(g.getObstacles().size()==1,"safe obstacle at apex");
                    if(n==8) g.startJumpCharge(); else g.jump();
                }
                for(int i=0;i<150 && g.getCoinCount()<n;i++) g.update(.01f);
                check(g.getState()==RunnerGame.State.RUNNING && g.getCoinCount()==n,
                        "collect "+pattern+" at "+target+" got "+g.getCoinCount());
            }
        }
        RunnerGame blocked=new RunnerGame(new Random(7));
        blocked.start();
        clearCourse(blocked);
        blocked.getObstacles().add(new RunnerGame.Obstacle(0,-12,1,4.05f,1,RunnerGame.Obstacle.Kind.PEPPER));
        check(!blocked.placePattern(RunnerGame.Pattern.LONG,1,-7,true),"no lethal arc");
    }

    private static void testObstacleCollision() {
        RunnerGame game = new RunnerGame(new Random(4));
        game.start();
        clearCourse(game);
        game.getObstacles().add(new RunnerGame.Obstacle(game.getPlayerX(), 0.1f, 0.95f, 0.75f, 0.85f));
        game.update(0.01f);
        check(game.getState() == RunnerGame.State.GAME_OVER, "grounded obstacle collision");
        int score=game.getStepCount(), coins=game.getCoinCount();
        check(!game.resultsReady() && game.driftZ()==0,"no immediate loss screen");
        for (int tick=0; tick<70; tick++) {
            float front=game.getWaterZ();
            game.updateIdle(.05f);
            check(!game.resultsReady() && game.getWaterZ()<front,"flood advances before results");
            if (tick>=15) check(game.floodRise()==1 && game.driftZ()>game.getWaterZ(),
                    "fruit stays on flooded section");
        }
        game.updateIdle(.05f);
        game.updateIdle(.05f);
        game.updateIdle(.05f);
        check(game.resultsReady() && game.driftZ()<-15 && game.getWaterZ()<RunnerGame.SPAWN_Z,
                "distant floating fruit before final score");
        check(game.getStepCount()==score && game.getCoinCount()==coins,"no rewards while drifting");
        game.startIntro();
        check(!game.resultsReady() && game.lossTime()==0 && game.driftZ()==0,"restart clears flood");
    }

    private static void testJumpClearsObstacle() {
        RunnerGame game = new RunnerGame(new Random(5));
        game.start();
        clearCourse(game);
        game.jump();
        for (int index = 0; index < 5; index++) {
            game.update(0.05f);
        }
        game.getObstacles().add(new RunnerGame.Obstacle(game.getPlayerX(), 0f, 0.95f, 0.75f, 0.85f));
        game.update(0.01f);
        check(game.getState() == RunnerGame.State.RUNNING, "jump clears obstacle");
    }

    private static void testObstacleKinds() {
        RunnerGame game = new RunnerGame(new Random(15));
        boolean[] seen = new boolean[RunnerGame.Obstacle.Kind.values().length];
        for (int row = 0; row < 80; row++) {
            game.spawnRow(-100f - row * 8f);
            for (RunnerGame.Obstacle obstacle : game.getObstacles()) {
                seen[obstacle.kind.ordinal()] = true;
            }
        }
        check(seen[RunnerGame.Obstacle.Kind.SALT.ordinal()], "salt shakers spawn");
        check(seen[RunnerGame.Obstacle.Kind.PEPPER.ordinal()], "pepper shakers spawn");
        check(seen[RunnerGame.Obstacle.Kind.CROUTON.ordinal()], "bread croutons spawn");
    }

    private static void testSpawnLeavesFreeLanes() {
        RunnerGame game = new RunnerGame(new Random(6));
        for (int index = 0; index < 50; index++) {
            int before = game.getObstacles().size();
            game.spawnRow(-50f - index * 8f);
            int added = game.getObstacles().size() - before;
            check(added <= 2, "spacing may reserve an empty row");
            for (int k=before;k<before+added;k++) {
                RunnerGame.Obstacle o = game.getObstacles().get(k);
                if (o.kind==RunnerGame.Obstacle.Kind.PEPPER_CROSS)
                    check(added==1 && o.width==RunnerGame.TRACK_WIDTH,"crosswise pepper alone");
                else check(o.width<RunnerGame.LANE_WIDTH,"upright and long shakers leave room");
            }
        }
    }

    private static void testNoDuplicateCoins() {
        RunnerGame game = new RunnerGame(new Random(8));
        for (int row = 0; row < 50; row++) {
            game.getCoinItems().clear();
            game.spawnRow(-50f - row * 8f);
            for (int first = 0; first < game.getCoinItems().size(); first++) {
                RunnerGame.Coin firstCoin = game.getCoinItems().get(first);
                for (int second = first + 1; second < game.getCoinItems().size(); second++) {
                    RunnerGame.Coin secondCoin = game.getCoinItems().get(second);
                    boolean samePosition = firstCoin.x == secondCoin.x
                            && firstCoin.y == secondCoin.y
                            && firstCoin.z == secondCoin.z;
                    check(!samePosition, "duplicate coin position");
                }
            }
        }
    }

    private static void testCoinDensityReduced() {
        RunnerGame game = new RunnerGame(new Random(16));
        clearCourse(game);
        int rows = 300;
        for (int row = 0; row < rows; row++) {
            game.spawnRow(-100f - row * 8f);
        }
        int coins = game.getCoinItems().size();

        check(coins > 60, "coins remain present");
        check(coins < rows * 1.65f, "sparse row coins");
    }

    private static void testThreeLaneChoices() {
        for (int first = 0; first < 2; first++) {
            int safe = first == 0 ? 2 : 0;
            for (int lane = 0; lane < 3; lane++) {
                RunnerGame game = new RunnerGame(new Random(34));
                game.start();
                clearCourse(game);
                game.changeLane(lane - 1);
                for (int i = 0; i < 12; i++) game.update(.05f);
                clearCourse(game);
                RunnerGame.Wave wall = new RunnerGame.Wave(first, 2, -10f, 0f);
                game.getWaveItems().add(wall);
                RunnerGame.Obstacle blocker = new RunnerGame.Obstacle(RunnerGame.laneX(safe),
                        -10f, .62f, 1.08f, .62f, RunnerGame.Obstacle.Kind.PEPPER);
                game.getObstacles().add(blocker);
                game.update(.01f);
                check(game.getSafeLane() == safe, "warning identifies the open lane");
                check(game.getObstacles().contains(blocker), "ordinary wave cannot delete even a manually injected obstacle");
                wall.z = -.1f;
                game.update(.01f);
                check((game.getState() == RunnerGame.State.RUNNING) == (lane == safe),
                        "wall starting at " + first + " against lane " + lane);
            }
        }
    }

    private static void testWaveTypes() {
        RunnerGame game = new RunnerGame(new Random(17));
        clearCourse(game);
        RunnerGame.Wave full = null;
        RunnerGame.Wave giant = null;
        for (int index = 0; index < 20; index++) {
            game.spawnWave(-60f);
        }
        for (RunnerGame.Wave wave : game.getWaveItems()) {
            if (wave.laneCount == RunnerGame.LANE_COUNT && full == null) {
                full = wave;
            } else if (wave.laneCount == 2 && giant == null) {
                giant = wave;
            }
        }
        check(full != null, "full-width waves spawn");
        check(giant != null, "two-lane giant waves spawn");
        check(full != null && full.jumpable, "full wave can be jumped");
        check(giant != null && !giant.jumpable && giant.height > 5f, "giant wave cannot be jumped");
        check(giant != null && giant.firstLane >= 0 && giant.firstLane + 2 <= RunnerGame.LANE_COUNT,
                "giant wave leaves one safe lane");
    }

    private static void testWaveSpeeds() {
        RunnerGame game = new RunnerGame(new Random(24));
        clearCourse(game);
        boolean[] seen = new boolean[RunnerGame.MotionSpeed.values().length];
        for (int index = 0; index < 30; index++) {
            game.spawnWave(-60f);
        }
        for (RunnerGame.Wave wave : game.getWaveItems()) {
            seen[wave.motionSpeed.ordinal()] = true;
        }
        check(RunnerGame.MotionSpeed.values().length == 3, "three moving obstacle speeds");
        check(RunnerGame.MotionSpeed.SLOW.multiplier == 1.15f, "slow wave is 1.15");
        check(RunnerGame.MotionSpeed.NORMAL.multiplier == 1.30f, "normal wave is 1.30");
        check(RunnerGame.MotionSpeed.FAST.multiplier == 1.50f, "fast wave is 1.50");
        check(seen[RunnerGame.MotionSpeed.SLOW.ordinal()], "slow waves spawn");
        check(seen[RunnerGame.MotionSpeed.NORMAL.ordinal()], "normal waves spawn");
        check(seen[RunnerGame.MotionSpeed.FAST.ordinal()], "fast waves spawn");
        check(RunnerGame.MotionSpeed.SLOW.multiplier < RunnerGame.MotionSpeed.NORMAL.multiplier
                        && RunnerGame.MotionSpeed.NORMAL.multiplier
                        < RunnerGame.MotionSpeed.FAST.multiplier,
                "speed multipliers are ordered");
    }

    private static void testWaveAdvancesAtSelectedSpeed() {
        RunnerGame game = new RunnerGame(new Random(25));
        game.start();
        clearCourse(game);
        RunnerGame.Wave slow = new RunnerGame.Wave(
                0, RunnerGame.LANE_COUNT, -20f, 0f, RunnerGame.MotionSpeed.SLOW);
        RunnerGame.Wave normal = new RunnerGame.Wave(
                0, RunnerGame.LANE_COUNT, -20f, 0f, RunnerGame.MotionSpeed.NORMAL);
        RunnerGame.Wave fast = new RunnerGame.Wave(
                0, RunnerGame.LANE_COUNT, -20f, 0f, RunnerGame.MotionSpeed.FAST);
        game.getWaveItems().add(slow);
        game.getWaveItems().add(normal);
        game.getWaveItems().add(fast);
        float initialDistance = game.getDistance();
        game.update(0.05f);
        float traveled = game.getDistance() - initialDistance;
        check(RunnerGame.WAVE_SPAWN_Z < RunnerGame.PLAYER_Z
                        && RunnerGame.CAMERA_Z > RunnerGame.PLAYER_Z,
                "wave travels from distance toward camera");
        check(slow.z > -20f && slow.z < RunnerGame.CAMERA_Z, "wave advances toward camera");
        check(Math.abs(slow.z + 20f - traveled * RunnerGame.MotionSpeed.SLOW.multiplier) < 0.0001f,
                "slow wave uses selected speed");
        check(Math.abs(normal.z + 20f - traveled * RunnerGame.MotionSpeed.NORMAL.multiplier) < 0.0001f,
                "normal wave uses selected speed");
        check(Math.abs(fast.z + 20f - traveled * RunnerGame.MotionSpeed.FAST.multiplier) < 0.0001f,
                "fast wave uses selected speed");
        check(normal.z > slow.z && fast.z > normal.z, "fast wave advances faster");
    }

    private static void testClassicWavePreservesPath() {
        RunnerGame game = new RunnerGame(new Random(26));
        game.start();
        clearCourse(game);
        game.getObstacles().add(new RunnerGame.Obstacle(
                RunnerGame.laneX(2), -19.5f, 0.58f, 0.92f, 0.58f,
                RunnerGame.Obstacle.Kind.SALT));
        game.getWaveItems().add(new RunnerGame.Wave(
                0, RunnerGame.LANE_COUNT, -20f, 0f, RunnerGame.MotionSpeed.FAST));
        game.update(0.05f);
        check(game.getObstacles().size()==1, "tsunami preserves obstacles");
    }

    private static void testClassicWavePreservesAllLanes() {
        RunnerGame game = new RunnerGame(new Random(45));
        game.start();
        clearCourse(game);
        for (int lane = 0; lane < RunnerGame.LANE_COUNT; lane++) {
            game.getObstacles().add(new RunnerGame.Obstacle(
                    RunnerGame.laneX(lane), -19.5f, 0.58f, 0.92f, 0.58f,
                    RunnerGame.Obstacle.Kind.SALT));
        }
        game.getWaveItems().add(new RunnerGame.Wave(
                0, 2, -20f, 0f, RunnerGame.MotionSpeed.FAST));
        game.update(0.05f);
        check(game.getObstacles().size() == 3, "all lanes intact");
    }

    private static void testWaveSpawnPreservesObjects() {
        RunnerGame game = new RunnerGame(new PartialWaveRandom());
        game.start();
        clearCourse(game);
        for (int lane = 0; lane < RunnerGame.LANE_COUNT; lane++) {
            float x = RunnerGame.laneX(lane);
            game.getObstacles().add(new RunnerGame.Obstacle(
                    x, -60f, 0.58f, 0.92f, 0.58f, RunnerGame.Obstacle.Kind.SALT));
            game.getCoinItems().add(new RunnerGame.Coin(
                    x, RunnerGame.GROUND_COIN_Y, -60f, 0f));
            game.getMatchaItems().add(new RunnerGame.MatchaPickup(x, 0.85f, -60f, 0f));
        }
        game.spawnWave(-60f);
        RunnerGame.Wave wave = game.getWaveItems().get(0);
        check(wave.firstLane == 0 && wave.laneCount == 2,
                "deterministic partial wave covers two left lanes");
        check(game.getObstacles().size()==3 && game.getCoinItems().size()==3
                && game.getMatchaItems().size()==3,"normal spawn preserves course");
    }

    private static void testFullWaveCollisionAndJump() {
        RunnerGame grounded = new RunnerGame(new Random(18));
        grounded.start();
        clearCourse(grounded);
        grounded.getWaveItems().add(new RunnerGame.Wave(0, RunnerGame.LANE_COUNT, 0.1f, 0f));
        grounded.update(0.01f);
        check(grounded.getState() == RunnerGame.State.GAME_OVER, "grounded full wave collides");

        RunnerGame jumping = new RunnerGame(new Random(19));
        jumping.start();
        clearCourse(jumping);
        jumping.jump();
        for (int index = 0; index < 5; index++) {
            jumping.update(0.05f);
        }
        jumping.getWaveItems().add(new RunnerGame.Wave(0, RunnerGame.LANE_COUNT, 0f, 0f));
        jumping.update(0.01f);
        check(jumping.getState() == RunnerGame.State.RUNNING, "jump clears full wave");
    }

    private static void testGiantWaveRequiresLaneChange() {
        RunnerGame airborne = new RunnerGame(new Random(20));
        airborne.start();
        clearCourse(airborne);
        airborne.startJumpCharge();
        for (int index = 0; index < 5; index++) {
            airborne.update(0.05f);
        }
        RunnerGame.Wave giant = new RunnerGame.Wave(0, 2, 0f, 0f);
        airborne.getWaveItems().add(giant);
        airborne.update(0.01f);
        check(airborne.getState() == RunnerGame.State.GAME_OVER, "giant wave hits even when airborne");
        check(giant.coversX(RunnerGame.laneX(1)), "giant wave covers blocked lane");
        check(!giant.coversX(RunnerGame.laneX(2)), "giant wave leaves adjacent safe lane");

        RunnerGame safe = new RunnerGame(new Random(21));
        safe.start();
        clearCourse(safe);
        safe.changeLane(1);
        for (int index = 0; index < 20; index++) {
            safe.update(0.05f);
        }
        safe.getWaveItems().add(new RunnerGame.Wave(0, 2, 0f, 0f));
        safe.update(0.01f);
        check(safe.getState() == RunnerGame.State.RUNNING, "lane change avoids giant wave");
    }

    private static void testWaveWarning() {
        RunnerGame full = new RunnerGame(new Random(22));
        full.start();
        clearCourse(full);
        full.getWaveItems().add(new RunnerGame.Wave(0, RunnerGame.LANE_COUNT, -20f, 0f));
        full.update(0.01f);
        check(full.getWaveWarning() == 1, "full wave asks for a jump");

        RunnerGame giant = new RunnerGame(new Random(23));
        giant.start();
        clearCourse(giant);
        giant.getWaveItems().add(new RunnerGame.Wave(0, 2, -20f, 0f));
        giant.update(0.01f);
        check(giant.getWaveWarning() == 2, "giant wave asks for a lane change");

        RunnerGame slow = new RunnerGame(new Random(27));
        slow.start();
        clearCourse(slow);
        slow.getWaveItems().add(new RunnerGame.Wave(
                0, RunnerGame.LANE_COUNT, -45f, 0f, RunnerGame.MotionSpeed.SLOW));
        slow.update(0.01f);
        check(slow.getWaveWarning() == 0, "slow wave warning starts closer");

        RunnerGame fast = new RunnerGame(new Random(28));
        fast.start();
        clearCourse(fast);
        fast.getWaveItems().add(new RunnerGame.Wave(
                0, RunnerGame.LANE_COUNT, -45f, 0f, RunnerGame.MotionSpeed.FAST));
        fast.update(0.01f);
        check(fast.getWaveWarning() == 1, "fast wave warning starts earlier");
    }

    private static void testIntroSequence() {
        RunnerGame game = new RunnerGame(new Random(9));
        check(game.getState() == RunnerGame.State.READY, "menu preview starts ready");
        game.updateIdle(0.05f);
        check(game.getState() == RunnerGame.State.READY, "menu idle does not launch the game");
        check(game.getGlassAngle() == 0f, "menu glass waits upright");
        game.startIntro();
        check(game.getState() == RunnerGame.State.INTRO, "intro state starts");
        check(game.getGlassAngle() == 0f, "glass starts upright");
        for (int index = 0; index < 20; index++) {
            game.updateIntro(0.05f);
        }
        check(game.getGlassAngle() > 0f, "glass tips during intro");
        for (int index = 0; index < 80; index++) {
            game.updateIntro(0.05f);
        }
        check(game.getState() == RunnerGame.State.RUNNING, "intro hands over to running");
        check(game.getGlassAngle() == TipMotion.REST, "glass tip angle is capped");
        check(game.getWaterZ() <= 2.3f, "water follows behind the strawberry");
        check(game.getIntroTime() >= 4.6f, "intro has a readable duration");
        check(game.getStepCount() == 0, "intro does not increment step score");
    }

    private static void testWaterFollowsPlayer() {
        RunnerGame game = new RunnerGame(new Random(11));
        game.start();
        clearCourse(game);
        game.changeLane(1);
        for (int index = 0; index < 20; index++) {
            game.update(0.05f);
        }
        check(game.getPlayerX() > 0f, "player changes lane");
        check(game.getWaterX() > 0f, "water follows toward the player lane");
        check(game.getWaterX() < game.getPlayerX(), "water lags behind the player movement");
        check(Math.abs(game.getWaterZ() - 2.2f) <= 0.13f, "running waves stay behind the player");
    }

    private static void testFreezeDriedCrumbs() {
        RunnerGame game = new RunnerGame(new Random(10));
        game.start();
        clearCourse(game);
        for (int index = 0; index < 3; index++) {
            game.update(0.05f);
        }
        check(!game.getParticles().isEmpty(), "running creates dry crumbs");
        check(game.getParticles().get(0).color != 0xFFD95A, "crumbs use strawberry colors");
    }

    private static void testObjectRecycling() {
        RunnerGame game = new RunnerGame(new Random(7));
        game.start();
        clearCourse(game);
        game.getObstacles().add(new RunnerGame.Obstacle(0f, 7.99f, 0.95f, 0.75f, 0.85f));
        game.getWaveItems().add(new RunnerGame.Wave(0, RunnerGame.LANE_COUNT, 7.99f, 0f));
        game.update(0.05f);
        check(game.getObstacles().isEmpty(), "objects recycle behind camera");
        check(game.getWaveItems().isEmpty(), "waves recycle behind camera");
        check(game.getDistance() > 0f, "infinite distance advances");
    }

    private static void testSpeedIncrease() {
        RunnerGame game = new RunnerGame(new Random(29));
        game.start();
        clearCourse(game);
        for (int index = 0; index < 201; index++) {
            game.getObstacles().clear();
            game.getWaveItems().clear();
            game.update(0.05f);
        }
        check(game.getState() == RunnerGame.State.RUNNING, "speed test remains running");
        check(Math.abs(game.getSpeedBonus() - RunnerGame.SPEED_INCREASE_STEP) < 0.0001f,
                "speed increases by 0.05 after seven seconds");
        check(game.getSpeedIncreaseTimer() < 0.1f, "speed timer restarts after seven seconds");
    }

    private static void testMatchaUnlockAndCollection() {
        RunnerGame locked = new RunnerGame(new Random(30));
        locked.spawnMatcha(-20f);
        check(locked.getMatchaItems().isEmpty(), "locked matcha does not spawn");

        RunnerGame game = new RunnerGame(new Random(31));
        game.setMatchaUnlocked(true);
        game.start();
        clearCourse(game);
        game.spawnMatcha(-20f);
        check(game.getMatchaItems().size() == 1, "unlocked matcha can spawn");
        game.getMatchaItems().clear();
        game.getMatchaItems().add(new RunnerGame.MatchaPickup(
                game.getPlayerX(), 0.85f, 0.1f, 0f));
        game.update(0.01f);
        check(game.getMatchaItems().isEmpty(), "matcha pickup is collected");
        check(game.getMatchaEffectTime() == 7f, "matcha starts seven second effect");
        boolean greenParticle = false;
        for (RunnerGame.Particle particle : game.getParticles()) {
            if (particle.color == RunnerGame.MATCHA_GREEN) {
                greenParticle = true;
            }
        }
        check(greenParticle, "matcha creates green bubbles");
        for (int index = 0; index < 140; index++) {
            clearCourse(game);
            game.update(0.05f);
        }
        check(game.getMatchaEffectTime() == 0f, "matcha effect expires after seven seconds");
    }

    private static void testMatchaDestroysFixedObstacle() {
        RunnerGame game = new RunnerGame(new Random(32));
        game.setMatchaUnlocked(true);
        game.start();
        clearCourse(game);
        game.getMatchaItems().add(new RunnerGame.MatchaPickup(
                game.getPlayerX(), 0.85f, 0.1f, 0f));
        game.update(0.01f);
        game.getObstacles().add(new RunnerGame.Obstacle(
                game.getPlayerX(), 0.1f, 0.95f, 0.75f, 0.85f));
        game.update(0.01f);
        check(game.getState() == RunnerGame.State.RUNNING, "matcha prevents fixed obstacle death");
        check(game.getObstacles().isEmpty(), "matcha destroys the next fixed obstacle");
        check(game.getMatchaEffectTime() == 0f, "fixed obstacle consumes matcha effect");
        check(smokeCount(game)>0, "fixed obstacle smoke");
    }

    private static void testMatchaRedirectsWaveAndDropsGreenCoins() {
        RunnerGame game = new RunnerGame(new Random(33));
        game.setMatchaUnlocked(true);
        game.start();
        clearCourse(game);
        game.getMatchaItems().add(new RunnerGame.MatchaPickup(
                game.getPlayerX(), 0.85f, 0.1f, 0f));
        game.update(0.01f);
        RunnerGame.Wave wave = new RunnerGame.Wave(
                0, RunnerGame.LANE_COUNT, 0.1f, 0f, RunnerGame.MotionSpeed.NORMAL);
        game.getWaveItems().add(wave);
        game.update(0.01f);
        check(game.getState() == RunnerGame.State.RUNNING, "matcha prevents wave death");
        check(wave.matchaRedirectTime > 2.9f, "wave redirects for three seconds");
        check(game.getMatchaEffectTime() == 0f, "wave redirect consumes matcha immediately");
        float before = wave.z;
        game.update(0.05f);
        check(wave.z < before, "redirected wave moves in the opposite direction");
        float expectedDistance = game.getSpeed() * RunnerGame.MATCHA_WAVE_SPEED_MULTIPLIER * 0.05f;
        check(Math.abs(before - wave.z - expectedDistance) < 0.001f,
                "redirected wave uses 1.2 times player speed");
        game.getObstacles().add(new RunnerGame.Obstacle(
                wave.x, wave.z, 0.58f, 0.92f, 0.58f, RunnerGame.Obstacle.Kind.SALT));
        game.update(0.01f);
        check(game.getObstacles().isEmpty(), "redirected wave destroys obstacles");
        check(smokeCount(game)>0, "redirected obstacle smoke");
        int previousSmoke=smokeCount(game);
        for (MatchaProduct.Kind kind:MatchaProduct.Kind.values()) {
            RunnerGame.MatchaPickup item=new RunnerGame.MatchaPickup(wave.x,.85f,wave.z-1f,0);
            item.bonus=kind;
            game.getMatchaItems().add(item);
        }
        game.getCoinItems().add(new RunnerGame.Coin(wave.x,.75f,wave.z,0));
        game.update(.01f);
        check(game.getMatchaItems().size()==MatchaProduct.Kind.values().length, "redirect preserves all pickups");
        check(smokeCount(game)==previousSmoke+7, "only converted coin emits smoke");
        boolean greenDrop = false;
        for (RunnerGame.Coin coin : game.getCoinItems()) {
            if (coin.green && coin.value == RunnerGame.GREEN_COIN_VALUE) {
                greenDrop = true;
            }
        }
        check(greenDrop, "destroyed obstacle leaves a green coin");
        RunnerGame.Wave otherWave = new RunnerGame.Wave(
                0, 2, wave.z, 0f, RunnerGame.MotionSpeed.NORMAL);
        previousSmoke=smokeCount(game);
        game.getWaveItems().add(otherWave);
        game.update(0.01f);
        check(!game.getWaveItems().contains(otherWave),
                "redirected wave destroys other waves");
        check(smokeCount(game)>previousSmoke, "destroyed wave creates smoke");
        wave.z = -20f;
        game.getObstacles().add(new RunnerGame.Obstacle(0,-.1f,.58f,.92f,.58f));
        game.update(.01f);
        check(game.getState()==RunnerGame.State.GAME_OVER,"no second protection after wave");
    }

    private static void testRecovery() {
        RunnerGame g = new RunnerGame(new Random(5));
        g.start();
        clearCourse(g);
        g.spawnForks(-68f);
        g.spawnRow(-69f);
        g.spawnRow(-78f);
        g.spawnForks(-80f);
        check(g.getObstacles().size()==1, "full recovery area behind forks");
        g.spawnRow(-86f);
        check(g.getObstacles().size()>1 || !g.getCoinItems().isEmpty(), "spawning resumes after recovery");
        g.spawnRow(-108f);
        check(g.getObstacles().size()>1,"obstacles resume after protected section");
        RunnerGame.Wave w=new RunnerGame.Wave(0,3,-12f,0f);
        w.matchaRedirectTime=.42f;
        check(w.strength()>.45f && w.strength()<.55f,"wave shrinks smoothly");
    }

    private static void testBucket() {
        check(Math.abs(RunnerGame.SALT_HEIGHT-2.358f)<.0001f,"standing salt reduced by ten percent");
        for (int level=1; level<=4; level++) {
            RunnerGame trial = new RunnerGame(new Random(65));
            trial.setBonusLevels(level,5-level,0,0);
            trial.start();
            clearCourse(trial);
            for (boolean isBucket : new boolean[]{true,false}) {
                RunnerGame.MatchaPickup pickup = new RunnerGame.MatchaPickup(0,.85f,0,0);
                pickup.bonus=isBucket ? MatchaProduct.Kind.BUCKET : MatchaProduct.Kind.MATCHA;
                trial.getMatchaItems().add(pickup);
            }
            trial.update(.01f);
            check(trial.getMatchaEffectTime()==MatchaProduct.seconds(level),"matcha level");
            check(trial.getBucketTime()==MatchaProduct.seconds(5-level),"bucket level");
        }
        RunnerGame g = new RunnerGame(new Random(11));
        g.setBucketUnlocked(true);
        g.start();
        clearCourse(g);
        RunnerGame.MatchaPickup bucket = new RunnerGame.MatchaPickup(0,.85f,0,0);
        bucket.bonus=MatchaProduct.Kind.BUCKET;
        g.getMatchaItems().add(bucket);
        for (int i=0;i<3;i++) g.getCoinItems().add(new RunnerGame.Coin(
                RunnerGame.laneX(i),3.7f,-5f,0,i==1));
        g.update(.01f);
        check(g.getBucketTime()==7f && g.getMatchaEffectTime()==0f,"independent bucket");
        g.togglePause();
        g.update(.05f);
        check(g.getBucketTime()==7f,"pause freezes attraction");
        g.togglePause();
        for(int i=0;i<20;i++) g.update(.01f);
        check(g.getCoinCount()==5,"pull all lanes and preserve green bonus");
        for(int i=0;i<679;i++) { clearCourse(g); g.update(.01f); }
        check(g.getBucketTime()>0 && g.getBucketTime()<.011f,"active just before seven seconds");
        g.update(.01f);
        check(g.getBucketTime()==0,"exact expiry");
        g.getCoinItems().add(new RunnerGame.Coin(RunnerGame.laneX(0),.75f,-1,0));
        for (int i=0;i<15;i++) g.update(.01f);
        check(g.getCoinCount()==5,"distant lane no longer collected after expiry");
        g.start();
        check(g.getBucketTime()==0,"reset");
    }

    private static void testFootClearance() {
        for(boolean stack:new boolean[]{false,true}) {
            for(int start:new int[]{25,40,52,75}) {
                for(int held:new int[]{0,12,45}) {
                    RunnerGame g=new RunnerGame(new Random(65));
                    g.setStackedFeet(stack);
                    g.start();
                    clearCourse(g);
                    g.getObstacles().add(new RunnerGame.Obstacle(0,-start*.1f,1.12f,1.12f,
                            3.35f,RunnerGame.Obstacle.Kind.SALT_LONG));
                    if(held==0) g.jump(); else g.startJumpCharge();
                    for(int i=0;i<120;i++) {
                        if(i==held) g.endJumpCharge();
                        g.update(.01f);
                    }
                    boolean clears=start==40 || (start==52 && held>=12) || (start==75 && held==45);
                    check((g.getState()==RunnerGame.State.RUNNING)==clears,
                            "foot clearance, stack="+stack+" start="+start+" held="+held);
                }
            }
        }
    }

    private static void testShakerJumps() {
        for (RunnerGame.Obstacle.Kind kind : RunnerGame.Obstacle.Kind.values()) {
            if(kind!=RunnerGame.Obstacle.Kind.SALT && kind!=RunnerGame.Obstacle.Kind.PEPPER &&
                    kind!=RunnerGame.Obstacle.Kind.SALT_LONG && kind!=RunnerGame.Obstacle.Kind.PEPPER_CROSS) continue;
            for (int charge=0;charge<2;charge++) {
                RunnerGame g = new RunnerGame(new Random(17));
                g.start();
                clearCourse(g);
                float h=kind==RunnerGame.Obstacle.Kind.PEPPER?4.05f:
                        kind==RunnerGame.Obstacle.Kind.SALT?RunnerGame.SALT_HEIGHT:1.12f;
                g.getObstacles().add(new RunnerGame.Obstacle(0,charge==1?-6f:-4f,1.08f,h,
                        kind==RunnerGame.Obstacle.Kind.SALT_LONG?3.35f:1.08f,kind));
                if(charge==1) g.startJumpCharge(); else g.jump();
                for(int i=0;i<80;i++) g.update(.01f);
                boolean success=kind==RunnerGame.Obstacle.Kind.SALT_LONG ||
                        kind==RunnerGame.Obstacle.Kind.PEPPER_CROSS ||
                        (kind!=RunnerGame.Obstacle.Kind.PEPPER && charge==1);
                check((g.getState()==RunnerGame.State.RUNNING)==success,"shaker "+kind+" charge "+charge);
            }
        }
    }

    private static void testWaveLifetime() {
        RunnerGame game=new RunnerGame(new Random(33));
        game.start();
        clearCourse(game);
        RunnerGame.Wave wave=new RunnerGame.Wave(0,RunnerGame.LANE_COUNT,-20f,0f);
        wave.matchaRedirectTime=RunnerGame.MATCHA_WAVE_DURATION;
        game.getWaveItems().add(wave);
        for (int index = 0; index < 61; index++) {
            game.getObstacles().clear();
            game.getCoinItems().clear();
            game.update(0.05f);
        }
        check(!game.getWaveItems().contains(wave), "spent wave never returns");
        check(wave.matchaRedirectTime == 0f, "wave redirect ends after three seconds");
    }

    private static void testGreenCoinValue() {
        RunnerGame game = new RunnerGame(new Random(34));
        game.start();
        clearCourse(game);
        game.getCoinItems().add(new RunnerGame.Coin(
                game.getPlayerX(), 0.75f, 0.1f, 0f, true));
        game.update(0.01f);
        check(game.getCoinCount() == RunnerGame.GREEN_COIN_VALUE,
                "green coin adds three gold coins");
    }

    private static void testFastFallAndRoll() {
        RunnerGame game = new RunnerGame(new Random(35));
        game.start();
        clearCourse(game);
        game.jump();
        game.update(0.05f);
        game.slideDown();
        check(game.isFastFalling(), "down slide starts fast fall in air");
        check(game.getPlayerVelocityY() == RunnerGame.FAST_FALL_VELOCITY,
                "fast fall uses a strong downward velocity");
        float heightBeforeFall = game.getPlayerY();
        game.update(0.01f);
        check(game.getPlayerY() < heightBeforeFall, "fast fall moves toward the ground");
        for (int index = 0; index < 10; index++) {
            game.update(0.02f);
        }
        check(game.getPlayerY() == 0f && !game.isFastFalling(),
                "fast fall lands and resets");

        game.slideDown();
        check(game.isRolling(), "down slide rolls while grounded");
        check(game.getRollTime() == RunnerGame.ROLL_DURATION, "roll has a short duration");
        game.jump();
        check(game.getPlayerVelocityY() == 0f, "roll cannot be cancelled by a jump");
        for (int index = 0; index < 20; index++) {
            game.update(0.05f);
        }
        check(!game.isRolling(), "roll ends automatically");
    }

    private static int smokeCount(RunnerGame game) {
        int count = 0;
        for (RunnerGame.Particle particle : game.getParticles()) {
            if (particle.color == RunnerGame.MATCHA_SMOKE) count++;
        }
        return count;
    }

    private static void testMatchaForks() {
        for (boolean roll : new boolean[]{true,false}) {
            RunnerGame game = new RunnerGame(new Random(94));
            game.setMatchaUnlocked(true);
            game.start();
            clearCourse(game);
            game.getMatchaItems().add(new RunnerGame.MatchaPickup(0,.85f,-.1f,0));
            game.update(.01f);
            if (roll) game.slideDown();
            game.getObstacles().add(new RunnerGame.Obstacle(0,-1f,3*RunnerGame.LANE_WIDTH,
                    2.5f,.9f,RunnerGame.Obstacle.Kind.FORKS));
            for (int i=0;i<20;i++) game.update(.01f);
            check(game.getState()==RunnerGame.State.RUNNING,"pass with shield");
            check((game.getMatchaEffectTime()>0)==roll,"only a safe roll keeps shield");
            check((smokeCount(game)>0)==!roll,"only destruction creates smoke");
            check(game.getObstacles().isEmpty()!=roll,"safe roll preserves forks");
            for (int i=0;i<10;i++) game.update(.05f);
            check(smokeCount(game)==0,"smoke dissipates");
        }
    }

    private static void testFastCrossing() {
        RunnerGame game = new RunnerGame(new Random(95));
        game.start();
        while (game.getSpeed()<RunnerGame.MAX_SPEED && game.getState()==RunnerGame.State.RUNNING) {
            clearCourse(game);
            game.update(.05f);
        }
        clearCourse(game);
        game.getObstacles().add(new RunnerGame.Obstacle(0,-.7f,3*RunnerGame.LANE_WIDTH,
                2.5f,.9f,RunnerGame.Obstacle.Kind.FORKS));
        game.update(.01f);
        check(game.getState()==RunnerGame.State.GAME_OVER,"fork cannot skip player in one tick");
    }

    private static void testForkObstacles() {
        RunnerGame game = new RunnerGame(new Random(36));
        game.start();
        clearCourse(game);
        game.spawnForks(-20f);
        check(game.getObstacles().size() == 1, "fork obstacle spawns");
        RunnerGame.Obstacle fork = game.getObstacles().get(0);
        check(fork.kind == RunnerGame.Obstacle.Kind.FORKS, "fork kind is distinct");
        check(fork.width == RunnerGame.LANE_WIDTH * 3f, "forks occupy three lanes");
        check(fork.height > 2f, "forks cannot be jumped over");

        game.getObstacles().clear();
        game.getObstacles().add(new RunnerGame.Obstacle(
                game.getPlayerX(), 0.1f, RunnerGame.LANE_WIDTH * 3f, 2.5f, 0.9f,
                RunnerGame.Obstacle.Kind.FORKS));
        game.slideDown();
        game.update(0.01f);
        check(game.getState() == RunnerGame.State.RUNNING,
                "middle lane roll passes under forks");

        RunnerGame jumping = new RunnerGame(new Random(37));
        jumping.start();
        clearCourse(jumping);
        jumping.jump();
        for (int index = 0; index < 5; index++) {
            jumping.update(0.05f);
        }
        jumping.getObstacles().add(new RunnerGame.Obstacle(
                jumping.getPlayerX(), 0f, RunnerGame.LANE_WIDTH * 3f, 2.5f, 0.9f,
                RunnerGame.Obstacle.Kind.FORKS));
        jumping.update(0.01f);
        check(jumping.getState() == RunnerGame.State.GAME_OVER,
                "jumping cannot clear forks");

        RunnerGame side = new RunnerGame(new Random(38));
        side.start();
        clearCourse(side);
        side.changeLane(1);
        for (int index = 0; index < 20; index++) {
            side.update(0.05f);
        }
        side.getObstacles().add(new RunnerGame.Obstacle(
                RunnerGame.laneX(1), 0f, RunnerGame.LANE_WIDTH * 3f, 2.5f, 0.9f,
                RunnerGame.Obstacle.Kind.FORKS));
        side.slideDown();
        side.update(0.01f);
        check(side.getState() == RunnerGame.State.GAME_OVER,
                "rolling on a side lane does not clear forks");
    }

    private static final class PartialWaveRandom extends Random {
        @Override
        public boolean nextBoolean() {
            return false;
        }

        @Override
        public int nextInt(int bound) {
            return 0;
        }

        @Override
        public float nextFloat() {
            return 0.5f;
        }
    }

    private static void clearCourse(RunnerGame game) {
        game.getObstacles().clear();
        game.getCoinItems().clear();
        game.getWaveItems().clear();
        game.getMatchaItems().clear();
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
