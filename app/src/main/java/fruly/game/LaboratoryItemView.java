package fruly.game;

import fruly.game.MatchaProduct.Kind;

import android.annotation.SuppressLint;
import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

@SuppressLint("ViewConstructor")
final class LaboratoryItemView extends GLSurfaceView {
    private final ItemRenderer renderer;

    LaboratoryItemView(Context context) { this(context,Kind.MATCHA); }

    LaboratoryItemView(Context context, Kind kind) {
        super(context);
        renderer = new ItemRenderer(kind,context.getResources());
        setEGLContextClientVersion(2);
        setPreserveEGLContextOnPause(true);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        setClickable(false);
        setFocusable(false);
    }

    void onHostPause() {
        renderer.setHostPaused(true);
        onPause();
    }

    void onHostResume() {
        renderer.setHostPaused(false);
        onResume();
    }

    private static final class ItemRenderer implements GLSurfaceView.Renderer {
        private static final String VERTEX_SHADER =
                "uniform mat4 uModel;\n" +
                "uniform mat4 uViewProjection;\n" +
                "varying vec3 vLocal;\n" +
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
                "  vLocal=aPosition.xyz;\n" +
                "  vColor = aColor;\n" +
                "}\n";

        private static final String FRAGMENT_SHADER =
                "precision mediump float;\n" + CupPrint.GLSL +
                "varying vec3 vLocal;\n" +
                "varying vec4 vColor;\n" +
                "varying float vLight;\n" +
                "varying float vSpecular;\n" +
                "varying float vRim;\n" +
                "void main() {\n" +
                "  vec3 lit = cupInk(vColor.rgb,vLocal) * (vLight + vSpecular * 0.14);\n" +
                "  lit += vec3(vSpecular * 0.03 + vRim * 0.025);\n" +
                "  gl_FragColor = vec4(lit, vColor.a);\n" +
                "}\n";

        private final float[] projection = new float[16];
        private final float[] view = new float[16];
        private final float[] viewProjection = new float[16];
        private final float[] model = new float[16];

        private volatile boolean hostPaused;
        private long lastFrameNanos;
        private float elapsed;
        private int program;
        private int positionHandle;
        private int normalHandle;
        private int colorHandle;
        private int modelHandle;
        private int viewProjectionHandle;
        private Mesh cup;
        private final boolean bucket, vegan, sugar;
        private final android.content.res.Resources resources;
        ItemRenderer(Kind kind,android.content.res.Resources resources) {
            this.bucket=kind==Kind.BUCKET;
            sugar=kind==Kind.NO_SUGAR;
            vegan=kind==Kind.VEGAN;
            this.resources=resources;
        }

        void setHostPaused(boolean hostPaused) {
            this.hostPaused = hostPaused;
            lastFrameNanos = 0L;
        }

        @Override
        public void onSurfaceCreated(GL10 unused, EGLConfig config) {
            GLES20.glClearColor(1f, 1f, 1f, 1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glDisable(GLES20.GL_CULL_FACE);
            program = createProgram(VERTEX_SHADER, (vegan || sugar) ? FRAGMENT_SHADER.replace("cupInk(vColor.rgb,vLocal)", "vColor.rgb") : bucket
                    ? FRAGMENT_SHADER.replace("cupInk(vColor","bucketInk(vColor") : FRAGMENT_SHADER);
            if (bucket) BucketLabel.load(resources);
            positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
            normalHandle = GLES20.glGetAttribLocation(program, "aNormal");
            colorHandle = GLES20.glGetAttribLocation(program, "aColor");
            modelHandle = GLES20.glGetUniformLocation(program, "uModel");
            viewProjectionHandle = GLES20.glGetUniformLocation(program, "uViewProjection");
            cup = sugar ? Mesh.noSugarLabel() : vegan ? Mesh.veganLabel() : bucket ? Mesh.fruitBucket() : Mesh.takeawayCup();
            lastFrameNanos = 0L;
        }

        @Override
        public void onSurfaceChanged(GL10 unused, int width, int height) {
            GLES20.glViewport(0, 0, width, height);
            float aspect = height == 0 ? 1f : width / (float) height;
            Matrix.perspectiveM(projection, 0, 42f, aspect, 0.1f, 20f);
            Matrix.setLookAtM(
                    view,
                    0,
                    0f,
                    0.18f,
                    2.4f,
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
            GLES20.glUseProgram(program);
            GLES20.glUniformMatrix4fv(viewProjectionHandle, 1, false, viewProjection, 0);

            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, 0f, (float) Math.sin(elapsed * 2f) * 0.035f, 0f);
            Matrix.rotateM(model, 0, LaboratoryState.spinDegrees(elapsed), 0f, 1f, 0f);
            Matrix.rotateM(model, 0, LaboratoryState.TILT_X_DEGREES
                    + (float) Math.sin(elapsed * 1.6f) * 2f, 1f, 0f, 0f);
            Matrix.rotateM(model, 0, LaboratoryState.TILT_Z_DEGREES
                    + (float) Math.sin(elapsed * 1.2f) * 2f, 0f, 0f, 1f);
            Matrix.scaleM(model, 0, 1.15f, 1.15f, 1.15f);
            Matrix.translateM(model, 0, 0f, (vegan || sugar) ? 0f : bucket ? -.55f : -.46f, 0f);
            drawMesh(cup, model);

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
}
