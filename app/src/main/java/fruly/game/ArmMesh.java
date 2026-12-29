package fruly.game;

/** A single swept surface. Both open ends are embedded in the torso and hand. */
final class ArmMesh {
    static final int STEPS = 12, SIDES = 14;
    private static final float[] COS = new float[SIDES], SIN = new float[SIDES];
    static {
        for (int i=0; i<SIDES; i++) {
            COS[i]=(float)Math.cos(2*Math.PI*i/SIDES);
            SIN[i]=(float)Math.sin(2*Math.PI*i/SIDES);
        }
    }

    private final float[] rings = new float[(STEPS+1)*SIDES*10];
    private final float[] vertices = new float[STEPS*SIDES*6*10];
    private final Mesh mesh = new Mesh(vertices);

    ArmMesh() {
        for (int i=0; i<rings.length; i+=10) {
            rings[i+6]=0x32/255f;
            rings[i+7]=0x1c/255f;
            rings[i+8]=0x49/255f;
            rings[i+9]=1f;
        }
    }

    Mesh pose(float ax,float ay,float az, float ex,float ey,float ez,
              float hx,float hy,float hz) {
        float dx=hx-ax, dy=hy-ay, dz=hz-az;
        float len2=dx*dx+dy*dy+dz*dz;
        if (len2<1e-8f) {
            dx=.0001f;
            dy=dz=0;
            len2=1e-8f;
        }
        // Project the elbow onto the bend plane normal to the shoulder-hand axis.
        float along=((ex-ax)*dx+(ey-ay)*dy+(ez-az)*dz)/len2;
        float bx=ex-ax-along*dx, by=ey-ay-along*dy, bz=ez-az-along*dz;
        // A quadratic arc has minimum curvature radius len²/(8*offset).
        // Smoothly limit the bend to avoid folding its inside wall at full tuck.
        float limit=len2/(8f*.111f);
        float gain=.84f*limit/(float)Math.sqrt(limit*limit+.84f*.84f*(bx*bx+by*by+bz*bz));
        bx*=gain; by*=gain; bz*=gain;
        float side=dx<0 ? -1f : 1f;
        for (int r=0; r<=STEPS; r++) {
            float t=(float)r/STEPS, arc=4*t*(1-t), slope=4-8*t;
            float x=ax+t*dx+arc*bx, y=ay+t*dy+arc*by, z=az+t*dz+arc*bz;
            float tx=dx+slope*bx, ty=dy+slope*by, tz=dz+slope*bz;
            float inv=1f/(float)Math.sqrt(tx*tx+ty*ty+tz*tz);
            tx*=inv; ty*=inv; tz*=inv;
            // Rotate the Y axis from the outward-facing rest frame to the tangent.
            float f=ty/(1+side*tx);
            float ux=-side*ty, uy=1-ty*f, uz=-tz*f;
            float vx=ty*uz-tz*uy, vy=tz*ux-tx*uz, vz=tx*uy-ty*ux;
            float radius=.088f-.01f*t;
            for (int j=0; j<SIDES; j++) {
                float nx=ux*COS[j]+vx*SIN[j], ny=uy*COS[j]+vy*SIN[j], nz=uz*COS[j]+vz*SIN[j];
                int k=(r*SIDES+j)*10;
                rings[k]=x+radius*nx; rings[k+1]=y+radius*ny; rings[k+2]=z+radius*nz;
                rings[k+3]=nx; rings[k+4]=ny; rings[k+5]=nz;
            }
        }
        int offset=0;
        for (int r=0; r<STEPS; r++) for (int j=0; j<SIDES; j++) {
            int a=r*SIDES+j, b=r*SIDES+(j+1)%SIDES;
            offset=triangle(offset,a,b,a+SIDES);
            offset=triangle(offset,b,b+SIDES,a+SIDES);
        }
        mesh.updateVertices(vertices);
        return mesh;
    }

    private int triangle(int at,int a,int b,int c) {
        System.arraycopy(rings,a*10,vertices,at,10);
        System.arraycopy(rings,b*10,vertices,at+10,10);
        System.arraycopy(rings,c*10,vertices,at+20,10);
        return at+30;
    }
}
