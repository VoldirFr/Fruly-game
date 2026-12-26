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

    Mesh(float[] vertices) {
        buffer = ByteBuffer.allocateDirect(vertices.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        buffer.put(vertices).position(0);
        vertexCount = vertices.length / 10;
    }

    void updateVertices(float[] vertices) {
        if (vertices.length != buffer.capacity()) throw new IllegalArgumentException("Mesh size changed");
        buffer.position(0);
        buffer.put(vertices).position(0);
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

    // Bundled GLB only: float3 positions, float3 normals, then unsigned short indices.
    static Mesh fork(java.io.InputStream source) {
        try (java.io.DataInputStream in = new java.io.DataInputStream(source)) {
            if (in.readInt()!=0x676c5446 || Integer.reverseBytes(in.readInt())!=2)
                throw new java.io.IOException("Invalid fork GLB");
            in.readInt(); // file size
            int jsonSize=Integer.reverseBytes(in.readInt());
            if (in.readInt()!=0x4a534f4e || in.skipBytes(jsonSize)!=jsonSize)
                throw new java.io.IOException("Invalid fork header");
            int size=Integer.reverseBytes(in.readInt());
            final int points=3228, count=19356, stride=12;
            if (size!=points*stride*2+count*2 || in.readInt()!=0x42494e00)
                throw new java.io.IOException("Unexpected fork layout");
            byte[] bytes=new byte[size];
            in.readFully(bytes);
            ByteBuffer data=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            float[] values=new float[count*10];
            for(int i=0;i<count;i++) {
                int index=data.getShort(points*stride*2+i*2)&0xffff;
                int k=i*10;
                // Rotate both vectors by +90° about X: local -Z becomes world +Y.
                for (int j=0;j<2;j++) {
                    int offset=(index+j*points)*stride;
                    values[k++]=data.getFloat(offset);
                    values[k++]=-data.getFloat(offset+8);
                    values[k++]=data.getFloat(offset+4);
                }
                values[k++]=.85f;
                values[k++]=.89f;
                values[k++]=.93f;
                values[k]=1f;
            }
            return new Mesh(values);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot load fourchette.glb",e);
        }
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

    static Mesh noSugarLabel() {
        List<Float> v=new ArrayList<>();
        addRoundedDiscZ(v,48,.46f,.074f,.023f,0,0x93F7FE,0x93F7FE,0x116487);
        addRoundedDiscZ(v,48,.407f,.086f,.014f,0,0x145884,0x145884,0x133E62);
        // Three facets of a sugar cube and a raised coral slash on each face.
        for(int side:new int[]{1,-1}) {
            float[] n={0,0,side};
            float z=.095f*side, x=.208f*side;
            float[] a={0,.244f,z}, b={-x,.124f,z}, c={0,.005f,z}, d={x,.124f,z};
            float[] e={-x,-.122f,z}, f={0,-.24f,z}, g={x,-.122f,z};
            addQuad(v,a,b,c,d,n,0xFFFFFF);
            addQuad(v,b,e,f,c,n,0xBFE6FA);
            addQuad(v,c,f,g,d,n,0x7AC7EF);
            z=.106f*side;
            addQuad(v,new float[]{-.315f*side,-.242f,z},new float[]{-.242f*side,-.315f,z},
                    new float[]{.315f*side,.242f,z},new float[]{.242f*side,.315f,z},n,0xFF5862);
        }
        return new Mesh(v);
    }

    static Mesh veganLabel() {
        List<Float> v=new ArrayList<>();
        addRoundedDiscZ(v,48,.46f,.074f,.023f,0,0xFADA63,0xFADA63,0xC48B30);
        addRoundedDiscZ(v,48,.407f,.086f,.014f,0,0x12724C,0x12724C,0x194331);
        for(int side:new int[]{1,-1}) {
            float z=.095f*side;
            float[] n={0,0,side};
            // Ivory V with a lime leaf on its upper branch, on both faces.
            for(int arm:new int[]{-1,1}) {
                float x=arm*side;
                float[] a={-.046f*x,-.23f,z}, b={.046f*x,-.23f,z};
                float[] c={.25f*x,.174f,z}, d={.146f*x,.174f,z};
                if(arm>0) addQuad(v,a,b,c,d,n,0xFFF9D1);
                else addQuad(v,b,a,d,c,n,0xFFF9D1);
            }
            float[] mid={.02f*side,.246f,.125f*side};
            for(int i=0;i<12;i++){
                double a=i*TWO_PI/12, b=(i+1)*TWO_PI/12;
                float[] l={side*(.019f+.121f*(float)Math.cos(a)-.036f*(float)Math.sin(a)),
                        .247f+.062f*(float)Math.cos(a)+.056f*(float)Math.sin(a),z};
                float[] r={side*(.019f+.121f*(float)Math.cos(b)-.036f*(float)Math.sin(b)),
                        .247f+.062f*(float)Math.cos(b)+.056f*(float)Math.sin(b),z};
                addTriangle(v,mid,l,r,n,i<6?0xD6FA6C:0x90D73E);
            }
        }
        return new Mesh(v);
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

    static Mesh floodTile() {
        List<Float> values = new ArrayList<>();
        addSmoothGrid(values, 16, 12, (x,z) -> new float[]{
                -3.75f+7.5f*x/16f, 0f, 8f*z/12f},
                new int[]{0x18AABA,0x4FD6D8,0x1B9DC8,0x87F2E0},0,0,true);
        return new Mesh(values);
    }

    static Mesh water() {
        List<Float> values = new ArrayList<>();
        final int xSegments = 36;
        final int zSegments = 24;
        int[] colors = {0x18AABA, 0x4FD6D8, 0x1B9DC8, 0x87F2E0};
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
                : new int[]{0x064273, 0x0878A9, 0x13B2C4, 0x55E0D5};
        addSmoothGrid(values, xSegments, ySegments, new GridPoint() {
            @Override
            public float[] get(int x, int y) {
                return tsunamiPoint(x, y, xSegments, ySegments);
            }
        }, colors, green ? 0xC9F7D4 : 0xEBFFFD, 3, false);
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

    // One baked mesh per variant, including the loose crumbs at table level.
    static Mesh crouton(int seed) {
        List<Float> v=new ArrayList<>();
        java.util.Random rng=new java.util.Random(seed);
        final int n=16;
        for(int face=0;face<6;face++) {
            int axis=face/2, sign=face%2==0?1:-1;
            float[][][] grid=new float[n+1][n+1][3];
            int[][] colors=new int[n+1][n+1];
            for(int i=0;i<=n;i++) for(int j=0;j<=n;j++) {
                float[] a=grid[i][j];
                a[axis]=sign;
                a[(axis+1)%3]=sign*(2f*i/n-1f);
                a[(axis+2)%3]=2f*j/n-1f;
                int edge=Math.min(Math.min(i,n-i),Math.min(j,n-j));
                // Identical edge coordinates keep all six sides watertight.
                float x=a[0],y=a[1],z=a[2];
                float noise=(float)(.018*Math.sin(seed+6*x+8*y)+.014*Math.cos(8*z-4*y+2*x));
                float bevel=.5f/(float)Math.pow(Math.pow(x,8)+Math.pow(y,8)+Math.pow(z,8),.125);
                a[0]=x*bevel*(.96f+.035f*y+noise)+.024f*y;
                a[1]=y*bevel+(y+1)*noise*.48f;
                a[2]=z*bevel*(.96f+noise);
                boolean cut=axis==2 && edge>0;
                boolean pore=cut && edge>1 && rng.nextFloat()<.088f;
                if(edge>0) a[axis]+=sign*(pore?-.055f:(rng.nextFloat()-.5f)*.018f);
                int tone=pore?0xA65A21:cut?(edge==1?0xF5AD4A:0xFFE2A0):
                        axis==1 && sign>0?0xEE922F:0xC56724;
                colors[i][j]=scaleColor(tone,.92f+.15f*rng.nextFloat());
            }
            for(int i=0;i<n;i++) for(int j=0;j<n;j++) {
                float[] a=grid[i][j],b=grid[i+1][j],c=grid[i+1][j+1],d=grid[i][j+1];
                float[] normal=normalize(cross(subtract(c,a),subtract(d,b)));
                int ca=colors[i][j],cb=colors[i+1][j],cc=colors[i+1][j+1],cd=colors[i][j+1];
                addSmoothTriangle(v,a,b,c,normal,normal,normal,ca,cb,cc);
                addSmoothTriangle(v,a,c,d,normal,normal,normal,ca,cc,cd);
            }
        }
        for(int i=0;i<11;i++) {
            float x=rng.nextFloat()*1.14f-.57f, z=.51f+rng.nextFloat()*.32f;
            float r=.035f+rng.nextFloat()*.065f;
            addRoundedBox(v,x,-.5f+.36f*r,z,r,.72f*r,.85f*r,.63f,
                    i%3==0?0xB96524:0xFFCA68,12,8);
        }
        return new Mesh(v);
    }

    static Mesh shaker(boolean pepper) {
        List<Float> values=new ArrayList<>();
        int ceramic=pepper ? 0x6C4234 : 0xFFF4D9;
        cupBand(values,ceramic,ShakerShape.profile(pepper));
        cupBand(values,pepper?0xF5C265:0x398763,.13f,.50f,.17f,.504f,.20f,.5f);
        cupBand(values,0xF3CC81,.95f,.399f,.99f,.426f);
        return new Mesh(values);
    }

    // Bake the pail and fruit into one mesh. No per-frame geometry allocation.
    private static void place(List<Float> dst, Mesh part, float x,float y,float z,
                              float sx,float sy,float sz) {
        FloatBuffer b=part.buffer;
        for(int i=0;i<part.vertexCount*10;i+=10) {
            dst.add(x+b.get(i)*sx); dst.add(y+b.get(i+1)*sy); dst.add(z+b.get(i+2)*sz);
            float nx=b.get(i+3)/sx, ny=b.get(i+4)/sy, nz=b.get(i+5)/sz;
            float mag=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
            dst.add(nx/mag); dst.add(ny/mag); dst.add(nz/mag);
            for(int j=6;j<10;j++) dst.add(b.get(i+j));
        }
    }

    static Mesh smallFruit(int color) {
        List<Float> v=new ArrayList<>();
        place(v,sphere(12,8,color),0,-.015f,0,.43f,.40f,.40f);
        place(v,sphere(12,8,0x71412E),0,.19f,0,.042f,.13f,.042f);
        place(v,sphere(12,8,0x51AA45),.085f,.205f,0,.20f,.086f,.11f);
        return new Mesh(v);
    }

    static final class Batch {
        private final List<Float> parts=new ArrayList<>();
        void box(float x,float y,float z,float w,float h,float d,int color) {
            float l=x-w/2,r=x+w/2,f=z+d/2,b=z-d/2,t=y+h/2,u=y-h/2;
            float[] a={l,u,f},e={r,u,f},c={r,t,f},g={l,t,f};
            float[] i={l,u,b},j={r,u,b},k={r,t,b},n={l,t,b};
            face(a,e,c,g,color); face(j,i,n,k,color);
            face(e,j,k,c,color); face(i,a,g,n,color);
            face(g,c,k,n,color); face(i,j,e,a,color);
        }
        void oval(float x,float y,float z,float w,float h,float d,int color) {
            place(parts,sphere(12,8,color),x,y,z,w,h,d);
        }
        void disc(float x,float y,float z,float r,float h,int color) {
            place(parts,roundedCylinderY(20,r,h,0f,color),x,y,z,1,1,1);
        }
        // Low-poly helpers for scenery. Build the final buffer once, without
        // allocating an intermediate direct buffer for each individual tile.
        void face(float[] a,float[] b,float[] c,float[] d,int color) {
            addQuad(parts,a,b,c,d,normalize(cross(subtract(b,a),subtract(c,a))),color);
        }
        void floor(float x,float y,float z,float w,float d,int color) {
            float l=x-w/2,r=x+w/2,f=z+d/2,b=z-d/2;
            face(new float[]{l,y,f},new float[]{r,y,f},new float[]{r,y,b},new float[]{l,y,b},color);
        }
        // Extrude a bevelled rectangle with a constant corner radius in world units.
        void slab(float x,float y,float z,float w,float h,float d,float bevel,int color) {
            float a=w/2,b=d/2,r=Math.min(bevel,Math.min(a,b));
            float[] xx={-a+r,a-r,a,a,a-r,-a+r,-a,-a};
            float[] zz={-b,-b,-b+r,b-r,b,b,b-r,-b+r};
            float[] up={0,1,0},down={0,-1,0},top={x,y+h/2,z},bottom={x,y-h/2,z};
            for(int i=0;i<8;i++){
                int j=(i+1)%8;
                float[] p={x+xx[i],top[1],z+zz[i]}, q={x+xx[j],top[1],z+zz[j]};
                float[] u={p[0],bottom[1],p[2]},v={q[0],bottom[1],q[2]};
                face(p,q,v,u,color);
                addTriangle(parts,top,q,p,up,color);
                addTriangle(parts,bottom,u,v,down,color);
            }
        }
        // Sweep a closed section along a polyline. Shared rings avoid gaps
        // between the segments of pipes, handles and arch ribs.
        void tube(int color,float radius,int sides,float... xyz) {
            float[][] prev=null;
            float[] axis=null;
            for(int i=0;i<xyz.length;i+=3) {
                int a=Math.max(0,i-3),b=Math.min(xyz.length-3,i+3);
                float[] t=normalize(new float[]{xyz[b]-xyz[a],xyz[b+1]-xyz[a+1],xyz[b+2]-xyz[a+2]});
                if(axis==null) axis=Math.abs(t[2])<.95f ? new float[]{0,0,1}:new float[]{1,0,0};
                float[] across=normalize(cross(t,axis));
                axis=normalize(cross(across,t));
                float[][] ring=new float[sides][3];
                for(int j=0;j<sides;j++) {
                    double angle=TWO_PI*j/sides;
                    for(int k=0;k<3;k++) ring[j][k]=xyz[i+k]+radius*(float)
                            (axis[k]*Math.cos(angle)+across[k]*Math.sin(angle));
                }
                if(prev!=null) for(int j=0;j<sides;j++) {
                    int k=(j+1)%sides;
                    face(prev[j],prev[k],ring[k],ring[j],color);
                }
                prev=ring;
            }
        }
        void dome(float x,float y,float z,float w,float h,float d,int color) {
            // Small, faceted foliage and distant fruit.
            for(int i=0;i<8;i++) {
                double a=i*Math.PI/4,b=(i+1)*Math.PI/4;
                float dx=w*.5f*(float)Math.cos(a),dz=d*.5f*(float)Math.sin(a);
                float ex=w*.5f*(float)Math.cos(b),ez=d*.5f*(float)Math.sin(b);
                float[] p={x+dx,y,z+dz},q={x+ex,y,z+ez};
                for(int side=-1;side<=1;side+=2) {
                    float[] u={x+dx*.66f,y+side*h*.38f,z+dz*.66f};
                    float[] v={x+ex*.66f,y+side*h*.38f,z+ez*.66f};
                    float[] tip={x,y+side*h*.5f,z};
                    if(side>0) face(p,u,v,q,color); else face(p,q,v,u,color);
                    addTriangle(parts,u,v,tip,normalize(cross(subtract(side>0?u:v,side>0?v:u),subtract(tip,u))),
                            side>0?scaleColor(color,1.08f):color);
                }
            }
        }
        Mesh build() { return new Mesh(parts); }
    }

    static Mesh fruitBucket() { return fruitBucket(true); }

    static Mesh fruitBucket(boolean raisedHandle) {
        List<Float> v=new ArrayList<>();
        cupBand(v,0xFFFAF1,0,.32f,.015f,.345f,.055f,.35f,.655f,.402f);
        cupBand(v,0xE2DAD6,.638f,.402f,.66f,.421f);
        cupBand(v,0xFFFEFA,.65f,.43f,.665f,.444f,.744f,.444f,.76f,.428f);
        cupBand(v,0xF5EFE9,.757f,.425f,.788f,.428f,.797f,.412f);
        cupBand(v,0xFFFFFF,.794f,.409f,.812f,.422f,.824f,.404f);
        // Flat injection-moulded handle, swept between the two hinge pins.
        Mesh pin=sphere(12,8,0xE9E1DE);
        for(int side=-1;side<=1;side+=2)
            place(v,pin,side*.415f,.64f,0,.089f,.095f,.095f);
        if (!raisedHandle) {
            place(v,roundedCylinderY(32,.406f,.019f,0f,0xFFFDF6),0,.805f,0,1,1,1);
            return new Mesh(v);
        }
        for(int i=0;i<40;i++) {
            float a=PI*i/40,b=PI*(i+1)/40;
            for(int edge=0;edge<4;edge++) {
                int next=(edge+1)%4;
                float[] a0=handlePoint(a,edge), a1=handlePoint(a,next);
                float[] b0=handlePoint(b,edge), b1=handlePoint(b,next);
                float[] na=handleNormal(a,edge), nb=handleNormal(b,edge);
                addSmoothQuad(v,a0,a1,b1,b0,na,na,nb,nb,edge==2?0xE4DCD7:0xFFFDF9);
            }
        }
        return new Mesh(v);
    }

    private static float[] handlePoint(float angle,int corner) {
        float r=corner<2?.454f:.424f;
        return new float[]{r*(float)Math.cos(angle),.64f+(r+.038f)*(float)Math.sin(angle),
                corner==0 || corner==3 ? -.032f : .032f};
    }

    private static float[] handleNormal(float angle,int edge) {
        if(edge==1 || edge==3) return new float[]{0,0,edge==1?1:-1};
        int side=edge==0?1:-1;
        return new float[]{side*(float)Math.cos(angle),side*(float)Math.sin(angle),0};
    }

    static Mesh takeawayCup() {
        List<Float> values = new ArrayList<>();
        List<float[]> profile = new ArrayList<>();
        profile.add(new float[]{0f, 0.25f});
        profile.add(new float[]{0.035f, 0.27f});
        profile.add(new float[]{0.72f, 0.34f});
        profile.add(new float[]{0.82f, 0.35f});
        profile.add(new float[]{0.85f, 0.33f});
        // The printed disc is part of the wall, not a second surface.
        final int segments = 96;
        final int paper = 0xFFF8EE;
        addLatheY(values, segments, profile.subList(0,2), paper, true, false);
        addLatheY(values, segments, profile.subList(2,5), paper, false, true);
        float[] slope = { .685f, -.07f, 0f };
        float[] normal = normalize(slope);
        for (int i=0; i<segments; i++) {
            float a = i*TWO_PI/segments, b = (i+1)*TWO_PI/segments;
            float[] na = latheVertexNormal(normal,a), nb = latheVertexNormal(normal,b);
            float[][] left = cupStripe(i, a), right = cupStripe(i+1, b);
            for (int band=0; band<3; band++) {
                if (left[band][1] == left[band+1][1] && right[band][1] == right[band+1][1]) continue;
                int color = band == 1 ? 0x2E9B62 : paper;
                if (left[band][1] != left[band+1][1])
                    addSmoothTriangle(values,left[band],left[band+1],right[band+1],na,na,nb,color);
                if (right[band][1] != right[band+1][1])
                    addSmoothTriangle(values,left[band],right[band+1],right[band],na,nb,nb,color);
            }
        }
        // A single model for the track and laboratory. Heights and radii share
        // the same local coordinates as the tapered paper cup.
        cupBand(values,0x195942, .012f,.261f, .021f,.267f, .043f,.273f);
        cupBand(values,0xBBE36A, .695f,.339f, .706f,.347f, .748f,.352f);
        cupBand(values,0x154F40, .737f,.350f, .754f,.376f, .793f,.376f, .808f,.354f);
        cupBand(values,0x248562, .802f,.350f, .853f,.332f, .872f,.314f, .877f,.295f);
        cupBand(values,0x164F38, .877f,.254f, .884f,.238f);
        cupBand(values,0xC4E78B, .884f,.225f, .887f,.214f);
        return new Mesh(values);
    }

    private static void cupBand(List<Float> values, int color, float... pairs) {
        List<float[]> profile = new ArrayList<>();
        for(int i=0;i<pairs.length;i+=2) profile.add(new float[]{pairs[i],pairs[i+1]});
        addLatheY(values,48,profile,color,true,true);
    }

    private static float[][] cupStripe(int segment, float angle) {
        float u = (segment-24)/8f;
        float half = .16f*(float)Math.sqrt(Math.max(0f,1f-u*u));
        float low = .43f-half, high = .43f+half;
        return new float[][] {
            cupPoint(.27f,.035f,angle),
            cupPoint(.27f+(low-.035f)*.07f/.685f,low,angle),
            cupPoint(.27f+(high-.035f)*.07f/.685f,high,angle),
            cupPoint(.34f,.72f,angle)
        };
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
