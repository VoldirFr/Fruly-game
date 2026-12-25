package fruly.game;

import android.opengl.GLES20;
import android.opengl.Matrix;
import java.util.ArrayList;
import java.util.List;

final class FruitRenderer {
    private final SkinCatalog.Id skin;
    private final FruitBody body;
    private final Mesh flesh, seed, accent, trim;
    private final Mesh ink = ball(0x261733), smile = ball(0x481330);
    private final Mesh white = ball(0xfff9df), light = ball(0xffffff);
    private final Mesh blush = ball(0xff7064), leaf = ball(0x7fde39);
    private final Mesh cord = Mesh.capsuleY(12, 8, 0x321c49);
    private final Mesh brow = Mesh.capsuleY(12, 8, 0x30122c);
    private final List<float[]> pips = new ArrayList<>();
    private final int material;

    private static Mesh ball(int color) {
        return Mesh.sphere(16, 10, color);
    }

    FruitRenderer(SkinCatalog.Id id, int material) {
        this.material = material;
        skin = id == null ? SkinCatalog.Id.STRAWBERRY : id;
        body = new FruitBody(skin);
        flesh = body.build();
        accent=ball(body.dark);
        trim=ball(0x349644);
        int pipColor=skin==SkinCatalog.Id.STRAWBERRY ? 0xffde81
                : skin==SkinCatalog.Id.BANANA ? 0x955129 : 0x321727;
        seed=Mesh.sphere(10,6,pipColor);
        scatter();
    }

