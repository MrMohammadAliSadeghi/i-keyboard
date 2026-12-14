package com.ios27.liquidkeyboard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.content.res.Configuration;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Toast;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.Display;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class IOS27InputMethodService extends InputMethodService {

    private KeyboardPrefs prefs;
    private AudioManager audioManager;
    private android.media.SoundPool iosSoundPool;
    private int sndTapId = 0, sndDeleteId = 0, sndModId = 0;
    private ClipboardManager clipboardManager;

    private LinearLayout rootView;
    private LinearLayout rowsContainer;
    private LinearLayout numpadContainer;
    private LinearLayout suggestionStrip;
    private LinearLayout suggestionsContainer;
    private VoiceGlowBar voiceGlowBar;
    private static volatile String pendingVoiceText = null;
    private static volatile boolean pendingAutoStartVoice = false;
    private static java.lang.ref.WeakReference<IOS27InputMethodService> activeServiceRef = null;

    public static void deliverVoiceResult(String text) {
        pendingVoiceText = text;
        IOS27InputMethodService svc = activeServiceRef != null ? activeServiceRef.get() : null;
        if (svc != null) {
            svc.handler.post(svc::flushPendingVoiceText);
        }
    }

    public static void onMicPermissionGranted() {
        pendingAutoStartVoice = true;
        IOS27InputMethodService svc = activeServiceRef != null ? activeServiceRef.get() : null;
        if (svc != null) {
            svc.handler.postDelayed(svc::checkAutoStartVoice, 180);
        }
    }

    private ImageButton btnQuickSettings;
    private LinearLayout btnClipboardPaste;
    private ImageView ivClipboardIcon;
    private TextView tvClipboardLabel;
    private ImageButton btnQuickNumpad;
    private LinearLayout settingsPanel;
    private boolean isSettingsOpen = false;
    private LinearLayout emojiPanel;
    private TextView tvEmojiCategoryTitle;
    private LinearLayout btnEmojiSearch;
    private ImageView ivEmojiSearchIcon;
    private TextView tvEmojiSearchLabel;
    private HorizontalScrollView emojiFilterScroll;
    private LinearLayout emojiFilterRow;
    private FrameLayout emojiCardFrame;
    private HorizontalScrollView emojiScrollView;
    private HorizontalScrollView emojiTabsDock;
    private LinearLayout emojiTabs;
    private GridLayout emojiGrid;
    private TextView btnEmojiBack;
    private ImageButton btnEmojiBackspace;
    private LinearLayout bottomBar;
    private LinearLayout bottomChin;
    private Button btnMode;
    private ImageButton btnEmoji;
    private ImageButton btnLang;
    private ImageButton btnChinMic;
    private Button btnComma;
    private Button btnNumpadBottom;
    private Button btnSpace;
    private ImageButton btnZwnj;
    private Button btnPeriod;
    private KeyLightContainer keyLightContainer;
    private SwipeOverlayLayout swipeOverlay;
    private ImageButton btnVoice;
    private LinearLayout btnReturn;
    private TextView tvReturnLabel;
    private ImageView ivReturnIcon;
    private SpeechRecognizer speechRecognizer;
    private boolean isVoiceListening = false;
    private List<String> lastSwipeAlts = null;
    private String lastSwipeCommitted = null;

    private String currentMode = "alpha";
    private boolean isShift = false;
    private boolean isCaps = false;
    private boolean isEmojiOpen = false;
    private boolean isNumpadMode = false;
    private boolean numpadPersianDigits = false;
    private int emojiTabIndex = 1;
    private boolean isEmojiSearchOpen = false;
    private int emojiFilterIndex = 0;
    private final List<String> recentEmojis = new ArrayList<>();
    private long lastSpaceTime = 0L;
    private long lastShiftTime = 0L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final PathInterpolator iosPressInterpolator = new PathInterpolator(0.22f, 0.0f, 0.12f, 1.0f);
    private final PathInterpolator springInterpolator = new PathInterpolator(0.16f, 1.12f, 0.28f, 1.0f);
    private final PathInterpolator smoothInterpolator = new PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f);
    private Runnable deleteRunnable;
    private PopupWindow altPopup;
    private PopupWindow keyPreviewPopup;
    private TextView keyPreviewText;
    private Typeface iosFontFa;
    private Typeface iosFontEn;
    private volatile Typeface win11EmojiTf;
    private final android.graphics.Paint emojiGlyphPaint = new android.graphics.Paint();

    @Override
    public void onCreate() {
        super.onCreate();
        activeServiceRef = new java.lang.ref.WeakReference<>(this);
        prefs = new KeyboardPrefs(this);
        for (String e : KeyboardLayouts.EMOJI_CATS[0]) recentEmojis.add(e);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        try {
            android.media.AudioAttributes attrs = new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            iosSoundPool = new android.media.SoundPool.Builder()
                    .setMaxStreams(8)
                    .setAudioAttributes(attrs)
                    .build();
            sndTapId = iosSoundPool.load(this, R.raw.ios_key_tap, 1);
            sndDeleteId = iosSoundPool.load(this, R.raw.ios_key_delete, 1);
            sndModId = iosSoundPool.load(this, R.raw.ios_key_mod, 1);
        } catch (Throwable ignored) {}
        clipboardManager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        try {
            iosFontFa = Typeface.createFromAsset(getAssets(), "fonts/ios_fa.ttf");
        } catch (Throwable ignored) {}
        try {
            iosFontEn = Typeface.createFromAsset(getAssets(), "fonts/ios_en.ttf");
        } catch (Throwable ignored) {}
        new Thread(() -> {
            try {
                Typeface tf = Typeface.createFromAsset(getAssets(), "fonts/win11_3d_emoji.ttf");
                win11EmojiTf = tf;
                handler.post(() -> {
                    if (rootView != null && isEmojiOpen) renderEmojiPanel();
                });
            } catch (Throwable ignored) {}
        }).start();
        prefs.raw().registerOnSharedPreferenceChangeListener(livePrefListener);
    }

    private Typeface getEmojiTypefaceFor(String emoji) {
        if ("win11_3d".equals(prefs.getEmojiStyle()) && win11EmojiTf != null) {
            try {
                emojiGlyphPaint.setTypeface(win11EmojiTf);
                if (emojiGlyphPaint.hasGlyph(emoji)) {
                    return win11EmojiTf;
                }
            } catch (Throwable ignored) {}
        }
        return Typeface.DEFAULT;
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener livePrefListener = (sp, key) -> {
        handler.post(() -> {
            if (rootView != null) {
                applyRealLiquidGlassWindow();
                renderAll(false);
                if (isEmojiOpen) renderEmojiPanel();
                if (isSettingsOpen) renderQuickSettingsPanel();
                refreshClipboardPill();
                updateSuggestions();
            }
        });
    };

    @Override
    public void onDestroy() {
        try { prefs.raw().unregisterOnSharedPreferenceChangeListener(livePrefListener); } catch (Throwable ignored) {}
        stopVoiceTyping();
        super.onDestroy();
    }

    private Typeface getActiveTypeface(boolean isPersian) {
        if ("ios".equals(prefs.getFontMode())) {
            if (isPersian && iosFontFa != null) return iosFontFa;
            if (!isPersian && iosFontEn != null) return iosFontEn;
            if (iosFontFa != null) return iosFontFa;
        }
        return Typeface.DEFAULT;
    }

    @Override
    public View onCreateInputView() {
        rootView = (LinearLayout) getLayoutInflater().inflate(R.layout.keyboard_view, null);
        rowsContainer = rootView.findViewById(R.id.rowsContainer);
        if (rowsContainer != null) rowsContainer.setMotionEventSplittingEnabled(true);
        numpadContainer = rootView.findViewById(R.id.numpadContainer);
        voiceGlowBar = rootView.findViewById(R.id.voiceGlowBar);
        if (voiceGlowBar != null) {
            voiceGlowBar.setOnCloseClickListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                stopVoiceTyping();
            });
            voiceGlowBar.setOnMicTapListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                if (!isVoiceListening) {
                    toggleVoiceTyping();
                } else {
                    restartInlineVoiceListening();
                }
            });
        }
        suggestionStrip = rootView.findViewById(R.id.suggestionStrip);
        suggestionsContainer = rootView.findViewById(R.id.suggestionsContainer);
        btnQuickSettings = rootView.findViewById(R.id.btnQuickSettings);
        btnClipboardPaste = rootView.findViewById(R.id.btnClipboardPaste);
        ivClipboardIcon = rootView.findViewById(R.id.ivClipboardIcon);
        tvClipboardLabel = rootView.findViewById(R.id.tvClipboardLabel);
        btnQuickNumpad = rootView.findViewById(R.id.btnQuickNumpad);
        settingsPanel = rootView.findViewById(R.id.settingsPanel);
        emojiPanel = rootView.findViewById(R.id.emojiPanel);
        tvEmojiCategoryTitle = rootView.findViewById(R.id.tvEmojiCategoryTitle);
        btnEmojiSearch = rootView.findViewById(R.id.btnEmojiSearch);
        ivEmojiSearchIcon = rootView.findViewById(R.id.ivEmojiSearchIcon);
        tvEmojiSearchLabel = rootView.findViewById(R.id.tvEmojiSearchLabel);
        emojiFilterScroll = rootView.findViewById(R.id.emojiFilterScroll);
        emojiFilterRow = rootView.findViewById(R.id.emojiFilterRow);
        emojiCardFrame = rootView.findViewById(R.id.emojiCardFrame);
        emojiScrollView = rootView.findViewById(R.id.emojiScrollView);
        emojiTabsDock = rootView.findViewById(R.id.emojiTabsDock);
        emojiTabs = rootView.findViewById(R.id.emojiTabs);
        emojiCardFrame.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        emojiCardFrame.setClipToOutline(true);
        emojiTabsDock.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        emojiTabsDock.setClipToOutline(true);
        emojiGrid = rootView.findViewById(R.id.emojiGrid);
        btnEmojiBack = rootView.findViewById(R.id.btnEmojiBack);
        btnEmojiBackspace = rootView.findViewById(R.id.btnEmojiBackspace);
        bottomBar = rootView.findViewById(R.id.bottomBar);
        if (bottomBar != null) bottomBar.setMotionEventSplittingEnabled(true);
        bottomChin = rootView.findViewById(R.id.bottomChin);
        btnMode = rootView.findViewById(R.id.btnMode);
        btnEmoji = rootView.findViewById(R.id.btnEmoji);
        btnLang = rootView.findViewById(R.id.btnLang);
        btnChinMic = rootView.findViewById(R.id.btnChinMic);
        btnComma = rootView.findViewById(R.id.btnComma);
        btnNumpadBottom = rootView.findViewById(R.id.btnNumpadBottom);
        btnSpace = rootView.findViewById(R.id.btnSpace);
        btnZwnj = rootView.findViewById(R.id.btnZwnj);
        btnPeriod = rootView.findViewById(R.id.btnPeriod);
        keyLightContainer = rootView.findViewById(R.id.keyboardTray);
        swipeOverlay = rootView.findViewById(R.id.swipeOverlay);
        btnVoice = rootView.findViewById(R.id.btnVoice);
        btnReturn = rootView.findViewById(R.id.btnReturn);
        tvReturnLabel = rootView.findViewById(R.id.tvReturnLabel);
        ivReturnIcon = rootView.findViewById(R.id.ivReturnIcon);
        swipeOverlay.setOnSwipeWordListener(this::handleSwipeWord);

        applyRealLiquidGlassWindow();
        initKeyPreviewPopup();
        setupBottomBar();
        renderEmojiPanel();
        renderAll(false);
        return rootView;
    }

    private float sizeScale() {
        return prefs.getKeyboardSize() / 100f;
    }

    private float keyHeightScale() {
        return prefs.getKeyHeight() / 100f;
    }

    private float keyWidthScale() {
        return prefs.getKeyWidth() / 100f;
    }

    private float keyboardWidthScale() {
        return prefs.getKeyboardWidth() / 100f;
    }

    private float fontScalePref() {
        return prefs.getFontSize() / 100f;
    }

    private void applyRealLiquidGlassWindow() {
        try {
            if (getWindow() != null && getWindow().getWindow() != null) {
                Window w = getWindow().getWindow();
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                w.setDimAmount(0f);
                try {
                    WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
                    Display disp = (Build.VERSION.SDK_INT >= 30 && rootView != null && rootView.getDisplay() != null)
                        ? rootView.getDisplay()
                        : (wm != null ? wm.getDefaultDisplay() : null);
                    if (disp != null) {
                        Display.Mode activeMode = disp.getMode();
                        WindowManager.LayoutParams lp = w.getAttributes();
                        if (activeMode != null) {
                            lp.preferredDisplayModeId = activeMode.getModeId();
                            lp.preferredRefreshRate = activeMode.getRefreshRate();
                            w.setAttributes(lp);
                        }
                    }
                } catch (Throwable ignored) {}
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    int intensity = prefs.getGlassIntensity();
                    if (intensity <= 0) {
                        w.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                        w.setBackgroundBlurRadius(0);
                    } else {
                        String gs = prefs.getGlassStyle();
                        float mult = "crystal".equals(gs) ? 1.25f : ("smoked".equals(gs) ? 0.85f : 1.0f);
                        int blurRadius = Math.round(intensity * 1.05f * mult);
                        w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                        w.setBackgroundBlurRadius(Math.min(115, Math.max(4, blurRadius)));
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private void animatePressDown(View v, float scale) {
        v.animate().cancel();
        v.setAlpha(1f);
        float lift = scale > 1f ? -dp(1.6f) : dp(0.8f);
        v.animate()
            .scaleX(scale)
            .scaleY(scale)
            .translationY(lift)
            .setDuration(55)
            .setInterpolator(iosPressInterpolator)
            .start();
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd, int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        if (rootView != null && !isEmojiOpen && !isNumpadMode) {
            updateSuggestions();
        }
    }

    private void animateSpringRelease(View v) {
        v.animate().cancel();
        v.setAlpha(1f);
        v.animate()
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(175)
            .setInterpolator(springInterpolator)
            .start();
    }

    private void attachSpringTap(View v, Runnable onTap) {
        attachSpringTap(v, true, onTap);
    }

    private void attachSpringTap(View v, boolean triggerLight, Runnable onTap) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.setPressed(true);
                    animatePressDown(view, 0.92f);
                    if (triggerLight) triggerLightEffectForView(view);
                    return true;
                case MotionEvent.ACTION_UP:
                    view.setPressed(false);
                    animateSpringRelease(view);
                    onTap.run();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    animateSpringRelease(view);
                    return true;
            }
            return false;
        });
    }

    private void initKeyPreviewPopup() {
        keyPreviewText = new TextView(this);
        keyPreviewText.setGravity(Gravity.CENTER);
        keyPreviewText.setTextSize(26f);
        keyPreviewText.setTypeface(Typeface.DEFAULT);
        keyPreviewPopup = new PopupWindow(keyPreviewText, dp(48), dp(56), false);
        keyPreviewPopup.setTouchable(false);
        keyPreviewPopup.setElevation(18f);
    }

    private void showKeyPreview(View anchor, String label) {
        if (!prefs.isPopupEnabled()) return;
        boolean dark = prefs.isEffectiveDark(this);
        keyPreviewText.setText(label);
        keyPreviewText.setTextSize(26f * fontScalePref());
        keyPreviewText.setTypeface(getActiveTypeface(prefs.getLanguage().equals("fa")));
        keyPreviewText.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
        keyPreviewText.setBackgroundResource(dark ? R.drawable.bg_popup_glass_dark : R.drawable.bg_popup_glass_light);
        if (keyPreviewPopup.isShowing()) keyPreviewPopup.dismiss();
        int xOff = (anchor.getWidth() - dp(48)) / 2;
        int yOff = -anchor.getHeight() - dp(62);
        try {
            keyPreviewText.animate().cancel();
            keyPreviewText.setAlpha(0f);
            keyPreviewText.setScaleX(0.88f);
            keyPreviewText.setScaleY(0.88f);
            keyPreviewText.setTranslationY(dp(6));
            keyPreviewPopup.showAsDropDown(anchor, xOff, yOff);
            keyPreviewText.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setDuration(65)
                .setInterpolator(springInterpolator)
                .withLayer()
                .start();
        } catch (Throwable ignored) {}
    }

    private void hideKeyPreview() {
        if (keyPreviewPopup != null && keyPreviewPopup.isShowing()) {
            try {
                keyPreviewText.animate().cancel();
                keyPreviewText.animate()
                    .alpha(0f)
                    .scaleX(0.92f)
                    .scaleY(0.92f)
                    .setDuration(80)
                    .setInterpolator(smoothInterpolator)
                    .withLayer()
                    .withEndAction(() -> {
                        try {
                            if (keyPreviewPopup != null && keyPreviewPopup.isShowing()) {
                                keyPreviewPopup.dismiss();
                            }
                        } catch (Throwable ignored) {}
                    })
                    .start();
            } catch (Throwable ignored) {
                try { keyPreviewPopup.dismiss(); } catch (Throwable ignored2) {}
            }
        }
    }

    private boolean isNumericInputType(EditorInfo info) {
        if (info == null) return false;
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        return cls == InputType.TYPE_CLASS_NUMBER
            || cls == InputType.TYPE_CLASS_PHONE
            || cls == InputType.TYPE_CLASS_DATETIME;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (rootView != null && "auto".equals(prefs.getThemeMode())) {
            applyRealLiquidGlassWindow();
            renderAll(false);
            updateSuggestions();
        }
    }

    private int getAccentColor() {
        switch (prefs.getColorTheme()) {
            case "ocean": return Color.parseColor("#00B4D8");
            case "purple": return Color.parseColor("#BF5AF2");
            case "rose": return Color.parseColor("#FF375F");
            case "emerald": return Color.parseColor("#30D158");
            case "amber": return Color.parseColor("#FF9F0A");
            case "aurora": return Color.parseColor("#5E5CE6");
            case "sunset": return Color.parseColor("#FF6B4A");
            case "mint": return Color.parseColor("#2EE6C5");
            case "obsidian": return Color.parseColor("#8E8E93");
            default: return Color.parseColor("#0A84FF");
        }
    }

    private boolean isLight272() {
        return "ios27_2".equals(prefs.getLightStyle());
    }

    private int blendCh(int c1, int c2, float t) {
        return Math.max(0, Math.min(255, Math.round(c1 + (c2 - c1) * t)));
    }

    private int adjustSurfaceLuminance(int baseColor, int brightnessPct, boolean dark, boolean isKey) {
        int r = Color.red(baseColor), g = Color.green(baseColor), b = Color.blue(baseColor);
        if (brightnessPct < 50) {
            float t = (50 - brightnessPct) / 50f;
            int tr = dark ? 4 : (isKey ? 176 : 162);
            int tg = dark ? 5 : (isKey ? 182 : 168);
            int tb = dark ? 8 : (isKey ? 194 : 182);
            return Color.rgb(blendCh(r, tr, t), blendCh(g, tg, t), blendCh(b, tb, t));
        } else if (brightnessPct > 50) {
            float t = (brightnessPct - 50) / 50f;
            int tr = dark ? (isKey ? 184 : 108) : 255;
            int tg = dark ? (isKey ? 190 : 114) : 255;
            int tb = dark ? (isKey ? 204 : 128) : 255;
            return Color.rgb(blendCh(r, tr, t), blendCh(g, tg, t), blendCh(b, tb, t));
        }
        return Color.rgb(r, g, b);
    }

    private int getEffectiveKeyTextColor(boolean dark) {
        int keyBase = dark ? Color.parseColor("#54565E") : Color.parseColor("#FFFFFF");
        int adj = adjustSurfaceLuminance(keyBase, prefs.getKeyBrightness(), dark, true);
        int alpha = Math.max(28, Math.min(248, Math.round(28 + prefs.getKeyGlassOpacity() * 2.15f)));
        float lum = 0.299f * Color.red(adj) + 0.587f * Color.green(adj) + 0.114f * Color.blue(adj);
        if (dark) {
            return (lum > 185f && alpha > 165) ? Color.parseColor("#1C1C1E") : Color.WHITE;
        } else {
            return Color.parseColor("#1C1C1E");
        }
    }

    private float getLayoutCornerRadiusDp() {
        boolean dark = prefs.isEffectiveDark(this);
        switch (prefs.getLayoutStyle()) {
            case "gboard": return 9f;
            case "samsung": return 11f;
            case "sony": return 7f;
            default: return dark ? 13.0f : (isLight272() ? 13.5f : 12.0f);
        }
    }

    private GradientDrawable makeTrayDrawable(boolean dark) {
        String c = prefs.getColorTheme();
        String gs = prefs.getGlassStyle();
        int acc = getAccentColor();
        boolean l272 = isLight272();
        int bgGlass = prefs.getBgGlassOpacity();
        int bgBright = prefs.getBgBrightness();

        int baseStart, baseEnd, strokeC;
        if (dark) {
            int rimAlpha = Math.max(28, Math.min(130, Math.round(36 + bgGlass * 0.7f)));
            strokeC = "neon".equals(gs)
                ? Color.argb(160, Color.red(acc), Color.green(acc), Color.blue(acc))
                : ("crystal".equals(gs) ? Color.argb(Math.min(170, rimAlpha + 32), 255, 255, 255) : Color.argb(rimAlpha, 255, 255, 255));
            switch (c) {
                case "ocean":    baseStart = Color.parseColor("#0B1B2B"); baseEnd = Color.parseColor("#06101B"); break;
                case "purple":   baseStart = Color.parseColor("#1A102B"); baseEnd = Color.parseColor("#0E081A"); break;
                case "rose":     baseStart = Color.parseColor("#26101B"); baseEnd = Color.parseColor("#160810"); break;
                case "emerald":  baseStart = Color.parseColor("#0B2118"); baseEnd = Color.parseColor("#06140E"); break;
                case "amber":    baseStart = Color.parseColor("#24190C"); baseEnd = Color.parseColor("#140D06"); break;
                case "aurora":   baseStart = Color.parseColor("#141838"); baseEnd = Color.parseColor("#09222B"); break;
                case "sunset":   baseStart = Color.parseColor("#2B1418"); baseEnd = Color.parseColor("#1B0B1E"); break;
                case "mint":     baseStart = Color.parseColor("#0A2424"); baseEnd = Color.parseColor("#061619"); break;
                case "obsidian": baseStart = Color.parseColor("#09090B"); baseEnd = Color.parseColor("#030305"); break;
                default:         baseStart = Color.parseColor("#16171C"); baseEnd = Color.parseColor("#0D0E12"); break;
            }
        } else {
            strokeC = "neon".equals(gs)
                ? Color.argb(150, Color.red(acc), Color.green(acc), Color.blue(acc))
                : ("crystal".equals(gs) ? Color.parseColor("#F0FFFFFF") : (l272 ? Color.parseColor("#D8DCE4") : Color.parseColor("#C2C6D2")));
            switch (c) {
                case "ocean":    baseStart = Color.parseColor("#E3F4FC"); baseEnd = Color.parseColor("#CEEAF8"); break;
                case "purple":   baseStart = Color.parseColor("#F1E8FC"); baseEnd = Color.parseColor("#E4D5F8"); break;
                case "rose":     baseStart = Color.parseColor("#FCE8EE"); baseEnd = Color.parseColor("#F8D6E0"); break;
                case "emerald":  baseStart = Color.parseColor("#E6F9EE"); baseEnd = Color.parseColor("#D2F2DF"); break;
                case "amber":    baseStart = Color.parseColor("#FCF3E3"); baseEnd = Color.parseColor("#F8E6CA"); break;
                case "aurora":   baseStart = Color.parseColor("#E6EAFC"); baseEnd = Color.parseColor("#D4F2F0"); break;
                case "sunset":   baseStart = Color.parseColor("#FDEBE6"); baseEnd = Color.parseColor("#F8D9E6"); break;
                case "mint":     baseStart = Color.parseColor("#E3FBF7"); baseEnd = Color.parseColor("#CCF5EE"); break;
                case "obsidian": baseStart = Color.parseColor("#E4E6EB"); baseEnd = Color.parseColor("#D4D7DF"); break;
                default:
                    if (l272) {
                        baseStart = Color.parseColor("#EAECEF");
                        baseEnd = Color.parseColor("#E3E6EC");
                    } else {
                        baseStart = Color.parseColor("#E1E4EA");
                        baseEnd = Color.parseColor("#D9DDE5");
                    }
                    break;
            }
        }

        int adjStart = adjustSurfaceLuminance(baseStart, bgBright, dark, false);
        int adjEnd = adjustSurfaceLuminance(baseEnd, bgBright, dark, false);
        float styleAlphaMult = "crystal".equals(gs) ? 0.76f : ("smoked".equals(gs) ? 1.18f : 1.0f);
        int alphaStart = Math.max(32, Math.min(246, Math.round((36 + bgGlass * 2.06f) * styleAlphaMult)));
        int alphaEnd = Math.max(40, Math.min(252, alphaStart + 18));

        int startC = Color.argb(alphaStart, Color.red(adjStart), Color.green(adjStart), Color.blue(adjStart));
        int endC = Color.argb(alphaEnd, Color.red(adjEnd), Color.green(adjEnd), Color.blue(adjEnd));

        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{startC, endC});
        float r = dp(28);
        gd.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
        gd.setStroke(Math.max(1, dp("neon".equals(gs) ? 1.25f : 1.0f)), strokeC);
        return gd;
    }

    private StateListDrawable makeLiquidGlassKeyDrawable(int baseRgb, int pressRgb, int alphaNorm, int alphaPress, int strokeNorm, float strokeWDp, float radiusPx, boolean dark, boolean withBottomShadow) {
        int r = Color.red(baseRgb), g = Color.green(baseRgb), b = Color.blue(baseRgb);
        int topGlow = dark ? 20 : 12;
        int botShade = dark ? 12 : 8;
        int topC = Color.argb(Math.min(255, alphaNorm + 14), Math.min(255, r + topGlow), Math.min(255, g + topGlow), Math.min(255, b + topGlow + 2));
        int botC = Color.argb(alphaNorm, Math.max(0, r - botShade), Math.max(0, g - botShade), Math.max(0, b - botShade));

        GradientDrawable dNorm = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{topC, botC});
        dNorm.setCornerRadius(radiusPx);
        dNorm.setStroke(Math.max(1, dp(strokeWDp)), strokeNorm);

        int pr = Color.red(pressRgb), pg = Color.green(pressRgb), pb = Color.blue(pressRgb);
        GradientDrawable dPress = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{
            Color.argb(alphaPress, Math.min(255, pr + 12), Math.min(255, pg + 12), Math.min(255, pb + 12)),
            Color.argb(alphaPress, pr, pg, pb)
        });
        dPress.setCornerRadius(radiusPx);
        dPress.setStroke(Math.max(1, dp(strokeWDp)), strokeNorm);

        Drawable normLayer = dNorm;
        Drawable pressLayer = dPress;
        if (withBottomShadow) {
            int shadowInset = Math.max(1, dp(1.5f));
            GradientDrawable shadowNorm = new GradientDrawable();
            shadowNorm.setColor(Color.parseColor("#26000000"));
            shadowNorm.setCornerRadius(radiusPx);
            LayerDrawable ldNorm = new LayerDrawable(new Drawable[]{shadowNorm, dNorm});
            ldNorm.setLayerInset(1, 0, 0, 0, shadowInset);
            normLayer = ldNorm;

            GradientDrawable shadowPress = new GradientDrawable();
            shadowPress.setColor(Color.parseColor("#26000000"));
            shadowPress.setCornerRadius(radiusPx);
            LayerDrawable ldPress = new LayerDrawable(new Drawable[]{shadowPress, dPress});
            ldPress.setLayerInset(1, 0, shadowInset / 2, 0, shadowInset / 2);
            pressLayer = ldPress;
        }

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, pressLayer);
        sld.addState(new int[]{}, normLayer);
        return sld;
    }

    private StateListDrawable makeNumberRowKeyDrawable(boolean dark) {
        String gs = prefs.getGlassStyle();
        int acc = getAccentColor();
        int keyGlass = prefs.getKeyGlassOpacity();
        int keyBright = prefs.getKeyBrightness();
        float radius = dp(18f);
        float styleMult = "crystal".equals(gs) ? 0.78f : ("smoked".equals(gs) ? 1.15f : 1.0f);
        int alphaNorm = Math.max(28, Math.min(248, Math.round((28 + keyGlass * 2.08f) * styleMult)));
        int alphaPress = Math.min(255, alphaNorm + 42);

        if (dark) {
            int base = adjustSurfaceLuminance(Color.parseColor("#4E5058"), keyBright, true, true);
            int press = "neon".equals(gs) ? acc : Color.rgb(Math.min(255, Color.red(base) + 34), Math.min(255, Color.green(base) + 34), Math.min(255, Color.blue(base) + 38));
            int stroke = "neon".equals(gs)
                    ? Color.argb(145, Color.red(acc), Color.green(acc), Color.blue(acc))
                    : Color.argb(Math.max(46, Math.min(165, 48 + keyGlass)), 255, 255, 255);
            return makeLiquidGlassKeyDrawable(base, press, alphaNorm, alphaPress, stroke, 0.95f, radius, true, false);
        } else {
            boolean l272 = isLight272();
            int base = adjustSurfaceLuminance(Color.parseColor("#FFFFFF"), keyBright, false, true);
            int press = l272 ? Color.parseColor("#EEF0F4") : Color.parseColor("#EAECEF");
            int stroke = "neon".equals(gs)
                    ? Color.argb(125, Color.red(acc), Color.green(acc), Color.blue(acc))
                    : (l272 ? Color.parseColor("#14000000") : Color.parseColor("#18000000"));
            return makeLiquidGlassKeyDrawable(base, press, Math.max(90, alphaNorm), Math.min(255, alphaNorm + 35), stroke, 0.75f, radius, false, !l272);
        }
    }

    private StateListDrawable makeKeyGlassDrawable(boolean dark, boolean isSpace, boolean isActionPill) {
        String gs = prefs.getGlassStyle();
        int acc = getAccentColor();
        int keyGlass = prefs.getKeyGlassOpacity();
        int keyBright = prefs.getKeyBrightness();
        float radius = dp(isSpace ? Math.max(13.5f, getLayoutCornerRadiusDp() + 0.5f) : getLayoutCornerRadiusDp());
        float styleMult = "crystal".equals(gs) ? 0.78f : ("smoked".equals(gs) ? 1.15f : 1.0f);
        int alphaNorm = Math.max(28, Math.min(248, Math.round((28 + keyGlass * 2.12f) * styleMult)));
        int alphaPress = Math.min(255, alphaNorm + 44);

        if (dark) {
            int rawBase = isActionPill ? Color.parseColor("#44454D") : (isSpace ? Color.parseColor("#5C5F68") : Color.parseColor("#54565E"));
            int base = adjustSurfaceLuminance(rawBase, keyBright, true, true);
            int press = "neon".equals(gs) ? acc : Color.rgb(Math.min(255, Color.red(base) + 34), Math.min(255, Color.green(base) + 34), Math.min(255, Color.blue(base) + 38));
            int rimA = Math.max(46, Math.min(180, (isSpace ? 66 : 52) + keyGlass));
            int stroke = "neon".equals(gs)
                    ? Color.argb(isSpace ? 185 : 145, Color.red(acc), Color.green(acc), Color.blue(acc))
                    : Color.argb(rimA, 255, 255, 255);
            return makeLiquidGlassKeyDrawable(base, press, alphaNorm, alphaPress, stroke, isSpace ? 1.05f : 0.95f, radius, true, false);
        } else {
            boolean l272 = isLight272();
            int base = adjustSurfaceLuminance(Color.parseColor("#FFFFFF"), keyBright, false, true);
            int press = "neon".equals(gs) ? acc : (l272 ? Color.parseColor("#EEF0F4") : Color.parseColor("#EAECEF"));
            int stroke = "neon".equals(gs)
                    ? Color.argb(isSpace ? 165 : 120, Color.red(acc), Color.green(acc), Color.blue(acc))
                    : (l272 ? Color.parseColor("#14000000") : Color.parseColor("#18000000"));
            return makeLiquidGlassKeyDrawable(base, press, Math.max(92, alphaNorm), Math.min(255, alphaNorm + 35), stroke, 0.75f, radius, false, !l272);
        }
    }

    private StateListDrawable makeBottomKeyDrawable(boolean dark, boolean isSpace, boolean isReturn) {
        if (isReturn && dark) {
            return makeAccentDrawable(Math.max(13.5f, getLayoutCornerRadiusDp() + 0.5f));
        }
        int acc = getAccentColor();
        int r = Color.red(acc), g = Color.green(acc), b = Color.blue(acc);
        int keyGlass = prefs.getKeyGlassOpacity();
        int keyBright = prefs.getKeyBrightness();
        float radius = dp(isSpace ? Math.max(13.5f, getLayoutCornerRadiusDp() + 0.5f) : Math.max(12.5f, getLayoutCornerRadiusDp()));
        boolean extraBorder = prefs.isBottomRowBordersEnabled();
        boolean l272 = isLight272();
        int alphaNorm = Math.max(34, Math.min(248, Math.round(32 + keyGlass * 2.10f)));
        int alphaPress = Math.min(255, alphaNorm + 40);

        if (dark) {
            if (isSpace) {
                int raw = Color.rgb(Math.min(255, (int) (0x5D * 0.92f + r * 0.08f)), Math.min(255, (int) (0x60 * 0.92f + g * 0.08f)), Math.min(255, (int) (0x69 * 0.92f + b * 0.08f)));
                int base = adjustSurfaceLuminance(raw, keyBright, true, true);
                int press = Color.rgb(Math.min(255, Color.red(base) + 32), Math.min(255, Color.green(base) + 32), Math.min(255, Color.blue(base) + 36));
                int stroke = extraBorder ? Color.argb(145, r, g, b) : Color.argb(Math.max(66, Math.min(185, 68 + keyGlass)), 255, 255, 255);
                return makeLiquidGlassKeyDrawable(base, press, alphaNorm, alphaPress, stroke, extraBorder ? 1.15f : 1.0f, radius, true, false);
            } else {
                int raw = Color.rgb(Math.min(255, (int) (0x42 * 0.86f + r * 0.14f)), Math.min(255, (int) (0x44 * 0.86f + g * 0.14f)), Math.min(255, (int) (0x4D * 0.86f + b * 0.14f)));
                int base = adjustSurfaceLuminance(raw, keyBright, true, true);
                int press = Color.rgb(Math.min(255, Color.red(base) + 32), Math.min(255, Color.green(base) + 32), Math.min(255, Color.blue(base) + 36));
                int stroke = extraBorder ? Color.argb(145, r, g, b) : Color.argb(Math.max(52, Math.min(170, 54 + keyGlass)), 255, 255, 255);
                return makeLiquidGlassKeyDrawable(base, press, alphaNorm, alphaPress, stroke, extraBorder ? 1.15f : 0.95f, radius, true, false);
            }
        } else {
            int lightAlpha = Math.max(96, alphaNorm);
            if (isReturn) {
                if (l272) {
                    int base = adjustSurfaceLuminance(Color.parseColor("#FFFFFF"), keyBright, false, true);
                    int stroke = extraBorder ? Color.argb(95, r, g, b) : Color.parseColor("#16000000");
                    return makeLiquidGlassKeyDrawable(base, Color.parseColor("#EEF0F4"), lightAlpha, 255, stroke, 0.85f, radius, false, false);
                } else {
                    int raw = Color.rgb(Math.min(255, (int) (0xF0 * 0.88f + r * 0.12f)), Math.min(255, (int) (0xF4 * 0.88f + g * 0.12f)), Math.min(255, (int) (0xFF * 0.88f + b * 0.12f)));
                    int base = adjustSurfaceLuminance(raw, keyBright, false, true);
                    int stroke = Color.argb(extraBorder ? 125 : 85, r, g, b);
                    return makeLiquidGlassKeyDrawable(base, Color.parseColor("#E2EAFF"), lightAlpha, 255, stroke, 0.85f, radius, false, true);
                }
            } else if (isSpace) {
                int base = adjustSurfaceLuminance(Color.parseColor("#FFFFFF"), keyBright, false, true);
                int stroke = extraBorder ? Color.argb(105, r, g, b) : (l272 ? Color.parseColor("#14000000") : Color.parseColor("#1A000000"));
                return makeLiquidGlassKeyDrawable(base, l272 ? Color.parseColor("#EEF0F4") : Color.parseColor("#EAECEF"), lightAlpha, 255, stroke, 0.85f, radius, false, !l272);
            } else {
                float tintW = l272 ? 0.05f : 0.08f;
                int baseV = l272 ? 0xF7 : 0xF2;
                int raw = Color.rgb(Math.min(255, (int) (baseV * (1f - tintW) + r * tintW)), Math.min(255, (int) ((baseV + 1) * (1f - tintW) + g * tintW)), Math.min(255, (int) ((baseV + 5) * (1f - tintW) + b * tintW)));
                int base = adjustSurfaceLuminance(raw, keyBright, false, true);
                int stroke = Color.argb(extraBorder ? 110 : (l272 ? 52 : 76), r, g, b);
                return makeLiquidGlassKeyDrawable(base, Color.parseColor("#E5E9F2"), lightAlpha, 255, stroke, 0.85f, radius, false, !l272);
            }
        }
    }

    private StateListDrawable makeAccentDrawable(float radiusDp) {
        int acc = getAccentColor();
        int pressed = Color.argb(255, Math.max(0, Color.red(acc) - 35), Math.max(0, Color.green(acc) - 35), Math.max(0, Color.blue(acc) - 35));
        GradientDrawable dNorm = new GradientDrawable();
        dNorm.setColor(Color.argb(232, Color.red(acc), Color.green(acc), Color.blue(acc)));
        dNorm.setCornerRadius(dp(radiusDp));
        dNorm.setStroke(Math.max(1, dp(0.7f)), Color.parseColor("#55FFFFFF"));
        GradientDrawable dPress = new GradientDrawable();
        dPress.setColor(pressed);
        dPress.setCornerRadius(dp(radiusDp));
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, dPress);
        sld.addState(new int[]{}, dNorm);
        return sld;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        isEmojiOpen = false;
        isSettingsOpen = false;
        isNumpadMode = isNumericInputType(info);
        handler.postDelayed(this::flushPendingVoiceText, 120);
        handler.postDelayed(this::checkAutoStartVoice, 220);
        numpadPersianDigits = false;
        applyRealLiquidGlassWindow();
        renderAll(false);
        refreshClipboardPill();
        updateSuggestions();

        rootView.animate().cancel();
        rootView.setAlpha(0f);
        rootView.setTranslationY(dp(22));
        rootView.setScaleY(0.97f);
        rootView.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleY(1f)
            .setDuration(260)
            .setInterpolator(smoothInterpolator)
            .withLayer()
            .start();
    }

    private void setupBottomBar() {
        attachSpringTap(btnQuickSettings, () -> {
            playFeedback(btnQuickSettings, AudioManager.FX_KEYPRESS_STANDARD);
            isSettingsOpen = !isSettingsOpen;
            if (isSettingsOpen) {
                isEmojiOpen = false;
                isNumpadMode = false;
                renderAll(true);
                renderQuickSettingsPanel();
            } else {
                renderAll(true);
            }
        });

        attachSpringTap(btnEmoji, () -> {
            playFeedback(btnEmoji, AudioManager.FX_KEYPRESS_STANDARD);
            isNumpadMode = false;
            isSettingsOpen = false;
            isEmojiOpen = true;
            isEmojiSearchOpen = false;
            emojiFilterIndex = 0;
            renderAll(true);
            renderEmojiPanel();
        });

        attachSpringTap(btnEmojiBack, () -> {
            playFeedback(btnEmojiBack, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiOpen = false;
            isEmojiSearchOpen = false;
            emojiFilterIndex = 0;
            renderAll(true);
        });

        attachBackspaceTouch(btnEmojiBackspace);

        attachSpringTap(btnEmojiSearch, () -> {
            playFeedback(btnEmojiSearch, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiSearchOpen = !isEmojiSearchOpen;
            if (!isEmojiSearchOpen) emojiFilterIndex = 0;
            renderEmojiPanel();
        });
        attachSpringTap(btnQuickNumpad, () -> {
            playFeedback(btnQuickNumpad, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiOpen = false;
            isNumpadMode = !isNumpadMode;
            renderAll(true);
        });

        final boolean[] modeLongPressed = {false};
        final Runnable modeLongRun = () -> {
            modeLongPressed[0] = true;
            playFeedback(btnMode, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiOpen = false;
            isNumpadMode = !isNumpadMode;
            renderAll(true);
        };
        btnMode.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    modeLongPressed[0] = false;
                    v.setPressed(true);
                    animatePressDown(v, 0.92f);
                    handler.postDelayed(modeLongRun, 420);
                    return true;
                case MotionEvent.ACTION_UP:
                    handler.removeCallbacks(modeLongRun);
                    v.setPressed(false);
                    animateSpringRelease(v);
                    if (!modeLongPressed[0]) {
                        playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                        isEmojiOpen = false;
                        isNumpadMode = false;
                        currentMode = currentMode.equals("alpha") ? "num" : "alpha";
                        renderAll(true);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(modeLongRun);
                    v.setPressed(false);
                    animateSpringRelease(v);
                    return true;
            }
            return false;
        });

        attachSpringTap(btnLang, () -> {
            playFeedback(btnLang, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiOpen = false;
            isNumpadMode = false;
            prefs.setLanguage(prefs.getLanguage().equals("fa") ? "en" : "fa");
            currentMode = "alpha";
            isShift = false;
            isCaps = false;
            renderAll(true);
            updateSuggestions();
        });

        if (btnComma != null) {
            attachSpringTap(btnComma, () -> {
                playFeedback(btnComma, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(prefs.getLanguage().equals("fa") ? "،" : ",", 1);
                updateSuggestions();
            });
        }

        if (btnNumpadBottom != null) {
            attachSpringTap(btnNumpadBottom, () -> {
                playFeedback(btnNumpadBottom, AudioManager.FX_KEYPRESS_STANDARD);
                isEmojiOpen = false;
                isNumpadMode = true;
                renderAll(true);
            });
        }

        final float[] startX = {0f};
        final boolean[] dragged = {false};
        btnSpace.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startX[0] = event.getX();
                    dragged[0] = false;
                    v.setPressed(true);
                    animatePressDown(v, 0.97f);
                    triggerLightEffectForView(v);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getX() - startX[0];
                    if (Math.abs(dx) > 24f) {
                        dragged[0] = true;
                        int keyCode = dx > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) {
                            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
                            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
                        }
                        startX[0] = event.getX();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    animateSpringRelease(v);
                    if (!dragged[0] && event.getAction() == MotionEvent.ACTION_UP) {
                        playFeedback(v, AudioManager.FX_KEYPRESS_SPACEBAR);
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) {
                            long now = System.currentTimeMillis();
                            CharSequence cs = ic.getTextBeforeCursor(2, 0);
                            String before = cs != null ? cs.toString() : "";
                            if (now - lastSpaceTime < 300 && before.endsWith(" ") && !before.trim().isEmpty()) {
                                ic.deleteSurroundingText(1, 0);
                                ic.commitText(". ", 1);
                            } else {
                                CharSequence prevChunk = ic.getTextBeforeCursor(64, 0);
                                String pStr = prevChunk != null ? prevChunk.toString() : "";
                                int spIdx = Math.max(pStr.lastIndexOf(' '), pStr.lastIndexOf(10));
                                String lastWord = spIdx >= 0 ? pStr.substring(spIdx + 1) : pStr;
                                String beforeLast = spIdx > 0 ? pStr.substring(0, spIdx).trim() : "";
                                int prevSpIdx = Math.max(beforeLast.lastIndexOf(' '), beforeLast.lastIndexOf(10));
                                String prevWordForLearn = prevSpIdx >= 0 ? beforeLast.substring(prevSpIdx + 1) : beforeLast;
                                boolean fa = prefs.getLanguage().equals("fa");
                                String committedWord = lastWord;
                                if (prefs.isAutocorrectEnabled()) {
                                    String fixed = WordEngine.getAutoCorrection(lastWord, fa);
                                    if (fixed != null && !fixed.equals(lastWord)) {
                                        ic.deleteSurroundingText(lastWord.length(), 0);
                                        ic.commitText(fixed + " ", 1);
                                        committedWord = fixed;
                                    } else {
                                        ic.commitText(" ", 1);
                                    }
                                } else {
                                    ic.commitText(" ", 1);
                                }
                                if (committedWord != null && !committedWord.trim().isEmpty()) {
                                    WordEngine.learnWord(this, prevWordForLearn, committedWord, fa);
                                }
                            }
                            lastSpaceTime = now;
                        }
                        updateSuggestions();
                    }
                    return true;
            }
            return false;
        });

        final boolean[] periodLongPressed = {false};
        final Runnable periodLongPressRun = () -> {
            periodLongPressed[0] = true;
            hideKeyPreview();
            boolean fa = prefs.getLanguage().equals("fa");
            String[] punc = fa
                ? new String[]{"،", "؟", "!", ":", "؛", "@"}
                : new String[]{",", "?", "!", "'", "@", "/"};
            showAlternatePopup(btnPeriod, punc);
        };
        btnPeriod.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    periodLongPressed[0] = false;
                    v.setPressed(true);
                    animatePressDown(v, 1.07f);
                    showKeyPreview(v, ".");
                    handler.postDelayed(periodLongPressRun, 380);
                    return true;
                case MotionEvent.ACTION_UP:
                    handler.removeCallbacks(periodLongPressRun);
                    v.setPressed(false);
                    animateSpringRelease(v);
                    hideKeyPreview();
                    if (!periodLongPressed[0]) {
                        playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText(".", 1);
                        updateSuggestions();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(periodLongPressRun);
                    v.setPressed(false);
                    animateSpringRelease(v);
                    hideKeyPreview();
                    return true;
            }
            return false;
        });

        attachSpringTap(btnZwnj, () -> {
            playFeedback(btnZwnj, AudioManager.FX_KEYPRESS_STANDARD);
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.commitText("‌", 1);
            updateSuggestions();
        });

        attachSpringTap(btnVoice, () -> {
            playFeedback(btnVoice, AudioManager.FX_KEYPRESS_STANDARD);
            toggleVoiceTyping();
        });

        if (btnChinMic != null) {
            attachSpringTap(btnChinMic, () -> {
                playFeedback(btnChinMic, AudioManager.FX_KEYPRESS_STANDARD);
                toggleVoiceTyping();
            });
        }

        attachSpringTap(btnReturn, () -> performReturnAction(btnReturn));

        attachSpringTap(btnClipboardPaste, () -> {
            playFeedback(btnClipboardPaste, AudioManager.FX_KEYPRESS_STANDARD);
            if (clipboardManager != null && clipboardManager.hasPrimaryClip()) {
                ClipData clip = clipboardManager.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0) {
                    CharSequence text = clip.getItemAt(0).coerceToText(this);
                    if (text != null && text.length() > 0) {
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText(text, 1);
                        updateSuggestions();
                    }
                }
            }
        });
    }

    private void handleSwipeWord(String rawPath) {
        if (!prefs.isSwipeEnabled() || !currentMode.equals("alpha")) return;
        boolean isFa = prefs.getLanguage().equals("fa");
        List<String> matches = WordEngine.matchSwipe(rawPath, isFa);
        if (matches.isEmpty()) return;

        String best = matches.get(0);
        if (!isFa && (isShift || isCaps) && best.length() > 0) {
            best = isCaps ? best.toUpperCase(Locale.US) : (Character.toUpperCase(best.charAt(0)) + best.substring(1));
        }

        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            CharSequence before = ic.getTextBeforeCursor(64, 0);
            String bStr = before != null ? before.toString() : "";
            String prevWord = "";
            String trimmed = bStr.trim();
            if (!trimmed.isEmpty()) {
                int sp = Math.max(trimmed.lastIndexOf(' '), trimmed.lastIndexOf(10));
                prevWord = sp >= 0 ? trimmed.substring(sp + 1) : trimmed;
            }
            boolean needLeadSpace = !bStr.isEmpty() && !Character.isWhitespace(bStr.charAt(bStr.length() - 1));
            ic.commitText((needLeadSpace ? " " : "") + best + " ", 1);
            WordEngine.learnWord(this, prevWord, best, isFa);
            playFeedback(swipeOverlay, AudioManager.FX_KEYPRESS_STANDARD);
            if (!isFa && isShift && !isCaps) {
                isShift = false;
                renderAll(false);
            }
        }

        lastSwipeCommitted = best;
        lastSwipeAlts = matches.size() > 1 ? new ArrayList<>(matches.subList(1, matches.size())) : null;
        updateSuggestions();
    }

    private void flushPendingVoiceText() {
        String text = pendingVoiceText;
        if (text == null || text.isEmpty()) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        pendingVoiceText = null;
        CharSequence before = ic.getTextBeforeCursor(2, 0);
        String b = before != null ? before.toString() : "";
        boolean needSpace = !b.isEmpty() && !Character.isWhitespace(b.charAt(b.length() - 1));
        ic.commitText((needSpace ? " " : "") + text + " ", 1);
        updateSuggestions();
    }

    private void checkAutoStartVoice() {
        if (!pendingAutoStartVoice) return;
        pendingAutoStartVoice = false;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startInlineVoiceListening();
        }
    }

    private void launchVoiceActivity(String mode) {
        try {
            boolean isFa = prefs.getLanguage().equals("fa");
            Intent vi = new Intent(this, VoiceInputActivity.class);
            vi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            vi.putExtra("lang", isFa ? "fa-IR" : "en-US");
            vi.putExtra("mode", mode);
            startActivity(vi);
        } catch (Throwable t) {
            Toast.makeText(this, "سرویس تایپ صوتی در دسترس نیست", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean triedExplicitVoiceService = false;

    private void toggleVoiceTyping() {
        if (isVoiceListening || (voiceGlowBar != null && voiceGlowBar.getVisibility() == View.VISIBLE)) {
            stopVoiceTyping();
            return;
        }
        boolean isFa = prefs.getLanguage().equals("fa");
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            showVoiceGlowBarUI(isFa ? "مجوز میکروفون لازم است • برنامه i keyboard را باز کنید" : "Mic permission needed • Open i keyboard");
            updateVoiceButtonUI();
            launchVoiceActivity("request_permission");
            return;
        }
        triedExplicitVoiceService = false;
        startInlineVoiceListening(false);
    }

    private void restartInlineVoiceListening() {
        if (speechRecognizer != null) {
            try { speechRecognizer.cancel(); } catch (Throwable ignored) {}
            try { speechRecognizer.destroy(); } catch (Throwable ignored) {}
            speechRecognizer = null;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            boolean isFa = prefs.getLanguage().equals("fa");
            showVoiceGlowBarUI(isFa ? "مجوز میکروفون لازم است • برنامه i keyboard را باز کنید" : "Mic permission needed • Open i keyboard");
            launchVoiceActivity("request_permission");
            return;
        }
        triedExplicitVoiceService = false;
        startInlineVoiceListening(false);
    }

    private android.content.ComponentName findBestRecognitionService() {
        try {
            java.util.List<android.content.pm.ResolveInfo> services = getPackageManager().queryIntentServices(
                    new Intent(android.speech.RecognitionService.SERVICE_INTERFACE), 0);
            if (services == null || services.isEmpty()) return null;
            android.content.pm.ResolveInfo fallback = services.get(0);
            for (android.content.pm.ResolveInfo ri : services) {
                if (ri.serviceInfo == null) continue;
                String pkg = ri.serviceInfo.packageName;
                if ("com.google.android.as".equals(pkg)
                        || "com.google.android.tts".equals(pkg)
                        || "com.google.android.googlequicksearchbox".equals(pkg)) {
                    return new android.content.ComponentName(pkg, ri.serviceInfo.name);
                }
            }
            if (fallback.serviceInfo != null) {
                return new android.content.ComponentName(fallback.serviceInfo.packageName, fallback.serviceInfo.name);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private void showVoiceGlowBarUI(String statusText) {
        if (voiceGlowBar == null) return;
        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = prefs.getLanguage().equals("fa");
        voiceGlowBar.applyStyle(dark, getActiveTypeface(isFa));
        voiceGlowBar.setStatusText(statusText);
        if (suggestionStrip != null) {
            suggestionStrip.setVisibility(View.GONE);
        }
        if (voiceGlowBar.getVisibility() != View.VISIBLE) {
            voiceGlowBar.setVisibility(View.VISIBLE);
            voiceGlowBar.setAlpha(0f);
            voiceGlowBar.setScaleX(0.95f);
            voiceGlowBar.setScaleY(0.88f);
            voiceGlowBar.setTranslationY(dp(6));
            voiceGlowBar.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .translationY(0f)
                    .setDuration(240)
                    .setInterpolator(smoothInterpolator)
                    .withLayer()
                    .start();
            voiceGlowBar.startGlowAnimation();
        }
    }

    private void hideVoiceGlowBarUI() {
        if (voiceGlowBar != null && voiceGlowBar.getVisibility() == View.VISIBLE) {
            voiceGlowBar.stopGlowAnimation();
            voiceGlowBar.animate().cancel();
            voiceGlowBar.animate()
                    .alpha(0f)
                    .scaleY(0.88f)
                    .setDuration(150)
                    .setInterpolator(iosPressInterpolator)
                    .withEndAction(() -> {
                        if (!isVoiceListening && voiceGlowBar != null) {
                            voiceGlowBar.setVisibility(View.GONE);
                            voiceGlowBar.setAlpha(1f);
                            voiceGlowBar.setScaleY(1f);
                            if (rootView != null && !isEmojiOpen && !isNumpadMode && !isSettingsOpen) {
                                boolean showSugg = prefs.isSuggestionsEnabled();
                                boolean showTop = prefs.isTopBarEnabled();
                                suggestionStrip.setVisibility((showTop || (showSugg && suggestionsContainer.getChildCount() > 0)) ? View.VISIBLE : View.GONE);
                                suggestionsContainer.setVisibility(showSugg ? View.VISIBLE : View.GONE);
                                updateSuggestions();
                            }
                        }
                    })
                    .start();
        } else if (rootView != null && !isEmojiOpen && !isNumpadMode && !isSettingsOpen) {
            boolean showSugg = prefs.isSuggestionsEnabled();
            boolean showTop = prefs.isTopBarEnabled();
            suggestionStrip.setVisibility((showTop || (showSugg && suggestionsContainer.getChildCount() > 0)) ? View.VISIBLE : View.GONE);
            suggestionsContainer.setVisibility(showSugg ? View.VISIBLE : View.GONE);
            updateSuggestions();
        }
    }

    private void startInlineVoiceListening() {
        startInlineVoiceListening(false);
    }

    private void startInlineVoiceListening(boolean useExplicitService) {
        boolean isFa = prefs.getLanguage().equals("fa");
        isVoiceListening = true;
        updateVoiceButtonUI();
        showVoiceGlowBarUI(isFa ? "حالا صحبت کنید" : "Speak Now");

        try {
            if (speechRecognizer != null) {
                try { speechRecognizer.destroy(); } catch (Throwable ignored) {}
                speechRecognizer = null;
            }
            if (useExplicitService || !SpeechRecognizer.isRecognitionAvailable(this)) {
                android.content.ComponentName cn = findBestRecognitionService();
                if (cn != null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this, cn);
                } else {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                }
            } else {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            }

            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {
                    if (voiceGlowBar != null) {
                        voiceGlowBar.setStatusText(isFa ? "حالا صحبت کنید" : "Speak Now");
                    }
                }
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {
                    if (voiceGlowBar != null) {
                        voiceGlowBar.setVoiceLevel(rmsdB);
                    }
                }
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {
                    if (voiceGlowBar != null) {
                        voiceGlowBar.setStatusText(isFa ? "در حال پردازش..." : "Processing...");
                    }
                }
                @Override public void onError(int error) {
                    isVoiceListening = false;
                    if (speechRecognizer != null) {
                        try { speechRecognizer.destroy(); } catch (Throwable ignored) {}
                        speechRecognizer = null;
                    }
                    updateVoiceButtonUI();
                    if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        if (voiceGlowBar != null && voiceGlowBar.getVisibility() == View.VISIBLE) {
                            voiceGlowBar.setStatusText(isFa ? "صدایی شنیده نشد • لمس برای تکرار" : "Didn't hear that • Tap to retry");
                            voiceGlowBar.setVoiceLevel(-2f);
                        }
                    } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        if (voiceGlowBar != null) {
                            voiceGlowBar.setStatusText(isFa ? "مجوز میکروفون در برنامه i keyboard فعال شود" : "Enable mic permission in i keyboard");
                        }
                    } else if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                        if (voiceGlowBar != null) {
                            voiceGlowBar.setStatusText(isFa ? "خطای اینترنت • لمس برای تکرار" : "Network error • Tap to retry");
                        }
                    } else if (!triedExplicitVoiceService) {
                        triedExplicitVoiceService = true;
                        startInlineVoiceListening(true);
                    } else if (voiceGlowBar != null) {
                        voiceGlowBar.setStatusText(isFa ? "سرویس گفتار گوگل فعال نیست • لمس برای تکرار" : "Speech service unavailable • Tap to retry");
                    }
                }
                @Override public void onResults(Bundle results) {
                    ArrayList<String> list = results != null ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (list != null && !list.isEmpty()) {
                        String spoken = list.get(0).trim();
                        if (!spoken.isEmpty()) {
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) {
                                CharSequence before = ic.getTextBeforeCursor(2, 0);
                                String b = before != null ? before.toString() : "";
                                boolean needSpace = !b.isEmpty() && !Character.isWhitespace(b.charAt(b.length() - 1));
                                ic.commitText((needSpace ? " " : "") + spoken + " ", 1);
                            }
                        }
                    }
                    stopVoiceTyping();
                }
                @Override public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> list = partialResults != null ? partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (list != null && !list.isEmpty() && !list.get(0).trim().isEmpty()) {
                        if (voiceGlowBar != null) {
                            voiceGlowBar.setStatusText(list.get(0).trim());
                        }
                    }
                }
                @Override public void onEvent(int eventType, Bundle params) {}
            });

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            String langTag = isFa ? "fa-IR" : "en-US";
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            speechRecognizer.startListening(intent);
        } catch (Throwable t) {
            isVoiceListening = false;
            updateVoiceButtonUI();
            if (voiceGlowBar != null) {
                voiceGlowBar.setStatusText(isFa ? "خطا در شروع میکروفون • لمس برای تکرار" : "Mic error • Tap to retry");
            }
        }
    }

    private void stopVoiceTyping() {
        isVoiceListening = false;
        if (speechRecognizer != null) {
            try { speechRecognizer.stopListening(); } catch (Throwable ignored) {}
            try { speechRecognizer.destroy(); } catch (Throwable ignored) {}
            speechRecognizer = null;
        }
        updateVoiceButtonUI();
        hideVoiceGlowBarUI();
    }

    private void updateVoiceButtonUI() {
        if (btnVoice == null) return;
        boolean dark = prefs.isEffectiveDark(this);
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int floatBg = dark ? R.drawable.bg_floating_key_dark : R.drawable.bg_floating_key_light;
        if (isVoiceListening) {
            GradientDrawable glowBg = new GradientDrawable();
            glowBg.setShape(GradientDrawable.RECTANGLE);
            glowBg.setCornerRadius(dp(14));
            glowBg.setColor(Color.parseColor("#3800D4FF"));
            glowBg.setStroke(Math.round(dp(1.2f)), Color.parseColor("#AA38E8FF"));
            btnVoice.setBackground(glowBg);
            btnVoice.setColorFilter(Color.parseColor("#6CF2FF"));
            if (btnChinMic != null) btnChinMic.setColorFilter(Color.parseColor("#6CF2FF"));
        } else {
            btnVoice.setBackgroundResource(floatBg);
            btnVoice.setColorFilter(iconTint);
            if (btnChinMic != null) btnChinMic.setColorFilter(iconTint);
        }
    }

    private void performReturnAction(View v) {
        playFeedback(v, AudioManager.FX_KEYPRESS_RETURN);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        EditorInfo info = getCurrentInputEditorInfo();
        if (info == null) {
            ic.commitText(String.valueOf((char) 10), 1);
            return;
        }
        int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean noEnterAction = (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
        boolean isMultiLine = (info.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;

        if (isMultiLine || noEnterAction || action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.commitText(String.valueOf((char) 10), 1);
        } else {
            boolean handled = ic.performEditorAction(action);
            if (!handled) {
                ic.commitText(String.valueOf((char) 10), 1);
            }
        }
        updateSuggestions();
    }

    private void renderQuickSettingsPanel() {
        if (settingsPanel == null) return;
        settingsPanel.removeAllViews();

        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = prefs.getLanguage().equals("fa");
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int subColor = dark ? Color.parseColor("#AEAEB2") : Color.parseColor("#636366");
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        Typeface activeTf = getActiveTypeface(isFa);

        // Header: Title + Full Settings Pill + Close (<) button
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34));
        hlp.bottomMargin = dp(6);
        header.setLayoutParams(hlp);

        TextView title = new TextView(this);
        title.setText(isFa ? "تنظیمات سریع کیبورد" : "Quick Settings");
        title.setTextColor(textColor);
        title.setTypeface(activeTf, Typeface.BOLD);
        title.setTextSize(14.5f);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        TextView btnFull = new TextView(this);
        btnFull.setText(isFa ? "تنظیمات کامل" : "All Settings");
        btnFull.setTextColor(Color.WHITE);
        btnFull.setTypeface(activeTf);
        btnFull.setTextSize(12f);
        btnFull.setPadding(dp(11), dp(5), dp(11), dp(5));
        btnFull.setBackground(makeAccentDrawable(14f));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.setMargins(dp(6), 0, dp(6), 0);
        btnFull.setLayoutParams(flp);
        attachSpringTap(btnFull, () -> {
            playFeedback(btnFull, AudioManager.FX_KEYPRESS_STANDARD);
            try {
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Throwable ignored) {}
        });
        header.addView(btnFull);

        TextView btnClose = new TextView(this);
        btnClose.setText("✕");
        btnClose.setTextColor(textColor);
        btnClose.setTextSize(15f);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setBackground(makeKeyGlassDrawable(dark, false, true));
        btnClose.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        attachSpringTap(btnClose, () -> {
            playFeedback(btnClose, AudioManager.FX_KEYPRESS_STANDARD);
            isSettingsOpen = false;
            renderAll(true);
        });
        header.addView(btnClose);
        settingsPanel.addView(header);

        // 12 Quick Settings Icon Tiles in a sleek 4x3 grid
        String themeMode = prefs.getThemeMode();
        String themeLabel = "auto".equals(themeMode) ? "تم: خودکار" : ("dark".equals(themeMode) ? "تم: تاریک" : "تم: روشن");
        String gs = prefs.getGlassStyle();
        String gsLabel = "crystal".equals(gs) ? "کریستالی" : ("neon".equals(gs) ? "نئون شیشه" : ("smoked".equals(gs) ? "دودی" : "مات کلاسیک"));
        String ls = prefs.getLayoutStyle();
        String lsLabel = "gboard".equals(ls) ? "Gboard" : ("samsung".equals(ls) ? "Samsung" : ("sony".equals(ls) ? "Sony" : "iOS 27"));
        boolean isIosFont = "ios".equals(prefs.getFontMode());

        int[] icons = {
            R.drawable.ic_qs_theme, R.drawable.ic_qs_palette, R.drawable.ic_qs_glass, R.drawable.ic_qs_layout,
            R.drawable.ic_qs_font, R.drawable.ic_qs_numbers, R.drawable.ic_qs_spell, R.drawable.ic_qs_suggest,
            R.drawable.ic_qs_swipe, R.drawable.ic_qs_sound, R.drawable.ic_qs_haptic, R.drawable.ic_numpad
        };
        String[] labels = {
            themeLabel, "رنگ شیشه", gsLabel, lsLabel,
            isIosFont ? "فونت iOS" : "فونت گوشی", "ردیف عددی", "تصحیح املا", "پیشنهاد کلمه",
            "تایپ کشیدنی", "صدای کلید", "لرزش لمسی", "شماره‌گیر"
        };
        boolean[] activeFlags = {
            true, true, !"frosted".equals(gs), !"ios".equals(ls),
            isIosFont, prefs.isNumberRowEnabled(), prefs.isAutocorrectEnabled(), prefs.isSuggestionsEnabled(),
            prefs.isSwipeEnabled(), prefs.isSoundEnabled(), prefs.isHapticEnabled(), isNumpadMode
        };
        Runnable[] actions = {
            () -> {
                String next = "auto".equals(themeMode) ? "dark" : ("dark".equals(themeMode) ? "light" : "auto");
                prefs.setThemeMode(next);
            },
            () -> {
                String[] cols = {"default", "ocean", "purple", "rose", "emerald", "amber", "aurora", "sunset", "mint", "obsidian"};
                String cur = prefs.getColorTheme();
                int idx = 0;
                for (int k = 0; k < cols.length; k++) if (cols[k].equals(cur)) idx = k;
                prefs.setColorTheme(cols[(idx + 1) % cols.length]);
            },
            () -> {
                String[] styles = {"frosted", "crystal", "neon", "smoked"};
                int idx = 0;
                for (int k = 0; k < styles.length; k++) if (styles[k].equals(gs)) idx = k;
                prefs.setGlassStyle(styles[(idx + 1) % styles.length]);
            },
            () -> {
                String[] layouts = {"ios", "gboard", "samsung", "sony"};
                int idx = 0;
                for (int k = 0; k < layouts.length; k++) if (layouts[k].equals(ls)) idx = k;
                prefs.setLayoutStyle(layouts[(idx + 1) % layouts.length]);
            },
            () -> prefs.setFontMode(isIosFont ? "system" : "ios"),
            () -> prefs.setNumberRowEnabled(!prefs.isNumberRowEnabled()),
            () -> prefs.setAutocorrectEnabled(!prefs.isAutocorrectEnabled()),
            () -> prefs.setSuggestionsEnabled(!prefs.isSuggestionsEnabled()),
            () -> prefs.setSwipeEnabled(!prefs.isSwipeEnabled()),
            () -> prefs.setSoundEnabled(!prefs.isSoundEnabled()),
            () -> prefs.setHapticEnabled(!prefs.isHapticEnabled()),
            () -> {
                isSettingsOpen = false;
                isNumpadMode = true;
                renderAll(true);
            }
        };

        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            rlp.topMargin = dp(3);
            rlp.bottomMargin = dp(3);
            row.setLayoutParams(rlp);

            for (int c = 0; c < 4; c++) {
                final int idx = r * 4 + c;
                boolean on = activeFlags[idx];
                LinearLayout tile = new LinearLayout(this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                tile.setClickable(true);
                tile.setFocusable(true);
                tile.setPadding(dp(4), dp(5), dp(4), dp(5));
                tile.setBackground(on ? makeSuggestionPillDrawable(dark, true) : makeKeyGlassDrawable(dark, false, true));

                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                tlp.leftMargin = dp(3);
                tlp.rightMargin = dp(3);
                tile.setLayoutParams(tlp);

                ImageView iv = new ImageView(this);
                iv.setImageResource(icons[idx]);
                iv.setColorFilter(on ? getAccentColor() : iconTint);
                iv.setLayoutParams(new LinearLayout.LayoutParams(dp(21), dp(21)));
                tile.addView(iv);

                TextView tv = new TextView(this);
                tv.setText(labels[idx]);
                tv.setTextColor(on ? textColor : subColor);
                tv.setTypeface(activeTf, on ? Typeface.BOLD : Typeface.NORMAL);
                tv.setTextSize(10.5f);
                tv.setSingleLine(true);
                tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tv.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lbp.topMargin = dp(4);
                tv.setLayoutParams(lbp);
                tile.addView(tv);

                attachSpringTap(tile, () -> {
                    playFeedback(tile, AudioManager.FX_KEYPRESS_STANDARD);
                    actions[idx].run();
                    if (isSettingsOpen) renderQuickSettingsPanel();
                });

                row.addView(tile);
            }
            settingsPanel.addView(row);
        }
    }

    private void renderEmojiPanel() {
        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = prefs.getLanguage().equals("fa");
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int subTextColor = dark ? Color.parseColor("#B8FFFFFF") : Color.parseColor("#6A6F7D");
        Typeface activeTf = getActiveTypeface(isFa);

        ViewGroup.LayoutParams epLp = emojiPanel.getLayoutParams();
        epLp.height = dp(Math.round(296 * sizeScale()));
        emojiPanel.setLayoutParams(epLp);

        // Sleek full-width frosted search pill matching 2354.jpg
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#B8FFFFFF"));
        searchBg.setStroke(Math.max(1, dp(0.75f)), dark ? Color.parseColor("#26FFFFFF") : Color.parseColor("#DDFFFFFF"));
        searchBg.setCornerRadius(dp(19));
        btnEmojiSearch.setBackground(searchBg);
        ivEmojiSearchIcon.setColorFilter(subTextColor);
        tvEmojiSearchLabel.setText(isFa ? "جستجوی ایموجی..." : "Describe an Emoji");
        tvEmojiSearchLabel.setTextColor(subTextColor);
        tvEmojiSearchLabel.setTypeface(activeTf);

        // Optional quick filter chips when Search is active
        emojiFilterScroll.setVisibility(isEmojiSearchOpen ? View.VISIBLE : View.GONE);
        if (isEmojiSearchOpen) {
            emojiFilterRow.removeAllViews();
            String[] labels = isFa ? KeyboardLayouts.EMOJI_FILTER_FA : KeyboardLayouts.EMOJI_FILTER_EN;
            for (int i = 0; i < labels.length; i++) {
                final int fIdx = i;
                TextView chip = new TextView(this);
                chip.setText(labels[i]);
                chip.setTextSize(12.5f);
                chip.setTypeface(activeTf);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(12), 0, dp(12), 0);
                boolean active = (fIdx == emojiFilterIndex);
                chip.setTextColor(active ? Color.WHITE : textColor);
                chip.setBackgroundResource(active
                    ? R.drawable.bg_pill_chip
                    : (dark ? R.drawable.bg_suggestion_pill_dark : R.drawable.bg_suggestion_pill_light));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(26));
                clp.rightMargin = dp(6);
                chip.setLayoutParams(clp);
                chip.setClickable(true);
                chip.setOnClickListener(v -> {
                    playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                    emojiFilterIndex = fIdx;
                    renderEmojiPanel();
                    if (emojiScrollView != null) emojiScrollView.scrollTo(0, 0);
                });
                emojiFilterRow.addView(chip);
            }
        }

        // Seamless frosted surface (no heavy card border) + clean bottom strip (ABC | Categories | Backspace)
        emojiCardFrame.setBackground(null);
        emojiTabsDock.setBackground(null);
        btnEmojiBack.setText(isFa ? "ابج" : "ABC");
        btnEmojiBack.setTextColor(subTextColor);
        btnEmojiBack.setTypeface(activeTf);
        btnEmojiBack.setBackground(null);
        btnEmojiBackspace.setBackground(null);
        btnEmojiBackspace.setColorFilter(subTextColor);

        // Single-row category icons directly below the 8-col grid (matching 2354.jpg)
        emojiTabs.removeAllViews();
        int tabSize = dp(32);
        int tabMargin = dp(2);
        for (int i = 0; i < KeyboardLayouts.EMOJI_TAB_ICONS.length; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            String tabIcon = KeyboardLayouts.EMOJI_TAB_ICONS[i];
            tab.setText(tabIcon);
            tab.setTypeface(getEmojiTypefaceFor(tabIcon));
            tab.setTextSize(16.5f);
            tab.setGravity(Gravity.CENTER);
            boolean selected = (idx == emojiTabIndex && emojiFilterIndex == 0);
            tab.setAlpha(selected ? 1f : 0.62f);
            if (selected) {
                GradientDrawable activePill = new GradientDrawable();
                activePill.setShape(GradientDrawable.OVAL);
                activePill.setColor(dark ? Color.parseColor("#36FFFFFF") : Color.parseColor("#CCFFFFFF"));
                activePill.setStroke(Math.max(1, dp(0.6f)), dark ? Color.parseColor("#32FFFFFF") : Color.parseColor("#22000000"));
                tab.setBackground(activePill);
            } else {
                tab.setBackground(null);
            }
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(tabSize, tabSize);
            tlp.leftMargin = tabMargin;
            tlp.rightMargin = tabMargin;
            tab.setLayoutParams(tlp);
            tab.setClickable(true);
            tab.setOnClickListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                emojiTabIndex = idx;
                emojiFilterIndex = 0;
                renderEmojiPanel();
                if (emojiScrollView != null) emojiScrollView.scrollTo(0, 0);
            });
            emojiTabs.addView(tab);
        }
        final int activeTabIdx = emojiTabIndex;
        emojiTabsDock.post(() -> {
            if (activeTabIdx < emojiTabs.getChildCount()) {
                View activeView = emojiTabs.getChildAt(activeTabIdx);
                int scrollX = activeView.getLeft() - (emojiTabsDock.getWidth() - activeView.getWidth()) / 2;
                emojiTabsDock.smoothScrollTo(Math.max(0, scrollX), 0);
            }
        });

        // 4-row horizontal scrolling emoji grid matching 2354.jpg (smooth left & right scroll!)
        emojiGrid.removeAllViews();
        emojiGrid.setOrientation(GridLayout.VERTICAL);
        emojiGrid.setRowCount(4);
        if (emojiTabIndex >= KeyboardLayouts.EMOJI_CATS.length) emojiTabIndex = 1;
        if (tvEmojiCategoryTitle != null && emojiTabIndex < KeyboardLayouts.EMOJI_TITLES_EN.length) {
            tvEmojiCategoryTitle.setText(isFa ? KeyboardLayouts.EMOJI_TITLES_FA[emojiTabIndex] : KeyboardLayouts.EMOJI_TITLES_EN[emojiTabIndex]);
            tvEmojiCategoryTitle.setTextColor(subTextColor);
            tvEmojiCategoryTitle.setTypeface(activeTf, Typeface.BOLD);
        }

        List<String> list = new ArrayList<>();
        if (isEmojiSearchOpen && emojiFilterIndex > 0 && KeyboardLayouts.EMOJI_FILTER_SETS[emojiFilterIndex] != null) {
            for (String e : KeyboardLayouts.EMOJI_FILTER_SETS[emojiFilterIndex]) list.add(e);
        } else if (emojiTabIndex == 0) {
            list.addAll(recentEmojis);
        } else {
            for (String e : KeyboardLayouts.EMOJI_CATS[emojiTabIndex]) list.add(e);
        }

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int cellW = Math.max(dp(40), (screenW - dp(16)) / 8);
        int cellH = dp(Math.round(47 * Math.max(0.88f, Math.min(1.12f, sizeScale()))));
        float emojiSizeSp = 25.5f * Math.max(0.88f, Math.min(1.14f, sizeScale()));
        for (final String emoji : list) {
            TextView tv = new TextView(this);
            tv.setText(emoji);
            tv.setTypeface(getEmojiTypefaceFor(emoji));
            tv.setTextSize(emojiSizeSp);
            tv.setTextColor(textColor);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, 0, 0, 0);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = cellW;
            lp.height = cellH;
            tv.setLayoutParams(lp);
            tv.setClickable(true);
            tv.setFocusable(false);
            tv.setOnClickListener(v -> {
                v.animate().cancel();
                v.setScaleX(0.84f);
                v.setScaleY(0.84f);
                v.animate().scaleX(1f).scaleY(1f).setDuration(150).setInterpolator(springInterpolator).start();
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(emoji, 1);
                recentEmojis.remove(emoji);
                recentEmojis.add(0, emoji);
                if (recentEmojis.size() > 36) recentEmojis.remove(recentEmojis.size() - 1);
            });
            emojiGrid.addView(tv);
        }
    }

    private void renderNumpad(boolean animateTransition) {
        boolean dark = prefs.isEffectiveDark(this);
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int pillBg = dark ? R.drawable.bg_pill_key_dark : R.drawable.bg_pill_key_light;
        int floatBg = dark ? R.drawable.bg_floating_key_dark : R.drawable.bg_floating_key_light;

        float sc = sizeScale();
        float ks = keyHeightScale();
        float kbWidthFrac = keyboardWidthScale();
        float fs = fontScalePref();
        float effectiveFs = fs * (0.68f + 0.32f * sc) * (0.86f + 0.14f * kbWidthFrac);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int kbSidePad = Math.round(screenW * (1.0f - kbWidthFrac) * 0.5f);
        numpadContainer.setPadding(kbSidePad, 0, kbSidePad, 0);

        int keyHeight = dp(Math.round(52 * Math.max(0.68f, Math.min(1.55f, sc * ks))));
        int marginH = dp(Math.max(1.5f, 4.5f - (ks - 0.75f) * 5.0f));
        int marginV = dp(Math.max(1.5f, 4.5f - (ks - 0.75f) * 4.5f));

        String[][] rows = numpadPersianDigits ? KeyboardLayouts.NUMPAD_PERSIAN : KeyboardLayouts.NUMPAD_LATIN;
        numpadContainer.removeAllViews();

        for (String[] row : rows) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setMotionEventSplittingEnabled(true);
            rowLayout.setGravity(Gravity.CENTER);
            rowLayout.setClipChildren(false);
            rowLayout.setClipToPadding(false);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rlp.topMargin = marginV;
            rlp.bottomMargin = marginV;
            rowLayout.setLayoutParams(rlp);

            for (final String key : row) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, keyHeight, 1f);
                lp.leftMargin = marginH;
                lp.rightMargin = marginH;

                if (key.equals("BACKSPACE")) {
                    ImageButton btn = createIconKey(lp, floatBg);
                    if (!"ios".equals(prefs.getLayoutStyle())) btn.setBackground(makeKeyGlassDrawable(dark, false, true));
                    btn.setImageResource(R.drawable.ic_backspace);
                    btn.setColorFilter(iconTint);
                    attachBackspaceTouch(btn);
                    rowLayout.addView(btn);
                } else if (key.equals("RETURN")) {
                    ImageButton btn = createIconKey(lp, R.drawable.bg_key_accent);
                    btn.setImageResource(R.drawable.ic_return);
                    btn.setColorFilter(Color.WHITE);
                    attachSpringTap(btn, () -> performReturnAction(btn));
                    rowLayout.addView(btn);
                } else {
                    Button btn = new Button(this);
                    btn.setAllCaps(false);
                    btn.setStateListAnimator(null);
                    btn.setPadding(0, 0, 0, 0);
                    btn.setTypeface(getActiveTypeface(numpadPersianDigits));
                    btn.setTextColor(textColor);
                    btn.setLayoutParams(lp);

                    if (key.equals("DIGIT_LANG")) {
                        btn.setBackgroundResource(floatBg);
                        btn.setTextSize(15f * effectiveFs);
                        btn.setText(numpadPersianDigits ? "123" : "۱۲۳");
                        attachSpringTap(btn, () -> {
                            playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                            numpadPersianDigits = !numpadPersianDigits;
                            renderNumpad(false);
                        });
                    } else {
                        boolean isSymbol = key.equals("-") || key.equals("+") || key.equals(".");
                        btn.setBackgroundResource(isSymbol ? floatBg : pillBg);
                        btn.setTextSize((isSymbol ? 21f : 23f) * effectiveFs);
                        btn.setText(key);
                        btn.setOnTouchListener((v, event) -> {
                            switch (event.getAction()) {
                                case MotionEvent.ACTION_DOWN:
                                    v.setPressed(true);
                                    animatePressDown(v, 1.05f);
                                    triggerLightEffectForView(v);
                                    return true;
                                case MotionEvent.ACTION_UP:
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                                    InputConnection ic = getCurrentInputConnection();
                                    if (ic != null) ic.commitText(key, 1);
                                    return true;
                                case MotionEvent.ACTION_CANCEL:
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    return true;
                            }
                            return false;
                        });
                    }
                    rowLayout.addView(btn);
                }
            }
            numpadContainer.addView(rowLayout);
        }

        if (animateTransition) {
            numpadContainer.animate().cancel();
            numpadContainer.setAlpha(0f);
            numpadContainer.setTranslationY(dp(6));
            numpadContainer.setScaleY(0.98f);
            numpadContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleY(1f)
                .setDuration(190)
                .setInterpolator(smoothInterpolator)
                .withLayer()
                .start();
        }
    }

    private void renderAll(boolean animateTransition) {
        boolean dark = prefs.isEffectiveDark(this);
        int textColor = getEffectiveKeyTextColor(dark);
        int iconTint = textColor;
        int trayIconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int pillBg = dark ? R.drawable.bg_pill_key_dark : R.drawable.bg_pill_key_light;
        int spaceBg = dark ? R.drawable.bg_space_pill_dark : R.drawable.bg_space_pill_light;
        int floatBg = dark ? R.drawable.bg_floating_key_dark : R.drawable.bg_floating_key_light;

        float sc = sizeScale();
        float kh = keyHeightScale();
        float kbWidthFrac = keyboardWidthScale();
        float kw = keyWidthScale();
        float fs = fontScalePref();
        float combinedKeyH = Math.max(0.65f, Math.min(1.60f, sc * kh));
        int scaledKeyHeight = dp(Math.round(45 * combinedKeyH));
        int numRowHeight = dp(Math.round(35 * combinedKeyH));
        int bottomKeyHeight = dp(Math.round(45 * combinedKeyH));
        float effectiveFontScale = fs * (0.68f + 0.32f * sc) * (0.86f + 0.14f * kbWidthFrac);
        float iconScale = Math.max(0.75f, Math.min(1.30f, combinedKeyH));
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int kbSidePad = Math.round(screenW * (1.0f - kbWidthFrac) * 0.5f);

        rootView.setBackground(makeTrayDrawable(dark));

        if (suggestionStrip != null) {
            ViewGroup.LayoutParams slp = suggestionStrip.getLayoutParams();
            if (slp != null) {
                slp.height = dp(Math.round(38 * (0.85f + 0.15f * sc)));
                suggestionStrip.setLayoutParams(slp);
            }
            suggestionStrip.setPadding(kbSidePad + dp(2), 0, kbSidePad + dp(2), 0);
        }

        // Top quick settings gear & numpad icons
        if (btnQuickSettings != null) {
            if (isSettingsOpen) btnQuickSettings.setBackground(makeAccentDrawable(14f));
            else btnQuickSettings.setBackgroundResource(floatBg);
            btnQuickSettings.setColorFilter(isSettingsOpen ? Color.WHITE : trayIconTint);
        }
        if (isNumpadMode) btnQuickNumpad.setBackground(makeAccentDrawable(14f)); else btnQuickNumpad.setBackgroundResource(floatBg);
        btnQuickNumpad.setImageResource(isNumpadMode ? R.drawable.ic_keyboard : R.drawable.ic_numpad);
        btnQuickNumpad.setColorFilter(isNumpadMode ? Color.WHITE : trayIconTint);

        // Scale bottom bar height and horizontal padding symmetrically
        bottomBar.setPadding(kbSidePad + dp(4), 0, kbSidePad + dp(4), 0);
        for (int i = 0; i < bottomBar.getChildCount(); i++) {
            View child = bottomBar.getChildAt(i);
            ViewGroup.LayoutParams clp = child.getLayoutParams();
            clp.height = bottomKeyHeight;
            child.setLayoutParams(clp);
        }

        // Scale bottom accessory chin (Globe + Emoji on left, Mic on right — exact photo match!)
        if (bottomChin != null) {
            ViewGroup.LayoutParams chinLp = bottomChin.getLayoutParams();
            if (chinLp != null) {
                chinLp.height = dp(Math.round(34 * (0.88f + 0.12f * sc)));
                bottomChin.setLayoutParams(chinLp);
            }
            bottomChin.setPadding(kbSidePad + dp(14), 0, kbSidePad + dp(14), 0);
        }

        boolean bottomBorders = prefs.isBottomRowBordersEnabled();
        boolean isFa = prefs.getLanguage().equals("fa");
        boolean isSymMode = !currentMode.equals("alpha");
        Typeface activeTf = getActiveTypeface(isFa);
        float bottomFontScale = effectiveFontScale;

        btnMode.setBackground(makeBottomKeyDrawable(dark, false, false));
        btnMode.setTextColor(textColor);

        // Chin icons stay borderless & luminous on top of the blurred Liquid Glass tray
        btnEmoji.setBackground(null);
        btnLang.setBackground(null);
        btnEmoji.setColorFilter(trayIconTint);
        btnLang.setColorFilter(trayIconTint);
        if (btnChinMic != null) {
            btnChinMic.setBackground(null);
            btnChinMic.setColorFilter(isVoiceListening ? Color.parseColor("#6CF2FF") : trayIconTint);
        }

        int padZwnj = Math.max(dp(4), Math.round(dp(9) * iconScale));
        btnZwnj.setPadding(padZwnj, padZwnj, padZwnj, padZwnj);

        for (int i = 0; i < bottomBar.getChildCount(); i++) {
            View child = bottomBar.getChildAt(i);
            if (child.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) child.getLayoutParams();
                int m = bottomBorders ? dp(2.5f) : (child.getId() == R.id.btnSpace ? dp(2.5f) : dp(1.5f));
                blp.leftMargin = m;
                blp.rightMargin = m;
                child.setLayoutParams(blp);
            }
        }

        btnMode.setTypeface(activeTf);
        btnMode.setTextSize(14.0f * bottomFontScale);
        String layoutStyle = prefs.getLayoutStyle();
        btnSpace.setBackground(makeBottomKeyDrawable(dark, true, false));
        btnSpace.setTextColor(textColor);
        btnSpace.setTypeface(activeTf);
        btnSpace.setTextSize(14f * bottomFontScale);

        btnEmoji.setVisibility(View.VISIBLE);
        btnLang.setVisibility(View.VISIBLE);
        btnZwnj.setVisibility(!isSymMode && isFa ? View.VISIBLE : View.GONE);
        btnZwnj.setBackground(makeBottomKeyDrawable(dark, false, false));
        btnZwnj.setColorFilter(iconTint);

        if (btnComma != null) {
            btnComma.setVisibility(isSymMode ? View.VISIBLE : View.GONE);
            btnComma.setBackground(makeBottomKeyDrawable(dark, false, false));
            btnComma.setTextColor(textColor);
            btnComma.setTypeface(activeTf);
            btnComma.setText(isFa ? "،" : ",");
            btnComma.setTextSize(20f * bottomFontScale);
        }
        if (btnNumpadBottom != null) {
            btnNumpadBottom.setVisibility(isSymMode ? View.VISIBLE : View.GONE);
            btnNumpadBottom.setBackground(makeBottomKeyDrawable(dark, false, false));
            btnNumpadBottom.setTextColor(textColor);
            btnNumpadBottom.setTypeface(activeTf);
            btnNumpadBottom.setText(isFa ? "۱۲\n۳۴" : "12\n34");
            btnNumpadBottom.setTextSize(10.5f * bottomFontScale);
        }

        btnPeriod.setBackground(makeBottomKeyDrawable(dark, false, false));
        btnPeriod.setTextColor(textColor);
        btnPeriod.setTypeface(activeTf);
        btnPeriod.setTextSize(22f * bottomFontScale);

        btnReturn.setBackground(makeBottomKeyDrawable(dark, false, true));
        int returnTint = dark ? Color.WHITE : (isLight272() ? Color.parseColor("#1C1C1E") : getAccentColor());
        tvReturnLabel.setTextColor(returnTint);
        ivReturnIcon.setColorFilter(returnTint);
        tvReturnLabel.setVisibility(View.GONE);
        updateVoiceButtonUI();

        tvClipboardLabel.setTypeface(activeTf);

        btnMode.setText(currentMode.equals("alpha") ? (isFa ? "۱۲۳" : "#+=") : (isFa ? "ابپ" : "ABC"));
        btnSpace.setText(isFa ? "فاصله" : "English");

        if (isSettingsOpen) {
            suggestionStrip.setVisibility(View.VISIBLE);
            suggestionsContainer.setVisibility(View.INVISIBLE);
            btnQuickNumpad.setVisibility(View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.GONE);
            numpadContainer.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            if (bottomChin != null) bottomChin.setVisibility(View.GONE);
            if (settingsPanel != null) {
                settingsPanel.setVisibility(View.VISIBLE);
                if (animateTransition) {
                    settingsPanel.animate().cancel();
                    settingsPanel.setAlpha(0f);
                    settingsPanel.setTranslationY(dp(8));
                    settingsPanel.setScaleY(0.98f);
                    settingsPanel.animate().alpha(1f).translationY(0f).scaleY(1f).setDuration(190).setInterpolator(smoothInterpolator).withLayer().start();
                }
            }
            return;
        } else if (settingsPanel != null) {
            settingsPanel.setVisibility(View.GONE);
        }

        if (isNumpadMode) {
            suggestionStrip.setVisibility(View.VISIBLE);
            suggestionsContainer.setVisibility(View.INVISIBLE);
            btnQuickNumpad.setVisibility(View.VISIBLE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            if (bottomChin != null) bottomChin.setVisibility(View.GONE);
            numpadContainer.setVisibility(View.VISIBLE);
            renderNumpad(animateTransition);
            return;
        } else {
            numpadContainer.setVisibility(View.GONE);
        }

        if (isEmojiOpen) {
            suggestionStrip.setVisibility(View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            if (bottomChin != null) bottomChin.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.VISIBLE);
            if (animateTransition) {
                emojiPanel.animate().cancel();
                emojiPanel.setAlpha(0f);
                emojiPanel.setTranslationY(dp(8));
                emojiPanel.setScaleY(0.98f);
                emojiPanel.animate().alpha(1f).translationY(0f).scaleY(1f).setDuration(190).setInterpolator(smoothInterpolator).withLayer().start();
            }
            return;
        } else {
            boolean showSugg = prefs.isSuggestionsEnabled();
            boolean showTop = prefs.isTopBarEnabled();
            if (btnQuickSettings != null) btnQuickSettings.setVisibility(showTop ? View.VISIBLE : View.GONE);
            if (btnVoice != null) btnVoice.setVisibility(showTop ? View.VISIBLE : View.GONE);
            if (btnQuickNumpad != null) btnQuickNumpad.setVisibility(showTop ? View.VISIBLE : View.GONE);
            if (!showTop && btnClipboardPaste != null) btnClipboardPaste.setVisibility(View.GONE);
            suggestionsContainer.setVisibility(showSugg ? View.VISIBLE : View.GONE);
            boolean hasLiveSugg = showSugg && suggestionsContainer.getChildCount() > 0;
            suggestionStrip.setVisibility((showTop || hasLiveSugg) ? View.VISIBLE : View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.VISIBLE);
            rowsContainer.setVisibility(View.VISIBLE);
            bottomBar.setVisibility(View.VISIBLE);
            if (bottomChin != null) bottomChin.setVisibility(View.VISIBLE);
            emojiPanel.setVisibility(View.GONE);
        }

        rowsContainer.removeAllViews();
        float layoutGapFactor = "sony".equals(layoutStyle) ? 0.55f : ("gboard".equals(layoutStyle) ? 0.80f : 1.0f);
        // Horizontal width slider (kw: 0.70..1.25): higher kw -> wider keys & tighter gaps; lower kw -> narrower keys & more side breathing room
        float rawGapH = 2.6f + (1.0f - kw) * 9.5f;
        int marginH = dp(Math.max(0.4f, rawGapH * layoutGapFactor));
        int sideInset = kw < 1.0f ? dp((1.0f - kw) * 64f) : dp(Math.max(0f, (1.12f - kw) * 14f));
        rowsContainer.setPadding(kbSidePad + sideInset, 0, kbSidePad + sideInset, 0);
        int marginV = dp(Math.max(1.5f, 3.0f * combinedKeyH * ("sony".equals(layoutStyle) ? 0.78f : 1.0f)));
        if (swipeOverlay != null) {
            swipeOverlay.setSwipeEnabled(prefs.isSwipeEnabled() && currentMode.equals("alpha"));
            swipeOverlay.setTrailColor(getAccentColor());
        }
        float fontScale = effectiveFontScale;

        // 1. Dedicated Number Row (if enabled and in alpha mode)
        if (prefs.isNumberRowEnabled() && currentMode.equals("alpha")) {
            String[] numRow = isFa ? KeyboardLayouts.NUMBER_ROW_FA : KeyboardLayouts.NUMBER_ROW_EN;
            LinearLayout numLayout = new LinearLayout(this);
            numLayout.setOrientation(LinearLayout.HORIZONTAL);
            numLayout.setGravity(Gravity.CENTER);
            numLayout.setClipChildren(false);
            numLayout.setClipToPadding(false);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            nlp.topMargin = dp(2);
            nlp.bottomMargin = marginV;
            numLayout.setLayoutParams(nlp);

            for (final String digit : numRow) {
                Button btn = new Button(this);
                btn.setAllCaps(false);
                btn.setStateListAnimator(null);
                btn.setPadding(0, 0, 0, 0);
                btn.setMinWidth(0);
                btn.setMinimumWidth(0);
                btn.setMinHeight(0);
                btn.setMinimumHeight(0);
                btn.setTypeface(activeTf);
                btn.setTextColor(textColor);
                btn.setBackground(makeNumberRowKeyDrawable(dark));
                btn.setTextSize(15.5f * fontScale);
                btn.setText(digit);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, numRowHeight, 1f);
                dlp.leftMargin = marginH;
                dlp.rightMargin = marginH;
                btn.setLayoutParams(dlp);

                btn.setOnTouchListener((v, event) -> {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            v.setPressed(true);
                            animatePressDown(v, 1.07f);
                            triggerLightEffectForView(v);
                            showKeyPreview(v, digit);
                            return true;
                        case MotionEvent.ACTION_UP:
                            v.setPressed(false);
                            animateSpringRelease(v);
                            hideKeyPreview();
                            playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) ic.commitText(digit, 1);
                            return true;
                        case MotionEvent.ACTION_CANCEL:
                            v.setPressed(false);
                            animateSpringRelease(v);
                            hideKeyPreview();
                            return true;
                    }
                    return false;
                });
                numLayout.addView(btn);
            }
            rowsContainer.addView(numLayout);
        }

        // 2. Main Letter / Symbol Rows
        String[][] rows;
        if (isFa) {
            if (currentMode.equals("alpha")) {
                if (isShift) {
                    rows = KeyboardLayouts.FA_ALPHA_SHIFT;
                } else if ("gboard".equals(layoutStyle)) {
                    rows = KeyboardLayouts.FA_ALPHA_GBOARD;
                } else if ("samsung".equals(layoutStyle)) {
                    rows = KeyboardLayouts.FA_ALPHA_SAMSUNG;
                } else if ("sony".equals(layoutStyle)) {
                    rows = KeyboardLayouts.FA_ALPHA_SONY;
                } else {
                    rows = KeyboardLayouts.FA_ALPHA;
                }
            } else if (currentMode.equals("num")) {
                rows = KeyboardLayouts.FA_NUM;
            } else {
                rows = KeyboardLayouts.FA_SYM;
            }
        } else {
            if (currentMode.equals("alpha")) {
                rows = KeyboardLayouts.EN_ALPHA;
            } else if (currentMode.equals("num")) {
                rows = KeyboardLayouts.EN_NUM;
            } else {
                rows = KeyboardLayouts.EN_SYM;
            }
        }

        for (int rowIndex = 0; rowIndex < rows.length; rowIndex++) {
            String[] row = rows[rowIndex];
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(Gravity.CENTER);
            rowLayout.setClipChildren(false);
            rowLayout.setClipToPadding(false);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rowLp.topMargin = marginV;
            rowLp.bottomMargin = marginV;
            if (!isFa && currentMode.equals("alpha") && rowIndex == 1) {
                rowLp.leftMargin = dp(18);
                rowLp.rightMargin = dp(18);
            }
            rowLayout.setLayoutParams(rowLp);

            for (final String raw : row) {
                float weight = 1f;
                if (raw.equals("SYM") || raw.equals("NUM")) {
                    weight = 1.35f;
                } else if (raw.equals("SHIFT") || raw.equals("BACKSPACE")) {
                    weight = isSymMode ? 1.35f : 1.45f;
                } else if (raw.equals("ZWNJ")) {
                    weight = 1.35f;
                }

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, scaledKeyHeight, weight);
                lp.leftMargin = marginH;
                lp.rightMargin = marginH;

                if (raw.equals("SHIFT")) {
                    ImageButton btn = createIconKey(lp, floatBg);
                    boolean shiftActive = isShift || isCaps;
                    if (shiftActive) {
                        if (dark) {
                            btn.setBackground(makeAccentDrawable(getLayoutCornerRadiusDp()));
                        } else {
                            btn.setBackground(makeKeyGlassDrawable(false, false, true));
                        }
                    } else {
                        btn.setBackground(dark ? makeBottomKeyDrawable(true, false, false) : makeKeyGlassDrawable(false, false, true));
                    }
                    int shiftPad = Math.max(dp(4), Math.round(dp(7) * iconScale));
                    btn.setPadding(shiftPad, shiftPad, shiftPad, shiftPad);
                    btn.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    int resId = isCaps ? R.drawable.ic_capslock : (isShift ? R.drawable.ic_shift_fill : R.drawable.ic_shift);
                    btn.setImageResource(resId);
                    btn.setColorFilter(shiftActive ? (dark ? Color.WHITE : getAccentColor()) : iconTint);
                    attachSpringTap(btn, false, () -> {
                        playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                        long now = System.currentTimeMillis();
                        if (!isFa && now - lastShiftTime < 350 && isShift) {
                            isCaps = true;
                        } else {
                            isShift = !isShift;
                            isCaps = false;
                        }
                        lastShiftTime = now;
                        renderAll(false);
                    });
                    rowLayout.addView(btn);
                } else if (raw.equals("BACKSPACE")) {
                    ImageButton btn = createIconKey(lp, floatBg);
                    btn.setBackground(dark ? makeBottomKeyDrawable(true, false, false) : makeKeyGlassDrawable(false, false, true));
                    int bsPad = Math.max(dp(5), Math.round(dp(8) * iconScale));
                    btn.setPadding(bsPad, bsPad, bsPad, bsPad);
                    btn.setImageResource(R.drawable.ic_backspace);
                    btn.setColorFilter(iconTint);
                    attachBackspaceTouch(btn);
                    rowLayout.addView(btn);
                } else if (raw.equals("ZWNJ")) {
                    ImageButton btn = createIconKey(lp, pillBg);
                    btn.setImageResource(R.drawable.ic_zwnj);
                    btn.setColorFilter(iconTint);
                    attachSpringTap(btn, () -> {
                        playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText("‌", 1);
                    });
                    rowLayout.addView(btn);
                } else {
                    Button btn = new Button(this);
                    btn.setAllCaps(false);
                    btn.setStateListAnimator(null);
                    btn.setPadding(0, 0, 0, 0);
                    btn.setMinWidth(0);
                    btn.setMinimumWidth(0);
                    btn.setMinHeight(0);
                    btn.setMinimumHeight(0);
                    btn.setTypeface(activeTf);
                    btn.setTextColor(textColor);
                    btn.setLayoutParams(lp);

                    if (raw.equals("SYM") || raw.equals("NUM")) {
                        btn.setBackground(makeBottomKeyDrawable(dark, false, false));
                        btn.setTextSize(13.5f * fontScale);
                        btn.setText(raw.equals("SYM") ? "=\\<" : (isFa ? "۱۲۳" : "?123"));
                        attachSpringTap(btn, () -> {
                            playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                            currentMode = raw.equals("SYM") ? "sym" : "num";
                            renderAll(true);
                        });
                    } else if (raw.equals("ZWNJ")) {
                        btn.setBackgroundResource(pillBg);
                        btn.setTextSize(11f * fontScale);
                        btn.setText("نیم‌فاصله");
                        attachSpringTap(btn, () -> {
                            playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) ic.commitText("\u200C", 1);
                        });
                    } else {
                        final String label = (!isFa && currentMode.equals("alpha") && (isShift || isCaps))
                            ? raw.toUpperCase(Locale.US)
                            : raw;
                        btn.setBackground(makeKeyGlassDrawable(dark, false, false));
                        btn.setTextSize((isFa ? 17.5f : 19f) * fontScale);
                        btn.setText(label);
                        if (currentMode.equals("alpha")) btn.setTag("SWIPE_KEY");

                        final String[] alts = KeyboardLayouts.ALTERNATES.get(raw);
                        final boolean[] longPressed = {false};
                        final String[] pendingSingleAlt = {null};
                        final Runnable lpRun = () -> {
                            if (alts != null) {
                                longPressed[0] = true;
                                if (alts.length == 1) {
                                    pendingSingleAlt[0] = alts[0];
                                    playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                                    showKeyPreview(btn, alts[0]);
                                } else {
                                    hideKeyPreview();
                                    showAlternatePopup(btn, alts);
                                }
                            }
                        };

                        final float[] downXY = {0f, 0f};
                        btn.setOnTouchListener((v, event) -> {
                            switch (event.getActionMasked()) {
                                case MotionEvent.ACTION_DOWN:
                                    longPressed[0] = false;
                                    pendingSingleAlt[0] = null;
                                    downXY[0] = event.getX();
                                    downXY[1] = event.getY();
                                    v.setPressed(true);
                                    animatePressDown(v, 1.07f);
                                    playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                                    triggerLightEffectForView(v);
                                    showKeyPreview(v, label);
                                    if (alts != null) handler.postDelayed(lpRun, 320);
                                    return true;
                                case MotionEvent.ACTION_MOVE:
                                    if (Math.hypot(event.getX() - downXY[0], event.getY() - downXY[1]) > dp(12)) {
                                        handler.removeCallbacks(lpRun);
                                    }
                                    return true;
                                case MotionEvent.ACTION_UP:
                                    handler.removeCallbacks(lpRun);
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    hideKeyPreview();
                                    if (pendingSingleAlt[0] != null) {
                                        InputConnection ic = getCurrentInputConnection();
                                        lastSwipeAlts = null;
                                        lastSwipeCommitted = null;
                                        if (ic != null) ic.commitText(pendingSingleAlt[0], 1);
                                        pendingSingleAlt[0] = null;
                                        updateSuggestions();
                                    } else if (!longPressed[0]) {
                                        InputConnection ic = getCurrentInputConnection();
                                        lastSwipeAlts = null;
                                        lastSwipeCommitted = null;
                                        if (ic != null) ic.commitText(label, 1);
                                        if (!isFa && isShift && !isCaps) {
                                            isShift = false;
                                            renderAll(false);
                                        }
                                        updateSuggestions();
                                    }
                                    return true;
                                case MotionEvent.ACTION_CANCEL:
                                    handler.removeCallbacks(lpRun);
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    hideKeyPreview();
                                    return true;
                            }
                            return false;
                        });
                    }
                    rowLayout.addView(btn);
                }
            }
            rowsContainer.addView(rowLayout);
        }

        if (animateTransition) {
            rowsContainer.animate().cancel();
            rowsContainer.setAlpha(0.35f);
            rowsContainer.setTranslationY(dp(4));
            rowsContainer.setScaleY(0.985f);
            rowsContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleY(1f)
                .setDuration(145)
                .setInterpolator(smoothInterpolator)
                .withLayer()
                .start();
        }
    }

    private void attachBackspaceTouch(View btn) {
        btn.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPressed(true);
                    animatePressDown(v, 0.90f);
                    triggerLightEffectForView(v);
                    performDelete(v);
                    deleteRunnable = new Runnable() {
                        @Override
                        public void run() {
                            performDelete(v);
                            handler.postDelayed(this, 60);
                        }
                    };
                    handler.postDelayed(deleteRunnable, 360);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    animateSpringRelease(v);
                    if (deleteRunnable != null) handler.removeCallbacks(deleteRunnable);
                    return true;
            }
            return false;
        });
    }

    private ImageButton createIconKey(LinearLayout.LayoutParams lp, int bgRes) {
        ImageButton ib = new ImageButton(this);
        ib.setLayoutParams(lp);
        if (bgRes != 0) ib.setBackgroundResource(bgRes);
        ib.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        ib.setPadding(dp(10), dp(10), dp(10), dp(10));
        ib.setStateListAnimator(null);
        return ib;
    }

    private void performDelete(View v) {
        playFeedback(v, AudioManager.FX_KEYPRESS_DELETE);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) {
            ic.commitText("", 1);
        } else {
            ic.deleteSurroundingText(1, 0);
        }
        updateSuggestions();
    }

    private void showAlternatePopup(View anchor, String[] alts) {
        if (altPopup != null) altPopup.dismiss();
        boolean dark = prefs.isEffectiveDark(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setBackgroundResource(dark ? R.drawable.bg_popup_glass_dark : R.drawable.bg_popup_glass_light);
        container.setPadding(dp(6), dp(4), dp(6), dp(4));

        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        for (final String ch : alts) {
            TextView tv = new TextView(this);
            tv.setText(ch);
            tv.setTypeface(getActiveTypeface(prefs.getLanguage().equals("fa")));
            tv.setTextSize(20f);
            tv.setTextColor(textColor);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(12), dp(6), dp(12), dp(6));
            tv.setOnClickListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(ch, 1);
                if (altPopup != null) altPopup.dismiss();
            });
            container.addView(tv);
        }

        altPopup = new PopupWindow(
            container,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        );
        altPopup.setElevation(20f);
        container.setAlpha(0f);
        container.setScaleX(0.85f);
        container.setScaleY(0.85f);
        altPopup.showAsDropDown(anchor, -dp(16), -anchor.getHeight() - dp(54));
        container.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(110).setInterpolator(smoothInterpolator).start();
    }

    private void refreshClipboardPill() {
        if (!prefs.isTopBarEnabled()) {
            if (btnClipboardPaste != null) btnClipboardPaste.setVisibility(View.GONE);
            return;
        }
        boolean hasClip = false;
        if (clipboardManager != null && clipboardManager.hasPrimaryClip()) {
            ClipData clip = clipboardManager.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                CharSequence t = clip.getItemAt(0).coerceToText(this);
                hasClip = t != null && t.toString().trim().length() > 0;
            }
        }
        boolean dark = prefs.isEffectiveDark(this);
        btnClipboardPaste.setBackground(makeAccentDrawable(14f));
        if (ivClipboardIcon != null) ivClipboardIcon.setColorFilter(Color.WHITE);
        if (tvClipboardLabel != null) tvClipboardLabel.setVisibility(View.GONE);
        btnClipboardPaste.setVisibility(hasClip ? View.VISIBLE : View.GONE);
    }

    private StateListDrawable makeSuggestionSlotDrawable(boolean dark) {
        GradientDrawable norm = new GradientDrawable();
        norm.setColor(Color.TRANSPARENT);
        norm.setCornerRadius(dp(8));

        GradientDrawable press = new GradientDrawable();
        press.setCornerRadius(dp(8));
        press.setColor(dark ? Color.parseColor("#28FFFFFF") : Color.parseColor("#18000000"));

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, press);
        sld.addState(new int[]{}, norm);
        return sld;
    }

    private StateListDrawable makeSuggestionPillDrawable(boolean dark, boolean primary) {
        int acc = getAccentColor();
        GradientDrawable norm = new GradientDrawable();
        norm.setCornerRadius(dp(14));
        if (primary) {
            int bg = dark
                ? Color.argb(66, Color.red(acc), Color.green(acc), Color.blue(acc))
                : Color.argb(42, Color.red(acc), Color.green(acc), Color.blue(acc));
            int stroke = dark
                ? Color.argb(120, Color.red(acc), Color.green(acc), Color.blue(acc))
                : Color.argb(95, Color.red(acc), Color.green(acc), Color.blue(acc));
            norm.setColor(bg);
            norm.setStroke(Math.max(1, dp(0.8f)), stroke);
        } else {
            norm.setColor(dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#B8FFFFFF"));
            norm.setStroke(Math.max(1, dp(0.6f)), dark ? Color.parseColor("#1FFFFFFF") : Color.parseColor("#22000000"));
        }

        GradientDrawable press = new GradientDrawable();
        press.setCornerRadius(dp(14));
        press.setColor(dark ? Color.parseColor("#44FFFFFF") : Color.parseColor("#E8FFFFFF"));

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, press);
        sld.addState(new int[]{}, norm);
        return sld;
    }

    private void updateSuggestions() {
        if (suggestionsContainer == null || isVoiceListening) return;
        suggestionsContainer.removeAllViews();
        if (!prefs.isSuggestionsEnabled() || isEmojiOpen || isNumpadMode || isSettingsOpen) return;

        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = prefs.getLanguage().equals("fa");
        Typeface activeTf = getActiveTypeface(isFa);
        float fs = prefs.getFontSize() / 100f;

        String beforeText = "";
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            CharSequence cs = ic.getTextBeforeCursor(80, 0);
            if (cs != null) beforeText = cs.toString();
        }

        String currentWord = "";
        String prevWord = "";
        boolean endsWithSpace = beforeText.isEmpty() || Character.isWhitespace(beforeText.charAt(beforeText.length() - 1));
        boolean endsWithPunct = false;
        if (!endsWithSpace && !beforeText.isEmpty()) {
            char lastC = beforeText.charAt(beforeText.length() - 1);
            endsWithPunct = (lastC == '.' || lastC == ',' || lastC == '،' || lastC == '؟' || lastC == '?' || lastC == '!' || lastC == '؛' || lastC == ':');
        }

        if (endsWithSpace || endsWithPunct) {
            String trimmed = beforeText.trim();
            if (!trimmed.isEmpty()) {
                int sp = Math.max(trimmed.lastIndexOf(' '), trimmed.lastIndexOf(10));
                prevWord = sp >= 0 ? trimmed.substring(sp + 1) : trimmed;
            }
        } else {
            int sp = Math.max(beforeText.lastIndexOf(' '), beforeText.lastIndexOf(10));
            currentWord = sp >= 0 ? beforeText.substring(sp + 1) : beforeText;
            if (sp > 0) {
                String beforeCurr = beforeText.substring(0, sp).trim();
                int prevSp = Math.max(beforeCurr.lastIndexOf(' '), beforeCurr.lastIndexOf(10));
                prevWord = prevSp >= 0 ? beforeCurr.substring(prevSp + 1) : beforeCurr;
            }
        }

        List<String> suggestions;
        final boolean replacingSwipe = (currentWord.isEmpty() && lastSwipeAlts != null && !lastSwipeAlts.isEmpty() && lastSwipeCommitted != null && prevWord.equals(lastSwipeCommitted));
        if (replacingSwipe) {
            suggestions = new ArrayList<>(lastSwipeAlts);
            List<String> nextFill = WordEngine.getSuggestions("", prevWord, isFa);
            for (String nf : nextFill) {
                if (suggestions.size() >= 3) break;
                if (!suggestions.contains(nf)) suggestions.add(nf);
            }
        } else {
            lastSwipeAlts = null;
            lastSwipeCommitted = null;
            suggestions = WordEngine.getSuggestions(currentWord, prevWord, isFa);
        }
        if (suggestions.isEmpty()) {
            if (!prefs.isTopBarEnabled() && suggestionStrip != null) {
                suggestionStrip.setVisibility(View.GONE);
            }
            return;
        }
        if (suggestionStrip != null && !isVoiceListening) {
            suggestionStrip.setVisibility(View.VISIBLE);
        }

        final String finalCurr = currentWord;
        final String finalPrev = prevWord;
        final boolean needLeadingSpace = !beforeText.isEmpty() && endsWithPunct;
        int textColor = dark ? Color.parseColor("#F5F5F7") : (isLight272() ? Color.parseColor("#5A5A60") : Color.parseColor("#1C1C1E"));
        int divColor = dark ? Color.parseColor("#28FFFFFF") : (isLight272() ? Color.parseColor("#16000000") : Color.parseColor("#28000000"));

        // In RTL (Persian) show primary suggestion on the right, or natural reading order
        suggestionsContainer.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        for (int i = 0; i < suggestions.size(); i++) {
            if (i > 0) {
                View div = new View(this);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Math.max(1, dp(0.8f)), dp(18));
                dlp.gravity = Gravity.CENTER_VERTICAL;
                div.setLayoutParams(dlp);
                div.setBackgroundColor(divColor);
                suggestionsContainer.addView(div);
            }

            final String word = suggestions.get(i);
            final boolean isPrimary = (i == 0 && !finalCurr.isEmpty());

            TextView pill = new TextView(this);
            pill.setText(word);
            pill.setTextColor(textColor);
            pill.setTypeface(activeTf, isPrimary ? Typeface.BOLD : Typeface.NORMAL);
            pill.setTextSize(Math.max(12f, Math.min(16.5f, 14.0f * fs)));
            pill.setGravity(Gravity.CENTER);
            pill.setSingleLine(true);
            pill.setEllipsize(android.text.TextUtils.TruncateAt.END);
            pill.setPadding(dp(6), 0, dp(6), 0);
            pill.setBackground(makeSuggestionSlotDrawable(dark));
            pill.setClickable(true);
            pill.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(30), 1f);
            lp.setMargins(dp(1), 0, dp(1), 0);
            pill.setLayoutParams(lp);

            attachSpringTap(pill, () -> {
                playFeedback(pill, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection conn = getCurrentInputConnection();
                if (conn != null) {
                    if (replacingSwipe && lastSwipeAlts != null && lastSwipeAlts.contains(word) && lastSwipeCommitted != null) {
                        conn.deleteSurroundingText(lastSwipeCommitted.length() + 1, 0);
                        conn.commitText(word + " ", 1);
                        lastSwipeAlts = null;
                        lastSwipeCommitted = null;
                    } else if (!finalCurr.isEmpty()) {
                        conn.deleteSurroundingText(finalCurr.length(), 0);
                        conn.commitText(word + " ", 1);
                    } else if (needLeadingSpace) {
                        conn.commitText(" " + word + " ", 1);
                    } else {
                        conn.commitText(word + " ", 1);
                    }
                    WordEngine.learnWord(this, finalPrev, word, isFa);
                }
                updateSuggestions();
            });

            suggestionsContainer.addView(pill);
        }
    }

    private void playFeedback(View view, int soundFx) {
        if (prefs.isSoundEnabled() && audioManager != null
                && audioManager.getRingerMode() == AudioManager.RINGER_MODE_NORMAL) {
            int sid = sndTapId;
            if (soundFx == AudioManager.FX_KEYPRESS_DELETE) sid = sndDeleteId;
            else if (soundFx == AudioManager.FX_KEYPRESS_RETURN || soundFx == AudioManager.FX_KEYPRESS_SPACEBAR) sid = sndModId;
            if (iosSoundPool != null && sid != 0) {
                float rate = 0.985f + (float) (Math.random() * 0.03f);
                iosSoundPool.play(sid, 0.72f, 0.72f, 1, 0, rate);
            } else {
                audioManager.playSoundEffect(soundFx, 0.55f);
            }
        }
        if (prefs.isHapticEnabled()) {
            try {
                int strength = prefs.getHapticStrength();
                android.os.Vibrator vib = (android.os.Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (vib != null && vib.hasVibrator()) {
                    int dur = Math.round(7 + (strength / 100f) * 24f);
                    int amp = Math.max(25, Math.min(255, Math.round((strength / 100f) * 255f)));
                    vib.vibrate(android.os.VibrationEffect.createOneShot(dur, vib.hasAmplitudeControl() ? amp : android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                }
            } catch (Throwable t) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            }
        }
    }

    private void triggerLightEffectForView(View keyView) {
        if (keyLightContainer == null || keyView == null) return;
        String fx = prefs.getTouchEffect();
        if (fx == null || "none".equals(fx)) return;
        try {
            int[] ovLoc = new int[2];
            int[] kLoc = new int[2];
            keyLightContainer.getLocationInWindow(ovLoc);
            keyView.getLocationInWindow(kLoc);
            float left = kLoc[0] - ovLoc[0];
            float top = kLoc[1] - ovLoc[1];
            float right = left + keyView.getWidth();
            float bottom = top + keyView.getHeight();
            float cornerR = resolveKeyCornerRadius(keyView);
            boolean underOnly = "under".equals(prefs.getLightEffectLayer());
            keyLightContainer.triggerKeyLightEffect(left, top, right, bottom, cornerR, getAccentColor(), fx, underOnly);

            // Keep key always visible (no alpha vanish/flicker) while glass cracks & 3D shards animate cleanly!
            if (keyView.getAlpha() < 1f) keyView.setAlpha(1f);
        } catch (Throwable ignored) {}
    }

    private float resolveKeyCornerRadius(View v) {
        float fallback = dp(getLayoutCornerRadiusDp());
        try {
            android.graphics.drawable.Drawable bg = v.getBackground();
            if (bg instanceof StateListDrawable) {
                android.graphics.drawable.Drawable cur = bg.getCurrent();
                if (cur != null) bg = cur;
            }
            if (bg instanceof GradientDrawable) {
                GradientDrawable gd = (GradientDrawable) bg;
                if (gd.getShape() == GradientDrawable.OVAL) {
                    return Math.min(v.getWidth(), v.getHeight()) * 0.5f;
                }
                if (Build.VERSION.SDK_INT >= 24) {
                    float r = gd.getCornerRadius();
                    if (r > 0f) return r;
                    float[] radii = gd.getCornerRadii();
                    if (radii != null && radii.length > 0 && radii[0] > 0f) return radii[0];
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
