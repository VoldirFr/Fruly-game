package fruly.game;

/** A tapered tumbler and its free surface. All local distances match Mesh.glass(). */
final class GlassPour {
    static final float SCALE = 4.35f;
    static final float START = 1.27f;
    static final float IMPACT = START + .27f;
    static final float END = 1.94f;
    static final float Z = 3.35f;
    float sin, cos, x, y, lipX, lipY, level;

    void pose(float degrees) {
        sin = (float)Math.sin(Math.toRadians(degrees));
        cos = (float)Math.cos(Math.toRadians(degrees));
        // Roll on the lower rim until the outer lip touches the table.
        x = .84f + 1.37f*sin;
        y = .018f + SCALE*Math.max(.27f*sin, .35f*sin-.85f*cos);
        lipX = x - SCALE*(.32f*cos + .85f*sin);
        lipY = y + SCALE*(.85f*cos - .32f*sin);
        level = Math.min(.647f*cos, .85f*cos-.32f*sin);
    }

    float drift() {
        return Math.max(0, Math.min(.39f*lipY,lipX+2.01f));
    }

    // Sample the submerged part of the inner wall. The upper ring stays level
    // in world space even when only a crescent of the base is still wet.
    private static final int N=48;
    private static final float SLOPE=.08f/.77f;
    private final float[][] low=new float[N+1][3], high=new float[N+1][3];
    private final float[] data=new float[N*12*10];
    private final Mesh mesh=new Mesh(data);
    private int index;
    Mesh liquid() {
        if (cos <= SLOPE*sin || level <= .08f*cos-.24f*sin) return null;
        float limit = sin<.0001f ? (float)Math.PI :
                (float)Math.acos(Math.max(-1f,Math.min(1f,(.08f*cos-level)/(.24f*sin))));
        for(int i=0;i<=N;i++) {
            float a=limit*(2f*i/N-1f), u=-(float)Math.cos(a), v=(float)Math.sin(a);
            float h=(level-.08f*cos-.24f*u*sin)/(cos+SLOPE*u*sin);
            h=Math.max(0,Math.min(.77f,h));
            float r=.24f+SLOPE*h;
            low[i][0]=.24f*u; low[i][1]=.08f; low[i][2]=.24f*v;
            high[i][0]=r*u; high[i][1]=.08f+h; high[i][2]=r*v;
        }
        index=0;
        for(int i=0;i<N;i++) {
            triangle(low[i],low[i+1],high[i],false);
            triangle(high[i],low[i+1],high[i+1],false);
            triangle(high[0],high[i],high[i+1],true);
            triangle(low[0],low[i+1],low[i],false);
        }
        mesh.updateVertices(data);
        return mesh;
    }

    private void triangle(float[] a,float[] b,float[] c,boolean top) {
        point(a,top); point(b,top); point(c,top);
    }

    private void point(float[] p,boolean top) {
        float inv=1f/(.24f+SLOPE*(p[1]-.08f));
        data[index++]=p[0]; data[index++]=p[1]; data[index++]=p[2];
        data[index++]=top?sin:p[0]*inv;
        data[index++]=top?cos:0;
        data[index++]=top?0:p[2]*inv;
        data[index++]=top?.48f:.08f; data[index++]=top?.94f:.68f;
        data[index++]=top?1f:.90f; data[index++]=1f;
    }
}
