package fruly.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.opengl.GLSurfaceView;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

public class GameView extends FrameLayout implements RunnerRenderer.EventListener {
    private static final String PREFERENCES_NAME = "fruly_runner_preferences";
    private static final String BEST_COINS_KEY = "runner_best_coins";
    private static final String SOUND_ENABLED_KEY = "runner_sound_enabled";

    private final RunnerGame game = new RunnerGame();
    private final GLSurfaceView glView;
    private final RunnerRenderer renderer;
    private final OverlayView overlay;
    private final SharedPreferences preferences;
    private final Typeface regularTypeface = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface boldTypeface = Typeface.create("sans-serif-black", Typeface.BOLD);

    private GameSound sound;
    private volatile int bestCoins;
    private volatile boolean soundEnabled;
    private int roundStartBest;

    GameView(Context context) {
        super(context);
        setFocusable(true);
        setKeepScreenOn(true);
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        bestCoins = preferences.getInt(BEST_COINS_KEY, 0);
        roundStartBest = bestCoins;
        soundEnabled = preferences.getBoolean(SOUND_ENABLED_KEY, true);
        sound = new GameSound(context, soundEnabled);

        renderer = new RunnerRenderer(game, this);
        glView = new GLSurfaceView(context);
        glView.setEGLContextClientVersion(2);
        glView.setPreserveEGLContextOnPause(true);
        glView.setRenderer(renderer);
        glView.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        addView(glView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        overlay = new OverlayView(context);
        addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (sound == null) {
            sound = new GameSound(getContext(), soundEnabled);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (sound != null) {
            sound.release();
            sound = null;
        }
        super.onDetachedFromWindow();
    }

    void onHostPause() {
        game.pause();
        renderer.setHostPaused(true);
        glView.onPause();
        overlay.invalidate();
    }

    void onHostResume() {
        if (sound == null) {
            sound = new GameSound(getContext(), soundEnabled);
        }
        renderer.setHostPaused(false);
        glView.onResume();
        overlay.invalidate();
    }

    @Override
    public void onCoinsCollected(int count) {
        if (sound != null) {
            sound.playCollect();
        }
        bestCoins = Math.max(bestCoins, game.getCoinCount());
        preferences.edit().putInt(BEST_COINS_KEY, bestCoins).apply();
        overlay.post(() -> {
            overlay.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            overlay.invalidate();
        });
    }

    @Override
    public void onGameOver() {
        if (sound != null) {
            sound.playSplash();
        }
        preferences.edit().putInt(BEST_COINS_KEY, bestCoins).apply();
        overlay.post(() -> {
            overlay.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            overlay.invalidate();
        });
    }

    private void startOrJump() {
        RunnerGame.State state = game.getState();
        if (state == RunnerGame.State.READY || state == RunnerGame.State.GAME_OVER) {
            roundStartBest = bestCoins;
            glView.queueEvent(game::startIntro);
            if (sound != null) {
                sound.playFlap();
            }
        } else if (state == RunnerGame.State.RUNNING) {
            glView.queueEvent(game::jump);
            if (sound != null) {
                sound.playFlap();
            }
        } else if (state == RunnerGame.State.PAUSED) {
            game.togglePause();
            if (sound != null) {
                sound.playClick();
            }
        }
        overlay.invalidate();
    }

    private void changeLane(int direction) {
        if (game.getState() == RunnerGame.State.RUNNING) {
            glView.queueEvent(() -> game.changeLane(direction));
            if (sound != null) {
                sound.playClick();
            }
        }
    }

    private void togglePause() {
        game.togglePause();
        if (sound != null) {
            sound.playClick();
        }
        overlay.invalidate();
    }

    private void toggleSound() {
        soundEnabled = !soundEnabled;
        preferences.edit().putBoolean(SOUND_ENABLED_KEY, soundEnabled).apply();
        if (sound != null) {
            sound.setEnabled(soundEnabled);
            sound.playClick();
        }
        overlay.invalidate();
    }

    private final class OverlayView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint buttonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF pauseButton = new RectF();
        private final RectF soundButton = new RectF();
        private final RectF restartButton = new RectF();
        private final RectF panel = new RectF();
        private final RectF temporaryLeft = new RectF();
        private final RectF temporaryRight = new RectF();

        private float width;
        private float height;
        private float downX;
        private float downY;
        private boolean controlConsumed;
        private long stateChangedAt;
        private RunnerGame.State lastState;

        OverlayView(Context context) {
            super(context);
            setWillNotDraw(false);
            setBackgroundColor(Color.TRANSPARENT);
            setContentDescription("Fraise Runner 3D. Cinq voies. Glisse pour changer de voie et touche pour sauter.");
        }

        @Override
        protected void onSizeChanged(int newWidth, int newHeight, int oldWidth, int oldHeight) {
            super.onSizeChanged(newWidth, newHeight, oldWidth, oldHeight);
            width = newWidth;
            height = newHeight;
            float buttonSize = Math.min(width * 0.12f, height * 0.065f);
            float top = height * 0.035f;
            pauseButton.set(width * 0.04f, top, width * 0.04f + buttonSize, top + buttonSize);
            soundButton.set(width * 0.96f - buttonSize, top, width * 0.96f, top + buttonSize);
            restartButton.set(width * 0.20f, height * 0.60f, width * 0.80f, height * 0.68f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            RunnerGame.State state = game.getState();
            long now = SystemClock.uptimeMillis();
            if (state != lastState) {
                lastState = state;
                stateChangedAt = now;
            }
            if (state == RunnerGame.State.RUNNING || state == RunnerGame.State.PAUSED) {
                drawHud(canvas);
            } else if (state == RunnerGame.State.READY) {
                drawReady(canvas, now);
            } else if (state == RunnerGame.State.INTRO) {
                drawIntro(canvas);
            }
            if (state == RunnerGame.State.PAUSED) {
                drawPause(canvas);
            } else if (state == RunnerGame.State.GAME_OVER) {
                drawGameOver(canvas);
            }
            drawSoundButton(canvas);
        }

        private void drawIntro(Canvas canvas) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(45, 48, 25, 12));
            canvas.drawRect(0f, 0f, width, height, paint);
            paint.setColor(Color.argb(145, 48, 25, 12));
            canvas.drawRect(0f, 0f, width, height * 0.09f, paint);
            canvas.drawRect(0f, height * 0.91f, width, height, paint);
            String message = game.getIntroTime() < 1.4f
                    ? "Le verre se renverse…"
                    : game.getIntroTime() < 3.2f ? "L’eau arrive !" : "Fuyez !";
            drawFitText(canvas, message, width * 0.5f, height * 0.16f,
                    sp(28), width * 0.84f, Color.WHITE, Paint.Align.CENTER, true, true);
            if (game.getIntroTime() > 2.4f) {
                drawFitText(canvas, "La vague vous suit", width * 0.5f, height * 0.84f,
                        sp(19), width * 0.80f, Color.rgb(231, 247, 255),
                        Paint.Align.CENTER, true, true);
            }
        }

        private void drawReady(Canvas canvas, long now) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(65, 48, 25, 12));
            canvas.drawRect(0f, 0f, width, height, paint);
            drawFitText(canvas, "FRAISE RUNNER", width * 0.5f, height * 0.17f,
                    width * 0.13f, width * 0.88f, Color.WHITE, Paint.Align.CENTER, true, true);
            drawFitText(canvas, "3D  •  5 VOIES  •  FUYEZ L’EAU", width * 0.5f, height * 0.225f,
                    sp(18), width * 0.88f, Color.rgb(255, 239, 196), Paint.Align.CENTER, true, true);

