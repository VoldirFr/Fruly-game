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
    }

    private static final String VERTEX_SHADER =
            "uniform mat4 uModel;\n" +
            "uniform mat4 uViewProjection;\n" +
            "attribute vec4 aPosition;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec4 aColor;\n" +
            "varying vec4 vColor;\n" +
            "varying float vLight;\n" +
            "void main() {\n" +
            "  gl_Position = uViewProjection * uModel * aPosition;\n" +
            "  mat3 normalMatrix = mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz);\n" +
            "  vec3 normal = normalize(normalMatrix * aNormal);\n" +
            "  float diffuse = max(dot(normal, normalize(vec3(0.35, 0.85, 0.45))), 0.0);\n" +
            "  vLight = 0.58 + 0.42 * diffuse;\n" +
            "  vColor = aColor;\n" +
            "}\n";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" +
            "varying vec4 vColor;\n" +
            "varying float vLight;\n" +
            "void main() {\n" +
            "  gl_FragColor = vec4(vColor.rgb * vLight, vColor.a);\n" +
            "}\n";

    private static final float[][] SEEDS = {
            {0.15f, 0.42f, 0.43f}, {0.85f, 0.55f, 0.50f},
            {1.55f, 0.38f, 0.42f}, {2.25f, 0.62f, 0.50f},
            {2.95f, 0.45f, 0.45f}, {3.65f, 0.72f, 0.48f},
            {4.35f, 0.50f, 0.46f}, {5.05f, 0.82f, 0.45f},
            {5.75f, 0.60f, 0.48f}, {0.55f, 0.95f, 0.40f},
            {2.65f, 1.02f, 0.36f}, {4.75f, 1.08f, 0.32f}
    };

    private final RunnerGame game;
    private final EventListener eventListener;
    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] viewProjection = new float[16];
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
    private int viewProjectionHandle;

    private Mesh woodLight;
    private Mesh woodDark;
    private Mesh woodGrain;
    private Mesh woodRail;
    private Mesh laneGroove;
    private Mesh crate;
    private Mesh crateSlat;
    private Mesh coin;
    private Mesh particle;
    private Mesh strawberryBody;
    private Mesh strawberryLeaves;
    private Mesh strawberryStem;
    private Mesh strawberrySeed;
    private Mesh strawberryLeg;
    private Mesh strawberryArm;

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
        GLES20.glClearColor(0.96f, 0.89f, 0.75f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
        normalHandle = GLES20.glGetAttribLocation(program, "aNormal");
        colorHandle = GLES20.glGetAttribLocation(program, "aColor");
        modelHandle = GLES20.glGetUniformLocation(program, "uModel");
        viewProjectionHandle = GLES20.glGetUniformLocation(program, "uViewProjection");

        woodLight = Mesh.cube(0xB97942);
        woodDark = Mesh.cube(0xA9652F);
        woodGrain = Mesh.cube(0x75421F);
        woodRail = Mesh.cube(0x6E3D20);
        laneGroove = Mesh.cube(0x85502A);
        crate = Mesh.cube(0x8E5A2E);
        crateSlat = Mesh.cube(0xC98B4B);
        coin = Mesh.coin(20);
        particle = Mesh.cube(0xFFD95A);
        strawberryBody = Mesh.strawberryBody();
        strawberryLeaves = Mesh.strawberryLeaves();
        strawberryStem = Mesh.cube(0x3E9B4F);
        strawberrySeed = Mesh.cube(0xFFE3A3);
        strawberryLeg = Mesh.cube(0x9E2F3E);
        strawberryArm = Mesh.cube(0xD93450);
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
            if (previousState == RunnerGame.State.RUNNING) {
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
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        if (program == 0) {
            return;
        }
        GLES20.glUseProgram(program);
        updateCamera();
        GLES20.glUniformMatrix4fv(viewProjectionHandle, 1, false, viewProjection, 0);
        drawTable();
        drawObstacles();
        drawCoins();
        drawParticles();
        drawPlayer();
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
        float cameraX = game.getPlayerX() * 0.32f;
        Matrix.setLookAtM(
                view,
                0,
                cameraX,
                4.8f,
                10.5f,
                cameraX * 0.70f,
                0.7f,
                -6f,
                0f,
                1f,
                0f
        );
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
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
            drawCube(crate, obstacle.x, obstacle.height * 0.5f, obstacle.z,
                    obstacle.width, obstacle.height, obstacle.depth, 0f);
            drawCube(crateSlat, obstacle.x, obstacle.height * 0.72f,
                    obstacle.z + obstacle.depth * 0.51f,
                    obstacle.width * 0.88f, 0.08f, 0.035f, 0f);
            drawCube(crateSlat, obstacle.x, obstacle.height * 0.28f,
                    obstacle.z + obstacle.depth * 0.51f,
                    obstacle.width * 0.88f, 0.08f, 0.035f, 0f);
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
            drawMesh(coin, model);
        }
    }

    private void drawParticles() {
        for (RunnerGame.Particle particleItem : game.getParticles()) {
            float scale = 0.07f * (particleItem.life / particleItem.maxLife);
            drawCube(particle, particleItem.x, particleItem.y, particleItem.z,
                    scale, scale, scale, elapsed * 100f);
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

        drawLocalMesh(strawberryBody, 0f, 0.22f, 0f, 1f, 1f, 1f, 0f);
        drawLocalMesh(strawberryLeaves, 0f, 0.22f, 0f, 1f, 1f, 1f, 0f);
        drawLocalCube(strawberryStem, 0f, 1.52f, 0f, 0.10f, 0.20f, 0.10f, 0f);

        for (float[] seed : SEEDS) {
            float x = (float) Math.cos(seed[0]) * seed[2];
            float z = (float) Math.sin(seed[0]) * seed[2];
            drawLocalCube(strawberrySeed, x, 0.22f + seed[1], z,
                    0.055f, 0.075f, 0.035f, seed[0] * 57.2958f);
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
        Matrix.setIdentityM(local, 0);
        Matrix.translateM(local, 0, x, y, z);
        Matrix.rotateM(local, 0, angleZ, 0f, 0f, 1f);
        Matrix.scaleM(local, 0, scaleX, scaleY, scaleZ);
        Matrix.multiplyMM(model, 0, playerRoot, 0, local, 0);
        drawMesh(mesh, model);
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
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, x, y, z);
        Matrix.rotateM(model, 0, angleY, 0f, 1f, 0f);
        Matrix.scaleM(model, 0, scaleX, scaleY, scaleZ);
        drawMesh(mesh, model);
    }

    private void drawMesh(Mesh mesh, float[] modelMatrix) {
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, modelMatrix, 0);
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
