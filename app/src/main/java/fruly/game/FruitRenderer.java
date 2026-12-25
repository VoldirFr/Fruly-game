package fruly.game;

import android.opengl.GLES20;
import android.opengl.Matrix;
import java.util.ArrayList;
import java.util.List;

final class FruitRenderer {
    private final SkinCatalog.Id skin;
    private final FruitBody body;
    private final Mesh flesh, seed, accent;
    private final Mesh ink = ball(0x261733), smile = ball(0x481330);
    private final Mesh white = ball(0xfff9df), light = ball(0xffffff);
    private final Mesh blush = ball(0xff7064);
    private final ArmMesh arm = new ArmMesh();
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
        int pipColor=skin==SkinCatalog.Id.FIG ? 0xffdb94 : skin==SkinCatalog.Id.STRAWBERRY ? 0xffde81
                : skin==SkinCatalog.Id.BANANA ? 0x955129 : 0x321727;
        seed=Mesh.sphere(10,6,pipColor);
        scatter();
    }

    private void scatter() {
        if (skin == SkinCatalog.Id.MANGO || skin == SkinCatalog.Id.PEACH
                || skin == SkinCatalog.Id.PINEAPPLE) return;
        if (skin == SkinCatalog.Id.FIG) {
            for(int i=0;i<96;i++) {
                double angle=i*2.399963;
                float r=.77f*(float)Math.sqrt((i+.5f)/96);
                float x=r*(float)Math.cos(angle), y=r*(float)Math.sin(angle);
                for(int side=-1;side<=1;side+=2) {
                    if(side>0 && Math.abs(x)<.57f && y>-.52f && y<.61f) continue;
                    float[] point=body.surface(x,y,side);
                    pips.add(new float[]{point[0],point[1],point[2],(float)Math.toDegrees(angle)-90});
                }
            }
            return;
        }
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
            if(skin==SkinCatalog.Id.STRAWBERRY && p[2]>-.018f) continue;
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
    private float jump, high, tuck, descent, stride;
    private boolean running;

    void draw(
            float[] rootMatrix,
            float runPhase,
            int modelHandle,
            int positionHandle,
            int normalHandle,
            int colorHandle
    ) {
        draw(rootMatrix, runPhase, 0f, 0f, 0f, 0f, 0f, false,
                modelHandle, positionHandle, normalHandle, colorHandle);
    }

    void draw(
            float[] rootMatrix,
            float runPhase,
            float lookX,
            float verticalVelocity,
            float height, float chargeFraction, float rollProgress,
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
        this.running = running;
        jump = CharacterAnimation.jumpPose(height);
        high = CharacterAnimation.highPose(chargeFraction);
        descent = CharacterAnimation.smoothStep((2f-verticalVelocity)/9f);
        tuck = CharacterAnimation.tuck(rollProgress);
        stride = (running ? 1f : 0f) * (1f-jump) * (1f-tuck);
        float bounce = running ? .058f*stride*CharacterAnimation.bounce(phase)
                : .022f*CharacterAnimation.idleSway(phase);
        float squash = 1f + (CharacterAnimation.squash(phase)-1f)*(running ? stride : .33f)
                + jump * (.035f + high*.09f - descent*.085f);
        Matrix.setIdentityM(animationLocal, 0);
        // Compress in world height and turn around the torso, never around the toes.
        float angle = CharacterAnimation.rollDegrees(rollProgress);
        float vertical = Math.abs((float)Math.cos(Math.toRadians(angle)));
        float pivot = .87f - .42f*tuck;
        Matrix.translateM(animationLocal,0,0,bounce+pivot-.13f*tuck*(1-vertical),0);
        Matrix.scaleM(animationLocal,0,1f-.06f*tuck,squash*(1f-.45f*tuck),1f-.17f*tuck);
        Matrix.rotateM(animationLocal,0,angle+jump*(descent*22f-11f),1,0,0);
        Matrix.rotateM(animationLocal,0,3f*stride*CharacterAnimation.swing(phase,0),0,0,1);
        Matrix.translateM(animationLocal,0,0,-.87f,0);
        Matrix.multiplyMM(animatedRoot, 0, rootMatrix, 0, animationLocal, 0);
        this.rootMatrix = animatedRoot;
        if (skin==SkinCatalog.Id.PASSION_FRUIT) {
            float y=.528f;
            for(int i=0;i<3;i++) {
                if(i>0) y+=.428f+gap(i);
                Matrix.setIdentityM(animationLocal,0);
                float sway=(1f-tuck)*CharacterAnimation.swing(phase,-.42f*i);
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
                skin==SkinCatalog.Id.FIG?.021f:skin==SkinCatalog.Id.BANANA?.031f:.043f;
        for(float[] p:pips) drawLocalMesh(seed,p[0],p[1],p[2],s,s*1.52f,s,p[3]);
        face(level);
    }

    private enum Mood {
        BRAVE, SHY, DELIGHTED, FOCUSED, SURPRISED, FIERCE, GENTLE, DREAMY, CURIOUS, MISCHIEVOUS
    }

    private Mood mood(int level) {
        switch(skin) {
            case STRAWBERRY: return Mood.BRAVE;
            case KIWI: return Mood.SHY;
            case MANGO: return Mood.DELIGHTED;
            case PASSION_FRUIT: return level==0 ? Mood.DELIGHTED : level==1 ? Mood.FOCUSED : Mood.SURPRISED;
            case DRAGON_FRUIT: return Mood.FIERCE;
            case BANANA: return Mood.GENTLE;
            case PEACH: return Mood.DREAMY;
            case FIG: return Mood.CURIOUS;
            default: return Mood.MISCHIEVOUS;
        }
    }

    private void face(int level) {
        Mood mood=mood(level);
        float z=body.depth, blink=CharacterAnimation.blink(phase+.85f*level);
        float y=body.center+(skin==SkinCatalog.Id.MANGO?.095f:.074f);
        float look=.032f*lookX+(running?0:CharacterAnimation.idleSway(phase)*.012f);
        boolean fierce=mood==Mood.FIERCE;
        boolean shy=mood==Mood.SHY;
        boolean happy=mood==Mood.DELIGHTED;
        boolean dreamy=mood==Mood.DREAMY;
        boolean gentle=mood==Mood.GENTLE;
        boolean curious=mood==Mood.CURIOUS;
        boolean cheeky=mood==Mood.MISCHIEVOUS;
        float gazeY=shy?-.037f:dreamy?.033f:happy?.018f:0;
        if(curious || cheeky) look+=.022f;
        if(dreamy) blink*=.83f;
        for(int side=-1;side<=1;side+=2) {
            float x=.166f*side;
            float tilt=side*(fierce?32:mood==Mood.FOCUSED?18:shy?-22:gentle||dreamy?-8:
                    happy||curious||mood==Mood.SURPRISED?-4:14);
            float lift=curious && side==1?.094f:cheeky && side<0?.065f:
                    happy||mood==Mood.SURPRISED?.061f:fierce?-.042f:0;
            float openness=blink*(fierce?.82f:curious && side<0?.78f:1f);
            if(cheeky && side==1) openness*=.19f+.81f*CharacterAnimation.smoothStep(
                    Math.abs(CharacterAnimation.idleSway(phase))/.28f);
            drawLocalMesh(ink,x,y,z-.016f,.326f,.388f*openness,.185f,tilt*.3f);
            drawLocalMesh(white,x,y-.006f,z+.003f,.295f,.344f*openness,.18f,tilt*.3f);
            float px=x-.021f*side+look;
            drawLocalMesh(ink,px,y+gazeY*openness,z+.077f,shy?.19f:.171f,.233f*openness,.112f,0);
            if(openness>.5f) {
                drawLocalMesh(light,px-.029f,y+(.053f+gazeY)*openness,z+.126f,.066f,.068f,.026f,0);
                drawLocalMesh(light,px+.038f,y+gazeY-.037f,z+.128f,.029f,.029f,.014f,0);
            }
            float by=y+.208f+lift;
            drawSegment(brow,x-.123f,by-tilt*.0019f,z+.008f,
                    x+.123f,by+tilt*.0019f,z+.008f,fierce?.052f:gentle||dreamy?.026f:.041f);
            float cheekZ=z-.01f;
            if(!fierce) drawLocalMesh(blush,side*.311f,y-.155f,cheekZ,
                    shy?.216f:.145f,shy?.114f:.073f,.09f,side*10);
        }
        float my=y-.242f;
        float mz=z-.012f;
        if(happy) {
            drawLocalMesh(smile,0,my-.029f,mz,.408f,.25f,.131f,0);
            drawLocalMesh(white,0,my+.034f,mz+.05f,.344f,.085f,.057f,0);
            drawLocalMesh(blush,0,my-.094f,mz+.046f,.224f,.093f,.055f,0);
            return;
        }
        if(shy || gentle || dreamy || cheeky) {
            float w=shy?.065f:cheeky?.155f:.116f;
            for(int i=-4;i<=4;i++) {
                float t=.25f*i;
                drawLocalMesh(smile,w*t,my+.045f*t*t+(cheeky?.043f*t:0),mz+.022f,
                        .054f,.037f,.043f,0);
            }
            return;
        }
        if(fierce || mood==Mood.FOCUSED) {
            drawLocalMesh(smile,0,my,mz,.324f,fierce?.154f:.064f,.112f,0);
            if(fierce) {
                drawLocalMesh(white,0,my,mz+.041f,.274f,.106f,.064f,0);
                drawLocalMesh(smile,0,my,mz+.073f,.242f,.015f,.012f,0);
            }
            return;
        }
        if(mood==Mood.SURPRISED || curious) {
            drawLocalMesh(smile,0,my,mz,.145f,.19f,.095f,0);
            return;
        }
        drawLocalMesh(smile,0,my,mz,.292f,.177f,.109f,5);
        drawLocalMesh(white,0,my+.046f,mz+.038f,.245f,.068f,.046f,5);
        drawLocalMesh(blush,.024f,my-.052f,mz+.043f,.14f,.061f,.037f,6);
    }

    private float gap(int level) {
        return CharacterAnimation.passionGap(phase,level,running)*stride
                + jump*(.045f+.045f*high)*(1f-descent*.6f);
    }

    private void limbs() {
        boolean stack=skin==SkinCatalog.Id.PASSION_FRUIT;
        float x=stack?.269f:skin==SkinCatalog.Id.MANGO?.65f:
                skin==SkinCatalog.Id.PINEAPPLE?.455f:body.width;
        float shoulder=stack ? .956f+gap(1) : .828f;
        for(int side=-1;side<=1;side+=2) {
            // Opposite arm and leg swing. The planted foot stays low on the return stroke.
            float swing=side*CharacterAnimation.swing(phase,0);
            float leg=(stack?.145f:.208f)*side;
            float footZ=swing*(running?.33f*stride:.035f)
                    + jump*side*(.275f-.16f*high)*(1f-.7f*descent)+.23f*tuck;
            float lift=.20f*stride*Math.max(0,side*(float)Math.cos(phase))
                    + jump*(.18f+.086f*side+.105f*high)*(1f-.65f*descent)+.39f*tuck;
            float foot=.125f+lift;
            float knee=.30f+lift*.68f;
            float kneeZ=.08f+footZ*.58f+.16f*jump+.18f*tuck;
            drawSegment(cord,leg*.8f,.48f,0,leg,knee,kneeZ,.093f);
            drawSegment(cord,leg,knee,kneeZ,leg,foot,footZ,.083f);
            drawLocalMesh(accent,leg,foot,footZ+.065f,stack?.217f:.265f,.215f,.344f,0);
            // Spread for balance, then reach overhead as the held jump gains height.
            float hand=side*(x+.138f+jump*(.19f-.29f*high+.08f*descent)-.13f*tuck);
            float elbow=side*(x+.107f+.10f*jump-.02f*tuck);
            float hy=.60f+stride*(.14f+.134f*Math.abs(swing))
                    +jump*(.49f+.54f*high-.37f*descent)+.24f*tuck;
            float hz=.097f-swing*stride*.44f+.19f*jump*descent+.22f*tuck;
            float ey=(stack?.85f:.648f)+jump*(.25f+.27f*high-.2f*descent)+.18f*tuck;
            Mesh armSurface = arm.pose(side*(x-.13f),shoulder,0, elbow,ey,hz*.36f-.07f, hand,hy,hz);
            GLES20.glUniformMatrix4fv(modelHandle,1,false,rootMatrix,0);
            armSurface.draw(positionHandle,normalHandle,colorHandle);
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