            int alpha = Math.round(190f + 65f * (float) Math.sin(now / 220f));
            drawFitText(canvas, "TOUCHE POUR COURIR", width * 0.5f, height * 0.59f,
                    sp(23), width * 0.86f, Color.argb(alpha, 255, 255, 255),
                    Paint.Align.CENTER, true, true);
            panel.set(width * 0.06f, height * 0.68f, width * 0.94f, height * 0.87f);
            drawPanel(canvas, panel);
            drawFitText(canvas, "Glisse ← → pour changer de voie", width * 0.5f, height * 0.735f,
                    sp(18), width * 0.80f, Color.rgb(78, 45, 24), Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Touche ou glisse ↑ pour sauter", width * 0.5f, height * 0.785f,
                    sp(18), width * 0.80f, Color.rgb(78, 45, 24), Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Attrape l’or  •  Évite les caisses", width * 0.5f, height * 0.835f,
                    sp(16), width * 0.80f, Color.rgb(155, 92, 25), Paint.Align.CENTER, true, false);
        }

        private void drawHud(Canvas canvas) {
            drawPauseButton(canvas);
            String score = String.valueOf(game.getCoinCount());
            float scoreSize = sp(46);
            paint.setTextSize(scoreSize);
            paint.setTypeface(boldTypeface);
            float scoreWidth = paint.measureText(score);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.rgb(255, 217, 90));
            canvas.drawCircle(width * 0.5f - scoreWidth * 0.5f - sp(22), height * 0.083f,
                    sp(13), paint);
            paint.setColor(Color.rgb(184, 126, 20));
            canvas.drawCircle(width * 0.5f - scoreWidth * 0.5f - sp(22), height * 0.083f,
                    sp(13), paint);
            paint.setColor(Color.rgb(255, 217, 90));
            canvas.drawCircle(width * 0.5f - scoreWidth * 0.5f - sp(22), height * 0.083f,
                    sp(10), paint);
            drawFitText(canvas, score, width * 0.5f, height * 0.11f,
                    scoreSize, width * 0.30f, Color.WHITE, Paint.Align.CENTER, true, true);
            drawFitText(canvas, "RECORD  " + bestCoins, width * 0.5f, height * 0.155f,
                    sp(15), width * 0.42f, Color.rgb(78, 45, 24), Paint.Align.CENTER, true, false);
        }

        private void drawPause(Canvas canvas) {
            drawDarkOverlay(canvas);
            panel.set(width * 0.10f, height * 0.35f, width * 0.90f, height * 0.65f);
            drawPanel(canvas, panel);
            drawFitText(canvas, "PAUSE", width * 0.5f, height * 0.45f,
                    sp(40), width * 0.70f, Color.rgb(78, 45, 24), Paint.Align.CENTER, true, false);
            drawFitText(canvas, game.getCoinCount() + " pièces", width * 0.5f, height * 0.53f,
                    sp(24), width * 0.70f, Color.rgb(184, 126, 20), Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Touche pour reprendre", width * 0.5f, height * 0.60f,
                    sp(17), width * 0.72f, Color.rgb(78, 45, 24), Paint.Align.CENTER, false, false);
        }

        private void drawGameOver(Canvas canvas) {
            drawDarkOverlay(canvas);
            panel.set(width * 0.08f, height * 0.27f, width * 0.92f, height * 0.77f);
            drawPanel(canvas, panel);
            drawFitText(canvas, "TERMINÉ", width * 0.5f, height * 0.36f,
                    sp(42), width * 0.74f, Color.rgb(78, 45, 24), Paint.Align.CENTER, true, false);
            if (game.getCoinCount() > roundStartBest && game.getCoinCount() > 0) {
                drawFitText(canvas, "NOUVEAU RECORD !", width * 0.5f, height * 0.425f,
                        sp(17), width * 0.74f, Color.rgb(184, 126, 20), Paint.Align.CENTER, true, false);
            }
            drawFitText(canvas, game.getCoinCount() + " pièces dorées", width * 0.5f, height * 0.49f,
                    sp(30), width * 0.74f, Color.rgb(184, 126, 20), Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Record : " + bestCoins, width * 0.5f, height * 0.555f,
                    sp(18), width * 0.74f, Color.rgb(78, 45, 24), Paint.Align.CENTER, false, false);
            buttonPaint.setStyle(Paint.Style.FILL);
            buttonPaint.setColor(Color.rgb(211, 74, 75));
            canvas.drawRoundRect(restartButton, height * 0.025f, height * 0.025f, buttonPaint);
            drawFitText(canvas, "REJOUER", restartButton.centerX(), height * 0.655f,
                    sp(21), restartButton.width() * 0.85f, Color.WHITE, Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Touche pour recommencer", width * 0.5f, height * 0.725f,
                    sp(15), width * 0.74f, Color.rgb(105, 75, 50), Paint.Align.CENTER, false, false);
        }

        private void drawDarkOverlay(Canvas canvas) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(115, 48, 25, 12));
            canvas.drawRect(0f, 0f, width, height, paint);
        }

        private void drawPanel(Canvas canvas, RectF bounds) {
            buttonPaint.setStyle(Paint.Style.FILL);
            buttonPaint.setColor(Color.argb(240, 255, 250, 238));
            canvas.drawRoundRect(bounds, width * 0.06f, width * 0.06f, buttonPaint);
        }

        private void drawPauseButton(Canvas canvas) {
            drawButtonBackground(canvas, pauseButton);
            float centerX = pauseButton.centerX();
            float centerY = pauseButton.centerY();
            float size = pauseButton.width();
            buttonPaint.setColor(Color.rgb(78, 45, 24));
            buttonPaint.setStyle(Paint.Style.FILL);
            if (game.getState() == RunnerGame.State.PAUSED) {
                path.reset();
                path.moveTo(centerX - size * 0.10f, centerY - size * 0.18f);
                path.lineTo(centerX + size * 0.20f, centerY);
                path.lineTo(centerX - size * 0.10f, centerY + size * 0.18f);
                path.close();
                canvas.drawPath(path, buttonPaint);
            } else {
                temporaryLeft.set(centerX - size * 0.16f, centerY - size * 0.18f,
                        centerX - size * 0.05f, centerY + size * 0.18f);
                temporaryRight.set(centerX + size * 0.05f, centerY - size * 0.18f,
                        centerX + size * 0.16f, centerY + size * 0.18f);
                canvas.drawRoundRect(temporaryLeft, size * 0.025f, size * 0.025f, buttonPaint);
                canvas.drawRoundRect(temporaryRight, size * 0.025f, size * 0.025f, buttonPaint);
            }
        }

        private void drawSoundButton(Canvas canvas) {
            drawButtonBackground(canvas, soundButton);
            float centerX = soundButton.centerX();
            float centerY = soundButton.centerY();
            float size = soundButton.width();
            buttonPaint.setStyle(Paint.Style.FILL);
            buttonPaint.setColor(Color.rgb(78, 45, 24));
            temporaryLeft.set(centerX - size * 0.22f, centerY - size * 0.09f,
                    centerX - size * 0.08f, centerY + size * 0.09f);
            canvas.drawRect(temporaryLeft, buttonPaint);
            path.reset();
            path.moveTo(centerX - size * 0.08f, centerY - size * 0.09f);
            path.lineTo(centerX + size * 0.10f, centerY - size * 0.24f);
            path.lineTo(centerX + size * 0.10f, centerY + size * 0.24f);
            path.lineTo(centerX - size * 0.08f, centerY + size * 0.09f);
            path.close();
            canvas.drawPath(path, buttonPaint);
            buttonPaint.setStyle(Paint.Style.STROKE);
            buttonPaint.setStrokeWidth(Math.max(2f, size * 0.035f));
            buttonPaint.setStrokeCap(Paint.Cap.ROUND);
            if (soundEnabled) {
                temporaryRight.set(centerX - size * 0.02f, centerY - size * 0.20f,
                        centerX + size * 0.30f, centerY + size * 0.20f);
                canvas.drawArc(temporaryRight, -55f, 110f, false, buttonPaint);
            } else {
                buttonPaint.setColor(Color.rgb(211, 74, 75));
                canvas.drawLine(centerX + size * 0.15f, centerY - size * 0.18f,
                        centerX + size * 0.34f, centerY + size * 0.18f, buttonPaint);
                canvas.drawLine(centerX + size * 0.34f, centerY - size * 0.18f,
                        centerX + size * 0.15f, centerY + size * 0.18f, buttonPaint);
            }
            buttonPaint.setStyle(Paint.Style.FILL);
        }

        private void drawButtonBackground(Canvas canvas, RectF bounds) {
            buttonPaint.setStyle(Paint.Style.FILL);
            buttonPaint.setColor(Color.argb(205, 255, 250, 238));
            canvas.drawCircle(bounds.centerX(), bounds.centerY(), bounds.width() * 0.5f, buttonPaint);
        }

        private void drawFitText(
                Canvas canvas,
                String text,
                float x,
                float y,
                float preferredSize,
                float maxWidth,
                int color,
                Paint.Align align,
                boolean bold,
                boolean shadow
        ) {
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(align);
            paint.setTypeface(bold ? boldTypeface : regularTypeface);
            paint.setTextSize(preferredSize);
            float measuredWidth = paint.measureText(text);
            float size = measuredWidth > maxWidth && measuredWidth > 0f
                    ? preferredSize * maxWidth / measuredWidth
                    : preferredSize;
            paint.setTextSize(size);
            if (shadow) {
                paint.setColor(Color.argb(120, 48, 25, 12));
                canvas.drawText(text, x, y + size * 0.055f, paint);
            }
            paint.setColor(color);
            canvas.drawText(text, x, y, paint);
        }

        private float sp(float value) {
            return value * getResources().getDisplayMetrics().scaledDensity;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                controlConsumed = false;
                if (soundButton.contains(downX, downY)) {
                    controlConsumed = true;
                    toggleSound();
                    return true;
                }
                RunnerGame.State state = game.getState();
                if ((state == RunnerGame.State.RUNNING || state == RunnerGame.State.PAUSED)
                        && pauseButton.contains(downX, downY)) {
                    controlConsumed = true;
                    togglePause();
                    return true;
                }
                return true;
            }
            if (action != MotionEvent.ACTION_UP) {
                return true;
            }
            if (controlConsumed) {
                controlConsumed = false;
                performClick();
                return true;
            }

            float deltaX = event.getX() - downX;
            float deltaY = event.getY() - downY;
            float touchSlop = 24f * getResources().getDisplayMetrics().density;
            RunnerGame.State state = game.getState();
            if (state == RunnerGame.State.GAME_OVER) {
                if (SystemClock.uptimeMillis() - stateChangedAt > 800L) {
                    startOrJump();
                }
            } else if (state == RunnerGame.State.READY) {
                startOrJump();
            } else if (state == RunnerGame.State.PAUSED) {
                togglePause();
            } else if (state == RunnerGame.State.RUNNING) {
                if (Math.abs(deltaX) > touchSlop && Math.abs(deltaX) > Math.abs(deltaY)) {
                    changeLane(deltaX > 0f ? 1 : -1);
                } else if (deltaY < -touchSlop && Math.abs(deltaY) > Math.abs(deltaX)) {
                    startOrJump();
                } else if (Math.abs(deltaX) < touchSlop && Math.abs(deltaY) < touchSlop) {
                    startOrJump();
                }
            }
            performClick();
            return true;
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
