package fruly.game;

import static java.lang.Math.*;

/** Local +Z is the face. The same surface is sampled on the two sides of each fruit. */
final class FruitBody {
    final SkinCatalog.Id type;
    final float width, height, depth, center, power;
    final int light, dark;
    private final int N;
    private static final int[] TRI = {0,1,2,0,2,3};

    FruitBody(SkinCatalog.Id id) {
        type = id;
        N = id == SkinCatalog.Id.PINEAPPLE ? 40 : 26;
        center = id == SkinCatalog.Id.MANGO ? .79f : id == SkinCatalog.Id.PEACH ? .82f : .91f;
        switch (id) {
            case YOGURT_STRAWBERRY: case YOGURT_BLUEBERRY:
                width=.55f; height=.57f; depth=.515f; power=2;
                light=id==SkinCatalog.Id.YOGURT_STRAWBERRY?0xFF91AD:0xA8A4FF;
                dark=id==SkinCatalog.Id.YOGURT_STRAWBERRY?0xC71E48:0x423998;
                break;
            case STRAWBERRY:
                width=.59f; height=.63f; depth=.145f; power=2.25f;
                light=0xff6060; dark=0xc10d39; break;
            case KIWI:
                width=.63f; height=.63f; depth=.164f; power=2.07f;
                light=0xd3df40; dark=0x829213; break;
            case PASSION_FRUIT:
                width=.56f; height=.54f; depth=.46f; power=4.5f;
                light=0xffdf62; dark=0xef7914; break;
            case BANANA:
                width=.59f; height=.575f; depth=.196f; power=2f;
                light=0xffefbf; dark=0xe7a765; break;
            case MANGO:
                width=.79f; height=.445f; depth=.24f; power=2f;
                light=0xffda41; dark=0xf18400; break;
            case PEACH:
                width=.685f; height=.49f; depth=.218f; power=2.3f;
                light=0xffbed1; dark=0xce3975; break;
            case FIG:
                width=.608f; height=.592f; depth=.17f; power=2f;
                light=0xff9585; dark=0x672753; break;
            case PINEAPPLE:
                width=.68f; height=.602f; depth=.214f; power=7f;
                light=0xffed84; dark=0xda830b; break;
            default:
                width=.59f; height=.56f; depth=.265f; power=3.55f;
                light=0xfa3680; dark=0x980037;
        }
    }

    private float radius(float x,float y,float z) {
        if(type==SkinCatalog.Id.FIG || type==SkinCatalog.Id.PEACH || (type==SkinCatalog.Id.STRAWBERRY && z>=0) || type==SkinCatalog.Id.KIWI || type==SkinCatalog.Id.BANANA || type==SkinCatalog.Id.MANGO)
            return (float)pow(pow(x*x+y*y,3)+pow(z,6),-1./6);
        return (float)pow(pow(abs(x),power)+pow(abs(y),power)+pow(abs(z),power),-1./power);
    }

    float taper(float y) {
        return type==SkinCatalog.Id.STRAWBERRY ? 1f+.34f*y : 1f;
    }

