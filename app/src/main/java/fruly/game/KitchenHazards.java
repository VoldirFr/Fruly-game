package fruly.game;

/** Track-side machinery and moving obstacles. Dimensions are in track units. */
final class KitchenHazards {
    private KitchenHazards() {}
    static final float STATION=3.38f;
    private static final int CREAM=0xFFF2C8, RED=0xDE364C, PINE=0x174E4A,
            STEEL=0xA9C6CE, GOLD=0xFFBC54, INK=0x302339;

    static Mesh toaster() {
        Mesh.Batch m=new Mesh.Batch();
        m.slab(0,-.15f,0,1.96f,.30f,1.66f,.16f,PINE);
        m.slab(0,.12f,0,1.67f,.24f,1.35f,.2f,INK);
        m.slab(0,.76f,0,1.81f,1.16f,1.49f,.23f,RED);
        m.slab(0,.33f,0,1.835f,.084f,1.51f,.23f,CREAM);
        m.slab(0,1.37f,0,1.77f,.15f,1.45f,.24f,STEEL);
        m.slab(0,1.47f,0,1.57f,.055f,.87f,.11f,CREAM);
        m.slab(0,1.504f,0,1.34f,.038f,.62f,.09f,INK);
        for(int s:new int[]{-1,1}) m.box(0,1.531f,s*.254f,1.16f,.027f,.036f,0xFF6131);
        m.box(-.43f,.87f,.75f,.093f,.71f,.04f,INK);
        m.slab(-.43f,.77f,.855f,.39f,.128f,.27f,.05f,PINE);
        m.oval(.26f,.9f,.755f,.54f,.54f,.16f,CREAM);
        m.oval(.26f,.9f,.826f,.39f,.39f,.14f,GOLD);
        m.box(.26f,1f,.899f,.047f,.155f,.03f,INK);
        return m.build();
    }

    static Mesh toast() {
        Mesh.Batch m=new Mesh.Batch();
        m.slab(0,.47f,0,1.01f,.94f,.38f,.06f,0x38170F);
        m.oval(0,.93f,0,1.08f,.62f,.38f,0x27150E);
        m.oval(-.33f,.92f,0,.42f,.44f,.38f,0x27150E);
        m.oval(.33f,.92f,0,.42f,.44f,.38f,0x27150E);
        for(int s:new int[]{-1,1}) {
            m.box(0,.495f,s*.19f,.86f,.83f,.022f,0x854020);
            m.oval(0,.9f,s*.17f,.91f,.479f,.10f,0x854020);
            for(int i=0;i<8;i++) {
                float x=.31f*(float)Math.sin(5.3*i);
                m.dome(x,.19f+.109f*i,s*.219f,.077f,.044f,.017f,0x241413);
            }
            m.slab(.04f,.59f,s*.219f,.42f,.31f,.066f,.024f,0x4B2114);
            m.box(.04f,.73f,s*.253f,.36f,.044f,.012f,0x211413);
        }
        return m.build();
    }

    // Pivot lies at the nozzle. Mirror the arm to reach either edge lane.
    static Mesh tap(float reach) {
        Mesh.Batch m=new Mesh.Batch();
        m.disc(reach,-.3f,0,.50f,.32f,PINE);
        m.disc(reach,.02f,0,.41f,.19f,GOLD);
        m.tube(STEEL,.195f,12,reach,.18f,0, reach,4.24f,0,reach-.06f,4.56f,0,
                reach-.21f,4.8f,0,reach-.49f,4.93f,0, .48f,4.93f,0,.22f,4.84f,0,
                .055f,4.67f,0,0,4.43f,0);
        m.disc(reach,1.72f,0,.24f,.46f,PINE);
        m.box(reach,2.13f,0,.88f,.14f,.22f,RED);
        m.disc(0,4.35f,0,.32f,.23f,PINE);
        m.disc(0,4.345f,0,.333f,.082f,GOLD);
        return m.build();
    }

