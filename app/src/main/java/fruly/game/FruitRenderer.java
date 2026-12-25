package fruly.game;

import android.opengl.GLES20;
import android.opengl.Matrix;
import java.util.ArrayList;
import java.util.List;

final class FruitRenderer {
    private final SkinCatalog.Id skin;
    private final FruitBody body;
    private final Mesh flesh, seed, accent, trim, sole, cuff, punch;
    private final Mesh ink = ball(0x261733), smile = ball(0x481330);
    private final Mesh white = ball(0xfff9df), light = ball(0xffffff);
    private final Mesh blush = ball(0xff7064), leaf = ball(0x7fde39);
    private final Mesh cord = Mesh.capsuleY(12, 8, 0x321c49);
    private final Mesh brow = Mesh.capsuleY(12, 8, 0x30122c);
    private final Mesh boot = Mesh.roundedBox(14,10,.63f,0x382550);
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
        int a, b;
        switch (skin) {
            case STRAWBERRY: a=0xe42245; b=0x22b574; break;
            case KIWI: a=0x128d89; b=0xff9940; break;
            case PASSION_FRUIT: a=0x7032d0; b=0xff5793; break;
            default: a=0x8e186d; b=0x27e2c1;
        }
        accent=ball(a);
        trim=ball(b);
        punch=Mesh.roundedBox(16,10,.68f,a);
        cuff=Mesh.roundedBox(14,10,.56f,b);
        sole=Mesh.roundedBox(14,10,.48f,0xffe6bc);
        seed=Mesh.sphere(12,8,skin==SkinCatalog.Id.STRAWBERRY ? 0xffde81 : 0x361431);
        scatter();
    }

    private void scatter() {
        if (skin == SkinCatalog.Id.KIWI) {
            for(int side=-1;side<=1;side+=2) for(int i=0;i<24;i++) {
                double t=i*Math.PI/12;
                float r=i%2==0?.66f:.56f;
                float x=r*(float)Math.sin(t), y=r*(float)Math.cos(t);
                if(side>0 && Math.abs(x)<.57f && y>-.52f && y<.6f) continue;
                float[] p=body.surface(x,y,side);
                pips.add(new float[]{p[0],p[1],p[2],-15*i});
            }
            return;
        }
        java.util.Random random=new java.util.Random(317);
        for(int i=0;i<95;i++) {
            double angle=i*2.399963;
            float y=2*(i+.5f)/95-1, r=(float)Math.sqrt(1-y*y);
            float[] p=body.surface((float)Math.sin(angle)*r,y,(float)Math.cos(angle)*r);
            if(p[2]>0 && Math.abs(p[0])<.41f && Math.abs(p[1]-1)<.39f) continue;
            if(skin==SkinCatalog.Id.PASSION_FRUIT && i%3==0) continue;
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
        GLES20.glUniform1f(material, 1f);
        drawLocalMesh(flesh,0,body.center,0,1,1,1,0);
        GLES20.glUniform1f(material, 2f);
        float s=skin==SkinCatalog.Id.DRAGON_FRUIT?.052f:.068f;
        for(float[] p:pips) drawLocalMesh(seed,p[0],p[1],p[2],s,s*1.52f,s,p[3]);
        costume();
        face();
        limbs();
        GLES20.glUniform1f(material, 0f);
    }

    private void costume() {
        float sway=CharacterAnimation.idleSway(phase)*5;
        switch(skin) {
            case STRAWBERRY:
                // A tousled calyx and a trailing green neckerchief.
                for (int i=0;i<7;i++) {
                    float t=(float)(i*Math.PI*2/7);
                    drawLocalMeshRotated(i%2==0?leaf:trim,.27f*(float)Math.sin(t),1.48f,
                            .27f*(float)Math.cos(t),.27f,.12f,.58f,18,i*360f/7,0);
                }
                drawLocalMesh(trim,.08f,1.58f,0,.15f,.34f,.15f,-26+sway);
                drawLocalMesh(leaf,.23f,1.65f,.03f,.37f,.16f,.19f,28+sway);
                drawLocalMesh(trim,0,.455f,0,.83f,.22f,.80f,4);
                drawLocalMesh(leaf,-.31f,.42f,-.41f,.59f,.16f,.13f,24+sway);
                break;
            case KIWI:
                // Padded orange headphones around a thin slice.
                for(int i=-5;i<=5;i++) {
                    float t=i*.30f;
                    drawLocalMesh(ink,.651f*(float)Math.sin(t),.91f+.651f*(float)Math.cos(t),
                            0,.10f,.26f,.19f,-17.19f*i);
                }
                for(int side=-1;side<=1;side+=2) {
                    drawLocalMesh(ink,.61f*side,.99f,0,.23f,.47f,.58f,0);
                    drawLocalMesh(trim,.68f*side,.99f,0,.21f,.4f,.55f,0);
                    drawLocalMesh(accent,.767f*side,.99f,0,.08f,.245f,.31f,0);
                }
                break;
            case PASSION_FRUIT:
                // A tied racing band above the eyebrows.
                drawLocalMesh(punch,0,1.342f,0,1.12f,.178f,.948f,3);
                drawLocalMesh(cuff,0,1.375f,0,1.124f,.043f,.95f,3);
                drawLocalMesh(accent,.49f,1.39f,-.33f,.28f,.25f,.31f,0);
                drawLocalMesh(accent,.65f,1.53f,-.4f,.49f,.165f,.17f,40+sway);
                drawLocalMesh(trim,.68f,1.36f,-.4f,.45f,.13f,.19f,-13-sway);
                break;
            case DRAGON_FRUIT:
                // Pointed two-tone fins visible from the chase camera.
                for(int i=-2;i<=2;i++) {
                    float angle=-27*i+sway*.5f;
                    float y=1.48f-.07f*i*i;
                    drawLocalMesh(accent,i*.243f,y,-.15f,.26f,.53f,.31f,angle);
                    drawLocalMesh(trim,i*.243f,y+.06f,-.09f,.18f,.43f,.27f,angle);
                }
                for(int side=-1;side<=1;side+=2) {
                    drawLocalMesh(trim,side*.44f,1.02f,-.37f,.20f,.52f,.18f,-side*44);
                    drawLocalMesh(accent,side*.32f,.80f,-.46f,.19f,.43f,.15f,-side*48);
                }
                break;
        }
    }

    private void face() {
        float z=body.depth, blink=CharacterAnimation.blink(phase);
        float y=skin==SkinCatalog.Id.PASSION_FRUIT?.966f:1.003f;
        float look=.032f*lookX+(running?0:CharacterAnimation.idleSway(phase)*.012f);
        boolean fierce=skin==SkinCatalog.Id.DRAGON_FRUIT;
        for(int side=-1;side<=1;side+=2) {
            float x=.166f*side;
            float tilt=side*(fierce?22:skin==SkinCatalog.Id.KIWI?-10:11);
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
            drawSegment(brow,x-.123f,by-tilt*.0019f,z+.046f,
                    x+.123f,by+tilt*.0019f,z+.046f,.041f);
            float cheekZ=skin==SkinCatalog.Id.PASSION_FRUIT||skin==SkinCatalog.Id.KIWI?z:z-.112f;
            drawLocalMesh(blush,side*.327f,y-.155f,cheekZ,.153f,.078f,.09f,side*10);
        }
        float my=y-.242f;
        float mz=z-(skin==SkinCatalog.Id.STRAWBERRY?.074f:.012f);
        drawLocalMesh(smile,0,my,mz,.292f,.177f,.109f,5);
        drawLocalMesh(white,0,my+.046f,mz+.038f,.245f,.068f,.046f,5);
        drawLocalMesh(blush,.024f,my-.052f,mz+.043f,.14f,.061f,.037f,6);
    }

    private void limbs() {
        for(int side=-1;side<=1;side+=2) {
            float swing=side*CharacterAnimation.swing(phase,0);
            float reach=airborne?.13f:running?.33f:.035f;
            float leg=.225f*side, footZ=swing*reach;
            float lift=airborne?.14f+side*.065f:running?.18f*Math.max(0,side*(float)Math.cos(phase)):0;
            float foot=.133f+lift;
            drawSegment(cord,leg*.8f,.48f,0,leg,.30f+lift*.68f,.08f+footZ*.58f,.093f);
            drawSegment(cord,leg,.30f+lift*.68f,.08f+footZ*.58f,leg,foot,footZ,.083f);
            drawLocalMesh(boot,leg,foot,footZ+.06f,.312f,.206f,.432f,0);
            drawLocalMesh(sole,leg,foot-.077f,footZ+.066f,.329f,.082f,.455f,0);
            drawLocalMesh(punch,leg,foot+.045f,footZ+.131f,.32f,.153f,.316f,0);
            drawLocalMesh(cuff,leg,foot+.103f,footZ-.02f,.27f,.081f,.264f,0);
            float x=body.width;
            float hand=side*(x+.138f);
            float elbow=side*(x+.107f);
            float hy=airborne?1.27f:running?.741f+.134f*Math.abs(swing):.60f+.035f*swing;
            float hz=.097f-swing*reach*1.32f;
            float ey=airborne?1f:.648f;
            drawSegment(cord,side*(x-.13f),.828f,0,elbow,ey,hz*.36f-.07f,.088f);
            drawSegment(cord,elbow,ey,hz*.36f-.07f,hand,hy,hz,.078f);
            drawLocalMesh(trim,hand,hy+.117f*(airborne?-1:1),hz-.06f,.265f,.135f,.26f,side*19);
            drawLocalMesh(punch,hand,hy,hz,.325f,.331f,.332f,side*14);
            drawLocalMesh(accent,hand-side*.097f,hy+.048f,hz+.123f,.176f,.191f,.18f,side*20);
            drawLocalMesh(white,hand+side*.077f,hy+.078f,hz+.145f,.071f,.031f,.033f,-side*26);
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
