package com.ios27.liquidkeyboard;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.Window;
import android.view.animation.PathInterpolator;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {
    private static final int REQ_BACKUP_SETTINGS = 4001;
    private static final int REQ_RESTORE_SETTINGS = 4002;

    private KeyboardPrefs prefs;
    private LinearLayout mainRoot;
    private ScrollView pageHome, subPageScroll;
    private LinearLayout subPageWrapper;
    private LinearLayout pageSetup, pageAppearance, pageLayout, pageTyping, pageFeedback, pageVoice, pageBackup;
    private LinearLayout[] subPages;
    private int currentSubPage = -1;

    private TextView tvAppTitle, btnQuickThemeToggle, btnUiFa, btnUiEn, tvSubPageTitle, tvSubBack;
    private LinearLayout langSwitchPill, searchBarBox, btnSubBack, floatingTestBar;
    private ImageView ivSearchIcon, ivSubBackArrow;
    private EditText etSearchSettings, etTestArea, etPinTest;
    private ImageButton fabKeyboard, btnCloseTestBar;

    // Home grouped cards & rows
    private TextView tvGrpKeyboard, tvGrpLook, tvGrpTools;
    private LinearLayout groupCardKeyboard, groupCardLook, groupCardTools;
    private LinearLayout rowNavSetup, rowNavLayout, rowNavTyping, rowNavAppearance, rowNavFeedback, rowNavVoice, rowNavBackup;
    private TextView tvNavSetup, tvNavLayout, tvNavTyping, tvNavAppearance, tvNavFeedback, tvNavVoice, tvNavBackup;
    private TextView tvValSetup, tvValLayout, tvValTyping, tvValAppearance, tvValFeedback, tvValVoice, tvValBackup;
    private FrameLayout[] iconBgs;
    private ImageView[] rowIcons, rowChevrons;

    // Sub-page cards & preview
    private LinearLayout[] subCards;
    private LinearLayout previewCardOuter, previewMiniKeyboard;
    private LinearLayout segThemeTrack, segLightStyleTrack, segEmojiStyleTrack, segGlassTrack, segLayoutTrack, segFontTrack, segLightLayerTrack;
    private TextView tvMiniBadge, mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace, mkGo;
    private TextView tvSubSecSetup, tvSetupStatusDetail, tvPreviewHeader, tvThemeStyleHeader;
    private TextView tvThemeModeTitle, tvLightStyleTitle, tvEmojiStyleTitle, tvEmojiStylePreview, tvGlassStyleTitle, tvColorPaletteTitle, tvTouchFxTitle, tvLightLayerTitle;
    private TextView tvSecLiquidGlass, tvGlassLabel, tvBgGlassLabel, tvBgBrightLabel, tvKeyGlassLabel, tvKeyBrightLabel, tvLiquidGlassCaption;
    private TextView tvLayoutStyleTitle, tvSecSizing, tvKeyHeightLabel, tvKeyboardWidthLabel, tvKeyWidthLabel, tvSizeLabel, tvLayoutCaption, tvTypingCaption;
    private TextView tvFontTitle, tvFontSizeLabel, tvHapticStrengthLabel, tvVoiceDesc, tvBackupTitle;
    private TextView tvSwNumberRow, tvSwTopBar, tvSwBottomBorders, tvSwAutocorrect, tvSwSuggestions, tvSwSwipe, tvSwPopup, tvSwSound, tvSwHaptic;

    private Button btnEnable, btnSelect, btnMicPermission, btnBackupSettings, btnRestoreSettings, btnResetSize, btnResetGlass;
    private Button btnThemeAuto, btnThemeDark, btnThemeLight, btnLight272, btnLight273, btnEmojiSystem, btnEmojiWin11;
    private Button btnGlassFrosted, btnGlassCrystal, btnGlassNeon, btnGlassSmoked;
    private Button btnLayoutIos, btnLayoutGboard, btnLayoutSamsung, btnLayoutSony;
    private Button btnFontSystem, btnFontIos;
    private Button btnFxNone, btnFxRipple, btnFxGlow, btnFxSparks, btnFxStarburst, btnFxRainbow, btnFxIce, btnFxShatter;
    private Button btnLayerOver, btnLayerUnder;

    private SeekBar seekGlass, seekBgGlass, seekBgBright, seekKeyGlass, seekKeyBright, seekKeyHeight, seekKeyboardWidth, seekKeyWidth, seekSize, seekFontSize, seekHapticStrength;
    private Switch switchNumberRow, switchTopBar, switchBottomBorders, switchAutocorrect, switchSuggestions, switchSwipe, switchPopup, switchSound, switchHaptic;
    private LinearLayout colorSwatchesRow;
    private View[] dividers;
    private volatile android.graphics.Typeface win11EmojiTf;

    private final String[] colorKeys = {"default", "ocean", "purple", "rose", "emerald", "amber", "aurora", "sunset", "mint", "obsidian"};
    private final String[] colorHex = {"#0A84FF", "#00B4D8", "#BF5AF2", "#FF375F", "#30D158", "#FF9F0A", "#5E5CE6", "#FF6B4A", "#2EE6C5", "#3A3A44"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new KeyboardPrefs(this);

        bindViews();
        wireNavigation();
        wireSettingsControls();
        applyUiLanguage();
        updateThemeAndColorUI(prefs.isEffectiveDark(this));
        updateKeyboardStatus();

        new Thread(() -> {
            try {
                final android.graphics.Typeface tf = android.graphics.Typeface.createFromAsset(getAssets(), "fonts/win11_3d_emoji.ttf");
                win11EmojiTf = tf;
                runOnUiThread(this::updateEmojiPreviewTypeface);
            } catch (Throwable ignored) {}
        }).start();
    }

    private void updateEmojiPreviewTypeface() {
        if (tvEmojiStylePreview == null) return;
        boolean useWin11 = "win11_3d".equals(prefs.getEmojiStyle()) && win11EmojiTf != null;
        tvEmojiStylePreview.setTypeface(useWin11 ? win11EmojiTf : android.graphics.Typeface.DEFAULT);
    }

    private void bindViews() {
        mainRoot = findViewById(R.id.mainRoot);
        pageHome = findViewById(R.id.pageHome);
        subPageWrapper = findViewById(R.id.subPageWrapper);
        subPageScroll = findViewById(R.id.subPageScroll);

        pageSetup = findViewById(R.id.pageSetup);
        pageAppearance = findViewById(R.id.pageAppearance);
        pageLayout = findViewById(R.id.pageLayout);
        pageTyping = findViewById(R.id.pageTyping);
        pageFeedback = findViewById(R.id.pageFeedback);
        pageVoice = findViewById(R.id.pageVoice);
        pageBackup = findViewById(R.id.pageBackup);
        subPages = new LinearLayout[]{pageSetup, pageLayout, pageTyping, pageAppearance, pageFeedback, pageVoice, pageBackup};

        tvAppTitle = findViewById(R.id.tvAppTitle);
        btnQuickThemeToggle = findViewById(R.id.btnQuickThemeToggle);
        langSwitchPill = findViewById(R.id.langSwitchPill);
        btnUiFa = findViewById(R.id.btnUiFa);
        btnUiEn = findViewById(R.id.btnUiEn);
        searchBarBox = findViewById(R.id.searchBarBox);
        ivSearchIcon = findViewById(R.id.ivSearchIcon);
        etSearchSettings = findViewById(R.id.etSearchSettings);

        tvSubPageTitle = findViewById(R.id.tvSubPageTitle);
        btnSubBack = findViewById(R.id.btnSubBack);
        ivSubBackArrow = findViewById(R.id.ivSubBackArrow);
        tvSubBack = findViewById(R.id.tvSubBack);

        floatingTestBar = findViewById(R.id.floatingTestBar);
        etTestArea = findViewById(R.id.etTestArea);
        btnCloseTestBar = findViewById(R.id.btnCloseTestBar);
        fabKeyboard = findViewById(R.id.fabKeyboard);

        tvGrpKeyboard = findViewById(R.id.tvGrpKeyboard);
        tvGrpLook = findViewById(R.id.tvGrpLook);
        tvGrpTools = findViewById(R.id.tvGrpTools);
        groupCardKeyboard = findViewById(R.id.groupCardKeyboard);
        groupCardLook = findViewById(R.id.groupCardLook);
        groupCardTools = findViewById(R.id.groupCardTools);

        rowNavSetup = findViewById(R.id.rowNavSetup);
        rowNavLayout = findViewById(R.id.rowNavLayout);
        rowNavTyping = findViewById(R.id.rowNavTyping);
        rowNavAppearance = findViewById(R.id.rowNavAppearance);
        rowNavFeedback = findViewById(R.id.rowNavFeedback);
        rowNavVoice = findViewById(R.id.rowNavVoice);
        rowNavBackup = findViewById(R.id.rowNavBackup);

        tvNavSetup = findViewById(R.id.tvNavSetup);
        tvNavLayout = findViewById(R.id.tvNavLayout);
        tvNavTyping = findViewById(R.id.tvNavTyping);
        tvNavAppearance = findViewById(R.id.tvNavAppearance);
        tvNavFeedback = findViewById(R.id.tvNavFeedback);
        tvNavVoice = findViewById(R.id.tvNavVoice);
        tvNavBackup = findViewById(R.id.tvNavBackup);

        tvValSetup = findViewById(R.id.tvValSetup);
        tvValLayout = findViewById(R.id.tvValLayout);
        tvValTyping = findViewById(R.id.tvValTyping);
        tvValAppearance = findViewById(R.id.tvValAppearance);
        tvValFeedback = findViewById(R.id.tvValFeedback);
        tvValVoice = findViewById(R.id.tvValVoice);
        tvValBackup = findViewById(R.id.tvValBackup);

        iconBgs = new FrameLayout[]{
                findViewById(R.id.iconBgSetup), findViewById(R.id.iconBgLayout), findViewById(R.id.iconBgTyping),
                findViewById(R.id.iconBgAppearance), findViewById(R.id.iconBgFeedback), findViewById(R.id.iconBgVoice), findViewById(R.id.iconBgBackup)
        };
        rowIcons = new ImageView[]{
                findViewById(R.id.ivIconSetup), findViewById(R.id.ivIconLayout), findViewById(R.id.ivIconTyping),
                findViewById(R.id.ivIconAppearance), findViewById(R.id.ivIconFeedback), findViewById(R.id.ivIconVoice), findViewById(R.id.ivIconBackup)
        };
        rowChevrons = new ImageView[]{
                findViewById(R.id.chevNavSetup), findViewById(R.id.chevNavLayout), findViewById(R.id.chevNavTyping),
                findViewById(R.id.chevNavAppearance), findViewById(R.id.chevNavFeedback), findViewById(R.id.chevNavVoice), findViewById(R.id.chevNavBackup)
        };

        subCards = new LinearLayout[]{
                findViewById(R.id.subCardSetup), findViewById(R.id.previewCardOuter), findViewById(R.id.subCardAppearance),
                findViewById(R.id.subCardLiquidGlass), findViewById(R.id.subCardLayout), findViewById(R.id.subCardSizing),
                findViewById(R.id.subCardTyping), findViewById(R.id.subCardFeedback), findViewById(R.id.subCardVoice),
                findViewById(R.id.subCardBackup)
        };
        previewCardOuter = findViewById(R.id.previewCardOuter);
        previewMiniKeyboard = findViewById(R.id.previewMiniKeyboard);
        tvMiniBadge = findViewById(R.id.tvMiniBadge);
        mk1 = findViewById(R.id.mk1); mk2 = findViewById(R.id.mk2); mk3 = findViewById(R.id.mk3); mk4 = findViewById(R.id.mk4);
        mk5 = findViewById(R.id.mk5); mk6 = findViewById(R.id.mk6); mk7 = findViewById(R.id.mk7); mk8 = findViewById(R.id.mk8);
        mk123 = findViewById(R.id.mk123); mkSpace = findViewById(R.id.mkSpace); mkGo = findViewById(R.id.mkGo);

        segThemeTrack = findViewById(R.id.segThemeTrack);
        segLightStyleTrack = findViewById(R.id.segLightStyleTrack);
        segEmojiStyleTrack = findViewById(R.id.segEmojiStyleTrack);
        segGlassTrack = findViewById(R.id.segGlassTrack);
        segLayoutTrack = findViewById(R.id.segLayoutTrack);
        segFontTrack = findViewById(R.id.segFontTrack);
        segLightLayerTrack = findViewById(R.id.segLightLayerTrack);

        tvSubSecSetup = findViewById(R.id.tvSubSecSetup);
        tvSetupStatusDetail = findViewById(R.id.tvSetupStatusDetail);
        tvPreviewHeader = findViewById(R.id.tvPreviewHeader);
        tvThemeStyleHeader = findViewById(R.id.tvThemeStyleHeader);
        tvThemeModeTitle = findViewById(R.id.tvThemeModeTitle);
        tvLightStyleTitle = findViewById(R.id.tvLightStyleTitle);
        tvEmojiStyleTitle = findViewById(R.id.tvEmojiStyleTitle);
        tvEmojiStylePreview = findViewById(R.id.tvEmojiStylePreview);
        tvGlassStyleTitle = findViewById(R.id.tvGlassStyleTitle);
        tvColorPaletteTitle = findViewById(R.id.tvColorPaletteTitle);
        tvTouchFxTitle = findViewById(R.id.tvTouchFxTitle);
        tvLightLayerTitle = findViewById(R.id.tvLightLayerTitle);
        tvSecLiquidGlass = findViewById(R.id.tvSecLiquidGlass);
        tvGlassLabel = findViewById(R.id.tvGlassLabel);
        tvBgGlassLabel = findViewById(R.id.tvBgGlassLabel);
        tvBgBrightLabel = findViewById(R.id.tvBgBrightLabel);
        tvKeyGlassLabel = findViewById(R.id.tvKeyGlassLabel);
        tvKeyBrightLabel = findViewById(R.id.tvKeyBrightLabel);
        tvLiquidGlassCaption = findViewById(R.id.tvLiquidGlassCaption);
        tvLayoutStyleTitle = findViewById(R.id.tvLayoutStyleTitle);
        tvSecSizing = findViewById(R.id.tvSecSizing);
        tvKeyHeightLabel = findViewById(R.id.tvKeyHeightLabel);
        tvKeyboardWidthLabel = findViewById(R.id.tvKeyboardWidthLabel);
        tvKeyWidthLabel = findViewById(R.id.tvKeyWidthLabel);
        tvSizeLabel = findViewById(R.id.tvSizeLabel);
        tvLayoutCaption = findViewById(R.id.tvLayoutCaption);
        tvTypingCaption = findViewById(R.id.tvTypingCaption);
        tvFontTitle = findViewById(R.id.tvFontTitle);
        tvFontSizeLabel = findViewById(R.id.tvFontSizeLabel);
        tvHapticStrengthLabel = findViewById(R.id.tvHapticStrengthLabel);
        tvVoiceDesc = findViewById(R.id.tvVoiceDesc);
        tvBackupTitle = findViewById(R.id.tvBackupTitle);

        tvSwNumberRow = findViewById(R.id.tvSwNumberRow);
        tvSwTopBar = findViewById(R.id.tvSwTopBar);
        tvSwBottomBorders = findViewById(R.id.tvSwBottomBorders);
        tvSwAutocorrect = findViewById(R.id.tvSwAutocorrect);
        tvSwSuggestions = findViewById(R.id.tvSwSuggestions);
        tvSwSwipe = findViewById(R.id.tvSwSwipe);
        tvSwPopup = findViewById(R.id.tvSwPopup);
        tvSwSound = findViewById(R.id.tvSwSound);
        tvSwHaptic = findViewById(R.id.tvSwHaptic);

        btnEnable = findViewById(R.id.btnEnableKeyboard);
        btnSelect = findViewById(R.id.btnSelectKeyboard);
        btnMicPermission = findViewById(R.id.btnMicPermission);
        btnBackupSettings = findViewById(R.id.btnBackupSettings);
        btnRestoreSettings = findViewById(R.id.btnRestoreSettings);
        btnResetSize = findViewById(R.id.btnResetSize);
        btnResetGlass = findViewById(R.id.btnResetGlass);
        btnThemeAuto = findViewById(R.id.btnThemeAuto);
        btnThemeDark = findViewById(R.id.btnThemeDark);
        btnThemeLight = findViewById(R.id.btnThemeLight);
        btnLight272 = findViewById(R.id.btnLight272);
        btnLight273 = findViewById(R.id.btnLight273);
        btnEmojiSystem = findViewById(R.id.btnEmojiSystem);
        btnEmojiWin11 = findViewById(R.id.btnEmojiWin11);
        btnGlassFrosted = findViewById(R.id.btnGlassFrosted);
        btnGlassCrystal = findViewById(R.id.btnGlassCrystal);
        btnGlassNeon = findViewById(R.id.btnGlassNeon);
        btnGlassSmoked = findViewById(R.id.btnGlassSmoked);
        btnLayoutIos = findViewById(R.id.btnLayoutIos);
        btnLayoutGboard = findViewById(R.id.btnLayoutGboard);
        btnLayoutSamsung = findViewById(R.id.btnLayoutSamsung);
        btnLayoutSony = findViewById(R.id.btnLayoutSony);
        btnFontSystem = findViewById(R.id.btnFontSystem);
        btnFontIos = findViewById(R.id.btnFontIos);
        btnFxNone = findViewById(R.id.btnFxNone);
        btnFxRipple = findViewById(R.id.btnFxRipple);
        btnFxGlow = findViewById(R.id.btnFxGlow);
        btnFxSparks = findViewById(R.id.btnFxSparks);
        btnFxStarburst = findViewById(R.id.btnFxStarburst);
        btnFxRainbow = findViewById(R.id.btnFxRainbow);
        btnFxIce = findViewById(R.id.btnFxIce);
        btnFxShatter = findViewById(R.id.btnFxShatter);
        btnLayerOver = findViewById(R.id.btnLayerOver);
        btnLayerUnder = findViewById(R.id.btnLayerUnder);

        seekGlass = findViewById(R.id.seekGlass);
        seekBgGlass = findViewById(R.id.seekBgGlass);
        seekBgBright = findViewById(R.id.seekBgBright);
        seekKeyGlass = findViewById(R.id.seekKeyGlass);
        seekKeyBright = findViewById(R.id.seekKeyBright);
        seekKeyHeight = findViewById(R.id.seekKeyHeight);
        seekKeyboardWidth = findViewById(R.id.seekKeyboardWidth);
        seekKeyWidth = findViewById(R.id.seekKeyWidth);
        seekSize = findViewById(R.id.seekSize);
        seekFontSize = findViewById(R.id.seekFontSize);
        seekHapticStrength = findViewById(R.id.seekHapticStrength);

        switchNumberRow = findViewById(R.id.switchNumberRow);
        switchTopBar = findViewById(R.id.switchTopBar);
        switchBottomBorders = findViewById(R.id.switchBottomBorders);
        switchAutocorrect = findViewById(R.id.switchAutocorrect);
        switchSuggestions = findViewById(R.id.switchSuggestions);
        switchSwipe = findViewById(R.id.switchSwipe);
        switchPopup = findViewById(R.id.switchPopup);
        switchSound = findViewById(R.id.switchSound);
        switchHaptic = findViewById(R.id.switchHaptic);
        etPinTest = findViewById(R.id.etPinTest);
        colorSwatchesRow = findViewById(R.id.colorSwatchesRow);

        dividers = new View[]{
                findViewById(R.id.hDiv1), findViewById(R.id.hDiv2), findViewById(R.id.hDiv3), findViewById(R.id.hDiv4),
                findViewById(R.id.divAp1), findViewById(R.id.divAp2), findViewById(R.id.divAp3), findViewById(R.id.divAp4),
                findViewById(R.id.divLg1), findViewById(R.id.divLg2), findViewById(R.id.divLg3), findViewById(R.id.divLg4),
                findViewById(R.id.divL1), findViewById(R.id.divL2), findViewById(R.id.divL3),
                findViewById(R.id.divSz1), findViewById(R.id.divSz2), findViewById(R.id.divSz3),
                findViewById(R.id.divT1), findViewById(R.id.divT2), findViewById(R.id.divT3),
                findViewById(R.id.divF1), findViewById(R.id.divF2)
        };
    }

    private void wireNavigation() {
        rowNavSetup.setOnClickListener(v -> openSubPage(0));
        rowNavLayout.setOnClickListener(v -> openSubPage(1));
        rowNavTyping.setOnClickListener(v -> openSubPage(2));
        rowNavAppearance.setOnClickListener(v -> openSubPage(3));
        rowNavFeedback.setOnClickListener(v -> openSubPage(4));
        rowNavVoice.setOnClickListener(v -> openSubPage(5));
        rowNavBackup.setOnClickListener(v -> openSubPage(6));

        btnSubBack.setOnClickListener(v -> closeSubPage());

        // Floating circular keyboard preview button (bottom-left FAB)
        fabKeyboard.setOnClickListener(v -> {
            if (floatingTestBar.getVisibility() == View.VISIBLE) {
                hideTestBar();
            } else {
                fabKeyboard.setVisibility(View.GONE);
                floatingTestBar.setVisibility(View.VISIBLE);
                floatingTestBar.setAlpha(0f);
                floatingTestBar.setTranslationY(dp(10));
                floatingTestBar.animate().alpha(1f).translationY(0f).setDuration(180).start();
                etTestArea.requestFocus();
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(etTestArea, InputMethodManager.SHOW_IMPLICIT);
            }
        });
        btnCloseTestBar.setOnClickListener(v -> hideTestBar());

        // Live search filter on Settings Home
        etSearchSettings.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterHomeRows(s == null ? "" : s.toString().trim().toLowerCase());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void hideTestBar() {
        floatingTestBar.setVisibility(View.GONE);
        fabKeyboard.setVisibility(View.VISIBLE);
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etTestArea.getWindowToken(), 0);
    }

    private void filterHomeRows(String q) {
        LinearLayout[] rows = {rowNavSetup, rowNavLayout, rowNavTyping, rowNavAppearance, rowNavFeedback, rowNavVoice, rowNavBackup};
        String[] keywords = {
                "setup enable language فعال زبان راه‌اندازی",
                "layout sizing gboard samsung sony border number bar چیدمان ابعاد جی‌بورد سامسونگ سونی اعداد حاشیه",
                "font typing autocorrect swipe suggest فونت تایپ کشیدنی اصلاح پیشنهاد",
                "appearance theme dark light glass color blur effect ice shatter rainbow neon ظاهر تم شیشه رنگ جلوه نوری یخ شکستن",
                "sound haptic vibration popup pin صدا لرزش آیفون حباب",
                "voice mic speech تایپ صوتی میکروفون گفتار",
                "backup restore json export import پشتیبان بکاپ بازیابی"
        };
        for (int i = 0; i < rows.length; i++) {
            boolean match = q.isEmpty() || keywords[i].contains(q);
            rows[i].setVisibility(match ? View.VISIBLE : View.GONE);
        }
        boolean anyK = rowNavSetup.getVisibility() == View.VISIBLE || rowNavLayout.getVisibility() == View.VISIBLE || rowNavTyping.getVisibility() == View.VISIBLE;
        boolean anyL = rowNavAppearance.getVisibility() == View.VISIBLE || rowNavFeedback.getVisibility() == View.VISIBLE;
        boolean anyT = rowNavVoice.getVisibility() == View.VISIBLE || rowNavBackup.getVisibility() == View.VISIBLE;
        tvGrpKeyboard.setVisibility(anyK ? View.VISIBLE : View.GONE);
        groupCardKeyboard.setVisibility(anyK ? View.VISIBLE : View.GONE);
        tvGrpLook.setVisibility(anyL ? View.VISIBLE : View.GONE);
        groupCardLook.setVisibility(anyL ? View.VISIBLE : View.GONE);
        tvGrpTools.setVisibility(anyT ? View.VISIBLE : View.GONE);
        groupCardTools.setVisibility(anyT ? View.VISIBLE : View.GONE);
    }

    private void openSubPage(int idx) {
        currentSubPage = idx;
        for (int i = 0; i < subPages.length; i++) {
            subPages[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
        }
        updateSubPageTitle();
        subPageScroll.scrollTo(0, 0);

        boolean rtl = !"en".equals(prefs.getUiLanguage());
        float slideFrom = rtl ? -dp(48) : dp(48);
        PathInterpolator iosEase = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
        subPageWrapper.animate().cancel();
        pageHome.animate().cancel();
        subPageWrapper.setVisibility(View.VISIBLE);
        subPageWrapper.setAlpha(0f);
        subPageWrapper.setTranslationX(slideFrom);
        subPageWrapper.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(240)
                .setInterpolator(iosEase)
                .withLayer()
                .start();

        pageHome.animate()
                .alpha(0f)
                .setDuration(150)
                .setInterpolator(iosEase)
                .withLayer()
                .withEndAction(() -> {
                    if (currentSubPage >= 0) pageHome.setVisibility(View.GONE);
                })
                .start();
    }

    private void closeSubPage() {
        if (currentSubPage < 0) return;
        currentSubPage = -1;
        updateHomeValueSummaries();
        boolean rtl = !"en".equals(prefs.getUiLanguage());
        float slideOut = rtl ? -dp(42) : dp(42);
        PathInterpolator iosEase = new PathInterpolator(0.22f, 1f, 0.36f, 1f);

        pageHome.animate().cancel();
        subPageWrapper.animate().cancel();
        pageHome.setVisibility(View.VISIBLE);
        pageHome.setAlpha(0f);
        pageHome.animate()
                .alpha(1f)
                .setDuration(220)
                .setInterpolator(iosEase)
                .withLayer()
                .start();

        subPageWrapper.animate()
                .alpha(0f)
                .translationX(slideOut)
                .setDuration(220)
                .setInterpolator(iosEase)
                .withLayer()
                .withEndAction(() -> {
                    if (currentSubPage < 0) {
                        subPageWrapper.setVisibility(View.GONE);
                        subPageWrapper.setTranslationX(0f);
                    }
                })
                .start();
    }

    @Override
    public void onBackPressed() {
        if (floatingTestBar.getVisibility() == View.VISIBLE) {
            hideTestBar();
            return;
        }
        if (currentSubPage >= 0) {
            closeSubPage();
            return;
        }
        super.onBackPressed();
    }

    private void wireSettingsControls() {
        if (btnQuickThemeToggle != null) {
            btnQuickThemeToggle.setOnClickListener(v -> {
                boolean nowDark = !prefs.isEffectiveDark(this);
                prefs.setThemeMode(nowDark ? "dark" : "light");
                prefs.setDark(nowDark);
                mainRoot.animate().cancel();
                mainRoot.setAlpha(0.84f);
                updateThemeAndColorUI(nowDark);
                mainRoot.animate().alpha(1f).setDuration(200).setInterpolator(new PathInterpolator(0.22f, 1f, 0.36f, 1f)).start();
            });
        }

        btnUiFa.setOnClickListener(v -> {
            if (!"fa".equals(prefs.getUiLanguage())) {
                prefs.setUiLanguage("fa");
                applyUiLanguage();
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
            }
        });
        btnUiEn.setOnClickListener(v -> {
            if (!"en".equals(prefs.getUiLanguage())) {
                prefs.setUiLanguage("en");
                applyUiLanguage();
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
            }
        });

        btnEnable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        btnSelect.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });

        btnMicPermission.setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Mic permission active ✓" : "مجوز میکروفون فعال است ✓", Toast.LENGTH_SHORT).show();
            } else {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1001);
            }
        });

        btnBackupSettings.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                intent.putExtra(Intent.EXTRA_TITLE, "i-keyboard-backup.json");
                startActivityForResult(intent, REQ_BACKUP_SETTINGS);
            } catch (Throwable t) {
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Could not open file picker" : "باز کردن انتخابگر فایل ناموفق بود", Toast.LENGTH_SHORT).show();
            }
        });

        btnRestoreSettings.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain", "*/*"});
                startActivityForResult(intent, REQ_RESTORE_SETTINGS);
            } catch (Throwable t) {
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Could not open file picker" : "باز کردن انتخابگر فایل ناموفق بود", Toast.LENGTH_SHORT).show();
            }
        });

        btnThemeAuto.setOnClickListener(v -> { prefs.setThemeMode("auto"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnThemeDark.setOnClickListener(v -> { prefs.setThemeMode("dark"); prefs.setDark(true); updateThemeAndColorUI(true); });
        btnThemeLight.setOnClickListener(v -> { prefs.setThemeMode("light"); prefs.setDark(false); updateThemeAndColorUI(false); });
        btnLight272.setOnClickListener(v -> {
            prefs.setLightStyle("ios27_2");
            if ("dark".equals(prefs.getThemeMode())) {
                prefs.setThemeMode("light");
                prefs.setDark(false);
            }
            updateThemeAndColorUI(prefs.isEffectiveDark(this));
        });
        btnLight273.setOnClickListener(v -> {
            prefs.setLightStyle("ios27_3");
            if ("dark".equals(prefs.getThemeMode())) {
                prefs.setThemeMode("light");
                prefs.setDark(false);
            }
            updateThemeAndColorUI(prefs.isEffectiveDark(this));
        });
        if (btnEmojiSystem != null) {
            btnEmojiSystem.setOnClickListener(v -> {
                prefs.setEmojiStyle("system");
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
                updateEmojiPreviewTypeface();
            });
        }
        if (btnEmojiWin11 != null) {
            btnEmojiWin11.setOnClickListener(v -> {
                prefs.setEmojiStyle("win11_3d");
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
                updateEmojiPreviewTypeface();
            });
        }

        btnGlassFrosted.setOnClickListener(v -> { prefs.setGlassStyle("frosted"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnGlassCrystal.setOnClickListener(v -> { prefs.setGlassStyle("crystal"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnGlassNeon.setOnClickListener(v -> { prefs.setGlassStyle("neon"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnGlassSmoked.setOnClickListener(v -> { prefs.setGlassStyle("smoked"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        btnLayoutIos.setOnClickListener(v -> { prefs.setLayoutStyle("ios"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayoutGboard.setOnClickListener(v -> { prefs.setLayoutStyle("gboard"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayoutSamsung.setOnClickListener(v -> { prefs.setLayoutStyle("samsung"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayoutSony.setOnClickListener(v -> { prefs.setLayoutStyle("sony"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        btnFontSystem.setOnClickListener(v -> { prefs.setFontMode("system"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFontIos.setOnClickListener(v -> { prefs.setFontMode("ios"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        btnFxNone.setOnClickListener(v -> { prefs.setTouchEffect("none"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxRipple.setOnClickListener(v -> { prefs.setTouchEffect("ripple"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxGlow.setOnClickListener(v -> { prefs.setTouchEffect("glow"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxSparks.setOnClickListener(v -> { prefs.setTouchEffect("sparks"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxStarburst.setOnClickListener(v -> { prefs.setTouchEffect("starburst"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxRainbow.setOnClickListener(v -> { prefs.setTouchEffect("rainbow"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxIce.setOnClickListener(v -> { prefs.setTouchEffect("ice"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxShatter.setOnClickListener(v -> { prefs.setTouchEffect("shatter"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayerOver.setOnClickListener(v -> { prefs.setLightEffectLayer("over"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayerUnder.setOnClickListener(v -> { prefs.setLightEffectLayer("under"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        // Switches + full row tap
        int[] rowIds = {R.id.row_switchNumberRow, R.id.row_switchTopBar, R.id.row_switchBottomBorders,
                R.id.row_switchAutocorrect, R.id.row_switchSuggestions, R.id.row_switchSwipe,
                R.id.row_switchPopup, R.id.row_switchSound, R.id.row_switchHaptic};
        Switch[] rowSws = {switchNumberRow, switchTopBar, switchBottomBorders,
                switchAutocorrect, switchSuggestions, switchSwipe,
                switchPopup, switchSound, switchHaptic};
        for (int i = 0; i < rowIds.length; i++) {
            final Switch sw = rowSws[i];
            View r = findViewById(rowIds[i]);
            if (r != null && sw != null) r.setOnClickListener(v -> sw.toggle());
        }

        switchNumberRow.setChecked(prefs.isNumberRowEnabled());
        switchTopBar.setChecked(prefs.isTopBarEnabled());
        switchBottomBorders.setChecked(prefs.isBottomRowBordersEnabled());
        switchAutocorrect.setChecked(prefs.isAutocorrectEnabled());
        switchSuggestions.setChecked(prefs.isSuggestionsEnabled());
        switchSwipe.setChecked(prefs.isSwipeEnabled());
        switchPopup.setChecked(prefs.isPopupEnabled());
        switchSound.setChecked(prefs.isSoundEnabled());
        switchHaptic.setChecked(prefs.isHapticEnabled());

        switchNumberRow.setOnCheckedChangeListener((b, c) -> prefs.setNumberRowEnabled(c));
        switchTopBar.setOnCheckedChangeListener((b, c) -> prefs.setTopBarEnabled(c));
        switchBottomBorders.setOnCheckedChangeListener((b, c) -> prefs.setBottomRowBordersEnabled(c));
        switchAutocorrect.setOnCheckedChangeListener((b, c) -> prefs.setAutocorrectEnabled(c));
        switchSuggestions.setOnCheckedChangeListener((b, c) -> prefs.setSuggestionsEnabled(c));
        switchSwipe.setOnCheckedChangeListener((b, c) -> prefs.setSwipeEnabled(c));
        switchPopup.setOnCheckedChangeListener((b, c) -> prefs.setPopupEnabled(c));
        switchSound.setOnCheckedChangeListener((b, c) -> prefs.setSoundEnabled(c));
        switchHaptic.setOnCheckedChangeListener((b, c) -> prefs.setHapticEnabled(c));

        // Sliders
        seekGlass.setProgress(prefs.getGlassIntensity());
        if (seekBgGlass != null) seekBgGlass.setProgress(prefs.getBgGlassOpacity());
        if (seekBgBright != null) seekBgBright.setProgress(prefs.getBgBrightness());
        if (seekKeyGlass != null) seekKeyGlass.setProgress(Math.max(0, Math.min(90, prefs.getKeyGlassOpacity() - 10)));
        if (seekKeyBright != null) seekKeyBright.setProgress(prefs.getKeyBrightness());
        seekSize.setMax(55);
        seekSize.setProgress(Math.max(0, Math.min(55, prefs.getKeyboardSize() - 75)));
        seekKeyHeight.setMax(60);
        seekKeyHeight.setProgress(Math.max(0, Math.min(60, prefs.getKeyHeight() - 75)));
        seekKeyboardWidth.setMax(28);
        seekKeyboardWidth.setProgress(Math.max(0, Math.min(28, prefs.getKeyboardWidth() - 72)));
        seekKeyWidth.setMax(55);
        seekKeyWidth.setProgress(Math.max(0, Math.min(55, prefs.getKeyWidth() - 70)));
        seekFontSize.setProgress(Math.max(0, Math.min(65, prefs.getFontSize() - 80)));
        seekHapticStrength.setProgress(Math.max(0, Math.min(90, prefs.getHapticStrength() - 10)));

        seekGlass.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setGlassIntensity(p); updateSliderLabels(); updateMiniPreview(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        if (seekBgGlass != null) {
            seekBgGlass.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setBgGlassOpacity(p); updateSliderLabels(); updateMiniPreview(); }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
        }
        if (seekBgBright != null) {
            seekBgBright.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setBgBrightness(p); updateSliderLabels(); updateMiniPreview(); }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
        }
        if (seekKeyGlass != null) {
            seekKeyGlass.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyGlassOpacity(10 + p); updateSliderLabels(); updateMiniPreview(); }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
        }
        if (seekKeyBright != null) {
            seekKeyBright.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyBrightness(p); updateSliderLabels(); updateMiniPreview(); }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
        }
        if (btnResetGlass != null) {
            btnResetGlass.setOnClickListener(v -> {
                prefs.setGlassIntensity(78);
                prefs.setBgGlassOpacity(52);
                prefs.setBgBrightness(50);
                prefs.setKeyGlassOpacity(58);
                prefs.setKeyBrightness(55);
                seekGlass.setProgress(78);
                if (seekBgGlass != null) seekBgGlass.setProgress(52);
                if (seekBgBright != null) seekBgBright.setProgress(50);
                if (seekKeyGlass != null) seekKeyGlass.setProgress(48);
                if (seekKeyBright != null) seekKeyBright.setProgress(55);
                updateSliderLabels();
                updateMiniPreview();
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Liquid Glass reset to defaults ✓" : "تنظیمات شیشه مایع بازنشانی شد ✓", Toast.LENGTH_SHORT).show();
            });
        }
        seekKeyHeight.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyHeight(75 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekKeyboardWidth.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyboardWidth(72 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekKeyWidth.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyWidth(70 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyboardSize(75 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        if (btnResetSize != null) {
            btnResetSize.setOnClickListener(v -> {
                prefs.setKeyboardSize(100);
                prefs.setKeyHeight(100);
                prefs.setKeyboardWidth(100);
                prefs.setKeyWidth(100);
                seekSize.setProgress(25);
                seekKeyHeight.setProgress(25);
                seekKeyboardWidth.setProgress(28);
                seekKeyWidth.setProgress(30);
                updateSliderLabels();
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Dimensions reset to 100% ✓" : "ابعاد کیبورد به ۱۰۰٪ بازنشانی شد ✓", Toast.LENGTH_SHORT).show();
            });
        }
        seekFontSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setFontSize(80 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekHapticStrength.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
                int strength = 10 + p;
                prefs.setHapticStrength(strength);
                updateSliderLabels();
                if (u && prefs.isHapticEnabled()) previewVibration(strength);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
    }

    private void previewVibration(int strength) {
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                int amp = Math.max(12, Math.min(255, Math.round(strength * 2.55f)));
                long dur = Math.max(8L, Math.round(8L + strength * 0.22f));
                if (Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(VibrationEffect.createOneShot(dur, amp));
                } else {
                    vib.vibrate(dur);
                }
            }
        } catch (Throwable ignored) {}
    }

    private void applyUiLanguage() {
        boolean en = "en".equals(prefs.getUiLanguage());
        mainRoot.setLayoutDirection(en ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
        for (ImageView c : rowChevrons) c.setRotation(en ? 180f : 0f);
        ivSubBackArrow.setRotation(en ? 0f : 180f);

        tvAppTitle.setText(en ? "Settings" : "تنظیمات");
        etSearchSettings.setHint(en ? "Search settings" : "جستجو در تنظیمات...");
        tvSubBack.setText(en ? "Back" : "بازگشت");
        etTestArea.setHint(en ? "Type here to test keyboard live..." : "اینجا بنویسید تا کیبورد را زنده تست کنید...");
        etPinTest.setHint(en ? "Test numeric / PIN keypad..." : "تست کیپد اعداد / رمز (PIN)...");

        tvGrpKeyboard.setText(en ? "KEYBOARD" : "کیبورد");
        tvGrpLook.setText(en ? "LOOK & FEEL" : "ظاهر و حس");
        tvGrpTools.setText(en ? "TOOLS & DATA" : "ابزارها و پشتیبان");

        tvNavSetup.setText(en ? "Setup & Languages" : "راه‌اندازی و زبان‌ها");
        tvNavLayout.setText(en ? "Layout & Sizing" : "چیدمان و ابعاد");
        tvNavTyping.setText(en ? "Font & Smart Typing" : "فونت و تایپ هوشمند");
        tvNavAppearance.setText(en ? "Appearance" : "ظاهر و شیشه مایع");
        tvNavFeedback.setText(en ? "Sound & Haptics" : "صدا و لرزش");
        tvNavVoice.setText(en ? "Voice Typing" : "تایپ صوتی");
        tvNavBackup.setText(en ? "Backup & Restore" : "پشتیبان‌گیری و بازیابی");

        tvSubSecSetup.setText(en ? "KEYBOARD ACTIVATION" : "فعال‌سازی کیبورد");
        btnEnable.setText(en ? "1. Enable" : "۱. فعال‌سازی");
        btnSelect.setText(en ? "2. Select" : "۲. انتخاب کیبورد");

        tvPreviewHeader.setText(en ? "PREVIEW" : "پیش‌نمایش");
        tvThemeStyleHeader.setText(en ? "THEME & STYLE" : "تم و سبک");
        tvThemeModeTitle.setText(en ? "Keyboard Theme" : "تم کیبورد");
        btnThemeAuto.setText(en ? "System Auto" : "خودکار سیستم");
        btnThemeDark.setText(en ? "Dark" : "تیره");
        btnThemeLight.setText(en ? "Light" : "روشن");
        if (tvLightStyleTitle != null) tvLightStyleTitle.setText(en ? "Light Mode Style (iOS 27)" : "سبک حالت روشن (iOS 27)");
        if (tvEmojiStyleTitle != null) tvEmojiStyleTitle.setText(en ? "Emoji Style" : "سبک ایموجی‌ها");
        if (btnEmojiSystem != null) btnEmojiSystem.setText(en ? "System" : "سیستم");
        if (btnEmojiWin11 != null) btnEmojiWin11.setText(en ? "Windows 11 3D" : "۳بعدی ویندوز ۱۱");
        if (tvSecLiquidGlass != null) tvSecLiquidGlass.setText(en ? "LIQUID GLASS & BRIGHTNESS" : "تنظیمات شیشه مایع (Liquid Glass)");
        if (btnResetGlass != null) btnResetGlass.setText(en ? "Reset Liquid Glass Defaults" : "بازنشانی شیشه مایع به پیش‌فرض");
        if (tvLiquidGlassCaption != null) {
            tvLiquidGlassCaption.setText(en
                    ? "Glass opacity, blur, and brightness can be customized independently for keys and background in both Dark and Light modes."
                    : "شدت شیشه‌ای، بلور و روشنایی پس‌زمینه و کلیدها به صورت جداگانه در هر دو حالت تیره و روشن اعمال می‌شوند.");
        }

        tvGlassStyleTitle.setText(en ? "Liquid Glass Style" : "سبک شیشه مایع");
        btnGlassFrosted.setText(en ? "Liquid" : "شیشه مایع");
        btnGlassCrystal.setText(en ? "Crystal" : "کریستال");
        btnGlassNeon.setText(en ? "Neon" : "نئون");
        btnGlassSmoked.setText(en ? "Smoked" : "دودی");

        tvColorPaletteTitle.setText(en ? "Theme Color (10 Colors)" : "رنگ تم (۱۰ رنگ)");
        tvTouchFxTitle.setText(en ? "Key Touch Graphics & Light Effect" : "جلوه نوری و گرافیکی کلیدها");
        btnFxNone.setText(en ? "Off" : "خاموش");
        btnFxRipple.setText(en ? "Ripple" : "موج نوری");
        btnFxGlow.setText(en ? "Neon Glow" : "هاله نئون");
        btnFxSparks.setText(en ? "Sparks" : "جرقه");
        btnFxStarburst.setText(en ? "Starburst" : "ستاره");
        btnFxRainbow.setText(en ? "Rainbow" : "رنگین‌کمان");
        btnFxIce.setText(en ? "Ice Frost" : "یخ‌زدگی");
        btnFxShatter.setText(en ? "Glass Shatter" : "شکستن شیشه");
        tvLightLayerTitle.setText(en ? "Light Halo Position" : "موقعیت هاله نوری");
        btnLayerOver.setText(en ? "On Keys (Default)" : "روی کلیدها (فعلی)");
        btnLayerUnder.setText(en ? "Under Keys & Letters" : "زیر حروف و کلیدها");

        tvLayoutStyleTitle.setText(en ? "Keyboard Layout Style" : "سبک چیدمان کیبورد");
        if (tvSecSizing != null) tvSecSizing.setText(en ? "KEYBOARD SIZE & DIMENSIONS" : "اندازه و ابعاد کیبورد");
        btnLayoutIos.setText("iOS 27");
        btnLayoutGboard.setText(en ? "Gboard" : "جی‌بورد");
        btnLayoutSamsung.setText(en ? "Samsung" : "سامسونگ");
        btnLayoutSony.setText(en ? "Sony" : "سونی");

        tvSwNumberRow.setText(en ? "Number row on top" : "ردیف اعداد در بالای کیبورد");
        tvSwTopBar.setText(en ? "Top toolbar (Settings, Mic, Paste)" : "نوار ابزار بالا (تنظیمات، میکروفون، پیست)");
        tvSwBottomBorders.setText(en ? "Glass borders on bottom row keys" : "حاشیه شیشه‌ای برای کلیدهای ردیف پایین");
        if (btnResetSize != null) btnResetSize.setText(en ? "Reset Dimensions to Default" : "بازنشانی ابعاد به حالت پیش‌فرض");
        if (tvLayoutCaption != null) {
            tvLayoutCaption.setText(en
                    ? "Adjusting Overall Size, Height, and Width scales key fonts, row spacing, and the top bar together."
                    : "تغییر اندازه کلی، طول و عرض کیبورد به صورت همزمان فونت کلیدها، فاصله سطرها و کادر نوار بالایی را بهینه می‌کند.");
        }
        if (tvTypingCaption != null) {
            tvTypingCaption.setText(en
                    ? "Autocorrect and word suggestions run locally on your device for both Persian and English."
                    : "اصلاح خودکار و پیشنهاد کلمات به صورت محلی روی دستگاه پردازش می‌شوند و برای فارسی و انگلیسی فعال هستند.");
        }

        tvFontTitle.setText(en ? "Keyboard Font" : "فونت کیبورد");
        btnFontSystem.setText(en ? "System Font" : "فونت سیستم");
        btnFontIos.setText(en ? "iOS Font" : "فونت iOS");
        tvSwAutocorrect.setText(en ? "Autocorrect (Persian & English)" : "اصلاح خودکار غلط‌های املایی");
        tvSwSuggestions.setText(en ? "Word suggestions & next-word" : "پیشنهاد کلمه و پیش‌بینی کلمه بعدی");
        tvSwSwipe.setText(en ? "Swipe / Glide Typing" : "تایپ کشیدنی (Swipe Typing)");

        tvSwPopup.setText(en ? "Key press magnification popup" : "نمایش حباب بزرگ‌نمایی کلید");
        tvSwSound.setText(en ? "Key click sound (iPhone)" : "صدای کلیدها (آیفون)");
        tvSwHaptic.setText(en ? "Haptic vibration feedback" : "لرزش لمسی (Haptic)");

        tvVoiceDesc.setText(en
                ? "Grant microphone permission so the luminous inline Voice Typing bar works smoothly."
                : "برای استفاده از تایپ صوتی با نوار نورانی زنده، مجوز میکروفون را فعال کنید.");
        tvBackupTitle.setText(en
                ? "Export all your appearance, layout, light effects, and sound settings into a JSON backup file, or restore them anytime."
                : "از تمام تنظیمات ظاهری، چیدمان، جلوه نوری و صدای کیبورد فایل پشتیبان (JSON) تهیه کنید یا در هر زمان بازیابی نمایید.");
        btnBackupSettings.setText(en ? "💾 Backup Settings" : "💾 پشتیبان‌گیری از تنظیمات");
        btnRestoreSettings.setText(en ? "♻️ Restore Settings" : "♻️ بازیابی تنظیمات از فایل");

        updateSubPageTitle();
        updateSliderLabels();
        updateHomeValueSummaries();
    }

    private void updateSubPageTitle() {
        boolean en = "en".equals(prefs.getUiLanguage());
        String[] titlesFa = {"راه‌اندازی و زبان‌ها", "چیدمان و ابعاد", "فونت و تایپ هوشمند", "ظاهر و شیشه مایع", "صدا و لرزش", "تایپ صوتی", "پشتیبان‌گیری و بازیابی"};
        String[] titlesEn = {"Setup & Languages", "Layout & Sizing", "Font & Smart Typing", "Appearance", "Sound & Haptics", "Voice Typing", "Backup & Restore"};
        if (currentSubPage >= 0 && currentSubPage < titlesFa.length) {
            tvSubPageTitle.setText(en ? titlesEn[currentSubPage] : titlesFa[currentSubPage]);
        }
    }

    private void updateSliderLabels() {
        boolean en = "en".equals(prefs.getUiLanguage());
        tvGlassLabel.setText((en ? "Glass blur radius: " : "شدت بلور شیشه: ") + prefs.getGlassIntensity() + "%");
        if (tvBgGlassLabel != null) tvBgGlassLabel.setText((en ? "Background glass intensity: " : "شدت شیشه پس‌زمینه: ") + prefs.getBgGlassOpacity() + "%");
        if (tvBgBrightLabel != null) tvBgBrightLabel.setText((en ? "Background brightness: " : "روشنایی پس‌زمینه: ") + prefs.getBgBrightness() + "%");
        if (tvKeyGlassLabel != null) tvKeyGlassLabel.setText((en ? "Key glass intensity: " : "شدت شیشه کلیدها: ") + prefs.getKeyGlassOpacity() + "%");
        if (tvKeyBrightLabel != null) tvKeyBrightLabel.setText((en ? "Key brightness: " : "روشنایی کلیدها: ") + prefs.getKeyBrightness() + "%");
        tvSizeLabel.setText((en ? "Overall keyboard size: " : "اندازه کلی کیبورد: ") + prefs.getKeyboardSize() + "%");
        tvKeyHeightLabel.setText((en ? "Keyboard height: " : "طول (ارتفاع) کیبورد: ") + prefs.getKeyHeight() + "%");
        tvKeyboardWidthLabel.setText((en ? "Keyboard width: " : "عرض کیبورد: ") + prefs.getKeyboardWidth() + "%");
        tvKeyWidthLabel.setText((en ? "Key width & spacing: " : "فاصله و پهنای کلیدها: ") + prefs.getKeyWidth() + "%");
        tvFontSizeLabel.setText((en ? "Key font size: " : "اندازه فونت کلیدها: ") + prefs.getFontSize() + "%");
        tvHapticStrengthLabel.setText((en ? "Typing vibration strength: " : "شدت لرزش هنگام تایپ: ") + prefs.getHapticStrength() + "%");
    }

    private void updateHomeValueSummaries() {
        boolean en = "en".equals(prefs.getUiLanguage());
        String ls = prefs.getLayoutStyle();
        if ("gboard".equals(ls)) tvValLayout.setText(en ? "Gboard" : "جی‌بورد");
        else if ("samsung".equals(ls)) tvValLayout.setText(en ? "Samsung" : "سامسونگ");
        else if ("sony".equals(ls)) tvValLayout.setText(en ? "Sony" : "سونی");
        else tvValLayout.setText("iOS 27");

        tvValTyping.setText("ios".equals(prefs.getFontMode()) ? (en ? "iOS Font" : "فونت iOS") : (en ? "System" : "سیستم"));

        String gs = prefs.getGlassStyle();
        if ("crystal".equals(gs)) tvValAppearance.setText(en ? "Crystal" : "کریستال");
        else if ("neon".equals(gs)) tvValAppearance.setText(en ? "Neon" : "نئون");
        else if ("smoked".equals(gs)) tvValAppearance.setText(en ? "Smoked" : "دودی");
        else tvValAppearance.setText(en ? "Liquid Glass" : "شیشه مایع");

        tvValFeedback.setText(prefs.isHapticEnabled() ? (prefs.getHapticStrength() + "%") : (en ? "Muted" : "بی‌لرزش"));

        boolean hasMic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        tvValVoice.setText(hasMic ? (en ? "Ready ✓" : "آماده ✓") : (en ? "Grant" : "نیاز به مجوز"));
    }

    private int getAccentInt() {
        String c = prefs.getColorTheme();
        for (int i = 0; i < colorKeys.length; i++) {
            if (colorKeys[i].equals(c)) return Color.parseColor(colorHex[i]);
        }
        return Color.parseColor("#0A84FF");
    }

    private GradientDrawable makeAmbientBackdrop(boolean dark, int accent) {
        int[] cols = dark
                ? new int[]{
                        Color.parseColor("#000000"),
                        Color.parseColor("#050609"),
                        Color.parseColor("#09090D")
                }
                : new int[]{
                        Color.parseColor("#F2F2F7"),
                        Color.parseColor("#EFEFF4"),
                        Color.parseColor("#F2F2F7")
                };
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, cols);
    }

    private GradientDrawable makeCardDrawable(boolean dark, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#1C1C1E"), Color.parseColor("#1C1C1E")}
                     : new int[]{Color.parseColor("#FFFFFF"), Color.parseColor("#FDFDFF")});
        d.setStroke(dp(0.65f), dark ? Color.parseColor("#16FFFFFF") : Color.parseColor("#12000000"));
        d.setCornerRadius(dp(Math.max(24f, radiusDp)));
        return d;
    }

    private GradientDrawable makeSegmentTrack(boolean dark) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#262629"), Color.parseColor("#212124")}
                     : new int[]{Color.parseColor("#E5E5EA"), Color.parseColor("#E2E2E7")});
        d.setStroke(dp(0.6f), dark ? Color.parseColor("#1CFFFFFF") : Color.parseColor("#10000000"));
        d.setCornerRadius(dp(14));
        return d;
    }

    private GradientDrawable makeSegmentActive(boolean dark) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#3E3E43"), Color.parseColor("#35353A")}
                     : new int[]{Color.parseColor("#FFFFFF"), Color.parseColor("#FAFAFC")});
        d.setStroke(dp(0.7f), dark ? Color.parseColor("#2EFFFFFF") : Color.parseColor("#18000000"));
        d.setCornerRadius(dp(11));
        return d;
    }

    private GradientDrawable makeAccentPill(int accent, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#2B9BFF"), Color.parseColor("#0A84FF"), Color.parseColor("#006AE0")});
        d.setStroke(dp(0.95f), Color.parseColor("#78FFFFFF"));
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private GradientDrawable makeGlassPill(boolean dark, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#38FFFFFF"), Color.parseColor("#18FFFFFF")}
                     : new int[]{Color.parseColor("#D8FFFFFF"), Color.parseColor("#A8EEF3FF")});
        d.setStroke(dp(1.0f), dark ? Color.parseColor("#4CFFFFFF") : Color.parseColor("#F0FFFFFF"));
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private int blendColorChannel(int c1, int c2, float t) {
        return Math.max(0, Math.min(255, Math.round(c1 + (c2 - c1) * t)));
    }

    private int adjustPreviewColor(int base, int brightPct, boolean dark, boolean isKey) {
        int r = Color.red(base), g = Color.green(base), b = Color.blue(base);
        if (brightPct < 50) {
            float t = (50 - brightPct) / 50f;
            int tr = dark ? 4 : (isKey ? 176 : 162);
            int tg = dark ? 5 : (isKey ? 182 : 168);
            int tb = dark ? 8 : (isKey ? 194 : 182);
            return Color.rgb(blendColorChannel(r, tr, t), blendColorChannel(g, tg, t), blendColorChannel(b, tb, t));
        } else if (brightPct > 50) {
            float t = (brightPct - 50) / 50f;
            int tr = dark ? (isKey ? 184 : 108) : 255;
            int tg = dark ? (isKey ? 190 : 114) : 255;
            int tb = dark ? (isKey ? 204 : 128) : 255;
            return Color.rgb(blendColorChannel(r, tr, t), blendColorChannel(g, tg, t), blendColorChannel(b, tb, t));
        }
        return Color.rgb(r, g, b);
    }

    private void updateMiniPreview() {
        boolean dark = prefs.isEffectiveDark(this);
        boolean is272 = "ios27_2".equals(prefs.getLightStyle());
        int acc = getAccentInt();
        String gs = prefs.getGlassStyle();
        int bgGlass = prefs.getBgGlassOpacity();
        int bgBright = prefs.getBgBrightness();
        int keyGlass = prefs.getKeyGlassOpacity();
        int keyBright = prefs.getKeyBrightness();

        // Colorful blurred app-icon style backdrop behind the glass tray so user sees live Liquid Glass translucency!
        GradientDrawable ambientBackdrop = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                dark ? new int[]{Color.parseColor("#2A1B4E"), Color.parseColor("#114B3F"), Color.parseColor("#4E1E2B"), Color.parseColor("#182E5C")}
                     : new int[]{Color.parseColor("#B6D4FF"), Color.parseColor("#E8C4FF"), Color.parseColor("#FFD9B8"), Color.parseColor("#B8F2E6")});
        ambientBackdrop.setCornerRadius(dp(24));
        ambientBackdrop.setStroke(dp(0.8f), dark ? Color.parseColor("#28FFFFFF") : Color.parseColor("#24000000"));
        previewCardOuter.setBackground(ambientBackdrop);

        int trayBase = dark ? Color.parseColor("#14151A") : (is272 ? Color.parseColor("#E8EAEE") : Color.parseColor("#DFE3EA"));
        int trayAdj = adjustPreviewColor(trayBase, bgBright, dark, false);
        int trayAlpha = Math.max(38, Math.min(245, Math.round(38 + bgGlass * 2.05f)));
        GradientDrawable tray = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        Color.argb(trayAlpha, Color.red(trayAdj), Color.green(trayAdj), Color.blue(trayAdj)),
                        Color.argb(Math.min(250, trayAlpha + 16), Math.max(0, Color.red(trayAdj) - 8), Math.max(0, Color.green(trayAdj) - 8), Math.max(0, Color.blue(trayAdj) - 8))
                });
        tray.setCornerRadius(dp(20));
        tray.setStroke(dp(1.0f), "neon".equals(gs) ? acc : (dark ? Color.parseColor("#44FFFFFF") : Color.parseColor("#CCFFFFFF")));
        previewMiniKeyboard.setBackground(tray);

        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(dark ? Color.parseColor("#44000000") : Color.parseColor("#99FFFFFF"));
        badgeBg.setCornerRadius(dp(11));
        tvMiniBadge.setBackground(badgeBg);
        tvMiniBadge.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
        tvMiniBadge.setText(dark ? "i keyboard • Liquid Glass Dark" : (is272 ? "i keyboard • iOS 27.2 Light" : "i keyboard • iOS 27.3 Light"));

        int keyBase = dark ? Color.parseColor("#54565E") : Color.parseColor("#FFFFFF");
        int keyAdj = adjustPreviewColor(keyBase, keyBright, dark, true);
        int keyAlpha = Math.max(32, Math.min(245, Math.round(30 + keyGlass * 2.15f)));
        int keyTop = Color.argb(Math.min(255, keyAlpha + 16), Math.min(255, Color.red(keyAdj) + 18), Math.min(255, Color.green(keyAdj) + 18), Math.min(255, Color.blue(keyAdj) + 20));
        int keyBot = Color.argb(keyAlpha, Math.max(0, Color.red(keyAdj) - 10), Math.max(0, Color.green(keyAdj) - 10), Math.max(0, Color.blue(keyAdj) - 8));
        int keyStroke = "neon".equals(gs) ? acc : (dark ? Color.argb(Math.min(180, 48 + keyGlass), 255, 255, 255) : Color.argb(is272 ? 32 : 52, 0, 0, 0));
        float lum = (0.299f * Color.red(keyAdj) + 0.587f * Color.green(keyAdj) + 0.114f * Color.blue(keyAdj));
        int keyTextC = (!dark || (lum > 185f && keyAlpha > 160)) ? Color.parseColor("#1C1C1E") : Color.WHITE;
        float keyRad = dp(dark ? 11 : (is272 ? 12 : 10));

        TextView[] mks = {mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8};
        for (TextView k : mks) {
            GradientDrawable kd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{keyTop, keyBot});
            kd.setStroke(dp(0.9f), keyStroke);
            kd.setCornerRadius(keyRad);
            k.setBackground(kd);
            k.setTextColor(keyTextC);
        }

        int r = Color.red(acc), g = Color.green(acc), b = Color.blue(acc);
        for (TextView bk : new TextView[]{mk123, mkSpace}) {
            GradientDrawable bkd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    bk == mkSpace ? new int[]{keyTop, keyBot}
                                  : new int[]{Color.argb(Math.min(245, keyAlpha), Math.max(0, Color.red(keyAdj) - 16), Math.max(0, Color.green(keyAdj) - 16), Math.max(0, Color.blue(keyAdj) - 12)), keyBot});
            bkd.setStroke(dp(0.95f), dark ? Color.parseColor("#48FFFFFF") : Color.argb(65, r, g, b));
            bkd.setCornerRadius(keyRad);
            bk.setBackground(bkd);
            bk.setTextColor(keyTextC);
        }
        if (dark) {
            mkGo.setBackground(makeAccentPill(acc, 11f));
            mkGo.setTextColor(Color.WHITE);
        } else {
            GradientDrawable goLight = new GradientDrawable();
            goLight.setColor(is272 ? Color.argb(keyAlpha, 255, 255, 255) : Color.argb(Math.min(255, keyAlpha + 20), 238, 244, 255));
            goLight.setStroke(dp(0.85f), is272 ? Color.parseColor("#18000000") : Color.argb(80, r, g, b));
            goLight.setCornerRadius(keyRad);
            mkGo.setBackground(goLight);
            mkGo.setTextColor(is272 ? Color.parseColor("#1C1C1E") : acc);
        }
    }

    private void updateThemeAndColorUI(boolean dark) {
        int accent = getAccentInt();
        int bgColor = dark ? Color.parseColor("#000000") : Color.parseColor("#F2F2F7");
        int textPrim = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int textSec = dark ? Color.parseColor("#8E8E93") : Color.parseColor("#6E6E73");

        mainRoot.setBackground(makeAmbientBackdrop(dark, accent));
        try {
            Window w = getWindow();
            w.setStatusBarColor(bgColor);
            w.setNavigationBarColor(bgColor);
            if (Build.VERSION.SDK_INT >= 23) {
                int flags = w.getDecorView().getSystemUiVisibility();
                flags = dark ? (flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                if (Build.VERSION.SDK_INT >= 26) {
                    flags = dark ? (flags & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : (flags | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
                }
                w.getDecorView().setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {}

        tvAppTitle.setTextColor(textPrim);
        tvSubPageTitle.setTextColor(textPrim);
        tvSubBack.setTextColor(accent);
        GradientDrawable backCircle = new GradientDrawable();
        backCircle.setShape(GradientDrawable.OVAL);
        backCircle.setColor(dark ? Color.parseColor("#242426") : Color.parseColor("#FFFFFF"));
        backCircle.setStroke(dp(0.8f), dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#14000000"));
        btnSubBack.setBackground(backCircle);
        ivSubBackArrow.setColorFilter(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));

        // Quick Light / Dark mode toggle pill in header
        boolean en = "en".equals(prefs.getUiLanguage());
        if (btnQuickThemeToggle != null) {
            btnQuickThemeToggle.setBackground(makeSegmentTrack(dark));
            btnQuickThemeToggle.setText(dark
                    ? (en ? "☀️ Light" : "☀️ روشن")
                    : (en ? "🌙 Dark" : "🌙 تیره"));
            btnQuickThemeToggle.setTextColor(textPrim);
        }

        // Language pill
        langSwitchPill.setBackground(makeSegmentTrack(dark));
        btnUiFa.setBackground(!en ? makeAccentPill(accent, 14f) : null);
        btnUiFa.setTextColor(!en ? Color.WHITE : textSec);
        btnUiEn.setBackground(en ? makeAccentPill(accent, 14f) : null);
        btnUiEn.setTextColor(en ? Color.WHITE : textSec);

        // Search bar
        searchBarBox.setBackground(makeGlassPill(dark, 22f));
        ivSearchIcon.setColorFilter(textSec);
        etSearchSettings.setTextColor(textPrim);
        etSearchSettings.setHintTextColor(textSec);

        // Floating FAB & Test bar
        GradientDrawable fabBg = new GradientDrawable();
        fabBg.setShape(GradientDrawable.OVAL);
        fabBg.setColors(dark ? new int[]{Color.parseColor("#66324468"), Color.parseColor("#8810182C")} : new int[]{Color.parseColor("#EBFFFFFF"), Color.parseColor("#C8E4EEFF")});
        fabBg.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        fabBg.setStroke(dp(1.2f), dark ? Color.parseColor("#70FFFFFF") : Color.parseColor("#FFFFFFFF"));
        fabKeyboard.setBackground(fabBg);
        fabKeyboard.setColorFilter(textPrim);

        GradientDrawable tbBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#E61C263B"), Color.parseColor("#F0111726")}
                     : new int[]{Color.parseColor("#F4FFFFFF"), Color.parseColor("#EAF0F5FF")});
        tbBg.setStroke(dp(1.0f), dark ? Color.parseColor("#4EFFFFFF") : Color.parseColor("#28000000"));
        tbBg.setCornerRadius(dp(18));
        floatingTestBar.setBackground(tbBg);
        etTestArea.setTextColor(textPrim);
        etTestArea.setHintTextColor(textSec);
        btnCloseTestBar.setColorFilter(textSec);

        // Home group cards & icons
        groupCardKeyboard.setBackground(makeCardDrawable(dark, 24f));
        groupCardLook.setBackground(makeCardDrawable(dark, 24f));
        groupCardTools.setBackground(makeCardDrawable(dark, 24f));
        for (LinearLayout sc : subCards) if (sc != null) sc.setBackground(makeCardDrawable(dark, 24f));

        for (FrameLayout ib : iconBgs) {
            GradientDrawable d = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    dark ? new int[]{Color.parseColor("#2C2C2E"), Color.parseColor("#242426")}
                         : new int[]{Color.parseColor("#F2F2F7"), Color.parseColor("#E5E5EA")});
            d.setStroke(dp(0.7f), dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#14000000"));
            d.setCornerRadius(dp(10));
            ib.setBackground(d);
        }
        for (ImageView iv : rowIcons) iv.setColorFilter(textPrim);
        for (ImageView ch : rowChevrons) ch.setColorFilter(textSec);

        TextView[] navTitles = {tvNavSetup, tvNavLayout, tvNavTyping, tvNavAppearance, tvNavFeedback, tvNavVoice, tvNavBackup,
                tvThemeModeTitle, tvLightStyleTitle, tvEmojiStyleTitle, tvGlassStyleTitle, tvColorPaletteTitle, tvTouchFxTitle, tvLightLayerTitle, tvLayoutStyleTitle, tvFontTitle,
                tvSwNumberRow, tvSwTopBar, tvSwBottomBorders, tvSwAutocorrect, tvSwSuggestions, tvSwSwipe, tvSwPopup, tvSwSound, tvSwHaptic};
        for (TextView tv : navTitles) if (tv != null) tv.setTextColor(textPrim);

        TextView[] secLabels = {tvGrpKeyboard, tvGrpLook, tvGrpTools, tvValSetup, tvValLayout, tvValTyping, tvValAppearance,
                tvValFeedback, tvValVoice, tvValBackup, tvSubSecSetup, tvSetupStatusDetail, tvPreviewHeader, tvThemeStyleHeader, tvSecLiquidGlass, tvSecSizing,
                tvGlassLabel, tvBgGlassLabel, tvBgBrightLabel, tvKeyGlassLabel, tvKeyBrightLabel, tvLiquidGlassCaption,
                tvKeyHeightLabel, tvKeyboardWidthLabel, tvKeyWidthLabel, tvSizeLabel, tvLayoutCaption, tvTypingCaption,
                tvFontSizeLabel, tvHapticStrengthLabel, tvVoiceDesc, tvBackupTitle};
        for (TextView tv : secLabels) if (tv != null) tv.setTextColor(textSec);

        int divColor = dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#18000000");
        for (View dv : dividers) if (dv != null) dv.setBackgroundColor(divColor);

        // Segmented controls (exact 2325.jpg style!)
        segThemeTrack.setBackground(makeSegmentTrack(dark));
        if (segLightStyleTrack != null) segLightStyleTrack.setBackground(makeSegmentTrack(dark));
        if (segEmojiStyleTrack != null) segEmojiStyleTrack.setBackground(makeSegmentTrack(dark));
        segGlassTrack.setBackground(makeSegmentTrack(dark));
        segLayoutTrack.setBackground(makeSegmentTrack(dark));
        segFontTrack.setBackground(makeSegmentTrack(dark));
        segLightLayerTrack.setBackground(makeSegmentTrack(dark));

        String tm = prefs.getThemeMode();
        styleSegment(btnThemeAuto, "auto".equals(tm), dark, textPrim, textSec);
        styleSegment(btnThemeDark, "dark".equals(tm), dark, textPrim, textSec);
        styleSegment(btnThemeLight, "light".equals(tm), dark, textPrim, textSec);

        String lightSt = prefs.getLightStyle();
        if (btnLight272 != null) styleSegment(btnLight272, "ios27_2".equals(lightSt), dark, textPrim, textSec);
        if (btnLight273 != null) styleSegment(btnLight273, !"ios27_2".equals(lightSt), dark, textPrim, textSec);

        String emojiSt = prefs.getEmojiStyle();
        if (btnEmojiSystem != null) styleSegment(btnEmojiSystem, "system".equals(emojiSt), dark, textPrim, textSec);
        if (btnEmojiWin11 != null) styleSegment(btnEmojiWin11, !"system".equals(emojiSt), dark, textPrim, textSec);
        updateEmojiPreviewTypeface();

        String gs = prefs.getGlassStyle();
        styleSegment(btnGlassFrosted, "frosted".equals(gs), dark, textPrim, textSec);
        styleSegment(btnGlassCrystal, "crystal".equals(gs), dark, textPrim, textSec);
        styleSegment(btnGlassNeon, "neon".equals(gs), dark, textPrim, textSec);
        styleSegment(btnGlassSmoked, "smoked".equals(gs), dark, textPrim, textSec);

        String ls = prefs.getLayoutStyle();
        styleSegment(btnLayoutIos, "ios".equals(ls), dark, textPrim, textSec);
        styleSegment(btnLayoutGboard, "gboard".equals(ls), dark, textPrim, textSec);
        styleSegment(btnLayoutSamsung, "samsung".equals(ls), dark, textPrim, textSec);
        styleSegment(btnLayoutSony, "sony".equals(ls), dark, textPrim, textSec);

        String fs = prefs.getFontMode();
        styleSegment(btnFontSystem, "system".equals(fs), dark, textPrim, textSec);
        styleSegment(btnFontIos, "ios".equals(fs), dark, textPrim, textSec);

        String ll = prefs.getLightEffectLayer();
        styleSegment(btnLayerOver, !"under".equals(ll), dark, textPrim, textSec);
        styleSegment(btnLayerUnder, "under".equals(ll), dark, textPrim, textSec);

        // Action buttons
        btnEnable.setBackground(makeAccentPill(accent, 14f));
        btnEnable.setTextColor(Color.WHITE);
        btnSelect.setBackground(makeGlassPill(dark, 14f));
        btnSelect.setTextColor(accent);
        btnBackupSettings.setBackground(makeAccentPill(accent, 14f));
        btnBackupSettings.setTextColor(Color.WHITE);
        btnRestoreSettings.setBackground(makeGlassPill(dark, 14f));
        btnRestoreSettings.setTextColor(accent);
        if (btnResetSize != null) {
            btnResetSize.setBackground(makeGlassPill(dark, 14f));
            btnResetSize.setTextColor(accent);
        }
        if (btnResetGlass != null) {
            btnResetGlass.setBackground(makeGlassPill(dark, 14f));
            btnResetGlass.setTextColor(accent);
        }
        etPinTest.setBackground(makeGlassPill(dark, 14f));
        etPinTest.setTextColor(textPrim);
        etPinTest.setHintTextColor(textSec);

        // Touch effect horizontal pills
        String fx = prefs.getTouchEffect();
        Button[] fxBtns = {btnFxNone, btnFxRipple, btnFxGlow, btnFxSparks, btnFxStarburst, btnFxRainbow, btnFxIce, btnFxShatter};
        String[] fxKeys = {"none", "ripple", "glow", "sparks", "starburst", "rainbow", "ice", "shatter"};
        for (int i = 0; i < fxBtns.length; i++) {
            boolean sel = fx.equals(fxKeys[i]);
            fxBtns[i].setBackground(sel ? makeAccentPill(accent, 12f) : makeGlassPill(dark, 12f));
            fxBtns[i].setTextColor(sel ? Color.WHITE : textSec);
        }

        // Color swatches
        colorSwatchesRow.removeAllViews();
        String curColor = prefs.getColorTheme();
        for (int i = 0; i < colorKeys.length; i++) {
            final String key = colorKeys[i];
            int cVal = Color.parseColor(colorHex[i]);
            boolean sel = key.equals(curColor);
            View dot = new View(this);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(cVal);
            if (sel) gd.setStroke(dp(2.5f), dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
            dot.setBackground(gd);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.setMarginEnd(dp(10));
            dot.setLayoutParams(lp);
            dot.setOnClickListener(v -> {
                prefs.setColorTheme(key);
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
            });
            colorSwatchesRow.addView(dot);
        }

        int activeBlue = Color.parseColor("#0A84FF");
        Switch[] allSw = {switchNumberRow, switchTopBar, switchBottomBorders, switchAutocorrect, switchSuggestions, switchSwipe, switchPopup, switchSound, switchHaptic};
        for (Switch sw : allSw) {
            if (sw != null) {
                sw.setThumbResource(R.drawable.ios27_switch_thumb);
                sw.setTrackResource(dark ? R.drawable.ios27_switch_track_dark : R.drawable.ios27_switch_track_light);
                sw.setThumbTintList(null);
                sw.setTrackTintList(null);
                sw.setSwitchMinWidth(dp(58));
                sw.setShowText(false);
            }
        }
        SeekBar[] allSeeks = {seekGlass, seekBgGlass, seekBgBright, seekKeyGlass, seekKeyBright, seekKeyHeight, seekKeyboardWidth, seekKeyWidth, seekSize, seekFontSize, seekHapticStrength};
        for (SeekBar sb : allSeeks) {
            if (sb != null) {
                sb.setProgressDrawable(getDrawable(dark ? R.drawable.ios27_slider_track_dark : R.drawable.ios27_slider_track_light));
                sb.setThumb(getDrawable(R.drawable.ios27_slider_thumb));
                sb.setThumbOffset(dp(2));
                sb.setSplitTrack(false);
                sb.setProgressTintList(null);
                sb.setThumbTintList(null);
            }
        }

        updateMiniPreview();
        updateHomeValueSummaries();
        updateMicButtonUI();
    }

    private void styleSegment(Button b, boolean active, boolean dark, int textPrim, int textSec) {
        b.setBackground(active ? makeSegmentActive(dark) : null);
        b.setTextColor(active ? textPrim : textSec);
    }

    private void updateMicButtonUI() {
        boolean dark = prefs.isEffectiveDark(this);
        boolean en = "en".equals(prefs.getUiLanguage());
        boolean granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        btnMicPermission.setBackground(makeGlassPill(dark, 14f));
        if (granted) {
            btnMicPermission.setText(en ? "🎙️ Microphone active & ready ✓" : "🎙️ مجوز میکروفون فعال و آماده است ✓");
            btnMicPermission.setTextColor(Color.parseColor("#30D158"));
        } else {
            btnMicPermission.setText(en ? "🎙️ Grant Microphone Permission" : "🎙️ فعال‌سازی مجوز میکروفون (تایپ صوتی)");
            btnMicPermission.setTextColor(Color.parseColor("#38E8FF"));
        }
    }

    private void updateKeyboardStatus() {
        boolean en = "en".equals(prefs.getUiLanguage());
        boolean enabled = false;
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                List<InputMethodInfo> list = imm.getEnabledInputMethodList();
                for (InputMethodInfo info : list) {
                    if (info.getPackageName().equals(getPackageName())) { enabled = true; break; }
                }
            }
        } catch (Throwable ignored) {}
        tvValSetup.setText(enabled ? (en ? "Active ✓" : "فعال ✓") : (en ? "Setup" : "غیرفعال"));
        tvSetupStatusDetail.setText(enabled
                ? (en ? "i keyboard is enabled and ready to use." : "کیبورد i keyboard فعال و آماده استفاده است.")
                : (en ? "Tap Enable first, then Select i keyboard." : "ابتدا روی «۱. فعال‌سازی» و سپس «۲. انتخاب کیبورد» بزنید."));
        updateMicButtonUI();
        updateHomeValueSummaries();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateKeyboardStatus();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) {
            updateMicButtonUI();
            updateHomeValueSummaries();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        android.net.Uri uri = data.getData();
        boolean en = "en".equals(prefs.getUiLanguage());
        if (requestCode == REQ_BACKUP_SETTINGS) {
            try (java.io.OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    String json = prefs.exportToJson();
                    os.write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    os.flush();
                    Toast.makeText(this, en ? "Settings backup saved ✓" : "پشتیبان تنظیمات ذخیره شد ✓", Toast.LENGTH_SHORT).show();
                }
            } catch (Throwable t) {
                Toast.makeText(this, en ? "Backup failed" : "خطا در ذخیره پشتیبان", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_RESTORE_SETTINGS) {
            try (java.io.InputStream is = getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                    String json = new String(bos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
                    if (prefs.importFromJson(json)) {
                        Toast.makeText(this, en ? "Settings restored ✓" : "تنظیمات با موفقیت بازیابی شد ✓", Toast.LENGTH_SHORT).show();
                        recreate();
                    } else {
                        Toast.makeText(this, en ? "Invalid backup file" : "فایل پشتیبان معتبر نیست", Toast.LENGTH_SHORT).show();
                    }
                }
            } catch (Throwable t) {
                Toast.makeText(this, en ? "Restore failed" : "خطا در بازیابی تنظیمات", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
