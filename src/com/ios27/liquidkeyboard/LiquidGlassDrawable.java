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
 * Real-time Apple Liquid Glass optical surface renderer for Android:
 * - Zero double-border artifacts: single continuous 1.25dp conic-gradient specular rim
 * - Physical C2 Quintic Smoothstep lensing refraction bevel + prismatic edge caustics
 * - Soft volumetric inner glow + directional light spot (responds to finger/pointer position)
 * - Adaptive drop + ambient shadow depth
 * - Touch-originated internal glow ripple (expands smoothly from exact touch point)
 * - Supports Live Clear / Balanced / Tinted / Thick presets + iOS 7 Frosted comparison mode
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
    private final Paint specPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint refractPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF boundsF = new RectF();
    private final RectF insetF = new RectF();
    private final Path shapePath = new Path();
    private final Path rimPath = new Path();
    private final Matrix shaderMatrix = new Matrix();

    private boolean pressed = false;
    private float touchXFrac = 0.5f;
    private float touchYFrac = 0.5f;
    private float rippleProgress = 0f; // 0..1 expanding internal glow

    public LiquidGlassDrawable(Config cfg) {
        this.cfg = cfg;
        rimPaint.setStyle(Paint.Style.STROKE);
        innerGlowPaint.setStyle(Paint.Style.STROKE);
        refractPaint.setStyle(Paint.Style.STROKE);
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

    /**
     * C2 Quintic Smoothstep curve matching the HTML/SVG displacement math:
     * slope = q^3 * (q * (6q - 15) + 10)
     */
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
        float refNorm = cfg.frostedCompare ? 0f : Math.max(0f, Math.min(1f, (cfg.refractionPx / 70f) * appear));

        // 1. Subtle Ambient + Drop Shadow (for non-tray keys & floating pills)
        if (!cfg.topCornersOnly && sh > 0.01f) {
            float dropAlpha = sh * (cfg.dark ? 0.52f : 0.24f) * (pressed ? 0.45f : 1f);
            float shY = Math.max(1f, (cfg.thick ? 3.2f : 1.8f) * d * sh);
            insetF.set(boundsF.left + 0.5f * d, boundsF.top + shY, boundsF.right - 0.5f * d, boundsF.bottom + shY);
            shadowPaint.setStyle(Paint.Style.FILL);
            shadowPaint.setColor(Color.argb(clamp255(dropAlpha * 255f), 0, 0, 0));
            canvas.drawRoundRect(insetF, r, r, shadowPaint);
        }

        // Clip interior layers strictly to rounded contour
        int save = canvas.save();
        canvas.clipPath(shapePath);

        // 2. Base Glass Tint Layer (Clear -> Tinted + Thick boost + iOS 7 Frosted boost)
        float effOpacity = cfg.opacity;
        if (cfg.thick) effOpacity = Math.min(0.95f, effOpacity + 0.08f);
        if (cfg.frostedCompare) effOpacity = Math.max(effOpacity, 0.34f);
        if (pressed) effOpacity = Math.min(0.96f, effOpacity + (cfg.dark ? 0.16f : 0.12f));

        // Saturation lift gently warms/enriches glass tint when saturate > 1.0
        float satBoost = Math.max(0f, (cfg.saturate - 1.0f) * 0.14f);
        int fillR = clamp255(tr + (cfg.dark ? satBoost * 18f : satBoost * 10f));
        int fillG = clamp255(tg + (cfg.dark ? satBoost * 20f : satBoost * 12f));
        int fillB = clamp255(tb + (cfg.dark ? satBoost * 28f : satBoost * 16f));

        if (cfg.dark && tr > 220 && tg > 220 && tb > 220 && !cfg.topCornersOnly) {
            // In dark mode with white tint, keep crisp smoked translucent glass body
            fillPaint.setShader(new LinearGradient(
                    boundsF.left, boundsF.top, boundsF.left, boundsF.bottom,
                    Color.argb(clamp255((effOpacity * 1.18f) * 255f), fillR, fillG, fillB),
                    Color.argb(clamp255((effOpacity * 0.78f) * 255f), fillR, fillG, fillB),
                    Shader.TileMode.CLAMP));
        } else if (cfg.dark && cfg.topCornersOnly) {
            // Smoked dark glass tray base tinted with user's chosen tint & opacity
            int baseR = clamp255(14 + tr * 0.08f);
            int baseG = clamp255(16 + tg * 0.09f);
            int baseB = clamp255(22 + tb * 0.11f);
            float trayAlpha = Math.max(0.32f, Math.min(0.94f, 0.44f + effOpacity * 0.56f));
            fillPaint.setShader(new LinearGradient(
                    boundsF.left, boundsF.top, boundsF.left, boundsF.bottom,
                    Color.argb(clamp255(trayAlpha * 0.92f * 255f), baseR, baseG, baseB),
                    Color.argb(clamp255(trayAlpha * 255f), Math.max(4, baseR - 6), Math.max(4, baseG - 6), Math.max(8, baseB - 6)),
                    Shader.TileMode.CLAMP));
        } else {
            fillPaint.setShader(null);
            fillPaint.setColor(Color.argb(clamp255(effOpacity * 255f), fillR, fillG, fillB));
        }
        canvas.drawRect(boundsF, fillPaint);
        fillPaint.setShader(null);

        // 3. Directional Specular Light Spot (radial-gradient at --light-x / --light-y)
        if (!cfg.frostedCompare && edge > 0.02f) {
            float lx = boundsF.left + w * cfg.lightXFrac;
            float ly = boundsF.top + h * cfg.lightYFrac;
            float spotR = Math.max(w, h) * (cfg.thick ? 0.72f : 0.64f);
            float spotAlpha = edge * (cfg.thick ? 0.24f : 0.18f) * (cfg.dark ? 1.0f : 0.85f) * appear;
            specPaint.setShader(new RadialGradient(
                    lx, ly, Math.max(1f, spotR),
                    new int[]{
                            Color.argb(clamp255(spotAlpha * 255f), 255, 255, 255),
                            Color.argb(clamp255(spotAlpha * 0.35f * 255f), 220, 240, 255),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(boundsF, specPaint);
            specPaint.setShader(null);
        }

        // 4. Physical C2 Quintic Lensing Refraction Bevel & Prismatic Dispersion (when refraction > 0)
        if (refNorm > 0.01f) {
            float bezelW = Math.min(Math.min(w, h) * 0.28f, (4.5f + refNorm * 9.5f) * d);
            // Multi-band Quintic smoothstep caustic refraction ring just inside the lens rim
            float satFactor = Math.max(0.6f, Math.min(1.6f, cfg.saturate));
            int steps = 3;
            for (int i = 0; i < steps; i++) {
                float q = 1f - (i + 0.5f) / (float) steps;
                float slope = quinticSmoothstep(q);
                float inset = (i + 0.6f) * (bezelW / steps);
                insetF.set(boundsF.left + inset, boundsF.top + inset, boundsF.right - inset, boundsF.bottom - inset);
                if (insetF.width() <= 2f || insetF.height() <= 2f) break;

                float bandAlpha = refNorm * slope * (cfg.dark ? 0.22f : 0.18f) * satFactor;
                // Subtle prismatic dispersion: cool cyan-white top-left, warm violet-white bottom-right
                int cTop = (i == 0)
                        ? Color.argb(clamp255(bandAlpha * 255f), 215, 244, 255)
                        : Color.argb(clamp255(bandAlpha * 0.82f * 255f), 255, 255, 255);
                int cBot = (i == 0)
                        ? Color.argb(clamp255(bandAlpha * 0.88f * 255f), 236, 224, 255)
                        : Color.argb(clamp255(bandAlpha * 0.55f * 255f), 255, 255, 255);

                refractPaint.setStrokeWidth(Math.max(1f, bezelW / steps));
                refractPaint.setShader(new LinearGradient(
                        boundsF.left, boundsF.top, boundsF.right, boundsF.bottom,
                        new int[]{cTop, Color.TRANSPARENT, cBot},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));

                float innerR = Math.max(0f, r - inset);
                rimPath.reset();
                rimPath.addRoundRect(insetF, buildRadii(innerR), Path.Direction.CW);
                canvas.drawPath(rimPath, refractPaint);
            }
            refractPaint.setShader(null);
        }

        // 5. Soft Volumetric Inner Glow (no hard 1px double line!)
        if (edge > 0.02f) {
            float glowW = Math.min(Math.min(w, h) * 0.22f, (cfg.thick ? 9f : 6.5f) * d);
            float glowAlpha = edge * (cfg.dark ? 0.13f : 0.22f);
            innerGlowPaint.setStrokeWidth(glowW);
            innerGlowPaint.setColor(Color.argb(clamp255(glowAlpha * 255f), 255, 255, 255));
            insetF.set(boundsF.left + glowW * 0.35f, boundsF.top + glowW * 0.35f,
                    boundsF.right - glowW * 0.35f, boundsF.bottom - glowW * 0.35f);
            rimPath.reset();
            rimPath.addRoundRect(insetF, buildRadii(Math.max(0f, r - glowW * 0.35f)), Path.Direction.CW);
            canvas.drawPath(rimPath, innerGlowPaint);
        }

        // 6. Touch Internal Glow Ripple (expands from exact finger touch coordinates)
        if (rippleProgress > 0.01f || pressed) {
            float rp = pressed ? Math.max(0.55f, rippleProgress) : rippleProgress;
            float rx = boundsF.left + w * touchXFrac;
            float ry = boundsF.top + h * touchYFrac;
            float maxRad = (float) Math.hypot(w, h) * 1.15f;
            float curRad = Math.max(2f, maxRad * rp);
            float fade = pressed ? 1f : (1f - rp * 0.85f);
            ripplePaint.setShader(new RadialGradient(
                    rx, ry, curRad,
                    new int[]{
                            Color.argb(clamp255(0.68f * fade * 255f), 255, 255, 255),
                            Color.argb(clamp255(0.24f * fade * 255f), 255, 255, 255),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.34f, 0.72f}, Shader.TileMode.CLAMP));
            canvas.drawRect(boundsF, ripplePaint);
            ripplePaint.setShader(null);
        }

        canvas.restoreToCount(save);

        // 7. Single Continuous 1.25dp Conic-Gradient Specular Rim (NO double border!)
        float rimStroke = Math.max(1f, 1.25f * d);
        float halfStroke = rimStroke * 0.5f;
        insetF.set(boundsF.left + halfStroke, boundsF.top + halfStroke,
                boundsF.right - halfStroke, boundsF.bottom - halfStroke);
        rimPath.reset();
        rimPath.addRoundRect(insetF, buildRadii(Math.max(0f, r - halfStroke)), Path.Direction.CW);
        rimPaint.setStrokeWidth(rimStroke);

        if (cfg.frostedCompare) {
            rimPaint.setShader(null);
            rimPaint.setColor(cfg.dark ? Color.argb(72, 255, 255, 255) : Color.argb(90, 255, 255, 255));
            canvas.drawPath(rimPath, rimPaint);
        } else if (edge > 0.01f) {
            int hiA = clamp255(edge * (cfg.dark ? 0.78f : 0.94f) * appear * 255f);
            int midA = clamp255(edge * (cfg.dark ? 0.20f : 0.26f) * appear * 255f);
            int loA = clamp255(edge * (cfg.dark ? 0.10f : 0.14f) * appear * 255f);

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
