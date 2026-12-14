package com.ios27.liquidkeyboard;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class VoiceGlowBar extends FrameLayout {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bottomGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pillRect = new RectF();

    private ImageView ivMic;
    private TextView tvStatus;
    private ImageButton btnClose;

    private boolean isDark = true;
    private float breathePhase = 0f;
    private float rippleProgress = 1f;
    private float smoothRms = 0f;
    private float targetRms = 0f;
    private ValueAnimator breatheAnim;
    private ValueAnimator rippleAnim;

    public VoiceGlowBar(Context context) {
        super(context);
        init(context);
    }

    public VoiceGlowBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private void init(Context ctx) {
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1.1f));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        int padH = Math.round(dp(8));
        row.setPadding(padH, 0, padH, 0);
        LayoutParams rowLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        addView(row, rowLp);

        ivMic = new ImageView(ctx);
        ivMic.setImageResource(R.drawable.ic_mic);
        ivMic.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int micPad = Math.round(dp(7));
        ivMic.setPadding(micPad, micPad, micPad, micPad);
        LinearLayout.LayoutParams micLp = new LinearLayout.LayoutParams(Math.round(dp(34)), Math.round(dp(34)));
        row.addView(ivMic, micLp);

        tvStatus = new TextView(ctx);
        tvStatus.setTextSize(15f);
        tvStatus.setSingleLine(true);
        tvStatus.setEllipsize(TextUtils.TruncateAt.END);
        tvStatus.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        tvLp.setMargins(Math.round(dp(8)), 0, Math.round(dp(8)), 0);
        row.addView(tvStatus, tvLp);

        btnClose = new ImageButton(ctx);
        btnClose.setImageResource(R.drawable.ic_close);
        btnClose.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int closePad = Math.round(dp(6));
        btnClose.setPadding(closePad, closePad, closePad, closePad);
        btnClose.setStateListAnimator(null);
        btnClose.setContentDescription("بستن");
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(Math.round(dp(28)), Math.round(dp(28)));
        row.addView(btnClose, closeLp);

        applyStyle(true, Typeface.DEFAULT);
    }

    public void applyStyle(boolean dark, Typeface tf) {
        this.isDark = dark;
        tvStatus.setTextColor(dark ? Color.parseColor("#F5F8FF") : Color.parseColor("#121726"));
        if (tf != null) tvStatus.setTypeface(tf);
        ivMic.setColorFilter(dark ? Color.WHITE : Color.parseColor("#0A4A7A"));

        GradientDrawable closeBg = new GradientDrawable();
        closeBg.setShape(GradientDrawable.OVAL);
        closeBg.setColor(dark ? Color.parseColor("#2BFFFFFF") : Color.parseColor("#1A000000"));
        btnClose.setBackground(closeBg);
        btnClose.setColorFilter(dark ? Color.parseColor("#E6FFFFFF") : Color.parseColor("#CC1C1C1E"));
        invalidate();
    }

    public void setStatusText(String text) {
        if (tvStatus != null) {
            tvStatus.setText(text);
        }
    }

    public void setOnCloseClickListener(OnClickListener l) {
        if (btnClose != null) btnClose.setOnClickListener(l);
    }

    public void setOnMicTapListener(OnClickListener l) {
        if (ivMic != null) ivMic.setOnClickListener(l);
        if (tvStatus != null) tvStatus.setOnClickListener(l);
    }

    public void setVoiceLevel(float rmsdB) {
        float norm = (rmsdB + 2f) / 12f;
        if (norm < 0f) norm = 0f;
        if (norm > 1f) norm = 1f;
        this.targetRms = norm;
    }

    public void startGlowAnimation() {
        stopGlowAnimation();
        smoothRms = 0.15f;
        targetRms = 0.15f;

        rippleProgress = 0f;
        rippleAnim = ValueAnimator.ofFloat(0f, 1f);
        rippleAnim.setDuration(520);
        rippleAnim.addUpdateListener(a -> {
            rippleProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        rippleAnim.start();

        breatheAnim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
        breatheAnim.setDuration(1800);
        breatheAnim.setRepeatCount(ValueAnimator.INFINITE);
        breatheAnim.setInterpolator(new LinearInterpolator());
        breatheAnim.addUpdateListener(a -> {
            breathePhase = (float) a.getAnimatedValue();
            smoothRms += (targetRms - smoothRms) * 0.22f;
            targetRms *= 0.94f;
            invalidate();
        });
        breatheAnim.start();
    }

    public void stopGlowAnimation() {
        if (breatheAnim != null) {
            breatheAnim.cancel();
            breatheAnim = null;
        }
        if (rippleAnim != null) {
            rippleAnim.cancel();
            rippleAnim = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopGlowAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float r = h / 2f;
        float inset = dp(1f);
        pillRect.set(inset, inset, w - inset, h - inset);

        bgPaint.setColor(isDark ? Color.parseColor("#DE121622") : Color.parseColor("#EDF2F7FF"));
        canvas.drawRoundRect(pillRect, r, r, bgPaint);

        int save = canvas.save();
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(pillRect, r, r, android.graphics.Path.Direction.CW);
        canvas.clipPath(clip);

        float micCx = dp(25f);
        float micCy = h / 2f;
        float breathe = (float) (0.5 + 0.5 * Math.sin(breathePhase));
        float energy = Math.min(1f, 0.25f + breathe * 0.25f + smoothRms * 0.75f);

        float wideRadius = dp(64f) + dp(34f) * energy;
        int c0 = Color.argb(Math.round((isDark ? 165 : 120) * (0.65f + 0.35f * energy)), 0, 224, 255);
        int c1 = Color.argb(Math.round((isDark ? 115 : 80) * (0.65f + 0.35f * energy)), 48, 128, 255);
        int c2 = Color.argb(Math.round((isDark ? 65 : 42) * (0.65f + 0.35f * energy)), 142, 76, 255);
        auraPaint.setShader(new RadialGradient(
                micCx, micCy, Math.max(1f, wideRadius),
                new int[]{c0, c1, c2, Color.TRANSPARENT},
                new float[]{0f, 0.35f, 0.68f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(micCx, micCy, wideRadius, auraPaint);

        float orbRadius = dp(18f) + dp(8f) * energy;
        auraPaint.setShader(new RadialGradient(
                micCx, micCy, Math.max(1f, orbRadius),
                new int[]{
                        Color.argb(isDark ? 210 : 175, 86, 240, 255),
                        Color.argb(isDark ? 110 : 80, 42, 145, 255),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(micCx, micCy, orbRadius, auraPaint);

        bottomGlowPaint.setShader(new LinearGradient(
                0f, h - dp(4f), w, h - dp(4f),
                new int[]{
                        Color.argb(isDark ? 150 : 110, 0, 229, 255),
                        Color.argb(isDark ? 120 : 85, 64, 140, 255),
                        Color.argb(isDark ? 95 : 65, 160, 88, 255),
                        Color.argb(isDark ? 30 : 20, 160, 88, 255)
                },
                new float[]{0f, 0.30f, 0.65f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0f, h - dp(2.4f), w, h, bottomGlowPaint);

        if (rippleProgress < 1f) {
            float ripR = dp(14f) + rippleProgress * (w * 0.55f);
            int ripAlpha = Math.round((1f - rippleProgress) * (isDark ? 120 : 90));
            ripplePaint.setShader(new RadialGradient(
                    micCx, micCy, Math.max(1f, ripR),
                    new int[]{Color.TRANSPARENT, Color.argb(ripAlpha, 64, 224, 255), Color.TRANSPARENT},
                    new float[]{0.6f, 0.85f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(micCx, micCy, ripR, ripplePaint);
        }

        canvas.restoreToCount(save);

        borderPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{
                        Color.argb(isDark ? 130 : 95, 70, 220, 255),
                        Color.argb(isDark ? 55 : 40, 255, 255, 255),
                        Color.argb(isDark ? 75 : 55, 155, 110, 255)
                },
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(pillRect, r, r, borderPaint);
    }
}