    // Baked along Y, rotated onto the X axis at draw time.
    static Mesh pin(float width) {
        Mesh.Batch m=new Mesh.Batch();
        float half=width*.5f;
        m.disc(0,-half,0,.517f,width,0xE19348);
        for(int i=0;i<5;i++) {
            double a=2*Math.PI*i/5;
            float x=.508f*(float)Math.cos(a),z=.508f*(float)Math.sin(a);
            m.tube(i==0?PINE:i%2==0?0xBC642C:0xFFCD79,i==0?.052f:.023f,6,x,-half+.25f,z,x,half-.25f,z);
        }
        for(int s:new int[]{-1,1}) {
            m.disc(0,s*half-.032f,0,.52f,.064f,0xFFCE8D);
            m.disc(0,s*(half-.19f)-.061f,0,.527f,.122f,RED);
            m.disc(0,s*(half+.13f)-.13f,0,.15f,.26f,STEEL);
            m.oval(0,s*(half+.53f),0,.45f,.84f,.45f,PINE);
            m.disc(0,s*(half+.29f)-.052f,0,.213f,.104f,GOLD);
        }
        return m.build();
    }

    static Mesh target() {
        Mesh.Batch m=new Mesh.Batch();
        for(int s:new int[]{-1,1}) {
            m.floor(.547f*s,0,0,.087f,1.4f,RED);
            for(int j=0;j<3;j++) m.floor(.547f*s,.004f,j*.47f-.47f,.089f,.20f,CREAM);
            m.face(new float[]{0,.004f,-.5f},new float[]{.35f*s,.004f,-.18f},
                    new float[]{.35f*s,.004f,.03f},new float[]{0,.004f,-.29f},GOLD);
        }
        m.disc(0,0,.31f,.107f,.01f,CREAM);
        return m.build();
    }

    static Mesh badge(MatchaProduct.Kind kind) {
        if(kind==MatchaProduct.Kind.VEGAN) return Mesh.veganLabel();
        if(kind==MatchaProduct.Kind.NO_SUGAR) return Mesh.noSugarLabel();
        Mesh.Batch m=new Mesh.Batch();
        boolean snow=kind==MatchaProduct.Kind.FREEZE;
        m.oval(0,0,0,.98f,.98f,.27f,snow?0x1354AC:0x7128AA);
        m.oval(0,0,0,.86f,.86f,.31f,snow?0x14B9F1:0xCD65EB);
        for(int s:new int[]{-1,1}) {
            float z=s*.164f;
            if(snow) {
                for(int i=0;i<6;i++) {
                    double a=i*Math.PI/3;
                    float x=(float)Math.sin(a),y=(float)Math.cos(a);
                    m.tube(0xF5FFFF,.033f,6,0,0,z,x*.396f,y*.396f,z);
                    for(int t:new int[]{-1,1}) m.tube(0xE2FFFF,.023f,6,
                            .22f*x,.22f*y,z,.30f*x+.082f*t*y,.30f*y-.082f*t*x,z);
                }
            } else {
                for(int t:new int[]{-1,1}) for(int i=0;i<3;i++)
                    m.oval(t*(.35f-.052f*i),.12f-.115f*i,z,.59f-.11f*i,.14f,.10f,0xFFFAE3);
                m.oval(0,0,z,.38f,.46f,.19f,GOLD);
                m.tube(0xFFFFFF,.036f,7,-.093f,-.04f,z*1.6f,0,.09f,z*1.6f,.093f,-.04f,z*1.6f);
            }
        }
        return m.build();
    }

