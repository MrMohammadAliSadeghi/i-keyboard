package com.ios27.liquidkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

public class SwipeOverlayLayout extends FrameLayout {

    public interface OnSwipeWordListener {
        void onSwipeWord(String rawPath);
    }

    private boolean swipeEnabled = true;
    private int trailColor = Color.parseColor("#0A84FF");
    private OnSwipeWordListener listener;

    private final List<float[]> points = new ArrayList<>();
    private final StringBuilder swipedLetters = new StringBuilder();
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path drawPath = new Path();

    private float downX, downY;
    private int activePointerId = -1;
    private boolean multiTouchAborted = false;
    private String startLetter = null;
    private String lastLetter = null;
    private boolean isSwiping = false;
    private float trailAlpha = 1f;
    private final android.util.SparseArray<View> gapDelegatedKeys = new android.util.SparseArray<>();

    public SwipeOverlayLayout(Context context) {
        super(context);
        init();
    }

    public SwipeOverlayLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        setMotionEventSplittingEnabled(true);
        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setStrokeJoin(Paint.Join.ROUND);
        corePaint.setStyle(Paint.Style.STROKE);
        corePaint.setStrokeCap(Paint.Cap.ROUND);
        corePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    private boolean altPopupActive = false;

    public void setAltPopupActive(boolean active) {
        this.altPopupActive = active;
        if (active) {
            isSwiping = false;
            startLetter = null;
            activePointerId = -1;
            points.clear();
            swipedLetters.setLength(0);
            invalidate();
        }
    }

    public void setSwipeEnabled(boolean enabled) {
        this.swipeEnabled = enabled;
    }

    public void setTrailColor(int color) {
        this.trailColor = color;
    }

    public void setOnSwipeWordListener(OnSwipeWordListener l) {
        this.listener = l;
    }

    private static class LightBurst {
        float x, y;
        long startMs;
        int color;
        String type;
        float seed;
    }

