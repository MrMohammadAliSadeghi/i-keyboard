package com.ios27.liquidkeyboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;

/**
 * Clean, uniform Apple Liquid Glass optical surface renderer for Android:
 * - Smooth, uniform edge-to-edge translucent glass fill (no hollow centers or inner banding)
 * - Single razor-thin 1.0dp continuous conic-gradient specular rim (zero double borders)
 * - Clean top-arc hairline highlight on the keyboard tray (no thick gray frame on sides/bottom)
 * - Smooth optical lens sheen controlled by Refraction/Lensing (C2 Quintic curve)
 * - Directional light spot responding to touch/pointer position
 * - Touch-originated internal glow ripple clipped cleanly to the rounded key
 */
public class LiquidGlassDrawable extends Drawable {

    public static final class Config {
        public float opacity = 0.22f;       // 0.00 .. 0.90
        public float blurPx = 6f;           // 0 .. 32
        public float refractionPx = 34f;    // 0 .. 70
        public float edge = 0.85f;          // 0.00 .. 1.00
        public float saturate = 1.65f;      // 1.00 .. 2.40
        public float shadow = 0.45f;        // 0.00 .. 1.00
        public int tintColor = Color.WHITE; // RGB tint
        public boolean dark = true;
        public boolean thick = false;
        public boolean frostedCompare = false;
        public float lightAngleDeg = 135f;  // rotates conic rim
        public float lightXFrac = 0.28f;    // 0..1 specular spotlight X
        public float lightYFrac = 0.22f;    // 0..1 specular spotlight Y
        public float appearFactor = 1.0f;   // 0..1 materialize animation
        public boolean topCornersOnly = false;
        public float cornerRadiusPx = 28f;
        public float density = 3f;

        public static Config fromPrefs(KeyboardPrefs prefs, boolean dark, float density, float cornerRadiusDp, boolean topCornersOnly, boolean thick) {
            Config c = new Config();
            c.opacity = prefs.getLgOpacity() / 100f;
            c.blurPx = prefs.getLgBlur();
            c.refractionPx = prefs.getLgRefraction();
            c.edge = prefs.getLgEdge() / 100f;
            c.saturate = prefs.getLgSaturate() / 100f;
            c.shadow = prefs.getLgShadow() / 100f;
            c.tintColor = parseHexSafe(prefs.getLgTintHex(), Color.WHITE);
            c.dark = dark;
            c.thick = thick;
            c.frostedCompare = prefs.isLgFrostedCompare();
            c.topCornersOnly = topCornersOnly;
            c.cornerRadiusPx = cornerRadiusDp * density;
            c.density = density;
            return c;
        }

        public static int parseHexSafe(String hex, int fallback) {
            try {
                if (hex != null && !hex.isEmpty()) return Color.parseColor(hex);
            } catch (Throwable ignored) {}
            return fallback;
        }
    }

    private final Config cfg;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF boundsF = new RectF();
    private final RectF insetF = new RectF();
    private final RectF arcRect = new RectF();
    private final Path shapePath = new Path();
    private final Path rimPath = new Path();
    private final Matrix shaderMatrix = new Matrix();

    private boolean pressed = false;
    private float touchXFrac = 0.5f;
    private float touchYFrac = 0.5f;
    private float rippleProgress = 0f;

