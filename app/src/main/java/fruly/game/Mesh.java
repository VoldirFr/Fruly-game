package fruly.game;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

final class Mesh {
    private static final int STRIDE_BYTES = 10 * 4;
    private static final float PI = (float) Math.PI;
    private static final float TWO_PI = (float) (Math.PI * 2d);
    private static final float[][] STRAWBERRY_PROFILE = {
            {0f, 0f}, {0.08f, 0.22f}, {0.28f, 0.43f}, {0.58f, 0.52f},
            {0.88f, 0.48f}, {1.12f, 0.34f}, {1.22f, 0.16f}, {1.25f, 0f}
    };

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

    static Mesh roundedBox(int rgb) {
        return roundedBox(16, 10, 0.38f, rgb);
    }

    static Mesh roundedBox(int segments, int rings, float exponent, int rgb) {
        List<Float> values = new ArrayList<>();
        addRoundedBox(values, 0f, 0f, 0f, 1f, 1f, 1f,
                exponent, rgb, segments, rings);
        return new Mesh(values);
    }

    // Dedicated freeze-dried passion fruit surface. Cube-face sampling gives
    // even detail density, including the sides and top, with shared edge positions.
    static Mesh passionFruitChunk() {
        List<Float> values = new ArrayList<>();
        int steps = 28;
        for (int face = 0; face < 6; face++) {
            for (int row = 0; row < steps; row++) {
                for (int col = 0; col < steps; col++) {
                    float u = -1f + 2f * col / steps;
                    float v = -1f + 2f * row / steps;
                    float d = 2f / steps;
                    float[][] q = {passionDirection(face,u,v), passionDirection(face,u+d,v),
                            passionDirection(face,u+d,v+d), passionDirection(face,u,v+d)};
                    for (int k : new int[]{0,1,2,0,2,3}) {
                        float[] p = passionPoint(q[k]);
                        float[] n = passionNormal(q[k]);
                        float grain = passionGrain(q[k]);
                        int rgb = mixColor(0xD78A20, 0xFFE6A0,
                                Math.max(0f, Math.min(1f, 0.58f + grain * 0.38f)));
                        addVertex(values,p,n,rgb);
                    }
                }
            }
        }
        return new Mesh(values);
    }

    private static float[] passionDirection(int face, float u, float v) {
        switch (face) {
            case 0: return new float[]{1f,u,v};
            case 1: return new float[]{-1f,v,u};
            case 2: return new float[]{v,1f,u};
            case 3: return new float[]{u,-1f,v};
            case 4: return new float[]{u,v,1f};
            default: return new float[]{v,u,-1f};
        }
    }

    private static float passionGrain(float[] q) {
        float[] n = normalize(q);
        return (float)(0.52 * Math.sin(31*n[0]+17*n[1])*Math.cos(29*n[2]-11*n[1])
                + 0.30 * Math.sin(49*n[1]+23*n[2])*Math.cos(41*n[0])
                + 0.18 * Math.sin(9*n[0]-7*n[2]+5*n[1]));
    }

    private static float[] passionPoint(float[] q) {
        double sum = Math.pow(Math.abs(q[0]), 5) + Math.pow(Math.abs(q[1]), 5)
                + Math.pow(Math.abs(q[2]), 5);
        float radius = (float)(0.5 / Math.pow(sum, 0.2));
        float grain = passionGrain(q);
        float factor = 0.98f + 0.035f * grain - 0.035f * Math.max(0f, -grain);
        return new float[]{q[0]*radius*factor,q[1]*radius*factor,q[2]*radius*factor};
    }

    private static float[] passionNormal(float[] q) {
        float[] n = normalize(q);
        float[] axis = Math.abs(n[1]) < 0.9f ? new float[]{0f,1f,0f} : new float[]{1f,0f,0f};
        float[] t = normalize(cross(axis,n));
        float[] b = cross(n,t);
        float e = 0.003f;
        float[] du = subtract(passionPoint(new float[]{n[0]+e*t[0],n[1]+e*t[1],n[2]+e*t[2]}),
                passionPoint(new float[]{n[0]-e*t[0],n[1]-e*t[1],n[2]-e*t[2]}));
        float[] dv = subtract(passionPoint(new float[]{n[0]+e*b[0],n[1]+e*b[1],n[2]+e*b[2]}),
                passionPoint(new float[]{n[0]-e*b[0],n[1]-e*b[1],n[2]-e*b[2]}));
        return normalize(cross(du,dv));
    }

    static Mesh capsuleY(int segments, int rings, int rgb) {
        List<Float> values = new ArrayList<>();
        int safeSegments = Math.max(12, segments);
        int capRings = Math.max(6, rings / 2);
        addCapsuleCap(values, safeSegments, capRings, false, rgb);
        addCapsuleCap(values, safeSegments, capRings, true, rgb);
        for (int segment = 0; segment < safeSegments; segment++) {
            float firstAngle = segment * TWO_PI / safeSegments;
            float secondAngle = (segment + 1) * TWO_PI / safeSegments;
            float[] bottomFirst = capsuleCapPoint(1f, firstAngle, false);
            float[] bottomSecond = capsuleCapPoint(1f, secondAngle, false);
            float[] topFirst = capsuleCapPoint(1f, firstAngle, true);
            float[] topSecond = capsuleCapPoint(1f, secondAngle, true);
            addSmoothQuad(values, bottomFirst, bottomSecond, topSecond, topFirst,
                    capsuleCapNormal(1f, firstAngle, false),
                    capsuleCapNormal(1f, secondAngle, false),
                    capsuleCapNormal(1f, secondAngle, true),
                    capsuleCapNormal(1f, firstAngle, true), rgb);
        }
        return new Mesh(values);
    }

