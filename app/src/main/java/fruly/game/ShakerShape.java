package fruly.game;

/** Radius along the axis, in units of the model's diameter. */
final class ShakerShape {
    private static final float[] SALT={0,.39f,.04f,.47f,.16f,.50f,.50f,.46f,.77f,.43f,.94f,.38f,1,.42f};
    private static final float[] PEPPER={0,.39f,.04f,.47f,.16f,.50f,.50f,.46f,.77f,.32f,.94f,.38f,1,.42f};
    static float[] profile(boolean pepper) { return pepper?PEPPER:SALT; }
    static float neck(boolean pepper) { return pepper?.78f:.82f; }
    static float radius(boolean pepper,float axis) {
        if(axis<0 || axis>1) return 0;
        if(axis>=neck(pepper)) return pepper && axis>.94f?.17f:.46f;
        float u=axis/neck(pepper);
        float[] p=profile(pepper);
        for(int i=2;i<p.length;i+=2) {
            if(u<=p[i]) return p[i-1]+(p[i+1]-p[i-1])*(u-p[i-2])/(p[i]-p[i-2]);
        }
        return .42f;
    }
}