    private void scatter() {
        if (skin == SkinCatalog.Id.MANGO) return;
        if (skin == SkinCatalog.Id.BANANA) {
            for(int i=0;i<3;i++) for(int j=-1;j<=1;j++) {
                double t=i*2*Math.PI/3+j*.26;
                float r=j==0?.30f:.205f;
                float[] p=body.surface(r*(float)Math.cos(t),r*(float)Math.sin(t),-1);
                pips.add(new float[]{p[0],p[1],p[2],(float)Math.toDegrees(t)-90});
            }
            return;
        }
        if (skin == SkinCatalog.Id.KIWI) {
            for(int side=-1;side<=1;side+=2) for(int i=0;i<36;i++) {
                double t=i*Math.PI/18;
                float r=i%2==0?.636f:.55f;
                float x=r*(float)Math.sin(t), y=r*(float)Math.cos(t);
                if(side>0 && Math.abs(x)<.57f && y>-.52f && y<.6f) continue;
                float[] p=body.surface(x,y,side);
                pips.add(new float[]{p[0],p[1],p[2],-10*i});
            }
            return;
        }
        java.util.Random random=new java.util.Random(317);
        for(int i=0;i<95;i++) {
            double angle=i*2.399963;
            float y=2*(i+.5f)/95-1, r=(float)Math.sqrt(1-y*y);
            float[] p=body.surface((float)Math.sin(angle)*r,y,(float)Math.cos(angle)*r);
            if(p[2]>0 && Math.abs(p[0])<.41f && Math.abs(p[1]-1)<.39f) continue;
            if(skin==SkinCatalog.Id.PASSION_FRUIT && i%6!=0) continue;
            pips.add(new float[]{p[0],p[1],p[2],random.nextFloat()*80-40});
        }
    }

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
        if (skin==SkinCatalog.Id.PASSION_FRUIT) {
            float y=.528f;
            for(int i=0;i<3;i++) {
                if(i>0) y+=.428f+CharacterAnimation.passionGap(phase,i,running && !airborne);
                Matrix.setIdentityM(animationLocal,0);
                float sway=CharacterAnimation.swing(phase,-.42f*i);
                Matrix.translateM(animationLocal,0,(i-1)*.025f*sway,y,0);
                Matrix.rotateM(animationLocal,0,(i-1)*4*sway,0,0,1);
                Matrix.scaleM(animationLocal,0,.465f,.385f,.465f);
                Matrix.translateM(animationLocal,0,0,-body.center,0);
                Matrix.multiplyMM(cubeRoot,0,animatedRoot,0,animationLocal,0);
                this.rootMatrix=cubeRoot;
                drawFruit(i);
            }
            this.rootMatrix=animatedRoot;
        } else {
            drawFruit(0);
        }
        limbs();
        GLES20.glUniform1f(material, 0f);
    }

    private final float[] cubeRoot=new float[16];

    private void drawFruit(int level) {
        GLES20.glUniform1f(material, 1f);
        drawLocalMesh(flesh,0,body.center,0,1,1,1,0);
        GLES20.glUniform1f(material, 2f);
        float s=skin==SkinCatalog.Id.STRAWBERRY?.068f:
                skin==SkinCatalog.Id.PASSION_FRUIT?.083f:
                skin==SkinCatalog.Id.BANANA?.031f:.043f;
        for(float[] p:pips) drawLocalMesh(seed,p[0],p[1],p[2],s,s*1.52f,s,p[3]);
        if(skin==SkinCatalog.Id.STRAWBERRY) {
            for(int i=0;i<7;i++) {
                float t=(float)(i*Math.PI*2/7);
                drawLocalMeshRotated(i%2==0?leaf:trim,.27f*(float)Math.sin(t),1.48f,
                        .27f*(float)Math.cos(t),.27f,.12f,.58f,18,i*360f/7,0);
            }
        }
        face(level);
    }

    private void face(int level) {
        float z=body.depth, blink=CharacterAnimation.blink(phase+.85f*level);
        float y=body.center+(skin==SkinCatalog.Id.MANGO?.095f:.074f);
        float look=.032f*lookX+(running?0:CharacterAnimation.idleSway(phase)*.012f);
        boolean fierce=skin==SkinCatalog.Id.DRAGON_FRUIT || level==1;
        for(int side=-1;side<=1;side+=2) {
            float x=.166f*side;
            float tilt=side*(fierce?22:skin==SkinCatalog.Id.KIWI || level==2 || skin==SkinCatalog.Id.BANANA?-12:11);
            float lift=side==1 && skin==SkinCatalog.Id.STRAWBERRY?.055f:0;
            drawLocalMesh(ink,x,y,z-.016f,.326f,.388f*blink,.185f,tilt*.3f);
            drawLocalMesh(white,x,y-.006f,z+.003f,.295f,.344f*blink,.18f,tilt*.3f);
            float px=x-.021f*side+look;
            drawLocalMesh(ink,px,y,z+.077f,.171f,.233f*blink,.112f,0);
            if(blink>.5f) {
                drawLocalMesh(light,px-.029f,y+.053f*blink,z+.126f,.066f,.068f,.026f,0);
                drawLocalMesh(light,px+.038f,y-.037f,z+.128f,.029f,.029f,.014f,0);
            }
            float by=y+.208f+lift;
            drawSegment(brow,x-.123f,by-tilt*.0019f,z+.008f,
                    x+.123f,by+tilt*.0019f,z+.008f,.041f);
            float cheekZ=skin==SkinCatalog.Id.STRAWBERRY?z-.112f:z-.01f;
            drawLocalMesh(blush,side*.327f,y-.155f,cheekZ,.153f,.078f,.09f,side*10);
        }
        float my=y-.242f;
        float mz=z-(skin==SkinCatalog.Id.STRAWBERRY?.074f:.012f);
        if(level==2) {
            drawLocalMesh(smile,0,my,mz,.145f,.19f,.095f,0);
            return;
        }
        drawLocalMesh(smile,0,my,mz,.292f,.177f,.109f,5);
        drawLocalMesh(white,0,my+.046f,mz+.038f,.245f,.068f,.046f,5);
        drawLocalMesh(blush,.024f,my-.052f,mz+.043f,.14f,.061f,.037f,6);
    }

    private void limbs() {
        for(int side=-1;side<=1;side+=2) {
            float swing=side*CharacterAnimation.swing(phase,0);
            float reach=airborne?.13f:running?.33f:.035f;
            boolean stack=skin==SkinCatalog.Id.PASSION_FRUIT;
            float leg=(stack?.145f:.208f)*side, footZ=swing*reach;
            float lift=airborne?.14f+side*.065f:running?.18f*Math.max(0,side*(float)Math.cos(phase)):0;
            float foot=.133f+lift;
            drawSegment(cord,leg*.8f,.48f,0,leg,.30f+lift*.68f,.08f+footZ*.58f,.093f);
            drawSegment(cord,leg,.30f+lift*.68f,.08f+footZ*.58f,leg,foot,footZ,.083f);
            drawLocalMesh(accent,leg,foot,footZ+.065f,stack?.217f:.265f,.215f,.344f,0);
            float x=stack?.269f:skin==SkinCatalog.Id.MANGO?.65f:body.width;
            float hand=side*(x+.138f);
            float elbow=side*(x+.107f);
            float hy=airborne?1.27f:running?.741f+.134f*Math.abs(swing):.60f+.035f*swing;
            float hz=.097f-swing*reach*1.32f;
            float ey=airborne?1f:stack?.85f:.648f;
            float shoulder=stack ? .956f+CharacterAnimation.passionGap(phase,1,running && !airborne) : .828f;
            drawSegment(cord,side*(x-.13f),shoulder,0,elbow,ey,hz*.36f-.07f,.088f);
            drawSegment(cord,elbow,ey,hz*.36f-.07f,hand,hy,hz,.078f);
            drawLocalMesh(accent,hand,hy,hz,.24f,.255f,.244f,side*14);
            drawLocalMesh(accent,hand-side*.079f,hy+.038f,hz+.081f,.115f,.135f,.127f,side*20);
        }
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