    private static void addCapsuleCap(
            List<Float> values,
            int segments,
            int rings,
            boolean top,
            int rgb
    ) {
        float poleY = top ? 0.5f : -0.5f;
        float[] pole = {0f, poleY, 0f};
        float[] poleNormal = {0f, top ? 1f : -1f, 0f};
        for (int ring = 0; ring < rings; ring++) {
            float firstT = ring / (float) rings;
            float secondT = (ring + 1) / (float) rings;
            for (int segment = 0; segment < segments; segment++) {
                float firstAngle = segment * TWO_PI / segments;
                float secondAngle = (segment + 1) * TWO_PI / segments;
                if (ring == 0) {
                    float[] first = capsuleCapPoint(secondT, firstAngle, top);
                    float[] second = capsuleCapPoint(secondT, secondAngle, top);
                    addSmoothTriangle(values, pole, first, second,
                            poleNormal,
                            capsuleCapNormal(secondT, firstAngle, top),
                            capsuleCapNormal(secondT, secondAngle, top), rgb);
                    continue;
                }
                float[] first = capsuleCapPoint(firstT, firstAngle, top);
                float[] second = capsuleCapPoint(firstT, secondAngle, top);
                float[] third = capsuleCapPoint(secondT, secondAngle, top);
                float[] fourth = capsuleCapPoint(secondT, firstAngle, top);
                addSmoothQuad(values, first, second, third, fourth,
                        capsuleCapNormal(firstT, firstAngle, top),
                        capsuleCapNormal(firstT, secondAngle, top),
                        capsuleCapNormal(secondT, secondAngle, top),
                        capsuleCapNormal(secondT, firstAngle, top), rgb);
            }
        }
    }

    private static float[] capsuleCapPoint(float t, float angle, boolean top) {
        float phi = top
                ? PI * 0.5f - t * PI * 0.5f
                : -PI * 0.5f + t * PI * 0.5f;
        float radius = 0.5f * (float) Math.cos(phi);
        float centerY = top ? 0.25f : -0.25f;
        float y = centerY + 0.5f * (float) Math.sin(phi);
        return new float[]{(float) Math.cos(angle) * radius, y,
                (float) Math.sin(angle) * radius};
    }

    private static float[] capsuleCapNormal(float t, float angle, boolean top) {
        float[] point = capsuleCapPoint(t, angle, top);
        float centerY = top ? 0.25f : -0.25f;
        return normalize(new float[]{point[0], point[1] - centerY, point[2]});
    }

    static Mesh fork(int rgb, int detailRgb) {
        List<Float> values = new ArrayList<>();
        addRoundedBox(values, 0f, 0.68f, 0f, 0.16f, 1.36f, 0.14f,
                0.62f, rgb, 16, 12);
        addRoundedBox(values, 0f, 0.10f, 0f, 0.24f, 0.20f, 0.16f,
                0.48f, detailRgb, 16, 10);
        addRoundedBox(values, 0f, 1.34f, 0f, 0.30f, 0.20f, 0.16f,
                0.48f, detailRgb, 16, 10);
        addRoundedBox(values, 0f, 1.47f, 0f, 1.60f, 0.18f, 0.16f,
                0.42f, rgb, 24, 10);
        for (int index = 0; index < 4; index++) {
            float x = (index - 1.5f) * 0.42f;
            addRoundedBox(values, x, 1.98f, 0f, 0.11f, 0.86f, 0.12f,
                    0.60f, rgb, 12, 10);
            addRoundedBox(values, x, 2.43f, 0f, 0.09f, 0.08f, 0.10f,
                    0.50f, detailRgb, 12, 8);
        }
        return new Mesh(values);
    }

    static Mesh coin(int segments) {
        return coin(segments, false);
    }

    static Mesh coin(int segments, boolean green) {
        List<Float> values = new ArrayList<>();
        int frontColor = green ? 0x63D68B : 0xFFD95A;
        int backColor = green ? 0x2E9B62 : 0xE8A92F;
        int sideColor = green ? 0x1F7348 : 0xC98518;
        addRoundedDiscZ(values, segments, 0.34f, 0.07f, 0.025f, 0f,
                frontColor, backColor, sideColor);
        return new Mesh(values);
    }

    static Mesh strawberryBody() {
        List<Float> values = new ArrayList<>();
        int segments = 40;
        int rings = 24;
        for (int ring = 0; ring < rings; ring++) {
            float firstT = ring / (float) rings;
            float secondT = (ring + 1) / (float) rings;
            for (int segment = 0; segment < segments; segment++) {
                float firstAngle = segment * TWO_PI / segments;
                float secondAngle = (segment + 1) * TWO_PI / segments;
                float[] first = strawberryPoint(firstT, firstAngle);
                float[] second = strawberryPoint(firstT, secondAngle);
                float[] third = strawberryPoint(secondT, secondAngle);
                float[] fourth = strawberryPoint(secondT, firstAngle);
                addSmoothTriangle(values, first, second, third,
                        strawberryNormal(firstT, firstAngle),
                        strawberryNormal(firstT, secondAngle),
                        strawberryNormal(secondT, secondAngle),
                        strawberryColor(firstT, firstAngle),
                        strawberryColor(firstT, secondAngle),
                        strawberryColor(secondT, secondAngle));
                addSmoothTriangle(values, first, third, fourth,
                        strawberryNormal(firstT, firstAngle),
                        strawberryNormal(secondT, secondAngle),
                        strawberryNormal(secondT, firstAngle),
                        strawberryColor(firstT, firstAngle),
                        strawberryColor(secondT, secondAngle),
                        strawberryColor(secondT, firstAngle));
            }
        }
        return new Mesh(values);
    }

