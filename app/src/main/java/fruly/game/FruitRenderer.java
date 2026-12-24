package fruly.game;

import android.opengl.GLES20;
import android.opengl.Matrix;

final class FruitRenderer {
    private static final float[][] STRAWBERRY_SEEDS = {
            {0.15f, 0.42f, 0.43f}, {0.85f, 0.55f, 0.50f},
            {1.55f, 0.38f, 0.42f}, {2.25f, 0.62f, 0.50f},
            {2.95f, 0.45f, 0.45f}, {3.65f, 0.72f, 0.48f},
            {4.35f, 0.50f, 0.46f}, {5.05f, 0.82f, 0.45f},
            {5.75f, 0.60f, 0.48f}, {0.55f, 0.95f, 0.40f},
            {2.65f, 1.02f, 0.36f}, {4.75f, 1.08f, 0.32f}
    };

    private static final float[][] STRAWBERRY_PATCHES = {
            {0.35f, 0.50f, 0.47f}, {1.25f, 0.76f, 0.48f},
            {2.05f, 0.44f, 0.44f}, {2.85f, 0.88f, 0.43f},
            {3.55f, 0.58f, 0.47f}, {4.25f, 0.92f, 0.40f},
            {5.15f, 0.52f, 0.46f}, {5.85f, 0.82f, 0.42f}
    };

    private static final float[][] PASSION_SEEDS = {
            {-0.30f, -0.25f}, {0.05f, -0.30f}, {0.30f, -0.18f},
            {-0.18f, 0.02f}, {0.18f, 0.05f}, {-0.32f, 0.25f},
            {0.02f, 0.28f}, {0.30f, 0.26f}
    };

    private static final float[][] PASSION_PATCHES = {
            {-0.34f, -0.05f}, {0.30f, -0.34f}, {-0.05f, 0.16f}, {0.34f, 0.12f}
    };

    private static final float[][] DRAGON_SEEDS = {
            {-0.32f, -0.28f}, {-0.05f, -0.32f}, {0.25f, -0.25f},
            {-0.25f, -0.05f}, {0.08f, -0.04f}, {0.34f, 0.02f},
            {-0.34f, 0.20f}, {-0.08f, 0.25f}, {0.20f, 0.28f}, {0.36f, 0.20f}
    };

    private static final float[][] DRAGON_PATCHES = {
            {-0.38f, -0.14f}, {0.18f, -0.16f}, {-0.16f, 0.10f},
            {0.28f, 0.12f}, {-0.22f, 0.34f}
    };

    private final SkinCatalog.Id skin;
    private final Mesh primary;
    private final Mesh secondary;
    private final Mesh detail;
    private final Mesh seed;
    private final Mesh limb;
    private final Mesh limbAccent;
    private final Mesh patch;
    private final Mesh pore;
    private final float[] local = new float[16];
    private final float[] model = new float[16];

    private float[] rootMatrix;
    private int modelHandle;
    private int positionHandle;
    private int normalHandle;
    private int colorHandle;

    FruitRenderer(SkinCatalog.Id skin) {
        this.skin = skin == null ? SkinCatalog.Id.STRAWBERRY : skin;
        switch (this.skin) {
            case STRAWBERRY:
                primary = Mesh.strawberryBody();
                secondary = Mesh.strawberryLeaves();
                detail = Mesh.cube(0x6E9B62);
                seed = Mesh.cube(0xE8D6A0);
                limb = Mesh.cube(0x9E2F3E);
                limbAccent = Mesh.cube(0xE85A68);
                patch = Mesh.cube(0xF3A0A8);
                pore = Mesh.cube(0xB83A4B);
                break;
            case KIWI:
                primary = Mesh.kiwiSlice();
                secondary = Mesh.disc(20, 0xF0F0C8);
                detail = null;
                seed = Mesh.disc(8, 0x4A3B2A);
                limb = Mesh.cube(0x71863D);
                limbAccent = Mesh.cube(0xA8C66C);
                patch = Mesh.cube(0xD7E6A0);
                pore = Mesh.cube(0x9EB65B);
                break;
            case PASSION_FRUIT:
                primary = Mesh.cube(0xF2C14E);
                secondary = Mesh.cube(0xD99A17);
                detail = Mesh.cube(0x6A3D90);
                seed = Mesh.cube(0x32252A);
                limb = Mesh.cube(0xC98518);
                limbAccent = Mesh.cube(0xF2C14E);
                patch = Mesh.cube(0xFFE29A);
                pore = Mesh.cube(0xD99A17);
                break;
            case DRAGON_FRUIT:
                primary = Mesh.dragonFruitChunk();
                secondary = Mesh.cube(0xF23DAA);
                detail = Mesh.cube(0xA80E68);
                seed = Mesh.cube(0x2B2026);
                limb = Mesh.cube(0xA80E68);
                limbAccent = Mesh.cube(0xE82A9A);
                patch = Mesh.cube(0xF065B7);
                pore = Mesh.cube(0xA80E68);
                break;
            default:
                throw new IllegalArgumentException("Skin inconnue: " + this.skin);
        }
    }

