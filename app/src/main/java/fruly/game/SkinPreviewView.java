package fruly.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

@SuppressLint("ViewConstructor")
final class SkinPreviewView extends GLSurfaceView {
    private final PreviewRenderer renderer;

    SkinPreviewView(Context context, SkinCatalog.Id skin) {
        this(context, skin, false);
    }

    SkinPreviewView(Context context, SkinCatalog.Id skin, boolean wardrobe) {
        super(context);
        renderer = new PreviewRenderer(skin, wardrobe);
        setEGLContextClientVersion(2);
        setPreserveEGLContextOnPause(true);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        setClickable(false);
        setFocusable(false);
    }

    void setSkin(SkinCatalog.Id skin) {
        renderer.setSkin(skin);
    }

    void onHostPause() {
        renderer.setHostPaused(true);
        onPause();
    }

    void onHostResume() {
        renderer.setHostPaused(false);
        onResume();
    }

    private static final class PreviewRenderer implements GLSurfaceView.Renderer {
        private static final String VERTEX_SHADER = FruitShader.VERTEX +
                "uniform mat4 uModel;\n" +
                "uniform mat4 uViewProjection;\n" +
                "attribute vec4 aPosition;\n" +
                "attribute vec3 aNormal;\n" +
                "attribute vec4 aColor;\n" +
                "varying vec4 vColor;\n" +
                "varying float vLight;\n" +
                "varying float vSpecular;\n" +
                "varying float vRim;\n" +
                "void main() {\n" +
                "  gl_Position = uViewProjection * uModel * aPosition;\n" +
                "  mat3 normalMatrix = mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz);\n" +
                "  vec3 normal = normalize(normalMatrix * aNormal);\n" +
                "  vec3 viewDirection = normalize(vec3(0.0, 0.0, 1.0));\n" +
                "  vec3 lightDirection = normalize(vec3(0.35, 0.85, 0.45));\n" +
                "  float diffuse = max(dot(normal, lightDirection), 0.0);\n" +
                "  vec3 reflected = reflect(-lightDirection, normal);\n" +
                "  vSpecular = pow(max(dot(reflected, viewDirection), 0.0), 24.0);\n" +
                "  vRim = pow(1.0 - max(dot(normal, viewDirection), 0.0), 2.0);\n" +
                "  vLight = 0.62 + 0.38 * diffuse;\n" +
                "  vLocal=aPosition.xyz; vNormal=normal; vFacing=normal.z;\n" +
                "  vColor = aColor;\n" +
                "}\n";

        private static final String FRAGMENT_SHADER =
                "precision mediump float;\n" + FruitShader.FRAGMENT +
                "varying vec4 vColor;\n" +
                "varying float vLight;\n" +
                "varying float vSpecular;\n" +
                "varying float vRim;\n" +
                "void main() {\n" +
                "  vec3 lit = vColor.rgb * (vLight + vSpecular * 0.14);\n" +
                "  lit += vec3(vSpecular * 0.03 + vRim * 0.025);\n" +
                "  if(uFruit>0.5) lit=paint(vColor.rgb);\n" +
                "  gl_FragColor = vec4(lit, vColor.a);\n" +
                "}\n";

        private final float[] projection = new float[16];
        private final float[] view = new float[16];
        private final float[] viewProjection = new float[16];
        private final float[] model = new float[16];

        private volatile SkinCatalog.Id requestedSkin;
        private SkinCatalog.Id renderedSkin;
        private FruitRenderer fruitRenderer;
        private volatile boolean hostPaused;
        private long lastFrameNanos;
        private float elapsed;
        private int program;
        private int positionHandle;
        private int normalHandle;
        private int colorHandle;
        private int modelHandle;
        private int viewProjectionHandle;

        private final boolean wardrobe;

        PreviewRenderer(SkinCatalog.Id skin, boolean wardrobe) {
            this.wardrobe = wardrobe;
            requestedSkin = normalize(skin);
        }

