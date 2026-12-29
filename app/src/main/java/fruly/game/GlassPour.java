package fruly.game;

/** A tapered tumbler and its free surface. All local distances match Mesh.glass(). */
final class GlassPour {
    static final float SCALE = 4.35f;
    private static final float SLOPE=.08f/.77f;
    private static final float INITIAL = (float)(Math.PI*.567/3 *
            (.24*.24 + .24*(.24+.567*SLOPE) + Math.pow(.24+.567*SLOPE,2)));
    float remaining;
    static final float Z = 7.3f;
    float sin, cos, z, y, lipZ, lipY, level;

    void pose(float degrees) {
        sin = (float)Math.sin(Math.toRadians(degrees));
        cos = (float)Math.cos(Math.toRadians(degrees));
        // Roll on the lower rim until the outer lip touches the table.
        z = Z - SCALE*.27f*(1-cos);
        y = .018f + SCALE*Math.max(.27f*sin, .35f*sin-.85f*cos);
        lipZ = z - SCALE*(.32f*cos + .85f*sin);
        lipY = y + SCALE*(.85f*cos - .32f*sin);
        float rim = .85f*cos-.32f*sin;
        float capacity = volume(rim);
        level = rim;
        remaining = Math.min(1f,capacity/INITIAL);
        if (capacity > INITIAL) {
            // A tilted tapered glass cannot use a constant centre-line fill height.
            float lower=.08f*cos-.24f*sin;
            for (int i=0;i<16;i++) {
                float h=.5f*(lower+level);
                if (volume(h)<INITIAL) lower=h;
                else level=h;
            }
        }
    }

    // Integrate radial wedges in the tilted frustum. The circular slice
    // method becomes discontinuous near vertical, so integrate along rays
    // from the cone apex instead. r = u * (.24 + slope*h), 0 <= u <= 1.
    float volume(float plane) {
        if (cos<=SLOPE*sin) return 0f;
        double total=0;
        for (int i=0;i<32;i++) {
            double u=(i+.5)/32;
            for (int j=0;j<32;j++) {
                double offset=u*RAYS[j]*sin;
                double h=(plane-.08*cos-.24*offset)/(cos+SLOPE*offset);
                h=Math.max(0,Math.min(.77,h));
                double r=.24+SLOPE*h;
                total+=u*h*(.24*.24+.24*r+r*r);
            }
        }
        return (float)(total*(2*Math.PI/(32*32*3)));
    }

    private static final double[] RAYS=new double[32];
    static {
        for(int i=0;i<RAYS.length;i++) RAYS[i]=Math.cos(Math.PI*(i+.5)/RAYS.length);
    }

    // Sample the fixed tipping motion once. Each parcel leaves its own lip
    // position, falls ballistically and joins the puddle only on impact.
    static final class Flow {
        static final int COUNT=96;
        static final float DT=.01f, BEGIN=1.12f;
        final float[] amount=new float[COUNT], z=new float[COUNT], y=new float[COUNT];
        final float[] drift=new float[COUNT], flight=new float[COUNT];

        Flow(GlassPour glass) {
            float previous=1f;
            for(int i=0;i<COUNT;i++) {
                float t=BEGIN+i*DT;
                glass.pose(TipMotion.angle(t));
                z[i]=glass.lipZ;
                y[i]=glass.lipY;
                drift[i]=glass.drift();
                flight[i]=(float)Math.sqrt(Math.max(0,y[i]-.055f)/40f);
                amount[i]=Math.max(0,previous-glass.remaining);
                previous-=amount[i];
            }
        }

        float landed(float time) {
            float sum=0;
            for(int i=0;i<COUNT;i++) {
                float age=time-BEGIN-i*DT-flight[i];
                sum+=amount[i]*Math.min(1f,Math.max(0,1+age/DT));
            }
            return Math.min(1,sum);
        }

    }

