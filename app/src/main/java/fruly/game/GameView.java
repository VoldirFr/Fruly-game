package fruly.game;

import fruly.game.MatchaProduct.Kind;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.opengl.GLSurfaceView;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

@SuppressLint("ViewConstructor")
public class GameView extends FrameLayout implements RunnerRenderer.EventListener {
    interface HostListener {
        void onMenuRequested();
    }

    private final RunnerGame game = new RunnerGame();
    private final PlayerProfile playerProfile;
    private final HostListener hostListener;
    private final GLSurfaceView glView;
    private final RunnerRenderer renderer;
    private final OverlayView overlay;
    private final Typeface regularTypeface = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface boldTypeface = Typeface.create("sans-serif-black", Typeface.BOLD);

    private GameSound sound;
    private volatile int bestSteps;
    private volatile int playerCoins;
    private volatile boolean soundEnabled;
    private int roundStartBestSteps;

    GameView(Context context, PlayerProfile playerProfile, HostListener hostListener) {
        super(context);
        this.playerProfile = playerProfile;
        this.hostListener = hostListener;
        game.setStackedFeet(playerProfile.getSelectedSkin()==SkinCatalog.Id.PASSION_FRUIT);
        game.setBonusLevels(playerProfile.bonusLevel(Kind.MATCHA), playerProfile.bonusLevel(Kind.BUCKET),
                playerProfile.bonusLevel(Kind.VEGAN), playerProfile.bonusLevel(Kind.NO_SUGAR),
                playerProfile.bonusLevel(Kind.FREEZE),playerProfile.bonusLevel(Kind.FLIGHT));
        setFocusable(true);
        setKeepScreenOn(true);
        bestSteps = playerProfile.getBestSteps();
        playerCoins = playerProfile.getCoins();
        roundStartBestSteps = bestSteps;
        soundEnabled = playerProfile.isSoundEnabled();
        sound = new GameSound(context, soundEnabled);

        renderer = new RunnerRenderer(game, this, playerProfile.getSelectedSkin(), context.getResources());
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
        playerProfile.addCoins(count);
        playerCoins = playerProfile.getCoins();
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
        playerProfile.recordSteps(game.getStepCount());
        bestSteps = playerProfile.getBestSteps();
        playerCoins = playerProfile.getCoins();
        overlay.post(() -> {
            overlay.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            overlay.invalidate();
        });
    }

    @Override
    public void onStateChanged() {
        overlay.post(overlay::invalidate);
    }

    void refreshSkin() {
        SkinCatalog.Id selected = playerProfile.getSelectedSkin();
        glView.queueEvent(() -> {
            game.setStackedFeet(selected==SkinCatalog.Id.PASSION_FRUIT);
            renderer.setPlayerSkin(selected);
        });
    }

    void setMenuPreview(boolean menuPreview) {
        overlay.setVisibility(menuPreview ? View.GONE : View.VISIBLE);
        overlay.setEnabled(!menuPreview);
        glView.setEnabled(!menuPreview);
    }

    void startIntro() {
        setMenuPreview(false);
        roundStartBestSteps = bestSteps;
        glView.queueEvent(game::startIntro);
        if (sound != null) {
            sound.playFlap();
        }
        overlay.invalidate();
    }