    void draw(
            float[] rootMatrix,
            float runPhase,
            int modelHandle,
            int positionHandle,
            int normalHandle,
            int colorHandle
    ) {
        this.rootMatrix = rootMatrix;
        this.modelHandle = modelHandle;
        this.positionHandle = positionHandle;
        this.normalHandle = normalHandle;
        this.colorHandle = colorHandle;
        switch (skin) {
            case STRAWBERRY:
                drawStrawberry(runPhase);
                break;
            case KIWI:
                drawKiwi(runPhase);
                break;
            case PASSION_FRUIT:
                drawPassionFruit(runPhase);
                break;
            case DRAGON_FRUIT:
                drawDragonFruit(runPhase);
                break;
            default:
                throw new IllegalArgumentException("Skin inconnue: " + skin);
        }
    }

    private void drawStrawberry(float runPhase) {
        drawLocalMesh(primary, 0f, 0.22f, 0f, 1f, 1f, 1f, 0f);
        drawLocalMesh(secondary, 0f, 0.22f, 0f, 1f, 1f, 1f, 0f);
        drawLocalMesh(detail, 0f, 1.52f, 0f, 0.10f, 0.20f, 0.10f, 0f);
        for (float[] seedPosition : STRAWBERRY_SEEDS) {
            float x = (float) Math.cos(seedPosition[0]) * seedPosition[2];
            float z = (float) Math.sin(seedPosition[0]) * seedPosition[2];
            drawLocalMesh(seed, x, 0.22f + seedPosition[1], z,
                    0.055f, 0.075f, 0.035f, seedPosition[0] * 57.2958f);
        }
        for (float[] patchPosition : STRAWBERRY_PATCHES) {
            float x = (float) Math.cos(patchPosition[0]) * patchPosition[2];
            float z = (float) Math.sin(patchPosition[0]) * patchPosition[2];
            drawLocalMesh(patch, x, 0.22f + patchPosition[1], z,
                    0.11f, 0.07f, 0.025f, patchPosition[0] * 57.2958f);
        }
        for (int index = 0; index < 4; index++) {
            float[] seedPosition = STRAWBERRY_SEEDS[index * 2];
            float x = (float) Math.cos(seedPosition[0]) * seedPosition[2] * 1.01f;
            float z = (float) Math.sin(seedPosition[0]) * seedPosition[2] * 1.01f;
            drawLocalMesh(pore, x, 0.25f + seedPosition[1], z,
                    0.035f, 0.045f, 0.020f, seedPosition[0] * 57.2958f);
        }
        drawLimbs(runPhase, 0.52f, 0.20f, 0.82f);
    }

    private void drawKiwi(float runPhase) {
        drawLocalMesh(primary, 0f, 0.86f, 0f, 1f, 1f, 1f, 0f);
        drawLocalMesh(secondary, 0f, 0.86f, 0.125f, 0.30f, 0.48f, 1f, 0f);
        drawLocalMesh(secondary, 0f, 0.86f, -0.125f, 0.30f, 0.48f, 1f, 0f);
        for (int index = 0; index < 12; index++) {
            float angle = (float) (index * Math.PI * 2 / 12);
            float x = (float) Math.cos(angle) * 0.35f;
            float y = 0.86f + (float) Math.sin(angle) * 0.39f;
            drawLocalMesh(seed, x, y, 0.14f,
                    0.075f, 0.12f, 1f, angle * 57.2958f + 90f);
            drawLocalMesh(seed, x, y, -0.14f,
                    0.075f, 0.12f, 1f, angle * 57.2958f + 90f);
        }
        for (int index = 0; index < 8; index++) {
            float angle = (float) (index * Math.PI * 2 / 8);
            float x = (float) Math.cos(angle) * 0.48f;
            float y = 0.86f + (float) Math.sin(angle) * 0.48f;
            drawLocalMesh(patch, x, y, 0.125f,
                    0.16f, 0.025f, 0.018f, angle * 57.2958f);
            drawLocalMesh(patch, x, y, -0.125f,
                    0.16f, 0.025f, 0.018f, angle * 57.2958f);
        }
        drawLimbs(runPhase, 0.67f, 0.22f, 0.80f);
    }

