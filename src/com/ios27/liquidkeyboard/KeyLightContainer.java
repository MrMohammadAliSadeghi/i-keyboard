package com.ios27.liquidkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Dual-layer GPU-accelerated graphical effect engine for i keyboard:
 * - onDraw(): volumetric light, shockwaves, frost aura & neon bloom BEHIND keys
 * - dispatchDraw(): key-surface Ice Frost shell/icicles, key-surface Glass Shatter
 *   fractures & 3D shards, neon key-border tubes, iridescent prism rims, and lens flares ON TOP of keys.
 */
public class KeyLightContainer extends LinearLayout {
    private static class LightBurst {
        float x, y;
        float left, top, right, bottom, cornerR;
        long startMs;
        int color;
        String type;
        float seed;
        boolean underOnly;
    }

    private final List<LightBurst> activeBursts = new ArrayList<>();
    private final Paint fxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path fxPath = new Path();
    private final RectF tmpRect = new RectF();
    private final Matrix sweepMatrix = new Matrix();

    public KeyLightContainer(Context context) {
        super(context);
        init();
    }

    public KeyLightContainer(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public KeyLightContainer(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private int basePadL = -1, basePadT = -1, basePadR = -1, basePadB = -1;

    private void init() {
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (basePadB < 0) {
            basePadL = getPaddingLeft();
            basePadT = getPaddingTop();
            basePadR = getPaddingRight();
            basePadB = getPaddingBottom();
        }
        requestApplyInsets();
    }

    @Override
    public android.view.WindowInsets onApplyWindowInsets(android.view.WindowInsets insets) {
        if (basePadB < 0) {
            basePadL = getPaddingLeft();
            basePadT = getPaddingTop();
            basePadR = getPaddingRight();
            basePadB = getPaddingBottom();
        }
        int navBottom = 0;
        if (insets != null) {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                navBottom = insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom;
            } else {
                navBottom = insets.getSystemWindowInsetBottom();
            }
        }
        int targetBottom = basePadB + Math.max(0, navBottom);
        if (getPaddingBottom() != targetBottom) {
            setPadding(basePadL, basePadT, basePadR, targetBottom);
        }
        return super.onApplyWindowInsets(insets);
    }

    public void triggerKeyLightEffect(float left, float top, float right, float bottom, float cornerR, int accentColor, String effectType, boolean underOnly) {
        if (effectType == null || "none".equals(effectType)) return;
        LightBurst b = new LightBurst();
        b.left = left;
        b.top = top;
        b.right = right;
        b.bottom = bottom;
        b.x = (left + right) * 0.5f;
        b.y = (top + bottom) * 0.5f;
        float maxR = Math.min(Math.max(1f, right - left), Math.max(1f, bottom - top)) * 0.5f;
        b.cornerR = Math.min(maxR, Math.max(dp(4f), cornerR));
        b.startMs = SystemClock.uptimeMillis();
        b.color = accentColor;
        b.type = effectType;
        b.seed = (float) (Math.random() * Math.PI * 2.0);
        b.underOnly = underOnly;
        if (activeBursts.size() >= 12) activeBursts.remove(0);
        activeBursts.add(b);
        postInvalidateOnAnimation();
    }

    private float getDuration(String type) {
        if ("ice".equals(type)) return 760f;
        if ("shatter".equals(type)) return 700f;
        if ("rainbow".equals(type)) return 560f;
        if ("sparks".equals(type)) return 520f;
        return 480f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (activeBursts.isEmpty()) return;

        long now = SystemClock.uptimeMillis();
        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            LightBurst lb = activeBursts.get(i);
            float p = (now - lb.startMs) / getDuration(lb.type);
            if (p >= 1f) {
                activeBursts.remove(i);
                continue;
            }
            drawBackgroundLayer(canvas, lb, p);
            if (lb.underOnly) {
                drawForegroundLayer(canvas, lb, p);
            }
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (activeBursts.isEmpty()) return;

        long now = SystemClock.uptimeMillis();
        boolean anyAlive = false;
        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            LightBurst lb = activeBursts.get(i);
            float p = (now - lb.startMs) / getDuration(lb.type);
            if (p >= 1f) {
                activeBursts.remove(i);
                continue;
            }
            anyAlive = true;
            if (!lb.underOnly) {
                drawForegroundLayer(canvas, lb, p);
            }
        }
        if (anyAlive) {
            postInvalidateOnAnimation();
        }
    }

