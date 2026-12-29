package fruly.game;

/** Kitchen architecture in world coordinates. Meshes are shared across frames.
 * Keep the centre of the room free for the runner and the intro camera. */
final class Conservatory {
    private Conservatory() {}
    static final float FRONT=12.5f, BACK=-55f, DEPTH=FRONT-BACK, MID=(FRONT+BACK)*.5f;
    static final float MILL_X=-1.5f, MILL_Y=4.4f, MILL_Z=17.2f;
    private static final int PINE=0x185147, JADE=0x318673, MINT=0x85BE98;
    private static final int CREAM=0xFFF1CB, BRASS=0xF9B652, OAK=0xC77A42, HONEY=0xF8BA72;
    private static final int LEAF=0x52924D, LIME=0xA1C946, CLAY=0xDE6846;
    private static final int[] BOTH={-1,1};

    static Mesh room() {
        Mesh.Batch m=new Mesh.Batch();
        m.box(0,-.43f,MID,15.2f,.24f,DEPTH,0x67998F);
        for(int s:BOTH) {
            for(int i=0;i<45;i++) for(int j=0;j<2;j++) {
                float x=s*(2.75f+1.5f*j),z=FRONT-.75f-1.5f*i;
                m.floor(x,-.3f,z,1.48f,1.48f,(i+j)%2==0?0xB1D7C2:0x8EC2AE);
                if(i%2==0) diamond(m,x+s*.75f,-.292f,z-.75f,.15f,0x507D72);
            }
            // Contact strips beneath the island and the kickboards.
            m.floor(2.45f*s,-.285f,MID,.42f,DEPTH,0x608F80);
            m.floor(4.97f*s,-.285f,MID,.52f,DEPTH,0x669988);
            m.box(7.65f*s,2.58f,MID,.2f,5.78f,DEPTH,CREAM);
            m.box(7.5f*s,1.89f,MID,.13f,1.5f,DEPTH,0xAAD8C4);
            // Staggered ceramic splashback, continuous grout at each corner.
            for(int row=0;row<4;row++) {
                float y=1.14f+row*.36f;
                m.box(s*7.43f,y,MID,.024f,.02f,DEPTH,0xE0F2DC);
                for(float z=BACK+.5f*(row%2);z<FRONT;z+=1f)
                    m.box(s*7.43f,y+.18f,z,.024f,.35f,.018f,0xE0F2DC);
            }
            m.box(s*7.29f,5.31f,MID,.58f,.39f,DEPTH,PINE);
            m.box(s*7.29f,5.09f,MID,.46f,.09f,DEPTH,BRASS);
            m.box(s*6.37f,-.11f,MID,2.24f,.38f,DEPTH,0x123C3A);
            m.box(s*6.31f,.51f,MID,2.36f,.91f,DEPTH,PINE);
            if(s==1) {
                counter(m,s,BACK,Kitchen.SINK_Z-Kitchen.SINK_HALF);
                counter(m,s,Kitchen.SINK_Z+Kitchen.SINK_HALF,FRONT);
            } else counter(m,s,BACK,FRONT);
            m.box(s*5f,1.046f,MID,.09f,.116f,DEPTH,OAK);
            m.box(s*5f,1.11f,MID,.1f,.04f,DEPTH,0xFFDE9C);
            m.box(s*5.09f,.942f,MID,.15f,.049f,DEPTH,0x583D33);
            doors(m,s,BACK,FRONT,false);
            doors(m,s,BACK,-17,true);
            doors(m,s,s==1?-7:-12.5f,FRONT,true);
        }
        for(float end:new float[]{BACK,FRONT}) {
            float z=end+(end==BACK?.7f:-.7f);
            m.box(0,.3f,z,9.98f,1.34f,1.4f,PINE);
            m.box(0,1.05f,z,9.99f,.18f,1.4f,HONEY);
            m.box(0,1.3f,end,15.1f,.35f,.25f,JADE);
            for(int i=-2;i<=2;i++) {
                float x=i*2.7f,top=vault(x);
                m.box(x,(1.43f+top)*.5f,end,.115f,top-1.43f,.15f,CREAM);
            }
            m.box(0,5.23f,end,15.1f,.16f,.18f,PINE);
        }
        return m.build();
    }