    static Mesh strawberryLeaves() {
        List<Float> values = new ArrayList<>();
        int[] colors = {0x3E9B4F, 0x55B95F, 0x2F7D42, 0x70C976};
        int lengthSegments = 8;
        int widthSegments = 4;
        for (int leaf = 0; leaf < 6; leaf++) {
            float angle = leaf * TWO_PI / 6f;
            int color = colors[leaf % colors.length];
            for (int lengthIndex = 0; lengthIndex < lengthSegments; lengthIndex++) {
                float firstT = lengthIndex / (float) lengthSegments;
                float secondT = (lengthIndex + 1) / (float) lengthSegments;
                for (int widthIndex = 0; widthIndex < widthSegments; widthIndex++) {
                    float firstSide = -1f + 2f * widthIndex / widthSegments;
                    float secondSide = -1f + 2f * (widthIndex + 1) / widthSegments;
                    float[] first = leafPoint(angle, firstT, firstSide);
                    float[] second = leafPoint(angle, secondT, firstSide);
                    float[] third = leafPoint(angle, secondT, secondSide);
                    float[] fourth = leafPoint(angle, firstT, secondSide);
                    float[] firstNormal = leafNormal(angle, firstT, firstSide);
                    float[] secondNormal = leafNormal(angle, secondT, firstSide);
                    float[] thirdNormal = leafNormal(angle, secondT, secondSide);
                    float[] fourthNormal = leafNormal(angle, firstT, secondSide);
                    addSmoothQuad(values, first, second, third, fourth,
                            firstNormal, secondNormal, thirdNormal, fourthNormal, color);
                    addSmoothQuad(values, first, fourth, third, second,
                            negate(firstNormal), negate(fourthNormal),
                            negate(thirdNormal), negate(secondNormal), scaleColor(color, 0.72f));
                }
            }
        }
        return new Mesh(values);
    }

    static Mesh kiwiSlice() {
        List<Float> values = new ArrayList<>();
        addRoundedDiscZ(values, 56, 0.62f, 0.11f, 0.045f, 0.025f,
                0xD7E58E, 0xB7CF68, 0x8A6A3F);
        return new Mesh(values);
    }

    static Mesh dragonFruitChunk() {
        return roundedBox(40, 24, 0.82f, 0xE82A9A);
    }

    static Mesh water() {
        List<Float> values = new ArrayList<>();
        final int xSegments = 36;
        final int zSegments = 24;
        int[] colors = {0x3A9FD5, 0x55B6E3, 0x2F8FC8, 0x72C7EC};
        addSmoothGrid(values, xSegments, zSegments, new GridPoint() {
            @Override
            public float[] get(int x, int y) {
                return waterPoint(x, y, xSegments, zSegments);
            }
        }, colors, 0, 0, true);
        return new Mesh(values);
    }

    private static float[] waterPoint(int xIndex, int zIndex, int xSegments, int zSegments) {
        float x = -3.75f + 7.5f * xIndex / xSegments;
        float z = 8f * zIndex / zSegments;
        float y = 0.025f + (float) Math.sin(x * 2.4f + z * 1.7f) * 0.035f;
        y += (float) Math.sin(x * 5.2f - z * 2.1f) * 0.012f;
        return new float[]{x, y, z};
    }

    static Mesh tsunami() {
        return tsunami(false);
    }

