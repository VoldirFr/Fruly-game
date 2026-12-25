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
    private final Mesh joint;
    private final Mesh eyeWhite;
    private final Mesh pupil;
    private final Mesh eyeHighlight;
    private final Mesh mouth;
    private final Mesh cheek;
    private final float[] local = new float[16];
    private final float[] model = new float[16];
    private final float[] animationLocal = new float[16];
    private final float[] animatedRoot = new float[16];

    private float[] rootMatrix;
    private int modelHandle;
    private int positionHandle;
    private int normalHandle;
    private int colorHandle;
    private float phase;
    private float lookX;
    private float verticalVelocity;
    private boolean airborne;
    private boolean running;

    FruitRenderer(SkinCatalog.Id skin) {
        this.skin = skin == null ? SkinCatalog.Id.STRAWBERRY : skin;
        switch (this.skin) {
            case STRAWBERRY:
                primary = Mesh.strawberryBody();
                secondary = Mesh.strawberryLeaves();
                detail = Mesh.capsuleY(14, 12, 0x6E9B62);
                seed = Mesh.sphere(12, 8, 0xE8D6A0);
                limb = Mesh.capsuleY(16, 12, 0x9E2F3E);
                limbAccent = Mesh.capsuleY(16, 12, 0xE85A68);
                patch = Mesh.sphere(12, 8, 0xF3A0A8);
                pore = Mesh.sphere(12, 8, 0xB83A4B);
                joint = Mesh.sphere(12, 8, 0xE85A68);
                break;
            case KIWI:
                primary = Mesh.kiwiSlice();
                secondary = Mesh.disc(56, 0xF0F0C8);
                detail = Mesh.sphere(14, 10, 0xF0F0C8);
                seed = Mesh.sphere(12, 8, 0x4A3B2A);
                limb = Mesh.capsuleY(16, 12, 0x71863D);
                limbAccent = Mesh.capsuleY(16, 12, 0xA8C66C);
                patch = Mesh.sphere(12, 8, 0xD7E6A0);
                pore = Mesh.sphere(12, 8, 0x9EB65B);
                joint = Mesh.sphere(12, 8, 0xA8C66C);
                break;
            case PASSION_FRUIT:
                primary = Mesh.passionFruitChunk();
                secondary = Mesh.roundedBox(20, 14, 0.48f, 0xD99A17);
                detail = Mesh.capsuleY(14, 12, 0x9A571C);
                seed = Mesh.sphere(12, 8, 0x32252A);
                limb = Mesh.capsuleY(16, 12, 0xC98518);
                limbAccent = Mesh.capsuleY(16, 12, 0xF2C14E);
                patch = Mesh.sphere(12, 8, 0xFFE29A);
                pore = Mesh.sphere(12, 8, 0xD99A17);
                joint = Mesh.sphere(12, 8, 0xF2C14E);
                break;
            case DRAGON_FRUIT:
                primary = Mesh.dragonFruitChunk();
                secondary = Mesh.roundedBox(18, 12, 0.52f, 0xF23DAA);
                detail = Mesh.sphere(12, 8, 0xA80E68);
                seed = Mesh.sphere(12, 8, 0x2B2026);
                limb = Mesh.capsuleY(16, 12, 0xA80E68);
                limbAccent = Mesh.capsuleY(16, 12, 0xE82A9A);
                patch = Mesh.sphere(12, 8, 0xF065B7);
                pore = Mesh.sphere(12, 8, 0xA80E68);
                joint = Mesh.sphere(12, 8, 0xE82A9A);
                break;
            default:
                throw new IllegalArgumentException("Skin inconnue: " + this.skin);
        }
        eyeWhite = Mesh.sphere(18, 12, 0xFFFDF4);
        pupil = Mesh.sphere(14, 10, 0x2B2026);
        eyeHighlight = Mesh.sphere(12, 8, 0xFFFFFF);
        mouth = Mesh.sphere(12, 8, 0x6E2538);
        cheek = Mesh.sphere(12, 8, 0xF3A0A8);
    }

    void draw(
            float[] rootMatrix,
            float runPhase,
            int modelHandle,
            int positionHandle,
            int normalHandle,
            int colorHandle
    ) {
        draw(rootMatrix, runPhase, 0f, 0f, false, false,
                modelHandle, positionHandle, normalHandle, colorHandle);
    }

    void draw(
            float[] rootMatrix,
            float runPhase,
            float lookX,
            float verticalVelocity,
            boolean airborne,
            boolean running,
            int modelHandle,
            int positionHandle,
            int normalHandle,
            int colorHandle
    ) {
        this.modelHandle = modelHandle;
        this.positionHandle = positionHandle;
        this.normalHandle = normalHandle;
        this.colorHandle = colorHandle;
        this.phase = Float.isNaN(runPhase) || Float.isInfinite(runPhase) ? 0f : runPhase;
        this.lookX = Math.max(-1f, Math.min(1f, lookX));
        this.verticalVelocity = verticalVelocity;
        this.airborne = airborne;
        this.running = running;
        float energy = running ? 1f : 0.38f;
        float bounce = CharacterAnimation.bounce(phase) * (running ? 0.075f : 0.025f);
        float squash = 1f + (CharacterAnimation.squash(phase) - 1f) * energy;
        if (airborne) {
            squash += Math.max(-0.06f, Math.min(0.08f, verticalVelocity * 0.006f));
        }
        Matrix.setIdentityM(animationLocal, 0);
        Matrix.translateM(animationLocal, 0, 0f, bounce, 0f);
        Matrix.scaleM(animationLocal, 0,
                1f + (1f - squash) * 0.45f,
                squash,
                1f + (1f - squash) * 0.45f);
        Matrix.multiplyMM(animatedRoot, 0, rootMatrix, 0, animationLocal, 0);
        this.rootMatrix = animatedRoot;
        switch (skin) {
            case STRAWBERRY:
                drawStrawberry();
                break;
            case KIWI:
                drawKiwi();
                break;
            case PASSION_FRUIT:
                drawPassionFruit();
                break;
            case DRAGON_FRUIT:
                drawDragonFruit();
                break;
            default:
                throw new IllegalArgumentException("Skin inconnue: " + skin);
        }
    }

    private void drawStrawberry() {
        drawLocalMesh(primary, 0f, 0.22f, 0f, 1f, 1f, 1f, 0f);
        drawLocalMesh(secondary, 0f, 0.22f, 0f, 1f, 1f, 1f,
                CharacterAnimation.idleSway(phase) * 4f);
        drawLocalMesh(detail, 0f, 1.52f, 0f, 0.10f, 0.20f, 0.10f,
                CharacterAnimation.idleSway(phase + 1f) * 7f);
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
        drawFace(1.02f, 0.47f, 0.17f);
        drawLimbs(0.52f, 0.20f, 0.82f);
    }

    private void drawKiwi() {
        drawLocalMesh(primary, 0f, 0.86f, 0f, 1f, 1f, 1f, 0f);
        drawLocalMesh(secondary, 0f, 0.86f, 0.125f, 0.30f, 0.48f, 1f, 0f);
        drawLocalMesh(secondary, 0f, 0.86f, -0.125f, 0.30f, 0.48f, 1f, 0f);
        drawLocalMesh(detail, 0f, 0.86f, 0.14f, 0.12f, 0.18f, 0.035f, 0f);
        drawLocalMesh(detail, 0f, 0.86f, -0.14f, 0.12f, 0.18f, 0.035f, 0f);
        for (int index = 0; index < 14; index++) {
            float angle = index * (float) (Math.PI * 2d / 14d);
            float x = (float) Math.cos(angle) * 0.39f;
            float y = 0.86f + (float) Math.sin(angle) * 0.43f;
            drawLocalMesh(seed, x, y, 0.14f,
                    0.065f, 0.11f, 0.035f, angle * 57.2958f + 90f);
            drawLocalMesh(seed, x, y, -0.14f,
                    0.065f, 0.11f, 0.035f, angle * 57.2958f + 90f);
        }
        for (int index = 0; index < 10; index++) {
            float angle = index * (float) (Math.PI * 2d / 10d);
            float x = (float) Math.cos(angle) * 0.50f;
            float y = 0.86f + (float) Math.sin(angle) * 0.50f;
            drawLocalMesh(patch, x, y, 0.125f,
                    0.14f, 0.035f, 0.025f, angle * 57.2958f);
            drawLocalMesh(patch, x, y, -0.125f,
                    0.14f, 0.035f, 0.025f, angle * 57.2958f);
        }
        drawFace(0.98f, 0.16f, 0.18f);
        drawLimbs(0.67f, 0.22f, 0.80f);
    }

    private void drawPassionFruit() {
        drawLocalMesh(primary, 0f, 0.80f, 0f, 1.04f, 0.98f, 0.84f, 0f);
        // Seeds sit against the flesh on all four vertical faces.
        for (int face = 0; face < 4; face++) {
            float angle = face * 90f;
            float a = (float) Math.toRadians(angle);
            for (int i = 0; i < PASSION_SEEDS.length; i++) {
                float u = PASSION_SEEDS[i][0] + (face % 2 == 0 ? 0f : 0.025f);
                float y = PASSION_SEEDS[i][1];
                // Keep the front expression readable.
                if (face == 0 && y > -0.15f) continue;
                float normal = (float)(0.49 / Math.pow(1
                        + Math.pow(Math.abs(u / 0.5f),5)
                        + Math.pow(Math.abs(y / 0.49f),5),0.2));
                float x = (u * (float)Math.cos(a) + normal * (float)Math.sin(a)) * 1.04f;
                float z = (-u * (float)Math.sin(a) + normal * (float)Math.cos(a)) * 0.84f;
                drawLocalMeshRotated(seed, x, 0.80f + y, z,
                        0.052f + (i % 3)*0.008f, 0.075f, 0.032f,
                        0f, angle, (i % 3 - 1)*24f);
            }
        }
        // Small irregular seed inclusions on the exposed upper surface.
        for (int i = 0; i < 5; i++) {
            float x = PASSION_SEEDS[i][0];
            float z = PASSION_SEEDS[i][1] * 0.8f;
            float y = 0.80f + (float)(0.48 / Math.pow(1
                    + Math.pow(Math.abs(x / 0.52f),5)
                    + Math.pow(Math.abs(z / 0.42f),5),0.2));
            drawLocalMeshRotated(seed,x,y,z,0.055f,0.07f,0.025f,90f,0f,i*29f);
        }
        drawFace(0.91f, 0.44f, 0.18f);
        drawLimbs(0.60f, 0.22f, 0.80f);
    }

    private void drawDragonFruit() {
        drawLocalMesh(primary, 0f, 0.82f, 0f, 1f, 1f, 1f, 0f);
        for (int index = 0; index < 6; index++) {
            float angle = index * (float) (Math.PI * 2d / 6d);
            float x = (float) Math.cos(angle) * 0.34f;
            float z = (float) Math.sin(angle) * 0.28f;
            drawLocalMeshRotated(secondary, x, 1.20f + (index % 2) * 0.08f, z,
                    0.22f, 0.30f, 0.16f,
                    12f + index * 3f, angle * 57.2958f, angle * 57.2958f);
        }
        for (float[] seedPosition : DRAGON_SEEDS) {
            drawLocalMesh(seed, seedPosition[0], 0.82f + seedPosition[1], 0.47f,
                    0.045f, 0.065f, 0.030f, seedPosition[0] * 40f);
            drawLocalMesh(seed, seedPosition[0], 0.82f + seedPosition[1], -0.43f,
                    0.045f, 0.065f, 0.030f, seedPosition[0] * 40f);
        }
        for (float[] patchPosition : DRAGON_PATCHES) {
            drawLocalMesh(patch, patchPosition[0], 0.82f + patchPosition[1], 0.455f,
                    0.10f, 0.055f, 0.025f, patchPosition[0] * 30f);
            drawLocalMesh(patch, patchPosition[0], 0.82f + patchPosition[1], -0.42f,
                    0.10f, 0.055f, 0.025f, patchPosition[0] * 30f);
        }
        drawLocalMesh(pore, 0.46f, 0.76f, 0.02f, 0.035f, 0.20f, 0.22f, 0f);
        drawLocalMesh(detail, -0.42f, 0.46f, 0.20f, 0.08f, 0.12f, 0.08f, 0f);
        drawFace(0.93f, 0.48f, 0.18f);
        drawLimbs(0.60f, 0.22f, 0.78f);
    }

    private void drawFace(float centerY, float frontZ, float eyeOffset) {
        float blink = CharacterAnimation.blink(phase);
        float look = Math.max(-0.10f, Math.min(0.10f,
                lookX * 0.08f + CharacterAnimation.idleSway(phase * 0.7f) * 0.025f));
        float eyeHeight = (airborne ? 1.12f : 1f) * blink;
        for (int side = -1; side <= 1; side += 2) {
            float eyeX = side * eyeOffset;
            drawLocalMesh(eyeWhite, eyeX, centerY, frontZ,
                    0.21f, 0.26f * eyeHeight, 0.075f, 0f);
            drawLocalMesh(pupil, eyeX + look, centerY - 0.005f, frontZ + 0.052f,
                    0.095f, 0.13f * eyeHeight, 0.035f, 0f);
            if (blink > 0.45f) {
                drawLocalMesh(eyeHighlight, eyeX + look - 0.025f,
                        centerY + 0.045f, frontZ + 0.078f,
                        0.035f, 0.045f, 0.018f, 0f);
            }
            drawLocalMesh(cheek, side * (eyeOffset + 0.15f), centerY - 0.20f,
                    frontZ + 0.005f, 0.16f, 0.075f, 0.035f, 0f);
            drawSegment(detail == null ? limbAccent : detail,
                    eyeX - 0.08f, centerY + 0.19f, frontZ + 0.015f,
                    eyeX + 0.08f, centerY + 0.21f + side * 0.015f, frontZ + 0.015f,
                    0.018f);
        }
        int mouthPoints = airborne ? 7 : 5;
        for (int index = 0; index < mouthPoints; index++) {
            float amount = index / (float) (mouthPoints - 1);
            float x = (amount - 0.5f) * eyeOffset * 1.45f;
            float smile = (float) Math.sin(amount * Math.PI);
            float y = centerY - 0.25f - smile * (airborne ? 0.10f : 0.055f);
            drawLocalMesh(mouth, x, y, frontZ + 0.065f,
                    0.075f, airborne ? 0.085f : 0.045f, 0.030f, 0f);
        }
        if (airborne) {
            drawLocalMesh(cheek, 0f, centerY - 0.32f, frontZ + 0.07f,
                    0.12f, 0.045f, 0.025f, 0f);
        }
    }

    private void drawLimbs(float armX, float legX, float armY) {
        float energy = running ? 1f : 0.32f;
        float stride = CharacterAnimation.swing(phase, 0f) * 0.30f * energy;
        float oppositeStride = CharacterAnimation.swing(phase, (float) Math.PI) * 0.30f * energy;
        float leftLift = Math.max(0f, CharacterAnimation.swing(phase, 0f)) * 0.11f * energy;
        float rightLift = Math.max(0f, CharacterAnimation.swing(phase, (float) Math.PI)) * 0.11f * energy;
        if (airborne) {
            stride *= 0.35f;
            oppositeStride *= 0.35f;
        }
        float hipY = 0.36f;
        float leftKneeY = hipY - 0.17f + (airborne ? 0.10f : 0f);
        float rightKneeY = hipY - 0.17f + (airborne ? 0.10f : 0f);
        float leftFootY = 0.09f + leftLift + (airborne ? 0.18f : 0f);
        float rightFootY = 0.09f + rightLift + (airborne ? 0.18f : 0f);
        drawSegment(limb, -legX, hipY, 0f, -legX, leftKneeY, stride * 0.55f, 0.085f);
        drawSegment(limb, -legX, leftKneeY, stride * 0.55f,
                -legX, leftFootY, stride, 0.072f);
        drawSegment(limb, legX, hipY, 0f, legX, rightKneeY, oppositeStride * 0.55f, 0.085f);
        drawSegment(limb, legX, rightKneeY, oppositeStride * 0.55f,
                legX, rightFootY, oppositeStride, 0.072f);
        drawJoint(-legX, leftKneeY, stride * 0.55f, 0.09f);
        drawJoint(legX, rightKneeY, oppositeStride * 0.55f, 0.09f);
        drawLocalMesh(joint, -legX, leftFootY - 0.015f, stride + 0.055f,
                0.22f, 0.13f, 0.30f, 0f);
        drawLocalMesh(joint, legX, rightFootY - 0.015f, oppositeStride + 0.055f,
                0.22f, 0.13f, 0.30f, 0f);

        float armSwing = CharacterAnimation.swing(phase, (float) Math.PI) * 0.24f * energy;
        float oppositeArmSwing = CharacterAnimation.swing(phase, 0f) * 0.24f * energy;
        float shoulderY = armY + (airborne ? 0.10f : 0f);
        float leftElbowY = shoulderY - 0.20f + (airborne ? 0.08f : 0f);
        float rightElbowY = shoulderY - 0.20f + (airborne ? 0.08f : 0f);
        float leftHandY = leftElbowY - 0.17f + (airborne ? 0.12f : 0f);
        float rightHandY = rightElbowY - 0.17f + (airborne ? 0.12f : 0f);
        drawSegment(limbAccent, -armX, shoulderY, 0f,
                -armX - 0.035f, leftElbowY, armSwing * 0.55f, 0.065f);
        drawSegment(limbAccent, -armX - 0.035f, leftElbowY, armSwing * 0.55f,
                -armX - 0.06f, leftHandY, armSwing, 0.055f);
        drawSegment(limbAccent, armX, shoulderY, 0f,
                armX + 0.035f, rightElbowY, oppositeArmSwing * 0.55f, 0.065f);
        drawSegment(limbAccent, armX + 0.035f, rightElbowY, oppositeArmSwing * 0.55f,
                armX + 0.06f, rightHandY, oppositeArmSwing, 0.055f);
        drawJoint(-armX - 0.035f, leftElbowY, armSwing * 0.55f, 0.07f);
        drawJoint(armX + 0.035f, rightElbowY, oppositeArmSwing * 0.55f, 0.07f);
        drawJoint(-armX - 0.06f, leftHandY, armSwing, 0.075f);
        drawJoint(armX + 0.06f, rightHandY, oppositeArmSwing, 0.075f);
    }

    private void drawJoint(float x, float y, float z, float radius) {
        drawLocalMesh(joint, x, y, z, radius * 2f, radius * 2f, radius * 2f, 0f);
    }

    private void drawSegment(
            Mesh mesh,
            float startX,
            float startY,
            float startZ,
            float endX,
            float endY,
            float endZ,
            float radius
    ) {
        float deltaX = endX - startX;
        float deltaY = endY - startY;
        float deltaZ = endZ - startZ;
        float length = (float) Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        if (length < 0.0001f) {
            return;
        }
        float axisX = deltaZ;
        float axisZ = -deltaX;
        if (Math.abs(axisX) + Math.abs(axisZ) < 0.0001f) {
            axisX = 1f;
        }
        float dot = Math.max(-1f, Math.min(1f, deltaY / length));
        float angle = (float) Math.toDegrees(Math.acos(dot));
        Matrix.setIdentityM(local, 0);
        Matrix.translateM(local, 0,
                (startX + endX) * 0.5f,
                (startY + endY) * 0.5f,
                (startZ + endZ) * 0.5f);
        Matrix.rotateM(local, 0, angle, axisX, 0f, axisZ);
        Matrix.scaleM(local, 0, radius * 2f, length, radius * 2f);
        Matrix.multiplyMM(model, 0, rootMatrix, 0, local, 0);
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, model, 0);
        mesh.draw(positionHandle, normalHandle, colorHandle);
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
        drawLocalMeshRotated(mesh, x, y, z, scaleX, scaleY, scaleZ, 0f, 0f, angle);
    }

    private void drawLocalMeshRotated(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleX,
            float angleY,
            float angleZ
    ) {
        if (mesh == null) {
            return;
        }
        Matrix.setIdentityM(local, 0);
        Matrix.translateM(local, 0, x, y, z);
        Matrix.rotateM(local, 0, angleZ, 0f, 0f, 1f);
        Matrix.rotateM(local, 0, angleY, 0f, 1f, 0f);
        Matrix.rotateM(local, 0, angleX, 1f, 0f, 0f);
        Matrix.scaleM(local, 0, scaleX, scaleY, scaleZ);
        Matrix.multiplyMM(model, 0, rootMatrix, 0, local, 0);
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, model, 0);
        mesh.draw(positionHandle, normalHandle, colorHandle);
    }
}
