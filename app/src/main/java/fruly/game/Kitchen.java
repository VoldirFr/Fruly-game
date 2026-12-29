package fruly.game;

/** Static counter props. Each station is baked once into a single draw call.
 * Local Y=0 is the worktop; the X axis runs across it. */
final class Kitchen {
    private Kitchen() {}
    static final float SINK_Z=-14.6f, STOVE_Z=-14.6f, STACK_Z=-9.2f;
    static final float SINK_HALF=1.86f;
    private static final int STEEL=0xB9D2D7, SHADOW=0x456577, CHROME=0xF4FCF9;
    private static final int HOB=0x182439, GLOW=0xFF6042;

    static Mesh sink() {
        Mesh.Batch m=new Mesh.Batch();
        // Recessed basins, shared divider, rolled rim and two drains.
        for(int side:new int[]{-1,1}) {
            float z=side*.87f;
            m.box(0,-.116f,z,1.76f,.04f,1.54f,SHADOW);
            m.box(0,-.09f,z,1.54f,.018f,1.32f,0x829FA9);
            m.disc(.19f,-.076f,z,.18f,.014f,STEEL);
            m.disc(.19f,-.06f,z,.105f,.014f,0x274251);
            m.box(.09f,.008f,side*1.78f,2.4f,.12f,.18f,STEEL);
            m.box(side*.86f,-.034f,0,.14f,.22f,3.54f,STEEL);
            m.box(side*.83f,.08f,0,.047f,.018f,3.55f,CHROME);
        }
        m.box(-1.01f,.009f,0,.21f,.106f,3.74f,STEEL);
        m.box(1.09f,.009f,0,.34f,.106f,3.74f,STEEL);
        m.box(0,-.014f,0,1.7f,.18f,.18f,STEEL);
        // Arching swan-neck tap with a short downward spout.
        m.disc(.96f,.06f,0,.16f,.12f,SHADOW);
        float[] tap=new float[19*3];
        tap[0]=.96f; tap[1]=.17f;
        for(int i=0;i<=16;i++) {
            double a=Math.PI*i/16;
            tap[3*i+3]=.57f+.39f*(float)Math.cos(a);
            tap[3*i+4]=.72f+.39f*(float)Math.sin(a);
        }
        tap[54]=.18f; tap[55]=.61f;
        m.tube(CHROME,.078f,12,tap);
        m.disc(.18f,.55f,0,.092f,.18f,SHADOW);
        m.disc(.18f,.59f,0,.097f,.1f,CHROME);
        for(int side:new int[]{-1,1}) {
            m.disc(.99f,.064f,.36f*side,.095f,.13f,SHADOW);
            m.disc(.99f,.195f,.36f*side,.096f,.03f,side<0?0xF96458:0x42BCFB);
        }
        return m.build();
    }

    static Mesh stove() {
        Mesh.Batch m=new Mesh.Batch();
        m.slab(0,.052f,0,2.15f,.105f,3.45f,.13f,STEEL);
        m.slab(0,.115f,0,2.06f,.045f,3.37f,.11f,HOB);
        for(int a:new int[]{-1,1}) for(int b:new int[]{-1,1}) {
            float x=a*.46f-.08f, z=b*.79f, r=a==b?.415f:.35f;
            int edge=a==b?GLOW:STEEL;
            m.disc(x,.14f,z,r,.012f,edge);
            m.disc(x,.153f,z,r-.047f,.01f,HOB);
            m.disc(x,.164f,z,r*.65f,.01f,edge);
            m.disc(x,.175f,z,r*.56f,.01f,0x2F3745);
            m.disc(.885f,.141f,b*.55f+a*.2f,.068f,.026f,edge);
        }
        // Brushed chimney, stepped canopy, dark intake, warm work lights.
        m.box(-.72f,3.1f,0,.89f,2.43f,1.25f,STEEL);
        m.box(-.25f,2.24f,0,1.47f,.4f,2.38f,STEEL);
        m.box(-.1f,2f,0,1.93f,.27f,2.95f,0x88A9B2);
        m.slab(0,1.83f,0,2.38f,.19f,3.55f,.13f,CHROME);
        m.box(0,1.712f,0,2.24f,.06f,3.44f,SHADOW);
        m.box(1.2f,1.83f,0,.025f,.117f,3.46f,0x24414B);
        for(int i=0;i<4;i++) m.box(1.22f,1.83f,.95f+i*.17f,.03f,.06f,.085f,i==0?GLOW:CHROME);
        for(int side:new int[]{-1,1}) m.box(.83f,1.67f,side*1.1f,.35f,.036f,.68f,0xFFF3AC);
        return m.build();
    }

    static Mesh vegetables() {
        Mesh.Batch m=new Mesh.Batch();
        m.slab(0,.083f,0,1.8f,.16f,2.97f,.1f,0xAC532A);
        for(int i=0;i<6;i++) m.box(-.75f+i*.3f,.17f,0,.299f,.043f,2.96f,i%2==0?0xEEA159:0xF7B86A);
        m.slab(0,.09f,1.78f,.51f,.14f,.64f,.1f,0xB96534);
        m.disc(0,.163f,1.92f,.087f,.009f,0x743821);
        // Two tomatoes with lobed calyxes.
        for(int i=0;i<2;i++) {
            float x=i==0?.41f:-.27f,z=i==0?-.75f:-1.01f;
            m.oval(x,.507f,z,.73f,.65f,.71f,i==0?0xFB4339:0xDD263B);
            for(int j=0;j<5;j++) {
                double a=j*2*Math.PI/5;
                m.oval(x+.102f*(float)Math.sin(a),.82f,z+.102f*(float)Math.cos(a),.17f,.09f,.15f,0x478632);
            }
            m.disc(x,.825f,z,.04f,.107f,0x36702E);
        }
        m.oval(-.48f,.408f,.36f,.51f,.46f,1.62f,0x318848);
        for(int i=0;i<3;i++) {
            float z=.05f+i*.49f;
            m.disc(.1f,.195f,z,.232f,.126f,0x268845);
            m.disc(.1f,.322f,z,.191f,.012f,0xC8F188);
            m.disc(.1f,.335f,z,.095f,.01f,0xF0FFBA);
            m.disc(.59f,.193f,z,.2f,.18f,0xFF751D);
            m.disc(.59f,.374f,z,.135f,.01f,0xFFA733);
        }
        return m.build();
    }
}
