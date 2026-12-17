package com.ios27.liquidkeyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Dual-layer GPU-accelerated graphical effect & custom background engine for i keyboard:
 * - Renders optional custom background photo with CENTER_CROP, rounded top corners & dim scrim
 * - Strict layer control:
 *     * "under" (underOnly = true): entire light effect renders strictly BEHIND keys & letters in onDraw()
 *     * "over"  (underOnly = false): entire light effect renders strictly ON TOP of keys in dispatchDraw()
 * - Effects: ripple, glow, sparks, aurora, prism, burst (key explodes & reforms), colorpop (new vivid color per tap)
 */
public class KeyLightContainer extends LinearLayout {

    private static final int[] COLOR_POP_PALETTE = {
        Color.parseColor("#00E5FF"), // Electric Cyan
        Color.parseColor("#FF2D95"), // Hot Magenta
        Color.parseColor("#00E676"), // Neon Emerald
        Color.parseColor("#FFB300"), // Solar Amber
        Color.parseColor("#9B51E0"), // Vivid Violet
        Color.parseColor("#FF5252"), // Coral Red
        Color.parseColor("#2979FF"), // Electric Blue
        Color.parseColor("#1DE9B6"), // Aqua Mint
        Color.parseColor("#FF6D00"), // Tangerine
        Color.parseColor("#E040FB"), // Neon Orchid
        Color.parseColor("#C6FF00"), // Volt Lime
        Color.parseColor("#448AFF")  // Sky Azure
    };

    private static class LightBurst {
        float x, y;
        float left, top, right, bottom, cornerR;
        long startMs;
        int color;
        String type;
        float seed;
        boolean underOnly;
        Bitmap keySnapshot;
        WeakReference<View> hiddenKeyRef;
        boolean keyRestored;
    }

    private final List<LightBurst> activeBursts = new ArrayList<>();
    private final Paint fxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint shardBmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path fxPath = new Path();
    private final Path bgClipPath = new Path();
    private final Rect tmpSrcRect = new Rect();
    private final RectF tmpRect = new RectF();
    private final RectF bgRect = new RectF();
    private final Matrix bgMatrix = new Matrix();
    private int colorCycleIdx = 0;

    // Optional custom background image state
    private Bitmap customBgBitmap = null;
    private int customBgDim = 38;
    private boolean customBgDark = true;
    private float customBgSat = 1.0f;

    public interface LightMoveListener {
        void onLightPointer(float angleDeg, float xFrac, float yFrac);
    }
    private LightMoveListener lightMoveListener;
    private long lastLightUpdateMs = 0L;

    public void setLightMoveListener(LightMoveListener l) {
        this.lightMoveListener = l;
    }

    public void setCustomBgSaturation(float sat) {
        this.customBgSat = Math.max(0.5f, Math.min(2.5f, sat));
        if (Math.abs(customBgSat - 1.0f) > 0.02f) {
            android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix();
            cm.setSaturation(customBgSat);
            bgPaint.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
        } else {
            bgPaint.setColorFilter(null);
        }
        invalidate();
    }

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
    private final android.util.SparseArray<View> bottomDelegated = new android.util.SparseArray<>();

    private void init() {
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
    }

    public void setCustomBackground(Bitmap bmp, int dimPercent, boolean dark) {
        this.customBgBitmap = bmp;
        this.customBgDim = Math.max(0, Math.min(85, dimPercent));
        this.customBgDark = dark;
        invalidate();
    }

