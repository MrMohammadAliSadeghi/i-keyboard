package com.ios27.liquidkeyboard;

import android.animation.ValueAnimator;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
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
    private final java.util.HashMap<String, Boolean> appThemeDarkCache = new java.util.HashMap<>();

    private void updateAutoThemeForHostApp(EditorInfo info) {
        if (prefs == null) return;
        if (!"auto".equals(prefs.getThemeMode())) {
            KeyboardPrefs.setAppDarkOverride(null);
            return;
        }
        int nightMask = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean systemDark = (nightMask == Configuration.UI_MODE_NIGHT_YES);
        String pkg = (info != null) ? info.packageName : null;
        if (pkg == null || pkg.isEmpty() || pkg.equals(getPackageName())) {
            KeyboardPrefs.setAppDarkOverride(systemDark);
            return;
        }
        String cacheKey = pkg + ":" + (systemDark ? "1" : "0");
        Boolean cached = appThemeDarkCache.get(cacheKey);
        if (cached != null) {
            KeyboardPrefs.setAppDarkOverride(cached);
            return;
        }
        boolean detected = detectHostAppDarkMode(pkg, systemDark);
        appThemeDarkCache.put(cacheKey, detected);
        KeyboardPrefs.setAppDarkOverride(detected);
    }

    private boolean detectHostAppDarkMode(String pkg, boolean systemDark) {
        try {
            android.content.pm.PackageManager pm = getPackageManager();
            android.content.pm.PackageInfo pi = pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_ACTIVITIES);
            if (pi == null || pi.applicationInfo == null) return systemDark;

            android.content.res.Resources appRes = null;
            try {
                Context pkgCtx = createPackageContext(pkg, Context.CONTEXT_IGNORE_SECURITY);
                Context cfgCtx = pkgCtx.createConfigurationContext(getResources().getConfiguration());
                appRes = cfgCtx.getResources();
            } catch (Throwable ignored) {}
            if (appRes == null) {
                appRes = pm.getResourcesForApplication(pi.applicationInfo);
            }
            if (appRes == null) return systemDark;

            java.util.ArrayList<Integer> candidates = new java.util.ArrayList<>();
            try {
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null && launch.getComponent() != null) {
                    android.content.pm.ActivityInfo ai = pm.getActivityInfo(launch.getComponent(), 0);
                    if (ai != null && ai.theme != 0) candidates.add(ai.theme);
                }
            } catch (Throwable ignored) {}
            if (pi.applicationInfo.theme != 0 && !candidates.contains(pi.applicationInfo.theme)) {
                candidates.add(pi.applicationInfo.theme);
            }
            if (pi.activities != null) {
                int added = 0;
                for (android.content.pm.ActivityInfo ai : pi.activities) {
                    if (ai != null && ai.theme != 0 && !candidates.contains(ai.theme)) {
                        String tName = "";
                        try { tName = appRes.getResourceEntryName(ai.theme).toLowerCase(java.util.Locale.US); } catch (Throwable ignored) {}
                        if (tName.contains("translucent") || tName.contains("transparent") || tName.contains("dialog") || tName.contains("splash") || tName.contains("overlay")) continue;
                        candidates.add(ai.theme);
                        if (++added >= 4) break;
                    }
                }
            }

            for (int themeId : candidates) {
                Boolean res = evaluateThemeDarkness(appRes, themeId);
                if (res != null) return res;
            }
        } catch (Throwable ignored) {}
        return systemDark;
    }

    private Boolean evaluateThemeDarkness(android.content.res.Resources appRes, int themeId) {
        try {
            String entryName = "";
            try { entryName = appRes.getResourceEntryName(themeId).toLowerCase(java.util.Locale.US); } catch (Throwable ignored) {}
            if (entryName.contains("translucent") || entryName.contains("transparent") || entryName.contains("splash")) return null;

            android.content.res.Resources.Theme theme = appRes.newTheme();
            theme.applyStyle(themeId, true);
            android.util.TypedValue tv = new android.util.TypedValue();

            // 1. Check resolved colorBackground & windowBackground luminance
            int[] bgAttrs = new int[]{android.R.attr.colorBackground, android.R.attr.windowBackground};
            for (int attr : bgAttrs) {
                if (theme.resolveAttribute(attr, tv, true)) {
                    Integer bgColor = extractResolvedColor(appRes, theme, tv);
                    if (bgColor != null && Color.alpha(bgColor) >= 180) {
                        double lum = 0.299 * Color.red(bgColor) + 0.587 * Color.green(bgColor) + 0.114 * Color.blue(bgColor);
                        if (lum >= 155.0) return Boolean.FALSE; // Light screen
                        if (lum <= 105.0) return Boolean.TRUE;  // Dark screen
                    }
                }
            }

            // 2. Check android.R.attr.isLightTheme (0x01010590)
            if (theme.resolveAttribute(0x01010590, tv, true) && tv.type == android.util.TypedValue.TYPE_INT_BOOLEAN) {
                return (tv.data == 0) ? Boolean.TRUE : Boolean.FALSE;
            }

            // 3. Check primary text color (dark text => light app, light text => dark app)
            if (theme.resolveAttribute(android.R.attr.textColorPrimary, tv, true)) {
                Integer txtColor = extractResolvedColor(appRes, theme, tv);
                if (txtColor != null && Color.alpha(txtColor) >= 180) {
                    double lum = 0.299 * Color.red(txtColor) + 0.587 * Color.green(txtColor) + 0.114 * Color.blue(txtColor);
                    if (lum >= 165.0) return Boolean.TRUE;
                    if (lum <= 95.0) return Boolean.FALSE;
                }
            }

            // 4. Theme name fallback
            if (!entryName.contains("daynight")) {
                if (entryName.contains("light") && !entryName.contains("dark")) return Boolean.FALSE;
                if ((entryName.contains("dark") || entryName.contains("black")) && !entryName.contains("light")) return Boolean.TRUE;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private Integer extractResolvedColor(android.content.res.Resources res, android.content.res.Resources.Theme theme, android.util.TypedValue tv) {
        if (tv.type >= android.util.TypedValue.TYPE_FIRST_COLOR_INT && tv.type <= android.util.TypedValue.TYPE_LAST_COLOR_INT) {
            return tv.data;
        }
        if (tv.resourceId != 0) {
            try {
                return res.getColor(tv.resourceId, theme);
            } catch (Throwable ignored) {}
            try {
                android.graphics.drawable.Drawable d = res.getDrawable(tv.resourceId, theme);
                if (d instanceof android.graphics.drawable.ColorDrawable) {
                    return ((android.graphics.drawable.ColorDrawable) d).getColor();
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private LinearLayout rootView;
    private LinearLayout rowsContainer;
    private LinearLayout numpadContainer;
    private LinearLayout suggestionStrip;
    private LinearLayout suggestionsContainer;
    private VoiceGlowBar voiceGlowBar;
    private static volatile String pendingVoiceText = null;
    private static volatile boolean pendingAutoStartVoice = false;
    private static java.lang.ref.WeakReference<IOS27InputMethodService> activeServiceRef = null;

    // Gboard-style Undo Autocorrect & input-field privacy state
    private String lastAutoCorrectedFrom = null;
    private String lastAutoCorrectedTo = null;
    private String lastAutoCorrectTrailing = null;
    private String lastAutoCorrectLang = null;
    private long lastAutoCorrectTime = 0L;
    private boolean isNoSuggestField = false;

    private static final class WordContext {
        final String currentWord;
        final int beforeWordLen;
        final int afterWordLen;
        final boolean hasSpaceAfterWord;
        final String prev1;
        final String prev2;
        final boolean endsWithPunct;
        final boolean hasTextBefore;

        WordContext(String currentWord, int beforeWordLen, int afterWordLen, boolean hasSpaceAfterWord,
                    String prev1, String prev2, boolean endsWithPunct, boolean hasTextBefore) {
            this.currentWord = currentWord;
            this.beforeWordLen = beforeWordLen;
            this.afterWordLen = afterWordLen;
            this.hasSpaceAfterWord = hasSpaceAfterWord;
            this.prev1 = prev1;
            this.prev2 = prev2;
            this.endsWithPunct = endsWithPunct;
            this.hasTextBefore = hasTextBefore;
        }
    }

    private void clearPendingUndo() {
        lastAutoCorrectedFrom = null;
        lastAutoCorrectedTo = null;
        lastAutoCorrectTrailing = null;
        lastAutoCorrectLang = null;
        lastAutoCorrectTime = 0L;
    }

    private boolean isNoSuggestionsOrPasswordField(EditorInfo info) {
        if (info == null) return false;
        int inputType = info.inputType;
        int cls = inputType & InputType.TYPE_MASK_CLASS;
        int var = inputType & InputType.TYPE_MASK_VARIATION;
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) return true;
        if (cls == InputType.TYPE_CLASS_TEXT) {
            if (var == InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || var == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || var == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                    || var == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                    || var == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                    || var == InputType.TYPE_TEXT_VARIATION_URI) {
                return true;
            }
            if ((inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWordBoundaryChar(char c) {
        return Character.isWhitespace(c)
                || c == '.' || c == ',' || c == '،' || c == '؟' || c == '?' || c == '!'
                || c == '؛' || c == ':' || c == ';' || c == '(' || c == ')' || c == '[' || c == ']'
                || c == '«' || c == '»' || c == '"' || c == '/' || c == '\\';
    }

    private WordContext extractWordContext(InputConnection ic) {
        String beforeText = "";
        String afterText = "";
        if (ic != null) {
            CharSequence bcs = ic.getTextBeforeCursor(110, 0);
            if (bcs != null) beforeText = bcs.toString();
            CharSequence acs = ic.getTextAfterCursor(32, 0);
            if (acs != null) afterText = acs.toString();
        }

        boolean hasTextBefore = !beforeText.isEmpty();
        boolean endsWithSpace = beforeText.isEmpty() || Character.isWhitespace(beforeText.charAt(beforeText.length() - 1));
        boolean endsWithPunct = false;
        if (!endsWithSpace && !beforeText.isEmpty()) {
            char lastC = beforeText.charAt(beforeText.length() - 1);
            endsWithPunct = isWordBoundaryChar(lastC);
        }

        // Measure part of current word right after cursor (for mid-word tap editing like Gboard!)
        int afterWordLen = 0;
        if (!endsWithSpace && !endsWithPunct) {
            while (afterWordLen < afterText.length() && !isWordBoundaryChar(afterText.charAt(afterWordLen))) {
                afterWordLen++;
            }
        }
        boolean hasSpaceAfterWord = afterText.length() > afterWordLen
                && Character.isWhitespace(afterText.charAt(afterWordLen));

        String currentWord = "";
        int beforeWordLen = 0;
        String prefixBeforeWord;

        if (endsWithSpace || endsWithPunct) {
            prefixBeforeWord = beforeText.trim();
        } else {
            int idx = beforeText.length() - 1;
            while (idx >= 0 && !isWordBoundaryChar(beforeText.charAt(idx))) {
                idx--;
            }
            int wordStart = idx + 1;
            beforeWordLen = beforeText.length() - wordStart;
            String beforePart = beforeText.substring(wordStart);
            String afterPart = afterWordLen > 0 ? afterText.substring(0, afterWordLen) : "";
            currentWord = beforePart + afterPart;
            prefixBeforeWord = wordStart > 0 ? beforeText.substring(0, wordStart).trim() : "";
        }

        String prev1 = "";
        String prev2 = "";
        if (!prefixBeforeWord.isEmpty()) {
            String[] toks = prefixBeforeWord.split("\\s+");
            if (toks.length >= 1) prev1 = toks[toks.length - 1];
            if (toks.length >= 2) prev2 = toks[toks.length - 2];
        }

        return new WordContext(currentWord, beforeWordLen, afterWordLen, hasSpaceAfterWord,
                prev1, prev2, endsWithPunct, hasTextBefore);
    }

    private void commitSeparatorWithAutoCorrect(InputConnection ic, String separator) {
        if (ic == null) return;
        WordContext wctx = extractWordContext(ic);
        String lang = prefs.getLanguage();
        String committedWord = wctx.currentWord;

        if (!isNoSuggestField && prefs.isAutocorrectEnabled()
                && !wctx.currentWord.isEmpty() && wctx.afterWordLen == 0) {
            String fixed = WordEngine.getAutoCorrection(this, wctx.currentWord, wctx.prev1, wctx.prev2, lang);
            if (fixed != null && !fixed.equals(wctx.currentWord)) {
                ic.deleteSurroundingText(wctx.beforeWordLen, 0);
                ic.commitText(fixed + separator, 1);
                committedWord = fixed;
                lastAutoCorrectedFrom = wctx.currentWord;
                lastAutoCorrectedTo = fixed;
                lastAutoCorrectTrailing = separator;
                lastAutoCorrectLang = lang;
                lastAutoCorrectTime = android.os.SystemClock.uptimeMillis();
            } else {
                clearPendingUndo();
                ic.commitText(separator, 1);
            }
        } else {
            clearPendingUndo();
            ic.commitText(separator, 1);
        }

        if (!isNoSuggestField && committedWord != null && !committedWord.trim().isEmpty()) {
            WordEngine.learnWord(this, wctx.prev2, wctx.prev1, committedWord, lang);
        }
    }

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
    private int quickSettingsScrollY = 0;
    private LinearLayout clipboardPanel;
    private boolean isClipboardOpen = false;
    private int clipboardScrollY = 0;
    private LinearLayout glassSettingsPanel;
    private boolean isGlassPanelOpen = false;
    private int glassScrollY = 0;
    private boolean suppressLivePrefRebuild = false;
    private float lgLightAngle = 135f;
    private float lgLightX = 0.28f;
    private float lgLightY = 0.22f;
    private float lgAppearFactor = 1.0f;
    private ValueAnimator lgAppearAnimator = null;
    private final List<LiquidGlassDrawable> activeLiquidDrawables = new ArrayList<>();
    private final List<LiquidGlassDrawable> glassPreviewDrawables = new ArrayList<>();
    private ClipboardStore clipboardStore;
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
    private Button btnMode;
    private ImageButton btnEmoji;
    private ImageButton btnLang;
    private Button btnSpace;
    private ImageButton btnZwnj;
    private Button btnPeriod;
    private KeyLightContainer keyLightContainer;
    private android.graphics.Bitmap cachedCustomBg = null;
    private int loadedCustomBgVersion = -1;

    private boolean syncCustomBackground(boolean dark) {
        if (keyLightContainer == null) return false;
        if (!prefs.hasCustomBg()) {
            if (cachedCustomBg != null) {
                try { cachedCustomBg.recycle(); } catch (Throwable ignored) {}
                cachedCustomBg = null;
            }
            loadedCustomBgVersion = -1;
            keyLightContainer.setCustomBackground(null, prefs.getCustomBgDim(), dark);
            return false;
        }
        java.io.File bgFile = KeyboardPrefs.getCustomBgFile(this);
        if (!bgFile.exists()) {
            if (cachedCustomBg != null) {
                try { cachedCustomBg.recycle(); } catch (Throwable ignored) {}
                cachedCustomBg = null;
            }
            loadedCustomBgVersion = -1;
            keyLightContainer.setCustomBackground(null, prefs.getCustomBgDim(), dark);
            return false;
        }
        int ver = prefs.getCustomBgVersion();
        if (cachedCustomBg == null || cachedCustomBg.isRecycled() || loadedCustomBgVersion != ver) {
            if (cachedCustomBg != null) {
                try { cachedCustomBg.recycle(); } catch (Throwable ignored) {}
                cachedCustomBg = null;
            }
            try {
                cachedCustomBg = android.graphics.BitmapFactory.decodeFile(bgFile.getAbsolutePath());
                loadedCustomBgVersion = ver;
            } catch (Throwable ignored) {
                cachedCustomBg = null;
            }
        }
        keyLightContainer.setCustomBackground(cachedCustomBg, prefs.getCustomBgDim(), dark);
        return cachedCustomBg != null && !cachedCustomBg.isRecycled();
    }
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
    private final PathInterpolator iosPressInterpolator = new PathInterpolator(0.20f, 0.0f, 0.15f, 1.0f);
    private final PathInterpolator springInterpolator = new PathInterpolator(0.18f, 1.18f, 0.32f, 1.0f);
    private final PathInterpolator smoothInterpolator = new PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f);
    private Runnable deleteRunnable;
    private PopupWindow altPopup;
    private TextView[] altPopupItems;
    private String[] altPopupChars;
    private int altSelectedIndex = -1;
    private int altPopupScreenLeft = 0;
    private PopupWindow keyPreviewPopup;
    private TextView keyPreviewText;
    private Typeface iosFontFa;
    private Typeface iosFontEn;

    @Override
    public void onCreate() {
        super.onCreate();
        activeServiceRef = new java.lang.ref.WeakReference<>(this);
        prefs = new KeyboardPrefs(this);
        WordEngine.warmUp(this, prefs.getLanguage());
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
        clipboardStore = new ClipboardStore(this);
        clipboardManager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboardManager != null) {
            try { clipboardManager.addPrimaryClipChangedListener(primaryClipListener); } catch (Throwable ignored) {}
            syncSystemClipToStore();
        }
        try {
            iosFontFa = Typeface.createFromAsset(getAssets(), "fonts/ios_fa.ttf");
        } catch (Throwable ignored) {}
        try {
            iosFontEn = Typeface.createFromAsset(getAssets(), "fonts/ios_en.ttf");
        } catch (Throwable ignored) {}
        prefs.raw().registerOnSharedPreferenceChangeListener(livePrefListener);
    }

    private final ClipboardManager.OnPrimaryClipChangedListener primaryClipListener = () -> handler.post(() -> {
        syncSystemClipToStore();
        refreshClipboardPill();
        if (isClipboardOpen) renderClipboardPanel();
    });

    private final SharedPreferences.OnSharedPreferenceChangeListener livePrefListener = (sp, key) -> {
        handler.post(() -> {
            if (rootView != null && !suppressLivePrefRebuild) {
                if ("auto".equals(prefs.getThemeMode())) updateAutoThemeForHostApp(getCurrentInputEditorInfo());
                else KeyboardPrefs.setAppDarkOverride(null);
                applyRealLiquidGlassWindow();
                renderAll(false);
                if (isEmojiOpen) renderEmojiPanel();
                if (isSettingsOpen) renderQuickSettingsPanel();
                if (isClipboardOpen) renderClipboardPanel();
                if (isGlassPanelOpen) renderGlassSettingsPanel();
                refreshClipboardPill();
                updateSuggestions();
            }
        });
    };

    @Override
    public void onFinishInputView(boolean finishingInput) {
        dismissAlternatePopup();
        clearPendingUndo();
        WordEngine.flushMemory(this);
        super.onFinishInputView(finishingInput);
    }

    @Override
    public void onDestroy() {
        try { prefs.raw().unregisterOnSharedPreferenceChangeListener(livePrefListener); } catch (Throwable ignored) {}
        if (clipboardManager != null) {
            try { clipboardManager.removePrimaryClipChangedListener(primaryClipListener); } catch (Throwable ignored) {}
        }
        if (cachedCustomBg != null) {
            try { cachedCustomBg.recycle(); } catch (Throwable ignored) {}
            cachedCustomBg = null;
        }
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
        clipboardPanel = rootView.findViewById(R.id.clipboardPanel);
        glassSettingsPanel = rootView.findViewById(R.id.glassSettingsPanel);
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
        btnMode = rootView.findViewById(R.id.btnMode);
        btnEmoji = rootView.findViewById(R.id.btnEmoji);
        btnLang = rootView.findViewById(R.id.btnLang);
        btnSpace = rootView.findViewById(R.id.btnSpace);
        btnZwnj = rootView.findViewById(R.id.btnZwnj);
        btnPeriod = rootView.findViewById(R.id.btnPeriod);
        keyLightContainer = rootView.findViewById(R.id.keyboardTray);
        if (keyLightContainer != null) {
            keyLightContainer.setLightMoveListener((angleDeg, xFrac, yFrac) -> {
                if (prefs == null || !prefs.isLiquidGlassEnabled() || !prefs.isLgDynamicLight() || prefs.isLgFrostedCompare()) return;
                lgLightAngle = angleDeg;
                lgLightX = xFrac;
                lgLightY = yFrac;
                for (int i = 0; i < activeLiquidDrawables.size(); i++) {
                    activeLiquidDrawables.get(i).setLightState(angleDeg, xFrac, yFrac);
                }
                for (int i = 0; i < glassPreviewDrawables.size(); i++) {
                    glassPreviewDrawables.get(i).setLightState(angleDeg, xFrac, yFrac);
                }
            });
        }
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
                    if (prefs.isLiquidGlassEnabled() && !prefs.isIos27WhiteTheme()) {
                        int lgBlur = prefs.isLgFrostedCompare() ? 22 : prefs.getLgBlur();
                        if (lgBlur <= 0) {
                            w.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                            w.setBackgroundBlurRadius(0);
                        } else {
                            int blurRadius = Math.min(96, Math.round(lgBlur * 3.0f));
                            w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                            w.setBackgroundBlurRadius(blurRadius);
                        }
                    } else {
                        int blurPct = prefs.getBlurAmount();
                        String gs = prefs.getGlassStyle();
                        if (blurPct <= 0) {
                            w.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                            w.setBackgroundBlurRadius(0);
                        } else {
                            float mult = "crystal".equals(gs) ? 1.25f : ("smoked".equals(gs) ? 0.85f : 1.0f);
                            int blurRadius = Math.round((6 + (blurPct / 100f) * 68) * mult);
                            w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                            w.setBackgroundBlurRadius(Math.min(95, blurRadius));
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private void animatePressDown(View v, float scale) {
        if (keyLightContainer != null && keyLightContainer.isKeyCurrentlyExploding(v)) return;
        v.animate().cancel();
        v.setAlpha(1f);
        float lift = scale > 1f ? -dp(1.6f) : dp(0.8f);
        v.animate()
            .scaleX(scale)
            .scaleY(scale)
            .translationY(lift)
            .setDuration(72)
            .setInterpolator(iosPressInterpolator)
            .start();
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd, int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        if (lastAutoCorrectedFrom != null
                && (android.os.SystemClock.uptimeMillis() - lastAutoCorrectTime) > 350L) {
            clearPendingUndo();
        }
        if (rootView != null && !isEmojiOpen && !isNumpadMode) {
            updateSuggestions();
        }
    }

    private void animateSpringRelease(View v) {
        if (keyLightContainer != null && keyLightContainer.isKeyCurrentlyExploding(v)) {
            return;
        }
        v.animate().cancel();
        v.setAlpha(1f);
        v.animate()
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setStartDelay(0)
            .setDuration(200)
            .setInterpolator(springInterpolator)
            .start();
    }

    private void attachSpringTap(View v, Runnable onTap) {
        attachSpringTap(v, true, onTap);
    }

    private void triggerTouchGlowOnView(View v, float localX, float localY, boolean down) {
        if (v == null || prefs == null || !prefs.isLiquidGlassEnabled() || !prefs.isLgTouchGlow()) return;
        Drawable bg = v.getBackground();
        if (!(bg instanceof LiquidGlassDrawable)) return;
        final LiquidGlassDrawable lgd = (LiquidGlassDrawable) bg;
        final float fx = v.getWidth() > 0 ? Math.max(0f, Math.min(1f, localX / v.getWidth())) : 0.5f;
        final float fy = v.getHeight() > 0 ? Math.max(0f, Math.min(1f, localY / v.getHeight())) : 0.5f;
        if (down) {
            ValueAnimator va = ValueAnimator.ofFloat(0.05f, 1.0f);
            va.setDuration(320);
            va.setInterpolator(smoothInterpolator);
            va.addUpdateListener(anim -> lgd.setTouchRipple(fx, fy, (Float) anim.getAnimatedValue()));
            va.start();
        } else {
            ValueAnimator va = ValueAnimator.ofFloat(1.0f, 0.0f);
            va.setDuration(260);
            va.setInterpolator(smoothInterpolator);
            va.addUpdateListener(anim -> lgd.setTouchRipple(fx, fy, (Float) anim.getAnimatedValue()));
            va.start();
        }
    }

    private void replayLiquidMaterialize() {
        if (lgAppearAnimator != null) lgAppearAnimator.cancel();
        lgAppearFactor = 0f;
        lgAppearAnimator = ValueAnimator.ofFloat(0f, 1f);
        lgAppearAnimator.setDuration(760);
        lgAppearAnimator.addUpdateListener(anim -> {
            float t = (Float) anim.getAnimatedValue();
            lgAppearFactor = 1f - (1f - t) * (1f - t) * (1f - t);
            for (int i = 0; i < activeLiquidDrawables.size(); i++) {
                activeLiquidDrawables.get(i).setAppearFactor(lgAppearFactor);
            }
            for (int i = 0; i < glassPreviewDrawables.size(); i++) {
                glassPreviewDrawables.get(i).setAppearFactor(lgAppearFactor);
            }
        });
        lgAppearAnimator.start();
    }

    private LiquidGlassDrawable makeLiquidGlassDrawable(boolean dark, float radiusDp, boolean topCornersOnly, boolean thick, boolean registerPreview) {
        float d = getResources().getDisplayMetrics().density;
        LiquidGlassDrawable.Config cfg = LiquidGlassDrawable.Config.fromPrefs(prefs, dark, d, radiusDp, topCornersOnly, thick);
        cfg.lightAngleDeg = lgLightAngle;
        cfg.lightXFrac = lgLightX;
        cfg.lightYFrac = lgLightY;
        cfg.appearFactor = lgAppearFactor;
        LiquidGlassDrawable lgd = new LiquidGlassDrawable(cfg);
        if (registerPreview) {
            glassPreviewDrawables.add(lgd);
        } else {
            activeLiquidDrawables.add(lgd);
        }
        return lgd;
    }

    private void refreshLiquidGlassLive() {
        applyRealLiquidGlassWindow();
        boolean dark = prefs.isEffectiveDark(this);
        if (keyLightContainer != null) {
            keyLightContainer.setCustomBgSaturation(prefs.isLiquidGlassEnabled() ? (prefs.getLgSaturate() / 100f) : 1.0f);
        }
        boolean hasCustomBgPhoto = syncCustomBackground(dark);
        if (!hasCustomBgPhoto && rootView != null && !prefs.isIos27WhiteTheme()) {
            if (prefs.isLiquidGlassEnabled()) {
                LiquidGlassDrawable tray = makeLiquidGlassDrawable(dark, 28f, true, false, false);
                rootView.setBackground(tray);
            } else {
                rootView.setBackground(makeTrayDrawable(dark));
            }
        }
        for (int i = 0; i < glassPreviewDrawables.size(); i++) {
            LiquidGlassDrawable.Config c = glassPreviewDrawables.get(i).getConfig();
            c.opacity = prefs.getLgOpacity() / 100f;
            c.blurPx = prefs.getLgBlur();
            c.refractionPx = prefs.getLgRefraction();
            c.edge = prefs.getLgEdge() / 100f;
            c.saturate = prefs.getLgSaturate() / 100f;
            c.shadow = prefs.getLgShadow() / 100f;
            c.tintColor = LiquidGlassDrawable.Config.parseHexSafe(prefs.getLgTintHex(), Color.WHITE);
            c.dark = dark;
            c.frostedCompare = prefs.isLgFrostedCompare();
            glassPreviewDrawables.get(i).invalidateSelf();
        }
    }

    private void attachSpringTap(View v, boolean triggerLight, Runnable onTap) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.setPressed(true);
                    animatePressDown(view, 0.92f);
                    triggerTouchGlowOnView(view, event.getX(), event.getY(), true);
                    if (triggerLight) triggerLightEffectForView(view);
                    return true;
                case MotionEvent.ACTION_UP:
                    view.setPressed(false);
                    animateSpringRelease(view);
                    triggerTouchGlowOnView(view, event.getX(), event.getY(), false);
                    onTap.run();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    animateSpringRelease(view);
                    triggerTouchGlowOnView(view, event.getX(), event.getY(), false);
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
        keyPreviewText.setTypeface(getActiveTypeface(KeyboardLayouts.isRtlLanguage(prefs.getLanguage())));
        keyPreviewText.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
        keyPreviewText.setBackgroundResource(dark ? R.drawable.bg_popup_glass_dark : R.drawable.bg_popup_glass_light);
        if (keyPreviewPopup.isShowing()) keyPreviewPopup.dismiss();
        int xOff = (anchor.getWidth() - dp(48)) / 2;
        int yOff = -anchor.getHeight() - dp(62);
        try {
            keyPreviewText.animate().cancel();
            keyPreviewText.setAlpha(0f);
            keyPreviewText.setScaleX(0.72f);
            keyPreviewText.setScaleY(0.72f);
            keyPreviewText.setTranslationY(dp(10));
            keyPreviewPopup.showAsDropDown(anchor, xOff, yOff);
            keyPreviewText.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setDuration(115)
                .setInterpolator(springInterpolator)
                .withLayer()
                .start();
        } catch (Throwable ignored) {}
    }

    private void hideKeyPreview() {
        if (keyPreviewPopup != null && keyPreviewPopup.isShowing()) {
            try { keyPreviewPopup.dismiss(); } catch (Throwable ignored) {}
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
        appThemeDarkCache.clear();
        if (rootView != null && "auto".equals(prefs.getThemeMode())) {
            updateAutoThemeForHostApp(getCurrentInputEditorInfo());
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

    private float getLayoutCornerRadiusDp() {
        switch (prefs.getLayoutStyle()) {
            case "gboard": return 9f;
            case "samsung": return 11f;
            case "sony": return 6.5f;
            default: return 8.5f;
        }
    }

    private GradientDrawable makeTrayDrawable(boolean dark) {
        String tm = prefs.getThemeMode();
        if ("ios272".equals(tm) || "ios273".equals(tm)) {
            boolean is273 = "ios273".equals(tm);
            int startC = is273 ? Color.parseColor("#EAECEF") : Color.parseColor("#E6E8ED");
            int endC = is273 ? Color.parseColor("#E3E6EB") : Color.parseColor("#DFE2E8");
            int surfBright = prefs.getSurfaceBrightness();
            if (surfBright != 50) {
                startC = shiftColorBrightness(startC, (surfBright - 50) / 50f);
                endC = shiftColorBrightness(endC, (surfBright - 50) / 50f);
            }
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{startC, endC});
            float r = dp(is273 ? 28 : 26);
            gd.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
            gd.setStroke(Math.max(1, dp(is273 ? 0.9f : 0.75f)), is273 ? Color.parseColor("#C7CAD3") : Color.parseColor("#D1D4DC"));
            return gd;
        }
        String c = prefs.getColorTheme();
        String gs = prefs.getGlassStyle();
        int acc = getAccentColor();
        int startC, endC, strokeC;
        if (dark) {
            strokeC = "neon".equals(gs)
                ? Color.argb(150, Color.red(acc), Color.green(acc), Color.blue(acc))
                : ("crystal".equals(gs) ? Color.parseColor("#48FFFFFF") : Color.parseColor("#26FFFFFF"));
            switch (c) {
                case "ocean":    startC = Color.parseColor("#D40B1B2B"); endC = Color.parseColor("#EB06101B"); break;
                case "purple":   startC = Color.parseColor("#D41A102B"); endC = Color.parseColor("#EB0E081A"); break;
                case "rose":     startC = Color.parseColor("#D426101B"); endC = Color.parseColor("#EB160810"); break;
                case "emerald":  startC = Color.parseColor("#D40B2118"); endC = Color.parseColor("#EB06140E"); break;
                case "amber":    startC = Color.parseColor("#D424190C"); endC = Color.parseColor("#EB140D06"); break;
                case "aurora":   startC = Color.parseColor("#D4141838"); endC = Color.parseColor("#EB09222B"); break;
                case "sunset":   startC = Color.parseColor("#D42B1418"); endC = Color.parseColor("#EB1B0B1E"); break;
                case "mint":     startC = Color.parseColor("#D40A2424"); endC = Color.parseColor("#EB061619"); break;
                case "obsidian": startC = Color.parseColor("#DE0B0B0D"); endC = Color.parseColor("#F5030305"); break;
                default:         startC = Color.parseColor("#82121216"); endC = Color.parseColor("#A40A0A0E"); break;
            }
            if ("crystal".equals(gs)) {
                startC = Color.argb(112, Color.red(startC), Color.green(startC), Color.blue(startC));
                endC = Color.argb(148, Color.red(endC), Color.green(endC), Color.blue(endC));
            } else if ("smoked".equals(gs)) {
                startC = Color.argb(214, Math.max(0, Color.red(startC) - 6), Math.max(0, Color.green(startC) - 6), Math.max(0, Color.blue(startC) - 6));
                endC = Color.argb(236, 4, 4, 7);
            }
        } else {
            strokeC = "neon".equals(gs)
                ? Color.argb(145, Color.red(acc), Color.green(acc), Color.blue(acc))
                : ("crystal".equals(gs) ? Color.parseColor("#F0FFFFFF") : Color.parseColor("#D4FFFFFF"));
            switch (c) {
                case "ocean":    startC = Color.parseColor("#CEE3F4FC"); endC = Color.parseColor("#DFCEEAF8"); break;
                case "purple":   startC = Color.parseColor("#CEF1E8FC"); endC = Color.parseColor("#DFE4D5F8"); break;
                case "rose":     startC = Color.parseColor("#CEFCE8EE"); endC = Color.parseColor("#DFF8D6E0"); break;
                case "emerald":  startC = Color.parseColor("#CEE6F9EE"); endC = Color.parseColor("#DFD2F2DF"); break;
                case "amber":    startC = Color.parseColor("#CEFCF3E3"); endC = Color.parseColor("#DFF8E6CA"); break;
                case "aurora":   startC = Color.parseColor("#CEE6EAFC"); endC = Color.parseColor("#DFD4F2F0"); break;
                case "sunset":   startC = Color.parseColor("#CEFDEBE6"); endC = Color.parseColor("#DFF8D9E6"); break;
                case "mint":     startC = Color.parseColor("#CEE3FBF7"); endC = Color.parseColor("#DFCCF5EE"); break;
                case "obsidian": startC = Color.parseColor("#DCE4E6EB"); endC = Color.parseColor("#EBD4D7DF"); break;
                default:         startC = Color.parseColor("#D4CFD4E4"); endC = Color.parseColor("#E2C6CCDE"); break;
            }
            if ("crystal".equals(gs)) {
                startC = Color.argb(142, Color.red(startC), Color.green(startC), Color.blue(startC));
                endC = Color.argb(168, Color.red(endC), Color.green(endC), Color.blue(endC));
            } else if ("smoked".equals(gs)) {
                startC = Color.argb(232, Math.max(0, Color.red(startC) - 12), Math.max(0, Color.green(startC) - 12), Math.max(0, Color.blue(startC) - 12));
                endC = Color.argb(244, Math.max(0, Color.red(endC) - 14), Math.max(0, Color.green(endC) - 14), Math.max(0, Color.blue(endC) - 14));
            }
        }
        int surfBright = prefs.getSurfaceBrightness();
        if (surfBright != 50) {
            startC = shiftColorBrightness(startC, (surfBright - 50) / 50f);
            endC = shiftColorBrightness(endC, (surfBright - 50) / 50f);
        }
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{startC, endC});
        float r = dp(28);
        gd.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
        gd.setStroke(Math.max(1, dp("neon".equals(gs) ? 1.2f : 0.85f)), strokeC);
        return gd;
    }

    private int shiftColorBrightness(int color, float delta) {
        int a = Color.alpha(color);
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        if (delta > 0f) {
            float f = delta * 0.42f;
            r = Math.min(255, Math.round(r + (255 - r) * f));
            g = Math.min(255, Math.round(g + (255 - g) * f));
            b = Math.min(255, Math.round(b + (255 - b) * f));
        } else if (delta < 0f) {
            float f = 1f + delta * 0.52f;
            r = Math.max(0, Math.round(r * f));
            g = Math.max(0, Math.round(g * f));
            b = Math.max(0, Math.round(b * f));
        }
        return Color.argb(a, r, g, b);
    }

    private Drawable makeKeyGlassDrawable(boolean dark, boolean isSpace, boolean isActionPill) {
        String tm = prefs.getThemeMode();
        if ("ios272".equals(tm) || "ios273".equals(tm)) {
            boolean is273 = "ios273".equals(tm);
            float radius = dp(is273 ? (isSpace ? 14f : 13f) : (isSpace ? 11.5f : 10.5f));
            int fillNorm = Color.parseColor("#FFFFFFFF");
            int fillPress = is273 ? Color.parseColor("#FFE4E7EE") : Color.parseColor("#FFE7E9EF");
            int strokeNorm = is273 ? Color.parseColor("#1D000000") : Color.parseColor("#14000000");
            float strokeW = is273 ? 0.8f : 0.65f;

            GradientDrawable dNorm = new GradientDrawable();
            dNorm.setColor(fillNorm);
            dNorm.setCornerRadius(radius);
            dNorm.setStroke(Math.max(1, dp(strokeW)), strokeNorm);

            GradientDrawable dPress = new GradientDrawable();
            dPress.setColor(fillPress);
            dPress.setCornerRadius(radius);
            dPress.setStroke(Math.max(1, dp(strokeW)), strokeNorm);

            StateListDrawable sld = new StateListDrawable();
            sld.addState(new int[]{android.R.attr.state_pressed}, dPress);
            sld.addState(new int[]{}, dNorm);
            return sld;
        }
        if (prefs.isLiquidGlassEnabled()) {
            float radDp = isSpace ? Math.max(11f, getLayoutCornerRadiusDp() + 2f) : (getLayoutCornerRadiusDp() + 2.5f);
            return makeLiquidGlassDrawable(dark, radDp, false, isActionPill && "thick".equals(prefs.getLgPreset()), false);
        }
        String gs = prefs.getGlassStyle();
        int acc = getAccentColor();
        float radius = dp(isSpace ? Math.max(8.5f, getLayoutCornerRadiusDp()) : getLayoutCornerRadiusDp());

        int fillNorm, fillPress, strokeNorm;
        float strokeW = 0.7f;

        if (dark) {
            if ("crystal".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#1EFFFFFF") : Color.parseColor("#26FFFFFF");
                fillPress = Color.parseColor("#4AFFFFFF");
                strokeNorm = Color.parseColor("#48FFFFFF");
                strokeW = 0.85f;
            } else if ("neon".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#2410131C") : Color.parseColor("#32161A26");
                fillPress = Color.argb(120, Color.red(acc), Color.green(acc), Color.blue(acc));
                strokeNorm = Color.argb(isSpace ? 175 : 130, Color.red(acc), Color.green(acc), Color.blue(acc));
                strokeW = 1.0f;
            } else if ("smoked".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#22FFFFFF") : Color.parseColor("#2CFFFFFF");
                fillPress = Color.parseColor("#4AFFFFFF");
                strokeNorm = Color.parseColor("#1AFFFFFF");
                strokeW = 0.6f;
            } else {
                fillNorm = isActionPill ? Color.parseColor("#2AFFFFFF") : (isSpace ? Color.parseColor("#32FFFFFF") : Color.parseColor("#38FFFFFF"));
                fillPress = Color.parseColor("#58FFFFFF");
                strokeNorm = Color.parseColor("#24FFFFFF");
                strokeW = 0.7f;
            }
        } else {
            if ("crystal".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#96FFFFFF") : Color.parseColor("#B8FFFFFF");
                fillPress = Color.parseColor("#EEFFFFFF");
                strokeNorm = Color.parseColor("#EEFFFFFF");
                strokeW = 0.9f;
            } else if ("neon".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#B8FFFFFF") : Color.parseColor("#D4FFFFFF");
                fillPress = Color.argb(75, Color.red(acc), Color.green(acc), Color.blue(acc));
                strokeNorm = Color.argb(isSpace ? 165 : 115, Color.red(acc), Color.green(acc), Color.blue(acc));
                strokeW = 1.0f;
            } else if ("smoked".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#C8EAECEF") : Color.parseColor("#E2EFF1F5");
                fillPress = Color.parseColor("#FFFFFFFF");
                strokeNorm = Color.parseColor("#20000000");
                strokeW = 0.6f;
            } else {
                fillNorm = isActionPill ? Color.parseColor("#D2FFFFFF") : Color.parseColor("#ECFFFFFF");
                fillPress = Color.parseColor("#FFFFFFFF");
                strokeNorm = Color.parseColor("#1C000000");
                strokeW = 0.65f;
            }
        }

        GradientDrawable dNorm = new GradientDrawable();
        dNorm.setColor(fillNorm);
        dNorm.setCornerRadius(radius);
        dNorm.setStroke(Math.max(1, dp(strokeW)), strokeNorm);

        GradientDrawable dPress = new GradientDrawable();
        dPress.setColor(fillPress);
        dPress.setCornerRadius(radius);
        dPress.setStroke(Math.max(1, dp(strokeW)), strokeNorm);

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, dPress);
        sld.addState(new int[]{}, dNorm);
        return sld;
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
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        updateAutoThemeForHostApp(attribute);
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        isEmojiOpen = false;
        isSettingsOpen = false;
        isClipboardOpen = false;
        isGlassPanelOpen = false;
        isNumpadMode = isNumericInputType(info);
        syncSystemClipToStore();
        isNoSuggestField = isNoSuggestionsOrPasswordField(info);
        clearPendingUndo();
        WordEngine.ensureLanguageLoaded(this, prefs.getLanguage());
        handler.postDelayed(this::flushPendingVoiceText, 120);
        handler.postDelayed(this::checkAutoStartVoice, 220);
        numpadPersianDigits = false;
        updateAutoThemeForHostApp(info);
        applyRealLiquidGlassWindow();
        renderAll(false);
        refreshClipboardPill();
        updateSuggestions();
        if (prefs.isLiquidGlassEnabled() && !prefs.isIos27WhiteTheme()) {
            replayLiquidMaterialize();
        }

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
            if (isGlassPanelOpen) {
                isGlassPanelOpen = false;
                isSettingsOpen = false;
                renderAll(true);
                return;
            }
            isSettingsOpen = !isSettingsOpen;
            if (isSettingsOpen) {
                isEmojiOpen = false;
                isClipboardOpen = false;
                isGlassPanelOpen = false;
                isNumpadMode = false;
                quickSettingsScrollY = 0;
                renderAll(true);
                renderQuickSettingsPanel();
            } else {
                renderAll(true);
            }
        });

        attachSpringTap(btnEmoji, () -> {
            playFeedback(btnEmoji, AudioManager.FX_KEYPRESS_SPACEBAR);
            isNumpadMode = false;
            isSettingsOpen = false;
            isClipboardOpen = false;
            isGlassPanelOpen = false;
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
            isSettingsOpen = false;
            isClipboardOpen = false;
            isGlassPanelOpen = false;
            isNumpadMode = !isNumpadMode;
            renderAll(true);
        });

        final boolean[] modeLongPressed = {false};
        final Runnable modeLongRun = () -> {
            modeLongPressed[0] = true;
            playFeedback(btnMode, AudioManager.FX_KEYPRESS_SPACEBAR);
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
            playFeedback(btnLang, AudioManager.FX_KEYPRESS_SPACEBAR);
            isEmojiOpen = false;
            isNumpadMode = false;
            prefs.setLanguage(prefs.getNextLanguage(prefs.getLanguage()));
            WordEngine.ensureLanguageLoaded(this, prefs.getLanguage());
            currentMode = "alpha";
            isShift = false;
            isCaps = false;
            renderAll(true);
            updateSuggestions();
        });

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
                                clearPendingUndo();
                                ic.deleteSurroundingText(1, 0);
                                ic.commitText(". ", 1);
                            } else {
                                commitSeparatorWithAutoCorrect(ic, " ");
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
            boolean rtl = KeyboardLayouts.isRtlLanguage(prefs.getLanguage());
            String[] punc = rtl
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
                    triggerLightEffectForView(v);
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
                        if (ic != null) commitSeparatorWithAutoCorrect(ic, ".");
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

        attachSpringTap(btnReturn, () -> performReturnAction(btnReturn));

        attachSpringTap(btnClipboardPaste, () -> {
            playFeedback(btnClipboardPaste, AudioManager.FX_KEYPRESS_STANDARD);
            syncSystemClipToStore();
            isClipboardOpen = !isClipboardOpen;
            if (isClipboardOpen) {
                isSettingsOpen = false;
                isGlassPanelOpen = false;
                isEmojiOpen = false;
                isNumpadMode = false;
                clipboardScrollY = 0;
                renderAll(true);
                refreshClipboardPill();
                renderClipboardPanel();
            } else {
                renderAll(true);
                refreshClipboardPill();
            }
        });
    }

    private void handleSwipeWord(String rawPath) {
        if (!prefs.isSwipeEnabled() || !currentMode.equals("alpha")) return;
        String lang = prefs.getLanguage();
        boolean isFa = "fa".equals(lang);
        InputConnection ic = getCurrentInputConnection();
        WordContext wctx = extractWordContext(ic);
        List<String> matches = WordEngine.matchSwipe(this, rawPath, wctx.prev1, lang);
        if (matches.isEmpty()) return;

        String best = matches.get(0);
        if (!KeyboardLayouts.isRtlLanguage(lang) && (isShift || isCaps) && best.length() > 0) {
            best = isCaps ? best.toUpperCase(Locale.US) : (Character.toUpperCase(best.charAt(0)) + best.substring(1));
        }

        if (ic != null) {
            CharSequence before = ic.getTextBeforeCursor(4, 0);
            String bStr = before != null ? before.toString() : "";
            boolean needLeadSpace = !bStr.isEmpty() && !Character.isWhitespace(bStr.charAt(bStr.length() - 1));
            ic.commitText((needLeadSpace ? " " : "") + best + " ", 1);
            if (!isNoSuggestField) {
                WordEngine.learnWord(this, wctx.prev2, wctx.prev1, best, lang);
            }
            clearPendingUndo();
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
            String langTag = KeyboardLayouts.getVoiceLocale(prefs.getLanguage());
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
        } else {
            btnVoice.setBackgroundResource(floatBg);
            btnVoice.setColorFilter(iconTint);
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
            commitSeparatorWithAutoCorrect(ic, String.valueOf((char) 10));
        } else {
            // Learn final word before submitting form/chat message
            WordContext wctx = extractWordContext(ic);
            if (!isNoSuggestField && !wctx.currentWord.isEmpty()) {
                WordEngine.learnWord(this, wctx.prev2, wctx.prev1, wctx.currentWord, prefs.getLanguage());
            }
            clearPendingUndo();
            boolean handled = ic.performEditorAction(action);
            if (!handled) {
                ic.commitText(String.valueOf((char) 10), 1);
            }
        }
        updateSuggestions();
    }

    private void syncSystemClipToStore() {
        if (clipboardStore == null || clipboardManager == null) return;
        try {
            if (clipboardManager.hasPrimaryClip()) {
                ClipData clip = clipboardManager.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0) {
                    CharSequence text = clip.getItemAt(0).coerceToText(this);
                    if (text != null && text.length() > 0) {
                        clipboardStore.addClip(text.toString());
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private GradientDrawable makeIosCircleBadge(int fillColor, boolean active, boolean dark) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        if (active) {
            gd.setColor(fillColor);
            gd.setStroke(Math.max(1, dp(0.8f)), Color.parseColor("#55FFFFFF"));
        } else {
            gd.setColor(dark ? Color.parseColor("#2BFFFFFF") : Color.parseColor("#C8FFFFFF"));
            gd.setStroke(Math.max(1, dp(0.7f)), dark ? Color.parseColor("#26FFFFFF") : Color.parseColor("#24000000"));
        }
        return gd;
    }

    private GradientDrawable makeIosControlCard(boolean dark, boolean highlighted, int accent) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(18));
        if (highlighted) {
            gd.setColor(dark
                    ? Color.argb(62, Color.red(accent), Color.green(accent), Color.blue(accent))
                    : Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent)));
            gd.setStroke(Math.max(1, dp(0.9f)), Color.argb(125, Color.red(accent), Color.green(accent), Color.blue(accent)));
        } else {
            gd.setColor(dark ? Color.parseColor("#26FFFFFF") : Color.parseColor("#CCFFFFFF"));
            gd.setStroke(Math.max(1, dp(0.75f)), dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#20000000"));
        }
        return gd;
    }

    private static final class QuickSettingItem {
        final String id;
        final int iconRes;
        final int badgeColor;
        final boolean active;
        final String title;
        final String subtitle;
        final Runnable action;

        QuickSettingItem(String id, int iconRes, int badgeColor, boolean active, String title, String subtitle, Runnable action) {
            this.id = id;
            this.iconRes = iconRes;
            this.badgeColor = badgeColor;
            this.active = active;
            this.title = title;
            this.subtitle = subtitle;
            this.action = action;
        }
    }

    private void renderQuickSettingsPanel() {
        if (settingsPanel == null) return;
        settingsPanel.setClipChildren(true);
        settingsPanel.setClipToPadding(true);
        settingsPanel.removeAllViews();

        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = KeyboardLayouts.isRtlLanguage(prefs.getLanguage());
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int subColor = dark ? Color.parseColor("#B5B5BD") : Color.parseColor("#636366");
        int iconOffTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int accent = getAccentColor();
        Typeface activeTf = getActiveTypeface(isFa);

        // 1. iPhone Control Center top grabber pill
        View grabber = new View(this);
        GradientDrawable gBg = new GradientDrawable();
        gBg.setCornerRadius(dp(3));
        gBg.setColor(dark ? Color.parseColor("#55FFFFFF") : Color.parseColor("#44000000"));
        grabber.setBackground(gBg);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(38), dp(4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.topMargin = dp(2);
        glp.bottomMargin = dp(6);
        grabber.setLayoutParams(glp);
        settingsPanel.addView(grabber);

        // 2. Clean iOS Sheet Header: Title + All Settings Pill + Circular Close button
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
        hlp.bottomMargin = dp(6);
        header.setLayoutParams(hlp);

        TextView title = new TextView(this);
        title.setText(isFa ? "کنترل سریع" : "Control Center");
        title.setTextColor(textColor);
        title.setTypeface(activeTf, Typeface.BOLD);
        title.setTextSize(14.5f);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        TextView btnFull = new TextView(this);
        btnFull.setText(isFa ? "تنظیمات کامل" : "All Settings");
        btnFull.setTextColor(Color.WHITE);
        btnFull.setTypeface(activeTf, Typeface.BOLD);
        btnFull.setTextSize(11.5f);
        btnFull.setPadding(dp(12), dp(5), dp(12), dp(5));
        btnFull.setBackground(makeAccentDrawable(16f));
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
        btnClose.setTextSize(13.5f);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setBackground(makeIosCircleBadge(accent, false, dark));
        btnClose.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(28)));
        attachSpringTap(btnClose, () -> {
            playFeedback(btnClose, AudioManager.FX_KEYPRESS_STANDARD);
            isSettingsOpen = false;
            renderAll(true);
        });
        header.addView(btnClose);
        settingsPanel.addView(header);

        // 3. Build all Quick Settings Cards (just like Clipboard cards — with Pinning 📌 to keep favorites at the top!)
        String themeMode = prefs.getThemeMode();
        String themeSub = "auto".equals(themeMode) ? (isFa ? "خودکار سیستم" : "System Auto")
                : ("dark".equals(themeMode) ? (isFa ? "تیره" : "Dark")
                : ("light".equals(themeMode) ? (isFa ? "روشن" : "Light") : themeMode.toUpperCase(Locale.US)));
        String gs = prefs.getGlassStyle();
        String gsSub = "crystal".equals(gs) ? (isFa ? "کریستال" : "Crystal")
                : ("neon".equals(gs) ? (isFa ? "نئون" : "Neon")
                : ("smoked".equals(gs) ? (isFa ? "دودی" : "Smoked") : (isFa ? "شیشه مایع" : "Liquid")));
        String ls = prefs.getLayoutStyle();
        String lsSub = "gboard".equals(ls) ? "Gboard" : ("samsung".equals(ls) ? "Samsung" : ("sony".equals(ls) ? "Sony" : "iOS 27"));
        boolean isIosFont = "ios".equals(prefs.getFontMode());
        String fx = prefs.getTouchEffect();
        String fxSub = "none".equals(fx) ? (isFa ? "خاموش" : "Off")
                : ("burst".equals(fx) ? (isFa ? "انفجار کلید" : "Key Burst")
                : ("colorpop".equals(fx) ? (isFa ? "رنگ متغیر" : "Color Pop")
                : ("plasma".equals(fx) ? (isFa ? "پلاسما" : "Plasma")
                : ("glow".equals(fx) ? (isFa ? "هاله نئون" : "Neon Glow")
                : ("sparks".equals(fx) ? (isFa ? "جرقه" : "Sparks")
                : ("aurora".equals(fx) ? (isFa ? "شفق قطبی" : "Aurora")
                : ("prism".equals(fx) ? (isFa ? "منشور نوری" : "Prism")
                : (isFa ? "موج نوری" : "Ripple"))))))));
        boolean underLayer = "under".equals(prefs.getLightEffectLayer());
        int clipCount = clipboardStore != null ? clipboardStore.size() : 0;
        String onLbl = isFa ? "روشن" : "On";
        String offLbl = isFa ? "خاموش" : "Off";

        List<QuickSettingItem> allItems = new ArrayList<>();
        String lgSub = !prefs.isLiquidGlassEnabled()
                ? (isFa ? "خاموش" : "Off")
                : (prefs.isLgFrostedCompare()
                    ? (isFa ? "مقایسه iOS 7 Frosted" : "iOS 7 Frosted")
                    : (isFa ? ("شفافیت " + prefs.getLgOpacity() + "% • شکست " + prefs.getLgRefraction() + "px")
                            : ("Opacity " + prefs.getLgOpacity() + "% • Lens " + prefs.getLgRefraction() + "px")));
        allItems.add(new QuickSettingItem("liquid_glass", R.drawable.ic_qs_glass, Color.parseColor("#38BDF8"), prefs.isLiquidGlassEnabled(),
                isFa ? "تنظیمات Liquid Glass" : "Liquid Glass Studio",
                lgSub,
                () -> {
                    isSettingsOpen = false;
                    isClipboardOpen = false;
                    isGlassPanelOpen = true;
                    glassScrollY = 0;
                    renderAll(true);
                    renderGlassSettingsPanel();
                }));
        allItems.add(new QuickSettingItem("clipboard", R.drawable.ic_clipboard, Color.parseColor("#0A84FF"), clipCount > 0,
                isFa ? "کلیپ‌بورد هوشمند" : "Clipboard",
                isFa ? (clipCount + " از ۱۰ متن ذخیره") : (clipCount + "/10 saved"),
                () -> {
                    syncSystemClipToStore();
                    isSettingsOpen = false;
                    isClipboardOpen = true;
                    renderAll(true);
                    refreshClipboardPill();
                    renderClipboardPanel();
                }));
        allItems.add(new QuickSettingItem("theme", R.drawable.ic_qs_theme, Color.parseColor("#5E5CE6"), true,
                isFa ? "تم کیبورد" : "Keyboard Theme", themeSub,
                () -> {
                    String next = "auto".equals(themeMode) ? "dark" : ("dark".equals(themeMode) ? "light" : "auto");
                    prefs.setThemeMode(next);
                }));
        allItems.add(new QuickSettingItem("glass", R.drawable.ic_qs_glass, Color.parseColor("#32ADE6"), !"frosted".equals(gs),
                isFa ? "سبک شیشه مایع" : "Glass Style", gsSub,
                () -> {
                    String[] styles = {"frosted", "crystal", "neon", "smoked"};
                    int idx = 0;
                    for (int k = 0; k < styles.length; k++) if (styles[k].equals(gs)) idx = k;
                    prefs.setGlassStyle(styles[(idx + 1) % styles.length]);
                }));
        allItems.add(new QuickSettingItem("color", R.drawable.ic_qs_palette, accent, true,
                isFa ? "رنگ تم" : "Theme Color", prefs.getColorTheme(),
                () -> {
                    String[] cols = {"default", "ocean", "purple", "rose", "emerald", "amber", "aurora", "sunset", "mint", "obsidian"};
                    String cur = prefs.getColorTheme();
                    int idx = 0;
                    for (int k = 0; k < cols.length; k++) if (cols[k].equals(cur)) idx = k;
                    prefs.setColorTheme(cols[(idx + 1) % cols.length]);
                }));
        allItems.add(new QuickSettingItem("fx", R.drawable.ic_qs_glass, Color.parseColor("#FF9F0A"), !"none".equals(fx),
                isFa ? "افکت نوری کلیدها" : "Key Light Effect", fxSub,
                () -> {
                    String[] fxs = {"none", "burst", "colorpop", "ripple", "glow", "sparks", "aurora", "plasma", "prism"};
                    int idx = 0;
                    for (int k = 0; k < fxs.length; k++) if (fxs[k].equals(fx)) idx = k;
                    prefs.setTouchEffect(fxs[(idx + 1) % fxs.length]);
                }));
        allItems.add(new QuickSettingItem("layer", R.drawable.ic_qs_theme, Color.parseColor("#AF52DE"), underLayer,
                isFa ? "موقعیت افکت نوری" : "Light Effect Layer",
                underLayer ? (isFa ? "زیر کلیدها" : "Under Keys") : (isFa ? "روی کلیدها" : "Over Keys"),
                () -> prefs.setLightEffectLayer(underLayer ? "over" : "under")));
        allItems.add(new QuickSettingItem("autocorrect", R.drawable.ic_qs_spell, Color.parseColor("#0A84FF"), prefs.isAutocorrectEnabled(),
                isFa ? "اصلاح خودکار غلط املایی" : "Autocorrect", prefs.isAutocorrectEnabled() ? onLbl : offLbl,
                () -> prefs.setAutocorrectEnabled(!prefs.isAutocorrectEnabled())));
        allItems.add(new QuickSettingItem("suggest", R.drawable.ic_qs_suggest, Color.parseColor("#30D158"), prefs.isSuggestionsEnabled(),
                isFa ? "پیشنهاد و پیش‌بینی کلمه" : "Word Suggestions", prefs.isSuggestionsEnabled() ? onLbl : offLbl,
                () -> prefs.setSuggestionsEnabled(!prefs.isSuggestionsEnabled())));
        allItems.add(new QuickSettingItem("swipe", R.drawable.ic_qs_swipe, Color.parseColor("#BF5AF2"), prefs.isSwipeEnabled(),
                isFa ? "تایپ کشیدنی (Swipe)" : "Swipe Typing", prefs.isSwipeEnabled() ? onLbl : offLbl,
                () -> prefs.setSwipeEnabled(!prefs.isSwipeEnabled())));
        allItems.add(new QuickSettingItem("numbers", R.drawable.ic_qs_numbers, Color.parseColor("#30B0C7"), prefs.isNumberRowEnabled(),
                isFa ? "ردیف اعداد بالا" : "Number Row", prefs.isNumberRowEnabled() ? onLbl : offLbl,
                () -> prefs.setNumberRowEnabled(!prefs.isNumberRowEnabled())));
        allItems.add(new QuickSettingItem("sound", R.drawable.ic_qs_sound, Color.parseColor("#FF9F0A"), prefs.isSoundEnabled(),
                isFa ? "صدای کلیدها" : "Key Sound", prefs.isSoundEnabled() ? onLbl : offLbl,
                () -> prefs.setSoundEnabled(!prefs.isSoundEnabled())));
        allItems.add(new QuickSettingItem("haptic", R.drawable.ic_qs_haptic, Color.parseColor("#FF375F"), prefs.isHapticEnabled(),
                isFa ? "لرزش لمسی (Haptic)" : "Haptic Feedback", prefs.isHapticEnabled() ? onLbl : offLbl,
                () -> prefs.setHapticEnabled(!prefs.isHapticEnabled())));
        allItems.add(new QuickSettingItem("layout", R.drawable.ic_qs_layout, Color.parseColor("#32ADE6"), !"ios".equals(ls),
                isFa ? "چیدمان کیبورد" : "Layout Style", lsSub,
                () -> {
                    String[] layouts = {"ios", "gboard", "samsung", "sony"};
                    int idx = 0;
                    for (int k = 0; k < layouts.length; k++) if (layouts[k].equals(ls)) idx = k;
                    prefs.setLayoutStyle(layouts[(idx + 1) % layouts.length]);
                }));
        allItems.add(new QuickSettingItem("font", R.drawable.ic_qs_font, Color.parseColor("#0A84FF"), isIosFont,
                isFa ? "فونت کیبورد" : "Keyboard Font", isIosFont ? (isFa ? "فونت iOS" : "iOS Font") : (isFa ? "فونت سیستم" : "System"),
                () -> prefs.setFontMode(isIosFont ? "system" : "ios")));
        allItems.add(new QuickSettingItem("numpad", R.drawable.ic_numpad, Color.parseColor("#5E5CE6"), isNumpadMode,
                isFa ? "شماره‌گیر عددی" : "Numeric Pad", isFa ? "باز کردن" : "Open",
                () -> {
                    isSettingsOpen = false;
                    isNumpadMode = true;
                    renderAll(true);
                }));

        // Order: pinned cards first (in user's pin order), then unpinned cards
        List<String> pinnedIds = prefs.getPinnedQuickSettings();
        List<QuickSettingItem> ordered = new ArrayList<>(allItems.size());
        for (String pid : pinnedIds) {
            for (QuickSettingItem item : allItems) {
                if (item.id.equals(pid)) {
                    ordered.add(item);
                    break;
                }
            }
        }
        for (QuickSettingItem item : allItems) {
            if (!pinnedIds.contains(item.id)) ordered.add(item);
        }

        FrameLayout scrollHost = new FrameLayout(this);
        scrollHost.setClipChildren(true);
        scrollHost.setClipToPadding(true);
        scrollHost.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        scrollHost.setClipToOutline(true);
        scrollHost.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(true);
        scroll.setClipToPadding(true);
        scroll.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        scroll.setClipToOutline(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setClipChildren(true);
        list.setClipToPadding(true);
        list.setPadding(0, dp(2), 0, dp(6));

        for (final QuickSettingItem item : ordered) {
            final boolean isPinned = pinnedIds.contains(item.id);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            card.setPadding(dp(10), dp(7), dp(8), dp(7));
            card.setBackground(makeIosControlCard(dark, isPinned, accent));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = dp(6);
            card.setLayoutParams(cardLp);

            // Tap-area (icon badge + title/subtitle) triggers the setting action
            LinearLayout tapArea = new LinearLayout(this);
            tapArea.setOrientation(LinearLayout.HORIZONTAL);
            tapArea.setGravity(Gravity.CENTER_VERTICAL);
            tapArea.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            tapArea.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            FrameLayout circle = new FrameLayout(this);
            circle.setBackground(makeIosCircleBadge(item.badgeColor, item.active, dark));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(34), dp(34));
            if (isFa) clp.leftMargin = dp(10); else clp.rightMargin = dp(10);
            circle.setLayoutParams(clp);

            ImageView iv = new ImageView(this);
            iv.setImageResource(item.iconRes);
            iv.setColorFilter(item.active ? Color.WHITE : iconOffTint);
            circle.addView(iv, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            tapArea.addView(circle);

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvT = new TextView(this);
            tvT.setText(item.title);
            tvT.setTextColor(textColor);
            tvT.setTypeface(activeTf, Typeface.BOLD);
            tvT.setTextSize(13f);
            tvT.setSingleLine(true);
            tvT.setEllipsize(android.text.TextUtils.TruncateAt.END);
            texts.addView(tvT);

            TextView tvS = new TextView(this);
            tvS.setText(item.subtitle);
            tvS.setTextColor(item.active ? item.badgeColor : subColor);
            tvS.setTypeface(activeTf, item.active ? Typeface.BOLD : Typeface.NORMAL);
            tvS.setTextSize(11f);
            tvS.setSingleLine(true);
            tvS.setEllipsize(android.text.TextUtils.TruncateAt.END);
            texts.addView(tvS);
            tapArea.addView(texts);

            attachSpringTap(tapArea, false, () -> {
                quickSettingsScrollY = scroll.getScrollY();
                playFeedback(tapArea, AudioManager.FX_KEYPRESS_STANDARD);
                item.action.run();
                if (isSettingsOpen) renderQuickSettingsPanel();
            });
            card.addView(tapArea);

            // Pin / Unpin button 📌 (identical to Clipboard cards!)
            TextView btnPin = new TextView(this);
            btnPin.setText("📌");
            btnPin.setTextSize(13f);
            btnPin.setGravity(Gravity.CENTER);
            btnPin.setAlpha(isPinned ? 1f : 0.42f);
            btnPin.setBackground(makeIosCircleBadge(accent, isPinned, dark));
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(30), dp(30));
            pLp.setMargins(dp(4), 0, dp(2), 0);
            btnPin.setLayoutParams(pLp);
            attachSpringTap(btnPin, false, () -> {
                quickSettingsScrollY = scroll.getScrollY();
                playFeedback(btnPin, AudioManager.FX_KEYPRESS_STANDARD);
                prefs.togglePinnedQuickSetting(item.id);
                renderQuickSettingsPanel();
            });
            card.addView(btnPin);

            list.addView(card);
        }

        scroll.addView(list, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollHost.addView(scroll);
        settingsPanel.addView(scrollHost);
        if (quickSettingsScrollY > 0) {
            final int targetY = quickSettingsScrollY;
            scroll.post(() -> scroll.scrollTo(0, targetY));
        }
    }

    private void renderClipboardPanel() {
        if (clipboardPanel == null) return;
        clipboardPanel.setClipChildren(true);
        clipboardPanel.setClipToPadding(true);
        clipboardPanel.removeAllViews();

        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = KeyboardLayouts.isRtlLanguage(prefs.getLanguage());
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int subColor = dark ? Color.parseColor("#AEAEB2") : Color.parseColor("#636366");
        int accent = getAccentColor();
        Typeface activeTf = getActiveTypeface(isFa);

        // Top iOS grabber pill
        View grabber = new View(this);
        GradientDrawable gBg = new GradientDrawable();
        gBg.setCornerRadius(dp(3));
        gBg.setColor(dark ? Color.parseColor("#55FFFFFF") : Color.parseColor("#44000000"));
        grabber.setBackground(gBg);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(38), dp(4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.topMargin = dp(2);
        glp.bottomMargin = dp(6);
        grabber.setLayoutParams(glp);
        clipboardPanel.addView(grabber);

        List<ClipboardStore.ClipItem> items = clipboardStore != null ? clipboardStore.getItems() : new ArrayList<>();

        // Header: Title (X/10) + Clear Unpinned + Close
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
        hlp.bottomMargin = dp(6);
        header.setLayoutParams(hlp);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(isFa
                ? ("کلیپ‌بورد (" + items.size() + "/۱۰)")
                : ("Clipboard (" + items.size() + "/10)"));
        tvTitle.setTextColor(textColor);
        tvTitle.setTypeface(activeTf, Typeface.BOLD);
        tvTitle.setTextSize(14.5f);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(tvTitle);

        boolean hasUnpinned = false;
        for (ClipboardStore.ClipItem ci : items) {
            if (!ci.pinned) { hasUnpinned = true; break; }
        }
        if (hasUnpinned) {
            TextView btnClear = new TextView(this);
            btnClear.setText(isFa ? "پاک کردن غیرپین‌ها" : "Clear unpinned");
            btnClear.setTextColor(dark ? Color.parseColor("#FF6961") : Color.parseColor("#D70015"));
            btnClear.setTypeface(activeTf, Typeface.BOLD);
            btnClear.setTextSize(11f);
            btnClear.setPadding(dp(10), dp(4), dp(10), dp(4));
            GradientDrawable clrBg = new GradientDrawable();
            clrBg.setCornerRadius(dp(14));
            clrBg.setColor(dark ? Color.parseColor("#26FF453A") : Color.parseColor("#18FF3B30"));
            btnClear.setBackground(clrBg);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.setMargins(dp(6), 0, dp(6), 0);
            btnClear.setLayoutParams(clp);
            attachSpringTap(btnClear, () -> {
                playFeedback(btnClear, AudioManager.FX_KEYPRESS_DELETE);
                if (clipboardStore != null) clipboardStore.clearUnpinned();
                refreshClipboardPill();
                renderClipboardPanel();
            });
            header.addView(btnClear);
        }

        TextView btnClose = new TextView(this);
        btnClose.setText("✕");
        btnClose.setTextColor(textColor);
        btnClose.setTextSize(13.5f);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setBackground(makeIosCircleBadge(accent, false, dark));
        btnClose.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(28)));
        attachSpringTap(btnClose, () -> {
            playFeedback(btnClose, AudioManager.FX_KEYPRESS_STANDARD);
            isClipboardOpen = false;
            renderAll(true);
        });
        header.addView(btnClose);
        clipboardPanel.addView(header);

        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(isFa
                    ? "هنوز متنی کپی نشده است.\nتا ۱۰ متن اخیر اینجا ذخیره می‌شوند و موارد پین‌شده هرگز پاک نمی‌شوند."
                    : "No copied text yet.\nUp to 10 recent items are saved here; pinned items stay permanently.");
            empty.setTextColor(subColor);
            empty.setTypeface(activeTf);
            empty.setTextSize(12.5f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(44), dp(16), dp(20));
            clipboardPanel.addView(empty, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            return;
        }

        FrameLayout scrollHost = new FrameLayout(this);
        scrollHost.setClipChildren(true);
        scrollHost.setClipToPadding(true);
        scrollHost.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        scrollHost.setClipToOutline(true);
        scrollHost.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(true);
        scroll.setClipToPadding(true);
        scroll.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        scroll.setClipToOutline(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setClipChildren(true);
        list.setClipToPadding(true);
        list.setPadding(0, dp(2), 0, dp(6));

        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            final ClipboardStore.ClipItem item = items.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            card.setPadding(dp(10), dp(8), dp(8), dp(8));
            card.setBackground(makeIosControlCard(dark, item.pinned, accent));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = dp(6);
            card.setLayoutParams(cardLp);

            // Text preview (tap to paste!)
            TextView tvBody = new TextView(this);
            tvBody.setText(item.text.replace('\n', ' '));
            tvBody.setTextColor(textColor);
            tvBody.setTypeface(activeTf);
            tvBody.setTextSize(13f);
            tvBody.setMaxLines(2);
            tvBody.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (isFa) bLp.leftMargin = dp(6); else bLp.rightMargin = dp(6);
            tvBody.setLayoutParams(bLp);
            attachSpringTap(tvBody, false, () -> {
                playFeedback(tvBody, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(item.text, 1);
                isClipboardOpen = false;
                renderAll(true);
                updateSuggestions();
            });
            card.addView(tvBody);

            // Pin / Unpin button
            TextView btnPin = new TextView(this);
            btnPin.setText("📌");
            btnPin.setTextSize(13f);
            btnPin.setGravity(Gravity.CENTER);
            btnPin.setAlpha(item.pinned ? 1f : 0.42f);
            btnPin.setBackground(makeIosCircleBadge(accent, item.pinned, dark));
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(30), dp(30));
            pLp.setMargins(dp(3), 0, dp(3), 0);
            btnPin.setLayoutParams(pLp);
            attachSpringTap(btnPin, false, () -> {
                clipboardScrollY = scroll.getScrollY();
                playFeedback(btnPin, AudioManager.FX_KEYPRESS_STANDARD);
                if (clipboardStore != null) clipboardStore.togglePin(idx);
                renderClipboardPanel();
            });
            card.addView(btnPin);

            // Delete single item button
            TextView btnDel = new TextView(this);
            btnDel.setText("✕");
            btnDel.setTextColor(subColor);
            btnDel.setTextSize(12f);
            btnDel.setGravity(Gravity.CENTER);
            btnDel.setBackground(makeIosCircleBadge(accent, false, dark));
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(28), dp(28));
            dLp.setMargins(dp(2), 0, dp(2), 0);
            btnDel.setLayoutParams(dLp);
            attachSpringTap(btnDel, false, () -> {
                clipboardScrollY = scroll.getScrollY();
                playFeedback(btnDel, AudioManager.FX_KEYPRESS_DELETE);
                if (clipboardStore != null) clipboardStore.deleteAt(idx);
                refreshClipboardPill();
                renderClipboardPanel();
            });
            card.addView(btnDel);

            list.addView(card);
        }

        scroll.addView(list, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollHost.addView(scroll);
        clipboardPanel.addView(scrollHost);
        if (clipboardScrollY > 0) {
            final int targetY = clipboardScrollY;
            scroll.post(() -> scroll.scrollTo(0, targetY));
        }
    }

    private interface IntConsumer { void accept(int v); }

    private void addGlassSliderRow(LinearLayout parent, boolean dark, boolean isFa, Typeface tf,
                                   int textColor, int subColor, int accent,
                                   String label, int min, int max, int current, String unit,
                                   IntConsumer onChange) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(7), dp(10), dp(7));
        box.setBackground(makeIosControlCard(dark, false, accent));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = dp(6);
        box.setLayoutParams(blp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        TextView tvLbl = new TextView(this);
        tvLbl.setText(label);
        tvLbl.setTextColor(textColor);
        tvLbl.setTypeface(tf, Typeface.BOLD);
        tvLbl.setTextSize(12.2f);
        tvLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(tvLbl);

        final TextView tvVal = new TextView(this);
        tvVal.setText(current + unit);
        tvVal.setTextColor(accent);
        tvVal.setTypeface(tf, Typeface.BOLD);
        tvVal.setTextSize(12f);
        top.addView(tvVal);
        box.addView(top);

        android.widget.SeekBar sb = new android.widget.SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, current - min)));
        sb.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        android.content.res.ColorStateList csl = android.content.res.ColorStateList.valueOf(accent);
        sb.setProgressTintList(csl);
        sb.setThumbTintList(csl);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(4);
        sb.setLayoutParams(slp);
        sb.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar s, int progress, boolean fromUser) {
                int val = min + progress;
                tvVal.setText(val + unit);
                if (fromUser) {
                    suppressLivePrefRebuild = true;
                    onChange.accept(val);
                    refreshLiquidGlassLive();
                    suppressLivePrefRebuild = false;
                }
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) { suppressLivePrefRebuild = true; }
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) { suppressLivePrefRebuild = false; }
        });
        box.addView(sb);
        parent.addView(box);
    }

    private void renderGlassSettingsPanel() {
        if (glassSettingsPanel == null) return;
        glassSettingsPanel.setClipChildren(true);
        glassSettingsPanel.setClipToPadding(true);
        glassSettingsPanel.removeAllViews();
        glassPreviewDrawables.clear();

        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = KeyboardLayouts.isRtlLanguage(prefs.getLanguage());
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int subColor = dark ? Color.parseColor("#B5B5BD") : Color.parseColor("#636366");
        int accent = getAccentColor();
        Typeface activeTf = getActiveTypeface(isFa);

        // 1. Grabber pill
        View grabber = new View(this);
        GradientDrawable gBg = new GradientDrawable();
        gBg.setCornerRadius(dp(3));
        gBg.setColor(dark ? Color.parseColor("#55FFFFFF") : Color.parseColor("#44000000"));
        grabber.setBackground(gBg);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(38), dp(4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.topMargin = dp(2);
        glp.bottomMargin = dp(5);
        grabber.setLayoutParams(glp);
        glassSettingsPanel.addView(grabber);

        // 2. Header: Title + iOS 7 Compare + Replay Materialize + Close
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
        hlp.bottomMargin = dp(6);
        header.setLayoutParams(hlp);

        TextView title = new TextView(this);
        title.setText(isFa ? "تنظیمات Liquid Glass" : "Liquid Glass");
        title.setTextColor(textColor);
        title.setTypeface(activeTf, Typeface.BOLD);
        title.setTextSize(14f);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        boolean frosted = prefs.isLgFrostedCompare();
        TextView btnCmp = new TextView(this);
        btnCmp.setText(frosted ? "iOS 7 ✓" : (isFa ? "مقایسه iOS 7" : "iOS 7"));
        btnCmp.setTextColor(frosted ? Color.WHITE : textColor);
        btnCmp.setTypeface(activeTf, Typeface.BOLD);
        btnCmp.setTextSize(11f);
        btnCmp.setPadding(dp(9), dp(4), dp(9), dp(4));
        btnCmp.setBackground(frosted ? makeAccentDrawable(14f) : makeIosControlCard(dark, false, accent));
        LinearLayout.LayoutParams cmpLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cmpLp.setMargins(dp(4), 0, dp(4), 0);
        btnCmp.setLayoutParams(cmpLp);
        attachSpringTap(btnCmp, false, () -> {
            playFeedback(btnCmp, AudioManager.FX_KEYPRESS_STANDARD);
            prefs.setLgFrostedCompare(!prefs.isLgFrostedCompare());
            refreshLiquidGlassLive();
            renderGlassSettingsPanel();
        });
        header.addView(btnCmp);

        TextView btnReplay = new TextView(this);
        btnReplay.setText("✨");
        btnReplay.setTextSize(13f);
        btnReplay.setGravity(Gravity.CENTER);
        btnReplay.setBackground(makeIosCircleBadge(accent, false, dark));
        LinearLayout.LayoutParams rpLp = new LinearLayout.LayoutParams(dp(28), dp(28));
        rpLp.setMargins(dp(2), 0, dp(4), 0);
        btnReplay.setLayoutParams(rpLp);
        attachSpringTap(btnReplay, false, () -> {
            playFeedback(btnReplay, AudioManager.FX_KEYPRESS_STANDARD);
            replayLiquidMaterialize();
        });
        header.addView(btnReplay);

        TextView btnClose = new TextView(this);
        btnClose.setText("✕");
        btnClose.setTextColor(textColor);
        btnClose.setTextSize(13.5f);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setBackground(makeIosCircleBadge(accent, false, dark));
        btnClose.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(28)));
        attachSpringTap(btnClose, false, () -> {
            playFeedback(btnClose, AudioManager.FX_KEYPRESS_STANDARD);
            isGlassPanelOpen = false;
            renderAll(true);
        });
        header.addView(btnClose);
        glassSettingsPanel.addView(header);

        // 3. Live Optical Preview Keys Strip (tap to test touch glow & conic rim live!)
        LinearLayout previewRow = new LinearLayout(this);
        previewRow.setOrientation(LinearLayout.HORIZONTAL);
        previewRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36));
        prLp.bottomMargin = dp(6);
        previewRow.setLayoutParams(prLp);
        String[] sampleKeys = isFa ? new String[]{"آ", "ب", "پ", "فاصله"} : new String[]{"Q", "W", "E", "space"};
        float[] sampleWeights = {1f, 1f, 1f, 2.2f};
        for (int i = 0; i < sampleKeys.length; i++) {
            TextView pk = new TextView(this);
            pk.setText(sampleKeys[i]);
            pk.setTextColor(textColor);
            pk.setTypeface(activeTf, Typeface.BOLD);
            pk.setTextSize(i == 3 ? 12.5f : 15f);
            pk.setGravity(Gravity.CENTER);
            pk.setBackground(makeLiquidGlassDrawable(dark, i == 3 ? 13f : 11f, false, "thick".equals(prefs.getLgPreset()), true));
            LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, sampleWeights[i]);
            klp.setMargins(dp(3), 0, dp(3), 0);
            pk.setLayoutParams(klp);
            attachSpringTap(pk, false, () -> playFeedback(pk, AudioManager.FX_KEYPRESS_STANDARD));
            previewRow.addView(pk);
        }
        glassSettingsPanel.addView(previewRow);

        // 4. Strictly Clipped Scroll Container
        FrameLayout scrollHost = new FrameLayout(this);
        scrollHost.setClipChildren(true);
        scrollHost.setClipToPadding(true);
        scrollHost.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        scrollHost.setClipToOutline(true);
        scrollHost.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(true);
        scroll.setClipToPadding(true);
        scroll.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        scroll.setClipToOutline(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setClipChildren(true);
        list.setClipToPadding(true);
        list.setPadding(0, dp(2), 0, dp(8));

        // 4a. Feature Toggles Row (Liquid Glass On/Off, Touch Glow, Dynamic Light)
        LinearLayout togglesRow = new LinearLayout(this);
        togglesRow.setOrientation(LinearLayout.HORIZONTAL);
        togglesRow.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
        trLp.bottomMargin = dp(6);
        togglesRow.setLayoutParams(trLp);

        String[] tLbls = isFa
                ? new String[]{"موتور گلس", "درخشش لمس", "نور پویا"}
                : new String[]{"Liquid Glass", "Touch Glow", "Dynamic Light"};
        boolean[] tVals = {prefs.isLiquidGlassEnabled(), prefs.isLgTouchGlow(), prefs.isLgDynamicLight()};
        Runnable[] tActs = {
                () -> prefs.setLiquidGlassEnabled(!prefs.isLiquidGlassEnabled()),
                () -> prefs.setLgTouchGlow(!prefs.isLgTouchGlow()),
                () -> prefs.setLgDynamicLight(!prefs.isLgDynamicLight())
        };
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView chip = new TextView(this);
            chip.setText(tLbls[i] + (tVals[i] ? " ✓" : ""));
            chip.setTextColor(tVals[i] ? Color.WHITE : textColor);
            chip.setTypeface(activeTf, Typeface.BOLD);
            chip.setTextSize(11.2f);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(tVals[i] ? makeAccentDrawable(12f) : makeIosControlCard(dark, false, accent));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            clp.setMargins(dp(2), 0, dp(2), 0);
            chip.setLayoutParams(clp);
            attachSpringTap(chip, false, () -> {
                glassScrollY = scroll.getScrollY();
                playFeedback(chip, AudioManager.FX_KEYPRESS_STANDARD);
                tActs[idx].run();
                refreshLiquidGlassLive();
                renderGlassSettingsPanel();
            });
            togglesRow.addView(chip);
        }
        list.addView(togglesRow);

        // 4b. 4 Presets Row (Clear / Balanced / Tinted / Thick)
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prrLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
        prrLp.bottomMargin = dp(6);
        presetRow.setLayoutParams(prrLp);

        String curPreset = prefs.getLgPreset();
        String[] pKeys = {"clear", "balanced", "tinted", "thick"};
        String[] pLabels = {"Clear", "Balanced", "Tinted", "Thick"};
        for (int i = 0; i < pKeys.length; i++) {
            final String pk = pKeys[i];
            boolean sel = pk.equals(curPreset) && !prefs.isLgFrostedCompare();
            TextView chip = new TextView(this);
            chip.setText(pLabels[i]);
            chip.setTextColor(sel ? Color.WHITE : textColor);
            chip.setTypeface(activeTf, Typeface.BOLD);
            chip.setTextSize(11.5f);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(sel ? makeAccentDrawable(12f) : makeIosControlCard(dark, false, accent));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            clp.setMargins(dp(2), 0, dp(2), 0);
            chip.setLayoutParams(clp);
            attachSpringTap(chip, false, () -> {
                glassScrollY = scroll.getScrollY();
                playFeedback(chip, AudioManager.FX_KEYPRESS_STANDARD);
                prefs.applyLgPreset(pk);
                refreshLiquidGlassLive();
                renderGlassSettingsPanel();
            });
            presetRow.addView(chip);
        }
        list.addView(presetRow);

        // 4c. All 6 Live Optical Sliders
        addGlassSliderRow(list, dark, isFa, activeTf, textColor, subColor, accent,
                isFa ? "شفافیت / غلظت (Clear → Tinted)" : "Opacity / Tint",
                0, 90, prefs.getLgOpacity(), "%", v -> prefs.setLgOpacity(v));
        addGlassSliderRow(list, dark, isFa, activeTf, textColor, subColor, accent,
                isFa ? "تاری پس‌زمینه (Blur)" : "Backdrop Blur",
                0, 32, prefs.getLgBlur(), "px", v -> prefs.setLgBlur(v));
        addGlassSliderRow(list, dark, isFa, activeTf, textColor, subColor, accent,
                isFa ? "شکست نور عدسی (Lensing)" : "Lens Refraction",
                0, 70, prefs.getLgRefraction(), "px", v -> prefs.setLgRefraction(v));
        addGlassSliderRow(list, dark, isFa, activeTf, textColor, subColor, accent,
                isFa ? "درخشش لبه یکپارچه (Rim)" : "Conic Rim Glow",
                0, 100, prefs.getLgEdge(), "%", v -> prefs.setLgEdge(v));
        addGlassSliderRow(list, dark, isFa, activeTf, textColor, subColor, accent,
                isFa ? "اشباع رنگ پشت شیشه (Saturate)" : "Color Saturation",
                100, 240, prefs.getLgSaturate(), "%", v -> prefs.setLgSaturate(v));
        addGlassSliderRow(list, dark, isFa, activeTf, textColor, subColor, accent,
                isFa ? "عمق سایه (Shadow)" : "Shadow Depth",
                0, 100, prefs.getLgShadow(), "%", v -> prefs.setLgShadow(v));

        // 4d. Tint Color Swatches + Reset
        LinearLayout tintCard = new LinearLayout(this);
        tintCard.setOrientation(LinearLayout.HORIZONTAL);
        tintCard.setGravity(Gravity.CENTER_VERTICAL);
        tintCard.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        tintCard.setPadding(dp(10), dp(8), dp(10), dp(8));
        tintCard.setBackground(makeIosControlCard(dark, false, accent));
        LinearLayout.LayoutParams tclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tclp.bottomMargin = dp(6);
        tintCard.setLayoutParams(tclp);

        TextView tvTint = new TextView(this);
        tvTint.setText(isFa ? "رنگ ته‌مایه:" : "Tint:");
        tvTint.setTextColor(textColor);
        tvTint.setTypeface(activeTf, Typeface.BOLD);
        tvTint.setTextSize(12f);
        LinearLayout.LayoutParams ttlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ttlp.setMargins(dp(4), 0, dp(6), 0);
        tvTint.setLayoutParams(ttlp);
        tintCard.addView(tvTint);

        String[] swatchHexes = {"#FFFFFF", "#E0F2FE", "#FEF3C7", "#F3E8FF", "#0F172A", "#DCFCE7"};
        String curTint = prefs.getLgTintHex();
        for (final String hex : swatchHexes) {
            boolean sel = hex.equalsIgnoreCase(curTint);
            View dot = new View(this);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(Color.parseColor(hex));
            gd.setStroke(dp(sel ? 2.4f : 1.0f), sel ? accent : (dark ? Color.parseColor("#88FFFFFF") : Color.parseColor("#44000000")));
            dot.setBackground(gd);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(24), dp(24));
            dlp.setMargins(dp(4), 0, dp(4), 0);
            dot.setLayoutParams(dlp);
            attachSpringTap(dot, false, () -> {
                glassScrollY = scroll.getScrollY();
                playFeedback(dot, AudioManager.FX_KEYPRESS_STANDARD);
                prefs.setLgTintHex(hex);
                refreshLiquidGlassLive();
                renderGlassSettingsPanel();
            });
            tintCard.addView(dot);
        }

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        tintCard.addView(spacer);

        TextView btnReset = new TextView(this);
        btnReset.setText(isFa ? "بازنشانی" : "Reset");
        btnReset.setTextColor(accent);
        btnReset.setTypeface(activeTf, Typeface.BOLD);
        btnReset.setTextSize(11.5f);
        btnReset.setPadding(dp(8), dp(4), dp(8), dp(4));
        attachSpringTap(btnReset, false, () -> {
            glassScrollY = scroll.getScrollY();
            playFeedback(btnReset, AudioManager.FX_KEYPRESS_STANDARD);
            prefs.resetGlassSurfaceDefaults();
            refreshLiquidGlassLive();
            renderGlassSettingsPanel();
        });
        tintCard.addView(btnReset);
        list.addView(tintCard);

        scroll.addView(list, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollHost.addView(scroll);
        glassSettingsPanel.addView(scrollHost);
        if (glassScrollY > 0) {
            final int targetY = glassScrollY;
            scroll.post(() -> scroll.scrollTo(0, targetY));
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
            tab.setText(KeyboardLayouts.EMOJI_TAB_ICONS[i]);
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
        float fs = fontScalePref() * ("ios272".equals(prefs.getThemeMode()) ? 1.04f : ("ios273".equals(prefs.getThemeMode()) ? 0.96f : 1.0f));
        int keyHeight = dp(Math.round(52 * sc * Math.max(0.82f, Math.min(1.22f, ks))));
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
                        btn.setTextSize(15f * fs);
                        btn.setText(numpadPersianDigits ? "123" : "۱۲۳");
                        attachSpringTap(btn, () -> {
                            playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                            numpadPersianDigits = !numpadPersianDigits;
                            renderNumpad(false);
                        });
                    } else {
                        boolean isSymbol = key.equals("-") || key.equals("+") || key.equals(".");
                        btn.setBackgroundResource(isSymbol ? floatBg : pillBg);
                        btn.setTextSize((isSymbol ? 21f : 23f) * fs);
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
            numpadContainer.setAlpha(0f);
            numpadContainer.setTranslationY(dp(8));
            numpadContainer.setScaleY(0.97f);
            numpadContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleY(1f)
                .setDuration(220)
                .setInterpolator(smoothInterpolator)
                .withLayer()
                .start();
        }
    }

    private void renderAll(boolean animateTransition) {
        activeLiquidDrawables.clear();
        boolean dark = prefs.isEffectiveDark(this);
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int pillBg = dark ? R.drawable.bg_pill_key_dark : R.drawable.bg_pill_key_light;
        int spaceBg = dark ? R.drawable.bg_space_pill_dark : R.drawable.bg_space_pill_light;
        int floatBg = dark ? R.drawable.bg_floating_key_dark : R.drawable.bg_floating_key_light;

        float sc = sizeScale();
        float kh = keyHeightScale();
        float kw = keyWidthScale();
        float fs = fontScalePref();
        float combinedKeyH = sc * kh;
        int scaledKeyHeight = dp(Math.round(44 * combinedKeyH));
        int numRowHeight = dp(Math.round(35 * combinedKeyH));

        if (keyLightContainer != null) {
            keyLightContainer.setCustomBgSaturation(prefs.isLiquidGlassEnabled() ? (prefs.getLgSaturate() / 100f) : 1.0f);
        }

        boolean hasCustomBgPhoto = syncCustomBackground(dark);
        if (hasCustomBgPhoto) {
            rootView.setBackgroundColor(Color.TRANSPARENT);
        } else if (prefs.isLiquidGlassEnabled() && !prefs.isIos27WhiteTheme()) {
            rootView.setBackground(makeLiquidGlassDrawable(dark, 28f, true, false, false));
        } else {
            rootView.setBackground(makeTrayDrawable(dark));
            int tintPct = prefs.getGlassTint();
            int blurPct = prefs.getBlurAmount();
            float baseAlpha = 0.96f - (blurPct / 100f) * 0.44f;
            float tintShift = (tintPct - 50) / 50f * 0.34f;
            int bgAlpha = Math.round(255 * Math.max(0.18f, Math.min(0.98f, baseAlpha + tintShift)));
            if (rootView.getBackground() != null) {
                int finalAlpha = prefs.isIos27WhiteTheme() ? Math.max(225, Math.min(255, bgAlpha + 60)) : Math.max(46, Math.min(250, bgAlpha));
                rootView.getBackground().mutate().setAlpha(finalAlpha);
            }
        }

        // Top quick settings gear, clipboard & numpad icons (all borderless unless active)
        if (btnQuickSettings != null) {
            boolean qsActive = isSettingsOpen || isGlassPanelOpen;
            if (qsActive) btnQuickSettings.setBackground(makeAccentDrawable(14f));
            else btnQuickSettings.setBackgroundResource(floatBg);
            btnQuickSettings.setColorFilter(qsActive ? Color.WHITE : iconTint);
        }
        refreshClipboardPill();
        if (isNumpadMode) btnQuickNumpad.setBackground(makeAccentDrawable(14f)); else btnQuickNumpad.setBackgroundResource(floatBg);
        btnQuickNumpad.setImageResource(isNumpadMode ? R.drawable.ic_keyboard : R.drawable.ic_numpad);
        btnQuickNumpad.setColorFilter(isNumpadMode ? Color.WHITE : iconTint);



        // Scale bottom bar
        for (int i = 0; i < bottomBar.getChildCount(); i++) {
            View child = bottomBar.getChildAt(i);
            ViewGroup.LayoutParams clp = child.getLayoutParams();
            clp.height = scaledKeyHeight;
            child.setLayoutParams(clp);
        }

        boolean ios27White = prefs.isIos27WhiteTheme();
        boolean bottomBorders = prefs.isBottomRowBordersEnabled() || ios27White;
        if (bottomBorders) {
            btnMode.setBackground(makeKeyGlassDrawable(dark, false, true));
            btnEmoji.setBackground(makeKeyGlassDrawable(dark, false, true));
            btnLang.setBackground(makeKeyGlassDrawable(dark, false, true));
        } else {
            btnMode.setBackgroundResource(floatBg);
            btnEmoji.setBackgroundResource(floatBg);
            btnLang.setBackgroundResource(floatBg);
        }
        btnMode.setTextColor(textColor);
        btnEmoji.setColorFilter(iconTint);
        btnLang.setColorFilter(iconTint);

        for (int i = 0; i < bottomBar.getChildCount(); i++) {
            View child = bottomBar.getChildAt(i);
            if (child.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) child.getLayoutParams();
                int m = bottomBorders ? dp(2) : (child.getId() == R.id.btnSpace ? dp(2) : dp(1));
                blp.leftMargin = m;
                blp.rightMargin = m;
                child.setLayoutParams(blp);
            }
        }

        String curLang = prefs.getLanguage();
        boolean isFa = "fa".equals(curLang);
        boolean isRtl = KeyboardLayouts.isRtlLanguage(curLang);
        Typeface activeTf = getActiveTypeface(isRtl);
        float bottomFontScale = fs;

        btnMode.setTypeface(activeTf);
        btnMode.setTextSize(14.5f * bottomFontScale);
        String layoutStyle = prefs.getLayoutStyle();
        btnSpace.setBackground(makeKeyGlassDrawable(dark, true, false));
        btnSpace.setTextColor(textColor);
        btnSpace.setTypeface(activeTf);
        btnSpace.setTextSize(14f * bottomFontScale);

        btnZwnj.setVisibility((isFa || "ku".equals(curLang)) ? View.VISIBLE : View.GONE);
        btnZwnj.setBackground(makeKeyGlassDrawable(dark, false, true));
        btnZwnj.setColorFilter(iconTint);

        if (bottomBorders) {
            btnPeriod.setBackground(makeKeyGlassDrawable(dark, false, false));
        } else {
            btnPeriod.setBackgroundResource(floatBg);
        }
        btnPeriod.setTextColor(textColor);
        btnPeriod.setTypeface(activeTf);
        btnPeriod.setTextSize(24f * bottomFontScale);

        if (prefs.isColoredReturnEnabled() && !ios27White) {
            btnReturn.setBackground(makeAccentDrawable(getLayoutCornerRadiusDp()));
            tvReturnLabel.setTextColor(Color.WHITE);
            ivReturnIcon.setColorFilter(Color.WHITE);
        } else if (bottomBorders || "samsung".equals(layoutStyle) || "sony".equals(layoutStyle)) {
            btnReturn.setBackground(makeKeyGlassDrawable(dark, false, true));
            tvReturnLabel.setTextColor(textColor);
            ivReturnIcon.setColorFilter(iconTint);
        } else {
            btnReturn.setBackgroundResource(floatBg);
            tvReturnLabel.setTextColor(textColor);
            ivReturnIcon.setColorFilter(iconTint);
        }
        tvReturnLabel.setVisibility(View.GONE);
        updateVoiceButtonUI();

        tvClipboardLabel.setTypeface(activeTf);

        btnMode.setText(currentMode.equals("alpha") ? (isRtl ? KeyboardLayouts.getModeNumLabel(curLang) : "A/a") : KeyboardLayouts.getModeAlphaLabel(curLang));
        btnSpace.setText(KeyboardLayouts.getSpaceLabel(curLang));

        if (isGlassPanelOpen) {
            suggestionStrip.setVisibility(View.VISIBLE);
            suggestionsContainer.setVisibility(View.INVISIBLE);
            btnQuickNumpad.setVisibility(View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.GONE);
            if (settingsPanel != null) settingsPanel.setVisibility(View.GONE);
            if (clipboardPanel != null) clipboardPanel.setVisibility(View.GONE);
            numpadContainer.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            if (glassSettingsPanel != null) {
                glassSettingsPanel.setVisibility(View.VISIBLE);
                if (animateTransition) {
                    glassSettingsPanel.setAlpha(0f);
                    glassSettingsPanel.setTranslationY(dp(10));
                    glassSettingsPanel.setScaleY(0.97f);
                    glassSettingsPanel.animate().alpha(1f).translationY(0f).scaleY(1f).setDuration(220).setInterpolator(smoothInterpolator).withLayer().start();
                }
            }
            return;
        } else if (glassSettingsPanel != null) {
            glassSettingsPanel.setVisibility(View.GONE);
        }

        if (isClipboardOpen) {
            suggestionStrip.setVisibility(View.VISIBLE);
            suggestionsContainer.setVisibility(View.INVISIBLE);
            btnQuickNumpad.setVisibility(View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.GONE);
            if (settingsPanel != null) settingsPanel.setVisibility(View.GONE);
            numpadContainer.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            if (clipboardPanel != null) {
                clipboardPanel.setVisibility(View.VISIBLE);
                if (animateTransition) {
                    clipboardPanel.setAlpha(0f);
                    clipboardPanel.setTranslationY(dp(10));
                    clipboardPanel.setScaleY(0.97f);
                    clipboardPanel.animate().alpha(1f).translationY(0f).scaleY(1f).setDuration(220).setInterpolator(smoothInterpolator).withLayer().start();
                }
            }
            return;
        } else if (clipboardPanel != null) {
            clipboardPanel.setVisibility(View.GONE);
        }

        if (isSettingsOpen) {
            suggestionStrip.setVisibility(View.VISIBLE);
            suggestionsContainer.setVisibility(View.INVISIBLE);
            btnQuickNumpad.setVisibility(View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.GONE);
            if (clipboardPanel != null) clipboardPanel.setVisibility(View.GONE);
            numpadContainer.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            if (settingsPanel != null) {
                settingsPanel.setVisibility(View.VISIBLE);
                if (animateTransition) {
                    settingsPanel.setAlpha(0f);
                    settingsPanel.setTranslationY(dp(10));
                    settingsPanel.setScaleY(0.97f);
                    settingsPanel.animate().alpha(1f).translationY(0f).scaleY(1f).setDuration(220).setInterpolator(smoothInterpolator).withLayer().start();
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
            emojiPanel.setVisibility(View.VISIBLE);
            if (animateTransition) {
                emojiPanel.setAlpha(0f);
                emojiPanel.setTranslationY(dp(10));
                emojiPanel.setScaleY(0.97f);
                emojiPanel.animate().alpha(1f).translationY(0f).scaleY(1f).setDuration(230).setInterpolator(smoothInterpolator).withLayer().start();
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
            emojiPanel.setVisibility(View.GONE);
        }

        rowsContainer.removeAllViews();
        float layoutGapFactor = "sony".equals(layoutStyle) ? 0.55f : ("gboard".equals(layoutStyle) ? 0.80f : 1.0f);
        // Horizontal width slider (kw: 0.70..1.25): higher kw -> wider keys & tighter gaps; lower kw -> narrower keys & more side breathing room
        float rawGapH = 2.6f + (1.0f - kw) * 9.5f;
        int marginH = dp(Math.max(0.4f, rawGapH * layoutGapFactor));
        int sideInset = kw < 1.0f ? dp((1.0f - kw) * 64f) : dp(Math.max(0f, (1.12f - kw) * 14f));
        rowsContainer.setPadding(sideInset, 0, sideInset, 0);
        int marginV = dp(Math.max(1.2f, 3.2f * sc * ("sony".equals(layoutStyle) ? 0.78f : 1.0f)));
        if (swipeOverlay != null) {
            swipeOverlay.setSwipeEnabled(prefs.isSwipeEnabled() && currentMode.equals("alpha"));
            swipeOverlay.setTrailColor(getAccentColor());
        }
        float fontScale = fs;

        // 1. Dedicated Number Row (if enabled and in alpha mode)
        if (prefs.isNumberRowEnabled() && currentMode.equals("alpha")) {
            String[] numRow = (isFa || "ku".equals(curLang) || "ur".equals(curLang)) ? KeyboardLayouts.NUMBER_ROW_FA
                : ("ar".equals(curLang) ? KeyboardLayouts.NUMBER_ROW_AR : KeyboardLayouts.NUMBER_ROW_EN);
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
                if (prefs.isLiquidGlassEnabled() && !prefs.isIos27WhiteTheme()) {
                    btn.setBackground(makeLiquidGlassDrawable(dark, 14f, false, false, false));
                } else {
                    btn.setBackgroundResource(pillBg);
                }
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
                            triggerTouchGlowOnView(v, event.getX(), event.getY(), true);
                            triggerLightEffectForView(v);
                            showKeyPreview(v, digit);
                            return true;
                        case MotionEvent.ACTION_UP:
                            v.setPressed(false);
                            animateSpringRelease(v);
                            triggerTouchGlowOnView(v, event.getX(), event.getY(), false);
                            hideKeyPreview();
                            playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) ic.commitText(digit, 1);
                            return true;
                        case MotionEvent.ACTION_CANCEL:
                            v.setPressed(false);
                            animateSpringRelease(v);
                            triggerTouchGlowOnView(v, event.getX(), event.getY(), false);
                            hideKeyPreview();
                            return true;
                    }
                    return false;
                });
                numLayout.addView(btn);
            }
            rowsContainer.addView(numLayout);
        }

        // 2. Main Letter / Symbol Rows (supports all 30 languages!)
        String[][] rows;
        if (currentMode.equals("num")) {
            rows = isRtl ? ("ar".equals(curLang) ? KeyboardLayouts.AR_NUM : KeyboardLayouts.FA_NUM) : KeyboardLayouts.EN_NUM;
        } else if (currentMode.equals("sym")) {
            rows = isRtl ? KeyboardLayouts.FA_SYM : KeyboardLayouts.EN_SYM;
        } else {
            rows = KeyboardLayouts.getAlphaRowsForLanguage(curLang, layoutStyle, isShift);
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
                if (raw.equals("SHIFT") || raw.equals("BACKSPACE") || raw.equals("SYM") || raw.equals("NUM")) {
                    weight = 1.45f;
                } else if (raw.equals("ZWNJ")) {
                    weight = 1.35f;
                }

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, scaledKeyHeight, weight);
                lp.leftMargin = marginH;
                lp.rightMargin = marginH;

                if (raw.equals("SHIFT")) {
                    // Clean Shift arrow: NO blue border/fill when touched or active; only the arrow color changes & arrow is slightly larger!
                    ImageButton btn = createIconKey(lp, floatBg);
                    if (bottomBorders || !"ios".equals(layoutStyle)) {
                        btn.setBackground(makeKeyGlassDrawable(dark, false, true));
                    }
                    int shiftPad = dp(7);
                    btn.setPadding(shiftPad, shiftPad, shiftPad, shiftPad);
                    btn.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    int resId = isCaps ? R.drawable.ic_capslock : (isShift ? R.drawable.ic_shift_fill : R.drawable.ic_shift);
                    btn.setImageResource(resId);
                    btn.setColorFilter((isShift || isCaps) ? getAccentColor() : iconTint);
                    attachSpringTap(btn, false, () -> {
                        playFeedback(btn, AudioManager.FX_KEYPRESS_SPACEBAR);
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
                    // Borderless floating Backspace SVG icon
                    ImageButton btn = createIconKey(lp, floatBg);
                    if (bottomBorders || !"ios".equals(layoutStyle)) btn.setBackground(makeKeyGlassDrawable(dark, false, true));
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
                        btn.setBackgroundResource(floatBg);
                        btn.setTextSize(13.5f * fontScale);
                        btn.setText(raw.equals("SYM") ? "=\\<" : KeyboardLayouts.getModeNumLabel(curLang));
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
                        final String label = (!isRtl && currentMode.equals("alpha") && (isShift || isCaps))
                            ? ("tr".equals(curLang) ? raw.toUpperCase(new Locale("tr", "TR")) : raw.toUpperCase(Locale.ROOT))
                            : raw;
                        btn.setBackground(makeKeyGlassDrawable(dark, false, false));
                        btn.setTextSize((isRtl ? 17.5f : ("ru".equals(curLang) || "tr".equals(curLang) || "de".equals(curLang) ? 17.8f : 19f)) * fontScale);
                        btn.setText(label);
                        if (currentMode.equals("alpha")) btn.setTag("SWIPE_KEY");

                        final String[] alts = KeyboardLayouts.ALTERNATES.get(raw);
                        final boolean[] longPressed = {false};
                        final String[] pendingSingleAlt = {null};
                        final float[] lastRawX = {0f};
                        final Runnable lpRun = () -> {
                            if (alts != null) {
                                longPressed[0] = true;
                                if (btn.getParent() != null) btn.getParent().requestDisallowInterceptTouchEvent(true);
                                if (swipeOverlay != null) swipeOverlay.setAltPopupActive(true);
                                if (alts.length == 1) {
                                    pendingSingleAlt[0] = alts[0];
                                    playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                                    showKeyPreview(btn, alts[0]);
                                } else {
                                    hideKeyPreview();
                                    showAlternatePopup(btn, alts, lastRawX[0]);
                                }
                            }
                        };

                        final float[] downXY = {0f, 0f};
                        btn.setOnTouchListener((v, event) -> {
                            switch (event.getActionMasked()) {
                                case MotionEvent.ACTION_DOWN:
                                    dismissAlternatePopup();
                                    longPressed[0] = false;
                                    pendingSingleAlt[0] = null;
                                    downXY[0] = event.getX();
                                    downXY[1] = event.getY();
                                    lastRawX[0] = event.getRawX();
                                    v.setPressed(true);
                                    animatePressDown(v, 1.07f);
                                    triggerTouchGlowOnView(v, event.getX(), event.getY(), true);
                                    playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                                    triggerLightEffectForView(v);
                                    showKeyPreview(v, label);
                                    if (alts != null) handler.postDelayed(lpRun, 280);
                                    return true;
                                case MotionEvent.ACTION_MOVE:
                                    lastRawX[0] = event.getRawX();
                                    if (longPressed[0] && altPopup != null && altPopup.isShowing()) {
                                        if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                                        updateAltPopupSelection(event.getRawX());
                                        return true;
                                    }
                                    if (Math.hypot(event.getX() - downXY[0], event.getY() - downXY[1]) > dp(16)) {
                                        handler.removeCallbacks(lpRun);
                                    }
                                    return true;
                                case MotionEvent.ACTION_UP:
                                    handler.removeCallbacks(lpRun);
                                    if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(false);
                                    if (swipeOverlay != null) swipeOverlay.setAltPopupActive(false);
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    triggerTouchGlowOnView(v, event.getX(), event.getY(), false);
                                    hideKeyPreview();
                                    if (pendingSingleAlt[0] != null) {
                                        InputConnection ic = getCurrentInputConnection();
                                        lastSwipeAlts = null;
                                        lastSwipeCommitted = null;
                                        if (ic != null) ic.commitText(pendingSingleAlt[0], 1);
                                        pendingSingleAlt[0] = null;
                                        updateSuggestions();
                                    } else if (longPressed[0] && altPopup != null && altPopup.isShowing()) {
                                        int idx = altSelectedIndex >= 0 ? altSelectedIndex : 0;
                                        if (altPopupChars != null && idx < altPopupChars.length) {
                                            String chosen = altPopupChars[idx];
                                            playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                                            InputConnection ic = getCurrentInputConnection();
                                            if (ic != null) ic.commitText(chosen, 1);
                                        }
                                        dismissAlternatePopup();
                                        updateSuggestions();
                                    } else if (!longPressed[0]) {
                                        InputConnection ic = getCurrentInputConnection();
                                        lastSwipeAlts = null;
                                        lastSwipeCommitted = null;
                                        clearPendingUndo();
                                        if (ic != null) ic.commitText(label, 1);
                                        if (isShift && !isCaps) {
                                            isShift = false;
                                            renderAll(false);
                                        }
                                        updateSuggestions();
                                    }
                                    return true;
                                case MotionEvent.ACTION_CANCEL:
                                    handler.removeCallbacks(lpRun);
                                    if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(false);
                                    if (swipeOverlay != null) swipeOverlay.setAltPopupActive(false);
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    hideKeyPreview();
                                    dismissAlternatePopup();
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
            rowsContainer.setAlpha(0f);
            rowsContainer.setTranslationY(dp(6));
            rowsContainer.setScaleY(0.98f);
            rowsContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleY(1f)
                .setDuration(210)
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
            clearPendingUndo();
            ic.commitText("", 1);
        } else if (lastAutoCorrectedFrom != null && lastAutoCorrectedTo != null && lastAutoCorrectTrailing != null) {
            // Gboard-style one-tap Backspace Undo Autocorrect
            String expected = lastAutoCorrectedTo + lastAutoCorrectTrailing;
            CharSequence before = ic.getTextBeforeCursor(expected.length() + 2, 0);
            if (before != null && before.toString().endsWith(expected)) {
                ic.deleteSurroundingText(expected.length(), 0);
                ic.commitText(lastAutoCorrectedFrom, 1);
                WordEngine.recordAutocorrectUndo(this, lastAutoCorrectedFrom, lastAutoCorrectLang);
                clearPendingUndo();
                updateSuggestions();
                return;
            }
            clearPendingUndo();
            ic.deleteSurroundingText(1, 0);
        } else {
            ic.deleteSurroundingText(1, 0);
        }
        updateSuggestions();
    }

    private void dismissAlternatePopup() {
        try {
            if (altPopup != null && altPopup.isShowing()) {
                altPopup.dismiss();
            }
        } catch (Throwable ignored) {}
        if (swipeOverlay != null) swipeOverlay.setAltPopupActive(false);
        altPopup = null;
        altPopupItems = null;
        altPopupChars = null;
        altSelectedIndex = -1;
    }

    private void highlightAltIndex(int bestIdx, boolean hapticTick) {
        if (altPopupItems == null || bestIdx < 0 || bestIdx >= altPopupItems.length) return;
        if (bestIdx == altSelectedIndex) return;
        altSelectedIndex = bestIdx;
        boolean dark = prefs.isEffectiveDark(this);
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int acc = getAccentColor();
        for (int i = 0; i < altPopupItems.length; i++) {
            TextView item = altPopupItems[i];
            if (i == bestIdx) {
                GradientDrawable sel = new GradientDrawable();
                sel.setColor(acc);
                sel.setCornerRadius(dp(11));
                item.setBackground(sel);
                item.setTextColor(Color.WHITE);
            } else {
                item.setBackground(null);
                item.setTextColor(textColor);
            }
        }
        if (hapticTick && prefs.isHapticEnabled() && rootView != null) {
            rootView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
    }

    private void updateAltPopupSelection(float rawX) {
        if (altPopupItems == null || altPopupItems.length == 0) return;
        int bestIdx = 0;
        float bestDist = Float.MAX_VALUE;
        int[] loc = new int[2];
        for (int i = 0; i < altPopupItems.length; i++) {
            TextView item = altPopupItems[i];
            float cx;
            if (item.getWidth() > 0) {
                item.getLocationOnScreen(loc);
                cx = loc[0] + item.getWidth() * 0.5f;
            } else {
                int w = Math.max(dp(42), item.getMeasuredWidth());
                cx = altPopupScreenLeft + dp(6) + i * w + w * 0.5f;
            }
            float dist = Math.abs(rawX - cx);
            if (dist < bestDist) {
                bestDist = dist;
                bestIdx = i;
            }
        }
        highlightAltIndex(bestIdx, true);
    }

    private void showAlternatePopup(View anchor, String[] alts) { showAlternatePopup(anchor, alts, -1f); }

    private void showAlternatePopup(View anchor, String[] alts, float fingerRawX) {
        dismissAlternatePopup();
        if (anchor == null || anchor.getWindowToken() == null || alts == null || alts.length == 0) return;
        if (swipeOverlay != null) swipeOverlay.setAltPopupActive(true);
        boolean dark = prefs.isEffectiveDark(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setBackgroundResource(dark ? R.drawable.bg_popup_glass_dark : R.drawable.bg_popup_glass_light);
        container.setPadding(dp(6), dp(5), dp(6), dp(5));

        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        altPopupItems = new TextView[alts.length];
        altPopupChars = alts;
        altSelectedIndex = -1;

        for (int i = 0; i < alts.length; i++) {
            final String ch = alts[i];
            TextView tv = new TextView(this);
            tv.setText(ch);
            tv.setTypeface(getActiveTypeface(KeyboardLayouts.isRtlLanguage(prefs.getLanguage())));
            tv.setTextSize(21f);
            tv.setTextColor(textColor);
            tv.setGravity(Gravity.CENTER);
            tv.setMinWidth(dp(42));
            tv.setPadding(dp(12), dp(7), dp(12), dp(7));
            tv.setOnClickListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(ch, 1);
                dismissAlternatePopup();
                updateSuggestions();
            });
            altPopupItems[i] = tv;
            container.addView(tv);
        }

        container.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        );
        int popW = container.getMeasuredWidth();
        int popH = container.getMeasuredHeight();

        altPopup = new PopupWindow(
            container,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            false
        );
        altPopup.setTouchable(true);
        altPopup.setOutsideTouchable(true);
        altPopup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        altPopup.setElevation(22f);

        int[] anchorWin = new int[2];
        int[] anchorScr = new int[2];
        anchor.getLocationInWindow(anchorWin);
        anchor.getLocationOnScreen(anchorScr);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int x = anchorWin[0] + (anchor.getWidth() - popW) / 2;
        x = Math.max(dp(8), Math.min(screenW - popW - dp(8), x));
        int y = Math.max(dp(4), anchorWin[1] - popH - dp(8));
        altPopupScreenLeft = (anchorScr[0] - anchorWin[0]) + x;

        // Immediately pre-select the character right under the user's finger (Gboard style)
        float targetRawX = fingerRawX > 0 ? fingerRawX : (anchorScr[0] + anchor.getWidth() * 0.5f);
        updateAltPopupSelection(targetRawX);

        container.setAlpha(0f);
        container.setScaleX(0.90f);
        container.setScaleY(0.90f);
        try {
            altPopup.showAtLocation(rootView != null ? rootView : anchor, Gravity.NO_GRAVITY, x, y);
            container.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(95).setInterpolator(smoothInterpolator).start();
        } catch (Throwable ignored) {
            dismissAlternatePopup();
        }
    }

    private void refreshClipboardPill() {
        if (btnClipboardPaste == null) return;
        syncSystemClipToStore();
        boolean show = prefs.isTopBarEnabled();
        if (!show) {
            btnClipboardPaste.setVisibility(View.GONE);
            return;
        }
        boolean dark = prefs.isEffectiveDark(this);
        int floatBg = dark ? R.drawable.bg_floating_key_dark : R.drawable.bg_floating_key_light;
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        // Completely borderless like btnQuickSettings; only highlights while clipboard panel is actively open
        if (isClipboardOpen) {
            btnClipboardPaste.setBackground(makeAccentDrawable(14f));
            if (ivClipboardIcon != null) ivClipboardIcon.setColorFilter(Color.WHITE);
        } else {
            btnClipboardPaste.setBackgroundResource(floatBg);
            if (ivClipboardIcon != null) ivClipboardIcon.setColorFilter(iconTint);
        }
        if (tvClipboardLabel != null) tvClipboardLabel.setVisibility(View.GONE);
        btnClipboardPaste.setVisibility(View.VISIBLE);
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
        if (!prefs.isSuggestionsEnabled() || isNoSuggestField || isEmojiOpen || isNumpadMode || isSettingsOpen || isClipboardOpen) {
            if (!prefs.isTopBarEnabled() && suggestionStrip != null) {
                suggestionStrip.setVisibility(View.GONE);
            }
            return;
        }

        boolean dark = prefs.isEffectiveDark(this);
        String lang = prefs.getLanguage();
        boolean isFa = "fa".equals(lang);
        boolean isRtl = KeyboardLayouts.isRtlLanguage(lang);
        Typeface activeTf = getActiveTypeface(isRtl);
        float fs = prefs.getFontSize() / 100f;

        InputConnection ic = getCurrentInputConnection();
        final WordContext wctx = extractWordContext(ic);

        List<String> suggestions;
        boolean showVerbatimEscape = false;
        String autoCorrectionCandidate = null;
        final boolean replacingSwipe = (wctx.currentWord.isEmpty() && lastSwipeAlts != null
                && !lastSwipeAlts.isEmpty() && lastSwipeCommitted != null && wctx.prev1.equals(lastSwipeCommitted));

        if (replacingSwipe) {
            suggestions = new ArrayList<>(lastSwipeAlts);
            RealtimeLanguageEngine.PredictionResult nextRes = WordEngine.predict(this, "", wctx.prev1, wctx.prev2, lang);
            for (String nf : nextRes.suggestions) {
                if (suggestions.size() >= 3) break;
                if (!suggestions.contains(nf)) suggestions.add(nf);
            }
        } else {
            lastSwipeAlts = null;
            lastSwipeCommitted = null;
            RealtimeLanguageEngine.PredictionResult res = WordEngine.predict(
                    this, wctx.currentWord, wctx.prev1, wctx.prev2, lang);
            suggestions = new ArrayList<>(res.suggestions);
            autoCorrectionCandidate = res.autoCorrection;
            showVerbatimEscape = res.showVerbatimEscape && prefs.isAutocorrectEnabled() && !wctx.currentWord.isEmpty();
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

        // Gboard-style 3-slot strip: when autocorrect is armed, place verbatim escape pill ("typed")
        // on the first slot, bold highlighted autocorrect in the center slot, and 2nd alternative on the far slot!
        final List<String> displayLabels = new ArrayList<>(3);
        final List<String> commitWords = new ArrayList<>(3);
        final List<Boolean> isVerbatimSlot = new ArrayList<>(3);
        final List<Boolean> isPrimarySlot = new ArrayList<>(3);

        if (showVerbatimEscape && autoCorrectionCandidate != null) {
            String verbatimLabel = isRtl ? ("«" + wctx.currentWord + "»") : ("\"" + wctx.currentWord + "\"");
            displayLabels.add(verbatimLabel);
            commitWords.add(wctx.currentWord);
            isVerbatimSlot.add(true);
            isPrimarySlot.add(false);

            displayLabels.add(autoCorrectionCandidate);
            commitWords.add(autoCorrectionCandidate);
            isVerbatimSlot.add(false);
            isPrimarySlot.add(true);

            for (String s : suggestions) {
                if (displayLabels.size() >= 3) break;
                if (!s.equals(autoCorrectionCandidate) && !s.equals(wctx.currentWord)) {
                    displayLabels.add(s);
                    commitWords.add(s);
                    isVerbatimSlot.add(false);
                    isPrimarySlot.add(false);
                }
            }
        } else {
            for (int i = 0; i < suggestions.size() && i < 3; i++) {
                String w = suggestions.get(i);
                displayLabels.add(w);
                commitWords.add(w);
                isVerbatimSlot.add(false);
                isPrimarySlot.add(i == 0 && !wctx.currentWord.isEmpty());
            }
        }

        final boolean needLeadingSpace = wctx.hasTextBefore && wctx.endsWithPunct;
        int textColor = dark ? Color.parseColor("#F5F5F7") : Color.parseColor("#1C1C1E");
        int verbatimColor = dark ? Color.parseColor("#C7C7CC") : Color.parseColor("#636366");

        suggestionsContainer.setLayoutDirection(isRtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        for (int i = 0; i < displayLabels.size(); i++) {
            final String label = displayLabels.get(i);
            final String word = commitWords.get(i);
            final boolean isVerbatim = isVerbatimSlot.get(i);
            final boolean isPrimary = isPrimarySlot.get(i);

            TextView pill = new TextView(this);
            pill.setText(label);
            pill.setTextColor(isVerbatim ? verbatimColor : textColor);
            pill.setTypeface(activeTf, isPrimary ? Typeface.BOLD : Typeface.NORMAL);
            pill.setTextSize(Math.max(12f, Math.min(16.5f, 13.8f * fs)));
            pill.setGravity(Gravity.CENTER);
            pill.setSingleLine(true);
            pill.setEllipsize(android.text.TextUtils.TruncateAt.END);
            pill.setPadding(dp(8), 0, dp(8), 0);
            pill.setBackground(makeSuggestionPillDrawable(dark, isPrimary));
            pill.setClickable(true);
            pill.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(30), 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            pill.setLayoutParams(lp);

            attachSpringTap(pill, () -> {
                playFeedback(pill, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection conn = getCurrentInputConnection();
                if (conn != null) {
                    clearPendingUndo();
                    String trail = wctx.hasSpaceAfterWord ? "" : " ";
                    if (replacingSwipe && lastSwipeAlts != null && lastSwipeAlts.contains(word) && lastSwipeCommitted != null) {
                        conn.deleteSurroundingText(lastSwipeCommitted.length() + 1, 0);
                        conn.commitText(word + " ", 1);
                        lastSwipeAlts = null;
                        lastSwipeCommitted = null;
                    } else if (!wctx.currentWord.isEmpty()) {
                        conn.deleteSurroundingText(wctx.beforeWordLen, wctx.afterWordLen);
                        conn.commitText(word + trail, 1);
                        if (isVerbatim) {
                            WordEngine.recordAutocorrectUndo(this, word, lang);
                        }
                    } else if (needLeadingSpace) {
                        conn.commitText(" " + word + trail, 1);
                    } else {
                        conn.commitText(word + trail, 1);
                    }
                    if (!isNoSuggestField) {
                        WordEngine.learnWord(this, wctx.prev2, wctx.prev1, word, lang);
                    }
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
            float vol = Math.max(0f, Math.min(1f, prefs.getSoundVolume() / 100f));
            if (vol > 0.005f) {
                if (iosSoundPool != null && sid != 0) {
                    float rate = 0.985f + (float) (Math.random() * 0.03f);
                    iosSoundPool.play(sid, vol, vol, 1, 0, rate);
                } else {
                    audioManager.playSoundEffect(soundFx, vol * 0.7f);
                }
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

            if ("burst".equals(fx)) {
                // Restore any prior explosion on this exact key so rapid double-taps capture a clean full-alpha snapshot!
                keyLightContainer.restoreKeyBeforeCapture(keyView);
                int kw = keyView.getWidth();
                int kh = keyView.getHeight();
                android.graphics.Bitmap snap = null;
                if (kw > 4 && kh > 4 && kw <= 1080 && kh <= 480) {
                    try {
                        float prevAlpha = keyView.getAlpha();
                        float prevSx = keyView.getScaleX();
                        float prevSy = keyView.getScaleY();
                        keyView.setAlpha(1f);
                        keyView.setScaleX(1f);
                        keyView.setScaleY(1f);
                        snap = android.graphics.Bitmap.createBitmap(kw, kh, android.graphics.Bitmap.Config.ARGB_8888);
                        android.graphics.Canvas snapCanvas = new android.graphics.Canvas(snap);
                        keyView.draw(snapCanvas);
                        keyView.setAlpha(prevAlpha);
                        keyView.setScaleX(prevSx);
                        keyView.setScaleY(prevSy);
                    } catch (Throwable ignored) {
                        if (snap != null && !snap.isRecycled()) snap.recycle();
                        snap = null;
                    }
                }
                // Hides the real keyView (alpha = 0f) while its 16 real bitmap pieces blast apart and reassemble!
                keyLightContainer.triggerKeyLightEffect(left, top, right, bottom, cornerR, getAccentColor(), fx, false, snap, keyView);
            } else {
                keyLightContainer.triggerKeyLightEffect(left, top, right, bottom, cornerR, getAccentColor(), fx, underOnly);
                if (keyView.getAlpha() < 1f) keyView.setAlpha(1f);
            }
        } catch (Throwable ignored) {}
    }

    private float resolveKeyCornerRadius(View v) {
        float fallback = dp(getLayoutCornerRadiusDp());
        try {
            android.graphics.drawable.Drawable bg = v.getBackground();
            if (bg instanceof LiquidGlassDrawable) {
                return ((LiquidGlassDrawable) bg).getConfig().cornerRadiusPx;
            }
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