    private void drawBackgroundLayer(Canvas canvas, LightBurst lb, float p) {
        float ease = 1f - (1f - p) * (1f - p);
        float ease3 = 1f - (1f - p) * (1f - p) * (1f - p);
        float fade = (1f - p) * (1f - p * 0.35f);
        int cr = Color.red(lb.color), cg = Color.green(lb.color), cb = Color.blue(lb.color);
        int br = Math.min(255, cr + 90), bg = Math.min(255, cg + 90), bb = Math.min(255, cb + 90);

        if ("ripple".equals(lb.type)) {
            float rad = dp(18f) + dp(56f) * ease3;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, rad),
                    new int[]{
                            Color.argb(Math.round(170 * fade), br, bg, bb),
                            Color.argb(Math.round(105 * fade), cr, cg, cb),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
            fxPaint.setShader(null);

            // Chromatic RGB split liquid shockwave rings
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(2.6f) * fade + dp(0.7f));
            fxPaint.setColor(Color.argb(Math.round(180 * fade), 0, 235, 255));
            canvas.drawCircle(lb.x, lb.y, rad * 1.04f, fxPaint);

            fxPaint.setStrokeWidth(dp(3.4f) * fade + dp(0.8f));
            fxPaint.setColor(Color.argb(Math.round(235 * fade), br, bg, bb));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);

