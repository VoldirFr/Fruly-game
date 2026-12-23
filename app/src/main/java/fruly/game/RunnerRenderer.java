package fruly.game;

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

    private static final String VERTEX_SHADER =
            "uniform mat4 uModel;\n" +
            "uniform mat4 uViewProjection;\n" +
            "uniform mat4 uView;\n" +
            "attribute vec4 aPosition;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec4 aColor;\n" +
            "varying vec4 vColor;\n" +
            "varying float vLight;\n" +
            "varying float vDepth;\n" +
            "void main() {\n" +
            "  gl_Position = uViewProjection * uModel * aPosition;\n" +
            "  vec4 viewPosition = uView * uModel * aPosition;\n" +
            "  vDepth = max(0.0, -viewPosition.z);\n" +
            "  mat3 normalMatrix = mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz);\n" +
            "  vec3 normal = normalize(normalMatrix * aNormal);\n" +
            "  float diffuse = max(dot(normal, normalize(vec3(0.35, 0.85, 0.45))), 0.0);\n" +
            "  vLight = 0.68 + 0.32 * diffuse;\n" +
            "  vColor = aColor;\n" +
            "}\n";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" +
            "uniform float uAlpha;\n" +
            "varying vec4 vColor;\n" +
            "varying float vLight;\n" +
            "varying float vDepth;\n" +
            "void main() {\n" +
            "  float fog = smoothstep(45.0, 120.0, vDepth);\n" +
            "  vec3 lit = vColor.rgb * vLight;\n" +
            "  vec3 fogColor = vec3(0.22, 0.38, 0.42);\n" +
            "  gl_FragColor = vec4(mix(lit, fogColor, fog * 0.25), vColor.a * uAlpha);\n" +
            "}\n";

    private static final float[][] SEEDS = {
            {0.15f, 0.42f, 0.43f}, {0.85f, 0.55f, 0.50f},
            {1.55f, 0.38f, 0.42f}, {2.25f, 0.62f, 0.50f},
            {2.95f, 0.45f, 0.45f}, {3.65f, 0.72f, 0.48f},
            {4.35f, 0.50f, 0.46f}, {5.05f, 0.82f, 0.45f},
            {5.75f, 0.60f, 0.48f}, {0.55f, 0.95f, 0.40f},
            {2.65f, 1.02f, 0.36f}, {4.75f, 1.08f, 0.32f}
    };

    private static final float[][] PALE_PATCHES = {
            {0.35f, 0.50f, 0.47f}, {1.25f, 0.76f, 0.48f},
            {2.05f, 0.44f, 0.44f}, {2.85f, 0.88f, 0.43f},
            {3.55f, 0.58f, 0.47f}, {4.25f, 0.92f, 0.40f},
            {5.15f, 0.52f, 0.46f}, {5.85f, 0.82f, 0.42f}
    };

    private static final float KITCHEN_FRONT_Z = 12.5f;
    private static final float KITCHEN_BACK_Z = -55f;
    private static final float KITCHEN_CENTER_Z = (KITCHEN_FRONT_Z + KITCHEN_BACK_Z) * 0.5f;
    private static final float KITCHEN_DEPTH = KITCHEN_FRONT_Z - KITCHEN_BACK_Z;

    private final RunnerGame game;
    private final EventListener eventListener;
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
    private Mesh forkMetal;
    private Mesh coin;
    private Mesh greenCoin;
    private Mesh matchaCup;
    private Mesh matchaLid;
    private Mesh matchaLogo;
    private Mesh matchaBubble;
    private Mesh particleGold;
    private Mesh particleRed;
    private Mesh particlePink;
    private Mesh strawberryBody;
    private Mesh strawberryLeaves;
    private Mesh strawberryStem;
    private Mesh strawberrySeed;
    private Mesh strawberryLeg;
    private Mesh strawberryArm;
    private Mesh strawberryPatch;
    private Mesh strawberryPore;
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
    private Mesh water;
    private Mesh incomingWave;
    private Mesh incomingMatchaWave;
    private Mesh waterFoam;
    private Mesh matchaFoam;
    private Mesh glass;
    private Mesh glassWater;

    RunnerRenderer(RunnerGame game, EventListener eventListener) {
        this.game = game;
        this.eventListener = eventListener;
    }

    void setHostPaused(boolean hostPaused) {
        this.hostPaused = hostPaused;
        lastFrameNanos = 0L;
    }

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        GLES20.glClearColor(0.22f, 0.38f, 0.42f, 1f);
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
        alphaHandle = GLES20.glGetUniformLocation(program, "uAlpha");

        woodLight = Mesh.cube(0xC7A87A);
        woodDark = Mesh.cube(0xB99B70);
        woodGrain = Mesh.cube(0x9A7B55);
        woodRail = Mesh.cube(0x8A6A47);
        laneGroove = Mesh.cube(0xA88A62);
        saltBody = Mesh.cylinderY(20, 0.5f, 1f, 0xF4F0E6);
        saltCap = Mesh.cylinderY(20, 0.5f, 1f, 0xB9BEC0);
        pepperBody = Mesh.cylinderY(20, 0.5f, 1f, 0x4A3B35);
        pepperCap = Mesh.cylinderY(20, 0.5f, 1f, 0x8A6A47);
        shakerHole = Mesh.cube(0x4A4A46);
        forkMetal = Mesh.cube(0xD9E2E8);
        coin = Mesh.coin(20);
        greenCoin = Mesh.coin(20, true);
        matchaCup = Mesh.takeawayCup();
        matchaLid = Mesh.cylinderY(20, 0.5f, 1f, 0xF4F1E8);
        matchaLogo = Mesh.disc(24, 0x2E9B62);
        matchaBubble = Mesh.sphere(10, 6, RunnerGame.MATCHA_GREEN);
        particleGold = Mesh.cube(0xFFD95A);
        particleRed = Mesh.cube(0xE85A68);
        particlePink = Mesh.cube(0xF3A0A8);
        strawberryBody = Mesh.strawberryBody();
        strawberryLeaves = Mesh.strawberryLeaves();
        strawberryStem = Mesh.cube(0x6E9B62);
        strawberrySeed = Mesh.cube(0xE8D6A0);
        strawberryLeg = Mesh.cube(0x9E2F3E);
        strawberryArm = Mesh.cube(0xE85A68);
        strawberryPatch = Mesh.cube(0xF3A0A8);
        strawberryPore = Mesh.cube(0xB83A4B);
        kitchenFloor = Mesh.cube(0x5D96AD);
        kitchenWall = Mesh.cube(0xE9B95F);
        kitchenCeiling = Mesh.cube(0x4F8791);
        kitchenCabinet = Mesh.cube(0x247F78);
        kitchenCabinetAlt = Mesh.cube(0xD96B4F);
        kitchenCounter = Mesh.cube(0xF2B84B);
        kitchenCounterEdge = Mesh.cube(0x814A32);
        kitchenDark = Mesh.cube(0x49345A);
        kitchenMetal = Mesh.cube(0xD9E2E8);
        kitchenWindow = Mesh.cube(0x69C5E8);
        kitchenTile = Mesh.cube(0xE76F51);
        kitchenJar = Mesh.cylinderY(12, 0.16f, 0.42f, 0xE76F51);
        kitchenBurner = Mesh.cylinderY(16, 0.16f, 0.03f, 0x4A4A46);
        water = Mesh.water();
        incomingWave = Mesh.tsunami();
        incomingMatchaWave = Mesh.tsunami(true);
        waterFoam = Mesh.cube(0xE7F7FF);
        matchaFoam = Mesh.cube(0xC9F7D4);
        glass = Mesh.glass();
        glassWater = Mesh.cylinderY(20, 0.29f, 0.55f, 0x4FB3E8);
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
        if (!hostPaused) {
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
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(false);
        drawKitchen();
        GLES20.glDepthMask(true);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT);
        drawTable();
        drawObstacles();
        drawMatchaPickups();
        drawCoins();
        drawPlayer();
        drawObstacleGlasses();
        drawIncomingWaves();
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
        float cameraX = game.getPlayerX() * 0.32f;
        Matrix.setLookAtM(
                view,
                0,
                cameraX,
                4.8f,
                RunnerGame.CAMERA_Z,
                cameraX * 0.70f,
                0.7f,
                -6f,
                0f,
                1f,
                0f
        );
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
    }

    private void updateIntroCamera() {
        float time = Math.max(0f, Math.min(1f, (game.getIntroTime() - 1.2f) / 2.8f));
        float eased = time * time * (3f - 2f * time);
        float startAngle = (float) Math.atan2(4.2f, -4.8f);
        float angle = startAngle * (1f - eased);
        float radius = 6.4f + (RunnerGame.CAMERA_Z - 6.4f) * eased;
        float centerX = game.getPlayerX() * 0.32f;
        float cameraX = centerX + (float) Math.sin(angle) * radius;
        float cameraZ = RunnerGame.PLAYER_Z + (float) Math.cos(angle) * radius;
        float cameraY = 2.6f + (4.8f - 2.6f) * eased;
        float lookX = 0.8f + (centerX * 0.70f - 0.8f) * eased;
        float lookY = 0.65f + (0.7f - 0.65f) * eased;
        float lookZ = 2f + (-6f - 2f) * eased;
        Matrix.setLookAtM(
                view,
                0,
                cameraX,
                cameraY,
                cameraZ,
                lookX,
                lookY,
                lookZ,
                0f,
                1f,
                0f
        );
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
    }

    private void setViewUniforms(float[] viewMatrix, float[] projectionMatrix) {
        GLES20.glUniformMatrix4fv(viewHandle, 1, false, viewMatrix, 0);
        GLES20.glUniformMatrix4fv(viewProjectionHandle, 1, false, projectionMatrix, 0);
    }

    private void drawKitchen() {
        Matrix.setLookAtM(
                kitchenView,
                0,
                0f,
                4.8f,
                RunnerGame.CAMERA_Z,
                0f,
                0.7f,
                -6f,
                0f,
                1f,
                0f
        );
        Matrix.multiplyMM(kitchenViewProjection, 0, projection, 0, kitchenView, 0);
        setViewUniforms(kitchenView, kitchenViewProjection);
        drawKitchenShell();
        drawKitchenCabinets();
        drawKitchenBackdrop();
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

    private void drawKitchenCabinets() {
        for (int side = -1; side <= 1; side += 2) {
            float baseX = side * 6.25f;
            float upperX = side * 6.45f;
            drawCube(kitchenDark, baseX, 0.08f, KITCHEN_CENTER_Z,
                    2.3f, 0.16f, KITCHEN_DEPTH, 0f);
            drawCube(kitchenCabinet, baseX, 0.45f, KITCHEN_CENTER_Z,
                    2.3f, 1.1f, KITCHEN_DEPTH, 0f);
            drawCube(kitchenCounter, baseX, 1.05f, KITCHEN_CENTER_Z,
                    2.5f, 0.18f, KITCHEN_DEPTH, 0f);
            drawCube(kitchenCounterEdge, side * 5f, 1.16f, KITCHEN_CENTER_Z,
                    0.10f, 0.10f, KITCHEN_DEPTH, 0f);
            drawCube(kitchenCabinet, upperX, 3.25f, KITCHEN_CENTER_Z,
                    1.8f, 1.5f, KITCHEN_DEPTH, 0f);
            drawCube(kitchenCounterEdge, side * 5.52f, 2.48f, KITCHEN_CENTER_Z,
                    0.10f, 0.10f, KITCHEN_DEPTH, 0f);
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
        drawCylinder(kitchenJar, 6.1f, 1.14f, -20f, 1f);
        drawCylinder(kitchenJar, -6.1f, 1.14f, -8f, 1f);
        drawCylinder(kitchenJar, 6.1f, 1.14f, 4f, 1f);
    }

    private void drawTable() {
        float distance = game.getDistance();
        float offset = distance % RunnerGame.PLANK_LENGTH;
        int baseIndex = (int) Math.floor(distance / RunnerGame.PLANK_LENGTH);
        for (int index = 0; index < 24; index++) {
            float z = 6f - index * RunnerGame.PLANK_LENGTH + offset;
            int plankIndex = baseIndex + index;
            drawCube((plankIndex & 1) == 0 ? woodLight : woodDark,
                    0f, -0.18f, z, 7.5f, 0.32f, 3.96f, 0f);
            drawCube(woodRail, -3.72f, -0.02f, z, 0.12f, 0.18f, 3.98f, 0f);
            drawCube(woodRail, 3.72f, -0.02f, z, 0.12f, 0.18f, 3.98f, 0f);
            for (int lane = 1; lane < RunnerGame.LANE_COUNT; lane++) {
                float x = (lane - 2.5f) * RunnerGame.LANE_WIDTH;
                drawCube(laneGroove, x, 0.005f, z, 0.025f, 0.018f, 3.92f, 0f);
            }
            for (int grain = 0; grain < 2; grain++) {
                float firstHash = hash(plankIndex * 17 + grain * 31);
                float secondHash = hash(plankIndex * 43 + grain * 19);
                float x = (firstHash * 2f - 1f) * 3.1f;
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

    private void drawObstacles() {
        for (RunnerGame.Obstacle obstacle : game.getObstacles()) {
            if (obstacle.z < -80f || obstacle.z > 9f) {
                continue;
            }
            if (obstacle.kind == RunnerGame.Obstacle.Kind.FORKS) {
                drawForks(obstacle);
                continue;
            }
            if (obstacle.kind == RunnerGame.Obstacle.Kind.GLASS) {
                continue;
            }
            boolean pepper = obstacle.kind == RunnerGame.Obstacle.Kind.PEPPER;
            Mesh body = pepper ? pepperBody : saltBody;
            Mesh cap = pepper ? pepperCap : saltCap;
            float capHeight = obstacle.height * (pepper ? 0.16f : 0.20f);
            drawCylinder(body, obstacle.x, 0f, obstacle.z,
                    obstacle.width, obstacle.height - capHeight, obstacle.depth);
            drawCylinder(cap, obstacle.x, obstacle.height - capHeight, obstacle.z,
                    obstacle.width * 0.92f, capHeight, obstacle.depth * 0.92f);
            if (pepper) {
                drawCylinder(cap, obstacle.x, obstacle.height, obstacle.z,
                        obstacle.width * 0.38f, obstacle.height * 0.08f, obstacle.depth * 0.38f);
            } else {
                drawCube(shakerHole, obstacle.x - obstacle.width * 0.18f, obstacle.height + 0.005f,
                        obstacle.z - obstacle.depth * 0.12f, 0.055f, 0.02f, 0.055f, 0f);
                drawCube(shakerHole, obstacle.x + obstacle.width * 0.18f, obstacle.height + 0.005f,
                        obstacle.z - obstacle.depth * 0.12f, 0.055f, 0.02f, 0.055f, 0f);
                drawCube(shakerHole, obstacle.x, obstacle.height + 0.005f,
                        obstacle.z + obstacle.depth * 0.18f, 0.055f, 0.02f, 0.055f, 0f);
            }
        }
    }

    private void drawForks(RunnerGame.Obstacle obstacle) {
        drawFork(obstacle.x, obstacle.z - 0.12f, 0.48f, obstacle.width);
        drawFork(obstacle.x, obstacle.z + 0.12f, -0.48f, obstacle.width);
    }

    private void drawFork(float x, float z, float angle, float width) {
        float sine = (float) Math.sin(angle);
        float cosine = (float) Math.cos(angle);
        drawCubeZ(forkMetal, x, 0.85f, z, 0.14f, 1.7f, 0.14f,
                (float) Math.toDegrees(angle));
        float headX = x - sine * 1.55f;
        float headY = cosine * 1.55f;
        drawCubeZ(forkMetal, headX, headY, z, width * 0.85f, 0.12f, 0.12f,
                (float) Math.toDegrees(angle));
        for (int index = 0; index < 5; index++) {
            float localX = (index - 2f) * width * 0.18f;
            float localY = 1.95f;
            float tineX = x + localX * cosine - localY * sine;
            float tineY = localX * sine + localY * cosine;
            drawCubeZ(forkMetal, tineX, tineY, z, 0.08f, 0.65f, 0.08f,
                    (float) Math.toDegrees(angle));
        }
    }

    private void drawObstacleGlasses() {
        GLES20.glDepthMask(false);
        for (RunnerGame.Obstacle obstacle : game.getObstacles()) {
            if (obstacle.kind != RunnerGame.Obstacle.Kind.GLASS
                    || obstacle.z < -80f || obstacle.z > 9f) {
                continue;
            }
            float scaleX = obstacle.width / 0.70f;
            float scaleY = obstacle.height / 0.85f;
            float scaleZ = obstacle.depth / 0.70f;
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, obstacle.x, 0f, obstacle.z);
            Matrix.scaleM(model, 0, scaleX, scaleY, scaleZ);
            drawMesh(glass, model, 0.38f);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, obstacle.x, 0.05f * scaleY, obstacle.z);
            Matrix.scaleM(model, 0, scaleX, scaleY, scaleZ);
            drawMesh(glassWater, model, 0.62f);
        }
        GLES20.glDepthMask(true);
    }

    private void drawMatchaPickups() {
        for (RunnerGame.MatchaPickup matcha : game.getMatchaItems()) {
            if (matcha.z < -80f || matcha.z > 9f) {
                continue;
            }
            float bob = (float) Math.sin(elapsed * 3f + matcha.phase) * 0.08f;
            drawCylinder(matchaCup, matcha.x, 0.04f + bob, matcha.z, 1f);
            drawCylinder(matchaLid, matcha.x, 0.80f + bob, matcha.z,
                    0.78f, 0.12f, 0.78f);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, matcha.x, 0.43f + bob, matcha.z + 0.36f);
            Matrix.scaleM(model, 0, 0.32f, 0.32f, 0.32f);
            drawMesh(matchaLogo, model);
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
            Matrix.rotateM(model, 0, elapsed * 140f + coinItem.phase * 57.2958f, 0f, 1f, 0f);
            drawMesh(coinItem.green ? greenCoin : coin, model);
        }
    }

    private void drawPlayer() {
        float runPhase = game.getRunPhase();
        float bob = game.getState() == RunnerGame.State.RUNNING
                ? Math.abs((float) Math.sin(runPhase)) * 0.05f
                : (float) Math.sin(elapsed * 2f) * 0.025f;
        Matrix.setIdentityM(playerRoot, 0);
        Matrix.translateM(playerRoot, 0, game.getPlayerX(), game.getPlayerY() + bob, RunnerGame.PLAYER_Z);
        Matrix.rotateM(playerRoot, 0,
                (game.getTargetX() - game.getPlayerX()) * -8f, 0f, 0f, 1f);
        Matrix.rotateM(playerRoot, 0, -6f, 1f, 0f, 0f);
        if (game.isRolling()) {
            float progress = 1f - game.getRollTime() / RunnerGame.ROLL_DURATION;
            Matrix.translateM(playerRoot, 0, 0f, 0.30f, 0f);
            Matrix.rotateM(playerRoot, 0, progress * 360f, 1f, 0f, 0f);
            Matrix.scaleM(playerRoot, 0, 1.1f, 0.38f, 1.1f);
        }

        drawLocalMesh(strawberryBody, 0f, 0.22f, 0f, 1f, 1f, 1f, 0f);
        drawLocalMesh(strawberryLeaves, 0f, 0.22f, 0f, 1f, 1f, 1f, 0f);
        drawLocalCube(strawberryStem, 0f, 1.52f, 0f, 0.10f, 0.20f, 0.10f, 0f);

        for (float[] seed : SEEDS) {
            float x = (float) Math.cos(seed[0]) * seed[2];
            float z = (float) Math.sin(seed[0]) * seed[2];
            drawLocalCube(strawberrySeed, x, 0.22f + seed[1], z,
                    0.055f, 0.075f, 0.035f, seed[0] * 57.2958f);
        }
        for (float[] patch : PALE_PATCHES) {
            float x = (float) Math.cos(patch[0]) * patch[2];
            float z = (float) Math.sin(patch[0]) * patch[2];
            drawLocalCube(strawberryPatch, x, 0.22f + patch[1], z,
                    0.11f, 0.07f, 0.025f, patch[0] * 57.2958f);
        }
        for (int index = 0; index < 4; index++) {
            float[] seed = SEEDS[index * 2];
            float x = (float) Math.cos(seed[0]) * seed[2] * 1.01f;
            float z = (float) Math.sin(seed[0]) * seed[2] * 1.01f;
            drawLocalCube(strawberryPore, x, 0.25f + seed[1], z,
                    0.035f, 0.045f, 0.020f, seed[0] * 57.2958f);
        }

        float stride = (float) Math.sin(runPhase) * 0.18f;
        drawLocalCube(strawberryLeg, -0.20f, 0.16f, stride,
                0.18f, 0.28f, 0.22f, 0f);
        drawLocalCube(strawberryLeg, 0.20f, 0.16f, -stride,
                0.18f, 0.28f, 0.22f, 0f);
        drawLocalCube(strawberryArm, -0.52f, 0.82f, -stride * 0.7f,
                0.14f, 0.42f, 0.14f, -25f);
        drawLocalCube(strawberryArm, 0.52f, 0.82f, stride * 0.7f,
                0.14f, 0.42f, 0.14f, 25f);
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
            float animation = elapsed * (3.5f + wave.motionSpeed.multiplier * 2f);
            float surge = (float) Math.sin(animation + wave.phase) * 0.10f;
            float depthScale = Math.max(1f, wave.depth * 1.35f);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, wave.x, 0f, wave.z - 0.18f + surge);
            Matrix.scaleM(model, 0, wave.width / 7.5f, wave.height * 0.94f, depthScale);
            drawMesh(waveMesh, model, 0.42f);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, wave.x, 0f, wave.z + surge);
            Matrix.scaleM(model, 0, wave.width / 7.5f, wave.height, depthScale);
            drawMesh(waveMesh, model, wave.jumpable ? 0.84f : 0.90f);

            int foamCount = wave.laneCount * 3;
            float segmentWidth = wave.width / foamCount;
            float foamHeight = wave.jumpable ? 0.09f : 0.15f;
            for (int index = 0; index < foamCount; index++) {
                float foamX = wave.x - wave.width * 0.5f + segmentWidth * (index + 0.5f);
                float crest = (float) Math.sin(animation * 1.3f + wave.phase + index * 0.7f);
                float foamY = wave.height * (0.88f + crest * 0.08f);
                float foamZ = wave.z + surge + depthScale
                        * (1.05f + (float) Math.cos(animation + index) * 0.15f);
                drawCubeAlpha(foamMesh, foamX, foamY, foamZ,
                        segmentWidth * 0.85f, foamHeight, 0.18f,
                        crest * 0.12f, 0.90f);
                if (index % 2 == 0) {
                    float sprayY = wave.height * (1.02f
                            + (float) Math.sin(animation * 1.5f + index) * 0.12f);
                    float sprayZ = wave.z + surge + depthScale
                            * (1.15f + (float) Math.cos(animation * 1.2f + index) * 0.20f);
                    drawCubeAlpha(foamMesh, foamX, sprayY, sprayZ,
                            0.07f, 0.07f, 0.07f, 0f, 0.75f);
                }
            }
            drawCubeAlpha(foamMesh, wave.x, 0.08f, wave.z + surge + depthScale * 0.15f,
                    wave.width, 0.08f, 0.22f, 0f, 0.65f);
        }
        GLES20.glDepthMask(true);
    }

    private void drawWater() {
        RunnerGame.State state = game.getState();
        if (state == RunnerGame.State.READY
                || (state == RunnerGame.State.INTRO && game.getIntroTime() < 0.9f)) {
            return;
        }
        GLES20.glDepthMask(false);
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, game.getWaterX(), 0.035f, game.getWaterZ());
        drawMesh(water, model, 0.82f);
        for (int index = 0; index < 4; index++) {
            float waveZ = game.getWaterZ() + 0.12f + index * 0.32f
                    + (float) Math.sin(elapsed * 4f + index * 1.4f) * 0.12f;
            float waveX = game.getWaterX() + (float) Math.sin(elapsed * 2.3f + index) * 0.12f;
            drawCubeAlpha(waterFoam, waveX, 0.09f, waveZ,
                    7.3f - index * 0.25f, 0.045f, 0.09f,
                    (float) Math.sin(elapsed * 2f + index) * 0.08f, 0.75f);
        }
        GLES20.glDepthMask(true);
    }

    private void drawGlass() {
        RunnerGame.State state = game.getState();
        if (state != RunnerGame.State.READY && state != RunnerGame.State.INTRO) {
            return;
        }
        if (state == RunnerGame.State.INTRO && game.getIntroTime() > 3.4f) {
            return;
        }
        double angle = Math.toRadians(game.getGlassAngle());
        float sine = (float) Math.sin(angle);
        float cosine = (float) Math.cos(angle);
        float lift = 0.35f * sine + Math.max(0f, -0.85f * cosine);
        Matrix.setIdentityM(playerRoot, 0);
        Matrix.translateM(playerRoot, 0, 1.35f, 0.02f + lift, 2.4f);
        Matrix.rotateM(playerRoot, 0, game.getGlassAngle(), 0f, 0f, 1f);
        GLES20.glDepthMask(false);
        drawLocalMeshAlpha(glass, 0f, 0f, 0f, 1f, 1f, 1f, 0f, 0.30f);
        float remaining = state == RunnerGame.State.READY
                ? 1f
                : Math.max(0.15f, 1f - game.getIntroTime() * 0.22f);
        drawLocalMeshAlpha(glassWater, 0f, 0.05f, 0f,
                1f, remaining, 1f, 0f, 0.60f);
        drawPourStream(sine, cosine, lift);
        GLES20.glDepthMask(true);
    }

    private void drawPourStream(float sine, float cosine, float lift) {
        if (game.getState() != RunnerGame.State.INTRO) {
            return;
        }
        float time = game.getIntroTime();
        if (time < 0.9f || time > 2.8f) {
            return;
        }
        float mouthX = 1.35f - 0.85f * sine;
        float mouthY = 0.02f + lift + 0.85f * cosine;
        float targetY = 0.08f;
        float targetZ = game.getWaterZ() + 0.2f;
        float deltaY = mouthY - targetY;
        float deltaZ = 2.4f - targetZ;
        if (deltaY <= 0.05f) {
            return;
        }
        float length = (float) Math.sqrt(deltaY * deltaY + deltaZ * deltaZ);
        float angleX = (float) Math.toDegrees(Math.atan2(deltaZ, deltaY));
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, mouthX, (mouthY + targetY) * 0.5f, (2.4f + targetZ) * 0.5f);
        Matrix.rotateM(model, 0, angleX, 1f, 0f, 0f);
        Matrix.scaleM(model, 0, 0.075f, length, 0.075f);
        drawMesh(waterFoam, model, 0.55f);
    }

    private void drawParticles() {
        GLES20.glDepthMask(false);
        for (RunnerGame.Particle particleItem : game.getParticles()) {
            float lifeRatio = particleItem.life / particleItem.maxLife;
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

    private void drawLocalCube(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleZ
    ) {
        drawLocalMesh(mesh, x, y, z, scaleX, scaleY, scaleZ, angleZ);
    }

    private void drawLocalMesh(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleZ
    ) {
        drawLocalMeshAlpha(mesh, x, y, z, scaleX, scaleY, scaleZ, angleZ, 1f);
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

    private void drawCubeZ(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleZ
    ) {
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, x, y, z);
        Matrix.rotateM(model, 0, angleZ, 0f, 0f, 1f);
        Matrix.scaleM(model, 0, scaleX, scaleY, scaleZ);
        drawMesh(mesh, model);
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
