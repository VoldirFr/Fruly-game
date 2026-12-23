package fruly.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.Choreographer;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameView extends View implements Choreographer.FrameCallback {
    private enum State {
        READY,
        PLAYING,
        PAUSED,
        GAME_OVER
    }

    private static final String PREFERENCES_NAME = "fruly_game_preferences";
    private static final String BEST_SCORE_KEY = "best_score";
    private static final String SOUND_ENABLED_KEY = "sound_enabled";
    private static final float MAX_FRAME_DELTA = 0.034f;
    private static final int[] SPARK_COLORS = {
            Color.rgb(255, 221, 65),
            Color.rgb(255, 255, 255),
            Color.rgb(239, 73, 78),
            Color.rgb(76, 175, 74)
    };

    private final Paint uiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint buttonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PathAccess pathAccess = new PathAccess();
    private final Random random = new Random();
    private final List<WaterGate> gates = new ArrayList<>();
    private final List<Fruit> fruits = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private final RectF pauseButton = new RectF();
    private final RectF soundButton = new RectF();
    private final RectF restartButton = new RectF();
    private final RectF panelRect = new RectF();
    private final GameRenderer renderer = new GameRenderer();
    private final SharedPreferences preferences;
    private final Typeface regularTypeface = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface boldTypeface = Typeface.create("sans-serif-black", Typeface.BOLD);

    private GameSound sound;
    private Choreographer choreographer;
    private boolean attached;
    private boolean hostPaused;
    private boolean soundEnabled;
    private boolean crashIntoWater;
    private boolean newRecord;
    private long lastFrameNanos;
    private float elapsed;
    private float stateEnteredAt;
    private float width;
    private float height;
    private float groundY;
    private float playerX;
    private float playerY;
    private float playerVelocity;
    private float playerRadius;
    private float shovelSize;
    private float fruitRadius;
    private float gravity;
    private float flapVelocity;
    private float maxFallSpeed;
    private float flapAnimation;
    private float lastGapCenter;
    private int score;
    private int bestScore;
    private int roundStartBest;
    private int gateCounter;
    private State state = State.READY;

    public GameView(Context context) {
        super(context);
        setFocusable(true);
        setKeepScreenOn(true);
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        bestScore = preferences.getInt(BEST_SCORE_KEY, 0);
        soundEnabled = preferences.getBoolean(SOUND_ENABLED_KEY, true);
        sound = new GameSound(context, soundEnabled);
        updateContentDescription();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        attached = true;
        choreographer = Choreographer.getInstance();
        lastFrameNanos = 0L;
        choreographer.postFrameCallback(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        attached = false;
        if (choreographer != null) {
            choreographer.removeFrameCallback(this);
        }
        if (sound != null) {
            sound.release();
            sound = null;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int newWidth, int newHeight, int oldWidth, int oldHeight) {
        super.onSizeChanged(newWidth, newHeight, oldWidth, oldHeight);
        width = newWidth;
        height = newHeight;
        groundY = height * 0.88f;
        playerX = width * 0.23f;
        shovelSize = Math.min(width * 0.24f, height * 0.14f);
        playerRadius = shovelSize * 0.20f;
        fruitRadius = width * 0.034f;
        gravity = height * 1.35f;
        flapVelocity = -height * 0.48f;
        maxFallSpeed = height * 0.95f;

        float buttonSize = Math.min(width * 0.12f, height * 0.065f);
        float buttonTop = height * 0.035f;
        pauseButton.set(
                width * 0.04f,
                buttonTop,
                width * 0.04f + buttonSize,
                buttonTop + buttonSize
        );
        soundButton.set(
                width * 0.96f - buttonSize,
                buttonTop,
                width * 0.96f,
                buttonTop + buttonSize
        );
        restartButton.set(width * 0.20f, height * 0.60f, width * 0.80f, height * 0.68f);
        resetRound();
        setState(State.READY);
    }

    void onHostPause() {
        hostPaused = true;
        lastFrameNanos = 0L;
        if (state == State.PLAYING) {
            setState(State.PAUSED);
        }
    }

    void onHostResume() {
        hostPaused = false;
        lastFrameNanos = 0L;
        if (sound == null) {
            sound = new GameSound(getContext(), soundEnabled);
        }
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!attached) {
            return;
        }
        float delta = 0f;
        if (lastFrameNanos != 0L && frameTimeNanos > lastFrameNanos) {
            delta = Math.min(MAX_FRAME_DELTA, (frameTimeNanos - lastFrameNanos) / 1_000_000_000f);
        }
        lastFrameNanos = frameTimeNanos;
        if (!hostPaused && delta > 0f) {
            elapsed += delta;
            if (state == State.PLAYING) {
                updateGame(delta);
            } else {
                flapAnimation = Math.max(0f, flapAnimation - delta * 4f);
                if (state == State.READY) {
                    playerY = height * 0.44f + (float) Math.sin(elapsed * 2.4f) * height * 0.015f;
                }
            }
            updateEffects(delta);
        }
        postInvalidateOnAnimation();
        choreographer.postFrameCallback(this);
    }

    private void resetRound() {
        gates.clear();
        fruits.clear();
        particles.clear();
        floatingTexts.clear();
        score = 0;
        gateCounter = 0;
        roundStartBest = bestScore;
        newRecord = false;
        crashIntoWater = false;
        playerY = height * 0.44f;
        playerVelocity = 0f;
        flapAnimation = 0f;
        lastGapCenter = 0f;
        spawnGate(width * 1.15f);
        spawnGate(width * 1.15f + gateSpacing());
    }

    private void startGame() {
        resetRound();
        setState(State.PLAYING);
        flap();
    }

    private void flap() {
        if (state != State.PLAYING) {
            return;
        }
        playerVelocity = flapVelocity;
        flapAnimation = 1f;
        if (sound != null) {
            sound.playFlap();
        }
    }

    private void updateGame(float delta) {
        flapAnimation = Math.max(0f, flapAnimation - delta * 4f);
        playerVelocity = GamePhysics.nextVelocity(playerVelocity, gravity, maxFallSpeed, delta);
        playerY = GamePhysics.nextY(playerY, playerVelocity, delta);
        float scrollSpeed = currentScrollSpeed();

        for (WaterGate gate : gates) {
            gate.x -= scrollSpeed * delta;
        }
        for (Fruit fruit : fruits) {
            fruit.x -= scrollSpeed * delta;
        }

        if (!gates.isEmpty() && gates.get(gates.size() - 1).x < width * 1.10f) {
            WaterGate lastGate = gates.get(gates.size() - 1);
            spawnGate(lastGate.x + gateSpacing());
        }

        Iterator<WaterGate> gateIterator = gates.iterator();
        while (gateIterator.hasNext()) {
            WaterGate gate = gateIterator.next();
            if (gate.x + gate.width < -width * 0.10f) {
                gateIterator.remove();
            }
        }
        Iterator<Fruit> fruitIterator = fruits.iterator();
        while (fruitIterator.hasNext()) {
            Fruit fruit = fruitIterator.next();
            if (fruit.collected || fruit.x < -fruitRadius * 2f) {
                fruitIterator.remove();
            }
        }

        if (hitsBoundary() || hitsWater()) {
            gameOver(crashIntoWater);
            return;
        }

        for (Fruit fruit : fruits) {
            if (!fruit.collected && GamePhysics.circleIntersectsCircle(
                    playerX,
                    playerY,
                    playerRadius,
                    fruit.x,
                    currentFruitY(fruit),
                    fruitRadius * 0.82f
            )) {
                collectFruit(fruit);
            }
        }
    }

    private boolean hitsBoundary() {
        if (playerY - playerRadius * 0.75f <= 0f) {
            crashIntoWater = false;
            return true;
        }
        if (playerY + playerRadius * 0.75f >= groundY) {
            crashIntoWater = false;
            return true;
        }
        return false;
    }

    private boolean hitsWater() {
        float hitRadius = playerRadius * 0.78f;
        for (WaterGate gate : gates) {
            float left = gate.x + gate.width * 0.08f;
            float right = gate.x + gate.width * 0.92f;
            float waveMargin = gate.width * 0.02f;
            if (GamePhysics.circleIntersectsRect(
                    playerX,
                    playerY,
                    hitRadius,
                    left,
                    0f,
                    right,
                    gate.gapTop + waveMargin
            )) {
                crashIntoWater = true;
                return true;
            }
            if (GamePhysics.circleIntersectsRect(
                    playerX,
                    playerY,
                    hitRadius,
                    left,
                    gate.gapBottom - waveMargin,
                    right,
                    groundY
            )) {
                crashIntoWater = true;
                return true;
            }
        }
        return false;
    }

    private void gameOver(boolean intoWater) {
        if (state != State.PLAYING) {
            return;
        }
        crashIntoWater = intoWater;
        newRecord = score > roundStartBest && score > 0;
        setState(State.GAME_OVER);
        preferences.edit().putInt(BEST_SCORE_KEY, bestScore).apply();
        if (sound != null) {
            sound.playSplash();
        }
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        spawnCrashParticles(intoWater);
    }

    private void collectFruit(Fruit fruit) {
        fruit.collected = true;
        score++;
        if (score > bestScore) {
            bestScore = score;
            preferences.edit().putInt(BEST_SCORE_KEY, bestScore).apply();
        }
        if (sound != null) {
            sound.playCollect();
        }
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        floatingTexts.add(new FloatingText(fruit.x, currentFruitY(fruit) - fruitRadius, "+1"));
        for (int i = 0; i < 14; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            float speed = width * (0.08f + random.nextFloat() * 0.16f);
            float life = 0.45f + random.nextFloat() * 0.35f;
            particles.add(new Particle(
                    fruit.x,
                    currentFruitY(fruit),
                    (float) Math.cos(angle) * speed,
                    (float) Math.sin(angle) * speed - height * 0.05f,
                    life,
                    width * (0.004f + random.nextFloat() * 0.004f),
                    SPARK_COLORS[i % SPARK_COLORS.length],
                    false
            ));
        }
    }

    private void spawnCrashParticles(boolean intoWater) {
        for (int i = 0; i < 26; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            float speed = width * (0.10f + random.nextFloat() * 0.25f);
            int color = intoWater
                    ? Color.rgb(70 + i % 3 * 35, 180 + i % 2 * 40, 255)
                    : Color.rgb(105, 183, 91);
            particles.add(new Particle(
                    playerX,
                    playerY,
                    (float) Math.cos(angle) * speed,
                    (float) Math.sin(angle) * speed - height * 0.16f,
                    0.55f + random.nextFloat() * 0.40f,
                    width * (0.004f + random.nextFloat() * 0.007f),
                    color,
                    intoWater
            ));
        }
    }

    private void updateEffects(float delta) {
        Iterator<Particle> particleIterator = particles.iterator();
        while (particleIterator.hasNext()) {
            Particle particle = particleIterator.next();
            particle.life -= delta;
            if (particle.life <= 0f) {
                particleIterator.remove();
                continue;
            }
            particle.x += particle.velocityX * delta;
            particle.y += particle.velocityY * delta;
            particle.velocityY += height * (particle.droplet ? 0.90f : 0.15f) * delta;
        }
        Iterator<FloatingText> textIterator = floatingTexts.iterator();
        while (textIterator.hasNext()) {
            FloatingText text = textIterator.next();
            text.life -= delta;
            text.y -= height * 0.09f * delta;
            if (text.life <= 0f) {
                textIterator.remove();
            }
        }
    }

    private void spawnGate(float x) {
        float gapHeight = currentGapHeight();
        float minCenter = gapHeight / 2f + height * 0.07f;
        float maxCenter = groundY - gapHeight / 2f - height * 0.05f;
        float center = height * (0.28f + random.nextFloat() * 0.44f);
        if (lastGapCenter > 0f) {
            center = GamePhysics.clamp(
                    center,
                    lastGapCenter - height * 0.15f,
                    lastGapCenter + height * 0.15f
            );
        }
        center = GamePhysics.clamp(center, minCenter, maxCenter);
        WaterGate gate = new WaterGate(
                x,
                width * 0.17f,
                center,
                gapHeight,
                random.nextInt(1000)
        );
        gates.add(gate);
        lastGapCenter = center;
        gateCounter++;

        float fruitY = center + (random.nextFloat() - 0.5f) * gapHeight * 0.35f;
        addFruit(x + gate.width * 0.50f, fruitY);
        if (gateCounter % 3 == 0) {
            for (int i = 0; i < 3; i++) {
                float bonusX = x + gate.width + gateSpacing() * (0.18f + i * 0.15f);
                float bonusY = center + (float) Math.sin(i * 1.8f) * height * 0.12f;
                bonusY = GamePhysics.clamp(bonusY, height * 0.12f, groundY - height * 0.12f);
                addFruit(bonusX, bonusY);
            }
        }
    }

    private void addFruit(float x, float y) {
        fruits.add(new Fruit(
                x,
                y,
                random.nextFloat() * (float) (Math.PI * 2),
                random.nextInt(4)
        ));
    }

    private float currentFruitY(Fruit fruit) {
        return fruit.y + (float) Math.sin(elapsed * 3f + fruit.phase) * height * 0.008f;
    }

    private float gateSpacing() {
        return width * 0.80f;
    }

    private float currentGapHeight() {
        return height * (0.28f - Math.min(score, 25) * 0.002f);
    }

    private float currentScrollSpeed() {
        return width * (0.38f + Math.min(score, 40) * 0.003f);
    }

    private void setState(State newState) {
        state = newState;
        stateEnteredAt = elapsed;
        updateContentDescription();
    }

    private void updateContentDescription() {
        String description;
        switch (state) {
            case PLAYING:
                description = "Partie en cours. Touche l’écran pour faire voler la pelle.";
                break;
            case PAUSED:
                description = "Jeu en pause. Touche l’écran pour reprendre.";
                break;
            case GAME_OVER:
                description = "Partie terminée. " + score + " fruits. Touche pour rejouer.";
                break;
            case READY:
            default:
                description = "Fruly, la pelle volante. Touche pour commencer et attrape les fruits.";
                break;
        }
        setContentDescription(description);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (width <= 0f || height <= 0f) {
            return;
        }
        renderer.drawBackground(canvas, width, height, groundY, elapsed);
        for (WaterGate gate : gates) {
            if (gate.x + gate.width >= 0f && gate.x <= width) {
                renderer.drawWaterGate(canvas, gate, groundY, elapsed);
            }
        }
        renderer.drawGround(canvas, width, height, groundY);
        for (Fruit fruit : fruits) {
            if (!fruit.collected && fruit.x >= -fruitRadius && fruit.x <= width + fruitRadius) {
                renderer.drawFruit(
                        canvas,
                        fruit,
                        fruit.x,
                        currentFruitY(fruit),
                        fruitRadius,
                        elapsed
                );
            }
        }

        float rotation;
        if (state == State.READY) {
            rotation = -8f + (float) Math.sin(elapsed * 2.4f) * 6f;
        } else if (state == State.GAME_OVER) {
            rotation = 82f;
        } else {
            rotation = GamePhysics.clamp(playerVelocity / maxFallSpeed * 72f, -28f, 78f);
        }
        renderer.drawShovel(
                canvas,
                playerX,
                playerY,
                shovelSize,
                rotation,
                flapAnimation,
                elapsed
        );
        for (Particle particle : particles) {
            renderer.drawParticle(canvas, particle);
        }
        drawFloatingTexts(canvas);

        if (state == State.READY) {
            drawReadyUi(canvas);
        } else {
            drawGameHud(canvas);
            if (state == State.PAUSED) {
                drawPauseOverlay(canvas);
            } else if (state == State.GAME_OVER) {
                drawGameOverOverlay(canvas);
            }
        }
        drawSoundButton(canvas);
    }

    private void drawReadyUi(Canvas canvas) {
        drawText(canvas, "RECORD  " + bestScore, width * 0.5f, height * 0.09f, sp(17),
                Color.rgb(23, 50, 77), Paint.Align.CENTER, true, false);
        drawText(canvas, "FRULY", width * 0.5f, height * 0.21f, width * 0.16f,
                Color.rgb(255, 255, 255), Paint.Align.CENTER, true, true);
        drawText(canvas, "LA PELLE VOLANTE", width * 0.5f, height * 0.265f, sp(20),
                Color.rgb(23, 50, 77), Paint.Align.CENTER, true, false);

        int pulseAlpha = Math.round(190f + 65f * (float) Math.sin(elapsed * 4f));
        drawText(canvas, "TOUCHE POUR VOLER", width * 0.5f, height * 0.64f, sp(23),
                Color.argb(pulseAlpha, 23, 50, 77), Paint.Align.CENTER, true, false);
        float[] fruitPositions = {0.34f, 0.50f, 0.66f};
        for (int i = 0; i < fruitPositions.length; i++) {
            Fruit decorativeFruit = new Fruit(0f, 0f, i * 1.7f, i);
            renderer.drawFruit(
                    canvas,
                    decorativeFruit,
                    width * fruitPositions[i],
                    height * 0.725f,
                    fruitRadius,
                    elapsed
            );
        }
        drawText(canvas, "Attrape les fruits  •  Évite l’eau", width * 0.5f, height * 0.81f, sp(17),
                Color.rgb(23, 50, 77), Paint.Align.CENTER, false, false);
    }

    private void drawGameHud(Canvas canvas) {
        drawPauseButton(canvas);
        drawText(canvas, String.valueOf(score), width * 0.5f, height * 0.105f, sp(48),
                Color.rgb(255, 255, 255), Paint.Align.CENTER, true, true);
        drawText(canvas, "RECORD  " + bestScore, width * 0.5f, height * 0.15f, sp(15),
                Color.rgb(23, 50, 77), Paint.Align.CENTER, true, false);
    }

    private void drawPauseOverlay(Canvas canvas) {
        uiPaint.setStyle(Paint.Style.FILL);
        uiPaint.setColor(Color.argb(105, 12, 38, 56));
        canvas.drawRect(0f, 0f, width, height, uiPaint);
        panelRect.set(width * 0.10f, height * 0.35f, width * 0.90f, height * 0.65f);
        drawPanel(canvas, panelRect);
        drawText(canvas, "PAUSE", width * 0.5f, height * 0.45f, sp(40),
                Color.rgb(23, 50, 77), Paint.Align.CENTER, true, false);
        drawText(canvas, score + " fruits", width * 0.5f, height * 0.53f, sp(24),
                Color.rgb(239, 83, 80), Paint.Align.CENTER, true, false);
        drawText(canvas, "Touche pour reprendre", width * 0.5f, height * 0.60f, sp(17),
                Color.rgb(23, 50, 77), Paint.Align.CENTER, false, false);
    }

    private void drawGameOverOverlay(Canvas canvas) {
        uiPaint.setStyle(Paint.Style.FILL);
        uiPaint.setColor(Color.argb(105, 12, 38, 56));
        canvas.drawRect(0f, 0f, width, height, uiPaint);
        panelRect.set(width * 0.08f, height * 0.27f, width * 0.92f, height * 0.77f);
        drawPanel(canvas, panelRect);
        drawText(canvas, crashIntoWater ? "SPLASH !" : "OUPS !", width * 0.5f, height * 0.36f, sp(42),
                Color.rgb(23, 50, 77), Paint.Align.CENTER, true, false);
        if (newRecord) {
            drawText(canvas, "NOUVEAU RECORD !", width * 0.5f, height * 0.425f, sp(17),
                    Color.rgb(239, 166, 45), Paint.Align.CENTER, true, false);
        }
        drawText(canvas, score + (score > 1 ? " fruits" : " fruit"), width * 0.5f, height * 0.49f, sp(32),
                Color.rgb(239, 83, 80), Paint.Align.CENTER, true, false);
        drawText(canvas, "Record : " + bestScore, width * 0.5f, height * 0.555f, sp(18),
                Color.rgb(23, 50, 77), Paint.Align.CENTER, false, false);

        buttonPaint.setStyle(Paint.Style.FILL);
        buttonPaint.setColor(Color.rgb(239, 83, 80));
        canvas.drawRoundRect(restartButton, height * 0.025f, height * 0.025f, buttonPaint);
        drawText(canvas, "REJOUER", restartButton.centerX(), height * 0.655f, sp(21),
                Color.rgb(255, 255, 255), Paint.Align.CENTER, true, false);
        drawText(canvas, "ou touche n’importe où", width * 0.5f, height * 0.725f, sp(15),
                Color.rgb(75, 96, 112), Paint.Align.CENTER, false, false);
    }

    private void drawPanel(Canvas canvas, RectF bounds) {
        buttonPaint.setStyle(Paint.Style.FILL);
        buttonPaint.setColor(Color.argb(242, 255, 255, 255));
        canvas.drawRoundRect(bounds, width * 0.06f, width * 0.06f, buttonPaint);
        buttonPaint.setStyle(Paint.Style.STROKE);
        buttonPaint.setStrokeWidth(Math.max(2f, width * 0.004f));
        buttonPaint.setColor(Color.argb(180, 255, 255, 255));
        canvas.drawRoundRect(bounds, width * 0.06f, width * 0.06f, buttonPaint);
        buttonPaint.setStyle(Paint.Style.FILL);
    }

    private void drawPauseButton(Canvas canvas) {
        drawButtonBackground(canvas, pauseButton);
        float centerX = pauseButton.centerX();
        float centerY = pauseButton.centerY();
        float size = pauseButton.width();
        buttonPaint.setColor(Color.rgb(23, 50, 77));
        if (state == State.PAUSED) {
            pathAccess.path.reset();
            pathAccess.path.moveTo(centerX - size * 0.10f, centerY - size * 0.18f);
            pathAccess.path.lineTo(centerX + size * 0.20f, centerY);
            pathAccess.path.lineTo(centerX - size * 0.10f, centerY + size * 0.18f);
            pathAccess.path.close();
            canvas.drawPath(pathAccess.path, buttonPaint);
        } else {
            RectF left = pathAccess.left;
            RectF right = pathAccess.right;
            left.set(centerX - size * 0.16f, centerY - size * 0.18f,
                    centerX - size * 0.05f, centerY + size * 0.18f);
            right.set(centerX + size * 0.05f, centerY - size * 0.18f,
                    centerX + size * 0.16f, centerY + size * 0.18f);
            canvas.drawRoundRect(left, size * 0.025f, size * 0.025f, buttonPaint);
            canvas.drawRoundRect(right, size * 0.025f, size * 0.025f, buttonPaint);
        }
    }

    private void drawSoundButton(Canvas canvas) {
        drawButtonBackground(canvas, soundButton);
        float centerX = soundButton.centerX();
        float centerY = soundButton.centerY();
        float size = soundButton.width();
        buttonPaint.setColor(Color.rgb(23, 50, 77));
        RectF speaker = pathAccess.left;
        speaker.set(centerX - size * 0.22f, centerY - size * 0.09f,
                centerX - size * 0.08f, centerY + size * 0.09f);
        canvas.drawRect(speaker, buttonPaint);
        pathAccess.path.reset();
        pathAccess.path.moveTo(centerX - size * 0.08f, centerY - size * 0.09f);
        pathAccess.path.lineTo(centerX + size * 0.10f, centerY - size * 0.24f);
        pathAccess.path.lineTo(centerX + size * 0.10f, centerY + size * 0.24f);
        pathAccess.path.lineTo(centerX - size * 0.08f, centerY + size * 0.09f);
        pathAccess.path.close();
        canvas.drawPath(pathAccess.path, buttonPaint);

        buttonPaint.setStyle(Paint.Style.STROKE);
        buttonPaint.setStrokeWidth(Math.max(2f, size * 0.035f));
        buttonPaint.setStrokeCap(Paint.Cap.ROUND);
        if (soundEnabled) {
            RectF arc = pathAccess.right;
            arc.set(centerX - size * 0.02f, centerY - size * 0.20f,
                    centerX + size * 0.30f, centerY + size * 0.20f);
            canvas.drawArc(arc, -55f, 110f, false, buttonPaint);
        } else {
            buttonPaint.setColor(Color.rgb(239, 83, 80));
            canvas.drawLine(centerX + size * 0.15f, centerY - size * 0.18f,
                    centerX + size * 0.34f, centerY + size * 0.18f, buttonPaint);
            canvas.drawLine(centerX + size * 0.34f, centerY - size * 0.18f,
                    centerX + size * 0.15f, centerY + size * 0.18f, buttonPaint);
        }
        buttonPaint.setStyle(Paint.Style.FILL);
    }

    private void drawButtonBackground(Canvas canvas, RectF bounds) {
        buttonPaint.setStyle(Paint.Style.FILL);
        buttonPaint.setColor(Color.argb(190, 255, 255, 255));
        canvas.drawCircle(bounds.centerX(), bounds.centerY(), bounds.width() * 0.5f, buttonPaint);
    }

    private void drawFloatingTexts(Canvas canvas) {
        for (FloatingText floatingText : floatingTexts) {
            int alpha = Math.round(255f * GamePhysics.clamp(floatingText.life / 0.8f, 0f, 1f));
            drawText(canvas, floatingText.text, floatingText.x, floatingText.y, sp(25),
                    Color.argb(alpha, 255, 221, 65), Paint.Align.CENTER, true, true);
        }
    }

    private void drawText(
            Canvas canvas,
            String text,
            float x,
            float y,
            float size,
            int color,
            Paint.Align align,
            boolean bold,
            boolean shadow
    ) {
        uiPaint.setStyle(Paint.Style.FILL);
        uiPaint.setTextAlign(align);
        uiPaint.setTextSize(size);
        uiPaint.setTypeface(bold ? boldTypeface : regularTypeface);
        if (shadow) {
            uiPaint.setColor(Color.argb(110, 23, 50, 77));
            canvas.drawText(text, x, y + size * 0.055f, uiPaint);
        }
        uiPaint.setColor(color);
        canvas.drawText(text, x, y, uiPaint);
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            float x = event.getX();
            float y = event.getY();
            if (soundButton.contains(x, y)) {
                toggleSound();
                return true;
            }
            if ((state == State.PLAYING || state == State.PAUSED) && pauseButton.contains(x, y)) {
                togglePause();
                return true;
            }
            switch (state) {
                case READY:
                    startGame();
                    break;
                case PLAYING:
                    flap();
                    break;
                case PAUSED:
                    if (!hostPaused) {
                        setState(State.PLAYING);
                        if (sound != null) {
                            sound.playClick();
                        }
                    }
                    break;
                case GAME_OVER:
                    if (elapsed - stateEnteredAt > 0.65f) {
                        startGame();
                    }
                    break;
            }
            return true;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void togglePause() {
        if (state == State.PLAYING) {
            setState(State.PAUSED);
        } else if (state == State.PAUSED && !hostPaused) {
            setState(State.PLAYING);
        }
        if (sound != null) {
            sound.playClick();
        }
    }

    private void toggleSound() {
        soundEnabled = !soundEnabled;
        preferences.edit().putBoolean(SOUND_ENABLED_KEY, soundEnabled).apply();
        if (sound != null) {
            sound.setEnabled(soundEnabled);
            sound.playClick();
        }
    }

    private static final class PathAccess {
        final android.graphics.Path path = new android.graphics.Path();
        final RectF left = new RectF();
        final RectF right = new RectF();
    }
}