    private static void counter(Mesh.Batch m,int s,float a,float b) {
        float z=(a+b)*.5f;
        m.box(s*6.25f,1.04f,z,2.5f,.16f,b-a,OAK);
        for(int i=0;i<5;i++)
            m.box(s*(5.25f+.5f*i),1.125f,z,.5f,.03f,b-a,i%2==0?HONEY:0xF5AE66);
    }

    private static void doors(Mesh.Batch m,int s,float a,float b,boolean upper) {
        if(upper) {
            m.box(s*6.55f,3.32f,(a+b)/2,1.93f,1.66f,b-a,PINE);
            m.box(s*6.49f,4.18f,(a+b)/2,2.06f,.12f,b-a,OAK);
            m.box(s*6.5f,2.48f,(a+b)/2,2.04f,.09f,b-a,BRASS);
            m.box(s*5.66f,2.418f,(a+b)/2,.18f,.04f,b-a,0xFFF6B7);
        }
        int count=Math.round((b-a)/2.05f);
        float pitch=(b-a)/count,x=upper?5.56f:5.11f,y=upper?3.32f:.48f,h=upper?1.49f:.77f;
        for(int i=0;i<count;i++) {
            float z=a+pitch*(i+.5f);
            int tint=upper?(i/2%2==0?JADE:0x419981):0x2F7863;
            m.box(s*x,y,z,.09f,h,pitch-.045f,tint);
            m.box(s*(x-.05f),y,z,.022f,h-.2f,pitch-.26f,0x1C6459);
            m.box(s*(x-.063f),y,z,.016f,h-.26f,pitch-.33f,tint);
            float grip=z+(i%2==0?1:-1)*(pitch/2-.23f);
            m.box(s*(x-.105f),upper?2.96f:.64f,grip,.099f,upper?.41f:.13f,.095f,BRASS);
        }
    }

    private static void diamond(Mesh.Batch m,float x,float y,float z,float r,int c) {
        m.face(new float[]{x-r,y,z},new float[]{x,y,z+r},new float[]{x+r,y,z},new float[]{x,y,z-r},c);
    }

    // One continuous glazed barrel vault. All ribs share the same sampled curve.
    private static float vault(float x) {
        float t=x/7.5f;
        return 8.38f-3.03f*t*t;
    }

    static Mesh roof() {
        Mesh.Batch m=new Mesh.Batch();
        for(int j=0;j<=9;j++) {
            float z=FRONT-j*7.5f;
            float[] curve=new float[17*3];
            for(int i=0;i<=16;i++) {
                float t=(i-8)/8f;
                curve[3*i]=t*7.5f;
                curve[3*i+1]=vault(curve[3*i]);
                curve[3*i+2]=z;
                if(j==0 && i%4==0 && Math.abs(t)<1)
                    m.box(curve[3*i],curve[3*i+1],MID,.135f,.14f,DEPTH,0x416F64);
            }
            m.tube(PINE,.148f,8,curve);
            for(int s:BOTH) {
                m.box(7.16f*s,5.55f,z,.55f,.52f,.45f,OAK);
                m.box(7.16f*s,5.4f,z,.59f,.11f,.49f,BRASS);
                if(j>0 && j<7) pendant(m,3.75f*s,z);
            }
        }
        return m.build();
    }

    private static void pendant(Mesh.Batch m,float x,float z) {
        m.box(x,(vault(x)+5.97f)*.5f,z,.049f,vault(x)-5.97f,.049f,PINE);
        m.disc(x,5.87f,z,.12f,.25f,BRASS);
        m.dome(x,5.74f,z,1.14f,.58f,1.14f,JADE);
        m.disc(x,5.59f,z,.58f,.095f,BRASS);
        m.dome(x,5.53f,z,.77f,.36f,.77f,0xFFFED7);
        m.disc(x,5.51f,z,.47f,.052f,0xFFDC88);
    }

