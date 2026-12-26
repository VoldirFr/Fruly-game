package fruly.game;

import fruly.game.MatchaProduct.Kind;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

final class RunnerRenderer implements GLSurfaceView.Renderer {
    interface EventListener {
        void onCoinsCollected(int count);
        void onGameOver();

        void onStateChanged();
    }

    private static final String VERTEX_SHADER = FruitShader.VERTEX +
            "uniform vec3 uFlood;\n" +
            "uniform mat4 uModel;\n" +
            "uniform mat4 uViewProjection;\n" +
            "uniform mat4 uView;\n" +
            "attribute vec4 aPosition;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec4 aColor;\n" +
            "varying vec4 vColor;\n" +
            "varying float vLight;\n" +
            "varying mediump float vTrackZ;\n" +
            "varying float vDepth;\n" +
            "varying float vSpecular;\n" +
            "varying float vRim;\n" +
            "void main() {\n" +
            "  vec4 world = uModel * aPosition;\n" +
            "  if(uFlood.x>0.) {\n" +
            "    float d=world.z-uFlood.y;\n" +
            "    float ripple=.052*sin(world.z*2.9+uFlood.z+world.x*2.6)+.025*sin(world.x*5.-uFlood.z+world.z*1.6);\n" +
            "    float lip=smoothstep(0.,.85,d);\n" +
            "    world.y=mix(.018,world.y+uFlood.x*ripple,lip);\n" +
            "  }\n" +
            "  vTrackZ = world.z;\n" +
            "  gl_Position = uViewProjection * world;\n" +
            "  vec4 viewPosition = uView * world;\n" +
            "  vDepth = max(0.0, -viewPosition.z);\n" +
            "  mat3 normalMatrix = mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz);\n" +
            "  vec3 normal = normalize(normalMatrix * aNormal);\n" +
            "  mat3 viewNormalMatrix = mat3(uView[0].xyz, uView[1].xyz, uView[2].xyz);\n" +
            "  vec3 viewNormal = normalize(viewNormalMatrix * normal);\n" +
            "  vec3 viewDirection = normalize(-viewPosition.xyz);\n" +
            "  vec3 lightDirection = normalize(vec3(0.35, 0.85, 0.45));\n" +
            "  float diffuse = max(dot(normal, lightDirection), 0.0);\n" +
            "  vec3 reflected = reflect(-lightDirection, normal);\n" +
            "  vSpecular = pow(max(dot(reflected, viewDirection), 0.0), 24.0);\n" +
            "  vRim = pow(1.0 - max(dot(viewNormal, viewDirection), 0.0), 2.0);\n" +
            "  vLight = 0.60 + 0.40 * diffuse;\n" +
            "  vLocal=aPosition.xyz; vNormal=normal; vFacing=dot(viewNormal,viewDirection);\n" +
            "  vColor = aColor;\n" +
            "  if(uFlood.x>0.) {\n" +
            "    float wash=.5+.3*sin(world.x*3.+world.z*1.6+uFlood.z)+.2*cos(world.z*3.1-world.x);\n" +
            "    vColor.rgb=mix(vec3(.08,.58,.75),vec3(.44,.9,.85),wash);\n" +
            "  }\n" +
            "}\n";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" + FruitShader.FRAGMENT + CupPrint.GLSL +
            "uniform float uWaterCut;\n" +
            "uniform float uAlpha;\n" +
            "varying vec4 vColor;\n" +
            "varying float vLight;\n" +
            "varying mediump float vTrackZ;\n" +
            "varying float vDepth;\n" +
            "varying float vSpecular;\n" +
            "varying float vRim;\n" +
            "void main() {\n" +
            "  if (vTrackZ >= uWaterCut) discard;\n" +
            "  float fog = smoothstep(45.0, 120.0, vDepth);\n" +
            "  vec3 lit = (uFruit < -1.5 ? bucketInk(vColor.rgb,vLocal) : uFruit < -0.5 ? cupInk(vColor.rgb,vLocal) : vColor.rgb) * (vLight + vSpecular * 0.16);\n" +
            "  lit += vec3(vSpecular * 0.035 + vRim * 0.025);\n" +
            "  vec3 fogColor = vec3(0.58, 0.76, 0.65);\n" +
            "  if(uFruit>0.5) lit=paint(vColor.rgb);\n" +
                "  gl_FragColor = vec4(mix(lit, fogColor, fog * 0.45), vColor.a * uAlpha);\n" +
            "}\n";

    private static final float KITCHEN_FRONT_Z = 12.5f;
    private static final float KITCHEN_BACK_Z = -55f;
    private static final float KITCHEN_CENTER_Z = (KITCHEN_FRONT_Z + KITCHEN_BACK_Z) * 0.5f;
    private static final float KITCHEN_DEPTH = KITCHEN_FRONT_Z - KITCHEN_BACK_Z;
    // Uniform scale fits the outer tips to three lanes and sets both handles on the track.
    private static final float FORK_CROSS_ANGLE = 42f;
    private static final float FORK_ROOT_Y = 1.96718f;
    private static final float FORK_SCALE = .584203f;
    private static final float FORK_Z_OFFSET = .145f;


