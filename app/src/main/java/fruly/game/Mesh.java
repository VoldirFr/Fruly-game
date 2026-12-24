package fruly.game;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

final class Mesh {
    private static final int STRIDE_BYTES = 10 * 4;

    private final FloatBuffer buffer;
    private final int vertexCount;

    private Mesh(List<Float> values) {
        float[] array = new float[values.size()];
        for (int index = 0; index < values.size(); index++) {
            array[index] = values.get(index);
        }
        buffer = ByteBuffer.allocateDirect(array.length * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
        buffer.put(array).position(0);
        vertexCount = array.length / 10;
    }

    static Mesh cube(int rgb) {
        List<Float> values = new ArrayList<>();
        addQuad(values,
                new float[]{-0.5f, -0.5f, 0.5f},
                new float[]{0.5f, -0.5f, 0.5f},
                new float[]{0.5f, 0.5f, 0.5f},
                new float[]{-0.5f, 0.5f, 0.5f},
                new float[]{0f, 0f, 1f}, rgb);
        addQuad(values,
                new float[]{0.5f, -0.5f, -0.5f},
                new float[]{-0.5f, -0.5f, -0.5f},
                new float[]{-0.5f, 0.5f, -0.5f},
                new float[]{0.5f, 0.5f, -0.5f},
                new float[]{0f, 0f, -1f}, rgb);
        addQuad(values,
                new float[]{0.5f, -0.5f, 0.5f},
                new float[]{0.5f, -0.5f, -0.5f},
                new float[]{0.5f, 0.5f, -0.5f},
                new float[]{0.5f, 0.5f, 0.5f},
                new float[]{1f, 0f, 0f}, rgb);
        addQuad(values,
                new float[]{-0.5f, -0.5f, -0.5f},
                new float[]{-0.5f, -0.5f, 0.5f},
                new float[]{-0.5f, 0.5f, 0.5f},
                new float[]{-0.5f, 0.5f, -0.5f},
                new float[]{-1f, 0f, 0f}, rgb);
        addQuad(values,
                new float[]{-0.5f, 0.5f, 0.5f},
                new float[]{0.5f, 0.5f, 0.5f},
                new float[]{0.5f, 0.5f, -0.5f},
                new float[]{-0.5f, 0.5f, -0.5f},
                new float[]{0f, 1f, 0f}, rgb);
        addQuad(values,
                new float[]{-0.5f, -0.5f, -0.5f},
                new float[]{0.5f, -0.5f, -0.5f},
                new float[]{0.5f, -0.5f, 0.5f},
                new float[]{-0.5f, -0.5f, 0.5f},
                new float[]{0f, -1f, 0f}, rgb);
        return new Mesh(values);
    }

    static Mesh fork(int rgb, int detailRgb) {
        List<Float> values = new ArrayList<>();
        addBox(values, 0f, 0.68f, 0f, 0.16f, 1.36f, 0.14f, rgb);
        addBox(values, 0f, 0.10f, 0f, 0.24f, 0.20f, 0.16f, detailRgb);
        addBox(values, 0f, 1.34f, 0f, 0.30f, 0.20f, 0.16f, detailRgb);
        addBox(values, 0f, 1.47f, 0f, 1.60f, 0.18f, 0.16f, rgb);
        for (int index = 0; index < 4; index++) {
            float x = (index - 1.5f) * 0.42f;
            addBox(values, x, 1.98f, 0f, 0.11f, 0.86f, 0.12f, rgb);
            addBox(values, x, 2.43f, 0f, 0.09f, 0.08f, 0.10f, detailRgb);
        }
        return new Mesh(values);
    }

    static Mesh coin(int segments) {
        return coin(segments, false);
    }

    static Mesh coin(int segments, boolean green) {
        List<Float> values = new ArrayList<>();
        float radius = 0.34f;
        float halfDepth = 0.07f;
        int frontColor = green ? 0x63D68B : 0xFFD95A;
        int backColor = green ? 0x2E9B62 : 0xE8A92F;
        int sideColor = green ? 0x1F7348 : 0xC98518;
        for (int index = 0; index < segments; index++) {
            float firstAngle = (float) (index * Math.PI * 2 / segments);
            float secondAngle = (float) ((index + 1) * Math.PI * 2 / segments);
            float firstX = (float) Math.cos(firstAngle) * radius;
            float firstY = (float) Math.sin(firstAngle) * radius;
            float secondX = (float) Math.cos(secondAngle) * radius;
            float secondY = (float) Math.sin(secondAngle) * radius;
            addTriangle(values,
                    new float[]{0f, 0f, halfDepth},
                    new float[]{firstX, firstY, halfDepth},
                    new float[]{secondX, secondY, halfDepth},
                    new float[]{0f, 0f, 1f}, frontColor);
            addTriangle(values,
                    new float[]{0f, 0f, -halfDepth},
                    new float[]{secondX, secondY, -halfDepth},
                    new float[]{firstX, firstY, -halfDepth},
                    new float[]{0f, 0f, -1f}, backColor);
            float middleAngle = (firstAngle + secondAngle) * 0.5f;
            float[] normal = {(float) Math.cos(middleAngle), (float) Math.sin(middleAngle), 0f};
            addQuad(values,
                    new float[]{firstX, firstY, -halfDepth},
                    new float[]{secondX, secondY, -halfDepth},
                    new float[]{secondX, secondY, halfDepth},
                    new float[]{firstX, firstY, halfDepth},
                    normal, sideColor);
        }
        return new Mesh(values);
    }

    static Mesh strawberryBody() {
        List<Float> values = new ArrayList<>();
        int segments = 9;
        float[][] rings = {
                {0.00f, 0.06f},
                {0.18f, 0.34f},
                {0.55f, 0.52f},
                {0.95f, 0.44f},
                {1.20f, 0.16f}
        };
        int[] colors = {0xD93450, 0xEF4B5F, 0xF06470, 0xC92D49};
        for (int ring = 0; ring < rings.length - 1; ring++) {
            for (int segment = 0; segment < segments; segment++) {
                float firstAngle = (float) (segment * Math.PI * 2 / segments);
                float secondAngle = (float) ((segment + 1) * Math.PI * 2 / segments);
                float[] lowerFirst = ringPoint(rings[ring], firstAngle);
                float[] lowerSecond = ringPoint(rings[ring], secondAngle);
                float[] upperFirst = ringPoint(rings[ring + 1], firstAngle);
                float[] upperSecond = ringPoint(rings[ring + 1], secondAngle);
                int color = colors[(ring + segment) % colors.length];
                addAutoNormalTriangle(values, lowerFirst, lowerSecond, upperSecond, color);
                addAutoNormalTriangle(values, lowerFirst, upperSecond, upperFirst, color);
            }
        }
        for (int segment = 0; segment < segments; segment++) {
            float firstAngle = (float) (segment * Math.PI * 2 / segments);
            float secondAngle = (float) ((segment + 1) * Math.PI * 2 / segments);
            addAutoNormalTriangle(values,
                    new float[]{0f, -0.05f, 0f},
                    ringPoint(rings[0], secondAngle),
                    ringPoint(rings[0], firstAngle),
                    0xC92D49);
            addAutoNormalTriangle(values,
                    ringPoint(rings[rings.length - 1], firstAngle),
                    ringPoint(rings[rings.length - 1], secondAngle),
                    new float[]{0f, 1.25f, 0f},
                    0xEF4B5F);
        }
        return new Mesh(values);
    }

    static Mesh strawberryLeaves() {
        List<Float> values = new ArrayList<>();
        int[] colors = {0x3E9B4F, 0x55B95F, 0x2F7D42};
        for (int index = 0; index < 6; index++) {
            float angle = (float) (index * Math.PI * 2 / 6);
            float leftAngle = angle - 0.28f;
            float rightAngle = angle + 0.28f;
            float[] center = {0f, 1.22f, 0f};
            float[] left = {
                    (float) Math.cos(leftAngle) * 0.20f,
                    1.28f,
                    (float) Math.sin(leftAngle) * 0.20f
            };
            float[] tip = {
                    (float) Math.cos(angle) * 0.62f,
                    1.36f + (index % 2) * 0.12f,
                    (float) Math.sin(angle) * 0.62f
            };
            float[] right = {
                    (float) Math.cos(rightAngle) * 0.20f,
                    1.28f,
                    (float) Math.sin(rightAngle) * 0.20f
            };
            int color = colors[index % colors.length];
            addAutoNormalTriangle(values, center, left, tip, color);
            addAutoNormalTriangle(values, center, tip, right, color);
        }
        return new Mesh(values);
    }

    static Mesh kiwiSlice() {
        List<Float> values = new ArrayList<>();
        int segments = 20;
        float halfDepth = 0.11f;
        int[] colors = {0xC7DB78, 0xD7E58E, 0xB7CF68, 0xE0E9A4};
        for (int index = 0; index < segments; index++) {
            float firstAngle = (float) (index * Math.PI * 2 / segments);
            float secondAngle = (float) ((index + 1) * Math.PI * 2 / segments);
            float[] frontFirst = kiwiPoint(firstAngle, halfDepth);
            float[] frontSecond = kiwiPoint(secondAngle, halfDepth);
            float[] backFirst = kiwiPoint(firstAngle, -halfDepth);
            float[] backSecond = kiwiPoint(secondAngle, -halfDepth);
            int color = colors[index % colors.length];
            addAutoNormalTriangle(values,
                    new float[]{0f, 0f, halfDepth}, frontFirst, frontSecond, color);
            addAutoNormalTriangle(values,
                    new float[]{0f, 0f, -halfDepth}, backSecond, backFirst, color);
            addAutoNormalTriangle(values, frontFirst, backFirst, backSecond, 0x8A6A3F);
            addAutoNormalTriangle(values, frontFirst, backSecond, frontSecond, 0x8A6A3F);
        }
        return new Mesh(values);
    }

    private static float[] kiwiPoint(float angle, float z) {
        float irregularity = 1f + (float) Math.sin(angle * 5f) * 0.035f;
        return new float[]{
                (float) Math.cos(angle) * 0.62f * irregularity,
                (float) Math.sin(angle) * 0.62f * irregularity,
                z
        };
    }

    static Mesh dragonFruitChunk() {
        List<Float> values = new ArrayList<>();
        float[][] points = {
                {-0.46f, -0.48f, -0.36f}, {0.50f, -0.42f, -0.40f},
                {0.44f, -0.50f, 0.43f}, {-0.52f, -0.44f, 0.38f},
                {-0.40f, 0.46f, -0.34f}, {0.42f, 0.52f, -0.38f},
                {0.50f, 0.44f, 0.36f}, {-0.44f, 0.50f, 0.46f}
        };
        addAutoNormalTriangle(values, points[3], points[2], points[6], 0xE82A9A);
        addAutoNormalTriangle(values, points[3], points[6], points[7], 0xD81B8C);
        addAutoNormalTriangle(values, points[1], points[0], points[4], 0xA80E68);
        addAutoNormalTriangle(values, points[1], points[4], points[5], 0xC41580);
        addAutoNormalTriangle(values, points[2], points[1], points[5], 0xF23DAA);
        addAutoNormalTriangle(values, points[2], points[5], points[6], 0xD81B8C);
        addAutoNormalTriangle(values, points[0], points[3], points[7], 0xC41580);
        addAutoNormalTriangle(values, points[0], points[7], points[4], 0xA80E68);
        addAutoNormalTriangle(values, points[7], points[6], points[5], 0xF065B7);
        addAutoNormalTriangle(values, points[7], points[5], points[4], 0xE82A9A);
        addAutoNormalTriangle(values, points[0], points[1], points[2], 0xA80E68);
        addAutoNormalTriangle(values, points[0], points[2], points[3], 0xC41580);
        return new Mesh(values);
    }

    static Mesh water() {
        List<Float> values = new ArrayList<>();
        int xSegments = 24;
        int zSegments = 16;
        int[] colors = {0x3A9FD5, 0x55B6E3, 0x2F8FC8, 0x72C7EC};
        for (int zIndex = 0; zIndex < zSegments; zIndex++) {
            for (int xIndex = 0; xIndex < xSegments; xIndex++) {
                float[] first = waterPoint(xIndex, zIndex, xSegments, zSegments);
                float[] second = waterPoint(xIndex + 1, zIndex, xSegments, zSegments);
                float[] third = waterPoint(xIndex + 1, zIndex + 1, xSegments, zSegments);
                float[] fourth = waterPoint(xIndex, zIndex + 1, xSegments, zSegments);
                int color = colors[(xIndex + zIndex) % colors.length];
                addAutoNormalTriangle(values, first, third, second, color);
                addAutoNormalTriangle(values, first, fourth, third, color);
            }
        }
        return new Mesh(values);
    }

    private static float[] waterPoint(int xIndex, int zIndex, int xSegments, int zSegments) {
        float x = -3.75f + 7.5f * xIndex / xSegments;
        float z = 8f * zIndex / zSegments;
        float y = 0.025f + (float) Math.sin(x * 2.4f + z * 1.7f) * 0.035f;
        return new float[]{x, y, z};
    }

    static Mesh tsunami() {
        return tsunami(false);
    }

    static Mesh tsunami(boolean green) {
        List<Float> values = new ArrayList<>();
        int xSegments = 24;
        int ySegments = 16;
        int[] colors = green
                ? new int[]{0x1D6B45, 0x2E9B62, 0x63D68B, 0x9BE7B1}
                : new int[]{0x176B9B, 0x218FC4, 0x2AA7D8, 0x65C6E8};
        for (int yIndex = 0; yIndex < ySegments; yIndex++) {
            for (int xIndex = 0; xIndex < xSegments; xIndex++) {
                float[] first = tsunamiPoint(xIndex, yIndex, xSegments, ySegments);
                float[] second = tsunamiPoint(xIndex + 1, yIndex, xSegments, ySegments);
                float[] third = tsunamiPoint(xIndex + 1, yIndex + 1, xSegments, ySegments);
                float[] fourth = tsunamiPoint(xIndex, yIndex + 1, xSegments, ySegments);
                int color = yIndex >= ySegments - 2
                        ? (green ? 0xC9F7D4 : 0xBFEFFF)
                        : colors[(xIndex + yIndex) % colors.length];
                addAutoNormalTriangle(values, first, second, third, color);
                addAutoNormalTriangle(values, first, third, fourth, color);
            }
        }
        return new Mesh(values);
    }

    private static float[] tsunamiPoint(int xIndex, int yIndex, int xSegments, int ySegments) {
        float x = -3.75f + 7.5f * xIndex / xSegments;
        float height = (float) yIndex / ySegments;
        float y;
        float z;
        if (height <= 0.75f) {
            y = height;
            z = 0.10f + 0.45f * (height / 0.75f);
        } else {
            float angle = (height - 0.75f) / 0.25f * (float) Math.PI * 0.85f;
            y = 0.75f + (float) Math.sin(angle) * 0.25f;
            z = 0.55f + (1f - (float) Math.cos(angle)) * 0.45f;
        }
        z += (float) Math.sin(x * 2.2f + height * 5.5f) * 0.045f * (0.35f + height);
        y += (float) Math.sin(x * 1.7f + height * 3f) * 0.015f * height;
        return new float[]{x, y, z};
    }

    static Mesh sphere(int segments, int rings, int rgb) {
        List<Float> values = new ArrayList<>();
        for (int ring = 0; ring < rings; ring++) {
            float firstPhi = (float) (ring * Math.PI / rings);
            float secondPhi = (float) ((ring + 1) * Math.PI / rings);
            for (int segment = 0; segment < segments; segment++) {
                float firstTheta = (float) (segment * Math.PI * 2 / segments);
                float secondTheta = (float) ((segment + 1) * Math.PI * 2 / segments);
                float[] first = spherePoint(firstPhi, firstTheta);
                float[] second = spherePoint(firstPhi, secondTheta);
                float[] third = spherePoint(secondPhi, secondTheta);
                float[] fourth = spherePoint(secondPhi, firstTheta);
                addAutoNormalTriangle(values, first, second, third, rgb);
                addAutoNormalTriangle(values, first, third, fourth, rgb);
            }
        }
        return new Mesh(values);
    }

    private static float[] spherePoint(float phi, float theta) {
        float sine = (float) Math.sin(phi);
        return new float[]{
                0.5f * sine * (float) Math.cos(theta),
                0.5f * (float) Math.cos(phi),
                0.5f * sine * (float) Math.sin(theta)
        };
    }

    static Mesh glass() {
        List<Float> values = new ArrayList<>();
        int segments = 20;
        for (int index = 0; index < segments; index++) {
            float firstAngle = (float) (index * Math.PI * 2 / segments);
            float secondAngle = (float) ((index + 1) * Math.PI * 2 / segments);
            float[] bottomFirst = cupPoint(0.27f, 0f, firstAngle);
            float[] bottomSecond = cupPoint(0.27f, 0f, secondAngle);
            float[] topFirst = cupPoint(0.35f, 0.85f, firstAngle);
            float[] topSecond = cupPoint(0.35f, 0.85f, secondAngle);
            float[] innerFirst = cupPoint(0.32f, 0.85f, firstAngle);
            float[] innerSecond = cupPoint(0.32f, 0.85f, secondAngle);
            addAutoNormalTriangle(values, bottomFirst, bottomSecond, topSecond, 0xD9F2FA);
            addAutoNormalTriangle(values, bottomFirst, topSecond, topFirst, 0xD9F2FA);
            addAutoNormalTriangle(values, topFirst, topSecond, innerSecond, 0xF4FBFF);
            addAutoNormalTriangle(values, topFirst, innerSecond, innerFirst, 0xF4FBFF);
            addAutoNormalTriangle(values,
                    new float[]{0f, 0f, 0f}, bottomSecond, bottomFirst, 0xB9E2EE);
        }
        return new Mesh(values);
    }

    private static float[] cupPoint(float radius, float y, float angle) {
        return new float[]{(float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius};
    }

    static Mesh cylinderY(int segments, float radius, float height, int rgb) {
        List<Float> values = new ArrayList<>();
        for (int index = 0; index < segments; index++) {
            float firstAngle = (float) (index * Math.PI * 2 / segments);
            float secondAngle = (float) ((index + 1) * Math.PI * 2 / segments);
            float[] bottomFirst = cupPoint(radius, 0f, firstAngle);
            float[] bottomSecond = cupPoint(radius, 0f, secondAngle);
            float[] topFirst = cupPoint(radius, height, firstAngle);
            float[] topSecond = cupPoint(radius, height, secondAngle);
            addAutoNormalTriangle(values, bottomFirst, bottomSecond, topSecond, rgb);
            addAutoNormalTriangle(values, bottomFirst, topSecond, topFirst, rgb);
            addAutoNormalTriangle(values,
                    new float[]{0f, height, 0f}, topSecond, topFirst, rgb);
            addAutoNormalTriangle(values,
                    new float[]{0f, 0f, 0f}, bottomFirst, bottomSecond, rgb);
        }
        return new Mesh(values);
    }

    static Mesh takeawayCup() {
        List<Float> values = new ArrayList<>();
        int segments = 20;
        for (int index = 0; index < segments; index++) {
            float firstAngle = (float) (index * Math.PI * 2 / segments);
            float secondAngle = (float) ((index + 1) * Math.PI * 2 / segments);
            float[] bottomFirst = cupPoint(0.27f, 0f, firstAngle);
            float[] bottomSecond = cupPoint(0.27f, 0f, secondAngle);
            float[] topFirst = cupPoint(0.35f, 0.82f, firstAngle);
            float[] topSecond = cupPoint(0.35f, 0.82f, secondAngle);
            addAutoNormalTriangle(values, bottomFirst, bottomSecond, topSecond, 0xFFF8EE);
            addAutoNormalTriangle(values, bottomFirst, topSecond, topFirst, 0xFFF8EE);
            addAutoNormalTriangle(values,
                    new float[]{0f, 0f, 0f}, bottomFirst, bottomSecond, 0xE8DCC8);
        }
        return new Mesh(values);
    }

    static Mesh disc(int segments, int rgb) {
        List<Float> values = new ArrayList<>();
        for (int index = 0; index < segments; index++) {
            float firstAngle = (float) (index * Math.PI * 2 / segments);
            float secondAngle = (float) ((index + 1) * Math.PI * 2 / segments);
            float[] first = {0.5f * (float) Math.cos(firstAngle),
                    0.5f * (float) Math.sin(firstAngle), 0f};
            float[] second = {0.5f * (float) Math.cos(secondAngle),
                    0.5f * (float) Math.sin(secondAngle), 0f};
            float[] center = {0f, 0f, 0f};
            addTriangle(values, center, first, second, new float[]{0f, 0f, 1f}, rgb);
            addTriangle(values, center, second, first, new float[]{0f, 0f, -1f}, rgb);
        }
        return new Mesh(values);
    }

    private static float[] ringPoint(float[] ring, float angle) {
        float irregularity = 1f + (float) Math.sin(angle * 3f + ring[0] * 5f) * 0.05f;
        return new float[]{
                (float) Math.cos(angle) * ring[1] * irregularity,
                ring[0],
                (float) Math.sin(angle) * ring[1] * irregularity
        };
    }

    private static void addBox(
            List<Float> values,
            float centerX,
            float centerY,
            float centerZ,
            float sizeX,
            float sizeY,
            float sizeZ,
            int rgb
    ) {
        float left = centerX - sizeX * 0.5f;
        float right = centerX + sizeX * 0.5f;
        float bottom = centerY - sizeY * 0.5f;
        float top = centerY + sizeY * 0.5f;
        float back = centerZ - sizeZ * 0.5f;
        float front = centerZ + sizeZ * 0.5f;
        addQuad(values,
                new float[]{left, bottom, front},
                new float[]{right, bottom, front},
                new float[]{right, top, front},
                new float[]{left, top, front},
                new float[]{0f, 0f, 1f}, rgb);
        addQuad(values,
                new float[]{right, bottom, back},
                new float[]{left, bottom, back},
                new float[]{left, top, back},
                new float[]{right, top, back},
                new float[]{0f, 0f, -1f}, rgb);
        addQuad(values,
                new float[]{right, bottom, front},
                new float[]{right, bottom, back},
                new float[]{right, top, back},
                new float[]{right, top, front},
                new float[]{1f, 0f, 0f}, rgb);
        addQuad(values,
                new float[]{left, bottom, back},
                new float[]{left, bottom, front},
                new float[]{left, top, front},
                new float[]{left, top, back},
                new float[]{-1f, 0f, 0f}, rgb);
        addQuad(values,
                new float[]{left, top, front},
                new float[]{right, top, front},
                new float[]{right, top, back},
                new float[]{left, top, back},
                new float[]{0f, 1f, 0f}, rgb);
        addQuad(values,
                new float[]{left, bottom, back},
                new float[]{right, bottom, back},
                new float[]{right, bottom, front},
                new float[]{left, bottom, front},
                new float[]{0f, -1f, 0f}, rgb);
    }

    private static void addQuad(
            List<Float> values,
            float[] first,
            float[] second,
            float[] third,
            float[] fourth,
            float[] normal,
            int rgb
    ) {
        addTriangle(values, first, second, third, normal, rgb);
        addTriangle(values, first, third, fourth, normal, rgb);
    }

    private static void addAutoNormalTriangle(
            List<Float> values,
            float[] first,
            float[] second,
            float[] third,
            int rgb
    ) {
        float firstX = second[0] - first[0];
        float firstY = second[1] - first[1];
        float firstZ = second[2] - first[2];
        float secondX = third[0] - first[0];
        float secondY = third[1] - first[1];
        float secondZ = third[2] - first[2];
        float normalX = firstY * secondZ - firstZ * secondY;
        float normalY = firstZ * secondX - firstX * secondZ;
        float normalZ = firstX * secondY - firstY * secondX;
        float length = (float) Math.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);
        if (length == 0f) {
            length = 1f;
        }
        addTriangle(values, first, second, third,
                new float[]{normalX / length, normalY / length, normalZ / length}, rgb);
    }

    private static void addTriangle(
            List<Float> values,
            float[] first,
            float[] second,
            float[] third,
            float[] normal,
            int rgb
    ) {
        addVertex(values, first, normal, rgb);
        addVertex(values, second, normal, rgb);
        addVertex(values, third, normal, rgb);
    }

    private static void addVertex(List<Float> values, float[] position, float[] normal, int rgb) {
        values.add(position[0]);
        values.add(position[1]);
        values.add(position[2]);
        values.add(normal[0]);
        values.add(normal[1]);
        values.add(normal[2]);
        values.add(((rgb >> 16) & 0xFF) / 255f);
        values.add(((rgb >> 8) & 0xFF) / 255f);
        values.add((rgb & 0xFF) / 255f);
        values.add(1f);
    }

    void draw(int positionHandle, int normalHandle, int colorHandle) {
        buffer.position(0);
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
        buffer.position(3);
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
        buffer.position(6);
        GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
        GLES20.glEnableVertexAttribArray(positionHandle);
        GLES20.glEnableVertexAttribArray(normalHandle);
        GLES20.glEnableVertexAttribArray(colorHandle);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount);
    }
}