    static Mesh tsunami(boolean green) {
        List<Float> values = new ArrayList<>();
        final int xSegments = 44;
        final int ySegments = 28;
        int[] colors = green
                ? new int[]{0x1D6B45, 0x2E9B62, 0x63D68B, 0x9BE7B1}
                : new int[]{0x176B9B, 0x218FC4, 0x2AA7D8, 0x65C6E8};
        addSmoothGrid(values, xSegments, ySegments, new GridPoint() {
            @Override
            public float[] get(int x, int y) {
                return tsunamiPoint(x, y, xSegments, ySegments);
            }
        }, colors, green ? 0xC9F7D4 : 0xBFEFFF, 3, false);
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
            float angle = (height - 0.75f) / 0.25f * PI * 0.85f;
            y = 0.75f + (float) Math.sin(angle) * 0.25f;
            z = 0.55f + (1f - (float) Math.cos(angle)) * 0.45f;
        }
        z += (float) Math.sin(x * 2.2f + height * 5.5f) * 0.045f * (0.35f + height);
        y += (float) Math.sin(x * 1.7f + height * 3f) * 0.015f * height;
        return new float[]{x, y, z};
    }

    static Mesh sphere(int segments, int rings, int rgb) {
        List<Float> values = new ArrayList<>();
        int safeSegments = Math.max(12, segments);
        int safeRings = Math.max(8, rings);
        for (int ring = 0; ring < safeRings; ring++) {
            float firstPhi = ring * PI / safeRings;
            float secondPhi = (ring + 1) * PI / safeRings;
            for (int segment = 0; segment < safeSegments; segment++) {
                float firstTheta = segment * TWO_PI / safeSegments;
                float secondTheta = (segment + 1) * TWO_PI / safeSegments;
                float[] first = spherePoint(firstPhi, firstTheta);
                float[] second = spherePoint(firstPhi, secondTheta);
                float[] third = spherePoint(secondPhi, secondTheta);
                float[] fourth = spherePoint(secondPhi, firstTheta);
                addSmoothQuad(values, first, second, third, fourth,
                        normalize(first), normalize(second), normalize(third), normalize(fourth), rgb);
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
        int segments = 48;
        for (int index = 0; index < segments; index++) {
            float firstAngle = index * TWO_PI / segments;
            float secondAngle = (index + 1) * TWO_PI / segments;
            float[] bottomFirst = cupPoint(0.27f, 0f, firstAngle);
            float[] bottomSecond = cupPoint(0.27f, 0f, secondAngle);
            float[] topFirst = cupPoint(0.35f, 0.85f, firstAngle);
            float[] topSecond = cupPoint(0.35f, 0.85f, secondAngle);
            float[] innerTopFirst = cupPoint(0.32f, 0.85f, firstAngle);
            float[] innerTopSecond = cupPoint(0.32f, 0.85f, secondAngle);
            float[] innerBottomFirst = cupPoint(0.24f, 0.08f, firstAngle);
            float[] innerBottomSecond = cupPoint(0.24f, 0.08f, secondAngle);
            float[] outerBottomNormalFirst = cupNormal(0.27f, 0.35f, 0.85f, firstAngle, false);
            float[] outerBottomNormalSecond = cupNormal(0.27f, 0.35f, 0.85f, secondAngle, false);
            float[] outerTopNormalFirst = outerBottomNormalFirst;
            float[] outerTopNormalSecond = outerBottomNormalSecond;
            addSmoothQuad(values, bottomFirst, bottomSecond, topSecond, topFirst,
                    outerBottomNormalFirst, outerBottomNormalSecond,
                    outerTopNormalSecond, outerTopNormalFirst, 0xD9F2FA);
            addSmoothQuad(values, innerBottomFirst, innerTopFirst, innerTopSecond, innerBottomSecond,
                    cupNormal(0.24f, 0.32f, 0.77f, firstAngle, true),
                    cupNormal(0.24f, 0.32f, 0.77f, firstAngle, true),
                    cupNormal(0.24f, 0.32f, 0.77f, secondAngle, true),
                    cupNormal(0.24f, 0.32f, 0.77f, secondAngle, true), 0xC5E8F2);
            float[] rimNormal = {0f, 1f, 0f};
            addSmoothQuad(values, topFirst, topSecond, innerTopSecond, innerTopFirst,
                    rimNormal, rimNormal, rimNormal, rimNormal, 0xF4FBFF);
            addTriangle(values, new float[]{0f, 0f, 0f}, bottomSecond, bottomFirst,
                    new float[]{0f, -1f, 0f}, 0xB9E2EE);
        }
        return new Mesh(values);
    }

    private static float[] cupPoint(float radius, float y, float angle) {
        return new float[]{(float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius};
    }

    private static float[] cupNormal(
            float bottomRadius,
            float topRadius,
            float height,
            float angle,
            boolean inner
    ) {
        float radial = inner ? -height : height;
        float y = inner ? topRadius - bottomRadius : bottomRadius - topRadius;
        return normalize(new float[]{(float) Math.cos(angle) * radial, y,
                (float) Math.sin(angle) * radial});
    }

    static Mesh cylinderY(int segments, float radius, float height, int rgb) {
        float bevel = Math.min(radius * 0.16f, height * 0.16f);
        return roundedCylinderY(segments, radius, height, bevel, rgb);
    }

    static Mesh roundedCylinderY(
            int segments,
            float radius,
            float height,
            float bevel,
            int rgb
    ) {
        List<Float> values = new ArrayList<>();
        float safeHeight = Math.max(0.001f, height);
        float safeRadius = Math.max(0.001f, radius);
        float safeBevel = Math.max(0f,
                Math.min(bevel, Math.min(safeRadius * 0.45f, safeHeight * 0.45f)));
        List<float[]> profile = new ArrayList<>();
        int bevelSteps = 5;
        if (safeBevel <= 0.00001f) {
            profile.add(new float[]{0f, safeRadius});
            profile.add(new float[]{safeHeight, safeRadius});
        } else {
            float centerRadius = safeRadius - safeBevel;
            for (int step = 0; step <= bevelSteps; step++) {
                float angle = -PI * 0.5f + PI * 0.5f * step / bevelSteps;
                profile.add(new float[]{
                        safeBevel + (float) Math.sin(angle) * safeBevel,
                        centerRadius + (float) Math.cos(angle) * safeBevel
                });
            }
            profile.add(new float[]{safeHeight - safeBevel, safeRadius});
            for (int step = 1; step <= bevelSteps; step++) {
                float angle = PI * 0.5f * step / bevelSteps;
                profile.add(new float[]{
                        safeHeight - safeBevel + (float) Math.sin(angle) * safeBevel,
                        centerRadius + (float) Math.cos(angle) * safeBevel
                });
            }
        }
        addLatheY(values, segments, profile, rgb, true, true);
        return new Mesh(values);
    }

    static Mesh takeawayCup() {
        List<Float> values = new ArrayList<>();
        List<float[]> profile = new ArrayList<>();
        profile.add(new float[]{0f, 0.25f});
        profile.add(new float[]{0.035f, 0.27f});
        profile.add(new float[]{0.72f, 0.34f});
        profile.add(new float[]{0.82f, 0.35f});
        profile.add(new float[]{0.85f, 0.33f});
        addLatheY(values, 48, profile, 0xFFF8EE, true, true);
        return new Mesh(values);
    }

    /** Circular print wrapped to the tapered wall of takeawayCup. */
    static Mesh matchaLabel() {
        List<Float> vertices = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            float a = PI * (i / 32f - 0.5f);
            float b = PI * ((i + 1) / 32f - 0.5f);
            float middle = 0.5f * (a + b);
            float theta = 0.52f * (float) Math.sin(middle);
            addQuad(vertices, labelPoint(a, -1), labelPoint(b, -1),
                    labelPoint(b, 1), labelPoint(a, 1),
                    normalize(new float[]{(float) Math.sin(theta), -0.102f,
                            (float) Math.cos(theta)}), 0x2E9B62);
        }
        return new Mesh(vertices);
    }

    private static float[] labelPoint(float angle, int side) {
        float y = 0.43f + side * 0.16f * (float) Math.cos(angle);
        float radius = 0.272f + (y - 0.035f) * (0.34f - 0.27f) / (0.72f - 0.035f);
        return cupPoint(radius, y, PI * 0.5f - 0.52f * (float) Math.sin(angle));
    }

    static Mesh disc(int segments, int rgb) {
        List<Float> values = new ArrayList<>();
        int safeSegments = Math.max(16, segments);
        for (int index = 0; index < safeSegments; index++) {
            float firstAngle = index * TWO_PI / safeSegments;
            float secondAngle = (index + 1) * TWO_PI / safeSegments;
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

    private static void addRoundedBox(
            List<Float> values,
            float centerX,
            float centerY,
            float centerZ,
            float sizeX,
            float sizeY,
            float sizeZ,
            float exponent,
            int rgb,
            int segments,
            int rings
    ) {
        int safeSegments = Math.max(12, segments);
        int safeRings = Math.max(8, rings);
        float safeExponent = Math.max(0.18f, Math.min(1f, exponent));
        for (int ring = 0; ring < safeRings; ring++) {
            float firstV = -PI * 0.5f + PI * ring / safeRings;
            float secondV = -PI * 0.5f + PI * (ring + 1) / safeRings;
            for (int segment = 0; segment < safeSegments; segment++) {
                float firstU = segment * TWO_PI / safeSegments;
                float secondU = (segment + 1) * TWO_PI / safeSegments;
                float[] first = transformedSuperPoint(firstU, firstV, safeExponent,
                        centerX, centerY, centerZ, sizeX, sizeY, sizeZ);
                float[] second = transformedSuperPoint(secondU, firstV, safeExponent,
                        centerX, centerY, centerZ, sizeX, sizeY, sizeZ);
                float[] third = transformedSuperPoint(secondU, secondV, safeExponent,
                        centerX, centerY, centerZ, sizeX, sizeY, sizeZ);
                float[] fourth = transformedSuperPoint(firstU, secondV, safeExponent,
                        centerX, centerY, centerZ, sizeX, sizeY, sizeZ);
                addSmoothQuad(values, first, second, third, fourth,
                        transformedSuperNormal(firstU, firstV, safeExponent, sizeX, sizeY, sizeZ),
                        transformedSuperNormal(secondU, firstV, safeExponent, sizeX, sizeY, sizeZ),
                        transformedSuperNormal(secondU, secondV, safeExponent, sizeX, sizeY, sizeZ),
                        transformedSuperNormal(firstU, secondV, safeExponent, sizeX, sizeY, sizeZ), rgb);
            }
        }
    }

    private static float[] transformedSuperPoint(
            float u,
            float v,
            float exponent,
            float centerX,
            float centerY,
            float centerZ,
            float sizeX,
            float sizeY,
            float sizeZ
    ) {
        float[] point = superellipsoidPoint(u, v, exponent);
        return new float[]{centerX + point[0] * sizeX,
                centerY + point[1] * sizeY, centerZ + point[2] * sizeZ};
    }

    private static float[] transformedSuperNormal(
            float u,
            float v,
            float exponent,
            float sizeX,
            float sizeY,
            float sizeZ
    ) {
        float[] normal = superellipsoidNormal(u, v, exponent);
        return normalize(new float[]{normal[0] / Math.max(0.0001f, sizeX),
                normal[1] / Math.max(0.0001f, sizeY),
                normal[2] / Math.max(0.0001f, sizeZ)});
    }

    private static float[] superellipsoidPoint(float u, float v, float exponent) {
        float latitude = Math.max(-PI * 0.5f, Math.min(PI * 0.5f, v));
        float radial = signedPow((float) Math.cos(latitude), exponent);
        return new float[]{
                0.5f * radial * signedPow((float) Math.cos(u), exponent),
                0.5f * signedPow((float) Math.sin(latitude), exponent),
                0.5f * radial * signedPow((float) Math.sin(u), exponent)
        };
    }

    private static float[] superellipsoidNormal(float u, float v, float exponent) {
        if (v >= PI * 0.5f - 0.0001f) {
            return new float[]{0f, 1f, 0f};
        }
        if (v <= -PI * 0.5f + 0.0001f) {
            return new float[]{0f, -1f, 0f};
        }
        float epsilon = 0.01f;
        float previousV = Math.max(-PI * 0.5f, v - epsilon);
        float nextV = Math.min(PI * 0.5f, v + epsilon);
        float[] du = subtract(superellipsoidPoint(u + epsilon, v, exponent),
                superellipsoidPoint(u - epsilon, v, exponent));
        float[] dv = subtract(superellipsoidPoint(u, nextV, exponent),
                superellipsoidPoint(u, previousV, exponent));
        float[] normal = cross(dv, du);
        if (length(normal) < 0.00000001f) {
            normal = superellipsoidPoint(u, v, exponent);
        }
        return normalize(normal);
    }

    private static float signedPow(float value, float exponent) {
        float magnitude = (float) Math.pow(Math.abs(value), exponent);
        return value < 0f ? -magnitude : magnitude;
    }

    private static float[] strawberryPoint(float t, float angle) {
        float clampedT = CharacterAnimation.clamp01(t);
        float scaled = clampedT * (STRAWBERRY_PROFILE.length - 1);
        int index = Math.min(STRAWBERRY_PROFILE.length - 2, (int) Math.floor(scaled));
        float local = scaled - index;
        int previous = Math.max(0, index - 1);
        int next = Math.min(STRAWBERRY_PROFILE.length - 1, index + 2);
        float y = catmullRom(STRAWBERRY_PROFILE[previous][0], STRAWBERRY_PROFILE[index][0],
                STRAWBERRY_PROFILE[index + 1][0], STRAWBERRY_PROFILE[next][0], local);
        float radius = Math.max(0f, catmullRom(STRAWBERRY_PROFILE[previous][1],
                STRAWBERRY_PROFILE[index][1], STRAWBERRY_PROFILE[index + 1][1],
                STRAWBERRY_PROFILE[next][1], local));
        float irregularity = 1f + (float) Math.sin(angle * 5f + clampedT * 7f)
                * 0.018f * (float) Math.sin(clampedT * PI);
        return new float[]{(float) Math.cos(angle) * radius * irregularity, y,
                (float) Math.sin(angle) * radius * irregularity};
    }

    private static float catmullRom(float first, float second, float third, float fourth, float t) {
        float t2 = t * t;
        float t3 = t2 * t;
        return 0.5f * (2f * second
                + (-first + third) * t
                + (2f * first - 5f * second + 4f * third - fourth) * t2
                + (-first + 3f * second - 3f * third + fourth) * t3);
    }

    private static float[] strawberryNormal(float t, float angle) {
        float epsilon = 0.01f;
        float[] dt = subtract(strawberryPoint(Math.min(1f, t + epsilon), angle),
                strawberryPoint(Math.max(0f, t - epsilon), angle));
        float[] da = subtract(strawberryPoint(t, angle + epsilon),
                strawberryPoint(t, angle - epsilon));
        float[] normal = cross(dt, da);
        if (length(normal) < 0.00000001f) {
            return new float[]{0f, t < 0.5f ? -1f : 1f, 0f};
        }
        return normalize(normal);
    }

    private static int strawberryColor(float t, float angle) {
        float light = 0.88f + 0.12f * (float) Math.sin(t * PI)
                + 0.025f * (float) Math.sin(angle * 3f + t * 5f);
        return scaleColor(0xEF4B5F, light);
    }

    private static float[] leafPoint(float angle, float t, float side) {
        float clampedT = CharacterAnimation.clamp01(t);
        float radial = 0.04f + 0.60f * clampedT;
        float width = 0.19f * (float) Math.pow(
                Math.max(0f, Math.sin(clampedT * PI)), 0.75f);
        float across = side * width;
        float x = (float) Math.cos(angle) * radial - (float) Math.sin(angle) * across;
        float z = (float) Math.sin(angle) * radial + (float) Math.cos(angle) * across;
        float y = 1.22f + (float) Math.sin(clampedT * PI) * 0.12f
                + clampedT * 0.09f + (1f - side * side) * 0.025f;
        return new float[]{x, y, z};
    }

    private static float[] leafNormal(float angle, float t, float side) {
        float epsilon = 0.01f;
        float[] dt = subtract(leafPoint(angle, Math.min(1f, t + epsilon), side),
                leafPoint(angle, Math.max(0f, t - epsilon), side));
        float[] ds = subtract(leafPoint(angle, t, side + epsilon),
                leafPoint(angle, t, side - epsilon));
        float[] normal = cross(dt, ds);
        if (normal[1] < 0f) {
            normal = negate(normal);
        }
        return normalize(normal);
    }

    private static void addRoundedDiscZ(
            List<Float> values,
            int segments,
            float radius,
            float halfDepth,
            float bevel,
            float irregularity,
            int frontColor,
            int backColor,
            int sideColor
    ) {
        int safeSegments = Math.max(20, segments);
        float innerRadius = radius * 0.78f;
        for (int index = 0; index < safeSegments; index++) {
            float firstAngle = index * TWO_PI / safeSegments;
            float secondAngle = (index + 1) * TWO_PI / safeSegments;
            float[] frontCenter = {0f, 0f, halfDepth + bevel * 0.35f};
            float[] backCenter = {0f, 0f, -halfDepth - bevel * 0.35f};
            float[] frontInnerFirst = discPoint(firstAngle, innerRadius, halfDepth, irregularity);
            float[] frontInnerSecond = discPoint(secondAngle, innerRadius, halfDepth, irregularity);
            float[] frontOuterFirst = discPoint(firstAngle, radius, halfDepth - bevel, irregularity);
            float[] frontOuterSecond = discPoint(secondAngle, radius, halfDepth - bevel, irregularity);
            float[] backOuterFirst = discPoint(firstAngle, radius, -halfDepth + bevel, irregularity);
            float[] backOuterSecond = discPoint(secondAngle, radius, -halfDepth + bevel, irregularity);
            float[] backInnerFirst = discPoint(firstAngle, innerRadius, -halfDepth, irregularity);
            float[] backInnerSecond = discPoint(secondAngle, innerRadius, -halfDepth, irregularity);
            float[] frontNormal = {0f, 0f, 1f};
            float[] backNormal = {0f, 0f, -1f};
            float[] frontEdgeFirst = discNormal(firstAngle, 1f);
            float[] frontEdgeSecond = discNormal(secondAngle, 1f);
            float[] backEdgeFirst = discNormal(firstAngle, -1f);
            float[] backEdgeSecond = discNormal(secondAngle, -1f);
            float[] sideFirst = discNormal(firstAngle, 0f);
            float[] sideSecond = discNormal(secondAngle, 0f);
            addSmoothTriangle(values, frontCenter, frontInnerFirst, frontInnerSecond,
                    frontNormal, frontNormal, frontNormal, frontColor);
            addSmoothQuad(values, frontInnerFirst, frontInnerSecond,
                    frontOuterSecond, frontOuterFirst,
                    frontNormal, frontNormal, frontEdgeSecond, frontEdgeFirst, frontColor);
            addSmoothQuad(values, frontOuterFirst, frontOuterSecond,
                    backOuterSecond, backOuterFirst,
                    sideFirst, sideSecond, sideSecond, sideFirst, sideColor);
            addSmoothQuad(values, backOuterFirst, backOuterSecond,
                    backInnerSecond, backInnerFirst,
                    backEdgeFirst, backEdgeSecond, backNormal, backNormal, backColor);
            addSmoothTriangle(values, backCenter, backInnerSecond, backInnerFirst,
                    backNormal, backNormal, backNormal, backColor);
        }
    }

    private static float[] discPoint(float angle, float radius, float z, float irregularity) {
        float wobble = 1f + (float) Math.sin(angle * 5f) * irregularity;
        return new float[]{(float) Math.cos(angle) * radius * wobble,
                (float) Math.sin(angle) * radius * wobble, z};
    }

    private static float[] discNormal(float angle, float zDirection) {
        return normalize(new float[]{(float) Math.cos(angle) * 0.72f,
                (float) Math.sin(angle) * 0.72f, zDirection});
    }

    private static void addLatheY(
            List<Float> values,
            int segments,
            List<float[]> profile,
            int rgb,
            boolean bottomCap,
            boolean topCap
    ) {
        int safeSegments = Math.max(16, segments);
        for (int profileIndex = 0; profileIndex < profile.size() - 1; profileIndex++) {
            float[] firstProfile = profile.get(profileIndex);
            float[] secondProfile = profile.get(profileIndex + 1);
            float[] firstNormal = latheNormal(profile, profileIndex);
            float[] secondNormal = latheNormal(profile, profileIndex + 1);
            for (int segment = 0; segment < safeSegments; segment++) {
                float firstAngle = segment * TWO_PI / safeSegments;
                float secondAngle = (segment + 1) * TWO_PI / safeSegments;
                float[] first = cupPoint(firstProfile[1], firstProfile[0], firstAngle);
                float[] second = cupPoint(firstProfile[1], firstProfile[0], secondAngle);
                float[] third = cupPoint(secondProfile[1], secondProfile[0], secondAngle);
                float[] fourth = cupPoint(secondProfile[1], secondProfile[0], firstAngle);
                addSmoothQuad(values, first, second, third, fourth,
                        latheVertexNormal(firstNormal, firstAngle),
                        latheVertexNormal(firstNormal, secondAngle),
                        latheVertexNormal(secondNormal, secondAngle),
                        latheVertexNormal(secondNormal, firstAngle), rgb);
            }
        }
        if (bottomCap) {
            float[] firstProfile = profile.get(0);
            float[] normal = {0f, -1f, 0f};
            for (int segment = 0; segment < safeSegments; segment++) {
                float firstAngle = segment * TWO_PI / safeSegments;
                float secondAngle = (segment + 1) * TWO_PI / safeSegments;
                addTriangle(values, new float[]{0f, firstProfile[0], 0f},
                        cupPoint(firstProfile[1], firstProfile[0], secondAngle),
                        cupPoint(firstProfile[1], firstProfile[0], firstAngle), normal, rgb);
            }
        }
        if (topCap) {
            float[] lastProfile = profile.get(profile.size() - 1);
            float[] normal = {0f, 1f, 0f};
            for (int segment = 0; segment < safeSegments; segment++) {
                float firstAngle = segment * TWO_PI / safeSegments;
                float secondAngle = (segment + 1) * TWO_PI / safeSegments;
                addTriangle(values, new float[]{0f, lastProfile[0], 0f},
                        cupPoint(lastProfile[1], lastProfile[0], firstAngle),
                        cupPoint(lastProfile[1], lastProfile[0], secondAngle), normal, rgb);
            }
        }
    }

    private static float[] latheNormal(List<float[]> profile, int index) {
        int previous = Math.max(0, index - 1);
        int next = Math.min(profile.size() - 1, index + 1);
        float deltaY = profile.get(next)[0] - profile.get(previous)[0];
        float deltaRadius = profile.get(next)[1] - profile.get(previous)[1];
        return normalize(new float[]{deltaY, -deltaRadius, 0f});
    }

    private static float[] latheVertexNormal(float[] normal, float angle) {
        return new float[]{(float) Math.cos(angle) * normal[0], normal[1],
                (float) Math.sin(angle) * normal[0]};
    }

    private interface GridPoint {
        float[] get(int x, int y);
    }

    private static void addSmoothGrid(
            List<Float> values,
            int xSegments,
            int ySegments,
            GridPoint points,
            int[] colors,
            int crestColor,
            int crestRows,
            boolean water
    ) {
        for (int y = 0; y < ySegments; y++) {
            for (int x = 0; x < xSegments; x++) {
                float[] first = points.get(x, y);
                float[] second = points.get(x + 1, y);
                float[] third = points.get(x + 1, y + 1);
                float[] fourth = points.get(x, y + 1);
                float[] firstNormal = gridNormal(points, x, y, xSegments, ySegments, water);
                float[] secondNormal = gridNormal(points, x + 1, y, xSegments, ySegments, water);
                float[] thirdNormal = gridNormal(points, x + 1, y + 1, xSegments, ySegments, water);
                float[] fourthNormal = gridNormal(points, x, y + 1, xSegments, ySegments, water);
                int firstColor = gridColor(colors, crestColor, crestRows, ySegments, x, y);
                int secondColor = gridColor(colors, crestColor, crestRows, ySegments, x + 1, y);
                int thirdColor = gridColor(colors, crestColor, crestRows, ySegments, x + 1, y + 1);
                int fourthColor = gridColor(colors, crestColor, crestRows, ySegments, x, y + 1);
                addSmoothTriangle(values, first, second, third,
                        firstNormal, secondNormal, thirdNormal,
                        firstColor, secondColor, thirdColor);
                addSmoothTriangle(values, first, third, fourth,
                        firstNormal, thirdNormal, fourthNormal,
                        firstColor, thirdColor, fourthColor);
            }
        }
    }

    private static int gridColor(
            int[] colors,
            int crestColor,
            int crestRows,
            int ySegments,
            int x,
            int y
    ) {
        float palettePosition = (float) (Math.sin(x * 0.37f + y * 0.29f) * 0.5d + 0.5d)
                * (colors.length - 1);
        int firstIndex = Math.min(colors.length - 1, (int) Math.floor(palettePosition));
        int secondIndex = Math.min(colors.length - 1, firstIndex + 1);
        int color = mixColor(colors[firstIndex], colors[secondIndex],
                palettePosition - firstIndex);
        if (crestRows > 0 && y > ySegments - crestRows) {
            float crest = CharacterAnimation.smoothStep(
                    (y - (ySegments - crestRows)) / (float) crestRows);
            color = mixColor(color, crestColor, crest);
        }
        return color;
    }

    private static int mixColor(int first, int second, float amount) {
        float clamped = CharacterAnimation.clamp01(amount);
        int red = Math.round(lerpChannel((first >> 16) & 0xFF, (second >> 16) & 0xFF, clamped));
        int green = Math.round(lerpChannel((first >> 8) & 0xFF, (second >> 8) & 0xFF, clamped));
        int blue = Math.round(lerpChannel(first & 0xFF, second & 0xFF, clamped));
        return (red << 16) | (green << 8) | blue;
    }

    private static float lerpChannel(int first, int second, float amount) {
        return first + (second - first) * amount;
    }

    private static float[] gridNormal(
            GridPoint points,
            int x,
            int y,
            int xSegments,
            int ySegments,
            boolean water
    ) {
        int previousX = Math.max(0, x - 1);
        int nextX = Math.min(xSegments, x + 1);
        int previousY = Math.max(0, y - 1);
        int nextY = Math.min(ySegments, y + 1);
        float[] dx = subtract(points.get(nextX, y), points.get(previousX, y));
        float[] dy = subtract(points.get(x, nextY), points.get(x, previousY));
        float[] normal = cross(dx, dy);
        if ((water && normal[1] < 0f) || (!water && normal[2] < 0f)) {
            normal = negate(normal);
        }
        if (length(normal) < 0.00000001f) {
            return water ? new float[]{0f, 1f, 0f} : new float[]{0f, 0f, 1f};
        }
        return normalize(normal);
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

    private static void addSmoothQuad(
            List<Float> values,
            float[] first,
            float[] second,
            float[] third,
            float[] fourth,
            float[] firstNormal,
            float[] secondNormal,
            float[] thirdNormal,
            float[] fourthNormal,
            int rgb
    ) {
        addSmoothTriangle(values, first, second, third,
                firstNormal, secondNormal, thirdNormal, rgb);
        addSmoothTriangle(values, first, third, fourth,
                firstNormal, thirdNormal, fourthNormal, rgb);
    }

    private static void addSmoothTriangle(
            List<Float> values,
            float[] first,
            float[] second,
            float[] third,
            float[] firstNormal,
            float[] secondNormal,
            float[] thirdNormal,
            int rgb
    ) {
        addVertex(values, first, firstNormal, rgb);
        addVertex(values, second, secondNormal, rgb);
        addVertex(values, third, thirdNormal, rgb);
    }

    private static void addSmoothTriangle(
            List<Float> values,
            float[] first,
            float[] second,
            float[] third,
            float[] firstNormal,
            float[] secondNormal,
            float[] thirdNormal,
            int firstColor,
            int secondColor,
            int thirdColor
    ) {
        addVertex(values, first, firstNormal, firstColor);
        addVertex(values, second, secondNormal, secondColor);
        addVertex(values, third, thirdNormal, thirdColor);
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

    private static float[] subtract(float[] first, float[] second) {
        return new float[]{first[0] - second[0], first[1] - second[1], first[2] - second[2]};
    }

    private static float[] cross(float[] first, float[] second) {
        return new float[]{
                first[1] * second[2] - first[2] * second[1],
                first[2] * second[0] - first[0] * second[2],
                first[0] * second[1] - first[1] * second[0]
        };
    }

    private static float length(float[] value) {
        return (float) Math.sqrt(value[0] * value[0] + value[1] * value[1] + value[2] * value[2]);
    }

    private static float[] normalize(float[] value) {
        float length = length(value);
        if (length < 0.00000001f) {
            return new float[]{0f, 1f, 0f};
        }
        return new float[]{value[0] / length, value[1] / length, value[2] / length};
    }

    private static float[] negate(float[] value) {
        return new float[]{-value[0], -value[1], -value[2]};
    }

    private static int scaleColor(int rgb, float factor) {
        int red = Math.max(0, Math.min(255, Math.round(((rgb >> 16) & 0xFF) * factor)));
        int green = Math.max(0, Math.min(255, Math.round(((rgb >> 8) & 0xFF) * factor)));
        int blue = Math.max(0, Math.min(255, Math.round((rgb & 0xFF) * factor)));
        return (red << 16) | (green << 8) | blue;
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