    private final RunnerGame game;
    private final EventListener eventListener;
    private SkinCatalog.Id playerSkin;
    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] kitchenView = new float[16];
    private final float[] viewProjection = new float[16];
    private final float[] kitchenViewProjection = new float[16];
    private final float[] model = new float[16];
    private final float[] local = new float[16];
    private final float[] playerRoot = new float[16];

    private volatile boolean hostPaused;
    private long lastFrameNanos;
    private float elapsed;
    private int program;
    private int positionHandle;
    private int normalHandle;
    private int colorHandle;
    private int modelHandle;
    private int viewHandle;
    private int viewProjectionHandle;
    private int floodHandle;
    private int waterCutHandle;
    private int alphaHandle;

    private Mesh woodLight;
    private Mesh woodDark;
    private Mesh woodGrain;
    private Mesh woodRail;
    private Mesh laneGroove;
    private Mesh saltBody;
    private Mesh saltCap;
    private Mesh pepperBody;
    private Mesh pepperCap;
    private Mesh shakerHole;
    private final Mesh forkMesh;
    private Mesh coin;
    private Mesh greenCoin;
    private Mesh matchaCup, fruitBucket, veganLabel, sugarLabel;
    private Mesh[] miniFruits;
    private int materialHandle;
    private Mesh matchaBubble;
    private Mesh matchaSmoke;
    private Mesh particleGold;
    private Mesh particleRed;
    private Mesh particlePink;
    private FruitRenderer fruitRenderer;
    private Mesh playerShadow;
    private Mesh kitchenFloor;
    private Mesh kitchenWall;
    private Mesh kitchenCeiling;
    private Mesh kitchenCabinet;
    private Mesh kitchenCabinetAlt;
    private Mesh kitchenCounter;
    private Mesh kitchenCounterEdge;
    private Mesh kitchenDark;
    private Mesh kitchenMetal;
    private Mesh kitchenWindow;
    private Mesh kitchenTile;
    private Mesh kitchenJar;
    private Mesh kitchenBurner;
    private Mesh sink, hob, board, stackedBucket, counterSlab;
    private final IntroCamera introCamera = new IntroCamera();
    private Mesh water, floodTile;
    private Mesh incomingWave;
    private Mesh incomingMatchaWave;
    private Mesh waterFoam;
    private Mesh matchaFoam;
    private Mesh glass;
    private Mesh stream, dropMesh;
    private Mesh[] croutons;
    private static final float BOARD_WIDTH = RunnerGame.TRACK_WIDTH+.82f;

    private final android.content.res.Resources resources;

    RunnerRenderer(RunnerGame game, EventListener eventListener, SkinCatalog.Id playerSkin, android.content.res.Resources resources) {
        this.resources=resources;
        forkMesh = Mesh.fork(resources.openRawResource(R.raw.fourchette));
        this.game = game;
        this.eventListener = eventListener;
        this.playerSkin = playerSkin == null ? SkinCatalog.Id.STRAWBERRY : playerSkin;
    }

    void setPlayerSkin(SkinCatalog.Id selected) {
        if (playerSkin == selected) return;
        playerSkin = selected;
        fruitRenderer = new FruitRenderer(selected, materialHandle);
    }

    void setHostPaused(boolean hostPaused) {
        this.hostPaused = hostPaused;
        lastFrameNanos = 0L;
    }

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        GLES20.glClearColor(0.58f, 0.76f, 0.65f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
        normalHandle = GLES20.glGetAttribLocation(program, "aNormal");
        colorHandle = GLES20.glGetAttribLocation(program, "aColor");
        modelHandle = GLES20.glGetUniformLocation(program, "uModel");
        viewHandle = GLES20.glGetUniformLocation(program, "uView");
        viewProjectionHandle = GLES20.glGetUniformLocation(program, "uViewProjection");
        floodHandle = GLES20.glGetUniformLocation(program, "uFlood");
        waterCutHandle = GLES20.glGetUniformLocation(program, "uWaterCut");
        alphaHandle = GLES20.glGetUniformLocation(program, "uAlpha");

        woodLight = Mesh.cube(0xF0CF95);
        woodDark = Mesh.cube(0xEAC58D);
        woodGrain = Mesh.cube(0xDBAD72);
        woodRail = Mesh.roundedBox(0x286E58);
        laneGroove = Mesh.cube(0xAB7846);
        saltBody = Mesh.shaker(false);
        saltCap = Mesh.cylinderY(40, 0.5f, 1f, 0x367557);
        pepperBody = Mesh.shaker(true);
        pepperCap = Mesh.cylinderY(40, 0.5f, 1f, 0x286E58);
        shakerHole = Mesh.sphere(12, 8, 0x4A4A46);
        coin = Mesh.coin(48);
        greenCoin = Mesh.coin(48, true);
        matchaCup = Mesh.takeawayCup();
        BucketLabel.load(resources);
        fruitBucket = Mesh.fruitBucket();
        veganLabel = Mesh.veganLabel();
        sugarLabel = Mesh.noSugarLabel();
        miniFruits = new Mesh[]{Mesh.smallFruit(0xF34845),Mesh.smallFruit(0xFFAF19),
                Mesh.smallFruit(0xE44A98),Mesh.smallFruit(0x94CE36)};
        materialHandle = GLES20.glGetUniformLocation(program, "uFruit");
        matchaSmoke = Mesh.sphere(10, 7, RunnerGame.MATCHA_SMOKE);
        matchaBubble = Mesh.sphere(16, 12, RunnerGame.MATCHA_GREEN);
        particleGold = Mesh.sphere(12, 8, 0xFFD95A);
        particleRed = Mesh.sphere(12, 8, 0xE85A68);
        particlePink = Mesh.sphere(12, 8, 0xF3A0A8);
        fruitRenderer = new FruitRenderer(playerSkin, materialHandle);
        playerShadow = Mesh.sphere(20, 12, 0x203B3A);
        sink = Kitchen.sink();
        hob = Kitchen.stove();
        board = Kitchen.vegetables();
        stackedBucket = Mesh.fruitBucket(false);
        counterSlab = Mesh.cube(0xFFC875);
        kitchenFloor = Mesh.cube(0x92BBA7);
        kitchenWall = Mesh.cube(0xFFECC6);
        kitchenCeiling = Mesh.cube(0x6BA78A);
        kitchenCabinet = Mesh.roundedBox(0x22634E);
        kitchenCabinetAlt = Mesh.roundedBox(0x418763);
        kitchenCounter = Mesh.roundedBox(0xFFC875);
        kitchenCounterEdge = Mesh.roundedBox(0xC58542);
        kitchenDark = Mesh.roundedBox(0x183D3B);
        kitchenMetal = Mesh.roundedBox(0xFFF0CB);
        kitchenWindow = Mesh.roundedBox(0xA1E2DC);
        kitchenTile = Mesh.roundedBox(0xA5CCA3);
        kitchenJar = Mesh.cylinderY(32, 0.16f, 0.42f, 0xA5CCA3);
        kitchenBurner = Mesh.cylinderY(32, 0.16f, 0.03f, 0x4A4A46);
        water = Mesh.water();
        floodTile = Mesh.floodTile();
        incomingWave = Mesh.tsunami();
        incomingMatchaWave = Mesh.tsunami(true);
        waterFoam = Mesh.sphere(12, 8, 0xE7F7FF);
        matchaFoam = Mesh.sphere(12, 8, 0xC9F7D4);
        glass = Mesh.glass();
        stream = Mesh.cylinderY(14,.5f,1f,0x45C9EF);
        dropMesh = Mesh.sphere(12,8,0x54CDEB);
        croutons = new Mesh[]{Mesh.crouton(7),Mesh.crouton(31)};
        lastFrameNanos = 0L;
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        float aspect = height == 0 ? 1f : width / (float) height;
        Matrix.perspectiveM(projection, 0, 75f, aspect, 0.1f, 140f);
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        float delta = frameDelta();
        if (!hostPaused && game.getState() != RunnerGame.State.PAUSED) {
            elapsed += delta;
            RunnerGame.State previousState = game.getState();
            int previousCoins = game.getCoinCount();
            if (previousState == RunnerGame.State.INTRO) {
                game.updateIntro(delta);
            } else if (previousState == RunnerGame.State.RUNNING) {
                game.update(delta);
            } else {
                game.updateIdle(delta);
            }
            int collected = game.getCoinCount() - previousCoins;
            if (collected > 0) {
                eventListener.onCoinsCollected(collected);
            }
            if (previousState != RunnerGame.State.GAME_OVER
                    && game.getState() == RunnerGame.State.GAME_OVER) {
                eventListener.onGameOver();
            }
            if (previousState != game.getState()) {
                eventListener.onStateChanged();
            }
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        if (program == 0) {
            return;
        }
        GLES20.glUseProgram(program);
        updateCamera();
        setViewUniforms(view, viewProjection);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(true);
        GLES20.glUniform1f(waterCutHandle, 1024f);
        drawKitchen();
        // Keep the near track independent of the distant scenery projection.
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT);
        drawTable();
        // Clip only obstacle geometry and its shadows at the trailing waterline.
        // A long shaker can still extend into the playable part of the track.
        if (game.getState()!=RunnerGame.State.READY && game.getState()!=RunnerGame.State.INTRO)
            GLES20.glUniform1f(waterCutHandle, game.getWaterZ());
        drawContactShadows();
        drawObstacles();
        boolean flooding = game.getState() == RunnerGame.State.GAME_OVER;
        if (!flooding) GLES20.glUniform1f(waterCutHandle, 1024f);
        drawMatchaPickups();
        drawCoins();
        if (flooding) {
            drawIncomingWaves();
            GLES20.glUniform1f(waterCutHandle, 1024f);
        }
        drawPlayer();
        if (!flooding) drawIncomingWaves();
        drawWater();
        drawGlass();
        drawParticles();
    }

    private float frameDelta() {
        long now = System.nanoTime();
        float delta = 0f;
        if (lastFrameNanos != 0L && now > lastFrameNanos) {
            delta = Math.min(0.05f, (now - lastFrameNanos) / 1_000_000_000f);
        }
        lastFrameNanos = now;
        return delta;
    }

    private void updateCamera() {
        if (game.getState() == RunnerGame.State.INTRO) {
            updateIntroCamera();
            return;
        }
        float follow = game.getState()==RunnerGame.State.GAME_OVER
                ? CharacterAnimation.smoothStep((game.lossTime()-.5f)/(RunnerGame.FLOAT_SECONDS-.5f)) : 0f;
        float cameraX = game.getPlayerX() * .32f * (1f-follow);
        Matrix.setLookAtM(
                view,
                0,
                cameraX,
                RunnerGame.CAMERA_Y,
                RunnerGame.CAMERA_Z - 3f*follow,
                cameraX * 0.70f,
                RunnerGame.CAMERA_LOOK_Y,
                RunnerGame.CAMERA_LOOK_Z,
                0f,
                1f,
                0f
        );
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
    }

    private void updateIntroCamera() {
        introCamera.update(game.getIntroTime(),game.getPlayerX());
        Matrix.setLookAtM(view,0,introCamera.x,introCamera.y,introCamera.z,
                introCamera.lookX,introCamera.lookY,introCamera.lookZ,0f,1f,0f);
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
    }

    private void setViewUniforms(float[] viewMatrix, float[] projectionMatrix) {
        GLES20.glUniformMatrix4fv(viewHandle, 1, false, viewMatrix, 0);
        GLES20.glUniformMatrix4fv(viewProjectionHandle, 1, false, projectionMatrix, 0);
    }

    private void drawKitchen() {
        if (game.getState() == RunnerGame.State.INTRO) {
            System.arraycopy(view,0,kitchenView,0,16);
        } else Matrix.setLookAtM(
                kitchenView,
                0,
                0f,
                RunnerGame.CAMERA_Y,
                RunnerGame.CAMERA_Z,
                0f,
                RunnerGame.CAMERA_LOOK_Y,
                RunnerGame.CAMERA_LOOK_Z,
                0f,
                1f,
                0f
        );
        Matrix.multiplyMM(kitchenViewProjection, 0, projection, 0, kitchenView, 0);
        setViewUniforms(kitchenView, kitchenViewProjection);
        drawKitchenShell();
        // Keep the centre clear for the HUD. Side rails recede towards the back wall.
        for (int side = -1; side <= 1; side += 2) {
            drawCube(kitchenCabinet, side * 1.45f, 5.38f, KITCHEN_CENTER_Z,
                    0.08f, 0.08f, KITCHEN_DEPTH, 0f);
            for (int i = 0; i < 5; i++) {
                float z = 4.7f - 4.2f * i;
                drawCube(kitchenCounter, side * 1.45f, 5.29f, z, 0.30f, 0.10f, 1.26f, 0f);
                drawCube(kitchenMetal, side * 1.45f, 5.22f, z, 0.23f, 0.065f, 1.18f, 0f);
            }
        }
        drawKitchenCabinets();
        drawKitchenBackdrop();
        drawCube(sink,6.25f,1.14f,Kitchen.SINK_Z,1,1,1,0);
        drawCube(hob,-6.25f,1.14f,Kitchen.STOVE_Z,1,1,1,0);
        drawCube(board,-6.18f,1.14f,-8.7f,1,1,1,0);
        GLES20.glUniform1f(materialHandle,-2f);
        for (int tier=0;tier<3;tier++) {
            for (int i=0;i<3-tier;i++) {
                float j=i-(2-tier)*.5f;
                drawCube(tier==2?fruitBucket:stackedBucket,
                        6.16f+.41f*j,1.14f+tier*.824f,Kitchen.STACK_Z+.88f*j,1,1,1,-65f);
            }
        }
        GLES20.glUniform1f(materialHandle,0f);
        // Rounded herb planters on the side counters, outside the playable lanes.
        for(int side=-1;side<=1;side+=2) {
            for(int i=0;i<3;i++) {
                float x=side*5.58f, z=-22f-i*9f+side*2;
                drawCylinder(saltBody,x,1.14f,z,.58f,.52f,.58f);
                drawCylinder(pepperBody,x,1.62f,z,.44f,.05f,.44f);
                for(int leaf=-1;leaf<=1;leaf++) {
                    Matrix.setIdentityM(model,0);
                    Matrix.translateM(model,0,x+leaf*.16f,1.85f,z);
                    Matrix.rotateM(model,0,-leaf*39f,0,0,1);
                    Matrix.scaleM(model,0,.24f,leaf==0?.79f:.62f,.34f);
                    drawMesh(leaf==0?matchaBubble:matchaSmoke,model);
                }
            }
        }
        setViewUniforms(view, viewProjection);
    }

    private void drawKitchenShell() {
        drawCube(kitchenFloor, 0f, -0.40f, KITCHEN_CENTER_Z,
                16f, 0.20f, KITCHEN_DEPTH, 0f);
        drawCube(kitchenCeiling, 0f, 5.55f, KITCHEN_CENTER_Z,
                16f, 0.20f, KITCHEN_DEPTH, 0f);
        drawCube(kitchenWall, -7.7f, 2.6f, KITCHEN_CENTER_Z,
                0.30f, 5.6f, KITCHEN_DEPTH, 0f);
        drawCube(kitchenWall, 7.7f, 2.6f, KITCHEN_CENTER_Z,
                0.30f, 5.6f, KITCHEN_DEPTH, 0f);
        drawCube(kitchenWall, 0f, 2.6f, KITCHEN_BACK_Z,
                15.7f, 5.6f, 0.30f, 0f);
        drawCube(kitchenWall, 0f, 2.6f, KITCHEN_FRONT_Z,
                15.7f, 5.6f, 0.30f, 0f);
        drawCube(kitchenTile, -7.52f, 1.65f, KITCHEN_CENTER_Z,
                0.08f, 1.5f, KITCHEN_DEPTH, 0f);
        drawCube(kitchenTile, 7.52f, 1.65f, KITCHEN_CENTER_Z,
                0.08f, 1.5f, KITCHEN_DEPTH, 0f);
        drawCube(kitchenTile, 0f, 1.65f, KITCHEN_BACK_Z + 0.16f,
                15.2f, 1.5f, 0.08f, 0f);
        drawCube(kitchenCounterEdge, -7.7f, 2.75f, KITCHEN_BACK_Z,
                0.38f, 5.8f, 0.38f, 0f);
        drawCube(kitchenCounterEdge, 7.7f, 2.75f, KITCHEN_BACK_Z,
                0.38f, 5.8f, 0.38f, 0f);
        drawCube(kitchenCounterEdge, -7.7f, 2.75f, KITCHEN_FRONT_Z,
                0.38f, 5.8f, 0.38f, 0f);
        drawCube(kitchenCounterEdge, 7.7f, 2.75f, KITCHEN_FRONT_Z,
                0.38f, 5.8f, 0.38f, 0f);
        drawCube(kitchenCounterEdge, -7.52f, 2.6f, KITCHEN_BACK_Z + 0.18f,
                0.12f, 5.6f, 0.12f, 0f);
        drawCube(kitchenCounterEdge, 7.52f, 2.6f, KITCHEN_BACK_Z + 0.18f,
                0.12f, 5.6f, 0.12f, 0f);
        drawCube(kitchenCounterEdge, 0f, 5.38f, KITCHEN_BACK_Z,
                15.7f, 0.18f, 0.18f, 0f);
        drawCube(kitchenCounterEdge, 0f, 5.38f, KITCHEN_FRONT_Z,
                15.7f, 0.18f, 0.18f, 0f);
        drawCube(kitchenCounterEdge, -7.7f, 5.38f, KITCHEN_CENTER_Z,
                0.18f, 0.18f, KITCHEN_DEPTH, 0f);
        drawCube(kitchenCounterEdge, 7.7f, 5.38f, KITCHEN_CENTER_Z,
                0.18f, 0.18f, KITCHEN_DEPTH, 0f);
    }

    private void counterSection(float x,float start,float end) {
        drawCube(counterSlab,x,1.05f,(start+end)*.5f,2.5f,.18f,end-start,0);
    }

    private void upperSection(int side,float start,float end) {
        float middle=(start+end)*.5f;
        drawCube(kitchenCabinet,side*6.45f,3.25f,middle,1.8f,1.5f,end-start,0);
        drawCube(kitchenCounterEdge,side*5.52f,2.48f,middle,.10f,.10f,end-start,0);
    }

    private void drawKitchenCabinets() {
        for (int side = -1; side <= 1; side += 2) {
            float baseX = side * 6.25f;
            drawCube(kitchenDark, baseX, 0.08f, KITCHEN_CENTER_Z,
                    2.3f, 0.16f, KITCHEN_DEPTH, 0f);
            drawCube(kitchenCabinet, baseX, 0.45f, KITCHEN_CENTER_Z,
                    2.3f, 1.1f, KITCHEN_DEPTH, 0f);
            if (side>0) {
                counterSection(baseX,KITCHEN_BACK_Z,Kitchen.SINK_Z-Kitchen.SINK_HALF);
                counterSection(baseX,Kitchen.SINK_Z+Kitchen.SINK_HALF,KITCHEN_FRONT_Z);
            } else counterSection(baseX,KITCHEN_BACK_Z,KITCHEN_FRONT_Z);
            drawCube(kitchenCounterEdge, side * 5f, 1.16f, KITCHEN_CENTER_Z,
                    .10f,.10f,KITCHEN_DEPTH,0f);
            // Leave an open bay for the extractor, tap and stack.
            upperSection(side,KITCHEN_BACK_Z,-17f);
            upperSection(side,side>0?-7f:-13f,KITCHEN_FRONT_Z);
        }
        for (int end = 0; end < 2; end++) {
            float wallZ = end == 0 ? KITCHEN_BACK_Z : KITCHEN_FRONT_Z;
            float direction = end == 0 ? 1f : -1f;
            float cabinetZ = wallZ + direction * 0.8f;
            drawCube(kitchenDark, 0f, 0.08f, cabinetZ,
                    15.4f, 0.16f, 1.6f, 0f);
            drawCube(kitchenCabinet, 0f, 0.45f, cabinetZ,
                    15.4f, 1.1f, 1.6f, 0f);
            drawCube(kitchenCounter, 0f, 1.05f, cabinetZ,
                    15.4f, 0.18f, 1.8f, 0f);
            drawCube(kitchenCounterEdge, 0f, 1.16f, wallZ + direction * 1.7f,
                    15.4f, 0.10f, 0.10f, 0f);
        }
        drawCube(kitchenCabinet, -4.9f, 3.5f, KITCHEN_BACK_Z + 0.8f,
                5.4f, 1.5f, 0.8f, 0f);
        drawCube(kitchenCabinetAlt, 4.9f, 3.5f, KITCHEN_BACK_Z + 0.8f,
                5.4f, 1.5f, 0.8f, 0f);
        drawCube(kitchenCabinet, 0f, 3.5f, KITCHEN_FRONT_Z - 0.8f,
                15.4f, 1.5f, 0.8f, 0f);
        for (int index = 0; index < 16; index++) {
            float doorZ = KITCHEN_BACK_Z + 2f + index * 4f;
            Mesh doorMesh = (index & 1) == 0 ? kitchenCabinet : kitchenCabinetAlt;
            for (int side = -1; side <= 1; side += 2) {
                drawCube(doorMesh, side * 5.08f, 0.48f, doorZ,
                        0.06f, 0.78f, 2.8f, 0f);
                drawCube(kitchenMetal, side * 4.99f, 0.65f, doorZ + 0.8f,
                        0.06f, 0.06f, 0.35f, 0f);
                if (doorZ>-18f && doorZ<(side>0?-6f:-12f)) continue;
                drawCube(doorMesh, side * 5.52f, 3.25f, doorZ,
                        0.06f, 1.15f, 2.8f, 0f);
                drawCube(kitchenMetal, side * 5.43f, 3.15f, doorZ + 0.8f,
                        0.06f, 0.06f, 0.35f, 0f);
            }
        }
        for (int index = 0; index < 7; index++) {
            float doorX = -6f + index * 2f;
            Mesh doorMesh = (index & 1) == 0 ? kitchenCabinetAlt : kitchenCabinet;
            drawCube(doorMesh, doorX, 0.48f, KITCHEN_BACK_Z + 1.62f,
                    1.8f, 0.78f, 0.06f, 0f);
            drawCube(kitchenMetal, doorX + 0.55f, 0.65f, KITCHEN_BACK_Z + 1.68f,
                    0.35f, 0.06f, 0.06f, 0f);
        }
        for (int index = 0; index < 6; index++) {
            float doorX = index < 3 ? -6f + index * 2f : 2f + (index - 3) * 2f;
            Mesh doorMesh = (index & 1) == 0 ? kitchenCabinet : kitchenCabinetAlt;
            drawCube(doorMesh, doorX, 3.5f, KITCHEN_BACK_Z + 1.23f,
                    1.8f, 1.15f, 0.06f, 0f);
            drawCube(kitchenMetal, doorX + 0.55f, 3.15f, KITCHEN_BACK_Z + 1.29f,
                    0.35f, 0.06f, 0.06f, 0f);
        }
    }

    private void drawKitchenBackdrop() {
        drawCube(kitchenWindow, 0f, 3.5f, KITCHEN_BACK_Z + 0.18f,
                3.2f, 2.1f, 0.08f, 0f);
        drawCube(kitchenCounterEdge, -1.65f, 3.5f, KITCHEN_BACK_Z + 0.24f,
                0.12f, 2.3f, 0.12f, 0f);
        drawCube(kitchenCounterEdge, 1.65f, 3.5f, KITCHEN_BACK_Z + 0.24f,
                0.12f, 2.3f, 0.12f, 0f);
        drawCube(kitchenCounterEdge, 0f, 2.45f, KITCHEN_BACK_Z + 0.24f,
                3.4f, 0.12f, 0.12f, 0f);
        drawCube(kitchenCounterEdge, 0f, 4.55f, KITCHEN_BACK_Z + 0.24f,
                3.4f, 0.12f, 0.12f, 0f);
        drawCube(kitchenCounterEdge, 0f, 3.5f, KITCHEN_BACK_Z + 0.24f,
                0.08f, 2.1f, 0.10f, 0f);
        drawCube(kitchenCounterEdge, 0f, 3.5f, KITCHEN_BACK_Z + 0.24f,
                3.2f, 0.08f, 0.10f, 0f);
        drawCube(kitchenDark, -5.3f, 0.65f, KITCHEN_BACK_Z + 1f,
                2f, 1.3f, 1.5f, 0f);
        drawCube(kitchenCounter, -5.3f, 1.33f, KITCHEN_BACK_Z + 1f,
                2.1f, 0.10f, 1.6f, 0f);
        drawCylinder(kitchenBurner, -5.75f, 1.39f, KITCHEN_BACK_Z + 0.6f, 1f);
        drawCylinder(kitchenBurner, -4.75f, 1.39f, KITCHEN_BACK_Z + 0.6f, 1f);
        drawCylinder(kitchenBurner, -5.75f, 1.39f, KITCHEN_BACK_Z + 1.4f, 1f);
        drawCylinder(kitchenBurner, -4.75f, 1.39f, KITCHEN_BACK_Z + 1.4f, 1f);
        drawCube(kitchenMetal, -5.3f, 3f, KITCHEN_BACK_Z + 1.2f,
                2.2f, 0.35f, 1.4f, 0f);
        drawCube(kitchenCounter, 5.3f, 1.45f, KITCHEN_BACK_Z + 1f,
                1.8f, 2.9f, 1.5f, 0f);
        drawCube(kitchenDark, 5.3f, 1.55f, KITCHEN_BACK_Z + 1.78f,
                1.65f, 0.05f, 0.05f, 0f);
        drawCube(kitchenMetal, 5.15f, 1.75f, KITCHEN_BACK_Z + 1.85f,
                0.07f, 0.65f, 0.07f, 0f);
        drawCylinder(kitchenJar, -1.2f, 1.23f, KITCHEN_BACK_Z + 1f, 1f);
        drawCylinder(kitchenJar, 1.2f, 1.23f, KITCHEN_BACK_Z + 1f, 1f);
        drawCylinder(kitchenJar, -6.1f, 1.14f, -32f, 1f);
        drawCylinder(kitchenJar, 6.1f, 1.14f, 4f, 1f);
    }

    private static final int PLANKS = 24;
    private static final float RAIL_WIDTH = .12f;

    private float plankCenter(int index) {
        return 6f - index * RunnerGame.PLANK_LENGTH + game.getDistance() % RunnerGame.PLANK_LENGTH;
    }

    private void drawTable() {
        float distance = game.getDistance();
        int baseIndex = (int) Math.floor(distance / RunnerGame.PLANK_LENGTH);
        for (int index = 0; index < PLANKS; index++) {
            float z = plankCenter(index);
            int plankIndex = baseIndex + index;
            drawCube((plankIndex & 1) == 0 ? woodLight : woodDark,
                    0f, -0.18f, z, BOARD_WIDTH, 0.32f, 3.985f, 0f);
            drawCube(woodRail, -((BOARD_WIDTH-RAIL_WIDTH)*.5f), -0.02f, z, RAIL_WIDTH, 0.18f, 3.98f, 0f);
            drawCube(woodRail, ((BOARD_WIDTH-RAIL_WIDTH)*.5f), -0.02f, z, RAIL_WIDTH, 0.18f, 3.98f, 0f);
            for (int lane = 1; lane < RunnerGame.LANE_COUNT; lane++) {
                float x = (lane - RunnerGame.LANE_COUNT*.5f) * RunnerGame.LANE_WIDTH;
                drawCube(laneGroove, x, 0.005f, z, 0.038f, 0.018f, 3.92f, 0f);
            }
            for (int grain = 0; grain < 2; grain++) {
                float firstHash = hash(plankIndex * 17 + grain * 31);
                float secondHash = hash(plankIndex * 43 + grain * 19);
                float x = (firstHash * 2f - 1f) * 1.37f;
                float grainZ = z + (secondHash * 2f - 1f) * 1.5f;
                float length = 0.5f + secondHash * 1.8f;
                drawCube(woodGrain, x, 0.012f, grainZ,
                        length, 0.012f, 0.025f, (firstHash - 0.5f) * 0.25f);
            }
        }
    }

    private float hash(int value) {
        float result = (float) Math.sin(value * 12.9898f) * 43758.5453f;
        return result - (float) Math.floor(result);
    }

    private void drawContactShadows() {
        GLES20.glDepthMask(false);
        for (RunnerGame.Obstacle item : game.getObstacles()) {
            if (item.z < -32f || item.z>8f) continue;
            if(item.kind==RunnerGame.Obstacle.Kind.FORKS) {
                for(int sign=-1;sign<=1;sign+=2)
                    drawCubeAlpha(playerShadow,item.x+sign*1.6f,.016f,item.z,.71f,.018f,.4f,0,.28f);
            } else {
                drawCubeAlpha(playerShadow,item.x,.015f,item.z,item.width*1.34f,.018f,item.depth*1.22f,0,.26f);
            }
        }
        GLES20.glDepthMask(true);
    }

    private void drawObstacles() {
        for (RunnerGame.Obstacle obstacle : game.getObstacles()) {
            if (obstacle.z < -80f || obstacle.z > 9f) {
                continue;
            }
            if (obstacle.kind == RunnerGame.Obstacle.Kind.FORKS) {
                drawForks(obstacle);
                continue;
            }
            if (obstacle.kind == RunnerGame.Obstacle.Kind.CROUTON) {
                int variant = obstacle.x==0f ? 0 : 1;
                drawCube(croutons[variant],obstacle.x,obstacle.height*.5f,obstacle.z,
                        obstacle.width,obstacle.height,obstacle.depth,variant==0?-5f:5f);
                continue;
            }
            boolean across = obstacle.kind == RunnerGame.Obstacle.Kind.PEPPER_CROSS;
            boolean along = obstacle.kind == RunnerGame.Obstacle.Kind.SALT_LONG;
            boolean pepper = across || obstacle.kind == RunnerGame.Obstacle.Kind.PEPPER;
            float length = across ? obstacle.width : along ? obstacle.depth : obstacle.height;
            float diameter = across || along ? obstacle.height : obstacle.width;
            Matrix.setIdentityM(playerRoot,0);
            Matrix.translateM(playerRoot,0,obstacle.x,obstacle.height*.5f,obstacle.z);
            if (along) Matrix.rotateM(playerRoot,0,90,1,0,0);
            if (across) Matrix.rotateM(playerRoot,0,-90,0,0,1);
            Matrix.translateM(playerRoot,0,0,-length*.5f,0);
            float neck = length * ShakerShape.neck(pepper);
            shakerPart(pepper?pepperBody:saltBody,0,0,0,diameter,neck,diameter);
            shakerPart(pepper?pepperCap:saltCap,0,neck,0,diameter*.92f,
                    length-neck-(pepper?length*.06f:0),diameter*.92f);
            if (pepper) {
                shakerPart(pepperCap,0,length*.94f,0,diameter*.34f,length*.06f,diameter*.34f);
            } else {
                for(int i=0;i<5;i++) {
                    double a=i*Math.PI*.4;
                    shakerPart(shakerHole,.23f*(float)Math.cos(a),length,.23f*(float)Math.sin(a),
                            .105f,.026f,.105f);
                }
            }
        }
    }

    private void shakerPart(Mesh mesh,float x,float y,float z,float w,float h,float d) {
        System.arraycopy(playerRoot,0,model,0,16);
        Matrix.translateM(model,0,x,y,z);
        Matrix.scaleM(model,0,w,h,d);
        drawMesh(mesh,model);
    }

    private void drawForks(RunnerGame.Obstacle obstacle) {
        drawFork(obstacle, -FORK_CROSS_ANGLE, -FORK_Z_OFFSET);
        drawFork(obstacle, FORK_CROSS_ANGLE, FORK_Z_OFFSET);
    }

    private void drawFork(RunnerGame.Obstacle obstacle, float angle, float zOffset) {
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, obstacle.x, FORK_ROOT_Y, obstacle.z + zOffset);
        Matrix.rotateM(model, 0, angle, 0f, 0f, 1f);
        Matrix.scaleM(model, 0, FORK_SCALE, FORK_SCALE, FORK_SCALE);
        drawMesh(forkMesh, model);
    }

    private void drawMatchaPickups() {
        for (RunnerGame.MatchaPickup matcha : game.getMatchaItems()) {
            if (matcha.z < -80f || matcha.z > 9f) {
                continue;
            }
            float wave = (float)Math.sin(elapsed * 2.65f + matcha.phase);
            float lift = .23f + .065f * wave;
            float shade = .61f - .055f * wave;
            GLES20.glDepthMask(false);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, matcha.x, .024f, matcha.z);
            Matrix.scaleM(model, 0, shade, .022f, shade);
            drawMesh(playerShadow, model, .20f - .045f * wave);
            GLES20.glDepthMask(true);

            // Pivot about the centre, keeping the print facing the approaching player.
            Matrix.setIdentityM(playerRoot, 0);
            Matrix.translateM(playerRoot, 0, matcha.x, lift + .44f, matcha.z);
            Matrix.rotateM(playerRoot, 0,
                    (float)Math.sin(elapsed * 1.65f + matcha.phase) * 28f, 0f, 1f, 0f);
            Matrix.rotateM(playerRoot, 0,
                    (float)Math.sin(elapsed * 2.2f + matcha.phase) * 4f, 0f, 0f, 1f);
            Matrix.translateM(playerRoot, 0, 0f, (matcha.bonus==Kind.VEGAN || matcha.bonus==Kind.NO_SUGAR) ? .12f : -.44f, 0f);
            boolean sugar=matcha.bonus==Kind.NO_SUGAR, vegan=matcha.bonus==Kind.VEGAN, bucket=matcha.bonus==Kind.BUCKET;
            GLES20.glUniform1f(materialHandle,(vegan||sugar)?0f:bucket?-2f:-1f);
            drawMesh(sugar?sugarLabel:vegan?veganLabel:bucket?fruitBucket:matchaCup,playerRoot);
            GLES20.glUniform1f(materialHandle,0f);
        }
    }

    private void drawCoins() {
        for (RunnerGame.Coin coinItem : game.getCoinItems()) {
            if (coinItem.z < -80f || coinItem.z > 9f) {
                continue;
            }
            float bob = (float) Math.sin(elapsed * 3f + coinItem.phase) * 0.08f;
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, coinItem.x, coinItem.y + bob, coinItem.z);
            Matrix.rotateM(model, 0,
                    (float) Math.sin(elapsed * 2f + coinItem.phase) * 16f, 1f, 0f, 0f);
            Matrix.rotateM(model, 0, elapsed * 140f + coinItem.phase * 57.2958f, 0f, 1f, 0f);
            if (game.getBucketTime()>0f) {
                int variant = coinItem.green ? 3 : (int)(coinItem.phase*3f)%3;
                drawMesh(miniFruits[variant],model);
            } else drawMesh(coinItem.green ? greenCoin : coin, model);
        }
    }

    private void drawPlayer() {
        float runPhase = game.getRunPhase();
        boolean running = game.getState() == RunnerGame.State.RUNNING
                || game.getState() == RunnerGame.State.PAUSED;
        float roll = game.isRolling() ? 1f - game.getRollTime() / RunnerGame.ROLL_DURATION : 0f;
        float drawX = game.getPlayerX();
        boolean lost = game.getState()==RunnerGame.State.GAME_OVER;
        float t = game.lossTime();
        float rise = lost ? game.floodRise() : 0f;
        float z = lost ? game.driftZ() : RunnerGame.PLAYER_Z;
        float bob = (float)Math.sin(6.6f*t);
        float y = game.getPlayerY()*(1f-rise) + rise*(.46f + .084f*bob);
        if (lost) drawX = game.driftX();
        float clearance = 0f;
        for (RunnerGame.Obstacle fork : game.getObstacles()) {
            if (lost) break;
            if (fork.kind != RunnerGame.Obstacle.Kind.FORKS) continue;
            float dz = fork.z - RunnerGame.PLAYER_Z;
            float dx = game.getPlayerX() - fork.x;
            boolean exiting = fork.rolledUnder && dz >= .55f && game.getPlayerY() == 0f;
            if ((!game.isRolling() && !exiting) || Math.abs(dz) >= 1.65f) continue;
            float blend = CharacterAnimation.smoothStep((1.65f-Math.abs(dz))/1.1f)
                    * CharacterAnimation.smoothStep((RunnerGame.FORK_PASS_HALF_WIDTH+.3f-Math.abs(dx))/.3f);
            if (blend <= clearance) continue;
            clearance = blend;
            drawX = game.getPlayerX() - .86f*dx*blend;
            if (!game.isRolling()) roll = 1f;
        }
        roll = CharacterAnimation.forkRoll(roll, clearance);
        float shadowScale = Math.max(0.48f, 1f - game.getPlayerY() * 0.16f);
        GLES20.glDepthMask(false);
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, drawX, 0.035f, RunnerGame.PLAYER_Z);
        Matrix.scaleM(model, 0, 0.88f * shadowScale, 0.035f, 0.52f * shadowScale);
        if (rise<1f) drawMesh(playerShadow, model, .24f*(1f-rise));
        GLES20.glDepthMask(true);

        Matrix.setIdentityM(playerRoot, 0);
        Matrix.translateM(playerRoot, 0, drawX, y, z);
        if (lost) {
            Matrix.translateM(playerRoot,0,0,.76f,0);
            Matrix.rotateM(playerRoot,0, rise*(13f*bob-8f),0,0,1);
            Matrix.rotateM(playerRoot,0, rise*(-23f+8f*(float)Math.sin(5.3f*t)),1,0,0);
            Matrix.translateM(playerRoot,0,0,-.76f,0);
        }
        Matrix.scaleM(playerRoot, 0, 1f-.10f*clearance, 1f, 1f);
        Matrix.rotateM(playerRoot, 0,
                (game.getTargetX() - game.getPlayerX()) * -10f * (1f-clearance)*(1f-rise), 0f, 0f, 1f);
        float lean = running
                ? RunnerPose.lean(game.getSpeed(),game.getPlayerVelocityY())
                : -2f;
        Matrix.rotateM(playerRoot, 0, lean * (1f - CharacterAnimation.tuck(roll)), 1f, 0f, 0f);

        // Local +Z points to the viewer in the lobby. The runner travels along -Z.
        float yaw = CharacterAnimation.heading(game.getState() == RunnerGame.State.READY,
                game.getState() == RunnerGame.State.INTRO, game.getIntroTime());
        if (lost) yaw += 180f*CharacterAnimation.smoothStep((t-.12f)/1.1f)
                + rise*16f*(float)Math.sin(3.6f*t);
        Matrix.rotateM(playerRoot, 0, yaw, 0f, 1f, 0f);
        GLES20.glUniform1f(alphaHandle, 1f);
        fruitRenderer.draw(
                playerRoot,
                runPhase,
                (game.getPlayerX() - game.getTargetX())*(1f-rise),
                game.getPlayerVelocityY()*(1f-rise),
                game.getPlayerY()*(1f-rise),
                game.getJumpChargeTime() / RunnerGame.MAX_JUMP_CHARGE,
                roll,
                running,
                modelHandle,
                positionHandle,
                normalHandle,
                colorHandle
        );
    }

    private void drawIncomingWaves() {
        GLES20.glDepthMask(false);
        for (RunnerGame.Wave wave : game.getWaveItems()) {
            if (wave.z < -80f || wave.z > 9f) {
                continue;
            }
            boolean redirected = wave.matchaRedirectTime > 0f;
            Mesh waveMesh = redirected ? incomingMatchaWave : incomingWave;
            Mesh foamMesh = redirected ? matchaFoam : waterFoam;
            if(!redirected && !wave.jumpable && wave.z > -34f && wave.z < 0f) {
                float laneX=RunnerGame.laneX(wave.firstLane==0?RunnerGame.LANE_COUNT-1:0);
                for(int i=0;i<3;i++) {
                    float z=wave.z+.9f+i*.65f;
                    for(int side=-1;side<=1;side+=2)
                        drawCubeAlpha(matchaFoam,laneX+side*.17f,.036f,z,.46f,.022f,.1f,-side*32,.94f);
                }
            }
            float strength=wave.strength();
            if (strength<.005f) continue;
            float height=wave.height*strength;
            float width=wave.width*(float)Math.sqrt(strength);
            float animation = elapsed * (3.5f + wave.motionSpeed.multiplier * 2f);
            float surge = (float) Math.sin(animation + wave.phase) * .10f * strength;
            float depthScale = wave.depth * strength / 1.4f;
            surge -= .74f*depthScale;
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, wave.x, 0f, wave.z - 0.18f + surge);
            Matrix.scaleM(model, 0, width / 7.5f, height * 0.94f, depthScale);
            drawMesh(waveMesh, model, 0.42f*strength);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, wave.x, 0f, wave.z + surge);
            Matrix.scaleM(model, 0, width / 7.5f, height, depthScale);
            drawMesh(waveMesh, model, (wave.jumpable ? 0.84f : 0.90f)*strength);

            // A second line of bubbles follows the curled lip, not the flat base.
            int foamCount = wave.laneCount * 5;
            float segmentWidth = width / foamCount;
            float foamHeight = (wave.jumpable ? .14f : .32f)*strength;
            for (int index = 0; index < foamCount; index++) {
                float foamX = wave.x - width * 0.5f + segmentWidth * (index + 0.5f);
                float crest = (float) Math.sin(animation * 1.3f + wave.phase + index * 0.7f);
                float foamY = height * (0.88f + crest * 0.08f);
                float foamZ = wave.z + surge + depthScale
                        * (1.05f + (float) Math.cos(animation + index) * 0.15f);
                drawCubeAlpha(foamMesh, foamX, foamY, foamZ,
                        segmentWidth * 1.4f, foamHeight, .27f,
                        crest * 0.12f, 0.90f*strength);
                if(!wave.jumpable) {
                    float rise=(elapsed*.78f + index*.38197f + wave.phase)%1f;
                    float size=(.045f+.095f*rise)*strength;
                    drawCubeAlpha(foamMesh,foamX,height*rise*.83f,
                            wave.z+.09f+surge+.65f*depthScale*rise,size,size*1.5f,size,0,.6f);
                }
                if (index % 2 == 0) {
                    float sprayY = height * (1.02f
                            + (float) Math.sin(animation * 1.5f + index) * 0.12f);
                    float sprayZ = wave.z + surge + depthScale
                            * (1.15f + (float) Math.cos(animation * 1.2f + index) * 0.20f);
                    drawCubeAlpha(foamMesh, foamX, sprayY, sprayZ,
                            foamHeight*.53f, foamHeight*.7f, foamHeight*.53f, 0f, 0.87f);
                }
            }
            drawCubeAlpha(foamMesh, wave.x, 0.08f, wave.z + surge + depthScale * 0.15f,
                    width, .08f*strength, .22f*strength, 0f, .65f*strength);
        }
        GLES20.glDepthMask(true);
    }

    private void drawWater() {
        RunnerGame.State state = game.getState();
        if (state == RunnerGame.State.READY) return;
        boolean intro=state==RunnerGame.State.INTRO;
        float t=game.getIntroTime();
        float fraction=intro ? flow.landed(t) : 1f;
        if (fraction<=.0001f) return;
        float radius=(float)Math.sqrt(fraction);
        float spread=intro ? radius*(.48f+.52f*CharacterAnimation.smoothStep((t-1.54f)/1.25f)) : 1f;
        float width=(BOARD_WIDTH-2f*RAIL_WIDTH)*spread;
        float center=intro ? -2.01f*(1-spread) : 0f;
        float front=intro ? GlassPour.Z+(game.getWaterZ()-GlassPour.Z)*spread : game.getWaterZ();
        float length=radius*(.29f+.71f*spread);
        float depth=fraction/(spread*length);
        float base=.06f*depth-.025f;
        boolean flooding=state==RunnerGame.State.GAME_OVER;
        float rise=flooding ? game.floodRise() : 0f;
        GLES20.glDepthMask(false);
        if (flooding) {
            base+=.76f*rise;
            // Each water patch shares its lateral bounds and Z limits with one plank.
            // Sample motion in world coordinates so neighbouring edges always coincide.
            GLES20.glUniform3f(floodHandle,1f,front,elapsed*4.5f);
            for (int i=0;i<PLANKS;i++) {
                float middle=plankCenter(i);
                float end=middle+RunnerGame.PLANK_LENGTH*.5f;
                if (end<=front) break;
                float start=Math.max(front,middle-RunnerGame.PLANK_LENGTH*.5f);
                Matrix.setIdentityM(model,0);
                Matrix.translateM(model,0,0,base+.025f,start);
                Matrix.scaleM(model,0,width/7.5f,1f,(end-start)/8f);
                drawMesh(floodTile,model,.82f+.15f*rise);
            }
            GLES20.glUniform3f(floodHandle,0,0,0);
        } else {
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model,0,center,base,front);
            Matrix.scaleM(model,0,width/7.5f,1f,length);
            drawMesh(water,model,.82f);
        }
        if (rise>0) drawWake(base, rise);
        for(int index=0;index<4;index++) {
            float waveZ=front+(.12f+index*.32f+.1f*(float)Math.sin(elapsed*4f+index*1.4f))*(flooding ? 1f : length);
            float waveX=center+.022f*index*spread*(float)Math.sin(elapsed*2.3f+index);
            drawCubeAlpha(waterFoam,waveX,(flooding ? .018f+(base+.037f)*CharacterAnimation.smoothStep((waveZ-front)/.85f) : base+.055f),waveZ,
                    width*(1f-index*.07f),.045f*radius,.09f*radius,
                    (float)Math.sin(elapsed*2f+index)*.08f,.75f);
        }
        GLES20.glDepthMask(true);
    }

    private void drawWake(float base, float rise) {
        float t=game.lossTime();
        float x=game.driftX();
        for (int i=0;i<18;i++) {
            float age=(elapsed*1.35f+i*.38197f)%1f;
            int side=(i%2==0) ? -1 : 1;
            float size=(1f-age)*.20f+.055f;
            float dz=.14f+age*(.85f+.85f*t);
            drawCubeAlpha(waterFoam,x+side*(.35f+age*.84f),base+.10f+.038f*(float)Math.sin(i+t*7f),
                    game.driftZ()+dz,size,.052f,size*1.85f,side*27f,rise*(1f-age)*.92f);
        }
    }

    private final GlassPour pour = new GlassPour();
    private final GlassPour.Flow flow = new GlassPour.Flow(pour);

    private void drawGlass() {
        if (game.getState()!=RunnerGame.State.INTRO) return;
        float t=game.getIntroTime();
        if (t>3.15f) return;
        pour.pose(game.getGlassAngle());
        float z=GlassPour.Z+Math.max(0,t-2.2f)*4f;
        float scale=GlassPour.SCALE;
        float fade=1-CharacterAnimation.smoothStep((t-2.45f)/.70f);
        GLES20.glDepthMask(false);
        drawCubeAlpha(playerShadow, .55f, .012f, z, 2.45f+pour.sin, .02f, 2.1f, 0, .22f*fade);
        Matrix.setIdentityM(playerRoot,0);
        Matrix.translateM(playerRoot,0,pour.x,pour.y,z);
        Matrix.rotateM(playerRoot,0,game.getGlassAngle(),0,0,1);
        Matrix.scaleM(playerRoot,0,scale,scale,scale);
        Mesh liquid=pour.liquid();
        if(liquid!=null) drawMesh(liquid,playerRoot,.78f);
        drawMesh(glass,playerRoot,.21f*fade);
        drawPourStream(t);
        GLES20.glDepthMask(true);
    }

    private void drawPourStream(float time) {
        if(time<GlassPour.Flow.BEGIN || time>2.25f) return;
        float impact=0f, landingX=0f;
        for(int i=1;i<GlassPour.Flow.COUNT;i++) {
            if(flow.amount[i]<=0f) continue;
            float age=time-GlassPour.Flow.BEGIN-i*GlassPour.Flow.DT;
            float flight=flow.flight[i];
            if(age>flight && age<flight+.095f) {
                impact+=flow.amount[i];
                landingX+=flow.amount[i]*(flow.x[i]-flow.drift[i]);
            }
            if(age>=flight || age<=-GlassPour.Flow.DT || flight<=0f) continue;
            float u=Math.max(0,age)/flight;
            float v=Math.min(1,(age+GlassPour.Flow.DT)/flow.flight[i-1]);
            float x=flow.x[i]-flow.drift[i]*u;
            float y=flow.y[i]-(flow.y[i]-.055f)*u*u;
            if(age<0) { x=pour.lipX; y=pour.lipY; }
            float nextX=flow.x[i-1]-flow.drift[i-1]*v;
            float nextY=flow.y[i-1]-(flow.y[i-1]-.055f)*v*v;
            float dx=x-nextX, dy=y-nextY;
            float len=(float)Math.hypot(dx,dy);
            float width=Math.min(.57f,(float)Math.sqrt(.91f*flow.amount[i]/Math.max(.055f,len)));
            Matrix.setIdentityM(model,0);
            Matrix.translateM(model,0,nextX,nextY,GlassPour.Z);
            Matrix.rotateM(model,0,-(float)Math.toDegrees(Math.atan2(dx,dy)),0,0,1);
            Matrix.scaleM(model,0,width,len+.024f,width);
            drawMesh(stream,model,.87f);
        }
        if(impact<=0) return;
        float x=landingX/impact;
        float energy=Math.min(1f,impact*6f);
        for(int i=0;i<14;i++) {
            float u=(time*2.9f+i*.38197f)%1f;
            float r=.13f+.42f*u, size=(.105f-.06f*u)*energy;
            drawCubeAlpha(i%3==0?waterFoam:dropMesh,
                    x+r*(float)Math.sin(i*2.4),.065f+1.1f*u*(1-u)*energy,
                    GlassPour.Z+r*(float)Math.cos(i*2.4),size,1.3f*size,size,0,.92f);
        }
    }

    private void drawParticles() {
        GLES20.glDepthMask(false);
        for (RunnerGame.Particle particleItem : game.getParticles()) {
            float lifeRatio = particleItem.life / particleItem.maxLife;
            if (particleItem.color == RunnerGame.MATCHA_SMOKE) {
                float size = .16f + .49f*(1f-lifeRatio*lifeRatio);
                Matrix.setIdentityM(model, 0);
                Matrix.translateM(model, 0, particleItem.x, particleItem.y, particleItem.z);
                Matrix.scaleM(model, 0, size, size*.86f, size);
                drawMesh(matchaSmoke, model, .57f*lifeRatio*lifeRatio);
                continue;
            }
            if (particleItem.color == RunnerGame.MATCHA_GREEN) {
                float scale = 0.22f * (0.35f + lifeRatio * 0.65f);
                Matrix.setIdentityM(model, 0);
                Matrix.translateM(model, 0, particleItem.x, particleItem.y, particleItem.z);
                Matrix.scaleM(model, 0, scale, scale, scale);
                drawMesh(matchaBubble, model, 0.20f + lifeRatio * 0.65f);
                continue;
            }
            Mesh mesh = particleGold;
            if (particleItem.color == 0xE85A68) {
                mesh = particleRed;
            } else if (particleItem.color == 0xF3A0A8) {
                mesh = particlePink;
            }
            float scale = 0.07f * lifeRatio;
            drawCube(mesh, particleItem.x, particleItem.y, particleItem.z,
                    scale, scale, scale, elapsed * 100f);
        }
        GLES20.glDepthMask(true);
    }

    private void drawLocalMeshAlpha(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleZ,
            float alpha
    ) {
        Matrix.setIdentityM(local, 0);
        Matrix.translateM(local, 0, x, y, z);
        Matrix.rotateM(local, 0, angleZ, 0f, 0f, 1f);
        Matrix.scaleM(local, 0, scaleX, scaleY, scaleZ);
        Matrix.multiplyMM(model, 0, playerRoot, 0, local, 0);
        drawMesh(mesh, model, alpha);
    }

    private void drawCube(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleY
    ) {
        drawCubeAlpha(mesh, x, y, z, scaleX, scaleY, scaleZ, angleY, 1f);
    }

    private void drawCubeAlpha(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleY,
            float alpha
    ) {
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, x, y, z);
        Matrix.rotateM(model, 0, angleY, 0f, 1f, 0f);
        Matrix.scaleM(model, 0, scaleX, scaleY, scaleZ);
        drawMesh(mesh, model, alpha);
    }

    private void drawCylinder(Mesh mesh, float x, float y, float z, float scale) {
        drawCylinder(mesh, x, y, z, scale, scale, scale);
    }

    private void drawCylinder(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ
    ) {
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, x, y, z);
        Matrix.scaleM(model, 0, scaleX, scaleY, scaleZ);
        drawMesh(mesh, model);
    }

    private void drawMesh(Mesh mesh, float[] modelMatrix) {
        drawMesh(mesh, modelMatrix, 1f);
    }

    private void drawMesh(Mesh mesh, float[] modelMatrix, float alpha) {
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, modelMatrix, 0);
        GLES20.glUniform1f(alphaHandle, alpha);
        mesh.draw(positionHandle, normalHandle, colorHandle);
    }

    private int createProgram(String vertexSource, String fragmentSource) {
        int vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource);
        int fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource);
        int linkedProgram = GLES20.glCreateProgram();
        GLES20.glAttachShader(linkedProgram, vertexShader);
        GLES20.glAttachShader(linkedProgram, fragmentShader);
        GLES20.glLinkProgram(linkedProgram);
        int[] linkStatus = new int[1];
        GLES20.glGetProgramiv(linkedProgram, GLES20.GL_LINK_STATUS, linkStatus, 0);
        if (linkStatus[0] == 0) {
            String message = GLES20.glGetProgramInfoLog(linkedProgram);
            GLES20.glDeleteProgram(linkedProgram);
            throw new RuntimeException("Erreur de linkage OpenGL: " + message);
        }
        GLES20.glDeleteShader(vertexShader);
        GLES20.glDeleteShader(fragmentShader);
        return linkedProgram;
    }

    private int compileShader(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] compileStatus = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compileStatus, 0);
        if (compileStatus[0] == 0) {
            String message = GLES20.glGetShaderInfoLog(shader);
            GLES20.glDeleteShader(shader);
            throw new RuntimeException("Erreur de compilation OpenGL: " + message);
        }
        return shader;
    }
}
