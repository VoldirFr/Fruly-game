package fruly.game;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

final class GameSound {
    private final SoundPool soundPool;
    private final int flapSound;
    private final int collectSound;
    private final int splashSound;
    private final int clickSound;
    private boolean enabled;

    GameSound(Context context, boolean enabled) {
        this.enabled = enabled;
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attributes)
                .build();
        flapSound = soundPool.load(context, R.raw.flap, 1);
        collectSound = soundPool.load(context, R.raw.collect, 1);
        splashSound = soundPool.load(context, R.raw.splash, 1);
        clickSound = soundPool.load(context, R.raw.click, 1);
    }

    void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    void playFlap() {
        play(flapSound, 0.45f, 1.15f);
    }

    void playCollect() {
        play(collectSound, 0.65f, 1f);
    }

    void playSplash() {
        play(splashSound, 0.75f, 1f);
    }

    void playClick() {
        play(clickSound, 0.4f, 1f);
    }

    private void play(int soundId, float volume, float rate) {
        if (enabled) {
            soundPool.play(soundId, volume, volume, 1, 0, rate);
        }
    }

    void release() {
        soundPool.release();
    }
}