    // Adjacent cross sections share their vertices. A single ribbon of moving
    // water replaces the stack of independently oriented cylinders.
    static final class Jet {
        static final int SIDES=12;
        private final float[][] rings=new float[Flow.COUNT+1][6];
        private final float[] data=new float[Flow.COUNT*SIDES*6*10];
        private final Mesh mesh=new Mesh(data);
        private int index;
        float impact, landingZ;

        Mesh update(Flow flow,GlassPour glass,float time) {
            impact=landingZ=0;
            int n=0;
            for(int i=Flow.COUNT-1;i>=1;i--) {
                float age=time-Flow.BEGIN-i*Flow.DT;
                if(flow.amount[i]<=0 || age< -Flow.DT) continue;
                float flight=flow.flight[i];
                if(age>=flight && age<flight+.12f) {
                    impact+=flow.amount[i];
                    landingZ+=flow.amount[i]*(flow.z[i]-flow.drift[i]);
                }
                if(age>=flight) continue;
                float u=Math.max(0,age/flight);
                float y=age<0?glass.lipY:flow.y[i]-(flow.y[i]-.055f)*u*u;
                float z=age<0?glass.lipZ:flow.z[i]-flow.drift[i]*u;
                section(n++,y,z,flow.amount[i],u);
                if(i==1 || flow.amount[i-1]<=0 || age+Flow.DT>=flow.flight[i-1]) {
                    float v=Math.min(1,(age+Flow.DT)/Math.max(.001f,flow.flight[i-1]));
                    section(n++,flow.y[i-1]-(flow.y[i-1]-.055f)*v*v,
                            flow.z[i-1]-flow.drift[i-1]*v,flow.amount[i],v);
                    break;
                }
            }
            if(impact>0) landingZ/=impact;
            if(n<2) return null;
            for(int i=0;i<n;i++) {
                float[] a=rings[Math.max(0,i-1)], b=rings[Math.min(n-1,i+1)], r=rings[i];
                float dy=b[0]-a[0],dz=b[1]-a[1],len=(float)Math.hypot(dy,dz);
                float step=len/(i>0 && i<n-1?2:1);
                // Area proportional to volume per unit length, wider at the lip.
                float radius=Math.min(.39f,(float)Math.sqrt(r[2]*INITIAL*SCALE*SCALE*SCALE/
                        (Math.PI*Math.max(.024f,step))));
                float aspect=1.65f-.62f*r[3];
                r[2]=radius*aspect;
                r[3]=radius/aspect;
                // The newest ring may coincide with the lip on an exact sample tick.
                r[4]=len>1e-6f?dz/len:0; r[5]=len>1e-6f?-dy/len:1;
            }
            index=0;
            for(int i=1;i<n;i++) for(int j=0;j<SIDES;j++) {
                vertex(i-1,j);vertex(i,j);vertex(i,j+1);
                vertex(i-1,j);vertex(i,j+1);vertex(i-1,j+1);
            }
            // Collapse unused triangles without leaving invalid normals.
            for(int k=index;k<data.length;k+=10) System.arraycopy(data,0,data,k,10);
            mesh.updateVertices(data);
            return mesh;
        }
        private void section(int i,float y,float z,float amount,float u) {
            float[] r=rings[i];
            r[0]=y; r[1]=z; r[2]=amount; r[3]=u;
        }
        private void vertex(int i,int j) {
            double a=2*Math.PI*j/SIDES;
            float[] r=rings[i];
            float c=(float)Math.cos(a),s=(float)Math.sin(a);
            data[index++]=c*r[2]; data[index++]=Math.max(.028f,r[0]+s*r[3]*r[4]);
            data[index++]=r[1]+s*r[3]*r[5];
            data[index++]=c; data[index++]=s*r[4]; data[index++]=s*r[5];
            data[index++]=.14f;data[index++]=.78f;data[index++]=.94f;data[index++]=1;
        }
    }

    float drift() {
        return Math.max(0, Math.min(.42f*lipY,lipZ-2.22f));
    }

    // Sample the submerged part of the inner wall. The upper ring stays level
    // in world space even when only a crescent of the base is still wet.
    private static final int N=48;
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