    static Mesh orchard() {
        Mesh.Batch m=new Mesh.Batch();
        // Painted sky and several depth layers behind the end windows.

        for(int s:BOTH) {
            float z=s*51-21;

            for(int i=-3;i<=3;i++) {
                float x=i*7.6f;
                m.dome(x,-.6f,z-4*s,14,12+4*(i%2),8,0x74BFB5);
                m.dome(x+3,-1,z-8*s,15,9+2*(i%2),7,0xB6CE66);
            }
            for(int i=-4;i<=4;i++) {
                float x=i*2.4f+.4f;
                float row=(s>0?15.6f:-58.5f)+s*(i%2);
                m.box(x,1.55f,row,.25f,2.7f,.26f,0xAD6D42);
                m.dome(x,2.55f,row,2.25f,2.3f,2.2f,i%2==0?LEAF:LIME);
                for(int n=-1;n<=1;n++)
                    m.dome(x+n*.58f,n==0?3.03f:2.43f,row-s*.95f,.33f,.34f,.33f,0xFF9028);
            }
        }
        for(int i=0;i<13;i++) {
            float x=(i%2==0?1:-1)*(2+i%4*2),z=17-i*6;
            for(int j=-1;j<=1;j++)
                m.dome(x+j*1.6f,12+(j==0?.48f:0),z,4,j==0?2.5f:1.55f,4,0xFFF9E6);
        }
        m.dome(2.42f,6.78f,18,2.6f,2.6f,1.5f,0xFFE380);
        m.box(MILL_X,2.4f,MILL_Z+1,1.94f,4.65f,1.65f,CREAM);
        m.dome(MILL_X,4.94f,MILL_Z+1,2.59f,1.44f,2.52f,CLAY);
        m.box(MILL_X,3.31f,MILL_Z+.145f,.5f,.66f,.11f,PINE);
        return m.build();
    }

    static Mesh sails() {
        Mesh.Batch m=new Mesh.Batch();
        for(int s:BOTH) {
            m.box(0,1.14f*s,0,.108f,2.28f,.12f,OAK);
            m.box(1.14f*s,0,0,2.28f,.108f,.12f,OAK);
            m.box(.19f*s,1.5f*s,0,.35f,1.49f,.07f,CREAM);
            m.box(1.5f*s,-.19f*s,0,1.49f,.35f,.07f,CREAM);
        }
        m.dome(0,0,0,.46f,.46f,.45f,CLAY);
        return m.build();
    }

    static Mesh pantry() {
        Mesh.Batch m=new Mesh.Batch();
        m.slab(-6.14f,1.141f,-8.66f,1.98f,.002f,3.2f,.15f,0xC78449);
        for(int i=-1;i<=1;i++) m.disc(6.16f+.41f*i,1.14f,Kitchen.STACK_Z+.88f*i,.425f,.006f,0xD69051);
        for(int s:BOTH) {
            for(int j=0;j<3;j++) {
                float z=-21-j*10+s*2;
                herbs(m,s*5.73f,1.14f,z);
                if(j==0) crate(m,s*6.23f,z-4);
                else jars(m,s*5.94f,1.14f,z-4);
            }
            herbs(m,s*6.09f,1.14f,3.8f);
            jars(m,s*6.16f,1.14f,-3.3f);
            // Planters on the window ledge, with an open view in the middle.
            herbs(m,s*3.59f,1.14f,FRONT-.73f);
            jars(m,s*3.21f,1.14f,BACK+.92f);
            for(int j=0;j<4;j++) {
                float z=-6-j*12;
                herbs(m,s*6.14f,4.24f,z);
                for(int l=0;l<9;l++) {
                    float t=l/8f;
                    m.dome(s*(6.05f-Math.min(.74f,t*2)),4.81f-t*t*1.38f,z+(l%2==0?.12f:-.12f),
                        .38f,.34f,.37f,l%2==0?LIME:LEAF);
                }
            }
        }
        crate(m,-6.18f,8.52f);
        // Draining board, folded towel and a soap pump next to the sink.
        m.slab(6.26f,1.18f,-12.1f,2.1f,.075f,1.25f,.095f,0x88A8A8);
        for(int j=0;j<7;j++) m.box(5.48f+j*.26f,1.23f,-12.1f,.07f,.04f,1.07f,0xD5F0E7);
        m.disc(7,1.14f,-16.77f,.203f,.49f,JADE);
        m.disc(7,1.63f,-16.77f,.1f,.15f,BRASS);
        m.box(6.9f,1.78f,-16.77f,.34f,.06f,.09f,CREAM);
        m.box(5.33f,1.163f,-11.01f,.86f,.046f,.76f,CREAM);
        m.box(4.91f,.815f,-11.01f,.04f,.7f,.76f,CREAM);
        for(int s:BOTH) {
            m.box(5.33f,1.19f,-11.01f+s*.27f,.86f,.011f,.069f,CLAY);
            m.box(4.883f,.815f,-11.01f+s*.27f,.015f,.7f,.069f,CLAY);
        }
        return m.build();
    }

