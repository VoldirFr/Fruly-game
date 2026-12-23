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

    static Mesh coin(int segments) {
        List<Float> values = new ArrayList<>();
        float radius = 0.34f;
        float halfDepth = 0.07f;
        int frontColor = 0xFFD95A;
        int backColor = 0xE8A92F;
        int sideColor = 0xC98518;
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

    private static float[] ringPoint(float[] ring, float angle) {
        return new float[]{
                (float) Math.cos(angle) * ring[1],
                ring[0],
                (float) Math.sin(angle) * ring[1]
        };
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
