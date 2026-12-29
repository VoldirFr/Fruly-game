package fruly.game;

/** Joint parameters shared by the GL model and fixed-step contact checks. */
final class RunnerPose {
    static final float FOOT_HEIGHT=.215f, FOOT_DEPTH=.344f, PIVOT=.87f;
    float jump,high,descent,tuck,stride,tilt,twist,sy,sz,sx,dy;
    float leg,lift,footZ,footWidth;

    static float lean(float speed,float velocity) {
        return -4f-Math.min(10f,speed*.25f)+velocity*.18f;
    }

    void update(float phase,float height,float velocity,float charge,float roll,boolean running) {
        jump=CharacterAnimation.jumpPose(height);
        high=CharacterAnimation.highPose(charge);
        descent=CharacterAnimation.smoothStep((2f-velocity)/9f);
        tuck=CharacterAnimation.tuck(roll);
        stride=running?(1-jump)*(1-tuck):0;
        float bounce=running?.058f*stride*CharacterAnimation.bounce(phase)
                :.022f*CharacterAnimation.idleSway(phase);
        float squash=1+(CharacterAnimation.squash(phase)-1)*(running?stride:.33f)
                +jump*(.035f+high*.09f-descent*.085f);
        float angle=CharacterAnimation.rollDegrees(roll);
        float vertical=Math.abs((float)Math.cos(Math.toRadians(angle)));
        dy=bounce+PIVOT-.42f*tuck-.13f*tuck*(1-vertical);
        sx=1-.06f*tuck;
        sy=squash*(1-.45f*tuck);
        sz=1-.17f*tuck;
        tilt=angle+jump*(descent*22-11);
        twist=3*stride*CharacterAnimation.swing(phase,0);
    }

    void foot(int side,float phase,boolean stack,boolean running) {
        leg=(stack?.145f:.208f)*side;
        footWidth=stack?.217f:.265f;
        footZ=side*CharacterAnimation.swing(phase,0)*(running?.33f*stride:.035f)
                +jump*side*(.275f-.16f*high)*(1-.7f*descent)+.23f*tuck;
        lift=.20f*stride*Math.max(0,side*(float)Math.cos(phase))
                +jump*(.18f+.086f*side+.105f*high)*(1-.65f*descent)+.39f*tuck;
    }

    private float ct,st,cr,sr,cl,sl,cb,sb;
    float x,y,z;

    void orient(float speed,float velocity,float laneDelta) {
        double a=Math.toRadians(twist), b=Math.toRadians(tilt);
        double c=Math.toRadians(lean(speed,velocity)*(1-tuck)), d=Math.toRadians(-10*laneDelta);
        ct=(float)Math.cos(a);st=(float)Math.sin(a);
        cr=(float)Math.cos(b);sr=(float)Math.sin(b);
        cl=(float)Math.cos(c);sl=(float)Math.sin(c);
        cb=(float)Math.cos(d);sb=(float)Math.sin(d);
    }

    // Same local pivot, squash, 180 degree heading and lean as drawPlayer.
    void point(float u,float v,float w) {
        v-=PIVOT;
        float a=-sx*(ct*u-st*v), b=st*u+ct*v;
        float h=dy+sy*(cr*b-sr*w), f=-sz*(sr*b+cr*w);
        float up=cl*h-sl*f;
        x=cb*a-sb*up;
        y=sb*a+cb*up;
        z=sl*h+cl*f;
    }
}