    public LiquidGlassDrawable(Config cfg) {
        this.cfg = cfg;
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeCap(Paint.Cap.ROUND);
        rimPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public Config getConfig() {
        return cfg;
    }

    public void setLightState(float angleDeg, float xFrac, float yFrac) {
        cfg.lightAngleDeg = angleDeg;
        cfg.lightXFrac = Math.max(0.05f, Math.min(0.95f, xFrac));
        cfg.lightYFrac = Math.max(0.05f, Math.min(0.95f, yFrac));
        invalidateSelf();
    }

    public void setAppearFactor(float factor) {
        cfg.appearFactor = Math.max(0f, Math.min(1f, factor));
        invalidateSelf();
    }

    public void setTouchRipple(float xFrac, float yFrac, float progress) {
        this.touchXFrac = Math.max(0f, Math.min(1f, xFrac));
        this.touchYFrac = Math.max(0f, Math.min(1f, yFrac));
        this.rippleProgress = Math.max(0f, Math.min(1f, progress));
        invalidateSelf();
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean isP = false;
        if (state != null) {
            for (int s : state) {
                if (s == android.R.attr.state_pressed) {
                    isP = true;
                    break;
                }
            }
        }
        if (isP != pressed) {
            pressed = isP;
            invalidateSelf();
            return true;
        }
        return false;
    }

    private float[] buildRadii(float r) {
        if (cfg.topCornersOnly) {
            return new float[]{r, r, r, r, 0f, 0f, 0f, 0f};
        }
        return new float[]{r, r, r, r, r, r, r, r};
    }

    public static float quinticSmoothstep(float q) {
        float t = Math.max(0f, Math.min(1f, q));
        return t * t * t * (t * (t * 6f - 15f) + 10f);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        int w = b.width();
        int h = b.height();
        if (w <= 1 || h <= 1) return;

        float d = cfg.density;
        float r = Math.min(cfg.cornerRadiusPx, Math.min(w, h) * 0.5f);
        float[] radii = buildRadii(r);

        boundsF.set(b.left, b.top, b.right, b.bottom);
        shapePath.reset();
        shapePath.addRoundRect(boundsF, radii, Path.Direction.CW);

        int tr = Color.red(cfg.tintColor);
        int tg = Color.green(cfg.tintColor);
        int tb = Color.blue(cfg.tintColor);
        float edge = cfg.edge;
        float sh = cfg.shadow;
        float appear = cfg.appearFactor;
        float refNorm = cfg.frostedCompare ? 0f : quinticSmoothstep(Math.max(0f, Math.min(1f, cfg.refractionPx / 70f))) * appear;

        // 1. Clean Subtle Drop Shadow (only on keys, never on tray)
        if (!cfg.topCornersOnly && sh > 0.02f) {
            float dropAlpha = sh * (cfg.dark ? 0.34f : 0.18f) * (pressed ? 0.4f : 1f);
            float shY = Math.max(1f, (cfg.thick ? 2.0f : 1.25f) * d * sh);
            insetF.set(boundsF.left + 0.35f * d, boundsF.top + shY, boundsF.right - 0.35f * d, boundsF.bottom + shY);
            shadowPaint.setStyle(Paint.Style.FILL);
            shadowPaint.setColor(Color.argb(clamp255(dropAlpha * 255f), 0, 0, 0));
            canvas.drawRoundRect(insetF, r, r, shadowPaint);
        }

        // Clip interior strictly to smooth rounded contour
        int save = canvas.save();
        canvas.clipPath(shapePath);

        // 2. Completely Uniform, Edge-to-Edge Translucent Glass Fill (no hollow center!)
        float effOpacity = cfg.opacity;
        if (cfg.thick) effOpacity = Math.min(0.92f, effOpacity + 0.08f);
        if (cfg.frostedCompare) effOpacity = Math.max(effOpacity, 0.34f);
        if (pressed) effOpacity = Math.min(0.96f, effOpacity + (cfg.dark ? 0.16f : 0.12f));

        float satBoost = Math.max(0f, (cfg.saturate - 1.0f) * 0.12f);
        int fillR = clamp255(tr + (cfg.dark ? satBoost * 12f : satBoost * 8f));
        int fillG = clamp255(tg + (cfg.dark ? satBoost * 14f : satBoost * 10f));
        int fillB = clamp255(tb + (cfg.dark ? satBoost * 20f : satBoost * 14f));

        if (cfg.topCornersOnly) {
            // Smooth uniform keyboard tray surface
            if (cfg.dark) {
                int baseR = clamp255(16 + tr * 0.06f);
                int baseG = clamp255(18 + tg * 0.07f);
                int baseB = clamp255(23 + tb * 0.09f);
                float trayAlpha = Math.max(0.36f, Math.min(0.92f, 0.48f + effOpacity * 0.50f));
                fillPaint.setShader(new LinearGradient(
                        boundsF.left, boundsF.top, boundsF.left, boundsF.bottom,
                        Color.argb(clamp255(trayAlpha * 0.94f * 255f), baseR, baseG, baseB),
                        Color.argb(clamp255(trayAlpha * 255f), Math.max(8, baseR - 5), Math.max(9, baseG - 5), Math.max(12, baseB - 5)),
                        Shader.TileMode.CLAMP));
            } else {
                int baseR = clamp255(222 + (tr - 222) * 0.45f);
                int baseG = clamp255(226 + (tg - 226) * 0.45f);
                int baseB = clamp255(234 + (tb - 234) * 0.45f);
                float trayAlpha = Math.max(0.45f, Math.min(0.94f, 0.58f + effOpacity * 0.40f));
                fillPaint.setShader(new LinearGradient(
                        boundsF.left, boundsF.top, boundsF.left, boundsF.bottom,
                        Color.argb(clamp255(trayAlpha * 255f), baseR, baseG, baseB),
                        Color.argb(clamp255(trayAlpha * 255f), Math.max(195, baseR - 8), Math.max(200, baseG - 8), Math.max(208, baseB - 8)),
                        Shader.TileMode.CLAMP));
            }
        } else {
            // Smooth, uniform, consistent key glass fill across the ENTIRE key face
            float topA = Math.min(0.95f, effOpacity * (cfg.dark ? 1.08f : 1.04f));
            float botA = Math.max(0.04f, effOpacity * (cfg.dark ? 0.92f : 0.96f));
            fillPaint.setShader(new LinearGradient(
                    boundsF.left, boundsF.top, boundsF.left, boundsF.bottom,
                    Color.argb(clamp255(topA * 255f), fillR, fillG, fillB),
                    Color.argb(clamp255(botA * 255f), fillR, fillG, fillB),
                    Shader.TileMode.CLAMP));
        }
        canvas.drawRect(boundsF, fillPaint);
        fillPaint.setShader(null);

        // 3. Seamless Smooth Lens Sheen (driven by Refraction — ZERO inner rings or hard bands!)
        if (!cfg.frostedCompare && refNorm > 0.01f && !cfg.topCornersOnly) {
            float glossTop = refNorm * (cfg.dark ? 0.14f : 0.22f);
            float glossBot = refNorm * (cfg.dark ? 0.06f : 0.10f);
            sheenPaint.setShader(new LinearGradient(
                    boundsF.left, boundsF.top, boundsF.right, boundsF.bottom,
                    new int[]{
                            Color.argb(clamp255(glossTop * 255f), 236, 248, 255),
                            Color.TRANSPARENT,
                            Color.argb(clamp255(glossBot * 255f), 245, 238, 255)
                    },
                    new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(boundsF, sheenPaint);
            sheenPaint.setShader(null);
        }

        // 4. Ultra-Soft Directional Specular Spot (smooth radial falloff, zero seam)
        if (!cfg.frostedCompare && edge > 0.02f) {
            float lx = boundsF.left + w * cfg.lightXFrac;
            float ly = boundsF.top + h * cfg.lightYFrac;
            float spotR = Math.max(w, h) * (cfg.topCornersOnly ? 0.65f : 0.85f);
            float spotAlpha = edge * (cfg.topCornersOnly ? 0.07f : 0.12f) * appear;
            sheenPaint.setShader(new RadialGradient(
                    lx, ly, Math.max(1f, spotR),
                    new int[]{
                            Color.argb(clamp255(spotAlpha * 255f), 255, 255, 255),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(boundsF, sheenPaint);
            sheenPaint.setShader(null);
        }

        // 5. Touch Internal Glow Ripple (clean radial glow from exact finger touch point)
        if (!cfg.topCornersOnly && (rippleProgress > 0.01f || pressed)) {
            float rp = pressed ? Math.max(0.55f, rippleProgress) : rippleProgress;
            float rx = boundsF.left + w * touchXFrac;
            float ry = boundsF.top + h * touchYFrac;
            float maxRad = (float) Math.hypot(w, h) * 1.15f;
            float curRad = Math.max(2f, maxRad * rp);
            float fade = pressed ? 1f : (1f - rp * 0.85f);
            ripplePaint.setShader(new RadialGradient(
                    rx, ry, curRad,
                    new int[]{
                            Color.argb(clamp255(0.56f * fade * 255f), 255, 255, 255),
                            Color.argb(clamp255(0.18f * fade * 255f), 255, 255, 255),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.36f, 0.78f}, Shader.TileMode.CLAMP));
            canvas.drawRect(boundsF, ripplePaint);
            ripplePaint.setShader(null);
        }

        canvas.restoreToCount(save);

        // 6. Single Razor-Thin 1.0dp Specular Rim (NO inner rings, NO double line!)
        float rimStroke = Math.max(1f, 1.0f * d);
        float halfStroke = rimStroke * 0.5f;
        rimPaint.setStrokeWidth(rimStroke);

        if (cfg.topCornersOnly) {
            // Tray edge: ONLY a clean, delicate specular hairline along the rounded top edge (open at sides & bottom!)
            if (edge > 0.01f || cfg.frostedCompare) {
                float topR = Math.max(0f, r - halfStroke);
                float left = boundsF.left + halfStroke;
                float top = boundsF.top + halfStroke;
                float right = boundsF.right - halfStroke;

                rimPath.reset();
                rimPath.moveTo(left, top + topR);
                arcRect.set(left, top, left + topR * 2f, top + topR * 2f);
                rimPath.arcTo(arcRect, 180f, 90f, false);
                rimPath.lineTo(right - topR, top);
                arcRect.set(right - topR * 2f, top, right, top + topR * 2f);
                rimPath.arcTo(arcRect, 270f, 90f, false);

                float topAlpha = cfg.frostedCompare ? 0.24f : (edge * (cfg.dark ? 0.42f : 0.72f) * appear);
                int cMid = Color.argb(clamp255(topAlpha * 255f), 255, 255, 255);
                int cEnd = Color.argb(clamp255(topAlpha * 0.22f * 255f), 255, 255, 255);
                rimPaint.setShader(new LinearGradient(
                        left, top, right, top,
                        new int[]{cEnd, cMid, cMid, cEnd},
                        new float[]{0f, 0.16f, 0.84f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawPath(rimPath, rimPaint);
                rimPaint.setShader(null);
            }
            return;
        }

        // Key edge: single crisp continuous 1.0dp conic-gradient specular rim
        insetF.set(boundsF.left + halfStroke, boundsF.top + halfStroke,
                boundsF.right - halfStroke, boundsF.bottom - halfStroke);
        rimPath.reset();
        rimPath.addRoundRect(insetF, buildRadii(Math.max(0f, r - halfStroke)), Path.Direction.CW);

        if (cfg.frostedCompare) {
            rimPaint.setShader(null);
            rimPaint.setColor(cfg.dark ? Color.argb(56, 255, 255, 255) : Color.argb(72, 255, 255, 255));
            canvas.drawPath(rimPath, rimPaint);
        } else if (edge > 0.01f) {
            int hiA = clamp255(edge * (cfg.dark ? 0.56f : 0.82f) * appear * 255f);
            int midA = clamp255(edge * (cfg.dark ? 0.16f : 0.22f) * appear * 255f);
            int loA = clamp255(edge * (cfg.dark ? 0.08f : 0.12f) * appear * 255f);

            int cHi = Color.argb(hiA, 255, 255, 255);
            int cMid = cfg.dark ? Color.argb(midA, 235, 244, 255) : Color.argb(midA, 255, 255, 255);
            int cLo = cfg.dark ? Color.argb(loA, 148, 163, 184) : Color.argb(loA, 15, 23, 42);

            float cx = boundsF.centerX();
            float cy = boundsF.centerY();
            SweepGradient sg = new SweepGradient(
                    cx, cy,
                    new int[]{cHi, cMid, cLo, cHi, cMid, cHi},
                    new float[]{0f, 70f / 360f, 160f / 360f, 215f / 360f, 290f / 360f, 1f});
            shaderMatrix.reset();
            shaderMatrix.setRotate(cfg.lightAngleDeg, cx, cy);
            sg.setLocalMatrix(shaderMatrix);
            rimPaint.setShader(sg);
            canvas.drawPath(rimPath, rimPaint);
            rimPaint.setShader(null);
        }
    }

    private static int clamp255(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }

    @Override
    public void setAlpha(int alpha) {
        fillPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        fillPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