    private static void herbs(Mesh.Batch m,float x,float y,float z) {
        m.disc(x,y,z,.414f,.006f,0xB3703E);
        m.disc(x,y,z,.32f,.48f,CLAY);
        m.disc(x,y+.35f,z,.37f,.14f,0xFFAA64);
        m.disc(x,y+.48f,z,.316f,.027f,0x624434);
        for(int i=0;i<6;i++) {
            double t=i*Math.PI/3;
            float dx=.36f*(float)Math.sin(t),dz=.36f*(float)Math.cos(t);
            m.tube(LEAF,.049f,5,x,y+.48f,z,x+dx,y+.89f,z+dz);
            m.dome(x+dx,y+.86f,z+dz,.47f,.54f,.43f,i%2==0?LIME:LEAF);
        }
        m.dome(x,y+1,z,.51f,.82f,.47f,0x7DBC41);
    }

    private static void jars(Mesh.Batch m,float x,float y,float z) {
        for(int j=-1;j<=1;j++) {
            float h=j==0?.91f:.61f,dx=x+j*.27f,dz=z+j*.57f;
            m.disc(dx,y,dz,.32f,.006f,0xB3703E);
            m.disc(dx,y,dz,.284f,h,j==0?0xFECE69:j<0?CLAY:JADE);
            m.disc(dx,y+.17f,dz,.288f,.24f,CREAM);
            m.disc(dx,y+h,dz,.305f,.089f,OAK);
            m.disc(dx,y+h+.09f,dz,.087f,.08f,BRASS);
        }
    }

    private static void crate(Mesh.Batch m,float x,float z) {
        m.slab(x,1.21f,z,1.51f,.14f,2.29f,.07f,OAK);
        for(int s:BOTH) {
            for(int t:BOTH) m.box(x+s*.64f,1.49f,z+t, .14f,.67f,.14f,OAK);
            for(int j=0;j<2;j++) {
                m.box(x+s*.724f,1.39f+.24f*j,z,.073f,.2f,2.26f,HONEY);
                m.box(x,1.39f+.24f*j,z+s*1.09f,1.38f,.2f,.073f,HONEY);
            }
            for(int j=-1;j<=1;j++) {
                float dx=x+s*.32f,dz=z+.66f*j;
                m.dome(dx,1.58f,dz,.65f,.68f,.65f,s*j==1?CLAY:0xFFA921);
                m.dome(dx+.09f,1.94f,dz,.31f,.1f,.16f,LEAF);
            }
        }
        m.dome(x,2.02f,z,.63f,.63f,.63f,0xFF8831);
    }

    // Repeatable butcher block. Continuous seam backing and flush brass joints
    // prevent the floor from flashing between adjacent moving boards.
    static Mesh plank(float width,float rail,float length,float lane,int index) {
        Mesh.Batch m=new Mesh.Batch();
        float end=length/2,edge=(width-rail)/2;
        m.box(0,-.196f,0,width,.302f,length,0xAC6B40);
        m.box(0,-.038f,0,width,.036f,length-.028f,index%2==0?0xF5D29B:0xF2CB90);
        for(int s:BOTH) {
            m.box(s*edge,-.067f,0,rail,.226f,length,0x1C6157);
            m.box(s*edge,.057f,-.067f,rail,.022f,length-.134f,JADE);
            m.box(s*edge,.059f,end-.067f,rail,.027f,.134f,BRASS);
            m.box(s*(edge-.046f),.071f,-.067f,.018f,.007f,length-.14f,MINT);
            m.floor(s*lane*.5f,-.003f,0,.034f,length,0xB67F52);
            m.floor(s*(lane*.5f+.026f),-.004f,0,.017f,length,0xFFE6AC);
        }
        for(int i=0;i<6;i++) {
            float x=((i%3)-1)*lane+(.22f*(float)Math.sin(i*12+index*5))+(i<3?.23f:-.23f);
            float z=(float)Math.cos(i*9+index*11)*.87f;
            float len=.43f+.13f*(i%4);
            m.face(new float[]{x,-.013f,z-len},new float[]{x-.026f,-.013f,z},
                   new float[]{x+.021f,-.013f,z+len},new float[]{x+.003f,-.013f,z},0xE4B77F);
        }
        return m.build();
    }
}