    private View findNearestBottomKey(ViewGroup bottomBar, float parentX) {
        float bx = parentX - bottomBar.getLeft();
        View best = null;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < bottomBar.getChildCount(); i++) {
            View child = bottomBar.getChildAt(i);
            if (child == null || child.getVisibility() != VISIBLE) continue;
            float l = child.getLeft(), r = child.getRight();
            if (r <= l) continue;
            if (bx >= l && bx <= r) return child;
            float dist = (bx < l) ? (l - bx) : (bx - r);
            if (dist < bestDist) {
                bestDist = dist;
                best = child;
            }
        }
        return best;
    }

    private boolean dispatchToBottomChild(ViewGroup bottomBar, View child, android.view.MotionEvent ev, int pointerIdx) {
        float bx = ev.getX(pointerIdx) - bottomBar.getLeft();
        float by = ev.getY(pointerIdx) - bottomBar.getTop();
        float lx = Math.max(1f, Math.min(child.getWidth() - 1f, bx - child.getLeft()));
        float ly = Math.max(1f, Math.min(child.getHeight() - 1f, by - child.getTop()));
        android.view.MotionEvent copy = android.view.MotionEvent.obtain(
            ev.getDownTime(), ev.getEventTime(), ev.getActionMasked() == android.view.MotionEvent.ACTION_POINTER_DOWN
                ? android.view.MotionEvent.ACTION_DOWN
                : (ev.getActionMasked() == android.view.MotionEvent.ACTION_POINTER_UP ? android.view.MotionEvent.ACTION_UP : ev.getActionMasked()),
            lx, ly, ev.getMetaState());
        boolean handled = child.dispatchTouchEvent(copy);
        copy.recycle();
        return handled;
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (lightMoveListener != null && getWidth() > 0 && getHeight() > 0) {
            int act = ev.getActionMasked();
            if (act == android.view.MotionEvent.ACTION_DOWN || act == android.view.MotionEvent.ACTION_MOVE) {
                long now = SystemClock.uptimeMillis();
                if (act == android.view.MotionEvent.ACTION_DOWN || now - lastLightUpdateMs >= 24L) {
                    lastLightUpdateMs = now;
                    float px = Math.max(0f, Math.min(1f, ev.getX() / getWidth()));
                    float py = Math.max(0f, Math.min(1f, ev.getY() / getHeight()));
                    float angle = (float) (Math.atan2(py - 0.5, px - 0.5) * (180.0 / Math.PI) + 180.0);
                    lightMoveListener.onLightPointer(angle, px, py);
                }
            }
        }
        View bbView = findViewById(R.id.bottomBar);
        if (bbView instanceof ViewGroup && bbView.getVisibility() == VISIBLE) {
            ViewGroup bb = (ViewGroup) bbView;
            int action = ev.getActionMasked();
            int pIdx = ev.getActionIndex();
            int pId = ev.getPointerId(pIdx);
            if (action == android.view.MotionEvent.ACTION_DOWN || action == android.view.MotionEvent.ACTION_POINTER_DOWN) {
                float px = ev.getX(pIdx);
                float py = ev.getY(pIdx);
                float padTop = 10f * getResources().getDisplayMetrics().density;
                float padBot = 14f * getResources().getDisplayMetrics().density;
                if (py >= bb.getTop() - padTop && py <= bb.getBottom() + padBot) {
                    View exact = null;
                    float bx = px - bb.getLeft();
                    float by = py - bb.getTop();
                    for (int i = 0; i < bb.getChildCount(); i++) {
                        View c = bb.getChildAt(i);
                        if (c != null && c.getVisibility() == VISIBLE
                                && bx >= c.getLeft() && bx <= c.getRight()
                                && by >= c.getTop() && by <= c.getBottom()) {
                            exact = c;
                            break;
                        }
                    }
                    if (exact == null) {
                        View nearest = findNearestBottomKey(bb, px);
                        if (nearest != null) {
                            bottomDelegated.put(pId, nearest);
                            return dispatchToBottomChild(bb, nearest, ev, pIdx);
                        }
                    }
                }
            } else if (bottomDelegated.size() > 0) {
                if (action == android.view.MotionEvent.ACTION_MOVE) {
                    boolean any = false;
                    for (int i = 0; i < ev.getPointerCount(); i++) {
                        View target = bottomDelegated.get(ev.getPointerId(i));
                        if (target != null) {
                            dispatchToBottomChild(bb, target, ev, i);
                            any = true;
                        }
                    }
                    if (any && bottomDelegated.size() == ev.getPointerCount()) return true;
                } else if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_POINTER_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
                    View target = bottomDelegated.get(pId);
                    if (target != null) {
                        bottomDelegated.remove(pId);
                        if (action == android.view.MotionEvent.ACTION_CANCEL) bottomDelegated.clear();
                        return dispatchToBottomChild(bb, target, ev, pIdx);
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev);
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

    private void finishBurst(LightBurst lb) {
        if (lb == null) return;
        restoreHiddenKey(lb, false);
        if (lb.keySnapshot != null) {
            try {
                if (!lb.keySnapshot.isRecycled()) lb.keySnapshot.recycle();
            } catch (Throwable ignored) {}
            lb.keySnapshot = null;
        }
    }

    private void restoreHiddenKey(LightBurst lb, boolean withPop) {
        if (lb == null || lb.keyRestored) return;
        lb.keyRestored = true;
        View kv = lb.hiddenKeyRef != null ? lb.hiddenKeyRef.get() : null;
        if (kv != null) {
            kv.animate().cancel();
            kv.setAlpha(1f);
            if (withPop) {
                kv.setScaleX(1.06f);
                kv.setScaleY(1.06f);
                kv.animate().scaleX(1f).scaleY(1f).translationY(0f).setDuration(120).start();
            } else {
                kv.setScaleX(1f);
                kv.setScaleY(1f);
                kv.setTranslationY(0f);
            }
        }
    }

    public boolean isKeyCurrentlyExploding(View keyView) {
        if (keyView == null) return false;
        for (int i = 0; i < activeBursts.size(); i++) {
            LightBurst lb = activeBursts.get(i);
            if (!lb.keyRestored && lb.hiddenKeyRef != null && lb.hiddenKeyRef.get() == keyView) {
                return true;
            }
        }
        return false;
    }

    public void restoreKeyBeforeCapture(View keyView) {
        if (keyView == null) return;
        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            LightBurst lb = activeBursts.get(i);
            if (lb.hiddenKeyRef != null && lb.hiddenKeyRef.get() == keyView) {
                finishBurst(lb);
                activeBursts.remove(i);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            finishBurst(activeBursts.get(i));
        }
        activeBursts.clear();
        super.onDetachedFromWindow();
    }

    public void triggerKeyLightEffect(float left, float top, float right, float bottom, float cornerR, int accentColor, String effectType, boolean underOnly) {
        triggerKeyLightEffect(left, top, right, bottom, cornerR, accentColor, effectType, underOnly, null, null);
    }

    public void triggerKeyLightEffect(float left, float top, float right, float bottom, float cornerR, int accentColor, String effectType, boolean underOnly, Bitmap keySnapshot, View hiddenKeyView) {
        if (effectType == null || "none".equals(effectType)) {
            if (keySnapshot != null && !keySnapshot.isRecycled()) keySnapshot.recycle();
            return;
        }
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
        if ("colorpop".equals(effectType)) {
            b.color = COLOR_POP_PALETTE[colorCycleIdx % COLOR_POP_PALETTE.length];
            colorCycleIdx = (colorCycleIdx + 1) % COLOR_POP_PALETTE.length;
        } else {
            b.color = accentColor;
        }
        b.type = effectType;
        b.seed = (float) (Math.random() * Math.PI * 2.0);
        // Real key explosion renders in dispatchDraw so flying fragments of the key soar cleanly across neighboring keys
        b.underOnly = "burst".equals(effectType) ? false : underOnly;
        b.keySnapshot = keySnapshot;
        if (hiddenKeyView != null) {
            b.hiddenKeyRef = new WeakReference<>(hiddenKeyView);
            b.keyRestored = false;
            hiddenKeyView.animate().cancel();
            hiddenKeyView.setAlpha(0f);
        } else {
            b.keyRestored = true;
        }
        if (activeBursts.size() > 14) {
            finishBurst(activeBursts.remove(0));
        }
        activeBursts.add(b);
        postInvalidateOnAnimation();
    }

    private float getDuration(String type) {
        if ("burst".equals(type)) return 700f;
        if ("colorpop".equals(type)) return 520f;
        if ("sparks".equals(type)) return 520f;
        return 480f;
    }

    private void drawCustomBackgroundPhoto(Canvas canvas) {
        if (customBgBitmap == null || customBgBitmap.isRecycled()) return;
        int vw = getWidth();
        int vh = getHeight();
        if (vw <= 0 || vh <= 0) return;

        int bw = customBgBitmap.getWidth();
        int bh = customBgBitmap.getHeight();
        if (bw <= 0 || bh <= 0) return;

        float scale = Math.max((float) vw / bw, (float) vh / bh);
        float dx = (vw - bw * scale) * 0.5f;
        float dy = (vh - bh * scale) * 0.5f;

        bgMatrix.reset();
        bgMatrix.postScale(scale, scale);
        bgMatrix.postTranslate(dx, dy);

        float r = dp(20f);
        bgRect.set(0f, 0f, vw, vh);
        bgClipPath.reset();
        bgClipPath.addRoundRect(bgRect, new float[]{r, r, r, r, 0f, 0f, 0f, 0f}, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(bgClipPath);
        canvas.drawBitmap(customBgBitmap, bgMatrix, bgPaint);

        // Adjustable dim/scrim overlay so keys stay crisp and readable over any photo
        int scrimAlpha = Math.round((customBgDim / 100f) * 235f);
        if (scrimAlpha > 0) {
            fxPaint.setShader(null);
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setColor(customBgDark ? Color.argb(scrimAlpha, 6, 9, 16) : Color.argb(scrimAlpha, 245, 247, 252));
            canvas.drawRect(bgRect, fxPaint);
        }
        canvas.restore();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawCustomBackgroundPhoto(canvas);

        if (activeBursts.isEmpty()) return;
        long now = SystemClock.uptimeMillis();
        boolean anyAlive = false;
        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            LightBurst lb = activeBursts.get(i);
            float p = (now - lb.startMs) / getDuration(lb.type);
            if (p >= 1f) {
                finishBurst(lb);
                activeBursts.remove(i);
                continue;
            }
            anyAlive = true;
            // STRICTLY UNDER KEYS & LETTERS when underOnly == true
            if (lb.underOnly) {
                drawEffect(canvas, lb, p, true);
            }
        }
        if (anyAlive) {
            postInvalidateOnAnimation();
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
                finishBurst(lb);
                activeBursts.remove(i);
                continue;
            }
            anyAlive = true;
            // STRICTLY ON TOP OF KEYS when underOnly == false
            if (!lb.underOnly) {
                drawEffect(canvas, lb, p, false);
            }
        }
        if (anyAlive) {
            postInvalidateOnAnimation();
        }
    }

    private void drawEffect(Canvas canvas, LightBurst lb, float p, boolean isUnderLayer) {
        float ease = 1f - (1f - p) * (1f - p);
        float ease3 = 1f - (1f - p) * (1f - p) * (1f - p);
        float fade = (1f - p) * (1f - p * 0.22f);
        int cr = Color.red(lb.color), cg = Color.green(lb.color), cb = Color.blue(lb.color);
        int br = Math.min(255, cr + 95), bg = Math.min(255, cg + 95), bb = Math.min(255, cb + 95);
        float kw = Math.max(dp(24f), lb.right - lb.left);
        float kh = Math.max(dp(24f), lb.bottom - lb.top);

        // Boost spread/intensity slightly when rendering UNDER semi-opaque keys so it shines vividly around them,
        // and moderate fill alpha when rendering OVER keys so key labels remain clearly readable!
        float alphaMult = isUnderLayer ? 1.0f : 0.86f;
        float underExpand = isUnderLayer ? dp(5f) : 0f;

        if ("burst".equals(lb.type)) {
            // === REAL PHYSICAL KEY EXPLOSION: THE ACTUAL KEY BITMAP & LETTER SHATTER INTO 16 TUMBLING PIECES & REASSEMBLE ===
            // Real keyView is hidden (alpha = 0f) until p >= 0.90f when all 16 real pieces lock seamlessly back into place!
            final float splitP = 0.44f;
            final float lockP = 0.90f;

            if (p >= lockP && !lb.keyRestored) {
                restoreHiddenKey(lb, true);
            }

            float blastFactor;
            if (p <= splitP) {
                float t = p / splitP;
                blastFactor = 1f - (1f - t) * (1f - t) * (1f - t); // explosive detonation ease-out
            } else if (p < lockP) {
                float t = (p - splitP) / (lockP - splitP);
                float smooth = t * t * (3f - 2f * t);
                blastFactor = Math.max(0f, 1f - smooth);
            } else {
                blastFactor = 0f;
            }

            // 1. Fiery blast core + pressurized shockwave + smoke/sparks on detonation (p: 0.0 .. 0.46)
            if (p < 0.46f) {
                float sT = p / 0.46f;
                float sFade = (1f - sT) * (1f - sT * 0.35f);
                float blastR = dp(16f) + dp(56f) * (1f - (1f - sT) * (1f - sT));

                // Hot fiery core fireball
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setShader(new RadialGradient(
                        lb.x, lb.y, Math.max(1f, blastR * 0.92f),
                        new int[]{
                                Color.argb(Math.round(250 * sFade), 255, 252, 230),
                                Color.argb(Math.round(220 * sFade), 255, 168, 40),
                                Color.argb(Math.round(145 * sFade), 255, 68, 30),
                                Color.TRANSPARENT
                        },
                        new float[]{0f, 0.32f, 0.65f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(lb.x, lb.y, blastR * 0.92f, fxPaint);
                fxPaint.setShader(null);

                // Expanding shockwave ring
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(3.4f) * sFade + dp(0.7f));
                fxPaint.setColor(Color.argb(Math.round(230 * sFade), 255, 224, 140));
                canvas.drawCircle(lb.x, lb.y, blastR, fxPaint);

                // 14 hot sparks shooting out from blast center
                fxPaint.setStyle(Paint.Style.FILL);
                for (int k = 0; k < 14; k++) {
                    double a = lb.seed + k * (Math.PI * 2.0 / 14.0) + 0.14 * Math.sin(k * 2.7);
                    float sp = 0.65f + 0.55f * ((k * 19 % 7) / 6f);
                    float d = dp(10f) + dp(62f) * (1f - (1f - sT) * (1f - sT)) * sp;
                    float ex = lb.x + (float) Math.cos(a) * d;
                    float ey = lb.y + (float) Math.sin(a) * d + dp(12f) * sT * sT;
                    fxPaint.setColor(k % 2 == 0
                            ? Color.argb(Math.round(255 * sFade), 255, 235, 150)
                            : Color.argb(Math.round(235 * sFade), 255, 105, 45));
                    canvas.drawCircle(ex, ey, dp(2.2f) * sFade + dp(0.6f), fxPaint);
                }
            }

            // 2. Slice the ACTUAL captured key bitmap (with its glass face + real letter!) into 4x4 = 16 real tumbling shards
            if (p < lockP) {
                Bitmap snap = lb.keySnapshot;
                boolean hasSnap = snap != null && !snap.isRecycled() && snap.getWidth() > 4 && snap.getHeight() > 4;
                int cols = 4, rows = 4;
                float cellW = kw / cols;
                float cellH = kh / rows;
                int bmpW = hasSnap ? snap.getWidth() : 0;
                int bmpH = hasSnap ? snap.getHeight() : 0;
                float maxTravel = dp(52f);

                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        int idx = r * cols + c;
                        float origCx = lb.left + (c + 0.5f) * cellW;
                        float origCy = lb.top + (r + 0.5f) * cellH;
                        float dx = origCx - lb.x;
                        float dy = origCy - lb.y;
                        double ang = Math.atan2(dy, dx) + 0.24 * Math.sin(lb.seed + idx * 2.1);
                        float speed = 0.58f + 0.64f * (((idx * 37 + 11) % 13) / 12f);
                        float dist = maxTravel * blastFactor * speed;
                        float grav = dp(16f) * blastFactor * blastFactor;

                        float curCx = origCx + (float) Math.cos(ang) * dist;
                        float curCy = origCy + (float) Math.sin(ang) * dist + grav;
                        float rotDeg = ((idx % 2 == 0) ? 1f : -1f) * blastFactor * (75f + (idx % 5) * 34f);
                        float scaleTile = 1f - 0.14f * blastFactor;

                        canvas.save();
                        canvas.translate(curCx, curCy);
                        canvas.rotate(rotDeg);
                        canvas.scale(scaleTile, scaleTile);

                        float hw = cellW * 0.51f;
                        float hh = cellH * 0.51f;

                        // Subtle drop shadow under flying shard for real 3D lifted depth
                        if (blastFactor > 0.05f) {
                            tmpRect.set(-hw + dp(1.5f), -hh + dp(2.5f), hw + dp(1.5f), hh + dp(2.5f));
                            fxPaint.setShader(null);
                            fxPaint.setStyle(Paint.Style.FILL);
                            fxPaint.setColor(Color.argb(Math.round(105 * blastFactor), 0, 0, 0));
                            canvas.drawRoundRect(tmpRect, dp(2f), dp(2f), fxPaint);
                        }

                        tmpRect.set(-hw, -hh, hw, hh);
                        if (hasSnap) {
                            int sx0 = Math.round((c / (float) cols) * bmpW);
                            int sy0 = Math.round((r / (float) rows) * bmpH);
                            int sx1 = Math.max(sx0 + 1, Math.round(((c + 1) / (float) cols) * bmpW));
                            int sy1 = Math.max(sy0 + 1, Math.round(((r + 1) / (float) rows) * bmpH));
                            tmpSrcRect.set(sx0, sy0, Math.min(bmpW, sx1), Math.min(bmpH, sy1));
                            shardBmpPaint.setAlpha(255);
                            canvas.drawBitmap(snap, tmpSrcRect, tmpRect, shardBmpPaint);
                        } else {
                            fxPaint.setShader(null);
                            fxPaint.setStyle(Paint.Style.FILL);
                            fxPaint.setColor(Color.argb(220, cr, cg, cb));
                            canvas.drawRoundRect(tmpRect, dp(2.5f), dp(2.5f), fxPaint);
                        }

                        // Glowing fracture rim: fiery orange on blast-out, bright electric accent on magnetic return!
                        if (blastFactor > 0.04f) {
                            fxPaint.setShader(null);
                            fxPaint.setStyle(Paint.Style.STROKE);
                            fxPaint.setStrokeWidth(dp(1.25f));
                            if (p < splitP) {
                                fxPaint.setColor(Color.argb(Math.round(220 * blastFactor), 255, 190, 90));
                            } else {
                                fxPaint.setColor(Color.argb(Math.round(215 * blastFactor), br, bg, bb));
                            }
                            canvas.drawRect(tmpRect, fxPaint);
                        }
                        canvas.restore();
                    }
                }
            }

            // 3. Re-assembly lock-in flash ring right when the real key pops back into place (p: 0.84 .. 1.0)
            if (p > 0.84f) {
                float fT = (p - 0.84f) / 0.16f;
                float env = (float) Math.sin(fT * Math.PI);
                tmpRect.set(lb.left, lb.top, lb.right, lb.bottom);
                fxPaint.setShader(null);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(2.8f) * env + dp(0.6f));
                fxPaint.setColor(Color.argb(Math.round(235 * env), br, bg, bb));
                canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);
            }

        } else if ("colorpop".equals(lb.type)) {
            // === EVERY KEYPRESS LIGHTS UP IN A BRAND NEW VIVID COLOR ===
            float popIn = Math.min(1f, p / 0.14f);
            float popFade = (p < 0.25f) ? popIn : Math.max(0f, 1f - (p - 0.25f) / 0.75f);
            popFade = popFade * popFade;

            // 1. Soft colored backlight bloom around the key
            float haloR = Math.max(kw, kh) * 0.72f + dp(26f) * ease + underExpand * 2.2f;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, haloR),
                    new int[]{
                            Color.argb(Math.round((isUnderLayer ? 235 : 135) * popFade), cr, cg, cb),
                            Color.argb(Math.round((isUnderLayer ? 150 : 75) * popFade), cr, cg, cb),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, haloR, fxPaint);
            fxPaint.setShader(null);

            // 2. Rounded key color glaze (vivid translucent tint over key, or bold glow card under key)
            tmpRect.set(lb.left - underExpand, lb.top - underExpand, lb.right + underExpand, lb.bottom + underExpand);
            float r = lb.cornerR + underExpand * 0.4f;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setColor(Color.argb(Math.round((isUnderLayer ? 235 : 138) * popFade), cr, cg, cb));
            canvas.drawRoundRect(tmpRect, r, r, fxPaint);

            // 3. Crisp neon key rim in the same tap color
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(isUnderLayer ? 4.0f : 2.6f) * popFade + dp(0.7f));
            fxPaint.setColor(Color.argb(Math.round(250 * popFade), br, bg, bb));
            canvas.drawRoundRect(tmpRect, r, r, fxPaint);

        } else if ("ripple".equals(lb.type)) {
            float rad = dp(18f) + dp(56f) * ease3 + underExpand * 1.5f;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, rad),
                    new int[]{
                            Color.argb(Math.round(165 * fade * alphaMult), br, bg, bb),
                            Color.argb(Math.round(98 * fade * alphaMult), cr, cg, cb),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
            fxPaint.setShader(null);

            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(2.4f) * fade + dp(0.6f));
            fxPaint.setColor(Color.argb(Math.round(175 * fade * alphaMult), 0, 235, 255));
            canvas.drawCircle(lb.x, lb.y, rad * 1.04f, fxPaint);

            fxPaint.setStrokeWidth(dp(3.2f) * fade + dp(0.7f));
            fxPaint.setColor(Color.argb(Math.round(230 * fade * alphaMult), br, bg, bb));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);

            if (p < 0.45f) {
                float rFade = 1f - p / 0.45f;
                tmpRect.set(lb.left - underExpand, lb.top - underExpand, lb.right + underExpand, lb.bottom + underExpand);
                fxPaint.setStrokeWidth(dp(2.4f) * rFade);
                fxPaint.setColor(Color.argb(Math.round(220 * rFade), br, bg, bb));
                canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);
            }

        } else if ("glow".equals(lb.type)) {
            float rad = dp(30f) + dp(44f) * ease + underExpand * 2.0f;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, rad),
                    new int[]{
                            Color.argb(Math.round((isUnderLayer ? 245 : 155) * fade), Math.min(255, cr + 120), Math.min(255, cg + 120), Math.min(255, cb + 120)),
                            Color.argb(Math.round((isUnderLayer ? 195 : 115) * fade), cr, cg, cb),
                            Color.argb(Math.round(85 * fade), cr, cg, cb),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.36f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
            fxPaint.setShader(null);

            tmpRect.set(lb.left - underExpand, lb.top - underExpand, lb.right + underExpand, lb.bottom + underExpand);
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(5.2f) * fade + dp(1.0f));
            fxPaint.setColor(Color.argb(Math.round(135 * fade), cr, cg, cb));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);

            fxPaint.setStrokeWidth(dp(2.1f) * fade + dp(0.5f));
            fxPaint.setColor(Color.argb(Math.round(245 * fade), Math.min(255, cr + 120), Math.min(255, cg + 120), Math.min(255, cb + 120)));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);

        } else if ("sparks".equals(lb.type)) {
            fxPaint.setShader(null);
            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            int count = 18;
            for (int k = 0; k < count; k++) {
                double ang = lb.seed + k * (Math.PI * 2.0 / count) + 0.12 * Math.sin(k * 3.1);
                float sp = 0.65f + 0.48f * ((k * 23 % 9) / 9f);
                float dHead = dp(10f) + (dp(56f) + underExpand * 2f) * ease3 * sp;
                float dTail = Math.max(dp(4f), dHead - dp(14f) * (1f - p * 0.6f));
                float hx = lb.x + (float) Math.cos(ang) * dHead;
                float hy = lb.y + (float) Math.sin(ang) * dHead + dp(14f) * p * p;
                float tx = lb.x + (float) Math.cos(ang) * dTail;
                float ty = lb.y + (float) Math.sin(ang) * dTail + dp(10f) * p * p;

                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(3.4f) * fade + dp(0.8f));
                fxPaint.setColor(Color.argb(Math.round(160 * fade), cr, cg, cb));
                canvas.drawLine(tx, ty, hx, hy, fxPaint);

                fxPaint.setStrokeWidth(dp(1.5f) * fade + dp(0.4f));
                fxPaint.setColor(Color.argb(Math.round(255 * fade), 255, 250, 235));
                canvas.drawLine(tx + (hx - tx) * 0.35f, ty + (hy - ty) * 0.35f, hx, hy, fxPaint);

                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(255 * fade), 255, 255, 255));
                canvas.drawCircle(hx, hy, dp(2.0f) * fade + dp(0.5f), fxPaint);
            }

        } else if ("aurora".equals(lb.type)) {
            float aRad = dp(26f) + dp(46f) * ease + underExpand * 2f;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, aRad),
                    new int[]{
                            Color.argb(Math.round(185 * fade * alphaMult), 0, 245, 184),
                            Color.argb(Math.round(140 * fade * alphaMult), 0, 212, 255),
                            Color.argb(Math.round(100 * fade * alphaMult), 155, 92, 255),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.36f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, aRad, fxPaint);
            fxPaint.setShader(null);

            tmpRect.set(lb.left - underExpand, lb.top - underExpand, lb.right + underExpand, lb.bottom + underExpand);
            float sweepX = lb.left + (kw + dp(24f)) * ease - dp(12f);
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(3.4f) * fade + dp(0.7f));
            fxPaint.setShader(new LinearGradient(
                    sweepX - dp(26f), lb.top, sweepX + dp(26f), lb.bottom,
                    new int[]{
                            Color.argb(Math.round(230 * fade), 0, 255, 190),
                            Color.argb(Math.round(240 * fade), 0, 215, 255),
                            Color.argb(Math.round(220 * fade), 178, 98, 255)
                    },
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);
            fxPaint.setShader(null);

            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            fxPaint.setStrokeWidth(dp(2.2f) * fade);
            for (int wIdx = 0; wIdx < 3; wIdx++) {
                float yOff = dp(6f + wIdx * 7f) * ease;
                fxPaint.setColor(wIdx == 0 ? Color.argb(Math.round(180 * fade), 0, 255, 195)
                        : (wIdx == 1 ? Color.argb(Math.round(160 * fade), 80, 215, 255)
                                     : Color.argb(Math.round(145 * fade), 185, 110, 255)));
                fxPath.reset();
                float sx = lb.left + dp(2f);
                float ex = lb.right - dp(2f);
                float midY = lb.top - yOff;
                fxPath.moveTo(sx, midY + dp(3f) * (float) Math.sin(p * 8f + wIdx));
                fxPath.quadTo(lb.x, midY - dp(5f) * (float) Math.cos(p * 7f + wIdx), ex, midY + dp(3f) * (float) Math.sin(p * 8f + wIdx + 2f));
                canvas.drawPath(fxPath, fxPaint);
            }

        } else if ("plasma".equals(lb.type)) {
            // === MOLTEN PLASMA BLOOM + GLOWING KEY RIM + RISING EMBERS ===
            float pRad = dp(24f) + dp(44f) * ease + underExpand * 2f;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, pRad),
                    new int[]{
                            Color.argb(Math.round(210 * fade * alphaMult), 255, 224, 96),
                            Color.argb(Math.round(160 * fade * alphaMult), 255, 96, 56),
                            Color.argb(Math.round(100 * fade * alphaMult), 220, 32, 130),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.40f, 0.76f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, pRad, fxPaint);
            fxPaint.setShader(null);

            tmpRect.set(lb.left - underExpand, lb.top - underExpand, lb.right + underExpand, lb.bottom + underExpand);
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(3.8f) * fade + dp(0.6f));
            fxPaint.setColor(Color.argb(Math.round(215 * fade), 255, 110, 48));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);
            fxPaint.setStrokeWidth(dp(1.6f) * fade);
            fxPaint.setColor(Color.argb(Math.round(245 * fade), 255, 238, 140));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);

            fxPaint.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 12; k++) {
                float xFrac = (((k * 37 + 11) % 10) / 10f) - 0.5f;
                float ex = lb.x + xFrac * kw * 1.15f + dp(6f) * (float) Math.sin(p * 10f + k);
                float ey = lb.y - dp(8f) - (dp(48f) + underExpand) * ease3 * (0.55f + 0.45f * ((k * 13 % 7) / 6f));
                float er = dp(2.4f) * fade + dp(0.6f);
                fxPaint.setColor(k % 2 == 0 ? Color.argb(Math.round(245 * fade), 255, 224, 96)
                                            : Color.argb(Math.round(230 * fade), 255, 86, 128));
                canvas.drawCircle(ex, ey, er, fxPaint);
            }

        } else if ("prism".equals(lb.type)) {
            float prRad = dp(22f) + dp(38f) * ease + underExpand * 2f;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, prRad),
                    new int[]{
                            Color.argb(Math.round(175 * fade * alphaMult), 255, 255, 255),
                            Color.argb(Math.round(125 * fade * alphaMult), 130, 225, 255),
                            Color.argb(Math.round(90 * fade * alphaMult), 235, 155, 255),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.42f, 0.78f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, prRad, fxPaint);
            fxPaint.setShader(null);

            int[] prismCols = {
                    Color.argb(Math.round(235 * fade), 100, 235, 255),
                    Color.argb(Math.round(235 * fade), 200, 140, 255),
                    Color.argb(Math.round(235 * fade), 255, 145, 215),
                    Color.argb(Math.round(235 * fade), 255, 225, 130),
                    Color.argb(Math.round(235 * fade), 115, 255, 210),
                    Color.argb(Math.round(235 * fade), 255, 255, 255)
            };
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            for (int k = 0; k < 6; k++) {
                double ang = lb.seed + k * (Math.PI / 3.0) + p * 0.45;
                float d1 = dp(8f) + dp(14f) * ease;
                float d2 = dp(18f) + dp(40f) * ease3 + underExpand;
                fxPaint.setStrokeWidth(dp(2.0f) * fade + dp(0.5f));
                fxPaint.setColor(prismCols[k % prismCols.length]);
                canvas.drawLine(
                        lb.x + (float) Math.cos(ang) * d1,
                        lb.y + (float) Math.sin(ang) * d1,
                        lb.x + (float) Math.cos(ang) * d2,
                        lb.y + (float) Math.sin(ang) * d2,
                        fxPaint);
            }
            fxPaint.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 8; k++) {
                double ang = lb.seed * 1.4 + k * (Math.PI / 4.0);
                float dist = dp(14f) + dp(34f) * ease + underExpand;
                float gx = lb.x + (float) Math.cos(ang) * dist;
                float gy = lb.y + (float) Math.sin(ang) * dist;
                float s = dp(3.8f) * fade;
                fxPath.reset();
                fxPath.moveTo(gx, gy - s);
                fxPath.lineTo(gx + s * 0.65f, gy);
                fxPath.lineTo(gx, gy + s);
                fxPath.lineTo(gx - s * 0.65f, gy);
                fxPath.close();
                fxPaint.setColor(prismCols[k % prismCols.length]);
                canvas.drawPath(fxPath, fxPaint);
            }
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