    private void startOrJump() {
        RunnerGame.State state = game.getState();
        if (state == RunnerGame.State.READY || game.resultsReady()) {
            startIntro();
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

    private void startChargedJump() {
        if (game.getState() == RunnerGame.State.RUNNING) {
            glView.queueEvent(game::startJumpCharge);
            if (sound != null) {
                sound.playFlap();
            }
        }
    }

    private void endChargedJump() {
        glView.queueEvent(game::endJumpCharge);
    }

    private void slideDown() {
        if (game.getState() == RunnerGame.State.RUNNING) {
            glView.queueEvent(game::slideDown);
            if (sound != null) {
                sound.playClick();
            }
        }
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
        playerProfile.setSoundEnabled(soundEnabled);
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
        private final RectF menuButton = new RectF();
        private final RectF panel = new RectF();
        private final RectF temporaryLeft = new RectF();
        private final RectF temporaryRight = new RectF();

        private float width;
        private float height;
        private float downX;
        private float downY;
        private boolean controlConsumed;
        private boolean jumpDragging;
        private boolean downDragging;
        private boolean restarting;
        private boolean menuRequested;


        OverlayView(Context context) {
            super(context);
            setWillNotDraw(false);
            setBackgroundColor(Color.TRANSPARENT);
            setContentDescription("La course aux Früly. Trois voies. Glisse pour changer de voie. Glisse vers le haut pour sauter et maintiens pour sauter plus haut. Glisse vers le bas pour descendre vite ou faire une roulade. À la fin, choisis Rejouer ou Menu principal.");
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
            restartButton.set(width * 0.10f, height * 0.64f, width * 0.48f, height * 0.72f);
            menuButton.set(width * 0.52f, height * 0.64f, width * 0.90f, height * 0.72f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
            RunnerGame.State state = game.getState();
            if (restarting && state == RunnerGame.State.GAME_OVER) {
                postInvalidateOnAnimation();
                return;
            }
            restarting = false;
            if (state == RunnerGame.State.GAME_OVER && !game.resultsReady()) {
                postInvalidateOnAnimation();
                return;
            }
            if (state == RunnerGame.State.RUNNING || state == RunnerGame.State.PAUSED) {
                drawHud(canvas);
            }
            if (state == RunnerGame.State.PAUSED) {
                drawPause(canvas);
            } else if (state == RunnerGame.State.GAME_OVER) {
                drawGameOver(canvas);
            }
            drawSoundButton(canvas);
            if (state == RunnerGame.State.RUNNING) {
                postInvalidateOnAnimation();
            }
        }

        private String coinLabel(int amount) {
            return getResources().getQuantityString(R.plurals.menu_coins_plural, amount, amount);
        }

        private void drawHud(Canvas canvas) {
            float bucketTime = game.getBucketTime();
            float matchaTime = game.getMatchaEffectTime();
            int vegan=game.veganSeconds();
            int sugar=game.sugarSeconds();
            int ice=game.freezeSeconds(), flight=game.flightSeconds();
            float extra=(ice>0?.035f:0)+(flight>0?.035f:0);
            float bottom = .205f + (sugar>0?.035f:0f) + (vegan>0 ? .035f:0f) + (matchaTime>0 ? .035f:0f) + (bucketTime>0 ? .035f:0f);
            buttonPaint.setStyle(Paint.Style.FILL);
            buttonPaint.setColor(0xe3134939);
            canvas.drawRoundRect(width*.20f,height*.022f,width*.80f,
                    height*(bottom+extra),width*.064f,width*.064f,buttonPaint);
            drawPauseButton(canvas);
            drawFitText(canvas, game.getStepCount() + " PAS", width * 0.5f, height * 0.11f,
                    sp(46), width * 0.50f, Color.WHITE, Paint.Align.CENTER, true, true);
            drawFitText(canvas, "RECORD  " + bestSteps + " PAS", width * 0.5f, height * 0.155f,
                    sp(15), width * 0.46f, OrchardStyle.CREAM, Paint.Align.CENTER, true, true);
            drawFitText(canvas, "COMPTE  " + coinLabel(playerCoins).toUpperCase(java.util.Locale.FRENCH), width * 0.5f, height * 0.19f,
                    sp(16), width * 0.52f, 0xffffdb79, Paint.Align.CENTER, true, true);
            if (matchaTime > 0f) {
                drawFitText(canvas, "MATCHA  " + (int) Math.ceil(matchaTime) + " s",
                        width * 0.5f, height * 0.225f, sp(18), width * 0.52f,
                        0xff97ffc0, Paint.Align.CENTER, true, true);
            }
            if (bucketTime > 0) {
                drawFitText(canvas,"SEAU  " + (int)Math.ceil(bucketTime) + " s",
                        width*.5f,height*(bottom-.015f-(vegan>0?.035f:0f)-(sugar>0?.035f:0f)),sp(18),width*.52f,
                        0xffffce7b,Paint.Align.CENTER,true,true);
            }
            if (vegan>0) {
                drawFitText(canvas,"VEGAN " + MatchaProduct.multiplier(game.veganLevel()) + "  " + vegan + " s",
                        width*.5f,height*(bottom-.015f-(sugar>0?.035f:0f)),sp(18),width*.52f,
                        0xffd5ff78,Paint.Align.CENTER,true,true);
            }
            if (sugar>0) {
                drawFitText(canvas,"SANS SUCRE  " + sugar + " s",width*.5f,height*(bottom-.015f),
                        sp(18),width*.52f,0xff99ecff,Paint.Align.CENTER,true,true);
            }
            if(ice>0) drawFitText(canvas,"GIVRE  "+ice+" s",width*.5f,height*(bottom+.020f),
                    sp(18),width*.52f,0xff85edff,Paint.Align.CENTER,true,true);
            if(flight>0) drawFitText(canvas,"VOL  "+flight+" s",width*.5f,height*(bottom+extra-.015f),
                    sp(18),width*.52f,0xffffbdff,Paint.Align.CENTER,true,true);
            bottom+=extra;
            int waveWarning = game.getWaveWarning();
            String cue=game.getKitchenWarning();
            if (waveWarning != 0 || cue!=null) {
                boolean wall = waveWarning == 2;
                int safe = game.getSafeLane();
                String message = waveWarning==0 ? cue : !wall ? "SAUTE !" : safe == 0 ? "← VOIE GAUCHE" : "VOIE DROITE →";
                float warningY = height*(bottom+.057f);
                buttonPaint.setStyle(Paint.Style.FILL);
                buttonPaint.setColor(wall ? OrchardStyle.BERRY : OrchardStyle.PINE);
                canvas.drawRoundRect(width*.115f,warningY-height*.042f,width*.885f,
                        warningY+height*.018f,height*.03f,height*.03f,buttonPaint);
                drawFitText(canvas,message,width*.5f,warningY,Math.min(sp(22),height*.038f),
                        width*.70f,OrchardStyle.CREAM,Paint.Align.CENTER,true,false);
            }
        }

        private void drawPause(Canvas canvas) {
            drawDarkOverlay(canvas);
            panel.set(width * 0.10f, height * 0.35f, width * 0.90f, height * 0.68f);
            drawPanel(canvas, panel);
            drawFitText(canvas, "PAUSE", width * 0.5f, height * 0.44f,
                    sp(40), width * 0.70f, OrchardStyle.INK, Paint.Align.CENTER, true, false);
            drawFitText(canvas, game.getStepCount() + " pas", width * 0.5f, height * 0.52f,
                    sp(24), width * 0.70f, OrchardStyle.INK, Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Compte : " + coinLabel(playerCoins), width * 0.5f, height * 0.58f,
                    sp(18), width * 0.70f, OrchardStyle.HONEY, Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Touche pour reprendre", width * 0.5f, height * 0.64f,
                    sp(17), width * 0.72f, OrchardStyle.INK, Paint.Align.CENTER, false, false);
        }

        private void drawGameOver(Canvas canvas) {
            drawDarkOverlay(canvas);
            panel.set(width * 0.08f, height * 0.25f, width * 0.92f, height * 0.79f);
            drawPanel(canvas, panel);
            drawFitText(canvas, "TERMINÉ", width * 0.5f, height * 0.34f,
                    sp(42), width * 0.74f, OrchardStyle.INK, Paint.Align.CENTER, true, false);
            if (game.getStepCount() > roundStartBestSteps && game.getStepCount() > 0) {
                drawFitText(canvas, "NOUVEAU RECORD !", width * 0.5f, height * 0.40f,
                        sp(17), width * 0.74f, OrchardStyle.HONEY, Paint.Align.CENTER, true, false);
            }
            drawFitText(canvas, game.getStepCount() + " pas", width * 0.5f, height * 0.47f,
                    sp(30), width * 0.74f, OrchardStyle.INK, Paint.Align.CENTER, true, false);
            drawFitText(canvas, "+" + coinLabel(game.getCoinCount()), width * 0.5f, height * 0.535f,
                    sp(22), width * 0.74f, OrchardStyle.HONEY, Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Compte : " + playerCoins + "  •  Record : " + bestSteps + " pas",
                    width * 0.5f, height * 0.585f, sp(16), width * 0.76f,
                    OrchardStyle.INK, Paint.Align.CENTER, false, false);
            buttonPaint.setStyle(Paint.Style.FILL);
            buttonPaint.setColor(OrchardStyle.BERRY);
            canvas.drawRoundRect(restartButton, height * 0.025f, height * 0.025f, buttonPaint);
            drawFitText(canvas, "REJOUER", restartButton.centerX(), restartButton.centerY() + sp(7f),
                    sp(20), restartButton.width() * 0.88f, Color.WHITE, Paint.Align.CENTER, true, false);
            buttonPaint.setColor(OrchardStyle.LEAF);
            canvas.drawRoundRect(menuButton, height * 0.025f, height * 0.025f, buttonPaint);
            drawFitText(canvas, "MENU PRINCIPAL", menuButton.centerX(), menuButton.centerY() + sp(7f),
                    sp(18), menuButton.width() * 0.90f, Color.WHITE, Paint.Align.CENTER, true, false);
            drawFitText(canvas, "Choisis une action", width * 0.5f, height * 0.76f,
                    sp(15), width * 0.74f, OrchardStyle.PINE, Paint.Align.CENTER, false, false);
        }

        private void drawDarkOverlay(Canvas canvas) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(115, 13, 52, 40));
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
            buttonPaint.setColor(OrchardStyle.INK);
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
            buttonPaint.setColor(OrchardStyle.INK);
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
                buttonPaint.setColor(OrchardStyle.BERRY);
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
                paint.setColor(Color.argb(120, 13, 52, 40));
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
            float deltaX = event.getX() - downX;
            float deltaY = event.getY() - downY;
            float touchSlop = 16f * getResources().getDisplayMetrics().density;
            if (game.getState()==RunnerGame.State.GAME_OVER && !game.resultsReady()) return true;
            if (action == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                controlConsumed = false;
                jumpDragging = false;
                downDragging = false;
                menuRequested = false;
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
                if (game.resultsReady() && restartButton.contains(downX, downY)) {
                    controlConsumed = true;
                    if (!restarting) {
                        restarting = true;
                        invalidate();
                        startIntro();
                    }
                    return true;
                }
                if (game.resultsReady() && menuButton.contains(downX, downY)) {
                    controlConsumed = true;
                    menuRequested = true;
                    return true;
                }
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                if (controlConsumed || jumpDragging || downDragging
                        || game.getState() != RunnerGame.State.RUNNING) return true;
                if (Math.abs(deltaX) > touchSlop && Math.abs(deltaX) > Math.abs(deltaY)) {
                    // Consume this swipe now so ACTION_UP cannot move a second lane.
                    controlConsumed = true;
                    changeLane(deltaX > 0f ? 1 : -1);
                } else if (deltaY < -touchSlop) {
                    jumpDragging = true;
                    startChargedJump();
                } else if (deltaY > touchSlop) {
                    downDragging = true;
                    slideDown();
                }
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                if (jumpDragging) {
                    jumpDragging = false;
                    endChargedJump();
                }
                controlConsumed = false;
                downDragging = false;
                menuRequested = false;
                return true;
            }
            if (action != MotionEvent.ACTION_UP) {
                return true;
            }
            if (downDragging) {
                downDragging = false;
                performClick();
                return true;
            }
            if (jumpDragging) {
                jumpDragging = false;
                endChargedJump();
                performClick();
                return true;
            }
            if (controlConsumed) {
                controlConsumed = false;
                if (menuRequested) {
                    menuRequested = false;
                    hostListener.onMenuRequested();
                }
                performClick();
                return true;
            }

            RunnerGame.State state = game.getState();
            if (state == RunnerGame.State.READY) {
                startOrJump();
            } else if (state == RunnerGame.State.PAUSED) {
                togglePause();
            } else if (state == RunnerGame.State.RUNNING) {
                if (Math.abs(deltaX) > touchSlop && Math.abs(deltaX) > Math.abs(deltaY)) {
                    changeLane(deltaX > 0f ? 1 : -1);
                } else if (deltaY > touchSlop && Math.abs(deltaY) > Math.abs(deltaX)) {
                    slideDown();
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