        void setSkin(SkinCatalog.Id skin) {
            requestedSkin = normalize(skin);
        }

        void setHostPaused(boolean hostPaused) {
            this.hostPaused = hostPaused;
            lastFrameNanos = 0L;
        }

        @Override
        public void onSurfaceCreated(GL10 unused, EGLConfig config) {
            if (wardrobe) GLES20.glClearColor(1f, 250f/255f, 237f/255f, 1f);
            else GLES20.glClearColor(1f, 1f, 1f, 1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glDisable(GLES20.GL_CULL_FACE);
            program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
            positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
            normalHandle = GLES20.glGetAttribLocation(program, "aNormal");
            colorHandle = GLES20.glGetAttribLocation(program, "aColor");
            modelHandle = GLES20.glGetUniformLocation(program, "uModel");
            viewProjectionHandle = GLES20.glGetUniformLocation(program, "uViewProjection");
            fruitRenderer = null;
            renderedSkin = null;
            lastFrameNanos = 0L;
        }

        @Override
        public void onSurfaceChanged(GL10 unused, int width, int height) {
            GLES20.glViewport(0, 0, width, height);
            float aspect = Math.max(1, width) / (float) Math.max(1, height);
            if (wardrobe) {
                float halfHeight = Math.max(1.05f, 1.03f / aspect);
                float halfWidth = halfHeight * aspect;
                Matrix.orthoM(projection, 0, -halfWidth, halfWidth, -halfHeight, halfHeight, .1f, 20f);
            } else Matrix.perspectiveM(projection, 0, 42f, aspect, 0.1f, 20f);
            Matrix.setLookAtM(
                    view,
                    0,
                    0f,
                    0.10f,
                    3.1f,
                    0f,
                    0f,
                    0f,
                    0f,
                    1f,
                    0f
            );
            Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
        }

        @Override
        public void onDrawFrame(GL10 unused) {
            float delta = frameDelta();
            if (!hostPaused) {
                elapsed += delta;
            }
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            if (program == 0) {
                return;
            }
            SkinCatalog.Id requested = requestedSkin;
            if (fruitRenderer == null || renderedSkin != requested) {
                fruitRenderer = new FruitRenderer(requested, GLES20.glGetUniformLocation(program, "uFruit"));
                renderedSkin = requested;
                if (wardrobe) elapsed = 0f;
            }
            GLES20.glUseProgram(program);
            GLES20.glUniformMatrix4fv(viewProjectionHandle, 1, false, viewProjection, 0);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, 0f,
                    0.00f + (float) Math.sin(elapsed * 2.1f) * 0.035f, 0f);
            float yaw = wardrobe ? 24f * (float) Math.sin(elapsed * 1.25f)
                    : LaboratoryState.spinDegrees(elapsed);
            Matrix.rotateM(model, 0, yaw, 0f, 1f, 0f);
            Matrix.rotateM(model, 0, LaboratoryState.TILT_X_DEGREES
                    + (float) Math.sin(elapsed * 1.7f) * 2f, 1f, 0f, 0f);
            Matrix.rotateM(model, 0, LaboratoryState.TILT_Z_DEGREES
                    + (float) Math.sin(elapsed * 1.3f) * 2f, 0f, 0f, 1f);
            Matrix.scaleM(model, 0, 1.02f, 1.02f, 1.02f);
            Matrix.translateM(model, 0, 0f, -0.88f, 0f);
            fruitRenderer.draw(
                    model,
                    elapsed * 4f,
                    (float) Math.sin(elapsed * 0.9f) * 0.35f,
                    0f,
                    0f, 0f, 0f,
                    false,
                    modelHandle,
                    positionHandle,
                    normalHandle,
                    colorHandle
            );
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

        private static SkinCatalog.Id normalize(SkinCatalog.Id skin) {
            return skin == null ? SkinCatalog.Id.STRAWBERRY : skin;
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
}