    static Mesh rack() {
        Mesh.Batch m=new Mesh.Batch();
        for(int s:new int[]{-1,1}) {
            m.box(2.56f*s,3.98f,0,.18f,8.52f,.28f,PINE);
            m.disc(2.56f*s,-.30f,0,.29f,.42f,GOLD);
        }
        m.slab(0,7.53f,0,5.46f,.72f,.38f,.12f,0xAC5A2A);
        m.box(0,7.52f,.21f,5.2f,.25f,.07f,INK);
        for(int i=-1;i<=1;i++) m.box(i*1.35f,7.56f,.265f,.65f,.4f,.12f,GOLD);
        return m.build();
    }

    static Mesh knife() {
        Mesh.Batch m=new Mesh.Batch();
        // Tip at local Y=0, broad steel spine, ground bevel and brass rivets.
        for(int s:new int[]{-1,1}) {
            float z=s*.087f;
            m.face(new float[]{-.08f,0,0},new float[]{.49f,.69f,z},
                    new float[]{.49f,2.95f,z},new float[]{-.33f,2.95f,z},0x9CC8DC);
            m.face(new float[]{-.08f,0,0},new float[]{-.33f,2.95f,z},
                    new float[]{-.54f,2.95f,0},new float[]{-.54f,.79f,0},0xF6FCFF);
            m.face(new float[]{-.34f,1.38f,z*1.04f},new float[]{.49f,1.91f,z*1.04f},
                    new float[]{.49f,2.19f,z*1.04f},new float[]{-.34f,1.66f,z*1.04f},0xDAF6FF);
        }
        m.box(.455f,1.826f,0,.07f,2.26f,.17f,STEEL);
        m.slab(0,2.96f,0,1.11f,.15f,.34f,.06f,GOLD);
        m.slab(0,3.53f,0,.43f,1.07f,.31f,.07f,RED);
        m.slab(0,4.06f,0,.49f,.12f,.34f,.07f,INK);
        for(int i=0;i<3;i++) m.oval(0,3.22f+.31f*i,.152f,.095f,.095f,.048f,CREAM);
        return m.build();
    }

    static Mesh mixer() {
        Mesh.Batch m=new Mesh.Batch();
        m.slab(0,3.98f,0,4.62f,1.34f,1.19f,.32f,RED);
        m.slab(0,3.39f,0,4.64f,.19f,1.22f,.33f,STEEL);
        m.slab(0,4.62f,0,4.41f,.16f,1.14f,.32f,CREAM);
        m.tube(PINE,.13f,9,-1.23f,4.7f,0,-1.06f,5.19f,0,1.06f,5.19f,0,1.23f,4.7f,0);
        for(int i=-1;i<=1;i++) {
            float x=i*1.35f;
            m.disc(x,2.69f,0,.096f,.68f,STEEL);
            m.disc(x,3.12f,0,.26f,.22f,INK);
            m.tube(CREAM,.082f,6,x-.32f,4.17f,.61f,x,3.84f,.61f,x+.32f,4.17f,.61f);
        }
        return m.build();
    }

    static Mesh whisk() {
        Mesh.Batch m=new Mesh.Batch();
        for(int i=0;i<4;i++) {
            float x=.54f*(float)Math.cos(i*Math.PI/4),z=.54f*(float)Math.sin(i*Math.PI/4);
            m.tube(i%2==0?STEEL:CREAM,.053f,6,0,2.82f,0,x,2.27f,z,x,1.55f,z,
                    .64f*x,1.28f,.64f*z,0,1.19f,0,-.64f*x,1.28f,-.64f*z,-x,1.55f,-z,-x,2.27f,-z,0,2.82f,0);
        }
        return m.build();
    }

    static Mesh plates() {
        Mesh.Batch m=new Mesh.Batch();
        for(int i=0;i<17;i++) {
            float y=i*.24f, x=.027f*(float)Math.sin(i*1.6f);
            m.disc(x,y,0,.445f,.14f,0xD4DBDE);
            m.disc(x,y+.135f,0,.555f,.062f,i%3==0?PINE:0x477ABC);
            m.disc(x,y+.195f,0,.564f,.045f,0xFFF9DE);
        }
        return m.build();
    }
}
