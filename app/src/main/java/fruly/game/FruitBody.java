package fruly.game;

import static java.lang.Math.*;

/** Local +Z is the face. The same surface is sampled on the two sides of each fruit. */
final class FruitBody {
    final SkinCatalog.Id type;
    final float width, height, depth, center, power;
    final int light, dark;
    private static final int N = 26;
    private static final int[] TRI = {0,1,2,0,2,3};

    FruitBody(SkinCatalog.Id id) {
        type = id;
        center = .91f;
        switch (id) {
            case STRAWBERRY:
                width=.59f; height=.63f; depth=.53f; power=2.25f;
                light=0xff6060; dark=0xc10d39; break;
            case KIWI:
                width=.63f; height=.63f; depth=.245f; power=2.07f;
                light=0xd4ed55; dark=0x75af1c; break;
            case PASSION_FRUIT:
                width=.56f; height=.54f; depth=.46f; power=4.5f;
                light=0xffdf62; dark=0xef7914; break;
            default:
                width=.60f; height=.59f; depth=.52f; power=2.8f;
                light=0xff6ba5; dark=0xc20a64;
        }
    }

    private float radius(float x,float y,float z) {
        if(type==SkinCatalog.Id.KIWI)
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
        float k=.56f+.31f*y+.27f*g;
        int color=blend(dark,light,k);
        if(type==SkinCatalog.Id.KIWI) {
            float dist=(float)sqrt(x*x+y*y);
            float ray=(float)sin(31*atan2(y,x)+4*dist);
            color=blend(color,0xfff69d,.24f*ray+.24f);
            color=blend(color,0xfff6bd, (.42f-dist+.045f*ray)*11);
            color=blend(color,0x94502c, (dist-.94f)*23);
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

    Mesh build() {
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
