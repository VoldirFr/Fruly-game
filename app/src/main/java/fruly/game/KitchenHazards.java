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
        m.slab(0,.47f,0,1.01f,.94f,.38f,.06f,0xB95522);
        m.oval(0,.93f,0,1.08f,.62f,.38f,0xC76425);
        m.oval(-.33f,.92f,0,.42f,.44f,.38f,0xC76425);
        m.oval(.33f,.92f,0,.42f,.44f,.38f,0xC76425);
        for(int s:new int[]{-1,1}) {
            m.box(0,.495f,s*.19f,.86f,.83f,.022f,0xFFCA73);
            m.oval(0,.9f,s*.17f,.91f,.479f,.10f,0xFFCA73);
            for(int i=0;i<8;i++) {
                float x=.31f*(float)Math.sin(5.3*i);
                m.dome(x,.19f+.109f*i,s*.219f,.077f,.044f,.017f,0xD08337);
            }
            m.slab(.04f,.59f,s*.219f,.42f,.31f,.066f,.024f,0xFFEA61);
            m.box(.04f,.73f,s*.253f,.36f,.044f,.012f,CREAM);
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
        for(int i=0;i<9;i++) {
            double a=2*Math.PI*i/9;
            float x=.508f*(float)Math.cos(a),z=.508f*(float)Math.sin(a);
            m.tube(i%2==0?0xBC642C:0xFFCD79,.023f,6,x,-half+.25f,z,x,half-.25f,z);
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
}