            fxPaint.setStrokeWidth(dp(2.0f) * fade + dp(0.6f));
            fxPaint.setColor(Color.argb(Math.round(155 * fade), 255, 80, 210));
            canvas.drawCircle(lb.x, lb.y, rad * 0.94f, fxPaint);
        } else if ("glow".equals(lb.type)) {
            float rad = dp(30f) + dp(44f) * ease3;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, rad),
                    new int[]{
                            Color.argb(Math.round(245 * fade), Math.min(255, cr + 120), Math.min(255, cg + 120), Math.min(255, cb + 120)),
                            Color.argb(Math.round(195 * fade), cr, cg, cb),
                            Color.argb(Math.round(90 * fade), cr, cg, cb),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.36f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
            fxPaint.setShader(null);

            // Soft drifting bokeh orbs behind adjacent keys
            for (int k = 0; k < 6; k++) {
                double a = lb.seed + k * (Math.PI * 2.0 / 6.0) + p * 0.4;
                float d = dp(20f) + dp(34f) * ease3;
                float ox = lb.x + (float) (Math.cos(a) * d);
                float oy = lb.y + (float) (Math.sin(a) * d);
                float or = dp(5.5f + (k % 3) * 2.2f) * (1f - 0.3f * p);
                fxPaint.setColor(Color.argb(Math.round(110 * fade), br, bg, bb));
                canvas.drawCircle(ox, oy, or, fxPaint);
            }
        } else if ("rainbow".equals(lb.type)) {
            float rad = dp(22f) + dp(52f) * ease3;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, rad),
                    new int[]{
                            Color.argb(Math.round(215 * fade), 0, 240, 255),
                            Color.argb(Math.round(185 * fade), 140, 88, 255),
                            Color.argb(Math.round(160 * fade), 255, 50, 155),
                            Color.argb(Math.round(120 * fade), 255, 200, 0),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.32f, 0.60f, 0.82f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
            fxPaint.setShader(null);
        } else if ("ice".equals(lb.type)) {
            float freezeGrow = Math.min(1f, p / 0.22f);
            freezeGrow = 1f - (1f - freezeGrow) * (1f - freezeGrow) * (1f - freezeGrow);
            float iceAlpha = (p < 0.58f) ? 1f : Math.max(0f, 1f - (p - 0.58f) / 0.42f);
            iceAlpha = iceAlpha * iceAlpha;

            // Sub-zero arctic mist aura radiating behind the frozen key
            float frostR = dp(28f) + dp(38f) * freezeGrow + dp(8f) * p;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, frostR),
                    new int[]{
                            Color.argb(Math.round(215 * iceAlpha), 220, 250, 255),
                            Color.argb(Math.round(170 * iceAlpha), 90, 224, 255),
                            Color.argb(Math.round(95 * iceAlpha), 10, 145, 255),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.38f, 0.74f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, frostR, fxPaint);
            fxPaint.setShader(null);
        } else if ("shatter".equals(lb.type)) {
            if (p < 0.32f) {
                float fP = 1f - p / 0.32f;
                float fRad = dp(22f) + dp(42f) * (1f - fP);
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setShader(new RadialGradient(
                        lb.x, lb.y, Math.max(1f, fRad),
                        new int[]{
                                Color.argb(Math.round(220 * fP), 240, 252, 255),
                                Color.argb(Math.round(130 * fP), br, bg, bb),
                                Color.TRANSPARENT
                        },
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(lb.x, lb.y, fRad, fxPaint);
                fxPaint.setShader(null);
            }
        }
    }

    private void drawForegroundLayer(Canvas canvas, LightBurst lb, float p) {
        float ease = 1f - (1f - p) * (1f - p);
        float ease3 = 1f - (1f - p) * (1f - p) * (1f - p);
        float fade = (1f - p) * (1f - p * 0.2f);
        int cr = Color.red(lb.color), cg = Color.green(lb.color), cb = Color.blue(lb.color);
        int br = Math.min(255, cr + 95), bg = Math.min(255, cg + 95), bb = Math.min(255, cb + 95);
        float kw = Math.max(dp(24f), lb.right - lb.left);
        float kh = Math.max(dp(24f), lb.bottom - lb.top);

        if ("ice".equals(lb.type)) {
            // === KEY FREEZES SOLID WITH REALISTIC FROST SHELL, CRYSTALS, SHEEN & ICICLES ===
            float freezeGrow = Math.min(1f, p / 0.22f);
            freezeGrow = 1f - (1f - freezeGrow) * (1f - freezeGrow) * (1f - freezeGrow);
            float iceAlpha = (p < 0.56f) ? 1f : Math.max(0f, 1f - (p - 0.56f) / 0.44f);
            iceAlpha = iceAlpha * iceAlpha;
            float shimmer = 0.88f + 0.12f * (float) Math.sin(p * Math.PI * 8.0);

            tmpRect.set(lb.left - dp(1.5f), lb.top - dp(1.5f), lb.right + dp(1.5f), lb.bottom + dp(1.5f));
            float r = lb.cornerR;

            canvas.save();
            fxPath.reset();
            fxPath.addRoundRect(tmpRect, r, r, Path.Direction.CW);
            canvas.clipPath(fxPath);

            // 1. Translucent frosted ice glaze coating the key face
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new LinearGradient(
                    tmpRect.left, tmpRect.top, tmpRect.right, tmpRect.bottom,
                    new int[]{
                            Color.argb(Math.round(195 * iceAlpha * freezeGrow), 232, 252, 255),
                            Color.argb(Math.round(130 * iceAlpha * freezeGrow), 115, 226, 255),
                            Color.argb(Math.round(175 * iceAlpha * freezeGrow), 196, 244, 255)
                    },
                    new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(tmpRect, r, r, fxPaint);
            fxPaint.setShader(null);

            // 2. Crawling crystalline frost dendrites inside the key surface
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            float maxArm = Math.max(kw, kh) * 0.62f * freezeGrow;
            for (int k = 0; k < 6; k++) {
                double ang = lb.seed * 0.25 + k * (Math.PI / 3.0);
                float cA = (float) Math.cos(ang), sA = (float) Math.sin(ang);
                fxPaint.setStrokeWidth(dp(1.6f));
                fxPaint.setColor(Color.argb(Math.round(230 * iceAlpha * shimmer), 245, 254, 255));
                canvas.drawLine(lb.x, lb.y, lb.x + cA * maxArm, lb.y + sA * maxArm, fxPaint);

                fxPaint.setStrokeWidth(dp(1.05f));
                fxPaint.setColor(Color.argb(Math.round(195 * iceAlpha), 175, 242, 255));
                for (int tier = 1; tier <= 2; tier++) {
                    float d0 = maxArm * (tier == 1 ? 0.42f : 0.70f);
                    float nl = maxArm * (tier == 1 ? 0.34f : 0.24f);
                    float bx = lb.x + cA * d0, by = lb.y + sA * d0;
                    canvas.drawLine(bx, by, bx + (float) Math.cos(ang + 0.9) * nl, by + (float) Math.sin(ang + 0.9) * nl, fxPaint);
                    canvas.drawLine(bx, by, bx + (float) Math.cos(ang - 0.9) * nl, by + (float) Math.sin(ang - 0.9) * nl, fxPaint);
                }
            }

            // 3. Diagonal specular ice-sheen glint sweeping across the frozen key
            float sheenX = tmpRect.left - kw * 0.5f + (kw * 2.0f) * Math.min(1f, p * 1.65f);
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new LinearGradient(
                    sheenX - dp(12f), tmpRect.top, sheenX + dp(12f), tmpRect.bottom,
                    new int[]{Color.TRANSPARENT, Color.argb(Math.round(180 * iceAlpha), 255, 255, 255), Color.TRANSPARENT},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(tmpRect, fxPaint);
            fxPaint.setShader(null);
            canvas.restore();

            // 4. Crisp crystalline ice bevel border around the frozen key
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(2.6f));
            fxPaint.setColor(Color.argb(Math.round(240 * iceAlpha * freezeGrow), 225, 252, 255));
            canvas.drawRoundRect(tmpRect, r, r, fxPaint);

            fxPaint.setStrokeWidth(dp(1.1f));
            fxPaint.setColor(Color.argb(Math.round(215 * iceAlpha * freezeGrow), 90, 224, 255));
            tmpRect.inset(-dp(1.5f), -dp(1.5f));
            canvas.drawRoundRect(tmpRect, r + dp(1.5f), r + dp(1.5f), fxPaint);

            // 5. Mini hanging crystalline icicles along bottom edge of the frozen key!
            int icicleCount = Math.max(3, Math.min(7, Math.round(kw / dp(11f))));
            float icicleMelt = (p < 0.6f) ? freezeGrow : Math.max(0f, 1f - (p - 0.6f) / 0.4f);
            for (int k = 0; k < icicleCount; k++) {
                float frac = (k + 0.5f) / (float) icicleCount;
                float ix = lb.left + kw * (0.14f + 0.72f * frac);
                float iy = lb.bottom + dp(0.5f);
                float ih = dp(5.5f + ((k * 7 + 3) % 4) * 2.4f) * icicleMelt;
                float iw = dp(2.3f + (k % 2) * 0.8f);
                fxPath.reset();
                fxPath.moveTo(ix - iw, iy);
                fxPath.lineTo(ix + iw, iy);
                fxPath.lineTo(ix, iy + ih);
                fxPath.close();
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(215 * iceAlpha), 210, 248, 255));
                canvas.drawPath(fxPath, fxPaint);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(0.8f));
                fxPaint.setColor(Color.argb(Math.round(245 * iceAlpha), 255, 255, 255));
                canvas.drawPath(fxPath, fxPaint);
            }

            // 6. Floating frost crystal sparkles around the frozen key
            fxPaint.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 8; k++) {
                double a = lb.seed + k * (Math.PI * 2.0 / 8.0);
                float dist = Math.max(kw, kh) * 0.55f + dp(16f) * ease;
                float px = lb.x + (float) Math.cos(a) * dist;
                float py = lb.y + (float) Math.sin(a) * dist;
                float pr = dp(2.1f) * iceAlpha * shimmer;
                fxPaint.setColor(Color.argb(Math.round(240 * iceAlpha), 240, 254, 255));
                canvas.drawCircle(px, py, pr, fxPaint);
            }

        } else if ("shatter".equals(lb.type)) {
            // === THE KEY ITSELF SHATTERS INTO 20 3D-LIKE FLYING GLASS SHARDS + SPIDERWEB CRACKS ===
            float crackFade = Math.max(0f, 1f - p / 0.42f);
            float shardFade = (p < 0.62f) ? 1f : Math.max(0f, 1f - (p - 0.62f) / 0.38f);

            // 1. Spiderweb fracture lines right across the key face on impact
            if (crackFade > 0.01f) {
                float crackGrow = Math.min(1f, p / 0.11f);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeCap(Paint.Cap.ROUND);
                fxPaint.setStrokeJoin(Paint.Join.MITER);
                int cracks = 9;
                float maxR = Math.max(kw, kh) * 0.72f * crackGrow;
                float[] mxArr = new float[cracks];
                float[] myArr = new float[cracks];
                for (int k = 0; k < cracks; k++) {
                    double baseA = lb.seed + k * (Math.PI * 2.0 / cracks) + ((k % 2 == 0) ? 0.08 : -0.09);
                    float midD = maxR * (0.44f + 0.12f * (k % 3));
                    double kinkA = baseA + ((k % 2 == 0) ? 0.18 : -0.17);
                    float mx = lb.x + (float) Math.cos(baseA) * midD;
                    float my = lb.y + (float) Math.sin(baseA) * midD;
                    float ex = lb.x + (float) Math.cos(kinkA) * maxR * (0.85f + 0.22f * (k % 2));
                    float ey = lb.y + (float) Math.sin(kinkA) * maxR * (0.85f + 0.22f * (k % 2));
                    fxPath.reset();
                    fxPath.moveTo(lb.x, lb.y);
                    fxPath.lineTo(mx, my);
                    fxPath.lineTo(ex, ey);
                    // Glow crack
                    fxPaint.setStrokeWidth(dp(2.8f));
                    fxPaint.setColor(Color.argb(Math.round(130 * crackFade), br, bg, bb));
                    canvas.drawPath(fxPath, fxPaint);
                    // Sharp white fracture line
                    fxPaint.setStrokeWidth(dp(1.25f));
                    fxPaint.setColor(Color.argb(Math.round(250 * crackFade), 255, 255, 255));
                    canvas.drawPath(fxPath, fxPaint);
                    mxArr[k] = mx;
                    myArr[k] = my;
                }
                fxPaint.setStrokeWidth(dp(1.0f));
                fxPaint.setColor(Color.argb(Math.round(190 * crackFade), 225, 248, 255));
                for (int k = 0; k < cracks; k++) {
                    int next = (k + 1) % cracks;
                    canvas.drawLine(mxArr[k], myArr[k], mxArr[next], myArr[next], fxPaint);
                }
            }

            // 2. 20 Glossy 3D-like Glass Shards spawning directly from inside the key's rectangle and exploding outward!
            int shards = 20;
            for (int k = 0; k < shards; k++) {
                // Deterministic origin inside the key rectangle so the key visibly breaks apart!
                float oxFrac = (((k * 29 + 7) % 10) / 10f) - 0.5f;
                float oyFrac = (((k * 43 + 3) % 10) / 10f) - 0.5f;
                float startX = lb.x + oxFrac * kw * 0.85f;
                float startY = lb.y + oyFrac * kh * 0.85f;

                double ang = Math.atan2(startY - lb.y, startX - lb.x) + 0.22 * Math.sin(lb.seed + k * 1.7);
                float speed = 0.58f + 0.65f * ((k * 37 % 11) / 11f);
                float dist = dp(52f) * ease3 * speed;
                float sx = startX + (float) Math.cos(ang) * dist;
                float sy = startY + (float) Math.sin(ang) * dist + dp(26f) * p * p;

                float sz = (1f - 0.30f * p) * dp(5.8f + (k % 4) * 2.4f);
                float rot = (float) (ang + (k % 2 == 0 ? 1 : -1) * p * (3.2 + (k % 3) * 1.1));
                float glint = 0.68f + 0.32f * (float) Math.abs(Math.cos(rot * 1.8f));

                float c0 = (float) Math.cos(rot), s0 = (float) Math.sin(rot);
                float c1 = (float) Math.cos(rot + 1.95), s1 = (float) Math.sin(rot + 1.95);
                float c2 = (float) Math.cos(rot + 3.65), s2 = (float) Math.sin(rot + 3.65);
                float c3 = (float) Math.cos(rot + 5.15), s3 = (float) Math.sin(rot + 5.15);

                // Drop shadow for 3D lifted glass feel
                fxPath.reset();
                fxPath.moveTo(sx + c0 * sz * 1.35f, sy + dp(2.2f) + s0 * sz * 1.35f);
                fxPath.lineTo(sx + c1 * sz * 0.90f, sy + dp(2.2f) + s1 * sz * 0.90f);
                fxPath.lineTo(sx + c2 * sz * 1.10f, sy + dp(2.2f) + s2 * sz * 1.10f);
                if (k % 3 == 0) fxPath.lineTo(sx + c3 * sz * 0.78f, sy + dp(2.2f) + s3 * sz * 0.78f);
                fxPath.close();
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(75 * shardFade), 0, 0, 0));
                canvas.drawPath(fxPath, fxPaint);

                // Main shard polygon
                fxPath.reset();
                fxPath.moveTo(sx + c0 * sz * 1.35f, sy + s0 * sz * 1.35f);
                fxPath.lineTo(sx + c1 * sz * 0.90f, sy + s1 * sz * 0.90f);
                fxPath.lineTo(sx + c2 * sz * 1.10f, sy + s2 * sz * 1.10f);
                if (k % 3 == 0) fxPath.lineTo(sx + c3 * sz * 0.78f, sy + s3 * sz * 0.78f);
                fxPath.close();

                // Refractive glass fill
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(195 * shardFade * glint),
                        Math.min(255, 205 + cr / 5), Math.min(255, 238 + cg / 10), 255));
                canvas.drawPath(fxPath, fxPaint);

                // Razor-sharp specular highlight edge
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(1.2f));
                fxPaint.setColor(Color.argb(Math.round(252 * shardFade * glint), 255, 255, 255));
                canvas.drawPath(fxPath, fxPaint);
            }

            // 3. Tiny glittering glass dust sparks
            fxPaint.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 12; k++) {
                double a = lb.seed * 2.1 + k * (Math.PI * 2.0 / 12.0);
                float d = dp(16f) + dp(54f) * ease3 * (0.7f + 0.35f * (k % 3) / 2f);
                float px = lb.x + (float) Math.cos(a) * d;
                float py = lb.y + (float) Math.sin(a) * d + dp(12f) * p * p;
                fxPaint.setColor(Color.argb(Math.round(235 * shardFade), 245, 253, 255));
                canvas.drawCircle(px, py, dp(1.6f) * shardFade + dp(0.4f), fxPaint);
            }

        } else if ("glow".equals(lb.type)) {
            // === VOLUMETRIC NEON PERIMETER TUBE HUGGING THE KEY ===
            tmpRect.set(lb.left, lb.top, lb.right, lb.bottom);
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(5.5f) * fade + dp(1.0f));
            fxPaint.setColor(Color.argb(Math.round(125 * fade), cr, cg, cb));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);

            fxPaint.setStrokeWidth(dp(2.0f) * fade + dp(0.5f));
            fxPaint.setColor(Color.argb(Math.round(245 * fade), Math.min(255, cr + 120), Math.min(255, cg + 120), Math.min(255, cb + 120)));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);

        } else if ("ripple".equals(lb.type)) {
            // === KEY SURFACE SPECULAR FLASH + LIQUID RIM ===
            if (p < 0.45f) {
                float rFade = 1f - p / 0.45f;
                tmpRect.set(lb.left, lb.top, lb.right, lb.bottom);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(2.2f) * rFade);
                fxPaint.setColor(Color.argb(Math.round(220 * rFade), br, bg, bb));
                canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);
            }

        } else if ("sparks".equals(lb.type)) {
            // === 18 COMET-TAIL ELECTRIC/PLASMA SPARKS ===
            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            int count = 18;
            for (int k = 0; k < count; k++) {
                double ang = lb.seed + k * (Math.PI * 2.0 / count) + 0.12 * Math.sin(k * 3.1);
                float sp = 0.65f + 0.48f * ((k * 23 % 9) / 9f);
                float dHead = dp(10f) + dp(56f) * ease3 * sp;
                float dTail = Math.max(dp(4f), dHead - dp(14f) * (1f - p * 0.6f));
                float hx = lb.x + (float) Math.cos(ang) * dHead;
                float hy = lb.y + (float) Math.sin(ang) * dHead + dp(14f) * p * p;
                float tx = lb.x + (float) Math.cos(ang) * dTail;
                float ty = lb.y + (float) Math.sin(ang) * dTail + dp(10f) * p * p;

                // Plasma trail
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(3.4f) * fade + dp(0.8f));
                fxPaint.setColor(Color.argb(Math.round(150 * fade), cr, cg, cb));
                canvas.drawLine(tx, ty, hx, hy, fxPaint);

                // Hot white core streak
                fxPaint.setStrokeWidth(dp(1.5f) * fade + dp(0.4f));
                fxPaint.setColor(Color.argb(Math.round(255 * fade), 255, 250, 235));
                canvas.drawLine(tx + (hx - tx) * 0.35f, ty + (hy - ty) * 0.35f, hx, hy, fxPaint);

                // Glowing spark head
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(255 * fade), 255, 255, 255));
                canvas.drawCircle(hx, hy, dp(2.0f) * fade + dp(0.5f), fxPaint);
            }

        } else if ("starburst".equals(lb.type)) {
            // === CINEMATIC ANAMORPHIC LENS FLARE + DIAMOND NOVA ===
            float flareW = dp(32f) + dp(54f) * ease3;
            float flareH = dp(2.8f) * fade + dp(0.6f);
            // Horizontal anamorphic flare blade
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new LinearGradient(
                    lb.x - flareW, lb.y, lb.x + flareW, lb.y,
                    new int[]{Color.TRANSPARENT, Color.argb(Math.round(215 * fade), br, bg, bb), Color.argb(Math.round(255 * fade), 255, 255, 255), Color.argb(Math.round(215 * fade), br, bg, bb), Color.TRANSPARENT},
                    new float[]{0f, 0.34f, 0.5f, 0.66f, 1f}, Shader.TileMode.CLAMP));
            tmpRect.set(lb.x - flareW, lb.y - flareH, lb.x + flareW, lb.y + flareH);
            canvas.drawRoundRect(tmpRect, flareH, flareH, fxPaint);
            fxPaint.setShader(null);

            // Vertical lens flare blade
            float vLen = flareW * 0.62f;
            fxPaint.setShader(new LinearGradient(
                    lb.x, lb.y - vLen, lb.x, lb.y + vLen,
                    new int[]{Color.TRANSPARENT, Color.argb(Math.round(200 * fade), br, bg, bb), Color.argb(Math.round(250 * fade), 255, 255, 255), Color.argb(Math.round(200 * fade), br, bg, bb), Color.TRANSPARENT},
                    new float[]{0f, 0.34f, 0.5f, 0.66f, 1f}, Shader.TileMode.CLAMP));
            tmpRect.set(lb.x - flareH * 0.85f, lb.y - vLen, lb.x + flareH * 0.85f, lb.y + vLen);
            canvas.drawRoundRect(tmpRect, flareH, flareH, fxPaint);
            fxPaint.setShader(null);

            // 10 Tapered diamond star spikes
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            fxPaint.setStrokeWidth(dp(2.2f) * fade + dp(0.5f));
            fxPaint.setColor(Color.argb(Math.round(235 * fade), 245, 252, 255));
            int rays = 10;
            float rIn = dp(7f) + dp(14f) * ease;
            float rOut = dp(20f) + dp(40f) * ease3;
            for (int k = 0; k < rays; k++) {
                double ang = lb.seed * 0.3 + k * (Math.PI * 2.0 / rays) + ease * 0.35;
                canvas.drawLine(
                        lb.x + (float) Math.cos(ang) * rIn, lb.y + (float) Math.sin(ang) * rIn,
                        lb.x + (float) Math.cos(ang) * rOut, lb.y + (float) Math.sin(ang) * rOut,
                        fxPaint);
            }

            // Blazing core
            float coreR = dp(10f) * fade + dp(2f);
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, coreR * 2.2f),
                    new int[]{Color.argb(Math.round(250 * fade), 255, 255, 255), Color.argb(Math.round(160 * fade), br, bg, bb), Color.TRANSPARENT},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, coreR * 2.2f, fxPaint);
            fxPaint.setShader(null);

        } else if ("rainbow".equals(lb.type)) {
            // === SPINNING IRIDESCENT LIQUID-PRISM BORDER AROUND THE KEY ===
            tmpRect.set(lb.left, lb.top, lb.right, lb.bottom);
            SweepGradient sg = new SweepGradient(lb.x, lb.y,
                    new int[]{
                            Color.argb(Math.round(245 * fade), 0, 240, 255),
                            Color.argb(Math.round(245 * fade), 140, 90, 255),
                            Color.argb(Math.round(245 * fade), 255, 50, 155),
                            Color.argb(Math.round(245 * fade), 255, 200, 0),
                            Color.argb(Math.round(245 * fade), 48, 225, 130),
                            Color.argb(Math.round(245 * fade), 0, 240, 255)
                    }, null);
            sweepMatrix.setRotate(p * 320f, lb.x, lb.y);
            sg.setLocalMatrix(sweepMatrix);
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(3.0f) * fade + dp(0.9f));
            fxPaint.setShader(sg);
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);
            fxPaint.setShader(null);
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