    // Seamless low frequency shrinkage and smaller, darker collapsed pockets.
    private float[] sample(float[] d) {
        float r=radius(d[0],d[1],d[2]);
        float x=d[0]*r, y=d[1]*r, z=d[2]*r;
        float g=(float)(.52*sin(23*x+11*z)*cos(19*y-7*x)
                +.32*sin(45*z+33*y)*cos(31*x-13*y)+.23*sin(8*x-5*y+9*z));
        float dry=1+.026f*g+.018f*min(0,g);
        float scale=taper(y)*dry;
        float[] p={width*x*scale,height*y*dry,depth*z*scale};
        if(type==SkinCatalog.Id.DRAGON_FRUIT) {
            p[0]*=1-.12f*y;
            p[1]+=.105f*x-.065f*x*x;
        } else if(type==SkinCatalog.Id.MANGO) {
            // Bow the wedge and thin the two ends of the slice.
            p[1]=p[1]*(1-.42f*x*x)+.435f*x*x+.115f*x;
            p[2]*=1-.45f*x*x;
        } else if(type==SkinCatalog.Id.BANANA) {
            float lobe=(float)cos(5*atan2(y,x))*.033f;
            p[0]*=1+lobe;
            p[1]*=1+lobe;
        }
        float k=.56f+.31f*y+.27f*g;
        int color=blend(dark,light,k);
        if(type==SkinCatalog.Id.PEACH) {
            // Round blush wedge with a shallow hollow on its cut edge.
            p[1]=p[1]*(1-.27f*x*x)+.205f*x*x+.105f*x-.09f*max(0,y)*(float)exp(-9*x*x);
            p[2]*=1-.28f*x*x;
            color=blend(color,0xffcfda,.27f+.21f*y);
            color=blend(color,0xd53572,(-y-.51f)*1.6f);
        } else if(type==SkinCatalog.Id.FIG) {
            float dist=(float)sqrt(x*x+y*y);
            float ray=(float)sin(29*atan2(y,x)+5*dist+g);
            color=blend(0xab1746,0xff9a80,.29f+.3f*ray+.24f*g+.27f*dist);
            color=blend(color,0xffddaa,(dist-.71f+.04f*ray)*8);
            color=blend(color,0x174d32,(dist-.87f)*12);
        } else if(type==SkinCatalog.Id.PINEAPPLE) {
            // One eighth of an annulus, with a circular inner and outer cut.
            double angle=x*PI/8;
            float radius=1.16f+y*height;
            p[0]=radius*(float)sin(angle)*dry;
            p[1]=radius*(float)cos(angle)-1.16f+.01f*g;
            float fibre=(float)cos(53*angle+g+.7f*y);
            color=blend(color,0xffed8a,.39f+.19f*fibre);
            color=blend(color,0xe99411,(y-.74f)*3);
            color=blend(color,0xfff2ae,(-y-.60f)*2);
            // Stagger the pits along the fibres. Keep the eyes and mouth seated.
            float u=4.5f*x+.23f*(float)sin(12*y+z)+.11f*g;
            float v=5.5f*y+.21f*(float)sin(15*x-3*z)+.10f*g;
            float du=u-round(u), dv=v-round(v);
            float cavity=max(0,1-7.5f*du*du-5.3f*dv*dv);
            float mask=z>0 ? max(.14f,min(1f,(max(abs(p[0]),abs(p[1]-.06f))-.30f)*9)) : 1f;
            float pit=cavity*cavity*mask*abs(z);
            p[2]*=1-.27f*pit;
            color=blend(color,0x9b5109,pit*.79f);
        }
        if(type==SkinCatalog.Id.STRAWBERRY) {
            // The cut is almost flat at +Z. The back keeps the tapered dome.
            if(z<0) {
                p[2]=.44f*z*scale;
            } else {
                p[2]=depth*z*(1+.035f*g);
                float dist=(float)sqrt(x*x+y*y);
                float fibre=(float)sin(23*atan2(y-.14f,x)+3*dist+g);
                color=blend(0xff5448,0xffb697,.38f+.25f*fibre+.28f*g);
                color=blend(color,0xffedd0,(.46f-abs(x)-.30f*abs(y-.15f)+.04f*fibre)*4);
                color=blend(color,0xc80c29,(dist-.79f)*5);
            }
        }
        if(type==SkinCatalog.Id.KIWI) {
            float dist=(float)sqrt(x*x+y*y);
            float ray=(float)sin(31*atan2(y,x)+4*dist);
            color=blend(color,0xfff69d,.24f*ray+.24f);
            color=blend(color,0xfff6bd, (.42f-dist+.045f*ray)*11);
            color=blend(color,0x94502c, (dist-.94f)*23);
        }
        if(type==SkinCatalog.Id.BANANA) {
            float dist=(float)sqrt(x*x+y*y);
            double angle=atan2(y,x);
            float ray=(float)cos(3*angle);
            float core=.37f+.145f*ray+.056f*(float)sin(18*angle);
            color=blend(color,0xffebbd,.55f);
            color=blend(color,0xaa5721,(core-dist)*3.2f);
            color=blend(color,0xd78f4f,(dist-.895f)*9);
        }
        if(type==SkinCatalog.Id.MANGO) {
            color=blend(color,0xffaf00,.24f+.10f*(float)sin(40*(y-.28*x*x)));
            color=blend(color,0xe37408,(.77f-abs(z))*1.3f);
        }
        color=blend(color,0xffecd0,max(0,g-.42f)*.83f);
        return new float[]{p[0],p[1],p[2],(color>>16)/255f,((color>>8)&255)/255f,(color&255)/255f};
    }

    private static int blend(int a,int b,float f) {
        f=max(0,min(1,f));
        int result=0;
        for(int shift=0;shift<=16;shift+=8)
            result|=round(((a>>shift)&255)*(1-f)+((b>>shift)&255)*f)<<shift;
        return result;
    }

