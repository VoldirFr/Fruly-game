package fruly.game;

/** A flattened arc keeps the camera in the aisle during the side view. */
final class IntroCamera {
    float x,y,z,lookX,lookY,lookZ;
    void update(float seconds,float playerX) {
        float e=CharacterAnimation.smoothStep((seconds-1.95f)/2.35f);
        float center=playerX*.32f;
        x=center*e+3.45f*(1-e)+2.58f*(float)Math.sin(Math.PI*e);
        y=2.85f+(RunnerGame.CAMERA_Y-2.85f)*e;
        z=-6.8f+(RunnerGame.CAMERA_Z+6.8f)*e;
        lookX=.05f+(center*.70f-.05f)*e;
        lookY=1.62f+(RunnerGame.CAMERA_LOOK_Y-1.62f)*e;
        lookZ=2f+(RunnerGame.CAMERA_LOOK_Z-2f)*e;
    }
}
