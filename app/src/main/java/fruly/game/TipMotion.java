package fruly.game;

/** Timeline shared by gameplay and the precomputed liquid parcels. */
final class TipMotion {
    private TipMotion() {}
    static final float HIT=.55f, END=2.06f;
    // At rest the two outer rims touch the board simultaneously.
    static final float REST=(float)Math.toDegrees(Math.atan2(.85,.35-.27));
    static float angle(float t) {
        float u=Math.max(0,Math.min(1,(t-HIT)/(END-HIT)));
        return REST*u*(.5f+.5f*u);
    }
}