    private static float[] direction(int face,float u,float v) {
        switch(face) {
            case 0:return new float[]{1,u,v};
            case 1:return new float[]{-1,v,u};
            case 2:return new float[]{v,1,u};
            case 3:return new float[]{u,-1,v};
            case 4:return new float[]{u,v,1};
            default:return new float[]{v,u,-1};
        }
    }

    private static float[] unit(float x,float y,float z) {
        float k=(float)(1/sqrt(x*x+y*y+z*z));
        return new float[]{x*k,y*k,z*k};
    }

    private float[] point(int face,int i,int j) {
        return sample(direction(face,2f*i/N-1,2f*j/N-1));
    }

    boolean yogurt() {
        return type==SkinCatalog.Id.YOGURT_STRAWBERRY || type==SkinCatalog.Id.YOGURT_BLUEBERRY;
    }

    private Mesh pot() {
        Mesh.Batch m=new Mesh.Batch();
        int white=0xFFF9E8;
        // Tapered cup, scalloped sleeve, folded foil rim and pull tab.
        for(int i=0;i<32;i++) {
            double a=2*PI*i/32, b=2*PI*(i+1)/32;
            float[] last=null, next=null;
            for(int j=0;j<=4;j++) {
                float y=j==0?-.56f:j==1?-.47f:j==2?-.25f:j==3?.39f:.5f;
                float ya=j==2?y+.062f*(float)sin(5*a):y;
                float yb=j==2?y+.062f*(float)sin(5*b):y;
                float ra=.51f+.10f*ya,rb=.51f+.10f*yb;
                float[] left={ra*(float)sin(a),ya,ra*(float)cos(a)};
                float[] right={rb*(float)sin(b),yb,rb*(float)cos(b)};
                if(j>0) m.face(last,next,right,left,j==1?white:j==2?dark:j==3?light:white);
                last=left;next=right;
            }
        }
        m.disc(0,-.57f,0,.46f,.053f,white);
        m.disc(0,.485f,0,.614f,.055f,white);
        m.disc(0,.54f,0,.61f,.026f,dark);
        m.disc(0,.565f,0,.515f,.012f,light);
        m.slab(.53f,.535f,.23f,.30f,.032f,.25f,.08f,dark);
        m.oval(0,.035f,-.498f,.65f,.67f,.089f,white);
        if(type==SkinCatalog.Id.YOGURT_STRAWBERRY) {
            m.oval(0,.035f,-.552f,.39f,.41f,.08f,0xF32C50);
            for(int i=-1;i<=1;i++) {
                m.oval(i*.09f,.04f,-.594f,.027f,.059f,.02f,0xFFDE88);
                m.oval(i*.07f,.224f,-.57f,.107f,.12f,.04f,0x367953);
            }
        } else {
            for(int i=-1;i<=1;i++) {
                float y=i==0?-.058f:.115f;
                m.oval(.12f*i,y,-.55f,.229f,.229f,.09f,dark);
                m.oval(.12f*i-.03f,y+.043f,-.591f,.065f,.052f,.015f,light);
            }
        }
        return m.build();
    }

    Mesh build() {
        if(yogurt()) return pot();
        // Compute one normal per grid point, keeping the six faces continuous at edges.
        float[] data=new float[6*N*N*6*10];
        int offset=0;
        for(int f=0;f<6;f++) {
            float[][][] grid=new float[N+1][N+1][];
            for(int i=0;i<=N;i++) for(int j=0;j<=N;j++) {
                float[] p=point(f,i,j);
                float[] a=point(f,i+1,j), b=point(f,i-1,j);
                float[] c=point(f,i,j+1), d=point(f,i,j-1);
                float x=a[0]-b[0],y=a[1]-b[1],z=a[2]-b[2];
                float u=c[0]-d[0],v=c[1]-d[1],w=c[2]-d[2];
                float[] n=unit(y*w-z*v,z*u-x*w,x*v-y*u);
                grid[i][j]=new float[]{p[0],p[1],p[2],n[0],n[1],n[2],p[3],p[4],p[5],1};
            }
            for(int i=0;i<N;i++) for(int j=0;j<N;j++) {
                float[][] corners={grid[i][j],grid[i+1][j],grid[i+1][j+1],grid[i][j+1]};
                for(int k:TRI) {
                    System.arraycopy(corners[k],0,data,offset,10);
                    offset+=10;
                }
            }
        }
        return new Mesh(data);
    }

    float[] surface(float x,float y,float z) {
        float[] p=sample(new float[]{x,y,z});
        p[1]+=center;
        return p;
    }
}
