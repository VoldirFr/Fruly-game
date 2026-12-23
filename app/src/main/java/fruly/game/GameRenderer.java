package fruly.game;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

final class GameRenderer {
    private static final float[][] STRAWBERRY_SEEDS = {
            {-0.34f, -0.10f}, {0.02f, -0.18f}, {0.36f, -0.06f},
            {-0.20f, 0.20f}, {0.18f, 0.18f}, {0f, 0.48f}
    };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private LinearGradient skyShader;
    private float shaderWidth;
    private float shaderHeight;
    private float shaderGround;

    GameRenderer() {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
    }

    void drawBackground(Canvas canvas, float width, float height, float groundY, float time) {
        if (skyShader == null
                || shaderWidth != width
                || shaderHeight != height
                || shaderGround != groundY) {
            skyShader = new LinearGradient(
                    0f,
                    0f,
                    0f,
                    groundY,
                    Color.rgb(104, 205, 245),
                    Color.rgb(232, 248, 255),
                    Shader.TileMode.CLAMP
            );
            shaderWidth = width;
            shaderHeight = height;
            shaderGround = groundY;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        paint.setShader(skyShader);
        canvas.drawRect(0f, 0f, width, groundY, paint);
        paint.setShader(null);

        float sunX = width * 0.80f;
        float sunY = height * 0.13f;
        paint.setColor(Color.argb(35, 255, 244, 180));
        canvas.drawCircle(sunX, sunY, width * 0.12f, paint);
        paint.setColor(Color.argb(70, 255, 244, 180));
        canvas.drawCircle(sunX, sunY, width * 0.085f, paint);
        paint.setColor(Color.rgb(255, 239, 173));
        canvas.drawCircle(sunX, sunY, width * 0.060f, paint);

        for (int i = 0; i < 5; i++) {
            float travel = width + width * 0.5f;
            float x = (i * width * 0.29f + time * width * (0.004f + i * 0.0007f)) % travel;
            x -= width * 0.25f;
            float y = height * (0.12f + (i % 3) * 0.075f);
            drawCloud(canvas, x, y, width * (0.065f + (i % 2) * 0.018f), 155 + i * 12);
        }

        path.reset();
        path.moveTo(0f, groundY);
        path.lineTo(0f, groundY - height * 0.09f);
        path.cubicTo(
                width * 0.16f, groundY - height * 0.19f,
                width * 0.30f, groundY - height * 0.05f,
                width * 0.48f, groundY - height * 0.13f
        );
        path.cubicTo(
                width * 0.68f, groundY - height * 0.23f,
                width * 0.82f, groundY - height * 0.06f,
                width, groundY - height * 0.15f
        );
        path.lineTo(width, groundY);
        path.close();
        paint.setColor(Color.rgb(157, 216, 164));
        canvas.drawPath(path, paint);

        path.reset();
        path.moveTo(0f, groundY);
        path.lineTo(0f, groundY - height * 0.045f);
        path.cubicTo(
                width * 0.20f, groundY - height * 0.12f,
                width * 0.37f, groundY - height * 0.02f,
                width * 0.58f, groundY - height * 0.08f
        );
        path.cubicTo(
                width * 0.76f, groundY - height * 0.14f,
                width * 0.90f, groundY - height * 0.03f,
                width, groundY - height * 0.07f
        );
        path.lineTo(width, groundY);
        path.close();
        paint.setColor(Color.rgb(104, 184, 119));
        canvas.drawPath(path, paint);
    }

    private void drawCloud(Canvas canvas, float x, float y, float size, int alpha) {
        paint.setColor(Color.argb(alpha, 255, 255, 255));
        canvas.drawCircle(x, y, size * 0.52f, paint);
        canvas.drawCircle(x + size * 0.55f, y - size * 0.18f, size * 0.68f, paint);
        canvas.drawCircle(x + size * 1.18f, y, size * 0.48f, paint);
        rect.set(x - size * 0.45f, y, x + size * 1.55f, y + size * 0.52f);
        canvas.drawRoundRect(rect, size * 0.26f, size * 0.26f, paint);
    }

    void drawGround(Canvas canvas, float width, float height, float groundY) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(81, 157, 83));
        canvas.drawRect(0f, groundY, width, height, paint);
        paint.setColor(Color.rgb(105, 183, 91));
        canvas.drawRect(0f, groundY, width, groundY + height * 0.022f, paint);
        paint.setColor(Color.rgb(91, 66, 48));
        canvas.drawRect(0f, groundY + height * 0.055f, width, height, paint);
        paint.setColor(Color.rgb(126, 91, 57));
        canvas.drawRect(0f, groundY + height * 0.055f, width, groundY + height * 0.072f, paint);
        line.setColor(Color.argb(90, 39, 105, 49));
        line.setStrokeWidth(Math.max(2f, width * 0.003f));
        for (int i = 0; i < 18; i++) {
            float x = i * width / 17f;
            canvas.drawLine(x, groundY + height * 0.022f, x + width * 0.012f, groundY, line);
        }
    }

    void drawWaterGate(Canvas canvas, WaterGate gate, float groundY, float time) {
        float left = gate.x;
        float right = gate.x + gate.width;
        float amplitude = Math.max(5f, gate.width * 0.055f);
        int steps = 18;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(28, 145, 238));
        path.reset();
        path.moveTo(left, 0f);
        path.lineTo(left, gate.gapTop);
        for (int i = 0; i <= steps; i++) {
            float x = left + gate.width * i / steps;
            float y = gate.gapTop + waveY(i, gate.seed, time, amplitude);
            path.lineTo(x, y);
        }
        path.lineTo(right, 0f);
        path.close();
        canvas.drawPath(path, paint);

        path.reset();
        path.moveTo(left, groundY);
        path.lineTo(left, gate.gapBottom);
        for (int i = 0; i <= steps; i++) {
            float x = left + gate.width * i / steps;
            float y = gate.gapBottom + waveY(i, gate.seed + 31, time, amplitude);
            path.lineTo(x, y);
        }
        path.lineTo(right, groundY);
        path.close();
        canvas.drawPath(path, paint);

        paint.setColor(Color.argb(75, 9, 82, 180));
        canvas.drawRect(left, 0f, left + gate.width * 0.18f, gate.gapTop - amplitude, paint);
        canvas.drawRect(left, gate.gapBottom + amplitude, left + gate.width * 0.18f, groundY, paint);
        paint.setColor(Color.argb(65, 255, 255, 255));
        canvas.drawRect(
                left + gate.width * 0.28f,
                0f,
                left + gate.width * 0.39f,
                gate.gapTop - amplitude,
                paint
        );
        canvas.drawRect(
                left + gate.width * 0.28f,
                gate.gapBottom + amplitude,
                left + gate.width * 0.39f,
                groundY,
                paint
        );

        line.setColor(Color.rgb(135, 226, 255));
        line.setStrokeWidth(Math.max(3f, gate.width * 0.035f));
        path.reset();
        for (int i = 0; i <= steps; i++) {
            float x = left + gate.width * i / steps;
            float y = gate.gapTop + waveY(i, gate.seed, time, amplitude);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        canvas.drawPath(path, line);
        path.reset();
        for (int i = 0; i <= steps; i++) {
            float x = left + gate.width * i / steps;
            float y = gate.gapBottom + waveY(i, gate.seed + 31, time, amplitude);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        canvas.drawPath(path, line);

        paint.setColor(Color.argb(180, 190, 240, 255));
        for (int i = 0; i < 6; i++) {
            float ratio = ((i * 37 + gate.seed * 13) % 100) / 100f;
            float x = left + gate.width * (0.10f + ratio * 0.80f);
            float pulse = (float) Math.sin(time * 4f + i * 1.7f + gate.seed);
            float radius = Math.max(2.5f, gate.width * (0.018f + (i % 2) * 0.009f));
            canvas.drawCircle(x, gate.gapTop + amplitude * (1.2f + pulse * 0.45f), radius, paint);
            canvas.drawCircle(x, gate.gapBottom - amplitude * (1.2f + pulse * 0.45f), radius, paint);
        }
    }

    private float waveY(int step, int seed, float time, float amplitude) {
        return (float) Math.sin(step * 0.82f + time * 5.2f + seed * 0.17f) * amplitude;
    }

    void drawFruit(Canvas canvas, Fruit fruit, float x, float y, float radius, float time) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate((float) Math.sin(time * 2.2f + fruit.phase) * 9f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(45, 255, 255, 255));
        canvas.drawCircle(0f, 0f, radius * 1.35f, paint);
        switch (fruit.type) {
            case Fruit.ORANGE:
                drawOrange(canvas, radius);
                break;
            case Fruit.BANANA:
                drawBanana(canvas, radius);
                break;
            case Fruit.STRAWBERRY:
                drawStrawberry(canvas, radius);
                break;
            case Fruit.APPLE:
            default:
                drawApple(canvas, radius);
                break;
        }
        canvas.restore();
    }

    private void drawApple(Canvas canvas, float radius) {
        line.setColor(Color.rgb(111, 72, 42));
        line.setStrokeWidth(radius * 0.11f);
        canvas.drawLine(0f, -radius * 0.48f, radius * 0.10f, -radius * 0.98f, line);
        path.reset();
        path.moveTo(0f, -radius * 0.48f);
        path.cubicTo(
                -radius * 0.18f, -radius * 0.78f,
                -radius * 0.78f, -radius * 0.82f,
                -radius * 0.88f, -radius * 0.20f
        );
        path.cubicTo(
                -radius * 1.02f, radius * 0.48f,
                -radius * 0.45f, radius * 0.95f,
                0f, radius * 0.78f
        );
        path.cubicTo(
                radius * 0.45f, radius * 0.95f,
                radius * 1.02f, radius * 0.48f,
                radius * 0.88f, -radius * 0.20f
        );
        path.cubicTo(
                radius * 0.78f, -radius * 0.82f,
                radius * 0.18f, -radius * 0.78f,
                0f, -radius * 0.48f
        );
        path.close();
        paint.setColor(Color.rgb(239, 73, 78));
        canvas.drawPath(path, paint);
        line.setColor(Color.rgb(173, 45, 54));
        line.setStrokeWidth(radius * 0.055f);
        canvas.drawPath(path, line);
        drawLeaf(canvas, radius);
        paint.setColor(Color.argb(130, 255, 255, 255));
        canvas.drawCircle(-radius * 0.38f, -radius * 0.20f, radius * 0.13f, paint);
    }

    private void drawOrange(Canvas canvas, float radius) {
        paint.setColor(Color.rgb(255, 166, 45));
        canvas.drawCircle(0f, radius * 0.05f, radius * 0.78f, paint);
        line.setColor(Color.rgb(215, 116, 28));
        line.setStrokeWidth(radius * 0.055f);
        canvas.drawCircle(0f, radius * 0.05f, radius * 0.78f, line);
        paint.setColor(Color.argb(110, 190, 100, 20));
        for (int i = 0; i < 9; i++) {
            float angle = i * 2.4f;
            float distance = radius * (0.20f + (i % 3) * 0.17f);
            canvas.drawCircle(
                    (float) Math.cos(angle) * distance,
                    radius * 0.05f + (float) Math.sin(angle) * distance,
                    radius * 0.025f,
                    paint
            );
        }
        drawLeaf(canvas, radius);
        paint.setColor(Color.argb(125, 255, 255, 255));
        canvas.drawCircle(-radius * 0.28f, -radius * 0.22f, radius * 0.12f, paint);
    }

    private void drawLeaf(Canvas canvas, float radius) {
        path.reset();
        path.moveTo(radius * 0.04f, -radius * 0.72f);
        path.cubicTo(
                radius * 0.20f, -radius * 1.18f,
                radius * 0.78f, -radius * 1.10f,
                radius * 0.72f, -radius * 0.72f
        );
        path.cubicTo(
                radius * 0.52f, -radius * 0.48f,
                radius * 0.20f, -radius * 0.52f,
                radius * 0.04f, -radius * 0.72f
        );
        path.close();
        paint.setColor(Color.rgb(76, 175, 74));
        canvas.drawPath(path, paint);
    }

    private void drawBanana(Canvas canvas, float radius) {
        path.reset();
        path.moveTo(-radius * 0.72f, -radius * 0.55f);
        path.cubicTo(
                -radius * 0.95f, radius * 0.35f,
                -radius * 0.25f, radius * 0.95f,
                radius * 0.78f, radius * 0.35f
        );
        path.cubicTo(
                radius * 0.25f, radius * 0.62f,
                -radius * 0.35f, radius * 0.30f,
                -radius * 0.72f, -radius * 0.55f
        );
        path.close();
        paint.setColor(Color.rgb(255, 221, 65));
        canvas.drawPath(path, paint);
        line.setColor(Color.rgb(207, 164, 35));
        line.setStrokeWidth(radius * 0.055f);
        canvas.drawPath(path, line);
        line.setColor(Color.argb(170, 255, 255, 255));
        line.setStrokeWidth(radius * 0.07f);
        path.reset();
        path.moveTo(-radius * 0.66f, -radius * 0.35f);
        path.cubicTo(
                -radius * 0.72f, radius * 0.30f,
                -radius * 0.20f, radius * 0.68f,
                radius * 0.47f, radius * 0.40f
        );
        canvas.drawPath(path, line);
        paint.setColor(Color.rgb(121, 82, 42));
        canvas.drawCircle(-radius * 0.72f, -radius * 0.55f, radius * 0.09f, paint);
        canvas.drawCircle(radius * 0.78f, radius * 0.35f, radius * 0.09f, paint);
    }

    private void drawStrawberry(Canvas canvas, float radius) {
        path.reset();
        path.moveTo(0f, radius * 0.95f);
        path.cubicTo(
                -radius * 0.25f, radius * 0.75f,
                -radius * 0.85f, radius * 0.25f,
                -radius * 0.72f, -radius * 0.35f
        );
        path.cubicTo(
                -radius * 0.55f, -radius * 0.85f,
                radius * 0.55f, -radius * 0.85f,
                radius * 0.72f, -radius * 0.35f
        );
        path.cubicTo(
                radius * 0.85f, radius * 0.25f,
                radius * 0.25f, radius * 0.75f,
                0f, radius * 0.95f
        );
        path.close();
        paint.setColor(Color.rgb(244, 70, 93));
        canvas.drawPath(path, paint);
        line.setColor(Color.rgb(185, 45, 69));
        line.setStrokeWidth(radius * 0.05f);
        canvas.drawPath(path, line);
        path.reset();
        path.moveTo(-radius * 0.65f, -radius * 0.35f);
        path.lineTo(-radius * 0.25f, -radius * 0.75f);
        path.lineTo(0f, -radius * 0.45f);
        path.lineTo(radius * 0.30f, -radius * 0.85f);
        path.lineTo(radius * 0.65f, -radius * 0.35f);
        path.lineTo(radius * 0.25f, -radius * 0.50f);
        path.lineTo(-radius * 0.25f, -radius * 0.50f);
        path.close();
        paint.setColor(Color.rgb(67, 170, 73));
        canvas.drawPath(path, paint);
        paint.setColor(Color.rgb(255, 224, 128));
        for (float[] seed : STRAWBERRY_SEEDS) {
            canvas.drawCircle(seed[0] * radius, seed[1] * radius, radius * 0.045f, paint);
        }
    }

    void drawShovel(
            Canvas canvas,
            float x,
            float y,
            float size,
            float rotation,
            float flap,
            float time
    ) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(rotation);
        float wingLift = size * (0.10f + flap * 0.22f)
                + (float) Math.sin(time * 17f) * size * 0.055f;

        paint.setColor(Color.rgb(250, 253, 255));
        path.reset();
        path.moveTo(-size * 0.12f, -size * 0.08f);
        path.cubicTo(
                -size * 0.38f, -size * 0.34f,
                -size * 0.68f, -size * 0.30f - wingLift,
                -size * 0.62f, size * 0.02f - wingLift
        );
        path.cubicTo(
                -size * 0.52f, size * 0.20f,
                -size * 0.28f, size * 0.14f,
                -size * 0.12f, size * 0.06f
        );
        path.close();
        canvas.drawPath(path, paint);
        line.setColor(Color.rgb(174, 214, 232));
        line.setStrokeWidth(size * 0.022f);
        canvas.drawPath(path, line);

        path.reset();
        path.moveTo(size * 0.12f, -size * 0.08f);
        path.cubicTo(
                size * 0.38f, -size * 0.34f,
                size * 0.68f, -size * 0.30f - wingLift,
                size * 0.62f, size * 0.02f - wingLift
        );
        path.cubicTo(
                size * 0.52f, size * 0.20f,
                size * 0.28f, size * 0.14f,
                size * 0.12f, size * 0.06f
        );
        path.close();
        paint.setColor(Color.rgb(250, 253, 255));
        canvas.drawPath(path, paint);
        canvas.drawPath(path, line);

        line.setColor(Color.rgb(239, 83, 80));
        line.setStrokeWidth(size * 0.085f);
        path.reset();
        path.moveTo(-size * 0.15f, -size * 0.42f);
        path.lineTo(-size * 0.15f, -size * 0.65f);
        path.quadTo(0f, -size * 0.88f, size * 0.15f, -size * 0.65f);
        path.lineTo(size * 0.15f, -size * 0.42f);
        canvas.drawPath(path, line);

        rect.set(-size * 0.048f, -size * 0.50f, size * 0.048f, size * 0.20f);
        paint.setColor(Color.rgb(173, 107, 63));
        canvas.drawRoundRect(rect, size * 0.025f, size * 0.025f, paint);
        line.setColor(Color.rgb(104, 66, 45));
        line.setStrokeWidth(size * 0.018f);
        canvas.drawRoundRect(rect, size * 0.025f, size * 0.025f, line);

        path.reset();
        path.moveTo(-size * 0.12f, size * 0.05f);
        path.lineTo(-size * 0.30f, size * 0.20f);
        path.quadTo(-size * 0.34f, size * 0.55f, 0f, size * 0.72f);
        path.quadTo(size * 0.34f, size * 0.55f, size * 0.30f, size * 0.20f);
        path.lineTo(size * 0.12f, size * 0.05f);
        path.close();
        paint.setColor(Color.rgb(218, 231, 238));
        canvas.drawPath(path, paint);
        line.setColor(Color.rgb(38, 65, 82));
        line.setStrokeWidth(size * 0.026f);
        canvas.drawPath(path, line);

        path.reset();
        path.moveTo(-size * 0.20f, size * 0.20f);
        path.quadTo(-size * 0.20f, size * 0.47f, -size * 0.04f, size * 0.59f);
        line.setColor(Color.argb(170, 255, 255, 255));
        line.setStrokeWidth(size * 0.035f);
        canvas.drawPath(path, line);

        drawEye(canvas, -size * 0.11f, size * 0.32f, size * 0.060f);
        drawEye(canvas, size * 0.11f, size * 0.32f, size * 0.060f);
        paint.setColor(Color.argb(90, 239, 83, 80));
        canvas.drawCircle(-size * 0.19f, size * 0.43f, size * 0.045f, paint);
        canvas.drawCircle(size * 0.19f, size * 0.43f, size * 0.045f, paint);
        rect.set(-size * 0.10f, size * 0.36f, size * 0.10f, size * 0.55f);
        line.setColor(Color.rgb(38, 65, 82));
        line.setStrokeWidth(size * 0.022f);
        canvas.drawArc(rect, 20f, 140f, false, line);
        canvas.restore();
    }

    private void drawEye(Canvas canvas, float x, float y, float radius) {
        paint.setColor(Color.rgb(255, 255, 255));
        canvas.drawCircle(x, y, radius, paint);
        paint.setColor(Color.rgb(28, 48, 61));
        canvas.drawCircle(x + radius * 0.18f, y + radius * 0.10f, radius * 0.48f, paint);
        paint.setColor(Color.rgb(255, 255, 255));
        canvas.drawCircle(x - radius * 0.12f, y - radius * 0.20f, radius * 0.18f, paint);
    }

    void drawParticle(Canvas canvas, Particle particle) {
        float alpha = GamePhysics.clamp(particle.life / particle.maxLife, 0f, 1f);
        int color = Color.argb(
                Math.round(255f * alpha),
                Color.red(particle.color),
                Color.green(particle.color),
                Color.blue(particle.color)
        );
        paint.setColor(color);
        if (particle.droplet) {
            canvas.drawCircle(particle.x, particle.y, particle.size * (0.5f + alpha * 0.5f), paint);
        } else {
            canvas.drawCircle(particle.x, particle.y, particle.size * alpha, paint);
            line.setColor(color);
            line.setStrokeWidth(Math.max(1f, particle.size * 0.35f));
            canvas.drawLine(
                    particle.x - particle.size * 1.8f * alpha,
                    particle.y,
                    particle.x + particle.size * 1.8f * alpha,
                    particle.y,
                    line
            );
            canvas.drawLine(
                    particle.x,
                    particle.y - particle.size * 1.8f * alpha,
                    particle.x,
                    particle.y + particle.size * 1.8f * alpha,
                    line
            );
        }
    }
}