    private void drawPassionFruit(float runPhase) {
        drawLocalMesh(primary, 0f, 0.80f, 0f, 1.04f, 0.98f, 0.84f, 0f);
        drawLocalMesh(secondary, 0f, 0.34f, 0f, 0.92f, 0.10f, 0.76f, 0f);
        drawLocalMesh(detail, 0f, 1.32f, 0f, 0.18f, 0.12f, 0.18f, 0f);
        for (float[] seedPosition : PASSION_SEEDS) {
            drawLocalMesh(seed, seedPosition[0], 0.80f + seedPosition[1], 0.445f,
                    0.065f, 0.09f, 0.025f, seedPosition[0] * 35f);
            drawLocalMesh(seed, seedPosition[0], 0.80f + seedPosition[1], -0.445f,
                    0.065f, 0.09f, 0.025f, seedPosition[0] * 35f);
        }
        for (float[] patchPosition : PASSION_PATCHES) {
            drawLocalMesh(patch, patchPosition[0], 0.80f + patchPosition[1], 0.428f,
                    0.14f, 0.08f, 0.018f, patchPosition[0] * 25f);
            drawLocalMesh(patch, patchPosition[0], 0.80f + patchPosition[1], -0.428f,
                    0.14f, 0.08f, 0.018f, patchPosition[0] * 25f);
        }
        drawLocalMesh(pore, -0.48f, 0.72f, 0.10f, 0.035f, 0.18f, 0.20f, 0f);
        drawLimbs(runPhase, 0.60f, 0.22f, 0.80f);
    }

    private void drawDragonFruit(float runPhase) {
        drawLocalMesh(primary, 0f, 0.82f, 0f, 1f, 1f, 1f, 0f);
        drawLocalMesh(secondary, -0.30f, 1.28f, -0.03f,
                0.30f, 0.22f, 0.30f, -12f);
        for (float[] seedPosition : DRAGON_SEEDS) {
            drawLocalMesh(seed, seedPosition[0], 0.82f + seedPosition[1], 0.47f,
                    0.045f, 0.065f, 0.025f, seedPosition[0] * 40f);
            drawLocalMesh(seed, seedPosition[0], 0.82f + seedPosition[1], -0.43f,
                    0.045f, 0.065f, 0.025f, seedPosition[0] * 40f);
        }
        for (float[] patchPosition : DRAGON_PATCHES) {
            drawLocalMesh(patch, patchPosition[0], 0.82f + patchPosition[1], 0.455f,
                    0.10f, 0.055f, 0.018f, patchPosition[0] * 30f);
            drawLocalMesh(patch, patchPosition[0], 0.82f + patchPosition[1], -0.42f,
                    0.10f, 0.055f, 0.018f, patchPosition[0] * 30f);
        }
        drawLocalMesh(pore, 0.46f, 0.76f, 0.02f, 0.035f, 0.20f, 0.22f, 0f);
        drawLocalMesh(detail, -0.42f, 0.46f, 0.20f, 0.08f, 0.12f, 0.08f, 0f);
        drawLimbs(runPhase, 0.60f, 0.22f, 0.78f);
    }

    private void drawLimbs(float runPhase, float armX, float legX, float armY) {
        float stride = (float) Math.sin(runPhase) * 0.18f;
        drawLocalMesh(limb, -legX, 0.16f, stride,
                0.18f, 0.28f, 0.22f, 0f);
        drawLocalMesh(limb, legX, 0.16f, -stride,
                0.18f, 0.28f, 0.22f, 0f);
        drawLocalMesh(limbAccent, -armX, armY, -stride * 0.7f,
                0.14f, 0.42f, 0.14f, -25f);
        drawLocalMesh(limbAccent, armX, armY, stride * 0.7f,
                0.14f, 0.42f, 0.14f, 25f);
    }

    private void drawLocalMesh(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angle
    ) {
        if (mesh == null) {
            return;
        }
        Matrix.setIdentityM(local, 0);
        Matrix.translateM(local, 0, x, y, z);
        Matrix.rotateM(local, 0, angle, 0f, 0f, 1f);
        Matrix.scaleM(local, 0, scaleX, scaleY, scaleZ);
        Matrix.multiplyMM(model, 0, rootMatrix, 0, local, 0);
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, model, 0);
        mesh.draw(positionHandle, normalHandle, colorHandle);
    }
}