    private final List<LightBurst> activeBursts = new ArrayList<>();
    private final Paint fxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public void triggerKeyLightEffect(float cx, float cy, int accentColor, String effectType) {
        if (effectType == null || "none".equals(effectType)) return;
        LightBurst b = new LightBurst();
        b.x = cx;
        b.y = cy;
        b.startMs = android.os.SystemClock.uptimeMillis();
        b.color = accentColor;
        b.type = effectType;
        b.seed = (float) (Math.random() * Math.PI * 2.0);
        if (activeBursts.size() > 14) activeBursts.remove(0);
        activeBursts.add(b);
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (activeBursts.isEmpty()) return;
        long now = android.os.SystemClock.uptimeMillis();
        boolean anyAlive = false;
        int rBase = Color.red(trailColor);
        int gBase = Color.green(trailColor);
        int bBase = Color.blue(trailColor);

        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            LightBurst lb = activeBursts.get(i);
            float dur = "glow".equals(lb.type) ? 380f : 420f;
            float p = (now - lb.startMs) / dur;
            if (p >= 1f) {
                activeBursts.remove(i);
                continue;
            }
            anyAlive = true;
            float ease = 1f - (1f - p) * (1f - p);
            float fade = 1f - p;
            int cr = Color.red(lb.color), cg = Color.green(lb.color), cb = Color.blue(lb.color);

            if ("ripple".equals(lb.type)) {
                float rad = dp(10f) + dp(42f) * ease;
                fxPaint.setShader(null);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(3.2f) * fade + dp(0.8f));
                fxPaint.setColor(Color.argb(Math.round(210 * fade), cr, cg, cb));
                canvas.drawCircle(lb.x, lb.y, rad, fxPaint);

                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setShader(new android.graphics.RadialGradient(
                        lb.x, lb.y, Math.max(1f, rad),
                        new int[]{Color.argb(Math.round(110 * fade), cr, cg, cb), Color.TRANSPARENT},
                        new float[]{0f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
                fxPaint.setShader(null);
            } else if ("glow".equals(lb.type)) {
                float rad = dp(24f) + dp(34f) * ease;
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setShader(new android.graphics.RadialGradient(
                        lb.x, lb.y, Math.max(1f, rad),
                        new int[]{
                                Color.argb(Math.round(215 * fade), Math.min(255, cr + 70), Math.min(255, cg + 70), Math.min(255, cb + 70)),
                                Color.argb(Math.round(135 * fade), cr, cg, cb),
                                Color.TRANSPARENT
                        },
                        new float[]{0f, 0.45f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
                fxPaint.setShader(null);
            } else if ("sparks".equals(lb.type)) {
                fxPaint.setShader(null);
                fxPaint.setStyle(Paint.Style.FILL);
                int count = 10;
                for (int k = 0; k < count; k++) {
                    double ang = lb.seed + (k * Math.PI * 2.0 / count);
                    float dist = dp(10f) + dp(38f) * ease * (0.75f + 0.35f * (k % 3) / 2f);
                    float px = lb.x + (float) (Math.cos(ang) * dist);
                    float py = lb.y + (float) (Math.sin(ang) * dist) + dp(5f) * p * p;
                    float dotR = dp(2.8f) * fade + dp(0.7f);
                    fxPaint.setColor(Color.argb(Math.round(235 * fade), Math.min(255, cr + 55), Math.min(255, cg + 55), Math.min(255, cb + 55)));
                    canvas.drawCircle(px, py, dotR, fxPaint);
                }
            }
        }
        if (anyAlive) {
            postInvalidateOnAnimation();
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private String findLetterAt(float x, float y) {
        if (getChildCount() == 0) return null;
        View rows = getChildAt(0);
        if (!(rows instanceof ViewGroup)) return null;
        ViewGroup vg = (ViewGroup) rows;
        int rx = Math.round(x) - rows.getLeft();
        int ry = Math.round(y) - rows.getTop();
        for (int i = 0; i < vg.getChildCount(); i++) {
            View row = vg.getChildAt(i);
            if (!(row instanceof ViewGroup)) continue;
            if (ry >= row.getTop() && ry <= row.getBottom()) {
                ViewGroup rowVg = (ViewGroup) row;
                int localX = rx - row.getLeft();
                int localY = ry - row.getTop();
                for (int j = 0; j < rowVg.getChildCount(); j++) {
                    View key = rowVg.getChildAt(j);
                    if (key instanceof Button && "SWIPE_KEY".equals(key.getTag())) {
                        if (localX >= key.getLeft() && localX <= key.getRight()
                            && localY >= key.getTop() && localY <= key.getBottom()) {
                            CharSequence t = ((Button) key).getText();
                            if (t != null && t.length() > 0) return t.toString();
                        }
                    }
                }
            }
        }
        return null;
    }

    private void getBoundsInOverlay(View v, float[] out) {
        float l = v.getLeft(), t = v.getTop();
        android.view.ViewParent p = v.getParent();
        while (p instanceof View && p != this) {
            View pv = (View) p;
            l += pv.getLeft() - pv.getScrollX();
            t += pv.getTop() - pv.getScrollY();
            p = pv.getParent();
        }
        out[0] = l;
        out[1] = t;
        out[2] = l + v.getWidth();
        out[3] = t + v.getHeight();
    }

    private View findKeyAtOrNearest(float x, float y, boolean exactOnly) {
        View best = null;
        float bestEdgeDistSq = Float.MAX_VALUE;
        float bestCenterDistSq = Float.MAX_VALUE;
        float maxRadiusSq = dp(44f) * dp(44f);
        float[] box = new float[4];

        java.util.ArrayDeque<View> stack = new java.util.ArrayDeque<>();
        for (int i = 0; i < getChildCount(); i++) stack.add(getChildAt(i));
        while (!stack.isEmpty()) {
            View v = stack.poll();
            if (v == null || v.getVisibility() != VISIBLE) continue;
            if (v instanceof ViewGroup && !(v instanceof Button) && !(v instanceof android.widget.ImageButton) && !v.isClickable()) {
                ViewGroup vg = (ViewGroup) v;
                for (int i = 0; i < vg.getChildCount(); i++) stack.add(vg.getChildAt(i));
                continue;
            }
            if (!(v instanceof Button) && !(v instanceof android.widget.ImageButton)) continue;
            getBoundsInOverlay(v, box);
            float l = box[0], t = box[1], r = box[2], b = box[3];
            if (r <= l || b <= t) continue;
            if (x >= l && x <= r && y >= t && y <= b) {
                return v;
            }
            if (exactOnly) continue;
            float dx = (x < l) ? (l - x) : (x > r ? (x - r) : 0f);
            float dy = (y < t) ? (t - y) : (y > b ? (y - b) : 0f);
            float edgeDistSq = dx * dx + dy * dy;
            if (edgeDistSq <= maxRadiusSq) {
                float cx = (l + r) * 0.5f, cy = (t + b) * 0.5f;
                float cDistSq = (x - cx) * (x - cx) + (y - cy) * (y - cy);
                if (edgeDistSq < bestEdgeDistSq - 0.5f || (Math.abs(edgeDistSq - bestEdgeDistSq) <= 0.5f && cDistSq < bestCenterDistSq)) {
                    bestEdgeDistSq = edgeDistSq;
                    bestCenterDistSq = cDistSq;
                    best = v;
                }
            }
        }
        return best;
    }

    private boolean dispatchClampedToKey(View target, MotionEvent ev, int pointerIdx) {
        float[] box = new float[4];
        getBoundsInOverlay(target, box);
        float px = ev.getX(pointerIdx);
        float py = ev.getY(pointerIdx);
        float localX = Math.max(1f, Math.min(target.getWidth() - 1f, px - box[0]));
        float localY = Math.max(1f, Math.min(target.getHeight() - 1f, py - box[1]));
        int act = ev.getActionMasked();
        int mappedAction = (act == MotionEvent.ACTION_POINTER_DOWN) ? MotionEvent.ACTION_DOWN
                : (act == MotionEvent.ACTION_POINTER_UP ? MotionEvent.ACTION_UP : act);
        MotionEvent copy = MotionEvent.obtain(ev.getDownTime(), ev.getEventTime(), mappedAction, localX, localY, ev.getMetaState());
        boolean handled = target.dispatchTouchEvent(copy);
        copy.recycle();
        return handled;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        int pIdx = ev.getActionIndex();
        int pId = ev.getPointerId(pIdx);
        if (action == MotionEvent.ACTION_DOWN) {
            gapDelegatedKeys.clear();
            View exact = findKeyAtOrNearest(ev.getX(0), ev.getY(0), true);
            if (exact == null) {
                View nearest = findKeyAtOrNearest(ev.getX(0), ev.getY(0), false);
                if (nearest != null) {
                    gapDelegatedKeys.put(pId, nearest);
                    return dispatchClampedToKey(nearest, ev, 0);
                }
            }
        } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
            View exact = findKeyAtOrNearest(ev.getX(pIdx), ev.getY(pIdx), true);
            if (exact == null) {
                View nearest = findKeyAtOrNearest(ev.getX(pIdx), ev.getY(pIdx), false);
                if (nearest != null) {
                    gapDelegatedKeys.put(pId, nearest);
                    return dispatchClampedToKey(nearest, ev, pIdx);
                }
            }
        } else if (gapDelegatedKeys.size() > 0) {
            if (action == MotionEvent.ACTION_MOVE) {
                boolean any = false;
                for (int i = 0; i < ev.getPointerCount(); i++) {
                    View target = gapDelegatedKeys.get(ev.getPointerId(i));
                    if (target != null) {
                        dispatchClampedToKey(target, ev, i);
                        any = true;
                    }
                }
                if (any && gapDelegatedKeys.size() == ev.getPointerCount()) return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
                View target = gapDelegatedKeys.get(pId);
                if (target != null) {
                    gapDelegatedKeys.remove(pId);
                    if (action == MotionEvent.ACTION_CANCEL) gapDelegatedKeys.clear();
                    return dispatchClampedToKey(target, ev, pIdx);
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (!swipeEnabled || altPopupActive) return false;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = ev.getPointerId(0);
                multiTouchAborted = false;
                downX = ev.getX();
                downY = ev.getY();
                isSwiping = false;
                points.clear();
                swipedLetters.setLength(0);
                startLetter = findLetterAt(downX, downY);
                lastLetter = startLetter;
                if (startLetter != null) {
                    points.add(new float[]{downX, downY});
                    swipedLetters.append(startLetter);
                }
                return false;
            case MotionEvent.ACTION_POINTER_DOWN:
                multiTouchAborted = true;
                startLetter = null;
                isSwiping = false;
                activePointerId = -1;
                points.clear();
                swipedLetters.setLength(0);
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!multiTouchAborted && ev.getPointerCount() == 1 && startLetter != null && activePointerId != -1) {
                    int idx = ev.findPointerIndex(activePointerId);
                    if (idx < 0) return false;
                    float mx = ev.getX(idx);
                    float my = ev.getY(idx);
                    float dist = (float) Math.hypot(mx - downX, my - downY);
                    String cur = findLetterAt(mx, my);
                    if ((dist > dp(28) && cur != null && !cur.equals(startLetter)) || dist > dp(46)) {
                        isSwiping = true;
                        trailAlpha = 1f;
                        points.add(new float[]{mx, my});
                        if (cur != null && !cur.equals(lastLetter)) {
                            swipedLetters.append(cur);
                            lastLetter = cur;
                        }
                        invalidate();
                        return true;
                    }
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                startLetter = null;
                isSwiping = false;
                activePointerId = -1;
                multiTouchAborted = false;
                return false;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!isSwiping) return super.onTouchEvent(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                float x = ev.getX();
                float y = ev.getY();
                if (points.isEmpty() || Math.hypot(x - points.get(points.size() - 1)[0], y - points.get(points.size() - 1)[1]) > dp(3)) {
                    points.add(new float[]{x, y});
                    if (points.size() > 70) points.remove(0);
                }
                String cur = findLetterAt(x, y);
                if (cur != null && !cur.equals(lastLetter)) {
                    swipedLetters.append(cur);
                    lastLetter = cur;
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                String resultPath = swipedLetters.toString();
                isSwiping = false;
                startLetter = null;
                if (resultPath.length() >= 2 && listener != null) {
                    listener.onSwipeWord(resultPath);
                }
                fadeOutTrail();
                return true;
            case MotionEvent.ACTION_CANCEL:
                isSwiping = false;
                startLetter = null;
                points.clear();
                invalidate();
                return true;
        }
        return true;
    }

    private void fadeOutTrail() {
        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isSwiping) return;
                trailAlpha -= 0.18f;
                if (trailAlpha <= 0f) {
                    points.clear();
                    trailAlpha = 1f;
                    invalidate();
                } else {
                    invalidate();
                    postDelayed(this, 16);
                }
            }
        }, 16);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (points.size() < 2) return;

        int r = Color.red(trailColor);
        int g = Color.green(trailColor);
        int b = Color.blue(trailColor);

        int n = points.size();
        for (int i = 1; i < n; i++) {
            float progress = (float) i / (float) n;
            float alphaFactor = progress * trailAlpha;
            float w = dp(2.0f + 5.8f * progress);

            glowPaint.setStrokeWidth(w * 2.1f);
            glowPaint.setColor(Color.argb(Math.round(85 * alphaFactor), r, g, b));
            corePaint.setStrokeWidth(w);
            corePaint.setColor(Color.argb(Math.round(235 * alphaFactor), Math.min(255, r + 45), Math.min(255, g + 45), Math.min(255, b + 45)));

            float[] p0 = points.get(i - 1);
            float[] p1 = points.get(i);
            canvas.drawLine(p0[0], p0[1], p1[0], p1[1], glowPaint);
            canvas.drawLine(p0[0], p0[1], p1[0], p1[1], corePaint);
        }
    }
}
